package javax.microedition.lcdui;
import java.awt.image.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import javax.microedition.midlet.MIDlet;
import runner.*;

/** The phone screen, kept in memory. All game callbacks run on one thread, as on a real phone. */
public class Display {
    static int width, height;
    private static final Display INSTANCE = new Display();
    private static volatile Displayable current;
    private static BufferedImage back; private static int[] backPx, front;
    private static final Object FRONT_LOCK = new Object();
    private static volatile int frameVersion = -1;
    private static final AtomicInteger uiVersion = new AtomicInteger(), screenId = new AtomicInteger();
    private static final AtomicBoolean pending = new AtomicBoolean();
    private static volatile Thread gameThread; private static ExecutorService events;
    private static final Canvas STD_KEYS = new Canvas() { @Override protected void paint(Graphics g) {} };

    private static final class Notice { final int id = screenId.incrementAndGet(); String title, text, link; Alert alert; java.util.List<Command> cmds; }
    private static final Map<Integer, Notice> notices = new ConcurrentSkipListMap<>();

    public static Display getDisplay(MIDlet m) { return INSTANCE; }
    public static Displayable current() { return current; }
    public Displayable getCurrent() { return current; }

    // ----- called by the host -----
    public static void open(int w, int h) {
        width = w; height = h; back = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        backPx = ((DataBufferInt) back.getRaster().getDataBuffer()).getData(); front = new int[w * h];
        events = Executors.newSingleThreadExecutor(r -> gameThread = new Thread(Host.group(), r, "midp-events", 256 << 10));
    }
    public static void shutdown() { events.shutdownNow(); }
    public static void post(Runnable r) {
        try { events.execute(() -> { if (!Host.isClosed()) try { r.run(); } catch (Throwable t) { if (!Host.isClosed()) t.printStackTrace(); } }); }
        catch (RejectedExecutionException ignored) {}
    }
    public static int frameVersion() { return frameVersion; }
    public static int uiVersion() { return uiVersion.get(); }
    public static int frame(int[] out) { synchronized (FRONT_LOCK) { System.arraycopy(front, 0, out, 0, front.length); return frameVersion; } }
    private static void shown() { frameVersion++; Host.changed(); }

    private static int held, latched;
    private static synchronized void track(int kind, int action) {
        if (action == 0) return;
        if (kind == 0) { held |= 1 << action; latched |= 1 << action; } else if (kind == 1) held &= ~(1 << action);
    }
    /** For GameCanvas: keys down now or pressed since the last call. */
    public static int keyStates() { Host.check(); synchronized (Display.class) { int r = held | latched; latched = 0; return r; } }
    /** For GameCanvas: shows part of an off-screen buffer at once. */
    public static void flush(Canvas c, Image i, int x, int y, int w, int h) {
        Host.check();
        if (c != current) return;
        int x1 = Math.min(width, x + w), y1 = Math.min(height, y + h); x = Math.max(0, x); y = Math.max(0, y);
        if (x >= x1 || y >= y1) return;
        synchronized (FRONT_LOCK) { i.img.getRGB(x, y, x1 - x, y1 - y, front, y * width + x, width); shown(); }
    }
    public static void key(int kind, int code) {
        if (current instanceof Canvas) track(kind, STD_KEYS.getGameAction(code));
        post(() -> {
            Displayable d = current;
            if (!(d instanceof Canvas)) return;
            Canvas c = (Canvas) d;
            if (c.suppressKeys && STD_KEYS.getGameAction(code) != 0) return;
            if (kind == 0) c.keyPressed(code); else if (kind == 1) c.keyReleased(code); else c.keyRepeated(code);
        });
    }
    public static void pointer(int kind, int x, int y) {
        int px = Math.max(0, Math.min(width - 1, x)), py = Math.max(0, Math.min(height - 1, y));
        post(() -> {
            Displayable d = current;
            if (!(d instanceof Canvas)) return;
            Canvas c = (Canvas) d;
            if (kind == 0) c.pointerPressed(px, py); else if (kind == 1) c.pointerReleased(px, py); else c.pointerDragged(px, py);
        });
    }

