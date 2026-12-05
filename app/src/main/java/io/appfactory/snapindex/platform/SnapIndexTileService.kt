package io.appfactory.snapindex.platform

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.service.quicksettings.PendingIntentActivityWrapper
import androidx.core.service.quicksettings.TileServiceCompat
import io.appfactory.snapindex.MainActivity
import io.appfactory.snapindex.R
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
    private val errorHandler = CoroutineExceptionHandler { _, _ -> resetTile(getString(R.string.tile_status_failed)) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main + errorHandler)

    @Volatile
    private var indexing = false

    @Volatile
    private var destroyed = false

    override fun onStartListening() {
        super.onStartListening()
        resetTile(getString(R.string.tile_status_offline))
    }

    override fun onClick() {
        super.onClick()
        val container = (applicationContext as? SnapIndexApp)?.container
        if (!indexing && container != null) {
            if (!container.source.hasPermission()) {
                openApp()
            } else {
                startTileIndex(container)
            }
        }
    }

    private fun startTileIndex(container: io.appfactory.snapindex.AppContainer) {
        indexing = true
        runCatching {
            qsTile?.apply {
                state = Tile.STATE_ACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) subtitle = getString(R.string.tile_status_indexing)
                updateTile()
            }
        }
        scope.launch {
            var status = getString(R.string.tile_status_no_screenshots)
            try {
                val key = container.indexer.indexLatest()
                if (key != null) {
                    container.repository.pinExclusive(key)
                    container.refreshWidget()
                    status = getString(R.string.tile_status_pinned_latest)
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Throwable) {
                status = getString(R.string.tile_status_failed)
            } finally {
                indexing = false
                if (!destroyed) resetTile(status)
            }
        }
    }

    private fun resetTile(statusText: String) {
        if (destroyed) return
        runCatching {
            qsTile?.apply {
                state = Tile.STATE_INACTIVE
                label = getString(R.string.tile_label)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    subtitle = statusText
                }
                updateTile()
            }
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
        destroyed = true
        scope.cancel()
        super.onDestroy()
    }
}
