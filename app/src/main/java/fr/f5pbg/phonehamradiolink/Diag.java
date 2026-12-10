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
}
