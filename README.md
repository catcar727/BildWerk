# BildWerk

Eigene Android-App von Christian Hitzler zum Drucken von Fotos auf dem **Liene Photo Printer** (WLAN) – ohne Liene-App, ohne Konto, ohne Werbung, komplett auf Deutsch.

- Zwei Drucker: Liene Photo Printer (WLAN) und Liene Pearl N200 Pro (Bluetooth, seriell, unverschlüsselt)
- Verbindung per WLAN-Direkt (10.192.168.1:5556) oder im Heim-WLAN (mDNS `_hniot._tcp`)
- Foto wählen oder aus der Galerie teilen, Auto-Zuschnitt mit Gesichtserkennung, manuell verschieben/zoomen, Füllen oder ganzes Bild
- 81 gezeichnete Rahmen: Weihnachten (mit weichem Auslauf des Fotos), Elegant, Klassisch, Polaroid, Urlaub, Anlässe, Jahreszeiten, Lustig – Rahmentext in Schrift und Farbe anpassbar
- 5 Wetter-Rahmen: Wetter zum Aufnahmezeitpunkt (Ort & Zeit aus EXIF oder per Suche, Daten von Open-Meteo)
- Collagen: Hälften, 4/6/8/9 Felder, Kästchen + Rechteck u. a., je Feld ein Foto (verschieben, zoomen, beschriften), Hauptfoto als Hintergrund, Fuge in Breite und Farbe oder durchsichtig
- Text-Editor: beliebig viele Texte, 49 Schriften (OFL/Apache, u. a. weihnachtliche), 12 Farben, Schatten/Kontur/Banner, Drehung, Ziehen & Zoomen
- Teilen (WhatsApp, Mail …) oder in der Galerie speichern – ohne Drucker, in hoher Auflösung
- Formate 4×6" und 4×7", Kopien, Druckfortschritt (Gelb, Magenta, Cyan, Schutzschicht)
- Wartung: Druckkopf reinigen, weiterdrucken, Auftrag abbrechen
- Oberfläche als HTML/CSS/JS in einer WebView (`assets/`), Aufbau wie FunkStille/WetterWerk: Bild · Drucker · Feedback · Einstellungen, Begleiter „Polli“

## Verteilen
Neue Android-Versionen gehen nur noch über Google Play (interner Test, nie öffentlich). Ablauf: [CLAUDE.md](CLAUDE.md). Das Windows-Programm wird weiter über `latest-windows.json` und `exe/` verteilt ([windows/README.md](windows/README.md)).

## Zwei Android-Fassungen
Gleiche App-ID, gleicher Signaturschlüssel. Unterschiede stehen nur in `play/` und `direkt/`, die Oberfläche erkennt die Direkt-Fassung an der Brücke `U`.
- `play`: AAB für Google Play ohne eigenen Updater. Version in `version.txt`, Versionscode 100000 + Haupt × 1000 + Neben.
- `direkt`: APK mit eigenem Updater über `latest.json` und `apk/` (`update/latest.json` ist die Brücke für Version 1.8), bei 1.20 (21) eingefroren. Zeigt den Hinweis auf den Umzug (`umzug.js`, `Umzug.java`).

## Bauen
`./build.sh play` oder `./build.sh direkt`, ohne Gradle. Die nötigen Variablen stehen oben im Skript, das Ergebnis liegt in `build/`. Der Signaturschlüssel liegt nicht im Repo.
Der Workflow `umzugtest.yml` prüft im Emulator den Umstieg von 1.19 samt Druck auf einen nachgebauten Drucker (`tools/umzugtest`) und nimmt die Store-Bilder auf (`tools/store`).

Datenschutz: [DATENSCHUTZ.md](DATENSCHUTZ.md)

Private App – nicht verbunden mit Liene oder Hannto.
