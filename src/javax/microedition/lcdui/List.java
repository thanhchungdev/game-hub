package javax.microedition.lcdui;

public class List extends Screen implements Choice {
    public static final Command SELECT_COMMAND = new Command("", Command.SCREEN, 0);
    private final Choices c; private Command select = SELECT_COMMAND;
    public List(String title, int type) { this(title, type, null, null); }
    public List(String title, int type, String[] s, Image[] im) {
        if (type == POPUP) throw new IllegalArgumentException();
        this.title = title; c = new Choices(type, s, im, () -> Display.dirty(this));
    }
    @Override String describe() { return "\"items\":[" + c.json(null) + "}]"; }
    @Override void input(String op, String arg) {
        if (op.equals("s")) c.picked(arg.substring(arg.indexOf(' ') + 1));
        else if (op.equals("f")) { CommandListener l = listener; if (l != null && select != null && c.size() > 0) l.commandAction(select, this); }
    }
    public void setSelectCommand(Command k) { select = k; }
    @Override public void removeCommand(Command k) { if (k == select) select = null; super.removeCommand(k); }
    public int size() { return c.size(); }
    public String getString(int i) { return c.string(i); }
    public Image getImage(int i) { return c.image(i); }
    public int append(String s, Image i) { return c.append(s, i); }
    public void insert(int at, String s, Image i) { c.insert(at, s, i); }
    public void delete(int i) { c.delete(i); }
    public void deleteAll() { c.clear(); }
    public void set(int at, String s, Image i) { c.set(at, s, i); }
    public boolean isSelected(int i) { return c.selected(i); }
    public int getSelectedIndex() { return c.index(); }
    public int getSelectedFlags(boolean[] f) { return c.flags(f); }
    public void setSelectedIndex(int i, boolean on) { c.select(i, on); }
    public void setSelectedFlags(boolean[] f) { for (int i = 0; i < c.size(); i++) c.select(i, f[i]); }
    public void setFitPolicy(int p) {}
    public int getFitPolicy() { return TEXT_WRAP_DEFAULT; }
    public void setFont(int i, Font f) {}
    public Font getFont(int i) { return Font.getDefaultFont(); }
}
