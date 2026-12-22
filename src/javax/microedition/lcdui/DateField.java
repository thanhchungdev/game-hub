package javax.microedition.lcdui;
import java.text.*;
import java.util.*;
import runner.Json;

public class DateField extends Item {
    public static final int DATE = 1, TIME = 2, DATE_TIME = 3;
    private int mode; private Date date; private final TimeZone tz;
    public DateField(String label, int mode) { this(label, mode, null); }
    public DateField(String label, int mode, TimeZone tz) { super(label); this.mode = mode; this.tz = tz == null ? TimeZone.getDefault() : tz; }
    private DateFormat format() { DateFormat f = new SimpleDateFormat(mode == DATE ? "yyyy-MM-dd" : mode == TIME ? "HH:mm" : "yyyy-MM-dd'T'HH:mm"); f.setTimeZone(tz); return f; }
    public Date getDate() { return date; }
    public void setDate(Date d) { date = d; dirty(); }
    public int getInputMode() { return mode; }
    public void setInputMode(int m) { mode = m; dirty(); }
    @Override void input(String op, String arg) { if (op.equals("v")) try { date = arg.isEmpty() ? null : format().parse(arg); changed(); } catch (ParseException ignored) {} }
    @Override String json() { return "{\"t\":\"date\",\"label\":" + Json.q(getLabel()) + ",\"mode\":" + mode + ",\"value\":" + Json.q(date == null ? "" : format().format(date)); }
}
