// Ghand Sheckan for desktop computers: one file with the core built in. It runs a local proxy
// every program on the computer can use, optionally makes it the system proxy, and shows its
// screen, the app's own design, in the browser. Nothing is installed; the settings live in one
// file next to the user's other settings.
package main

import (
	"bufio"
	"context"
	"embed"
	"encoding/json"
	"errors"
	"flag"
	"fmt"
	"io"
	"net"
	"net/http"
	"net/url"
	"os"
	"os/signal"
	"path/filepath"
	"runtime"
	"strconv"
	"strings"
	"sync"
	"time"
)

const version = "1.0"

//go:embed web/index.html
var web embed.FS

type settings struct {
	Port        int  `json:"port"`
	LAN         bool `json:"lan"`
	SystemProxy bool `json:"systemProxy"`
	AutoConnect bool `json:"autoConnect"`
	AutoUpdate  bool `json:"autoUpdate"`
}

type config struct {
	Settings      settings `json:"settings"`
	Subscriptions []string `json:"subscriptions"`
	Servers       []server `json:"servers"`
	Selected      string   `json:"selected"`
}

type app struct {
	mu           sync.Mutex
	cfg          config
	cfgPath      string
	tun          *tunnel
	lastUp       int64
	lastDown     int64
	lastSample   time.Time
	upBps        int64
	downBps      int64
	restoreProxy func()
	testing      bool
	testCancel   context.CancelFunc
}

func defaultConfig() config {
	return config{Settings: settings{Port: 10808, SystemProxy: true, AutoConnect: true, AutoUpdate: true}}
}

func configPath() string {
	if runtime.GOOS == "windows" {
		base := os.Getenv("APPDATA")
		if base == "" {
			base = "."
		}
		return filepath.Join(base, "GhandSheckan", "config.json")
	}
	base, err := os.UserConfigDir()
	if err != nil {
		base = "."
	}
	return filepath.Join(base, "ghandsheckan", "config.json")
}

func loadConfig(path string) config {
	cfg := defaultConfig()
	raw, err := os.ReadFile(path)
	if err == nil {
		_ = json.Unmarshal(raw, &cfg)
	}
	if cfg.Settings.Port == 0 {
		cfg.Settings.Port = 10808
	}
	return cfg
}

func (a *app) saveLocked() {
	raw, err := json.MarshalIndent(a.cfg, "", "  ")
	if err != nil {
		return
	}
	_ = os.MkdirAll(filepath.Dir(a.cfgPath), 0o700)
	_ = os.WriteFile(a.cfgPath, raw, 0o600)
}

func (a *app) proxyAddr() string { return "127.0.0.1:" + strconv.Itoa(a.cfg.Settings.Port) }

// connect starts the proxy through the selected server, or the first one when none is selected.
func (a *app) connect() error {
	a.mu.Lock()
	defer a.mu.Unlock()
	return a.connectLocked()
}

func (a *app) connectLocked() error {
	if a.tun != nil {
		return nil
	}
	if len(a.cfg.Servers) == 0 {
		return errors.New("no server yet: add a subscription or a link first")
	}
	selected := a.findServer(a.cfg.Selected)
	if selected == nil {
		selected = &a.cfg.Servers[0]
		a.cfg.Selected = selected.ID
	}
	ob, _, err := parseLink(selected.Link)
	if err != nil {
		return fmt.Errorf("the selected server's link could not be read: %w", err)
	}
	t, err := startTunnel(ob, a.cfg.Settings.Port, a.cfg.Settings.LAN)
	if err != nil {
		return err
	}
	a.tun = t
	a.lastUp, a.lastDown, a.lastSample = 0, 0, time.Now()
	a.upBps, a.downBps = 0, 0
	if a.cfg.Settings.SystemProxy {
		restore, err := setSystemProxy(a.proxyAddr())
		if err == nil {
			a.restoreProxy = restore
		}
	}
	a.saveLocked()
	return nil
}

// disconnect stops the proxy and puts the system proxy back as it was.
func (a *app) disconnect() {
	a.mu.Lock()
	defer a.mu.Unlock()
	a.tun.stop()
	a.tun = nil
	a.upBps, a.downBps = 0, 0
	if a.restoreProxy != nil {
		a.restoreProxy()
		a.restoreProxy = nil
	}
}

func (a *app) findServer(id string) *server {
	for i := range a.cfg.Servers {
		if a.cfg.Servers[i].ID == id {
			return &a.cfg.Servers[i]
		}
	}
	return nil
}

