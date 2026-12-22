package javax.microedition.lcdui;
import java.util.ArrayList;
import runner.Json;

public class Form extends Screen {
    private final java.util.List<Item> items = new ArrayList<>(); volatile ItemStateListener stateListener;
    public Form(String title) { this(title, null); }
    public Form(String title, Item[] all) { this.title = title; if (all != null) for (Item i : all) append(i); }
    @Override String describe() { java.util.List<String> l = new ArrayList<>(); synchronized (items) { for (Item i : items) l.add(i.full()); } return "\"items\":" + Json.list(l); }
    @Override void input(String op, String arg) { // "item rest"
        int sp = arg.indexOf(' '), n = Integer.parseInt(sp < 0 ? arg : arg.substring(0, sp)); Item i;
        synchronized (items) { if (n < 0 || n >= items.size()) return; i = items.get(n); }
        String rest = sp < 0 ? "" : arg.substring(sp + 1);
        if (op.equals("i")) i.command(Integer.parseInt(rest)); else i.input(op, rest);
    }
    public int append(String s) { return append(new StringItem(null, s)); }
    public int append(Image i) { return append(new ImageItem(null, i, 0, null)); }
    public int append(Item i) { synchronized (items) { insert(items.size(), i); return items.size() - 1; } }
    public void insert(int at, Item i) { synchronized (items) { if (i.form != null) throw new IllegalStateException("item belongs to another form"); items.add(at, i); i.form = this; } Display.dirty(this); }
    public void set(int at, Item i) { synchronized (items) { items.get(at).form = null; items.set(at, i); i.form = this; } Display.dirty(this); }
    public void delete(int at) { synchronized (items) { items.remove(at).form = null; } Display.dirty(this); }
    public void deleteAll() { synchronized (items) { for (Item i : items) i.form = null; items.clear(); } Display.dirty(this); }
    public Item get(int i) { synchronized (items) { return items.get(i); } }
    public int size() { synchronized (items) { return items.size(); } }
    public void setItemStateListener(ItemStateListener l) { stateListener = l; }
}
