package com.example.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationManager
import android.location.provider.ProviderProperties
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.BroadcastState
import com.example.data.model.GeoPointInfo
import com.example.data.model.SimulationMode
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground location service engineered for zero-jitter Google Maps showcases.
 *
 * Pushes mock coordinates every 1,000 ms to BOTH:
 * 1. Google Play Services FusedLocationProviderClient (consumed directly by Google Maps)
 * 2. Android framework LocationManager (GPS_PROVIDER + NETWORK_PROVIDER)
 *
 * Includes realistic ~5m accuracy, Bengaluru elevation (~920m), and monotonic elapsedRealtimeNanos
 * so Google Maps holds a rock-solid blue dot without snapping back to real GPS.
 */
class MockLocationService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var broadcastJob: Job? = null

    private lateinit var locationManager: LocationManager
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    @Volatile
    private var activeTarget: GeoPointInfo? = null

    @Volatile
    private var activeMode: SimulationMode = SimulationMode.PIN_AND_TELEPORT

    private var pulseCounter: Long = 0L

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        ensureNotificationChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopBroadcastingAndFinish()
                return START_NOT_STICKY
            }
            ACTION_START_OR_UPDATE -> {
                val lat = intent.getDoubleExtra(EXTRA_LAT, GeoPointInfo.BENGALURU_CENTER_LAT)
                val lng = intent.getDoubleExtra(EXTRA_LNG, GeoPointInfo.BENGALURU_CENTER_LNG)
                val alt = intent.getDoubleExtra(EXTRA_ALT, GeoPointInfo.DEFAULT_BENGALURU_ALTITUDE_M)
                val acc = intent.getFloatExtra(EXTRA_ACC, GeoPointInfo.DEFAULT_MOCK_ACCURACY_M)
                val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Bengaluru Pin" }
                val address = intent.getStringExtra(EXTRA_ADDRESS).orEmpty().ifBlank { "Bengaluru, Karnataka" }
                val modeName = intent.getStringExtra(EXTRA_MODE) ?: SimulationMode.PIN_AND_TELEPORT.name
                val mode = runCatching { SimulationMode.valueOf(modeName) }
                    .getOrDefault(SimulationMode.PIN_AND_TELEPORT)

                val target = GeoPointInfo(
                    latitude = lat,
                    longitude = lng,
                    title = title,
                    address = address,
                    altitudeMeters = alt,
                    accuracyMeters = acc,
                )

                activeTarget = target
                activeMode = mode

                startOrUpdateForeground(target, mode)
                startBroadcastLoop()
            }
        }
        return START_STICKY
    }

    private fun startOrUpdateForeground(target: GeoPointInfo, mode: SimulationMode) {
        val notification = buildNotification(target, mode)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startBroadcastLoop() {
        broadcastJob?.cancel()
        MockLocationStateHolder.clearError()

        if (!MockLocationHelper.isMockLocationEnabled(this)) {
            MockLocationStateHolder.signalMockSetupRequired(
                "Select GeoShift BLR as the Mock Location App in Developer Options."
            )
            stopBroadcastingAndFinish()
            return
        }

        val initialized = setupTestProviders()
        if (!initialized) {
            stopBroadcastingAndFinish()
            return
        }

        runCatching {
            fusedLocationClient.setMockMode(true)
        }.onFailure { err ->
            Log.w(TAG, "FusedLocationProviderClient setMockMode warning: ${err.message}")
        }

        broadcastJob = serviceScope.launch {
            while (isActive) {
                val target = activeTarget ?: break
                val mode = activeMode
                try {
                    pushMockLocation(target)
                    pulseCounter += 1
                    val now = System.currentTimeMillis()
                    val nextState = when (mode) {
                        SimulationMode.PIN_AND_TELEPORT -> BroadcastState.Teleported(
                            target = target,
                            lastPulseAtMs = now,
                            pulseCount = pulseCounter,
                        )
                        SimulationMode.LOCK_LIVE_LOCATION -> BroadcastState.Locked(
                            target = target,
                            lastPulseAtMs = now,
                            pulseCount = pulseCounter,
                        )
                    }
                    MockLocationStateHolder.updateState(nextState)
                } catch (sec: SecurityException) {
                    Log.e(TAG, "Mock location SecurityException", sec)
                    MockLocationStateHolder.signalMockSetupRequired(
                        "Mock location permission is disabled in Developer Options."
                    )
                    stopBroadcastingAndFinish()
                    break
                } catch (ex: Exception) {
                    Log.w(TAG, "Transient mock push error: ${ex.message}")
                }
                delay(BROADCAST_INTERVAL_MS)
            }
        }
    }

    private fun setupTestProviders(): Boolean {
        return try {
            registerTestProvider(LocationManager.GPS_PROVIDER)
            registerTestProvider(LocationManager.NETWORK_PROVIDER)
            true
        } catch (sec: SecurityException) {
            Log.e(TAG, "Unable to register test providers: SecurityException", sec)
            MockLocationStateHolder.signalMockSetupRequired(
                "Enable GeoShift BLR as your Mock Location App in Developer Options."
            )
            false
        } catch (ex: Exception) {
            Log.e(TAG, "Failed registering test providers", ex)
            MockLocationStateHolder.signalMockSetupRequired(
                "Could not initialize mock GPS provider: ${ex.localizedMessage ?: "unknown error"}"
            )
            false
        }
    }

    private fun registerTestProvider(providerName: String) {
        runCatching {
            locationManager.removeTestProvider(providerName)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val properties = ProviderProperties.Builder()
                .setHasNetworkRequirement(providerName == LocationManager.NETWORK_PROVIDER)
                .setHasSatelliteRequirement(providerName == LocationManager.GPS_PROVIDER)
                .setHasCellRequirement(false)
                .setHasMonetaryCost(false)
                .setHasAltitudeSupport(true)
                .setHasSpeedSupport(true)
                .setHasBearingSupport(true)
                .setPowerUsage(ProviderProperties.POWER_USAGE_LOW)
                .setAccuracy(ProviderProperties.ACCURACY_FINE)
                .build()
            locationManager.addTestProvider(providerName, properties)
        } else {
            @Suppress("DEPRECATION")
            locationManager.addTestProvider(
                providerName,
                /* requiresNetwork = */ providerName == LocationManager.NETWORK_PROVIDER,
                /* requiresSatellite = */ providerName == LocationManager.GPS_PROVIDER,
                /* requiresCell = */ false,
                /* hasMonetaryCost = */ false,
                /* supportsAltitude = */ true,
                /* supportsSpeed = */ true,
                /* supportsBearing = */ true,
                /* powerRequirement = */ 1,
                /* accuracy = */ 1,
            )
        }
        locationManager.setTestProviderEnabled(providerName, true)
    }

    @SuppressLint("MissingPermission")
    private fun pushMockLocation(target: GeoPointInfo) {
        val gpsLocation = createMockLocation(LocationManager.GPS_PROVIDER, target)
        val networkLocation = createMockLocation(LocationManager.NETWORK_PROVIDER, target)

        locationManager.setTestProviderLocation(LocationManager.GPS_PROVIDER, gpsLocation)
        runCatching {
            locationManager.setTestProviderLocation(LocationManager.NETWORK_PROVIDER, networkLocation)
        }

        // Push to Google Play Services FusedLocationProviderClient for seamless Google Maps updates
        runCatching {
            fusedLocationClient.setMockMode(true)
            fusedLocationClient.setMockLocation(gpsLocation)
        }
    }

    private fun createMockLocation(provider: String, target: GeoPointInfo): Location {
        return Location(provider).apply {
            latitude = target.latitude
            longitude = target.longitude
            altitude = target.altitudeMeters
            accuracy = target.accuracyMeters
            bearing = 0f
            speed = 0f
            time = System.currentTimeMillis()
            elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                verticalAccuracyMeters = 3.0f
                speedAccuracyMetersPerSecond = 0.5f
                bearingAccuracyDegrees = 5.0f
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun teardownTestProviders() {
        runCatching { fusedLocationClient.setMockMode(false) }
        runCatching {
            locationManager.setTestProviderEnabled(LocationManager.GPS_PROVIDER, false)
            locationManager.removeTestProvider(LocationManager.GPS_PROVIDER)
        }
        runCatching {
            locationManager.setTestProviderEnabled(LocationManager.NETWORK_PROVIDER, false)
            locationManager.removeTestProvider(LocationManager.NETWORK_PROVIDER)
        }
    }

    private fun stopBroadcastingAndFinish() {
        broadcastJob?.cancel()
        broadcastJob = null
        activeTarget = null
        pulseCounter = 0L
        teardownTestProviders()
        MockLocationStateHolder.updateState(BroadcastState.Idle)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        broadcastJob?.cancel()
        teardownTestProviders()
        MockLocationStateHolder.updateState(BroadcastState.Idle)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notif_channel_desc)
                setShowBadge(false)
            }
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(target: GeoPointInfo, mode: SimulationMode): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPending = PendingIntent.getActivity(
            this,
            REQ_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, MockLocationService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            REQ_STOP_SERVICE,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = when (mode) {
            SimulationMode.PIN_AND_TELEPORT -> getString(R.string.notif_title_teleported, target.title)
            SimulationMode.LOCK_LIVE_LOCATION -> getString(R.string.notif_title_locked, target.title)
        }
        val coordsText = "%.5f° N, %.5f° E · ~%.0fm accuracy".format(
            target.latitude,
            target.longitude,
            target.accuracyMeters,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle(title)
            .setContentText(coordsText)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${target.address}\n$coordsText")
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setContentIntent(openAppPending)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                getString(R.string.notif_action_stop),
                stopPending,
            )
            .build()
    }

    companion object {
        private const val TAG = "MockLocationService"
        private const val CHANNEL_ID = "geoshift_mock_location_channel"
        private const val NOTIFICATION_ID = 4109
        private const val BROADCAST_INTERVAL_MS = 1000L

        private const val REQ_OPEN_APP = 101
        private const val REQ_STOP_SERVICE = 102

        const val ACTION_START_OR_UPDATE = "com.example.service.ACTION_START_OR_UPDATE"
        const val ACTION_STOP = "com.example.service.ACTION_STOP"

        private const val EXTRA_LAT = "extra_lat"
        private const val EXTRA_LNG = "extra_lng"
        private const val EXTRA_ALT = "extra_alt"
        private const val EXTRA_ACC = "extra_acc"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_ADDRESS = "extra_address"
        private const val EXTRA_MODE = "extra_mode"

        fun startOrUpdate(context: Context, target: GeoPointInfo, mode: SimulationMode) {
            val intent = Intent(context, MockLocationService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_LAT, target.latitude)
                putExtra(EXTRA_LNG, target.longitude)
                putExtra(EXTRA_ALT, target.altitudeMeters)
                putExtra(EXTRA_ACC, target.accuracyMeters)
                putExtra(EXTRA_TITLE, target.title)
                putExtra(EXTRA_ADDRESS, target.address)
                putExtra(EXTRA_MODE, mode.name)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, MockLocationService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching {
                context.startService(intent)
            }.onFailure {
                // If service isn't running, just ensure state holder is reset
                MockLocationStateHolder.updateState(BroadcastState.Idle)
            }
        }
    }
}
