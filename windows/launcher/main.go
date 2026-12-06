// BildWerk für Windows – Starter.
//
// Aufgaben:
//   - beim ersten Start sich selbst nach %LOCALAPPDATA%\BildWerk installieren und Verknüpfungen anlegen
//   - Java-Laufzeit + BildWerk-Kern aus der eingebetteten payload.zip entpacken
//   - den Kern (javaw) starten und die Oberfläche als Edge-App-Fenster öffnen
//   - „--serial COMx“: Brücke zwischen Bluetooth-COM-Anschluss (Pearl) und dem Kern (stdin/stdout)
//   - „--after-update“: nach einem Update die alte Version ersetzen
//
// Nur Go-Standardbibliothek, damit die Exe ohne Fremdpakete gebaut werden kann.
package main

import (
	"archive/zip"
	"bytes"
	_ "embed"
	"fmt"
	"io"
	"net"
	"net/http"
	"os"
	"os/exec"
	"path/filepath"
	"strconv"
	"strings"
	"syscall"
	"time"
	"unsafe"
)

//go:embed payload.zip
var payload []byte

//go:embed icon.ico
var icon []byte

var version = "1.0"

const createNoWindow = 0x08000000

var (
	kernel32          = syscall.NewLazyDLL("kernel32.dll")
	user32            = syscall.NewLazyDLL("user32.dll")
	procSetCommTO     = kernel32.NewProc("SetCommTimeouts")
	procBuildCommDCB  = kernel32.NewProc("BuildCommDCBW")
	procSetCommState  = kernel32.NewProc("SetCommState")
	procGetCommState  = kernel32.NewProc("GetCommState")
	procPurgeComm     = kernel32.NewProc("PurgeComm")
	procMessageBox    = user32.NewProc("MessageBoxW")
)

func msg(text string) {
	t, _ := syscall.UTF16PtrFromString(text)
	c, _ := syscall.UTF16PtrFromString("BildWerk")
	procMessageBox.Call(0, uintptr(unsafe.Pointer(t)), uintptr(unsafe.Pointer(c)), 0x40)
}

func base() string {
	d := os.Getenv("LOCALAPPDATA")
	if d == "" {
		d = filepath.Join(os.Getenv("USERPROFILE"), "AppData", "Local")
	}
	return filepath.Join(d, "BildWerk")
}

func main() {
	args := os.Args[1:]
	if len(args) >= 2 && args[0] == "--serial" {
		serial(args[1])
		return
	}
	afterUpdate := len(args) >= 1 && args[0] == "--after-update"
	if afterUpdate {
		waitOldStopped(20 * time.Second)
	}
	if err := install(); err != nil {
		msg("BildWerk konnte nicht eingerichtet werden:\n" + err.Error())
		return
	}
	run()
}

// ---------------------------------------------------------------- Installation

func install() error {
	b := base()
	if err := os.MkdirAll(b, 0o755); err != nil {
		return err
	}
	self, _ := os.Executable()
	stable := filepath.Join(b, "BildWerk.exe")
	if !strings.EqualFold(filepath.Clean(self), filepath.Clean(stable)) {
		if data, err := os.ReadFile(self); err == nil {
			_ = os.Remove(stable + ".alt")
			_ = os.Rename(stable, stable+".alt") // falls gesperrt: alte Datei beiseite
			if err := os.WriteFile(stable, data, 0o755); err != nil {
				return fmt.Errorf("Programm nicht kopierbar: %v", err)
			}
		}
	}
	_ = os.WriteFile(filepath.Join(b, "BildWerk.ico"), icon, 0o644)
	shortcuts(stable, filepath.Join(b, "BildWerk.ico"))
	return extract(filepath.Join(b, "app-"+version))
}

