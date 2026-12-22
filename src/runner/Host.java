package runner;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import javax.microedition.lcdui.Display;
import javax.microedition.midlet.MIDlet;
import web.Phone;

/** Runs one game without a screen. Loaded once per game by web.Isolated. */
public final class Host implements Phone {
    /** Thrown inside game threads after the game was closed; games do not catch Error. */
    static final class Stopped extends Error { Stopped() { super("stopped", null, false, false); } }
    public static File dataDir; public static final Map<String, String> manifest = new HashMap<>();
    private static final Set<Closeable> open = ConcurrentHashMap.newKeySet();
    private static volatile boolean closed; private static Events events; private static ThreadGroup group; private static MIDlet game;

    public static void check() { if (closed) throw new Stopped(); }
    public static boolean isClosed() { return closed; }
    public static void changed() { events.changed(); }
    public static ThreadGroup group() { return group; }
    /** Connections to close when the game stops. */
    public static <T extends Closeable> T track(T c) { open.add(c); if (closed) { shut(c); throw new Stopped(); } return c; }
    public static void untrack(Closeable c) { open.remove(c); }
    private static void shut(Closeable c) { try { c.close(); } catch (IOException ignored) {} }

    @Override public void start(Map<String, byte[]> jar, File data, int w, int h, Events ev) throws Exception {
        events = ev; dataDir = data; data.mkdirs();
        group = new ThreadGroup("game") { @Override public void uncaughtException(Thread t, Throwable e) { if (!(e instanceof Stopped)) { System.out.println("[loi] " + data.getName() + " " + t.getName()); e.printStackTrace(); } } };
        GameLoader loader = new GameLoader(jar);
        readManifest(loader.getResourceAsStream("META-INF/MANIFEST.MF"));
        String m = manifest.get("MIDlet-1");
        if (m == null || m.split(",").length < 3) throw new IOException("File .jar không khai báo MIDlet, không phải game J2ME");
        Display.open(w, h);
        Class<?> c = loader.loadClass(m.split(",")[2].trim());
        Display.post(() -> {
            try { game = (MIDlet) c.getDeclaredConstructor().newInstance(); MIDlet.start(game); }
            catch (Stopped e) { throw e; }
            catch (Throwable t) { Throwable r = t.getCause() == null ? t : t.getCause(); r.printStackTrace(); Display.notice("Game báo lỗi khi khởi động", r.toString(), null); }
        });
    }
    private static void readManifest(InputStream in) throws IOException {
        if (in == null) throw new IOException("File .jar không có MANIFEST, không phải game J2ME");
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String key = null;
            for (String s; (s = r.readLine()) != null; ) {
                int i = s.indexOf(':');
                if (s.startsWith(" ") && key != null) manifest.merge(key, s.substring(1), String::concat);
                else if (i > 0) manifest.put(key = s.substring(0, i).trim(), s.substring(i + 1).trim());
            }
        }
    }
    /** The game asked to exit, or the user closed it. */
    public static void end(String reason) {
        synchronized (Host.class) { if (closed) return; closed = true; }
        for (Closeable c : open) shut(c);
        events.ended(reason);
        Thread t = new Thread(null, () -> { // wake sleeping game threads until they notice and die
            for (int i = 0; i < 50 && group.activeCount() > 0; i++) { group.interrupt(); try { Thread.sleep(100); } catch (InterruptedException ignored) {} }
        }, "reaper", 128 << 10);
        t.setDaemon(true); t.start();
        Display.shutdown();
    }
    @Override public void stop() {
        MIDlet g = game;
        if (g != null && !closed) { // let the game save and log out first
            java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
            Display.post(() -> { try { MIDlet.stop(g); } catch (Exception ignored) {} finally { done.countDown(); } });
            try { done.await(1500, java.util.concurrent.TimeUnit.MILLISECONDS); } catch (InterruptedException ignored) {}
        }
        end("Đã đóng");
    }
    @Override public int threads() { return group == null ? 0 : group.activeCount(); }
    @Override public void key(int kind, int code) { if (!closed) Display.key(kind, code); }
    @Override public void pointer(int kind, int x, int y) { if (!closed) Display.pointer(kind, x, y); }
    @Override public void input(String line) { if (!closed) Display.input(line); }
    @Override public int frame(int[] out) { return Display.frame(out); }
    @Override public int frameVersion() { return Display.frameVersion(); }
    @Override public String ui() { return Display.ui(); }
    @Override public int uiVersion() { return Display.uiVersion(); }
    /** Shows the address to the user instead of opening it on the server. */
    public static boolean openLink(String url) {
        boolean web = url.matches("(?i)https?://.*");
        Display.notice(web ? "Game muốn mở trang web" : "Đã chặn yêu cầu của game", url, web ? url : null);
        return false;
    }
}
