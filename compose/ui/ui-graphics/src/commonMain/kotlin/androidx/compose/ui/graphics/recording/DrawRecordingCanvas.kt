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

@file:OptIn(InternalComposeUiApi::class)

package androidx.compose.ui.graphics.recording

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendModeColorFilter
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.DashPathEffect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PathIterator
import androidx.compose.ui.graphics.PathSegment
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Vertices
import androidx.compose.ui.graphics.VertexMode
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@InternalComposeUiApi
class DrawRecordingCanvas : Canvas, TextDrawRecorder {
    private val _commands = mutableListOf<RecordedDrawCommand>()
    val commands: List<RecordedDrawCommand>
        get() = _commands
    private val transformStack = mutableListOf(TransformState())
    private var transform = TransformState()
    private val clipStack = mutableListOf<Rect?>()
    private var clipRect: Rect? = null

    fun reset() {
        _commands.clear()
        transformStack.clear()
        transformStack.add(TransformState())
        transform = TransformState()
        clipStack.clear()
        clipRect = null
    }

    fun copyCommandsTo(destination: MutableList<RecordedDrawCommand>) {
        destination.clear()
        destination.addAll(_commands)
    }

    override fun save() {
        transformStack.add(transform)
        clipStack.add(clipRect)
        _commands.add(RecordedSaveCommand)
    }

    override fun restore() {
        transform = transformStack.removeLastOrNull() ?: TransformState()
        clipRect = clipStack.removeLastOrNull()
        _commands.add(RecordedRestoreCommand)
    }

    override fun saveLayer(bounds: Rect, paint: Paint) {
        save()
    }

    override fun translate(dx: Float, dy: Float) {
        transform = transform.concat(
            TransformState(
                translateX = dx,
                translateY = dy,
            )
        )
    }

    override fun scale(sx: Float, sy: Float) {
        transform = transform.concat(
            TransformState(
                scaleXToX = sx,
                scaleYToY = sy,
            )
        )
    }

    override fun rotate(degrees: Float) {
        val radians = degrees * (PI.toFloat() / 180f)
        val cos = cos(radians)
        val sin = sin(radians)
        transform = transform.concat(
            TransformState(
                scaleXToX = cos,
                scaleXToY = sin,
                scaleYToX = -sin,
                scaleYToY = cos,
            )
        )
    }

    override fun skew(sx: Float, sy: Float) {
        transform = transform.concat(
            TransformState(
                scaleXToY = sy,
                scaleYToX = sx,
            )
        )
    }

    override fun concat(matrix: Matrix) {
        transform = transform.concat(matrix.toTransformState())
    }

    override fun clipRect(left: Float, top: Float, right: Float, bottom: Float, clipOp: ClipOp) {
        val mapped = transform.mapRect(left, top, right, bottom)
        clipRect = when (clipOp) {
            ClipOp.Intersect -> clipRect?.intersect(mapped) ?: mapped
            else -> clipRect
        }
        if (clipOp == ClipOp.Intersect) {
            _commands.add(
                RecordedClipRectCommand(
                    left = mapped.left,
                    top = mapped.top,
                    right = mapped.right,
                    bottom = mapped.bottom,
                )
            )
        }
    }

    override fun clipPath(path: Path, clipOp: ClipOp) {
        if (clipOp != ClipOp.Intersect || path.isEmpty) {
            return
        }
        val segments = path.recordedSegments()
        if (segments.isEmpty()) {
            return
        }
        val bounds = transform.mapRect(path.getBounds())
        clipRect = clipRect?.intersect(bounds) ?: bounds
        _commands.add(
            RecordedClipPathCommand(
                segments = segments,
                fillType = path.fillType.toRecordedPathFillType(),
            )
        )
    }

    override fun drawLine(p1: Offset, p2: Offset, paint: Paint) {
        val recordedPaint = paint.recordablePaint() ?: return
        if (paint.strokeWidth <= 0f) {
            return
        }
        val start = transform.mapOffset(p1)
        val end = transform.mapOffset(p2)
        val command = RecordedLineCommand(
            x1 = start.x,
            y1 = start.y,
            x2 = end.x,
            y2 = end.y,
            paint = recordedPaint,
            strokeWidth = transform.mapStrokeWidth(paint.strokeWidth),
            strokeCap = paint.strokeCap.toRecordedStrokeCap(),
            pathEffect = paint.recordableDashPathEffect(),
        )
        if (command.isOutside(clipRect)) return
        _commands.add(command)
    }

