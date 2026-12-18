package APP_ID_PLACEHOLDER;

import android.app.Activity;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.MimeTypeMap;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Streams large WebView-generated files to disk in small chunks. */
public class FileSaver {
    private final Activity act;
    private final Map<String, ChunkSession> sessions = new ConcurrentHashMap<>();

    private static class ChunkSession {
        final File temp;
        final FileOutputStream out;
        final String name;
        final String mime;
        ChunkSession(File f, FileOutputStream o, String n, String m) {
            temp = f; out = o; name = n; mime = m;
        }
    }

    public FileSaver(Activity activity) { act = activity; }

    @JavascriptInterface
    public void save(String base64, String name, String mime) {
        try {
            if (name == null || name.trim().isEmpty()) name = "chatgpt-file-" + System.currentTimeMillis();
            saveBytes(Base64.decode(base64, Base64.DEFAULT), name, mime);
        } catch (Exception e) { toast("Gagal menyimpan file. Coba unduh kembali."); }
    }

    @JavascriptInterface
    public synchronized String beginChunked(String rawName, String mime) {
        try {
            String name = NameFix.fixName(rawName, mime);
            if (name == null || name.trim().isEmpty()) name = "chatgpt-file-" + System.currentTimeMillis();
            File temp = File.createTempFile("chatgpt-download-", ".part", act.getCacheDir());
            String id = UUID.randomUUID().toString();
            sessions.put(id, new ChunkSession(temp, new FileOutputStream(temp), name, mime));
            return id;
        } catch (Exception e) {
            toast("Tidak dapat menyiapkan penyimpanan file.");
            return "";
        }
    }

    @JavascriptInterface
    public void appendChunk(String id, String base64) {
        ChunkSession session = sessions.get(id);
        if (session == null) return;
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            synchronized (session) { session.out.write(bytes); }
        } catch (Exception e) {
            abortChunked(id);
            toast("Transfer file terputus. Silakan unduh ulang.");
        }
    }

    @JavascriptInterface
    public void finishChunked(String id) {
        ChunkSession session = sessions.remove(id);
        if (session == null) return;
        try {
            synchronized (session) { session.out.flush(); session.out.close(); }
            saveTempFile(session.temp, session.name, session.mime);
        } catch (Exception e) {
            try { session.out.close(); } catch (Exception ignored) { }
            toast("Gagal menyimpan file. Periksa ruang penyimpanan.");
        } finally { try { session.temp.delete(); } catch (Exception ignored) { } }
    }

    @JavascriptInterface
    public void failChunked(String id) {
        abortChunked(id);
        toast("Gagal mengunduh file. Tautan mungkin kedaluwarsa; buat ulang file lalu unduh kembali.");
    }

    private void abortChunked(String id) {
        ChunkSession session = sessions.remove(id);
        if (session != null) {
            try { session.out.close(); } catch (Exception ignored) { }
            try { session.temp.delete(); } catch (Exception ignored) { }
        }
    }

    @JavascriptInterface public void fail() {
        toast("Gagal mengunduh file. Periksa koneksi lalu coba lagi.");
    }

    public void toast(final String message) {
        act.runOnUiThread(new Runnable() {
            @Override public void run() {
                Toast.makeText(act, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    public void saveBytes(byte[] data, String rawName, String mime) throws Exception {
        String name = NameFix.fixName(rawName, mime);
        String ext = NameFix.extOf(name);
        if (ext.length() == 0 || ext.equals("bin")) {
            String detected = NameFix.sniff(data);
            if (detected != null) name = NameFix.withExt(name, detected);
        }
        File temp = File.createTempFile("chatgpt-download-", ".part", act.getCacheDir());
        try (FileOutputStream out = new FileOutputStream(temp)) {
            out.write(data); out.flush();
        }
        try { saveTempFile(temp, name, mime); }
        finally { temp.delete(); }
    }

    private void saveTempFile(File temp, String rawName, String rawMime) throws Exception {
        String name = NameFix.fixName(rawName, rawMime);
        String ext = NameFix.extOf(name);
        String mime = rawMime;
        String guessed = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
        if ((mime == null || mime.isEmpty() || mime.contains("octet-stream")) && guessed != null) mime = guessed;
        if (mime == null || mime.isEmpty()) mime = "application/octet-stream";

        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Downloads.DISPLAY_NAME, name);
            values.put(MediaStore.Downloads.MIME_TYPE, mime);
            values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            values.put(MediaStore.Downloads.IS_PENDING, 1);
            Uri uri = act.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new IllegalStateException("Tidak dapat membuat berkas unduhan");
            boolean success = false;
            try (FileInputStream in = new FileInputStream(temp);
                 OutputStream out = act.getContentResolver().openOutputStream(uri, "w")) {
                if (out == null) throw new IllegalStateException("Tidak dapat membuka berkas unduhan");
                byte[] buffer = new byte[64 * 1024];
                int count;
                while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
                out.flush();
                ContentValues done = new ContentValues();
                done.put(MediaStore.Downloads.IS_PENDING, 0);
                act.getContentResolver().update(uri, done, null, null);
                success = true;
            } finally {
                if (!success) act.getContentResolver().delete(uri, null, null);
            }
            toast("Berhasil disimpan di Download: " + name);
        } else {
            File dir = act.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            if (dir == null) throw new IllegalStateException("Folder penyimpanan tidak tersedia");
            if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("Tidak dapat membuat folder");
            File dest = new File(dir, name);
            try (FileInputStream in = new FileInputStream(temp); FileOutputStream out = new FileOutputStream(dest)) {
                byte[] buffer = new byte[64 * 1024];
                int count;
                while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
                out.flush();
            }
            toast("Berhasil disimpan: " + name);
        }
    }
}
