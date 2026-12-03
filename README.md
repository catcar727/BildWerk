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
- Updates: Die App liest beim Öffnen `latest.json` (Hauptordner) und lädt die APK aus `apk/` (Prüfung per Größe und SHA-256). `update/latest.json` ist nur die Brücke für Version 1.8.

Gebaut ohne Gradle mit `build.sh` (aapt2 → javac → d8 → apksigner). Der Signatur-Schlüssel liegt nicht im Repo.

Private App – nicht verbunden mit Liene oder Hannto.
