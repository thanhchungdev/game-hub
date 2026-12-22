package web;
import java.io.*;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Gives each game its own copy of the phone classes, so their static fields are private to it. */
final class Isolated extends ClassLoader {
    private static final Map<String, byte[]> CODE = new ConcurrentHashMap<>();
    Isolated() { super(Isolated.class.getClassLoader()); }
    @Override protected Class<?> loadClass(String n, boolean resolve) throws ClassNotFoundException {
        if (!n.startsWith("runner.") && !n.startsWith("javax.microedition.") && !n.startsWith("javax.wireless.") && !n.startsWith("com.nokia.")) return super.loadClass(n, resolve);
        synchronized (getClassLoadingLock(n)) {
            Class<?> c = findLoadedClass(n); if (c != null) return c;
            byte[] b = CODE.get(n);
            if (b == null) try (InputStream in = getParent().getResourceAsStream(n.replace('.', '/') + ".class")) {
                if (in == null) throw new ClassNotFoundException(n);
                CODE.put(n, b = in.readAllBytes());
            } catch (IOException e) { throw new ClassNotFoundException(n, e); }
            return defineClass(n, b, 0, b.length);
        }
    }
}
