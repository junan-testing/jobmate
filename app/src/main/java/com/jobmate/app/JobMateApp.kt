package com.jobmate.app

import android.app.Application
import com.jobmate.app.automation.AdapterRegistry
import com.jobmate.app.automation.AutomationEngine
import com.jobmate.app.automation.boss.BossAdapter
import com.jobmate.app.automation.zhaopin.ZhaopinAdapter
import com.jobmate.app.data.DataStore
import com.jobmate.app.notify.FollowUpScheduler
import com.jobmate.app.notify.JobMateNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class JobMateApp : Application() {

    lateinit var store: DataStore
    lateinit var adapters: AdapterRegistry
    lateinit var notifier: JobMateNotifier
    lateinit var engine: AutomationEngine

    /** 应用级后台作用域（AlarmManager 回调、通知监听等使用）。 */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        store = DataStore(this)
        adapters = AdapterRegistry(listOf(BossAdapter(), ZhaopinAdapter()))
        notifier = JobMateNotifier(this)
        engine = AutomationEngine(this, store, adapters, notifier)
        FollowUpScheduler.schedule(this)
    }
}
