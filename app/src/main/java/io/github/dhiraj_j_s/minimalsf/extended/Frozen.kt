package io.github.dhiraj_j_s.minimalsf.extended

import android.content.Context
import android.content.pm.PackageManager
import android.os.Process

/**
 * Frozen apps, so they can be unfrozen again: a frozen app disappears from the launcher. In this profile
 * they're read from Android itself, so the list survives clearing or reinstalling the plugin, and also has
 * apps disabled elsewhere (like Android's settings).
 * shortcut: Android doesn't show the plugin other profiles' apps (work, dual apps), so those are only
 * remembered here, as "user|package|label" lines; reading them too would need a new privileged command.
 */
object Frozen {
    data class Entry(val user: Int, val pkg: String, val label: String)

    private fun prefs(c: Context) = c.getSharedPreferences("frozen", Context.MODE_PRIVATE)

    private val ownUser = Process.myUid() / 100_000

    fun list(c: Context): List<Entry> = disabledHere(c) + saved(c).filter { it.user != ownUser }

    private fun disabledHere(c: Context): List<Entry> {
        val pm = c.packageManager
        // DISABLED_USER is what freezing sets; apps the phone maker ships turned off have another state
        return pm.getInstalledApplications(PackageManager.MATCH_DISABLED_COMPONENTS)
            .filter { !it.enabled && pm.getApplicationEnabledSetting(it.packageName) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER }
            .map { Entry(ownUser, it.packageName, it.loadLabel(pm).toString()) }
            .sortedBy { it.label.lowercase() }
    }

    private fun saved(c: Context): List<Entry> = (prefs(c).getString("apps", "") ?: "").lines().mapNotNull { line ->
        val p = line.split('|', limit = 3)
        val user = p.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
        val pkg = p.getOrNull(1)?.takeIf { Actions.validPackage(it) } ?: return@mapNotNull null
        Entry(user, pkg, p.getOrNull(2) ?: pkg)
    }

    private fun save(c: Context, entries: List<Entry>) = prefs(c).edit()
        .putString("apps", entries.joinToString("\n") { "${it.user}|${it.pkg}|${it.label}" }).apply()

    fun add(c: Context, pkg: String, user: Int, label: String) {
        if (user == ownUser) return // read from Android instead
        // Labels come from MinimalSF; keep them to one line so they can't add entries
        val clean = label.replace(Regex("[\\r\\n|]"), " ").take(60)
        save(c, saved(c).filterNot { it.pkg == pkg && it.user == user } + Entry(user, pkg, clean))
    }

    fun remove(c: Context, pkg: String, user: Int) = save(c, saved(c).filterNot { it.pkg == pkg && it.user == user })
}
