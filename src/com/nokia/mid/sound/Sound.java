package com.nokia.mid.sound;
import javax.microedition.media.*;
import javax.microedition.media.control.VolumeControl;

/** WAV and single tones play; Nokia ringtone data (FORMAT_TONE) is accepted but silent. */
public class Sound {
    public static final int FORMAT_TONE = 1, FORMAT_WAV = 5, SOUND_PLAYING = 0, SOUND_STOPPED = 1, SOUND_UNINITIALIZED = 3;
    private Player p; private int freq; private long ms; private int gain = 255; private volatile int state = SOUND_STOPPED; private SoundListener l;
    public Sound(byte[] d, int type) { init(d, type); }
    public Sound(int freq, long ms) { init(freq, ms); }
    public void init(byte[] d, int type) {
        release(); freq = 0;
        try { p = runner.Sound.create(d, type == FORMAT_WAV ? "audio/x-wav" : "nokia/tone"); } catch (MediaException e) { throw new IllegalArgumentException(e.toString()); }
        p.addPlayerListener((x, e, o) -> { if (PlayerListener.END_OF_MEDIA.equals(e)) set(SOUND_STOPPED); }); setGain(gain); state = SOUND_STOPPED;
    }
    public void init(int f, long ms) { release(); freq = f; this.ms = ms; state = SOUND_STOPPED; }
    private void set(int s) { state = s; SoundListener x = l; if (x != null) x.soundStateChanged(this, s); }
    public void play(int loop) {
        try {
            if (p != null) { p.stop(); p.setMediaTime(0); p.setLoopCount(loop == 0 ? -1 : loop); set(SOUND_PLAYING); p.start(); }
            else if (freq > 0) runner.Sound.tone((int) Math.max(0, Math.min(127, Math.round(69 + 12 * Math.log(freq / 440.0) / Math.log(2)))), (int) ms, gain * 100 / 255);
        } catch (MediaException e) { set(SOUND_STOPPED); }
    }
    public void stop() { try { if (p != null) p.stop(); } catch (MediaException ignored) {} if (state == SOUND_PLAYING) set(SOUND_STOPPED); }
    public void resume() { try { if (p != null) { set(SOUND_PLAYING); p.start(); } } catch (MediaException e) { set(SOUND_STOPPED); } }
    public void release() { if (p != null) p.close(); p = null; state = SOUND_UNINITIALIZED; }
    public int getState() { return state; }
    public int getGain() { return gain; }
    public void setGain(int g) { gain = Math.max(0, Math.min(255, g)); if (p != null) ((VolumeControl) p.getControl("VolumeControl")).setLevel(gain * 100 / 255); }
    public void setSoundListener(SoundListener x) { l = x; }
    public static int getConcurrentSoundCount(int type) { return 1; }
    public static int[] getSupportedFormats() { return new int[]{FORMAT_TONE, FORMAT_WAV}; }
}
