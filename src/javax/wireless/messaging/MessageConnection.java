package javax.wireless.messaging;
import java.io.IOException;
/** Declared so the game links; Connector refuses sms:// so none is ever created. */
public interface MessageConnection extends javax.microedition.io.Connection {
    String TEXT_MESSAGE = "text";
    String BINARY_MESSAGE = "binary";
    Message newMessage(String type); Message newMessage(String type, String address); int numberOfSegments(Message m);
    Message receive() throws IOException; void setMessageListener(MessageListener l) throws IOException;
    void send(Message m) throws IOException;
}
