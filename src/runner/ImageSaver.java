package runner;
import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/** Optional (SAVE_IMAGES=1): keeps a copy of every image the game decodes that is not already plain in its jar, such as monsters sent by the server. */
public final class ImageSaver {
    private ImageSaver() {}
    public static final boolean ON = "1".equals(System.getenv("SAVE_IMAGES"));
    private static final int MAX_FILES = 5000, MAX_BYTES = 1 << 20; // the server decides what arrives, so limit the disk use
    private static final byte[] PNG = {(byte) 137, 'P', 'N', 'G', 13, 10, 26, 10};
    private static Set<String> seen; private static File dir; private static int count;

    /** Call after the image was decoded. Never fails, so it cannot disturb the game. */
    public static synchronized void save(byte[] d, int off, int len) {
        if (!ON) return;
        try {
            if (seen == null) init();
            int end = pngEnd(d, off, off + len);
            if (end > 0) len = end - off;
            if (len > MAX_BYTES || count >= MAX_FILES || !seen.add(hash(d, off, len))) return;
            File f = new File(dir, hash(d, off, len) + (end > 0 ? ".png" : d[off] == 'G' ? ".gif" : ".jpg"));
            if (f.exists()) return;
            File t = File.createTempFile("tam", ".tmp", dir); // several windows may save the same image
            try {
                try (FileOutputStream o = new FileOutputStream(t)) { o.write(d, off, len); }
                Files.move(t.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } finally { t.delete(); }
            if (++count == MAX_FILES) System.out.println("[anh] " + dir + " da du " + MAX_FILES + " anh, ngung luu");
        } catch (IOException | RuntimeException e) { System.out.println("[anh] khong luu duoc: " + e); }
    }
    private static void init() throws IOException {
        seen = new HashSet<>();
        for (byte[] b : GameLoader.current.files.values())
            for (int i = 0; i + PNG.length <= b.length; i++) {
                int e = b[i] == PNG[0] ? pngEnd(b, i, b.length) : -1;
                if (e > 0) { seen.add(hash(b, i, e - i)); i = e - 1; }
            }
        File g = Host.dataDir; if (g.getName().startsWith("cua-so-")) g = g.getParentFile(); // all windows of a game share a folder
        String root = System.getenv("DATA_DIR");
        dir = new File(new File(root == null || root.isBlank() ? "data" : root, "anh"), g.getName());
        Files.createDirectories(dir.toPath());
        String[] old = dir.list(); count = old == null ? 0 : old.length;
    }
    /** End of the PNG starting at i, or -1 if there is no complete one. */
    private static int pngEnd(byte[] b, int i, int limit) {
        if (limit - i < PNG.length || !Arrays.equals(b, i, i + PNG.length, PNG, 0, PNG.length)) return -1;
        for (long q = i + PNG.length; q + 12 <= limit; ) {
            int p = (int) q; long n = (b[p] & 255L) << 24 | (b[p + 1] & 255) << 16 | (b[p + 2] & 255) << 8 | b[p + 3] & 255;
            q += 12 + n; if (q > limit) return -1;
            if (b[p + 4] == 'I' && b[p + 5] == 'E' && b[p + 6] == 'N' && b[p + 7] == 'D') return (int) q;
        }
        return -1;
    }
    private static String hash(byte[] d, int off, int len) {
        try { MessageDigest m = MessageDigest.getInstance("SHA-256"); m.update(d, off, len); return HexFormat.of().formatHex(m.digest(), 0, 8); }
        catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}
