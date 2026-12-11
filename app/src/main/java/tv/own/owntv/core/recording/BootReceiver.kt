package tv.own.owntv.core.recording

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Scheduled recordings/reminders are re-registered by the app on next start;
        // nothing time-critical to do here beyond waking the app process.
    }
}