    // ----- text screens, shown by the web page -----
    private static int currentId;
    static void dirty(Displayable d) { if (d == current) { uiVersion.incrementAndGet(); Host.changed(); } }
    public static String ui() {
        Displayable d = current; StringBuilder b = new StringBuilder("{\"id\":").append(currentId);
        if (d != null) {
            b.append(",\"title\":").append(Json.q(d.title)).append(",\"cmds\":").append(Displayable.labels(d.commands));
            String s = d.describe(); if (s != null) b.append(',').append(s);
        }
        java.util.List<String> l = new ArrayList<>();
        for (Notice n : notices.values()) l.add("{\"id\":" + n.id + ",\"title\":" + Json.q(n.title) + ",\"text\":" + Json.q(n.text) + ",\"link\":" + Json.q(n.link) + ",\"cmds\":" + Displayable.labels(n.cmds) + "}");
        return b.append(",\"notices\":").append(Json.list(l)).append('}').toString();
    }
    private static void add(Notice n) {
        while (notices.size() >= 5) notices.remove(notices.keySet().iterator().next()); // nobody may be watching
        notices.put(n.id, n); uiVersion.incrementAndGet(); Host.changed();
    }
    public static void notice(String title, String text, String link) {
        Notice n = new Notice(); n.title = title; n.text = text; n.link = link; n.cmds = Collections.singletonList(Alert.DISMISS_COMMAND); add(n);
    }
    /** "id op args"; ignored when that screen is no longer the one shown. */
    public static void input(String line) {
        String[] a = line.split(" ", 3); int id = Integer.parseInt(a[0]); String op = a[1], arg = a.length > 2 ? a[2] : "";
        post(() -> {
            if (op.equals("a")) {
                Notice n = notices.remove(id); if (n == null) return;
                uiVersion.incrementAndGet(); Host.changed(); int i = Integer.parseInt(arg);
                if (n.alert != null && n.alert.listener != null && i >= 0 && i < n.cmds.size()) n.alert.listener.commandAction(n.cmds.get(i), n.alert);
                return;
            }
            Displayable d = current; if (id != currentId || d == null) return;
            if (op.equals("b")) { int i = Integer.parseInt(arg); CommandListener l = d.listener; if (l != null && i >= 0 && i < d.commands.size()) l.commandAction(d.commands.get(i), d); }
            else d.input(op, arg);
        });
    }

    // ----- MIDP API -----
    public void callSerially(Runnable r) { post(r); }
    public boolean vibrate(int ms) { return false; }
    public boolean flashBacklight(int ms) { return false; }
    public boolean isColor() { return true; }
    public int numColors() { return 1 << 24; }
    public int numAlphaLevels() { return 256; }
    public int getBestImageWidth(int t) { return 16; }
    public int getBestImageHeight(int t) { return 16; }
    public int getColor(int spec) { return spec == 0 || spec == 3 ? 0xFFFFFF : 0; }
    public void setCurrentItem(Item i) { if (i.form != null) setCurrent(i.form); }
    public void setCurrent(Alert a, Displayable next) {
        if (next != null) setCurrent(next);
        Notice n = new Notice(); n.title = a.title; n.text = a.text; n.alert = a;
        n.cmds = a.commands.isEmpty() ? Collections.singletonList(Alert.DISMISS_COMMAND) : new ArrayList<>(a.commands); add(n);
    }
    public void setCurrent(Displayable d) {
        if (d == null || d == current) return;
        if (d instanceof Alert) { setCurrent((Alert) d, null); return; }
        Displayable old = current; synchronized (Display.class) { held = latched = 0; currentId = screenId.incrementAndGet(); } current = d;
        if (old instanceof Canvas) post(((Canvas) old)::hideNotify);
        if (d instanceof Canvas) { post(((Canvas) d)::showNotify); requestPaint((Canvas) d); }
        dirty(d);
    }
    static void requestPaint(Canvas c) {
        Host.check();
        if (c == current && pending.compareAndSet(false, true)) post(Display::paintNow);
    }
    static void servicePaint(Canvas c) {
        Host.check();
        if (c != current || !pending.get()) return;
        if (Thread.currentThread() == gameThread) { paintNow(); return; }
        CountDownLatch done = new CountDownLatch(1);
        post(done::countDown); // the pending paint is queued ahead of this
        try { done.await(1, TimeUnit.SECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
    private static void paintNow() {
        if (!pending.getAndSet(false)) return;
        Displayable d = current;
        if (!(d instanceof Canvas)) return;
        Graphics g = new Graphics(back);
        try { ((Canvas) d).paint(g); } finally { g.dispose(); }
        synchronized (FRONT_LOCK) { System.arraycopy(backPx, 0, front, 0, front.length); shown(); }
    }
}
