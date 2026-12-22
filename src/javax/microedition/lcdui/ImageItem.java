package javax.microedition.lcdui;
import runner.Json;

public class ImageItem extends Item {
    private Image img; private String alt;
    public ImageItem(String label, Image img, int layout, String alt) { this(label, img, layout, alt, PLAIN); }
    public ImageItem(String label, Image img, int layout, String alt, int mode) { super(label); setLayout(layout); this.alt = alt; this.img = img; }
    public void setImage(Image i) { img = i; dirty(); }
    public Image getImage() { return img; }
    public String getAltText() { return alt; }
    public void setAltText(String s) { alt = s; }
    @Override String json() { return "{\"t\":\"image\",\"label\":" + Json.q(getLabel()) + ",\"value\":" + Json.q(alt) + ",\"img\":" + Json.q(Image.dataUri(img)); }
}
