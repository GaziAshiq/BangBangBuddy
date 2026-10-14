package com.drafteye.mlbb.feature.overlay

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import com.drafteye.mlbb.feature.draft.DraftSessionManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlin.math.abs

@AndroidEntryPoint
class DraftOverlayService : Service() {

    @Inject
    lateinit var sessionManager: DraftSessionManager

    private var windowManager: WindowManager? = null
    private var overlayView: ComposeView? = null
    private var lifecycleOwner: DraftOverlayLifecycleOwner? = null

    private var isExpanded by mutableStateOf(false)
    private lateinit var layoutParams: WindowManager.LayoutParams

    private var touchStartX = 0f
    private var touchStartY = 0f
    private var initialX = 0
    private var initialY = 0
    private var isDragging = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE -> {
                isExpanded = !isExpanded
            }
            else -> {
                isExpanded = true
            }
        }
        return START_STICKY
    }

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        setupOverlayView()
    }

    private fun startAsForeground() {
        val channelId = "draft_overlay_channel"
        val channelName = "Draft Eye Live HUD"
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Tactical in-game overlay for Mobile Legends draft phase"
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
            .setContentTitle("MLBB Smart Draft Companion HUD")
            .setContentText("Overlay active • In-game tactical counter advisor")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupOverlayView() {
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 320
        }

        lifecycleOwner = DraftOverlayLifecycleOwner().also { it.onCreate() }

        val view = ComposeView(this).apply {
            lifecycleOwner?.attachTo(this)

            setContent {
                val uiState by sessionManager.uiState.collectAsState()

                DraftOverlayContent(
                    uiState = uiState,
                    isExpanded = isExpanded,
                    onToggleExpand = {
                        isExpanded = !isExpanded
                    },
                    onSelectLane = { lane ->
                        sessionManager.setLane(lane)
                    },
                    onPickHero = { heroName ->
                        sessionManager.pickHero(heroName)
                    },
                    onClearLast = {
                        sessionManager.clearLastSlot()
                    },
                    onDismiss = {
                        stopSelf()
                    },
                )
            }

            setOnTouchListener { _, event ->
                handleTouchEvent(event)
            }
        }

        overlayView = view
        windowManager?.addView(view, layoutParams)
    }

    private fun handleTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                touchStartX = event.rawX
                touchStartY = event.rawY
                initialX = layoutParams.x
                initialY = layoutParams.y
                isDragging = false
                return false
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - touchStartX
                val dy = event.rawY - touchStartY
                if (abs(dx) > 12 || abs(dy) > 12) {
                    isDragging = true
                    layoutParams.x = (initialX + dx).toInt()
                    layoutParams.y = (initialY + dy).toInt()
                    overlayView?.let { windowManager?.updateViewLayout(it, layoutParams) }
                    return true
                }
                return false
            }
            MotionEvent.ACTION_UP -> {
                return isDragging
            }
            else -> return false
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        overlayView?.let { view ->
            windowManager?.removeView(view)
        }
        overlayView = null
        lifecycleOwner?.onDestroy()
        lifecycleOwner = null
    }

    companion object {
        const val NOTIFICATION_ID = 2048
        const val ACTION_STOP = "com.drafteye.mlbb.STOP_OVERLAY"
        const val ACTION_TOGGLE = "com.drafteye.mlbb.TOGGLE_OVERLAY"

        fun start(context: Context) {
            val intent = Intent(context, DraftOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun toggle(context: Context) {
            val intent = Intent(context, DraftOverlayService::class.java).apply {
                action = ACTION_TOGGLE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, DraftOverlayService::class.java).apply {
                action = ACTION_STOP
            }
            context.stopService(intent)
        }
    }
}
