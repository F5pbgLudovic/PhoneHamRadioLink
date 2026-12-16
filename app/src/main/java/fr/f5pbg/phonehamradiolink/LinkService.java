package fr.f5pbg.phonehamradiolink;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

import java.util.Map;

/**
 * Service au premier plan : garde la liaison avec HamRadioLink et le son de réception quand l'écran s'éteint ou que l'appli passe
 * en arrière-plan (notification permanente avec un bouton Arrêter). La liaison (Net) est unique et vit en dehors de l'activité.
 */
public class LinkService extends Service {
    static final String ACTION_STOP = "fr.f5pbg.phonehamradiolink.STOP";
    static final String CHANNEL = "link";

    static Net net;
    static volatile Net.Listener target;           // l'activité, quand elle est visible
    static volatile String lastState = "";
    static volatile boolean lastConnected;
    static volatile Map<String, String> lastInfo;

    PowerManager.WakeLock wake;
    WifiManager.WifiLock wifi;

    /** Liaison unique ; les événements vont à l'activité visible, sinon ils sont seulement mémorisés. */
    static synchronized Net get(final Context ctx) {
        if (net == null) {
            final android.content.SharedPreferences prefs = ctx.getApplicationContext().getSharedPreferences("remote", Context.MODE_PRIVATE);
            net = new Net(new Net.Listener() {
                @Override public boolean onTrust(String fp) { Net.Listener t = target; return t != null && t.onTrust(fp); }
                @Override public String getFp(String key) { return prefs.getString(key, ""); }
                @Override public void setFp(String key, String fp) { prefs.edit().putString(key, fp).apply(); }
                @Override public void onState(String s, boolean c) { lastState = s; lastConnected = c; Net.Listener t = target; if (t != null) t.onState(s, c); }
                @Override public void onFrame(Bitmap b) { Net.Listener t = target; if (t != null) t.onFrame(b); }
                @Override public void onInfo(Map<String, String> m) { lastInfo = m; Net.Listener t = target; if (t != null) t.onInfo(m); }
                @Override public void onMenu(String[] l, boolean[] c, boolean[] e) { Net.Listener t = target; if (t != null) t.onMenu(l, c, e); }
                @Override public void onError(String s) { Net.Listener t = target; if (t != null) t.onError(s); }
                @Override public void onWinList(String s) { Net.Listener t = target; if (t != null) t.onWinList(s); }
                @Override public void onWin(String id, Bitmap b) { Net.Listener t = target; if (t != null) t.onWin(id, b); }
                @Override public void onWinGone(String id) { Net.Listener t = target; if (t != null) t.onWinGone(id); }
                @Override public void onKeyed(boolean k) { Net.Listener t = target; if (t != null) t.onKeyed(k); }
            });
        }
        return net;
    }

    static void begin(Context c) {
        Intent i = new Intent(c, LinkService.class);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
    }

    static void end(Context c) { c.stopService(new Intent(c, LinkService.class)); }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            if (net != null) net.stop();
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Liaison HamRadioLink", NotificationManager.IMPORTANCE_LOW));
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop = PendingIntent.getService(this, 1, new Intent(this, LinkService.class).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("PhoneHamRadioLink")
                .setContentText("Écoute du poste en cours")
                .setContentIntent(open)
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, "Arrêter", stop).build())
                .build();
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        else startForeground(1, n);
        if (wake == null) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "phonehamradiolink:link");
            wake.acquire();
        }
        if (wifi == null) {
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
            wifi = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "phonehamradiolink:wifi");
            wifi.acquire();
        }
        return START_NOT_STICKY;
    }

    @Override public void onDestroy() {
        try { if (wake != null && wake.isHeld()) wake.release(); } catch (Exception e) { }
        try { if (wifi != null && wifi.isHeld()) wifi.release(); } catch (Exception e) { }
        wake = null; wifi = null;
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
