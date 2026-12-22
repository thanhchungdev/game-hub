package javax.microedition.lcdui;
import runner.Json;

public class Gauge extends Item {
    public static final int INDEFINITE = -1, CONTINUOUS_IDLE = 0, INCREMENTAL_IDLE = 1, CONTINUOUS_RUNNING = 2, INCREMENTAL_UPDATING = 3;
    private final boolean interactive; private volatile int max, value;
    public Gauge(String label, boolean interactive, int max, int initial) { super(label); this.interactive = interactive; this.max = max; value = fit(initial); }
    private int fit(int v) { return max == INDEFINITE ? v : Math.max(0, Math.min(max, v)); }
    public void setValue(int v) { value = fit(v); dirty(); }
    public int getValue() { return value; }
    public void setMaxValue(int v) { max = v; dirty(); }
    public int getMaxValue() { return max; }
    public boolean isInteractive() { return interactive; }
    @Override void input(String op, String arg) { if (interactive && op.equals("v")) { value = fit(Integer.parseInt(arg)); changed(); } }
    @Override String json() { return "{\"t\":\"gauge\",\"label\":" + Json.q(getLabel()) + ",\"value\":" + value + ",\"max\":" + max + ",\"locked\":" + !interactive; }
}
