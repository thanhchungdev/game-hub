package com.nokia.mid.ui;
import javax.microedition.lcdui.Image;
public interface DirectGraphics {
    int FLIP_HORIZONTAL = 8192, FLIP_VERTICAL = 16384, ROTATE_90 = 90, ROTATE_180 = 180, ROTATE_270 = 270;
    int TYPE_BYTE_1_GRAY = 1, TYPE_BYTE_1_GRAY_VERTICAL = -1, TYPE_BYTE_2_GRAY = 2, TYPE_BYTE_4_GRAY = 4, TYPE_BYTE_8_GRAY = 8, TYPE_BYTE_332_RGB = 332,
        TYPE_USHORT_444_RGB = 444, TYPE_USHORT_4444_ARGB = 4444, TYPE_USHORT_555_RGB = 555, TYPE_USHORT_1555_ARGB = 1555, TYPE_USHORT_565_RGB = 565,
        TYPE_INT_888_RGB = 888, TYPE_INT_8888_ARGB = 8888;
    void setARGBColor(int c); int getAlphaComponent(); int getNativePixelFormat();
    void drawImage(Image i, int x, int y, int anchor, int manip);
    void drawTriangle(int a, int b, int c, int d, int e, int f, int argb); void fillTriangle(int a, int b, int c, int d, int e, int f, int argb);
    void drawPolygon(int[] x, int xo, int[] y, int yo, int n, int argb); void fillPolygon(int[] x, int xo, int[] y, int yo, int n, int argb);
    void drawPixels(int[] p, boolean alpha, int off, int scan, int x, int y, int w, int h, int manip, int fmt);
    void drawPixels(short[] p, boolean alpha, int off, int scan, int x, int y, int w, int h, int manip, int fmt);
    void drawPixels(byte[] p, byte[] mask, int off, int scan, int x, int y, int w, int h, int manip, int fmt);
    void getPixels(int[] p, int off, int scan, int x, int y, int w, int h, int fmt);
    void getPixels(short[] p, int off, int scan, int x, int y, int w, int h, int fmt);
    void getPixels(byte[] p, byte[] mask, int off, int scan, int x, int y, int w, int h, int fmt);
}
