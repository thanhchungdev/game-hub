package javax.microedition.lcdui;
import java.awt.FontMetrics;
import java.awt.image.BufferedImage;

public final class Font {
    public static final int FACE_SYSTEM = 0, FACE_MONOSPACE = 32, FACE_PROPORTIONAL = 64;
    public static final int STYLE_PLAIN = 0, STYLE_BOLD = 1, STYLE_ITALIC = 2, STYLE_UNDERLINED = 4;
    public static final int SIZE_SMALL = 8, SIZE_MEDIUM = 0, SIZE_LARGE = 16, FONT_STATIC_TEXT = 0, FONT_INPUT_TEXT = 1;
    private static final java.awt.Graphics2D SCRATCH = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB).createGraphics();
    private static final Font[] CACHE = new Font[128];
    private final int face, style, size; final java.awt.Font awt; private final FontMetrics fm;
    private Font(int face, int style, int size) {
        this.face = face; this.style = style; this.size = size;
        awt = new java.awt.Font(face == FACE_MONOSPACE ? java.awt.Font.MONOSPACED : java.awt.Font.SANS_SERIF, style & 3,
                size == SIZE_SMALL ? 11 : size == SIZE_LARGE ? 16 : 12);
        synchronized (SCRATCH) { fm = SCRATCH.getFontMetrics(awt); }
    }
    public static Font getFont(int face, int style, int size) {
        if ((face & ~96) != 0 || face == 96 || (style & ~7) != 0 || (size & ~24) != 0 || size == 24) throw new IllegalArgumentException();
        int k = face / 32 | style << 2 | size / 8 << 5;
        synchronized (CACHE) { return CACHE[k] == null ? CACHE[k] = new Font(face, style, size) : CACHE[k]; }
    }
    public static Font getFont(int spec) { return getDefaultFont(); }
    public static Font getDefaultFont() { return getFont(FACE_SYSTEM, STYLE_PLAIN, SIZE_MEDIUM); }
    public int getFace() { return face; }
    public int getStyle() { return style; }
    public int getSize() { return size; }
    public boolean isPlain() { return style == 0; }
    public boolean isBold() { return (style & 1) != 0; }
    public boolean isItalic() { return (style & 2) != 0; }
    public boolean isUnderlined() { return (style & 4) != 0; }
    public int getHeight() { return fm.getHeight(); }
    public int getBaselinePosition() { return fm.getAscent(); }
    public int charWidth(char c) { return fm.charWidth(c); }
    public int charsWidth(char[] c, int off, int len) { return fm.charsWidth(c, off, len); }
    public int stringWidth(String s) { return fm.stringWidth(s); }
    public int substringWidth(String s, int off, int len) { return stringWidth(s.substring(off, off + len)); }
}
