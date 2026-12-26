package uz.codemotion

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.webkit.*
import android.widget.Toast
import java.io.ByteArrayInputStream

class MainActivity : Activity() {
    private lateinit var web: WebView
    private var picker: ValueCallback<Array<Uri>>? = null

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        web = WebView(this)
        setContentView(web)
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
        }
        // addJavascriptInterface ishlatilmaydi
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest) = true

            override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest): WebResourceResponse? {
                val u = r.url
                if (u.scheme != "https" && u.scheme != "http") return null
                if (u.host == "app.local") try {
                    val path = u.path!!.removePrefix("/")
                    val mime = if (path.endsWith(".js")) "text/javascript" else "text/html"
                    return WebResourceResponse(mime, "utf-8", assets.open(path))
                } catch (_: Exception) { }
                return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
            }

            override fun onRenderProcessGone(v: WebView, d: RenderProcessGoneDetail): Boolean {
                Toast.makeText(this@MainActivity, "Animatsiya to'xtatildi. Kod saqlangan.", Toast.LENGTH_LONG).show()
                (v.parent as? android.view.ViewGroup)?.removeView(v)
                recreate()
                return true
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(v: WebView, cb: ValueCallback<Array<Uri>>, p: FileChooserParams): Boolean {
                picker?.onReceiveValue(null)
                picker = cb
                val i = Intent(Intent.ACTION_GET_CONTENT).setType("*/*")
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                startActivityForResult(i, 1)
                return true
            }
        }
        // Cheksiz sikl ilovani qotirsa, renderer to'xtatiladi (Android 10+)
        if (Build.VERSION.SDK_INT >= 29) web.webViewRenderProcessClient = object : WebViewRenderProcessClient() {
            override fun onRenderProcessUnresponsive(v: WebView, r: WebViewRenderProcess?) { r?.terminate() }
            override fun onRenderProcessResponsive(v: WebView, r: WebViewRenderProcess?) {}
        }
        web.loadUrl("https://app.local/index.html")
    }

    override fun onActivityResult(code: Int, result: Int, data: Intent?) {
        super.onActivityResult(code, result, data)
        if (code != 1) return
        val clip = data?.clipData
        val uris = when {
            result != RESULT_OK -> null
            clip != null -> Array(clip.itemCount) { clip.getItemAt(it).uri }
            else -> data?.data?.let { arrayOf(it) }
        }
        picker?.onReceiveValue(uris)
        picker = null
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        web.evaluateJavascript("(()=>{const s=document.getElementById('stage');if(!s.classList.contains('full'))return false;s.classList.remove('full');return true})()") {
            if (it != "true") finish()
        }
    }

    override fun onDestroy() { web.destroy(); super.onDestroy() }
}
