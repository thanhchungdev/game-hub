package javax.microedition.lcdui;
import runner.Json;

/** Text shared by TextBox and TextField. */
final class TextInput {
    private String text = ""; int max, constraints; private final Runnable redraw; private final boolean multiline;
    TextInput(String t, int max, int constraints, boolean multiline, Runnable redraw) { this.max = max; this.constraints = constraints; this.multiline = multiline; this.redraw = redraw; text = t == null ? "" : t; }
    synchronized String get() { return text.length() > max ? text.substring(0, max) : text; }
    /** From the user: the page already shows it. */
    synchronized void typed(String s) { text = s; }
    void set(String s) { synchronized (this) { text = s == null ? "" : s; } redraw.run(); }
    void setConstraints(int c) { constraints = c; redraw.run(); }
    int setMax(int m) { if (m <= 0) throw new IllegalArgumentException(); max = m; redraw.run(); return m; }
    void insert(String s, int pos) { StringBuilder b = new StringBuilder(get()); set(b.insert(Math.max(0, Math.min(pos, b.length())), s).toString()); }
    void delete(int off, int len) { set(new StringBuilder(get()).delete(off, off + len).toString()); }
    String json(String label) {
        return "{\"t\":\"text\",\"label\":" + Json.q(label) + ",\"value\":" + Json.q(get()) + ",\"max\":" + max + ",\"password\":" + ((constraints & TextField.PASSWORD) != 0)
                + ",\"number\":" + ((constraints & 0xFFFF) == TextField.NUMERIC) + ",\"multi\":" + (multiline && (constraints & 0xFFFF) == 0) + ",\"locked\":" + ((constraints & TextField.UNEDITABLE) != 0);
    }
}