func (a *app) running() bool {
	a.mu.Lock()
	defer a.mu.Unlock()
	return a.tun != nil
}

// sample updates the speeds once a second while the proxy runs.
func (a *app) sample() {
	a.mu.Lock()
	defer a.mu.Unlock()
	if a.tun == nil {
		return
	}
	now := time.Now()
	up, down, upBps, downBps := a.tun.speeds(a.lastUp, a.lastDown, now.Sub(a.lastSample))
	a.lastUp, a.lastDown, a.lastSample = up, down, now
	a.upBps, a.downBps = upBps, downBps
}

// smartConnect tests the servers for their real delay, picks the fastest that answered and connects.
func (a *app) smartConnect() error {
	list := a.serversCopy()
	if len(list) == 0 {
		return errors.New("no server yet: add a subscription or a link first")
	}
	_, cancel := context.WithCancel(context.Background())
	a.mu.Lock()
	a.testing, a.testCancel = true, cancel
	a.mu.Unlock()
	best := testServers(list, func(id string, delay int64) {
		a.mu.Lock()
		if s := a.findServer(id); s != nil {
			s.DelayMs = delay
		}
		a.mu.Unlock()
	})
	a.mu.Lock()
	a.testing, a.testCancel = false, nil
	if best != nil {
		a.cfg.Selected = best.ID
	}
	a.saveLocked()
	a.mu.Unlock()
	return a.connect()
}

func (a *app) serversCopy() []server {
	a.mu.Lock()
	defer a.mu.Unlock()
	out := make([]server, len(a.cfg.Servers))
	copy(out, a.cfg.Servers)
	return out
}

// testAll measures every server in the background; the screen reads the delays as they arrive.
func (a *app) testAll() {
	list := a.serversCopy()
	if len(list) == 0 {
		return
	}
	_, cancel := context.WithCancel(context.Background())
	a.mu.Lock()
	if a.testing {
		a.mu.Unlock()
		cancel()
		return
	}
	a.testing, a.testCancel = true, cancel
	a.mu.Unlock()
	go func() {
		testServers(list, func(id string, delay int64) {
			a.mu.Lock()
			if s := a.findServer(id); s != nil {
				s.DelayMs = delay
			}
			a.mu.Unlock()
		})
		a.mu.Lock()
		a.testing, a.testCancel = false, nil
		a.saveLocked()
		a.mu.Unlock()
	}()
}

// addSubscription fetches a subscription and replaces its servers, keeping the delays of the
// links that did not change.
func (a *app) addSubscription(raw string) (int, error) {
	u := strings.TrimSpace(raw)
	if _, err := url.Parse(u); err != nil || !strings.Contains(u, "://") {
		return 0, errors.New("that is not a link")
	}
	body, err := fetchSubscription(u)
	if err != nil {
		return 0, fmt.Errorf("the subscription could not be downloaded: %w", err)
	}
	return a.storeSubscription(u, body)
}

func (a *app) storeSubscription(sub string, body []byte) (int, error) {
	links := parseSubscription(body)
	if len(links) == 0 {
		return 0, errors.New("the subscription holds no server links")
	}
	a.mu.Lock()
	defer a.mu.Unlock()
	if !contains(a.cfg.Subscriptions, sub) {
		a.cfg.Subscriptions = append(a.cfg.Subscriptions, sub)
	}
	delays := map[string]int64{}
	for _, s := range a.cfg.Servers {
		delays[s.ID] = s.DelayMs
	}
	kept := make([]server, 0, len(a.cfg.Servers))
	for _, s := range a.cfg.Servers {
		if s.Sub != sub {
			kept = append(kept, s)
		}
	}
	added := 0
	seen := map[string]bool{}
	for _, link := range links {
		ob, kind, err := parseLink(link)
		if err != nil || ob == nil {
			continue
		}
		id := serverID(link)
		if seen[id] {
			continue
		}
		seen[id] = true
		name := ""
		if u, err := url.Parse(link); err == nil {
			name = nameOf(u, kind)
		}
		kept = append(kept, server{ID: id, Name: name, Link: link, Kind: kind, Sub: sub, DelayMs: delays[id]})
		added++
	}
	if added == 0 {
		return 0, errors.New("the subscription holds no links this app can read (vless, vmess, trojan, ss)")
	}
	a.cfg.Servers = kept
	if a.findServer(a.cfg.Selected) == nil {
		a.cfg.Selected = ""
	}
	a.saveLocked()
	return added, nil
}

