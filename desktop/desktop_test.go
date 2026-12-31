package main

// Runs the whole path on this computer: a server of our own on a local port, the app's link
// parser reading it, the delay measured through it, and the local proxy carrying traffic whose
// bytes the counters must report. Needs the ordinary internet, as the app does.

import (
	"encoding/base64"
	"encoding/json"
	"io"
	"net"
	"net/http"
	"net/url"
	"os"
	"strconv"
	"testing"
	"time"
)

const testUUID = "0f2b8a5e-6d3c-4a4e-9a8b-1c2d3e4f5a6b"

func localServer(t *testing.T) (string, int) {
	t.Helper()
	port, err := freePort()
	if err != nil {
		t.Fatal(err)
	}
	cfg := map[string]any{
		"log": map[string]any{"loglevel": "none"},
		"inbounds": []any{map[string]any{
			"listen": "127.0.0.1", "port": port, "protocol": "vless",
			"settings": map[string]any{"clients": []any{map[string]any{"id": testUUID}}, "decryption": "none"},
		}},
		"outbounds": []any{map[string]any{"protocol": "freedom"}},
	}
	inst, err := buildInstance(cfg)
	if err != nil {
		t.Fatalf("local server: %v", err)
	}
	t.Cleanup(func() { inst.Close() })
	deadline := time.Now().Add(3 * time.Second)
	for time.Now().Before(deadline) {
		c, err := net.DialTimeout("tcp", "127.0.0.1:"+strconv.Itoa(port), 200*time.Millisecond)
		if err == nil {
			c.Close()
			break
		}
		time.Sleep(50 * time.Millisecond)
	}
	return "127.0.0.1", port
}

func TestLinkToDelayToProxy(t *testing.T) {
	if os.Getenv("GHAND_SKIP_NET") != "" {
		t.Skip("no network")
	}
	host, port := localServer(t)
	link := "vless://" + testUUID + "@" + host + ":" + strconv.Itoa(port) + "?encryption=none&security=none&type=tcp#Local"
	ob, kind, err := parseLink(link)
	if err != nil || kind != "vless" {
		t.Fatalf("parse vless: kind=%q err=%v", kind, err)
	}
	delay, err := measureDelay(ob)
	if err != nil || delay <= 0 {
		t.Fatalf("delay through the local server: delay=%d err=%v", delay, err)
	}

	proxyPort, err := freePort()
	if err != nil {
		t.Fatal(err)
	}
	tun, err := startTunnel(ob, proxyPort, false)
	if err != nil {
		t.Fatalf("start tunnel: %v", err)
	}
	defer tun.stop()

	client := &http.Client{
		Timeout:   15 * time.Second,
		Transport: &http.Transport{Proxy: http.ProxyURL(&url.URL{Scheme: "http", Host: "127.0.0.1:" + strconv.Itoa(proxyPort)})},
	}
	resp, err := client.Get(testURL)
	if err != nil {
		t.Fatalf("fetch through the proxy: %v", err)
	}
	_, _ = io.Copy(io.Discard, resp.Body)
	resp.Body.Close()
	if resp.StatusCode >= 400 {
		t.Fatalf("through the proxy: HTTP %d", resp.StatusCode)
	}
	up, down, upBps, downBps := tun.speeds(0, 0, time.Second)
	if down <= 0 || downBps <= 0 {
		t.Fatalf("the proxy's counters saw no download: up=%d down=%d upBps=%d downBps=%d", up, down, upBps, downBps)
	}
}

func TestSubscriptionAndLinks(t *testing.T) {
	ssBody := base64.RawStdEncoding.EncodeToString([]byte("aes-256-gcm:pass"))
	links := parseSubscription([]byte("vless://id@example.com:443?security=tls#One\ntrojan://pw@example.org:443\nss://" + ssBody + "@1.2.3.4:8388#SS\n"))
	if len(links) != 3 {
		t.Fatalf("links: %d %v", len(links), links)
	}
	if _, kind, err := parseLink(links[0]); err != nil || kind != "vless" {
		t.Fatalf("vless: kind=%q err=%v", kind, err)
	}
	if _, kind, err := parseLink(links[1]); err != nil || kind != "trojan" {
		t.Fatalf("trojan: kind=%q err=%v", kind, err)
	}
	if _, kind, err := parseLink(links[2]); err != nil || kind != "ss" {
		t.Fatalf("ss: kind=%q err=%v", kind, err)
	}

	vmess := map[string]any{
		"v": "2", "ps": "Vm", "add": "example.com", "port": "443", "id": testUUID, "aid": "0",
		"net": "ws", "tls": "tls", "sni": "example.com", "host": "cdn.example.com", "path": "/wss", "scy": "auto",
	}
	raw, _ := json.Marshal(vmess)
	ob, kind, err := parseLink("vmess://" + base64.StdEncoding.EncodeToString(raw))
	if err != nil || kind != "vmess" {
		t.Fatalf("vmess: kind=%q err=%v", kind, err)
	}
	stream := ob["streamSettings"].(map[string]any)
	if stream["network"] != "ws" || stream["security"] != "tls" {
		t.Fatalf("vmess stream: %v", stream)
	}

	encoded := base64.StdEncoding.EncodeToString([]byte("vless://a@b.c:1\nvless://d@e.f:2\n"))
	if got := parseSubscription([]byte(encoded)); len(got) != 2 {
		t.Fatalf("base64 subscription: %v", got)
	}
	if _, _, err := parseLink("hysteria2://x@example.com:443"); err == nil {
		t.Fatal("an unsupported link was accepted")
	}
	if serverID("vless://a@b.c:1") == serverID("vless://a@b.c:2") {
		t.Fatal("two links share an id")
	}
}

func TestSmartChoice(t *testing.T) {
	list := []server{{ID: "a", Link: "vless://a@127.0.0.1:1"}, {ID: "b"}}
	var delays []int64
	best := testServers(list, func(id string, delay int64) { delays = append(delays, delay) })
	if best != nil {
		t.Fatalf("no server can answer on port 1 and an empty link, got %v", best.ID)
	}
	if len(delays) != 2 || delays[0] != -1 {
		t.Fatalf("delays: %v", delays)
	}
}
