# ChatGPT Brown (Android WebView wrapper)

A small Android app wrapper that opens the official ChatGPT website (`https://chatgpt.com`) with a brown-themed launcher icon based on the supplied image.

**This is an unofficial personal wrapper, not an OpenAI-developed or OpenAI-endorsed app.** It does not provide a separate ChatGPT account or API; you sign in using your own account.

## Build APK through GitHub

1. Create a new GitHub repository.
2. Upload **all contents** of this folder, keeping `.github/workflows/build-apk.yml` in that exact location.
3. Open the repository's **Actions** tab and enable GitHub Actions if prompted.
4. Select **Build ChatGPT Brown APK** and choose **Run workflow**, or push a commit to `main`/`master`.
5. When the workflow finishes successfully, open its run, scroll to **Artifacts**, and download `chatgpt-brown-apk`.
6. Extract the downloaded ZIP and install `app-debug.apk` on your Android phone. Android may ask you to allow installation from that source.

**Updating an already-installed APK:** this workflow builds a debug APK on a fresh GitHub runner, so its debug signing key may differ from the previous build. If Android refuses the update with a signature conflict, uninstall the old ChatGPT Brown first, then install the new APK. Uninstalling removes the app's local data and login session; you will need to sign in again.

## App details

- Display name: ChatGPT Brown
- Android application ID: `com.yusuf.chatgptbrown`
- Website: `https://chatgpt.com`
- Build: GitHub Actions + Capacitor 6 + Android Gradle
- Launcher image: supplied brown/white icon

## Important sign-in limitation

Some identity providers (including Google sign-in) may block authentication inside embedded Android WebViews. If sign-in is blocked, use the browser sign-in option if available, or sign in through the official ChatGPT app/browser. This wrapper cannot bypass provider security restrictions.

## Change the app name or package ID

Edit `APP_NAME` and `APP_ID` near the top of `.github/workflows/build-apk.yml`. The package ID should be unique and should not be changed after distributing the app if you want Android to treat updates as the same app.

## Android features in this revision

- **Upload photos and documents:** Capacitor 6 installs its native `BridgeWebChromeClient`, which implements Android WebView's file chooser callback. ChatGPT's attachment control can therefore open the Android system picker for images and documents. This is the Capacitor-provided chooser; camera capture behavior depends on Android permissions and device support.
- **Downloads:** normal HTTP/HTTPS downloads are handed to Android `DownloadManager` and saved to the public `Download` folder. JavaScript-generated `blob:` and `data:` download links are intercepted and passed to the native saver, which writes to `Download` on Android 10+.
- **Offline handling:** Android network capability monitoring checks whether internet access is validated. When unavailable, the app shows a brown offline page with a retry button and automatically reloads ChatGPT when a validated connection returns.

## Important limitations

- This is a WebView wrapper around the ChatGPT website. Upload and download flows can still change if the website changes its implementation.
- Very large JavaScript-generated files are transferred through Base64 in this implementation and can use substantial memory. For very large files, prefer a normal HTTP download where the website provides one.
- Google or other identity-provider sign-in may be restricted in embedded WebViews by those providers' security policies.
- The GitHub workflow creates a **debug APK**. It is suitable for personal installation/testing, not a signed release distribution.
