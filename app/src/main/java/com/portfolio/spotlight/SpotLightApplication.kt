package com.portfolio.spotlight

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.portfolio.spotlight.data.AppRepository
import com.portfolio.spotlight.data.ContactRepository
import com.portfolio.spotlight.data.FileMediaRepository
import com.portfolio.spotlight.data.LaunchHistoryRepository
import com.portfolio.spotlight.data.QuickNoteRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SpotLightApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            val changedPackage = intent?.data?.schemeSpecificPart
            val repo = AppRepository.getInstance(context)
            repo.invalidatePackage(changedPackage)
            repo.warmUp(appScope)
        }
    }

    override fun onCreate() {
        super.onCreate()

        LaunchHistoryRepository.getInstance(this).warmUp()
        QuickNoteRepository.getInstance(this).warmUp()
        AppRepository.getInstance(this).warmUp(appScope)

        val contactRepo = ContactRepository.getInstance(this)
        if (contactRepo.hasContactsPermission()) {
            appScope.launch(Dispatchers.IO) {
                contactRepo.warmUp()
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            this,
            packageReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED,
        )
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_RUNNING_LOW) {
            FileMediaRepository.getInstance(this).trimMemory(
                aggressive = level >= TRIM_MEMORY_RUNNING_CRITICAL,
            )
        }
    }
}
