//go:build windows

package main

// The system proxy on Windows: the one setting every browser and most programs follow. The values
// found there are kept and put back when the app stops, so a computer's own settings survive it.
// Uses the WinINET settings API that Windows 7 already has; no newer system call is made here.

import (
	"os"
	"os/exec"
	"strings"
	"syscall"

	"golang.org/x/sys/windows/registry"
)

const internetSettings = `Software\Microsoft\Windows\CurrentVersion\Internet Settings`

// systemProxyState reads what the computer has now.
func systemProxyState() (enabled bool, server string) {
	k, err := registry.OpenKey(registry.CURRENT_USER, internetSettings, registry.QUERY_VALUE)
	if err != nil {
		return false, ""
	}
	defer k.Close()
	v, _, _ := k.GetIntegerValue("ProxyEnable")
	s, _, _ := k.GetStringValue("ProxyServer")
	return v != 0, s
}

// setSystemProxy turns the system proxy on for addr and returns the function that puts the previous
// values back.
func setSystemProxy(addr string) (func(), error) {
	k, err := registry.OpenKey(registry.CURRENT_USER, internetSettings, registry.QUERY_VALUE|registry.SET_VALUE)
	if err != nil {
		return nil, err
	}
	prevEnable, _, _ := k.GetIntegerValue("ProxyEnable")
	prevServer, _, _ := k.GetStringValue("ProxyServer")
	prevOverride, _, _ := k.GetStringValue("ProxyOverride")
	if err := k.SetDWordValue("ProxyEnable", 1); err != nil {
		k.Close()
		return nil, err
	}
	_ = k.SetStringValue("ProxyServer", addr)
	if strings.TrimSpace(prevOverride) == "" {
		_ = k.SetStringValue("ProxyOverride", "<local>")
	}
	refreshProxy()
	return func() {
		_ = k.SetDWordValue("ProxyEnable", uint32(prevEnable))
		_ = k.SetStringValue("ProxyServer", prevServer)
		if strings.TrimSpace(prevOverride) == "" {
			_ = k.DeleteValue("ProxyOverride")
		} else {
			_ = k.SetStringValue("ProxyOverride", prevOverride)
		}
		refreshProxy()
		k.Close()
	}, nil
}

// clearSystemProxy turns the system proxy off, for a setting a stopped run left behind.
func clearSystemProxy() error {
	k, err := registry.OpenKey(registry.CURRENT_USER, internetSettings, registry.QUERY_VALUE|registry.SET_VALUE)
	if err != nil {
		return err
	}
	defer k.Close()
	if err := k.SetDWordValue("ProxyEnable", 0); err != nil {
		return err
	}
	refreshProxy()
	return nil
}

// refreshProxy tells the running programs that the settings changed, as the Settings app does.
func refreshProxy() {
	wininet := syscall.NewLazyDLL("wininet.dll")
	setOption := wininet.NewProc("InternetSetOptionW")
	const (
		optionSettingsChanged = 39
		optionRefresh         = 37
	)
	_, _, _ = setOption.Call(0, optionSettingsChanged, 0, 0)
	_, _, _ = setOption.Call(0, optionRefresh, 0, 0)
}

func systemProxySupported() bool { return true }

// openBrowser shows the app's screen in the browser the computer uses by default.
func openBrowser(url string) error {
	rundll32 := os.Getenv("SystemRoot") + `\System32\rundll32.exe`
	if _, err := os.Stat(rundll32); err != nil {
		rundll32 = "rundll32"
	}
	return execCommand(rundll32, "url.dll,FileProtocolHandler", url)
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