// Verknüpfungen auf dem Desktop und im Startmenü (über PowerShell/WScript.Shell).
func shortcuts(target, ico string) {
	desk := filepath.Join(os.Getenv("USERPROFILE"), "Desktop", "BildWerk.lnk")
	start := filepath.Join(os.Getenv("APPDATA"), "Microsoft", "Windows", "Start Menu", "Programs", "BildWerk.lnk")
	q := func(s string) string { return "'" + strings.ReplaceAll(s, "'", "''") + "'" }
	var sb strings.Builder
	sb.WriteString("$s=New-Object -ComObject WScript.Shell;")
	for _, l := range []string{desk, start} {
		sb.WriteString("$k=$s.CreateShortcut(" + q(l) + ");$k.TargetPath=" + q(target) + ";$k.IconLocation=" + q(ico) +
			";$k.WorkingDirectory=" + q(filepath.Dir(target)) + ";$k.Description='BildWerk – Fotos drucken';$k.Save();")
	}
	cmd := exec.Command("powershell", "-NoProfile", "-WindowStyle", "Hidden", "-Command", sb.String())
	cmd.SysProcAttr = &syscall.SysProcAttr{HideWindow: true, CreationFlags: createNoWindow}
	_ = cmd.Run()
}

func extract(dir string) error {
	if _, err := os.Stat(filepath.Join(dir, ".ok")); err == nil {
		return nil
	}
	_ = os.RemoveAll(dir)
	r, err := zip.NewReader(bytes.NewReader(payload), int64(len(payload)))
	if err != nil {
		return err
	}
	for _, f := range r.File {
		p := filepath.Join(dir, filepath.FromSlash(f.Name))
		if !strings.HasPrefix(p, filepath.Clean(dir)+string(os.PathSeparator)) {
			continue
		}
		if f.FileInfo().IsDir() {
			_ = os.MkdirAll(p, 0o755)
			continue
		}
		_ = os.MkdirAll(filepath.Dir(p), 0o755)
		rc, err := f.Open()
		if err != nil {
			return err
		}
		out, err := os.Create(p)
		if err != nil {
			rc.Close()
			return err
		}
		_, err = io.Copy(out, rc)
		out.Close()
		rc.Close()
		if err != nil {
			return err
		}
	}
	_ = os.WriteFile(filepath.Join(dir, ".ok"), []byte(version), 0o644)
	// alte Versionen aufräumen
	if es, err := os.ReadDir(base()); err == nil {
		for _, e := range es {
			if e.IsDir() && strings.HasPrefix(e.Name(), "app-") && e.Name() != "app-"+version {
				_ = os.RemoveAll(filepath.Join(base(), e.Name()))
			}
		}
	}
	return nil
}

// ---------------------------------------------------------------- Start

func ping(port int) bool {
	c := http.Client{Timeout: 700 * time.Millisecond}
	r, err := c.Get("http://127.0.0.1:" + strconv.Itoa(port) + "/ping")
	if err != nil {
		return false
	}
	r.Body.Close()
	return r.StatusCode == 200
}

func runningPort() int {
	b, err := os.ReadFile(filepath.Join(base(), "running.port"))
	if err != nil {
		return 0
	}
	p, _ := strconv.Atoi(strings.TrimSpace(string(b)))
	if p > 0 && ping(p) {
		return p
	}
	return 0
}

func waitOldStopped(max time.Duration) {
	end := time.Now().Add(max)
	for time.Now().Before(end) && runningPort() != 0 {
		time.Sleep(400 * time.Millisecond)
	}
	time.Sleep(500 * time.Millisecond)
}

func freePort() int {
	l, err := net.Listen("tcp", "127.0.0.1:0")
	if err != nil {
		return 47811
	}
	defer l.Close()
	return l.Addr().(*net.TCPAddr).Port
}

func run() {
	port := runningPort()
	if port == 0 {
		port = freePort()
		dir := filepath.Join(base(), "app-"+version)
		javaw := filepath.Join(dir, "runtime", "bin", "javaw.exe")
		stable := filepath.Join(base(), "BildWerk.exe")
		cmd := exec.Command(javaw, "-Xmx1536m", "-Dfile.encoding=UTF-8", "-Dsun.java2d.d3d=false",
			"-jar", filepath.Join(dir, "bildwerk.jar"), "--port", strconv.Itoa(port), "--launcher", stable)
		cmd.Dir = dir
		cmd.SysProcAttr = &syscall.SysProcAttr{HideWindow: true, CreationFlags: createNoWindow}
		if err := cmd.Start(); err != nil {
			msg("BildWerk konnte nicht gestartet werden:\n" + err.Error())
			return
		}
		ok := false
		for i := 0; i < 120; i++ {
			if ping(port) {
				ok = true
				break
			}
			time.Sleep(250 * time.Millisecond)
		}
		if !ok {
			msg("BildWerk startet nicht. Bitte noch einmal versuchen.")
			return
		}
		_ = os.WriteFile(filepath.Join(base(), "running.port"), []byte(strconv.Itoa(port)), 0o644)
	}
	openWindow("http://127.0.0.1:" + strconv.Itoa(port) + "/")
}

