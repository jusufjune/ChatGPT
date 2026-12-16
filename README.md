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

## Downloads

The Android download helper code is included. Download behavior can vary by Android version and by how the ChatGPT website serves a file.
