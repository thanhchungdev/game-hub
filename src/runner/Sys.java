package runner;
/** Called in place of the System and Thread methods of the same name. After the game is closed they end its threads. */
public final class Sys {
    private Sys() {}
    public static void gc() {}
    public static void exit(int c) { Host.end("Game đã thoát"); throw new Host.Stopped(); }
    public static void sleep(long ms) throws InterruptedException {
        Host.check();
        try { Thread.sleep(ms); } catch (InterruptedException e) { Host.check(); throw e; }
        Host.check();
    }
    public static long currentTimeMillis() { Host.check(); return System.currentTimeMillis(); }
}
