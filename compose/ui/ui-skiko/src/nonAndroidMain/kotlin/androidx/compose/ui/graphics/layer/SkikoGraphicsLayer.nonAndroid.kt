/*
 * Copyright 2024 The Android Open Source Project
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

package androidx.compose.ui.graphics.layer

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isUnspecified
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.SkiaBackedCanvas
import androidx.compose.ui.graphics.asComposeCanvas
import androidx.compose.ui.graphics.asSkiaColorFilter
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.materializeSkiaPath
import androidx.compose.ui.graphics.platform.PlatformGraphicsLayer
import androidx.compose.ui.graphics.recording.DrawRecordingCanvas
import androidx.compose.ui.graphics.recording.NativeGraphicsRecording
import androidx.compose.ui.graphics.recording.RecordedClipPathCommand
import androidx.compose.ui.graphics.recording.RecordedDrawCommand
import androidx.compose.ui.graphics.recording.RecordedLayerClip
import androidx.compose.ui.graphics.recording.RecordedLayerCommand
import androidx.compose.ui.graphics.recording.RecordedLayerPathClip
import androidx.compose.ui.graphics.recording.RecordedLayerRectClip
import androidx.compose.ui.graphics.recording.RecordedLayerRoundRectClip
import androidx.compose.ui.graphics.recording.RecordedPathFillType
import androidx.compose.ui.graphics.skiaCanvas
import androidx.compose.ui.graphics.skiaImageFilter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toSkia
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import org.jetbrains.skia.Paint as SkPaint
import org.jetbrains.skia.Path as SkPath
import org.jetbrains.skia.Point
import org.jetbrains.skia.Rect as SkRect
import org.jetbrains.skiko.node.RenderNode
import org.jetbrains.skiko.node.RenderNodeContext

@OptIn(InternalComposeUiApi::class)
internal class SkikoGraphicsLayer(
    private val renderNodeContext: RenderNodeContext,
) : PlatformGraphicsLayer {
    private var renderNode: RenderNode? = null
    private val pictureDrawScope = CanvasDrawScope()

    private var topLeft: IntOffset = IntOffset.Zero
    private var size: IntSize = IntSize.Zero

    private var outsetLeft: Int = 0
    private var outsetTop: Int = 0
    private var outsetRight: Int = 0
    private var outsetBottom: Int = 0
    private var cachedLayerPaint: SkPaint? = null

    private var cachedOutline: Outline? = null
    private var cachedClip: Boolean = false
    private val nativeCommands = mutableListOf<RecordedDrawCommand>()
    private val nativeRecordingCanvas = DrawRecordingCanvas()
    private val nativeClipRecordingCanvas = DrawRecordingCanvas()
    private var cachedNativeLayerCommand: RecordedLayerCommand? = null

    override var compositingStrategy: CompositingStrategy = CompositingStrategy.Auto
        set(value) {
            field = value
            updateLayerProperties()
        }

    override var pivotOffset: Offset = Offset.Unspecified
        set(value) {
            field = value
            invalidateNativeLayerCommand()
            updateRenderNodePivot()
        }

    override var alpha: Float = 1f
        set(value) {
            field = value
            invalidateNativeLayerCommand()
            renderNode?.alpha = value
            updateLayerProperties()
        }

    override var scaleX: Float = 1f
        set(value) {
            field = value
            invalidateNativeLayerCommand()
            renderNode?.scaleX = value
        }

    override var scaleY: Float = 1f
        set(value) {
            field = value
            invalidateNativeLayerCommand()
            renderNode?.scaleY = value
        }

    override var translationX: Float = 0f
        set(value) {
            field = value
            invalidateNativeLayerCommand()
            renderNode?.translationX = value
        }

    override var translationY: Float = 0f
        set(value) {
            field = value
            invalidateNativeLayerCommand()
            renderNode?.translationY = value
        }

    override var shadowElevation: Float = 0f
        set(value) {
            field = value
            invalidateNativeLayerCommand()
            renderNode?.shadowElevation = value
        }

    override var ambientShadowColor: Color = Color.Black
        set(value) {
            field = value
            invalidateNativeLayerCommand()
            renderNode?.ambientShadowColor = value.toArgb()
        }

    override var spotShadowColor: Color = Color.Black
        set(value) {
            field = value
            invalidateNativeLayerCommand()
            renderNode?.spotShadowColor = value.toArgb()
        }

    override var blendMode: BlendMode = BlendMode.SrcOver
        set(value) {
            field = value
            updateLayerProperties()
        }

    override var colorFilter: ColorFilter? = null
        set(value) {
            field = value
            updateLayerProperties()
        }

    override var rotationX: Float = 0f
        set(value) {
            field = value
            renderNode?.rotationX = value
        }

    override var rotationY: Float = 0f
        set(value) {
            field = value
            renderNode?.rotationY = value
        }

    override var rotationZ: Float = 0f
        set(value) {
            field = value
            invalidateNativeLayerCommand()
            renderNode?.rotationZ = value
        }

    override var cameraDistance: Float = DefaultCameraDistance
        set(value) {
            field = value
            renderNode?.cameraDistance = value
        }

    override var renderEffect: RenderEffect? = null
        set(value) {
            field = value
            updateLayerProperties()
        }

    override fun setBounds(topLeft: IntOffset, size: IntSize) {
        this.topLeft = topLeft
        this.size = size
        invalidateNativeLayerCommand()
        updateRenderNodeBounds()
        updateRenderNodePivot()
    }

    override fun setOutline(outline: Outline?, clip: Boolean) {
        cachedOutline = outline
        cachedClip = clip
        invalidateNativeLayerCommand()
        applyOutline()
    }

    private fun applyOutline() {
        val renderNode = renderNode ?: return
        val outline = cachedOutline
        if (outline == null) {
            renderNode.clip = false
            renderNode.setClipPath(null)
        } else {
            renderNode.clip = cachedClip
            // The recorded content and the render node bounds are shifted by the outsets (see
            // record()/updateRenderNodeBounds()), so the clip outline has to be shifted to match.
            val dx = outsetLeft.toFloat()
            val dy = outsetTop.toFloat()
            when (outline) {
                is Outline.Rectangle -> renderNode.setClipRect(
                    outline.rect.left + dx,
                    outline.rect.top + dy,
                    outline.rect.right + dx,
                    outline.rect.bottom + dy,
                    antiAlias = true
                )
                is Outline.Rounded -> renderNode.setClipRRect(
                    outline.roundRect.left + dx,
                    outline.roundRect.top + dy,
                    outline.roundRect.right + dx,
                    outline.roundRect.bottom + dy,
                    floatArrayOf(
                        outline.roundRect.topLeftCornerRadius.x,
                        outline.roundRect.topLeftCornerRadius.y,
                        outline.roundRect.topRightCornerRadius.x,
                        outline.roundRect.topRightCornerRadius.y,
                        outline.roundRect.bottomRightCornerRadius.x,
                        outline.roundRect.bottomRightCornerRadius.y,
                        outline.roundRect.bottomLeftCornerRadius.x,
                        outline.roundRect.bottomLeftCornerRadius.y
                    ),
                    antiAlias = true
                )
                is Outline.Generic -> renderNode.setClipPath(
                    updatePathOutline(outline.path),
                    antiAlias = true
                )
            }
        }
    }

    private fun updatePathOutline(path: Path): SkPath =
        if (hasOutsets()) {
            Path().apply { addPath(path, outsetOffset()) }
        } else {
            path
        }.materializeSkiaPath()

    override fun record(
        density: Density,
        layoutDirection: LayoutDirection,
        layer: GraphicsLayer,
        block: DrawScope.() -> Unit,
    ) {
        if (NativeGraphicsRecording.enabled) {
            val recordingCanvas = nativeRecordingCanvas
            recordingCanvas.reset()
            if (outsetLeft > 0 || outsetTop > 0) {
                recordingCanvas.save()
                recordingCanvas.translate(outsetLeft.toFloat(), outsetTop.toFloat())
            }
            pictureDrawScope.draw(
                density = density,
                layoutDirection = layoutDirection,
                canvas = recordingCanvas,
                size = layer.size.toSize(),
                graphicsLayer = layer,
                block = block,
            )
            if (outsetLeft > 0 || outsetTop > 0) {
                recordingCanvas.restore()
            }
            recordingCanvas.copyCommandsTo(nativeCommands)
            invalidateNativeLayerCommand()
        } else {
            val renderNode = getOrCreateRenderNode()
            val recordingCanvas = renderNode.beginRecording()
            try {
                val composeCanvas = recordingCanvas.asComposeCanvas() as SkiaBackedCanvas
                if (outsetLeft > 0 || outsetTop > 0) {
                    composeCanvas.save()
                    composeCanvas.translate(outsetLeft.toFloat(), outsetTop.toFloat())
                }
                pictureDrawScope.draw(
                    density = density,
                    layoutDirection = layoutDirection,
                    canvas = composeCanvas,
                    size = layer.size.toSize(),
                    graphicsLayer = layer,
                    block = block,
                )
                if (outsetLeft > 0 || outsetTop > 0) {
                    composeCanvas.restore()
                }
            } finally {
                renderNode.endRecording()
            }
        }
    }

    override fun draw(canvas: Canvas) {
        if (canvas is DrawRecordingCanvas) {
            nativeRecordingLayer()?.let(canvas::recordLayer)
        } else {
            renderNode?.drawInto(canvas.skiaCanvas)
        }
    }

    override fun nativeRecordingLayer(): RecordedLayerCommand? {
        val commands = nativeCommands
        if (commands.isEmpty()) {
            return null
        }
        cachedNativeLayerCommand?.let { return it }
        val pivot =
            if (pivotOffset.isUnspecified) {
                Offset(size.width / 2f, size.height / 2f)
            } else {
                pivotOffset
            }
        return RecordedLayerCommand(
            commands = commands,
            left = topLeft.x.toFloat() - outsetLeft,
            top = topLeft.y.toFloat() - outsetTop,
            width = (size.width + outsetLeft + outsetRight).toFloat(),
            height = (size.height + outsetTop + outsetBottom).toFloat(),
            pivotX = pivot.x + outsetLeft,
            pivotY = pivot.y + outsetTop,
            alpha = alpha,
            scaleX = scaleX,
            scaleY = scaleY,
            translationX = translationX,
            translationY = translationY,
            rotationZ = rotationZ,
            clip = nativeLayerClip(),
            shadowElevation = shadowElevation,
            ambientShadowColor = ambientShadowColor,
            spotShadowColor = spotShadowColor,
            shadowClip = nativeLayerShadowClip(),
        ).also {
            cachedNativeLayerCommand = it
        }
    }

    override fun discardDisplayList() {
        renderNode?.close()
        renderNode = null
        nativeCommands.clear()
        cachedNativeLayerCommand = null
    }

    override fun setOutsets(left: Int, top: Int, right: Int, bottom: Int) {
        require(left >= 0 && top >= 0 && right >= 0 && bottom >= 0) {
            "Outsets cannot be negative! Left: $left, Top: $top, Right: $right, Bottom: $bottom"
        }
        if (left != outsetLeft || top != outsetTop || right != outsetRight || bottom != outsetBottom) {
            outsetLeft = left
            outsetTop = top
            outsetRight = right
            outsetBottom = bottom
            invalidateNativeLayerCommand()
            updateRenderNodeBounds()
            updateRenderNodePivot()
            // Re-apply the clip so its outset shift matches the new outsets even when the outline
            // itself did not change.
            applyOutline()
        }
    }

    private fun updateRenderNodeBounds() {
        renderNode?.bounds = SkRect.makeXYWH(
            topLeft.x.toFloat() - outsetLeft,
            topLeft.y.toFloat() - outsetTop,
            size.width.toFloat() + outsetLeft + outsetRight,
            size.height.toFloat() + outsetTop + outsetBottom
        )
    }

    private fun updateRenderNodePivot() {
        val renderNode = renderNode ?: return
        renderNode.pivot =
            if (pivotOffset.isUnspecified) {
                Point(
                    size.width / 2f + outsetLeft,
                    size.height / 2f + outsetTop
                )
            } else {
                Point(
                    pivotOffset.x + outsetLeft,
                    pivotOffset.y + outsetTop
                )
            }
    }

    private fun outsetOffset(): Offset = Offset(outsetLeft.toFloat(), outsetTop.toFloat())

    private fun updateLayerProperties() {
        val paint = if (requiresLayer()) {
            SkPaint().also {
                it.setAlphaf(alpha)
                it.imageFilter = renderEffect?.skiaImageFilter
                it.colorFilter = colorFilter?.asSkiaColorFilter()
                it.blendMode = blendMode.toSkia()
            }
        } else {
            null
        }
        cachedLayerPaint = paint
        renderNode?.layerPaint = paint
    }

    private fun getOrCreateRenderNode(): RenderNode {
        renderNode?.let { return it }
        return RenderNode(renderNodeContext).also { node ->
            renderNode = node
            node.alpha = alpha
            node.scaleX = scaleX
            node.scaleY = scaleY
            node.translationX = translationX
            node.translationY = translationY
            node.shadowElevation = shadowElevation
            node.ambientShadowColor = ambientShadowColor.toArgb()
            node.spotShadowColor = spotShadowColor.toArgb()
            node.rotationX = rotationX
            node.rotationY = rotationY
            node.rotationZ = rotationZ
            node.cameraDistance = cameraDistance
            updateRenderNodeBounds()
            updateRenderNodePivot()
            applyOutline()
            updateLayerProperties()
        }
    }

    private fun hasOutsets() = outsetLeft > 0 || outsetTop > 0 || outsetRight > 0 || outsetBottom > 0

    private fun invalidateNativeLayerCommand() {
        cachedNativeLayerCommand = null
    }

    private fun nativeLayerClip(): RecordedLayerClip? {
        return nativeLayerOutlineClip(requireClip = true)
    }

    private fun nativeLayerShadowClip(): RecordedLayerClip? {
        if (shadowElevation <= 0f) return null
        return nativeLayerOutlineClip(requireClip = false)
    }

    private fun nativeLayerOutlineClip(requireClip: Boolean): RecordedLayerClip? {
        if (requireClip && !cachedClip) return null
        val dx = outsetLeft.toFloat()
        val dy = outsetTop.toFloat()
        return when (val outline = cachedOutline) {
            null -> null
            is Outline.Rectangle -> RecordedLayerRectClip(
                left = outline.rect.left + dx,
                top = outline.rect.top + dy,
                right = outline.rect.right + dx,
                bottom = outline.rect.bottom + dy,
            )
            is Outline.Rounded -> RecordedLayerRoundRectClip(
                left = outline.roundRect.left + dx,
                top = outline.roundRect.top + dy,
                right = outline.roundRect.right + dx,
                bottom = outline.roundRect.bottom + dy,
                radiusX = maxOf(
                    outline.roundRect.topLeftCornerRadius.x,
                    outline.roundRect.topRightCornerRadius.x,
                    outline.roundRect.bottomRightCornerRadius.x,
                    outline.roundRect.bottomLeftCornerRadius.x,
                ),
                radiusY = maxOf(
                    outline.roundRect.topLeftCornerRadius.y,
                    outline.roundRect.topRightCornerRadius.y,
                    outline.roundRect.bottomRightCornerRadius.y,
                    outline.roundRect.bottomLeftCornerRadius.y,
                ),
            )
            is Outline.Generic -> RecordedLayerPathClip(
                segments = nativeClipRecordingCanvas.also { canvas ->
                    canvas.reset()
                    canvas.clipPath(
                        path = if (hasOutsets()) Path().apply { addPath(outline.path, outsetOffset()) } else outline.path,
                        clipOp = ClipOp.Intersect,
                    )
                }.commands.firstNotNullOfOrNull { command ->
                    command as? RecordedClipPathCommand
                }?.segments ?: emptyList(),
                fillType = when (outline.path.fillType) {
                    PathFillType.EvenOdd -> RecordedPathFillType.EvenOdd
                    else -> RecordedPathFillType.NonZero
                },
            )
        }
    }

    private fun requiresLayer(): Boolean {
        val alphaNeedsLayer = alpha < 1f && compositingStrategy != CompositingStrategy.ModulateAlpha
        val hasColorFilter = colorFilter != null
        val hasBlendMode = blendMode != BlendMode.SrcOver
        val hasRenderEffect = renderEffect != null
        val offscreenBufferRequested = compositingStrategy == CompositingStrategy.Offscreen
        return alphaNeedsLayer || hasColorFilter || hasBlendMode || hasRenderEffect ||
            offscreenBufferRequested
    }
}
