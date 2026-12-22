package web;
import java.util.concurrent.*;

/** One timer thread shared by all games. */
public final class Clock {
    private Clock() {}
    private static final ScheduledThreadPoolExecutor T = new ScheduledThreadPoolExecutor(1, r -> { Thread t = new Thread(r, "clock"); t.setDaemon(true); return t; });
    static { T.setRemoveOnCancelPolicy(true); }
    public static Future<?> after(long ms, Runnable r) { return T.schedule(r, ms, TimeUnit.MILLISECONDS); }
}
