package edu.iau.cshj.csc402.lab8

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

class AirplaneModeReceiver(
    private val onChange: (Boolean) -> Unit
) : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val isOn = intent.getBooleanExtra("state", false)
        onChange(isOn)
    }
}

fun isAirplaneModeOn(context: Context): Boolean =
    Settings.Global.getInt(
        context.contentResolver,
        Settings.Global.AIRPLANE_MODE_ON,
        0
    ) != 0

@Composable
fun rememberAirplaneModeOn(): Boolean {
    val context = LocalContext.current

    var isOn by remember {
        mutableStateOf(isAirplaneModeOn(context))
    }

    DisposableEffect(context) {
        val receiver = AirplaneModeReceiver { newValue ->
            isOn = newValue
        }

        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_AIRPLANE_MODE_CHANGED),
            ContextCompat.RECEIVER_EXPORTED
        )

        onDispose {
            context.unregisterReceiver(receiver)
        }
    }

    return isOn
}