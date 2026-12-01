package io.appfactory.snapindex.platform

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.service.quicksettings.PendingIntentActivityWrapper
import androidx.core.service.quicksettings.TileServiceCompat
import io.appfactory.snapindex.MainActivity
import io.appfactory.snapindex.SnapIndexApp
import io.appfactory.snapindex.data.pinExclusive
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Quick Settings Tile: `Index & Pin Latest Screenshot`. */
class SnapIndexTileService : TileService() {
    private val errorHandler = CoroutineExceptionHandler { _, _ -> resetTile("Index failed") }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main + errorHandler)

    @Volatile
    private var indexing = false

    override fun onStartListening() {
        super.onStartListening()
        resetTile("SnapIndex offline")
    }

    override fun onClick() {
        super.onClick()
        if (indexing) return
        val container = (applicationContext as SnapIndexApp).container
        if (!container.source.hasPermission()) {
            openApp()
            return
        }
        indexing = true
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) subtitle = "Indexing…"
            updateTile()
        }
        scope.launch {
            var status = "No screenshots"
            try {
                val key = container.indexer.indexLatest()
                if (key != null) {
                    container.repository.pinExclusive(key)
                    container.refreshWidget()
                    status = "Pinned latest"
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Throwable) {
                status = "Index failed"
            } finally {
                indexing = false
                resetTile(status)
            }
        }
    }

    private fun resetTile(statusText: String) {
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = "Index & Pin Latest Screenshot"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = statusText
            }
            updateTile()
        }
    }

    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val wrapper =
            PendingIntentActivityWrapper(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT,
                false,
            )
        TileServiceCompat.startActivityAndCollapse(this, wrapper)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
