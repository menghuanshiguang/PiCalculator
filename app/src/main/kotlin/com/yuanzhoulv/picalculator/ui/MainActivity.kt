package com.yuanzhoulv.picalculator.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.yuanzhoulv.picalculator.PiCalculationEngine
import com.yuanzhoulv.picalculator.view.CircleView
import java.text.NumberFormat
import java.util.*

// ---- MIUI color palette ----
val MiBlue = Color(0xFF1890FF)
val MiBlueLight = Color(0xFFE8F4FD)
val MiRed = Color(0xFFFF5252)
val MiGreen = Color(0xFF4CAF50)
val MiOrange = Color(0xFFFF9800)
val MiBg = Color(0xFFF5F5F5)
val MiDarkBg = Color(0xFF1A1A1A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PiCalculatorApp()
        }
    }
}

enum class Screen { CONFIG, CALCULATING }

@Composable
fun PiCalculatorApp() {
    var screen by remember { mutableStateOf(Screen.CONFIG) }
    var targetDigits by remember { mutableStateOf(10000) }
    var completedDigits by remember { mutableStateOf(0) }
    var elapsedMillis by remember { mutableStateOf(0L) }
    var isRunning by remember { mutableStateOf(false) }
    val engine = remember { PiCalculationEngine() }
    val nf = remember { NumberFormat.getNumberInstance() }

    DisposableEffect(Unit) {
        onDispose { engine.stop() }
    }

    Box(modifier = Modifier.fillMaxSize().background(MiBg)) {
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                val dir = if (targetState == Screen.CALCULATING) 1 else -1
                (slideInHorizontally(
                    animationSpec = tween(350),
                    initialOffsetX = { fullWidth -> dir * fullWidth }
                ) + fadeIn(tween(250))) togetherWith
                (slideOutHorizontally(
                    animationSpec = tween(350),
                    targetOffsetX = { fullWidth -> -dir * fullWidth }
                ) + fadeOut(tween(200)))
            },
            label = "screen_transition"
        ) { current ->
            when (current) {
                Screen.CONFIG -> ConfigScreen(
                    targetDigits = targetDigits,
                    nf = nf,
                    onDigitsChange = { targetDigits = it },
                    onStart = {
                        completedDigits = 0; elapsedMillis = 0
                        isRunning = true; screen = Screen.CALCULATING
                        engine.start(targetDigits,
                            { d, _, e -> completedDigits = d; elapsedMillis = e },
                            { _, e -> completedDigits = targetDigits; elapsedMillis = e; isRunning = false },
                            { d, _, e -> completedDigits = d; elapsedMillis = e; isRunning = false }
                        )
                    }
                )
                Screen.CALCULATING -> {
                    val ctx = LocalContext.current
                    val cv = remember { CircleView(ctx) }
                    CalculateScreen(
                        targetDigits = targetDigits,
                        completedDigits = completedDigits,
                        elapsedMillis = elapsedMillis,
                        isRunning = isRunning,
                        nf = nf,
                        circleView = cv,
                        onStop = { engine.stop(); isRunning = false },
                        onBack = { engine.stop(); isRunning = false; cv.reset(); screen = Screen.CONFIG }
                    )
                }
            }
        }
    }
}

// ---- CONFIG SCREEN ----

@Composable
fun ConfigScreen(
    targetDigits: Int,
    nf: NumberFormat,
    onDigitsChange: (Int) -> Unit,
    onStart: () -> Unit
) {
    val cfg = LocalConfiguration.current
    val isZh = cfg.locales[0]?.language == "zh"
    val screenH = cfg.screenHeightDp.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(screenH * 0.06f))

        // App icon area
        Surface(
            modifier = Modifier.size(72.dp),
            shape = RoundedCornerShape(18.dp),
            color = MiBlue
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("π", fontSize = 36.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = if (isZh) "圆周率计算器" else "Pi Calculator",
            fontSize = 26.sp, fontWeight = FontWeight.Bold,
            color = Color(0xFF333333)
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (isZh) "Gauss-Legendre 渐进精度算法"
                   else "Gauss-Legendre progressive precision",
            fontSize = 13.sp, color = Color.Gray
        )

        Spacer(modifier = Modifier.height(screenH * 0.05f))

        // Digit selector card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isZh) "选择计算位数" else "Select digit count",
                    fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF333333)
                )
                Spacer(modifier = Modifier.height(14.dp))

                // Row 1: 100, 1K, 5K
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf(100 to "100", 1000 to "1K", 5000 to "5K").forEach { (v, l) ->
                        PresetChip(v, l, v == targetDigits, isZh, onDigitsChange, nf)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                // Row 2: 10K, 50K
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf(10000 to "10K", 50000 to "50K").forEach { (v, l) ->
                        PresetChip(v, l, v == targetDigits, isZh, onDigitsChange, nf)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(screenH * 0.04f))

        // Selected info
        Text(
            text = if (isZh) "将计算前 ${nf.format(targetDigits)} 位 π"
                   else "Will compute ${nf.format(targetDigits)} digits of π",
            fontSize = 14.sp, color = Color(0xFF666666)
        )

        Spacer(modifier = Modifier.height(screenH * 0.04f))

        // Author credit
        Text(
            text = "fantasytat",
            fontSize = 12.sp, color = Color(0xFFBBBBBB),
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(screenH * 0.02f))

        // Start button
        Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MiBlue, contentColor = Color.White),
            shape = RoundedCornerShape(14.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
        ) {
            Text(
                text = if (isZh) "开始计算" else "Start Calculation",
                fontSize = 17.sp, fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(screenH * 0.08f))
    }
}

