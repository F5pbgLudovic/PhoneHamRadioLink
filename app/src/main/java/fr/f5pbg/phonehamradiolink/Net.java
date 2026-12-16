package fr.f5pbg.phonehamradiolink;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;

import java.io.DataInputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;

import java.security.MessageDigest;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Liaison TCP avec HamRadioLink (voir src\RemoteSrv.cs côté PC) : image, son de réception, touchers, PTT, micro. */
class Net {
    interface Listener {
        void onState(String s, boolean connected);
        void onFrame(Bitmap b);
        void onInfo(Map<String, String> info);
        void onMenu(String[] labels, boolean[] checked, boolean[] enabled);
        void onError(String s);
        void onKeyed(boolean keyed);
        void onWinList(String list);                  // fenêtres annexes ouvertes sur le PC : « id \t titre » par ligne
        void onWin(String id, Bitmap b);              // image d'une fenêtre annexe (mémoires, ampli, journal…)
        void onWinGone(String id);                    // fenêtre fermée sur le PC
        boolean onTrust(String fingerprint);          // première connexion TLS : faire confiance à cette empreinte ? (appelé hors du fil de l'interface, bloquant)
        String getFp(String key);
        void setFp(String key, String fp);
    }

    static final int RATE = 16000;
    final Listener ui;
    volatile boolean run;
    volatile boolean audioOn = true;
    String host, pw, user = ""; int port; boolean tls; volatile boolean fatal;
    Socket sock;
    final LinkedBlockingQueue<byte[]> outQ = new LinkedBlockingQueue<>();
    Thread thread;
    AudioTrack track;
    volatile boolean pttDown;
    Thread pttThread, micThread;
    volatile boolean micRun;

    Net(Listener l) { ui = l; }

    volatile boolean videoOn = true;

    boolean isRunning() { return run; }

    /** Ne relance pas la liaison si elle tourne déjà avec les mêmes réglages. */
    void startIfNeeded(String h, int p, String u, String password, boolean useTls) {
        if (run && h.equals(host) && p == port && password.equals(pw) && u.equals(user) && useTls == tls) return;
        start(h, p, u, password, useTls);
    }

    void start(String h, int p, String u, String password, boolean useTls) {
        stop();
        host = h; port = p; user = u == null ? "" : u; pw = password; tls = useTls; run = true; fatal = false;
        thread = new Thread(this::loop, "net");
        thread.setDaemon(true);
        thread.start();
    }

    void stop() {
        run = false;
        ptt(false);
        try { if (sock != null) sock.close(); } catch (Exception e) { }
        stopTrack();
    }

    // ---------------------------------------------------------------- envoi
    static byte[] msg(char type, byte[] d) {
        int n = d == null ? 0 : d.length;
        byte[] m = new byte[5 + n];
        m[0] = (byte) type; m[1] = (byte) (n >> 24); m[2] = (byte) (n >> 16); m[3] = (byte) (n >> 8); m[4] = (byte) n;
        if (n > 0) System.arraycopy(d, 0, m, 5, n);
        return m;
    }

    void send(char type, byte[] d) {
        if (outQ.size() > 60 && type == 'M') return;
        outQ.offer(msg(type, d));
    }

    void touch(int act, float nx, float ny, int delta) {
        ByteBuffer b = ByteBuffer.allocate(11).order(ByteOrder.LITTLE_ENDIAN);
        b.put((byte) act).putFloat(nx).putFloat(ny);
        b.put((byte) (delta >> 8)).put((byte) delta);
        send('T', b.array());
    }

    static byte[] idPlus(String id, int extra) {
        byte[] b = id.getBytes(StandardCharsets.UTF_8);
        byte[] m = new byte[1 + b.length + extra];
        m[0] = (byte) b.length; System.arraycopy(b, 0, m, 1, b.length);
        return m;
    }

    /** Toucher dans une fenêtre annexe (même codage que touch(), précédé de l'identifiant de la fenêtre). */
    void touchWin(String id, int act, float nx, float ny, int delta) {
        byte[] m = idPlus(id, 11); int o = m.length - 11;
        ByteBuffer b = ByteBuffer.wrap(m, o, 11).order(ByteOrder.LITTLE_ENDIAN);
        b.put((byte) act).putFloat(nx).putFloat(ny);
        m[o + 9] = (byte) (delta >> 8); m[o + 10] = (byte) delta;
        send('N', m);
    }

    /** Ferme une fenêtre annexe sur le PC. */
    void closeWin(String id) { byte[] m = idPlus(id, 1); m[m.length - 1] = 0; send('B', m); }

    void selectRadio(String key) { send('R', key.getBytes(StandardCharsets.UTF_8)); }

