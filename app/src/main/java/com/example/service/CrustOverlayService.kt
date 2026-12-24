package com.example.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.example.CrustApplication
import com.example.MainActivity
import com.example.R
import com.example.core.CrustSessionManager
import com.example.core.SessionCommand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private const val TAG = "CrustOverlayService"
private const val NOTIFICATION_ID = 4102

class CrustOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var capsuleView: CrustCapsuleView? = null
    private var capsuleParams: WindowManager.LayoutParams? = null
    private var floatingCloudView: CrustFloatingCloudView? = null
    private var cloudParams: WindowManager.LayoutParams? = null
    private var cursorView: CrustCursorView? = null
    private var cursorParams: WindowManager.LayoutParams? = null
    private var lastHapticTapId = 0L

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        startForegroundSafe()

        if (!Settings.canDrawOverlays(this)) {
            Log.w(TAG, "Overlay permission missing; stopping CrustOverlayService")
            CrustSessionManager.setOverlayVisible(false)
            stopSelf()
            return
        }

        attachOverlays()
        CrustSessionManager.setOverlayVisible(true)

        scope.launch {
            CrustSessionManager.session.collectLatest { snapshot ->
                floatingCloudView?.render(snapshot)
                capsuleView?.render(snapshot)
                cursorView?.let { cv ->
                    val metrics = resources.displayMetrics
                    val visible = snapshot.cursor.visible && snapshot.isActivated
                    cv.visibility = if (visible) android.view.View.VISIBLE else android.view.View.GONE
                    if (visible) {
                        cv.moveTo(
                            targetX = snapshot.cursor.normalizedX * metrics.widthPixels,
                            targetY = snapshot.cursor.normalizedY * metrics.heightPixels,
                            boxW = snapshot.cursor.targetWidthNorm * metrics.widthPixels,
                            boxH = snapshot.cursor.targetHeightNorm * metrics.heightPixels,
                            isActive = snapshot.cursor.active,
                            isLockedOn = snapshot.cursor.lockedOn,
                            label = snapshot.cursor.label,
                            tapPulseId = snapshot.cursor.tapPulseId
                        )
                        if (snapshot.cursor.tapPulseId > 0L && snapshot.cursor.tapPulseId != lastHapticTapId) {
                            lastHapticTapId = snapshot.cursor.tapPulseId
                            triggerMicroHaptic()
                        }
                    }
                }
            }
        }
    }

    private fun triggerMicroHaptic() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(18L, 85))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(18L)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                CrustSessionManager.requestStop()
                CrustSessionManager.setActivated(false)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PAUSE -> {
                CrustSessionManager.togglePause()
            }
        }
        return START_STICKY
    }

    private fun startForegroundSafe() {
        val notification = buildNotification()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to enter foreground", e)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, CrustOverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val pauseIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, CrustOverlayService::class.java).setAction(ACTION_PAUSE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CrustApplication.CHANNEL_OPERATOR)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("CRUST Floating Operator")
            .setContentText("Cloud mic & cursor active on screen. Tap Stop anytime.")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .addAction(0, "Pause", pauseIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    private fun attachOverlays() {
        val wm = windowManager ?: return
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        // 1. Live swooping white cloud + black rounded cursor layer (never steals touches)
        cursorView = CrustCursorView(this).apply {
            visibility = android.view.View.GONE
        }
        cursorParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        runCatching { wm.addView(cursorView, cursorParams) }

        // 2. Top capsule & expandable control deck
        capsuleView = CrustCapsuleView(
            context = this,
            onToggleExpand = {
                val expanded = !CrustSessionManager.session.value.isPanelExpanded
                CrustSessionManager.setPanelExpanded(expanded)
            },
            onDragBy = { dx, dy ->
                val params = capsuleParams ?: return@CrustCapsuleView
                params.x += dx
                params.y += dy
                runCatching { wm.updateViewLayout(capsuleView, params) }
            },
            onToggleVoice = { CrustSessionManager.emitCommand(SessionCommand.ToggleVoice) },
            onPauseToggle = { CrustSessionManager.togglePause() },
            onStopNow = { CrustSessionManager.requestStop() },
            onExpandConversation = {
                CrustSessionManager.setPanelExpanded(false)
                val open = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(EXTRA_OPEN_CONVERSATION, true)
                }
                startActivity(open)
            },
            onSwitchInputMode = { CrustSessionManager.emitCommand(SessionCommand.SwitchInputMode) },
            onApprovePending = { id -> CrustSessionManager.emitCommand(SessionCommand.ApprovePlan(id)) },
            onRejectPending = { id -> CrustSessionManager.emitCommand(SessionCommand.RejectPlan(id)) }
        )

        val topOffset = (52 * resources.displayMetrics.density).toInt()
        capsuleParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = topOffset
        }
        runCatching { wm.addView(capsuleView, capsuleParams) }

        // 3. Dedicated interactive WHITE 8-LOBE CLOUD with BUILT-IN MIC (ChatGPT SkyDive-style!)
        floatingCloudView = CrustFloatingCloudView(
            context = this,
            onTapMic = {
                triggerMicroHaptic()
                CrustSessionManager.emitCommand(SessionCommand.ToggleVoice)
            },
            onLongPressExpand = {
                triggerMicroHaptic()
                CrustSessionManager.setPanelExpanded(!CrustSessionManager.session.value.isPanelExpanded)
            },
            onDragBy = { dx, dy ->
                val params = cloudParams ?: return@CrustFloatingCloudView
                params.x += dx
                params.y += dy
                runCatching { wm.updateViewLayout(floatingCloudView, params) }
            }
        )

        val bottomOffset = (92 * resources.displayMetrics.density).toInt()
        cloudParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            x = 0
            y = bottomOffset
        }
        runCatching { wm.addView(floatingCloudView, cloudParams) }
    }

    override fun onDestroy() {
        scope.cancel()
        val wm = windowManager
        floatingCloudView?.let { runCatching { wm?.removeView(it) } }
        capsuleView?.let { runCatching { wm?.removeView(it) } }
        cursorView?.let { runCatching { wm?.removeView(it) } }
        floatingCloudView = null
        capsuleView = null
        cursorView = null
        CrustSessionManager.setOverlayVisible(false)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_STOP = "com.example.action.STOP_OVERLAY"
        const val ACTION_PAUSE = "com.example.action.PAUSE_OVERLAY"
        const val EXTRA_OPEN_CONVERSATION = "extra_open_conversation"

        fun start(context: Context) {
            val intent = Intent(context, CrustOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, CrustOverlayService::class.java))
        }
    }
}