    override fun drawRect(left: Float, top: Float, right: Float, bottom: Float, paint: Paint) {
        recordShape(
            paint = paint.recordablePaint() ?: return,
            style = paint.recordableStyle() ?: return,
            strokeWidth = paint.strokeWidth,
        ) { recordedPaint, style, strokeWidth ->
            val rect = transform.mapRect(left, top, right, bottom)
            RecordedRectCommand(
                left = rect.left,
                top = rect.top,
                right = rect.right,
                bottom = rect.bottom,
                paint = recordedPaint,
                style = style,
                strokeWidth = transform.mapStrokeWidth(strokeWidth),
                strokeCap = paint.strokeCap.toRecordedStrokeCap(),
                strokeJoin = paint.strokeJoin.toRecordedStrokeJoin(),
                strokeMiterLimit = paint.strokeMiterLimit,
                pathEffect = paint.recordableDashPathEffect(),
            )
        }
    }

    override fun drawRoundRect(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        radiusX: Float,
        radiusY: Float,
        paint: Paint
    ) {
        recordShape(
            paint = paint.recordablePaint() ?: return,
            style = paint.recordableStyle() ?: return,
            strokeWidth = paint.strokeWidth,
        ) { recordedPaint, style, strokeWidth ->
            val rect = transform.mapRect(left, top, right, bottom)
            RecordedRoundRectCommand(
                left = rect.left,
                top = rect.top,
                right = rect.right,
                bottom = rect.bottom,
                radiusX = radiusX * transform.scaleX,
                radiusY = radiusY * transform.scaleY,
                paint = recordedPaint,
                style = style,
                strokeWidth = transform.mapStrokeWidth(strokeWidth),
                strokeCap = paint.strokeCap.toRecordedStrokeCap(),
                strokeJoin = paint.strokeJoin.toRecordedStrokeJoin(),
                strokeMiterLimit = paint.strokeMiterLimit,
                pathEffect = paint.recordableDashPathEffect(),
            )
        }
    }

    override fun drawOval(left: Float, top: Float, right: Float, bottom: Float, paint: Paint) {
        recordShape(
            paint = paint.recordablePaint() ?: return,
            style = paint.recordableStyle() ?: return,
            strokeWidth = paint.strokeWidth,
        ) { recordedPaint, style, strokeWidth ->
            val rect = transform.mapRect(left, top, right, bottom)
            RecordedOvalCommand(
                left = rect.left,
                top = rect.top,
                right = rect.right,
                bottom = rect.bottom,
                paint = recordedPaint,
                style = style,
                strokeWidth = transform.mapStrokeWidth(strokeWidth),
                strokeCap = paint.strokeCap.toRecordedStrokeCap(),
                strokeJoin = paint.strokeJoin.toRecordedStrokeJoin(),
                strokeMiterLimit = paint.strokeMiterLimit,
                pathEffect = paint.recordableDashPathEffect(),
            )
        }
    }

    override fun drawCircle(center: Offset, radius: Float, paint: Paint) {
        drawOval(
            left = center.x - radius,
            top = center.y - radius,
            right = center.x + radius,
            bottom = center.y + radius,
            paint = paint,
        )
    }

    override fun drawArc(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        startAngle: Float,
        sweepAngle: Float,
        useCenter: Boolean,
        paint: Paint
    ) {
        recordShape(
            paint = paint.recordablePaint() ?: return,
            style = paint.recordableStyle() ?: return,
            strokeWidth = paint.strokeWidth,
        ) { recordedPaint, style, strokeWidth ->
            val rect = transform.mapRect(left, top, right, bottom)
            RecordedArcCommand(
                left = rect.left,
                top = rect.top,
                right = rect.right,
                bottom = rect.bottom,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = useCenter,
                paint = recordedPaint,
                style = style,
                strokeWidth = transform.mapStrokeWidth(strokeWidth),
                strokeCap = paint.strokeCap.toRecordedStrokeCap(),
            )
        }
    }

