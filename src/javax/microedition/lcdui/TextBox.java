package javax.microedition.lcdui;

public class TextBox extends Screen {
    private final TextInput in;
    public TextBox(String title, String text, int max, int constraints) { this.title = title; in = new TextInput(text, max, constraints, true, () -> Display.dirty(this)); }
    @Override String describe() { return "\"items\":[" + in.json(null) + "}]"; }
    @Override void input(String op, String arg) { if (op.equals("v")) in.typed(arg.substring(arg.indexOf(' ') + 1)); }
    public String getString() { return in.get(); }
    public void setString(String s) { in.set(s); }
    public int size() { return in.get().length(); }
    public int getMaxSize() { return in.max; }
    public int setMaxSize(int m) { return in.setMax(m); }
    public int getConstraints() { return in.constraints; }
    public void setConstraints(int c) { in.setConstraints(c); }
    public int getCaretPosition() { return in.get().length(); }
    public void insert(String s, int pos) { in.insert(s, pos); }
    public void delete(int off, int len) { in.delete(off, len); }
    public void setChars(char[] c, int off, int len) { in.set(c == null ? "" : new String(c, off, len)); }
    public int getChars(char[] c) { String s = in.get(); s.getChars(0, s.length(), c, 0); return s.length(); }
    public void setInitialInputMode(String s) {}
}
