package fr.f5pbg.phonehamradiolink;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/**
 * Affiche la face avant envoyée par le PC et transforme les touchers en ordres :
 *  - un doigt : clic (bref), glisser (potentiomètres, curseurs) ; appui long = clic droit de HamRadioLink (sur une flèche d'accord : appui continu), si l'option est activée ;
 *  - deux doigts qui s'écartent ou se rapprochent : zoom (jusqu'à x5) ; vue agrandie : un doigt qui glisse tout de suite déplace la vue ;
 *    clic bref et appui long restent actifs ; un doigt posé sans bouger (0,4 s) saisit la commande : on peut ensuite la faire glisser (potentiomètre, curseur) ;
 *  - deux doigts qui glissent ensemble verticalement sans changer d'écart : molette.
 */
class RemoteView extends View {
    interface Sender { void touch(int act, float nx, float ny, int delta); }
    /** Appui bref (sans déplacement) en coordonnées normalisées de l'image ; renvoie vrai si l'appui est traité (alors rien n'est envoyé au PC). */
    interface TapHook { boolean onTap(float nx, float ny); }
    TapHook tapHook;
    static final float MAX_ZOOM = 5f;

    Sender sender;
    volatile boolean locked;      // application verrouillée : aucun toucher n'est transmis
    volatile boolean longRight;   // option : appui long = clic droit de HamRadioLink (verrouille un organe)
    Bitmap frame;
    String status = "";
    final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint badge = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF dst = new RectF();
    final Handler h = new Handler(Looper.getMainLooper());
    final float slop, density;

    // zoom : zoom >= 1 ; (zcx, zcy) = point de l'image (coordonnées 0..1) vu au centre de l'écran
    float zoom = 1f, zcx = 0.5f, zcy = 0.5f;

