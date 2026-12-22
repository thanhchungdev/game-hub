package javax.microedition.lcdui;

public class TextField extends Item {
    public static final int ANY = 0, EMAILADDR = 1, NUMERIC = 2, PHONENUMBER = 3, URL = 4, DECIMAL = 5, CONSTRAINT_MASK = 0xFFFF,
            PASSWORD = 0x10000, UNEDITABLE = 0x20000, SENSITIVE = 0x40000, NON_PREDICTIVE = 0x80000,
            INITIAL_CAPS_WORD = 0x100000, INITIAL_CAPS_SENTENCE = 0x200000;
    private final TextInput in;
    public TextField(String label, String text, int max, int constraints) {
        super(label); in = new TextInput(text, max, constraints, false, this::dirty);
    }
    @Override String json() { return in.json(getLabel()); }
    @Override void input(String op, String arg) { if (op.equals("v")) { in.typed(arg); changed(); } }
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
