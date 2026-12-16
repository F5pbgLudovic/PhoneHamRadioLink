package fr.f5pbg.phonehamradiolink;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity implements Net.Listener {
    Net net;
    RemoteView view;
    Button btnRadio, btnSound, btnSet, btnPtt;
    TextView state;
    SharedPreferences sp;
    boolean sound = true, connected, keyed, hasPtt = true;
    final List<String[]> radios = new ArrayList<>();
    String curKey = "";
    AlertDialog menuDlg; boolean setOpen, locked; String radioName = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("remote", MODE_PRIVATE);
        sound = sp.getBoolean("sound", true);
        // réglage par lancement : am start -n ... -e host 192.168.1.20 --ei port 7820 -e pw motdepasse
        if (getIntent() != null && getIntent().hasExtra("host")) sp.edit().putString("user", getIntent().getStringExtra("user") == null ? "" : getIntent().getStringExtra("user")).putBoolean("tls", getIntent().getBooleanExtra("tls", false)).apply();
        if (getIntent() != null && getIntent().hasExtra("pttmode")) sp.edit().putInt("pttmode", getIntent().getIntExtra("pttmode", 0)).putInt("ptttimeout", getIntent().getIntExtra("ptttimeout", 300)).apply();
        if (getIntent() != null && getIntent().hasExtra("updurl")) sp.edit().putString("updurl", getIntent().getStringExtra("updurl")).apply();
        if (getIntent() != null && getIntent().hasExtra("host")) {
            sp.edit().remove("netmode").putString("host", getIntent().getStringExtra("host")).putInt("port", getIntent().getIntExtra("port", 7820))
                    .putString("pw", getIntent().getStringExtra("pw") == null ? "" : getIntent().getStringExtra("pw")).apply();
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        float d = getResources().getDisplayMetrics().density;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setBackgroundColor(Color.rgb(12, 15, 21));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setPadding((int) (4 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
        root.addView(bar, new LinearLayout.LayoutParams((int) (92 * d), ViewGroup.LayoutParams.MATCH_PARENT));

        btnRadio = mk("Poste", 14, Color.rgb(40, 50, 66));
        btnRadio.setOnClickListener(v -> { if (!locked) chooseRadio(); });
        btnRadio.setOnLongClickListener(v -> { if (locked) setLocked(false); else lockMenu(); return true; });
        bar.addView(btnRadio, lp(d, 0, 1f));
        btnSound = mk("", 14, Color.rgb(40, 50, 66));
        btnSound.setOnClickListener(v -> { if (locked) return; sound = !sound; sp.edit().putBoolean("sound", sound).apply(); net.setAudio(sound); if (sound) LinkService.begin(this); showSound(); });
        bar.addView(btnSound, lp(d, 0, 1f));
        btnSet = mk("Réglages", 12, Color.rgb(40, 50, 66));
        btnSet.setOnClickListener(v -> { if (!locked) settings(false); });
        bar.addView(btnSet, lp(d, 0, 1f));
        state = new TextView(this);
        state.setTextColor(Color.rgb(160, 175, 195));
        state.setTextSize(7);
        state.setGravity(Gravity.CENTER);
        bar.addView(state, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 0.5f));
        // sigle rond « marche / arrêt » : couper l'application (avec confirmation)
        View off = new View(this) {
            final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(android.graphics.Canvas c) {
                float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f - 2, cx = w / 2f, cy = h / 2f;
                p.setStyle(android.graphics.Paint.Style.FILL); p.setColor(Color.rgb(40, 50, 66)); c.drawCircle(cx, cy, r, p);
                p.setStyle(android.graphics.Paint.Style.STROKE); p.setColor(Color.rgb(255, 120, 100)); p.setStrokeWidth(r * 0.14f); p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                float q = r * 0.5f;
                c.drawArc(cx - q, cy - q, cx + q, cy + q, -60, 300, false, p);
                c.drawLine(cx, cy - q * 1.15f, cx, cy - q * 0.1f, p);
            }
        };
        off.setOnClickListener(v -> { new AlertDialog.Builder(this).setTitle("Couper l'application ?")
                .setPositiveButton("Couper", (dlg, w) -> quit()).setNegativeButton("Annuler", (dlg, w) -> immersive()).setOnCancelListener(dlg -> immersive()).show(); });
        LinearLayout.LayoutParams op = new LinearLayout.LayoutParams((int) (46 * d), (int) (46 * d));
        op.gravity = Gravity.CENTER_HORIZONTAL; op.setMargins(0, (int) (2 * d), 0, (int) (6 * d));
        bar.addView(off, op);
        btnPtt = mk(sp.getInt("pttmode", 0) == 2 ? "PTT\ndésactivé" : sp.getInt("pttmode", 0) == 1 ? "PTT\n1 clic" : "PTT\nmaintenir", 15, Color.rgb(150, 40, 30));
        btnPtt.setOnTouchListener((v, e) -> {
            if (locked && !sp.getBoolean("lockptt", false)) return true;
            if (sp.getInt("pttmode", 0) == 2) { if (e.getActionMasked() == MotionEvent.ACTION_DOWN) Toast.makeText(this, "PTT désactivé (Réglages > PTT / écran)", Toast.LENGTH_SHORT).show(); return true; }
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (!connected || !hasPtt) { Toast.makeText(this, "Pas de liaison ou poste sans PTT", Toast.LENGTH_SHORT).show(); return true; }
                    if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
                        return true;
                    }
                    v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                    if (sp.getInt("pttmode", 0) == 1) { togglePtt(); return true; }      // un clic = émission, un clic = réception
                    net.ptt(true);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (sp.getInt("pttmode", 0) == 1) return true;
                    net.ptt(false);
                    return true;
            }
            return true;
        });
        bar.addView(btnPtt, lp(d, 0, 2.2f));

        view = new RemoteView(this);
        root.addView(view, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        setContentView(root); rootL = root; barL = bar;

        net = LinkService.get(this);
        net.audioOn = sound;
        view.sender = (act, nx, ny, delta) -> net.touch(act, nx, ny, delta);
        view.longRight = sp.getBoolean("longpress", true);
        view.tapHook = (nx, ny) -> freqTap(nx, ny);
        if (getIntent() != null && getIntent().hasExtra("zoom")) view.setZoom(getIntent().getFloatExtra("zoom", 1f), getIntent().getFloatExtra("zcx", 0.5f), getIntent().getFloatExtra("zcy", 0.5f));
        if (getIntent() != null && getIntent().hasExtra("longright")) { view.longRight = getIntent().getBooleanExtra("longright", true); sp.edit().putBoolean("longpress", view.longRight).apply(); }
        if (getIntent() != null && getIntent().hasExtra("lockptt")) sp.edit().putBoolean("lockptt", getIntent().getBooleanExtra("lockptt", false)).apply();
        showSound();
        setLocked(sp.getBoolean("locked", false));
        immersive();
    }

    /** Verrou : plus aucun toucher n'agit (image, PTT, son, réglages ; la touche marche/arrêt reste active) ; seul un appui long sur la touche du poste le lève. */
    void setLocked(boolean l) {
        locked = l;
        sp.edit().putBoolean("locked", l).apply();
        view.locked = l;
        if (l && !sp.getBoolean("lockptt", false)) { stopPttLocal(); net.ptt(false); }
        applyLockUi();
        refreshRadioBtn();
        if (l) Toast.makeText(this, "Application verrouillée" + (sp.getBoolean("lockptt", false) ? " (PTT actif)" : "") + " : appui long sur la touche du poste pour déverrouiller", Toast.LENGTH_LONG).show();
    }

    /** Aspect des boutons selon le verrou (le PTT reste utilisable si l'option « verrou sauf PTT » est activée). */
    void applyLockUi() {
        float a = locked ? 0.4f : 1f;
        btnSound.setAlpha(a); btnSet.setAlpha(a);
        boolean pttOk = hasPtt && sp.getInt("pttmode", 0) != 2 && (!locked || sp.getBoolean("lockptt", false));
        btnPtt.setAlpha(pttOk ? 1f : 0.4f);
        view.setAlpha(locked ? 0.75f : 1f);
    }

    void refreshRadioBtn() {
        if (locked) {
            btnRadio.setText("VERROUILLÉ\nappui long");
            btnRadio.setTextSize(11);
            paint(btnRadio, Color.rgb(200, 120, 0));
        } else {
            btnRadio.setText(radioName.isEmpty() ? "Poste" : radioName.replace(" ", "\n"));
            btnRadio.setTextSize(radioName.length() > 10 ? 11 : 14);
            paint(btnRadio, Color.rgb(40, 50, 66));
        }
    }

    @Override public void onBackPressed() { if (!locked) super.onBackPressed(); }

    LinearLayout.LayoutParams lp(float d, int h, float w) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, h, w);
        p.setMargins(0, (int) (3 * d), 0, (int) (3 * d));
        return p;
    }

    Button mk(String t, int size, int color) {
        Button b = new Button(this);
        b.setText(t);
        b.setTextSize(size);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setPadding(2, 2, 2, 2);
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(10 * getResources().getDisplayMetrics().density);
        b.setBackground(g);
        return b;
    }

    void paint(Button b, int color) { ((GradientDrawable) b.getBackground()).setColor(color); }

    void showSound() {
        btnSound.setText(sound ? "Son\nactif" : "Son\ncoupé");
        paint(btnSound, sound ? Color.rgb(30, 110, 60) : Color.rgb(40, 50, 66));
    }

    void immersive() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) immersive(); }

    @Override protected void onResume() {
        super.onResume();
        String host = sp.getString("host", "");
        if (host.isEmpty() || sp.getString("pw", "").isEmpty()) { if (!setOpen) { setOpen = true; settings(true); } return; }
        LinkService.target = this;
        if (sound) LinkService.begin(this);
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 2);
        net.setAudio(sound);
        net.startIfNeeded(host, sp.getInt("port", 7820), sp.getString("user", ""), sp.getString("pw", ""), sp.getBoolean("tls", false));
        net.setVideo(true);
        autoUpdate(); finderH.removeCallbacks(finder); finderH.postDelayed(finder, 3000);
        onState(LinkService.lastState.isEmpty() ? "Connexion…" : LinkService.lastState, LinkService.lastConnected);
        if (LinkService.lastInfo != null) onInfo(LinkService.lastInfo);
    }

    @Override protected void onPause() {
        super.onPause(); finderH.removeCallbacks(finder);
        LinkService.target = null;
        stopPttLocal();
        net.ptt(false);                       // jamais d'émission avec l'écran éteint ou l'appli cachée
        if (sound && net.isRunning()) net.setVideo(false);      // le son continue (service au premier plan), plus d'image
        else { net.stop(); LinkService.end(this); }
    }

    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
        if (r.length > 0 && r[0] != PackageManager.PERMISSION_GRANTED) Toast.makeText(this, "Sans autorisation du micro, l'émission est impossible", Toast.LENGTH_LONG).show();
    }

    // ---------------------------------------------------------------- dialogues
    // ---------------------------------------------------------------- réglages : onglets « Cnx à HRlink » et « Mise à jour »
    Updater.Info foundUpdate;
    static boolean autoChecked;

    void settings(boolean first) {
        final float d = getResources().getDisplayMetrics().density;
        final int padh = (int) (16 * d);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        // onglets
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        final TextView t1 = tab("Cnx à HRlink"), t2 = tab("Mise à jour"), t3 = tab("PTT / écran");
        tabs.addView(t1, new LinearLayout.LayoutParams(0, (int) (44 * d), 1f));
        tabs.addView(t2, new LinearLayout.LayoutParams(0, (int) (44 * d), 1f));
        tabs.addView(t3, new LinearLayout.LayoutParams(0, (int) (44 * d), 1f));
        root.addView(tabs);

        // onglet 1 : connexion
        final LinearLayout cnx = new LinearLayout(this);
        cnx.setOrientation(LinearLayout.VERTICAL);
        cnx.setPadding(padh, (int) (8 * d), padh, 0);
        final EditText host = new EditText(this); host.setHint("Adresse du PC (ex. 192.168.1.20)"); host.setText(sp.getString("host", "")); host.setSingleLine();
        final EditText port = new EditText(this); port.setHint("Port"); port.setInputType(InputType.TYPE_CLASS_NUMBER); port.setText(String.valueOf(sp.getInt("port", 7820)));
        final EditText pw = new EditText(this); pw.setHint("Mot de passe"); pw.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD); pw.setText(sp.getString("pw", ""));
        final EditText user = new EditText(this); user.setHint("Identifiant (facultatif)"); user.setText(sp.getString("user", "")); user.setSingleLine();
        final android.widget.Switch tlsSw = new android.widget.Switch(this); tlsSw.setText("Liaison chiffrée (TLS) — Internet"); tlsSw.setChecked(sp.getBoolean("tls", false));
        final Button forget = new Button(this); forget.setText("Oublier le certificat mémorisé"); forget.setAllCaps(false);
        forget.setOnClickListener(v -> { sp.edit().remove("fp." + host.getText().toString().trim() + ":" + port.getText().toString().trim()).apply(); Toast.makeText(this, "Le certificat sera redemandé à la prochaine connexion chiffrée", Toast.LENGTH_LONG).show(); });
        // bouton réseau : LAN (local) ou WAN (Internet) ; adresse, port et TLS de chaque réseau restent en mémoire
        if (!sp.contains("netmode")) {
            String m0 = sp.getBoolean("tls", false) ? "wan" : "lan";
            sp.edit().putString("netmode", m0).putString(m0 + ".host", sp.getString("host", "")).putInt(m0 + ".port", sp.getInt("port", m0.equals("wan") ? 7822 : 7820)).putBoolean(m0 + ".tls", m0.equals("wan")).apply();
        }
        final String[] netMode = { sp.getString("netmode", "lan") };
        final Button netBtn = new Button(this); netBtn.setAllCaps(false);
        final Runnable loadNet = () -> {
            boolean w = netMode[0].equals("wan");
            host.setText(sp.getString(netMode[0] + ".host", "")); port.setText(String.valueOf(sp.getInt(netMode[0] + ".port", w ? 7822 : 7820))); tlsSw.setChecked(sp.getBoolean(netMode[0] + ".tls", w));
            netBtn.setText(w ? "Réseau WAN (internet)" : "Réseau LAN (local)"); netBtn.setBackgroundColor(w ? 0xFFFFDCAA : 0xFFBEE6BE);
        };
        final Runnable storeNet = () -> {
            int p0 = netMode[0].equals("wan") ? 7822 : 7820;
            try { p0 = Integer.parseInt(port.getText().toString().trim()); } catch (Exception e) { }
            sp.edit().putString(netMode[0] + ".host", host.getText().toString().trim()).putInt(netMode[0] + ".port", p0).putBoolean(netMode[0] + ".tls", tlsSw.isChecked()).apply();
        };
        netBtn.setOnClickListener(v -> { storeNet.run(); netMode[0] = netMode[0].equals("wan") ? "lan" : "wan"; loadNet.run(); });
        loadNet.run();
        final Button testBtn = new Button(this); testBtn.setText("Tester la connexion"); testBtn.setAllCaps(false);
        testBtn.setOnClickListener(v -> {
            int pt = tlsSw.isChecked() ? 7822 : 7820;
            try { pt = Integer.parseInt(port.getText().toString().trim()); } catch (Exception e) { }
            final String h = host.getText().toString().trim(), us = user.getText().toString().trim(), pwd = pw.getText().toString(); final int pp = pt; final boolean tl = tlsSw.isChecked();
            final TextView tv = new TextView(this); tv.setTextSize(13); tv.setPadding(40, 20, 40, 20); tv.setText("Test en cours…\n");
            final android.widget.ScrollView sv = new android.widget.ScrollView(this); sv.addView(tv);
            new AlertDialog.Builder(this).setTitle("Test de connexion — " + h + ":" + pp).setView(sv).setPositiveButton("Fermer", null).show();
            final String known = sp.getString("fp." + h + ":" + pp, "");
            new Thread(() -> Diag.run(h, pp, tl, us, pwd, known, line -> runOnUiThread(() -> tv.append(line + "\n")))).start();
        });
        final Button scanBtn = new Button(this); scanBtn.setText("Rechercher HamRadioLink"); scanBtn.setAllCaps(false);
        scanBtn.setOnClickListener(v -> {
            final java.util.concurrent.atomic.AtomicBoolean stop = new java.util.concurrent.atomic.AtomicBoolean(false);
            final TextView stv = new TextView(this); stv.setTextSize(13); stv.setPadding(40, 20, 40, 10); stv.setText("Recherche en cours…");
            final List<String> labels = new ArrayList<>(); final List<Object[]> hits = new ArrayList<>();
            final ArrayAdapter<String> ad = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels);
            final android.widget.ListView lv = new android.widget.ListView(this); lv.setAdapter(ad);
            final LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.addView(stv); box.addView(lv);
            final AlertDialog dd = new AlertDialog.Builder(this).setTitle("Rechercher HamRadioLink").setView(box).setNegativeButton("Fermer", null).setOnDismissListener(x -> stop.set(true)).show();
            lv.setOnItemClickListener((p, view, i, id) -> { Object[] h = hits.get(i); host.setText((String) h[0]); port.setText(String.valueOf(h[1])); tlsSw.setChecked((Boolean) h[2]); dd.dismiss(); });
            final String h0 = host.getText().toString().trim();
            new Thread(() -> {
                Diag.scan(h0, s -> runOnUiThread(() -> stv.setText(s)), stop, (hh, pp, tl) -> runOnUiThread(() -> { hits.add(new Object[]{hh, pp, tl}); labels.add(hh + ":" + pp + " — HamRadioLink (" + (tl ? "TLS" : "en clair") + ")"); ad.notifyDataSetChanged(); }));
                runOnUiThread(() -> stv.setText(hits.isEmpty() ? "Rien trouvé. Vérifiez que HamRadioLink est lancé, que la télécommande est activée (Serveur > Télécommande Android) et l'adresse." : "Recherche terminée : " + hits.size() + " trouvé(s). Touchez une ligne pour l'utiliser."));
            }).start();
        });
        final Button adbBtn = new Button(this); adbBtn.setText("Débogage sans fil (options développeur)"); adbBtn.setAllCaps(false);
        adbBtn.setOnClickListener(v -> {
            try { startActivity(new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)); }
            catch (Exception e) { try { startActivity(new android.content.Intent(android.provider.Settings.ACTION_SETTINGS)); } catch (Exception e2) { Toast.makeText(this, "Réglages Android introuvables", Toast.LENGTH_SHORT).show(); } }
        });
        cnx.addView(netBtn); cnx.addView(testBtn); cnx.addView(scanBtn); cnx.addView(adbBtn); cnx.addView(host); cnx.addView(port); cnx.addView(user); cnx.addView(pw); cnx.addView(tlsSw); cnx.addView(forget);
        TextView n = new TextView(this);
        n.setText("Dans HamRadioLink (1.36 ou plus pour Internet) : bouton Serveur > Télécommande Android (même port, identifiant et mot de passe). Par Internet : cochez TLS et utilisez le port TLS (7822).\n\nPhoneHamRadioLink " + versionName() + " @F5PBG 2026");
        n.setTextSize(12);
        cnx.addView(n);

        // onglet 2 : mise à jour
        final LinearLayout upd = new LinearLayout(this);
        upd.setOrientation(LinearLayout.VERTICAL);
        upd.setPadding(padh, (int) (8 * d), padh, 0);
        TextView ver = new TextView(this);
        ver.setText("Version installée : " + versionName());
        ver.setTextSize(15);
        upd.addView(ver);
        final android.widget.Switch auto = new android.widget.Switch(this);
        auto.setText("Mise à jour automatique");
        auto.setChecked(sp.getBoolean("autoupd", false));
        auto.setOnCheckedChangeListener((b, on) -> sp.edit().putBoolean("autoupd", on).apply());
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ap.setMargins(0, (int) (8 * d), 0, (int) (4 * d));
        upd.addView(auto, ap);
        TextView expl = new TextView(this);
        expl.setText("Automatique : au démarrage de l'appli (au plus toutes les 6 h), la nouvelle version est téléchargée puis Android demande de confirmer l'installation.");
        expl.setTextSize(11);
        upd.addView(expl);
        final Button search = new Button(this);
        search.setText("Rechercher");
        search.setAllCaps(false);
        final LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.addView(search, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        upd.addView(btns);
        final TextView status = new TextView(this);
        status.setTextSize(13);
        status.setPadding(0, (int) (4 * d), 0, 0);
        upd.addView(status);
        final android.widget.ProgressBar pb = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pb.setVisibility(View.GONE);
        upd.addView(pb);
        final Button install = new Button(this);
        install.setText("Installer");
        install.setAllCaps(false);
        install.setVisibility(View.GONE);
        btns.addView(install, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (foundUpdate != null && Updater.newer(foundUpdate.version, versionName())) {
            status.setText("Nouvelle version " + foundUpdate.version + " disponible");
            install.setVisibility(View.VISIBLE);
        }
        search.setOnClickListener(v -> {
            status.setText("Recherche en cours…");
            install.setVisibility(View.GONE);
            search.setEnabled(false);
            new Thread(() -> {
                String[] err = {""};
                Updater.Info i = Updater.check(updateUrl(), err);
                runOnUiThread(() -> {
                    search.setEnabled(true);
                    if (i == null) { status.setText("Recherche impossible : " + err[0]); return; }
                    sp.edit().putLong("lastchk", System.currentTimeMillis()).apply();
                    if (Updater.newer(i.version, versionName())) {
                        foundUpdate = i;
                        status.setText("Nouvelle version " + i.version + " disponible" + (i.size >= 1048576 ? " (" + (i.size / 104858) / 10.0 + " Mo)" : i.size > 0 ? " (" + (i.size / 1024) + " Ko)" : ""));
                        install.setVisibility(View.VISIBLE);
                    } else {
                        status.setText("Vous avez la dernière version (" + versionName() + ").");
                    }
                });
            }, "upd-check").start();
        });
        install.setOnClickListener(v -> {
            if (foundUpdate == null) return;
            install.setEnabled(false); search.setEnabled(false);
            pb.setVisibility(View.VISIBLE); pb.setMax(100); pb.setProgress(0);
            status.setText("Téléchargement…");
            downloadAndInstall(foundUpdate, (done, total) -> runOnUiThread(() -> { if (total > 0) pb.setProgress((int) (done * 100 / total)); status.setText("Téléchargement : " + (done / 1024) + " Ko" + (total > 0 ? " sur " + (total / 1024) + " Ko" : "")); }),
                    msg -> runOnUiThread(() -> { status.setText(msg); install.setEnabled(true); search.setEnabled(true); pb.setVisibility(View.GONE); }));
        });

        final android.widget.ScrollView sv = new android.widget.ScrollView(this);
        final android.widget.FrameLayout body = new android.widget.FrameLayout(this);
        // onglet 3 : comportement du bouton PTT
        final LinearLayout pttTab = new LinearLayout(this);
        pttTab.setOrientation(LinearLayout.VERTICAL);
        pttTab.setPadding(padh, (int) (8 * d), padh, 0);
        TextView pttHelp = new TextView(this);
        pttHelp.setText("Comportement du bouton PTT de la barre de gauche.");
        pttHelp.setTextSize(13);
        pttTab.addView(pttHelp);
        final android.widget.RadioGroup rg = new android.widget.RadioGroup(this);
        final android.widget.RadioButton rb0 = new android.widget.RadioButton(this), rb1 = new android.widget.RadioButton(this), rb2 = new android.widget.RadioButton(this);
        rb0.setText("Maintenir pour émettre (relâcher = réception)"); rb0.setId(View.generateViewId());
        rb1.setText("Un clic pour émettre, un clic pour recevoir"); rb1.setId(View.generateViewId());
        rb2.setText("PTT désactivé (écoute seule : le bouton ne fait rien)"); rb2.setId(View.generateViewId());
        rg.addView(rb0); rg.addView(rb1); rg.addView(rb2);
        rg.check(sp.getInt("pttmode", 0) == 2 ? rb2.getId() : sp.getInt("pttmode", 0) == 1 ? rb1.getId() : rb0.getId());
        pttTab.addView(rg);
        final TextView toLabel = new TextView(this);
        toLabel.setText("Délai de sécurité (retour automatique en réception) :");
        toLabel.setTextSize(13);
        pttTab.addView(toLabel);
        final android.widget.Spinner toSp = new android.widget.Spinner(this);
        final int[] secs = PTT_SECS;
        String[] lab = new String[secs.length];
        for (int i = 0; i < secs.length; i++) lab[i] = secs[i] < 60 ? secs[i] + " s" : (secs[i] / 60) + " min";
        toSp.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, lab));
        int cur = sp.getInt("ptttimeout", 300), sel = 4;
        for (int i = 0; i < secs.length; i++) if (secs[i] == cur) sel = i;
        toSp.setSelection(sel);
        pttTab.addView(toSp);
        final TextView toNote = new TextView(this);
        toNote.setText("Le délai ne s'applique qu'au mode « un clic » (jusqu'à 30 min). HamRadioLink a aussi son propre délai de sécurité (clic droit sur PTT) : le plus court des deux coupe l'émission.");
        toNote.setTextSize(11);
        pttTab.addView(toNote);
        final android.widget.Switch swRight = new android.widget.Switch(this);
        swRight.setText("Appui long = clic droit de HamRadioLink (verrouille un organe) ; sur une flèche d'accord : appui continu (HamRadioLink 1.47 ou plus)");
        swRight.setChecked(sp.getBoolean("longpress", true));
        swRight.setOnCheckedChangeListener((b, on) -> { sp.edit().putBoolean("longpress", on).apply(); view.longRight = on; });
        final android.widget.Switch swLock = new android.widget.Switch(this);
        swLock.setText("Le verrou laisse le PTT actif");
        swLock.setChecked(sp.getBoolean("lockptt", false));
        swLock.setOnCheckedChangeListener((b, on) -> { sp.edit().putBoolean("lockptt", on).apply(); applyLockUi(); });
        LinearLayout.LayoutParams swp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        swp.setMargins(0, (int) (10 * d), 0, 0);
        pttTab.addView(swRight, swp);
        pttTab.addView(swLock, swp);
        TextView zoomNote = new TextView(this);
        zoomNote.setText("Zoom : deux doigts qui s'écartent (jusqu'à ×5), puis un doigt pour déplacer la vue ; deux doigts qui glissent ensemble = molette.");
        zoomNote.setTextSize(11);
        pttTab.addView(zoomNote);
        final Runnable enableTo = () -> { boolean on = rb1.isChecked(); toSp.setEnabled(on); toSp.setAlpha(on ? 1f : 0.4f); toLabel.setAlpha(on ? 1f : 0.4f); };
        enableTo.run();
        rg.setOnCheckedChangeListener((g, id) -> { sp.edit().putInt("pttmode", id == rb2.getId() ? 2 : id == rb1.getId() ? 1 : 0).apply(); enableTo.run(); if (id != rb1.getId()) stopPttLocal(); if (id == rb2.getId()) net.ptt(false); refreshPttLabel(); applyLockUi(); });
        toSp.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> p, View v, int pos, long id) { sp.edit().putInt("ptttimeout", secs[pos]).apply(); }
            @Override public void onNothingSelected(android.widget.AdapterView<?> p) { }
        });
        body.addView(cnx);
        body.addView(upd);
        body.addView(pttTab);
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        final Runnable show1 = () -> { cnx.setVisibility(View.VISIBLE); upd.setVisibility(View.GONE); pttTab.setVisibility(View.GONE); selectTab(t1, t2, t3); };
        final Runnable show2 = () -> { cnx.setVisibility(View.GONE); upd.setVisibility(View.VISIBLE); pttTab.setVisibility(View.GONE); selectTab(t2, t1, t3); };
        final Runnable show3 = () -> { cnx.setVisibility(View.GONE); upd.setVisibility(View.GONE); pttTab.setVisibility(View.VISIBLE); selectTab(t3, t1, t2); };
        t1.setOnClickListener(v -> show1.run());
        t2.setOnClickListener(v -> show2.run());
        t3.setOnClickListener(v -> show3.run());
        show1.run();

        new AlertDialog.Builder(this).setTitle("Réglages").setView(root).setCancelable(!first)
                .setPositiveButton("Enregistrer", (dlg, w) -> {
                    int p = 7820;
                    try { p = Integer.parseInt(port.getText().toString().trim()); } catch (Exception e) { }
                    storeNet.run(); sp.edit().putString("netmode", netMode[0]).apply();
                    sp.edit().putString("host", host.getText().toString().trim()).putInt("port", p).putString("user", user.getText().toString().trim()).putString("pw", pw.getText().toString()).putBoolean("tls", tlsSw.isChecked()).apply();
                    net.start(host.getText().toString().trim(), p, user.getText().toString().trim(), pw.getText().toString(), tlsSw.isChecked()); net.setVideo(true);
                })
                .setNegativeButton("Fermer", null)
                .setOnDismissListener(dlg -> { setOpen = false; immersive(); }).show();
    }

    TextView tab(String t) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setGravity(Gravity.CENTER);
        v.setTextSize(15);
        return v;
    }

    void selectTab(TextView on, TextView... others) {
        on.setTextColor(Color.rgb(255, 179, 0)); on.setBackgroundColor(Color.rgb(50, 56, 70)); on.setTypeface(null, android.graphics.Typeface.BOLD);
        for (TextView off : others) { off.setTextColor(Color.rgb(170, 175, 185)); off.setBackgroundColor(Color.TRANSPARENT); off.setTypeface(null, android.graphics.Typeface.NORMAL); }
    }

    String versionName() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception e) { return "?"; }
    }

    String updateUrl() { return sp.getString("updurl", Updater.DEFAULT_URL); }

    /** Télécharge l'APK puis le remet à l'installeur d'Android (qui demande confirmation) ; done reçoit un message en cas d'échec. */
    void downloadAndInstall(Updater.Info info, Updater.Progress pr, java.util.function.Consumer<String> fail) {
        if (!getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(this, "Autorisez l'installation depuis cette appli, puis relancez la mise à jour", Toast.LENGTH_LONG).show();
            startActivity(new android.content.Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, android.net.Uri.parse("package:" + getPackageName())));
            fail.accept("Autorisation d'installer des applications à donner, puis réessayer");
            return;
        }
        new Thread(() -> {
            try {
                java.io.File apk = Updater.download(this, info, pr);
                Updater.install(this, apk);
                fail.accept("Installation lancée : confirmez dans la fenêtre d'Android");
            } catch (Exception e) {
                fail.accept("Échec : " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
            }
        }, "upd-dl").start();
    }

    /** Mise à jour automatique : au démarrage, au plus toutes les 6 h, jamais pendant le verrou ou une émission. */
    void autoUpdate() {
        if (autoChecked || !sp.getBoolean("autoupd", false) || locked) return;
        autoChecked = true;
        if (System.currentTimeMillis() - sp.getLong("lastchk", 0) < 6L * 3600 * 1000) return;
        new Thread(() -> {
            String[] err = {""};
            Updater.Info i = Updater.check(updateUrl(), err);
            if (i == null) return;
            sp.edit().putLong("lastchk", System.currentTimeMillis()).apply();
            if (!Updater.newer(i.version, versionName()) || keyed || locked) return;
            foundUpdate = i;
            runOnUiThread(() -> {
                Toast.makeText(this, "Mise à jour " + i.version + " : téléchargement…", Toast.LENGTH_LONG).show();
                downloadAndInstall(i, null, m -> runOnUiThread(() -> Toast.makeText(this, m, Toast.LENGTH_LONG).show()));
            });
        }, "upd-auto").start();
    }

    /** Appui long sur la touche du poste : verrouiller l'application (ou ouvrir les réglages). */
    void lockMenu() {
        new AlertDialog.Builder(this).setTitle("PhoneHamRadioLink")
                .setItems(new String[]{"Verrouiller l'application", "Réglages de connexion", "Annuler"}, (dlg, i) -> {
                    if (i == 0) setLocked(true);
                    else if (i == 1) settings(false);
                    else immersive();
                })
                .setOnCancelListener(dlg -> immersive()).show();
    }

    void quit() {
        net.ptt(false);
        net.stop();                 // liaison arrêtée : onPause ne garde alors pas le service
        LinkService.end(this);
        finishAndRemoveTask();
    }

    void chooseRadio() {
        if (radios.isEmpty()) { Toast.makeText(this, "Aucun poste ouvert dans HamRadioLink", Toast.LENGTH_SHORT).show(); return; }
        String[] names = new String[radios.size()];
        int cur = 0;
        for (int i = 0; i < names.length; i++) { names[i] = radios.get(i)[1]; if (radios.get(i)[0].equals(curKey)) cur = i; }
        new AlertDialog.Builder(this).setTitle("Poste").setSingleChoiceItems(names, cur, (dlg, i) -> { net.selectRadio(radios.get(i)[0]); dlg.dismiss(); immersive(); }).show();
    }

    // ---------------------------------------------------------------- recherche automatique sur le réseau local quand la liaison est perdue
    // plus de 15 s sans liaison (réseau « LAN », mot de passe non refusé) : ports 7820 à 7829 du réseau local, au plus toutes les 2 minutes ; un seul serveur trouvé = réglages mis à jour
    long offlineSince = 0, lastFind = 0; volatile boolean finding;
    final android.os.Handler finderH = new android.os.Handler(android.os.Looper.getMainLooper());
    final Runnable finder = new Runnable() { @Override public void run() { try { tickFind(); } catch (Exception e) { } finderH.postDelayed(this, 3000); } };

    void tickFind() {
        if (connected) { offlineSince = 0; return; }
        String h0 = sp.getString("host", "");
        if (finding || h0.isEmpty() || !net.run || net.fatal) return;
        if (!sp.getString("netmode", sp.getBoolean("tls", false) ? "wan" : "lan").equals("lan")) return;
        long now = System.currentTimeMillis();
        if (offlineSince == 0) { offlineSince = now; return; }
        if (now - offlineSince < 15000 || now - lastFind < 120000) return;
        finding = true; lastFind = now; final String cur = h0 + ":" + sp.getInt("port", 7820);
        new Thread(() -> {
            final List<Object[]> hits = Diag.lan(sp.getBoolean("tls", false));
            runOnUiThread(() -> {
                finding = false; if (connected) return;
                for (Object[] x : hits) if ((x[0] + ":" + x[1]).equals(cur)) return;      // le serveur actuel répond : le problème est ailleurs (mot de passe, TLS…)
                if (hits.size() == 1) {
                    String hh = (String) hits.get(0)[0]; int pp = (Integer) hits.get(0)[1]; boolean tl = (Boolean) hits.get(0)[2];
                    sp.edit().putString("host", hh).putInt("port", pp).putBoolean("tls", tl).putString("netmode", "lan").putString("lan.host", hh).putInt("lan.port", pp).putBoolean("lan.tls", tl).apply();
                    net.start(hh, pp, sp.getString("user", ""), sp.getString("pw", ""), tl); net.setVideo(true);
                    state.setText("HamRadioLink trouvé : " + hh + ":" + pp); state.setTextColor(Color.rgb(70, 224, 112));
                } else if (hits.size() > 1) { state.setText("Plusieurs HamRadioLink trouvés : Réglages > Rechercher"); state.setTextColor(Color.rgb(255, 180, 60)); }
            });
        }).start();
    }


    // ---------------------------------------------------------------- Net.Listener (appelé depuis les fils réseau)
    @Override public void onState(String s, boolean c) {
        runOnUiThread(() -> {
            connected = c;
            state.setText(c ? "● connecté" : s);
            state.setTextColor(c ? Color.rgb(70, 224, 112) : Color.rgb(255, 180, 60));
            if (!c) { view.setStatus(s); keyed = false; pttOn = false; pttHandler.removeCallbacks(pttTick); refreshPttLabel(); } else view.setOnline();
            if (!c) { winBase = false; winSkip.clear(); for (String id : new java.util.ArrayList<>(winDlgs.keySet())) closeWinDlg(id); }   // à la reconnexion, la 1re liste reçue sert de référence
        });
    }

    // ---------------------------------------------------------------- fenêtres annexes du PC (panneau des mémoires, ampli, journal…)
    // HamRadioLink envoie l'image de chaque fenêtre ouverte sur le PC ; celles déjà ouvertes à la connexion ne s'affichent pas d'office,
    // toute fenêtre qui s'ouvre ensuite s'affiche en plein écran ici (touchers renvoyés au PC). « Masquer » la cache sans la fermer sur le PC.
    final java.util.Map<String, RemoteView> winViews = new java.util.HashMap<>();
    final java.util.Map<String, android.app.Dialog> winDlgs = new java.util.HashMap<>();
    final java.util.Map<String, String> winTitles = new java.util.HashMap<>();
    final java.util.Set<String> winSkip = new java.util.HashSet<>();
    boolean winBase;

    @Override public void onWinList(String list) {
        runOnUiThread(() -> {
            for (String l : list.split("\n")) {
                int i = l.indexOf('\t'); String id = i >= 0 ? l.substring(0, i) : l; if (id.isEmpty()) continue;
                winTitles.put(id, i >= 0 ? l.substring(i + 1) : id);
                if (!winBase) winSkip.add(id);
            }
            winBase = true;
        });
    }

    @Override public void onWinGone(String id) { runOnUiThread(() -> { winSkip.remove(id); closeWinDlg(id); }); }

    void closeWinDlg(String id) {
        RemoteView v = winViews.remove(id); android.app.Dialog dl = winDlgs.remove(id);
        if (v != null) v.sender = null;
        if (dl != null) { try { dl.dismiss(); } catch (Exception e) { } immersive(); }
    }

    @Override public void onWin(String id, Bitmap b) {
        runOnUiThread(() -> {
            RemoteView v = winViews.get(id);
            if (v != null) { v.setFrame(b); return; }
            if (!winBase || locked || winSkip.contains(id)) return;
            v = new RemoteView(this); v.longRight = view.longRight; v.touch5 = view.touch5;
            v.sender = (act, nx, ny, dl) -> net.touchWin(id, act, nx, ny, dl);
            v.setFrame(b);
            float d = getResources().getDisplayMetrics().density;
            LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setBackgroundColor(Color.rgb(12, 15, 21));
            LinearLayout top = new LinearLayout(this); top.setOrientation(LinearLayout.HORIZONTAL); top.setGravity(android.view.Gravity.CENTER_VERTICAL);
            TextView tt = new TextView(this); String ti = winTitles.get(id); tt.setText(ti == null || ti.isEmpty() ? id : ti);
            tt.setTextColor(Color.rgb(200, 210, 225)); tt.setTextSize(15); tt.setSingleLine(true); tt.setPadding((int) (10 * d), 0, 0, 0);
            Button hide = new Button(this); hide.setText("Masquer"); hide.setAllCaps(false);
            Button close = new Button(this); close.setText("Fermer sur le PC"); close.setAllCaps(false);
            top.addView(tt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            top.addView(hide); top.addView(close);
            box.addView(top, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            box.addView(v, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            android.app.Dialog dlg = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
            dlg.setContentView(box); dlg.setCancelable(false);
            hide.setOnClickListener(x -> { winSkip.add(id); closeWinDlg(id); });
            close.setOnClickListener(x -> { winSkip.add(id); net.closeWin(id); closeWinDlg(id); });
            winViews.put(id, v); winDlgs.put(id, dlg);
            dlg.show();
        });
    }

    // face en vue smartphone (image plus haute que large) : l'écran passe en portrait, la barre de touches se place sous l'image ; face paysage : retour au paysage
    LinearLayout rootL, barL; boolean portraitUi;
    void applyPortrait(boolean portrait) {
        if (portrait == portraitUi || rootL == null || barL == null) return;
        portraitUi = portrait; float d = getResources().getDisplayMetrics().density;
        setRequestedOrientation(portrait ? android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT : android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        rootL.removeAllViews(); barL.setOrientation(portrait ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        for (int i = 0; i < barL.getChildCount(); i++) {
            View c = barL.getChildAt(i); ViewGroup.LayoutParams lp0 = c.getLayoutParams();
            if (!(lp0 instanceof LinearLayout.LayoutParams)) continue; LinearLayout.LayoutParams q = (LinearLayout.LayoutParams) lp0;
            if (c == btnPtt || c == btnRadio || c == btnSound || c == btnSet || c == state) {
                if (portrait) { q.width = 0; q.height = ViewGroup.LayoutParams.MATCH_PARENT; q.setMargins((int) (3 * d), 0, (int) (3 * d), 0); }
                else { q.width = ViewGroup.LayoutParams.MATCH_PARENT; q.height = 0; q.setMargins(0, (int) (3 * d), 0, (int) (3 * d)); }
                c.setLayoutParams(q);
            }
        }
        if (portrait) {
            rootL.setOrientation(LinearLayout.VERTICAL);
            rootL.addView(view, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            rootL.addView(barL, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (84 * d)));
        } else {
            rootL.setOrientation(LinearLayout.HORIZONTAL);
            rootL.addView(barL, new LinearLayout.LayoutParams((int) (92 * d), ViewGroup.LayoutParams.MATCH_PARENT));
            rootL.addView(view, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        }
        rootL.requestLayout();
    }

    @Override public void onFrame(Bitmap b) { runOnUiThread(() -> { applyPortrait(b.getHeight() > b.getWidth()); view.setFrame(b); }); }

    @Override public void onInfo(Map<String, String> m) {
        runOnUiThread(() -> {
            view.touch5 = "1".equals(m.get("touch5"));
            curKey = m.containsKey("key") ? m.get("key") : "";
            String name = m.containsKey("name") ? m.get("name") : "";
            radioName = name; refreshRadioBtn();
            hasPtt = "1".equals(m.get("ptt"));
            applyLockUi();
            radios.clear();
            String r = m.containsKey("radios") ? m.get("radios") : "";
            if (!r.isEmpty()) for (String it : r.split("\\|")) { int i = it.indexOf(':'); if (i > 0) radios.add(new String[]{it.substring(0, i), it.substring(i + 1)}); }
            if ("0".equals(m.get("connected"))) Toast.makeText(this, "Le poste n'est pas connecté dans HamRadioLink", Toast.LENGTH_SHORT).show();
        });
    }

    @Override public void onMenu(String[] labels, boolean[] checked, boolean[] enabled) {
        runOnUiThread(() -> {
            String[] shown = new String[labels.length];
            for (int i = 0; i < shown.length; i++) shown[i] = (checked[i] ? "✔ " : "") + labels[i];
            ArrayAdapter<String> ad = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, shown) {
                @Override public boolean isEnabled(int p) { return enabled[p]; }
                @Override public View getView(int p, View v, ViewGroup g) {
                    View x = super.getView(p, v, g);
                    ((TextView) x).setAlpha(enabled[p] ? 1f : 0.55f);
                    ((TextView) x).setTextSize(15);
                    return x;
                }
            };
            if (menuDlg != null) menuDlg.dismiss();
            boolean[] answered = {false};
            menuDlg = new AlertDialog.Builder(this).setAdapter(ad, (dlg, i) -> { answered[0] = true; net.pick(i); immersive(); })
                    .setOnDismissListener(dlg -> { if (!answered[0]) net.pick(-1); immersive(); }).show();
        });
    }

    @Override public void onError(String s) { runOnUiThread(() -> Toast.makeText(this, s, Toast.LENGTH_LONG).show()); }

    // ---------------------------------------------------------------- saisie d'une fréquence au clavier (entièrement dans l'application)
    // Un appui bref sur un afficheur de fréquence ouvre le clavier. HamRadioLink n'offre pas de commande « régler la fréquence » à distance, mais
    // son afficheur change de ±1 au chiffre visé à chaque cran de molette : l'application descend d'abord le chiffre des 10 MHz jusqu'à la butée basse
    // (30 kHz, valeur connue) puis remonte chiffre par chiffre jusqu'à la fréquence demandée. Valable pour les dispositions d'origine du FT-2000 et du FTdx10.
    static final class Disp {
        final String id; final float x, y, w, h;      // zone de l'afficheur, en unités de conception de HamRadioLink
        Disp(String id, float x, float y, float w, float h) { this.id = id; this.x = x; this.y = y; this.w = w; this.h = h; }
    }
    static final float DESIGN_W = 1860f, DESIGN_H = 862f, DESIGN_TOP = 118f;       // face avant : 1860 x 862 unités, 118 = hauteur de l'en-tête retranchée
    static final java.util.Map<String, Disp[]> DISPLAYS = new java.util.HashMap<>();
    static final java.util.Map<String, Long> MAX_HZ = new java.util.HashMap<>();
    static {
        DISPLAYS.put("ftdx10", new Disp[]{new Disp("fa", 244, 150, 640, 150), new Disp("fb", 894, 150, 336, 150)});
        DISPLAYS.put("ft2000", new Disp[]{new Disp("fa", 244, 150, 560, 150), new Disp("fb", 814, 150, 416, 150)});
        MAX_HZ.put("ftdx10", 75000000L);
        MAX_HZ.put("ft2000", 60000000L);
    }
    volatile boolean freqBusy;

    boolean freqTap(float nx, float ny) {
        Disp[] ds = DISPLAYS.get(curKey);
        if (ds == null || freqBusy || keyed || pttOn) return false;
        for (Disp d : ds) {
            float x0 = d.x / DESIGN_W, x1 = (d.x + d.w) / DESIGN_W, y0 = (d.y - DESIGN_TOP) / DESIGN_H, y1 = (d.y + d.h - DESIGN_TOP) / DESIGN_H;
            if (nx >= x0 && nx <= x1 && ny >= y0 && ny <= y1) { final Disp dd = d; runOnUiThread(() -> freqDialog(dd)); return true; }
        }
        return false;
    }

    /** MHz avec séparateur (14.074 ou 14,074) ; sans séparateur : 1 à 3 chiffres = MHz, 4 à 6 = kHz, 7 ou plus = Hz. Renvoie -1 si illisible. */
    static long parseFreq(String s) {
        try {
            s = s.trim().replace(',', '.').replace(" ", "");
            if (s.isEmpty() || s.equals(".")) return -1;
            if (s.contains(".")) return Math.round(Double.parseDouble(s) * 1e6);
            long v = Long.parseLong(s);
            if (s.length() <= 3) return v * 1000000L;
            if (s.length() <= 6) return v * 1000L;
            return v;
        } catch (NumberFormatException e) { return -1; }
    }

    static String grouped(long hz) { return String.format(java.util.Locale.FRANCE, "%,d", hz).replace('\u202f', ' '); }

    void freqDialog(final Disp d) {
        final float dp = getResources().getDisplayMetrics().density;
        final long max = MAX_HZ.containsKey(curKey) ? MAX_HZ.get(curKey) : 60000000L;
        final EditText et = new EditText(this);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        et.setSingleLine();
        et.setTextSize(26);
        et.setHint("ex. 7.100");
        et.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI | android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        final TextView prev = new TextView(this);
        prev.setTextSize(15);
        prev.setPadding(0, (int) (6 * dp), 0, 0);
        TextView help = new TextView(this);
        help.setText("MHz avec le point (14.074), ou kHz (14074), ou Hz (14074000).\nLe poste passe brièvement par 30 kHz avant d'arriver à la fréquence (quelques secondes ; FT-2000 et FTdx10).");
        help.setTextSize(11);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding((int) (20 * dp), (int) (10 * dp), (int) (20 * dp), 0);
        l.addView(et); l.addView(prev); l.addView(help);
        final android.text.TextWatcher tw = new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(android.text.Editable s) {
                long f = parseFreq(s.toString());
                prev.setText(f < 0 ? "" : f < 30000 || f > max ? "hors limites (30 kHz à " + grouped(max) + " Hz)" : "= " + grouped(f) + " Hz");
            }
        };
        et.addTextChangedListener(tw);
        final AlertDialog dlg = new AlertDialog.Builder(this).setTitle("Fréquence " + (d.id.equals("fa") ? "VFO A" : "VFO B"))
                .setView(l).setPositiveButton("Valider", null).setNegativeButton("Annuler", null)
                .setOnDismissListener(x -> immersive()).create();
        dlg.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        dlg.show();
        final Runnable ok = () -> {
            long f = parseFreq(et.getText().toString());
            if (f < 30000 || f > max) { Toast.makeText(this, "Fréquence hors limites", Toast.LENGTH_SHORT).show(); return; }
            dlg.dismiss();
            setFreq(d, f);
        };
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> ok.run());
        et.setOnEditorActionListener((v, a, ev) -> { ok.run(); return true; });
    }

    /** Centres des 8 chiffres de l'afficheur, en unités de conception (même calcul que l'afficheur de HamRadioLink). */
    static float[] digitCenters(Disp d) {
        float fsz = Math.min(0.60f * d.h, (d.w - 24f) / 5.1f), dw = fsz * 0.56f, dot = fsz * 0.30f, total = dw * 8 + dot * 2, x = d.w - total - 12f;
        if (x < 6f) x = 6f;
        float[] c = new float[8];
        for (int i = 0; i < 8; i++) { c[i] = x + dw / 2f; x += dw; if (i < 7 && (7 - i) % 3 == 0) x += dot; }
        return c;
    }

    void wheelDigit(Disp d, float[] c, int i, int dir) {
        net.touch(4, (d.x + c[i]) / DESIGN_W, (d.y + d.h * 0.59f - DESIGN_TOP) / DESIGN_H, dir * 120);
    }

    void setFreq(final Disp d, final long hz) {
        if (freqBusy) return;
        if (!connected) { Toast.makeText(this, "Pas de liaison", Toast.LENGTH_SHORT).show(); return; }
        freqBusy = true;
        Toast.makeText(this, "Réglage de la fréquence…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                float[] c = digitCenters(d);
                for (int k = 0; k < 9 && !keyed && !pttOn; k++) { wheelDigit(d, c, 0, -1); Thread.sleep(30); }      // butée basse : 30 kHz
                long rest = hz - 30000L, place = 10000000L;
                for (int i = 0; i < 8; i++, place /= 10) {
                    int n = (int) (rest / place); rest -= n * place;
                    for (int k = 0; k < n && !keyed && !pttOn; k++) { wheelDigit(d, c, i, +1); Thread.sleep(30); }
                }
            } catch (InterruptedException e) { }
            finally { freqBusy = false; }
        }, "freq").start();
    }
    // première connexion TLS : empreinte du certificat à comparer à celle de HamRadioLink
    @Override public boolean onTrust(String fp) {
        final java.util.concurrent.ArrayBlockingQueue<Boolean> q = new java.util.concurrent.ArrayBlockingQueue<>(1);
        final StringBuilder f = new StringBuilder();
        for (int i = 0; i < fp.length(); i += 2) { if (i > 0) f.append(i % 16 == 0 ? "\n" : ":"); f.append(fp, i, Math.min(i + 2, fp.length())); }
        runOnUiThread(() -> new AlertDialog.Builder(this).setTitle("Certificat du serveur")
                .setMessage("Première connexion chiffrée à " + sp.getString("host", "") + ".\n\nEmpreinte SHA-256 :\n" + f + "\n\nComparez-la à celle de HamRadioLink (Serveur > Télécommande Android), puis faites confiance.")
                .setCancelable(false)
                .setPositiveButton("Faire confiance", (d, w) -> q.offer(true))
                .setNegativeButton("Refuser", (d, w) -> q.offer(false)).show());
        try { Boolean b = q.poll(120, java.util.concurrent.TimeUnit.SECONDS); return b != null && b; } catch (InterruptedException e) { return false; }
    }
    @Override public String getFp(String key) { return ""; }
    @Override public void setFp(String key, String fp) { }

    // ---------------------------------------------------------------- PTT : maintenu ou « un clic » avec délai
    static final int[] PTT_SECS = {30, 60, 120, 180, 300, 600, 900, 1200, 1500, 1800};
    final android.os.Handler pttHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    boolean pttOn; long pttStart, lastPttTap;
    final Runnable pttTick = new Runnable() {
        @Override public void run() {
            if (!pttOn) return;
            int left = sp.getInt("ptttimeout", 300) - (int) ((android.os.SystemClock.elapsedRealtime() - pttStart) / 1000);
            if (left <= 0) { stopPttLocal(); Toast.makeText(MainActivity.this, "Fin du délai d'émission : retour en réception", Toast.LENGTH_LONG).show(); return; }
            refreshPttLabel();
            pttHandler.postDelayed(this, 1000);
        }
    };

    void togglePtt() {
        long now = android.os.SystemClock.elapsedRealtime();
        if (now - lastPttTap < 400) return;               // anti double-appui
        lastPttTap = now;
        if (pttOn) { stopPttLocal(); return; }
        pttOn = true; pttStart = now;
        net.ptt(true);
        pttHandler.removeCallbacks(pttTick); pttHandler.post(pttTick);
    }

    /** Remet l'appli en réception (fin du mode « un clic », délai écoulé, verrou, pause, liaison perdue). */
    void stopPttLocal() {
        boolean was = pttOn; pttOn = false;
        pttHandler.removeCallbacks(pttTick);
        if (was) net.ptt(false);
        refreshPttLabel();
    }

    String pttIdleLabel() { int m = sp.getInt("pttmode", 0); return m == 2 ? "PTT\ndésactivé" : m == 1 ? "PTT\n1 clic" : "PTT\nmaintenir"; }

    void refreshPttLabel() {
        if (btnPtt == null) return;
        if (keyed || pttOn) {
            String t = "ÉMISSION";
            if (pttOn && sp.getInt("pttmode", 0) == 1) {
                int left = Math.max(0, sp.getInt("ptttimeout", 300) - (int) ((android.os.SystemClock.elapsedRealtime() - pttStart) / 1000));
                t += "\n" + (left / 60) + ":" + String.format("%02d", left % 60);
            }
            btnPtt.setText(t);
            paint(btnPtt, Color.rgb(235, 30, 30));
        } else {
            btnPtt.setText(pttIdleLabel());
            paint(btnPtt, Color.rgb(150, 40, 30));
        }
    }

    @Override public void onKeyed(boolean k) {
        runOnUiThread(() -> {
            keyed = k;
            if (!k && pttOn) { pttOn = false; pttHandler.removeCallbacks(pttTick); net.ptt(false); }      // le PC a coupé l'émission (délai, liaison…)
            refreshPttLabel();
        });
    }
}
