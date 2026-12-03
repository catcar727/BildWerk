package de.hitzler.bildwerk;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/** Nach einem Update: Abfrage per Benachrichtigung „Jetzt öffnen?“. */
public class UpdateReceiver extends BroadcastReceiver {
    static final String CH = "updates";

    @Override public void onReceive(Context c, Intent i) {
        SharedPreferences sp = c.getSharedPreferences("bildwerk", Context.MODE_PRIVATE);
        if (!sp.getBoolean("openAfterUpdate", false)) return;
        sp.edit().putBoolean("openAfterUpdate", false).apply();
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        ensureChannel(nm);
        String v = "";
        try { v = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; } catch (Exception ignored) { }
        Intent open = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        // Mit „Über anderen Apps einblenden“ darf BildWerk sich direkt selbst öffnen
        if (android.provider.Settings.canDrawOverlays(c)) {
            try { c.startActivity(open); return; } catch (Exception ignored) { }
        }
        PendingIntent pi = PendingIntent.getActivity(c, 1, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(c, CH)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("BildWerk " + v + " ist installiert")
                .setContentText("Tippe hier, um BildWerk jetzt zu öffnen.")
                .setColor(0xFFE8B04B)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .addAction(new Notification.Action.Builder(null, "Jetzt öffnen", pi).build())
                .build();
        try { nm.notify(7, n); } catch (SecurityException ignored) { }
    }

    static void ensureChannel(NotificationManager nm) {
        if (nm.getNotificationChannel(CH) == null) {
            NotificationChannel ch = new NotificationChannel(CH, "Updates", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Hinweis nach einem BildWerk-Update");
            nm.createNotificationChannel(ch);
        }
    }
}
