package fr.f5pbg.phonehamradiolink;

import java.io.DataInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.security.MessageDigest;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Test de connexion pas à pas (adresse, port, TLS, serveur HamRadioLink, identifiant / mot de passe). Bloquant : à lancer hors du fil de l'interface. */
class Diag {
    static boolean isPrivate(InetAddress a) { return a.isSiteLocalAddress() || a.isLoopbackAddress() || a.isLinkLocalAddress(); }

    static byte[] msg(char t, byte[] d) {
        byte[] m = new byte[5 + d.length]; m[0] = (byte) t; m[1] = (byte) (d.length >> 24); m[2] = (byte) (d.length >> 16); m[3] = (byte) (d.length >> 8); m[4] = (byte) d.length;
        System.arraycopy(d, 0, m, 5, d.length); return m;
    }

    static void run(String host, int port, boolean tls, String user, String pw, String knownFp, Consumer<String> out) {
        try {
            List<String> mine = new ArrayList<>();
            try { for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) { if (!ni.isUp() || ni.isLoopback()) continue; for (InetAddress a : Collections.list(ni.getInetAddresses())) if (a instanceof Inet4Address) mine.add(a.getHostAddress()); } } catch (Exception e) { }
            out.accept("•  Ce téléphone : " + (mine.isEmpty() ? "aucun réseau actif (Wi-Fi / données coupés ?)" : android.text.TextUtils.join(", ", mine)));
            if (host.isEmpty()) { out.accept("✘  Aucune adresse saisie."); return; }

            InetAddress[] all;
            try { all = InetAddress.getAllByName(host); } catch (Exception e) { out.accept("✘  Adresse introuvable : " + host + " (" + e.getMessage() + ")"); return; }
            InetAddress ip = all[0]; for (InetAddress a : all) if (a instanceof Inet4Address) { ip = a; break; }
            out.accept("✔  Adresse " + host + " → " + ip.getHostAddress());
            out.accept("•  " + (isPrivate(ip) ? "Adresse de réseau local (privée) : elle ne marche pas depuis Internet (4G)." : "Adresse publique (Internet) : la box doit rediriger le port vers le PC du poste."));

            Socket s = new Socket();
            try {
                long t0 = System.currentTimeMillis();
                try { s.connect(new InetSocketAddress(ip, port), 6000); }
                catch (SocketTimeoutException e) { out.accept("✘  Port " + port + " : délai dépassé. Le port n'est pas ouvert sur la box ou le pare-feu, ou l'adresse est fausse."); return; }
                catch (ConnectException e) { out.accept("✘  Port " + port + " : refusé. Rien n'écoute sur ce port (HamRadioLink fermé, télécommande désactivée ou mauvais port)."); return; }
                catch (Exception e) { out.accept("✘  Port " + port + " : injoignable (" + e.getMessage() + ")"); return; }
                out.accept("✔  Port " + port + " joignable (" + (System.currentTimeMillis() - t0) + " ms)");
                s.setSoTimeout(5000); s.setTcpNoDelay(true);
                InputStream in; OutputStream os;
                if (tls) {
                    try {
                        TrustManager tm = new X509TrustManager() {
                            public void checkClientTrusted(X509Certificate[] c, String a) { }
                            public void checkServerTrusted(X509Certificate[] c, String a) { }
                            public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
                        };
                        SSLContext ctx = SSLContext.getInstance("TLS"); ctx.init(null, new TrustManager[]{tm}, null);
                        SSLSocket ss = (SSLSocket) ctx.getSocketFactory().createSocket(s, host, port, true);
                        ss.setSoTimeout(5000); ss.startHandshake();
                        byte[] der = ss.getSession().getPeerCertificates()[0].getEncoded();
                        StringBuilder sb = new StringBuilder(); for (byte b : MessageDigest.getInstance("SHA-256").digest(der)) sb.append(String.format("%02X", b));
                        out.accept("✔  Liaison chiffrée (TLS) établie. SHA-256 : " + sb);
                        if (knownFp == null || knownFp.isEmpty()) out.accept("•  Certificat pas encore mémorisé (il sera demandé à la première connexion).");
                        else if (knownFp.equalsIgnoreCase(sb.toString())) out.accept("✔  Certificat identique à celui mémorisé.");
                        else out.accept("✘  Certificat DIFFÉRENT de celui mémorisé : si c'est normal, utilisez « Oublier le certificat mémorisé ».");
                        in = ss.getInputStream(); os = ss.getOutputStream();
                    } catch (Exception e) { out.accept("✘  Échec de la liaison chiffrée : ce port n'est probablement pas un port TLS, ou la case TLS ne correspond pas. (" + e.getMessage() + ")"); return; }
                } else {
                    if (port == 7822) out.accept("•  Le port 7822 est en principe le port TLS : la case TLS est-elle activée ?");
                    in = s.getInputStream(); os = s.getOutputStream();
                }
                DataInputStream di = new DataInputStream(in);
                byte[] nonce;
                try {
                    byte[] hd = new byte[5]; di.readFully(hd); int n = ((hd[1] & 255) << 24) | ((hd[2] & 255) << 16) | ((hd[3] & 255) << 8) | (hd[4] & 255);
                    if (hd[0] != 'C' || n < 8 || n > 4096) throw new Exception("?");
                    nonce = new byte[n]; di.readFully(nonce);
                } catch (Exception e) { out.accept("✘  Pas de réponse de HamRadioLink : ce port n'est pas celui de la télécommande, ou la case TLS ne correspond pas à ce port."); return; }
                out.accept("✔  HamRadioLink répond (télécommande reconnue).");
                if (pw.isEmpty()) { out.accept("•  Pas de mot de passe saisi : test d'identification non fait."); return; }
                Mac mac = Mac.getInstance("HmacSHA256"); mac.init(new SecretKeySpec((user.isEmpty() ? pw : user + "\n" + pw).getBytes("UTF-8"), "HmacSHA256"));
                byte[] h = mac.doFinal(nonce), name = "PhoneHamRadioLink (test)".getBytes("UTF-8"), a2 = new byte[h.length + name.length];
                System.arraycopy(h, 0, a2, 0, h.length); System.arraycopy(name, 0, a2, h.length, name.length);
                os.write(msg('H', a2)); os.flush();
                try {
                    byte[] hd = new byte[5]; di.readFully(hd);
                    if (hd[0] == 'O') out.accept("✔  Identifiant et mot de passe acceptés : la liaison est possible.");
                    else if (hd[0] == 'X') out.accept("✘  Identifiant ou mot de passe refusé.");
                    else out.accept("✘  Réponse inattendue du serveur.");
                } catch (Exception e) { out.accept("✘  Pas de réponse du serveur à l'identification."); }
            } finally { try { s.close(); } catch (Exception e) { } }
        } catch (Exception e) { out.accept("✘  " + e.getMessage()); }
    }

    // ---------------------------------------------------------------- recherche automatique de HamRadioLink
    interface HitCb { void hit(String host, int port, boolean tls); }

    /** 0 = pas HamRadioLink, 1 = en clair, 2 = TLS (le serveur envoie le défi « C »). */
    static int probe(InetAddress ip, String name, int port, int cms) {
        for (int mode = 1; mode <= 2; mode++) {
            Socket s = new Socket();
            try {
                s.connect(new InetSocketAddress(ip, port), cms); s.setSoTimeout(mode == 1 ? 1200 : 3000);
                InputStream in = s.getInputStream();
                if (mode == 2) {
                    TrustManager tm = new X509TrustManager() {
                        public void checkClientTrusted(X509Certificate[] c, String a) { }
                        public void checkServerTrusted(X509Certificate[] c, String a) { }
                        public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
                    };
                    SSLContext ctx = SSLContext.getInstance("TLS"); ctx.init(null, new TrustManager[]{tm}, null);
                    SSLSocket ss = (SSLSocket) ctx.getSocketFactory().createSocket(s, name, port, true); ss.setSoTimeout(3000); ss.startHandshake(); in = ss.getInputStream();
                }
                byte[] hd = new byte[5]; new DataInputStream(in).readFully(hd);
                int n = ((hd[1] & 255) << 24) | ((hd[2] & 255) << 16) | ((hd[3] & 255) << 8) | (hd[4] & 255);
                if (hd[0] == 'C' && n >= 8 && n <= 4096) return mode;
            } catch (Exception e) {
                if (!s.isConnected()) return 0;
            } finally { try { s.close(); } catch (Exception e) { } }
        }
        return 0;
    }

    static void scanRange(List<InetAddress> ips, List<String> names, int p1, int p2, int cms, int nth, java.util.concurrent.atomic.AtomicBoolean stop, HitCb cb) throws InterruptedException {
        java.util.concurrent.ExecutorService ex = java.util.concurrent.Executors.newFixedThreadPool(nth);
        for (int i = 0; i < ips.size(); i++) for (int p = p1; p <= p2; p++) {
            final InetAddress ip = ips.get(i); final String nm = names.get(i); final int pp = p;
            ex.execute(() -> { if (stop.get()) return; int r = probe(ip, nm, pp, cms); if (r > 0) cb.hit(nm, pp, r == 2); });
        }
        ex.shutdown(); ex.awaitTermination(10, java.util.concurrent.TimeUnit.MINUTES);
    }

    /** Recherche silencieuse : ports 7820 à 7829 de chaque PC des réseaux privés (/24) du téléphone. Résultats : {hôte, port, TLS}. */
    static List<Object[]> lan(boolean wantTls) {
        List<Object[]> u = udp(wantTls); if (!u.isEmpty()) return u;
        return collapse(tcpLan(), wantTls);
    }

    /** Un seul résultat par PC (nom, sinon adresse) : le port du mode demandé (TLS ou clair) s'il existe, sinon l'autre. Éléments : {hôte, port, TLS, nom}. */
    static List<Object[]> collapse(List<Object[]> hits, boolean wantTls) {
        List<Object[]> res = new ArrayList<>();
        for (Object[] h : hits) {
            String key = h.length > 3 && !((String) h[3]).isEmpty() ? (String) h[3] : (String) h[0]; Object[] same = null;
            for (Object[] r : res) { String k2 = r.length > 3 && !((String) r[3]).isEmpty() ? (String) r[3] : (String) r[0]; if (k2.equals(key)) { same = r; break; } }
            if (same == null) res.add(h); else if ((Boolean) same[2] != wantTls && (Boolean) h[2] == wantTls) { res.remove(same); res.add(h); }
        }
        return res;
    }

    /** Découverte par diffusion UDP (HamRadioLink 1.97 ou plus) : « HRL? » vers le port 7823 ; réponse « HRL1 TAB portClair TAB portTLS TAB nomPC » (0 = désactivé). */
    static List<Object[]> udp(boolean wantTls) {
        List<Object[]> hits = new ArrayList<>();
        try (java.net.DatagramSocket ds = new java.net.DatagramSocket()) {
            ds.setBroadcast(true); byte[] q = "HRL?".getBytes("US-ASCII");
            List<InetAddress> targets = new ArrayList<>(); targets.add(InetAddress.getByName("255.255.255.255"));
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) continue;
                for (java.net.InterfaceAddress ia : ni.getInterfaceAddresses()) if (ia.getBroadcast() != null) targets.add(ia.getBroadcast());
            }
            for (InetAddress t : targets) { try { ds.send(new java.net.DatagramPacket(q, q.length, t, 7823)); } catch (Exception e) { } }
            long end = System.currentTimeMillis() + 1200; byte[] buf = new byte[512];
            while (System.currentTimeMillis() < end) {
                ds.setSoTimeout((int) Math.max(1, end - System.currentTimeMillis()));
                java.net.DatagramPacket p = new java.net.DatagramPacket(buf, buf.length);
                try { ds.receive(p); } catch (Exception e) { break; }
                String[] f = new String(p.getData(), 0, p.getLength(), "UTF-8").split("\t");
                if (f.length < 3 || !f[0].equals("HRL1")) continue;
                int pc, pt; try { pc = Integer.parseInt(f[1].trim()); pt = Integer.parseInt(f[2].trim()); } catch (Exception e) { continue; }
                String host = p.getAddress().getHostAddress(), nm = f.length > 3 ? f[3].trim() : "";
                if (pc > 0) hits.add(new Object[]{host, pc, false, nm});
                if (pt > 0) hits.add(new Object[]{host, pt, true, nm});
            }
        } catch (Exception e) { }
        return collapse(hits, wantTls);
    }

    static List<Object[]> tcpLan() {
        final List<Object[]> res = Collections.synchronizedList(new ArrayList<Object[]>());
        try {
            List<InetAddress> l = new ArrayList<>(); List<String> n = new ArrayList<>(), nets = new ArrayList<>();
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) continue;
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (!(a instanceof Inet4Address) || !a.isSiteLocalAddress()) continue;
                    byte[] b = a.getAddress(); String net = (b[0] & 255) + "." + (b[1] & 255) + "." + (b[2] & 255); if (nets.contains(net)) continue; nets.add(net);
                    for (int i = 1; i < 255; i++) { InetAddress x = InetAddress.getByAddress(new byte[]{b[0], b[1], b[2], (byte) i}); l.add(x); n.add(x.getHostAddress()); }
                }
            }
            if (!l.isEmpty()) scanRange(l, n, 7820, 7829, 500, 200, new java.util.concurrent.atomic.AtomicBoolean(false), (h, p, t) -> res.add(new Object[]{h, p, t}));
        } catch (Exception e) { }
        return res;
    }

    /** Ports 7800 à 7899 de l'adresse saisie, puis ports 7820 à 7829 de chaque PC des réseaux locaux du téléphone. Bloquant. */
    static void scan(String host, Consumer<String> status, java.util.concurrent.atomic.AtomicBoolean stop, HitCb cb) {
        try {
            if (!host.isEmpty()) {
                try {
                    InetAddress[] all = InetAddress.getAllByName(host); InetAddress ip = all[0]; for (InetAddress a : all) if (a instanceof Inet4Address) { ip = a; break; }
                    status.accept("Recherche sur " + host + ", ports 7800 à 7899…");
                    List<InetAddress> l = new ArrayList<>(); l.add(ip); List<String> n = new ArrayList<>(); n.add(host);
                    scanRange(l, n, 7800, 7899, 1500, 64, stop, cb);
                } catch (java.net.UnknownHostException e) { }
            }
            if (stop.get()) return;
            List<InetAddress> l = new ArrayList<>(); List<String> n = new ArrayList<>(), nets = new ArrayList<>();
            try {
                for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                    if (!ni.isUp() || ni.isLoopback()) continue;
                    for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                        if (!(a instanceof Inet4Address) || !a.isSiteLocalAddress()) continue;
                        byte[] b = a.getAddress(); String net = (b[0] & 255) + "." + (b[1] & 255) + "." + (b[2] & 255); if (nets.contains(net)) continue; nets.add(net);
                        for (int i = 1; i < 255; i++) { InetAddress x = InetAddress.getByAddress(new byte[]{b[0], b[1], b[2], (byte) i}); l.add(x); n.add(x.getHostAddress()); }
                    }
                }
            } catch (Exception e) { }
            if (!l.isEmpty()) { status.accept("Recherche sur le réseau local (" + android.text.TextUtils.join(".x, ", nets) + ".x), ports 7820 à 7829…"); scanRange(l, n, 7820, 7829, 500, 200, stop, cb); }
        } catch (Exception e) { }
    }
}
