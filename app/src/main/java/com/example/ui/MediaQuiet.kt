package com.example.ui

import android.app.NotificationManager
import android.app.NotificationManager.Policy
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

/**
 * Turns on Do Not Disturb while media mode is used, so pop-ups do not get into a screen recording.
 * Media sound stays on. The earlier setting is saved so it can be restored even after a crash.
 */
object MediaQuiet {
  private const val PREFS = "media_quiet"

  private fun manager(context: Context) =
    context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

  fun hasAccess(context: Context): Boolean = manager(context).isNotificationPolicyAccessGranted

  fun openAccessSettings(context: Context) {
    runCatching {
      context.startActivity(
        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      )
    }
  }

  fun start(context: Context) {
    runCatching {
      val manager = manager(context)
      val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
      if (!manager.isNotificationPolicyAccessGranted || prefs.getBoolean("active", false)) return
      // Leave the user's own Do Not Disturb alone if it is already on.
      if (manager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL) return
      val old = manager.notificationPolicy
      prefs.edit()
        .putBoolean("active", true)
        .putInt("categories", old.priorityCategories)
        .putInt("callers", old.priorityCallSenders)
        .putInt("senders", old.priorityMessageSenders)
        .putInt("effects", old.suppressedVisualEffects)
        .commit()
      val modern = Build.VERSION.SDK_INT >= 28
      val categories =
        if (modern) Policy.PRIORITY_CATEGORY_MEDIA or Policy.PRIORITY_CATEGORY_ALARMS else 0
      val effects =
        if (modern) {
          Policy.SUPPRESSED_EFFECT_PEEK or
            Policy.SUPPRESSED_EFFECT_STATUS_BAR or
            Policy.SUPPRESSED_EFFECT_FULL_SCREEN_INTENT or
            Policy.SUPPRESSED_EFFECT_LIGHTS
        } else {
          Policy.SUPPRESSED_EFFECT_SCREEN_ON or Policy.SUPPRESSED_EFFECT_SCREEN_OFF
        }
      manager.notificationPolicy =
        Policy(categories, old.priorityCallSenders, old.priorityMessageSenders, effects)
      manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
    }
  }

  fun stop(context: Context) {
    runCatching {
      val manager = manager(context)
      val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
      if (!prefs.getBoolean("active", false) || !manager.isNotificationPolicyAccessGranted) return
      manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
      // Android 15+ gives the app its own rule, so the user's policy was never changed there.
      if (Build.VERSION.SDK_INT < 35) {
        manager.notificationPolicy =
          Policy(
            prefs.getInt("categories", 0),
            prefs.getInt("callers", 0),
            prefs.getInt("senders", 0),
            prefs.getInt("effects", 0),
          )
      }
      prefs.edit().putBoolean("active", false).apply()
    }
  }
}
