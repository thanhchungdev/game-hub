package javax.microedition.media;
import java.io.*;
import runner.Sound;

public final class Manager {
    public static final String TONE_DEVICE_LOCATOR = "device://tone", MIDI_DEVICE_LOCATOR = "device://midi";
    private Manager() {}
    public static String[] getSupportedContentTypes(String protocol) { return new String[]{"audio/x-wav", "audio/midi", "audio/sp-midi", "audio/x-tone-seq"}; }
    public static String[] getSupportedProtocols(String type) { return new String[]{"device", "http"}; }
    public static Player createPlayer(InputStream in, String type) throws IOException, MediaException {
        if (in == null) throw new IllegalArgumentException();
        ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[4096];
        for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n);
        return Sound.create(o.toByteArray(), type);
    }
    public static Player createPlayer(String locator) throws IOException, MediaException {
        if (locator == null) throw new IllegalArgumentException();
        if (locator.startsWith("device://")) return Sound.create(null, "audio/x-tone-seq");
        if (locator.startsWith("http")) return createPlayer(javax.microedition.io.Connector.openInputStream(locator), null);
        throw new MediaException("khong ho tro: " + locator);
    }
    public static void playTone(int note, int ms, int volume) throws MediaException { Sound.tone(note, ms, volume); }
}
