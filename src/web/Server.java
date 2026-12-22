package web;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Small HTTP server: login, the page, the API and the WebSockets. */
public final class Server {
    private static String env(String k, String d) { String v = System.getenv(k); return v == null || v.isBlank() ? d : v; }
    private static final File DATA = new File(env("DATA_DIR", "data"));
    private static final int MAX = Integer.parseInt(env("MAX_WINDOWS", "20"));
    private static final Games GAMES = new Games(new File(env("GAMES_DIR", "games")));
    private static final Map<Integer, Session> SESSIONS = new ConcurrentSkipListMap<>();
    private static final AtomicInteger NEXT = new AtomicInteger();
    private static final Set<String> TOKENS = ConcurrentHashMap.newKeySet();
    private static final SecureRandom RANDOM = new SecureRandom();
    private static String password; private static byte[] page, login;

    public static void main(String[] a) throws Exception {
        password = env("APP_PASSWORD", null);
        if (password == null) { password = token().substring(0, 12); System.out.println("Chua dat APP_PASSWORD. Mat khau tam: " + password); }
        System.setProperty("microedition.platform", "Nokia6233/05.10"); System.setProperty("microedition.configuration", "CLDC-1.1");
        System.setProperty("microedition.profiles", "MIDP-2.0"); System.setProperty("microedition.encoding", "UTF-8"); System.setProperty("microedition.locale", "vi-VN");
        Path web = Path.of(env("WEB_DIR", "web")); page = Files.readAllBytes(web.resolve("index.html")); login = Files.readAllBytes(web.resolve("login.html"));
        Runtime.getRuntime().addShutdownHook(new Thread(() -> { // let games save when the container stops
            List<Thread> l = new ArrayList<>(); for (Session s : SESSIONS.values()) { Thread t = new Thread(s.phone()::stop); t.start(); l.add(t); }
            for (Thread t : l) try { t.join(3000); } catch (InterruptedException ignored) {}
        }));
        ExecutorService pool = new ThreadPoolExecutor(0, 200, 20, TimeUnit.SECONDS, new SynchronousQueue<>(), r -> new Thread(null, r, "http", 256 << 10));
        try (ServerSocket ss = new ServerSocket(Integer.parseInt(env("PORT", "8080")), 50)) {
            System.out.println("San sang o cong " + ss.getLocalPort());
            while (true) { java.net.Socket c = ss.accept(); try { pool.execute(() -> serve(c)); } catch (RejectedExecutionException e) { c.close(); } }
        }
    }
    private static String token() { byte[] b = new byte[24]; RANDOM.nextBytes(b); return Base64.getUrlEncoder().withoutPadding().encodeToString(b); }

    private static final class Request { String method, path; final Map<String, String> head = new HashMap<>(), args = new HashMap<>(); }
    private static final class Bad extends Exception { final int code; Bad(int code, String m) { super(m); this.code = code; } }

