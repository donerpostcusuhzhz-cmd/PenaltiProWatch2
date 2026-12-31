package com.penaltipro.watch2

import android.app.Activity
import android.content.Context
import android.graphics.*
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import kotlin.math.*
import kotlin.random.Random

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(PenaltyArenaView(this))
    }
}

data class BootItem(
    val id: String,
    val name: String,
    val desc: String,
    val price: Int,
    val color1: Int,
    val color2: Int,
    val lace: Int,
    val powerMult: Float,
    val curlMult: Float,
    val coinMult: Float,
    val particle: String
)

data class BallItem(
    val id: String,
    val name: String,
    val desc: String,
    val price: Int,
    val baseColor: Int,
    val patchColor: Int,
    val isPaw: Boolean = false
)

data class DiffConfig(
    val key: String,
    val label: String,
    val react: Float,
    val reach: Float,
    val readChance: Float,
    val reward: Int,
    val color: Int
)

data class TeamPreset(
    val id: String,
    val name: String,
    val shortName: String,
    val primary: Int,
    val secondary: Int
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    var decay: Float,
    var color: Int,
    var size: Float,
    var isHeart: Boolean = false
)

class StadiumSoundEngine {
    private val sampleRate = 22050

    fun play(type: String, enabled: Boolean) {
        if (!enabled) return
        Thread {
            try {
                val samples = when (type) {
                    "whistle" -> genWhistle()
                    "kick" -> genKick()
                    "net" -> genNetSwish()
                    "post" -> genPostClang()
                    "goal" -> genGoalRoar()
                    "miss" -> genCrowdGroan()
                    "ui" -> genUiClick()
                    else -> return@Thread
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
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep((samples.size * 1000L / sampleRate) + 60L)
                track.release()
            } catch (_: Exception) {
            }
        }.start()
    }

    private fun genUiClick(): ShortArray {
        val n = (sampleRate * 0.05).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 65.0)
            (sin(2.0 * PI * 920.0 * t) * env * 11000.0).toInt().toShort()
        }
    }

    private fun genWhistle(): ShortArray {
        val n = (sampleRate * 0.36).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / sampleRate
            val env = min(1.0, t / 0.02) * min(1.0, (0.36 - t) / 0.04)
            val trill = 1.0 + 0.035 * sin(2.0 * PI * 38.0 * t)
            val s1 = sin(2.0 * PI * 2760.0 * trill * t)
            val s2 = sin(2.0 * PI * 2910.0 * trill * t)
            ((s1 + s2) * 0.5 * env * 13500.0).toInt().toShort()
        }
    }

    private fun genKick(): ShortArray {
        val n = (sampleRate * 0.16).toInt()
        val rnd = Random(42)
        return ShortArray(n) { i ->
            val t = i.toDouble() / sampleRate
            val freq = 145.0 * exp(-t * 22.0) + 42.0
            val thump = sin(2.0 * PI * freq * t) * exp(-t * 24.0)
            val slap = (rnd.nextDouble() * 2.0 - 1.0) * exp(-t * 75.0) * 0.45
            ((thump + slap) * 24000.0).coerceIn(-32000.0, 32000.0).toInt().toShort()
        }
    }

    private fun genNetSwish(): ShortArray {
        val n = (sampleRate * 0.34).toInt()
        val rnd = Random(11)
        var lp = 0.0
        return ShortArray(n) { i ->
            val t = i.toDouble() / sampleRate
            val white = rnd.nextDouble() * 2.0 - 1.0
            lp = lp * 0.72 + white * 0.28
            val hp = white - lp
            val env = sin(min(1.0, t / 0.06) * PI * 0.5) * exp(-t * 8.5)
            (hp * env * 19000.0).coerceIn(-32000.0, 32000.0).toInt().toShort()
        }
    }

    private fun genPostClang(): ShortArray {
        val n = (sampleRate * 0.58).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / sampleRate
            val m1 = sin(2.0 * PI * 395.0 * t) * exp(-t * 5.2)
            val m2 = sin(2.0 * PI * 842.0 * t) * exp(-t * 7.5) * 0.65
            val m3 = sin(2.0 * PI * 1490.0 * t) * exp(-t * 11.0) * 0.4
            ((m1 + m2 + m3) * 16500.0).coerceIn(-32000.0, 32000.0).toInt().toShort()
        }
    }

    private fun genGoalRoar(): ShortArray {
        val n = (sampleRate * 1.35).toInt()
        val rnd = Random(99)
        var b1 = 0.0
        var b2 = 0.0
        return ShortArray(n) { i ->
            val t = i.toDouble() / sampleRate
            val noise = rnd.nextDouble() * 2.0 - 1.0
            b1 = 0.92 * b1 + 0.08 * noise
            b2 = 0.76 * b2 + 0.24 * noise
            val crowd = (b2 - b1) * 2.6 + b1 * 0.9
            val swell = min(1.0, t / 0.14) * exp(-max(0.0, t - 0.55) * 1.6)
            val horn = sin(2.0 * PI * 220.0 * t) * 0.12 * exp(-max(0.0, t - 0.2) * 2.5)
            ((crowd * swell + horn) * 22000.0).coerceIn(-32000.0, 32000.0).toInt().toShort()
        }
    }

    private fun genCrowdGroan(): ShortArray {
        val n = (sampleRate * 0.75).toInt()
        val rnd = Random(77)
        var lp = 0.0
        return ShortArray(n) { i ->
            val t = i.toDouble() / sampleRate
            val noise = rnd.nextDouble() * 2.0 - 1.0
            lp = 0.88 * lp + 0.12 * noise
            val pitch = 195.0 - t * 85.0
            val oooh = sin(2.0 * PI * pitch * t) * 0.35 + lp * 1.4
            val env = min(1.0, t / 0.1) * exp(-t * 2.6)
            (oooh * env * 17000.0).coerceIn(-32000.0, 32000.0).toInt().toShort()
        }
    }
}

class PenaltyArenaView(context: Context) : View(context) {

    private val prefs = context.getSharedPreferences("penalti_pro_watch_v2", Context.MODE_PRIVATE)
    @Suppress("DEPRECATION")
    private val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    private val soundEngine = StadiumSoundEngine()

    // Saved Solo State
    private var coins = prefs.getInt("coins", 150)
    private var goals = prefs.getInt("goals", 0)
    private var streak = prefs.getInt("streak", 0)
    private var equippedBootId = prefs.getString("eq_boot", "classic") ?: "classic"
    private var equippedBallId = prefs.getString("eq_ball", "classic_ball") ?: "classic_ball"
    private val ownedBoots = (prefs.getStringSet("own_boots", setOf("classic")) ?: setOf("classic")).toMutableSet()
    private val ownedBalls = (prefs.getStringSet("own_balls", setOf("classic_ball")) ?: setOf("classic_ball")).toMutableSet()
    private var diffKey = prefs.getString("diff", "normal") ?: "normal"
    private var soundOn = prefs.getBoolean("sound", true)
    private var vibeOn = prefs.getBoolean("vibe", true)
    private var guideOn = prefs.getBoolean("guide", true)

    private val boots = listOf(
        BootItem("classic", "Klasik Deri", "Dengeli şut • Çim izi", 0, Color.WHITE, Color.parseColor("#1E293B"), Color.parseColor("#00F5A0"), 1.0f, 1.0f, 1.0f, "grass"),
        BootItem("neon", "Neon Şimşek", "+15% Hız • Elektrik izi", 90, Color.parseColor("#00D9F5"), Color.parseColor("#0F172A"), Color.parseColor("#FEF08A"), 1.15f, 1.05f, 1.0f, "spark"),
        BootItem("ice", "Buzul Falso", "+30% Falso • Buz izi", 160, Color.parseColor("#A5F3FC"), Color.parseColor("#0284C7"), Color.WHITE, 1.05f, 1.32f, 1.1f, "ice"),
        BootItem("fire", "Alev Yırtıcı", "+25% Güç • Ateş izi", 250, Color.parseColor("#FF4D00"), Color.parseColor("#1C0A00"), Color.parseColor("#FFBE0B"), 1.25f, 1.1f, 1.2f, "fire"),
        BootItem("gold", "Altın Kral", "2x Altın • Yıldız izi", 400, Color.parseColor("#FFD166"), Color.parseColor("#78350F"), Color.WHITE, 1.2f, 1.25f, 2.0f, "gold")
    )

