# ChatGPT Brown v4 — Auto Download + Local File Library

A personal Android WebView wrapper for https://chatgpt.com. Unofficial; not developed or endorsed by OpenAI.

## App identity
- App name: ChatGPT Brown
- Android application ID: `com.yusuf.chatgptbrown`
- The identity is preserved from the prior Brown project. Brown and Red remain separate apps.

## v4 features
- Existing ChatGPT WebView, upload chooser, offline detection/retry, and chunked Blob/Data URL handling are retained.
- Downloads are saved to Android `Download/ChatGPT Brown` where supported.
- A private persistent copy is stored in the app's internal `ChatGPTLibrary` folder. It remains until the user deletes it or uninstalls the app.
- A floating **Pustaka File** button opens a local library with file name, size, modified date, Open, and Delete actions.
- HTTP(S) downloads started by Android DownloadManager are imported into the private library after successful completion.
- Blob/Data URL downloads are written to the private library and public Downloads folder.

## Build using GitHub Actions
1. Extract this ZIP.
2. Upload all contents to the matching existing repository (`chatgpt-brown`), including hidden `.github/workflows`.
3. Commit/push to `main` or `master`, or manually run **Build ChatGPT Brown APK** in Actions.
4. Download the `chatgpt-brown-apk` artifact, extract it, and install `app-debug.apk`.

## Important persistence and signing notes
- Files in the private library remain until deleted by the user, but uninstalling the app removes its private internal files. Public copies in Android Downloads normally remain.
- The private library is not synced to another phone and is not a cloud backup.
- Rebuilding debug APKs on GitHub can change the debug signing key. If Android rejects an update because of signature mismatch, uninstall only this app variant before installing the new APK. The other variant remains installed.
- Test downloads after building. This source package has not been compiled or device-tested in this environment.
