package javax.microedition.lcdui.game;
import java.util.*;
import javax.microedition.lcdui.*;

public class TiledLayer extends Layer {
    private final int cols, rows; private final int[] cells; private final java.util.List<Integer> anim = new ArrayList<>();
    private Image img; private int[] px; private int tw, th, count;
    public TiledLayer(int cols, int rows, Image img, int tw, int th) {
        super(cols * tw, rows * th); if (cols < 1 || rows < 1) throw new IllegalArgumentException();
        this.cols = cols; this.rows = rows; cells = new int[cols * rows]; setStaticTileSet(img, tw, th);
    }
    public void setStaticTileSet(Image i, int tw, int th) {
        if (tw < 1 || th < 1 || i.getWidth() % tw != 0 || i.getHeight() % th != 0) throw new IllegalArgumentException();
        int n = i.getWidth() / tw * (i.getHeight() / th);
        if (n < count) { Arrays.fill(cells, 0); anim.clear(); }
        img = i; px = null; this.tw = tw; this.th = th; count = n; w = cols * tw; h = rows * th;
    }
    private void check(int t) { if (t > count || t < -anim.size()) throw new IndexOutOfBoundsException("tile " + t); }
    private int at(int c, int r) { if (c < 0 || r < 0 || c >= cols || r >= rows) throw new IndexOutOfBoundsException(c + "," + r); return r * cols + c; }
    public int createAnimatedTile(int s) { if (s < 0 || s > count) throw new IndexOutOfBoundsException(); anim.add(s); return -anim.size(); }
    public void setAnimatedTile(int a, int s) { if (s < 0 || s > count) throw new IndexOutOfBoundsException(); anim.set(-a - 1, s); }
    public int getAnimatedTile(int a) { return anim.get(-a - 1); }
    public void setCell(int c, int r, int t) { check(t); cells[at(c, r)] = t; }
    public int getCell(int c, int r) { return cells[at(c, r)]; }
    public void fillCells(int c, int r, int nc, int nr, int t) { check(t); for (int y = r; y < r + nr; y++) for (int x = c; x < c + nc; x++) cells[at(x, y)] = t; }
    public final int getCellWidth() { return tw; }
    public final int getCellHeight() { return th; }
    public final int getColumns() { return cols; }
    public final int getRows() { return rows; }
    private int tile(int c, int r) { int t = cells[r * cols + c]; return t < 0 ? anim.get(-t - 1) : t; }
    @Override public final void paint(Graphics g) {
        if (!visible) return;
        int c0 = Math.max(0, Math.floorDiv(g.getClipX() - x, tw)), c1 = Math.min(cols - 1, Math.floorDiv(g.getClipX() + g.getClipWidth() - x, tw));
        int r0 = Math.max(0, Math.floorDiv(g.getClipY() - y, th)), r1 = Math.min(rows - 1, Math.floorDiv(g.getClipY() + g.getClipHeight() - y, th));
        int per = img.getWidth() / tw;
        for (int r = r0; r <= r1; r++) for (int c = c0; c <= c1; c++) {
            int t = tile(c, r) - 1;
            if (t >= 0) g.drawRegion(img, t % per * tw, t / per * th, tw, th, 0, x + c * tw, y + r * th, 20);
        }
    }
    /** Layer-local point: is there a tile, and (pixel mode) is its pixel opaque? */
    boolean solid(int lx, int ly, boolean pixel) {
        int t = tile(lx / tw, ly / th) - 1;
        if (t < 0 || !pixel) return t >= 0;
        if (px == null) { px = new int[img.getWidth() * img.getHeight()]; img.getRGB(px, 0, img.getWidth(), 0, 0, img.getWidth(), img.getHeight()); }
        int per = img.getWidth() / tw;
        return px[(t / per * th + ly % th) * img.getWidth() + t % per * tw + lx % tw] >>> 24 == 255;
    }
}
