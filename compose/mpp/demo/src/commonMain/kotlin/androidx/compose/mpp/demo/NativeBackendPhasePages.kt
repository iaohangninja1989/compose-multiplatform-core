package androidx.compose.mpp.demo

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.Button
import androidx.compose.material.Checkbox
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Slider
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
private fun NativeBackendPageScaffold(
    title: String,
    nativeHostEnabled: Boolean,
    scrollable: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val baseModifier = Modifier
        .fillMaxSize()
        .background(Color(0xFFF4F1EA))
    val contentModifier = if (scrollable) {
        baseModifier.verticalScroll(rememberScrollState())
    } else {
        baseModifier
    }
    Column(
        modifier = contentModifier
            .padding(start = 20.dp, top = 64.dp, end = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = {
            Text(
                text = title,
                style = MaterialTheme.typography.h6,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1F2A44),
            )
            Text(
                text = if (nativeHostEnabled) {
                    "Mode: native graphics backend"
                } else {
                    "Mode: default backend"
                },
                style = MaterialTheme.typography.caption,
                color = Color(0xFF4B5568),
            )
            content()
        }
    )
}

private fun panelModifier() = Modifier
    .fillMaxWidth()
    .clip(RoundedCornerShape(20.dp))
    .background(Color.White)
    .border(1.dp, Color(0xFFD7D0C4), RoundedCornerShape(20.dp))
    .padding(12.dp)

@Composable
fun NativeBackendBasicLayoutPage(
    nativeHostEnabled: Boolean = false,
) {
    NativeBackendPageScaffold("Native Backend Basic Layout", nativeHostEnabled) {
        Column(
            modifier = panelModifier(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Text + Row + Column", style = MaterialTheme.typography.h6, color = Color(0xFF162033))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LayoutChip("A", Color(0xFF20365F), Color.White)
                LayoutChip("B", Color(0xFFF5EFE4), Color(0xFF3B342A))
                LayoutChip("C", Color(0xFFDFF6E8), Color(0xFF2A3A31))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Primary text", fontWeight = FontWeight.Bold, color = Color(0xFF162033))
                    Text("Secondary line", color = Color(0xFF6D6A63))
                    Text("Tertiary line", color = Color(0xFF6D6A63))
                }
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF33456C)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("OK", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(
            modifier = panelModifier(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Button + Surface", style = MaterialTheme.typography.h6, color = Color(0xFF162033))
            Button(onClick = {}) {
                Text("Primary Button")
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFE7F2EC),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "Surface content",
                    modifier = Modifier.padding(14.dp),
                    color = Color(0xFF2A3A31),
                )
            }
        }
    }
}

@Composable
fun NativeBackendInputFocusPage(
    nativeHostEnabled: Boolean = false,
) {
    var basicValue by remember { mutableStateOf("Basic text field") }
    var materialValue by remember { mutableStateOf("Outlined field") }

    NativeBackendPageScaffold("Native Backend Input + Focus", nativeHostEnabled) {
        Column(
            modifier = panelModifier(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("BasicTextField", style = MaterialTheme.typography.h6, color = Color(0xFF162033))
            BasicTextField(
                value = basicValue,
                onValueChange = { basicValue = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF5EFE4))
                    .border(1.dp, Color(0xFFE0D9CD), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
            Text("OutlinedTextField", style = MaterialTheme.typography.h6, color = Color(0xFF162033))
            androidx.compose.material.OutlinedTextField(
                value = materialValue,
                onValueChange = { materialValue = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Label") },
            )
        }
    }
}

@Composable
fun NativeBackendImageOnlyPage(
    nativeHostEnabled: Boolean = false,
) {
    val warmImage = rememberCaseBitmap(seed = 1, accent = Color(0xFF6D8BFF))
    val coolImage = rememberCaseBitmap(seed = 2, accent = Color(0xFF57A773))

    NativeBackendPageScaffold("Native Backend Image Only", nativeHostEnabled) {
        Column(
            modifier = panelModifier(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Bitmap draw", style = MaterialTheme.typography.h6, color = Color(0xFF162033))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Image(
                    painter = BitmapPainter(warmImage),
                    contentDescription = "small bitmap",
                    modifier = Modifier
                        .size(width = 48.dp, height = 64.dp)
                        .border(1.dp, Color(0xFFD7D0C4)),
                )
                Image(
                    painter = BitmapPainter(coolImage),
                    contentDescription = "medium bitmap",
                    modifier = Modifier
                        .size(width = 72.dp, height = 96.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0xFFD7D0C4), RoundedCornerShape(16.dp)),
                )
                Box(
                    modifier = Modifier
                        .size(width = 132.dp, height = 72.dp)
                        .background(Color(0xFFF5EFE4))
                        .border(1.dp, Color(0xFFE0D9CD)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = BitmapPainter(warmImage),
                        contentDescription = "boxed bitmap",
                        modifier = Modifier.size(width = 72.dp, height = 72.dp),
                    )
                }
            }
        }

        Column(
            modifier = panelModifier(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("pixel swatches", style = MaterialTheme.typography.h6, color = Color(0xFF162033))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PixelSwatch("R", Color.Red)
                PixelSwatch("G", Color.Green)
                PixelSwatch("B", Color.Blue)
                PixelSwatch("K", Color.Black)
            }
        }
    }
}

@Composable
fun NativeBackendScrollHostsPage(
    nativeHostEnabled: Boolean = false,
) {
    val scrollState = rememberScrollState()
    NativeBackendPageScaffold("Native Backend Scroll Hosts", nativeHostEnabled) {
        Column(
            modifier = panelModifier()
                .height(420.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Vertical scroll", style = MaterialTheme.typography.h6, color = Color(0xFF162033))
            repeat(16) { index ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (index % 2 == 0) Color(0xFFF5EFE4) else Color(0xFFE7F2EC))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Row $index", color = Color(0xFF1F2A44), fontWeight = FontWeight.SemiBold)
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF6D8BFF)),
                    )
                }
            }
        }
    }
}

