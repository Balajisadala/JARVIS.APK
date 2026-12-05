package com.example.device

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.provider.MediaStore
import android.provider.Settings
import com.example.model.DeviceTarget
import com.example.model.PendingDeviceAction
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

object DeviceActionHandler {

    /**
     * Parses explicit phone assistance commands in English, Telugu, or Hindi.
     * Returns a PendingDeviceAction that MUST be confirmed by the user before executing.
     */
    fun detectCommand(rawInput: String): PendingDeviceAction? {
        val text = rawInput.trim()
        val lower = text.lowercase()

        // 1. Reminder creation command detection
        val reminderPrefixes = listOf(
            "remind me to ",
            "set a reminder to ",
            "set reminder to ",
            "set reminder ",
            "create reminder ",
            "గుర్తు చేయి ",
            "రిమైండర్ ",
            "रिमाइंडर ",
            "याद दिलाना "
        )
        for (prefix in reminderPrefixes) {
            if (lower.startsWith(prefix)) {
                val remainder = text.substring(prefix.length).trim()
                if (remainder.isNotBlank()) {
                    val minutesMatch = Regex("\\bin\\s+(\\d+)\\s*(min|minute|minutes|hr|hour|hours)\\b", RegexOption.IGNORE_CASE)
                        .find(remainder)
                    val delayMinutes = if (minutesMatch != null) {
                        val value = minutesMatch.groupValues[1].toIntOrNull() ?: 15
                        val unit = minutesMatch.groupValues[2].lowercase()
                        if (unit.startsWith("h")) (value * 60).coerceIn(1, 1440) else value.coerceIn(1, 1440)
                    } else {
                        15
                    }
                    val cleanedTitle = remainder
                        .replace(Regex("\\bin\\s+\\d+\\s*(min|minute|minutes|hr|hour|hours)\\b", RegexOption.IGNORE_CASE), "")
                        .trim()
                        .ifBlank { remainder }
                        .take(120)
                    return PendingDeviceAction.CreateReminderAction(
                        label = "Create Reminder",
                        description = "Schedule \"$cleanedTitle\" in $delayMinutes minute(s)?",
                        reminderTitle = cleanedTitle,
                        delayMinutes = delayMinutes
                    )
                }
            }
        }

        // 2. App / Settings launch command detection
        val launchKeywords = listOf("open ", "launch ", "start ", "go to ", "show ", "తెరువు", "ఓపెన్", "खोलो", "खोलें")
        val hasLaunchVerb = launchKeywords.any { lower.contains(it) }
        if (!hasLaunchVerb) return null

        val target: DeviceTarget? = when {
            lower.contains("calculator") || lower.contains("కాలిక్యులేటర్") || lower.contains("कैलकुलेटर") ->
                DeviceTarget.CALCULATOR
            lower.contains("wi-fi") || lower.contains("wifi") || lower.contains("వైఫై") || lower.contains("वाईफाई") ->
                DeviceTarget.WIFI_SETTINGS
            lower.contains("bluetooth") || lower.contains("బ్లూటూత్") || lower.contains("ब्लूटूथ") ->
                DeviceTarget.BLUETOOTH_SETTINGS
            lower.contains("display settings") || lower.contains("brightness") ->
                DeviceTarget.DISPLAY_SETTINGS
            lower.contains("sound settings") || lower.contains("volume settings") ->
                DeviceTarget.SOUND_SETTINGS
            lower.contains("settings") || lower.contains("సెట్టింగ్స్") || lower.contains("सेटिंग्स") ->
                DeviceTarget.SETTINGS
            lower.contains("calendar") || lower.contains("క్యాలెండర్") || lower.contains("कैलेंडर") ->
                DeviceTarget.CALENDAR
            lower.contains("camera") || lower.contains("కెమెరా") || lower.contains("कैमरा") ->
                DeviceTarget.CAMERA
            lower.contains("browser") || lower.contains("chrome") ->
                DeviceTarget.BROWSER
            lower.contains("maps") || lower.contains("navigation") ->
                DeviceTarget.MAPS
            lower.contains("dialer") || lower.contains("phone app") ->
                DeviceTarget.DIALER
            lower.contains("messages") || lower.contains("sms") ->
                DeviceTarget.MESSAGES
            lower.contains("email") || lower.contains("mail") || lower.contains("gmail") ->
                DeviceTarget.EMAIL
            lower.contains("music") ->
                DeviceTarget.MUSIC
            else -> null
        }

        return target?.let {
            PendingDeviceAction.LaunchIntentAction(
                label = "Open ${it.displayName}",
                description = "JARVIS requests your permission to launch ${it.displayName} via standard Android Intent.",
                actionType = it
            )
        }
    }

    fun buildIntent(target: DeviceTarget): Intent = when (target) {
        DeviceTarget.CALCULATOR ->
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR)
        DeviceTarget.SETTINGS -> Intent(Settings.ACTION_SETTINGS)
        DeviceTarget.WIFI_SETTINGS -> Intent(Settings.ACTION_WIFI_SETTINGS)
        DeviceTarget.BLUETOOTH_SETTINGS -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
        DeviceTarget.DISPLAY_SETTINGS -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
        DeviceTarget.SOUND_SETTINGS -> Intent(Settings.ACTION_SOUND_SETTINGS)
        DeviceTarget.CALENDAR ->
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
        DeviceTarget.CAMERA -> Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        DeviceTarget.BROWSER ->
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER)
        DeviceTarget.MAPS ->
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MAPS)
        DeviceTarget.DIALER -> Intent(Intent.ACTION_DIAL)
        DeviceTarget.MESSAGES ->
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING)
        DeviceTarget.EMAIL ->
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_EMAIL)
        DeviceTarget.MUSIC ->
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)
    }.apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun executeTarget(context: Context, target: DeviceTarget): Result<String> {
        return try {
            val intent = buildIntent(target)
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                Result.success("Launched ${target.displayName}.")
            } else {
                Result.failure(IllegalStateException("No supported ${target.displayName} app is installed on this device."))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Could not open ${target.displayName}: ${e.localizedMessage ?: "Action unsupported"}"))
        }
    }

    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val activeNetwork = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun observeNetworkConnectivity(context: Context): Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            trySend(true)
            close()
            return@callbackFlow
        }
        trySend(isNetworkAvailable(context))
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(true)
            }

            override fun onLost(network: Network) {
                trySend(isNetworkAvailable(context))
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                trySend(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            }
        }
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            cm.registerNetworkCallback(request, callback)
        } catch (_: Exception) {
            trySend(true)
        }
        awaitClose {
            try {
                cm.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
            }
        }
    }
}
