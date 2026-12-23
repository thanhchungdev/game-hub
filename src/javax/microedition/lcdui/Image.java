package javax.microedition.lcdui;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;

public class Image {
    static { ImageIO.setUseCache(false); }
    final BufferedImage img; private final boolean mutable;
    private Image(BufferedImage img, boolean mutable) { this.img = img; this.mutable = mutable; }

    private static BufferedImage copy(BufferedImage src) {
        BufferedImage b = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = b.createGraphics(); g.drawImage(src, 0, 0, null); g.dispose();
        return b;
    }
    static String dataUri(Image i) {
        if (i == null) return null;
        try { java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(); ImageIO.write(i.img, "png", o); return "data:image/png;base64," + java.util.Base64.getEncoder().encodeToString(o.toByteArray()); }
        catch (IOException e) { return null; }
    }
    public static Image createImage(int w, int h) {
        if (w <= 0 || h <= 0) throw new IllegalArgumentException(w + "x" + h);
        BufferedImage b = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = b.createGraphics(); g.setColor(java.awt.Color.WHITE); g.fillRect(0, 0, w, h); g.dispose();
        return new Image(b, true);
    }
    public static Image createImage(Image src) { return src.mutable ? new Image(copy(src.img), false) : src; }
    public static Image createImage(byte[] d, int off, int len) {
        BufferedImage b;
        try { b = ImageIO.read(new ByteArrayInputStream(d, off, len)); }
        catch (IOException e) { throw new IllegalArgumentException("bad image: " + e.getMessage()); }
        if (b == null) throw new IllegalArgumentException("bad image");
        runner.ImageSaver.save(d, off, len);
        return new Image(copy(b), false);
    }
    public static Image createImage(String name) throws IOException {
        if (name == null) throw new NullPointerException();
        return createImage(runner.GameLoader.current.getResourceAsStream(name.startsWith("/") ? name.substring(1) : name));
    }
    public static Image createImage(InputStream in) throws IOException {
        if (in == null) throw new IOException("image not found");
        byte[] d = null;
        if (runner.ImageSaver.ON && in instanceof ByteArrayInputStream) { in.mark(0); d = in.readAllBytes(); in.reset(); } // other streams could block
        BufferedImage b = ImageIO.read(in);
        if (b == null) throw new IOException("bad image");
        if (d != null) runner.ImageSaver.save(d, 0, d.length);
        return new Image(copy(b), false);
    }
    public static Image createImage(Image s, int x, int y, int w, int h, int transform) {
        boolean swap = transform >= 4;
        BufferedImage b = new BufferedImage(swap ? h : w, swap ? w : h, BufferedImage.TYPE_INT_ARGB);
        Graphics g = new Graphics(b); g.drawRegion(s, x, y, w, h, transform, 0, 0, 20); g.dispose();
        return new Image(b, false);
    }
    /** Mutable image filled with an ARGB colour, for the Nokia API. */
    public static Image filled(int w, int h, int argb) {
        BufferedImage b = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int[] row = new int[w]; java.util.Arrays.fill(row, argb);
        for (int y = 0; y < h; y++) b.setRGB(0, y, w, 1, row, 0, w);
        return new Image(b, true);
    }
    public static Image createRGBImage(int[] rgb, int w, int h, boolean alpha) {
        BufferedImage b = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        if (rgb.length < w * h) throw new ArrayIndexOutOfBoundsException();
        int[] c = new int[w * h];
        for (int i = 0; i < c.length; i++) c[i] = alpha ? rgb[i] : rgb[i] | 0xFF000000;
        b.setRGB(0, 0, w, h, c, 0, w);
        return new Image(b, false);
    }
    public Graphics getGraphics() {
        if (!mutable) throw new IllegalStateException("immutable image");
        return new Graphics(img);
    }
    public void getRGB(int[] out, int off, int scan, int x, int y, int w, int h) { if (w > 0 && h > 0) img.getRGB(x, y, w, h, out, off, scan); }
    public int getWidth() { return img.getWidth(); }
    public int getHeight() { return img.getHeight(); }
    public boolean isMutable() { return mutable; }
}
