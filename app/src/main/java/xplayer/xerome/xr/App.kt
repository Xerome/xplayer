package xplayer.xerome.xr

import android.app.Application
import dev.zacsweers.metro.createGraphFactory
import xplayer.xerome.xr.di.AppGraph
import xplayer.xerome.xr.presentation.crash.CrashActivity
import xplayer.xerome.xr.presentation.crash.GlobalExceptionHandler

class App : Application() {
  override fun onCreate() {
    super.onCreate()
    graph = createGraphFactory<AppGraph.Factory>().create(this)
    Thread.setDefaultUncaughtExceptionHandler(GlobalExceptionHandler(applicationContext, CrashActivity::class.java))
  }

  companion object {
    lateinit var graph: AppGraph
      private set
  }
}
