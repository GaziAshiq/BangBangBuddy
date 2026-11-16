package com.drafteye.mlbb.feature.overlay

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.drafteye.mlbb.core.hashing.DraftSlot
import com.drafteye.mlbb.core.hashing.DraftSlotMatcher
import com.drafteye.mlbb.feature.draft.DraftSessionManager
import com.drafteye.mlbb.feature.draft.engine.DraftPhase
import com.drafteye.mlbb.feature.draft.engine.DraftState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ScreenPerceptionService : Service() {

    @Inject
    lateinit var sessionManager: DraftSessionManager

    @Inject
    lateinit var slotMatcher: DraftSlotMatcher

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var scanJob: Job? = null

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    // Track recently detected heroes per slot to debounce over consecutive frames
    private val slotCandidateMap = mutableMapOf<String, Pair<String, Int>>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopScanning()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val data = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_DATA)
                }

                if (resultCode == Activity.RESULT_OK && data != null) {
                    startAsForeground()
                    startCapturePipeline(resultCode, data)
                } else {
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startAsForeground() {
        val channelId = "draft_perception_channel"
        val channelName = "Draft Eye Screen Perception"
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Passive screen perception for MLBB Pick & Ban detection"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Passive Screen Perception Active")
            .setContentText("Reading MLBB draft space (Anti-Cheat Safe • Read Only)")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startCapturePipeline(resultCode: Int, data: Intent) {
        val mpManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val mp = mpManager.getMediaProjection(resultCode, data) ?: run {
            stopSelf()
            return
        }
        mediaProjection = mp

        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(metrics)

        val density = metrics.densityDpi
        val targetWidth = 1280
        val targetHeight = 720

        val reader = ImageReader.newInstance(targetWidth, targetHeight, PixelFormat.RGBA_8888, 2)
        imageReader = reader

        virtualDisplay = mp.createVirtualDisplay(
            "DraftEyeCapture",
            targetWidth,
            targetHeight,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            null,
        )

        sessionManager.setPerceptionScanning(true)

        scanJob = serviceScope.launch {
            val slots = DraftSlot.standardSlots()

            while (isActive) {
                delay(500) // 2 FPS check rate: ultra low CPU and battery usage

                val draftState = sessionManager.draftState.value
                if (draftState.phase == DraftPhase.COMPLETED) {
                    stopScanning()
                    stopSelf()
                    break
                }

                if (draftState.phase == DraftPhase.SETUP) {
                    continue
                }

                val image = reader.acquireLatestImage() ?: continue
                try {
                    processFrame(image, slots, draftState)
                } catch (_: Exception) {
                } finally {
                    image.close()
                }
            }
        }
    }

    private fun processFrame(
        image: Image,
        slots: List<DraftSlot>,
        state: DraftState,
    ) {
        val plane = image.planes[0]
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val rowPadding = rowStride - pixelStride * image.width

        val bitmap = Bitmap.createBitmap(
            image.width + rowPadding / pixelStride,
            image.height,
            Bitmap.Config.ARGB_8888,
        )
        bitmap.copyPixelsFromBuffer(buffer)

        val activeSlots = when (state.phase) {
            DraftPhase.BAN1, DraftPhase.BAN2 -> slots.filter {
                it.type == DraftSlot.SlotType.BLUE_BAN || it.type == DraftSlot.SlotType.RED_BAN
            }
            DraftPhase.PICK1, DraftPhase.PICK2, DraftPhase.PICK3,
            DraftPhase.PICK4, DraftPhase.PICK5, DraftPhase.PICK6 -> slots.filter {
                it.type == DraftSlot.SlotType.BLUE_PICK || it.type == DraftSlot.SlotType.RED_PICK
            }
            else -> emptyList()
        }

        for (slot in activeSlots) {
            val match = slotMatcher.matchSlot(bitmap, slot, maxDistance = 12) ?: continue
            val heroName = match.heroName

            if (heroName in state.unavailable) continue

            val prev = slotCandidateMap[slot.id]
            if (prev != null && prev.first == heroName) {
                val count = prev.second + 1
                if (count >= 2) {
                    slotCandidateMap.remove(slot.id)
                    sessionManager.pickHero(heroName)
                    break
                } else {
                    slotCandidateMap[slot.id] = heroName to count
                }
            } else {
                slotCandidateMap[slot.id] = heroName to 1
            }
        }

        bitmap.recycle()
    }

    private fun stopScanning() {
        scanJob?.cancel()
        scanJob = null
        slotCandidateMap.clear()
        sessionManager.setPerceptionScanning(false)

        try {
            virtualDisplay?.release()
            virtualDisplay = null
            imageReader?.close()
            imageReader = null
            mediaProjection?.stop()
            mediaProjection = null
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        super.onDestroy()
        stopScanning()
    }

    companion object {
        const val NOTIFICATION_ID = 4096
        const val ACTION_START = "com.drafteye.mlbb.START_PERCEPTION"
        const val ACTION_STOP = "com.drafteye.mlbb.STOP_PERCEPTION"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_DATA = "extra_data"

        fun start(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, ScreenPerceptionService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_DATA, data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, ScreenPerceptionService::class.java).apply {
                action = ACTION_STOP
            }
            context.stopService(intent)
        }
    }
}
