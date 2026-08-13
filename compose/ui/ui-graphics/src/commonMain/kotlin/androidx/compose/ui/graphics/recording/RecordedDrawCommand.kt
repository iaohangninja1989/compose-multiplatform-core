/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package androidx.compose.ui.graphics.recording

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.VertexMode

@InternalComposeUiApi
sealed interface RecordedDrawCommand

@InternalComposeUiApi
data object RecordedSaveCommand : RecordedDrawCommand

@InternalComposeUiApi
data object RecordedRestoreCommand : RecordedDrawCommand

@InternalComposeUiApi
data class RecordedClipRectCommand(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) : RecordedDrawCommand

@InternalComposeUiApi
data class RecordedClipPathCommand(
    val segments: List<RecordedPathSegment>,
    val fillType: RecordedPathFillType,
) : RecordedDrawCommand

@InternalComposeUiApi
data class RecordedTransform(
    val scaleXToX: Float = 1f,
    val scaleXToY: Float = 0f,
    val scaleYToX: Float = 0f,
    val scaleYToY: Float = 1f,
    val translateX: Float = 0f,
    val translateY: Float = 0f,
)

@InternalComposeUiApi
data class RecordedLayerCommand(
    val commands: List<RecordedDrawCommand>,
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val pivotX: Float,
    val pivotY: Float,
    val alpha: Float,
    val scaleX: Float,
    val scaleY: Float,
    val translationX: Float,
    val translationY: Float,
    val rotationZ: Float,
    val clip: RecordedLayerClip?,
    val shadowElevation: Float = 0f,
    val ambientShadowColor: Color = Color.Black,
    val spotShadowColor: Color = Color.Black,
    val shadowClip: RecordedLayerClip? = null,
    val transform: RecordedTransform = RecordedTransform(),
) : RecordedDrawCommand

@InternalComposeUiApi
sealed interface RecordedLayerClip

@InternalComposeUiApi
data class RecordedLayerRectClip(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) : RecordedLayerClip

@InternalComposeUiApi
data class RecordedLayerRoundRectClip(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val radiusX: Float,
    val radiusY: Float,
) : RecordedLayerClip

@InternalComposeUiApi
data class RecordedLayerPathClip(
    val segments: List<RecordedPathSegment>,
    val fillType: RecordedPathFillType,
) : RecordedLayerClip

@InternalComposeUiApi
data class RecordedRectCommand(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val paint: RecordedPaint,
    val style: RecordedDrawStyle,
    val strokeWidth: Float = 0f,
    val strokeCap: RecordedStrokeCap = RecordedStrokeCap.Butt,
    val strokeJoin: RecordedStrokeJoin = RecordedStrokeJoin.Miter,
    val strokeMiterLimit: Float = 4f,
    val pathEffect: RecordedDashPathEffect? = null,
) : RecordedDrawCommand

@InternalComposeUiApi
data class RecordedRoundRectCommand(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val radiusX: Float,
    val radiusY: Float,
    val paint: RecordedPaint,
    val style: RecordedDrawStyle,
    val strokeWidth: Float = 0f,
    val strokeCap: RecordedStrokeCap = RecordedStrokeCap.Butt,
    val strokeJoin: RecordedStrokeJoin = RecordedStrokeJoin.Miter,
    val strokeMiterLimit: Float = 4f,
    val pathEffect: RecordedDashPathEffect? = null,
) : RecordedDrawCommand

@InternalComposeUiApi
data class RecordedOvalCommand(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val paint: RecordedPaint,
    val style: RecordedDrawStyle,
    val strokeWidth: Float = 0f,
    val strokeCap: RecordedStrokeCap = RecordedStrokeCap.Butt,
    val strokeJoin: RecordedStrokeJoin = RecordedStrokeJoin.Miter,
    val strokeMiterLimit: Float = 4f,
    val pathEffect: RecordedDashPathEffect? = null,
) : RecordedDrawCommand

@InternalComposeUiApi
data class RecordedPointsCommand(
    val points: FloatArray,
    val paint: RecordedPaint,
    val strokeWidth: Float,
    val strokeCap: RecordedStrokeCap,
) : RecordedDrawCommand

@InternalComposeUiApi
data class RecordedLineCommand(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val paint: RecordedPaint,
    val strokeWidth: Float,
    val strokeCap: RecordedStrokeCap = RecordedStrokeCap.Butt,
    val pathEffect: RecordedDashPathEffect? = null,
) : RecordedDrawCommand

@InternalComposeUiApi
data class RecordedArcCommand(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val startAngle: Float,
    val sweepAngle: Float,
    val useCenter: Boolean,
    val paint: RecordedPaint,
    val style: RecordedDrawStyle,
    val strokeWidth: Float = 0f,
    val strokeCap: RecordedStrokeCap = RecordedStrokeCap.Butt,
) : RecordedDrawCommand

