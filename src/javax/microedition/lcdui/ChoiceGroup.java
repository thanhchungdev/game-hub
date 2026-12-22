package javax.microedition.lcdui;

public class ChoiceGroup extends Item implements Choice {
    private final Choices c;
    public ChoiceGroup(String label, int type) { this(label, type, null, null); }
    public ChoiceGroup(String label, int type, String[] s, Image[] im) {
        super(label); if (type == IMPLICIT) throw new IllegalArgumentException();
        c = new Choices(type, s, im, this::dirty);
    }
    @Override String json() { return c.json(getLabel()); }
    @Override void input(String op, String arg) { if (op.equals("s")) { c.picked(arg); changed(); } }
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
