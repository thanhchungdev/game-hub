package runner;
import java.io.*;
import java.util.*;

/** Loads the game from memory and only lets it see phone-level (CLDC/MIDP) classes. */
public final class GameLoader extends ClassLoader {
    public static GameLoader current;
    private static final Set<String> ALLOWED = new HashSet<>();
    static {
        for (String s : ("Object Class String StringBuffer StringBuilder System Thread Runnable Throwable Math Integer Long Short Byte "
                + "Character Boolean Float Double Number Comparable CharSequence Cloneable").split(" ")) ALLOWED.add("java.lang." + s);
        for (String s : ("InputStream OutputStream DataInputStream DataOutputStream DataInput DataOutput ByteArrayInputStream "
                + "ByteArrayOutputStream PrintStream Reader Writer InputStreamReader OutputStreamWriter Serializable").split(" ")) ALLOWED.add("java.io." + s);
        ALLOWED.add("java.lang.ref.Reference"); ALLOWED.add("java.lang.ref.WeakReference");
        for (String s : "Vector Hashtable Enumeration Random Stack Calendar Date TimeZone Timer TimerTask".split(" ")) ALLOWED.add("java.util." + s);
    }
    static boolean allowed(String n) {
        return n.startsWith("javax.microedition.") || n.startsWith("javax.wireless.") || n.startsWith("com.nokia.mid.") || ALLOWED.contains(n)
                || n.matches("java\\.(lang|io|util)\\.\\w*(Exception|Error)");
    }
    private final Map<String, byte[]> files; // shared by all windows of the same game, never modified

    GameLoader(Map<String, byte[]> jar) { super(GameLoader.class.getClassLoader()); files = jar; current = this; }
    @Override protected Class<?> loadClass(String n, boolean resolve) throws ClassNotFoundException {
        synchronized (getClassLoadingLock(n)) {
            Class<?> c = findLoadedClass(n);
            if (c != null) return c;
            if (allowed(n) || n.equals("runner.Res") || n.equals("runner.Rt") || n.equals("runner.Sys")) return super.loadClass(n, resolve);
            byte[] b = files.get(n.replace('.', '/') + ".class");
            if (b == null) { System.err.println("[chan] " + n); throw new ClassNotFoundException(n); }
            try { b = Patcher.patch(b); } catch (IOException e) { throw new ClassNotFoundException(n, e); }
            return defineClass(n, b, 0, b.length);
        }
    }
    /** In-memory stream, so available() reports the full size as phones do. */
    @Override public InputStream getResourceAsStream(String n) {
        byte[] b = files.get(n);
        return b == null ? null : new ByteArrayInputStream(b);
    }
    @Override public java.net.URL getResource(String n) { return null; }
}
