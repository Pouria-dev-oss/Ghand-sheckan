package main

// The share links a subscription or a paste brings: vless, vmess, trojan and shadowsocks,
// turned into the outbound the core runs. Each server keeps its link; the outbound is rebuilt from
// it on every start, so a core upgrade changes nothing in what is stored.

import (
	"crypto/sha1"
	"encoding/base64"
	"encoding/json"
	"errors"
	"fmt"
	"net"
	"net/url"
	"strconv"
	"strings"
)

type server struct {
	ID      string `json:"id"`
	Name    string `json:"name"`
	Link    string `json:"link"`
	Kind    string `json:"kind"`
	Sub     string `json:"sub"`
	DelayMs int64  `json:"delayMs"`
}

func serverID(link string) string {
	sum := sha1.Sum([]byte(link))
	return fmt.Sprintf("%x", sum)[:12]
}

// parseLink reads one share link into an outbound and its protocol's short name.
func parseLink(link string) (ob map[string]any, kind string, err error) {
	link = strings.TrimSpace(link)
	u, err := url.Parse(link)
	if err != nil {
		return nil, "", err
	}
	switch strings.ToLower(u.Scheme) {
	case "vless":
		ob, err = parseVLESS(u)
		return ob, "vless", err
	case "vmess":
		ob, err = parseVMess(link)
		return ob, "vmess", err
	case "trojan":
		ob, err = parseTrojan(u)
		return ob, "trojan", err
	case "ss":
		ob, err = parseSS(link)
		return ob, "ss", err
	}
	return nil, "", fmt.Errorf("unsupported link: %s", u.Scheme)
}

func nameOf(u *url.URL, fallback string) string {
	n := u.Fragment
	if n == "" {
		n = u.Query().Get("remarks")
	}
	if n == "" {
		n = fallback
	}
	return n
}

func portOf(u *url.URL) int {
	p, err := strconv.Atoi(u.Port())
	if err != nil {
		return 443
	}
	return p
}

// applyStream puts the transport and the security of a link onto its outbound.
func applyStream(ob map[string]any, q url.Values, host string) {
	stream := map[string]any{"network": "tcp"}
	if n := q.Get("type"); n != "" {
		stream["network"] = n
	}
	sni := first(q.Get("sni"), q.Get("peer"), q.Get("host"), host)
	fp := q.Get("fp")
	alpn := splitNonEmpty(q.Get("alpn"), ",")
	switch q.Get("security") {
	case "tls":
		tls := map[string]any{"serverName": sni}
		if fp != "" {
			tls["fingerprint"] = fp
		}
		if len(alpn) > 0 {
			tls["alpn"] = alpn
		}
		if q.Get("allowInsecure") == "1" || q.Get("insecure") == "1" {
			tls["allowInsecure"] = true
		}
		stream["security"] = "tls"
		stream["tlsSettings"] = tls
	case "reality":
		stream["security"] = "reality"
		stream["realitySettings"] = map[string]any{
			"serverName":  sni,
			"publicKey":   q.Get("pbk"),
			"shortId":     q.Get("sid"),
			"fingerprint": first(fp, "chrome"),
			"spiderX":     "/",
		}
	}
	path := first(q.Get("path"), q.Get("serviceName"))
	switch stream["network"] {
	case "ws":
		stream["wsSettings"] = map[string]any{"path": path, "host": q.Get("host")}
	case "grpc":
		stream["grpcSettings"] = map[string]any{"serviceName": first(q.Get("serviceName"), path)}
	case "http":
		stream["httpSettings"] = map[string]any{"path": path, "host": []string{q.Get("host")}}
	case "httpupgrade":
		stream["httpupgradeSettings"] = map[string]any{"path": path, "host": q.Get("host")}
	case "xhttp", "splithttp":
		stream["network"] = "xhttp"
		stream["xhttpSettings"] = map[string]any{"path": path, "host": q.Get("host")}
	}
	ob["streamSettings"] = stream
}

func parseVLESS(u *url.URL) (map[string]any, error) {
	id := u.User.Username()
	host := u.Hostname()
	if id == "" || host == "" {
		return nil, errors.New("vless link without an id or a host")
	}
	user := map[string]any{"id": id, "encryption": first(u.Query().Get("encryption"), "none")}
	if flow := u.Query().Get("flow"); flow != "" {
		user["flow"] = flow
	}
	ob := map[string]any{
		"protocol": "vless",
		"settings": map[string]any{
			"vnext": []any{map[string]any{"address": host, "port": portOf(u), "users": []any{user}}},
		},
	}
	applyStream(ob, u.Query(), host)
	return ob, nil
}

func parseTrojan(u *url.URL) (map[string]any, error) {
	password := u.User.Username()
	host := u.Hostname()
	if password == "" || host == "" {
		return nil, errors.New("trojan link without a password or a host")
	}
	ob := map[string]any{
		"protocol": "trojan",
		"settings": map[string]any{
			"servers": []any{map[string]any{"address": host, "port": portOf(u), "password": password}},
		},
	}
	q := u.Query()
	if q.Get("security") == "" {
		q.Set("security", "tls")
	}
	applyStream(ob, q, host)
	return ob, nil
}

