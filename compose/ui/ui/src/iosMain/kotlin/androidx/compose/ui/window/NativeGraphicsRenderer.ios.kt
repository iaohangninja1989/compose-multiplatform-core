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

@file:OptIn(InternalComposeUiApi::class, ExperimentalForeignApi::class, BetaInteropApi::class)

package androidx.compose.ui.window

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.readPlatformImageBytes
import androidx.compose.ui.graphics.recording.DrawRecordingCanvas
import androidx.compose.ui.graphics.recording.NativeGraphicsRecording
import androidx.compose.ui.graphics.recording.RecordedArcCommand
import androidx.compose.ui.graphics.recording.RecordedClipPathCommand
import androidx.compose.ui.graphics.recording.RecordedClipRectCommand
import androidx.compose.ui.graphics.recording.RecordedColorPaint
import androidx.compose.ui.graphics.recording.RecordedCompositeShader
import androidx.compose.ui.graphics.recording.RecordedDashPathEffect
import androidx.compose.ui.graphics.recording.RecordedDrawCommand
import androidx.compose.ui.graphics.recording.RecordedDrawStyle
import androidx.compose.ui.graphics.recording.RecordedImageCommand
import androidx.compose.ui.graphics.recording.RecordedImageShader
import androidx.compose.ui.graphics.recording.RecordedLayerCommand
import androidx.compose.ui.graphics.recording.RecordedLayerPathClip
import androidx.compose.ui.graphics.recording.RecordedLayerRectClip
import androidx.compose.ui.graphics.recording.RecordedLayerRoundRectClip
import androidx.compose.ui.graphics.recording.RecordedLineCommand
import androidx.compose.ui.graphics.recording.RecordedLinearGradientShader
import androidx.compose.ui.graphics.recording.RecordedTextCommand
import androidx.compose.ui.graphics.recording.RecordedOvalCommand
import androidx.compose.ui.graphics.recording.RecordedPaint
import androidx.compose.ui.graphics.recording.RecordedPathClose
import androidx.compose.ui.graphics.recording.RecordedPathCommand
import androidx.compose.ui.graphics.recording.RecordedPathCubic
import androidx.compose.ui.graphics.recording.RecordedPathLine
import androidx.compose.ui.graphics.recording.RecordedPathMove
import androidx.compose.ui.graphics.recording.RecordedPathQuadratic
import androidx.compose.ui.graphics.recording.RecordedPathSegment
import androidx.compose.ui.graphics.recording.RecordedPathFillType
import androidx.compose.ui.graphics.recording.RecordedPointsCommand
import androidx.compose.ui.graphics.recording.RecordedRadialGradientShader
import androidx.compose.ui.graphics.recording.RecordedRectCommand
import androidx.compose.ui.graphics.recording.RecordedRestoreCommand
import androidx.compose.ui.graphics.recording.RecordedRoundRectCommand
import androidx.compose.ui.graphics.recording.RecordedSaveCommand
import androidx.compose.ui.graphics.recording.RecordedShader
import androidx.compose.ui.graphics.recording.RecordedShaderPaint
import androidx.compose.ui.graphics.recording.RecordedStrokeCap
import androidx.compose.ui.graphics.recording.RecordedStrokeJoin
import androidx.compose.ui.graphics.recording.RecordedSweepGradientShader
import androidx.compose.ui.graphics.recording.RecordedTransform
import androidx.compose.ui.graphics.recording.RecordedVerticesCommand
import androidx.compose.ui.platform.toCGImage
import androidx.compose.ui.uikit.utils.cmp_drawNativeGraphicsTextBatch
import androidx.compose.ui.uikit.utils.cmp_drawNativeGraphicsTextClippedBatch
import androidx.compose.ui.uikit.utils.cmp_drawNativeGraphicsTextRaw
import androidx.compose.ui.uikit.utils.cmp_drawNativeGraphicsTextSequence
import androidx.compose.ui.uikit.utils.cmp_drawNativeGraphicsVertices
import androidx.compose.ui.uikit.utils.cmp_clipNativeGraphicsTextRaw
import androidx.compose.ui.uikit.utils.cmp_logNativeGraphicsTextDiagnostics
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.CValue
import kotlinx.cinterop.DoubleVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.autoreleasepool
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.refTo
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.set
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGBitmapContextCreate
import platform.CoreGraphics.CGBitmapContextCreateImage
import platform.CoreGraphics.CGColorSpaceCreateDeviceGray
import platform.CoreGraphics.CGColorSpaceCreateDeviceRGB
import platform.CoreGraphics.CGColorSpaceRelease
import platform.CoreGraphics.CGContextAddEllipseInRect
import platform.CoreGraphics.CGContextAddLineToPoint
import platform.CoreGraphics.CGContextAddPath
import platform.CoreGraphics.CGContextAddRect
import platform.CoreGraphics.CGContextBeginPath
import platform.CoreGraphics.CGContextClip
import platform.CoreGraphics.CGContextClipToMask
import platform.CoreGraphics.CGContextClipToRect
import platform.CoreGraphics.CGContextClosePath
import platform.CoreGraphics.CGContextConcatCTM
import platform.CoreGraphics.CGContextDrawConicGradient
import platform.CoreGraphics.CGContextDrawImage
import platform.CoreGraphics.CGContextDrawLinearGradient
import platform.CoreGraphics.CGContextDrawRadialGradient
import platform.CoreGraphics.CGContextEOClip
import platform.CoreGraphics.CGContextEOFillPath
import platform.CoreGraphics.CGContextFillEllipseInRect
import platform.CoreGraphics.CGContextFillPath
import platform.CoreGraphics.CGContextFillRect
import platform.CoreGraphics.CGContextSetShouldAntialias
import platform.CoreGraphics.CGContextMoveToPoint
import platform.CoreGraphics.CGContextRestoreGState
import platform.CoreGraphics.CGContextRotateCTM
import platform.CoreGraphics.CGContextSaveGState
import platform.CoreGraphics.CGContextScaleCTM
import platform.CoreGraphics.CGContextRef
import platform.CoreGraphics.CGContextSetAlpha
import platform.CoreGraphics.CGContextSetRGBFillColor
import platform.CoreGraphics.CGContextSetRGBStrokeColor
import platform.CoreGraphics.CGContextSetLineCap
import platform.CoreGraphics.CGContextSetLineDash
import platform.CoreGraphics.CGContextSetLineJoin
import platform.CoreGraphics.CGContextSetMiterLimit
import platform.CoreGraphics.CGContextSetLineWidth
import platform.CoreGraphics.CGContextSetShadowWithColor
import platform.CoreGraphics.CGContextStrokeEllipseInRect
import platform.CoreGraphics.CGContextStrokeLineSegments
import platform.CoreGraphics.CGContextStrokePath
import platform.CoreGraphics.CGContextStrokeRectWithWidth
import platform.CoreGraphics.CGContextTranslateCTM
import platform.CoreGraphics.CGContextRelease
import platform.CoreGraphics.CGAffineTransformMake
import platform.CoreGraphics.CGGradientCreateWithColorComponents
import platform.CoreGraphics.CGGradientRef
import platform.CoreGraphics.CGGradientRelease
import platform.CoreGraphics.CGImageAlphaInfo
import platform.CoreGraphics.CGImageRef
import platform.CoreGraphics.CGImageRelease
import platform.CoreGraphics.CGLineCap
import platform.CoreGraphics.CGLineJoin
import platform.CoreGraphics.CGMutablePathRef
import platform.CoreGraphics.CGColorCreateGenericRGB
import platform.CoreGraphics.CGColorRelease
import platform.CoreGraphics.CGPathAddCurveToPoint
import platform.CoreGraphics.CGPathAddLineToPoint
import platform.CoreGraphics.CGPathAddQuadCurveToPoint
import platform.CoreGraphics.CGPathAddRoundedRect
import platform.CoreGraphics.CGPathCloseSubpath
import platform.CoreGraphics.CGPathCreateMutable
import platform.CoreGraphics.CGPathMoveToPoint
import platform.CoreGraphics.CGPathRelease
import platform.CoreGraphics.CGPoint
import platform.CoreGraphics.CGPointMake
import platform.CoreGraphics.CGRect
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.CoreGraphics.kCGGradientDrawsAfterEndLocation
import platform.CoreGraphics.kCGGradientDrawsBeforeStartLocation
import platform.CoreGraphics.kCGImageByteOrder32Little
import platform.Foundation.NSLog
import platform.Foundation.NSProcessInfo
import platform.QuartzCore.CACurrentMediaTime
import platform.UIKit.UIBezierPath
import platform.UIKit.UIGraphicsGetCurrentContext
import kotlin.native.identityHashCode
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.roundToLong

private const val NativeTextBatchMinRunLength = 2
private const val NativeClippedTextRunMinLength = 1
private const val NativeTextSequenceMinTextCount = 8
private const val NativeTextSequenceOpStride = 12
private const val NativeWrappedTextMaxSaveDepth = 2
private const val NativeGraphicsDefaultFontFamilyName = ".AppleSystemUIFont"
private const val NativeTextSequenceSaveOp = 1
private const val NativeTextSequenceRestoreOp = 2
private const val NativeTextSequenceClipRectOp = 3
private const val NativeTextSequenceTextOp = 4
private const val NativeTextSequenceRectStrokeOp = 5
private const val NativeCellTextBatchMinRunLength = 4
private const val NativeGraphicsAsyncLayerTriangleLimit = 2048
private const val NativeGraphicsRenderChunkTriangleThreshold = 1024
private const val NativeGraphicsDefaultMeshTargetPxPerSegment = 24f
private const val NativeGraphicsGeometryEpsilon = 0.001

internal data class NativeGraphicsRenderChunk(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val commands: List<RecordedDrawCommand>,
) {
    val width: Float
        get() = right - left

    val height: Float
        get() = bottom - top
}

internal data class NativeGraphicsFrameStats(
    val triangleCount: Int,
    val renderChunks: List<NativeGraphicsRenderChunk> = emptyList(),
    val chunkedCommandIds: Set<Int> = emptySet(),
) {
    val prefersAsyncLayer: Boolean
        get() = true
}

private data class NativeGraphicsPreparedFrame(
    val commands: MutableList<RecordedDrawCommand>,
    val stats: NativeGraphicsFrameStats,
    val replayPlan: NativeGraphicsReplayPlan,
)

private data class NativeGraphicsReplayPlan(
    val hasCellTextRun: Boolean,
    val hasTextSequenceRun: Boolean,
    val hasContiguousTextRun: Boolean,
    val hasClippedTextRun: Boolean,
    val hasWrappedTextRun: Boolean,
    val mode: NativeGraphicsReplayPlanMode,
) {
    val hasBatchCandidate: Boolean
        get() = hasCellTextRun ||
            hasTextSequenceRun ||
            hasContiguousTextRun ||
            hasClippedTextRun ||
            hasWrappedTextRun

    companion object {
        val Default = NativeGraphicsReplayPlan(
            hasCellTextRun = true,
            hasTextSequenceRun = true,
            hasContiguousTextRun = true,
            hasClippedTextRun = true,
            hasWrappedTextRun = true,
            mode = NativeGraphicsReplayPlanMode.Default,
        )
    }
}

private enum class NativeGraphicsReplayPlanMode {
    Default,
    Disabled,
    BatchCandidate,
    SkipImpossibleTextMatchers,
}

private data class NativeGraphicsGradientKey(
    val colors: List<ULong>,
    val colorStops: List<Float>?,
) {
    constructor(colors: List<Color>, colorStops: List<Float>?) : this(
        colors = colors.map { it.value },
        colorStops = colorStops?.toList(),
    )
}

