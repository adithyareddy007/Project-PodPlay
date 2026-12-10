package com.podplay.app.ui.screens

import android.os.BatteryManager
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.podplay.app.ui.components.*
import com.podplay.app.ui.theme.PodPlayColors
import kotlinx.coroutines.delay

const val APP_NAME = ""

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun DeviceShell(wheel: WheelController, content: @Composable () -> Unit) {
    val typing = WindowInsets.isImeVisible
    Column(Modifier.fillMaxSize().background(Color.Black).systemBarsPadding().imePadding()
        .clip(RoundedCornerShape(36.dp)).background(Color(0xFF090909)).padding(10.dp)) {
        val shape = RoundedCornerShape(24.dp)
        Box(Modifier.fillMaxWidth().weight(.55f).clip(shape).background(PodPlayColors.Display)
            .border(1.dp, Color(0xFF282828), shape)) { content() }
        if (!typing) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(.45f), contentAlignment = Alignment.Center) {
                RotaryWheelControl(minOf((maxWidth + 20.dp) * .78f, maxHeight * .90f), wheel)
            }
        }
    }
}

@Composable
internal fun DisplayBar(title: String, back: (() -> Unit)? = null) {
    val context = LocalContext.current
    val preview = LocalInspectionMode.current
    val level by produceState(if (preview) 78 else -1, context) {
        if (preview) return@produceState
        val battery = context.getSystemService(BatteryManager::class.java) ?: return@produceState
        while (true) {
            value = battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            delay(30_000)
        }
    }
    Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
        if (back != null) IconButton(back, Modifier.align(Alignment.CenterStart)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", Modifier.size(20.dp))
        }
        Text(title, color = PodPlayColors.TextSecondary, fontSize = 11.sp, letterSpacing = 1.8.sp)
        Row(Modifier.align(Alignment.CenterEnd).padding(end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Wifi, null, Modifier.size(15.dp), Color.LightGray)
            Icon(Icons.Rounded.Bluetooth, null, Modifier.size(14.dp), Color.LightGray)
            if (level in 0..100) {
                Box(Modifier.size(22.dp, 11.dp).border(1.dp, Color.Gray, RoundedCornerShape(3.dp))
                    .padding(2.dp).semantics { contentDescription = "Battery $level percent" }) {
                    Spacer(Modifier.fillMaxHeight().fillMaxWidth(level / 100f)
                        .background(Color.White, RoundedCornerShape(1.dp)))
                }
            }
        }
    }
}
