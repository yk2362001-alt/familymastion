package com.yogic.assistant
import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.*
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.speech.*
import android.speech.tts.TextToSpeech
import android.telecom.TelecomManager
import java.text.SimpleDateFormat
import java.util.*

class AssistantService : Service() {
    private val WAKE = listOf("saathi", "sathi", "saati", "sati")
    private var sr: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private val h = Handler(Looper.getMainLooper())

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, s: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("a", "Saathi", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, "a").setContentTitle("yogic_uduami").setContentText("Saathi sun raha hai...")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now).build()
        startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        if (tts == null) tts = TextToSpeech(this) { h.post { listen() } }
        return START_STICKY
    }

    private fun listen() {
        if (sr == null) {
            sr = SpeechRecognizer.createSpeechRecognizer(this).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onResults(b: Bundle?) {
                        b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { handle(it.lowercase()) }
                        again()
                    }
                    override fun onError(e: Int) { again() }
                    override fun onReadyForSpeech(p: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(v: Float) {}
                    override fun onBufferReceived(b: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onPartialResults(b: Bundle?) {}
                    override fun onEvent(t: Int, b: Bundle?) {}
                })
            }
        }
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        sr?.startListening(i)
    }
    private fun again() { h.postDelayed({ listen() }, 800) }
    private fun say(t: String) { tts?.speak(t, TextToSpeech.QUEUE_FLUSH, null, "s") }

    private fun handle(t: String) {
        if (WAKE.none { t.contains(it) }) return
        when {
            t.contains("call") -> callName(t.substringAfter("call").replace("karo", "").replace("kar do", "").trim())
            t.contains("torch") || t.contains("flashlight") -> torch(!(t.contains("off") || t.contains("band")))
            t.contains("volume") && (t.contains("up") || t.contains("zyada") || t.contains("badhao")) -> vol(AudioManager.ADJUST_RAISE)
            t.contains("volume") && (t.contains("down") || t.contains("kam")) -> vol(AudioManager.ADJUST_LOWER)
            t.contains("time") || t.contains("waqt") -> say("Abhi " + SimpleDateFormat("h mm a", Locale.getDefault()).format(Date()) + " hue hain")
            t.contains("open") || t.contains("kholo") -> openApp(t.substringAfter("open").replace("kholo", "").trim())
            else -> say("Mujhe samajh nahi aaya")
        }
    }
    private fun torch(on: Boolean) {
        try { val cm = getSystemService(CameraManager::class.java); cm.setTorchMode(cm.cameraIdList[0], on); say(if (on) "Torch on" else "Torch off") }
        catch (e: Exception) { say("Torch nahi chal saki") }
    }
    private fun vol(d: Int) { getSystemService(AudioManager::class.java).adjustStreamVolume(AudioManager.STREAM_MUSIC, d, AudioManager.FLAG_SHOW_UI) }
    private fun openApp(name: String) {
        val pm = packageManager
        val app = pm.getInstalledApplications(0).firstOrNull { pm.getApplicationLabel(it).toString().lowercase().contains(name) && pm.getLaunchIntentForPackage(it.packageName) != null }
        if (app == null || name.isEmpty()) { say("App nahi mili"); return }
        startActivity(pm.getLaunchIntentForPackage(app.packageName)!!.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    private fun callName(name: String) {
        try {
            contentResolver.query(Phone.CONTENT_URI, arrayOf(Phone.NUMBER), "${Phone.DISPLAY_NAME} LIKE ?", arrayOf("%$name%"), null)?.use {
                if (it.moveToFirst()) {
                    say("$name ko call laga raha hoon")
                    getSystemService(TelecomManager::class.java).placeCall(Uri.fromParts("tel", it.getString(0), null), Bundle())
                } else say("Contact nahi mila")
            }
        } catch (e: SecurityException) { say("Call ki ijazat nahi hai") }
    }
    override fun onDestroy() { sr?.destroy(); tts?.shutdown(); super.onDestroy() }
}
