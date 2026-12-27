package io.github.dhiraj_j_s.minimalsf.extended

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

/**
 * What MinimalSF can ask for, and the exact `am` / `pm` command for each.
 *
 * The request (an Intent to [ActionActivity]) carries:
 *   action     one of the constants below
 *   package    the app's package name
 *   component  "package/Class" of the activity to open (freeform and [OPEN_ACTIVITY] only)
 *   user       Android user id (0 = main, others = work profile, dual apps...)
 *   label      the app's name, for messages
 */
object Actions {
    const val INTENT_ACTION = "io.github.dhiraj_j_s.minimalsf.extended.ACTION"

    const val FORCE_STOP = "force_stop"
    const val CLEAR_DATA = "clear_data"
    const val CLEAR_CACHE = "clear_cache"
    const val FREEZE = "freeze"
    const val UNFREEZE = "unfreeze"
    const val FREEFORM = "freeform"
    /** Lists the app's activities ([ActivitiesActivity]). Needs no Shizuku or root. */
    const val ACTIVITIES = "activities"
    /** Opens one activity, from that list or saved in MinimalSF, when Android won't let the app open it itself. */
    const val OPEN_ACTIVITY = "open_activity"
    /** Shown when neither Shizuku nor root mode is available: opens the plugin's setup screen. */
    const val SETUP = "setup"

    /**
     * One entry in MinimalSF's "extended…" menu. MinimalSF reads these from [ActionsProvider] each time
     * it opens the menu, so a new action only needs a plugin update. [icon] is a drawable name in this
     * app; [confirm] (title, message, button) asks before running, with {app} replaced by the app's name.
     */
    class Def(val id: String, val label: String, val icon: String, val confirm: Triple<String, String, String>? = null,
              val rootOnly: Boolean = false, val needsShizuku: Boolean = true)

    /** The menu, in order. Add new actions here (and their command in [argv]). */
    val MENU = listOf(
        Def(FREEFORM, "open in freeform", "ic_window"),
        Def(ACTIVITIES, "show activities", "ic_activities", needsShizuku = false),
        Def(FORCE_STOP, "force stop", "ic_stop"),
        Def(CLEAR_CACHE, "clear cache", "ic_sweep", rootOnly = true),
        Def(CLEAR_DATA, "clear data", "ic_clear_data", Triple("clear data?",
            "{app} will be reset like a fresh install: its settings, accounts and files are deleted. this can't be undone.",
            "clear data")),
        Def(FREEZE, "freeze", "ic_freeze", Triple("freeze {app}?",
            "it stops running and disappears from the launcher until you unfreeze it in the MinimalSF Extended app. its files and data are kept.",
            "freeze"))
    )

    /**
     * Clears every app's cache at once, from the plugin's own screen. Android itself does it when asked
     * to free more space than the phone has, so unlike a single app's cache it doesn't need root.
     */
    val TRIM_CACHES = arrayOf("pm", "trim-caches", "999999999999999")

    private val PACKAGE = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+$")
    private val CLASS = Regex("^[A-Za-z0-9_.$]+$")

    fun validPackage(pkg: String?) = pkg != null && pkg.length <= 255 && PACKAGE.matches(pkg)

    /** Core parts of Android, Shizuku and MinimalSF: never stopped, cleared or frozen from here. */
    private fun isProtected(c: Context, pkg: String) = pkg == shizukuPackage(c) || pkg == "android" || pkg == "com.android.systemui" ||
        pkg == "com.android.settings" || pkg == "com.android.phone" ||
        pkg == "moe.shizuku.privileged.api" || pkg.startsWith("io.github.dhiraj_j_s.minimalsf")

    /** The installed Shizuku or fork of it, whatever its package name: the app that defines Shizuku's permission. */
    private fun shizukuPackage(c: Context) = try {
        c.packageManager.getPermissionInfo("moe.shizuku.manager.permission.API_V23", 0).packageName
    } catch (_: PackageManager.NameNotFoundException) { null }

