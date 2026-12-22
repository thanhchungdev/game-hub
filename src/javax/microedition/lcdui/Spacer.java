package javax.microedition.lcdui;
public class Spacer extends Item {
    public Spacer(int w, int h) { super(null); }
    public void setMinimumSize(int w, int h) {}
    @Override String json() { return "{\"t\":\"string\",\"value\":\"\""; }
}