internal class NativeGraphicsRenderer(
    private val contentScale: () -> Double,
    private val drawComposeScene: (DrawRecordingCanvas) -> Unit,
) {
    private var didLogCommandDiagnostics = false
    private var didLogEstimateBreakdown = false
    private var didLogFirstDrawBreakdown = false
    private val diagnosticsEnabled: Boolean by lazy {
        NSProcessInfo.processInfo.environment["CMP_NATIVE_GRAPHICS_DIAGNOSTICS"] == "1"
    }
    private val imageCache = mutableMapOf<Int, CGImageRef>()
    private val maskImageCache = mutableMapOf<Int, CGImageRef>()
    private val gradientCache = mutableMapOf<NativeGraphicsGradientKey, CGGradientRef>()
    private val usedImageKeys = mutableSetOf<Int>()
    private val usedMaskImageKeys = mutableSetOf<Int>()
    private val usedGradientKeys = mutableSetOf<NativeGraphicsGradientKey>()
    private val staleImageKeys = mutableListOf<Int>()
    private val staleGradientKeys = mutableListOf<NativeGraphicsGradientKey>()
    private val recorder = DrawRecordingCanvas()
    private val statsRecorder = DrawRecordingCanvas()
    private var preparedFrame: NativeGraphicsPreparedFrame? = null
    private val colorSpace: platform.CoreGraphics.CGColorSpaceRef? by lazy {
        CGColorSpaceCreateDeviceRGB()
    }
    private val renderChunksEnabled =
        NSProcessInfo.processInfo.environment["CMP_NATIVE_GRAPHICS_RENDER_CHUNKS"] != "0"
    private val replayPlanEnabled =
        NSProcessInfo.processInfo.environment["CMP_NATIVE_GRAPHICS_REPLAY_PLAN"] != "0"
    private val persistentImageCache =
        NSProcessInfo.processInfo.environment["CMP_NATIVE_GRAPHICS_FRAME_IMAGE_CACHE"] != "1"
    private val meshTargetPxPerSegment =
        NSProcessInfo.processInfo.environment["CMP_NATIVE_GRAPHICS_MESH_TARGET_PX_PER_SEGMENT"]
            ?.toString()
            ?.toFloatOrNull()
            ?.takeIf { it > 0f }
            ?: NativeGraphicsDefaultMeshTargetPxPerSegment

    @Suppress("unused")
    protected fun finalize() {
        releaseCachedImages()
        releaseCachedGradients()
        colorSpace?.let { CGColorSpaceRelease(it) }
    }

    fun draw(rect: CValue<CGRect>): NativeGraphicsFrameStats? {
        val context = UIGraphicsGetCurrentContext() ?: return null
        return autoreleasepool {
            val viewportWidth = rect.useContents { size.width }
            val viewportHeight = rect.useContents { size.height }
            drawIntoContext(context, viewportWidth, viewportHeight, applyDisplayScale = true)
        }
    }

    fun estimateFrameStats(
        viewportWidth: Double? = null,
        viewportHeight: Double? = null,
    ): NativeGraphicsFrameStats =
        autoreleasepool {
            val estimateStartSeconds = CACurrentMediaTime()
            preparedFrame = null
            statsRecorder.reset()
            val previousNativeRecording = NativeGraphicsRecording.enabled
            val previousMeshTargetPxPerSegment = NativeGraphicsRecording.meshTargetPxPerSegment
            NativeGraphicsRecording.enabled = true
            NativeGraphicsRecording.meshTargetPxPerSegment = meshTargetPxPerSegment
            try {
                drawComposeScene(statsRecorder)
            } finally {
                NativeGraphicsRecording.enabled = previousNativeRecording
                NativeGraphicsRecording.meshTargetPxPerSegment = previousMeshTargetPxPerSegment
            }
            val recordEndSeconds = CACurrentMediaTime()
            val commands = statsRecorder.commands.toMutableList()
            val stats = commands.frameStats(viewportWidth, viewportHeight)
            val statsEndSeconds = CACurrentMediaTime()
            preparedFrame = NativeGraphicsPreparedFrame(
                commands = commands,
                stats = stats,
                replayPlan = commands.replayPlanIfEnabled(),
            )
            statsRecorder.reset()
            if (diagnosticsEnabled && !didLogEstimateBreakdown && commands.isNotEmpty()) {
                didLogEstimateBreakdown = true
                NSLog(
                    "[native-render-perf] nativeEstimateBreakdown " +
                        "recordMs=${(recordEndSeconds - estimateStartSeconds) * 1000.0} " +
                        "statsMs=${(statsEndSeconds - recordEndSeconds) * 1000.0} " +
                        "totalMs=${(statsEndSeconds - estimateStartSeconds) * 1000.0} " +
                        "commands=${commands.size} renderChunks=${stats.renderChunks.size} " +
                        "triangles=${stats.triangleCount}"
                )
            }
            stats
        }

    fun dropPreparedFrame() {
        preparedFrame?.commands?.clear()
        preparedFrame = null
    }

    private fun drawIntoContext(
        context: CGContextRef,
        viewportWidth: Double,
        viewportHeight: Double,
        applyDisplayScale: Boolean,
    ): NativeGraphicsFrameStats {
        val scale = contentScale()
        if (applyDisplayScale && scale > 0.0 && scale != 1.0) {
            CGContextScaleCTM(context, 1.0 / scale, 1.0 / scale)
        }
        val recordStartSeconds = CACurrentMediaTime()
        usedImageKeys.clear()
        usedMaskImageKeys.clear()
        usedGradientKeys.clear()
        val prepared = preparedFrame
        preparedFrame = null
        val commands: List<RecordedDrawCommand>
        val frameStats: NativeGraphicsFrameStats
        val replayPlan: NativeGraphicsReplayPlan
        val reusedPreparedFrame = prepared != null
        if (prepared != null) {
            commands = prepared.commands
            frameStats = prepared.stats
            replayPlan = prepared.replayPlan
        } else {
            recorder.reset()
            val previousNativeRecording = NativeGraphicsRecording.enabled
            val previousMeshTargetPxPerSegment = NativeGraphicsRecording.meshTargetPxPerSegment
            NativeGraphicsRecording.enabled = true
            NativeGraphicsRecording.meshTargetPxPerSegment = meshTargetPxPerSegment
            try {
                drawComposeScene(recorder)
            } finally {
                NativeGraphicsRecording.enabled = previousNativeRecording
                NativeGraphicsRecording.meshTargetPxPerSegment = previousMeshTargetPxPerSegment
            }
            commands = recorder.commands.toMutableList()
            frameStats = commands.frameStats(viewportWidth, viewportHeight)
            replayPlan = commands.replayPlanIfEnabled()
        }
        val replayStartSeconds = CACurrentMediaTime()
        if (diagnosticsEnabled && !didLogCommandDiagnostics) {
            didLogCommandDiagnostics = true
            NSLog("[native-render] commandCount=${commands.size}")
            NSLog("[native-render] replayPlan=${replayPlan.diagnosticsSummary()}")
            NSLog("[native-render] commandStats=${commands.commandStats()}")
            NSLog("[native-render] chunkStats=${commands.chunkStats(viewportWidth, viewportHeight, scale)}")
            NSLog("[native-render] layerStats=${commands.layerStats()}")
            NSLog("[native-render] textLayerStats=${commands.textLayerStats()}")
            NSLog("[native-render] singleTextLayerSiblingStats=${commands.singleTextLayerSiblingStats()}")
            NSLog("[native-render] textPatternStats=${commands.textPatternStats()}")
            NSLog("[native-render] textFontStats=${commands.textFontStats()}")
            NSLog("[native-render] textCommandSequenceStats=${commands.textCommandSequenceStats()}")
            NSLog("[native-render] textCommandSamples=${commands.textCommandSamples()}")
            NSLog("[native-render] shapePatternStats=${commands.shapePatternStats()}")
            NSLog("[native-render] pathCommandStats=${commands.pathCommandStats()}")
            NSLog("[native-render] layerTree=${commands.layerTreeStats()}")
        }
        val replayProfiler = if (diagnosticsEnabled && !didLogFirstDrawBreakdown) {
            NativeReplayProfiler()
        } else {
            null
        }
        context.drawCommands(
            commands = commands,
            profiler = replayProfiler,
            chunkedCommandIds = frameStats.chunkedCommandIds,
            replayPlan = replayPlan,
        )
        if (persistentImageCache) {
            pruneUnusedImages()
            pruneUnusedGradients()
        } else {
            releaseCachedImages()
            releaseCachedGradients()
        }
        if (!didLogFirstDrawBreakdown) {
            didLogFirstDrawBreakdown = true
            val replayEndSeconds = CACurrentMediaTime()
            replayProfiler?.recordReplayTotal((replayEndSeconds - replayStartSeconds) * 1000.0)
            NSLog(
                "[native-render-perf] nativeDrawBreakdown recordMs=${(replayStartSeconds - recordStartSeconds) * 1000.0} " +
                    "replayMs=${(replayEndSeconds - replayStartSeconds) * 1000.0} " +
                    "reusedPreparedFrame=$reusedPreparedFrame"
            )
            replayProfiler?.let {
                NSLog("[native-render-perf] replayBreakdown ${it.summary()}")
                cmp_logNativeGraphicsTextDiagnostics()
            }
        }
        if (prepared != null) {
            prepared.commands.clear()
        } else {
            recorder.reset()
        }
        return frameStats
    }

    private fun List<RecordedDrawCommand>.frameStats(
        viewportWidth: Double? = null,
        viewportHeight: Double? = null,
    ): NativeGraphicsFrameStats {
        var triangleCount = 0
        val renderChunks = if (renderChunksEnabled) mutableListOf<NativeGraphicsRenderChunk>() else null
        val chunkedCommandIds = if (renderChunksEnabled) mutableSetOf<Int>() else null

        fun visit(
            command: RecordedDrawCommand,
            translateX: Float,
            translateY: Float,
            insideClip: Boolean,
        ) {
            when (command) {
                is RecordedVerticesCommand -> {
                    val triangles = command.indices.size / 3
                    triangleCount += triangles
                    if (
                        renderChunks != null &&
                        chunkedCommandIds != null &&
                        !insideClip &&
                        triangles >= NativeGraphicsRenderChunkTriangleThreshold
                    ) {
                        val chunk = command.toTranslatedRenderChunk(
                            translateX = translateX,
                            translateY = translateY,
                            viewportWidth = viewportWidth,
                            viewportHeight = viewportHeight,
                        )
                        if (chunk != null) {
                            renderChunks.add(chunk)
                            chunkedCommandIds.add(command.identityHashCode())
                        }
                    }
                }
                is RecordedLayerCommand -> {
                    if (!command.isTranslatedLayer) {
                        val children = command.commands
                        for (index in children.indices) {
                            visit(children[index], translateX, translateY, insideClip = true)
                        }
                        return
                    }
                    val childTranslateX =
                        translateX + command.left + command.translationX + command.transform.translateX
                    val childTranslateY =
                        translateY + command.top + command.translationY + command.transform.translateY
                    val childInsideClip = insideClip || command.clip != null
                    val children = command.commands
                    for (index in children.indices) {
                        visit(children[index], childTranslateX, childTranslateY, childInsideClip)
                    }
                }
                else -> Unit
            }
        }

        forEach { visit(it, translateX = 0f, translateY = 0f, insideClip = false) }
        return NativeGraphicsFrameStats(
            triangleCount = triangleCount,
            renderChunks = renderChunks ?: emptyList(),
            chunkedCommandIds = chunkedCommandIds ?: emptySet(),
        )
    }

    private fun RecordedVerticesCommand.toTranslatedRenderChunk(
        translateX: Float,
        translateY: Float,
        viewportWidth: Double?,
        viewportHeight: Double?,
    ): NativeGraphicsRenderChunk? {
        val unclampedLeft = boundsLeft + translateX
        val unclampedTop = boundsTop + translateY
        val unclampedRight = boundsRight + translateX
        val unclampedBottom = boundsBottom + translateY
        val left = viewportWidth?.let { unclampedLeft.coerceAtLeast(0f) } ?: unclampedLeft
        val top = viewportHeight?.let { unclampedTop.coerceAtLeast(0f) } ?: unclampedTop
        val right = viewportWidth?.let { unclampedRight.coerceAtMost(it.toFloat()) } ?: unclampedRight
        val bottom = viewportHeight?.let { unclampedBottom.coerceAtMost(it.toFloat()) } ?: unclampedBottom
        if (right <= left || bottom <= top) {
            return null
        }
        val translatedCommand = copy(
            boundsLeft = unclampedLeft,
            boundsTop = unclampedTop,
            boundsRight = unclampedRight,
            boundsBottom = unclampedBottom,
            transform = transform.copy(
                translateX = transform.translateX + translateX,
                translateY = transform.translateY + translateY,
            )
        )
        return NativeGraphicsRenderChunk(
            left = left,
            top = top,
            right = right,
            bottom = bottom,
            commands = listOf(translatedCommand),
        )
    }

    private fun List<RecordedDrawCommand>.commandStats(): String {
        var saveCount = 0
        var restoreCount = 0
        var clipRectCount = 0
        var clipPathCount = 0
        var rectCount = 0
        var roundRectCount = 0
        var ovalCount = 0
        var pointsCount = 0
        var lineCount = 0
        var arcCount = 0
        var pathCount = 0
        var verticesCount = 0
        var imageCount = 0
        var textCount = 0
        var layerCount = 0
        var colorPaintCount = 0
        var shaderPaintCount = 0
        var totalCount = 0

        fun visit(paint: RecordedPaint) {
            when (paint) {
                is RecordedColorPaint -> colorPaintCount += 1
                is RecordedShaderPaint -> shaderPaintCount += 1
            }
        }

        fun visit(command: RecordedDrawCommand) {
            totalCount += 1
            when (command) {
                RecordedSaveCommand -> saveCount += 1
                RecordedRestoreCommand -> restoreCount += 1
                is RecordedClipRectCommand -> clipRectCount += 1
                is RecordedClipPathCommand -> clipPathCount += 1
                is RecordedRectCommand -> {
                    rectCount += 1
                    visit(command.paint)
                }
                is RecordedRoundRectCommand -> {
                    roundRectCount += 1
                    visit(command.paint)
                }
                is RecordedOvalCommand -> {
                    ovalCount += 1
                    visit(command.paint)
                }
                is RecordedPointsCommand -> {
                    pointsCount += command.points.size / 2
                    visit(command.paint)
                }
                is RecordedLineCommand -> {
                    lineCount += 1
                    visit(command.paint)
                }
                is RecordedArcCommand -> {
                    arcCount += 1
                    visit(command.paint)
                }
                is RecordedPathCommand -> {
                    pathCount += 1
                    visit(command.paint)
                }
                is RecordedVerticesCommand -> verticesCount += command.indices.size / 3
                is RecordedImageCommand -> imageCount += 1
                is RecordedTextCommand -> {
                    textCount += 1
                    visit(command.paint)
                }
                is RecordedLayerCommand -> {
                    layerCount += 1
                    val children = command.commands
                    for (index in children.indices) {
                        visit(children[index])
                    }
                }
            }
        }

        forEach(::visit)
        return "total=$totalCount layer=$layerCount save=$saveCount restore=$restoreCount " +
            "clipRect=$clipRectCount clipPath=$clipPathCount rect=$rectCount roundRect=$roundRectCount " +
            "oval=$ovalCount points=$pointsCount line=$lineCount arc=$arcCount path=$pathCount " +
            "triangles=$verticesCount image=$imageCount text=$textCount " +
            "colorPaint=$colorPaintCount shaderPaint=$shaderPaintCount"
    }

    private fun List<RecordedDrawCommand>.chunkStats(
        viewportWidth: Double,
        viewportHeight: Double,
        scale: Double,
    ): String {
        var layerCount = 0
        var layerArea = 0.0
        var largeLayerCount = 0
        var textCount = 0
        var textArea = 0.0
        var imageCount = 0
        var imageArea = 0.0
        var imageSourceArea = 0.0
        val layerAreas = mutableListOf<Double>()
        val imageAreas = mutableListOf<Pair<Double, String>>()

        fun visit(command: RecordedDrawCommand) {
            when (command) {
                is RecordedLayerCommand -> {
                    layerCount += 1
                    val area = command.localBackingArea()
                    layerArea += area
                    layerAreas.add(area)
                    if (area >= viewportWidth * viewportHeight * 0.25) {
                        largeLayerCount += 1
                    }
                    val children = command.commands
                    for (index in children.indices) {
                        visit(children[index])
                    }
                }
                is RecordedTextCommand -> {
                    textCount += 1
                    textArea += command.area()
                }
                is RecordedImageCommand -> {
                    imageCount += 1
                    val area = command.area()
                    imageArea += area
                    imageSourceArea += command.sourceArea()
                    imageAreas.add(
                        area to
                            "${command.width.toDouble().rounded0()}x${command.height.toDouble().rounded0()}" +
                            "<-${command.image.width}x${command.image.height}"
                    )
                }
                else -> Unit
            }
        }

        forEach(::visit)
        layerAreas.sortDescending()
        val topLayers = layerAreas.take(5).joinToString(prefix = "[", postfix = "]") { area ->
            area.rounded0()
        }
        imageAreas.sortByDescending { it.first }
        val topImages = imageAreas.take(5).joinToString(prefix = "[", postfix = "]") { it.second }
        val viewportArea = viewportWidth * viewportHeight
        val rootBackingMb = viewportArea * scale * scale * 4.0 / 1024.0 / 1024.0
        val layerBackingMb = layerArea * 4.0 / 1024.0 / 1024.0
        val textBackingMb = textArea * 4.0 / 1024.0 / 1024.0
        val imageBackingMb = imageArea * 4.0 / 1024.0 / 1024.0
        val imageSourceMb = imageSourceArea * 4.0 / 1024.0 / 1024.0
        return "viewport=${viewportWidth.rounded0()}x${viewportHeight.rounded0()} " +
            "scale=${scale.rounded1()} rootBackingMB=${rootBackingMb.rounded1()} " +
            "layerCount=$layerCount layerArea=${layerArea.rounded0()} " +
            "layerBackingMB=${layerBackingMb.rounded1()} largeLayers=$largeLayerCount " +
            "topLayerAreas=$topLayers textCount=$textCount textBackingMB=${textBackingMb.rounded1()} " +
            "imageCount=$imageCount imageBackingMB=${imageBackingMb.rounded1()} " +
            "imageSourceMB=${imageSourceMb.rounded1()} topImages=$topImages"
    }

    private fun RecordedLayerCommand.localBackingArea(): Double {
        val transformScale = abs(
            transform.scaleXToX.toDouble() * transform.scaleYToY.toDouble() -
                transform.scaleXToY.toDouble() * transform.scaleYToX.toDouble()
        ).takeIf { it > 0.0 } ?: 1.0
        return width.toDouble().coerceAtLeast(0.0) *
            height.toDouble().coerceAtLeast(0.0) *
            abs(scaleX.toDouble()).coerceAtLeast(0.0) *
            abs(scaleY.toDouble()).coerceAtLeast(0.0) *
            transformScale
    }

    private val RecordedLayerCommand.isTranslatedLayer: Boolean
        get() = alpha == 1f &&
            scaleX == 1f &&
            scaleY == 1f &&
            rotationZ == 0f &&
            transform.scaleXToX == 1f &&
            transform.scaleXToY == 0f &&
            transform.scaleYToX == 0f &&
            transform.scaleYToY == 1f

    private fun List<RecordedDrawCommand>.layerStats(): String {
        var total = 0
        var simple = 0
        var withClip = 0
        var withAlpha = 0
        var withScale = 0
        var withRotation = 0
        var withTransform = 0

        fun visit(command: RecordedDrawCommand) {
            if (command is RecordedLayerCommand) {
                total += 1
                if (command.isTranslatedLayer) simple += 1
                if (command.clip != null) withClip += 1
                if (command.alpha != 1f) withAlpha += 1
                if (command.scaleX != 1f || command.scaleY != 1f) withScale += 1
                if (command.rotationZ != 0f) withRotation += 1
                if (
                    command.transform.scaleXToX != 1f ||
                        command.transform.scaleXToY != 0f ||
                        command.transform.scaleYToX != 0f ||
                        command.transform.scaleYToY != 1f ||
                        command.transform.translateX != 0f ||
                        command.transform.translateY != 0f
                ) {
                    withTransform += 1
                }
                val children = command.commands
                for (index in children.indices) {
                    visit(children[index])
                }
            }
        }

        forEach(::visit)
        return "total=$total simple=$simple withClip=$withClip withAlpha=$withAlpha " +
            "withScale=$withScale withRotation=$withRotation withTransform=$withTransform"
    }

    private fun List<RecordedDrawCommand>.textLayerStats(): String {
        var layerCount = 0
        var layersWithText = 0
        var singleTextLayers = 0
        var pureSingleTextLayers = 0
        var clippedSingleTextLayers = 0
        var maxTextPerLayer = 0
        val layerKeys = linkedMapOf<String, Int>()

        fun countText(commands: List<RecordedDrawCommand>): Int {
            var count = 0
            for (index in commands.indices) {
                when (val command = commands[index]) {
                    is RecordedTextCommand -> count += 1
                    is RecordedLayerCommand -> count += countText(command.commands)
                    else -> Unit
                }
            }
            return count
        }

        fun List<RecordedDrawCommand>.isWrappedSingleTextOnly(): Boolean {
            var index = 0
            while (index < size && this[index] == RecordedSaveCommand) {
                index += 1
            }
            if (index >= size || this[index] !is RecordedTextCommand) return false
            index += 1
            while (index < size && this[index] == RecordedRestoreCommand) {
                index += 1
            }
            return index == size
        }

        fun RecordedLayerCommand.clipName(): String =
            when (clip) {
                null -> "none"
                is RecordedLayerRectClip -> "rect"
                is RecordedLayerRoundRectClip -> "roundRect"
                is RecordedLayerPathClip -> "path"
            }

        fun visit(command: RecordedDrawCommand) {
            if (command is RecordedLayerCommand) {
                layerCount += 1
                val textCount = countText(command.commands)
                if (textCount > 0) {
                    layersWithText += 1
                    maxTextPerLayer = maxOf(maxTextPerLayer, textCount)
                    if (textCount == 1) {
                        singleTextLayers += 1
                        if (command.clip != null) {
                            clippedSingleTextLayers += 1
                        }
                        if (command.commands.isWrappedSingleTextOnly()) {
                            pureSingleTextLayers += 1
                        }
                    }
                    val key = "text=$textCount:clip=${command.clipName()}:" +
                        "size=${command.width.toDouble().rounded0()}x${command.height.toDouble().rounded0()}:" +
                        "children=${command.commands.size}"
                    layerKeys[key] = (layerKeys[key] ?: 0) + 1
                }
                val children = command.commands
                for (index in children.indices) {
                    visit(children[index])
                }
            }
        }

        forEach(::visit)
        val topLayers = layerKeys.entries
            .sortedByDescending { it.value }
            .take(8)
            .joinToString(prefix = "[", postfix = "]") { "${it.key}:${it.value}" }
        return "layers=$layerCount withText=$layersWithText singleText=$singleTextLayers " +
            "pureSingleText=$pureSingleTextLayers clippedSingleText=$clippedSingleTextLayers " +
            "maxTextPerLayer=$maxTextPerLayer top=$topLayers"
    }

    private fun List<RecordedDrawCommand>.singleTextLayerSiblingStats(): String {
        var singleTextLayerCount = 0
        var consecutiveRunCount = 0
        var maxConsecutiveRun = 0
        val windows = linkedMapOf<String, Int>()

        fun RecordedDrawCommand.kind(): String = when (this) {
            RecordedSaveCommand -> "save"
            RecordedRestoreCommand -> "restore"
            is RecordedClipRectCommand -> "clipRect"
            is RecordedClipPathCommand -> "clipPath"
            is RecordedRectCommand -> "rect"
            is RecordedRoundRectCommand -> "roundRect"
            is RecordedOvalCommand -> "oval"
            is RecordedPointsCommand -> "points"
            is RecordedLineCommand -> "line"
            is RecordedArcCommand -> "arc"
            is RecordedPathCommand -> "path"
            is RecordedVerticesCommand -> "vertices"
            is RecordedImageCommand -> "image"
            is RecordedTextCommand -> "text"
            is RecordedLayerCommand -> "layer"
        }

        fun RecordedDrawCommand.isSingleTextLayer(): Boolean =
            this is RecordedLayerCommand && commands.wrappedSingleTextCommand() != null

        fun recordWindow(commands: List<RecordedDrawCommand>, index: Int) {
            fun kindAt(offset: Int): String {
                val commandIndex = index + offset
                return if (commandIndex in commands.indices) {
                    commands[commandIndex].kind()
                } else {
                    "edge"
                }
            }
            val key = "${kindAt(-2)}>${kindAt(-1)}>[singleTextLayer]>${kindAt(1)}>${kindAt(2)}"
            windows[key] = (windows[key] ?: 0) + 1
        }

        fun visit(commands: List<RecordedDrawCommand>) {
            var index = 0
            while (index < commands.size) {
                val command = commands[index]
                if (command.isSingleTextLayer()) {
                    singleTextLayerCount += 1
                    recordWindow(commands, index)
                    var end = index + 1
                    while (end < commands.size && commands[end].isSingleTextLayer()) {
                        singleTextLayerCount += 1
                        recordWindow(commands, end)
                        end += 1
                    }
                    consecutiveRunCount += 1
                    maxConsecutiveRun = maxOf(maxConsecutiveRun, end - index)
                    index = end
                } else {
                    if (command is RecordedLayerCommand) {
                        visit(command.commands)
                    }
                    index += 1
                }
            }
        }

        visit(this)
        val topWindows = windows.entries
            .sortedByDescending { it.value }
            .take(8)
            .joinToString(prefix = "[", postfix = "]") { "${it.key}:${it.value}" }
        return "singleTextLayers=$singleTextLayerCount runs=$consecutiveRunCount " +
            "maxRun=$maxConsecutiveRun windows=$topWindows"
    }

    private fun List<RecordedDrawCommand>.textPatternStats(): String {
        var textCount = 0
        var directRuns = 0
        var maxDirectRun = 0
        var clippedRunGroups = 0
        var clippedRunTexts = 0
        val textWindows = linkedMapOf<String, Int>()

        fun RecordedDrawCommand.kind(): String = when (this) {
            RecordedSaveCommand -> "save"
            RecordedRestoreCommand -> "restore"
            is RecordedClipRectCommand -> "clipRect"
            is RecordedClipPathCommand -> "clipPath"
            is RecordedRectCommand -> "rect"
            is RecordedRoundRectCommand -> "roundRect"
            is RecordedOvalCommand -> "oval"
            is RecordedPointsCommand -> "points"
            is RecordedLineCommand -> "line"
            is RecordedArcCommand -> "arc"
            is RecordedPathCommand -> "path"
            is RecordedVerticesCommand -> "vertices"
            is RecordedImageCommand -> "image"
            is RecordedTextCommand -> "text"
            is RecordedLayerCommand -> "layer"
        }

        fun recordWindow(commands: List<RecordedDrawCommand>, index: Int) {
            fun kindAt(offset: Int): String {
                val commandIndex = index + offset
                return if (commandIndex in commands.indices) {
                    commands[commandIndex].kind()
                } else {
                    "edge"
                }
            }
            val key = "${kindAt(-2)}>${kindAt(-1)}>[text]>${kindAt(1)}>${kindAt(2)}"
            textWindows[key] = (textWindows[key] ?: 0) + 1
        }

        fun visit(commands: List<RecordedDrawCommand>) {
            var index = 0
            while (index < commands.size) {
                when (val command = commands[index]) {
                    is RecordedTextCommand -> {
                        textCount += 1
                        recordWindow(commands, index)
                        var end = index + 1
                        while (end < commands.size && commands[end] is RecordedTextCommand) {
                            textCount += 1
                            recordWindow(commands, end)
                            end += 1
                        }
                        directRuns += 1
                        maxDirectRun = maxOf(maxDirectRun, end - index)
                        index = end
                    }
                    is RecordedLayerCommand -> {
                        visit(command.commands)
                        index += 1
                    }
                    else -> {
                        if (index + 3 < commands.size && commands.isClippedTextCommandAt(index)) {
                            var end = index
                            while (end + 3 < commands.size && commands.isClippedTextCommandAt(end)) {
                                clippedRunTexts += 1
                                end += 4
                            }
                            clippedRunGroups += 1
                            index = end
                        } else {
                            index += 1
                        }
                    }
                }
            }
        }

        visit(this)
        val topWindows = textWindows.entries
            .sortedByDescending { it.value }
            .take(6)
            .joinToString(prefix = "[", postfix = "]") { "${it.key}:${it.value}" }
        return "text=$textCount directRuns=$directRuns maxDirectRun=$maxDirectRun " +
            "clippedRunGroups=$clippedRunGroups clippedRunTexts=$clippedRunTexts windows=$topWindows"
    }

    private fun List<RecordedDrawCommand>.textCommandSequenceStats(): String {
        val sequences = linkedMapOf<String, Int>()

        fun RecordedDrawCommand.kind(): String = when (this) {
            RecordedSaveCommand -> "save"
            RecordedRestoreCommand -> "restore"
            is RecordedClipRectCommand -> "clipRect"
            is RecordedClipPathCommand -> "clipPath"
            is RecordedRectCommand -> rectKind()
            is RecordedRoundRectCommand -> "roundRect"
            is RecordedOvalCommand -> "oval"
            is RecordedPointsCommand -> "points"
            is RecordedLineCommand -> "line"
            is RecordedArcCommand -> "arc"
            is RecordedPathCommand -> "path"
            is RecordedVerticesCommand -> "vertices"
            is RecordedImageCommand -> "image"
            is RecordedTextCommand -> "text"
            is RecordedLayerCommand -> "layer"
        }

        fun record(commands: List<RecordedDrawCommand>, textIndex: Int) {
            val start = maxOf(0, textIndex - 8)
            val end = minOf(commands.lastIndex, textIndex + 8)
            val key = buildString {
                for (index in start..end) {
                    if (index > start) append('>')
                    if (index == textIndex) {
                        append('[').append(commands[index].kind()).append(']')
                    } else {
                        append(commands[index].kind())
                    }
                }
            }
            sequences[key] = (sequences[key] ?: 0) + 1
        }

        fun visit(commands: List<RecordedDrawCommand>) {
            for (index in commands.indices) {
                when (val command = commands[index]) {
                    is RecordedTextCommand -> record(commands, index)
                    is RecordedLayerCommand -> visit(command.commands)
                    else -> Unit
                }
            }
        }

        visit(this)
        return sequences.entries
            .sortedByDescending { it.value }
            .take(8)
            .joinToString(prefix = "[", postfix = "]") { "${it.key}:${it.value}" }
    }

    private fun List<RecordedDrawCommand>.textCommandSamples(): String {
        val samples = mutableListOf<String>()

        fun visit(command: RecordedDrawCommand) {
            if (samples.size >= 24) return
            when (command) {
                is RecordedTextCommand -> {
                    val paintKind = when (command.paint) {
                        is RecordedColorPaint -> "color"
                        is RecordedShaderPaint -> "shader"
                    }
                    val shaderDetails = (command.paint as? RecordedShaderPaint)
                        ?.shader
                        ?.shaderTextDiagnostic(command.paintBoundsRect)
                        ?.let { " $it" }
                        ?: ""
                    val paintWidth = command.paintRight - command.paintLeft
                    val paintHeight = command.paintBottom - command.paintTop
                    val value = command.text
                        .replace('\n', ' ')
                        .take(18)
                    samples += "text='$value' draw=" +
                        "${command.drawLeft.toDouble().rounded1()}," +
                        "${command.drawTop.toDouble().rounded1()}," +
                        "${command.drawWidth.toDouble().rounded1()}x" +
                        "${command.drawHeight.toDouble().rounded1()} paint=" +
                        "${command.paintLeft.toDouble().rounded1()}," +
                        "${command.paintTop.toDouble().rounded1()}," +
                        "${paintWidth.toDouble().rounded1()}x" +
                        "${paintHeight.toDouble().rounded1()} align=" +
                        command.horizontalAlignment.toDouble().rounded1() +
                        " base=${command.baseline.toDouble().rounded1()} " +
                        "fs=${command.fontSize.toDouble().rounded1()} " +
                        "font=${command.nativeFontFamilyName} $paintKind$shaderDetails"
                }
                is RecordedLayerCommand -> {
                    val children = command.commands
                    for (index in children.indices) {
                        visit(children[index])
                        if (samples.size >= 24) break
                    }
                }
                else -> Unit
            }
        }

        forEach(::visit)
        return samples.joinToString(prefix = "[", postfix = "]")
    }

    private fun RecordedShader.shaderTextDiagnostic(bounds: Rect): String = when (this) {
        is RecordedRadialGradientShader -> {
            val tiled = tiledRadialGradient(bounds)
            "radial=" +
                "center=${center.x.toDouble().rounded1()},${center.y.toDouble().rounded1()} " +
                "r=${radius.toDouble().rounded1()} tile=$tileMode " +
                "expandedR=${tiled.radius.toDouble().rounded1()} " +
                "expandedTile=${tiled.tileMode}"
        }
        is RecordedLinearGradientShader -> "linear"
        is RecordedSweepGradientShader -> "sweep"
        is RecordedImageShader -> "image"
        is RecordedCompositeShader -> "composite:${source.debugName()}/${destination.debugName()}"
    }

    private fun List<RecordedDrawCommand>.textFontStats(): String {
        val fontCounts = linkedMapOf<String, Int>()

        fun visit(command: RecordedDrawCommand) {
            when (command) {
                is RecordedTextCommand -> {
                    val font = command.nativeFontFamilyName
                    fontCounts[font] = (fontCounts[font] ?: 0) + 1
                }
                is RecordedLayerCommand -> {
                    val children = command.commands
                    for (index in children.indices) {
                        visit(children[index])
                    }
                }
                else -> Unit
            }
        }

        forEach(::visit)
        return fontCounts.entries
            .sortedByDescending { it.value }
            .joinToString(prefix = "[", postfix = "]") { "${it.key}:${it.value}" }
    }

    private fun RecordedRectCommand.rectKind(): String {
        val paintKind = when (paint) {
            is RecordedColorPaint -> "color"
            is RecordedShaderPaint -> "shader"
        }
        return "rect:${style.name}:$paintKind"
    }

    private fun List<RecordedDrawCommand>.shapePatternStats(): String {
        var roundRectCount = 0
        var roundRectFill = 0
        var roundRectStroke = 0
        var roundRectColor = 0
        var roundRectShader = 0
        var textCount = 0
        val roundRectKeys = linkedMapOf<String, Int>()
        val textStyleKeys = linkedMapOf<String, Int>()
        val textValueKeys = linkedMapOf<String, Int>()

        fun Float.bucketed(): Int = this.roundToLong().toInt()

        fun recordRoundRect(command: RecordedRoundRectCommand) {
            roundRectCount += 1
            when (command.style) {
                RecordedDrawStyle.Fill -> roundRectFill += 1
                RecordedDrawStyle.Stroke -> roundRectStroke += 1
            }
            when (command.paint) {
                is RecordedColorPaint -> roundRectColor += 1
                is RecordedShaderPaint -> roundRectShader += 1
            }
            val key = "${command.width.bucketed()}x${command.height.bucketed()}:" +
                "r=${command.radiusX.bucketed()}x${command.radiusY.bucketed()}:" +
                command.style.name
            roundRectKeys[key] = (roundRectKeys[key] ?: 0) + 1
        }

        fun recordText(command: RecordedTextCommand) {
            textCount += 1
            val styleKey = "fs=${command.fontSize.bucketed()}:" +
                "base=${command.baseline.bucketed()}:" +
                "color=${command.color.red.toDouble().rounded1()}," +
                "${command.color.green.toDouble().rounded1()}," +
                "${command.color.blue.toDouble().rounded1()}," +
                "${command.color.alpha.toDouble().rounded1()}"
            textStyleKeys[styleKey] = (textStyleKeys[styleKey] ?: 0) + 1
            textValueKeys[command.text] = (textValueKeys[command.text] ?: 0) + 1
        }

        fun visit(command: RecordedDrawCommand) {
            when (command) {
                is RecordedRoundRectCommand -> recordRoundRect(command)
                is RecordedTextCommand -> recordText(command)
                is RecordedLayerCommand -> {
                    val children = command.commands
                    for (index in children.indices) {
                        visit(children[index])
                    }
                }
                else -> Unit
            }
        }

        forEach(::visit)
        val topRoundRects = roundRectKeys.entries
            .sortedByDescending { it.value }
            .take(6)
            .joinToString(prefix = "[", postfix = "]") { "${it.key}:${it.value}" }
        val topTextStyles = textStyleKeys.entries
            .sortedByDescending { it.value }
            .take(6)
            .joinToString(prefix = "[", postfix = "]") { "${it.key}:${it.value}" }
        val topTexts = textValueKeys.entries
            .sortedByDescending { it.value }
            .take(8)
            .joinToString(prefix = "[", postfix = "]") { "${it.key.take(12)}:${it.value}" }
        return "roundRect=$roundRectCount fill=$roundRectFill stroke=$roundRectStroke " +
            "color=$roundRectColor shader=$roundRectShader topRoundRects=$topRoundRects " +
            "text=$textCount textStyles=${textStyleKeys.size} topTextStyles=$topTextStyles " +
            "uniqueTexts=${textValueKeys.size} topTexts=$topTexts"
    }

    private fun List<RecordedDrawCommand>.pathCommandStats(): String {
        var pathCount = 0
        var fillCount = 0
        var strokeCount = 0
        var colorCount = 0
        var shaderCount = 0
        var nonZeroCount = 0
        var evenOddCount = 0
        val sizeKeys = linkedMapOf<String, Int>()
        val colorKeys = linkedMapOf<String, Int>()
        val segmentKeys = linkedMapOf<String, Int>()
        val windowKeys = linkedMapOf<String, Int>()

        fun Float.bucketed(): Int = this.roundToLong().toInt()

        fun Color.diagnosticKey(): String =
            "rgba=${red.toDouble().rounded1()}," +
                "${green.toDouble().rounded1()}," +
                "${blue.toDouble().rounded1()}," +
                alpha.toDouble().rounded1()

        fun RecordedPathCommand.segmentKey(): String {
            var moveCount = 0
            var lineCount = 0
            var quadraticCount = 0
            var cubicCount = 0
            var closeCount = 0
            val pathSegments = segments
            for (index in pathSegments.indices) {
                when (pathSegments[index]) {
                    is RecordedPathMove -> moveCount += 1
                    is RecordedPathLine -> lineCount += 1
                    is RecordedPathQuadratic -> quadraticCount += 1
                    is RecordedPathCubic -> cubicCount += 1
                    RecordedPathClose -> closeCount += 1
                }
            }
            return "seg=${pathSegments.size}:m=$moveCount:l=$lineCount:q=$quadraticCount:" +
                "c=$cubicCount:z=$closeCount"
        }

        fun record(command: RecordedPathCommand) {
            pathCount += 1
            when (command.style) {
                RecordedDrawStyle.Fill -> fillCount += 1
                RecordedDrawStyle.Stroke -> strokeCount += 1
            }
            when (val paint = command.paint) {
                is RecordedColorPaint -> {
                    colorCount += 1
                    val key = paint.color.diagnosticKey()
                    colorKeys[key] = (colorKeys[key] ?: 0) + 1
                }
                is RecordedShaderPaint -> shaderCount += 1
            }
            when (command.fillType) {
                RecordedPathFillType.NonZero -> nonZeroCount += 1
                RecordedPathFillType.EvenOdd -> evenOddCount += 1
            }
            val width = command.boundsRight - command.boundsLeft
            val height = command.boundsBottom - command.boundsTop
            val sizeKey = "${width.bucketed()}x${height.bucketed()}:" +
                "at=${command.boundsLeft.bucketed()},${command.boundsTop.bucketed()}:" +
                command.style.name + ":" + command.fillType.name
            sizeKeys[sizeKey] = (sizeKeys[sizeKey] ?: 0) + 1
            val segmentKey = command.segmentKey()
            segmentKeys[segmentKey] = (segmentKeys[segmentKey] ?: 0) + 1
        }

        fun recordWindow(commands: List<RecordedDrawCommand>, index: Int) {
            fun kindAt(offset: Int): String {
                val commandIndex = index + offset
                return if (commandIndex in commands.indices) {
                    commands[commandIndex].diagnosticKind()
                } else {
                    "edge"
                }
            }
            val key = "${kindAt(-2)}>${kindAt(-1)}>[path]>${kindAt(1)}>${kindAt(2)}"
            windowKeys[key] = (windowKeys[key] ?: 0) + 1
        }

        fun visit(commands: List<RecordedDrawCommand>) {
            for (index in commands.indices) {
                when (val command = commands[index]) {
                    is RecordedPathCommand -> {
                        record(command)
                        recordWindow(commands, index)
                    }
                    is RecordedLayerCommand -> visit(command.commands)
                    else -> Unit
                }
            }
        }

        visit(this)
        val topSizes = sizeKeys.entries
            .sortedByDescending { it.value }
            .take(8)
            .joinToString(prefix = "[", postfix = "]") { "${it.key}:${it.value}" }
        val topColors = colorKeys.entries
            .sortedByDescending { it.value }
            .take(8)
            .joinToString(prefix = "[", postfix = "]") { "${it.key}:${it.value}" }
        val topSegments = segmentKeys.entries
            .sortedByDescending { it.value }
            .take(8)
            .joinToString(prefix = "[", postfix = "]") { "${it.key}:${it.value}" }
        val topWindows = windowKeys.entries
            .sortedByDescending { it.value }
            .take(8)
            .joinToString(prefix = "[", postfix = "]") { "${it.key}:${it.value}" }
        return "path=$pathCount fill=$fillCount stroke=$strokeCount color=$colorCount " +
            "shader=$shaderCount nonZero=$nonZeroCount evenOdd=$evenOddCount " +
            "topSizes=$topSizes topColors=$topColors topSegments=$topSegments topWindows=$topWindows"
    }

    private fun List<RecordedDrawCommand>.layerTreeStats(): String {
        val entries = mutableListOf<String>()

        fun visit(command: RecordedDrawCommand, depth: Int) {
            if (command !is RecordedLayerCommand) {
                return
            }
            entries.add(
                "d=$depth left=${command.left.toDouble().rounded1()} " +
                    "top=${command.top.toDouble().rounded1()} " +
                    "size=${command.width.toDouble().rounded1()}x${command.height.toDouble().rounded1()} " +
                    "triangles=${command.commands.triangleCount()} children=${command.commands.size}"
            )
            val children = command.commands
            for (index in children.indices) {
                visit(children[index], depth + 1)
            }
        }

        forEach { visit(it, depth = 0) }
        return entries.take(16).joinToString(separator = " | ")
    }

    private fun List<RecordedDrawCommand>.triangleCount(): Int {
        var triangleCount = 0

        fun visit(command: RecordedDrawCommand) {
            when (command) {
                is RecordedVerticesCommand -> triangleCount += command.indices.size / 3
                is RecordedLayerCommand -> {
                    val children = command.commands
                    for (index in children.indices) {
                        visit(children[index])
                    }
                }
                else -> Unit
            }
        }

        forEach(::visit)
        return triangleCount
    }

    private fun RecordedDrawCommand.diagnosticKind(): String = when (this) {
        RecordedSaveCommand -> "save"
        RecordedRestoreCommand -> "restore"
        is RecordedClipRectCommand -> "clipRect"
        is RecordedClipPathCommand -> "clipPath"
        is RecordedRectCommand -> "rect"
        is RecordedRoundRectCommand -> "roundRect"
        is RecordedOvalCommand -> "oval"
        is RecordedPointsCommand -> "points"
        is RecordedLineCommand -> "line"
        is RecordedArcCommand -> "arc"
        is RecordedPathCommand -> "path"
        is RecordedVerticesCommand -> "vertices"
        is RecordedImageCommand -> "image"
        is RecordedTextCommand -> "text"
        is RecordedLayerCommand -> "layer"
    }

    private fun RecordedTextCommand.area(): Double =
        width.toDouble().coerceAtLeast(0.0) * height.toDouble().coerceAtLeast(0.0)

    private fun RecordedImageCommand.area(): Double =
        width.toDouble().coerceAtLeast(0.0) * height.toDouble().coerceAtLeast(0.0)

    private fun RecordedImageCommand.sourceArea(): Double =
        (srcRight - srcLeft).toDouble().coerceAtLeast(0.0) *
            (srcBottom - srcTop).toDouble().coerceAtLeast(0.0)

    private fun Double.rounded0(): String =
        roundToLong().toString()

    private fun Double.rounded1(): String =
        ((this * 10.0).roundToLong().toDouble() / 10.0).toString()

    private fun CGContextRef.drawCommands(
        commands: List<RecordedDrawCommand>,
        profiler: NativeReplayProfiler? = null,
        chunkedCommandIds: Set<Int> = emptySet(),
        replayPlan: NativeGraphicsReplayPlan = NativeGraphicsReplayPlan.Default,
    ) {
        var index = 0
        while (index < commands.size) {
            val nextIndex =
                if (replayPlan.hasCellTextRun) {
                    drawCellTextRun(commands, index, profiler).takeIf { it > index }
                } else {
                    null
                }
                    ?: if (replayPlan.hasTextSequenceRun) {
                        drawTextSequenceRun(commands, index, profiler).takeIf { it > index }
                    } else {
                        null
                    } ?: when (commands[index]) {
                    is RecordedTextCommand ->
                        if (replayPlan.hasContiguousTextRun) {
                            drawTextRun(commands, index, profiler)
                        } else {
                            index
                        }
                    RecordedSaveCommand ->
                        if (replayPlan.hasWrappedTextRun) {
                            drawWrappedTextRun(commands, index, profiler).takeIf { it > index }
                        } else {
                            null
                        }
                            ?: if (replayPlan.hasClippedTextRun) {
                                drawClippedTextRun(commands, index, profiler)
                            } else {
                                index
                            }
                    else -> index
                }
            if (nextIndex > index) {
                index = nextIndex
            } else {
                draw(commands[index], profiler, chunkedCommandIds, replayPlan)
                index += 1
            }
        }
    }

    private fun List<RecordedDrawCommand>.replayPlanIfEnabled(): NativeGraphicsReplayPlan =
        if (replayPlanEnabled) {
            val plan = replayPlan()
            if (plan.hasBatchCandidate) {
                plan.copy(
                    hasCellTextRun = true,
                    hasTextSequenceRun = true,
                    hasContiguousTextRun = true,
                    hasClippedTextRun = true,
                    hasWrappedTextRun = true,
                    mode = NativeGraphicsReplayPlanMode.BatchCandidate,
                )
            } else {
                plan.copy(mode = NativeGraphicsReplayPlanMode.SkipImpossibleTextMatchers)
            }
        } else {
            NativeGraphicsReplayPlan.Default.copy(mode = NativeGraphicsReplayPlanMode.Disabled)
        }

    private fun NativeGraphicsReplayPlan.diagnosticsSummary(): String =
        "mode=$mode cell=$hasCellTextRun sequence=$hasTextSequenceRun contiguous=$hasContiguousTextRun " +
            "clipped=$hasClippedTextRun wrapped=$hasWrappedTextRun"

    private fun List<RecordedDrawCommand>.replayPlan(): NativeGraphicsReplayPlan {
        var hasCellTextRun = false
        var hasTextSequenceRun = false
        var hasContiguousTextRun = false
        var hasClippedTextRun = false
        var hasWrappedTextRun = false

        fun visit(commands: List<RecordedDrawCommand>) {
            var index = 0
            while (index < commands.size) {
                if (!hasCellTextRun && commands.mayStartCellTextRunAt(index)) {
                    hasCellTextRun = true
                }
                if (!hasTextSequenceRun && commands.mayStartTextSequenceAt(index)) {
                    hasTextSequenceRun = true
                }
                when (val command = commands[index]) {
                    is RecordedTextCommand -> {
                        if (!hasContiguousTextRun && commands.contiguousTextEnd(index) - index >= NativeTextBatchMinRunLength) {
                            hasContiguousTextRun = true
                        }
                    }
                    RecordedSaveCommand -> {
                        if (!hasWrappedTextRun && commands.mayStartWrappedTextRunAt(index)) {
                            hasWrappedTextRun = true
                        }
                        if (!hasClippedTextRun && index + 3 < commands.size && commands.isClippedTextCommandAt(index)) {
                            hasClippedTextRun = true
                        }
                    }
                    is RecordedLayerCommand -> visit(command.commands)
                    else -> Unit
                }
                if (
                    hasCellTextRun &&
                    hasTextSequenceRun &&
                    hasContiguousTextRun &&
                    hasClippedTextRun &&
                    hasWrappedTextRun
                ) {
                    return
                }
                index += 1
            }
        }

        visit(this)
        return NativeGraphicsReplayPlan(
            hasCellTextRun = hasCellTextRun,
            hasTextSequenceRun = hasTextSequenceRun,
            hasContiguousTextRun = hasContiguousTextRun,
            hasClippedTextRun = hasClippedTextRun,
            hasWrappedTextRun = hasWrappedTextRun,
            mode = NativeGraphicsReplayPlanMode.Default,
        )
    }

    private fun List<RecordedDrawCommand>.mayStartTextSequenceAt(startIndex: Int): Boolean {
        var index = startIndex
        var textCount = 0
        while (index < size && this[index].isTextSequenceCommand()) {
            if (this[index] is RecordedTextCommand) {
                textCount += 1
                if (textCount >= NativeTextSequenceMinTextCount) {
                    return true
                }
            }
            index += 1
        }
        return false
    }

    private fun List<RecordedDrawCommand>.contiguousTextEnd(startIndex: Int): Int {
        var endIndex = startIndex
        while (endIndex < size && (this[endIndex] as? RecordedTextCommand)?.canUseTextBatch == true) {
            endIndex += 1
        }
        return endIndex
    }

    private fun List<RecordedDrawCommand>.mayStartWrappedTextRunAt(startIndex: Int): Boolean {
        var index = startIndex
        var textCount = 0
        while (index < size) {
            val nextIndex = wrappedTextCommandEnd(index) ?: break
            textCount += 1
            if (textCount >= NativeTextBatchMinRunLength) {
                return true
            }
            index = nextIndex
        }
        return false
    }

    private fun List<RecordedDrawCommand>.mayStartCellTextRunAt(startIndex: Int): Boolean {
        var index = startIndex
        var cellCount = 0
        while (index + 3 < size && mayStartCellTextCommandAt(index)) {
            cellCount += 1
            if (cellCount >= NativeCellTextBatchMinRunLength) {
                return true
            }
            index += 4
        }
        return false
    }

    private fun List<RecordedDrawCommand>.mayStartCellTextCommandAt(index: Int): Boolean {
        if (index + 3 >= size) return false
        if (this[index] != RecordedSaveCommand || this[index + 3] != RecordedRestoreCommand) return false
        if (this[index + 1] !is RecordedRoundRectCommand) return false
        return this[index + 2] is RecordedLayerCommand
    }

    private fun CGContextRef.drawTextRun(
        commands: List<RecordedDrawCommand>,
        startIndex: Int,
        profiler: NativeReplayProfiler?,
    ): Int {
        var endIndex = startIndex + 1
        while (endIndex < commands.size && commands[endIndex] is RecordedTextCommand) {
            if (!(commands[endIndex] as RecordedTextCommand).canUseTextBatch) break
            endIndex += 1
        }
        if (endIndex - startIndex < NativeTextBatchMinRunLength) {
            return startIndex
        }

        profiler.measureContiguousTextBatch(endIndex - startIndex) {
            drawTextCommandBatch(commands, startIndex, endIndex)
        }
        return endIndex
    }

    private fun CGContextRef.drawCellTextRun(
        commands: List<RecordedDrawCommand>,
        startIndex: Int,
        profiler: NativeReplayProfiler?,
    ): Int {
        var index = startIndex
        val cells = mutableListOf<CellTextCommand>()
        while (index + 3 < commands.size) {
            val cell = commands.cellTextCommandAt(index) ?: break
            if (cells.any { it.overlaps(cell) }) {
                break
            }
            cells.add(cell)
            index += 4
        }
        val cellCount = cells.size
        if (cellCount < NativeCellTextBatchMinRunLength) {
            return startIndex
        }

        profiler.measureCellTextBatch(cellCount) {
            drawCellTextCommandBatch(cells, cellCount, profiler)
        }
        return index
    }

    private fun CGContextRef.drawTextSequenceRun(
        commands: List<RecordedDrawCommand>,
        startIndex: Int,
        profiler: NativeReplayProfiler?,
    ): Int {
        val endIndex = commands.textSequenceEnd(startIndex)
        if (endIndex <= startIndex) return startIndex
        val textCount = commands.countTextCommands(startIndex, endIndex)
        if (textCount < NativeTextSequenceMinTextCount) return startIndex

        profiler.measureSequenceTextBatch(textCount) {
            drawTextSequenceCommandBatch(commands, startIndex, endIndex, textCount)
        }
        return endIndex
    }

    private fun CGContextRef.drawClippedTextRun(
        commands: List<RecordedDrawCommand>,
        startIndex: Int,
        profiler: NativeReplayProfiler?,
    ): Int {
        var index = startIndex
        var textCount = 0
        while (index + 3 < commands.size && commands.isClippedTextCommandAt(index)) {
            textCount += 1
            index += 4
        }
        if (textCount < NativeClippedTextRunMinLength) {
            return startIndex
        }

        profiler.measureClippedTextBatch(textCount) {
            drawClippedTextCommandBatch(commands, startIndex, index)
        }
        return index
    }

    private fun CGContextRef.drawWrappedTextRun(
        commands: List<RecordedDrawCommand>,
        startIndex: Int,
        profiler: NativeReplayProfiler?,
    ): Int {
        var index = startIndex
        var textCount = 0
        while (index < commands.size) {
            val nextIndex = commands.wrappedTextCommandEnd(index) ?: break
            textCount += 1
            index = nextIndex
        }
        if (textCount < NativeTextBatchMinRunLength) {
            return startIndex
        }

        profiler.measureWrappedTextBatch(textCount) {
            drawWrappedTextCommandBatch(commands, startIndex, index, textCount)
        }
        return index
    }

    private fun List<RecordedDrawCommand>.isClippedTextCommandAt(index: Int): Boolean =
        this[index] == RecordedSaveCommand &&
            this[index + 1] is RecordedClipRectCommand &&
            (this[index + 2] as? RecordedTextCommand)?.isColorText == true &&
            this[index + 3] == RecordedRestoreCommand

    private data class CellTextCommand(
        val roundRect: RecordedRoundRectCommand,
        val layer: RecordedLayerCommand,
        val text: RecordedTextCommand,
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
    ) {
        fun overlaps(other: CellTextCommand): Boolean =
            left < other.right - NativeGraphicsGeometryEpsilon &&
                right > other.left + NativeGraphicsGeometryEpsilon &&
                top < other.bottom - NativeGraphicsGeometryEpsilon &&
                bottom > other.top + NativeGraphicsGeometryEpsilon
    }

    private fun List<RecordedDrawCommand>.cellTextCommandAt(index: Int): CellTextCommand? {
        if (index + 3 >= size) return null
        if (this[index] != RecordedSaveCommand || this[index + 3] != RecordedRestoreCommand) return null
        val roundRect = this[index + 1] as? RecordedRoundRectCommand ?: return null
        val layer = this[index + 2] as? RecordedLayerCommand ?: return null
        if (roundRect.style != RecordedDrawStyle.Fill || roundRect.paint !is RecordedColorPaint) return null
        if (!layer.isTranslatedLayer) return null
        when (layer.clip) {
            null,
            is RecordedLayerRectClip,
            is RecordedLayerRoundRectClip -> Unit
            is RecordedLayerPathClip -> return null
        }
        val text = layer.commands.wrappedSingleTextCommand() ?: return null
        if (!text.isColorText) return null
        val layerLeft = layer.left + layer.translationX + layer.transform.translateX
        val layerTop = layer.top + layer.translationY + layer.transform.translateY
        val layerRight = layerLeft + layer.width
        val layerBottom = layerTop + layer.height
        return CellTextCommand(
            roundRect = roundRect,
            layer = layer,
            text = text,
            left = minOf(roundRect.left, layerLeft),
            top = minOf(roundRect.top, layerTop),
            right = maxOf(roundRect.right, layerRight),
            bottom = maxOf(roundRect.bottom, layerBottom),
        )
    }

    private fun CGContextRef.drawCellTextCommandBatch(
        cells: List<CellTextCommand>,
        count: Int,
        profiler: NativeReplayProfiler?,
    ) {
        val texts = ArrayList<String>(count)
        val fontFamilyNames = ArrayList<String>(count)
        val textStyles = DoubleArray(count * 3)
        val rects = DoubleArray(count * 4)
        val styles = DoubleArray(count * 6)

        CGContextSaveGState(this)
        try {
            for (cell in cells) {
                profiler.measureRoundRect { drawRoundRectCommand(cell.roundRect, profiler) }
            }
        } finally {
            profiler.measureState { CGContextRestoreGState(this) }
        }

        for (cellIndex in cells.indices) {
            val cell = cells[cellIndex]
            val layer = cell.layer
            val text = cell.text
            val color = (text.paint as RecordedColorPaint).color
            val translateX = layer.left + layer.translationX + layer.transform.translateX
            val translateY = layer.top + layer.translationY + layer.transform.translateY
            texts.add(text.text)
            fontFamilyNames.add(text.nativeFontFamilyName)

            val textStyleOffset = cellIndex * 3
            textStyles[textStyleOffset] = text.fontWeight.toDouble()
            textStyles[textStyleOffset + 1] = text.fontStyle.toDouble()
            textStyles[textStyleOffset + 2] = text.letterSpacing.toDouble()

            val rectOffset = cellIndex * 4
            rects[rectOffset] = (translateX + text.left).toDouble()
            rects[rectOffset + 1] = (translateY + text.top).toDouble()
            rects[rectOffset + 2] = text.width.toDouble()
            rects[rectOffset + 3] = text.height.toDouble()

            val styleOffset = cellIndex * 6
            styles[styleOffset] = text.fontSize.toDouble()
            styles[styleOffset + 1] = text.baseline.toDouble()
            styles[styleOffset + 2] = color.red.toDouble()
            styles[styleOffset + 3] = color.green.toDouble()
            styles[styleOffset + 4] = color.blue.toDouble()
            styles[styleOffset + 5] = color.alpha.toDouble()
        }

        cmp_drawNativeGraphicsTextBatch(
            context = this,
            texts = texts,
            fontFamilyNames = fontFamilyNames,
            textStyles = textStyles.refTo(0),
            rects = rects.refTo(0),
            styles = styles.refTo(0),
            count = cells.size.toULong(),
        )
    }

    private fun List<RecordedDrawCommand>.textSequenceEnd(startIndex: Int): Int {
        if (!this[startIndex].isTextSequenceCommand()) return startIndex
        var index = startIndex
        var textCount = 0
        while (index < size && this[index].isTextSequenceCommand()) {
            if (this[index] is RecordedTextCommand) {
                textCount += 1
            }
            index += 1
        }
        return if (textCount >= NativeTextSequenceMinTextCount) index else startIndex
    }

    private fun List<RecordedDrawCommand>.countTextCommands(startIndex: Int, endIndex: Int): Int {
        var count = 0
        var index = startIndex
        while (index < endIndex) {
            if (this[index] is RecordedTextCommand) {
                count += 1
            }
            index += 1
        }
        return count
    }

    private fun RecordedDrawCommand.isTextSequenceCommand(): Boolean =
        this == RecordedSaveCommand ||
            this == RecordedRestoreCommand ||
            this is RecordedClipRectCommand ||
            this is RecordedTextCommand && canUseTextBatch ||
            this is RecordedRectCommand && isTextSequenceRectStroke()

    private fun RecordedRectCommand.isTextSequenceRectStroke(): Boolean =
        style == RecordedDrawStyle.Stroke &&
            paint is RecordedColorPaint &&
            strokeCap == RecordedStrokeCap.Butt &&
            strokeJoin == RecordedStrokeJoin.Miter &&
            strokeMiterLimit == 4f

    private fun List<RecordedDrawCommand>.wrappedTextCommandEnd(
        index: Int,
        maxDepth: Int = NativeWrappedTextMaxSaveDepth,
    ): Int? {
        val textIndex = wrappedTextCommandIndex(index, maxDepth) ?: return null
        val depth = textIndex - index
        return (textIndex + depth + 1).takeIf { it <= size }
    }

    private fun List<RecordedDrawCommand>.wrappedTextCommandIndex(
        index: Int,
        maxDepth: Int = NativeWrappedTextMaxSaveDepth,
    ): Int? {
        var depth = 0
        while (
            depth < maxDepth &&
            index + depth < size &&
            this[index + depth] == RecordedSaveCommand
        ) {
            depth += 1
        }
        if (depth == 0) return null
        val textIndex = index + depth
        if (textIndex >= size || (this[textIndex] as? RecordedTextCommand)?.canUseTextBatch != true) return null
        var restoreIndex = textIndex + 1
        repeat(depth) {
            if (restoreIndex >= size || this[restoreIndex] != RecordedRestoreCommand) return null
            restoreIndex += 1
        }
        return textIndex
    }

    private fun CGContextRef.draw(
        command: RecordedDrawCommand,
        profiler: NativeReplayProfiler? = null,
        chunkedCommandIds: Set<Int> = emptySet(),
        replayPlan: NativeGraphicsReplayPlan = NativeGraphicsReplayPlan.Default,
    ) {
        when (command) {
            RecordedSaveCommand -> profiler.measureState { CGContextSaveGState(this) }
            RecordedRestoreCommand -> profiler.measureState { CGContextRestoreGState(this) }
            is RecordedClipRectCommand -> profiler.measureClip { CGContextClipToRect(this, command.toCGRect()) }
            is RecordedClipPathCommand -> profiler.measureClip { clipPathCommand(command) }
            is RecordedRectCommand -> profiler.measureRect { drawRectCommand(command, profiler) }
            is RecordedRoundRectCommand -> profiler.measureRoundRect { drawRoundRectCommand(command, profiler) }
            is RecordedOvalCommand -> profiler.measureOval { drawOvalCommand(command, profiler) }
            is RecordedPointsCommand -> profiler.measureOval { drawPointsCommand(command) }
            is RecordedLineCommand -> profiler.measureLine { drawLineCommand(command) }
            is RecordedArcCommand -> profiler.measurePath { drawArcCommand(command, profiler) }
            is RecordedPathCommand -> profiler.measurePath { drawPathCommand(command, profiler) }
            is RecordedVerticesCommand -> {
                if (command.identityHashCode() !in chunkedCommandIds) {
                    profiler.measureVertices { drawVerticesCommand(command) }
                }
            }
            is RecordedImageCommand -> profiler.measureImage { drawImageCommand(command, profiler) }
            is RecordedTextCommand -> {
                profiler.measureSingleText(command, context = "direct") { drawTextCommand(command) }
            }
            is RecordedLayerCommand -> drawLayerCommand(command, profiler, chunkedCommandIds, replayPlan)
        }
    }

    private fun CGContextRef.drawLayerCommand(
        command: RecordedLayerCommand,
        profiler: NativeReplayProfiler?,
        chunkedCommandIds: Set<Int>,
        replayPlan: NativeGraphicsReplayPlan,
    ) {
        if (drawTranslatedSingleTextLayerCommand(command, profiler)) {
            return
        }
        CGContextSaveGState(this)
        try {
            if (command.isTranslatedLayer) {
                profiler.measureLayer {
                    CGContextTranslateCTM(
                        this,
                        (command.left + command.translationX + command.transform.translateX).toDouble(),
                        (command.top + command.translationY + command.transform.translateY).toDouble(),
                    )
                    drawLayerShadow(command)
                    applyLayerClip(command)
                }
            } else {
                profiler.measureLayer {
                    CGContextConcatCTM(
                        this,
                        CGAffineTransformMake(
                            a = command.transform.scaleXToX.toDouble(),
                            b = command.transform.scaleXToY.toDouble(),
                            c = command.transform.scaleYToX.toDouble(),
                            d = command.transform.scaleYToY.toDouble(),
                            tx = command.transform.translateX.toDouble(),
                            ty = command.transform.translateY.toDouble(),
                        )
                    )
                    CGContextTranslateCTM(
                        this,
                        (command.left + command.translationX + command.pivotX).toDouble(),
                        (command.top + command.translationY + command.pivotY).toDouble(),
                    )
                    if (command.rotationZ != 0f) {
                        CGContextRotateCTM(this, command.rotationZ.toRadians())
                    }
                    CGContextScaleCTM(this, command.scaleX.toDouble(), command.scaleY.toDouble())
                    CGContextTranslateCTM(this, (-command.pivotX).toDouble(), (-command.pivotY).toDouble())
                    CGContextSetAlpha(this, command.alpha.coerceIn(0f, 1f).toDouble())
                    drawLayerShadow(command)
                    applyLayerBackingClipIfNeeded(command)
                    applyLayerClip(command)
                }
            }
            val children = command.commands
            drawCommands(children, profiler, chunkedCommandIds, replayPlan)
        } finally {
            profiler.measureState { CGContextRestoreGState(this) }
        }
    }

    private fun CGContextRef.drawTranslatedSingleTextLayerCommand(
        command: RecordedLayerCommand,
        profiler: NativeReplayProfiler?,
    ): Boolean {
        if (!command.isTranslatedLayer) return false
        val textCommand = command.commands.wrappedSingleTextCommand() ?: return false
        CGContextSaveGState(this)
        try {
            profiler.measureLayer {
                CGContextTranslateCTM(
                    this,
                    (command.left + command.translationX + command.transform.translateX).toDouble(),
                    (command.top + command.translationY + command.transform.translateY).toDouble(),
                )
                drawLayerShadow(command)
                applyLayerClip(command)
            }
            if (profiler == null) {
                drawTextCommand(textCommand)
            } else {
                profiler.measureSingleText(
                    textCommand,
                    context = "translatedLayer:${command.diagnosticClipName()}:${
                        command.width.toDouble().rounded0()
                    }x${command.height.toDouble().rounded0()}"
                ) {
                    drawTextCommand(textCommand)
                }
            }
        } finally {
            profiler.measureState { CGContextRestoreGState(this) }
        }
        return true
    }

    private fun RecordedLayerCommand.diagnosticClipName(): String =
        when (clip) {
            null -> "none"
            is RecordedLayerRectClip -> "rect"
            is RecordedLayerRoundRectClip -> "roundRect"
            is RecordedLayerPathClip -> "path"
        }

    private fun List<RecordedDrawCommand>.wrappedSingleTextCommand(): RecordedTextCommand? {
        var index = 0
        while (index < size && this[index] == RecordedSaveCommand) {
            index += 1
        }
        val text = getOrNull(index) as? RecordedTextCommand ?: return null
        index += 1
        while (index < size && this[index] == RecordedRestoreCommand) {
            index += 1
        }
        return text.takeIf { index == size }
    }

    fun drawRenderChunk(chunk: NativeGraphicsRenderChunk, rect: CValue<CGRect>) {
        val context = UIGraphicsGetCurrentContext() ?: return
        val scale = contentScale()
        CGContextSaveGState(context)
        try {
            if (scale > 0.0 && scale != 1.0) {
                CGContextScaleCTM(context, 1.0 / scale, 1.0 / scale)
            }
            CGContextTranslateCTM(context, -chunk.left.toDouble(), -chunk.top.toDouble())
            context.drawCommands(chunk.commands)
        } finally {
            CGContextRestoreGState(context)
        }
    }

    fun renderChunkImage(
        chunk: NativeGraphicsRenderChunk,
        sourceScale: Double,
        rasterScale: Double,
    ): CGImageRef? {
        val drawScale = if (sourceScale > 0.0) rasterScale / sourceScale else 1.0
        val pixelWidth = ceil(chunk.width.toDouble() * drawScale).toInt().coerceAtLeast(1)
        val pixelHeight = ceil(chunk.height.toDouble() * drawScale).toInt().coerceAtLeast(1)
        val colorSpace = colorSpace ?: return null
        val context = CGBitmapContextCreate(
            data = null,
            width = pixelWidth.toULong(),
            height = pixelHeight.toULong(),
            bitsPerComponent = 8u,
            bytesPerRow = (4 * pixelWidth).toULong(),
            space = colorSpace,
            bitmapInfo = CGImageAlphaInfo.kCGImageAlphaPremultipliedFirst.value or kCGImageByteOrder32Little,
        ) ?: return null

        try {
            if (drawScale > 0.0 && drawScale != 1.0) {
                CGContextScaleCTM(context, drawScale, drawScale)
            }
            CGContextTranslateCTM(context, 0.0, chunk.height.toDouble())
            CGContextScaleCTM(context, 1.0, -1.0)
            CGContextTranslateCTM(context, -chunk.left.toDouble(), -chunk.top.toDouble())
            context.drawCommands(chunk.commands)
            return CGBitmapContextCreateImage(context)
        } finally {
            CGContextRelease(context)
        }
    }

    private fun CGContextRef.applyLayerClip(command: RecordedLayerCommand) {
        when (val clip = command.clip) {
            null -> return
            is RecordedLayerRectClip -> {
                CGContextClipToRect(
                    this,
                    CGRectMake(
                        clip.left.toDouble(),
                        clip.top.toDouble(),
                        (clip.right - clip.left).toDouble(),
                        (clip.bottom - clip.top).toDouble(),
                    )
                )
            }
            is RecordedLayerRoundRectClip -> {
                val path = CGPathCreateMutable() ?: return
                try {
                    val rect = CGRectMake(
                        clip.left.toDouble(),
                        clip.top.toDouble(),
                        (clip.right - clip.left).toDouble(),
                        (clip.bottom - clip.top).toDouble(),
                    )
                    val radiusX = clip.radiusX.clampedCornerRadius((clip.right - clip.left).toDouble())
                    val radiusY = clip.radiusY.clampedCornerRadius((clip.bottom - clip.top).toDouble())
                    CGPathAddRoundedRect(
                        path,
                        null,
                        rect,
                        radiusX,
                        radiusY,
                    )
                    CGContextAddPath(this, path)
                    CGContextClip(this)
                } finally {
                    CGPathRelease(path)
                }
            }
            is RecordedLayerPathClip -> {
                val path = CGPathCreateMutable() ?: return
                try {
                    val segments = clip.segments
                    for (index in segments.indices) {
                        path.add(segments[index])
                    }
                    CGContextAddPath(this, path)
                    if (clip.fillType == RecordedPathFillType.EvenOdd) {
                        CGContextEOClip(this)
                    } else {
                        CGContextClip(this)
                    }
                } finally {
                    CGPathRelease(path)
                }
            }
        }
    }

    private fun CGContextRef.applyLayerBackingClipIfNeeded(command: RecordedLayerCommand) {
        if (command.alpha >= 1f || command.width <= 0f || command.height <= 0f) {
            return
        }
        CGContextClipToRect(
            this,
            CGRectMake(
                0.0,
                0.0,
                command.width.toDouble(),
                command.height.toDouble(),
            )
        )
    }

    private fun CGContextRef.drawLayerShadow(command: RecordedLayerCommand) {
        val elevation = command.shadowElevation
        if (elevation <= 0f) return
        val color = command.spotShadowColor.takeIf { it.alpha > 0f }
            ?: command.ambientShadowColor.takeIf { it.alpha > 0f }
            ?: return
        val cgColor = CGColorCreateGenericRGB(
            color.red.toDouble(),
            color.green.toDouble(),
            color.blue.toDouble(),
            (color.alpha * 0.28f).coerceIn(0f, 1f).toDouble(),
        ) ?: return
        CGContextSaveGState(this)
        try {
            CGContextSetShadowWithColor(
                this,
                CGSizeMake(0.0, (elevation * 0.35f).toDouble()),
                (elevation * 0.75f).toDouble(),
                cgColor,
            )
            CGContextSetRGBFillColor(this, 0.0, 0.0, 0.0, 1.0)
            fillLayerShadowShape(command)
        } finally {
            CGContextRestoreGState(this)
            CGColorRelease(cgColor)
        }
    }

    private fun CGContextRef.fillLayerShadowShape(command: RecordedLayerCommand) {
        when (val clip = command.shadowClip) {
            null -> CGContextFillRect(
                this,
                CGRectMake(
                    0.0,
                    0.0,
                    command.width.toDouble(),
                    command.height.toDouble(),
                )
            )
            is RecordedLayerRectClip -> CGContextFillRect(
                this,
                CGRectMake(
                    clip.left.toDouble(),
                    clip.top.toDouble(),
                    (clip.right - clip.left).toDouble(),
                    (clip.bottom - clip.top).toDouble(),
                )
            )
            is RecordedLayerRoundRectClip -> {
                val path = CGPathCreateMutable() ?: return
                try {
                    val rect = CGRectMake(
                        clip.left.toDouble(),
                        clip.top.toDouble(),
                        (clip.right - clip.left).toDouble(),
                        (clip.bottom - clip.top).toDouble(),
                    )
                    CGPathAddRoundedRect(
                        path,
                        null,
                        rect,
                        clip.radiusX.clampedCornerRadius((clip.right - clip.left).toDouble()),
                        clip.radiusY.clampedCornerRadius((clip.bottom - clip.top).toDouble()),
                    )
                    CGContextAddPath(this, path)
                    CGContextFillPath(this)
                } finally {
                    CGPathRelease(path)
                }
            }
            is RecordedLayerPathClip -> {
                val path = CGPathCreateMutable() ?: return
                try {
                    for (segment in clip.segments) {
                        path.add(segment)
                    }
                    CGContextAddPath(this, path)
                    if (clip.fillType == RecordedPathFillType.EvenOdd) {
                        CGContextEOFillPath(this)
                    } else {
                        CGContextFillPath(this)
                    }
                } finally {
                    CGPathRelease(path)
                }
            }
        }
    }

    private fun CGContextRef.drawRectCommand(
        command: RecordedRectCommand,
        profiler: NativeReplayProfiler?,
    ) {
        val rect = command.toCGRect()
        when (command.style) {
            RecordedDrawStyle.Fill -> {
                drawPaintedFill(
                    paint = command.paint,
                    bounds = command.boundsRect,
                    profiler = profiler,
                    colorFill = { CGContextFillRect(this, rect) },
                    shaderClip = { CGContextClipToRect(this, rect) },
                )
            }
            RecordedDrawStyle.Stroke -> {
                val color = command.paint.colorOrNull() ?: return
                setStrokeColor(color)
                setStrokeStyle(
                    command.strokeWidth,
                    command.strokeCap,
                    command.strokeJoin,
                    command.strokeMiterLimit,
                    command.pathEffect,
                )
                CGContextStrokeRectWithWidth(this, rect, command.strokeWidth.toDouble())
            }
        }
    }

    private fun CGContextRef.drawRoundRectCommand(
        command: RecordedRoundRectCommand,
        profiler: NativeReplayProfiler?,
    ) {
        val rect = command.toCGRect()
        val radiusX = command.radiusX.clampedCornerRadius(command.width.toDouble())
        val radiusY = command.radiusY.clampedCornerRadius(command.height.toDouble())
        val paint = command.paint
        if (
            command.style == RecordedDrawStyle.Fill &&
            paint is RecordedColorPaint &&
            radiusX.isHalfOf(command.width.toDouble()) &&
            radiusY.isHalfOf(command.height.toDouble())
        ) {
            setFillColor(paint.color)
            CGContextFillEllipseInRect(this, rect)
            return
        }

        val path = CGPathCreateMutable() ?: return
        try {
            CGPathAddRoundedRect(
                path,
                null,
                rect,
                radiusX,
                radiusY,
            )
            CGContextAddPath(this, path)
            when (command.style) {
                RecordedDrawStyle.Fill -> {
                    drawPaintedFill(
                        paint = command.paint,
                        bounds = command.boundsRect,
                        profiler = profiler,
                        colorFill = { CGContextFillPath(this) },
                        shaderClip = { CGContextClip(this) },
                    )
                }
                RecordedDrawStyle.Stroke -> {
                    val color = command.paint.colorOrNull() ?: return
                    setStrokeColor(color)
                    setStrokeStyle(
                        command.strokeWidth,
                        command.strokeCap,
                        command.strokeJoin,
                        command.strokeMiterLimit,
                        command.pathEffect,
                    )
                    CGContextStrokePath(this)
                }
            }
        } finally {
            CGPathRelease(path)
        }
    }

    private fun CGContextRef.drawOvalCommand(
        command: RecordedOvalCommand,
        profiler: NativeReplayProfiler?,
    ) {
        val rect = command.toCGRect()
        when (command.style) {
            RecordedDrawStyle.Fill -> {
                drawPaintedFill(
                    paint = command.paint,
                    bounds = command.boundsRect,
                    profiler = profiler,
                    colorFill = { CGContextFillEllipseInRect(this, rect) },
                    shaderClip = {
                        CGContextAddEllipseInRect(this, rect)
                        CGContextClip(this)
                    },
                )
            }
            RecordedDrawStyle.Stroke -> {
                val color = command.paint.colorOrNull() ?: return
                setStrokeColor(color)
                setStrokeStyle(command.strokeWidth, command.strokeCap, pathEffect = command.pathEffect)
                CGContextStrokeEllipseInRect(this, rect)
            }
        }
    }

    private fun CGContextRef.drawPointsCommand(command: RecordedPointsCommand) {
        val color = command.paint.colorOrNull() ?: return
        if (command.points.isEmpty()) return
        setFillColor(color)
        when (command.strokeCap) {
            RecordedStrokeCap.Square -> drawSquarePoints(command)
            else -> drawRoundPoints(command)
        }
    }

    private fun CGContextRef.drawRoundPoints(command: RecordedPointsCommand) {
        CGContextSaveGState(this)
        try {
            setStrokeStyle(command.strokeWidth, RecordedStrokeCap.Round)
            memScoped {
                val segmentCount = command.points.size
                val coordinates = allocArray<DoubleVar>(segmentCount * 2)
                var sourceIndex = 0
                var coordinateIndex = 0
                while (sourceIndex + 1 < command.points.size) {
                    val x = command.points[sourceIndex].toDouble()
                    val y = command.points[sourceIndex + 1].toDouble()
                    coordinates[coordinateIndex] = x
                    coordinates[coordinateIndex + 1] = y
                    coordinates[coordinateIndex + 2] = x
                    coordinates[coordinateIndex + 3] = y
                    sourceIndex += 2
                    coordinateIndex += 4
                }
                val segments = coordinates.reinterpret<CGPoint>()
                CGContextStrokeLineSegments(this@drawRoundPoints, segments, segmentCount.toULong())
            }
        } finally {
            CGContextRestoreGState(this)
        }
    }

    private fun CGContextRef.drawSquarePoints(command: RecordedPointsCommand) {
        val halfStroke = command.strokeWidth.toDouble() * 0.5
        val size = command.strokeWidth.toDouble()
        CGContextBeginPath(this)
        var index = 0
        while (index + 1 < command.points.size) {
            val x = command.points[index].toDouble() - halfStroke
            val y = command.points[index + 1].toDouble() - halfStroke
            CGContextAddRect(this, CGRectMake(x, y, size, size))
            index += 2
        }
        CGContextFillPath(this)
    }

    private fun CGContextRef.drawLineCommand(command: RecordedLineCommand) {
        val color = command.paint.colorOrNull() ?: return
        setStrokeColor(color)
        setStrokeStyle(command.strokeWidth, command.strokeCap, pathEffect = command.pathEffect)
        CGContextBeginPath(this)
        CGContextMoveToPoint(this, command.x1.toDouble(), command.y1.toDouble())
        CGContextAddLineToPoint(this, command.x2.toDouble(), command.y2.toDouble())
        CGContextStrokePath(this)
    }

    private fun CGContextRef.drawArcCommand(
        command: RecordedArcCommand,
        profiler: NativeReplayProfiler?,
    ) {
        val path = UIBezierPath.bezierPath()
        val centerX = ((command.left + command.right) * 0.5f).toDouble()
        val centerY = ((command.top + command.bottom) * 0.5f).toDouble()
        val radius = minOf(command.width, command.height).toDouble() * 0.5
        CGContextSaveGState(this)
        CGContextTranslateCTM(this, centerX, centerY)
        if (command.width > 0f && command.height > 0f) {
            CGContextScaleCTM(this, command.width.toDouble() / command.height.toDouble(), 1.0)
        }
        path.addArcWithCenter(
            center = platform.CoreGraphics.CGPointMake(
                0.0,
                0.0,
            ),
            radius = radius,
            startAngle = command.startAngle.toRadians(),
            endAngle = (command.startAngle + command.sweepAngle).toRadians(),
            clockwise = command.sweepAngle >= 0f,
        )
        if (command.useCenter) {
            path.addLineToPoint(
                platform.CoreGraphics.CGPointMake(
                    0.0,
                    0.0,
                )
            )
            path.closePath()
        }
        try {
            when (command.style) {
                RecordedDrawStyle.Fill -> {
                    drawPaintedFill(
                        paint = command.paint,
                        bounds = command.boundsRect,
                        profiler = profiler,
                        colorFill = { path.fill() },
                        shaderClip = {
                            CGContextAddPath(this, path.CGPath)
                            CGContextClip(this)
                        },
                    )
                }
                RecordedDrawStyle.Stroke -> {
                    val color = command.paint.colorOrNull() ?: return
                    setStrokeColor(color)
                    path.lineWidth = command.strokeWidth.toDouble()
                    path.lineCapStyle = command.strokeCap.toCGLineCap()
                    path.stroke()
                }
            }
        } finally {
            CGContextRestoreGState(this)
        }
    }

    private fun CGContextRef.drawPathCommand(
        command: RecordedPathCommand,
        profiler: NativeReplayProfiler?,
    ) {
        val path = CGPathCreateMutable() ?: return
        try {
            val segments = command.segments
            for (index in segments.indices) {
                path.add(segments[index])
            }
            setStrokeStyle(
                strokeWidth = command.strokeWidth,
                strokeCap = command.strokeCap,
                strokeJoin = command.strokeJoin,
                strokeMiterLimit = command.strokeMiterLimit,
                pathEffect = command.pathEffect,
            )
            CGContextAddPath(this, path)
            when (command.style) {
                RecordedDrawStyle.Fill -> {
                    drawPaintedFill(
                        paint = command.paint,
                        bounds = command.boundsRect,
                        profiler = profiler,
                        colorFill = {
                            if (command.fillType == RecordedPathFillType.EvenOdd) {
                                CGContextEOFillPath(this)
                            } else {
                                CGContextFillPath(this)
                            }
                        },
                        shaderClip = {
                            if (command.fillType == RecordedPathFillType.EvenOdd) {
                                CGContextEOClip(this)
                            } else {
                                CGContextClip(this)
                            }
                        },
                    )
                }
                RecordedDrawStyle.Stroke -> {
                    val color = command.paint.colorOrNull() ?: return
                    setStrokeColor(color)
                    CGContextStrokePath(this)
                }
            }
        } finally {
            CGPathRelease(path)
        }
    }

    private fun CGContextRef.drawVerticesCommand(command: RecordedVerticesCommand) {
        val positions = command.positions
        val colors = command.colors
        val indices = command.indices
        if (positions.size < 6 || colors.isEmpty() || indices.size < 3) return

        CGContextSaveGState(this)
        try {
            concatTransform(command.transform)
            positions.usePinned { pinnedPositions ->
                colors.usePinned { pinnedColors ->
                    indices.usePinned { pinnedIndices ->
                        cmp_drawNativeGraphicsVertices(
                            context = this,
                            positions = pinnedPositions.addressOf(0),
                            positionCount = positions.size.toULong(),
                            colors = pinnedColors.addressOf(0),
                            colorCount = colors.size.toULong(),
                            indices = pinnedIndices.addressOf(0),
                            indexCount = indices.size.toULong(),
                            alpha = command.alpha.toDouble(),
                        )
                    }
                }
            }
        } finally {
            CGContextRestoreGState(this)
        }
    }

    private fun CGContextRef.concatTransform(transform: RecordedTransform) {
        if (transform == RecordedTransform()) {
            return
        }
        CGContextConcatCTM(
            this,
            CGAffineTransformMake(
                a = transform.scaleXToX.toDouble(),
                b = transform.scaleXToY.toDouble(),
                c = transform.scaleYToX.toDouble(),
                d = transform.scaleYToY.toDouble(),
                tx = transform.translateX.toDouble(),
                ty = transform.translateY.toDouble(),
            )
        )
    }

    private fun CGContextRef.drawImageCommand(command: RecordedImageCommand, profiler: NativeReplayProfiler?) {
        val tintColor = command.tintColor
        if (command.drawsWholeImage) {
            if (tintColor != null) {
                val mask = cachedMaskImage(command.image, profiler) ?: return
                drawTintedImageMask(command, mask, tintColor)
            } else {
                val cgImage = cachedCGImage(command.image, profiler) ?: return
                drawUprightCGImage(command.left, command.top, command.width, command.height, cgImage)
            }
            return
        }

        val srcWidth = command.srcRight - command.srcLeft
        val srcHeight = command.srcBottom - command.srcTop
        if (srcWidth <= 0 || srcHeight <= 0) return

        CGContextSaveGState(this)
        try {
            val dstWidth = command.width
            val dstHeight = command.height
            if (dstWidth <= 0f || dstHeight <= 0f) return

            CGContextClipToRect(this, command.toCGRect())
            CGContextTranslateCTM(
                this,
                command.left.toDouble() - command.srcLeft.toDouble() * dstWidth / srcWidth.toDouble(),
                command.top.toDouble() - command.srcTop.toDouble() * dstHeight / srcHeight.toDouble(),
            )
            CGContextScaleCTM(
                this,
                dstWidth.toDouble() / srcWidth.toDouble(),
                dstHeight.toDouble() / srcHeight.toDouble(),
            )
            if (tintColor != null) {
                val mask = cachedMaskImage(command.image, profiler) ?: return
                drawTintedImageMask(
                    imageWidth = command.image.width.toDouble(),
                    imageHeight = command.image.height.toDouble(),
                    mask = mask,
                    color = tintColor,
                )
            } else {
                val cgImage = cachedCGImage(command.image, profiler) ?: return
                drawUprightCGImage(
                    left = 0f,
                    top = 0f,
                    width = command.image.width.toFloat(),
                    height = command.image.height.toFloat(),
                    image = cgImage,
                )
            }
        } finally {
            CGContextRestoreGState(this)
        }
    }

    private fun CGContextRef.drawUprightCGImage(
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        image: CGImageRef,
    ) {
        if (width <= 0f || height <= 0f) return
        CGContextSaveGState(this)
        try {
            CGContextTranslateCTM(this, 0.0, (top * 2f + height).toDouble())
            CGContextScaleCTM(this, 1.0, -1.0)
            CGContextDrawImage(
                this,
                CGRectMake(left.toDouble(), top.toDouble(), width.toDouble(), height.toDouble()),
                image,
            )
        } finally {
            CGContextRestoreGState(this)
        }
    }

    private fun CGContextRef.drawTintedImageMask(
        command: RecordedImageCommand,
        mask: CGImageRef,
        color: Color,
    ) {
        CGContextSaveGState(this)
        try {
            drawTintedImageMask(
                imageWidth = command.width.toDouble(),
                imageHeight = command.height.toDouble(),
                mask = mask,
                color = color,
                rect = command.toCGRect(),
            )
        } finally {
            CGContextRestoreGState(this)
        }
    }

    private fun CGContextRef.drawTintedImageMask(
        imageWidth: Double,
        imageHeight: Double,
        mask: CGImageRef,
        color: Color,
        rect: CValue<CGRect> = CGRectMake(0.0, 0.0, imageWidth, imageHeight),
    ) {
        CGContextClipToMask(this, rect, mask)
        setFillColor(color)
        CGContextFillRect(this, rect)
    }

    private fun CGContextRef.drawTextCommand(command: RecordedTextCommand) {
        when (val paint = command.paint) {
            is RecordedColorPaint -> {
                val color = paint.color
                drawTextClippedIfNeeded(command) {
                    cmp_drawNativeGraphicsTextRaw(
                        context = this,
                        text = command.text,
                        fontFamilyName = command.nativeFontFamilyName,
                        fontWeight = command.fontWeight.toDouble(),
                        fontStyle = command.fontStyle.toLong(),
                        letterSpacing = command.letterSpacing.toDouble(),
                        x = command.drawLeft.toDouble(),
                        y = command.drawTop.toDouble(),
                        width = command.drawWidth.toDouble(),
                        height = command.drawHeight.toDouble(),
                        fontSize = command.fontSize.toDouble(),
                        baseline = command.baseline.toDouble(),
                        horizontalAlignment = command.horizontalAlignment.toDouble(),
                        red = color.red.toDouble(),
                        green = color.green.toDouble(),
                        blue = color.blue.toDouble(),
                        alpha = color.alpha.toDouble(),
                    )
                }
            }
            is RecordedShaderPaint -> {
                drawPaintedFill(
                    paint = paint,
                    bounds = command.paintBoundsRect,
                    profiler = null,
                    colorFill = {},
                    shaderClip = {
                        clipTextCommand(command)
                    },
                )
            }
        }
    }

    private inline fun CGContextRef.drawTextClippedIfNeeded(
        command: RecordedTextCommand,
        draw: () -> Unit,
    ) {
        if (!command.hasSeparateDrawBounds) {
            draw()
            return
        }
        CGContextSaveGState(this)
        try {
            CGContextClipToRect(this, command.toCGRect())
            draw()
        } finally {
            CGContextRestoreGState(this)
        }
    }

    private fun CGContextRef.clipTextCommand(command: RecordedTextCommand) {
        cmp_clipNativeGraphicsTextRaw(
            context = this,
            text = command.text,
            fontFamilyName = command.nativeFontFamilyName,
            fontWeight = command.fontWeight.toDouble(),
            fontStyle = command.fontStyle.toLong(),
            letterSpacing = command.letterSpacing.toDouble(),
            x = command.drawLeft.toDouble(),
            y = command.drawTop.toDouble(),
            width = command.drawWidth.toDouble(),
            height = command.drawHeight.toDouble(),
            fontSize = command.fontSize.toDouble(),
            baseline = command.baseline.toDouble(),
            horizontalAlignment = command.horizontalAlignment.toDouble(),
            fitTextToWidth = command.shouldFitShaderTextToWidth,
        )
    }

    private fun CGContextRef.drawTextCommandBatch(
        commands: List<RecordedDrawCommand>,
        startIndex: Int,
        endIndex: Int,
    ) {
        val count = endIndex - startIndex
        val texts = ArrayList<String>(count)
        val fontFamilyNames = ArrayList<String>(count)
        val textStyles = DoubleArray(count * 3)
        val rects = DoubleArray(count * 4)
        val styles = DoubleArray(count * 6)
        var commandIndex = startIndex
        var textIndex = 0
        while (commandIndex < endIndex) {
            val command = commands[commandIndex] as RecordedTextCommand
            val color = (command.paint as RecordedColorPaint).color
            texts.add(command.text)
            fontFamilyNames.add(command.nativeFontFamilyName)

            val textStyleOffset = textIndex * 3
            textStyles[textStyleOffset] = command.fontWeight.toDouble()
            textStyles[textStyleOffset + 1] = command.fontStyle.toDouble()
            textStyles[textStyleOffset + 2] = command.letterSpacing.toDouble()

            val rectOffset = textIndex * 4
            rects[rectOffset] = command.left.toDouble()
            rects[rectOffset + 1] = command.top.toDouble()
            rects[rectOffset + 2] = command.width.toDouble()
            rects[rectOffset + 3] = command.height.toDouble()

            val styleOffset = textIndex * 6
            styles[styleOffset] = command.fontSize.toDouble()
            styles[styleOffset + 1] = command.baseline.toDouble()
            styles[styleOffset + 2] = color.red.toDouble()
            styles[styleOffset + 3] = color.green.toDouble()
            styles[styleOffset + 4] = color.blue.toDouble()
            styles[styleOffset + 5] = color.alpha.toDouble()

            commandIndex += 1
            textIndex += 1
        }

        cmp_drawNativeGraphicsTextBatch(
            context = this,
            texts = texts,
            fontFamilyNames = fontFamilyNames,
            textStyles = textStyles.refTo(0),
            rects = rects.refTo(0),
            styles = styles.refTo(0),
            count = count.toULong(),
        )
    }

    private fun CGContextRef.drawTextSequenceCommandBatch(
        commands: List<RecordedDrawCommand>,
        startIndex: Int,
        endIndex: Int,
        textCount: Int,
    ) {
        val opCount = endIndex - startIndex
        val texts = ArrayList<String>(textCount)
        val fontFamilyNames = ArrayList<String>(textCount)
        val textStyles = DoubleArray(textCount * 3)
        val opCodes = IntArray(opCount)
        val opData = DoubleArray(opCount * NativeTextSequenceOpStride)
        var commandIndex = startIndex
        var opIndex = 0
        var textIndex = 0
        while (commandIndex < endIndex) {
            val command = commands[commandIndex]
            val dataOffset = opIndex * NativeTextSequenceOpStride
            when (command) {
                RecordedSaveCommand -> opCodes[opIndex] = NativeTextSequenceSaveOp
                RecordedRestoreCommand -> opCodes[opIndex] = NativeTextSequenceRestoreOp
                is RecordedClipRectCommand -> {
                    opCodes[opIndex] = NativeTextSequenceClipRectOp
                    opData[dataOffset] = command.left.toDouble()
                    opData[dataOffset + 1] = command.top.toDouble()
                    opData[dataOffset + 2] = (command.right - command.left).toDouble()
                    opData[dataOffset + 3] = (command.bottom - command.top).toDouble()
                }
                is RecordedTextCommand -> {
                    val color = (command.paint as RecordedColorPaint).color
                    opCodes[opIndex] = NativeTextSequenceTextOp
                    texts.add(command.text)
                    fontFamilyNames.add(command.nativeFontFamilyName)
                    val textStyleOffset = textIndex * 3
                    textStyles[textStyleOffset] = command.fontWeight.toDouble()
                    textStyles[textStyleOffset + 1] = command.fontStyle.toDouble()
                    textStyles[textStyleOffset + 2] = command.letterSpacing.toDouble()
                    opData[dataOffset] = command.left.toDouble()
                    opData[dataOffset + 1] = command.top.toDouble()
                    opData[dataOffset + 2] = command.width.toDouble()
                    opData[dataOffset + 3] = command.height.toDouble()
                    opData[dataOffset + 4] = command.fontSize.toDouble()
                    opData[dataOffset + 5] = command.baseline.toDouble()
                    opData[dataOffset + 6] = color.red.toDouble()
                    opData[dataOffset + 7] = color.green.toDouble()
                    opData[dataOffset + 8] = color.blue.toDouble()
                    opData[dataOffset + 9] = color.alpha.toDouble()
                    textIndex += 1
                }
                is RecordedRectCommand -> {
                    opCodes[opIndex] = NativeTextSequenceRectStrokeOp
                    val color = (command.paint as RecordedColorPaint).color
                    opData[dataOffset] = command.left.toDouble()
                    opData[dataOffset + 1] = command.top.toDouble()
                    opData[dataOffset + 2] = command.width.toDouble()
                    opData[dataOffset + 3] = command.height.toDouble()
                    opData[dataOffset + 4] = command.strokeWidth.toDouble()
                    opData[dataOffset + 5] = color.red.toDouble()
                    opData[dataOffset + 6] = color.green.toDouble()
                    opData[dataOffset + 7] = color.blue.toDouble()
                    opData[dataOffset + 8] = color.alpha.toDouble()
                }
                else -> return
            }
            commandIndex += 1
            opIndex += 1
        }

        cmp_drawNativeGraphicsTextSequence(
            context = this,
            texts = texts,
            fontFamilyNames = fontFamilyNames,
            textStyles = textStyles.refTo(0),
            opCodes = opCodes.refTo(0),
            opData = opData.refTo(0),
            opCount = opCount.toULong(),
        )
    }

    private fun CGContextRef.drawWrappedTextCommandBatch(
        commands: List<RecordedDrawCommand>,
        startIndex: Int,
        endIndex: Int,
        count: Int,
    ) {
        val texts = ArrayList<String>(count)
        val fontFamilyNames = ArrayList<String>(count)
        val textStyles = DoubleArray(count * 3)
        val rects = DoubleArray(count * 4)
        val styles = DoubleArray(count * 6)
        var commandIndex = startIndex
        var textIndex = 0
        while (commandIndex < endIndex) {
            val textCommandIndex = commands.wrappedTextCommandIndex(commandIndex) ?: break
            val command = commands[textCommandIndex] as RecordedTextCommand
            val color = (command.paint as RecordedColorPaint).color
            texts.add(command.text)
            fontFamilyNames.add(command.nativeFontFamilyName)

            val textStyleOffset = textIndex * 3
            textStyles[textStyleOffset] = command.fontWeight.toDouble()
            textStyles[textStyleOffset + 1] = command.fontStyle.toDouble()
            textStyles[textStyleOffset + 2] = command.letterSpacing.toDouble()

            val rectOffset = textIndex * 4
            rects[rectOffset] = command.left.toDouble()
            rects[rectOffset + 1] = command.top.toDouble()
            rects[rectOffset + 2] = command.width.toDouble()
            rects[rectOffset + 3] = command.height.toDouble()

            val styleOffset = textIndex * 6
            styles[styleOffset] = command.fontSize.toDouble()
            styles[styleOffset + 1] = command.baseline.toDouble()
            styles[styleOffset + 2] = color.red.toDouble()
            styles[styleOffset + 3] = color.green.toDouble()
            styles[styleOffset + 4] = color.blue.toDouble()
            styles[styleOffset + 5] = color.alpha.toDouble()

            commandIndex = commands.wrappedTextCommandEnd(commandIndex) ?: break
            textIndex += 1
        }

        cmp_drawNativeGraphicsTextBatch(
            context = this,
            texts = texts,
            fontFamilyNames = fontFamilyNames,
            textStyles = textStyles.refTo(0),
            rects = rects.refTo(0),
            styles = styles.refTo(0),
            count = textIndex.toULong(),
        )
    }

    private fun CGContextRef.drawClippedTextCommandBatch(
        commands: List<RecordedDrawCommand>,
        startIndex: Int,
        endIndex: Int,
    ) {
        val count = (endIndex - startIndex) / 4
        val texts = ArrayList<String>(count)
        val fontFamilyNames = ArrayList<String>(count)
        val textStyles = DoubleArray(count * 3)
        val textRects = DoubleArray(count * 4)
        val clipRects = DoubleArray(count * 4)
        val styles = DoubleArray(count * 6)
        var commandIndex = startIndex
        var textIndex = 0
        while (commandIndex < endIndex) {
            val clip = commands[commandIndex + 1] as RecordedClipRectCommand
            val text = commands[commandIndex + 2] as RecordedTextCommand
            val color = (text.paint as RecordedColorPaint).color
            texts.add(text.text)
            fontFamilyNames.add(text.nativeFontFamilyName)

            val textStyleOffset = textIndex * 3
            textStyles[textStyleOffset] = text.fontWeight.toDouble()
            textStyles[textStyleOffset + 1] = text.fontStyle.toDouble()
            textStyles[textStyleOffset + 2] = text.letterSpacing.toDouble()

            val rectOffset = textIndex * 4
            textRects[rectOffset] = text.left.toDouble()
            textRects[rectOffset + 1] = text.top.toDouble()
            textRects[rectOffset + 2] = text.width.toDouble()
            textRects[rectOffset + 3] = text.height.toDouble()
            clipRects[rectOffset] = clip.left.toDouble()
            clipRects[rectOffset + 1] = clip.top.toDouble()
            clipRects[rectOffset + 2] = (clip.right - clip.left).toDouble()
            clipRects[rectOffset + 3] = (clip.bottom - clip.top).toDouble()

            val styleOffset = textIndex * 6
            styles[styleOffset] = text.fontSize.toDouble()
            styles[styleOffset + 1] = text.baseline.toDouble()
            styles[styleOffset + 2] = color.red.toDouble()
            styles[styleOffset + 3] = color.green.toDouble()
            styles[styleOffset + 4] = color.blue.toDouble()
            styles[styleOffset + 5] = color.alpha.toDouble()

            commandIndex += 4
            textIndex += 1
        }

        cmp_drawNativeGraphicsTextClippedBatch(
            context = this,
            texts = texts,
            fontFamilyNames = fontFamilyNames,
            textStyles = textStyles.refTo(0),
            textRects = textRects.refTo(0),
            clipRects = clipRects.refTo(0),
            styles = styles.refTo(0),
            count = count.toULong(),
        )
    }

    private inline fun CGContextRef.drawPaintedFill(
        paint: RecordedPaint,
        bounds: Rect,
        profiler: NativeReplayProfiler?,
        colorFill: () -> Unit,
        shaderClip: () -> Unit,
    ) {
        when (paint) {
            is RecordedColorPaint -> {
                setFillColor(paint.color)
                colorFill()
            }
            is RecordedShaderPaint -> {
                CGContextSaveGState(this)
                try {
                    shaderClip()
                    CGContextSetAlpha(this, paint.alpha.toDouble())
                    profiler.measureShader(paint.shader) {
                        drawShader(paint.shader, bounds, profiler)
                    }
                } finally {
                    CGContextRestoreGState(this)
                }
            }
        }
    }

    private fun CGContextRef.drawShader(
        shader: RecordedShader,
        bounds: Rect,
        profiler: NativeReplayProfiler?,
    ) {
        when (shader) {
            is RecordedLinearGradientShader -> drawLinearGradientShader(shader)
            is RecordedRadialGradientShader -> drawRadialGradientShader(shader, bounds)
            is RecordedSweepGradientShader -> drawSweepGradientShader(shader, bounds)
            is RecordedImageShader -> drawImageShader(shader, bounds, profiler)
            is RecordedCompositeShader -> drawCompositeShader(shader, bounds, profiler)
        }
    }

    private fun CGContextRef.drawLinearGradientShader(shader: RecordedLinearGradientShader) {
        val gradient = shader.createGradient() ?: return
        CGContextDrawLinearGradient(
            this,
            gradient,
            CGPointMake(shader.from.x.toDouble(), shader.from.y.toDouble()),
            CGPointMake(shader.to.x.toDouble(), shader.to.y.toDouble()),
            shader.tileMode.gradientOptions(),
        )
    }

    private fun CGContextRef.drawRadialGradientShader(shader: RecordedRadialGradientShader, bounds: Rect) {
        val tiled = shader.tiledRadialGradient(bounds)
        val gradient = tiled.createGradient() ?: return
        CGContextDrawRadialGradient(
            this,
            gradient,
            CGPointMake(tiled.center.x.toDouble(), tiled.center.y.toDouble()),
            0.0,
            CGPointMake(tiled.center.x.toDouble(), tiled.center.y.toDouble()),
            tiled.radius.toDouble(),
            tiled.tileMode.gradientOptions(),
        )
    }

    private fun CGContextRef.drawSweepGradientShader(shader: RecordedSweepGradientShader, bounds: Rect) {
        val gradient = shader.createGradient() ?: return
        CGContextDrawConicGradient(
            this,
            gradient,
            CGPointMake(shader.center.x.toDouble(), shader.center.y.toDouble()),
            0.0,
        )
    }

    private fun CGContextRef.drawImageShader(
        shader: RecordedImageShader,
        bounds: Rect,
        profiler: NativeReplayProfiler?,
    ) {
        val image = cachedCGImage(shader.image, profiler) ?: return
        drawUprightCGImage(bounds.left, bounds.top, bounds.width, bounds.height, image)
    }

    private fun CGContextRef.drawCompositeShader(
        shader: RecordedCompositeShader,
        bounds: Rect,
        profiler: NativeReplayProfiler?,
    ) {
        val destination = shader.destination
        if (shader.blendMode == BlendMode.SrcIn && destination is RecordedImageShader) {
            val mask = cachedMaskImage(destination.image, profiler) ?: return
            CGContextSaveGState(this)
            try {
                profiler.measureMaskClip {
                    CGContextClipToMask(this, bounds.toCGRect(), mask)
                }
                profiler.measureShader(shader.source) {
                    drawShader(shader.source, bounds, profiler)
                }
            } finally {
                CGContextRestoreGState(this)
            }
        }
    }

    private fun RecordedLinearGradientShader.createGradient() =
        createGradient(colors, colorStops)

    private fun RecordedRadialGradientShader.createGradient() =
        createGradient(colors, colorStops)

    private fun RecordedSweepGradientShader.createGradient() =
        createGradient(colors, colorStops)

    private fun RecordedRadialGradientShader.tiledRadialGradient(bounds: Rect): RecordedRadialGradientShader {
        if (tileMode == TileMode.Clamp || tileMode == TileMode.Decal || radius <= 0f || bounds.isEmpty) {
            return this
        }
        val maxDistance = bounds.maxDistanceFrom(center)
        if (maxDistance <= radius) {
            return copy(tileMode = TileMode.Clamp)
        }
        val repeatCount = ceil(maxDistance / radius).toInt().coerceAtLeast(1)
        val baseStops = colorStops ?: evenlyDistributedStops(colors.size)
        if (baseStops.size != colors.size || colors.isEmpty()) {
            return copy(tileMode = TileMode.Clamp)
        }

        val tiledColors = ArrayList<Color>(colors.size * repeatCount)
        val tiledStops = ArrayList<Float>(colors.size * repeatCount)
        for (tile in 0 until repeatCount) {
            val mirrored = tileMode == TileMode.Mirror && tile % 2 == 1
            val tileBase = tile.toFloat()
            if (mirrored) {
                for (index in colors.indices.reversed()) {
                    tiledColors.add(colors[index])
                    tiledStops.add((tileBase + 1f - baseStops[index]) / repeatCount)
                }
            } else {
                for (index in colors.indices) {
                    tiledColors.add(colors[index])
                    tiledStops.add((tileBase + baseStops[index]) / repeatCount)
                }
            }
        }
        return copy(
            radius = radius * repeatCount,
            colors = tiledColors,
            colorStops = tiledStops,
            tileMode = TileMode.Clamp,
        )
    }

    private fun evenlyDistributedStops(size: Int): List<Float> =
        if (size <= 1) {
            List(size) { 0f }
        } else {
            List(size) { index -> index.toFloat() / (size - 1).toFloat() }
        }

    private fun Rect.maxDistanceFrom(point: androidx.compose.ui.geometry.Offset): Float =
        maxOf(
            hypot((left - point.x).toDouble(), (top - point.y).toDouble()),
            hypot((right - point.x).toDouble(), (top - point.y).toDouble()),
            hypot((left - point.x).toDouble(), (bottom - point.y).toDouble()),
            hypot((right - point.x).toDouble(), (bottom - point.y).toDouble()),
        ).toFloat()

    private fun Rect.linearGradientTileRange(
        fromX: Float,
        fromY: Float,
        dx: Float,
        dy: Float,
        lengthSquared: Float,
    ): ClosedFloatingPointRange<Float> {
        fun projection(x: Float, y: Float): Float =
            ((x - fromX) * dx + (y - fromY) * dy) / lengthSquared

        val p0 = projection(left, top)
        val p1 = projection(right, top)
        val p2 = projection(left, bottom)
        val p3 = projection(right, bottom)
        return minOf(p0, p1, p2, p3)..maxOf(p0, p1, p2, p3)
    }

    private fun createGradient(colors: List<Color>, colorStops: List<Float>?): CGGradientRef? {
        if (colors.isEmpty()) return null
        val key = NativeGraphicsGradientKey(colors, colorStops)
        usedGradientKeys.add(key)
        gradientCache[key]?.let {
            return it
        }
        val colorSpace = colorSpace ?: return null
        val components = DoubleArray(colors.size * 4)
        var index = 0
        while (index < colors.size) {
            val color = colors[index]
            val offset = index * 4
            components[offset] = color.red.toDouble()
            components[offset + 1] = color.green.toDouble()
            components[offset + 2] = color.blue.toDouble()
            components[offset + 3] = color.alpha.toDouble()
            index += 1
        }
        val locations = colorStops?.let { stops ->
            DoubleArray(stops.size) { index -> stops[index].toDouble() }
        }
        val gradient = memScoped {
            CGGradientCreateWithColorComponents(
                colorSpace,
                components.refTo(0),
                locations?.refTo(0),
                colors.size.toULong(),
            )
        }
        gradient?.let {
            gradientCache[key] = it
        }
        return gradient
    }

    private fun TileMode.gradientOptions(): UInt =
        if (this == TileMode.Clamp) {
            kCGGradientDrawsBeforeStartLocation or kCGGradientDrawsAfterEndLocation
        } else {
            0u
        }

    private fun RecordedPaint.colorOrNull(): Color? = when (this) {
        is RecordedColorPaint -> color
        is RecordedShaderPaint -> null
    }

    private fun RecordedPaint.shaderOrNull(): RecordedShader? = when (this) {
        is RecordedColorPaint -> null
        is RecordedShaderPaint -> shader
    }

    private fun RecordedShader.debugName(): String = when (this) {
        is RecordedLinearGradientShader -> "linear"
        is RecordedRadialGradientShader -> "radial"
        is RecordedSweepGradientShader -> "sweep"
        is RecordedImageShader -> "image"
        is RecordedCompositeShader -> "composite"
    }

    private fun CGContextRef.setFillColor(color: Color) {
        CGContextSetRGBFillColor(
            this,
            color.red.toDouble(),
            color.green.toDouble(),
            color.blue.toDouble(),
            color.alpha.toDouble(),
        )
    }

    private fun CGContextRef.setStrokeColor(color: Color) {
        CGContextSetRGBStrokeColor(
            this,
            color.red.toDouble(),
            color.green.toDouble(),
            color.blue.toDouble(),
            color.alpha.toDouble(),
        )
    }

    private fun CGContextRef.clipPathCommand(command: RecordedClipPathCommand) {
        val path = CGPathCreateMutable() ?: return
        try {
            val segments = command.segments
            for (index in segments.indices) {
                path.add(segments[index])
            }
            CGContextAddPath(this, path)
            if (command.fillType == RecordedPathFillType.EvenOdd) {
                CGContextEOClip(this)
            } else {
                CGContextClip(this)
            }
        } finally {
            CGPathRelease(path)
        }
    }

    private fun cachedCGImage(image: ImageBitmap, profiler: NativeReplayProfiler?): CGImageRef? {
        val key = image.identityHashCode()
        usedImageKeys.add(key)
        imageCache[key]?.let {
            profiler?.recordImageCacheHit()
            return it
        }
        profiler?.recordImageCacheMiss()
        val cgImage = profiler.measureImageCache {
            if (image.config == ImageBitmapConfig.Argb8888) {
                image.toCGImage()
            } else {
                image.toNativeCGImage()
            }
        } ?: return null
        imageCache[key] = cgImage
        return cgImage
    }

    private fun cachedMaskImage(image: ImageBitmap, profiler: NativeReplayProfiler?): CGImageRef? {
        val key = image.identityHashCode()
        usedMaskImageKeys.add(key)
        maskImageCache[key]?.let {
            profiler?.recordMaskCacheHit()
            return it
        }
        profiler?.recordMaskCacheMiss()
        val cgImage = profiler.measureMaskCache {
            image.toAlpha8CGImage(profiler)
        } ?: return null
        maskImageCache[key] = cgImage
        return cgImage
    }

    private fun pruneUnusedImages() {
        staleImageKeys.clear()
        for (key in imageCache.keys) {
            if (key !in usedImageKeys) {
                staleImageKeys.add(key)
            }
        }
        for (index in staleImageKeys.indices) {
            imageCache.remove(staleImageKeys[index])?.let { CGImageRelease(it) }
        }
        staleImageKeys.clear()
        for (key in maskImageCache.keys) {
            if (key !in usedMaskImageKeys) {
                staleImageKeys.add(key)
            }
        }
        for (index in staleImageKeys.indices) {
            maskImageCache.remove(staleImageKeys[index])?.let { CGImageRelease(it) }
        }
    }

    private fun pruneUnusedGradients() {
        staleGradientKeys.clear()
        for (key in gradientCache.keys) {
            if (key !in usedGradientKeys) {
                staleGradientKeys.add(key)
            }
        }
        for (index in staleGradientKeys.indices) {
            gradientCache.remove(staleGradientKeys[index])?.let { CGGradientRelease(it) }
        }
        staleGradientKeys.clear()
    }

    private fun releaseCachedImages() {
        val images = imageCache.values
        for (image in images) {
            CGImageRelease(image)
        }
        imageCache.clear()
        val masks = maskImageCache.values
        for (mask in masks) {
            CGImageRelease(mask)
        }
        maskImageCache.clear()
    }

    private fun releaseCachedGradients() {
        val gradients = gradientCache.values
        for (gradient in gradients) {
            CGGradientRelease(gradient)
        }
        gradientCache.clear()
    }

    private fun ImageBitmap.toNativeCGImage(): CGImageRef? {
        if (width <= 0 || height <= 0) return null
        if (config == ImageBitmapConfig.Alpha8) {
            return toAlpha8CGImage()
        }

        val buffer = IntArray(width * height)
        readPixels(buffer)

        val colorSpace = CGColorSpaceCreateDeviceRGB() ?: return null
        val context = CGBitmapContextCreate(
            data = buffer.refTo(0),
            width = width.toULong(),
            height = height.toULong(),
            bitsPerComponent = 8u,
            bytesPerRow = (4 * width).toULong(),
            space = colorSpace,
            bitmapInfo = CGImageAlphaInfo.kCGImageAlphaPremultipliedFirst.value or kCGImageByteOrder32Little,
        )
        CGColorSpaceRelease(colorSpace)
        if (context == null) return null

        val cgImage = CGBitmapContextCreateImage(context)
        CGContextRelease(context)
        return cgImage
    }

    private fun ImageBitmap.toAlpha8CGImage(profiler: NativeReplayProfiler? = null): CGImageRef? {
        profiler?.recordAlpha8FastPathAttempt(config == ImageBitmapConfig.Alpha8)
        toFastAlpha8CGImage()?.let {
            profiler?.recordAlpha8FastPathHit()
            return it
        }
        profiler?.recordAlpha8FastPathFallback()
        val pixels = IntArray(width * height)
        readPixels(pixels)
        val alpha = ByteArray(pixels.size)
        var index = 0
        while (index < pixels.size) {
            alpha[index] = (pixels[index] ushr 24).toByte()
            index += 1
        }

        val colorSpace = CGColorSpaceCreateDeviceGray() ?: return null
        val context = CGBitmapContextCreate(
            data = alpha.refTo(0),
            width = width.toULong(),
            height = height.toULong(),
            bitsPerComponent = 8u,
            bytesPerRow = width.toULong(),
            space = colorSpace,
            bitmapInfo = CGImageAlphaInfo.kCGImageAlphaNone.value,
        )
        CGColorSpaceRelease(colorSpace)
        if (context == null) return null

        val cgImage = CGBitmapContextCreateImage(context)
        CGContextRelease(context)
        return cgImage
    }

    private fun ImageBitmap.toFastAlpha8CGImage(): CGImageRef? {
        if (width <= 0 || height <= 0) return null
        val alpha = readPlatformImageBytes(targetConfig = ImageBitmapConfig.Alpha8) ?: return null
        if (alpha.size < width * height) return null

        val colorSpace = CGColorSpaceCreateDeviceGray() ?: return null
        val context = CGBitmapContextCreate(
            data = alpha.refTo(0),
            width = width.toULong(),
            height = height.toULong(),
            bitsPerComponent = 8u,
            bytesPerRow = width.toULong(),
            space = colorSpace,
            bitmapInfo = CGImageAlphaInfo.kCGImageAlphaNone.value,
        )
        CGColorSpaceRelease(colorSpace)
        if (context == null) return null

        val cgImage = CGBitmapContextCreateImage(context)
        CGContextRelease(context)
        return cgImage
    }

    private fun CGContextRef.setStrokeStyle(
        strokeWidth: Float,
        strokeCap: RecordedStrokeCap,
        strokeJoin: RecordedStrokeJoin = RecordedStrokeJoin.Miter,
        strokeMiterLimit: Float = 4f,
        pathEffect: RecordedDashPathEffect? = null,
    ) {
        CGContextSetLineWidth(this, strokeWidth.toDouble())
        CGContextSetLineCap(this, strokeCap.toCGLineCap())
        CGContextSetLineJoin(this, strokeJoin.toCGLineJoin())
        CGContextSetMiterLimit(this, strokeMiterLimit.toDouble())
        setLineDash(pathEffect)
    }

    private fun CGContextRef.setLineDash(pathEffect: RecordedDashPathEffect?) {
        if (pathEffect == null) {
            CGContextSetLineDash(this, 0.0, null, 0u)
            return
        }
        val intervals = pathEffect.intervals
        if (intervals.isEmpty()) {
            CGContextSetLineDash(this, 0.0, null, 0u)
            return
        }
        memScoped {
            val lengths = allocArray<DoubleVar>(intervals.size)
            for (index in intervals.indices) {
                lengths[index] = intervals[index].toDouble()
            }
            CGContextSetLineDash(
                this@setLineDash,
                pathEffect.phase.toDouble(),
                lengths,
                intervals.size.toULong(),
            )
        }
    }

    private fun RecordedStrokeCap.toCGLineCap() = when (this) {
        RecordedStrokeCap.Round -> CGLineCap.kCGLineCapRound
        RecordedStrokeCap.Square -> CGLineCap.kCGLineCapSquare
        RecordedStrokeCap.Butt -> CGLineCap.kCGLineCapButt
    }

    private fun RecordedStrokeJoin.toCGLineJoin() = when (this) {
        RecordedStrokeJoin.Round -> CGLineJoin.kCGLineJoinRound
        RecordedStrokeJoin.Bevel -> CGLineJoin.kCGLineJoinBevel
        RecordedStrokeJoin.Miter -> CGLineJoin.kCGLineJoinMiter
    }

    private fun RecordedRectCommand.toCGRect(): CValue<CGRect> =
        CGRectMake(left.toDouble(), top.toDouble(), width.toDouble(), height.toDouble())

    private fun RecordedClipRectCommand.toCGRect(): CValue<CGRect> =
        CGRectMake(left.toDouble(), top.toDouble(), (right - left).toDouble(), (bottom - top).toDouble())

    private fun RecordedRoundRectCommand.toCGRect(): CValue<CGRect> =
        CGRectMake(left.toDouble(), top.toDouble(), width.toDouble(), height.toDouble())

    private fun RecordedOvalCommand.toCGRect(): CValue<CGRect> =
        CGRectMake(left.toDouble(), top.toDouble(), width.toDouble(), height.toDouble())

    private fun RecordedImageCommand.toCGRect(): CValue<CGRect> =
        CGRectMake(left.toDouble(), top.toDouble(), width.toDouble(), height.toDouble())

    private fun RecordedTextCommand.toCGRect(): CValue<CGRect> =
        CGRectMake(left.toDouble(), top.toDouble(), width.toDouble(), height.toDouble())

    private fun Rect.toCGRect(): CValue<CGRect> =
        CGRectMake(left.toDouble(), top.toDouble(), width.toDouble(), height.toDouble())

    private val RecordedRectCommand.boundsRect: Rect
        get() = Rect(left, top, right, bottom)

    private val RecordedRoundRectCommand.boundsRect: Rect
        get() = Rect(left, top, right, bottom)

    private val RecordedOvalCommand.boundsRect: Rect
        get() = Rect(left, top, right, bottom)

    private val RecordedArcCommand.boundsRect: Rect
        get() = Rect(left, top, right, bottom)

    private val RecordedPathCommand.boundsRect: Rect
        get() = Rect(boundsLeft, boundsTop, boundsRight, boundsBottom)

    private val RecordedTextCommand.boundsRect: Rect
        get() = Rect(left, top, right, bottom)

    private val RecordedTextCommand.drawBoundsRect: Rect
        get() = Rect(drawLeft, drawTop, drawRight, drawBottom)

    private val RecordedTextCommand.paintBoundsRect: Rect
        get() = Rect(paintLeft, paintTop, paintRight, paintBottom)

    private val RecordedTextCommand.isColorText: Boolean
        get() = paint is RecordedColorPaint

    private val RecordedTextCommand.canUseTextBatch: Boolean
        get() = isColorText && !hasSeparateDrawBounds

    private val RecordedTextCommand.hasSeparateDrawBounds: Boolean
        get() = left != drawLeft || top != drawTop || right != drawRight || bottom != drawBottom

    private val RecordedTextCommand.hasSeparatePaintBounds: Boolean
        get() = drawLeft != paintLeft ||
            drawTop != paintTop ||
            drawRight != paintRight ||
            drawBottom != paintBottom

    private val RecordedTextCommand.shouldFitShaderTextToWidth: Boolean
        get() = paint is RecordedShaderPaint && hasSeparatePaintBounds

    private fun CGMutablePathRef.add(segment: RecordedPathSegment) {
        when (segment) {
            is RecordedPathMove -> CGPathMoveToPoint(this, null, segment.x.toDouble(), segment.y.toDouble())
            is RecordedPathLine -> CGPathAddLineToPoint(this, null, segment.x.toDouble(), segment.y.toDouble())
            is RecordedPathQuadratic -> CGPathAddQuadCurveToPoint(
                this,
                null,
                segment.x1.toDouble(),
                segment.y1.toDouble(),
                segment.x2.toDouble(),
                segment.y2.toDouble(),
            )
            is RecordedPathCubic -> CGPathAddCurveToPoint(
                this,
                null,
                segment.x1.toDouble(),
                segment.y1.toDouble(),
                segment.x2.toDouble(),
                segment.y2.toDouble(),
                segment.x3.toDouble(),
                segment.y3.toDouble(),
            )
            RecordedPathClose -> CGPathCloseSubpath(this)
        }
    }

    private fun Float.toRadians(): Double =
        this.toDouble() * kotlin.math.PI / 180.0

    private fun Float.clampedCornerRadius(size: Double): Double {
        if (size <= 0.0) return 0.0
        return toDouble().coerceAtLeast(0.0).coerceAtMost(size * 0.5)
    }

    private fun Double.isHalfOf(size: Double): Boolean =
        size > 0.0 && abs(this - size * 0.5) <= NativeGraphicsGeometryEpsilon

    private val RecordedRectCommand.width: Float
        get() = right - left

    private val RecordedRectCommand.height: Float
        get() = bottom - top

    private val RecordedRoundRectCommand.width: Float
        get() = right - left

    private val RecordedRoundRectCommand.height: Float
        get() = bottom - top

    private val RecordedOvalCommand.width: Float
        get() = right - left

    private val RecordedOvalCommand.height: Float
        get() = bottom - top

    private val RecordedArcCommand.width: Float
        get() = right - left

    private val RecordedArcCommand.height: Float
        get() = bottom - top

    private val RecordedImageCommand.width: Float
        get() = right - left

    private val RecordedImageCommand.height: Float
        get() = bottom - top

    private val RecordedImageCommand.drawsWholeImage: Boolean
        get() = srcLeft == 0 &&
            srcTop == 0 &&
            srcRight == image.width &&
            srcBottom == image.height

    private val RecordedTextCommand.width: Float
        get() = right - left

    private val RecordedTextCommand.height: Float
        get() = bottom - top

    private val RecordedTextCommand.drawWidth: Float
        get() = drawRight - drawLeft

    private val RecordedTextCommand.drawHeight: Float
        get() = drawBottom - drawTop

    private val RecordedTextCommand.nativeFontFamilyName: String
        get() = fontFamilyName ?: NativeGraphicsDefaultFontFamilyName
}

