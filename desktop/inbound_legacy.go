//go:build xraylegacy

package main

// The core of the Windows 7 build, older, has no combined inbound: SOCKS and HTTP each get a
// port, HTTP on the port the settings name, as the system proxy speaks HTTP.
func proxyInbounds(listen string, port int) []any {
	return []any{
		map[string]any{"tag": "in-http", "listen": listen, "port": port, "protocol": "http", "settings": map[string]any{"userLevel": 8}},
		map[string]any{"tag": "in-socks", "listen": listen, "port": port + 1, "protocol": "socks", "settings": map[string]any{"auth": "noauth", "udp": true, "userLevel": 8}},
	}
}
