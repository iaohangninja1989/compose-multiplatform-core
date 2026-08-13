package androidx.compose.mpp.demo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

val NativeBackendLauncher: Screen = Screen.Example("NativeBackendLauncher") {
    NativeBackendLauncherPage(::openNativeBackendDemoPageUnavailable)
}

data class NativeBackendLaunchCase(
    val id: String,
    val label: String,
    val group: String,
)

private data class NativeBackendPhase(
    val id: String,
    val label: String,
    val description: String,
)

private val nativeBackendPhases = listOf(
    NativeBackendPhase(
        id = "NativeBackendValidation",
        label = "Validation",
        description = "Basic text, modifiers, rows, columns, and buttons.",
    ),
    NativeBackendPhase(
        id = "NativeBackendImageOnly",
        label = "Image Only",
        description = "Bitmap drawing, pixel formats, clipping, and sizing.",
    ),
    NativeBackendPhase(
        id = "NativeBackendBasicLayout",
        label = "Basic Layout",
        description = "Text, chip rows, surfaces, and simple layout primitives.",
    ),
    NativeBackendPhase(
        id = "NativeBackendInputFocus",
        label = "Input + Focus",
        description = "BasicTextField and OutlinedTextField visual output.",
    ),
    NativeBackendPhase(
        id = "NativeBackendScrollHosts",
        label = "Scroll Hosts",
        description = "Nested Compose scroll viewport and clipped content.",
    ),
    NativeBackendPhase(
        id = "NativeBackendScrollBounce",
        label = "Scroll Bounce",
        description = "Boundary bounce parity for regular scroll and LazyColumn.",
    ),
    NativeBackendPhase(
        id = "NativeBackendMaterial",
        label = "Material Controls",
        description = "Checkbox, Switch, Slider, Surface, and interaction overlays.",
    ),
)

@Composable
fun NativeBackendLauncherPage(
    openPage: (phase: String, nativeOnly: Boolean) -> Unit = ::openNativeBackendDemoPageUnavailable,
    demoCases: List<NativeBackendLaunchCase> = emptyList(),
    openCase: (caseId: String, nativeOnly: Boolean) -> Unit = ::openNativeBackendDemoCaseUnavailable,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F1EA))
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, top = 64.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Native Backend Launcher",
            style = MaterialTheme.typography.h6,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1F2A44),
        )
        Text(
            text = "Tap Skia or Native to recreate the iOS root controller with the selected graphics backend.",
            style = MaterialTheme.typography.body2,
            color = Color(0xFF4B5568),
        )
        Text(
            text = "Native Backend Phase Cases",
            style = MaterialTheme.typography.h6,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1F2A44),
        )
        nativeBackendPhases.forEach { phase ->
            NativeBackendPhaseCard(phase, openPage)
        }
        Spacer(Modifier.height(8.dp))
        if (demoCases.isNotEmpty()) {
            Text(
                text = "Original Demo Cases",
                style = MaterialTheme.typography.h6,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1F2A44),
            )
            Text(
                text = "These entries mirror the original ComposeDemo home screen and can be opened with either backend.",
                style = MaterialTheme.typography.body2,
                color = Color(0xFF4B5568),
            )
            demoCases.forEach { demoCase ->
                NativeBackendCaseCard(demoCase, openCase)
            }
        }
    }
}

@Composable
private fun NativeBackendPhaseCard(
    phase: NativeBackendPhase,
    openPage: (phase: String, nativeOnly: Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFD7D0C4), RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = phase.label,
            style = MaterialTheme.typography.subtitle1,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF162033),
        )
        Text(
            text = phase.description,
            style = MaterialTheme.typography.body2,
            color = Color(0xFF6D6A63),
        )
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = { openPage(phase.id, false) },
            ) {
                Text("Skia")
            }
            Button(
                modifier = Modifier.weight(1f),
                onClick = { openPage(phase.id, true) },
            ) {
                Text("Native")
            }
        }
    }
}

@Composable
private fun NativeBackendCaseCard(
    demoCase: NativeBackendLaunchCase,
    openCase: (caseId: String, nativeOnly: Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE3DDD2), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = demoCase.label,
            style = MaterialTheme.typography.subtitle2,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF162033),
        )
        Text(
            text = demoCase.group,
            style = MaterialTheme.typography.caption,
            color = Color(0xFF7A746A),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = { openCase(demoCase.id, false) },
            ) {
                Text("Skia")
            }
            Button(
                modifier = Modifier.weight(1f),
                onClick = { openCase(demoCase.id, true) },
            ) {
                Text("Native")
            }
        }
    }
}

private fun openNativeBackendDemoPageUnavailable(phase: String, nativeOnly: Boolean) {
    println("[native-render-demo] Native backend launcher is only active on iOS: phase=$phase nativeOnly=$nativeOnly")
}

private fun openNativeBackendDemoCaseUnavailable(caseId: String, nativeOnly: Boolean) {
    println("[native-render-demo] Native backend launcher is only active on iOS: case=$caseId nativeOnly=$nativeOnly")
}
