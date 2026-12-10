package com.podplay.app.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.podplay.app.ui.components.*
import android.Manifest
import android.media.*
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.mediarouter.media.MediaRouter
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaControlIntent
import com.google.android.gms.cast.CastMediaControlIntent
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.gestures.scrollBy

@Composable
internal fun BluetoothPermission() {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permissionRevision.intValue++ }
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("browser", 0)
        if (Build.VERSION.SDK_INT >= 31 && !prefs.getBoolean("askedBluetooth", false)) {
            prefs.edit().putBoolean("askedBluetooth", true).apply()
            launcher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }
}

private val permissionRevision = mutableIntStateOf(0)

internal data class Output(val name: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
internal fun devices(): List<Output> {
    val context = LocalContext.current
    val allowed = Build.VERSION.SDK_INT < 31 || context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == android.content.pm.PackageManager.PERMISSION_GRANTED
    val speaker = Output("Phone speaker", Icons.Rounded.Speaker)
    var outputs by remember { mutableStateOf(listOf(speaker)) }
    DisposableEffect(context, allowed, permissionRevision.intValue) {
        val audio = context.getSystemService(AudioManager::class.java)!!
        fun update() {
            outputs = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).mapNotNull {
                when (it.type) {
                    AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_ACCESSORY ->
                        0 to Output("USB-C Audio", Icons.Rounded.Usb)
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET ->
                        1 to Output("Wired headphones", Icons.Rounded.Headphones)
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER ->
                        2 to Output(if (allowed) it.productName.toString().ifBlank { "Bluetooth" } else "Bluetooth", Icons.Rounded.Headphones)
                    else -> null
                }
            }.sortedBy { it.first }.map { it.second }.distinct() + speaker
        }
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(added: Array<AudioDeviceInfo>) = update()
            override fun onAudioDevicesRemoved(removed: Array<AudioDeviceInfo>) = update()
        }
        audio.registerAudioDeviceCallback(callback, null)
        update()
        onDispose { audio.unregisterAudioDeviceCallback(callback) }
    }
    return outputs
}

