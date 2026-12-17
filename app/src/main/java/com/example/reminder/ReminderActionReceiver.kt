package com.example.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.WaterRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_DRANK_250) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        val amountMl = intent.getIntExtra(EXTRA_AMOUNT_ML, 250).coerceIn(50, 2000)

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                RingtonePlayer.stop()
                val repository = WaterRepository(appContext)
                repository.logWater(amountMl)
                NotificationHelper.cancelReminder(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_DRANK_250 = "com.example.hydrodrop.ACTION_DRANK_250"
        const val EXTRA_AMOUNT_ML = "extra_amount_ml"
    }
}
