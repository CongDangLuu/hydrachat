package com.hydrachat.app

import android.app.Application
import com.hydrachat.app.ai.GeminiClient
import com.hydrachat.app.ai.OfflineLines
import com.hydrachat.app.ai.PromptLibrary
import com.hydrachat.app.ai.ProxyClient
import com.hydrachat.app.data.HydraDatabase
import com.hydrachat.app.data.HydraRepository
import com.hydrachat.app.data.SettingsStore
import com.hydrachat.app.reminder.ReminderNotifier
import com.hydrachat.app.reminder.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger

class AppContainer(app: Application) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val settings = SettingsStore(app)
    val database = HydraDatabase.create(app)
    val proxy = ProxyClient(app)
    val repository: HydraRepository = HydraRepository(
        database,
        settings,
        OfflineLines(app),
        GeminiClient(PromptLibrary.fromAssets(app)),
        proxy,
        onWaterLogged = { isTargetReached -> scheduler.scheduleNext(skipToday = isTargetReached) },
    )
    val scheduler: ReminderScheduler = ReminderScheduler(app, settings, repository::isAiAvailable)
    val screenVisibility = ScreenVisibility()

    init {
        if (settings.hasMigratedFromWorkHours) {
            scheduler.scheduleNext()
            appScope.launch { repository.recordBotMessage(SCHEDULE_MOVED_NOTICE) }
        }
    }

    private companion object {
        const val SCHEDULE_MOVED_NOTICE = "Giờ mình nhắc bạn uống nước từ lúc thức dậy tới 2 tiếng trước khi ngủ, " +
            "không chỉ trong giờ làm nữa. Bạn chỉnh giờ thức dậy và đi ngủ trong phần Cài đặt nha ⏰"
    }
}

/** Counts started MainActivity instances: a new one starts before the old one stops, so a flag would flicker. */
class ScreenVisibility {
    private val startedScreens = AtomicInteger(0)
    val isAppOpen: Boolean get() = startedScreens.get() > 0

    fun onStart() {
        startedScreens.incrementAndGet()
    }

    fun onStop() {
        startedScreens.decrementAndGet()
    }
}

class HydraApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // FirebaseInitProvider has already run; it only creates an app when google-services.json was bundled.
        if (container.proxy.isAvailable) AppCheckInstaller.install()
        ReminderNotifier.ensureChannels(this)
    }
}
