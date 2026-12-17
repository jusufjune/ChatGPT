package APP_ID_PLACEHOLDER;

import android.app.DownloadManager;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Environment;
import android.os.Build;
import android.net.NetworkRequest;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.URLUtil;
import android.webkit.WebView;
import android.webkit.JavascriptInterface;
import android.widget.Toast;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    private FileSaver saver;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ConnectivityManager connectivity;
    private ConnectivityManager.NetworkCallback networkCallback;
    private boolean offlinePageShown = false;
    private boolean networkCallbackRegistered = false;

    // Blob/data downloads are handled in JavaScript because Android's DownloadListener
    // is not consistently called for object URLs created by web applications.
    private static final String DOWNLOAD_HOOK =
        "(function(){if(window.__chatgptBrownDownloadHook)return;window.__chatgptBrownDownloadHook=true;"
      + "function saveBlob(blob,name){try{var r=new FileReader();r.onloadend=function(){"
      + "var u=String(r.result||'');var i=u.indexOf(',');if(i<0){AndroidSaver.fail();return;}"
      + "AndroidSaver.save(u.substring(i+1),name||'chatgpt-download',blob.type||'application/octet-stream');};"
      + "r.onerror=function(){AndroidSaver.fail();};r.readAsDataURL(blob);}catch(e){AndroidSaver.fail();}}"
      + "document.addEventListener('click',function(e){var a=e.target&&e.target.closest?e.target.closest('a[download]'):null;"
      + "if(!a)return;var href=a.href||'';if(href.indexOf('blob:')===0){e.preventDefault();e.stopImmediatePropagation();"
      + "var name=a.getAttribute('download')||'chatgpt-download';fetch(href).then(function(x){if(!x.ok)throw Error('download');return x.blob();})"
      + ".then(function(b){saveBlob(b,name);}).catch(function(){AndroidSaver.fail();});}"
      + "else if(href.indexOf('data:')===0){e.preventDefault();e.stopImmediatePropagation();"
      + "var name=a.getAttribute('download')||'chatgpt-download';fetch(href).then(function(x){return x.blob();})"
      + ".then(function(b){saveBlob(b,name);}).catch(function(){AndroidSaver.fail();});}},true);})();";

    private final Runnable injector = new Runnable() {
        @Override public void run() {
            WebView wv = getWebViewSafe();
            if (wv != null && !offlinePageShown) wv.evaluateJavascript(DOWNLOAD_HOOK, null);
            handler.postDelayed(this, 1800);
        }
    };

    private WebView getWebViewSafe() {
        return getBridge() == null ? null : getBridge().getWebView();
    }

    private void setupDownloads() {
        WebView wv = getWebViewSafe();
        if (wv == null) return;
        if (saver == null) {
            saver = new FileSaver(this);
            wv.addJavascriptInterface(saver, "AndroidSaver");
            wv.addJavascriptInterface(new RetryBridge(), "AndroidRetry");
            wv.setDownloadListener(new DownloadListener() {
                @Override public void onDownloadStart(String url, String userAgent,
                        String contentDisposition, String mimeType, long contentLength) {
                    handleDownload(url, userAgent, contentDisposition, mimeType);
                }
            });
        }
    }

    private void handleDownload(String url, String userAgent, String contentDisposition, String mimeType) {
        if (url == null || url.length() == 0) {
            if (saver != null) saver.toast("Alamat unduhan tidak valid");
            return;
        }
        try {
            String name = NameFix.fixName(URLUtil.guessFileName(url, contentDisposition, mimeType), mimeType);
            if (url.startsWith("data:")) {
                int comma = url.indexOf(',');
                if (comma < 0) throw new IllegalArgumentException("Data URL tidak valid");
                String meta = url.substring(0, comma);
                String body = url.substring(comma + 1);
                byte[] bytes = meta.contains(";base64")
                    ? Base64.decode(body, Base64.DEFAULT)
                    : Uri.decode(body).getBytes("UTF-8");
                saver.saveBytes(bytes, name, mimeType);
                return;
            }
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                saver.toast("Jenis unduhan ini belum didukung");
                return;
            }
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
            if (mimeType != null && !mimeType.isEmpty()) request.setMimeType(mimeType);
            String cookie = CookieManager.getInstance().getCookie(url);
            if (cookie != null && !cookie.isEmpty()) request.addRequestHeader("Cookie", cookie);
            if (userAgent != null && !userAgent.isEmpty()) request.addRequestHeader("User-Agent", userAgent);
            request.setTitle(name);
            request.setDescription("Mengunduh dari ChatGPT Brown");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
            DownloadManager manager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (manager == null) throw new IllegalStateException("Download Manager tidak tersedia");
            manager.enqueue(request);
            saver.toast("Unduhan dimulai: " + name + " — periksa folder Download");
        } catch (Exception e) {
            if (saver != null) saver.toast("Gagal memulai unduhan. Coba lagi saat internet stabil.");
        }
    }

    private class RetryBridge {
        @JavascriptInterface public void reload() {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    if (hasValidatedInternet()) {
                        offlinePageShown = false;
                        WebView wv = getWebViewSafe();
                        if (wv != null) wv.loadUrl("https://chatgpt.com");
                    } else if (saver != null) {
                        saver.toast("Internet belum tersedia. Periksa Wi-Fi atau data seluler.");
                    }
                }
            });
        }
    }

    private boolean hasValidatedInternet() {
        try {
            if (connectivity == null) connectivity = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
                android.net.NetworkInfo info = connectivity == null ? null : connectivity.getActiveNetworkInfo();
                return info != null && info.isConnected();
            }
            Network active = connectivity == null ? null : connectivity.getActiveNetwork();
            NetworkCapabilities caps = active == null ? null : connectivity.getNetworkCapabilities(active);
            return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        } catch (Exception e) { return false; }
    }

    private void showOfflinePage() {
        WebView wv = getWebViewSafe();
        if (wv == null || offlinePageShown) return;
        offlinePageShown = true;
        String html = "<!doctype html><html lang='id'><meta name='viewport' content='width=device-width,initial-scale=1'>"
          + "<meta name='theme-color' content='#8b4513'><style>body{margin:0;background:#8b4513;color:#fff;"
          + "font:16px system-ui;min-height:100vh;display:grid;place-items:center;text-align:center}main{padding:28px}"
          + "button{border:0;border-radius:24px;padding:13px 24px;background:#fff;color:#8b4513;font-weight:700;font-size:16px}"
          + "p{opacity:.85;line-height:1.5}</style><main><h2>ChatGPT Brown</h2><h3>Koneksi internet terputus</h3>"
          + "<p>Periksa koneksi Wi-Fi atau data seluler Anda.<br>ChatGPT akan dibuka kembali setelah internet tersedia.</p>"
          + "<button onclick='AndroidRetry.reload()'>Coba lagi</button></main></html>";
        wv.loadDataWithBaseURL("https://chatgpt.com/", html, "text/html", "UTF-8", null);
    }

    private void registerNetworkMonitor() {
        if (networkCallbackRegistered) return;
        connectivity = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivity == null) return;
        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override public void onAvailable(Network network) { checkNetworkState(); }
            @Override public void onLost(Network network) { checkNetworkState(); }
            @Override public void onCapabilitiesChanged(Network network, NetworkCapabilities caps) { checkNetworkState(); }
        };
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                connectivity.registerDefaultNetworkCallback(networkCallback);
            } else {
                NetworkRequest request = new NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build();
                connectivity.registerNetworkCallback(request, networkCallback);
            }
            networkCallbackRegistered = true;
            checkNetworkState();
        } catch (Exception ignored) { }
    }

    private void checkNetworkState() {
        handler.post(new Runnable() {
            @Override public void run() {
                if (hasValidatedInternet()) {
                    if (offlinePageShown) {
                        offlinePageShown = false;
                        WebView wv = getWebViewSafe();
                        if (wv != null) wv.loadUrl("https://chatgpt.com");
                    }
                } else {
                    showOfflinePage();
                }
            }
        });
    }

    private void unregisterNetworkMonitor() {
        if (networkCallbackRegistered && connectivity != null && networkCallback != null) {
            try { connectivity.unregisterNetworkCallback(networkCallback); } catch (Exception ignored) { }
        }
        networkCallbackRegistered = false;
        networkCallback = null;
    }

    @Override public void onResume() {
        super.onResume();
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        WebView wv = getWebViewSafe();
        if (wv != null) cm.setAcceptThirdPartyCookies(wv, true);
        setupDownloads();
        handler.removeCallbacks(injector);
        handler.post(injector);
        registerNetworkMonitor();
    }

    @Override public void onPause() {
        handler.removeCallbacks(injector);
        unregisterNetworkMonitor();
        CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override public void onStop() {
        CookieManager.getInstance().flush();
        super.onStop();
    }
}
