package javax.microedition.lcdui.game;
import javax.microedition.lcdui.*;

public abstract class GameCanvas extends Canvas {
    public static final int UP_PRESSED = 2, DOWN_PRESSED = 64, LEFT_PRESSED = 4, RIGHT_PRESSED = 32, FIRE_PRESSED = 256,
            GAME_A_PRESSED = 512, GAME_B_PRESSED = 1024, GAME_C_PRESSED = 2048, GAME_D_PRESSED = 4096;
    private final Image buffer;
    protected GameCanvas(boolean suppress) { suppressKeys = suppress; buffer = Image.createImage(super.getWidth(), super.getHeight()); }
    protected Graphics getGraphics() { return buffer.getGraphics(); }
    public int getKeyStates() { return isShown() ? Display.keyStates() : 0; }
    public void paint(Graphics g) { g.drawImage(buffer, 0, 0, 20); }
    public void flushGraphics() { flushGraphics(0, 0, buffer.getWidth(), buffer.getHeight()); }
    public void flushGraphics(int x, int y, int w, int h) { Display.flush(this, buffer, x, y, w, h); }
}
