package web;
import java.io.File;
import java.util.Map;

/** One running game. The implementation is loaded afresh for each game, so games share no static state. */
public interface Phone {
    interface Events { void changed(); void ended(String reason); }
    void start(Map<String, byte[]> jar, File data, int w, int h, Events ev) throws Exception;
    void key(int kind, int code);
    void pointer(int kind, int x, int y);
    void input(String line);
    /** Copies the screen into out and returns its version; -1 while nothing has been drawn. */
    int frame(int[] out);
    int frameVersion();
    /** Text screens and dialogs as JSON. */
    String ui();
    int uiVersion();
    void stop();
    /** Threads of this game that are still alive. */
    int threads();
}
