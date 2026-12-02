package de.hitzler.bildwerk;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.widget.Toast;

/** Rückmeldung der Paket-Installation: Bestätigungsdialog öffnen bzw. Fehler zeigen. */
public class InstallReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        int st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm;
            if (android.os.Build.VERSION.SDK_INT >= 33) confirm = i.getParcelableExtra(Intent.EXTRA_INTENT, Intent.class);
            else confirm = i.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) {
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try { c.startActivity(confirm); } catch (Exception ignored) { }
            }
        } else if (st != PackageInstaller.STATUS_SUCCESS) {
            c.getSharedPreferences("bildwerk", Context.MODE_PRIVATE).edit().putBoolean("openAfterUpdate", false).apply();
            String m = i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
            Toast.makeText(c, "Update nicht installiert" + (m != null ? ": " + m : ""), Toast.LENGTH_LONG).show();
        }
    }
}
