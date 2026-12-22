package javax.microedition.lcdui.game;
import java.util.*;
import javax.microedition.lcdui.Graphics;

public class LayerManager {
    private final List<Layer> all = new ArrayList<>(); private int vx, vy, vw = Integer.MAX_VALUE, vh = Integer.MAX_VALUE;
    public void append(Layer l) { all.remove(Objects.requireNonNull(l)); all.add(l); }
    public void insert(Layer l, int i) { all.remove(Objects.requireNonNull(l)); all.add(i, l); }
    public void remove(Layer l) { all.remove(l); }
    public Layer getLayerAt(int i) { return all.get(i); }
    public int getSize() { return all.size(); }
    public void setViewWindow(int x, int y, int w, int h) { if (w < 0 || h < 0) throw new IllegalArgumentException(); vx = x; vy = y; vw = w; vh = h; }
    public void paint(Graphics g, int x, int y) {
        int cx = g.getClipX(), cy = g.getClipY(), cw = g.getClipWidth(), ch = g.getClipHeight();
        if (vw != Integer.MAX_VALUE) g.clipRect(x, y, vw, vh);
        g.translate(x - vx, y - vy);
        for (int i = all.size() - 1; i >= 0; i--) if (all.get(i).visible) all.get(i).paint(g);
        g.translate(vx - x, vy - y); g.setClip(cx, cy, cw, ch);
    }
}