private class NativeReplayProfiler {
    private var replayTotalMs = 0.0
    private var stateMs = 0.0
    private var layerMs = 0.0
    private var clipMs = 0.0
    private var rectMs = 0.0
    private var roundRectMs = 0.0
    private var ovalMs = 0.0
    private var lineMs = 0.0
    private var pathMs = 0.0
    private var verticesMs = 0.0
    private var imageMs = 0.0
    private var textMs = 0.0
    private var singleTextMs = 0.0
    private var contiguousTextBatchMs = 0.0
    private var sequenceTextBatchMs = 0.0
    private var clippedTextBatchMs = 0.0
    private var wrappedTextBatchMs = 0.0
    private var cellTextBatchMs = 0.0
    private var linearGradientMs = 0.0
    private var radialGradientMs = 0.0
    private var sweepGradientMs = 0.0
    private var imageShaderMs = 0.0
    private var compositeShaderMs = 0.0
    private var imageCacheMs = 0.0
    private var maskCacheMs = 0.0
    private var maskClipMs = 0.0
    private var imageCacheHits = 0
    private var imageCacheMisses = 0
    private var maskCacheHits = 0
    private var maskCacheMisses = 0
    private var alpha8FastPathAttempts = 0
    private var alpha8FastPathEligibleAttempts = 0
    private var alpha8FastPathHits = 0
    private var alpha8FastPathFallbacks = 0
    private var textBatchCount = 0
    private var textCommandCount = 0
    private var singleTextCount = 0
    private var contiguousTextBatchCount = 0
    private var contiguousTextCommandCount = 0
    private var sequenceTextBatchCount = 0
    private var sequenceTextCommandCount = 0
    private var clippedTextBatchCount = 0
    private var clippedTextCommandCount = 0
    private var wrappedTextBatchCount = 0
    private var wrappedTextCommandCount = 0
    private var cellTextBatchCount = 0
    private var cellTextCommandCount = 0
    private val singleTextSamples = mutableListOf<NativeSingleTextSample>()