    override fun drawPath(path: Path, paint: Paint) {
        val recordedPaint = paint.recordablePaint() ?: return
        val style = paint.recordableStyle() ?: return
        val segments = path.recordedSegments()
        if (segments.isEmpty()) return
        val bounds = transform.mapRect(path.getBounds())
        val command = RecordedPathCommand(
            segments = segments,
            boundsLeft = bounds.left,
            boundsTop = bounds.top,
            boundsRight = bounds.right,
            boundsBottom = bounds.bottom,
            paint = recordedPaint,
            style = style,
            strokeWidth = transform.mapStrokeWidth(paint.strokeWidth),
            strokeCap = paint.strokeCap.toRecordedStrokeCap(),
            strokeJoin = paint.strokeJoin.toRecordedStrokeJoin(),
            strokeMiterLimit = paint.strokeMiterLimit,
            fillType = path.fillType.toRecordedPathFillType(),
            pathEffect = paint.recordableDashPathEffect(),
        )
        if (command.isOutside(clipRect)) return
        _commands.add(command)
    }

    override fun drawImage(image: ImageBitmap, topLeftOffset: Offset, paint: Paint) {
        val rect = transform.mapRect(
            left = topLeftOffset.x,
            top = topLeftOffset.y,
            right = topLeftOffset.x + image.width,
            bottom = topLeftOffset.y + image.height,
        )
        val command = RecordedImageCommand(
            left = rect.left,
            top = rect.top,
            right = rect.right,
            bottom = rect.bottom,
            image = image,
            srcLeft = 0,
            srcTop = 0,
            srcRight = image.width,
            srcBottom = image.height,
            tintColor = paint.tintColor(),
        )
        if (command.isOutside(clipRect)) return
        _commands.add(command)
    }

    override fun drawImageRect(
        image: ImageBitmap,
        srcOffset: IntOffset,
        srcSize: IntSize,
        dstOffset: IntOffset,
        dstSize: IntSize,
        paint: Paint
    ) {
        val rect = transform.mapRect(
            left = dstOffset.x.toFloat(),
            top = dstOffset.y.toFloat(),
            right = dstOffset.x.toFloat() + dstSize.width,
            bottom = dstOffset.y.toFloat() + dstSize.height,
        )
        val command = RecordedImageCommand(
            left = rect.left,
            top = rect.top,
            right = rect.right,
            bottom = rect.bottom,
            image = image,
            srcLeft = srcOffset.x,
            srcTop = srcOffset.y,
            srcRight = srcOffset.x + srcSize.width,
            srcBottom = srcOffset.y + srcSize.height,
            tintColor = paint.tintColor(),
        )
        if (command.isOutside(clipRect)) return
        _commands.add(command)
    }

    override fun drawPoints(pointMode: PointMode, points: List<Offset>, paint: Paint) {
        val recordedPaint = paint.recordablePaint() ?: return
        val strokeWidth = transform.mapStrokeWidth(paint.strokeWidth.takeIf { it > 0f } ?: 1f)
        when (pointMode) {
            PointMode.Points -> {
                recordPoints(points, strokeWidth, paint.strokeCap.toRecordedStrokeCap(), recordedPaint)
            }
            PointMode.Lines -> {
                val strokeCap = paint.strokeCap.toRecordedStrokeCap()
                var index = 0
                while (index + 1 < points.size) {
                    recordLine(
                        x1 = points[index].x,
                        y1 = points[index].y,
                        x2 = points[index + 1].x,
                        y2 = points[index + 1].y,
                        paint = recordedPaint,
                        strokeWidth = strokeWidth,
                        strokeCap = strokeCap,
                    )
                    index += 2
                }
            }
            PointMode.Polygon -> {
                val strokeCap = paint.strokeCap.toRecordedStrokeCap()
                var index = 0
                while (index + 1 < points.size) {
                    recordLine(
                        x1 = points[index].x,
                        y1 = points[index].y,
                        x2 = points[index + 1].x,
                        y2 = points[index + 1].y,
                        paint = recordedPaint,
                        strokeWidth = strokeWidth,
                        strokeCap = strokeCap,
                    )
                    index += 1
                }
            }
        }
    }

