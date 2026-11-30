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
 *  - un doigt : clic (bref), glisser (potentiomètres, curseurs), appui long = clic droit ;
 *  - deux doigts, glisser vertical = molette (réglage de fréquence, etc.).
 */
class RemoteView extends View {
    interface Sender { void touch(int act, float nx, float ny, int delta); }

    Sender sender;
    volatile boolean locked;      // application verrouillée : aucun toucher n'est transmis
    Bitmap frame;
    String status = "";
    final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF dst = new RectF();
    final Handler h = new Handler(Looper.getMainLooper());
    final float slop;

    // état du geste
    boolean down, sentDown, longDone, multi;
    float x0, y0, lastY2, acc;
    long lastMove;
    final Runnable longPress = new Runnable() {
        @Override public void run() {
            if (down && !sentDown && !multi) { longDone = true; send(3, x0, y0, 0); performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS); }
        }
    };

    RemoteView(Context c) {
        super(c);
        setBackgroundColor(Color.rgb(12, 15, 21));
        slop = ViewConfiguration.get(c).getScaledTouchSlop() * 1.2f;
        text.setColor(Color.rgb(200, 210, 225));
        text.setTextSize(15 * c.getResources().getDisplayMetrics().density);
        text.setTextAlign(Paint.Align.CENTER);
    }

    void setFrame(Bitmap b) { frame = b; postInvalidateOnAnimation(); }
    void setStatus(String s) { status = s; postInvalidateOnAnimation(); }

    @Override protected void onDraw(Canvas c) {
        if (frame == null) {
            c.drawText(status, getWidth() / 2f, getHeight() / 2f, text);
            return;
        }
        float s = Math.min(getWidth() / (float) frame.getWidth(), getHeight() / (float) frame.getHeight());
        float w = frame.getWidth() * s, hh = frame.getHeight() * s;
        dst.set((getWidth() - w) / 2f, (getHeight() - hh) / 2f, (getWidth() + w) / 2f, (getHeight() + hh) / 2f);
        c.drawBitmap(frame, null, dst, paint);
    }

    private void send(int act, float x, float y, int delta) {
        if (sender == null || frame == null || dst.width() < 1) return;
        float nx = (x - dst.left) / dst.width(), ny = (y - dst.top) / dst.height();
        if (act == 0 || act == 3 || act == 4) { if (nx < 0 || nx > 1 || ny < 0 || ny > 1) return; }
        nx = Math.max(0f, Math.min(1f, nx)); ny = Math.max(0f, Math.min(1f, ny));
        sender.touch(act, nx, ny, delta);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (locked) { h.removeCallbacks(longPress); down = false; sentDown = false; multi = false; return true; }
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                down = true; sentDown = false; longDone = false; multi = false; acc = 0;
                x0 = e.getX(); y0 = e.getY();
                h.postDelayed(longPress, 550);
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
                // deuxième doigt : molette ; le geste à un doigt est annulé (relâché s'il était commencé)
                h.removeCallbacks(longPress);
                if (!multi) {
                    if (sentDown) send(2, e.getX(0), e.getY(0), 0);
                    multi = true; sentDown = false;
                    lastY2 = (e.getY(0) + e.getY(1)) / 2f;
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (multi && e.getPointerCount() >= 2) {
                    float cy = (e.getY(0) + e.getY(1)) / 2f, cx = (e.getX(0) + e.getX(1)) / 2f;
                    acc += lastY2 - cy; lastY2 = cy;
                    float step = 38 * getResources().getDisplayMetrics().density / 2f;
                    while (Math.abs(acc) >= step) {
                        int dir = acc > 0 ? 1 : -1; acc -= dir * step;
                        send(4, cx, cy, dir * 120);
                    }
                    return true;
                }
                if (!down || multi || longDone) return true;
                if (!sentDown) {
                    if (Math.hypot(e.getX() - x0, e.getY() - y0) < slop) return true;
                    h.removeCallbacks(longPress);
                    send(0, x0, y0, 0); sentDown = true;
                }
                long now = e.getEventTime();
                if (now - lastMove >= 25) { lastMove = now; send(1, e.getX(), e.getY(), 0); }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                h.removeCallbacks(longPress);
                if (down && !multi && !longDone) {
                    if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                        if (!sentDown) send(0, x0, y0, 0);
                        send(2, e.getX(), e.getY(), 0);
                    } else if (sentDown) send(2, e.getX(), e.getY(), 0);
                }
                down = false; sentDown = false; multi = false; longDone = false;
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                return true;
        }
        return true;
    }
}
