//go:build !xraylegacy

package main

// The core of today takes SOCKS and HTTP on one port; the screen shows that one address.
func proxyInbounds(listen string, port int) []any {
	return []any{map[string]any{
		"tag": "in", "listen": listen, "port": port, "protocol": "mixed",
		"settings": map[string]any{"auth": "noauth", "udp": true, "userLevel": 8},
	}}
}
