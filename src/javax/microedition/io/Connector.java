package javax.microedition.io;
import java.io.*;
import java.net.*;

public class Connector {
    public static final int READ = 1, WRITE = 2, READ_WRITE = 3;
    private Connector() {}
    public static Connection open(String url, int mode) throws IOException { return open(url); }
    public static Connection open(String url, int mode, boolean timeouts) throws IOException { return open(url); }
    public static Connection open(String url) throws IOException {
        runner.Host.check();
        if (url.startsWith("socket://")) return new Tcp(URI.create(url));
        if (url.startsWith("http://") || url.startsWith("https://")) return new Http(url);
        throw new ConnectionNotFoundException("khong ho tro: " + url.replaceAll(":.*", ""));
    }
    public static InputStream openInputStream(String u) throws IOException { return ((InputConnection) open(u)).openInputStream(); }
    public static DataInputStream openDataInputStream(String u) throws IOException { return ((InputConnection) open(u)).openDataInputStream(); }
    public static OutputStream openOutputStream(String u) throws IOException { return ((OutputConnection) open(u)).openOutputStream(); }
    public static DataOutputStream openDataOutputStream(String u) throws IOException { return ((OutputConnection) open(u)).openDataOutputStream(); }
    private static final class Tcp implements SocketConnection {
        private final Socket s = runner.Host.track(new Socket());
        Tcp(URI u) throws IOException {
            try { s.setTcpNoDelay(true); s.connect(new InetSocketAddress(u.getHost(), u.getPort()), 15000); }
            catch (IOException e) { close(); throw e; }
        }
        public InputStream openInputStream() throws IOException { return s.getInputStream(); }
        public DataInputStream openDataInputStream() throws IOException { return new DataInputStream(s.getInputStream()); }
        public OutputStream openOutputStream() throws IOException { return s.getOutputStream(); }
        public DataOutputStream openDataOutputStream() throws IOException { return new DataOutputStream(s.getOutputStream()); }
        public void setSocketOption(byte o, int v) throws IOException { if (o == KEEPALIVE) s.setKeepAlive(v != 0); }
        public int getSocketOption(byte o) { return -1; }
        public String getAddress() { return s.getInetAddress().getHostAddress(); }
        public String getLocalAddress() { return s.getLocalAddress().getHostAddress(); }
        public int getPort() { return s.getPort(); }
        public int getLocalPort() { return s.getLocalPort(); }
        public void close() throws IOException { runner.Host.untrack(s); s.close(); }
    }
    private static final class Http implements HttpsConnection {
        private final HttpURLConnection c;
        Http(String url) throws IOException {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(15000); c.setReadTimeout(15000);
        }
        public void setRequestMethod(String m) throws IOException { c.setRequestMethod(m); if (POST.equals(m)) c.setDoOutput(true); }
        public void setRequestProperty(String k, String v) { c.setRequestProperty(k, v); }
        public int getResponseCode() throws IOException { return c.getResponseCode(); }
        public String getHeaderField(String k) { return c.getHeaderField(k); }
        public String getHeaderField(int n) { return c.getHeaderField(n); }
        public String getHeaderFieldKey(int n) { return c.getHeaderFieldKey(n); }
        public int getHeaderFieldInt(String k, int d) { return c.getHeaderFieldInt(k, d); }
        public long getHeaderFieldDate(String k, long d) { return c.getHeaderFieldDate(k, d); }
        public String getResponseMessage() throws IOException { return c.getResponseMessage(); }
        public String getRequestMethod() { return c.getRequestMethod(); }
        public String getRequestProperty(String k) { return c.getRequestProperty(k); }
        public String getURL() { return c.getURL().toString(); }
        public String getHost() { return c.getURL().getHost(); }
        public int getPort() { int p = c.getURL().getPort(); return p < 0 ? c.getURL().getDefaultPort() : p; }
        public String getFile() { return c.getURL().getPath(); }
        public String getProtocol() { return c.getURL().getProtocol(); }
        public String getQuery() { return c.getURL().getQuery(); }
        public String getRef() { return c.getURL().getRef(); }
        public long getDate() { return c.getDate(); }
        public long getExpiration() { return c.getExpiration(); }
        public long getLastModified() { return c.getLastModified(); }
        public String getType() { return c.getContentType(); }
        public String getEncoding() { return c.getContentEncoding(); }
        public long getLength() { return c.getContentLengthLong(); }
        public InputStream openInputStream() throws IOException { return c.getInputStream(); }
        public DataInputStream openDataInputStream() throws IOException { return new DataInputStream(c.getInputStream()); }
        public OutputStream openOutputStream() throws IOException { c.setDoOutput(true); return c.getOutputStream(); }
        public DataOutputStream openDataOutputStream() throws IOException { return new DataOutputStream(openOutputStream()); }
        public void close() { c.disconnect(); }
    }
}
