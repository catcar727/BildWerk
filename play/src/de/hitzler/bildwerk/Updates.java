package de.hitzler.bildwerk;

import java.util.List;

/** Play-Fassung: Updates kommen aus Google Play. Ohne die Brücke „U“ blendet die Oberfläche alles zum Selbst-Update aus. */
class Updates {
    static final String[][] PERMS = {};

    static void attach(MainActivity a) { }

    static boolean permOk(MainActivity a, String id) { return true; }

    static void askPerm(MainActivity a, String id) { }

    static void addPerms(MainActivity a, List<String> p) { }

    static void askRest(MainActivity a) { }
}