    private val balls = listOf(
        BallItem("classic_ball", "Klasik Yıldız", "Standart maç topu", 0, Color.WHITE, Color.parseColor("#1E293B")),
        BallItem("cyber_ball", "Siber Neon", "AMOLED parlak yeşil", 80, Color.parseColor("#090D16"), Color.parseColor("#00F5A0")),
        BallItem("cute_paw", "Sevimli Pati", "Pati & kalp partikülleri!", 150, Color.parseColor("#FFE4E6"), Color.parseColor("#FB7185"), true),
        BallItem("lava_ball", "Magma Çekirdek", "Kızgın lav topu", 230, Color.parseColor("#290D05"), Color.parseColor("#FF6B00")),
        BallItem("champ_gold", "Şampiyon Altın", "Efsanevi altın top", 350, Color.parseColor("#FEF08A"), Color.parseColor("#D97706"))
    )

    private val diffs = listOf(
        DiffConfig("easy", "ÇAYLAK", 0.36f, 0.78f, 0.18f, 10, Color.parseColor("#4ADE80")),
        DiffConfig("normal", "ORTA", 0.54f, 0.92f, 0.36f, 15, Color.parseColor("#38BDF8")),
        DiffConfig("pro", "PRO", 0.74f, 1.04f, 0.55f, 25, Color.parseColor("#FBBF24")),
        DiffConfig("legend", "EFSANE", 0.92f, 1.15f, 0.74f, 40, Color.parseColor("#FB7185"))
    )

    private val teamPresets = listOf(
        TeamPreset("red", "KIRMIZI TAKIM", "KRM", Color.parseColor("#EF4444"), Color.WHITE),
        TeamPreset("blue", "MAVİ TAKIM", "MAV", Color.parseColor("#3B82F6"), Color.WHITE),
        TeamPreset("green", "YEŞİL TAKIM", "YŞL", Color.parseColor("#10B981"), Color.parseColor("#064E3B")),
        TeamPreset("orange", "TURUNCU TAKIM", "TRN", Color.parseColor("#F97316"), Color.parseColor("#1E293B")),
        TeamPreset("purple", "MOR TAKIM", "MOR", Color.parseColor("#A855F7"), Color.WHITE),
        TeamPreset("white", "BEYAZ TAKIM", "BYZ", Color.parseColor("#F8FAFC"), Color.parseColor("#0F172A"))
    )

    // Logical 466x466 Watch Geometry
    private val W = 466f
    private val H = 466f
    private val CX = 233f
    private val CY = 233f
    private val goalL = 109f
    private val goalR = 357f
    private val goalT = 134f
    private val goalB = 238f
    private val spotX = 233f
    private val spotY = 366f

    // Game & Mode State
    private var gameMode = "SOLO" // SOLO, VERSUS
    private var state = "AIMING"  // AIMING, CHARGING, SHOOTING, RESULT
    private var modal = "NONE"    // NONE, SHOP, SETTINGS, TEAM_PICK, MATCH_OVER, CONFIRM_RESET
    private var shopTab = "BOOTS"
    private var shopScrollIndex = 0

    // 2-Player FIFA Shootout State
    private var pickStep = 1 // 1 = Team 1 picking, 2 = Team 2 picking
    private var team1 = teamPresets[0]
    private var team2 = teamPresets[1]
    private var activeShooter = 1 // 1 or 2
    private val t1History = mutableListOf<Boolean>()
    private val t2History = mutableListOf<Boolean>()
    private var winnerText = ""
    private var winnerSub = ""
    private var winnerColor = Color.parseColor("#00F5A0")

    // Aim & Physics
    private var aimX = CX - 52f
    private var aimY = goalT + 38f
    private var dragStartX = 0f
    private var dragStartY = 0f
    private var curl = 0f
    private var power = 0f
    private var powerDir = 1f

    private var ballX = spotX
    private var ballY = spotY
    private var ballR = 17f
    private var ballSpin = 0f
    private var shotT = 0f
    private var shotDur = 0.55f
    private var targetX = CX
    private var targetY = goalT + 45f
    private var curvePx = 0f
    private var rebVx = 0f
    private var rebVy = 0f
    private var hasRebound = false
    private val ballTrail = mutableListOf<Pair<Float, Float>>()

    private var keeperX = CX
    private var keeperY = goalB - 6f
    private var keeperStartX = CX
    private var keeperTargetX = CX
    private var keeperTargetY = goalB - 6f
    private var keeperDiveDir = 0
    private var keeperDiveProg = 0f
    private var idlePhase = 0f

    private var netRipple = 0f
    private var netRipX = CX
    private var netRipY = goalT + 50f
    private var shakeMag = 0f
    private var flashAlpha = 0f
    private var flashColor = Color.WHITE
    private var bannerText = ""
    private var bannerSub = ""
    private var bannerColor = Color.parseColor("#00F5A0")
    private var bannerAlpha = 0f
    private var resultTimer = 0f

    private val particles = mutableListOf<Particle>()
    private val crowd = List(84) { i ->
        val row = i / 28
        val colIdx = i % 28
        val a = PI.toFloat() + (colIdx / 27f) * PI.toFloat()
        val d = 166f + row * 13f
        val cols = intArrayOf(
            Color.parseColor("#EF4444"),
            Color.parseColor("#38BDF8"),
            Color.parseColor("#FBBF24"),
            Color.parseColor("#A855F7"),
            Color.parseColor("#10B981"),
            Color.WHITE
        )
        Triple(CX + cos(a) * d, CY + 14f + sin(a) * (d * 0.72f), cols[(i + row) % 6])
    }

    // Touch Hit Rects (466x466)
    private val btnModeRect = RectF(94f, 404f, 198f, 442f)
    private val btnShopRect = RectF(204f, 404f, 292f, 442f)
    private val btnSetRect = RectF(298f, 404f, 372f, 442f)

    private val btnCloseRect = RectF(153f, 402f, 313f, 438f)
    private val tabBootsRect = RectF(115f, 84f, 228f, 114f)
    private val tabBallsRect = RectF(238f, 84f, 351f, 114f)
    private val btnPrevRect = RectF(78f, 230f, 114f, 280f)
    private val btnNextRect = RectF(352f, 230f, 388f, 280f)
    private val cardActionRects = listOf(
        RectF(275f, 132f, 348f, 166f),
        RectF(275f, 198f, 348f, 232f),
        RectF(275f, 264f, 348f, 298f)
    )
    private val diffRects = listOf(
        RectF(96f, 128f, 162f, 162f),
        RectF(166f, 128f, 232f, 162f),
        RectF(236f, 128f, 302f, 162f),
        RectF(306f, 128f, 372f, 162f)
    )
    private val toggleSoundRect = RectF(96f, 182f, 370f, 224f)
    private val toggleVibeRect = RectF(96f, 234f, 370f, 276f)
    private val toggleGuideRect = RectF(96f, 286f, 370f, 328f)
    private val resetRect = RectF(135f, 342f, 331f, 378f)

    // Confirm Reset Rects
    private val confirmYesRect = RectF(112f, 250f, 224f, 292f)
    private val confirmNoRect = RectF(242f, 250f, 354f, 292f)

    // Team Picker Rects (6 teams in 2x3 grid)
    private val teamGridRects = List(6) { idx ->
        val col = idx % 2
        val row = idx / 2
        val l = 98f + col * 138f
        val t = 136f + row * 72f
        RectF(l, t, l + 132f, t + 60f)
    }

    // Match Over Rects
    private val rematchRect = RectF(108f, 288f, 228f, 330f)
    private val soloBackRect = RectF(238f, 288f, 358f, 330f)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var lastFrameNs = System.nanoTime()

    private fun currentBoot() = boots.find { it.id == equippedBootId } ?: boots[0]
    private fun currentBall() = balls.find { it.id == equippedBallId } ?: balls[0]
    private fun currentDiff() = diffs.find { it.key == diffKey } ?: diffs[1]

    private fun saveProgress() {
        prefs.edit()
            .putInt("coins", coins)
            .putInt("goals", goals)
            .putInt("streak", streak)
            .putString("eq_boot", equippedBootId)
            .putString("eq_ball", equippedBallId)
            .putStringSet("own_boots", ownedBoots)
            .putStringSet("own_balls", ownedBalls)
            .putString("diff", diffKey)
            .putBoolean("sound", soundOn)
            .putBoolean("vibe", vibeOn)
            .putBoolean("guide", guideOn)
            .apply()
    }