    override fun drawRawPoints(pointMode: PointMode, points: FloatArray, paint: Paint) {
        if (points.size < 2) return
        val recordedPaint = paint.recordablePaint() ?: return
        val strokeWidth = transform.mapStrokeWidth(paint.strokeWidth.takeIf { it > 0f } ?: 1f)
        when (pointMode) {
            PointMode.Points -> {
                recordRawPoints(points, strokeWidth, paint.strokeCap.toRecordedStrokeCap(), recordedPaint)
            }
            PointMode.Lines -> {
                var index = 0
                while (index + 3 < points.size) {
                    recordLine(
                        x1 = points[index],
                        y1 = points[index + 1],
                        x2 = points[index + 2],
                        y2 = points[index + 3],
                        paint = recordedPaint,
                        strokeWidth = strokeWidth,
                        strokeCap = paint.strokeCap.toRecordedStrokeCap(),
                    )
                    index += 4
                }
            }
            PointMode.Polygon -> {
                var index = 0
                while (index + 3 < points.size) {
                    recordLine(
                        x1 = points[index],
                        y1 = points[index + 1],
                        x2 = points[index + 2],
                        y2 = points[index + 3],
                        paint = recordedPaint,
                        strokeWidth = strokeWidth,
                        strokeCap = paint.strokeCap.toRecordedStrokeCap(),
                    )
                    index += 2
                }
            }
        }
    }

    override fun drawVertices(vertices: Vertices, blendMode: BlendMode, paint: Paint) {
        if (vertices.vertexMode != VertexMode.Triangles) {
            return
        }
        if (blendMode != BlendMode.Dst && !blendMode.isRecordableVisualBlendMode()) {
            return
        }
        if (paint.colorFilter != null || paint.pathEffect != null || paint.shader != null) {
            return
        }
        val positions = vertices.positions
        val vertexCount = positions.size / 2
        if (vertexCount < 3 || vertices.colors.size < vertexCount || vertices.indices.size < 3) {
            return
        }

        val bounds = transform.mapRect(
            Rect(
                left = vertices.boundsLeft,
                top = vertices.boundsTop,
                right = vertices.boundsRight,
                bottom = vertices.boundsBottom,
            )
        )
        val command = RecordedVerticesCommand(
            vertexMode = vertices.vertexMode,
            positions = positions,
            colors = vertices.colors,
            indices = vertices.indices,
            alpha = paint.alpha.coerceIn(0f, 1f),
            boundsLeft = bounds.left,
            boundsTop = bounds.top,
            boundsRight = bounds.right,
            boundsBottom = bounds.bottom,
            transform = transform.toRecordedTransform(),
        )
        if (command.isOutside(clipRect)) return
        _commands.add(command)
    }

    fun recordLayer(command: RecordedLayerCommand) {
        val mapped =
            if (transform.isIdentity) {
                command
            } else {
                command.withTransform(transform.toRecordedTransform())
            }
        if (mapped.isOutside(clipRect)) return
        _commands.add(mapped)
    }

    override fun recordText(
        text: String,
        color: Color,
        size: Size,
        fontSize: Float,
        baseline: Float,
        fontFamilyName: String?,
        fontWeight: Int,
        fontStyle: Int,
        letterSpacing: Float,
        paint: Paint?,
        left: Float,
        top: Float,
        drawLeft: Float,
        drawTop: Float,
        drawSize: Size,
        paintLeft: Float,
        paintTop: Float,
        paintSize: Size,
        horizontalAlignment: Float,
    ) {
        if (text.isEmpty() || size.isEmpty() || drawSize.isEmpty() || paintSize.isEmpty()) {
            return
        }
        val recordedPaint = paint?.recordablePaint() ?: RecordedColorPaint(color)
        val rect = transform.mapRect(left, top, left + size.width, top + size.height)
        val drawRect = transform.mapRect(
            drawLeft,
            drawTop,
            drawLeft + drawSize.width,
            drawTop + drawSize.height
        )
        val paintRect = transform.mapRect(
            paintLeft,
            paintTop,
            paintLeft + paintSize.width,
            paintTop + paintSize.height
        )
        val command = RecordedTextCommand(
            left = rect.left,
            top = rect.top,
            right = rect.right,
            bottom = rect.bottom,
            drawLeft = drawRect.left,
            drawTop = drawRect.top,
            drawRight = drawRect.right,
            drawBottom = drawRect.bottom,
            paintLeft = paintRect.left,
            paintTop = paintRect.top,
            paintRight = paintRect.right,
            paintBottom = paintRect.bottom,
            text = text,
            color = color,
            paint = recordedPaint,
            size = size,
            fontSize = fontSize,
            baseline = baseline * transform.scaleY,
            fontFamilyName = fontFamilyName,
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            letterSpacing = letterSpacing * transform.scaleX,
            horizontalAlignment = horizontalAlignment.coerceIn(0f, 1f),
        )
        if (command.isOutside(clipRect)) return
        _commands.add(command)
    }

