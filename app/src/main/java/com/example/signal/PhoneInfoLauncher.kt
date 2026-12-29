package com.example.signal

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build

object PhoneInfoLauncher {
    const val RADIO_INFO_DIAL_CODE = "*#*#4636#*#*"

    /**
     * Attempts to open the hidden Android "Phone Information / RadioInfo" screen.
     * Does NOT modify network mode automatically — the user selects LTE only manually.
     *
     * @return true if an Intent launched successfully, false if blocked by OEM/OS.
     */
    fun openHiddenPhoneInfo(context: Context): Boolean {
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(ComponentName("com.android.phone", "com.android.phone.settings.RadioInfo"))
                add(ComponentName("com.android.settings", "com.android.settings.RadioInfo"))
            } else {
                add(ComponentName("com.android.settings", "com.android.settings.RadioInfo"))
                add(ComponentName("com.android.phone", "com.android.phone.settings.RadioInfo"))
            }
            add(ComponentName("com.android.settings", "com.android.settings.TestingSettings"))
        }

        for (component in candidates) {
            try {
                val intent = Intent(Intent.ACTION_MAIN).apply {
                    setComponent(component)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                return true
            } catch (_: ActivityNotFoundException) {
                // Try next OEM component
            } catch (_: SecurityException) {
                // Restricted by system on this ROM
            } catch (_: Exception) {
                // Try next fallback
            }
        }
        return false
    }

    /**
     * Copies *#*#4636#*#* and opens the system dialer (no CALL_PHONE permission required).
     */
    fun openDialerWithCode(context: Context): Boolean {
        copyDialCode(context)
        return try {
            val encoded = Uri.encode(RADIO_INFO_DIAL_CODE)
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$encoded")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            try {
                val plainDialer = Intent(Intent.ACTION_DIAL).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(plainDialer)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun copyDialCode(context: Context) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        val clip = ClipData.newPlainText("رمز معلومات الهاتف", RADIO_INFO_DIAL_CODE)
        clipboard?.setPrimaryClip(clip)
    }
}