    private fun buzz(ms: Long) {
        if (!vibeOn) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(ms)
            }
        } catch (_: Exception) {
        }
    }

    private fun startVersusPicker() {
        pickStep = 1
        modal = "TEAM_PICK"
        soundEngine.play("ui", soundOn)
    }

    private fun beginVersusMatch() {
        gameMode = "VERSUS"
        t1History.clear()
        t2History.clear()
        activeShooter = 1
        resetBallAndKeeper()
        modal = "NONE"
        soundEngine.play("whistle", soundOn)
        showBanner("SIRA: ${team1.name}", "1. Penaltı • Saati ver!", team1.primary)
    }

    private fun resetBallAndKeeper() {
        state = "AIMING"
        ballX = spotX
        ballY = spotY
        ballR = 17f
        ballSpin = 0f
        ballTrail.clear()
        hasRebound = false
        keeperX = CX
        keeperY = goalB - 6f
        keeperDiveDir = 0
        keeperDiveProg = 0f
        curl = 0f
        power = 0f
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val scale = min(width, height) / W
        val offX = (width - W * scale) / 2f
        val offY = (height - H * scale) / 2f
        val x = (event.x - offX) / scale
        val y = (event.y - offY) / scale

        if (modal != "NONE") {
            if (event.action == MotionEvent.ACTION_DOWN) handleModalTouch(x, y)
            return true
        }

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                if (btnModeRect.contains(x, y)) {
                    if (gameMode == "SOLO") {
                        startVersusPicker()
                    } else {
                        gameMode = "SOLO"
                        resetBallAndKeeper()
                        soundEngine.play("ui", soundOn)
                        showBanner("TEK KİŞİLİK MOD", "Altın ve seri kas!", Color.parseColor("#00F5A0"))
                    }
                    return true
                }
                if (btnShopRect.contains(x, y)) {
                    modal = "SHOP"
                    shopScrollIndex = 0
                    soundEngine.play("ui", soundOn)
                    return true
                }
                if (btnSetRect.contains(x, y)) {
                    modal = "SETTINGS"
                    soundEngine.play("ui", soundOn)
                    return true
                }
                if (state == "AIMING" && y < 395f) {
                    aimX = x.coerceIn(goalL - 32f, goalR + 32f)
                    aimY = y.coerceIn(goalT - 26f, goalB - 6f)
                    dragStartX = x
                    dragStartY = y
                    curl = 0f
                    power = 0.12f
                    powerDir = 1f
                    state = "CHARGING"
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (state == "CHARGING") {
                    val dx = x - dragStartX
                    val cMult = if (gameMode == "VERSUS") 1.05f else currentBoot().curlMult
                    curl = (dx / 72f).coerceIn(-1f, 1f) * cMult
                    val dy = (y - dragStartY) * 0.06f
                    aimY = (aimY + dy).coerceIn(goalT - 24f, goalB - 6f)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (state == "CHARGING") executeShot()
            }
        }
        return true
    }

    private fun handleModalTouch(x: Float, y: Float) {
        if (modal == "CONFIRM_RESET") {
            if (confirmYesRect.contains(x, y)) {
                coins = 150
                goals = 0
                streak = 0
                equippedBootId = "classic"
                equippedBallId = "classic_ball"
                ownedBoots.clear(); ownedBoots.add("classic")
                ownedBalls.clear(); ownedBalls.add("classic_ball")
                saveProgress()
                soundEngine.play("post", soundOn)
                buzz(50)
                modal = "SETTINGS"
            } else if (confirmNoRect.contains(x, y)) {
                soundEngine.play("ui", soundOn)
                modal = "SETTINGS"
            }
            return
        }

        if (modal == "TEAM_PICK") {
            if (btnCloseRect.contains(x, y)) {
                modal = "NONE"
                soundEngine.play("ui", soundOn)
                return
            }
            teamGridRects.forEachIndexed { idx, r ->
                if (r.contains(x, y)) {
                    val chosen = teamPresets[idx]
                    if (pickStep == 1) {
                        team1 = chosen
                        pickStep = 2
                        soundEngine.play("ui", soundOn)
                        buzz(25)
                    } else {
                        if (chosen.id == team1.id) {
                            buzz(40)
                            return
                        }
                        team2 = chosen
                        beginVersusMatch()
                    }
                    return
                }
            }
            return
        }

        if (modal == "MATCH_OVER") {
            if (rematchRect.contains(x, y)) {
                startVersusPicker()
                return
            }
            if (soloBackRect.contains(x, y)) {
                gameMode = "SOLO"
                modal = "NONE"
                resetBallAndKeeper()
                soundEngine.play("ui", soundOn)
                return
            }
            return
        }

        if (btnCloseRect.contains(x, y)) {
            modal = "NONE"
            soundEngine.play("ui", soundOn)
            return
        }

        if (modal == "SHOP") {
            if (tabBootsRect.contains(x, y)) {
                shopTab = "BOOTS"; shopScrollIndex = 0; soundEngine.play("ui", soundOn); return
            }
            if (tabBallsRect.contains(x, y)) {
                shopTab = "BALLS"; shopScrollIndex = 0; soundEngine.play("ui", soundOn); return
            }
            val total = if (shopTab == "BOOTS") boots.size else balls.size
            if (btnPrevRect.contains(x, y) && shopScrollIndex > 0) {
                shopScrollIndex--; soundEngine.play("ui", soundOn); return
            }
            if (btnNextRect.contains(x, y) && shopScrollIndex + 3 < total) {
                shopScrollIndex++; soundEngine.play("ui", soundOn); return
            }
            for (i in 0 until 3) {
                val idx = shopScrollIndex + i
                if (idx < total && cardActionRects[i].contains(x, y)) {
                    if (shopTab == "BOOTS") {
                        val b = boots[idx]
                        if (ownedBoots.contains(b.id)) {
                            equippedBootId = b.id; soundEngine.play("ui", soundOn)
                        } else if (coins >= b.price) {
                            coins -= b.price; ownedBoots.add(b.id); equippedBootId = b.id
                            soundEngine.play("whistle", soundOn); buzz(35)
                        }
                    } else {
                        val bl = balls[idx]
                        if (ownedBalls.contains(bl.id)) {
                            equippedBallId = bl.id; soundEngine.play("ui", soundOn)
                        } else if (coins >= bl.price) {
                            coins -= bl.price; ownedBalls.add(bl.id); equippedBallId = bl.id
                            soundEngine.play("whistle", soundOn); buzz(35)
                        }
                    }
                    saveProgress()
                    return
                }
            }
        } else if (modal == "SETTINGS") {
            if (gameMode == "SOLO") {
                diffs.forEachIndexed { idx, d ->
                    if (diffRects[idx].contains(x, y)) {
                        diffKey = d.key
                        soundEngine.play("ui", soundOn)
                        saveProgress()
                        return
                    }
                }
            }
            if (toggleSoundRect.contains(x, y)) {
                soundOn = !soundOn
                if (soundOn) soundEngine.play("ui", true)
                saveProgress()
                return
            }
            if (toggleVibeRect.contains(x, y)) {
                vibeOn = !vibeOn
                if (vibeOn) buzz(30)
                saveProgress()
                return
            }
            if (toggleGuideRect.contains(x, y)) {
                guideOn = !guideOn
                soundEngine.play("ui", soundOn)
                saveProgress()
                return
            }
            if (resetRect.contains(x, y)) {
                soundEngine.play("ui", soundOn)
                modal = "CONFIRM_RESET"
            }
        }
    }

    private fun executeShot() {
        state = "SHOOTING"
        val boot = currentBoot()
        val overLift = if (power > 0.87f) (power - 0.87f) * 250f else 0f

        targetX = aimX
        targetY = aimY - overLift
        curvePx = curl * 58f
        shotT = 0f
        val pMult = if (gameMode == "VERSUS") 1.05f else boot.powerMult
        val speedMult = (0.78f + power * 0.55f) * pMult
        shotDur = max(0.32f, 0.64f / speedMult)
        hasRebound = false
        ballTrail.clear()

        soundEngine.play("kick", soundOn)
        buzz(28)
        spawnParticles(spotX, spotY + 6f, boot.particle, 18)

        // In VERSUS mode: exact 50% keeper save chance!
        val isVersus = gameMode == "VERSUS"
        val readChance = if (isVersus) 0.50f else currentDiff().readChance
        val reachMult = if (isVersus) 0.98f else currentDiff().reach

        val reads = Random.nextFloat() < readChance
        keeperDiveDir = if (reads) {
            when {
                targetX < CX - 20f -> -1
                targetX > CX + 20f -> 1
                else -> 0
            }
        } else {
            // Dive wrong way intentionally so 50% chance stays pure and fair
            when {
                targetX < CX - 20f -> listOf(0, 1).random()
                targetX > CX + 20f -> listOf(-1, 0).random()
                else -> listOf(-1, 1).random()
            }
        }

        keeperStartX = keeperX
        keeperDiveProg = 0f
        val maxDive = 88f * reachMult
        when (keeperDiveDir) {
            -1 -> {
                keeperTargetX = if (reads) targetX.coerceIn(goalL + 20f, CX - 18f) else max(goalL + 22f, CX - maxDive * 0.8f)
                keeperTargetY = if (reads) targetY.coerceIn(goalT + 26f, goalB - 14f) else goalB - 18f
            }
            1 -> {
                keeperTargetX = if (reads) targetX.coerceIn(CX + 18f, goalR - 20f) else min(goalR - 22f, CX + maxDive * 0.8f)
                keeperTargetY = if (reads) targetY.coerceIn(goalT + 26f, goalB - 14f) else goalB - 18f
            }
            else -> {
                keeperTargetX = if (reads) targetX.coerceIn(CX - 22f, CX + 22f) else CX + (Random.nextFloat() - 0.5f) * 16f
                keeperTargetY = if (reads) targetY.coerceIn(goalT + 30f, goalB - 10f) else goalB - 10f
            }
        }
    }

    private fun evaluateOutcome() {
        val boot = currentBoot()
        val reachMult = if (gameMode == "VERSUS") 0.98f else currentDiff().reach

        val hitLeft = abs(ballX - goalL) < 9.5f && ballY in (goalT - 5f)..(goalB + 4f)
        val hitRight = abs(ballX - goalR) < 9.5f && ballY in (goalT - 5f)..(goalB + 4f)
        val hitTop = abs(ballY - goalT) < 8.5f && ballX in (goalL - 5f)..(goalR + 5f)

        if (hitLeft || hitRight || hitTop) {
            soundEngine.play("post", soundOn)
            buzz(65)
            shakeMag = 10f
            flashColor = Color.parseColor("#FFBE0B"); flashAlpha = 0.28f
            spawnParticles(ballX, ballY, "spark", 24)
            hasRebound = true
            rebVx = (if (ballX < CX) 1f else -1f) * 155f
            rebVy = 165f
            recordShotResult(false, "DİREKTEN DÖNDÜ!", "Direk çınladı!")
            return
        }

        if (ballX <= goalL + 4f || ballX >= goalR - 4f || ballY <= goalT + 4f || ballY > goalB + 6f) {
            soundEngine.play("miss", soundOn)
            buzz(40)
            recordShotResult(false, if (ballY <= goalT) "ÜSTTEN AUT!" else "AUT!", "Dışarı gitti!")
            return
        }

        val gloveDist = hypot(ballX - keeperX, ballY - (keeperY - 16f))
        if (gloveDist < 26f * reachMult) {
            soundEngine.play("miss", soundOn)
            buzz(55)
            shakeMag = 6f
            spawnParticles(ballX, ballY, "spark", 20)
            hasRebound = true
            rebVx = (if (keeperDiveDir != 0) keeperDiveDir.toFloat() else 1f) * 170f
            rebVy = 140f
            recordShotResult(false, "KALECİ KURTARDI!", "Harika refleks!")
            return
        }

        // GOOOOL!
        soundEngine.play("net", soundOn)
        soundEngine.play("goal", soundOn)
        buzz(95)
        shakeMag = 9f
        flashColor = Color.parseColor("#00F5A0"); flashAlpha = 0.25f
        netRipple = 1f; netRipX = ballX; netRipY = ballY

        val isTopCorner = ballY < goalT + 32f && (ballX < goalL + 46f || ballX > goalR - 46f)
        recordShotResult(true, if (isTopCorner) "DOKSANA GOOOL!" else "GOOOOL!", "")
    }

    private fun recordShotResult(scored: Boolean, title: String, fallbackSub: String) {
        if (gameMode == "SOLO") {
            if (scored) {
                val boot = currentBoot()
                val diff = currentDiff()
                val isTopCorner = ballY < goalT + 32f && (ballX < goalL + 46f || ballX > goalR - 46f)
                val baseGold = diff.reward + (if (isTopCorner) 10 else 0) + min(streak * 2, 20)
                val earned = (baseGold * boot.coinMult).roundToInt()
                goals++
                streak++
                coins += earned
                saveProgress()
                spawnParticles(ballX, ballY, "confetti", 36)
                spawnParticles(ballX, ballY, boot.particle, 20)
                showBanner(title, "+$earned Altın", Color.parseColor("#00F5A0"))
            } else {
                streak = 0
                saveProgress()
                showBanner(title, fallbackSub, Color.parseColor("#FF3B5C"))
            }
            state = "RESULT"
            resultTimer = 1.55f
        } else {
            // 2-Player FIFA Shootout Logic
            val shooterTeam = if (activeShooter == 1) team1 else team2
            if (activeShooter == 1) t1History.add(scored) else t2History.add(scored)

            if (scored) {
                spawnParticles(ballX, ballY, "confetti", 38)
                showBanner("${shooterTeam.shortName}: $title", "Skor: ${t1History.count { it }} - ${t2History.count { it }}", shooterTeam.primary)
            } else {
                showBanner("${shooterTeam.shortName}: $title", "Skor: ${t1History.count { it }} - ${t2History.count { it }}", Color.parseColor("#94A3B8"))
            }
            state = "RESULT"
            resultTimer = 1.65f
        }
    }

    private fun advanceVersusTurn() {
        val s1 = t1History.count { it }
        val s2 = t2History.count { it }
        val k1 = t1History.size
        val k2 = t2History.size

        // Check FIFA Regulation 5-kick & Sudden Death Win Conditions
        if (k1 <= 5 && k2 <= 5) {
            val rem1 = 5 - k1
            val rem2 = 5 - k2
            if (s1 > s2 + rem2) {
                finishVersusMatch(team1, "$s1 - $s2 Kazandı!")
                return
            }
            if (s2 > s1 + rem1) {
                finishVersusMatch(team2, "$s2 - $s1 Kazandı!")
                return
            }
            if (k1 == 5 && k2 == 5 && s1 != s2) {
                val win = if (s1 > s2) team1 else team2
                finishVersusMatch(win, "$s1 - $s2 Kazandı!")
                return
            }
        } else {
            // Sudden Death (after 5 kicks each, both teams must have taken equal kicks)
            if (k1 == k2 && s1 != s2) {
                val win = if (s1 > s2) team1 else team2
                finishVersusMatch(win, "Seri Penaltılar: $s1 - $s2")
                return
            }
        }

        // Switch Shooter
        activeShooter = if (activeShooter == 1) 2 else 1
        val nextTeam = if (activeShooter == 1) team1 else team2
        val roundNum = if (activeShooter == 1) k1 + 1 else k2 + 1
        val roundLabel = if (roundNum > 5) "Uzatma Penaltısı #$roundNum" else "$roundNum. Penaltı"
        resetBallAndKeeper()
        soundEngine.play("whistle", soundOn)
        showBanner("SIRA: ${nextTeam.name}", "$roundLabel • Saati ver!", nextTeam.primary)
    }

    private fun finishVersusMatch(winner: TeamPreset, sub: String) {
        winnerText = "${winner.name} ŞAMPİYON!"
        winnerSub = sub
        winnerColor = winner.primary
        modal = "MATCH_OVER"
        soundEngine.play("whistle", soundOn)
        soundEngine.play("goal", soundOn)
        buzz(120)
        spawnParticles(CX, CY, "confetti", 50)
    }

    private fun showBanner(t: String, s: String, c: Int) {
        bannerText = t; bannerSub = s; bannerColor = c; bannerAlpha = 1f
    }

    private fun spawnParticles(x: Float, y: Float, type: String, count: Int) {
        repeat(count) { i ->
            val a = Random.nextFloat() * PI.toFloat() * 2f
            val sp = 35f + Random.nextFloat() * 145f
            val col = when (type) {
                "grass" -> if (i % 2 == 0) Color.parseColor("#22C55E") else Color.parseColor("#86EFAC")
                "spark" -> if (i % 2 == 0) Color.parseColor("#00D9F5") else Color.parseColor("#FEF08A")
                "fire" -> if (i % 2 == 0) Color.parseColor("#FF4D00") else Color.parseColor("#FFBE0B")
                "ice" -> if (i % 2 == 0) Color.parseColor("#A5F3FC") else Color.WHITE
                "gold" -> Color.parseColor("#FFD166")
                "heart" -> Color.parseColor("#FB7185")
                else -> intArrayOf(
                    Color.parseColor("#00F5A0"),
                    Color.parseColor("#00D9F5"),
                    Color.parseColor("#FFBE0B"),
                    Color.parseColor("#FF3B5C")
                )[i % 4]
            }
            particles.add(
                Particle(
                    x, y, cos(a) * sp, sin(a) * sp,
                    1f, 1.15f + Random.nextFloat() * 0.8f, col,
                    if (type == "heart") 5f else 3.6f,
                    type == "heart"
                )
            )
        }
    }

    private fun update(dt: Float) {
        idlePhase += dt * 5.2f

        if (state == "CHARGING") {
            power += powerDir * dt * 1.35f
            if (power >= 1f) { power = 1f; powerDir = -1f }
            if (power <= 0.1f) { power = 0.1f; powerDir = 1f }
        } else if (state == "SHOOTING") {
            shotT += dt / shotDur
            val t = min(1f, shotT)
            val ctrlX = (spotX + targetX) / 2f - curvePx * 1.65f
            val ctrlY = (spotY + targetY) / 2f - 28f
            val inv = 1f - t
            ballX = inv * inv * spotX + 2f * inv * t * ctrlX + t * t * targetX
            ballY = inv * inv * spotY + 2f * inv * t * ctrlY + t * t * targetY
            ballR = 17f - t * 8.2f
            ballSpin += (12f + abs(curl) * 18f) * dt

            ballTrail.add(Pair(ballX, ballY))
            if (ballTrail.size > 9) ballTrail.removeAt(0)

            if (Random.nextFloat() < 0.85f) {
                val pType = if (currentBall().isPaw) "heart" else currentBoot().particle
                spawnParticles(ballX, ballY, pType, 1)
            }

            val react = if (gameMode == "VERSUS") 0.65f else currentDiff().react
            keeperDiveProg = min(1f, t * (0.85f + react * 0.45f))
            val ease = 1f - (1f - keeperDiveProg).pow(3)
            keeperX = keeperStartX + (keeperTargetX - keeperStartX) * ease
            keeperY = (goalB - 6f) + (keeperTargetY - (goalB - 6f)) * ease

            if (t >= 1f) evaluateOutcome()
        } else if (state == "RESULT") {
            resultTimer -= dt
            if (hasRebound) {
                ballX += rebVx * dt
                ballY += rebVy * dt
                rebVy += 260f * dt
            }
            if (resultTimer <= 0f) {
                if (gameMode == "VERSUS") {
                    advanceVersusTurn()
                } else {
                    resetBallAndKeeper()
                }
            }
        }

        if (netRipple > 0f) netRipple = max(0f, netRipple - dt * 1.8f)
        if (shakeMag > 0f) shakeMag = max(0f, shakeMag - dt * 28f)
        if (flashAlpha > 0f) flashAlpha = max(0f, flashAlpha - dt * 1.4f)
        if (bannerAlpha > 0f && state != "RESULT") bannerAlpha = max(0f, bannerAlpha - dt * 0.9f)

        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy += 85f * dt
            p.life -= p.decay * dt
            if (p.life <= 0f) it.remove()
        }
    }

    override fun onDraw(canvas: Canvas) {
        val now = System.nanoTime()
        val dt = min(0.05f, (now - lastFrameNs) / 1_000_000_000f)
        lastFrameNs = now
        update(dt)

        canvas.drawColor(Color.BLACK)
        val scale = min(width, height) / W
        val offX = (width - W * scale) / 2f
        val offY = (height - H * scale) / 2f

        canvas.save()
        canvas.translate(offX, offY)
        canvas.scale(scale, scale)

        val clipPath = Path().apply { addCircle(CX, CY, 231f, Path.Direction.CW) }
        canvas.clipPath(clipPath)

        if (shakeMag > 0f) {
            canvas.translate((Random.nextFloat() - 0.5f) * shakeMag, (Random.nextFloat() - 0.5f) * shakeMag)
        }

        drawStadium(canvas)
        drawGoal(canvas)
        drawKeeper(canvas)
        drawAimAndGuide(canvas)
        drawBallAndBoot(canvas)
        drawParticlesAndBanner(canvas)
        drawHUD(canvas)

        if (flashAlpha > 0.01f) {
            paint.color = flashColor
            paint.alpha = (flashAlpha * 255).toInt()
            canvas.drawRect(0f, 0f, W, H, paint)
            paint.alpha = 255
        }

        when (modal) {
            "SHOP" -> drawShopModal(canvas)
            "SETTINGS" -> drawSettingsModal(canvas)
            "TEAM_PICK" -> drawTeamPickModal(canvas)
            "MATCH_OVER" -> drawMatchOverModal(canvas)
            "CONFIRM_RESET" -> drawConfirmResetModal(canvas)
        }

        canvas.restore()
        postInvalidateOnAnimation()
    }

    private fun drawStadium(c: Canvas) {
        // Rich Night Sky Gradient
        paint.shader = RadialGradient(CX, 95f, 260f, Color.parseColor("#173463"), Color.parseColor("#030712"), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W, H, paint)
        paint.shader = null

        // Stadium Floodlight Beams
        paint.color = Color.argb(22, 186, 230, 253)
        val beamL = Path().apply { moveTo(75f, 85f); lineTo(165f, goalB); lineTo(255f, goalB); close() }
        val beamR = Path().apply { moveTo(W - 75f, 85f); lineTo(W - 165f, goalB); lineTo(W - 255f, goalB); close() }
        c.drawPath(beamL, paint)
        c.drawPath(beamR, paint)

        // Floodlight Towers
        paint.color = Color.parseColor("#E0F2FE")
        c.drawCircle(75f, 85f, 5f, paint)
        c.drawCircle(W - 75f, 85f, 5f, paint)

        // Stadium Upper Roof Rim
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 5f
        paint.color = Color.argb(90, 56, 189, 248)
        c.drawArc(42f, 58f, W - 42f, 260f, 185f, 170f, false, paint)
        paint.style = Paint.Style.FILL

        // Animated Crowd + Waving Scarves
        val isGoalCeleb = state == "RESULT" && bannerColor != Color.parseColor("#FF3B5C") && bannerColor != Color.parseColor("#94A3B8")
        val jump = if (isGoalCeleb) 6.5f else 1.4f
        crowd.forEachIndexed { i, (fx, fy, col) ->
            val bob = sin(idlePhase * 1.6f + i * 0.7f) * jump
            paint.color = col
            paint.alpha = 200
            c.drawCircle(fx, fy + bob, 2.5f, paint)
            if (i % 4 == 0) {
                paint.strokeWidth = 2f
                val wave = cos(idlePhase * 2.2f + i) * 4f
                c.drawLine(fx - 4f, fy + bob - 4f + wave, fx + 4f, fy + bob - 4f - wave, paint)
            }
        }
        paint.alpha = 255

        // Glowing Advertising Boards
        val top = goalB - 4f
        paint.color = Color.parseColor("#0F172A")
        c.drawRect(36f, top - 9f, W - 36f, top, paint)
        paint.color = if (gameMode == "VERSUS") (if (activeShooter == 1) team1.primary else team2.primary) else Color.parseColor("#00F5A0")
        c.drawRect(44f, top - 6f, W - 44f, top - 3f, paint)

        // Pitch Grass Stripes
        paint.shader = LinearGradient(0f, top, 0f, H, Color.parseColor("#115E3B"), Color.parseColor("#093620"), Shader.TileMode.CLAMP)
        c.drawRect(0f, top, W, H, paint)
        paint.shader = null

        paint.color = Color.argb(15, 255, 255, 255)
        for (i in 0..5 step 2) c.drawRect(0f, top + i * 38f, W, top + (i + 1) * 38f, paint)

        // Penalty Box & D-Arc
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.5f
        paint.color = Color.argb(155, 255, 255, 255)
        c.drawLine(40f, top + 2f, W - 40f, top + 2f, paint)
        val boxPath = Path().apply {
            moveTo(74f, top + 2f); lineTo(26f, 354f); lineTo(W - 26f, 354f); lineTo(W - 74f, top + 2f)
        }
        c.drawPath(boxPath, paint)
        c.drawArc(CX - 54f, 326f, CX + 54f, 382f, 180f, 180f, false, paint)
        paint.style = Paint.Style.FILL

        // Penalty Spot
        paint.color = Color.argb(225, 255, 255, 255)
        c.drawOval(spotX - 9f, spotY + 4f, spotX + 9f, spotY + 12f, paint)
    }

    private fun drawGoal(c: Canvas) {
        paint.color = Color.argb(105, 0, 0, 0)
        c.drawRect(goalL, goalT, goalR, goalB, paint)

        // Dynamic Ripple Net
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.25f
        paint.color = Color.argb(85, 226, 232, 240)
        val gw = goalR - goalL
        val gh = goalB - goalT
        for (col in 0..16) {
            val baseX = goalL + (gw / 16f) * col
            val dist = abs(baseX - netRipX)
            val wave = if (netRipple > 0f && dist < 70f) sin(netRipple * 14f) * (1f - dist / 70f) * 8f * netRipple else 0f
            c.drawLine(baseX + wave, goalT, baseX, goalB, paint)
        }
        for (row in 0..8) {
            val baseY = goalT + (gh / 8f) * row
            val dist = abs(baseY - netRipY)
            val wave = if (netRipple > 0f && dist < 55f) sin(netRipple * 14f) * (1f - dist / 55f) * 6f * netRipple else 0f
            c.drawLine(goalL, baseY + wave, goalR, baseY + wave, paint)
        }

        // Goal Frame Posts
        paint.strokeWidth = 7.5f
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = Color.WHITE
        val goalPath = Path().apply {
            moveTo(goalL, goalB); lineTo(goalL, goalT); lineTo(goalR, goalT); lineTo(goalR, goalB)
        }
        c.drawPath(goalPath, paint)
        paint.style = Paint.Style.FILL
    }

    private fun drawKeeper(c: Canvas) {
        c.save()
        val bounce = if (keeperDiveDir == 0) abs(sin(idlePhase)) * 4f else 0f
        val ky = keeperY - bounce

        paint.color = Color.argb(115, 0, 0, 0)
        c.drawOval(keeperX - 18f, goalB - 7f, keeperX + 18f, goalB + 3f, paint)

        c.translate(keeperX, ky - 22f)
        c.rotate(keeperDiveDir * keeperDiveProg * 68f)

        paint.strokeWidth = 5f
        paint.color = Color.parseColor("#0F172A")
        c.drawLine(-5f, 8f, -7f, 21f, paint)
        c.drawLine(5f, 8f, 7f, 21f, paint)

        val jCol = if (gameMode == "VERSUS") Color.parseColor("#FACC15") else currentDiff().color
        paint.color = jCol
        c.drawRoundRect(-10f, -10f, 10f, 10f, 5f, 5f, paint)

        paint.color = Color.parseColor("#FDE68A")
        c.drawCircle(0f, -16f, 6.5f, paint)

        val spread = if (keeperDiveDir != 0) 22f else 16f + sin(idlePhase) * 2.2f
        val armY = if (keeperDiveDir != 0) -14f else -4f
        paint.strokeWidth = 4.5f
        paint.color = jCol
        c.drawLine(-9f, -6f, -spread, armY, paint)
        c.drawLine(9f, -6f, spread, armY, paint)

        paint.color = Color.parseColor("#00F5A0")
        c.drawCircle(-spread, armY, 5.4f, paint)
        c.drawCircle(spread, armY, 5.4f, paint)
        c.restore()
    }

    private fun drawAimAndGuide(c: Canvas) {
        if (state != "AIMING" && state != "CHARGING") return

        if (guideOn) {
            val ctrlX = (spotX + aimX) / 2f - (curl * 58f) * 1.65f
            val ctrlY = (spotY + aimY) / 2f - 28f
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.4f
            paint.color = if (state == "CHARGING") Color.parseColor("#FFBE0B") else Color.argb(155, 0, 245, 160)
            paint.pathEffect = DashPathEffect(floatArrayOf(5f, 7f), 0f)
            val path = Path().apply { moveTo(spotX, spotY); quadTo(ctrlX, ctrlY, aimX, aimY) }
            c.drawPath(path, paint)
            paint.pathEffect = null
            paint.style = Paint.Style.FILL
        }

        val ringCol = when {
            state != "CHARGING" -> if (gameMode == "VERSUS") (if (activeShooter == 1) team1.primary else team2.primary) else Color.parseColor("#00F5A0")
            power > 0.87f -> Color.parseColor("#FF3B5C")
            power > 0.6f -> Color.parseColor("#FFBE0B")
            else -> Color.parseColor("#00F5A0")
        }
        val rad = (if (state == "CHARGING") 16f - power * 5f else 14f) * (1f + sin(idlePhase * 1.8f) * 0.12f)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.6f
        paint.color = ringCol
        c.drawCircle(aimX, aimY, rad, paint)
        paint.style = Paint.Style.FILL
        c.drawCircle(aimX, aimY, 3f, paint)

        if (state == "CHARGING") {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 5f
            paint.color = Color.argb(45, 255, 255, 255)
            c.drawArc(spotX - 29f, spotY - 29f, spotX + 29f, spotY + 29f, 144f, 252f, false, paint)
            paint.color = ringCol
            c.drawArc(spotX - 29f, spotY - 29f, spotX + 29f, spotY + 29f, 144f, 252f * power, false, paint)
            paint.style = Paint.Style.FILL
        }
    }

    private fun drawBallAndBoot(c: Canvas) {
        val skin = currentBall()
        val boot = currentBoot()

        // Motion Trail
        if (state == "SHOOTING" && ballTrail.size > 1) {
            ballTrail.forEachIndexed { idx, (tx, ty) ->
                val ratio = (idx + 1f) / ballTrail.size
                paint.color = if (gameMode == "VERSUS") (if (activeShooter == 1) team1.primary else team2.primary) else boot.lace
                paint.alpha = (ratio * 95).toInt()
                c.drawCircle(tx, ty, ballR * ratio * 0.85f, paint)
            }
            paint.alpha = 255
        }

        paint.color = Color.argb(115, 0, 0, 0)
        c.drawOval(ballX - ballR * 0.85f, ballY + ballR * 0.55f, ballX + ballR * 0.85f, ballY + ballR * 1.15f, paint)

        c.save()
        c.translate(ballX, ballY)
        c.rotate(ballSpin * 57.3f)
        paint.color = skin.baseColor
        c.drawCircle(0f, 0f, ballR, paint)

        paint.color = skin.patchColor
        if (skin.isPaw) {
            c.drawCircle(0f, 2f, ballR * 0.32f, paint)
            val s = ballR / 17f
            c.drawCircle(-5f * s, -4f * s, ballR * 0.14f, paint)
            c.drawCircle(0f, -6f * s, ballR * 0.14f, paint)
            c.drawCircle(5f * s, -4f * s, ballR * 0.14f, paint)
        } else {
            for (i in 0..4) {
                val a = (i / 5f) * PI.toFloat() * 2f
                c.drawCircle(cos(a) * ballR * 0.52f, sin(a) * ballR * 0.52f, ballR * 0.24f, paint)
            }
        }
        c.restore()

        if (state == "AIMING" || state == "CHARGING") {
            val pull = if (state == "CHARGING") power * 15f else 0f
            c.save()
            c.translate(spotX - 28f - pull * 0.5f, spotY + 10f + pull)
            c.rotate(-20f - power * 18f)
            paint.color = if (gameMode == "VERSUS") (if (activeShooter == 1) team1.primary else team2.primary) else boot.color1
            c.drawRoundRect(-14f, -7f, 14f, 6f, 6f, 6f, paint)
            paint.color = boot.color2
            c.drawRect(-13f, 4f, 12f, 7f, paint)
            paint.strokeWidth = 2.2f
            paint.color = boot.lace
            c.drawLine(-2f, -6f, 6f, -2f, paint)
            c.restore()
        }
    }

    private fun drawParticlesAndBanner(c: Canvas) {
        particles.forEach { p ->
            paint.color = p.color
            paint.alpha = (p.life.coerceIn(0f, 1f) * 255).toInt()
            if (p.isHeart) {
                c.drawCircle(p.x - 2f, p.y, p.size * 0.55f, paint)
                c.drawCircle(p.x + 2f, p.y, p.size * 0.55f, paint)
            } else {
                c.drawCircle(p.x, p.y, p.size * 0.6f, paint)
            }
        }
        paint.alpha = 255

        if (bannerAlpha > 0.02f) {
            paint.color = Color.argb(232, 6, 12, 22)
            c.drawRoundRect(CX - 122f, CY - 44f, CX + 122f, CY + 8f, 24f, 24f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.4f
            paint.color = bannerColor
            c.drawRoundRect(CX - 122f, CY - 44f, CX + 122f, CY + 8f, 24f, 24f, paint)
            paint.style = Paint.Style.FILL

            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 15.5f
            paint.typeface = Typeface.DEFAULT_BOLD
            c.drawText(bannerText, CX, CY - 21f, paint)

            paint.color = Color.parseColor("#E2E8F0")
            paint.textSize = 11.5f
            c.drawText(bannerSub, CX, CY - 3f, paint)
        }
    }

    private fun drawHUD(c: Canvas) {
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.DEFAULT_BOLD

        if (gameMode == "SOLO") {
            paint.color = Color.argb(215, 8, 13, 22)
            c.drawRoundRect(126f, 22f, 222f, 50f, 14f, 14f, paint)
            c.drawRoundRect(230f, 22f, 340f, 50f, 14f, 14f, paint)

            paint.textSize = 12f
            paint.color = Color.parseColor("#FFD166")
            c.drawText("Altın: $coins", 174f, 41f, paint)

            paint.color = Color.parseColor("#00F5A0")
            c.drawText("Gol: $goals (S:$streak)", 285f, 41f, paint)

            val d = currentDiff()
            paint.textSize = 10.5f
            paint.color = d.color
            c.drawText("ZORLUK: ${d.label}", CX, 66f, paint)
        } else {
            // 2-Player FIFA Scoreboard HUD
            val s1 = t1History.count { it }
            val s2 = t2History.count { it }
            paint.color = Color.argb(228, 8, 13, 22)
            c.drawRoundRect(114f, 20f, 352f, 54f, 16f, 16f, paint)

            // Team 1 Badge & Score
            paint.color = team1.primary
            c.drawCircle(134f, 37f, 8f, paint)
            paint.textSize = 12f
            paint.color = Color.WHITE
            c.drawText("${team1.shortName} $s1 - $s2 ${team2.shortName}", CX, 41f, paint)

            // Team 2 Badge
            paint.color = team2.primary
            c.drawCircle(332f, 37f, 8f, paint)

            // 5-Shot Penalty Dots for Both Teams
            drawPenaltyDots(c, t1History, 152f, 64f)
            drawPenaltyDots(c, t2History, 262f, 64f)

            val activeT = if (activeShooter == 1) team1 else team2
            paint.textSize = 10.5f
            paint.color = activeT.primary
            c.drawText("SIRA: ${activeT.name}", CX, 80f, paint)
        }

        if (state == "AIMING" || state == "CHARGING") {
            paint.color = Color.argb(200, 5, 10, 18)
            c.drawRoundRect(104f, 372f, 362f, 396f, 12f, 12f, paint)
            paint.color = Color.parseColor("#E2E8F0")
            paint.textSize = 10.5f
            val tip = if (state == "CHARGING") "Güç doluyor! Bırakınca vurur" else "Kaleye dokun & basılı tutup şut çek!"
            c.drawText(tip, CX, 388f, paint)
        }

        // Bottom 3 Buttons: Mode | Shop | Settings
        drawBottomBtn(c, btnModeRect, if (gameMode == "SOLO") "2K Maç" else "Tek Mod", Color.parseColor("#00F5A0"))
        drawBottomBtn(c, btnShopRect, "Mağaza", Color.parseColor("#FFD166"))
        drawBottomBtn(c, btnSetRect, "Ayarlar", Color.parseColor("#38BDF8"))
    }

    private fun drawPenaltyDots(c: Canvas, hist: List<Boolean>, startX: Float, y: Float) {
        val showCount = max(5, hist.size)
        val offset = max(0, showCount - 5)
        for (i in 0 until 5) {
            val idx = offset + i
            paint.color = when {
                idx >= hist.size -> Color.argb(90, 148, 163, 184)
                hist[idx] -> Color.parseColor("#22C55E")
                else -> Color.parseColor("#EF4444")
            }
            c.drawCircle(startX + i * 13f, y, 4.2f, paint)
        }
    }

    private fun drawBottomBtn(c: Canvas, r: RectF, text: String, accent: Int) {
        paint.color = Color.parseColor("#111A2E")
        c.drawRoundRect(r, 19f, 19f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.6f
        paint.color = accent
        c.drawRoundRect(r, 19f, 19f, paint)
        paint.style = Paint.Style.FILL

        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 11.5f
        paint.color = accent
        c.drawText(text, r.centerX(), r.centerY() + 4f, paint)
    }

    private fun drawTeamPickModal(c: Canvas) {
        paint.color = Color.argb(250, 7, 11, 20)
        c.drawCircle(CX, CY, 231f, paint)

        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = 15f
        paint.color = Color.parseColor("#00F5A0")
        c.drawText("2 KİŞİLİK MÜSABAKA", CX, 68f, paint)

        paint.textSize = 12f
        paint.color = if (pickStep == 1) Color.parseColor("#FBBF24") else Color.parseColor("#38BDF8")
        val prompt = if (pickStep == 1) "1. Oyuncu Takımını Seçsin" else "2. Oyuncu Takımını Seçsin"
        c.drawText(prompt, CX, 94f, paint)

        paint.textSize = 10f
        paint.color = Color.parseColor("#94A3B8")
        c.drawText("5 Penaltı • Kaleci %50 • Uzatma Var", CX, 114f, paint)

        teamPresets.forEachIndexed { idx, t ->
            val r = teamGridRects[idx]
            val locked = (pickStep == 2 && t.id == team1.id)
            paint.color = if (locked) Color.parseColor("#1E293B") else t.primary
            paint.alpha = if (locked) 95 else 235
            c.drawRoundRect(r, 14f, 14f, paint)
            paint.alpha = 255

            paint.textSize = 11.5f
            paint.color = if (locked) Color.GRAY else t.secondary
            c.drawText(if (locked) "1. OYUNCU SEÇTİ" else t.name, r.centerX(), r.centerY() + 4f, paint)
        }

        drawCloseButton(c)
    }

    private fun drawMatchOverModal(c: Canvas) {
        paint.color = Color.argb(250, 7, 11, 20)
        c.drawCircle(CX, CY, 231f, paint)

        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = 14f
        paint.color = Color.parseColor("#FFD166")
        c.drawText("MÜSABAKA SONUCU", CX, 96f, paint)

        paint.color = winnerColor
        c.drawCircle(CX, 144f, 24f, paint)

        paint.textSize = 17f
        paint.color = Color.WHITE
        c.drawText(winnerText, CX, 198f, paint)

        paint.textSize = 13.5f
        paint.color = Color.parseColor("#00F5A0")
        c.drawText(winnerSub, CX, 224f, paint)

        // Score Summary
        paint.textSize = 11.5f
        paint.color = Color.parseColor("#94A3B8")
        c.drawText("${team1.shortName}: ${t1History.count { it }}  |  ${team2.shortName}: ${t2History.count { it }}", CX, 250f, paint)

        paint.color = Color.parseColor("#00F5A0")
        c.drawRoundRect(rematchRect, 18f, 18f, paint)
        paint.color = Color.BLACK
        paint.textSize = 12f
        c.drawText("Rövanş", rematchRect.centerX(), rematchRect.centerY() + 4f, paint)

        paint.color = Color.parseColor("#1E293B")
        c.drawRoundRect(soloBackRect, 18f, 18f, paint)
        paint.color = Color.WHITE
        c.drawText("Tek Mod", soloBackRect.centerX(), soloBackRect.centerY() + 4f, paint)
    }

    private fun drawConfirmResetModal(c: Canvas) {
        paint.color = Color.argb(252, 7, 11, 20)
        c.drawCircle(CX, CY, 231f, paint)

        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = 17f
        paint.color = Color.parseColor("#FF3B5C")
        c.drawText("EMİN MİSİN?", CX, 156f, paint)

        paint.textSize = 12f
        paint.color = Color.parseColor("#E2E8F0")
        c.drawText("Tüm altınların, gollerin ve", CX, 188f, paint)
        c.drawText("aldığın krampon/toplar silinecek!", CX, 208f, paint)

        paint.color = Color.parseColor("#EF4444")
        c.drawRoundRect(confirmYesRect, 18f, 18f, paint)
        paint.color = Color.WHITE
        paint.textSize = 12.5f
        c.drawText("Evet, Sıfırla", confirmYesRect.centerX(), confirmYesRect.centerY() + 4f, paint)

        paint.color = Color.parseColor("#1E293B")
        c.drawRoundRect(confirmNoRect, 18f, 18f, paint)
        paint.color = Color.parseColor("#00F5A0")
        c.drawText("Vazgeç", confirmNoRect.centerX(), confirmNoRect.centerY() + 4f, paint)
    }

    private fun drawShopModal(c: Canvas) {
        paint.color = Color.argb(248, 7, 11, 20)
        c.drawCircle(CX, CY, 231f, paint)

        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = 15f
        paint.color = Color.parseColor("#00F5A0")
        c.drawText("MAĞAZA  (Altın: $coins)", CX, 66f, paint)

        paint.color = if (shopTab == "BOOTS") Color.parseColor("#00F5A0") else Color.parseColor("#1E293B")
        c.drawRoundRect(tabBootsRect, 15f, 15f, paint)
        paint.color = if (shopTab == "BALLS") Color.parseColor("#00F5A0") else Color.parseColor("#1E293B")
        c.drawRoundRect(tabBallsRect, 15f, 15f, paint)

        paint.textSize = 11.5f
        paint.color = if (shopTab == "BOOTS") Color.BLACK else Color.WHITE
        c.drawText("Kramponlar", tabBootsRect.centerX(), tabBootsRect.centerY() + 4f, paint)
        paint.color = if (shopTab == "BALLS") Color.BLACK else Color.WHITE
        c.drawText("Toplar", tabBallsRect.centerX(), tabBallsRect.centerY() + 4f, paint)

        val total = if (shopTab == "BOOTS") boots.size else balls.size
        for (i in 0 until 3) {
            val idx = shopScrollIndex + i
            if (idx >= total) break
            val top = 124f + i * 66f
            val bot = top + 56f

            val name: String
            val desc: String
            val price: Int
            val isOwned: Boolean
            val isEq: Boolean
            val iconCol: Int

            if (shopTab == "BOOTS") {
                val b = boots[idx]
                name = b.name; desc = b.desc; price = b.price
                isOwned = ownedBoots.contains(b.id); isEq = equippedBootId == b.id
                iconCol = b.color1
            } else {
                val bl = balls[idx]
                name = bl.name; desc = bl.desc; price = bl.price
                isOwned = ownedBalls.contains(bl.id); isEq = equippedBallId == bl.id
                iconCol = bl.patchColor
            }

            paint.color = if (isEq) Color.argb(40, 0, 245, 160) else Color.argb(18, 255, 255, 255)
            c.drawRoundRect(114f, top, 354f, bot, 14f, 14f, paint)
            if (isEq) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.6f
                paint.color = Color.parseColor("#00F5A0")
                c.drawRoundRect(114f, top, 354f, bot, 14f, 14f, paint)
                paint.style = Paint.Style.FILL
            }

            paint.color = iconCol
            c.drawCircle(134f, (top + bot) / 2f, 11f, paint)

            paint.textAlign = Paint.Align.LEFT
            paint.color = Color.WHITE
            paint.textSize = 12f
            c.drawText(name, 152f, top + 23f, paint)
            paint.color = Color.parseColor("#94A3B8")
            paint.textSize = 9.5f
            c.drawText(desc, 152f, top + 39f, paint)

            val btnR = cardActionRects[i]
            paint.color = when {
                isEq -> Color.parseColor("#00F5A0")
                isOwned -> Color.parseColor("#0284C7")
                coins >= price -> Color.parseColor("#FFBE0B")
                else -> Color.parseColor("#334155")
            }
            c.drawRoundRect(btnR, 14f, 14f, paint)
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 10.5f
            paint.color = if (isEq || (!isOwned && coins >= price)) Color.BLACK else Color.WHITE
            val label = when {
                isEq -> "Seçili"
                isOwned -> "Kuşan"
                else -> "$price Altın"
            }
            c.drawText(label, btnR.centerX(), btnR.centerY() + 4f, paint)
        }

        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 18f
        paint.color = if (shopScrollIndex > 0) Color.parseColor("#00F5A0") else Color.DKGRAY
        c.drawText("<", btnPrevRect.centerX(), btnPrevRect.centerY() + 6f, paint)
        paint.color = if (shopScrollIndex + 3 < total) Color.parseColor("#00F5A0") else Color.DKGRAY
        c.drawText(">", btnNextRect.centerX(), btnNextRect.centerY() + 6f, paint)

        drawCloseButton(c)
    }

    private fun drawSettingsModal(c: Canvas) {
        paint.color = Color.argb(248, 7, 11, 20)
        c.drawCircle(CX, CY, 231f, paint)

        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textSize = 15f
        paint.color = Color.parseColor("#00D9F5")
        c.drawText("OYUN AYARLARI", CX, 68f, paint)

        paint.textSize = 11f
        if (gameMode == "VERSUS") {
            paint.color = Color.parseColor("#FBBF24")
            c.drawText("2K Müsabaka Modu: Kaleci Sabit %50", CX, 114f, paint)
        } else {
            paint.color = Color.WHITE
            c.drawText("Kaleci Zorluğu (+${currentDiff().reward} Altın/Gol)", CX, 114f, paint)
        }

        diffs.forEachIndexed { i, d ->
            val r = diffRects[i]
            val active = (gameMode == "SOLO" && d.key == diffKey)
            paint.color = if (gameMode == "VERSUS") Color.parseColor("#111827") else if (active) d.color else Color.parseColor("#1E293B")
            c.drawRoundRect(r, 10f, 10f, paint)
            paint.textSize = 10f
            paint.color = if (gameMode == "VERSUS") Color.DKGRAY else if (active) Color.BLACK else Color.WHITE
            c.drawText(d.label, r.centerX(), r.centerY() + 4f, paint)
        }

        drawToggleRow(c, toggleSoundRect, "Stadyum Ses Efektleri", soundOn)
        drawToggleRow(c, toggleVibeRect, "Titreşim (Haptik)", vibeOn)
        drawToggleRow(c, toggleGuideRect, "Falso Yörünge Çizgisi", guideOn)

        paint.color = Color.argb(55, 255, 59, 92)
        c.drawRoundRect(resetRect, 14f, 14f, paint)
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 11f
        paint.color = Color.parseColor("#FDA4AF")
        c.drawText("İlerlemeyi Sıfırla", resetRect.centerX(), resetRect.centerY() + 4f, paint)

        drawCloseButton(c)
    }

    private fun drawToggleRow(c: Canvas, r: RectF, title: String, on: Boolean) {
        paint.color = Color.argb(18, 255, 255, 255)
        c.drawRoundRect(r, 12f, 12f, paint)
        paint.textAlign = Paint.Align.LEFT
        paint.textSize = 12f
        paint.color = Color.WHITE
        c.drawText(title, r.left + 14f, r.centerY() + 4f, paint)

        paint.color = if (on) Color.parseColor("#00F5A0") else Color.parseColor("#475569")
        c.drawRoundRect(r.right - 56f, r.centerY() - 10f, r.right - 14f, r.centerY() + 10f, 10f, 10f, paint)
        paint.color = Color.WHITE
        val cxKnob = if (on) r.right - 24f else r.right - 46f
        c.drawCircle(cxKnob, r.centerY(), 7.5f, paint)
    }

    private fun drawCloseButton(c: Canvas) {
        paint.color = Color.argb(65, 255, 59, 92)
        c.drawRoundRect(btnCloseRect, 18f, 18f, paint)
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 12f
        paint.color = Color.parseColor("#FDA4AF")
        c.drawText("Sahaya Dön", btnCloseRect.centerX(), btnCloseRect.centerY() + 4f, paint)
    }
}
