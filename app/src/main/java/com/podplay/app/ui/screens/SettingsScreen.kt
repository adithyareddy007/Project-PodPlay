package com.podplay.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.podplay.app.ui.components.WheelController
import com.podplay.app.ui.components.WheelEvent
import com.podplay.app.ui.theme.PodPlayColors
import com.podplay.app.ui.theme.PodPlayTheme

@Composable
internal fun SettingsPage(
    wheel: WheelController,
    catalog: SearchCatalog,
    choose: (SearchCatalog) -> Unit,
    back: () -> Unit
) {
    val options = SearchCatalog.entries
    var cursor by rememberSaveable { mutableIntStateOf(catalog.ordinal) }
    wheel.HandleWheel {
        when (it) {
            is WheelEvent.Rotate -> cursor = (cursor + it.steps).coerceIn(options.indices)
            WheelEvent.Center -> choose(options[cursor])
            else -> Unit
        }
    }

    Column {
        DisplayBar("SETTINGS", back)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("SEARCH CATALOG", Modifier.padding(start = 12.dp, bottom = 10.dp),
                color = PodPlayColors.TextSecondary, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEachIndexed { index, option ->
                    val focused = cursor == index
                    val ink = if (focused) Color.Black else Color.White
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (focused) Color.White else Color.Transparent)
                            .selectable(selected = option == catalog, role = Role.RadioButton) {
                                cursor = index
                                choose(option)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(option.label, Modifier.weight(1f), color = ink,
                            fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        if (option == catalog) {
                            Icon(Icons.Rounded.Check, null, Modifier.size(22.dp), tint = ink)
                        }
                    }
                }
            }
            Text("Feed always uses YouTube Music.", Modifier.padding(12.dp),
                color = PodPlayColors.TextSecondary, fontSize = 13.sp)
        }
    }
}

@Preview(widthDp = 411, heightDp = 892)
@Composable
private fun SettingsPreview() {
    val wheel = remember { WheelController() }
    PodPlayTheme {
        DeviceShell(wheel) { SettingsPage(wheel, SearchCatalog.AUDIUS, {}, {}) }
    }
}
