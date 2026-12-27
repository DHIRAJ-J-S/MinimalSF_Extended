package io.github.dhiraj_j_s.minimalsf.extended

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import android.text.format.Formatter
import android.widget.Toast
import rikka.shizuku.Shizuku

/**
 * Invisible screen MinimalSF opens to run one action. Only apps signed with the same key as this
 * plugin can open it (the signature permission on it in the manifest), so only MinimalSF can.
 * It runs the action through Shizuku (asking for its permission first if needed) or root mode, shows a
 * short message and closes.
 */
class ActionActivity : Activity() {

    private var permissionListener: Shizuku.OnRequestPermissionResultListener? = null
    private var warning: WarningDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val action = intent.getStringExtra("action") ?: ""
        val pkg = intent.getStringExtra("package") ?: ""
        val component = intent.getStringExtra("component")
        val user = intent.getIntExtra("user", 0)
        val label = intent.getStringExtra("label")?.take(60) ?: pkg

        if (!Guard.intact(this)) return done("MinimalSF Extended is locked: its permission isn't set up as expected")
        if (intent.getStringExtra("action") == Actions.SETUP) return openSetup(null)
        if (!Actions.validPackage(pkg)) return done("invalid app")
        Actions.refusal(this, action, pkg)?.let { return done(it) }
        if (action == Actions.ACTIVITIES) {
            // Android only shows an app the activities of apps in its own profile
            if (user != Process.myUid() / 100_000) return done("only works for apps in the main profile")
            // In a task of its own: left in this one, the list would come back behind every later action
            startActivity(Intent(this, ActivitiesActivity::class.java).putExtra("package", pkg).putExtra("label", label)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            return done(null)
        }
        if (action != Actions.CLEAR_CACHE && Actions.argv(action, pkg, component, user) == null) return done("unknown action")

        if ((action == Actions.FREEZE || action == Actions.CLEAR_DATA) && Actions.isSystemApp(this, pkg))
            warnSystemApp(action, label) { start(action, pkg, component, user, label) }
        else start(action, pkg, component, user, label)
    }

    private fun warnSystemApp(action: String, label: String, onContinue: () -> Unit) {
        val freeze = action == Actions.FREEZE
        warning = WarningDialog(this, "system app",
            "$label is a system app. ${if (freeze) "freezing it" else "clearing its data"} can stop other apps " +
                "or parts of your phone from working properly. only continue if you know what you're doing.",
            if (freeze) "freeze anyway" else "clear anyway", onContinue).apply {
            setOnCancelListener { finish() }
            show()
        }
    }

    private fun start(action: String, pkg: String, component: String?, user: Int, label: String) {
        // Shizuku if it's running and allowed, otherwise root mode if it's turned on
        Shell.backend(this)?.let { return perform(it, action, pkg, component, user, label) }

        // Asking for Shizuku wouldn't help here, unless it was started with root
        if (action == Actions.OPEN_ACTIVITY && Shell.state() != Shell.State.NO_PERMISSION)
            return openSetup("$label is private - needs root mode")

        when (Shell.state()) {
            Shell.State.NOT_RUNNING -> openSetup("start Shizuku, or turn on root mode")
            Shell.State.OUTDATED -> openSetup("Shizuku is too old - update it")
            Shell.State.NO_PERMISSION -> {
                val listener = Shizuku.OnRequestPermissionResultListener { _, result ->
                    if (result == PackageManager.PERMISSION_GRANTED) perform(Shell, action, pkg, component, user, label)
                    else done("Shizuku permission denied")
                }
                permissionListener = listener
                Shizuku.addRequestPermissionResultListener(listener)
                Shizuku.requestPermission(REQUEST_CODE)
            }
            Shell.State.READY -> perform(Shell, action, pkg, component, user, label)
        }
    }

    override fun onDestroy() {
        warning?.dismiss()
        permissionListener?.let { Shizuku.removeRequestPermissionResultListener(it) }
        super.onDestroy()
    }

    private fun perform(backend: Backend, action: String, pkg: String, component: String?, user: Int, label: String) {
        if (action == Actions.CLEAR_CACHE) {
            backend.clearCache(pkg, user) { code, out ->
                done(when (code) {
                    0 -> "cleared ${Formatter.formatShortFileSize(this, out.toLongOrNull() ?: 0)} of cache from $label"
                    2 -> "clear cache needs root: start Shizuku with root, or use root mode"
                    else -> "couldn't clear cache: $out"
                })
            }
            return
        }
        val argv = Actions.argv(action, pkg, component, user) ?: return done("unknown action")
        backend.run(argv) { code, out ->
            val failed = Actions.failed(code, out)
            if (!failed && action == Actions.FREEZE) Frozen.add(this, pkg, user, label)
            done(when {
                failed && action == Actions.FREEFORM ->
                    "couldn't open in a window - turn on freeform windows in developer options"
                // Android opens the app full screen then, without an error
                action == Actions.FREEFORM && !freeformSupported() ->
                    "opened full screen? turn on freeform windows in developer options"
                failed && action == Actions.OPEN_ACTIVITY ->
                    if (Shell.canClearCache(this)) "couldn't open $label" else "$label is private - needs root"
                failed -> "failed: ${out.lineSequence().firstOrNull() ?: code}"
                action == Actions.FORCE_STOP -> "force stopped $label"
                action == Actions.CLEAR_DATA -> "cleared data of $label"
                action == Actions.FREEZE -> "froze $label - unfreeze it in MinimalSF Extended"
                action == Actions.UNFREEZE -> "unfroze $label"
                else -> null
            })
        }
    }

    /** The same check Android makes: the phone declares freeform windows, or the developer option is on. */
    private fun freeformSupported() = packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT) ||
        try { Settings.Global.getInt(contentResolver, "enable_freeform_support", 0) != 0 } catch (_: SecurityException) { true }

    private fun openSetup(message: String?) {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        done(message)
    }

    private fun done(message: String?) {
        if (message != null) Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
        finish()
    }

    private companion object { const val REQUEST_CODE = 1 }
}
