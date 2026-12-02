package de.hitzler.bildwerk;

/** Deutsche Texte für Druckerzustände und Fehlercodes. */
final class Texte {
    static String fehler(int c) {
        switch (c) {
            case 0: return "OK";
            case -5001: return "Befehl wird vom Drucker nicht unterstützt";
            case -5002: return "Ungültige Werte";
            case -5003: return "Daten zu lang";
            case -5004: return "Drucker hat zu wenig Speicher";
            case -6001: return "Einstellung nicht unterstützt";
            case -6002: return "Systemfehler im Drucker";
            case -6003: return "Bild konnte nicht gelesen werden";
            case -7001: return "Deckel ist offen";
            case -7002: return "Druckkopf zu heiß – kurz abkühlen lassen";
            case -7101: return "Kein Papier eingelegt";
            case -7102: return "Falsches Papier für dieses Format";
            case -7103: return "Papier wird nicht eingezogen";
            case -7104: return "Papierstau";
            case -7105: return "Papierlänge stimmt nicht";
            case -7106: return "Papierausgabe fehlgeschlagen";
            case -7107: return "Papierfehler";
            case -7108: return "Papierfach fehlt";
            case -7109: return "Reinigungsblatt fehlt";
            case -7201: return "Farbband ist aufgebraucht";
            case -7202: return "Farbband klemmt";
            case -7203: return "Kein Farbband eingelegt";
            case -7204: return "Farbband-Markierung nicht erkannt";
            case -7205: return "Farbbandfehler";
            case -7206: return "Falsches Farbband";
            case -7301: return "Hardwarefehler";
            case -7302: return "Druckkopf beschädigt (defekte Punkte)";
            case -7303: return "Walzeneinheit-Fehler";
            case -7304: return "Andruckwalzen-Fehler";
            case -8001: return "Auftrag nicht gefunden";
            case -8002: return "Warteschlange ist voll";
            case -8003: return "Warteschlange ist leer";
            case -8004: return "Bild ist zu groß";
            case -8005: return "Übertragungsfehler";
            case -8006: return "Akku zu schwach";
            default: return "Fehler " + c;
        }
    }

    static String auftrag(String s) {
        if (s == null) return "";
        switch (s) {
            case "waiting": return "Wartet …";
            case "downloading": return "Bild wird übertragen …";
            case "initlization": case "initBluetooth": return "Drucker bereitet vor …";
            case "home_feed": return "Papier wird eingezogen …";
            case "printing_Y": return "Druckt Gelb (1/4) …";
            case "printing_M": return "Druckt Magenta (2/4) …";
            case "printing_C": return "Druckt Cyan (3/4) …";
            case "printing_OC": return "Schutzschicht (4/4) …";
            case "cool_down": return "Kühlt ab …";
            case "finished": return "Fertig ✓";
            case "canceled": return "Abgebrochen";
            case "aborted": return "Abgebrochen (Fehler)";
            default: return s;
        }
    }

    static boolean fertig(String s) {
        return "finished".equals(s) || "canceled".equals(s) || "aborted".equals(s);
    }

    /** Papierformate je Drucker: {media-size-Code, Breite, Höhe} im Hochformat. */
    static final int[][][] FORMATE = {
            {{5012, 1200, 1800}, {5013, 1200, 2100}},   // Liene Photo Printer (WLAN)
            {{5011, 1040, 1560}, {5012, 1200, 2100}}    // Pearl N200 Pro (Bluetooth)
    };
    static final String[][] FORMAT_NAMEN = {
            {"4 × 6\" (10 × 15)", "4 × 7\" (10 × 18)"},
            {"2 × 3\" (5 × 7,6)", "4 × 7\" (10 × 18)"}
    };

    /** job-state des Pearl (IPP-Werte). */
    static String pearlAuftrag(int s) {
        switch (s) {
            case 3: return "Wartet …";
            case 4: return "Angehalten";
            case 5: return "Druckt …";
            case 6: return "Gestoppt – bitte Drucker prüfen";
            case 7: return "Abgebrochen (Fehler)";
            case 8: return "Abgebrochen";
            case 9: return "Fertig ✓";
            default: return "Status " + s;
        }
    }
}