@Composable
fun NativeBackendScrollBouncePage(
    nativeHostEnabled: Boolean = false,
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(scrollState.value) {
        println("[nativehost-scroll-debug] NativeBackendScrollBounce scroll=${scrollState.value}")
    }
    NativeBackendPageScaffold("Native Backend Scroll Bounce", nativeHostEnabled) {
        Text(
            text = "Simple fixed-height verticalScroll. Pull past the top or bottom to compare iOS rubber-band bounce in Skia and Native.",
            style = MaterialTheme.typography.body2,
            color = Color(0xFF4B5568),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(520.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(1.dp, Color(0xFFD7D0C4), RoundedCornerShape(20.dp)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ScrollBounceSentinel("TOP", Color(0xFF20365F), Color.White)
                repeat(28) { index ->
                    ScrollBounceRow(index)
                }
                ScrollBounceSentinel("BOTTOM", Color(0xFF8A4B26), Color.White)
            }
        }
    }
}

@Composable
private fun ScrollBounceSentinel(
    label: String,
    background: Color,
    foreground: Color,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = foreground, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ScrollBounceRow(
    index: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (index % 2 == 0) Color.White else Color(0xFFE7F2EC))
            .border(1.dp, Color(0xFFE0D9CD), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Scroll row $index",
                color = Color(0xFF162033),
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "single page-level scroll",
                color = Color(0xFF6D6A63),
                style = MaterialTheme.typography.caption,
            )
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Color(0xFF57A773)),
            contentAlignment = Alignment.Center,
        ) {
            Text(index.toString(), color = Color.White, style = MaterialTheme.typography.caption)
        }
    }
}

