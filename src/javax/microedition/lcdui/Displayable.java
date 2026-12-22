package javax.microedition.lcdui;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import runner.Json;

public abstract class Displayable {
    final java.util.List<Command> commands = new CopyOnWriteArrayList<>();
    volatile CommandListener listener; volatile String title; private Ticker ticker;
    /** Extra JSON members describing the content; null for a canvas. */
    String describe() { return null; }
    /** User input addressed to this screen: words after the screen id. */
    void input(String op, String arg) {}
    public int getWidth() { return Display.width; }
    public int getHeight() { return Display.height; }
    public void addCommand(Command c) { if (!commands.contains(c)) { commands.add(c); Display.dirty(this); } }
    public void removeCommand(Command c) { if (commands.remove(c)) Display.dirty(this); }
    public void setCommandListener(CommandListener l) { listener = l; }
    public void setTicker(Ticker t) { ticker = t; }
    public Ticker getTicker() { return ticker; }
    public String getTitle() { return title; }
    public void setTitle(String t) { title = t; Display.dirty(this); }
    public boolean isShown() { return Display.current() == this; }
    protected void sizeChanged(int w, int h) {}
    static String labels(java.util.List<Command> cs) { java.util.List<String> l = new ArrayList<>(); for (Command c : cs) l.add(Json.q(c.getLabel())); return Json.list(l); }
}
