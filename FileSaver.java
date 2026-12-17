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
import java.io.FileOutputStream;
import java.io.OutputStream;

public class FileSaver {
    private final Activity act;
    public FileSaver(Activity activity) { act = activity; }

    @JavascriptInterface
    public void save(String base64, String name, String mime) {
        try {
            if (name == null || name.trim().isEmpty()) name = "chatgpt-brown-" + System.currentTimeMillis();
            saveBytes(Base64.decode(base64, Base64.DEFAULT), name, mime);
        } catch (Exception e) { toast("Gagal menyimpan file. Coba unduh kembali."); }
    }

    @JavascriptInterface public void fail() { toast("Gagal mengunduh file. Periksa koneksi lalu coba lagi."); }

    public void toast(final String message) {
        act.runOnUiThread(new Runnable() {
            @Override public void run() { Toast.makeText(act, message, Toast.LENGTH_LONG).show(); }
        });
    }

    public void saveBytes(byte[] data, String rawName, String mime) throws Exception {
        String name = NameFix.fixName(rawName, mime);
        String ext = NameFix.extOf(name);
        if (ext.length() == 0 || ext.equals("bin")) {
            String detected = NameFix.sniff(data);
            if (detected != null) name = NameFix.withExt(name, detected);
        }
        String guessedMime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(NameFix.extOf(name));
        if (guessedMime != null && (mime == null || mime.isEmpty() || mime.contains("octet-stream"))) mime = guessedMime;
        if (mime == null || mime.isEmpty()) mime = "application/octet-stream";

        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Downloads.DISPLAY_NAME, name);
            values.put(MediaStore.Downloads.MIME_TYPE, mime);
            values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            Uri uri = act.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new IllegalStateException("Tidak dapat membuat berkas unduhan");
            try (OutputStream out = act.getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new IllegalStateException("Tidak dapat membuka berkas");
                out.write(data);
                out.flush();
            }
            toast("Berhasil disimpan di Download: " + name);
        } else {
            File dir = act.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            if (dir == null) throw new IllegalStateException("Folder penyimpanan tidak tersedia");
            if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("Tidak dapat membuat folder");
            try (FileOutputStream out = new FileOutputStream(new File(dir, name))) {
                out.write(data);
                out.flush();
            }
            toast("Berhasil disimpan: " + name);
        }
    }
}
