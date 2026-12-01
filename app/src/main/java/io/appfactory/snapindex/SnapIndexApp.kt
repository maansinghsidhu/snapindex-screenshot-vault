package io.appfactory.snapindex

import android.app.Application

class SnapIndexApp : Application() {
    val container: AppContainer by lazy { AppContainer.create(this) }
}