@Composable
internal fun OutputBar(navigate: (String) -> Unit) {
    val k = scale()
    val routes = rememberRoutes(false)
    val device = activeDevice(routes, devices())
    val ink = Color(0xFFD0D0D0)
    Row(Modifier.fillMaxWidth().padding(horizontal = (12*k).dp).padding(bottom = (14*k).dp).height((28*k).dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy((16*k).dp)) {
        Row(Modifier.weight(1f).clickable { navigate("output") }, verticalAlignment = Alignment.CenterVertically) {
            Icon(device.icon, null, Modifier.size((16*k).dp), ink)
            Text(device.name, Modifier.padding(start = 6.dp), ink, fontSize = (11*k).sp, letterSpacing = 1.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Rounded.List, "Queue", Modifier.size((20*k).dp).clickable { navigate("queue") }, ink)
        Icon(Icons.Rounded.Cast, "Output", Modifier.size((20*k).dp).clickable { navigate("output") },
            if (routes.casting) Color.White else ink)
    }
}



private val castCategory = CastMediaControlIntent.categoryForCast(CastMediaControlIntent.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID)
private data class Routes(val selected: MediaRouter.RouteInfo, val casts: List<MediaRouter.RouteInfo>, val name: String) {
    val casting get() = selected.supportsControlCategory(castCategory)
}

@Composable
private fun rememberRoutes(discover: Boolean): Routes {
    val context = LocalContext.current
    val router = remember { MediaRouter.getInstance(context) }
    fun snapshot() = Routes(router.selectedRoute, router.routes.filter { it.isEnabled && it.supportsControlCategory(castCategory) },
        router.selectedRoute.name)
    var routes by remember { mutableStateOf(snapshot()) }
    DisposableEffect(router, discover) {
        val selector = MediaRouteSelector.Builder().addControlCategory(MediaControlIntent.CATEGORY_LIVE_AUDIO)
            .addControlCategory(castCategory).build()
        val callback = object : MediaRouter.Callback() {
            override fun onRouteAdded(router: MediaRouter, route: MediaRouter.RouteInfo) { routes = snapshot() }
            override fun onRouteRemoved(router: MediaRouter, route: MediaRouter.RouteInfo) { routes = snapshot() }
            override fun onRouteChanged(router: MediaRouter, route: MediaRouter.RouteInfo) { routes = snapshot() }
            override fun onRouteSelected(router: MediaRouter, route: MediaRouter.RouteInfo) { routes = snapshot() }
        }
        router.addCallback(selector, callback, if (discover) MediaRouter.CALLBACK_FLAG_PERFORM_ACTIVE_SCAN else 0)
        onDispose { router.removeCallback(callback) }
    }
    return routes
}

@Composable
private fun activeDevice(routes: Routes, devices: List<Output>): Output {
    if (routes.casting) return Output(routes.name, Icons.Rounded.Cast)
    val fallback = devices.first()
    if (routes.selected.isDefault || routes.name.isBlank()) return fallback
    if (routes.selected.isBluetooth) {
        val allowed = Build.VERSION.SDK_INT < 31 || LocalContext.current.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == android.content.pm.PackageManager.PERMISSION_GRANTED
        return Output(if (allowed) routes.name else "Bluetooth", Icons.Rounded.Headphones)
    }
    return devices.find { it.name == routes.name } ?: fallback
}

internal fun castVolume(context: android.content.Context, steps: Int): Float? {
    val route = MediaRouter.getInstance(context).selectedRoute
    if (!route.supportsControlCategory(castCategory)) return null
    val max = route.volumeMax.coerceAtLeast(1)
    val target = (route.volume + steps).coerceIn(0, max)
    route.requestSetVolume(target)
    return target.toFloat() / max
}

@Composable
internal fun OutputPage(wheel: WheelController, back: () -> Unit) {
    val routes = rememberRoutes(true)
    val local = devices()
    val active = activeDevice(routes, local)
    val context = LocalContext.current
    val router = MediaRouter.getInstance(context)
    val options = local.map { output ->
        MenuRow(output.name) {
            if (routes.casting) router.defaultRoute.select()
            if (local.size > 1 && !androidx.mediarouter.app.SystemOutputSwitcherDialogController.showDialog(context)) {
                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
            }
        }
    } + routes.casts.map { route -> MenuRow(route.name) { route.select() } }
    var cursor by remember { mutableIntStateOf(options.indexOfFirst { it.label == active.name }.coerceAtLeast(0)) }
    val list = rememberLazyListState()
    val selected = cursor.coerceIn(options.indices)
    LaunchedEffect(selected) {
        val item = list.layoutInfo.visibleItemsInfo.find { it.index == selected }
        if (item == null || item.offset < 0) list.scrollToItem(selected)
        else if (item.offset + item.size > list.layoutInfo.viewportEndOffset)
            list.scrollBy((item.offset + item.size - list.layoutInfo.viewportEndOffset).toFloat())
    }
    wheel.HandleWheel {
        when (it) {
            is WheelEvent.Rotate -> cursor = (cursor + it.steps).coerceIn(options.indices)
            WheelEvent.Center -> options[cursor.coerceIn(options.indices)].action()
            else -> Unit
        }
    }
    val k = scale()
    Column {
        DisplayBar("OUTPUT", back)
        LazyColumn(Modifier.padding(horizontal = 12.dp), state = list) {
            itemsIndexed(options) { i, option ->
                val ink = if (selected == i) Color.Black else Color.White
                Row(Modifier.fillMaxWidth().height((40*k).dp).clip(RoundedCornerShape((10*k).dp))
                    .background(if (selected == i) Color.White else Color.Transparent)
                    .clickable { cursor = i; option.action() }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.size((8*k).dp).background(if (option.label == active.name) ink else Color.Transparent, CircleShape))
                    Text(option.label, Modifier.padding(start = 12.dp), ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
