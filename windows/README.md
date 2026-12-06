# BildWerk für Windows

Gleiche Oberfläche wie die Android-App (assets/), im Edge-App-Fenster.

- `core/` – Java-Kern: lokaler Server + Bridge (`Main.java`), Bild-Zusammensetzung (`DBild.java`),
  Java2D-Nachbau von `android.graphics` (`src/android/...`). Rahmen-, Text- und Druckercode wird beim
  Bauen aus `../src/de/hitzler/bildwerk/` übernommen (Rahmen, Weihnacht, Schriften, TextEbene, Wetter, PrinterLink, Texte).
- `launcher/` – Starter-Exe (Go, nur Standardbibliothek): installiert sich nach `%LOCALAPPDATA%\BildWerk`,
  legt Verknüpfungen an, entpackt Java-Laufzeit + Kern, startet `javaw` und öffnet Edge mit `--app`.
  `BildWerk.exe --serial COM5` ist die Brücke zum Pearl (Bluetooth-COM-Anschluss).
- `build-exe.sh` – baut `bildwerk-<version>-windows.exe` (Java-Laufzeit aus dem PyPI-Paket jdk4py).
- Updates: `latest-windows.json` im Repo-Hauptordner, Exe unter `exe/`.
