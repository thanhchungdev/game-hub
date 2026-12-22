package javax.microedition.lcdui.game;
import javax.microedition.lcdui.*;

public class Sprite extends Layer {
    public static final int TRANS_NONE = 0, TRANS_ROT90 = 5, TRANS_ROT180 = 3, TRANS_ROT270 = 6,
            TRANS_MIRROR = 2, TRANS_MIRROR_ROT90 = 7, TRANS_MIRROR_ROT180 = 1, TRANS_MIRROR_ROT270 = 4;
    private Image img; private int[] px; private int fw, fh, count, pos, t, rx, ry, cx, cy, cw, ch; private int[] seq; private boolean custom;

    public Sprite(Image i) { this(i, i.getWidth(), i.getHeight()); }
    public Sprite(Image i, int fw, int fh) { super(fw, fh); frames(i, fw, fh); seq = straight(); cw = fw; ch = fh; }
    public Sprite(Sprite s) {
        super(s.w, s.h); x = s.x; y = s.y; visible = s.visible; img = s.img; px = s.px; fw = s.fw; fh = s.fh; count = s.count; pos = s.pos; t = s.t;
        rx = s.rx; ry = s.ry; cx = s.cx; cy = s.cy; cw = s.cw; ch = s.ch; seq = s.seq.clone(); custom = s.custom;
    }
    private void frames(Image i, int fw, int fh) {
        if (fw < 1 || fh < 1 || i.getWidth() % fw != 0 || i.getHeight() % fh != 0) throw new IllegalArgumentException("frame " + fw + "x" + fh);
        img = i; px = null; this.fw = fw; this.fh = fh; count = i.getWidth() / fw * (i.getHeight() / fh);
    }
    private int[] straight() { int[] s = new int[count]; for (int i = 0; i < count; i++) s[i] = i; return s; }
    public void setImage(Image i, int nw, int nh) {
        int old = count, ax = getRefPixelX(), ay = getRefPixelY(); boolean resized = nw != fw || nh != fh;
        frames(i, nw, nh);
        if (count < old) { pos = 0; custom = false; }
        if (!custom) seq = straight();
        if (resized) { cx = cy = 0; cw = fw; ch = fh; }
        size(); setRefPixelPosition(ax, ay);
    }
    private void size() { w = t >= 4 ? fh : fw; h = t >= 4 ? fw : fh; }
    // frame point -> transformed point
    private static int tx(int t, int x, int y, int w, int h) { switch (t) { case 2: case 3: return w - 1 - x; case 4: case 6: return y; case 5: case 7: return h - 1 - y; default: return x; } }
    private static int ty(int t, int x, int y, int w, int h) { switch (t) { case 1: case 3: return h - 1 - y; case 4: case 5: return x; case 6: case 7: return w - 1 - x; default: return y; } }

    public void defineReferencePixel(int x, int y) { rx = x; ry = y; }
    public void setRefPixelPosition(int px, int py) { x = px - tx(t, rx, ry, fw, fh); y = py - ty(t, rx, ry, fw, fh); }
    public int getRefPixelX() { return x + tx(t, rx, ry, fw, fh); }
    public int getRefPixelY() { return y + ty(t, rx, ry, fw, fh); }
    public void setTransform(int n) { if (n < 0 || n > 7) throw new IllegalArgumentException(); int ax = getRefPixelX(), ay = getRefPixelY(); t = n; size(); setRefPixelPosition(ax, ay); }
    public void setFrame(int i) { if (i < 0 || i >= seq.length) throw new IndexOutOfBoundsException(); pos = i; }
    public final int getFrame() { return pos; }
    public int getRawFrameCount() { return count; }
    public int getFrameSequenceLength() { return seq.length; }
    public void nextFrame() { pos = (pos + 1) % seq.length; }
    public void prevFrame() { pos = (pos + seq.length - 1) % seq.length; }
    public void setFrameSequence(int[] s) {
        if (s == null) { custom = false; seq = straight(); }
        else { if (s.length == 0) throw new IllegalArgumentException(); for (int i : s) if (i < 0 || i >= count) throw new ArrayIndexOutOfBoundsException(i); custom = true; seq = s.clone(); }
        pos = 0;
    }
    public void defineCollisionRectangle(int x, int y, int w, int h) { if (w < 0 || h < 0) throw new IllegalArgumentException(); cx = x; cy = y; cw = w; ch = h; }
    @Override public final void paint(Graphics g) {
        if (!visible) return;
        int per = img.getWidth() / fw, f = seq[pos];
        g.drawRegion(img, f % per * fw, f / per * fh, fw, fh, t, x, y, 20);
    }

