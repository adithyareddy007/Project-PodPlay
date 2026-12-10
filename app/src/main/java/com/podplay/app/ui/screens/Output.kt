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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import kotlin.math.roundToInt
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

private fun localOutput(context: android.content.Context, audio: AudioManager): Output {
    val all = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
    val active = if (Build.VERSION.SDK_INT >= 33) runCatching {
        audio.getAudioDevicesForAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()).firstOrNull()
    }.getOrNull() else null
    val allowed = Build.VERSION.SDK_INT < 31 || context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
        android.content.pm.PackageManager.PERMISSION_GRANTED
    val phone = android.provider.Settings.Global.getString(context.contentResolver, "device_name")
        ?.takeIf { it.isNotBlank() } ?: Build.MODEL
    val speaker = Output(phone, Icons.Rounded.PhoneAndroid)
    fun device(d: AudioDeviceInfo): Pair<Int, Output>? = when (d.type) {
        AudioDeviceInfo.TYPE_USB_ACCESSORY, AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET ->
            0 to Output(d.productName?.toString().orEmpty().ifBlank { "USB audio" }, Icons.Rounded.Usb)
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET ->
            1 to Output("Wired headphones", Icons.Rounded.Headphones)
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER,
        AudioDeviceInfo.TYPE_BLE_BROADCAST -> 2 to Output(if (allowed) d.productName?.toString().orEmpty()
            .ifBlank { "Bluetooth" } else "Bluetooth", Icons.Rounded.Headphones)
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE -> 3 to speaker
        else -> null
    }
    if (com.podplay.app.BuildConfig.DEBUG) android.util.Log.d("PodRoutes",
        "available=${all.map { it.type }} active=${active?.type} router=${MediaRouter.getInstance(context).selectedRoute.name}")
    return active?.let(::device)?.second ?: all.mapNotNull(::device).minByOrNull { it.first }?.second ?: speaker
}

@Composable
internal fun rememberOutput(): Output {
    val context = LocalContext.current
    if (androidx.compose.ui.platform.LocalInspectionMode.current) return Output("Phone", Icons.Rounded.PhoneAndroid)
    val audio = remember { context.getSystemService(AudioManager::class.java)!! }
    var output by remember { mutableStateOf(localOutput(context, audio)) }
    DisposableEffect(context, permissionRevision.intValue) {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(added: Array<AudioDeviceInfo>) { output = localOutput(context, audio) }
            override fun onAudioDevicesRemoved(removed: Array<AudioDeviceInfo>) { output = localOutput(context, audio) }
        }
        audio.registerAudioDeviceCallback(callback, null)
        output = localOutput(context, audio)
        onDispose { audio.unregisterAudioDeviceCallback(callback) }
    }
    LaunchedEffect(audio) {
        while (true) {
            kotlinx.coroutines.delay(2000)
            output = localOutput(context, audio)
        }
    }
    return output
}

@Suppress("DEPRECATION")
private fun session(context: android.content.Context) = runCatching {
    com.google.android.gms.cast.framework.CastContext.getSharedInstance(context).sessionManager.currentCastSession
        ?.takeIf { it.isConnected }
}.getOrNull()

private fun deviceName(context: android.content.Context, routes: Routes) =
    session(context)?.castDevice?.friendlyName ?: routes.name

@Composable
internal fun OutputBar(navigate: (String) -> Unit) {
    val k = scale()
    val routes = rememberRoutes(false)
    val local = rememberOutput()
    val device = if (routes.casting) Output(deviceName(LocalContext.current, routes), Icons.Rounded.Cast) else local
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
        router.selectedRoute.name).also { android.util.Log.d("PodRoutes", "Cast routes=${it.casts.size}") }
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

internal fun castVolume(context: android.content.Context, steps: Int): Float? {
    val cast = session(context) ?: return null
    val value = (cast.volume + steps * .05).coerceIn(0.0, 1.0)
    return runCatching { cast.volume = value; value.toFloat() }.getOrElse { cast.volume.toFloat() }
}

private data class CardData(val title: String, val subtitle: String, val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val checked: Boolean = false, val forward: Boolean = false, val action: () -> Unit = {})