// refreshSubscriptions updates every subscription; a network that refuses one costs the others nothing.
func (a *app) refreshSubscriptions() {
	for _, sub := range a.subscriptions() {
		if body, err := fetchSubscription(sub); err == nil {
			_, _ = a.storeSubscription(sub, body)
		}
	}
}

func (a *app) subscriptions() []string {
	a.mu.Lock()
	defer a.mu.Unlock()
	return append([]string(nil), a.cfg.Subscriptions...)
}

// addLink stores one share link typed or pasted by hand.
func (a *app) addLink(link string) error {
	ob, kind, err := parseLink(link)
	if err != nil || ob == nil {
		return errors.New("that link could not be read; vless, vmess, trojan and ss links work")
	}
	a.mu.Lock()
	defer a.mu.Unlock()
	id := serverID(strings.TrimSpace(link))
	if a.findServer(id) != nil {
		return nil
	}
	name := kind
	if u, err := url.Parse(strings.TrimSpace(link)); err == nil {
		name = nameOf(u, kind)
	}
	a.cfg.Servers = append(a.cfg.Servers, server{ID: id, Name: name, Link: strings.TrimSpace(link), Kind: kind})
	a.saveLocked()
	return nil
}

// removeServer takes a server out of the list.
func (a *app) removeServer(id string) {
	a.mu.Lock()
	defer a.mu.Unlock()
	kept := a.cfg.Servers[:0:0]
	for _, s := range a.cfg.Servers {
		if s.ID != id {
			kept = append(kept, s)
		}
	}
	a.cfg.Servers = kept
	if a.cfg.Selected == id {
		a.cfg.Selected = ""
	}
	a.saveLocked()
}

// fetchSubscription downloads a subscription, at most ten seconds, directly or through the proxy.
func fetchSubscription(sub string) ([]byte, error) {
	client := &http.Client{Timeout: 10 * time.Second}
	req, _ := http.NewRequest(http.MethodGet, sub, nil)
	req.Header.Set("User-Agent", "GhandSheckan/"+version)
	resp, err := client.Do(req)
	if err != nil {
		if a := runningApp; a != nil && a.running() {
			through := &http.Client{
				Timeout:   10 * time.Second,
				Transport: &http.Transport{Proxy: http.ProxyURL(&url.URL{Scheme: "http", Host: a.proxyAddr()})},
			}
			resp, err = through.Do(req)
		}
	}
	if err != nil {
		return nil, err
	}
	defer resp.Body.Close()
	if resp.StatusCode >= 400 {
		return nil, fmt.Errorf("HTTP %d", resp.StatusCode)
	}
	return io.ReadAll(io.LimitReader(resp.Body, 8<<20))
}

type stateView struct {
	Running              bool     `json:"running"`
	Testing              bool     `json:"testing"`
	Selected             string   `json:"selected"`
	Servers              []server `json:"servers"`
	UpBps                int64    `json:"upBps"`
	DownBps              int64    `json:"downBps"`
	PingMs               int64    `json:"pingMs"`
	SystemProxy          bool     `json:"systemProxy"`
	SystemProxySupported bool     `json:"systemProxySupported"`
	SystemProxyOn        bool     `json:"systemProxyOn"`
	Port                 int      `json:"port"`
	LAN                  bool     `json:"lan"`
	AutoConnect          bool     `json:"autoConnect"`
	AutoUpdate           bool     `json:"autoUpdate"`
	Subscriptions        []string `json:"subscriptions"`
	ProxyAddr            string   `json:"proxyAddr"`
	Version              string   `json:"version"`
	Platform             string   `json:"platform"`
	ConfigPath           string   `json:"configPath"`
}

func (a *app) view() stateView {
	a.mu.Lock()
	defer a.mu.Unlock()
	v := stateView{
		Running:              a.tun != nil,
		Testing:              a.testing,
		Selected:             a.cfg.Selected,
		Servers:              append([]server(nil), a.cfg.Servers...),
		UpBps:                a.upBps,
		DownBps:              a.downBps,
		SystemProxy:          a.cfg.Settings.SystemProxy,
		SystemProxySupported: systemProxySupported(),
		Port:                 a.cfg.Settings.Port,
		LAN:                  a.cfg.Settings.LAN,
		AutoConnect:          a.cfg.Settings.AutoConnect,
		AutoUpdate:           a.cfg.Settings.AutoUpdate,
		Subscriptions:        append([]string(nil), a.cfg.Subscriptions...),
		ProxyAddr:            a.proxyAddr(),
		Version:              version,
		Platform:             runtime.GOOS + "/" + runtime.GOARCH,
		ConfigPath:           a.cfgPath,
	}
	if s := a.findServer(a.cfg.Selected); s != nil {
		v.PingMs = s.DelayMs
	}
	v.SystemProxyOn, _ = systemProxyState()
	return v
}

