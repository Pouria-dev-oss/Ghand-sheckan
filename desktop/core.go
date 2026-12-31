package main

// The core of the desktop app: Xray, built in, started with one server as the way out and a local
// proxy every program on the computer can use. Nothing here knows about the screen; the screen asks
// through the handlers in main.go.

import (
	"context"
	"crypto/tls"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"net"
	"net/http"
	"net/url"
	"sync"
	"time"

	"github.com/xtls/xray-core/core"
	"github.com/xtls/xray-core/features/stats"
	"github.com/xtls/xray-core/infra/conf"
	_ "github.com/xtls/xray-core/main/distro/all"
)

const (
	testURL       = "https://www.gstatic.com/generate_204"
	testTimeout   = 8 * time.Second
	testBatchTime = 12 * time.Second
	testWorkers   = 4
)

// Addresses that never go through the tunnel: this computer and the network it sits in.
var privateRanges = []string{
	"127.0.0.0/8", "10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16", "169.254.0.0/16",
	"::1/128", "fc00::/7", "fe80::/10",
}

// tunnel is the running proxy: the core instance and the counters the speeds come from.
type tunnel struct {
	inst *core.Instance
	up   stats.Counter
	down stats.Counter
}

func buildInstance(cfg map[string]any) (*core.Instance, error) {
	raw, err := json.Marshal(cfg)
	if err != nil {
		return nil, err
	}
	var parsed conf.Config
	if err := json.Unmarshal(raw, &parsed); err != nil {
		return nil, fmt.Errorf("config: %w", err)
	}
	built, err := parsed.Build()
	if err != nil {
		return nil, fmt.Errorf("config: %w", err)
	}
	inst, err := core.New(built)
	if err != nil {
		return nil, fmt.Errorf("core: %w", err)
	}
	if err := inst.Start(); err != nil {
		return nil, fmt.Errorf("core start: %w", err)
	}
	return inst, nil
}

// startTunnel runs the local proxy on port, sending everything but the private ranges through ob.
func startTunnel(ob map[string]any, port int, lan bool) (*tunnel, error) {
	listen := "127.0.0.1"
	if lan {
		listen = "0.0.0.0"
	}
	ob["tag"] = "proxy"
	cfg := map[string]any{
		"log":   map[string]any{"loglevel": "warning"},
		"stats": map[string]any{},
		"policy": map[string]any{
			"system": map[string]any{"statsOutboundUplink": true, "statsOutboundDownlink": true},
		},
		"inbounds": proxyInbounds(listen, port),
		"outbounds": []any{
			ob,
			map[string]any{"tag": "direct", "protocol": "freedom"},
			map[string]any{"tag": "block", "protocol": "blackhole"},
		},
		"routing": map[string]any{
			"domainStrategy": "AsIs",
			"rules":          []any{map[string]any{"type": "field", "ip": privateRanges, "outboundTag": "direct"}},
		},
	}
	inst, err := buildInstance(cfg)
	if err != nil {
		return nil, err
	}
	manager, ok := inst.GetFeature(stats.ManagerType()).(stats.Manager)
	if !ok {
		inst.Close()
		return nil, errors.New("core without traffic statistics")
	}
	// The core counts an outbound's bytes only once traffic flows; the counters are made here so
	// that the speeds can be read from the first second on.
	up := counterOrRegister(manager, "outbound>>>proxy>>>traffic>>>uplink")
	down := counterOrRegister(manager, "outbound>>>proxy>>>traffic>>>downlink")
	if up == nil || down == nil {
		inst.Close()
		return nil, errors.New("core without the proxy's traffic counters")
	}
	return &tunnel{inst: inst, up: up, down: down}, nil
}

// speeds reads the counters and returns the bytes per second since the last call.
func (t *tunnel) speeds(lastUp, lastDown int64, elapsed time.Duration) (int64, int64, int64, int64) {
	up, down := t.up.Value(), t.down.Value()
	seconds := elapsed.Seconds()
	if seconds <= 0 {
		return up, down, 0, 0
	}
	return up, down, int64(float64(up-lastUp) / seconds), int64(float64(down-lastDown) / seconds)
}

