package web;
import java.io.*;
import java.lang.ref.SoftReference;
import java.util.*;
import java.util.zip.*;

/** The .jar folder: contents and compatibility checks, both cached until the file changes. */
final class Games {
    private static final class Entry { long stamp; SoftReference<Map<String, byte[]>> files = new SoftReference<>(null); Collection<String> missing; String error; }
    private final File dir; private final Map<String, Entry> cache = new HashMap<>();
    Games(File dir) { this.dir = dir; }
    static String base(String jar) { return jar.replaceAll("(?i)\\.jar$", ""); }
    List<String> names() {
        String[] n = dir.list((d, s) -> s.toLowerCase().endsWith(".jar")); if (n == null) return List.of();
        Arrays.sort(n, Comparator.comparing(Games::key)); return List.of(n);
    }
    private static String key(String s) { // natural order: 2 before 10
        StringBuilder b = new StringBuilder();
        for (String p : s.toLowerCase().split("(?<=\\d)(?=\\D)|(?<=\\D)(?=\\d)")) b.append(p.matches("\\d{1,9}") ? String.format("%010d", Long.parseLong(p)) : p);
        return b.toString();
    }
    /** Only names that are really in the folder, so a request cannot reach other files. */
    private File file(String jar) throws IOException { if (!names().contains(jar)) throw new FileNotFoundException("Không có game " + jar); return new File(dir, jar); }
    private Entry entry(String jar) throws IOException {
        File f = file(jar); long s = f.lastModified() ^ f.length() << 20; Entry e = cache.get(jar);
        if (e == null || e.stamp != s) { e = new Entry(); e.stamp = s; cache.put(jar, e); }
        return e;
    }
    synchronized Map<String, byte[]> files(String jar) throws IOException {
        Entry e = entry(jar); Map<String, byte[]> m = e.files.get();
        if (m == null) {
            m = new HashMap<>(); long total = 0;
            try (ZipFile z = new ZipFile(file(jar))) {
                for (ZipEntry q : Collections.list(z.entries())) if (!q.isDirectory()) {
                    byte[] b; try (InputStream in = z.getInputStream(q)) { b = in.readNBytes(32 << 20); }
                    if ((total += b.length) > 64 << 20) throw new IOException("File .jar quá lớn"); m.put(q.getName(), b);
                }
            }
            e.files = new SoftReference<>(m);
        }
        return m;
    }
    synchronized String json(String jar) {
        String err = null; Collection<String> miss = List.of();
        try { Entry e = entry(jar); if (e.missing == null && e.error == null) try { e.missing = runner.Scanner.missing(file(jar)); } catch (IOException | RuntimeException x) { e.error = "Không đọc được file"; } err = e.error; if (e.missing != null) miss = e.missing; }
        catch (IOException e) { err = e.getMessage(); }
        List<String> q = new ArrayList<>(); for (String s : miss) q.add(runner.Json.q(s));
        return "{\"name\":" + runner.Json.q(jar) + ",\"error\":" + runner.Json.q(err) + ",\"missing\":" + runner.Json.list(q) + "}";
    }
}