    fun recordReplayTotal(totalMs: Double) {
        replayTotalMs = totalMs
    }

    inline fun measureState(block: () -> Unit) {
        stateMs += measure(block)
    }

    inline fun measureLayer(block: () -> Unit) {
        layerMs += measure(block)
    }

    inline fun measureClip(block: () -> Unit) {
        clipMs += measure(block)
    }

    inline fun measureRect(block: () -> Unit) {
        rectMs += measure(block)
    }

    inline fun measureRoundRect(block: () -> Unit) {
        roundRectMs += measure(block)
    }

    inline fun measureOval(block: () -> Unit) {
        ovalMs += measure(block)
    }

    inline fun measureLine(block: () -> Unit) {
        lineMs += measure(block)
    }

    inline fun measurePath(block: () -> Unit) {
        pathMs += measure(block)
    }

    inline fun measureVertices(block: () -> Unit) {
        verticesMs += measure(block)
    }

    inline fun measureImage(block: () -> Unit) {
        imageMs += measure(block)
    }

    inline fun measureText(block: () -> Unit) {
        textMs += measure(block)
    }

    inline fun measureSingleText(block: () -> Unit) {
        val elapsed = measure(block)
        textMs += elapsed
        singleTextMs += elapsed
        textCommandCount += 1
        singleTextCount += 1
    }