    override fun enableZ() = Unit

    override fun disableZ() = Unit

    private inline fun recordShape(
        paint: RecordedPaint,
        style: RecordedDrawStyle,
        strokeWidth: Float,
        create: (RecordedPaint, RecordedDrawStyle, Float) -> RecordedDrawCommand,
    ) {
        val command = create(paint, style, strokeWidth)
        if (command.isOutside(clipRect)) return
        _commands.add(command)
    }

    private fun recordPoints(
        points: List<Offset>,
        strokeWidth: Float,
        strokeCap: RecordedStrokeCap,
        paint: RecordedPaint,
    ) {
        if (points.isEmpty()) return
        val mappedPoints = FloatArray(points.size * 2)
        var index = 0
        while (index < points.size) {
            val point = transform.mapOffset(points[index])
            val offset = index * 2
            mappedPoints[offset] = point.x
            mappedPoints[offset + 1] = point.y
            index += 1
        }
        recordMappedPoints(mappedPoints, strokeWidth, strokeCap, paint)
    }

    private fun recordRawPoints(
        points: FloatArray,
        strokeWidth: Float,
        strokeCap: RecordedStrokeCap,
        paint: RecordedPaint,
    ) {
        val count = points.size / 2
        if (count == 0) return
        val mappedPoints = FloatArray(count * 2)
        var index = 0
        while (index < mappedPoints.size) {
            val point = transform.mapOffset(points[index], points[index + 1])
            mappedPoints[index] = point.x
            mappedPoints[index + 1] = point.y
            index += 2
        }
        recordMappedPoints(mappedPoints, strokeWidth, strokeCap, paint)
    }

    private fun recordMappedPoints(
        points: FloatArray,
        strokeWidth: Float,
        strokeCap: RecordedStrokeCap,
        paint: RecordedPaint,
    ) {
        val command = RecordedPointsCommand(
            points = points,
            paint = paint,
            strokeWidth = strokeWidth,
            strokeCap = strokeCap,
        )
        if (command.isOutside(clipRect)) return
        _commands.add(command)
    }

    private fun recordPoint(x: Float, y: Float, strokeWidth: Float, paint: RecordedPaint) {
        val center = transform.mapOffset(x, y)
        val halfStroke = strokeWidth * 0.5f
        val command = RecordedOvalCommand(
            left = center.x - halfStroke,
            top = center.y - halfStroke,
            right = center.x + halfStroke,
            bottom = center.y + halfStroke,
            paint = paint,
            style = RecordedDrawStyle.Fill,
            strokeWidth = 0f,
        )
        if (command.isOutside(clipRect)) return
        _commands.add(command)
    }

    private fun recordLine(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        paint: RecordedPaint,
        strokeWidth: Float,
        strokeCap: RecordedStrokeCap,
    ) {
        val start = transform.mapOffset(x1, y1)
        val end = transform.mapOffset(x2, y2)
        val command = RecordedLineCommand(
            x1 = start.x,
            y1 = start.y,
            x2 = end.x,
            y2 = end.y,
            paint = paint,
            strokeWidth = strokeWidth,
            strokeCap = strokeCap,
        )
        if (command.isOutside(clipRect)) return
        _commands.add(command)
    }

    private fun Paint.recordablePaint(): RecordedPaint? {
        if (
            colorFilter != null ||
            pathEffect != null && pathEffect !is DashPathEffect ||
            !blendMode.isRecordableVisualBlendMode()
        ) {
            return null
        }
        val shader = shader
        return if (shader != null) {
            if (pathEffect != null) return null
            val recordedShader = shader.recordedShader()?.map(transform) ?: return null
            val resolvedAlpha = if (alpha.isNaN()) 1f else alpha.coerceIn(0f, 1f)
            RecordedShaderPaint(recordedShader, resolvedAlpha)
        } else {
            RecordedColorPaint(color)
        }
    }