func writeJSON(w http.ResponseWriter, status int, v any) {
	w.Header().Set("Content-Type", "application/json; charset=utf-8")
	w.WriteHeader(status)
	_ = json.NewEncoder(w).Encode(v)
}

func readJSON(r *http.Request, v any) error {
	body, err := io.ReadAll(io.LimitReader(r.Body, 1<<20))
	if err != nil {
		return err
	}
	return json.Unmarshal(body, v)
}

func (a *app) handleAPI(w http.ResponseWriter, r *http.Request) {
	path := strings.TrimPrefix(r.URL.Path, "/api/")
	switch {
	case path == "state" && r.Method == http.MethodGet:
		writeJSON(w, http.StatusOK, a.view())
	case path == "subs" && r.Method == http.MethodPost:
		var in struct {
			URL string `json:"url"`
		}
		if err := readJSON(r, &in); err != nil {
			writeJSON(w, http.StatusBadRequest, map[string]string{"error": "bad request"})
			return
		}
		n, err := a.addSubscription(in.URL)
		if err != nil {
			writeJSON(w, http.StatusBadRequest, map[string]string{"error": err.Error()})
			return
		}
		writeJSON(w, http.StatusOK, map[string]any{"added": n})
	case path == "subs/refresh" && r.Method == http.MethodPost:
		go a.refreshSubscriptions()
		writeJSON(w, http.StatusOK, map[string]bool{"ok": true})
	case path == "add" && r.Method == http.MethodPost:
		var in struct {
			Link string `json:"link"`
		}
		if err := readJSON(r, &in); err != nil || strings.TrimSpace(in.Link) == "" {
			writeJSON(w, http.StatusBadRequest, map[string]string{"error": "bad request"})
			return
		}
		if err := a.addLink(in.Link); err != nil {
			writeJSON(w, http.StatusBadRequest, map[string]string{"error": err.Error()})
			return
		}
		writeJSON(w, http.StatusOK, map[string]bool{"ok": true})
	case path == "remove" && r.Method == http.MethodPost:
		var in struct {
			ID string `json:"id"`
		}
		if readJSON(r, &in) == nil && in.ID != "" {
			a.removeServer(in.ID)
		}
		writeJSON(w, http.StatusOK, map[string]bool{"ok": true})
	case path == "select" && r.Method == http.MethodPost:
		var in struct {
			ID string `json:"id"`
		}
		if err := readJSON(r, &in); err != nil || a.findServer(in.ID) == nil {
			writeJSON(w, http.StatusBadRequest, map[string]string{"error": "unknown server"})
			return
		}
		wasRunning := a.running()
		if wasRunning {
			a.disconnect()
		}
		a.mu.Lock()
		a.cfg.Selected = in.ID
		a.saveLocked()
		a.mu.Unlock()
		if wasRunning {
			if err := a.connect(); err != nil {
				writeJSON(w, http.StatusInternalServerError, map[string]string{"error": err.Error()})
				return
			}
		}
		writeJSON(w, http.StatusOK, map[string]bool{"ok": true})
	case path == "connect" && r.Method == http.MethodPost:
		var err error
		if a.running() {
			a.disconnect()
		}
		err = a.smartConnect()
		if err != nil {
			writeJSON(w, http.StatusInternalServerError, map[string]string{"error": err.Error()})
			return
		}
		writeJSON(w, http.StatusOK, map[string]bool{"ok": true})
	case path == "disconnect" && r.Method == http.MethodPost:
		a.disconnect()
		writeJSON(w, http.StatusOK, map[string]bool{"ok": true})
	case path == "test" && r.Method == http.MethodPost:
		a.testAll()
		writeJSON(w, http.StatusOK, map[string]bool{"ok": true})
	case path == "settings" && r.Method == http.MethodPost:
		var in settings
		if err := readJSON(r, &in); err != nil {
			writeJSON(w, http.StatusBadRequest, map[string]string{"error": "bad request"})
			return
		}
		if in.Port < 1024 || in.Port > 65535 {
			writeJSON(w, http.StatusBadRequest, map[string]string{"error": "port must be between 1024 and 65535"})
			return
		}
		wasRunning := a.running()
		if wasRunning {
			a.disconnect()
		}
		a.mu.Lock()
		a.cfg.Settings = in
		a.saveLocked()
		a.mu.Unlock()
		if wasRunning {
			if err := a.connect(); err != nil {
				writeJSON(w, http.StatusInternalServerError, map[string]string{"error": err.Error()})
				return
			}
		}
		writeJSON(w, http.StatusOK, map[string]bool{"ok": true})
	case path == "proxy/clear" && r.Method == http.MethodPost:
		if err := clearSystemProxy(); err != nil {
			writeJSON(w, http.StatusInternalServerError, map[string]string{"error": err.Error()})
			return
		}
		writeJSON(w, http.StatusOK, map[string]bool{"ok": true})
	case path == "quit" && r.Method == http.MethodPost:
		writeJSON(w, http.StatusOK, map[string]bool{"ok": true})
		requestQuit()
	default:
		writeJSON(w, http.StatusNotFound, map[string]string{"error": "not found"})
	}
}

