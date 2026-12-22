package javax.microedition.io;
import java.io.IOException;
public interface HttpConnection extends ContentConnection {
    String GET = "GET", POST = "POST", HEAD = "HEAD"; int HTTP_OK = 200, HTTP_MOVED_PERM = 301, HTTP_MOVED_TEMP = 302, HTTP_BAD_REQUEST = 400, HTTP_NOT_FOUND = 404, HTTP_INTERNAL_ERROR = 500;
    void setRequestMethod(String m) throws IOException;
    void setRequestProperty(String k, String v) throws IOException;
    int getResponseCode() throws IOException;
    String getHeaderField(String k) throws IOException; String getHeaderField(int n) throws IOException; String getHeaderFieldKey(int n) throws IOException;
    int getHeaderFieldInt(String k, int d) throws IOException; long getHeaderFieldDate(String k, long d) throws IOException;
    String getResponseMessage() throws IOException; String getRequestMethod(); String getRequestProperty(String k);
    String getURL(); String getHost(); int getPort(); String getFile(); String getProtocol(); String getQuery(); String getRef();
    long getDate() throws IOException; long getExpiration() throws IOException; long getLastModified() throws IOException;
}
