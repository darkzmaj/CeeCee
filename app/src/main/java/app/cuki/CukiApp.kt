package app.cuki

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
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
        Store.cleanupCompleted()
        Scheduler.sync(this, null, Store.now)
        // Sweep completed tasks again whenever the app returns to the foreground.
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) { Store.cleanupCompleted() }
        })
    }
}
