package com.example.aod

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.IBinder

/**
 * Screen off ആകുമ്പോൾ AOD കാണിക്കുന്നു, unlock ചെയ്യുമ്പോൾ ഉടനെ അടയ്ക്കുന്നു.
 * എല്ലാ തീരുമാനവും ഈ ഒരു receiver-ൽ മാത്രം.
 */
class AodService : Service() {

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    // AOD ഇപ്പോൾ കാണിക്കുന്നുണ്ടെങ്കിൽ അടയ്ക്കുക (സ്ക്രീൻ ഉറങ്ങട്ടെ), ഇല്ലെങ്കിൽ കാണിക്കുക
                    if (AodActivity.visible) AodActivity.finishNow() else showAod()
                }
                Intent.ACTION_USER_PRESENT -> AodActivity.finishNow() // unlock ചെയ്താൽ ഒരിക്കലും കാണിക്കില്ല
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_SERVICE, "AOD service", NotificationManager.IMPORTANCE_MIN)
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_AOD, "AOD display", NotificationManager.IMPORTANCE_HIGH)
        )
        val n = Notification.Builder(this, CH_SERVICE)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("AOD Clock running")
            .build()
        startForeground(1, n)

        val filter = IntentFilter()
        filter.addAction(Intent.ACTION_SCREEN_OFF)
        filter.addAction(Intent.ACTION_USER_PRESENT)
        registerReceiver(receiver, filter)
    }

    private fun showAod() {
        val intent = Intent(this, AodActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)

        // വഴി 1: full-screen notification (background-ൽ നിന്ന് തുറക്കാൻ ഏറ്റവും വിശ്വസനീയം)
        val pi = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = Notification.Builder(this, CH_AOD)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("AOD")
            .setCategory(Notification.CATEGORY_ALARM)
            .setFullScreenIntent(pi, true)
            .setTimeoutAfter(5000)
            .build()
        getSystemService(NotificationManager::class.java).notify(2, n)

        // വഴി 2: നേരിട്ട് (overlay permission ഉണ്ടെങ്കിൽ ഇത് തന്നെ മതി)
        try {
            startActivity(intent)
        } catch (_: Exception) {
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY

    override fun onDestroy() {
        try {
            unregisterReceiver(receiver)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CH_SERVICE = "aod_service"
        const val CH_AOD = "aod_display"
    }
}