    void pick(int idx) { send('Q', new byte[]{(byte) (idx >> 24), (byte) (idx >> 16), (byte) (idx >> 8), (byte) idx}); }

    void setAudio(boolean on) {
        audioOn = on;
        send('A', new byte[]{(byte) (on ? 1 : 0)});
        if (!on) stopTrack();
    }

    void setVideo(boolean on) { videoOn = on; send('V', new byte[]{(byte) (on ? 1 : 0)}); }

    /** PTT maintenu : on renouvelle l'appui toutes les 350 ms (le PC relâche au bout de 1,2 s sans renouvellement). */
    void ptt(boolean down) {
        if (down == pttDown) return;
        pttDown = down;
        if (down) {
            send('P', new byte[]{1});
            pttThread = new Thread(() -> {
                while (pttDown && run) {
                    try { Thread.sleep(350); } catch (InterruptedException e) { return; }
                    if (pttDown) send('P', new byte[]{1});
                }
            }, "ptt");
            pttThread.setDaemon(true);
            pttThread.start();
            startMic();
        } else {
            stopMic();
            outQ.offer(msg('P', new byte[]{0}));
        }
    }

    void startMic() {
        if (micRun) return;
        micRun = true;
        micThread = new Thread(() -> {
            AudioRecord rec = null;
            try {
                int min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
                rec = new AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, RATE / 2));
                if (rec.getState() != AudioRecord.STATE_INITIALIZED) { ui.onError("Micro indisponible (autorisation refusée ?)"); return; }
                rec.startRecording();
                byte[] buf = new byte[640];
                while (micRun && run) {
                    int n = 0;
                    while (n < buf.length && micRun) { int k = rec.read(buf, n, buf.length - n); if (k <= 0) break; n += k; }
                    if (n == buf.length) send('M', buf.clone());
                }
            } catch (Exception e) {
                ui.onError("Micro : " + e.getMessage());
            } finally {
                try { if (rec != null) { rec.stop(); rec.release(); } } catch (Exception e) { }
                micRun = false;
            }
        }, "mic");
        micThread.setDaemon(true);
        micThread.start();
    }

    void stopMic() { micRun = false; }

    // ---------------------------------------------------------------- son de réception
    void playAudio(byte[] d, int n) {
        if (!audioOn) return;
        try {
            if (track == null) {
                int min = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
                track = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                        .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                        .setBufferSizeInBytes(Math.max(min, RATE * 2 * 3 / 10))
                        .setTransferMode(AudioTrack.MODE_STREAM).build();
                track.play();
            }
            track.write(d, 0, n, AudioTrack.WRITE_NON_BLOCKING);   // tampon plein : le surplus est jeté, le retard reste borné
        } catch (Exception e) { }
    }

    void stopTrack() {
        AudioTrack t = track; track = null;
        if (t != null) { try { t.stop(); t.release(); } catch (Exception e) { } }
    }

    // ---------------------------------------------------------------- boucle de connexion
    void loop() {
        while (run) {
            Thread writer = null;
            try {
                ui.onState("Connexion à " + host + ":" + port + " …", false);
                Socket raw = new Socket();
                raw.connect(new InetSocketAddress(host, port), 5000);
                raw.setTcpNoDelay(true);
                sock = tls ? wrapTls(raw) : raw;
                final OutputStream os = sock.getOutputStream();
                outQ.clear();
                writer = new Thread(() -> {
                    try { while (true) { byte[] m = outQ.take(); os.write(m); os.flush(); } } catch (Exception e) { try { sock.close(); } catch (Exception e2) { } }
                }, "net-w");
                writer.setDaemon(true);
                writer.start();
                DataInputStream in = new DataInputStream(sock.getInputStream());
                byte[] hd = new byte[5];
                while (run) {
                    in.readFully(hd);
                    int n = ((hd[1] & 255) << 24) | ((hd[2] & 255) << 16) | ((hd[3] & 255) << 8) | (hd[4] & 255);
                    if (n < 0 || n > 8 << 20) throw new Exception("message invalide");
                    byte[] d = new byte[n];
                    if (n > 0) in.readFully(d);
                    handle((char) hd[0], d);
                }
            } catch (Exception e) {
                if (run) ui.onState("Déconnecté : " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()), false);
            }
            ptt(false);
            try { if (sock != null) sock.close(); } catch (Exception e) { }
            if (writer != null) writer.interrupt();
            stopTrack();
            if (fatal) { run = false; break; }        // refus (mot de passe, certificat) : pas de nouvelle tentative (le serveur bloque l'adresse après 5 échecs)
            for (int i = 0; i < 20 && run; i++) { try { Thread.sleep(100); } catch (InterruptedException e) { return; } }
        }
    }

    static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02X", x));
        return sb.toString();
    }

    /** Liaison TLS 1.2 : le certificat du serveur est auto-signé ; on le reconnaît par son empreinte SHA-256, demandée à l'utilisateur la première fois. */
    Socket wrapTls(Socket raw) throws Exception {
        TrustManager tm = new X509TrustManager() {
            @Override public void checkClientTrusted(X509Certificate[] c, String a) { }
            @Override public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
            @Override public void checkServerTrusted(X509Certificate[] c, String a) throws CertificateException {
                try {
                    String fp = hex(MessageDigest.getInstance("SHA-256").digest(c[0].getEncoded()));
                    String key = "fp." + host + ":" + port, known = ui.getFp(key);
                    if (known.equals(fp)) return;
                    if (!known.isEmpty()) { fatal = true; throw new CertificateException("Le certificat du serveur a changé (empreinte différente de celle mémorisée) : connexion refusée. Si c'est normal, oubliez le certificat dans Réglages."); }
                    if (ui.onTrust(fp)) { ui.setFp(key, fp); return; }
                    fatal = true;
                    throw new CertificateException("Certificat du serveur non accepté");
                } catch (CertificateException e) { throw e; } catch (Exception e) { throw new CertificateException(e); }
            }
        };
        SSLContext ctx = SSLContext.getInstance("TLSv1.2");
        ctx.init(null, new TrustManager[]{tm}, null);
        raw.setSoTimeout(130000);          // la fenêtre de confiance peut attendre l'utilisateur
        SSLSocket s = (SSLSocket) ctx.getSocketFactory().createSocket(raw, host, port, true);
        s.setUseClientMode(true);
        s.startHandshake();
        s.setSoTimeout(0);
        return s;
    }

    void handle(char type, byte[] d) throws Exception {
        switch (type) {
            case 'C': {
                Mac mac = Mac.getInstance("HmacSHA256");
                mac.init(new SecretKeySpec((user.isEmpty() ? pw : user + "\n" + pw).getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
                byte[] h = mac.doFinal(d);
                byte[] name = (android.os.Build.MODEL == null ? "Android" : android.os.Build.MODEL).getBytes(StandardCharsets.UTF_8);
                byte[] all = new byte[h.length + name.length];
                System.arraycopy(h, 0, all, 0, h.length);
                System.arraycopy(name, 0, all, h.length, name.length);
                send('H', all);
                break;
            }
            case 'O':
                ui.onState("Connecté — " + new String(d, StandardCharsets.UTF_8), true);
                if (audioOn) send('A', new byte[]{1});
                if (!videoOn) send('V', new byte[]{0});
                send('W', new byte[]{1});          // fenêtres annexes du PC (mémoires, ampli…) envoyées au téléphone
                break;
            case 'L': ui.onWinList(new String(d, StandardCharsets.UTF_8)); break;
            case 'D': ui.onWinGone(new String(d, StandardCharsets.UTF_8)); break;
            case 'G': {
                int l = d.length > 0 ? d[0] & 0xff : 0;
                if (d.length > 1 + l) {
                    Bitmap wb = BitmapFactory.decodeByteArray(d, 1 + l, d.length - 1 - l);
                    if (wb != null) ui.onWin(new String(d, 1, l, StandardCharsets.UTF_8), wb);
                }
                break;
            }
            case 'X':
                fatal = true;
                ui.onState(new String(d, StandardCharsets.UTF_8), false);
                ui.onError(new String(d, StandardCharsets.UTF_8));
                throw new Exception(new String(d, StandardCharsets.UTF_8));
            case 'F': {
                Bitmap b = BitmapFactory.decodeByteArray(d, 0, d.length);
                if (b != null) ui.onFrame(b);
                break;
            }
            case 'S': playAudio(d, d.length); break;
            case 'I': {
                Map<String, String> m = new HashMap<>();
                for (String line : new String(d, StandardCharsets.UTF_8).split("\n")) {
                    int i = line.indexOf('=');
                    if (i > 0) m.put(line.substring(0, i), line.substring(i + 1));
                }
                ui.onInfo(m);
                break;
            }
            case 'U': {
                String[] lines = new String(d, StandardCharsets.UTF_8).split("\n");
                int c = 0;
                for (String l : lines) if (l.length() >= 2) c++;
                String[] lab = new String[c]; boolean[] chk = new boolean[c], en = new boolean[c];
                int k = 0;
                for (String l : lines) {
                    if (l.length() < 2) continue;
                    chk[k] = l.charAt(0) == '1'; en[k] = l.charAt(1) == '1'; lab[k] = l.substring(2); k++;
                }
                ui.onMenu(lab, chk, en);
                break;
            }
            case 'E': ui.onError(new String(d, StandardCharsets.UTF_8)); break;
            case 'T': ui.onKeyed(d.length > 0 && d[0] == '1'); break;
        }
    }
}
