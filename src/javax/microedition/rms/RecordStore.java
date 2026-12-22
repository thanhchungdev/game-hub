package javax.microedition.rms;
import java.io.*;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.file.*;
import java.util.*;

/** One file per store, rewritten atomically on each change. */
public class RecordStore {
    private static final Map<String, RecordStore> open = new HashMap<>();
    private final String name; private final TreeMap<Integer, byte[]> recs = new TreeMap<>(); private int nextId = 1;
    private RecordStore(String name) { this.name = name; }

    private static File file(String n) {
        try { return new File(runner.Host.dataDir, URLEncoder.encode(n, "UTF-8").replace("*", "%2A") + ".rms"); }
        catch (UnsupportedEncodingException e) { throw new IllegalStateException(e); }
    }
    public static RecordStore openRecordStore(String name, boolean create) throws RecordStoreException {
        synchronized (open) {
            RecordStore r = open.get(name);
            if (r != null) return r;
            File f = file(name); r = new RecordStore(name);
            if (f.exists()) {
                try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(f)))) {
                    r.nextId = in.readInt();
                    for (int n = in.readInt(); n > 0; n--) { int id = in.readInt(); byte[] b = new byte[in.readInt()]; in.readFully(b); r.recs.put(id, b); }
                } catch (IOException e) { throw new RecordStoreException(e.toString()); }
            } else if (create) r.save();
            else throw new RecordStoreNotFoundException(name);
            open.put(name, r);
            return r;
        }
    }
    private void save() throws RecordStoreException {
        File f = file(name), t = new File(f.getPath() + ".tmp"); f.getParentFile().mkdirs();
        try {
            try (DataOutputStream o = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(t)))) {
                o.writeInt(nextId); o.writeInt(recs.size());
                for (Map.Entry<Integer, byte[]> e : recs.entrySet()) { o.writeInt(e.getKey()); o.writeInt(e.getValue().length); o.write(e.getValue()); }
            }
            Files.move(t.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) { throw new RecordStoreException(e.toString()); }
    }
    public static void deleteRecordStore(String name) throws RecordStoreException {
        synchronized (open) { open.remove(name); if (!file(name).delete()) throw new RecordStoreNotFoundException(name); }
    }
    public static String[] listRecordStores() {
        String[] fs = runner.Host.dataDir.list((d, n) -> n.endsWith(".rms"));
        if (fs == null || fs.length == 0) return null;
        try { for (int i = 0; i < fs.length; i++) fs[i] = URLDecoder.decode(fs[i].substring(0, fs[i].length() - 4), "UTF-8"); }
        catch (UnsupportedEncodingException e) { throw new IllegalStateException(e); }
        return fs;
    }
    public static final int AUTHMODE_PRIVATE = 0, AUTHMODE_ANY = 1;
    public static RecordStore openRecordStore(String n, boolean create, int auth, boolean writable) throws RecordStoreException { return openRecordStore(n, create); }
    private final List<RecordListener> listeners = new java.util.concurrent.CopyOnWriteArrayList<>(); private int version; private long modified = System.currentTimeMillis();
    public void addRecordListener(RecordListener l) { if (!listeners.contains(l)) listeners.add(l); }
    public void removeRecordListener(RecordListener l) { listeners.remove(l); }
    private void touched() { version++; modified = System.currentTimeMillis(); }
    public int getVersion() { return version; }
    public long getLastModified() { return modified; }
    public void setMode(int auth, boolean writable) {}
    public synchronized int getSize() { int n = 0; for (byte[] b : recs.values()) n += b.length + 16; return n; }
    public int getSizeAvailable() { return 4 << 20; }
    public synchronized int getRecordSize(int id) throws RecordStoreException { check(id); return recs.get(id).length; }
    public synchronized int getRecord(int id, byte[] out, int off) throws RecordStoreException { check(id); byte[] b = recs.get(id); System.arraycopy(b, 0, out, off, b.length); return b.length; }
    public RecordEnumeration enumerateRecords(RecordFilter f, RecordComparator c, boolean keep) { return new Enum(f, c, keep); }
    private final class Enum implements RecordEnumeration, RecordListener {
        private final RecordFilter f; private final RecordComparator c; private boolean keep; private List<Integer> ids; private int at; // at = index of next
        Enum(RecordFilter f, RecordComparator c, boolean keep) { this.f = f; this.c = c; rebuild(); keepUpdated(keep); }
        public void rebuild() {
            synchronized (RecordStore.this) {
                ids = new ArrayList<>();
                for (Map.Entry<Integer, byte[]> e : recs.entrySet()) if (f == null || f.matches(e.getValue().clone())) ids.add(e.getKey());
                if (c != null) ids.sort((a, b) -> c.compare(recs.get(a).clone(), recs.get(b).clone()));
                at = 0;
            }
        }
        public int numRecords() { return ids.size(); }
        public boolean hasNextElement() { return at < ids.size(); }
        public boolean hasPreviousElement() { return at > 0; }
        public int nextRecordId() throws InvalidRecordIDException { if (!hasNextElement()) throw new InvalidRecordIDException(); return ids.get(at++); }
        public int previousRecordId() throws InvalidRecordIDException { if (!hasPreviousElement()) throw new InvalidRecordIDException(); return ids.get(--at); }
        public byte[] nextRecord() throws RecordStoreException { return getRecord(nextRecordId()); }
        public byte[] previousRecord() throws RecordStoreException { return getRecord(previousRecordId()); }
        public void reset() { at = 0; }
        public void keepUpdated(boolean k) { keep = k; if (k) addRecordListener(this); else removeRecordListener(this); }
        public boolean isKeptUpdated() { return keep; }
        public void destroy() { removeRecordListener(this); }
        public void recordAdded(RecordStore s, int id) { rebuild(); }
        public void recordChanged(RecordStore s, int id) { rebuild(); }
        public void recordDeleted(RecordStore s, int id) { rebuild(); }
    }
    public void closeRecordStore() {}
    public String getName() { return name; }
    public synchronized int getNumRecords() { return recs.size(); }
    public synchronized int getNextRecordID() { return nextId; }
    private static byte[] cut(byte[] d, int off, int len) { return d == null ? new byte[0] : Arrays.copyOfRange(d, off, off + len); }
    public synchronized int addRecord(byte[] d, int off, int len) throws RecordStoreException {
        int id = nextId++; recs.put(id, cut(d, off, len)); save(); touched(); for (RecordListener l : listeners) l.recordAdded(this, id); return id;
    }
    private void check(int id) throws InvalidRecordIDException { if (!recs.containsKey(id)) throw new InvalidRecordIDException("" + id); }
    public synchronized void setRecord(int id, byte[] d, int off, int len) throws RecordStoreException { check(id); recs.put(id, cut(d, off, len)); save(); touched(); for (RecordListener l : listeners) l.recordChanged(this, id); }
    public synchronized void deleteRecord(int id) throws RecordStoreException { check(id); recs.remove(id); save(); touched(); for (RecordListener l : listeners) l.recordDeleted(this, id); }
    public synchronized byte[] getRecord(int id) throws RecordStoreException { check(id); byte[] b = recs.get(id); return b.length == 0 ? null : b.clone(); }
}
