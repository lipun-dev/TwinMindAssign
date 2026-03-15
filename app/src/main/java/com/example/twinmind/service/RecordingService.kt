package com.example.twinmind.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import com.example.twinmind.model.RecordingState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class RecordingService : Service() {

    @Inject
    lateinit var audioRecorder: ChunkedAudioRecorder

    private var audioDeviceCallback: AudioDeviceCallback? = null

    private lateinit var telephonyManager: TelephonyManager
    private lateinit var audioManager: AudioManager
    private lateinit var focusRequest: AudioFocusRequest
    private lateinit var notificationManager: NotificationManager

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())

    // Timer state
    private var isTimerRunning = false
    private val elapsedSeconds = MutableStateFlow(0L)

    companion object {
        const val CHANNEL_ID = "recording_channel"
        const val NOTIFICATION_ID = 1

        // Intent Actions
        const val ACTION_START = "ACTION_START"
        const val ACTION_PAUSE = "ACTION_PAUSE"
        const val ACTION_RESUME = "ACTION_RESUME"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_MEETING_ID = "EXTRA_MEETING_ID"
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate() {
        super.onCreate()
        telephonyManager = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        createNotificationChannel()
        setupTelephonyListener()
        setupAudioFocus()
        observeRecordingState()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val meetingId = intent?.getStringExtra(EXTRA_MEETING_ID)

        when (action) {
            ACTION_START -> {
                if (meetingId != null) {
                    startForegroundService(meetingId)
                }
            }
            ACTION_PAUSE -> audioRecorder.pauseRecording(RecordingState.PausedPhoneCall) // Or generic pause
            ACTION_RESUME -> audioRecorder.resumeRecording()
            ACTION_STOP -> stopRecordingService()
        }

        return START_STICKY
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun startForegroundService(meetingId: String) {
        val focusResult = audioManager.requestAudioFocus(focusRequest)
        if (focusResult == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            audioRecorder.startRecording(meetingId)
            startTimer()

            // Start in foreground immediately to prevent system kills
            startForeground(NOTIFICATION_ID, buildNotification("Recording...", "00:00"))
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun stopRecordingService() {
        audioRecorder.stopRecording()
        isTimerRunning = false
        audioManager.abandonAudioFocusRequest(focusRequest)
        stopForeground(STOP_FOREGROUND_REMOVE)
        notificationManager.cancel(NOTIFICATION_ID)
        stopSelf()
    }

    private fun startTimer() {
        isTimerRunning = true
        serviceScope.launch {
            while (isTimerRunning) {
                // Only increment timer if we are actively recording
                if (audioRecorder.recordingState.value is RecordingState.Recording) {
                    elapsedSeconds.value += 1
                }
                delay(1000L) // Wait 1 second

                // Update notification every second for the "Live Updates" requirement
                updateNotification()
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun observeRecordingState() {
        serviceScope.launch {
            audioRecorder.recordingState.collect { state ->
                updateNotification()

                // Stop service completely if the recorder stops
                if (state is RecordingState.Stopped) {
                    stopRecordingService()
                }
            }
        }
    }

    // --- Notification UI Logic ---

    private fun updateNotification() {
        val state = audioRecorder.recordingState.value
        val timeString = formatTime(elapsedSeconds.value)

        val statusText = when (state) {
            is RecordingState.Recording -> "Recording..."
            is RecordingState.PausedPhoneCall -> "Paused - Phone call"
            is RecordingState.PausedAudioFocus -> "Paused - Audio focus lost"
            is RecordingState.SilenceWarning -> "Warning: No audio detected"
            else -> "Idle"
        }

        val notification = buildNotification(statusText, timeString)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun buildNotification(statusText: String, timeString: String): Notification {
        // PendingIntent to open the app when clicking the notification
        val mainActivityIntent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingMainActivityIntent = PendingIntent.getActivity(
            this, 0, mainActivityIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // PendingIntent for the STOP button
        val stopIntent = Intent(this, RecordingService::class.java).apply { action = ACTION_STOP }
        val stopPendingIntent = PendingIntent.getService(this, 1, stopIntent, PendingIntent.FLAG_IMMUTABLE)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("TwinMind Meeting ($timeString)") // Timer in title
            .setContentText(statusText) // Dynamic status in body
            .setSmallIcon(android.R.drawable.ic_btn_speak_now) // Replace with your app's mic icon
            .setContentIntent(pendingMainActivityIntent)
            .setOngoing(true) // Prevents user from swiping it away
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopPendingIntent) // Stop action requirement
            .setOnlyAlertOnce(true) // Don't make a sound every time the timer updates
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Meeting Recording",
                NotificationManager.IMPORTANCE_LOW // LOW importance so it doesn't ring/vibrate, just shows UI
            )
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun formatTime(seconds: Long): String {
        val minutes = seconds / 60
        val remainingSeconds = seconds % 60
        return String.format("%02d:%02d", minutes, remainingSeconds)
    }

    private fun setupTelephonyListener() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            telephonyManager.registerTelephonyCallback(
                mainExecutor,
                object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                    override fun onCallStateChanged(state: Int) {
                        when (state) {
                            TelephonyManager.CALL_STATE_RINGING,
                            TelephonyManager.CALL_STATE_OFFHOOK -> {
                                // Pause the actual recording engine
                                audioRecorder.pauseRecording(RecordingState.PausedPhoneCall)
                            }
                            TelephonyManager.CALL_STATE_IDLE -> {
                                // Resume when the call ends
                                val focusResult = audioManager.requestAudioFocus(focusRequest)
                                if (focusResult == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                                    audioRecorder.resumeRecording()
                                }
                            }
                        }
                    }
                }
            )
        }
    }


    @RequiresApi(Build.VERSION_CODES.O)
    private fun setupAudioFocus() {
        focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setOnAudioFocusChangeListener { focusChange ->
                when (focusChange) {
                    AudioManager.AUDIOFOCUS_LOSS,
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                        // Pause if another app plays media or takes the mic
                        audioRecorder.pauseRecording(RecordingState.PausedAudioFocus)
                    }
                    AudioManager.AUDIOFOCUS_GAIN -> {
                        // Resume when the other app releases focus
                        audioRecorder.resumeRecording()
                    }
                }
            }.build()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun setupAudioDeviceCallback() {
        audioDeviceCallback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                val hasMic = addedDevices?.any { it.isSink || it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO || it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET } == true
                if (hasMic) {
                    showToastOnMainThread("Audio source changed: Headset connected")
                    // Note: The assignment says "continue recording", so we just notify, we don't pause.
                }
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                val lostMic = removedDevices?.any { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO || it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET } == true
                if (lostMic) {
                    showToastOnMainThread("Audio source changed: Headset disconnected")
                }
            }
        }

        // Register the callback
        audioManager.registerAudioDeviceCallback(audioDeviceCallback,
            Handler(Looper.getMainLooper())
        )
    }

    private fun showToastOnMainThread(message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(this@RecordingService, message, Toast.LENGTH_SHORT).show()
        }
    }

    // ... keep your setupTelephonyListener() and setupAudioFocus() from earlier here ...

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        audioDeviceCallback?.let { audioManager.unregisterAudioDeviceCallback(it) }
        serviceScope.cancel()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)

        // When the user swipes the app away from recents (Process Killed)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            stopRecordingService()
        } else {
            audioRecorder.stopRecording()
            notificationManager.cancel(NOTIFICATION_ID)
            stopSelf()
        }
    }
}