private enum class Panel { MAIN, CAST, PIPELINE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LcdSheet(wheel: WheelController, close: () -> Unit) {
    val k = scale()
    val context = LocalContext.current
    var panel by remember { mutableStateOf(Panel.MAIN) }
    var focus by remember(panel) { mutableIntStateOf(0) }
    var adjusting by remember { mutableStateOf(false) }
    val permission = "android.permission.ACCESS_LOCAL_NETWORK"
    var allowed by remember { mutableStateOf(Build.VERSION.SDK_INT < 37 ||
        context.checkSelfPermission(permission) == android.content.pm.PackageManager.PERMISSION_GRANTED) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }
    val routes = rememberRoutes(panel == Panel.CAST && allowed)
    val local = rememberOutput()
    val audio = remember { context.getSystemService(AudioManager::class.java)!! }
    val stream = AudioManager.STREAM_MUSIC
    val max = audio.getStreamMaxVolume(stream).coerceAtLeast(1)
    fun currentVolume() = session(context)?.volume?.toFloat()?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
        ?: (audio.getStreamVolume(stream).toFloat() / max)
    var volume by remember { mutableFloatStateOf(currentVolume()) }
    LaunchedEffect(routes.casting) {
        while (true) { kotlinx.coroutines.delay(500); volume = currentVolume() }
    }
    fun setVolume(value: Float) {
        volume = value.coerceIn(0f, 1f)
        val cast = session(context)
        if (cast != null) runCatching { cast.volume = volume.toDouble() }
        else audio.setStreamVolume(stream, (volume * max).roundToInt(), 0)
    }
    fun disconnect() {
        val router = MediaRouter.getInstance(context)
        router.defaultRoute.select()
        panel = Panel.MAIN
    }
    fun back() {
        if (panel == Panel.MAIN) close() else panel = Panel.MAIN
    }
    val info by com.podplay.app.player.pipeline.collectAsState()
    val pipeline = if (routes.casting) com.podplay.app.player.Pipeline(source = info.source) else info
    val castName = if (routes.casting) deviceName(context, routes) else ""
    val cards = when (panel) {
        Panel.MAIN -> listOf(
            CardData(local.name, "Playing here", local.icon, checked = !routes.casting) {
                if (routes.casting) disconnect()
                else if (!androidx.mediarouter.app.SystemOutputSwitcherDialogController.showDialog(context))
                    context.startActivity(android.content.Intent(android.provider.Settings.ACTION_SOUND_SETTINGS))
            },
            CardData("Cast", if (routes.casting) "$castName · Casting" else "Chromecast and Google Cast speakers",
                Icons.Rounded.Cast, forward = true) {
                panel = Panel.CAST
                if (!allowed) launcher.launch(permission)
            },
            CardData("Volume", "", Icons.AutoMirrored.Rounded.VolumeUp) { adjusting = !adjusting },
            CardData("Audio Pipeline", "${pipeline.format} > ${pipeline.pcm}", Icons.Rounded.GraphicEq, forward = true) {
                panel = Panel.PIPELINE
            })
        Panel.CAST -> buildList {
            routes.casts.forEach { route ->
                val connected = routes.selected.id == route.id
                add(CardData(route.name, if (connected) "Connected" else "Tap to connect", Icons.Rounded.Cast,
                    checked = connected) { if (!connected) route.select() })
            }
            if (routes.casting) add(CardData("Disconnect", castName, Icons.Rounded.CastConnected, action = ::disconnect))
            if (isEmpty()) add(CardData(if (allowed) "Searching for devices..." else "Allow local network access",
                "Use the same Wi-Fi network", Icons.Rounded.Cast) { if (!allowed) launcher.launch(permission) })
        }
        Panel.PIPELINE -> listOf(
            CardData("SOURCE", "${pipeline.source} · ${pipeline.format}", Icons.Rounded.MusicNote),
            CardData("DECODER", pipeline.decoder, Icons.Rounded.Memory),
            CardData("OUTPUT", "${castName.ifBlank { local.name }} · ${pipeline.pcm} · ${pipeline.rate} · ${pipeline.channels}", local.icon))
    }
    val selected = focus.coerceIn(cards.indices)
    val list = rememberLazyListState()
    LaunchedEffect(selected, panel) {
        val item = list.layoutInfo.visibleItemsInfo.find { it.index == selected }
        if (item == null || item.offset < 0) list.scrollToItem(selected)
        else if (item.offset + item.size > list.layoutInfo.viewportEndOffset)
            list.scrollBy((item.offset + item.size - list.layoutInfo.viewportEndOffset).toFloat())
    }
    val handle by rememberUpdatedState<(WheelEvent) -> Unit> { event ->
        when (event) {
            WheelEvent.Home -> back()
            WheelEvent.Center -> cards[focus.coerceIn(cards.indices)].action()
            is WheelEvent.Rotate -> if (adjusting) setVolume(volume + event.steps * .05f)
                else focus = (focus + event.steps).coerceIn(cards.indices)
            else -> Unit
        }
    }
    DisposableEffect(wheel) {
        wheel.modal = { handle(it) }
        onDispose { wheel.modal = null }
    }
    androidx.activity.compose.BackHandler { back() }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black.copy(.4f)).clickable { close() },
        contentAlignment = Alignment.BottomCenter) {
        var drag by remember { mutableFloatStateOf(0f) }
        GlassSheet(Modifier.fillMaxWidth().heightIn(max = maxHeight * .85f)
            .clickable(interactionSource = null, indication = null) {}
            .pointerInput(Unit) {
                detectVerticalDragGestures(onDragStart = { drag = 0f },
                    onDragEnd = { if (drag > (46*k).dp.toPx()) close() }) { _, dy -> drag += dy }
            }) {
            Spacer(Modifier.padding(top = (8*k).dp).align(Alignment.CenterHorizontally)
                .size((36*k).dp, (4*k).dp).background(Color.White.copy(.35f), CircleShape))
            if (panel == Panel.MAIN) Text("Audio output", Modifier.padding(start = (16*k).dp, top = (14*k).dp, bottom = (10*k).dp),
                fontWeight = FontWeight.SemiBold, fontSize = (20*k).sp)
            else DisplayBar(if (panel == Panel.CAST) "CAST DEVICES" else "AUDIO PIPELINE", ::back)
            LazyColumn(Modifier.weight(1f, fill = false).padding(horizontal = (12*k).dp), state = list,
                verticalArrangement = Arrangement.spacedBy((8*k).dp)) {
                itemsIndexed(cards) { i, card ->
                    GlassCard(i == selected, Modifier.clickable {
                        if (i != 2 || panel != Panel.MAIN) adjusting = false
                        focus = i
                        card.action()
                    }) {
                        Box(Modifier.size((40*k).dp).background(Color.White.copy(.12f), CircleShape), Alignment.Center) {
                            Icon(card.icon, card.title, Modifier.size((21*k).dp))
                        }
                        if (panel == Panel.MAIN && i == 2) {
                            Slider(volume, ::setVolume, Modifier.weight(1f), colors = SliderDefaults.colors(
                                thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(.2f)),
                                thumb = { Spacer(Modifier.size((14*k).dp).background(Color.White, CircleShape)) },
                                track = { Meter(it.value, (4*k).dp) })
                            if (adjusting) Text("${(volume*100).roundToInt()}%", fontSize = (12*k).sp)
                        } else {
                            Column(Modifier.weight(1f)) {
                                Text(card.title, fontWeight = FontWeight.SemiBold, fontSize = (16*k).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(card.subtitle, color = Color(0xFFA0A0A5), fontSize = (13*k).sp, lineHeight = (15*k).sp,
                                    maxLines = if (panel == Panel.PIPELINE) 2 else 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (card.checked) Icon(Icons.Rounded.Check, "Selected")
                            else if (card.forward) Icon(Icons.Rounded.ChevronRight, null)
                            else if (panel == Panel.CAST && routes.casts.isEmpty() && allowed && !routes.casting)
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        }
                    }
                }
            }
            if (panel == Panel.CAST && com.podplay.app.BuildConfig.DEBUG)
                Text("Cast: ${routes.casts.size} devices found", Modifier.padding(start = 16.dp), fontSize = 11.sp)
            Spacer(Modifier.height((12*k).dp))
        }
    }
}
