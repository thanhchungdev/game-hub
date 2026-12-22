package javax.microedition.lcdui;
import runner.Json;

public class StringItem extends Item {
    private volatile String text; private final int mode; private Font font = Font.getDefaultFont();
    public StringItem(String label, String s) { this(label, s, PLAIN); }
    public StringItem(String label, String s, int mode) { super(label); this.mode = mode; text = s; }
    public void setText(String s) { text = s; dirty(); }
    public String getText() { return text; }
    public int getAppearanceMode() { return mode; }
    public void setFont(Font f) { font = f; }
    public Font getFont() { return font; }
    @Override String json() { return "{\"t\":\"string\",\"label\":" + Json.q(getLabel()) + ",\"value\":" + Json.q(text); }
}