func parseVMess(link string) (map[string]any, error) {
	raw, err := decodeBase64(strings.TrimPrefix(link, "vmess://"))
	if err != nil {
		return nil, err
	}
	var v struct {
		Add  string `json:"add"`
		Port any    `json:"port"`
		ID   string `json:"id"`
		Aid  any    `json:"aid"`
		Net  string `json:"net"`
		TLS  string `json:"tls"`
		Sni  string `json:"sni"`
		Host string `json:"host"`
		Path string `json:"path"`
		Scy  string `json:"scy"`
		ALPN string `json:"alpn"`
		FP   string `json:"fp"`
	}
	if err := json.Unmarshal(raw, &v); err != nil {
		return nil, err
	}
	if v.Add == "" || v.ID == "" {
		return nil, errors.New("vmess link without an address or an id")
	}
	port := anyToInt(v.Port, 443)
	user := map[string]any{"id": v.ID, "security": first(v.Scy, "auto")}
	if aid := anyToInt(v.Aid, 0); aid > 0 {
		user["alterId"] = aid
	}
	ob := map[string]any{
		"protocol": "vmess",
		"settings": map[string]any{
			"vnext": []any{map[string]any{"address": v.Add, "port": port, "users": []any{user}}},
		},
	}
	q := url.Values{}
	setIf(q, "type", v.Net)
	setIf(q, "host", v.Host)
	setIf(q, "path", v.Path)
	setIf(q, "sni", v.Sni)
	setIf(q, "fp", v.FP)
	setIf(q, "alpn", v.ALPN)
	if v.TLS == "tls" || strings.Contains(v.TLS, "reality") {
		q.Set("security", "tls")
	}
	applyStream(ob, q, v.Add)
	return ob, nil
}

func parseSS(link string) (map[string]any, error) {
	body := strings.TrimPrefix(link, "ss://")
	frag := ""
	if i := strings.Index(body, "#"); i >= 0 {
		frag, _ = url.QueryUnescape(body[i+1:])
		body = body[:i]
	}
	if i := strings.Index(body, "?"); i >= 0 {
		body = body[:i]
	}
	host, portText, ok := strings.Cut(body, "@")
	if !ok {
		// The plain form: everything is base64, method:password@host:port.
		whole, err := decodeBase64(body)
		if err != nil {
			return nil, err
		}
		host, portText, ok = strings.Cut(string(whole), "@")
		if !ok {
			return nil, errors.New("shadowsocks link without a host")
		}
	}
	creds, err := decodeBase64(host)
	if err != nil {
		// The SIP002 plain form, method:password not encoded.
		if !strings.Contains(host, ":") {
			return nil, err
		}
		creds = []byte(host)
	}
	method, password, ok := strings.Cut(string(creds), ":")
	if !ok {
		return nil, errors.New("shadowsocks link without a method")
	}
	h, p, err := net.SplitHostPort(portText)
	if err != nil {
		return nil, err
	}
	port, _ := strconv.Atoi(p)
	if method == "" {
		method = "aes-256-gcm"
	}
	_ = frag
	ob := map[string]any{
		"protocol": "shadowsocks",
		"settings": map[string]any{
			"servers": []any{map[string]any{"address": h, "port": port, "method": method, "password": password}},
		},
	}
	applyStream(ob, url.Values{}, h)
	return ob, nil
}

// parseSubscription turns a subscription body into its links; base64 or plain text.
func parseSubscription(body []byte) []string {
	text := string(body)
	if decoded, err := decodeBase64(strings.Join(strings.Fields(text), "")); err == nil && len(decoded) > 0 {
		text = string(decoded)
	}
	var links []string
	for _, line := range strings.Fields(text) {
		line = strings.TrimSpace(line)
		if strings.Contains(line, "://") {
			links = append(links, line)
		}
	}
	return links
}

func decodeBase64(s string) ([]byte, error) {
	s = strings.TrimSpace(s)
	for _, enc := range []*base64.Encoding{base64.StdEncoding, base64.RawStdEncoding, base64.URLEncoding, base64.RawURLEncoding} {
		if b, err := enc.DecodeString(s); err == nil {
			return b, nil
		}
	}
	return nil, errors.New("not base64")
}

func first(values ...string) string {
	for _, v := range values {
		if v != "" {
			return v
		}
	}
	return ""
}

func splitNonEmpty(s, sep string) []string {
	var out []string
	for _, v := range strings.Split(s, sep) {
		if v = strings.TrimSpace(v); v != "" {
			out = append(out, v)
		}
	}
	return out
}

func setIf(q url.Values, key, value string) {
	if value != "" {
		q.Set(key, value)
	}
}

func anyToInt(v any, fallback int) int {
	switch n := v.(type) {
	case float64:
		return int(n)
	case string:
		if i, err := strconv.Atoi(n); err == nil {
			return i
		}
	case json.Number:
		if i, err := n.Int64(); err == nil {
			return int(i)
		}
	}
	return fallback
}
