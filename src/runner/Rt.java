package runner;
/** Stands in for java.lang.Runtime, which would act on the whole server. */
public final class Rt {
    private static final Rt R = new Rt();
    public static Rt getRuntime() { return R; }
    public long freeMemory() { return 16 << 20; }
    public long totalMemory() { return 32 << 20; }
    public void gc() {}
    public void exit(int c) { Sys.exit(c); }
}
