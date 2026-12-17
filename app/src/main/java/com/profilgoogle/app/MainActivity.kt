package com.profilgoogle.app

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

class MainActivity : AppCompatActivity() {

    private lateinit var store: AccountStore
    private lateinit var accounts: MutableList<Account>

    private lateinit var drawer: DrawerLayout
    private lateinit var webContainer: FrameLayout
    private lateinit var accountList: LinearLayout
    private lateinit var emptyHint: TextView
    private lateinit var toolbar: Toolbar

    private val views = HashMap<String, WebView>()
    private var active: String? = null

    private val ua =
        "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private val palette = intArrayOf(
        Color.rgb(66, 133, 244), Color.rgb(219, 68, 55), Color.rgb(15, 157, 88),
        Color.rgb(244, 180, 0), Color.rgb(171, 71, 188), Color.rgb(0, 172, 193),
        Color.rgb(255, 112, 67), Color.rgb(158, 158, 158)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        store = AccountStore(this)
        accounts = store.load()

        drawer = findViewById(R.id.drawer)
        webContainer = findViewById(R.id.webContainer)
        accountList = findViewById(R.id.accountList)
        emptyHint = findViewById(R.id.emptyHint)
        toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)

        val toggle = ActionBarDrawerToggle(this, drawer, toolbar, 0, 0)
        drawer.addDrawerListener(toggle)
        toggle.syncState()

        findViewById<View>(R.id.addBtn).setOnClickListener { showEditDialog(null) }

        renderList()
        // Buka laci di awal supaya pengguna langsung lihat daftar akun / tombol tambah.
        drawer.openDrawer(GravityCompat.START)
    }

    private fun renderList() {
        accountList.removeAllViews()
        val inflater = LayoutInflater.from(this)
        accounts.forEachIndexed { i, a ->
            val row = inflater.inflate(R.layout.row_account, accountList, false)
            row.findViewById<View>(R.id.dot).setBackgroundColor(palette[i % palette.size])
            row.findViewById<TextView>(R.id.rowLabel).text =
                if (a.label.isNotEmpty()) a.label else a.email
            row.findViewById<TextView>(R.id.rowEmail).text = a.email
            row.findViewById<View>(R.id.who).setOnClickListener { openAccount(a) }
            row.findViewById<View>(R.id.editBtn).setOnClickListener { showEditDialog(a) }
            row.findViewById<View>(R.id.delBtn).setOnClickListener { confirmDelete(a) }
            accountList.addView(row)
        }
    }

    private fun openAccount(a: Account) {
        drawer.closeDrawers()
        emptyHint.visibility = View.GONE

        if (views.containsKey(a.id)) {
            showOnly(a.id)
            return
        }

        val web = WebView(this)
        web.layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )

        // Isolasi sesi per akun bila WebView perangkat mendukung multi-profil.
        if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
            try {
                ProfileStore.getInstance().getOrCreateProfile(a.id)
                WebViewCompat.setProfile(web, a.id)
            } catch (_: Exception) {
            }
        }

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            userAgentString = ua
            cacheMode = WebSettings.LOAD_DEFAULT
            setSupportMultipleWindows(false)
        }

        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean = false

            override fun onPageFinished(view: WebView, url: String?) {
                if (a.autofill && a.hasPassword() && url != null &&
                    url.contains("accounts.google.com")
                ) {
                    view.evaluateJavascript(Fill.script(a.email, a.password), null)
                }
            }
        }

        webContainer.addView(web)
        views[a.id] = web
        web.loadUrl(a.effectiveUrl())
        showOnly(a.id)
    }

    private fun showOnly(id: String) {
        active = id
        for ((k, v) in views) {
            v.visibility = if (k == id) View.VISIBLE else View.GONE
        }
        val a = accounts.find { it.id == id }
        supportActionBar?.title = when {
            a == null -> "ProfilGoogle"
            a.label.isNotEmpty() -> a.label
            else -> a.email
        }
    }

    private fun showEditDialog(a: Account?) {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_account, null)
        val fLabel = view.findViewById<EditText>(R.id.fLabel)
        val fEmail = view.findViewById<EditText>(R.id.fEmail)
        val fPassword = view.findViewById<EditText>(R.id.fPassword)
        val fUrl = view.findViewById<EditText>(R.id.fUrl)
        val fFill = view.findViewById<CheckBox>(R.id.fFill)

        if (a != null) {
            fLabel.setText(a.label)
            fEmail.setText(a.email)
            fUrl.setText(a.url)
            fFill.isChecked = a.autofill
            fPassword.hint =
                if (a.hasPassword()) "biarkan kosong = password tak diubah"
                else "disimpan terenkripsi di perangkat"
        }

        AlertDialog.Builder(this)
            .setTitle(if (a == null) "Tambah akun" else "Edit akun")
            .setView(view)
            .setPositiveButton("Simpan") { _, _ ->
                val email = fEmail.text.toString().trim()
                if (!email.contains("@")) {
                    toast("Email harus berisi @")
                    return@setPositiveButton
                }
                val label = fLabel.text.toString().trim()
                val pw = fPassword.text.toString()
                val url = UrlUtil.normalize(fUrl.text.toString())
                val fill = fFill.isChecked

                if (a == null) {
                    val id = store.newId(email, accounts)
                    val lbl = if (label.isNotEmpty()) label else email.substringBefore("@")
                    accounts.add(Account(id, lbl, email, pw, url, fill))
                } else {
                    a.email = email
                    if (label.isNotEmpty()) a.label = label
                    a.url = url
                    a.autofill = fill
                    if (pw.isNotEmpty()) a.password = pw
                    // Kalau jendela akun ini sedang terbuka, arahkan ke URL barunya.
                    views[a.id]?.loadUrl(a.effectiveUrl())
                }
                store.save(accounts)
                renderList()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun confirmDelete(a: Account) {
        val name = if (a.label.isNotEmpty()) a.label else a.email
        AlertDialog.Builder(this)
            .setTitle("Hapus akun")
            .setMessage("Hapus \"$name\" dari daftar? Sesi login tersimpan akun ini juga dihapus dari aplikasi.")
            .setPositiveButton("Hapus") { _, _ ->
                views[a.id]?.let {
                    webContainer.removeView(it)
                    it.destroy()
                }
                views.remove(a.id)
                accounts.removeAll { it.id == a.id }
                if (active == a.id) active = null
                store.save(accounts)
                renderList()
                if (views.isEmpty()) emptyHint.visibility = View.VISIBLE
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (drawer.isDrawerOpen(GravityCompat.START)) {
            drawer.closeDrawers()
            return
        }
        val w = active?.let { views[it] }
        if (w != null && w.canGoBack()) {
            w.goBack()
            return
        }
        super.onBackPressed()
    }
}
