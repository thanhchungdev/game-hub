package javax.microedition.lcdui;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

public class Graphics {
    public static final int HCENTER = 1, VCENTER = 2, LEFT = 4, RIGHT = 8, TOP = 16, BOTTOM = 32, BASELINE = 64, SOLID = 0, DOTTED = 1;
    private final Graphics2D g; private final BufferedImage target;
    private int tx, ty, rgb, stroke; private Font font;

    Graphics(BufferedImage target) {
        this.target = target; g = target.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        setFont(Font.getDefaultFont());
        g.setColor(Color.BLACK);
        g.setClip(0, 0, target.getWidth(), target.getHeight());
    }
    void dispose() { g.dispose(); }

    public void translate(int x, int y) { tx += x; ty += y; g.translate(x, y); }
    public int getTranslateX() { return tx; }
    public int getTranslateY() { return ty; }
    public void setColor(int c) { rgb = c & 0xFFFFFF; g.setColor(new Color(rgb)); }
    public void setColor(int r, int gr, int b) { setColor(r << 16 | gr << 8 | b); }
    public void argb(int c) { rgb = c & 0xFFFFFF; g.setColor(new Color(c, true)); }
    public void setGrayScale(int v) { setColor(v, v, v); }
    public int getGrayScale() { return ((rgb >> 16 & 255) * 30 + (rgb >> 8 & 255) * 59 + (rgb & 255) * 11) / 100; }
    public int getRedComponent() { return rgb >> 16 & 255; }
    public int getGreenComponent() { return rgb >> 8 & 255; }
    public int getBlueComponent() { return rgb & 255; }
    public int getDisplayColor(int c) { return c & 0xFFFFFF; }
    public void setFont(Font f) { font = f == null ? Font.getDefaultFont() : f; g.setFont(font.awt); }
    public Font getFont() { return font; }
    public int getStrokeStyle() { return stroke; }
    public void setStrokeStyle(int s) {
        if (s != SOLID && s != DOTTED) throw new IllegalArgumentException();
        stroke = s;
        g.setStroke(s == SOLID ? new java.awt.BasicStroke() : new java.awt.BasicStroke(1, 0, 0, 1, new float[]{2, 2}, 0));
    }
    public void drawChar(char c, int x, int y, int anchor) { drawString(String.valueOf(c), x, y, anchor); }
    public void drawChars(char[] c, int off, int len, int x, int y, int anchor) { drawString(new String(c, off, len), x, y, anchor); }
    public void drawSubstring(String s, int off, int len, int x, int y, int anchor) { drawString(s.substring(off, off + len), x, y, anchor); }
    public void drawRGB(int[] d, int off, int scan, int x, int y, int w, int h, boolean alpha) {
        if (w <= 0 || h <= 0) return;
        BufferedImage b = new BufferedImage(w, h, alpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        b.setRGB(0, 0, w, h, d, off, scan);
        g.drawImage(b, x, y, null);
    }
    public void copyArea(int sx, int sy, int w, int h, int dx, int dy, int anchor) {
        if (w <= 0 || h <= 0) return;
        BufferedImage c = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics q = c.getGraphics(); q.drawImage(target, -(sx + tx), -(sy + ty), null); q.dispose();
        g.drawImage(c, ax(dx, w, anchor), ay(dy, h, anchor), null);
    }
    /** Reads back pixels, for the Nokia API. */
    public void readPixels(int[] d, int off, int scan, int x, int y, int w, int h) { target.getRGB(x + tx, y + ty, w, h, d, off, scan); }
    public int getColor() { return rgb; }
    public void setClip(int x, int y, int w, int h) { g.setClip(x, y, Math.max(0, w), Math.max(0, h)); }
    public void clipRect(int x, int y, int w, int h) { g.clipRect(x, y, Math.max(0, w), Math.max(0, h)); }
    public int getClipX() { return g.getClipBounds().x; }
    public int getClipY() { return g.getClipBounds().y; }
    public int getClipWidth() { return g.getClipBounds().width; }
    public int getClipHeight() { return g.getClipBounds().height; }

    public void drawLine(int a, int b, int c, int d) { g.drawLine(a, b, c, d); }
    public void drawRect(int x, int y, int w, int h) { if (w >= 0 && h >= 0) g.drawRect(x, y, w, h); }
    public void fillRect(int x, int y, int w, int h) { if (w > 0 && h > 0) g.fillRect(x, y, w, h); }
    public void drawRoundRect(int x, int y, int w, int h, int aw, int ah) { g.drawRoundRect(x, y, w, h, aw, ah); }
    public void fillRoundRect(int x, int y, int w, int h, int aw, int ah) { g.fillRoundRect(x, y, w, h, aw, ah); }
    public void drawArc(int x, int y, int w, int h, int s, int a) { g.drawArc(x, y, w, h, s, a); }
    public void fillArc(int x, int y, int w, int h, int s, int a) { g.fillArc(x, y, w, h, s, a); }
    public void fillTriangle(int a, int b, int c, int d, int e, int f) {
        int[] xs = {a, c, e}, ys = {b, d, f};
        g.fillPolygon(xs, ys, 3); g.drawPolygon(xs, ys, 3);
    }
    public void polygon(int[] x, int xo, int[] y, int yo, int n, boolean fill) {
        int[] xs = java.util.Arrays.copyOfRange(x, xo, xo + n), ys = java.util.Arrays.copyOfRange(y, yo, yo + n);
        if (fill) g.fillPolygon(xs, ys, n); else g.drawPolygon(xs, ys, n);
    }
    private static int ax(int x, int w, int anchor) {
        return (anchor & HCENTER) != 0 ? x - w / 2 : (anchor & RIGHT) != 0 ? x - w : x;
    }
    private static int ay(int y, int h, int anchor) {
        return (anchor & VCENTER) != 0 ? y - h / 2 : (anchor & BOTTOM) != 0 ? y - h : y;
    }
    public void drawString(String s, int x, int y, int anchor) {
        int bx = ax(x, font.stringWidth(s), anchor);
        int by = (anchor & BASELINE) != 0 ? y : ay(y, font.getHeight(), anchor) + font.getBaselinePosition();
        g.drawString(s, bx, by);
        if (font.isUnderlined()) g.drawLine(bx, by + 1, bx + font.stringWidth(s) - 1, by + 1);
    }
    public void drawImage(Image i, int x, int y, int anchor) {
        g.drawImage(i.img, ax(x, i.getWidth(), anchor), ay(y, i.getHeight(), anchor), null);
    }
    public void drawRegion(Image src, int sx, int sy, int w, int h, int transform, int x, int y, int anchor) {
        if (src == null) throw new NullPointerException();
        if (w <= 0 || h <= 0) return;
        boolean swap = transform >= 4;
        x = ax(x, swap ? h : w, anchor); y = ay(y, swap ? w : h, anchor);
        if (transform == 0) { g.drawImage(src.img, x, y, x + w, y + h, sx, sy, sx + w, sy + h, null); return; }
        AffineTransform t; // maps region (u,v) to the destination box
        switch (transform) {
            case 1: t = new AffineTransform(1, 0, 0, -1, 0, h); break;   // MIRROR_ROT180
            case 2: t = new AffineTransform(-1, 0, 0, 1, w, 0); break;   // MIRROR
            case 3: t = new AffineTransform(-1, 0, 0, -1, w, h); break;  // ROT180
            case 4: t = new AffineTransform(0, 1, 1, 0, 0, 0); break;    // MIRROR_ROT270
            case 5: t = new AffineTransform(0, 1, -1, 0, h, 0); break;   // ROT90
            case 6: t = new AffineTransform(0, -1, 1, 0, 0, w); break;   // ROT270
            case 7: t = new AffineTransform(0, -1, -1, 0, h, w); break;  // MIRROR_ROT90
            default: throw new IllegalArgumentException("transform " + transform);
        }
        AffineTransform old = g.getTransform();
        g.translate(x, y); g.transform(t);
        g.drawImage(src.img, 0, 0, w, h, sx, sy, sx + w, sy + h, null);
        g.setTransform(old);
    }
}