func openWindow(url string) {
	cands := []string{
		filepath.Join(os.Getenv("ProgramFiles(x86)"), "Microsoft", "Edge", "Application", "msedge.exe"),
		filepath.Join(os.Getenv("ProgramFiles"), "Microsoft", "Edge", "Application", "msedge.exe"),
		filepath.Join(os.Getenv("LOCALAPPDATA"), "Microsoft", "Edge", "Application", "msedge.exe"),
		filepath.Join(os.Getenv("ProgramFiles"), "Google", "Chrome", "Application", "chrome.exe"),
		filepath.Join(os.Getenv("ProgramFiles(x86)"), "Google", "Chrome", "Application", "chrome.exe"),
		filepath.Join(os.Getenv("LOCALAPPDATA"), "Google", "Chrome", "Application", "chrome.exe"),
	}
	for _, b := range cands {
		if _, err := os.Stat(b); err != nil {
			continue
		}
		cmd := exec.Command(b, "--app="+url, "--user-data-dir="+filepath.Join(base(), "fenster"),
			"--window-size=500,980", "--no-first-run", "--no-default-browser-check", "--disable-features=Translate,msEdgeTranslate")
		if cmd.Start() == nil {
			return
		}
	}
	// Kein Edge/Chrome: Standardbrowser
	cmd := exec.Command("rundll32", "url.dll,FileProtocolHandler", url)
	_ = cmd.Start()
}

// ---------------------------------------------------------------- COM-Brücke (Pearl über Bluetooth)

func serial(com string) {
	name := com
	if !strings.HasPrefix(name, `\\.\`) {
		name = `\\.\` + com
	}
	p, _ := syscall.UTF16PtrFromString(name)
	h, err := syscall.CreateFile(p, syscall.GENERIC_READ|syscall.GENERIC_WRITE, 0, nil, syscall.OPEN_EXISTING, 0, 0)
	if err != nil {
		os.Exit(2)
	}
	defer syscall.CloseHandle(h)
	// 115200 8N1 (für Bluetooth-Anschlüsse nicht entscheidend, schadet aber nicht)
	dcb := make([]byte, 28)
	*(*uint32)(unsafe.Pointer(&dcb[0])) = 28
	if r, _, _ := procGetCommState.Call(uintptr(h), uintptr(unsafe.Pointer(&dcb[0]))); r != 0 {
		def, _ := syscall.UTF16PtrFromString("baud=115200 parity=N data=8 stop=1")
		procBuildCommDCB.Call(uintptr(unsafe.Pointer(def)), uintptr(unsafe.Pointer(&dcb[0])))
		procSetCommState.Call(uintptr(h), uintptr(unsafe.Pointer(&dcb[0])))
	}
	// Lesen kehrt nach 40 ms zurück, damit Schreiben dazwischen drankommt
	to := [5]uint32{0, 0, 40, 0, 8000}
	procSetCommTO.Call(uintptr(h), uintptr(unsafe.Pointer(&to[0])))
	procPurgeComm.Call(uintptr(h), 0x0008|0x0004) // RX/TX leeren

	go func() {
		buf := make([]byte, 4096)
		for {
			var n uint32
			if err := syscall.ReadFile(h, buf, &n, nil); err != nil {
				os.Exit(1)
			}
			if n > 0 {
				if _, err := os.Stdout.Write(buf[:n]); err != nil {
					os.Exit(0)
				}
			}
		}
	}()
	go func() {
		buf := make([]byte, 4096)
		for {
			n, err := os.Stdin.Read(buf)
			for off := 0; off < n; {
				var w uint32
				if e := syscall.WriteFile(h, buf[off:n], &w, nil); e != nil {
					os.Exit(1)
				}
				off += int(w)
			}
			if err != nil {
				os.Exit(0)
			}
		}
	}()
	select {}
}