    // état du geste
    boolean down, sentDown, longDone, multi, panning;
    int mode2;                    // deux doigts : 0 indécis, 1 zoom, 2 molette
    float x0, y0, lastX, lastY, d0, lastDist, lastFx, lastFy, acc;
    long lastMove;
    // doigt maintenu sans bouger (option clic droit coupée) : appui envoyé tout de suite, relâché au lever du doigt (flèches d accord : défilement)
    final Runnable holdPress = new Runnable() { @Override public void run() { if (down && !sentDown && !multi && !panning) { send(0, x0, y0, 0); sentDown = true; } } };
    final Runnable longPress = new Runnable() {
        @Override public void run() {
            if (longRight && down && !sentDown && !multi && !panning) { if (touch5) { send(5, x0, y0, 0); sentDown = true; } else { longDone = true; send(3, x0, y0, 0); } performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); }   // 5 = appui long : HamRadioLink 1.47+ décide (flèche d'accord = appui continu, ailleurs = clic droit)
        }
    };

    RemoteView(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;
        setBackgroundColor(Color.rgb(12, 15, 21));
        slop = ViewConfiguration.get(c).getScaledTouchSlop() * 1.2f;
        text.setColor(Color.rgb(200, 210, 225));
        text.setTextSize(15 * density);
        text.setTextAlign(Paint.Align.CENTER);
        badge.setColor(Color.rgb(255, 179, 0));
        badge.setTextSize(13 * density);
        badge.setTextAlign(Paint.Align.RIGHT);
    }

    volatile boolean touch5;      // le serveur (HamRadioLink 1.47+) comprend l'ordre 5 ; sinon l'appui long envoie un clic droit simple
    volatile boolean offline;     // liaison non établie : message bien visible sur l'image
    final Paint warnBg = new Paint(Paint.ANTI_ALIAS_FLAG), warnTx = new Paint(Paint.ANTI_ALIAS_FLAG);
    void setFrame(Bitmap b) { frame = b; offline = false; postInvalidateOnAnimation(); }
    void setStatus(String s) { status = s; offline = true; postInvalidateOnAnimation(); }
    void setOnline() { offline = false; postInvalidateOnAnimation(); }

    /** Pour les essais : fixe le zoom et le centre. */
    void setZoom(float z, float cx, float cy) { zoom = Math.max(1f, Math.min(MAX_ZOOM, z)); zcx = cx; zcy = cy; postInvalidateOnAnimation(); }

    // ---------------------------------------------------------------- zoom / déplacement
    void computeDst() {
        if (frame == null || getWidth() == 0) return;
        float fit = Math.min(getWidth() / (float) frame.getWidth(), getHeight() / (float) frame.getHeight());
        float w = frame.getWidth() * fit * zoom, hh = frame.getHeight() * fit * zoom;
        float left = getWidth() / 2f - zcx * w, top = getHeight() / 2f - zcy * hh;
        if (w <= getWidth()) left = (getWidth() - w) / 2f; else left = Math.max(getWidth() - w, Math.min(0f, left));
        if (hh <= getHeight()) top = (getHeight() - hh) / 2f; else top = Math.max(getHeight() - hh, Math.min(0f, top));
        zcx = (getWidth() / 2f - left) / w; zcy = (getHeight() / 2f - top) / hh;
        dst.set(left, top, left + w, top + hh);
    }

    /** Change le zoom en gardant sous le point (fx, fy) le même endroit de l'image. */
    void zoomAt(float fx, float fy, float nz) {
        if (frame == null) return;
        computeDst();
        float nx = (fx - dst.left) / dst.width(), ny = (fy - dst.top) / dst.height();
        nz = Math.max(1f, Math.min(MAX_ZOOM, nz));
        float fit = Math.min(getWidth() / (float) frame.getWidth(), getHeight() / (float) frame.getHeight());
        float w = frame.getWidth() * fit * nz, hh = frame.getHeight() * fit * nz;
        float left = fx - nx * w, top = fy - ny * hh;
        zoom = nz; zcx = (getWidth() / 2f - left) / w; zcy = (getHeight() / 2f - top) / hh;
        computeDst(); invalidate();
    }

    void panBy(float dx, float dy) {
        if (frame == null) return;
        computeDst();
        float left = dst.left + dx, top = dst.top + dy;
        zcx = (getWidth() / 2f - left) / dst.width(); zcy = (getHeight() / 2f - top) / dst.height();
        computeDst(); invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        if (frame != null) { computeDst(); c.drawBitmap(frame, null, dst, paint); }
        if (offline || frame == null) { drawWarning(c); return; }
        if (zoom > 1.02f) c.drawText(String.format("×%.1f", zoom), getWidth() - 8 * density, 20 * density, badge);
    }

    /** Bandeau rouge central : la liaison avec HamRadioLink n'est pas établie. */
    private void drawWarning(Canvas c) {
        if (frame != null) { warnBg.setColor(Color.argb(170, 0, 0, 0)); c.drawRect(0, 0, getWidth(), getHeight(), warnBg); }
        float bh = 110 * density, cy = getHeight() / 2f;
        warnBg.setColor(Color.rgb(176, 32, 32)); c.drawRect(0, cy - bh / 2, getWidth(), cy + bh / 2, warnBg);
        warnTx.setColor(Color.WHITE); warnTx.setTextAlign(Paint.Align.CENTER); warnTx.setFakeBoldText(true);
        warnTx.setTextSize(30 * density); c.drawText("PAS DE CONNEXION", getWidth() / 2f, cy - 6 * density, warnTx);
        warnTx.setFakeBoldText(false); warnTx.setTextSize(15 * density);
        String st = status == null ? "" : status; if (st.length() > 90) st = st.substring(0, 90) + "…";
        c.drawText(st, getWidth() / 2f, cy + 30 * density, warnTx);
    }

    private void send(int act, float x, float y, int delta) {
        if (sender == null || frame == null || dst.width() < 1) return;
        computeDst();
        float nx = (x - dst.left) / dst.width(), ny = (y - dst.top) / dst.height();
        if (act == 0 || act == 3 || act == 4 || act == 5) { if (nx < 0 || nx > 1 || ny < 0 || ny > 1) return; }
        nx = Math.max(0f, Math.min(1f, nx)); ny = Math.max(0f, Math.min(1f, ny));
        sender.touch(act, nx, ny, delta);
    }

    private boolean consumeTap(float x, float y) {
        if (tapHook == null || frame == null) return false;
        computeDst();
        float nx = (x - dst.left) / dst.width(), ny = (y - dst.top) / dst.height();
        if (nx < 0 || nx > 1 || ny < 0 || ny > 1) return false;
        return tapHook.onTap(nx, ny);
    }

    private static float dist(MotionEvent e) { float dx = e.getX(0) - e.getX(1), dy = e.getY(0) - e.getY(1); return (float) Math.hypot(dx, dy); }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (locked) { h.removeCallbacks(longPress); h.removeCallbacks(holdPress); down = false; sentDown = false; multi = false; panning = false; return true; }
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                down = true; sentDown = false; longDone = false; multi = false; panning = false; acc = 0;
                x0 = lastX = e.getX(); y0 = lastY = e.getY();
                if (longRight) h.postDelayed(longPress, 550); else h.postDelayed(holdPress, 400);
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                h.removeCallbacks(longPress); h.removeCallbacks(holdPress);
                if (!multi) {
                    if (sentDown) send(2, e.getX(0), e.getY(0), 0);
                    multi = true; sentDown = false; panning = false; mode2 = 0; acc = 0;
                    d0 = lastDist = dist(e); lastFx = (e.getX(0) + e.getX(1)) / 2f; lastFy = (e.getY(0) + e.getY(1)) / 2f;
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (multi && e.getPointerCount() >= 2) {
                    float d = dist(e), fx = (e.getX(0) + e.getX(1)) / 2f, fy = (e.getY(0) + e.getY(1)) / 2f;
                    float step = 38 * density / 2f;
                    if (mode2 == 0) {
                        if (Math.abs(d - d0) > 20 * density) { mode2 = 1; lastDist = d; }
                        else { acc += lastFy - fy; if (Math.abs(acc) >= step) mode2 = 2; }
                    }
                    if (mode2 == 1) {
                        if (lastDist > 1f) zoomAt(fx, fy, zoom * (d / lastDist));
                        panBy(fx - lastFx, fy - lastFy);
                        lastDist = d;
                    } else if (mode2 == 2) {
                        acc += lastFy - fy;
                        while (Math.abs(acc) >= step) {
                            int dir = acc > 0 ? 1 : -1; acc -= dir * step;
                            send(4, fx, fy, dir * 120);
                        }
                    }
                    lastFx = fx; lastFy = fy;
                    return true;
                }
                if (!down || multi || longDone) return true;
                if (!sentDown && !panning) {
                    if (Math.hypot(e.getX() - x0, e.getY() - y0) < slop) return true;
                    h.removeCallbacks(longPress); h.removeCallbacks(holdPress);
                    if (zoom > 1.02f) { panning = true; lastX = e.getX(); lastY = e.getY(); }      // vue agrandie : glisser immédiat = déplacer la vue
                    else { send(0, x0, y0, 0); sentDown = true; }
                }
                if (panning) {
                    panBy(e.getX() - lastX, e.getY() - lastY);
                    lastX = e.getX(); lastY = e.getY();
                    return true;
                }
                long now = e.getEventTime();
                if (now - lastMove >= 25) { lastMove = now; send(1, e.getX(), e.getY(), 0); }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                h.removeCallbacks(longPress); h.removeCallbacks(holdPress);
                if (down && !multi && !longDone && !panning) {
                    if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                        if (!sentDown) {
                            if (consumeTap(x0, y0)) { /* traité par l'application (saisie de fréquence) */ }
                            else { send(0, x0, y0, 0); send(2, e.getX(), e.getY(), 0); }
                        } else send(2, e.getX(), e.getY(), 0);
                    } else if (sentDown) send(2, e.getX(), e.getY(), 0);
                }
                if (zoom < 1.08f && zoom != 1f) { zoom = 1f; zcx = zcy = 0.5f; invalidate(); }      // presque revenu à x1 : on recale
                down = false; sentDown = false; multi = false; longDone = false; panning = false;
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                return true;
        }
        return true;
    }
}
