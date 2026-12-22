package javax.microedition.lcdui;
import java.util.*;
import runner.Json;

/** Rows behind List and ChoiceGroup. */
final class Choices {
    private static final class Row { final String s; final Image i; boolean on; Row(String s, Image i) { if (s == null) throw new NullPointerException(); this.s = s; this.i = i; } }
    private final java.util.List<Row> rows = new ArrayList<>(); private final int type; private final Runnable redraw;
    Choices(int type, String[] s, Image[] im, Runnable redraw) {
        this.type = type; this.redraw = redraw;
        if (s != null) for (int k = 0; k < s.length; k++) { rows.add(new Row(s[k], im == null ? null : im[k])); one(); }
    }
    synchronized int size() { return rows.size(); }
    synchronized String string(int i) { return rows.get(i).s; }
    synchronized Image image(int i) { return rows.get(i).i; }
    int append(String s, Image i) { int n; synchronized (this) { n = rows.size(); rows.add(new Row(s, i)); one(); } redraw.run(); return n; }
    void insert(int at, String s, Image i) { synchronized (this) { rows.add(at, new Row(s, i)); one(); } redraw.run(); }
    void delete(int i) { synchronized (this) { rows.remove(i); one(); } redraw.run(); }
    void clear() { synchronized (this) { rows.clear(); } redraw.run(); }
    void set(int at, String s, Image i) { synchronized (this) { Row r = new Row(s, i); r.on = rows.get(at).on; rows.set(at, r); } redraw.run(); }
    synchronized boolean selected(int i) { return rows.get(i).on; }
    synchronized int index() { if (type != Choice.MULTIPLE) for (int i = 0; i < rows.size(); i++) if (rows.get(i).on) return i; return -1; }
    void select(int i, boolean on) { mark(i, on); redraw.run(); }
    private synchronized void mark(int i, boolean on) {
        Row r = rows.get(i);
        if (type == Choice.MULTIPLE) r.on = on; else if (on) { for (Row x : rows) x.on = false; r.on = true; }
    }
    /** From the user, as "row 0|1". */
    void picked(String arg) { String[] a = arg.split(" "); int i = Integer.parseInt(a[0]); if (i >= 0 && i < size()) mark(i, a.length < 2 || a[1].equals("1")); }
    synchronized int flags(boolean[] f) { int n = 0; Arrays.fill(f, false); for (int i = 0; i < rows.size(); i++) if (f[i] = rows.get(i).on) n++; return n; }
    private void one() { if (type != Choice.MULTIPLE && !rows.isEmpty() && index() < 0) rows.get(0).on = true; } // one row is always selected
    synchronized String json(String label) {
        java.util.List<String> l = new ArrayList<>();
        for (Row r : rows) l.add("[" + Json.q(r.s) + "," + r.on + "," + Json.q(Image.dataUri(r.i)) + "]");
        return "{\"t\":\"choice\",\"label\":" + Json.q(label) + ",\"kind\":" + type + ",\"rows\":" + Json.list(l);
    }
}
