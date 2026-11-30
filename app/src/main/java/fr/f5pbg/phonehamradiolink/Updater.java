package fr.f5pbg.phonehamradiolink;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Mise à jour par la dernière release GitHub du dépôt (API « releases/latest ») : recherche, téléchargement de l'APK,
 * installation par l'installeur d'Android (qui demande toujours une confirmation et refuse une signature différente).
 */
class Updater {
    static final String DEFAULT_URL = "https://api.github.com/repos/F5pbgLudovic/PhoneHamRadioLink/releases/latest";

    static class Info {
        String version, apkUrl, notes;
        long size;
    }

    interface Progress { void on(long done, long total); }

    /** Interroge la dernière release ; renvoie null si aucune (message dans err[0]). */
    static Info check(String url, String[] err) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(10000);
            c.setRequestProperty("User-Agent", "PhoneHamRadioLink");
            c.setRequestProperty("Accept", "application/vnd.github+json");
            int code = c.getResponseCode();
            if (code == 404) { err[0] = "aucune version publiée"; return null; }
            if (code != 200) { err[0] = "serveur : code " + code; return null; }
            StringBuilder sb = new StringBuilder();
            try (InputStream in = c.getInputStream()) {
                byte[] b = new byte[8192]; int n;
                while ((n = in.read(b)) > 0) sb.append(new String(b, 0, n, "UTF-8"));
            }
            JSONObject j = new JSONObject(sb.toString());
            Info i = new Info();
            i.version = j.optString("tag_name", "").replaceFirst("^[vV]", "");
            i.notes = j.optString("body", "");
            JSONArray a = j.optJSONArray("assets");
            if (a != null) for (int k = 0; k < a.length(); k++) {
                JSONObject o = a.getJSONObject(k);
                if (o.optString("name", "").toLowerCase().endsWith(".apk")) { i.apkUrl = o.optString("browser_download_url", ""); i.size = o.optLong("size", 0); break; }
            }
            if (i.version.isEmpty() || i.apkUrl == null || i.apkUrl.isEmpty()) { err[0] = "release sans fichier APK"; return null; }
            return i;
        } catch (Exception e) {
            err[0] = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            return null;
        }
    }

    /** vrai si a est plus récente que b (comparaison numérique par segments : 1.10 > 1.9). */
    static boolean newer(String a, String b) {
        String[] x = a.split("[^0-9]+"), y = b.split("[^0-9]+");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            long p = i < x.length && !x[i].isEmpty() ? Long.parseLong(x[i]) : 0, q = i < y.length && !y[i].isEmpty() ? Long.parseLong(y[i]) : 0;
            if (p != q) return p > q;
        }
        return false;
    }

    static File download(Context ctx, Info info, Progress pr) throws Exception {
        File dir = ctx.getExternalFilesDir(null);
        if (dir == null) dir = ctx.getCacheDir();
        File f = new File(dir, "PhoneHamRadioLink-update.apk");
        HttpURLConnection c = (HttpURLConnection) new URL(info.apkUrl).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(15000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent", "PhoneHamRadioLink");
        if (c.getResponseCode() != 200) throw new Exception("téléchargement : code " + c.getResponseCode());
        long total = c.getContentLengthLong() > 0 ? c.getContentLengthLong() : info.size, done = 0;
        try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(f)) {
            byte[] b = new byte[16384]; int n;
            while ((n = in.read(b)) > 0) { out.write(b, 0, n); done += n; if (pr != null) pr.on(done, total); }
        }
        if (f.length() < 10000) throw new Exception("fichier téléchargé trop petit");
        return f;
    }

    /** Remet l'APK à l'installeur d'Android ; le résultat arrive à InstallReceiver. */
    static void install(Context ctx, File apk) throws Exception {
        PackageInstaller pi = ctx.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        int id = pi.createSession(sp);
        try (PackageInstaller.Session s = pi.openSession(id)) {
            try (OutputStream os = s.openWrite("update.apk", 0, apk.length()); InputStream is = new FileInputStream(apk)) {
                byte[] b = new byte[65536]; int n;
                while ((n = is.read(b)) > 0) os.write(b, 0, n);
                s.fsync(os);
            }
            Intent i = new Intent(ctx, InstallReceiver.class).setAction("fr.f5pbg.phonehamradiolink.INSTALL");
            int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            s.commit(PendingIntent.getBroadcast(ctx, id, i, fl).getIntentSender());
        }
    }
}
