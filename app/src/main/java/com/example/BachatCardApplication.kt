package com.example

import android.app.Application
import android.content.Context
import com.example.data.local.BachatDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.BachatRepository
import com.example.data.repository.DealsAssetDataSource
import com.example.data.sync.DealsSyncManager
import com.example.data.sync.DealsSyncWorker
import com.example.geofence.DealNotificationHelper
import com.example.geofence.GeofenceManager

class AppContainer(context: Context) {
    private val database = BachatDatabase.getInstance(context)
    private val preferences = UserPreferencesRepository(context)
    val assetDataSource = DealsAssetDataSource(context)

    val repository: BachatRepository = BachatRepository(
        dao = database.bachatDao(),
        preferences = preferences,
        assetDataSource = assetDataSource
    )

    val dealsSyncManager: DealsSyncManager = DealsSyncManager(
        context = context,
        repository = repository,
        assetDataSource = assetDataSource
    )

    val geofenceManager: GeofenceManager = GeofenceManager(
        context = context,
        repository = repository
    )
}

class BachatCardApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        DealNotificationHelper.ensureChannel(this)
        DealsSyncWorker.schedulePeriodicSync(this)
    }
}
