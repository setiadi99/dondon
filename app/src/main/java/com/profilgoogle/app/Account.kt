package com.profilgoogle.app

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject

data class Account(
    var id: String,
    var label: String,
    var email: String,
    var password: String,
    var url: String,
    var autofill: Boolean
) {
    fun effectiveUrl(): String {
        val u = url.trim()
        return if (u.isEmpty()) "https://accounts.google.com/" else u
    }

    fun hasPassword(): Boolean = password.isNotEmpty()
}

object UrlUtil {
    fun normalize(s: String): String {
        val t = s.trim()
        if (t.isEmpty()) return ""
        return if (t.startsWith("http://") || t.startsWith("https://")) t else "https://$t"
    }
}

class AccountStore(context: Context) {

    // Simpan di EncryptedSharedPreferences (terenkripsi di perangkat lewat Android Keystore).
    // Kalau Keystore bermasalah, jatuh ke SharedPreferences biasa agar aplikasi tetap jalan.
    private val prefs: SharedPreferences = try {
        val key = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "accounts_secure",
            key,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        context.getSharedPreferences("accounts_plain", Context.MODE_PRIVATE)
    }

    fun load(): MutableList<Account> {
        val raw = prefs.getString("data", "[]") ?: "[]"
        val list = mutableListOf<Account>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    Account(
                        id = o.optString("id"),
                        label = o.optString("label"),
                        email = o.optString("email"),
                        password = o.optString("password"),
                        url = o.optString("url"),
                        autofill = o.optBoolean("autofill", true)
                    )
                )
            }
        } catch (_: Exception) {
        }
        return list
    }

    fun save(list: List<Account>) {
        val arr = JSONArray()
        for (a in list) {
            val o = JSONObject()
            o.put("id", a.id)
            o.put("label", a.label)
            o.put("email", a.email)
            o.put("password", a.password)
            o.put("url", a.url)
            o.put("autofill", a.autofill)
            arr.put(o)
        }
        prefs.edit().putString("data", arr.toString()).apply()
    }

    fun newId(email: String, existing: List<Account>): String {
        val base = email.lowercase()
            .map { if (it in 'a'..'z' || it in '0'..'9') it else '_' }
            .joinToString("")
            .ifEmpty { "akun" }
        var id = base
        var n = 1
        while (existing.any { it.id == id }) {
            n++
            id = "${base}_$n"
        }
        return id
    }
}
