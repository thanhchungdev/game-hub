package web;
import java.io.File;
import java.util.Map;

/** One game window on the server. It keeps running when no browser is connected. */
final class Session implements Phone.Events {
    final int id, slot, w, h; final String game; private final Phone phone; volatile String ended;
    Session(int id, String game, int slot, int w, int h, Map<String, byte[]> jar, File data) throws Exception {
        this.id = id; this.game = game; this.slot = slot; this.w = w; this.h = h;
        phone = (Phone) new Isolated().loadClass("runner.Host").getDeclaredConstructor().newInstance();
        phone.start(jar, data, w, h, this);
    }
    Phone phone() { return phone; }
    @Override public synchronized void changed() { notifyAll(); }
    @Override public synchronized void ended(String why) { if (ended == null) ended = why; notifyAll(); }
    String json() { return "{\"id\":" + id + ",\"game\":" + runner.Json.q(game) + ",\"slot\":" + slot + ",\"w\":" + w + ",\"h\":" + h + "}"; }
}