@Composable
private fun RowScope.PresetChip(
    value: Int, label: String, selected: Boolean, isZh: Boolean,
    onClick: (Int) -> Unit, nf: NumberFormat
) {
    Button(
        onClick = { onClick(value) },
        modifier = Modifier.weight(1f).padding(horizontal = 4.dp).height(52.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) MiBlue else MiBlueLight,
            contentColor = if (selected) Color.White else MiBlue
        ),
        shape = RoundedCornerShape(12.dp),
        elevation = if (selected) ButtonDefaults.buttonElevation(4.dp)
                   else ButtonDefaults.buttonElevation(0.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 15.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
            Text(
                if (isZh) "${nf.format(value)} 位" else "${nf.format(value)} digits",
                fontSize = 10.sp
            )
        }
    }
}

// ---- CALCULATION SCREEN ----

@Composable
fun CalculateScreen(
    targetDigits: Int,
    completedDigits: Int,
    elapsedMillis: Long,
    isRunning: Boolean,
    nf: NumberFormat,
    circleView: CircleView,
    onStop: () -> Unit,
    onBack: () -> Unit
) {
    val cfg = LocalConfiguration.current
    val isZh = cfg.locales[0]?.language == "zh"

    LaunchedEffect(completedDigits) {
        circleView.setProgress(completedDigits, targetDigits)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text(if (isZh) "← 返回" else "← Back", color = MiBlue, fontSize = 14.sp)
            }
            Text(
                if (isZh) "计算中" else "Calculating",
                modifier = Modifier.weight(1f),
                fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color(0xFF333333),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.width(64.dp))
        }

        Spacer(Modifier.height(4.dp))

        // Circle
        AndroidView(
            factory = { circleView },
            modifier = Modifier.fillMaxWidth().weight(0.50f)
        )

        Spacer(Modifier.height(8.dp))

        // Stats card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(1.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Progress
                Text(
                    text = if (isZh) "已计算: ${nf.format(completedDigits)} / ${nf.format(targetDigits)} 位"
                           else "Digits: ${nf.format(completedDigits)} / ${nf.format(targetDigits)}",
                    fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF333333)
                )
                Spacer(Modifier.height(6.dp))
                // Timer
                Text(
                    formatElapsed(elapsedMillis), fontSize = 18.sp,
                    fontFamily = FontFamily.Monospace, color = Color(0xFF666666)
                )
                Spacer(Modifier.height(10.dp))
                // Progress bar
                val p = if (targetDigits > 0) completedDigits.toFloat() / targetDigits else 0f
                LinearProgressIndicator(
                    progress = { if (isRunning) p else 1f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).padding(horizontal = 8.dp),
                    color = MiBlue, trackColor = Color(0xFFE0E0E0),
                )
                Spacer(Modifier.height(6.dp))
                // Status
                if (!isRunning && completedDigits >= targetDigits) {
                    Text(
                        if (isZh) "完成！用时 ${formatElapsed(elapsedMillis)}"
                        else "Done in ${formatElapsed(elapsedMillis)}",
                        fontSize = 15.sp, fontWeight = FontWeight.Medium, color = MiGreen
                    )
                } else if (!isRunning && completedDigits > 0) {
                    Text(
                        if (isZh) "已停止 (${nf.format(completedDigits)} 位)"
                        else "Stopped at ${nf.format(completedDigits)} digits",
                        fontSize = 14.sp, color = MiOrange
                    )
                } else {
                    Text(
                        if (isZh) "多边形边数随精度增加而增加" else "Sides increase with precision",
                        fontSize = 12.sp, color = Color.LightGray
                    )
                }
            }
        }

        Spacer(Modifier.weight(0.05f))

        // Stop button
        if (isRunning) {
            Button(
                onClick = onStop,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MiRed, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (isZh) "停止计算" else "Stop", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
        } else {
            // Done — back button
            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MiBlue, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (isZh) "返回首页" else "Back to Home", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

fun formatElapsed(millis: Long): String {
    val s = millis / 1000
    val m = s / 60
    return if (m > 99) {
        String.format(Locale.US, "%d:%02d:%02d.%03d", m / 60, m % 60, s % 60, millis % 1000)
    } else {
        String.format(Locale.US, "%02d:%02d.%03d", m, s % 60, millis % 1000)
    }
}
