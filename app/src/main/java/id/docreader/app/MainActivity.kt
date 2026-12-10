
package id.docreader.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.print.PrintManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import android.util.Base64

class MainActivity : Activity() {

    private lateinit var webView: WebView

    private val filePicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->

            if (uri != null) {
                try {
                    contentResolver.openInputStream(uri)?.use { input ->
                        val bytes = input.readBytes()
                        val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)

                        val name = contentResolver.query(
                            uri, null, null, null, null
                        )?.use { cursor ->
                            val index = cursor.getColumnIndex(
                                android.provider.OpenableColumns.DISPLAY_NAME
                            )
                            if (cursor.moveToFirst() && index >= 0)
                                cursor.getString(index)
                            else "dokumen"
                        } ?: "dokumen"

                        val safeName = org.json.JSONObject.quote(name)

                        webView.evaluateJavascript(
                            "openPickedFile($safeName, '$base64')",
                            null
                        )
                    }
                } catch (e: Exception) {
                    Toast.makeText(
                        this,
                        "Gagal membuka dokumen",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this)

        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = true

        webView.webViewClient = WebViewClient()
        webView.webChromeClient = WebChromeClient()

        webView.addJavascriptInterface(
            ReaderBridge(), "AndroidBridge"
        )

        setContentView(webView)

        webView.loadUrl("file:///android_asset/index.html")
    }

    inner class ReaderBridge {

        @JavascriptInterface
        fun chooseDocument() {
            runOnUiThread {
                filePicker.launch(
                    arrayOf(
                        "application/pdf",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "application/vnd.ms-excel",
                        "text/csv"
                    )
                )
            }
        }

        @JavascriptInterface
        fun printDocument() {
            runOnUiThread {
                val manager =
                    getSystemService(PRINT_SERVICE) as PrintManager

                manager.print(
                    "DocReader",
                    webView.createPrintDocumentAdapter("DocReader"),
                    null
                )
            }
        }
    }

    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
