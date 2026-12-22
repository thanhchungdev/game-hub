package javax.microedition.lcdui;
public class Alert extends Screen {
    public static final int FOREVER = -2;
    public static final Command DISMISS_COMMAND = new Command("OK", Command.OK, 0);
    volatile String text; private Image img; private AlertType type; private int timeout = FOREVER; private Gauge gauge;
    public Alert(String title) { this(title, null, null, null); }
    public Alert(String title, String text, Image img, AlertType type) { this.title = title; this.text = text; this.img = img; this.type = type; }
    public int getDefaultTimeout() { return FOREVER; }
    public int getTimeout() { return timeout; }
    public void setTimeout(int t) { timeout = t; }
    public String getString() { return text; }
    public void setString(String s) { text = s; }
    public Image getImage() { return img; }
    public void setImage(Image i) { img = i; }
    public AlertType getType() { return type; }
    public void setType(AlertType t) { type = t; }
    public void setIndicator(Gauge g) { gauge = g; }
    public Gauge getIndicator() { return gauge; }
}