@InternalComposeUiApi
data class RecordedPathCommand(
    val segments: List<RecordedPathSegment>,
    val boundsLeft: Float,
    val boundsTop: Float,
    val boundsRight: Float,
    val boundsBottom: Float,
    val paint: RecordedPaint,
    val style: RecordedDrawStyle,
    val strokeWidth: Float = 0f,
    val strokeCap: RecordedStrokeCap = RecordedStrokeCap.Butt,
    val strokeJoin: RecordedStrokeJoin = RecordedStrokeJoin.Miter,
    val strokeMiterLimit: Float = 4f,
    val fillType: RecordedPathFillType = RecordedPathFillType.NonZero,
    val pathEffect: RecordedDashPathEffect? = null,
) : RecordedDrawCommand

@InternalComposeUiApi
data class RecordedDashPathEffect(
    val intervals: FloatArray,
    val phase: Float,
)

@InternalComposeUiApi
data class RecordedVerticesCommand(
    val vertexMode: VertexMode,
    val positions: FloatArray,
    val colors: IntArray,
    val indices: ShortArray,
    val alpha: Float,
    val boundsLeft: Float,
    val boundsTop: Float,
    val boundsRight: Float,
    val boundsBottom: Float,
    val transform: RecordedTransform = RecordedTransform(),
) : RecordedDrawCommand

@InternalComposeUiApi
sealed interface RecordedPaint

@InternalComposeUiApi
data class RecordedColorPaint(
    val color: Color,
) : RecordedPaint

@InternalComposeUiApi
data class RecordedShaderPaint(
    val shader: RecordedShader,
    val alpha: Float,
) : RecordedPaint

@InternalComposeUiApi
sealed interface RecordedShader

@InternalComposeUiApi
data class RecordedLinearGradientShader(
    val from: Offset,
    val to: Offset,
    val colors: List<Color>,
    val colorStops: List<Float>?,
    val tileMode: TileMode,
    val localMatrix: Matrix? = null,
) : RecordedShader

@InternalComposeUiApi
data class RecordedRadialGradientShader(
    val center: Offset,
    val radius: Float,
    val colors: List<Color>,
    val colorStops: List<Float>?,
    val tileMode: TileMode,
    val localMatrix: Matrix? = null,
) : RecordedShader

@InternalComposeUiApi
data class RecordedSweepGradientShader(
    val center: Offset,
    val colors: List<Color>,
    val colorStops: List<Float>?,
    val localMatrix: Matrix? = null,
) : RecordedShader

@InternalComposeUiApi
data class RecordedImageShader(
    val image: ImageBitmap,
    val tileModeX: TileMode,
    val tileModeY: TileMode,
    val localMatrix: Matrix? = null,
) : RecordedShader

@InternalComposeUiApi
data class RecordedCompositeShader(
    val destination: RecordedShader,
    val source: RecordedShader,
    val blendMode: BlendMode,
    val localMatrix: Matrix? = null,
) : RecordedShader

@InternalComposeUiApi
data class RecordedImageCommand(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val image: ImageBitmap,
    val srcLeft: Int = 0,
    val srcTop: Int = 0,
    val srcRight: Int = image.width,
    val srcBottom: Int = image.height,
    val tintColor: Color? = null,
) : RecordedDrawCommand

@InternalComposeUiApi
data class RecordedTextCommand(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val drawLeft: Float = left,
    val drawTop: Float = top,
    val drawRight: Float = right,
    val drawBottom: Float = bottom,
    val paintLeft: Float = drawLeft,
    val paintTop: Float = drawTop,
    val paintRight: Float = drawRight,
    val paintBottom: Float = drawBottom,
    val text: String,
    val color: Color,
    val paint: RecordedPaint = RecordedColorPaint(color),
    val size: Size,
    val fontSize: Float,
    val baseline: Float,
    val fontFamilyName: String? = null,
    val fontWeight: Int = 400,
    val fontStyle: Int = 0,
    val letterSpacing: Float = 0f,
    val horizontalAlignment: Float = 0f,
) : RecordedDrawCommand

@InternalComposeUiApi
enum class RecordedDrawStyle {
    Fill,
    Stroke,
}

@InternalComposeUiApi
enum class RecordedStrokeCap {
    Butt,
    Round,
    Square,
}

@InternalComposeUiApi
enum class RecordedStrokeJoin {
    Miter,
    Round,
    Bevel,
}

@InternalComposeUiApi
enum class RecordedPathFillType {
    NonZero,
    EvenOdd,
}

@InternalComposeUiApi
sealed interface RecordedPathSegment

@InternalComposeUiApi
data class RecordedPathMove(val x: Float, val y: Float) : RecordedPathSegment

@InternalComposeUiApi
data class RecordedPathLine(val x: Float, val y: Float) : RecordedPathSegment

@InternalComposeUiApi
data class RecordedPathQuadratic(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
) : RecordedPathSegment

@InternalComposeUiApi
data class RecordedPathCubic(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val x3: Float,
    val y3: Float,
) : RecordedPathSegment

@InternalComposeUiApi
data object RecordedPathClose : RecordedPathSegment
