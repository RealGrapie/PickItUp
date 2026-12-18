package com.grapie.pickitup

import android.content.Context
import android.content.SharedPreferences
import android.webkit.CookieManager
import org.json.JSONArray
import org.json.JSONObject

/**
 * Settings -> "Move to another phone": settings and accounts as one JSON file. Sign-in (each
 * account's cookies, WB token and last codes) goes along only when asked: such a file is as good
 * as being logged in, and anyone with it can pick up the orders. Moving a login keeps it on both
 * phones only until one of them renews its tokens: then the other one is logged out.
 * Every sign-in step touches CookieManager (loads Chromium): only on the user's tap.
 */
object Backup {
    private const val FORMAT = "pickitup-settings"

    /** The app-wide settings that move ("settings", "barcode", "update" preferences); the rest is per device. */
    private val SETTINGS = mapOf(
        "settings" to listOf("language", "theme", "amoled", "seed", "customColor"),
        "barcode" to listOf(
            "refreshMode", "refreshHours", "dailyMinutes", "backgroundRefresh",
            "openWatchappAfterRefresh", "watchEnabled", "exitTimeout",
        ),
        "update" to listOf("autoCheck", "beta"),
    )
    /** Per-account values that belong to this phone, not the login. */
    private val LOCAL_ACCOUNT_KEYS = setOf("onWatchAt", "lastError")

    /** An account in a file: [signedIn] = its sign-in is in the file. */
    class FileAccount(val provider: Provider, val name: String, val signedIn: Boolean) {
        fun label() = if (name.isBlank()) provider.title else "${provider.title} · $name"
    }

    class Parsed(val root: JSONObject, val accounts: List<FileAccount>) {
        val hasSignIn get() = accounts.any { it.signedIn }
    }

    fun export(context: Context, withSignIn: Boolean): String {
        val settings = JSONObject()
        SETTINGS.forEach { (file, keys) ->
            settings.put(file, dump(context.getSharedPreferences(file, Context.MODE_PRIVATE), keys))
        }
        val accounts = JSONArray()
        if (withSignIn) Accounts.flushCookies()
        for (a in Accounts.list.value) {
            val o = JSONObject().put("provider", a.provider.id).put("name", a.name.value)
            if (withSignIn) {
                val prefs = a.clientPrefs()
                o.put("values", dump(prefs, prefs.all.keys.filter { it !in LOCAL_ACCOUNT_KEYS }))
                val jar = WebProfiles.cookies(a.profile)
                o.put("cookies", JSONObject().apply {
                    sites(a).forEach { url -> jar.getCookie(url)?.takeIf { it.isNotBlank() }?.let { put(url, it) } }
                })
            }
            accounts.put(o)
        }
        return JSONObject()
            .put("format", FORMAT)
            .put("version", 1)
            .put("settings", settings)
            .put("accounts", accounts)
            .toString(2)
    }

    /** Throws IllegalArgumentException when [text] is not one of our files. */
    fun parse(text: String): Parsed {
        val root = runCatching { JSONObject(text) }.getOrNull()
        require(root != null && root.optString("format") == FORMAT) { "not a settings file" }
        val list = root.optJSONArray("accounts") ?: JSONArray()
        val accounts = (0 until list.length()).mapNotNull { i ->
            val o = list.optJSONObject(i) ?: return@mapNotNull null
            val provider = Provider.byId(o.optString("provider")) ?: return@mapNotNull null
            FileAccount(provider, o.optString("name"), o.has("values") || o.has("cookies"))
        }
        return Parsed(root, accounts)
    }

    class Result(val accounts: Int, val skipped: Int)

    /**
     * [replace]: the file's settings and accounts instead of this phone's (its accounts are logged
     * out and forgotten); else its accounts are added after the ones here and the settings stay.
     */
    fun import(context: Context, parsed: Parsed, replace: Boolean, withSignIn: Boolean): Result {
        if (replace) applySettings(context, parsed.root.optJSONObject("settings") ?: JSONObject())
        val old = Accounts.list.value
        val list = parsed.root.optJSONArray("accounts") ?: JSONArray()
        var added = 0
        var skipped = 0
        for (i in 0 until list.length()) {
            val o = list.optJSONObject(i) ?: continue
            val provider = Provider.byId(o.optString("provider")) ?: continue
            // Without the WebView's profiles only one account fits (the default profile).
            if (!Accounts.canAdd()) { skipped++; continue }
            val values = if (withSignIn) o.optJSONObject("values") else null
            val cookies = if (withSignIn) o.optJSONObject("cookies")?.let { c ->
                c.keys().asSequence().filter { allowed(provider, it) }.associateWith { c.getString(it) }
            }.orEmpty() else emptyMap()
            Accounts.restore(provider, o.optString("name"), values, cookies)
            added++
        }
        // Only once the new ones are in: the list never gets empty.
        if (replace && added > 0) old.forEach(Accounts::remove)
        Accounts.flushCookies()
        DebugLog.d("backup", "imported ${if (replace) "instead of" else "after"} ${old.size} account(s): $added added, $skipped skipped, sign-in $withSignIn")
        return Result(added, skipped)
    }

