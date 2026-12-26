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

    private val sampleRate = 44100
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

    private val ballFreqProfiles = listOf(
        3180.0 to 4620.0,
        3340.0 to 4860.0,
        3040.0 to 4480.0,
        3490.0 to 5020.0
    )
    private val carromFreqProfiles = listOf(
        1480.0 to 2360.0,
        1390.0 to 2210.0,
        1580.0 to 2510.0,
        1320.0 to 2120.0
    )
    private val cueBodyFreqs = listOf(520.0, 480.0, 565.0)
    private val cushionFreqs = listOf(225.0, 205.0, 248.0)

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

                // Bump cache directory so devices immediately regenerate crisp v2 acoustic WAVs
                runCatching { File(context.cacheDir, "sfx_pool").deleteRecursively() }
                val cacheDir = File(context.cacheDir, "sfx_pool_v2").apply { mkdirs() }

                clickId = loadSample(pool, File(cacheDir, "click.wav")) {
                    synthesizeTone(720.0, 980.0, 0.036, 54.0, 0.65f)
                }
                sliderTickId = loadSample(pool, File(cacheDir, "tick.wav")) {
                    synthesizeWoodTap(1650.0, 0.018, 0.42f)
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
                        synthesizeCushionThud(freq)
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
        val n = (sampleRate * 0.075).toInt()
        val out = ShortArray(n)
        var lp = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            // Chalked leather tip crack (ultra-fast broadband snap)
            val raw = Random.nextDouble() * 2.0 - 1.0
            lp = lp * 0.35 + raw * 0.65
            val tipSnap = lp * exp(-t * 1450.0) * 0.95
            // Hardwood shaft + ferrule dry tap
            val shaft = sin(2.0 * PI * (bodyFreq * 1.0 - 140.0 * t * 14.0) * t) * exp(-t * 92.0) * 0.56
            val click = sin(2.0 * PI * (bodyFreq * 3.15) * t) * exp(-t * 320.0) * 0.42
            val s = ((tipSnap + shaft + click) * 0.88).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeBallCollision(f1: Double, f2: Double): ShortArray {
        val n = (sampleRate * 0.044).toInt()
        val out = ShortArray(n)
        val f3 = f2 * 1.41
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            // Razor-sharp phenolic resin impact crack (Aramith-like glass-bright click)
            val crack = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 2850.0) * 0.92
            val ring1 = sin(2.0 * PI * f1 * t) * exp(-t * 215.0) * 0.52
            val ring2 = sin(2.0 * PI * f2 * t) * exp(-t * 295.0) * 0.36
            val ring3 = sin(2.0 * PI * f3 * t) * exp(-t * 420.0) * 0.24
            // Micro rebound tick (1.6ms) adds real sphere elasticity feel
            val echo = if (t > 0.0016) {
                val te = t - 0.0016
                sin(2.0 * PI * (f1 * 1.08) * te) * exp(-te * 520.0) * 0.16
            } else 0.0
            val s = ((crack + ring1 + ring2 + ring3 + echo) * 0.88).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeCarromClack(f1: Double, f2: Double): ShortArray {
        val n = (sampleRate * 0.068).toInt()
        val out = ShortArray(n)
        var bp = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            // Crisp acrylic-striker-on-hardwood snap transient
            val noise = Random.nextDouble() * 2.0 - 1.0
            bp = bp * 0.28 + noise * 0.72
            val snap = bp * exp(-t * 1650.0) * 0.96
            // Dense rosewood/sheesham coin modal clack
            val mode1 = sin(2.0 * PI * f1 * t) * exp(-t * 142.0) * 0.58
            val mode2 = sin(2.0 * PI * f2 * t) * exp(-t * 218.0) * 0.38
            val mode3 = sin(2.0 * PI * (f2 * 1.54) * t) * exp(-t * 365.0) * 0.22
            // Subtle hollow birch-plywood carrom board cavity knock
            val boardKnock = sin(2.0 * PI * (275.0 - 95.0 * t * 18.0) * t) * exp(-t * 68.0) * 0.34
            val s = ((snap + mode1 + mode2 + mode3 + boardKnock) * 0.86).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeCushionThud(baseFreq: Double): ShortArray {
        val n = (sampleRate * 0.075).toInt()
        val out = ShortArray(n)
        var lp = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val noise = Random.nextDouble() * 2.0 - 1.0
            lp = lp * 0.62 + noise * 0.38
            val thump = sin(2.0 * PI * (baseFreq - baseFreq * 0.45 * (t / 0.075)) * t) * exp(-t * 58.0) * 0.68
            val woodEdge = sin(2.0 * PI * (baseFreq * 2.9) * t) * exp(-t * 185.0) * 0.32
            val contact = lp * exp(-t * 680.0) * 0.48
            val s = ((thump + woodEdge + contact) * 0.88).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeWoodTap(freq: Double, duration: Double, volume: Float): ShortArray {
        val n = (sampleRate * duration).toInt().coerceAtLeast(1)
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val snap = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 1900.0) * 0.5
            val body = sin(2.0 * PI * freq * t) * exp(-t * 240.0) * 0.6
            val s = ((snap + body) * volume).coerceIn(-1.0, 1.0)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizePocketDrop(): ShortArray {
        val n = (sampleRate * 0.25).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            // Authentic wooden rim clatter + hollow leather-net drop (double bounce, no cartoon chime)
            val tap1 = (sin(2.0 * PI * 320.0 * t) * 0.55 + (Random.nextDouble() * 2.0 - 1.0) * 0.35) * exp(-t * 54.0)
            val tap2 = if (t > 0.048) {
                val t2 = t - 0.048
                (sin(2.0 * PI * 228.0 * t2) * 0.65 + (Random.nextDouble() * 2.0 - 1.0) * 0.28) * exp(-t2 * 44.0)
            } else 0.0
            val settle = if (t > 0.112) {
                val t3 = t - 0.112
                sin(2.0 * PI * 165.0 * t3) * exp(-t3 * 32.0) * 0.45
            } else 0.0
            val s = ((tap1 * 0.85 + tap2 * 0.78 + settle) * 0.90).coerceIn(-1.0, 1.0)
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