    inline fun measureSingleText(command: RecordedTextCommand, context: String, block: () -> Unit) {
        val elapsed = measure(block)
        textMs += elapsed
        singleTextMs += elapsed
        textCommandCount += 1
        singleTextCount += 1
        singleTextSamples.add(
            NativeSingleTextSample(
                elapsedMs = elapsed,
                context = context,
                text = command.text,
                fontSize = command.fontSize,
                width = command.right - command.left,
                height = command.bottom - command.top,
            )
        )
    }

    inline fun measureContiguousTextBatch(commandCount: Int, block: () -> Unit) {
        val elapsed = measureTextBatch(commandCount, block)
        contiguousTextBatchMs += elapsed
        contiguousTextBatchCount += 1
        contiguousTextCommandCount += commandCount
    }

    inline fun measureSequenceTextBatch(commandCount: Int, block: () -> Unit) {
        val elapsed = measureTextBatch(commandCount, block)
        sequenceTextBatchMs += elapsed
        sequenceTextBatchCount += 1
        sequenceTextCommandCount += commandCount
    }

    inline fun measureClippedTextBatch(commandCount: Int, block: () -> Unit) {
        val elapsed = measureTextBatch(commandCount, block)
        clippedTextBatchMs += elapsed
        clippedTextBatchCount += 1
        clippedTextCommandCount += commandCount
    }