    private fun applySettings(context: Context, settings: JSONObject) {
        SETTINGS.forEach { (file, keys) ->
            val values = settings.optJSONObject(file) ?: JSONObject()
            val prefs = context.getSharedPreferences(file, Context.MODE_PRIVATE)
            // A setting the file doesn't have was the default there: back to the default here too.
            prefs.edit().apply { keys.filter { !values.has(it) }.forEach(::remove) }.commit()
            // Only the keys that move: a planted file can't switch on the demo mode or the like.
            val only = JSONObject().apply { keys.forEach { k -> values.optJSONObject(k)?.let { put(k, it) } } }
            writePrefs(prefs, only)
        }
        // The objects read their preferences at start: read again (and re-plan the background refresh).
        AppSettings.init(context)
        BarcodeStore.init(context)
        Updater.init(context)
        RefreshJobService.schedule(context)
    }

    /** Where an account's login lives: Ozon's shop (it may have moved to another country's site), WB's site. */
    private fun sites(a: Account): List<String> = when (a.provider) {
        Provider.OZON -> listOf(OzonClient.siteUrl(a), Provider.OZON.homeUrl).map { it.trimEnd('/') }.distinct()
        Provider.WB -> listOf(Provider.WB.homeUrl.trimEnd('/'))
    }

    /** A file may only set cookies for its marketplace's own sites, over https. */
    private fun allowed(provider: Provider, url: String): Boolean {
        val uri = runCatching { android.net.Uri.parse(url) }.getOrNull() ?: return false
        if (uri.scheme != "https") return false
        return when (provider) {
            Provider.OZON -> OzonClient.isOzonHost(uri.host)
            Provider.WB -> uri.host == "www.wildberries.ru" || uri.host == "wildberries.ru"
        }
    }

    /**
     * "a=1; b=2" from getCookie() back into the jar. The attributes don't come with it: a year,
     * site-wide (www.ozon.ru -> .ozon.ru), https only; "__Host-" ones without a domain, as they must be.
     */
    fun setCookies(jar: CookieManager, url: String, header: String) {
        val domain = android.net.Uri.parse(url).host?.removePrefix("www.") ?: return
        header.split(";").map { it.trim() }.filter { "=" in it }.forEach { pair ->
            val name = pair.substringBefore('=')
            val attrs = if (name.startsWith("__Host-")) "; Path=/; Secure" else "; Domain=.$domain; Path=/; Secure"
            jar.setCookie(url, "$pair$attrs; Max-Age=31536000")
        }
    }

    /** Typed, so they come back as what they were: {"key": {"t": "s|b|i|l|f", "v": ...}}. */
    private fun dump(prefs: SharedPreferences, keys: Collection<String>): JSONObject {
        val all = prefs.all
        val out = JSONObject()
        for (k in keys) {
            val v = all[k] ?: continue
            val t = when (v) {
                is String -> "s"
                is Boolean -> "b"
                is Int -> "i"
                is Long -> "l"
                is Float -> "f"
                else -> continue
            }
            out.put(k, JSONObject().put("t", t).put("v", v))
        }
        return out
    }

    fun writePrefs(prefs: SharedPreferences, values: JSONObject) {
        val e = prefs.edit()
        for (k in values.keys()) {
            val o = values.optJSONObject(k) ?: continue
            when (o.optString("t")) {
                "s" -> e.putString(k, o.optString("v"))
                "b" -> e.putBoolean(k, o.optBoolean("v"))
                "i" -> e.putInt(k, o.optInt("v"))
                "l" -> e.putLong(k, o.optLong("v"))
                "f" -> e.putFloat(k, o.optDouble("v").toFloat())
            }
        }
        e.commit()
    }
}