    private fun Paint.recordableDashPathEffect(): RecordedDashPathEffect? {
        val dash = pathEffect as? DashPathEffect ?: return null
        val scale = transform.mapStrokeWidth(1f)
        val intervals = dash.intervals
        if (intervals.size < 2 || intervals.size % 2 != 0) return null
        return RecordedDashPathEffect(
            intervals = FloatArray(intervals.size) { index -> intervals[index] * scale },
            phase = dash.phase * scale,
        )
    }

    private fun BlendMode.isRecordableVisualBlendMode(): Boolean =
        this == BlendMode.SrcOver ||
            this == BlendMode.Xor

    private fun Paint.recordableStyle(): RecordedDrawStyle? = when (style) {
        PaintingStyle.Fill -> RecordedDrawStyle.Fill
        PaintingStyle.Stroke -> RecordedDrawStyle.Stroke
        else -> null
    }

    private fun Paint.tintColor(): Color? =
        (colorFilter as? BlendModeColorFilter)?.color?.takeIf(Color::isSpecified)

    private fun Color.modulate(alpha: Float): Color =
        if (alpha == 1f) this else copy(alpha = this.alpha * alpha)

    private fun RecordedShader.map(transform: TransformState): RecordedShader = when (this) {
        is RecordedLinearGradientShader -> copy(
            from = transform.mapShaderOffset(from, localMatrix),
            to = transform.mapShaderOffset(to, localMatrix),
            localMatrix = null,
        )
        is RecordedRadialGradientShader -> copy(
            center = transform.mapShaderOffset(center, localMatrix),
            radius = radius * maxOf(transform.scaleX, transform.scaleY),
            localMatrix = null,
        )
        is RecordedSweepGradientShader -> copy(
            center = transform.mapShaderOffset(center, localMatrix),
            localMatrix = null,
        )
        is RecordedImageShader -> copy(localMatrix = localMatrix?.copyMatrix())
        is RecordedCompositeShader -> copy(
            destination = destination.map(transform),
            source = source.map(transform),
            localMatrix = null,
        )
    }

    private fun Matrix.copyMatrix(): Matrix =
        Matrix(values.copyOf())

    private fun Path.recordedSegments(): List<RecordedPathSegment> {
        val iterator = PathIterator(
            path = this,
            conicEvaluation = PathIterator.ConicEvaluation.AsQuadratics,
        )
        val points = FloatArray(8)
        val segments = ArrayList<RecordedPathSegment>(iterator.calculateSize())
        while (true) {
            when (iterator.next(points)) {
                PathSegment.Type.Move -> {
                    val point = transform.mapOffset(Offset(points[0], points[1]))
                    segments.add(RecordedPathMove(point.x, point.y))
                }
                PathSegment.Type.Line -> {
                    val point = transform.mapOffset(Offset(points[2], points[3]))
                    segments.add(RecordedPathLine(point.x, point.y))
                }
                PathSegment.Type.Quadratic,
                PathSegment.Type.Conic -> {
                    val control = transform.mapOffset(Offset(points[2], points[3]))
                    val end = transform.mapOffset(Offset(points[4], points[5]))
                    segments.add(
                        RecordedPathQuadratic(
                            x1 = control.x,
                            y1 = control.y,
                            x2 = end.x,
                            y2 = end.y,
                        )
                    )
                }
                PathSegment.Type.Cubic -> {
                    val control1 = transform.mapOffset(Offset(points[2], points[3]))
                    val control2 = transform.mapOffset(Offset(points[4], points[5]))
                    val end = transform.mapOffset(Offset(points[6], points[7]))
                    segments.add(
                        RecordedPathCubic(
                            x1 = control1.x,
                            y1 = control1.y,
                            x2 = control2.x,
                            y2 = control2.y,
                            x3 = end.x,
                            y3 = end.y,
                        )
                    )
                }
                PathSegment.Type.Close -> segments.add(RecordedPathClose)
                PathSegment.Type.Done -> return segments
            }
        }
    }

