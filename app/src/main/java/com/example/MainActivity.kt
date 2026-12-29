package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.reminder.CallReminderReceiver
import com.example.reminder.CallReminderScheduler
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.ShabakatiApp
import com.example.ui.theme.ShabakatiTheme

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: MainViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        CallReminderScheduler.ensureChannel(this)

        viewModel = ViewModelProvider(
            this,
            MainViewModel.Factory(applicationContext),
        )[MainViewModel::class.java]

        handleOpenTabIntent(intent)

        setContent {
            ShabakatiTheme {
                ShabakatiApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleOpenTabIntent(intent)
    }

    private fun handleOpenTabIntent(intent: Intent?) {
        if (intent?.getStringExtra(CallReminderReceiver.EXTRA_OPEN_TAB) == CallReminderReceiver.TAB_GUIDE) {
            viewModel.selectTab(AppTab.GUIDE)
            intent.removeExtra(CallReminderReceiver.EXTRA_OPEN_TAB)
        }
    }
}
