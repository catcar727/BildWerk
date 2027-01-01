# BildWerk: Arbeitsregeln für Claude

## Updates: nur noch über Google Play (seit 29.12.2026)

BildWerk (`de.hitzler.bildwerk`) ist zu Google Play umgezogen. Neue Versionen gehen in den **internen Test** und nicht mehr über GitHub.
Stand beim Umzug: 1.20 (101020).

**Nicht mehr machen**
- Keine neue Version über `latest.json`, `update/latest.json`, `apk/` oder GitHub-Releases verteilen. Die Fassung `direkt` ist bei 1.20 (21) eingefroren. Kein eigener Play-Workflow in diesem Repo: Der Zugang zu Google Play besteht nur im Repo Play-Upload.
- Keinen eigenen Updater und keine Berechtigungen `REQUEST_INSTALL_PACKAGES`, `SYSTEM_ALERT_WINDOW` oder `POST_NOTIFICATIONS` in die Play-Fassung einbauen. Das gilt auch, wenn in einem älteren Chat noch ein Quellcode mit Updater liegt.
- Nie in einen anderen Track als „Interner Test“ veröffentlichen. Die App soll nie öffentlich werden.

**Neue Version herausbringen**
1. `version.txt` erhöhen (`1.21` ergibt Versionscode 101021) und Neuigkeiten oben in `assets/app.js` ergänzen.
2. AAB bauen: `./build.sh play`. Die nötigen Variablen (Werkzeuge) stehen oben im Skript. Das AAB ist absichtlich **unsigniert**, ein Schlüssel oder das Laufwerk Z: wird nicht gebraucht.
3. Nicht mehr nachfragen: Chris hat am 30.12.2026 festgelegt, dass jede fertige Änderung ohne Rückfrage in den internen Test hochgeladen wird. Voraussetzung: Tests laufen durch. Danach Chris sagen, was hochgeladen wurde.
4. Im privaten Repo `catcar727/Play-Upload`: AAB nach `aab/` legen (altes AAB dieser App löschen), `freigaben/bildwerk.json` anpassen (`versionCode`, `name`, `notes`, `datei`, `sha256` und `"signieren": "bildwerk"`) und auf `main` bringen. Der Workflow `hochladen.yml` signiert das AAB und lädt es dann in den internen Test hoch.
5. Ergebnis des Workflows prüfen, erst dann als veröffentlicht melden.

Kein Schreibzugriff auf Play-Upload? Dann Chris das AAB mit Versionshinweisen geben und bitten, es im Claude-Projekt „Umzug Apps in PlayStore“ abzugeben. Dort wird es hochgeladen. Nicht auf GitHub-Updates ausweichen.

**Windows-Programm** (`windows/`): nicht umgezogen. Neue Versionen weiter über `latest-windows.json` und `exe/`. Es übernimmt beim Bauen die Oberfläche aus `assets/` und Java-Dateien aus `src/`, dort also immer beide Seiten bedenken.

**Repo öffentlich lassen**, wegen der Windows-Updates dauerhaft und solange Nutzer noch die alte Fassung haben: Umzugshinweis (`latest.json`, `update/latest.json`, `apk/`) lädt von hier.

Schlüssel und Passwörter nie in ein Repo legen und nie in Texte schreiben. Den Signaturschlüssel nicht ersetzen: Er ist bei Google Play als App-Signaturschlüssel hinterlegt.