    private static void serve(java.net.Socket c) {
        try (c) {
            c.setSoTimeout(15000); c.setTcpNoDelay(true);
            InputStream in = new BufferedInputStream(c.getInputStream(), 4096); OutputStream out = c.getOutputStream();
            Request q = new Request();
            try { parse(in, q); route(q, c, in, out); }
            catch (Bad e) { reply(out, e.code, "text/plain; charset=utf-8", e.getMessage().getBytes(StandardCharsets.UTF_8), ""); }
        } catch (IOException | RuntimeException ignored) {}
    }
    private static String line(InputStream in, int[] left) throws IOException, Bad {
        StringBuilder b = new StringBuilder();
        for (int x; (x = in.read()) != '\n'; ) { if (x < 0) throw new EOFException(); if (--left[0] < 0) throw new Bad(431, "Yêu cầu quá dài"); if (x != '\r') b.append((char) x); }
        return b.toString();
    }
    private static void args(Request q, String s) {
        for (String p : s.split("&")) { int i = p.indexOf('='); if (i > 0) q.args.put(URLDecoder.decode(p.substring(0, i), StandardCharsets.UTF_8), URLDecoder.decode(p.substring(i + 1), StandardCharsets.UTF_8)); }
    }
    private static void parse(InputStream in, Request q) throws IOException, Bad {
        int[] left = {16384}; String[] first = line(in, left).split(" "); if (first.length != 3) throw new Bad(400, "Yêu cầu sai");
        q.method = first[0]; int m = first[1].indexOf('?'); q.path = m < 0 ? first[1] : first[1].substring(0, m); if (m >= 0) args(q, first[1].substring(m + 1));
        for (String s; !(s = line(in, left)).isEmpty(); ) { int i = s.indexOf(':'); if (i > 0) q.head.put(s.substring(0, i).toLowerCase(), s.substring(i + 1).trim()); }
        if (q.method.equals("POST")) { int n = Integer.parseInt(q.head.getOrDefault("content-length", "0")); if (n < 0 || n > 8192) throw new Bad(413, "Quá lớn"); args(q, new String(in.readNBytes(n), StandardCharsets.UTF_8)); }
    }
    private static void reply(OutputStream out, int code, String type, byte[] body, String extra) throws IOException {
        String h = "HTTP/1.1 " + code + " X\r\nContent-Type: " + type + "\r\nContent-Length: " + body.length + "\r\nConnection: close\r\nCache-Control: no-store\r\nX-Content-Type-Options: nosniff\r\nX-Frame-Options: DENY\r\nReferrer-Policy: no-referrer\r\n"
                + "Content-Security-Policy: default-src 'self'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src 'self' data:\r\n" + extra + "\r\n";
        out.write(h.getBytes(StandardCharsets.ISO_8859_1)); out.write(body); out.flush();
    }
    private static boolean signedIn(Request q) { for (String s : q.head.getOrDefault("cookie", "").split("; *")) if (s.startsWith("sid=") && TOKENS.contains(s.substring(4))) return true; return false; }
    /** Requests from other sites are refused. */
    private static void sameSite(Request q) throws Bad { String o = q.head.get("origin"); if (o != null && !o.replaceFirst("^https?://", "").equals(q.head.get("host"))) throw new Bad(403, "Sai nguồn"); }