var (
	runningApp *app
	quitOnce   = make(chan struct{})
	quitSync   sync.Once
)

func requestQuit() { quitSync.Do(func() { close(quitOnce) }) }

func main() {
	cfgFile := flag.String("config", configPath(), "where the settings are kept")
	uiPort := flag.Int("ui-port", 17990, "the port the screen is shown on")
	noBrowser := flag.Bool("no-browser", false, "do not open the browser")
	flag.Parse()

	a := &app{cfg: loadConfig(*cfgFile), cfgPath: *cfgFile}
	runningApp = a

	// A run that was ended without its exit, by a restart of the computer, leaves the system proxy
	// pointing at this app; as nothing runs yet, it is turned off here.
	if enabled, server := systemProxyState(); enabled && server == a.proxyAddr() {
		_ = clearSystemProxy()
	}

	mux := http.NewServeMux()
	mux.HandleFunc("/api/", a.handleAPI)
	mux.HandleFunc("/", func(w http.ResponseWriter, r *http.Request) {
		if r.URL.Path != "/" {
			http.NotFound(w, r)
			return
		}
		page, _ := web.ReadFile("web/index.html")
		w.Header().Set("Content-Type", "text/html; charset=utf-8")
		w.Header().Set("Cache-Control", "no-store")
		_, _ = w.Write(page)
	})

	listener, err := net.Listen("tcp", "127.0.0.1:"+strconv.Itoa(*uiPort))
	if err != nil {
		listener, err = net.Listen("tcp", "127.0.0.1:0")
		if err != nil {
			fmt.Println("Ghand Sheckan could not open its screen:", err)
			os.Exit(1)
		}
	}
	uiURL := "http://" + listener.Addr().String() + "/"
	server := &http.Server{Handler: mux}

	fmt.Println("Ghand Sheckan", version, "for", runtime.GOOS, runtime.GOARCH)
	fmt.Println("Screen:", uiURL)
	fmt.Println("Settings:", a.cfgPath)
	fmt.Println("Press Enter to exit.")

	go func() { _ = server.Serve(listener) }()

	if a.cfg.Settings.AutoUpdate && len(a.subscriptions()) > 0 {
		go a.refreshSubscriptions()
	}
	if a.cfg.Settings.AutoConnect && len(a.serversCopy()) > 0 {
		go func() {
			if err := a.smartConnect(); err != nil {
				fmt.Println("Could not connect:", err)
			}
		}()
	}
	if !*noBrowser {
		if err := openBrowser(uiURL); err != nil {
			fmt.Println("Open this address in a browser:", uiURL)
		}
	}

	go func() {
		ticker := time.NewTicker(time.Second)
		defer ticker.Stop()
		for {
			select {
			case <-ticker.C:
				a.sample()
			case <-quitOnce:
				return
			}
		}
	}()

	signals := make(chan os.Signal, 2)
	signal.Notify(signals, os.Interrupt)
	stdin := make(chan struct{})
	go func() {
		_, _ = bufio.NewReader(os.Stdin).ReadString('\n')
		close(stdin)
	}()
	select {
	case <-signals:
	case <-stdin:
	case <-quitOnce:
	}
	requestQuit()
	a.disconnect()
	_ = server.Close()
	fmt.Println("Stopped; the system proxy is back as it was.")
}

func contains(list []string, v string) bool {
	for _, s := range list {
		if s == v {
			return true
		}
	}
	return false
}
