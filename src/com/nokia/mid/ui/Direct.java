package com.nokia.mid.ui;
import javax.microedition.lcdui.*;

final class Direct implements DirectGraphics {
    private static final int[][] T = {{0, 2, 1, 3}, {6, 7, 4, 5}, {3, 1, 2, 0}, {5, 4, 7, 6}}; // [ccw quarter turns][flipH + 2*flipV]
    private final Graphics g; private int alpha = 255;
    Direct(Graphics g) { this.g = g; }
    private static int transform(int m) { return T[(m & 0x1FFF) / 90 % 4][((m & FLIP_HORIZONTAL) != 0 ? 1 : 0) + ((m & FLIP_VERTICAL) != 0 ? 2 : 0)]; }
    public void setARGBColor(int c) { alpha = c >>> 24; g.argb(c); }
    public int getAlphaComponent() { return alpha; }
    public int getNativePixelFormat() { return TYPE_USHORT_4444_ARGB; }
    public void drawImage(Image i, int x, int y, int anchor, int m) { g.drawRegion(i, 0, 0, i.getWidth(), i.getHeight(), transform(m), x, y, anchor); }
    public void drawTriangle(int a, int b, int c, int d, int e, int f, int argb) { drawPolygon(new int[]{a, c, e}, 0, new int[]{b, d, f}, 0, 3, argb); }
    public void fillTriangle(int a, int b, int c, int d, int e, int f, int argb) { fillPolygon(new int[]{a, c, e}, 0, new int[]{b, d, f}, 0, 3, argb); }
    public void drawPolygon(int[] x, int xo, int[] y, int yo, int n, int argb) { setARGBColor(argb); g.polygon(x, xo, y, yo, n, false); }
    public void fillPolygon(int[] x, int xo, int[] y, int yo, int n, int argb) { setARGBColor(argb); g.polygon(x, xo, y, yo, n, true); }
    private void put(int[] c, int x, int y, int w, int h, int m) { Image i = Image.createRGBImage(c, w, h, true); g.drawRegion(i, 0, 0, w, h, transform(m), x, y, 20); }
    public void drawPixels(int[] p, boolean alpha, int off, int scan, int x, int y, int w, int h, int m, int fmt) {
        if (w <= 0 || h <= 0) return;
        int[] c = new int[w * h]; boolean a = alpha && fmt == TYPE_INT_8888_ARGB;
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) { int v = p[off + j * scan + i]; c[j * w + i] = a ? v : v | 0xFF000000; }
        put(c, x, y, w, h, m);
    }
    public void drawPixels(short[] p, boolean alpha, int off, int scan, int x, int y, int w, int h, int m, int fmt) {
        if (w <= 0 || h <= 0) return;
        int[] c = new int[w * h];
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) { int v = argb(p[off + j * scan + i] & 0xFFFF, fmt); c[j * w + i] = alpha ? v : v | 0xFF000000; }
        put(c, x, y, w, h, m);
    }
    private static int argb(int v, int f) {
        switch (f) {
            case TYPE_USHORT_4444_ARGB: return (v >> 12) * 17 << 24 | (v >> 8 & 15) * 17 << 16 | (v >> 4 & 15) * 17 << 8 | (v & 15) * 17;
            case TYPE_USHORT_444_RGB: return 0xFF000000 | (v >> 8 & 15) * 17 << 16 | (v >> 4 & 15) * 17 << 8 | (v & 15) * 17;
            case TYPE_USHORT_565_RGB: return 0xFF000000 | (v >> 11) * 255 / 31 << 16 | (v >> 5 & 63) * 255 / 63 << 8 | (v & 31) * 255 / 31;
            case TYPE_USHORT_555_RGB: case TYPE_USHORT_1555_ARGB:
                return (f == TYPE_USHORT_555_RGB || v >> 15 != 0 ? 0xFF000000 : 0) | (v >> 10 & 31) * 255 / 31 << 16 | (v >> 5 & 31) * 255 / 31 << 8 | (v & 31) * 255 / 31;
            default: throw new IllegalArgumentException("pixel format " + f);
        }
    }
    private static int pack(int c, int f) {
        int a = c >>> 24, r = c >> 16 & 255, q = c >> 8 & 255, b = c & 255;
        switch (f) {
            case TYPE_USHORT_4444_ARGB: return a >> 4 << 12 | r >> 4 << 8 | q >> 4 << 4 | b >> 4;
            case TYPE_USHORT_444_RGB: return r >> 4 << 8 | q >> 4 << 4 | b >> 4;
            case TYPE_USHORT_565_RGB: return r >> 3 << 11 | q >> 2 << 5 | b >> 3;
            case TYPE_USHORT_555_RGB: case TYPE_USHORT_1555_ARGB: return (f == TYPE_USHORT_1555_ARGB && a > 127 ? 1 << 15 : 0) | r >> 3 << 10 | q >> 3 << 5 | b >> 3;
            default: throw new IllegalArgumentException("pixel format " + f);
        }
    }
    public void getPixels(int[] p, int off, int scan, int x, int y, int w, int h, int fmt) {
        g.readPixels(p, off, scan, x, y, w, h);
        if (fmt == TYPE_INT_888_RGB) for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) p[off + j * scan + i] &= 0xFFFFFF;
    }
    public void getPixels(short[] p, int off, int scan, int x, int y, int w, int h, int fmt) {
        int[] c = new int[w * h]; g.readPixels(c, 0, w, x, y, w, h);
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) p[off + j * scan + i] = (short) pack(c[j * w + i], fmt);
    }
    /** Only the common 1-bit horizontal format; a set bit is black, and a set mask bit is opaque. */
    public void drawPixels(byte[] p, byte[] mask, int off, int scan, int x, int y, int w, int h, int m, int fmt) {
        if (fmt != TYPE_BYTE_1_GRAY) throw new IllegalArgumentException("pixel format " + fmt);
        if (w <= 0 || h <= 0) return;
        int[] c = new int[w * h];
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
            int b = off + j * scan + i, bit = 128 >> (b & 7);
            c[j * w + i] = mask != null && (mask[b >> 3] & bit) == 0 ? 0 : (p[b >> 3] & bit) != 0 ? 0xFF000000 : 0xFFFFFFFF;
        }
        put(c, x, y, w, h, m);
    }
    public void getPixels(byte[] p, byte[] mask, int off, int scan, int x, int y, int w, int h, int fmt) { throw new IllegalArgumentException("pixel format " + fmt); }
}
