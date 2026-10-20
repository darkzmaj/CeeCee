package app.cuki

import android.app.Application
import app.cuki.data.Store
import app.cuki.sched.Notifier
import app.cuki.sched.Scheduler
import app.cuki.security.Auth

class CukiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        Notifier.ensureBase(this)
        Auth.install(this)
        Scheduler.sync(this, null, Store.now)
    }
}
