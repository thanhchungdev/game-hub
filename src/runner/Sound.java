package runner;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import javax.microedition.lcdui.Display;
import javax.microedition.media.*;
import javax.microedition.media.Control;
import javax.microedition.media.control.*;
import javax.sound.midi.*;

/** A server has no speaker: players keep correct timing and events but make no sound. */
public final class Sound {
    private Sound() {}
    public static Player create(byte[] d, String type) throws MediaException {
        if (d == null) return new Tone(type);
        if ("audio/x-tone-seq".equals(type)) { Tone t = new Tone(type); t.setSequence(d); return t; }
        Silent p = new Silent(type);
        if (starts(d, 0, "MThd")) try { p.us = MidiSystem.getSequence(new ByteArrayInputStream(d)).getMicrosecondLength(); } catch (InvalidMidiDataException | IOException e) { throw new MediaException(e.toString()); }
        else if (starts(d, 0, "RIFF") && d.length > 44) { int rate = (d[28] & 255) | (d[29] & 255) << 8 | (d[30] & 255) << 16; if (rate > 0) p.us = (d.length - 44) * 1000000L / rate; }
        return p;
    }
    private static boolean starts(byte[] d, int at, String s) {
        if (d.length < at + s.length()) return false;
        for (int i = 0; i < s.length(); i++) if (d[at + i] != s.charAt(i)) return false;
        return true;
    }
    public static void tone(int note, int ms, int volume) { if (note < 0 || note > 127 || ms <= 0) throw new IllegalArgumentException(); }

    private static class Silent implements Player, VolumeControl {
        private final List<PlayerListener> ls = new CopyOnWriteArrayList<>(); private final String type;
        int state = UNREALIZED; private int loops = 1, level = 100; private boolean muted; long us; private long at, since; private Future<?> end;
        Silent(String type) { this.type = type; }
        private void fire(String e, Object d) { for (PlayerListener l : ls) Display.post(() -> l.playerUpdate(this, e, d)); }
        private void open() { Host.check(); if (state == CLOSED) throw new IllegalStateException("player closed"); }
        public synchronized void realize() throws MediaException { open(); if (state < REALIZED) state = REALIZED; }
        public synchronized void prefetch() throws MediaException { realize(); if (state < PREFETCHED) state = PREFETCHED; }
        public synchronized void start() throws MediaException {
            prefetch(); if (state == STARTED) return;
            state = STARTED; since = System.nanoTime() / 1000; fire(PlayerListener.STARTED, at);
            if (loops > 0) end = web.Clock.after(Math.max(1, (us * loops - at) / 1000), this::finished);
        }
        private synchronized void finished() { if (state != STARTED || Host.isClosed()) return; state = PREFETCHED; at = 0; fire(PlayerListener.END_OF_MEDIA, us); }
        public synchronized void stop() {
            open(); if (state != STARTED) return;
            at = getMediaTime(); state = PREFETCHED; if (end != null) end.cancel(false); fire(PlayerListener.STOPPED, at);
        }
        public synchronized void deallocate() { stop(); if (state == PREFETCHED) state = REALIZED; }
        public synchronized void close() { if (state == CLOSED) return; stop(); state = CLOSED; fire(PlayerListener.CLOSED, null); }
        public synchronized int getState() { return state; }
        public synchronized void setLoopCount(int n) { if (n == 0) throw new IllegalArgumentException(); if (state == STARTED) throw new IllegalStateException(); loops = n; }
        public long getDuration() { return us == 0 ? TIME_UNKNOWN : us; }
        public synchronized long getMediaTime() { long t = state == STARTED ? at + System.nanoTime() / 1000 - since : at; return us > 0 ? t % us : 0; }
        public synchronized long setMediaTime(long t) { at = Math.max(0, Math.min(us, t)); since = System.nanoTime() / 1000; return at; }
        public String getContentType() { return type; }
        public void addPlayerListener(PlayerListener l) { if (l != null) ls.add(l); }
        public void removePlayerListener(PlayerListener l) { ls.remove(l); }
        public Control getControl(String t) { return t.endsWith("VolumeControl") || t.endsWith("ToneControl") && this instanceof ToneControl ? this : null; }
        public Control[] getControls() { return new Control[]{this}; }
        public int getLevel() { return level; }
        public int setLevel(int v) { level = Math.max(0, Math.min(100, v)); fire(PlayerListener.VOLUME_CHANGED, this); return level; }
        public boolean isMuted() { return muted; }
        public void setMute(boolean m) { muted = m; }
    }

    private static final class Tone extends Silent implements ToneControl {
        Tone(String type) { super(type); }
        private double beats; private Map<Integer, Integer> blocks;
        @Override public void setSequence(byte[] s) {
            if (state >= PREFETCHED) throw new IllegalStateException();
            if (s.length < 2 || s[0] != VERSION || s[1] != 1) throw new IllegalArgumentException("tone sequence");
            int i = 2, tempo = 30, res = 64;
            if (i + 1 < s.length && s[i] == TEMPO) { tempo = s[i + 1]; i += 2; }
            if (i + 1 < s.length && s[i] == RESOLUTION) { res = s[i + 1]; i += 2; }
            if (tempo < 5 || res < 1) throw new IllegalArgumentException("tempo");
            beats = 0; blocks = new HashMap<>();
            try { run(s, i, s.length, 0); } catch (IndexOutOfBoundsException e) { throw new IllegalArgumentException(e.toString()); }
            us = Math.round(beats * 4 / res * 60000000 / (tempo * 4)); // tempo * 4 = quarter notes per minute
        }
        private void run(byte[] s, int i, int end, int depth) {
            if (depth > 8) throw new IllegalArgumentException("nested blocks");
            while (i < end) {
                int c = s[i], v = s[i + 1];
                if (c == BLOCK_START) { blocks.put(v, i + 2); while (!(s[i] == BLOCK_END && s[i + 1] == v)) i += s[i] == REPEAT ? 4 : 2; i += 2; }
                else if (c == PLAY_BLOCK) {
                    Integer b = blocks.get(v); if (b == null) throw new IllegalArgumentException("block");
                    int e = b; while (s[e] != BLOCK_END) e += s[e] == REPEAT ? 4 : 2;
                    run(s, b, e, depth + 1); i += 2;
                } else if (c == SET_VOLUME) i += 2;
                else if (c == REPEAT) { beats += v * s[i + 3]; i += 4; }
                else { if (c < -1 || v < 1) throw new IllegalArgumentException("note"); beats += v; i += 2; }
            }
        }
    }
}
