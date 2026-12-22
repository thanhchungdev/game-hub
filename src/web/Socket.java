package web;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.*;

/** WebSocket for one game window: input comes in, changed parts of the screen go out. */
final class Socket {
    private final DataInputStream in; private final OutputStream out; private final Session s;
    private boolean ready = true, closed; // guarded by s
    Socket(InputStream in, OutputStream out, Session s) { this.in = new DataInputStream(in); this.out = out; this.s = s; }

    void run() {
        Thread t = new Thread(null, this::write, "ws-out-" + s.id, 128 << 10); t.setDaemon(true); t.start();
        try { for (String m; (m = read()) != null; ) handle(m); } catch (IOException | RuntimeException ignored) {}
        synchronized (s) { closed = true; s.notifyAll(); }
        try { t.join(2000); } catch (InterruptedException ignored) {}
    }
    private void handle(String m) {
        char c = m.charAt(0);
        if (c == 'n') { synchronized (s) { ready = true; s.notifyAll(); } return; }
        if (c == 'u') { s.phone().input(m.substring(1)); return; }
        String[] a = m.substring(1).split(" "); int kind = Integer.parseInt(a[0]);
        if (kind < 0 || kind > 2) return;
        if (c == 'k') s.phone().key(kind, Integer.parseInt(a[1])); else if (c == 'p') s.phone().pointer(kind, Integer.parseInt(a[1]), Integer.parseInt(a[2]));
    }
    private String read() throws IOException {
        ByteArrayOutputStream msg = new ByteArrayOutputStream();
        while (true) {
            int b0 = in.readUnsignedByte(), b1 = in.readUnsignedByte(), op = b0 & 15; long len = b1 & 127;
            if (len == 126) len = in.readUnsignedShort(); else if (len == 127) len = in.readLong();
            if ((b1 & 128) == 0 || len < 0 || len + msg.size() > 65536) return null; // browsers always mask
            byte[] mask = new byte[4], d = new byte[(int) len]; in.readFully(mask); in.readFully(d);
            for (int i = 0; i < d.length; i++) d[i] ^= mask[i & 3];
            if (op == 8) return null;
            if (op == 9) { send(10, d, d.length); continue; }
            if (op == 10) continue;
            msg.write(d, 0, d.length);
            if ((b0 & 128) != 0) { if (msg.size() == 0) { continue; } return msg.toString(StandardCharsets.UTF_8); }
        }
    }
    private synchronized void send(int op, byte[] d, int n) throws IOException {
        byte[] h = n < 126 ? new byte[]{(byte) (128 | op), (byte) n} : n < 65536 ? new byte[]{(byte) (128 | op), 126, (byte) (n >> 8), (byte) n}
                : new byte[]{(byte) (128 | op), 127, 0, 0, 0, 0, (byte) (n >> 24), (byte) (n >> 16), (byte) (n >> 8), (byte) n};
        out.write(h); out.write(d, 0, n); out.flush();
    }
    private void text(String t) throws IOException { byte[] b = t.getBytes(StandardCharsets.UTF_8); send(1, b, b.length); }

    private void write() {
        Phone p = s.phone(); int[] now = new int[s.w * s.h], last = new int[s.w * s.h]; java.util.Arrays.fill(last, 1); // differs from any colour
        int frame = -1, ui = -1; Encoder enc = new Encoder(s.w, s.h);
        try {
            while (true) {
                boolean draw;
                synchronized (s) {
                    long until = System.currentTimeMillis() + 20000;
                    while (!closed && s.ended == null && p.uiVersion() == ui && !(ready && p.frameVersion() != frame)) {
                        long left = until - System.currentTimeMillis(); if (left <= 0) break; s.wait(left);
                    }
                    if (closed) return;
                    draw = ready && p.frameVersion() != frame;
                }
                if (s.ended != null) { text("E" + s.ended); return; }
                if (p.uiVersion() != ui) { ui = p.uiVersion(); text("U" + p.ui()); }
                else if (!draw) send(9, new byte[0], 0); // keeps idle connections open through proxies
                if (draw) {
                    frame = p.frame(now); int n = enc.encode(now, last);
                    if (n > 0) { synchronized (s) { ready = false; } send(2, enc.out, n); int[] t = last; last = now; now = t; }
                }
            }
        } catch (IOException | InterruptedException ignored) {
        } finally { enc.end(); try { in.close(); } catch (IOException ignored) {} }
    }

    /** Changed rectangle: x, y, w, h (16 bit each), colour count (0 = RGB), then the deflated palette and pixels. */
    private static final class Encoder {
        private final int w, h; private final Deflater z = new Deflater(1); private final byte[] raw; byte[] out;
        private final int[] keys = new int[1024]; private final short[] vals = new short[1024];
        Encoder(int w, int h) { this.w = w; this.h = h; raw = new byte[w * h * 3 + 768]; out = new byte[w * h / 2 + 1024]; }
        void end() { z.end(); }
        int encode(int[] a, int[] b) {
            int y0 = 0, y1 = h - 1, x0 = w, x1 = -1;
            while (y0 < h && java.util.Arrays.equals(a, y0 * w, y0 * w + w, b, y0 * w, y0 * w + w)) y0++;
            if (y0 == h) return 0;
            while (java.util.Arrays.equals(a, y1 * w, y1 * w + w, b, y1 * w, y1 * w + w)) y1--;
            for (int y = y0; y <= y1; y++) {
                int o = y * w; for (int x = 0; x < x0; x++) if (a[o + x] != b[o + x]) x0 = x;
                for (int x = w - 1; x > x1; x--) if (a[o + x] != b[o + x]) x1 = x;
            }
            int cw = x1 - x0 + 1, n = 0, len = cw * (y1 - y0 + 1), k = 768; java.util.Arrays.fill(vals, (short) -1);
            colours:
            for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
                int c = a[y * w + x] & 0xFFFFFF, q = (c * 0x9E3779B1) >>> 22;
                while (vals[q] >= 0 && keys[q] != c) q = q + 1 & 1023;
                if (vals[q] < 0) {
                    if (n == 255) { n = 0; break colours; }
                    keys[q] = c; vals[q] = (short) n; raw[n * 3] = (byte) (c >> 16); raw[n * 3 + 1] = (byte) (c >> 8); raw[n * 3 + 2] = (byte) c; n++;
                }
                raw[k++] = (byte) vals[q];
            }
            z.reset();
            if (n == 0) { int j = 0; for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) { int c = a[y * w + x]; raw[j++] = (byte) (c >> 16); raw[j++] = (byte) (c >> 8); raw[j++] = (byte) c; } z.setInput(raw, 0, j); }
            else { System.arraycopy(raw, 768, raw, n * 3, len); z.setInput(raw, 0, n * 3 + len); }
            z.finish(); int[] head = {x0, y0, cw, y1 - y0 + 1}; for (int i = 0; i < 4; i++) { out[i * 2] = (byte) (head[i] >> 8); out[i * 2 + 1] = (byte) head[i]; } out[8] = (byte) n;
            int at = 9; while (!z.finished()) { if (at == out.length) out = java.util.Arrays.copyOf(out, at * 2); at += z.deflate(out, at, out.length - at); }
            return at;
        }
    }
}