    /** Whether [pkg] came with the phone (also when updated since). */
    fun isSystemApp(c: Context, pkg: String) = try {
        // MATCH_UNINSTALLED_PACKAGES: also finds it when it's only installed in another profile
        c.packageManager.getApplicationInfo(pkg, PackageManager.MATCH_UNINSTALLED_PACKAGES).flags and ApplicationInfo.FLAG_SYSTEM != 0
    } catch (_: PackageManager.NameNotFoundException) { false }

    /**
     * Whether a command failed. `am start` exits with 0 even then and only says so in its output. Only the
     * start of a line counts: an app or activity can have "Error" in its own name.
     */
    fun failed(code: Int, out: String) = code != 0 ||
        out.lines().any { l -> listOf("Error", "Exception", "Security exception", "java.").any { l.trimStart().startsWith(it) } }

    /** Why [action] can't run on [pkg], or null if it can. */
    fun refusal(c: Context, action: String, pkg: String): String? = when {
        action != FREEFORM && action != ACTIVITIES && action != OPEN_ACTIVITY && action != UNFREEZE && isProtected(c, pkg) -> "not allowed for this app"
        else -> null
    }

    /**
     * True only for the exact command shapes [argv] builds, with checked values. The privileged side
     * (ShellService in Shizuku's process, and Root) checks every command against this, so even code
     * that somehow reached it could only force stop, clear, freeze / unfreeze or open an app, or clear all caches.
     */
    fun isAllowedCommand(argv: Array<String>): Boolean {
        val a = argv.toList()
        fun user(i: Int) = a.getOrNull(i)?.toIntOrNull()?.let { it >= 0 && it.toString() == a[i] } == true
        fun pkg(i: Int) = validPackage(a.getOrNull(i))
        return when {
            argv.contentEquals(TRIM_CACHES) -> true
            a.size == 5 && a[0] == "am" && a[1] == "force-stop" && a[2] == "--user" && user(3) && pkg(4) -> true
            a.size == 5 && a[0] == "pm" && a[1] in setOf("clear", "disable-user", "enable") && a[2] == "--user" && user(3) && pkg(4) -> true
            a.size == 6 && a[0] == "am" && a[1] == "start" && a[2] == "--user" && user(3) && a[4] == "-n" ->
                validComponent(a[5], a[5].substringBefore('/'))
            a.size == 8 && a[0] == "am" && a[1] == "start" && a[2] == "--user" && user(3) && a[4] == "--windowingMode" &&
                a[5] == "5" && a[6] == "-n" ->
                validComponent(a[7], a[7].substringBefore('/'))
            else -> false
        }
    }

    /** Whether [component] is a well-formed "package/Class" inside [pkg]. */
    fun validComponent(component: String?, pkg: String) = component != null && validPackage(pkg) &&
        component.substringBefore('/') == pkg && CLASS.matches(component.substringAfter('/', ""))

    /** The command for [action], or null if the request is invalid. Clear cache has no command (see ShellService). */
    fun argv(action: String, pkg: String, component: String?, user: Int): Array<String>? {
        if (!validPackage(pkg) || user < 0) return null
        val u = user.toString()
        return when (action) {
            FORCE_STOP -> arrayOf("am", "force-stop", "--user", u, pkg)
            CLEAR_DATA -> arrayOf("pm", "clear", "--user", u, pkg)
            FREEZE -> arrayOf("pm", "disable-user", "--user", u, pkg)
            UNFREEZE -> arrayOf("pm", "enable", "--user", u, pkg)
            FREEFORM -> {
                if (!validComponent(component, pkg)) return null
                // Windowing mode 5 = freeform
                arrayOf("am", "start", "--user", u, "--windowingMode", "5", "-n", component!!)
            }
            OPEN_ACTIVITY -> if (validComponent(component, pkg)) arrayOf("am", "start", "--user", u, "-n", component!!) else null
            else -> null
        }
    }
}
