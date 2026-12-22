package com.nokia.mid.ui;
import javax.microedition.lcdui.*;
public class DirectUtils {
    private DirectUtils() {}
    public static DirectGraphics getDirectGraphics(Graphics g) { return new Direct(g); }
    /** Nokia returns a mutable image here. */
    public static Image createImage(byte[] d, int off, int len) {
        Image s = Image.createImage(d, off, len), m = Image.filled(s.getWidth(), s.getHeight(), 0);
        m.getGraphics().drawImage(s, 0, 0, 20); return m;
    }
    public static Image createImage(int w, int h, int argb) { return Image.filled(w, h, argb); }
}
