package com.example.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Low-latency Spatial Stereo Audio & Haptic Feedback Engine.
 * - Uses Android SoundPool with pre-rendered WAV buffers cached in cacheDir
 *   for zero-allocation, non-blocking SFX playback during rapid collisions & striker drags.
 * - Retains stereo Left/Right panning (`pan` in -1f..1f) + camera-distance attenuation.
 * - Separate Music, SFX, Salon Ambient, and Vibration controls synced live from Room settings.
 */
class SoundManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var musicJob: Job? = null
    private var ambientJob: Job? = null

    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile var ambientEnabled: Boolean = true
    @Volatile var sfxVolume: Float = 0.8f
    @Volatile var musicVolume: Float = 0.35f
    @Volatile var ambientVolume: Float = 0.40f
    @Volatile var vibrationEnabled: Boolean = true

    private val sampleRate = 22050
    private var soundPool: SoundPool? = null
    @Volatile private var poolReady: Boolean = false

    // Loaded SoundPool sample IDs (0 = unavailable)
    @Volatile private var clickId = 0
    @Volatile private var sliderTickId = 0
    @Volatile private var whooshId = 0
    @Volatile private var pocketId = 0
    private val cueIds = IntArray(3)
    private val ballIds = IntArray(4)
    private val carromIds = IntArray(4)
    private val cushionIds = IntArray(3)

    private var ballVariantIdx = 0
    private var carromVariantIdx = 0
    private var cueVariantIdx = 0
    private var cushionVariantIdx = 0

    // Per-channel throttles preventing audio saturation during multi-disc breaks & fast drags
    @Volatile private var lastSliderTickMs = 0L
    @Volatile private var lastCollisionMs = 0L
    @Volatile private var lastClackMs = 0L
    @Volatile private var lastCushionMs = 0L

    private val ballFreqProfiles = listOf(2150.0 to 3420.0, 2240.0 to 3560.0, 2060.0 to 3290.0, 2320.0 to 3680.0)
    private val carromFreqProfiles = listOf(1120.0 to 1840.0, 1040.0 to 1710.0, 1210.0 to 1980.0, 980.0 to 1640.0)
    private val cueBodyFreqs = listOf(260.0, 240.0, 285.0)
    private val cushionFreqs = listOf(180.0, 165.0, 198.0)

    init {
        initSoundPoolAsync()
    }

    private fun initSoundPoolAsync() {
        scope.launch {
            try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val pool = SoundPool.Builder()
                    .setMaxStreams(10)
                    .setAudioAttributes(attrs)
                    .build()
                soundPool = pool

                val cacheDir = File(context.cacheDir, "sfx_pool").apply { mkdirs() }

                clickId = loadSample(pool, File(cacheDir, "click.wav")) {
                    synthesizeTone(660.0, 920.0, 0.045, 34.0, 0.72f)
                }
                sliderTickId = loadSample(pool, File(cacheDir, "tick.wav")) {
                    synthesizeTone(980.0, 1220.0, 0.022, 68.0, 0.42f)
                }
                whooshId = loadSample(pool, File(cacheDir, "whoosh.wav")) {
                    synthesizeFilteredNoise(0.085, 22.0, 0.55f)
                }
                pocketId = loadSample(pool, File(cacheDir, "pocket.wav")) {
                    synthesizePocketDrop()
                }
                cueBodyFreqs.forEachIndexed { idx, freq ->
                    cueIds[idx] = loadSample(pool, File(cacheDir, "cue_$idx.wav")) {
                        synthesizeCueHit(freq)
                    }
                }
                ballFreqProfiles.forEachIndexed { idx, (f1, f2) ->
                    ballIds[idx] = loadSample(pool, File(cacheDir, "ball_$idx.wav")) {
                        synthesizeBallCollision(f1, f2)
                    }
                }
                carromFreqProfiles.forEachIndexed { idx, (f1, f2) ->
                    carromIds[idx] = loadSample(pool, File(cacheDir, "carrom_$idx.wav")) {
                        synthesizeCarromClack(f1, f2)
                    }
                }
                cushionFreqs.forEachIndexed { idx, freq ->
                    cushionIds[idx] = loadSample(pool, File(cacheDir, "cushion_$idx.wav")) {
                        synthesizeTone(freq, freq * 0.42, 0.072, 42.0, 0.78f)
                    }
                }
                poolReady = true
            } catch (_: Exception) {
                // Safe no-op in headless JVM / Robolectric containers without native AudioFlinger
                poolReady = false
            }
        }
    }

    private fun loadSample(pool: SoundPool, file: File, generator: () -> ShortArray): Int {
        if (!file.exists() || file.length() <= 44L) {
            writeWavMono16(file, generator())
        }
        return pool.load(file.absolutePath, 1)
    }

    private fun writeWavMono16(file: File, samples: ShortArray) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // Byte rate
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        val pcmBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) pcmBytes.putShort(s)

        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmBytes.array())
        }
    }

    private fun playPool(sampleId: Int, volume: Float, pan: Float, rate: Float = 1f) {
        val pool = soundPool ?: return
        if (!poolReady || sampleId == 0 || !sfxEnabled) return
        val v = volume.coerceIn(0f, 1f)
        if (v < 0.01f) return
        val clampedPan = pan.coerceIn(-1f, 1f)
        val left = (v * ((1f - clampedPan) * 0.5f + 0.35f)).coerceIn(0f, 1f)
        val right = (v * ((1f + clampedPan) * 0.5f + 0.35f)).coerceIn(0f, 1f)
        try {
            pool.play(sampleId, left, right, 1, 0, rate.coerceIn(0.85f, 1.18f))
        } catch (_: Exception) {
            // Ignore transient pool errors during teardown
        }
    }

    fun syncSettings(
        musicEnabled: Boolean,
        musicVolume: Float,
        sfxEnabled: Boolean,
        sfxVolume: Float,
        vibrationEnabled: Boolean,
        ambientEnabled: Boolean = this.ambientEnabled,
        ambientVolume: Float = this.ambientVolume
    ) {
        this.sfxEnabled = sfxEnabled
        this.sfxVolume = sfxVolume.coerceIn(0f, 1f)
        this.vibrationEnabled = vibrationEnabled
        updateMusicState(musicEnabled, musicVolume)
        updateAmbientSalonState(ambientEnabled, ambientVolume)
    }

    fun startAmbientMusic() {
        if (musicJob?.isActive == true || !musicEnabled) return
        musicJob = scope.launch {
            val chordRoots = listOf(146.83, 174.61, 130.81, 196.00)
            var step = 0
            while (isActive && musicEnabled) {
                val root = chordRoots[step % chordRoots.size]
                val vol = (musicVolume * 0.08f).coerceIn(0f, 0.12f)
                if (vol > 0.002f) {
                    playStereoPcm(synthesizePad(root, 2.2, vol), pan = 0f)
                }
                step++
                delay(2050L)
            }
        }
    }

    fun stopAmbientMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    fun updateMusicState(enabled: Boolean, volume: Float) {
        musicEnabled = enabled
        musicVolume = volume.coerceIn(0f, 1f)
        if (enabled && musicVolume > 0.01f) startAmbientMusic() else stopAmbientMusic()
    }

    fun updateAmbientSalonState(enabled: Boolean, volume: Float) {
        ambientEnabled = enabled
        ambientVolume = volume.coerceIn(0f, 1f)
        if (enabled && ambientVolume > 0.01f) startSalonAmbience() else stopSalonAmbience()
    }

    private fun startSalonAmbience() {
        if (ambientJob?.isActive == true || !ambientEnabled) return
        ambientJob = scope.launch {
            while (isActive && ambientEnabled) {
                val vol = (ambientVolume * 0.035f).coerceIn(0f, 0.06f)
                if (vol > 0.001f) {
                    val pcm = synthesizeSalonRoomTone(duration = 1.6, volume = vol)
                    playStereoPcm(pcm, pan = (Random.nextFloat() * 0.4f - 0.2f))
                }
                delay(1650L)
            }
        }
    }

    private fun stopSalonAmbience() {
        ambientJob?.cancel()
        ambientJob = null
    }

    fun playButtonClick() {
        if (!sfxEnabled) return
        vibrate(10L, 50)
        playPool(clickId, sfxVolume * 0.45f, 0f)
    }

    /** Ultra-lightweight throttled tick for striker baseline dragging (zero lag). */
    fun playSliderTick(pan: Float = 0f) {
        if (!sfxEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastSliderTickMs < 48L) return
        lastSliderTickMs = now
        vibrate(6L, 32)
        playPool(sliderTickId, sfxVolume * 0.26f, pan, rate = 0.96f + Random.nextFloat() * 0.08f)
    }

    fun playCameraWhoosh() {
        if (!sfxEnabled) return
        playPool(whooshId, sfxVolume * 0.34f, 0f)
    }

    fun playCueHit(power: Float, pan: Float = 0f, distanceFactor: Float = 1f) {
        if (!sfxEnabled) return
        val p = (power.coerceIn(0.15f, 1f) * distanceFactor.coerceIn(0.45f, 1.25f)).coerceIn(0.12f, 1f)
        vibrate((12L + (p * 26).toLong()), (80 + (p * 145).toInt()).coerceAtMost(255))
        val id = cueIds[cueVariantIdx++ % cueIds.size]
        playPool(id, p * sfxVolume * 0.92f, pan, rate = 0.96f + Random.nextFloat() * 0.08f)
    }

    fun playBallCollision(intensity: Float = 0.6f, pan: Float = 0f, distanceFactor: Float = 1f) {
        if (!sfxEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastCollisionMs < 18L) return
        lastCollisionMs = now
        val p = (intensity.coerceIn(0.15f, 1f) * distanceFactor.coerceIn(0.45f, 1.25f)).coerceIn(0.1f, 1f)
        if (p > 0.45f) vibrate(9L, (68 * p).toInt().coerceIn(36, 175))
        val id = ballIds[ballVariantIdx++ % ballIds.size]
        playPool(id, p * sfxVolume * 0.85f, pan, rate = 0.95f + Random.nextFloat() * 0.10f)
    }

    fun playCarromClack(intensity: Float = 0.7f, pan: Float = 0f, distanceFactor: Float = 1f) {
        if (!sfxEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastClackMs < 18L) return
        lastClackMs = now
        val p = (intensity.coerceIn(0.15f, 1f) * distanceFactor.coerceIn(0.45f, 1.25f)).coerceIn(0.1f, 1f)
        if (p > 0.48f) vibrate(8L, (56 * p).toInt().coerceIn(35, 145))
        val id = carromIds[carromVariantIdx++ % carromIds.size]
        playPool(id, p * sfxVolume * 0.88f, pan, rate = 0.94f + Random.nextFloat() * 0.12f)
    }

    fun playCushionBounce(intensity: Float = 0.5f, pan: Float = 0f, distanceFactor: Float = 1f) {
        if (!sfxEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastCushionMs < 24L) return
        lastCushionMs = now
        val p = (intensity.coerceIn(0.12f, 1f) * distanceFactor.coerceIn(0.45f, 1.2f)).coerceIn(0.1f, 1f)
        val id = cushionIds[cushionVariantIdx++ % cushionIds.size]
        playPool(id, p * sfxVolume * 0.72f, pan, rate = 0.95f + Random.nextFloat() * 0.10f)
    }

    fun playPocketDrop(pan: Float = 0f, distanceFactor: Float = 1f) {
        if (!sfxEnabled) return
        vibrate(26L, 140)
        val vol = (sfxVolume * 0.85f * distanceFactor.coerceIn(0.55f, 1.2f)).coerceIn(0f, 1f)
        playPool(pocketId, vol, pan)
    }

    fun playVictoryFanfare() {
        if (!sfxEnabled) return
        vibrate(85L, 230)
        scope.launch {
            val notes = listOf(523.25, 659.25, 783.99, 1046.50)
            notes.forEachIndexed { idx, freq ->
                playStereoPcm(synthesizeTone(freq, freq, 0.22, 5.8, sfxVolume * 0.36f), pan = -0.35f + idx * 0.23f)
                delay(90L)
            }
        }
    }

    fun playDefeatTone() {
        if (!sfxEnabled) return
        scope.launch {
            val notes = listOf(392.0, 349.23, 293.66)
            notes.forEach { freq ->
                playStereoPcm(synthesizeTone(freq, freq * 0.94, 0.22, 5.5, sfxVolume * 0.28f), pan = 0f)
                delay(120L)
            }
        }
    }

    fun playRewardClaim() {
        if (!sfxEnabled) return
        vibrate(45L, 185)
        scope.launch {
            val notes = listOf(783.99, 987.77, 1318.51)
            notes.forEachIndexed { idx, freq ->
                playStereoPcm(synthesizeTone(freq, freq * 1.03, 0.14, 12.0, sfxVolume * 0.32f), pan = -0.25f + idx * 0.25f)
                delay(65L)
            }
        }
    }

    private fun synthesizeCueHit(bodyFreq: Double): ShortArray {
        val n = (sampleRate * 0.09).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 46.0)
            val body = sin(2.0 * PI * (bodyFreq - 120.0 * t * 10.0) * t)
            val snap = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 138.0) * 0.62
            val s = ((body * 0.72 + snap) * env * 0.85).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeBallCollision(f1: Double, f2: Double): ShortArray {
        val n = (sampleRate * 0.048).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 118.0)
            val ping = sin(2.0 * PI * f1 * t) * 0.58 +
                sin(2.0 * PI * f2 * t) * 0.34 +
                (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 280.0) * 0.25
            val s = (ping * env * 0.82).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeCarromClack(f1: Double, f2: Double): ShortArray {
        val n = (sampleRate * 0.06).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 88.0)
            val wood = sin(2.0 * PI * f1 * t) * 0.62 +
                sin(2.0 * PI * f2 * t) * 0.28 +
                (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 210.0) * 0.22
            val s = (wood * env * 0.84).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizePocketDrop(): ShortArray {
        val n = (sampleRate * 0.24).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val drop = sin(2.0 * PI * (390.0 - 230.0 * t * 3.4) * t) * exp(-t * 14.0)
            val rattle = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 36.0) * 0.22
            val chime = sin(2.0 * PI * 880.0 * t) * exp(-t * 10.0) * 0.34
            val s = ((drop * 0.62 + rattle + chime) * 0.82).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeTone(freqStart: Double, freqEnd: Double, duration: Double, decay: Double, volume: Float): ShortArray {
        val n = (sampleRate * duration).toInt().coerceAtLeast(1)
        val out = ShortArray(n)
        for (i in 0 until n) {
            val progress = i.toDouble() / n
            val t = i.toDouble() / sampleRate
            val freq = freqStart + (freqEnd - freqStart) * progress
            val env = exp(-t * decay)
            val s = (sin(2.0 * PI * freq * t) * env * volume).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeFilteredNoise(duration: Double, decay: Double, volume: Float): ShortArray {
        val n = (sampleRate * duration).toInt().coerceAtLeast(1)
        val out = ShortArray(n)
        var last = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = sin((i.toDouble() / n) * PI) * exp(-t * decay * 0.35)
            val raw = Random.nextDouble() * 2.0 - 1.0
            last = last * 0.72 + raw * 0.28
            val s = (last * env * volume).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeSalonRoomTone(duration: Double, volume: Float): ShortArray {
        val n = (sampleRate * duration).toInt().coerceAtLeast(1)
        val out = ShortArray(n)
        var last = 0.0
        for (i in 0 until n) {
            val p = i.toDouble() / n
            val env = sin(p * PI)
            val raw = Random.nextDouble() * 2.0 - 1.0
            last = last * 0.92 + raw * 0.08
            val hum = sin(2.0 * PI * 98.0 * (i.toDouble() / sampleRate)) * 0.25
            val s = ((last * 0.75 + hum) * env * volume).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizePad(root: Double, duration: Double, volume: Float): ShortArray {
        val n = (sampleRate * duration).toInt()
        val out = ShortArray(n)
        val fifth = root * 1.498
        val minorThird = root * 1.189
        for (i in 0 until n) {
            val p = i.toDouble() / n
            val t = i.toDouble() / sampleRate
            val env = sin(p * PI)
            val wave = sin(2.0 * PI * root * t) * 0.5 +
                sin(2.0 * PI * fifth * t) * 0.3 +
                sin(2.0 * PI * minorThird * t) * 0.2
            val s = (wave * env * volume).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun playStereoPcm(samples: ShortArray, pan: Float) {
        try {
            val clampedPan = pan.coerceIn(-1f, 1f)
            val leftGain = ((1f - clampedPan) * 0.5f + 0.25f).coerceIn(0.15f, 1f)
            val rightGain = ((1f + clampedPan) * 0.5f + 0.25f).coerceIn(0.15f, 1f)
            val stereo = ShortArray(samples.size * 2)
            for (i in samples.indices) {
                val v = samples[i].toFloat()
                stereo[i * 2] = (v * leftGain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                stereo[i * 2 + 1] = (v * rightGain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes((stereo.size * 2).coerceAtLeast(2048))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(stereo, 0, stereo.size)
            track.play()
            Thread.sleep((samples.size * 1000L / sampleRate) + 40L)
            track.stop()
            track.release()
        } catch (_: Exception) {
            // AudioTrack may be unavailable in headless test containers
        }
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!vibrationEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(durationMs)
                }
            }
        } catch (_: Exception) {
            // Ignore devices without vibrator hardware
        }
    }

    fun release() {
        stopAmbientMusic()
        stopSalonAmbience()
        try {
            soundPool?.release()
        } catch (_: Exception) {
            // Ignore teardown errors
        } finally {
            soundPool = null
            poolReady = false
        }
    }
}