@Composable
fun NativeBackendMaterialPage(
    nativeHostEnabled: Boolean = false,
    autoAdvanceControls: Boolean = false,
    stressControls: Boolean = false,
    holdSwitchPress: Boolean = false,
    toggleSwitch: Boolean = false,
    holdSliderDrag: Boolean = false,
) {
    var checked by remember(autoAdvanceControls, toggleSwitch) { mutableStateOf(!autoAdvanceControls && !toggleSwitch) }
    var switched by remember(autoAdvanceControls, holdSwitchPress, toggleSwitch) {
        mutableStateOf(autoAdvanceControls || holdSwitchPress)
    }
    var slider by remember(autoAdvanceControls, holdSliderDrag) {
        mutableFloatStateOf(
            when {
                holdSliderDrag -> 0.12f
                autoAdvanceControls -> 0.75f
                else -> 0.35f
            }
        )
    }
    val switchInteractionSource = remember { MutableInteractionSource() }
    val sliderInteractionSource = remember { MutableInteractionSource() }
    val switchPressed by switchInteractionSource.collectIsPressedAsState()
    val sliderPressed by sliderInteractionSource.collectIsPressedAsState()
    val sliderDragged by sliderInteractionSource.collectIsDraggedAsState()

    LaunchedEffect(stressControls) {
        if (!stressControls) {
            return@LaunchedEffect
        }
        repeat(32) { index ->
            checked = index % 2 == 0
            switched = index % 2 == 1
            slider = if (index % 2 == 0) 0.25f else 0.85f
            delay(60)
        }
    }

    LaunchedEffect(holdSwitchPress) {
        if (!holdSwitchPress) {
            return@LaunchedEffect
        }
        delay(1_000)
        val press = PressInteraction.Press(Offset.Zero)
        println("[nativehost-demo] materialpress emit Press")
        switchInteractionSource.emit(press)
        delay(6_000)
        println("[nativehost-demo] materialpress emit Release")
        switchInteractionSource.emit(PressInteraction.Release(press))
    }

    LaunchedEffect(holdSwitchPress, switchPressed) {
        if (holdSwitchPress) {
            println("[nativehost-demo] switchPressed=$switchPressed")
        }
    }

    LaunchedEffect(toggleSwitch) {
        if (!toggleSwitch) {
            return@LaunchedEffect
        }
        delay(1_000)
        val press = PressInteraction.Press(Offset.Zero)
        println("[nativehost-demo] materialtoggle emit Press")
        switchInteractionSource.emit(press)
        delay(120)
        println("[nativehost-demo] materialtoggle set checked")
        switched = true
        delay(1_000)
        println("[nativehost-demo] materialtoggle emit Release")
        switchInteractionSource.emit(PressInteraction.Release(press))
    }

    LaunchedEffect(toggleSwitch, switched, switchPressed) {
        if (toggleSwitch) {
            println("[nativehost-demo] toggle switched=$switched switchPressed=$switchPressed")
        }
    }

    LaunchedEffect(holdSliderDrag) {
        if (!holdSliderDrag) {
            return@LaunchedEffect
        }
        delay(1_000)
        val press = PressInteraction.Press(Offset(36f, 30f))
        val drag = DragInteraction.Start()
        println("[nativehost-demo] materialsliderdrag emit Press")
        sliderInteractionSource.emit(press)
        delay(450)
        println("[nativehost-demo] materialsliderdrag emit Start")
        sliderInteractionSource.emit(drag)
        delay(60_000)
        println("[nativehost-demo] materialsliderdrag emit Stop")
        sliderInteractionSource.emit(DragInteraction.Stop(drag))
        println("[nativehost-demo] materialsliderdrag emit Release")
        sliderInteractionSource.emit(PressInteraction.Release(press))
    }

    LaunchedEffect(holdSliderDrag, sliderPressed, sliderDragged) {
        if (holdSliderDrag) {
            println("[nativehost-demo] sliderPressed=$sliderPressed sliderDragged=$sliderDragged")
        }
    }

    NativeBackendPageScaffold("Native Backend Material", nativeHostEnabled) {
        Column(
            modifier = panelModifier(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Controls", style = MaterialTheme.typography.h6, color = Color(0xFF162033))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Checkbox", color = Color(0xFF1F2A44))
                Checkbox(checked = checked, onCheckedChange = { checked = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Switch", color = Color(0xFF1F2A44))
                Switch(
                    checked = switched,
                    onCheckedChange = { switched = it },
                    interactionSource = switchInteractionSource,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Slider", color = Color(0xFF1F2A44))
                Slider(
                    value = slider,
                    onValueChange = { slider = it },
                    interactionSource = sliderInteractionSource,
                )
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFF8F7F3),
                elevation = 4.dp,
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Card-like Surface", fontWeight = FontWeight.Bold, color = Color(0xFF1F2A44))
                    Text("Material widget composition", color = Color(0xFF6D6A63))
                    Text(
                        "Slider value: ${slider.toDiagnosticString()}, pressed=$sliderPressed, dragged=$sliderDragged",
                        color = Color(0xFF6D6A63),
                    )
                }
            }
        }
    }
}

private fun Float.toDiagnosticString(): String =
    ((this * 100).toInt() / 100f).toString()

@Composable
private fun rememberCaseBitmap(seed: Int, accent: Color): ImageBitmap = remember(seed, accent) {
    ImageBitmap(180, 240).also { bitmap ->
        Canvas(bitmap).apply {
            drawRect(
                0f,
                0f,
                bitmap.width.toFloat(),
                bitmap.height.toFloat(),
                Paint().apply { color = accent }
            )
            drawRect(
                18f,
                18f,
                bitmap.width - 18f,
                bitmap.height / 2f,
                Paint().apply { color = Color.White.copy(alpha = 0.28f) }
            )
            drawRect(
                18f,
                bitmap.height / 2f + 14f,
                bitmap.width - 18f,
                bitmap.height - 18f,
                Paint().apply { color = Color(0xFF1E2430).copy(alpha = 0.18f) }
            )
        }
    }
}

@Composable
private fun PixelSwatch(label: String, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(color)
                .border(1.dp, Color(0xFFD7D0C4))
        )
        Text(label, style = MaterialTheme.typography.caption, color = Color(0xFF4B5568))
    }
}

@Composable
private fun LayoutChip(
    label: String,
    background: Color,
    textColor: Color,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(label, color = textColor, fontWeight = FontWeight.Medium)
    }
}