    private fun RecordedDrawCommand.isOutside(clipRect: Rect?): Boolean {
        if (clipRect == null) return false
        return when (this) {
            RecordedSaveCommand,
            RecordedRestoreCommand,
            is RecordedClipRectCommand,
            is RecordedClipPathCommand -> false
            is RecordedLayerCommand -> isRectOutsideClip(left, top, left + width, top + height, clipRect)
            is RecordedRectCommand -> isRectOutsideClip(left, top, right, bottom, clipRect)
            is RecordedRoundRectCommand -> isRectOutsideClip(left, top, right, bottom, clipRect)
            is RecordedOvalCommand -> isRectOutsideClip(left, top, right, bottom, clipRect)
            is RecordedPointsCommand -> isRectOutsideClip(boundsRect(strokeWidth), clipRect)
            is RecordedLineCommand -> {
                val halfStroke = strokeWidth * 0.5f
                isRectOutsideClip(
                    left = minOf(x1, x2) - halfStroke,
                    top = minOf(y1, y2) - halfStroke,
                    right = maxOf(x1, x2) + halfStroke,
                    bottom = maxOf(y1, y2) + halfStroke,
                    clipRect = clipRect,
                )
            }
            is RecordedArcCommand -> isRectOutsideClip(left, top, right, bottom, clipRect)
            is RecordedPathCommand -> {
                val halfStroke = strokeWidth * 0.5f
                isRectOutsideClip(
                    left = boundsLeft - halfStroke,
                    top = boundsTop - halfStroke,
                    right = boundsRight + halfStroke,
                    bottom = boundsBottom + halfStroke,
                    clipRect = clipRect,
                )
            }
            is RecordedVerticesCommand -> isRectOutsideClip(
                boundsLeft,
                boundsTop,
                boundsRight,
                boundsBottom,
                clipRect,
            )
            is RecordedImageCommand -> isRectOutsideClip(left, top, right, bottom, clipRect)
            is RecordedTextCommand -> isRectOutsideClip(left, top, right, bottom, clipRect)
        }
    }

    private fun RecordedPointsCommand.boundsRect(strokeWidth: Float): Rect {
        val halfStroke = strokeWidth * 0.5f
        var left = Float.POSITIVE_INFINITY
        var top = Float.POSITIVE_INFINITY
        var right = Float.NEGATIVE_INFINITY
        var bottom = Float.NEGATIVE_INFINITY
        var index = 0
        while (index + 1 < points.size) {
            val x = points[index]
            val y = points[index + 1]
            left = minOf(left, x - halfStroke)
            top = minOf(top, y - halfStroke)
            right = maxOf(right, x + halfStroke)
            bottom = maxOf(bottom, y + halfStroke)
            index += 2
        }
        return Rect(left, top, right, bottom)
    }

    private fun isRectOutsideClip(rect: Rect, clipRect: Rect): Boolean =
        isRectOutsideClip(rect.left, rect.top, rect.right, rect.bottom, clipRect)

    private fun isRectOutsideClip(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        clipRect: Rect,
    ): Boolean =
        right <= clipRect.left ||
            left >= clipRect.right ||
            bottom <= clipRect.top ||
            top >= clipRect.bottom

    private fun StrokeCap.toRecordedStrokeCap(): RecordedStrokeCap = when (this) {
        StrokeCap.Round -> RecordedStrokeCap.Round
        StrokeCap.Square -> RecordedStrokeCap.Square
        else -> RecordedStrokeCap.Butt
    }

    private fun StrokeJoin.toRecordedStrokeJoin(): RecordedStrokeJoin = when (this) {
        StrokeJoin.Round -> RecordedStrokeJoin.Round
        StrokeJoin.Bevel -> RecordedStrokeJoin.Bevel
        else -> RecordedStrokeJoin.Miter
    }

    private fun PathFillType.toRecordedPathFillType(): RecordedPathFillType = when (this) {
        PathFillType.EvenOdd -> RecordedPathFillType.EvenOdd
        else -> RecordedPathFillType.NonZero
    }

    private fun RecordedLayerCommand.withTransform(parentTransform: RecordedTransform) =
        copy(transform = transform.concat(parentTransform))

