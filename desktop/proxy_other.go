//go:build !windows && !linux

package main

import (
	"errors"
	"os/exec"
)

func systemProxyState() (bool, string) { return false, "" }
func setSystemProxy(string) (func(), error) {
	return nil, errors.New("the system proxy cannot be set on this system")
}
func clearSystemProxy() error    { return errors.New("the system proxy cannot be set on this system") }
func systemProxySupported() bool { return false }

func openBrowser(url string) error {
	return execCommand("open", url)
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