    inline fun measureWrappedTextBatch(commandCount: Int, block: () -> Unit) {
        val elapsed = measureTextBatch(commandCount, block)
        wrappedTextBatchMs += elapsed
        wrappedTextBatchCount += 1
        wrappedTextCommandCount += commandCount
    }

    inline fun measureCellTextBatch(commandCount: Int, block: () -> Unit) {
        val elapsed = measureTextBatch(commandCount, block)
        cellTextBatchMs += elapsed
        cellTextBatchCount += 1
        cellTextCommandCount += commandCount
    }

    inline fun <T> measureImageCache(block: () -> T): T {
        val start = CACurrentMediaTime()
        val result = block()
        imageCacheMs += (CACurrentMediaTime() - start) * 1000.0
        return result
    }

    inline fun <T> measureMaskCache(block: () -> T): T {
        val start = CACurrentMediaTime()
        val result = block()
        maskCacheMs += (CACurrentMediaTime() - start) * 1000.0
        return result
    }

    inline fun measureMaskClip(block: () -> Unit) {
        maskClipMs += measure(block)
    }

    fun recordImageCacheHit() {
        imageCacheHits += 1
    }

    fun recordImageCacheMiss() {
        imageCacheMisses += 1
    }

    fun recordMaskCacheHit() {
        maskCacheHits += 1
    }

