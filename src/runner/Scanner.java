package runner;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.zip.*;

/** Lists the phone APIs a game links against that this runner does not provide. Never executes game code. */
public final class Scanner {
    private static final class Cls { String sup; List<String> itf = new ArrayList<>(); Set<String> members = new HashSet<>(); List<String[]> refs = new ArrayList<>(); List<String> types = new ArrayList<>(); }
    private final Map<String, Cls> game = new HashMap<>();
    private final TreeSet<String> missing = new TreeSet<>();
    private Scanner() {}

    public static Collection<String> missing(File jar) throws IOException {
        Scanner s = new Scanner();
        try (ZipFile z = new ZipFile(jar)) {
            for (Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                ZipEntry e = en.nextElement();
                if (e.getName().endsWith(".class"))
                    try (DataInputStream in = new DataInputStream(new BufferedInputStream(z.getInputStream(e)))) { s.parse(in); }
            }
        }
        for (Cls c : s.game.values()) {
            for (String t : c.types) s.type(t);
            for (String[] r : c.refs) s.member(r[0], r[1], r[2]);
        }
        return s.missing;
    }
    private void parse(DataInputStream in) throws IOException {
        if (in.readInt() != 0xCAFEBABE) return;
        in.readInt();
        int n = in.readUnsignedShort(); int[] t = new int[n], a = new int[n], b = new int[n]; String[] u = new String[n];
        for (int i = 1; i < n; i++) {
            t[i] = in.readUnsignedByte();
            switch (t[i]) {
                case 1: u[i] = in.readUTF(); break;
                case 5: case 6: in.readLong(); i++; break;
                case 7: case 8: a[i] = in.readUnsignedShort(); break;
                case 9: case 10: case 11: case 12: a[i] = in.readUnsignedShort(); b[i] = in.readUnsignedShort(); break;
                default: in.readInt();
            }
        }
        Cls c = new Cls(); in.readUnsignedShort();
        String me = u[a[in.readUnsignedShort()]]; int sup = in.readUnsignedShort();
        c.sup = sup == 0 ? null : u[a[sup]];
        for (int k = in.readUnsignedShort(); k > 0; k--) c.itf.add(u[a[in.readUnsignedShort()]]);
        for (int kind = 0; kind < 2; kind++)
            for (int k = in.readUnsignedShort(); k > 0; k--) {
                in.readUnsignedShort(); c.members.add(u[in.readUnsignedShort()] + " " + u[in.readUnsignedShort()]);
                for (int q = in.readUnsignedShort(); q > 0; q--) { in.readUnsignedShort(); for (int len = in.readInt(); len > 0; ) len -= in.skipBytes(len); }
            }
        for (int i = 1; i < n; i++) {
            if (t[i] == 7) c.types.add(u[a[i]]);
            else if (t[i] >= 9 && t[i] <= 11) c.refs.add(new String[]{u[a[a[i]]], u[a[b[i]]], u[b[b[i]]]});
        }
        game.put(me, c);
    }
    private boolean type(String t) {
        if (t.startsWith("[") || game.containsKey(t)) return true;
        if (platform(t) != null) return true;
        missing.add(t.replace('/', '.')); return false;
    }
    private static Class<?> platform(String t) {
        if (t.equals("java/lang/Runtime")) return Rt.class; // as Patcher does
        String n = t.replace('/', '.');
        if (!GameLoader.allowed(n)) return null;
        try { return Class.forName(n, false, Scanner.class.getClassLoader()); } catch (ClassNotFoundException | LinkageError e) { return null; }
    }
    private void member(String owner, String name, String desc) {
        if (owner.startsWith("[")) return;
        Boolean r = find(owner, name, desc);
        if (r != null && !r) missing.add(owner.replace('/', '.') + "." + name + " " + desc);
    }
    /** null = cannot tell because a whole class is already reported missing. */
    private Boolean find(String o, String name, String desc) {
        Cls c = game.get(o);
        if (c == null) { Class<?> p = platform(o); return p == null ? null : has(p, name, desc); }
        if (c.members.contains(name + " " + desc)) return true;
        Boolean best = c.sup == null ? Boolean.FALSE : find(c.sup, name, desc);
        for (String i : c.itf) { if (Boolean.TRUE.equals(best)) break; Boolean x = find(i, name, desc); if (x == null || x) best = x; }
        return best;
    }
    private static boolean has(Class<?> p, String name, String desc) {
        if (name.equals("<init>")) { for (Constructor<?> k : p.getDeclaredConstructors()) if (!Modifier.isPrivate(k.getModifiers()) && desc(k.getParameterTypes(), void.class).equals(desc)) return true; return false; }
        for (Class<?> k = p; k != null; k = k.getSuperclass()) if (declares(k, name, desc)) return true;
        return p.isInterface() && declares(Object.class, name, desc);
    }
    private static boolean declares(Class<?> k, String name, String desc) {
        if (desc.startsWith("(")) { for (Method m : k.getDeclaredMethods()) if (m.getName().equals(name) && desc(m.getParameterTypes(), m.getReturnType()).replace("runner/Rt", "java/lang/Runtime").equals(desc)) return true; }
        else for (Field f : k.getDeclaredFields()) if (f.getName().equals(name) && one(f.getType()).equals(desc)) return true;
        for (Class<?> i : k.getInterfaces()) if (declares(i, name, desc)) return true;
        return false;
    }
    private static String desc(Class<?>[] ps, Class<?> r) { StringBuilder s = new StringBuilder("("); for (Class<?> p : ps) s.append(one(p)); return s.append(')').append(one(r)).toString(); }
    private static String one(Class<?> c) { return c == void.class ? "V" : Array.newInstance(c, 0).getClass().getName().substring(1).replace('.', '/'); }

    public static void main(String[] a) throws Exception { for (String f : a) { System.out.println("== " + f); for (String m : missing(new File(f))) System.out.println("  " + m); } }
}