    private fun RecordedTransform.concat(other: RecordedTransform): RecordedTransform =
        RecordedTransform(
            scaleXToX = scaleXToX * other.scaleXToX + scaleYToX * other.scaleXToY,
            scaleXToY = scaleXToY * other.scaleXToX + scaleYToY * other.scaleXToY,
            scaleYToX = scaleXToX * other.scaleYToX + scaleYToX * other.scaleYToY,
            scaleYToY = scaleXToY * other.scaleYToX + scaleYToY * other.scaleYToY,
            translateX = scaleXToX * other.translateX + scaleYToX * other.translateY + translateX,
            translateY = scaleXToY * other.translateX + scaleYToY * other.translateY + translateY,
        )

    private data class TransformState(
        val scaleXToX: Float = 1f,
        val scaleXToY: Float = 0f,
        val scaleYToX: Float = 0f,
        val scaleYToY: Float = 1f,
        val translateX: Float = 0f,
        val translateY: Float = 0f,
    ) {
        val isIdentity: Boolean
            get() = scaleXToX == 1f &&
                scaleXToY == 0f &&
                scaleYToX == 0f &&
                scaleYToY == 1f &&
                translateX == 0f &&
                translateY == 0f

        val scaleX: Float
            get() = kotlin.math.sqrt(scaleXToX * scaleXToX + scaleXToY * scaleXToY)

        val scaleY: Float
            get() = kotlin.math.sqrt(scaleYToX * scaleYToX + scaleYToY * scaleYToY)

        fun mapRect(left: Float, top: Float, right: Float, bottom: Float): Rect {
            val topLeftX = mapX(left, top)
            val topLeftY = mapY(left, top)
            val bottomLeftX = mapX(left, bottom)
            val bottomLeftY = mapY(left, bottom)
            val topRightX = mapX(right, top)
            val topRightY = mapY(right, top)
            val bottomRightX = mapX(right, bottom)
            val bottomRightY = mapY(right, bottom)
            return Rect(
                left = minOf(topLeftX, bottomLeftX, topRightX, bottomRightX),
                top = minOf(topLeftY, bottomLeftY, topRightY, bottomRightY),
                right = maxOf(topLeftX, bottomLeftX, topRightX, bottomRightX),
                bottom = maxOf(topLeftY, bottomLeftY, topRightY, bottomRightY),
            )
        }

        fun mapRect(rect: Rect): Rect =
            mapRect(rect.left, rect.top, rect.right, rect.bottom)

        fun mapOffset(offset: Offset): Offset =
            mapOffset(offset.x, offset.y)

        fun mapOffset(x: Float, y: Float): Offset =
            Offset(
                x = mapX(x, y),
                y = mapY(x, y),
            )

        private fun mapX(x: Float, y: Float): Float =
            x * scaleXToX + y * scaleYToX + translateX

        private fun mapY(x: Float, y: Float): Float =
            x * scaleXToY + y * scaleYToY + translateY

        fun mapShaderOffset(offset: Offset, localMatrix: Matrix?): Offset =
            mapOffset(localMatrix?.map(offset) ?: offset)

        fun mapStrokeWidth(strokeWidth: Float): Float =
            strokeWidth * maxOf(scaleX, scaleY)

        fun concat(other: TransformState): TransformState =
            TransformState(
                scaleXToX = scaleXToX * other.scaleXToX + scaleYToX * other.scaleXToY,
                scaleXToY = scaleXToY * other.scaleXToX + scaleYToY * other.scaleXToY,
                scaleYToX = scaleXToX * other.scaleYToX + scaleYToX * other.scaleYToY,
                scaleYToY = scaleXToY * other.scaleYToX + scaleYToY * other.scaleYToY,
                translateX = scaleXToX * other.translateX + scaleYToX * other.translateY + translateX,
                translateY = scaleXToY * other.translateX + scaleYToY * other.translateY + translateY,
            )

        fun toRecordedTransform(): RecordedTransform =
            RecordedTransform(
                scaleXToX = scaleXToX,
                scaleXToY = scaleXToY,
                scaleYToX = scaleYToX,
                scaleYToY = scaleYToY,
                translateX = translateX,
                translateY = translateY,
            )
    }

    private fun Matrix.toTransformState(): TransformState =
        TransformState(
            scaleXToX = this[0, 0],
            scaleXToY = this[0, 1],
            scaleYToX = this[1, 0],
            scaleYToY = this[1, 1],
            translateX = this[3, 0],
            translateY = this[3, 1],
        )
}