    fun recordMaskCacheMiss() {
        maskCacheMisses += 1
    }

    fun recordAlpha8FastPathAttempt(eligible: Boolean) {
        alpha8FastPathAttempts += 1
        if (eligible) {
            alpha8FastPathEligibleAttempts += 1
        }
    }

    fun recordAlpha8FastPathHit() {
        alpha8FastPathHits += 1
    }

    fun recordAlpha8FastPathFallback() {
        alpha8FastPathFallbacks += 1
    }

    inline fun measureShader(shader: RecordedShader, block: () -> Unit) {
        val elapsed = measure(block)
        when (shader) {
            is RecordedLinearGradientShader -> linearGradientMs += elapsed
            is RecordedRadialGradientShader -> radialGradientMs += elapsed
            is RecordedSweepGradientShader -> sweepGradientMs += elapsed
            is RecordedImageShader -> imageShaderMs += elapsed
            is RecordedCompositeShader -> compositeShaderMs += elapsed
        }
    }

    fun summary(): String =
        "totalMs=${replayTotalMs.rounded3()} profiledMs=${profiledMs().rounded3()} " +
            "unprofiledMs=${(replayTotalMs - profiledMs()).rounded3()} " +
            "stateMs=${stateMs.rounded3()} layerMs=${layerMs.rounded3()} clipMs=${clipMs.rounded3()} " +
            "rectMs=${rectMs.rounded3()} roundRectMs=${roundRectMs.rounded3()} ovalMs=${ovalMs.rounded3()} " +
            "lineMs=${lineMs.rounded3()} pathMs=${pathMs.rounded3()} verticesMs=${verticesMs.rounded3()} " +
            "imageMs=${imageMs.rounded3()} textMs=${textMs.rounded3()} " +
            "textBatches=$textBatchCount textCommands=$textCommandCount textDetail=${textSummary()} " +
            "singleTextTop=${singleTextTopSummary()} " +
            "shaderMs=${shaderSummary()} " +
            "imageCacheMs=${imageCacheMs.rounded3()} maskCacheMs=${maskCacheMs.rounded3()} " +
            "maskClipMs=${maskClipMs.rounded3()} imageCache=${imageCacheHits}/${imageCacheMisses} " +
            "maskCache=${maskCacheHits}/${maskCacheMisses} " +
            "alpha8Fast=${alpha8FastPathHits}/${alpha8FastPathFallbacks}/" +
            "${alpha8FastPathEligibleAttempts}/${alpha8FastPathAttempts}"

