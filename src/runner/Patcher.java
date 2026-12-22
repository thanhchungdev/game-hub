package runner;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;

/**
 * Games call "".getClass().getResourceAsStream("/x"). Desktop Java looks for that inside java.base and
 * returns null, so each such invokevirtual becomes an invokestatic of Res.open (same length, same stack).
 */
final class Patcher {
    private Patcher() {}
    static byte[] patch(byte[] d) throws IOException {
        d = owners(rename(d));
        ByteBuffer b = ByteBuffer.wrap(d);
        b.position(8);
        int n = b.getShort() & 0xFFFF;
        int[] tag = new int[n], p = new int[n]; String[] utf = new String[n];
        for (int i = 1; i < n; i++) {
            tag[i] = b.get(); p[i] = b.position();
            switch (tag[i]) {
                case 1: int l = b.getShort() & 0xFFFF; utf[i] = new String(d, b.position(), l, "UTF-8"); b.position(b.position() + l); break;
                case 7: case 8: b.position(b.position() + 2); break;
                case 5: case 6: b.position(b.position() + 8); i++; break;
                default: b.position(b.position() + 4);
            }
        }
        int cpEnd = b.position();
        Set<Integer> hits = new HashSet<>();
        for (int i = 1; i < n; i++) if (tag[i] == 10) {
            int c = b.getShort(p[i]) & 0xFFFF, nt = b.getShort(p[i] + 2) & 0xFFFF;
            if ("java/lang/Class".equals(utf[b.getShort(p[c]) & 0xFFFF]) && "getResourceAsStream".equals(utf[b.getShort(p[nt]) & 0xFFFF])) hits.add(i);
        }
        if (hits.isEmpty()) return d;

        b.position(cpEnd + 6);
        b.position(b.position() + 2 + 2 * (b.getShort(b.position()) & 0xFFFF)); // interfaces
        for (int kind = 0; kind < 2; kind++) // fields, then methods
            for (int m = b.getShort() & 0xFFFF; m > 0; m--) {
                b.position(b.position() + 6);
                for (int a = b.getShort() & 0xFFFF; a > 0; a--) {
                    String name = utf[b.getShort() & 0xFFFF]; int len = b.getInt(), at = b.position();
                    if ("Code".equals(name)) code(b, at + 8, b.getInt(at + 4), hits, n + 5);
                    b.position(at + len);
                }
            }
        ByteArrayOutputStream bo = new ByteArrayOutputStream(); DataOutputStream o = new DataOutputStream(bo);
        o.write(d, 0, 8); o.writeShort(n + 6); o.write(d, 10, cpEnd - 10);
        o.writeByte(1); o.writeUTF("runner/Res");                                                       // n
        o.writeByte(7); o.writeShort(n);                                                                // n+1
        o.writeByte(1); o.writeUTF("open");                                                             // n+2
        o.writeByte(1); o.writeUTF("(Ljava/lang/Class;Ljava/lang/String;)Ljava/io/InputStream;");       // n+3
        o.writeByte(12); o.writeShort(n + 2); o.writeShort(n + 3);                                      // n+4
        o.writeByte(10); o.writeShort(n + 1); o.writeShort(n + 4);                                      // n+5
        o.write(d, cpEnd, d.length - cpEnd);
        return bo.toByteArray();
    }
    /** Makes Thread.sleep, System.exit and System.currentTimeMillis call the methods of the same name in Sys. */
    private static byte[] owners(byte[] src) throws IOException {
        byte[] d = src.clone(); // the original is shared between games
        ByteBuffer b = ByteBuffer.wrap(d); int n = b.getShort(8) & 0xFFFF, at = 10; int[] tag = new int[n], p = new int[n]; String[] utf = new String[n];
        for (int i = 1; i < n; i++) {
            tag[i] = d[at++]; p[i] = at;
            if (tag[i] == 1) { int l = b.getShort(at) & 0xFFFF; utf[i] = new String(d, at + 2, l, "UTF-8"); at += 2 + l; }
            else if (tag[i] == 7 || tag[i] == 8) at += 2; else if (tag[i] == 5 || tag[i] == 6) { at += 8; i++; } else at += 4;
        }
        boolean hit = false;
        for (int i = 1; i < n; i++) if (tag[i] == 10) {
            int nt = b.getShort(p[i] + 2) & 0xFFFF;
            String k = utf[b.getShort(p[b.getShort(p[i]) & 0xFFFF]) & 0xFFFF] + "." + utf[b.getShort(p[nt]) & 0xFFFF] + utf[b.getShort(p[nt] + 2) & 0xFFFF];
            if (k.equals("java/lang/Thread.sleep(J)V") || k.equals("java/lang/System.exit(I)V") || k.equals("java/lang/System.gc()V") || k.equals("java/lang/System.currentTimeMillis()J")) { b.putShort(p[i], (short) (n + 1)); hit = true; }
        }
        if (!hit) return d;
        ByteArrayOutputStream bo = new ByteArrayOutputStream(d.length + 16); DataOutputStream o = new DataOutputStream(bo);
        o.write(d, 0, 8); o.writeShort(n + 2); o.write(d, 10, at - 10); o.writeByte(1); o.writeUTF("runner/Sys"); o.writeByte(7); o.writeShort(n); o.write(d, at, d.length - at);
        return bo.toByteArray();
    }
    /** Points references to java.lang.Runtime at Rt. */
    private static byte[] rename(byte[] d) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(d)); ByteArrayOutputStream bo = new ByteArrayOutputStream(d.length + 64);
        DataOutputStream o = new DataOutputStream(bo); byte[] raw = new byte[8]; boolean hit = false;
        o.writeLong(in.readLong()); int n = in.readUnsignedShort(); o.writeShort(n);
        for (int i = 1; i < n; i++) {
            int t = in.readUnsignedByte(); o.writeByte(t);
            if (t == 1) {
                int len = in.readUnsignedShort(); byte[] b = new byte[len]; in.readFully(b); String s = new String(b, "ISO-8859-1");
                String r = s.equals("java/lang/Runtime") ? "runner/Rt" : s.replace("Ljava/lang/Runtime;", "Lrunner/Rt;");
                if (!r.equals(s)) { hit = true; b = r.getBytes("ISO-8859-1"); }
                o.writeShort(b.length); o.write(b);
            } else {
                int len = t == 7 || t == 8 ? 2 : t == 5 || t == 6 ? 8 : 4;
                in.readFully(raw, 0, len); o.write(raw, 0, len); if (len == 8) i++;
            }
        }
        if (!hit) return d;
        for (int k; (k = in.read(raw)) > 0; ) o.write(raw, 0, k);
        return bo.toByteArray();
    }
    private static void code(ByteBuffer b, int start, int len, Set<Integer> hits, int target) {
        for (int i = start; i < start + len; ) {
            int op = b.get(i) & 0xFF;
            if (op == 0xB6 && hits.contains(b.getShort(i + 1) & 0xFFFF)) { b.put(i, (byte) 0xB8); b.putShort(i + 1, (short) target); }
            int pad = i + 4 - (i - start) % 4;
            if (op == 0xAA) i = pad + 12 + 4 * (b.getInt(pad + 8) - b.getInt(pad + 4) + 1);
            else if (op == 0xAB) i = pad + 8 + 8 * b.getInt(pad + 4);
            else if (op == 0xC4) i += (b.get(i + 1) & 0xFF) == 0x84 ? 6 : 4;
            else i += LENGTHS[op];
        }
    }
    private static final int[] LENGTHS = new int[256];
    static {
        Arrays.fill(LENGTHS, 1);
        set(2, 16, 18, 188); set(2, 21, 22, 23, 24, 25, 54, 55, 56, 57, 58, 169);
        set(3, 17, 19, 20, 132, 187, 189, 192, 193, 198, 199);
        for (int i = 153; i <= 168; i++) LENGTHS[i] = 3;   // branches, goto, jsr
        for (int i = 178; i <= 184; i++) LENGTHS[i] = 3;   // field access, invokes
        set(5, 185, 186, 200, 201); LENGTHS[197] = 4;
    }
    private static void set(int len, int... ops) { for (int o : ops) LENGTHS[o] = len; }
}
