package androidx.compose.mpp.demo

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun NativeBackendValidationPage(
    nativeHostEnabled: Boolean = false,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF4F1EA))
            .padding(
                start = 20.dp,
                top = 64.dp,
                end = 20.dp,
                bottom = 20.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Native Backend Validation",
                style = MaterialTheme.typography.h6,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1F2A44)
            )
            Text(
                text = if (nativeHostEnabled) {
                    "Mode: native-only host backend"
                } else {
                    "Mode: default backend"
                },
                style = MaterialTheme.typography.caption,
                color = Color(0xFF4B5568)
            )
        }

        BasicModifierPanel()
        RowColumnPanel()
        ButtonPanel()
    }
}

@Composable
private fun BasicModifierPanel() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFD7D0C4), RoundedCornerShape(20.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Text + Modifier", style = MaterialTheme.typography.h6, color = Color(0xFF162033))
        Text(
            "Bold title text",
            style = MaterialTheme.typography.h6,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF162033)
        )
        Text(
            "Secondary body text with custom color",
            style = MaterialTheme.typography.body2,
            color = Color(0xFF6D6A63)
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFE7F2EC))
                .border(1.dp, Color(0xFF76B58B), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text("background + border + padding", color = Color(0xFF2A3A31))
        }
        Box(
            modifier = Modifier
                .size(width = 180.dp, height = 56.dp)
                .offset(x = 12.dp, y = 4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFF5EFE4))
                .border(1.dp, Color(0xFFE0D9CD), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                "offset box",
                modifier = Modifier.padding(start = 14.dp),
                color = Color(0xFF3B342A)
            )
        }
    }
}

@Composable
private fun RowColumnPanel() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFD7D0C4), RoundedCornerShape(20.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Row + Column", style = MaterialTheme.typography.h6, color = Color(0xFF162033))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ColorChip("Row A", Color(0xFF20365F), Color.White)
            ColorChip("Row B", Color(0xFFF5EFE4), Color(0xFF3B342A))
            ColorChip("Row C", Color(0xFFDFF6E8), Color(0xFF2A3A31))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Column title", fontWeight = FontWeight.SemiBold, color = Color(0xFF162033))
                Text("line 1", color = Color(0xFF6D6A63))
                Text("line 2", color = Color(0xFF6D6A63))
            }
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF33456C)),
                contentAlignment = Alignment.Center
            ) {
                Text("OK", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ImagePanel(image: ImageBitmap) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFD7D0C4), RoundedCornerShape(20.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Image", style = MaterialTheme.typography.h6, color = Color(0xFF162033))
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = BitmapPainter(image),
                contentDescription = "Demo image",
                modifier = Modifier
                    .size(width = 72.dp, height = 96.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, Color(0xFFE0D9CD), RoundedCornerShape(18.dp))
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Image card", fontWeight = FontWeight.Bold, color = Color(0xFF162033))
                Text("Verifies image leaf mount", color = Color(0xFF6D6A63))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF6D8BFF).copy(alpha = 0.9f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text("LIVE", color = Color.White, style = MaterialTheme.typography.caption)
                }
            }
        }
    }
}

@Composable
private fun ButtonPanel() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFD7D0C4), RoundedCornerShape(20.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Button", style = MaterialTheme.typography.h6, color = Color(0xFF162033))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { }) {
                Text("Primary")
            }
            Button(onClick = { }) {
                Text("Secondary")
            }
        }
    }
}

@Composable
private fun ColorChip(
    label: String,
    background: Color,
    content: Color,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(label, color = content)
    }
}

@Composable
private fun rememberDemoImage(seed: Int, accent: Color): ImageBitmap = remember(seed) {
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
                Paint().apply { color = Color.White.copy(alpha = 0.2f) }
            )
            drawRect(
                18f,
                bitmap.height / 2f + 14f,
                bitmap.width - 18f,
                bitmap.height - 18f,
                Paint().apply { color = Color(0xFF1E2430).copy(alpha = 0.15f) }
            )
        }
    }
}
