package javax.microedition.lcdui;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import runner.Json;

public abstract class Item {
    public static final int LAYOUT_DEFAULT = 0, LAYOUT_LEFT = 1, LAYOUT_RIGHT = 2, LAYOUT_CENTER = 3, LAYOUT_TOP = 16, LAYOUT_BOTTOM = 32,
            LAYOUT_VCENTER = 48, LAYOUT_NEWLINE_BEFORE = 256, LAYOUT_NEWLINE_AFTER = 512, LAYOUT_SHRINK = 1024, LAYOUT_EXPAND = 2048,
            LAYOUT_VSHRINK = 4096, LAYOUT_VEXPAND = 8192, LAYOUT_2 = 16384, PLAIN = 0, HYPERLINK = 1, BUTTON = 2;
    private volatile ItemCommandListener l; volatile Form form; private int layout;
    private final java.util.List<Command> commands = new CopyOnWriteArrayList<>();
    private volatile String label;
    Item(String label) { this.label = label; }
    /** Open JSON object; Form closes it after adding the commands. */
    abstract String json();
    final String full() { return json() + ",\"cmds\":" + Displayable.labels(commands) + "}"; }
    void input(String op, String arg) {}
    final void command(int i) { ItemCommandListener x = l; if (x != null && i >= 0 && i < commands.size()) x.commandAction(commands.get(i), this); }
    final void dirty() { Form f = form; if (f != null) Display.dirty(f); }
    void changed() {
        Form f = form; ItemStateListener s = f == null ? null : f.stateListener;
        if (s != null) s.itemStateChanged(this);
    }
    public void addCommand(Command c) { if (!commands.contains(c)) { commands.add(c); dirty(); } }
    public void removeCommand(Command c) { commands.remove(c); dirty(); }
    public void setDefaultCommand(Command c) { if (c != null) addCommand(c); }
    public void setItemCommandListener(ItemCommandListener l) { this.l = l; }
    public String getLabel() { return label; }
    public void setLabel(String s) { label = s; dirty(); }
    public int getLayout() { return layout; }
    public void setLayout(int v) { layout = v; }
    public int getMinimumWidth() { return 1; }
    public int getMinimumHeight() { return 1; }
    public int getPreferredWidth() { return Display.width; }
    public int getPreferredHeight() { return Font.getDefaultFont().getHeight(); }
    public void setPreferredSize(int w, int h) {}
    public void notifyStateChanged() { changed(); }
}