    private fun profiledMs(): Double =
        stateMs + layerMs + clipMs + rectMs + roundRectMs + ovalMs + lineMs + pathMs +
            verticesMs + imageMs + textMs

    private fun shaderSummary(): String =
        "linear=${linearGradientMs.rounded3()},radial=${radialGradientMs.rounded3()}," +
            "sweep=${sweepGradientMs.rounded3()},image=${imageShaderMs.rounded3()}," +
            "composite=${compositeShaderMs.rounded3()}"

    private fun textSummary(): String =
        "single=${singleTextMs.rounded3()}/${singleTextCount}," +
            "contiguous=${contiguousTextBatchMs.rounded3()}/$contiguousTextBatchCount/$contiguousTextCommandCount," +
            "sequence=${sequenceTextBatchMs.rounded3()}/$sequenceTextBatchCount/$sequenceTextCommandCount," +
            "clipped=${clippedTextBatchMs.rounded3()}/$clippedTextBatchCount/$clippedTextCommandCount," +
            "wrapped=${wrappedTextBatchMs.rounded3()}/$wrappedTextBatchCount/$wrappedTextCommandCount," +
            "cell=${cellTextBatchMs.rounded3()}/$cellTextBatchCount/$cellTextCommandCount"

    private fun singleTextTopSummary(): String =
        singleTextSamples
            .sortedByDescending { it.elapsedMs }
            .take(8)
            .joinToString(prefix = "[", postfix = "]") { it.summary() }

    private inline fun measure(block: () -> Unit): Double {
        val start = CACurrentMediaTime()
        block()
        return (CACurrentMediaTime() - start) * 1000.0
    }

    private inline fun measureTextBatch(commandCount: Int, block: () -> Unit): Double {
        val elapsed = measure(block)
        textMs += elapsed
        textBatchCount += 1
        textCommandCount += commandCount
        return elapsed
    }

    private fun Double.rounded3(): String =
        ((this * 1000.0).roundToLong().toDouble() / 1000.0).toString()

}

private data class NativeSingleTextSample(
    val elapsedMs: Double,
    val context: String,
    val text: String,
    val fontSize: Float,
    val width: Float,
    val height: Float,
) {
    fun summary(): String =
        "${elapsedMs.rounded3()}ms:$context:" +
            "len=${text.length}:fs=${fontSize.toDouble().rounded0()}:" +
            "size=${width.toDouble().rounded0()}x${height.toDouble().rounded0()}:" +
            text.take(16).replace("\n", "\\n")

    private fun Double.rounded0(): String =
        roundToLong().toString()

    private fun Double.rounded3(): String =
        ((this * 1000.0).roundToLong().toDouble() / 1000.0).toString()
}

private inline fun NativeReplayProfiler?.measureState(block: () -> Unit) {
    if (this == null) block() else measureState(block)
}

private inline fun NativeReplayProfiler?.measureLayer(block: () -> Unit) {
    if (this == null) block() else measureLayer(block)
}

private inline fun NativeReplayProfiler?.measureClip(block: () -> Unit) {
    if (this == null) block() else measureClip(block)
}

private inline fun NativeReplayProfiler?.measureRect(block: () -> Unit) {
    if (this == null) block() else measureRect(block)
}

private inline fun NativeReplayProfiler?.measureRoundRect(block: () -> Unit) {
    if (this == null) block() else measureRoundRect(block)
}

private inline fun NativeReplayProfiler?.measureOval(block: () -> Unit) {
    if (this == null) block() else measureOval(block)
}

private inline fun NativeReplayProfiler?.measureLine(block: () -> Unit) {
    if (this == null) block() else measureLine(block)
}

private inline fun NativeReplayProfiler?.measurePath(block: () -> Unit) {
    if (this == null) block() else measurePath(block)
}

private inline fun NativeReplayProfiler?.measureVertices(block: () -> Unit) {
    if (this == null) block() else measureVertices(block)
}

private inline fun NativeReplayProfiler?.measureImage(block: () -> Unit) {
    if (this == null) block() else measureImage(block)
}

private inline fun NativeReplayProfiler?.measureText(block: () -> Unit) {
    if (this == null) block() else measureText(block)
}

private inline fun NativeReplayProfiler?.measureSingleText(block: () -> Unit) {
    if (this == null) block() else measureSingleText(block)
}

private inline fun NativeReplayProfiler?.measureSingleText(
    command: RecordedTextCommand,
    context: String,
    block: () -> Unit,
) {
    if (this == null) block() else measureSingleText(command, context, block)
}

private inline fun NativeReplayProfiler?.measureContiguousTextBatch(commandCount: Int, block: () -> Unit) {
    if (this == null) block() else measureContiguousTextBatch(commandCount, block)
}

private inline fun NativeReplayProfiler?.measureSequenceTextBatch(commandCount: Int, block: () -> Unit) {
    if (this == null) block() else measureSequenceTextBatch(commandCount, block)
}

private inline fun NativeReplayProfiler?.measureClippedTextBatch(commandCount: Int, block: () -> Unit) {
    if (this == null) block() else measureClippedTextBatch(commandCount, block)
}

private inline fun NativeReplayProfiler?.measureWrappedTextBatch(commandCount: Int, block: () -> Unit) {
    if (this == null) block() else measureWrappedTextBatch(commandCount, block)
}

private inline fun NativeReplayProfiler?.measureCellTextBatch(commandCount: Int, block: () -> Unit) {
    if (this == null) block() else measureCellTextBatch(commandCount, block)
}

private inline fun <T> NativeReplayProfiler?.measureImageCache(block: () -> T): T =
    if (this == null) block() else measureImageCache(block)

private inline fun <T> NativeReplayProfiler?.measureMaskCache(block: () -> T): T =
    if (this == null) block() else measureMaskCache(block)

private inline fun NativeReplayProfiler?.measureMaskClip(block: () -> Unit) {
    if (this == null) block() else measureMaskClip(block)
}

private inline fun NativeReplayProfiler?.measureShader(shader: RecordedShader, block: () -> Unit) {
    if (this == null) block() else measureShader(shader, block)
}
