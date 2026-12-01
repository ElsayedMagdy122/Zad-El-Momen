package dev.sayed.mehrabalmomen.presentation.base

import android.app.Application
import com.google.firebase.messaging.FirebaseMessaging
import dev.sayed.mehrabalmomen.data.di.dataModule
import dev.sayed.mehrabalmomen.domain.di.domainModule
import dev.sayed.mehrabalmomen.presentation.di.presentationModule
import dev.sayed.mehrabalmomen.presentation.di.presentationPlatformModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext.startKoin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MehrabApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@MehrabApplication)
            modules(presentationModule, presentationPlatformModule, domainModule, *dataModule.toTypedArray())
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                FirebaseMessaging.getInstance().subscribeToTopic("all")
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
