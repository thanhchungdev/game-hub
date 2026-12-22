package javax.microedition.midlet;
public abstract class MIDlet {
    protected MIDlet() {}
    protected abstract void startApp() throws MIDletStateChangeException;
    protected abstract void pauseApp();
    protected abstract void destroyApp(boolean unconditional) throws MIDletStateChangeException;
    public void notifyDestroyed() { runner.Host.end("Game đã thoát"); }
    public int checkPermission(String p) { return p.startsWith("javax.microedition.io.Connector.") && !p.contains("sms") ? 1 : 0; }
    public void notifyPaused() {}
    public void resumeRequest() {}
    public String getAppProperty(String k) { return runner.Host.manifest.get(k); }
    public boolean platformRequest(String url) { return runner.Host.openLink(url); }
    public static void start(MIDlet m) throws MIDletStateChangeException { m.startApp(); }
    public static void stop(MIDlet m) throws MIDletStateChangeException { m.destroyApp(true); }
}