func (t *tunnel) stop() {
	if t != nil && t.inst != nil {
		t.inst.Close()
	}
}

// measureDelay runs one server in a core of its own behind a throwaway local port and fetches the
// test URL through it: the delay the connection will have, and a failure for a server that only
// accepts connections but passes no traffic.
func measureDelay(ob map[string]any) (int64, error) {
	port, err := freePort()
	if err != nil {
		return -1, err
	}
	cfg := map[string]any{
		"log":       map[string]any{"loglevel": "none"},
		"inbounds":  []any{map[string]any{"listen": "127.0.0.1", "port": port, "protocol": "socks", "settings": map[string]any{"auth": "noauth"}}},
		"outbounds": []any{ob},
	}
	inst, err := buildInstance(cfg)
	if err != nil {
		return -1, err
	}
	defer inst.Close()

	proxyURL := &url.URL{Scheme: "socks5", Host: fmt.Sprintf("127.0.0.1:%d", port)}
	transport := &http.Transport{
		Proxy:           http.ProxyURL(proxyURL),
		TLSClientConfig: &tls.Config{},
	}
	defer transport.CloseIdleConnections()
	client := &http.Client{Transport: transport}

	var lastErr error
	for attempt := 0; attempt < 2; attempt++ {
		ctx, cancel := context.WithTimeout(context.Background(), testTimeout)
		req, _ := http.NewRequestWithContext(ctx, http.MethodGet, testURL, nil)
		start := time.Now()
		resp, err := client.Do(req)
		if err == nil {
			io.Copy(io.Discard, resp.Body)
			resp.Body.Close()
			cancel()
			if resp.StatusCode >= 400 {
				return -1, fmt.Errorf("HTTP %d", resp.StatusCode)
			}
			return time.Since(start).Milliseconds(), nil
		}
		cancel()
		lastErr = err
		// A core that has barely started may refuse the first connection; one retry covers it.
		time.Sleep(300 * time.Millisecond)
	}
	return -1, lastErr
}

// testServers measures every server at most once within the time cap, a few at a time, and stores
// each delay as it comes; the fastest that answered is the answer, nil when none did.
func testServers(list []server, store func(id string, delay int64)) *server {
	deadline := time.Now().Add(testBatchTime)
	jobs := make(chan server)
	var wg sync.WaitGroup
	var mu sync.Mutex
	var mutexDelay = make(map[string]int64)
	for i := 0; i < testWorkers; i++ {
		wg.Add(1)
		go func() {
			defer wg.Done()
			for s := range jobs {
				ob, _, err := parseLink(s.Link)
				if err != nil {
					store(s.ID, -1)
					continue
				}
				delay, err := measureDelay(ob)
				if err != nil {
					delay = -1
				}
				mu.Lock()
				mutexDelay[s.ID] = delay
				mu.Unlock()
				store(s.ID, delay)
			}
		}()
	}
	go func() {
		for _, s := range list {
			if time.Now().After(deadline) {
				break
			}
			jobs <- s
		}
		close(jobs)
	}()
	wg.Wait()
	var best *server
	mu.Lock()
	defer mu.Unlock()
	for i := range list {
		d := mutexDelay[list[i].ID]
		if d > 0 && (best == nil || d < mutexDelay[best.ID]) {
			best = &list[i]
		}
	}
	return best
}

func freePort() (int, error) {
	l, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		return 0, err
	}
	defer l.Close()
	return l.Addr().(*net.TCPAddr).Port, nil
}

// counterOrRegister returns the core's counter of that name, making it when the core has not yet.
func counterOrRegister(manager stats.Manager, name string) stats.Counter {
	if c := manager.GetCounter(name); c != nil {
		return c
	}
	c, err := manager.RegisterCounter(name)
	if err != nil {
		return manager.GetCounter(name)
	}
	return c
}
