//go:build linux

package main

// The system proxy on Linux: set through GNOME's settings, the desktop most computers run; on any
// other desktop the screen shows the proxy's address for the user to enter once, by hand.

import (
	"errors"
	"os/exec"
	"strconv"
	"strings"
)

const gsettingsKey = "org.gnome.system.proxy"

func gsettings(args ...string) (string, error) {
	out, err := exec.Command("gsettings", args...).Output()
	if err != nil {
		return "", err
	}
	return strings.TrimSpace(string(out)), nil
}

func systemProxyState() (enabled bool, server string) {
	mode, err := gsettings("get", gsettingsKey, "mode")
	if err != nil {
		return false, ""
	}
	return strings.Contains(mode, "manual"), ""
}

func setSystemProxy(addr string) (func(), error) {
	host, port, ok := strings.Cut(addr, ":")
	if !ok {
		return nil, errors.New("proxy address without a port")
	}
	if _, err := strconv.Atoi(port); err != nil {
		return nil, errors.New("proxy port is not a number")
	}
	previous, _ := gsettings("get", gsettingsKey, "mode")
	for _, scheme := range []string{"http", "https", "socks"} {
		if _, err := gsettings("set", gsettingsKey+"."+scheme, "host", host); err != nil {
			return nil, err
		}
		if _, err := gsettings("set", gsettingsKey+"."+scheme, "port", port); err != nil {
			return nil, err
		}
	}
	// Older GNOME has no such keys; the three schemes were set one by one above.
	_, _ = gsettings("set", gsettingsKey, "use-same-proxy", "true")
	_, _ = gsettings("set", gsettingsKey, "ignore-hosts", "['localhost', '127.0.0.0/8', '::1', '192.168.0.0/16', '10.0.0.0/8']")
	if _, err := gsettings("set", gsettingsKey, "mode", "'manual'"); err != nil {
		return nil, err
	}
	return func() {
		mode := "'none'"
		if strings.Contains(previous, "'auto'") {
			mode = "'auto'"
		}
		_, _ = gsettings("set", gsettingsKey, "mode", mode)
	}, nil
}

func clearSystemProxy() error {
	_, err := gsettings("set", gsettingsKey, "mode", "'none'")
	return err
}

func systemProxySupported() bool {
	_, err := exec.LookPath("gsettings")
	return err == nil
}

func openBrowser(url string) error {
	return execCommand("xdg-open", url)
}

// execCommand starts a program without keeping this app on its output.
func execCommand(name string, args ...string) error {
	cmd := exec.Command(name, args...)
	if err := cmd.Start(); err != nil {
		return err
	}
	go cmd.Wait()
	return nil
}
