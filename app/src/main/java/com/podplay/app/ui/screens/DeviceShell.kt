package com.podplay.app.ui.screens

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
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import com.podplay.app.ui.components.*
import com.podplay.app.ui.theme.PodPlayColors

const val APP_NAME = ""

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun DeviceShell(wheel: WheelController, content: @Composable () -> Unit) {
    val typing = WindowInsets.isImeVisible
    Column(Modifier.fillMaxSize().background(Color.Black).systemBarsPadding().imePadding()
        .clip(RoundedCornerShape(36.dp)).background(Color(0xFF090909)).padding(10.dp)) {
        val shape = RoundedCornerShape(24.dp)
        Box(Modifier.fillMaxWidth().weight(.55f).clip(shape).background(PodPlayColors.Display)
            .border(1.dp, Color(0xFF282828), shape)) { content(); LcdActionMenu(wheel) }
        if (!typing) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(.45f), contentAlignment = Alignment.Center) {
                RotaryWheelControl(minOf((maxWidth + 20.dp) * .78f, maxHeight * .90f), wheel)
            }
        }
    }
}

@Composable
internal fun DisplayBar(title: String, back: (() -> Unit)? = null) {
    Box(Modifier.fillMaxWidth().height((40*scale()).dp), contentAlignment = Alignment.Center) {
        if (back != null) IconButton(back, Modifier.align(Alignment.CenterStart)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", Modifier.size((20*scale()).dp))
        }
        Text(title, color = PodPlayColors.TextSecondary, fontSize = (11*scale()).sp, letterSpacing = (1.8f*scale()).sp)
    }
}
