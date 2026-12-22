package runner;
import java.io.InputStream;

/** Target of the calls redirected by {@link Patcher}: always reads from the game jar. */
public final class Res {
    private Res() {}
    public static InputStream open(Class<?> c, String n) {
        if (n.startsWith("/")) n = n.substring(1);
        else if (c.getClassLoader() == GameLoader.current && c.getName().indexOf('.') >= 0)
            n = c.getName().substring(0, c.getName().lastIndexOf('.') + 1).replace('.', '/') + n;
        return GameLoader.current.getResourceAsStream(n);
    }
}