    private static void route(Request q, java.net.Socket c, InputStream in, OutputStream out) throws IOException, Bad {
        boolean post = q.method.equals("POST"), ok = signedIn(q);
        if (q.path.equals("/health")) { reply(out, 200, "text/plain", new byte[]{'o', 'k'}, ""); return; }
        if (q.path.equals("/") && !post) { reply(out, 200, "text/html; charset=utf-8", ok ? page : login, ""); return; }
        sameSite(q);
        if (q.path.equals("/login") && post) { login(q, out); return; }
        if (!ok) throw new Bad(401, "Chưa đăng nhập");
        if (q.path.equals("/ws")) { upgrade(q, c, in, out); return; }
        String json;
        if (q.path.equals("/api/state") && !post) json = state();
        else if (q.path.equals("/api/start") && post) json = start(q);
        else if (q.path.equals("/api/stop") && post) { Session s = SESSIONS.get(number(q, "id", 0, Integer.MAX_VALUE)); if (s != null) stop(s); json = state(); }
        else if (q.path.equals("/api/stop-all") && post) { stopAll(); json = state(); }
        else throw new Bad(404, "Không có trang này");
        reply(out, 200, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8), "");
    }
    private static synchronized boolean matches(String p) { // one attempt at a time, slow when wrong
        boolean ok = MessageDigest.isEqual(p.getBytes(StandardCharsets.UTF_8), password.getBytes(StandardCharsets.UTF_8));
        if (!ok) try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
        return ok;
    }
    private static void login(Request q, OutputStream out) throws IOException, Bad {
        if (!matches(q.args.getOrDefault("password", ""))) throw new Bad(401, "Sai mật khẩu");
        if (TOKENS.size() > 100) TOKENS.clear();
        String t = token(); TOKENS.add(t);
        String secure = "https".equals(q.head.get("x-forwarded-proto")) ? "; Secure" : "";
        reply(out, 200, "text/plain", new byte[0], "Set-Cookie: sid=" + t + "; HttpOnly; SameSite=Strict; Path=/; Max-Age=2592000" + secure + "\r\n");
    }
    private static int number(Request q, String k, int lo, int hi) throws Bad {
        try { int v = Integer.parseInt(q.args.get(k)); if (v >= lo && v <= hi) return v; } catch (NumberFormatException ignored) {}
        throw new Bad(400, "Giá trị " + k + " không hợp lệ");
    }
    private static String state() {
        List<String> g = new ArrayList<>(), s = new ArrayList<>();
        for (String n : GAMES.names()) g.add(GAMES.json(n));
        for (Session x : SESSIONS.values()) if (x.ended == null) s.add(x.json()); else SESSIONS.remove(x.id);
        Runtime r = Runtime.getRuntime();
        return "{\"max\":" + MAX + ",\"heap\":" + (r.totalMemory() - r.freeMemory() >> 20) + ",\"rss\":" + rss() + ",\"games\":" + runner.Json.list(g) + ",\"sessions\":" + runner.Json.list(s) + "}";
    }
    private static long rss() {
        try { for (String l : Files.readAllLines(Path.of("/proc/self/status"))) if (l.startsWith("VmRSS")) return Long.parseLong(l.replaceAll("\\D", "")) >> 10; } catch (IOException ignored) {}
        return 0;
    }
    private static final Object START = new Object();
    private static String start(Request q) throws IOException, Bad {
        String game = q.args.getOrDefault("game", ""); int count = number(q, "count", 1, MAX), w = number(q, "w", 64, 1080), h = number(q, "h", 64, 1080), opened = 0;
        if (!GAMES.names().contains(game)) throw new Bad(404, "Không có game này");
        synchronized (START) {
            state(); // forget finished windows
            for (int slot = 1; slot <= count; slot++) {
                final int n = slot; if (SESSIONS.values().stream().anyMatch(s -> s.game.equals(game) && s.slot == n)) continue;
                if (SESSIONS.size() >= MAX) { if (opened == 0) throw new Bad(409, "Đã đạt tối đa " + MAX + " cửa sổ"); break; }
                File d = new File(DATA, "du-lieu/" + Games.base(game)); if (slot > 1) d = new File(d, "cua-so-" + slot);
                int id = NEXT.incrementAndGet();
                try { SESSIONS.put(id, new Session(id, game, slot, w, h, GAMES.files(game), d)); opened++; }
                catch (Exception e) { e.printStackTrace(); throw new Bad(500, "Không mở được: " + e.getMessage()); }
            }
        }
        if (opened == 0) throw new Bad(409, "Các cửa sổ này đang mở rồi. Muốn thêm, hãy tăng số cửa sổ.");
        return state();
    }
    private static final java.util.concurrent.atomic.AtomicBoolean GC = new java.util.concurrent.atomic.AtomicBoolean();
    private static void stop(Session s) {
        SESSIONS.remove(s.id); s.phone().stop();
        Clock.after(6000, () -> { int n = s.phone().threads(); if (n > 0) System.out.println("[canh bao] " + s.game + " (" + s.slot + ") con " + n + " luong chua dung"); if (GC.compareAndSet(false, true)) Clock.after(2000, () -> { GC.set(false); System.gc(); }); });
    }
    /** In parallel, because each game may take a moment to save. */
    private static void stopAll() {
        synchronized (START) {
            List<Thread> l = new ArrayList<>(); for (Session s : SESSIONS.values()) { Thread t = new Thread(() -> stop(s)); t.start(); l.add(t); }
            for (Thread t : l) try { t.join(3000); } catch (InterruptedException ignored) {}
        }
    }
    private static void upgrade(Request q, java.net.Socket c, InputStream in, OutputStream out) throws IOException, Bad {
        Session s = SESSIONS.get(number(q, "id", 0, Integer.MAX_VALUE)); String key = q.head.get("sec-websocket-key");
        if (key == null || q.head.get("origin") == null) throw new Bad(400, "Cần WebSocket");
        if (s == null) throw new Bad(404, "Cửa sổ đã đóng");
        try {
            String k = Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-1").digest((key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").getBytes(StandardCharsets.ISO_8859_1)));
            out.write(("HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Accept: " + k + "\r\n\r\n").getBytes(StandardCharsets.ISO_8859_1)); out.flush();
        } catch (NoSuchAlgorithmException e) { throw new IOException(e); }
        c.setSoTimeout(60000); new Socket(in, out, s).run(); // the 20 s pings make a live browser answer in time
    }
}
