package com.ros70.carmaintenance

/*
 * ============================================================================
 * WHAT THIS FILE IS, IN PLAIN WORDS
 * ============================================================================
 * This whole app is really just ONE screen: a full-screen "WebView", which is
 * Android's built-in component for showing a web page. Instead of a web page
 * out on the internet, we point it at a file that ships INSIDE the app
 * itself (app/src/main/assets/www/index.html — the same app you already
 * tested in the browser). Nothing here changes what that file does; this
 * Kotlin code only:
 *
 *   1. Creates the WebView and loads that local file into it.
 *   2. Makes the Android hardware "Back" button go back a page inside the
 *      app (instead of closing the app) when that's possible.
 *   3. Gives the web page three abilities a browser tab doesn't normally
 *      have, because this is now a real installed app:
 *        a) Opening the phone's own file/camera picker when the app's
 *           "Choose file" buttons are tapped (restoring a backup, or
 *           attaching a photo).
 *        b) Saving a backup .json file straight to the phone's Downloads
 *           folder when you tap "Backup" in Settings.
 *        c) Using the phone's native print dialog when you tap "Print".
 *
 * If you never touch this file again, the app still works. You would only
 * come back here if you wanted to change how printing, backup or the file
 * picker behave.
 * ============================================================================
 */

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.MediaStore
import android.view.Window
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    // The WebView itself — the one and only "screen" of this app.
    private lateinit var webView: WebView

    // --- Bookkeeping for the file-picker (file chooser) flow -------------
    // When the web page's "Choose file" button is tapped, Android asks us
    // (via onShowFileChooser, further down) to go get a file. We remember
    // the callback here so we can hand the chosen file(s) back once the
    // picker activity returns a result.
    private var filePathCallback: ValueCallback<Array<Uri>>? = null

    // If the user picked "Camera" rather than an existing photo, the photo
    // is saved to this temporary file; we need to remember where.
    private var cameraPhotoUri: Uri? = null
    private var cameraPhotoFile: File? = null

    // Modern way to start another app (the system picker / camera) and get
    // a result back, replacing the older startActivityForResult pattern.
    private lateinit var filePickerLauncher: ActivityResultLauncher<Intent>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Let our own background colour show behind the system status bar,
        // so there's no white flash before the page finishes loading.
        WindowCompat.setDecorFitsSystemWindows(window, true)

        registerFilePickerLauncher()

        webView = WebView(this)
        setContentView(webView)
        configureWebView()

        // Load the app's own HTML file, which lives inside the APK itself
        // at app/src/main/assets/www/index.html. Nothing is downloaded —
        // this file:///android_asset/ path is baked into the install.
        webView.loadUrl("file:///android_asset/www/index.html")

        // Make the hardware/gesture "Back" action step back through the
        // app's own screens (e.g. out of the full schedule-document screen)
        // before it ever closes the app.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    // Nothing left to go back to inside the app: let the
                    // system do its normal thing (close the app).
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
            }
        })
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        val settings = webView.settings

        // The app's own JavaScript (all of its logic) needs this on to run
        // at all. Nothing is loaded from the internet, so this does not
        // open the app up to anything from outside it.
        settings.javaScriptEnabled = true

        // Required for the app's saved data (vehicle details, service
        // history, fuel log, etc., which the web page keeps in something
        // called "localStorage") to still be there the next time you open
        // the app.
        settings.domStorageEnabled = true

        // Lets the page load its own images/fonts bundled alongside
        // index.html inside the assets folder.
        settings.allowFileAccess = true

        // There is no login, no cookies that matter, and no cache to keep
        // between app updates beyond what's already in the saved data
        // above, so we keep this simple and default.
        settings.cacheMode = android.webkit.WebSettings.LOAD_DEFAULT

        // Our own JavaScript "bridge" object, described in full further
        // down this file. This is what lets the web page ask Android to
        // save a backup file or open the print dialog.
        webView.addJavascriptInterface(AndroidBridge(), "AndroidBridge")

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) {
                super.onPageFinished(view, url)
                // The web page calls the ordinary web standard `window.print()`
                // when you tap "Print" — that's normal browser JavaScript and
                // needed no changes. A plain WebView, though, has no printer
                // dialog of its own to show when that's called. This one line,
                // run once the page has finished loading, quietly replaces
                // `window.print` with a version that asks Android to show its
                // real, native print dialog instead (see requestPrint() below).
                view.evaluateJavascript(
                    "window.print = function(){ if (window.AndroidBridge) { window.AndroidBridge.requestPrint(); } };",
                    null
                )
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            // Called whenever the web page's own "Choose file" buttons are
            // tapped (the backup-restore picker, and the three photo-
            // attachment fields in Service / Documents / Expenses).
            override fun onShowFileChooser(
                webView: WebView,
                filePathCallback: ValueCallback<Array<Uri>>,
                fileChooserParams: FileChooserParams
            ): Boolean {
                this@MainActivity.filePathCallback?.onReceiveValue(null)
                this@MainActivity.filePathCallback = filePathCallback

                val acceptTypes = fileChooserParams.acceptTypes
                val wantsImages = acceptTypes.any { it.contains("image") }
                val allowMultiple =
                    fileChooserParams.mode == FileChooserParams.MODE_OPEN_MULTIPLE

                // Plain "pick an existing file" intent — works for both the
                // JSON backup picker and the image pickers.
                val mimeType = if (wantsImages) "image/*" else "application/json"
                val getContentIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = mimeType
                    addCategory(Intent.CATEGORY_OPENABLE)
                    if (allowMultiple) putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }

                val chooserIntent: Intent
                if (wantsImages) {
                    // For photo fields, also offer "take a new photo" as one
                    // of the chooser options, alongside picking an existing
                    // one — handy for photographing a receipt or invoice on
                    // the spot.
                    val photoFile = createTempCameraFile()
                    val cameraIntent: Intent? = if (photoFile != null) {
                        cameraPhotoFile = photoFile
                        val uri = FileProvider.getUriForFile(
                            this@MainActivity,
                            "$packageName.fileprovider",
                            photoFile
                        )
                        cameraPhotoUri = uri
                        Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                            putExtra(MediaStore.EXTRA_OUTPUT, uri)
                            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                        }
                    } else null

                    chooserIntent = Intent.createChooser(getContentIntent, "Add photo")
                    if (cameraIntent != null) {
                        chooserIntent.putExtra(
                            Intent.EXTRA_INITIAL_INTENTS,
                            arrayOf(cameraIntent)
                        )
                    }
                } else {
                    chooserIntent = Intent.createChooser(getContentIntent, "Choose backup file")
                }

                return try {
                    filePickerLauncher.launch(chooserIntent)
                    true
                } catch (e: Exception) {
                    this@MainActivity.filePathCallback?.onReceiveValue(null)
                    this@MainActivity.filePathCallback = null
                    false
                }
            }
        }
    }

    private fun registerFilePickerLauncher() {
        filePickerLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            val callback = filePathCallback
            filePathCallback = null

            if (callback == null) return@registerForActivityResult

            if (result.resultCode != Activity.RESULT_OK) {
                callback.onReceiveValue(null)
                return@registerForActivityResult
            }

            val data = result.data
            val uris: Array<Uri> = when {
                // Several files picked from the gallery (EXTRA_ALLOW_MULTIPLE).
                data?.clipData != null -> {
                    val clip = data.clipData!!
                    Array(clip.itemCount) { i -> clip.getItemAt(i).uri }
                }
                // A single file picked from the gallery / file picker.
                data?.data != null -> arrayOf(data.data!!)
                // No picker result data at all: the photo must have come
                // from the camera, which we already pointed at cameraPhotoUri.
                cameraPhotoUri != null -> arrayOf(cameraPhotoUri!!)
                else -> emptyArray()
            }

            cameraPhotoUri = null
            cameraPhotoFile = null
            callback.onReceiveValue(if (uris.isEmpty()) null else uris)
        }
    }

    private fun createTempCameraFile(): File? {
        return try {
            val dir = File(cacheDir, "camera").apply { mkdirs() }
            val name = "PHOTO_" +
                SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".jpg"
            File(dir, name)
        } catch (e: Exception) {
            null
        }
    }

    /** Asks Android's own print dialog to print whatever the WebView is
     *  currently showing (this is called right after the web page builds
     *  its printable summary and swaps in the print-only view). */
    private fun triggerPrint() {
        val printManager = getSystemService(Activity.PRINT_SERVICE) as PrintManager
        val jobName = "Car maintenance report"
        val adapter = webView.createPrintDocumentAdapter(jobName)
        printManager.print(
            jobName,
            adapter,
            PrintAttributes.Builder().build()
        )
    }

    /** Saves the backup JSON text handed to us by the web page into the
     *  phone's normal Downloads folder, using whichever of the two Android
     *  storage APIs fits the phone's Android version. */
    private fun saveBackupFile(json: String, filename: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Android 10+ : the modern, permission-free way to add a
                // file to the shared Downloads folder.
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, filename)
                    put(MediaStore.Downloads.MIME_TYPE, "application/json")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    toast("Backup saved to Downloads: $filename")
                } else {
                    toast("Could not save the backup file.")
                }
            } else {
                // Android 7–9 : write straight into the public Downloads
                // folder (the WRITE_EXTERNAL_STORAGE permission for this
                // is declared in the manifest, capped to these versions).
                @Suppress("DEPRECATION")
                val downloads =
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                downloads.mkdirs()
                val outFile = File(downloads, filename)
                FileOutputStream(outFile).use { it.write(json.toByteArray()) }
                toast("Backup saved to Downloads: $filename")
            }
        } catch (e: Exception) {
            toast("Backup failed: ${e.message}")
        }
    }

    private fun toast(message: String) {
        Handler(Looper.getMainLooper()).post {
            android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
        }
    }

    /**
     * The "bridge" between the web page's JavaScript and this native
     * Android code. Every method here marked @JavascriptInterface can be
     * called directly from the web page as `AndroidBridge.methodName(...)`.
     * Nothing else about the web page changes — these are purely additions
     * the page uses only when it detects it is running inside this app.
     */
    private inner class AndroidBridge {

        @JavascriptInterface
        fun saveBackup(json: String, filename: String) {
            saveBackupFile(json, filename)
        }

        @JavascriptInterface
        fun requestPrint() {
            Handler(Looper.getMainLooper()).post { triggerPrint() }
        }
    }
}