    // ----- collisions -----
    private interface Solid { boolean at(int x, int y); }
    private int[] box() { // collision rectangle on screen: x0, y0, x1, y1 (exclusive)
        if (cw == 0 || ch == 0) return new int[4];
        int ax = tx(t, cx, cy, fw, fh), ay = ty(t, cx, cy, fw, fh), bx = tx(t, cx + cw - 1, cy + ch - 1, fw, fh), by = ty(t, cx + cw - 1, cy + ch - 1, fw, fh);
        return new int[]{x + Math.min(ax, bx), y + Math.min(ay, by), x + Math.max(ax, bx) + 1, y + Math.max(ay, by) + 1};
    }
    private boolean opaque(int sx, int sy) {
        int a = sx - x, b = sy - y, u, v;
        switch (t) { // inverse mapping
            case 1: u = a; v = fh - 1 - b; break; case 2: u = fw - 1 - a; v = b; break; case 3: u = fw - 1 - a; v = fh - 1 - b; break;
            case 4: u = b; v = a; break; case 5: u = b; v = fh - 1 - a; break; case 6: u = fw - 1 - b; v = a; break; case 7: u = fw - 1 - b; v = fh - 1 - a; break;
            default: u = a; v = b;
        }
        if (u < 0 || v < 0 || u >= fw || v >= fh) return false;
        if (px == null) px = pixels(img);
        int per = img.getWidth() / fw, f = seq[pos];
        return px[(f / per * fh + v) * img.getWidth() + f % per * fw + u] >>> 24 == 255;
    }
    private static int[] pixels(Image i) { int[] p = new int[i.getWidth() * i.getHeight()]; i.getRGB(p, 0, i.getWidth(), 0, 0, i.getWidth(), i.getHeight()); return p; }
    private static boolean hit(int[] a, int[] b, Solid test) {
        int x0 = Math.max(a[0], b[0]), y0 = Math.max(a[1], b[1]), x1 = Math.min(a[2], b[2]), y1 = Math.min(a[3], b[3]);
        if (x0 >= x1 || y0 >= y1) return false;
        if (test == null) return true;
        for (int j = y0; j < y1; j++) for (int i = x0; i < x1; i++) if (test.at(i, j)) return true;
        return false;
    }
    public final boolean collidesWith(Sprite s, boolean pixel) {
        return visible && s.visible && hit(box(), s.box(), pixel ? (i, j) -> opaque(i, j) && s.opaque(i, j) : null);
    }
    public final boolean collidesWith(TiledLayer l, boolean pixel) {
        return visible && l.visible && hit(box(), new int[]{l.x, l.y, l.x + l.w, l.y + l.h}, (i, j) -> l.solid(i - l.x, j - l.y, pixel) && (!pixel || opaque(i, j)));
    }
    public final boolean collidesWith(Image m, int mx, int my, boolean pixel) {
        int[] p = pixel ? pixels(m) : null; int mw = m.getWidth();
        return visible && hit(box(), new int[]{mx, my, mx + mw, my + m.getHeight()}, pixel ? (i, j) -> opaque(i, j) && p[(j - my) * mw + i - mx] >>> 24 == 255 : null);
    }
}
