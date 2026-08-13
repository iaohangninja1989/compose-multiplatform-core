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

package androidx.compose.ui.window

import androidx.compose.ui.uikit.utils.CMPContainerView
import androidx.compose.ui.unit.toDpSize
import kotlin.math.max
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.CValue
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import platform.CoreGraphics.CGImageRef
import platform.CoreGraphics.CGImageRelease
import platform.CoreGraphics.CGPoint
import platform.CoreGraphics.CGRect
import platform.CoreGraphics.CGRectEqualToRect
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSLog
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSStringFromClass
import platform.QuartzCore.CACurrentMediaTime
import platform.UIKit.UIColor
import platform.UIKit.UIEvent
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIImage
import platform.UIKit.UIImageView
import platform.UIKit.UIScreen
import platform.UIKit.UITraitCollection
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIView
import platform.UIKit.UIViewContentMode
import platform.UIKit.UIWindow
import androidx.compose.ui.uikit.utils.cmp_setNativeGraphicsLayerContents

internal class ComposeContainerView(
    private val useOpaqueConfiguration: Boolean,
    private val transparentForTouches: Boolean,
): CMPContainerView(frame = UIScreen.mainScreen.bounds) {
    init {
        setClipsToBounds(true)
        setOpaque(useOpaqueConfiguration)
        updateBackgroundColor()
    }

    private var metalView: MetalViewHolder? = null
    private var nativeGraphicsRenderer: NativeGraphicsRenderer? = null
    private var onDidMoveToWindow: (UIWindow?) -> Unit = {}
    private var onWillMoveToWindow: (UIWindow?) -> Unit = {}
    private var onLayoutSubviews: () -> Unit = {}
    private var onTraitCollectionDidChange: () -> Unit = {}
    private var foregroundStateListener: SceneForegroundStateListener? = null
    private var didLogFirstFrame = false
    private var didLogNativeViewTree = false
    private val diagnosticsEnabled =
        NSProcessInfo.processInfo.environment["CMP_NATIVE_GRAPHICS_DIAGNOSTICS"] == "1"
    private val nativeGraphicsAsyncLayerMode =
        NSProcessInfo.processInfo.environment["CMP_NATIVE_GRAPHICS_ASYNC_LAYER"]
    private val nativeGraphicsAsyncLayerEnabled =
        nativeGraphicsAsyncLayerMode != "0"
    private val nativeGraphicsAsyncLayerForced =
        nativeGraphicsAsyncLayerMode == "force"
    private val nativeGraphicsTransparentBacking =
        NSProcessInfo.processInfo.environment["CMP_NATIVE_GRAPHICS_TRANSPARENT_BACKING"] == "1"
    private val nativeGraphicsContentScale =
        NSProcessInfo.processInfo.environment["CMP_NATIVE_GRAPHICS_CONTENT_SCALE"]
            ?.toString()
            ?.toDoubleOrNull()
            ?.takeIf { it > 0.0 }
    private val nativeGraphicsRenderChunksEnabled =
        NSProcessInfo.processInfo.environment["CMP_NATIVE_GRAPHICS_RENDER_CHUNKS"] != "0"
    private val nativeGraphicsChunkContentsEnabled =
        NSProcessInfo.processInfo.environment["CMP_NATIVE_GRAPHICS_CHUNK_CONTENTS"] != "0"
    private val nativeGraphicsChunkRasterScale =
        NSProcessInfo.processInfo.environment["CMP_NATIVE_GRAPHICS_CHUNK_RASTER_SCALE"]
            ?.toString()
            ?.toDoubleOrNull()
            ?.takeIf { it > 0.0 }
            ?: 1.5
    private val createTimeSeconds = CACurrentMediaTime()
    private var currentNativeGraphicsPrefersAsyncLayer = true
    private val nativeGraphicsChunkViews = mutableListOf<NativeGraphicsChunkView>()

    val redrawer: MetalRedrawer? get() = metalView?.redrawer

    override fun canBecomeFirstResponder(): Boolean {
        return true
    }

    override fun traitCollectionDidChange(previousTraitCollection: UITraitCollection?) {
        super.traitCollectionDidChange(previousTraitCollection)

        updateBackgroundColor()
        onTraitCollectionDidChange()
    }

    private fun updateBackgroundColor() {
        backgroundColor = if (useOpaqueConfiguration) {
            when (traitCollection.userInterfaceStyle) {
                UIUserInterfaceStyle.UIUserInterfaceStyleDark -> UIColor.blackColor
                UIUserInterfaceStyle.UIUserInterfaceStyleLight -> UIColor.whiteColor
                else -> UIColor.whiteColor
            }
        } else {
            UIColor.clearColor
        }
    }

    fun updateMetalView(
        metalView: MetalViewHolder?,
        nativeGraphicsRenderer: NativeGraphicsRenderer? = null,
        onWillMoveToWindow: (UIWindow?) -> Unit = {},
        onDidMoveToWindow: (UIWindow?) -> Unit = {},
        onLayoutSubviews: () -> Unit = {},
        onTraitCollectionDidChange: () -> Unit = {},
    ) {
        logNativeLifecycle("updateMetalView.begin", "native=${nativeGraphicsRenderer != null}")
        this.metalView?.dispose()
        this.metalView?.view?.removeFromSuperview()
        clearNativeGraphicsChunkViews()
        this.metalView = metalView
        this.nativeGraphicsRenderer = nativeGraphicsRenderer
        currentNativeGraphicsPrefersAsyncLayer = true
        updateNativeGraphicsBackingStorePolicy()

        this.onWillMoveToWindow = onWillMoveToWindow
        this.onDidMoveToWindow = onDidMoveToWindow
        this.onLayoutSubviews = onLayoutSubviews
        this.onTraitCollectionDidChange = onTraitCollectionDidChange

        metalView?.let {
            addSubview(metalView.view)
        }
        updateLayout()
        window?.let(onWillMoveToWindow)
        window?.let(onDidMoveToWindow)

        onTraitCollectionDidChange()

        if (metalView == null) {
            foregroundStateListener?.dispose()
            foregroundStateListener = null
        } else {
            foregroundStateListener = SceneForegroundStateListener(getScene = {
                window?.windowScene
            }) { isSceneInForeground ->
                if (!isSceneInForeground) {
                    metalView.redrawer.awaitRenderingCompletion()
                }
            }
        }
        updateRedrawerState()
        logNativeLifecycle("updateMetalView.end", "native=${nativeGraphicsRenderer != null}")
    }

    private fun updateNativeGraphicsBackingStorePolicy() {
        val screenScale =
            if (nativeGraphicsRenderer != null) {
                nativeGraphicsContentScale ?: UIScreen.mainScreen.scale
            } else {
                UIScreen.mainScreen.scale
            }
        val useTransparentBacking = nativeGraphicsRenderer != null && nativeGraphicsTransparentBacking
        contentScaleFactor = screenScale
        layer.contentsScale = screenScale
        setOpaque(if (useTransparentBacking) false else useOpaqueConfiguration)
        backgroundColor = if (useTransparentBacking) {
            UIColor.clearColor
        } else {
            backgroundColor
        }
        layer.opaque = if (useTransparentBacking) false else useOpaqueConfiguration
        layer.allowsGroupOpacity = false
        layer.drawsAsynchronously =
            nativeGraphicsRenderer != null &&
                nativeGraphicsAsyncLayerEnabled &&
                (currentNativeGraphicsPrefersAsyncLayer || nativeGraphicsAsyncLayerForced)
    }

    override fun willMoveToWindow(newWindow: UIWindow?) {
        super.willMoveToWindow(newWindow)

        logNativeLifecycle("willMoveToWindow", "attached=${newWindow != null}")
        onWillMoveToWindow(newWindow)
    }

    override fun didMoveToWindow() {
        logNativeLifecycle("didMoveToWindow.begin", "attached=${window != null}")
        super.didMoveToWindow()

        onDidMoveToWindow(window)

        updateRedrawerState()
        setNeedsSynchronousDraw()

        // To avoid a situation where a user decided to call [layoutIfNeeded] on the detached view
        // using a certain frame and it will be attached to the window later, so there is a chance
        // that [onLayoutSubviews] will not be called when a [window] is set.
        setNeedsLayout()
        logNativeLifecycle("didMoveToWindow.end", "attached=${window != null}")
    }

    private var isAnimating: Boolean = false

    override fun layoutSubviews() {
        logNativeLifecycle("layoutSubviews.begin", bounds.nativeLifecycleRectString())
        val startSeconds = CACurrentMediaTime()
        performWithoutAnimation {
            super.layoutSubviews()
        }

        onLayoutSubviews()
        updateLayout()
        updateNativeGraphicsBackingStorePolicyFromScene()
        logNativeLifecycle(
            "layoutSubviews.end",
            "durationMs=${((CACurrentMediaTime() - startSeconds) * 1000.0).rounded2()} " +
                bounds.nativeLifecycleRectString()
        )
    }

    override fun drawRect(rect: CValue<CGRect>) {
        logNativeLifecycle("drawRect.begin", rect.nativeLifecycleRectString())
        nativeGraphicsRenderer?.let { renderer ->
            drawNativeGraphics {
                renderer.draw(rect)
            }
        } ?: drawSkia()

        if (needsDisablePresentWithTransactionOnNextDraw) {
            needsDisablePresentWithTransactionOnNextDraw = false
            metalView?.redrawer?.isForcedToPresentWithTransactionEveryFrame = false
        }
        logNativeLifecycle("drawRect.end", rect.nativeLifecycleRectString())
    }

    private fun updateNativeGraphicsBackingStorePolicyFromScene() {
        val renderer = nativeGraphicsRenderer ?: return
        val startSeconds = CACurrentMediaTime()
        if (nativeGraphicsAsyncLayerForced) {
            renderer.dropPreparedFrame()
            logNativeLifecycle("backingPolicy.forced", "durationMs=${((CACurrentMediaTime() - startSeconds) * 1000.0).rounded2()}")
            return
        }
        val scale = contentScaleFactor.takeIf { it > 0.0 } ?: UIScreen.mainScreen.scale
        val estimatedFrameStats = renderer.estimateFrameStats(
            viewportWidth = bounds.useContents { size.width * scale },
            viewportHeight = bounds.useContents { size.height * scale },
        )
        updateNativeGraphicsRenderChunks(renderer, estimatedFrameStats.renderChunks)
        val prefersAsyncLayer = estimatedFrameStats.prefersAsyncLayer
        if (currentNativeGraphicsPrefersAsyncLayer == prefersAsyncLayer) {
            if (didLogFirstFrame) {
                renderer.dropPreparedFrame()
            }
            logNativeLifecycle(
                "backingPolicy.unchanged",
                "durationMs=${((CACurrentMediaTime() - startSeconds) * 1000.0).rounded2()} " +
                    "chunks=${estimatedFrameStats.renderChunks.size}"
            )
            return
        }
        currentNativeGraphicsPrefersAsyncLayer = prefersAsyncLayer
        updateNativeGraphicsBackingStorePolicy()
        if (diagnosticsEnabled) {
            NSLog(
                "[native-render] initialBackingPolicy async=${layer.drawsAsynchronously} " +
                    "triangles=${estimatedFrameStats.triangleCount}"
            )
        }
        setNeedsDisplay()
        logNativeLifecycle(
            "backingPolicy.changed",
            "durationMs=${((CACurrentMediaTime() - startSeconds) * 1000.0).rounded2()} " +
                "chunks=${estimatedFrameStats.renderChunks.size}"
        )
    }

    private fun updateNativeGraphicsRenderChunks(
        renderer: NativeGraphicsRenderer,
        chunks: List<NativeGraphicsRenderChunk>,
    ) {
        if (!nativeGraphicsRenderChunksEnabled) {
            clearNativeGraphicsChunkViews()
            return
        }

        val updateStartSeconds = CACurrentMediaTime()
        while (nativeGraphicsChunkViews.size > chunks.size) {
            nativeGraphicsChunkViews.removeLast().removeFromSuperview()
        }

        val scale = contentScaleFactor.takeIf { it > 0.0 } ?: UIScreen.mainScreen.scale
        for (index in chunks.indices) {
            val chunk = chunks[index]
            val chunkView = nativeGraphicsChunkViews.getOrNull(index)
                ?: NativeGraphicsChunkView(
                    renderer = renderer,
                    useLayerContents = nativeGraphicsChunkContentsEnabled,
                ).also { view ->
                    nativeGraphicsChunkViews.add(view)
                    insertSubview(view, atIndex = 0)
                }
            chunkView.updateChunk(
                chunk = chunk,
                sourceScale = scale,
                rasterScale = nativeGraphicsChunkRasterScale ?: scale,
            )
        }
        if (chunks.isNotEmpty() && nativeGraphicsChunkContentsEnabled && !didLogFirstFrame) {
            logFirstFrame(
                backend = "native",
                drawMs = (CACurrentMediaTime() - updateStartSeconds) * 1000.0,
            )
        }
    }

    private fun clearNativeGraphicsChunkViews() {
        nativeGraphicsChunkViews.forEach { it.removeFromSuperview() }
        nativeGraphicsChunkViews.clear()
    }

    private inline fun drawNativeGraphics(draw: () -> Unit) {
        drawMeasuredFrame("native", draw)
    }

    private fun drawSkia() {
        drawMeasuredFrame("skia") {
            metalView?.redrawer?.render(waitUntilCompletion = needsSynchronousDraw)
        }
    }

    private inline fun drawMeasuredFrame(backend: String, draw: () -> Unit) {
        val drawStartSeconds = CACurrentMediaTime()
        draw()
        val drawMs = (CACurrentMediaTime() - drawStartSeconds) * 1000.0
        if (!didLogFirstFrame) {
            logFirstFrame(backend, drawMs)
        }
        needsSynchronousDraw = false
    }

    private fun logFirstFrame(backend: String, drawMs: Double) {
        if (didLogFirstFrame) {
            return
        }
        didLogFirstFrame = true
        val elapsedMs = (CACurrentMediaTime() - createTimeSeconds) * 1000.0
        NSLog("[native-render-perf] firstFrame backend=$backend elapsedMs=$elapsedMs drawMs=$drawMs")
        if (diagnosticsEnabled && backend == "native" && !didLogNativeViewTree) {
            didLogNativeViewTree = true
            logNativeViewTree()
        }
    }

    private fun logNativeLifecycle(event: String, detail: String = "") {
        if (!diagnosticsEnabled || didLogFirstFrame) {
            return
        }
        val elapsedMs = (CACurrentMediaTime() - createTimeSeconds) * 1000.0
        val suffix = if (detail.isEmpty()) "" else " $detail"
        NSLog("[native-render-perf] lifecycle event=$event elapsedMs=${elapsedMs.rounded2()}$suffix")
    }

    @OptIn(BetaInteropApi::class)
    private fun logNativeViewTree() {
        val root = window ?: this
        NSLog("[native-render-viewtree] begin root=${root.nativeDebugName()}")
        root.dumpNativeViewTree(depth = 0, maxDepth = 8)
        NSLog("[native-render-viewtree] end")
    }

    override fun safeAreaInsetsDidChange() {
        super.safeAreaInsetsDidChange()

        setNeedsLayout()
    }

    private fun updateRedrawerState() {
        if (foregroundStateListener?.isSceneInForeground == false) {
            metalView?.redrawer?.awaitRenderingCompletion()
        }
    }

    /**
     * Indicates that the view needs to be drawn synchronously with the next layout pass to avoid
     * flickering.
     */
    private var needsSynchronousDraw = true

    /**
     * Flag indicating whether the `presentWithTransaction` feature of the render pipeline
     * should be disabled for the next draw operation. It causes a resizing issues when disabling
     * this feature before the next draw operation.
     */
    private var needsDisablePresentWithTransactionOnNextDraw = false

    /**
     * Raise the flag to indicate that the view needs to be drawn synchronously with the next layout.
     */
    private fun setNeedsSynchronousDraw() {
        needsSynchronousDraw = true
        setNeedsDisplay()
    }

    private fun updateLayout() {
        val metalView = metalView ?: return
        if (isAnimating) {
            val oldSize = metalView.view.frame.useContents { size.toDpSize() }
            val newSize = bounds.useContents { size.toDpSize() }
            val targetRect = CGRectMake(
                0.0,
                0.0,
                max(oldSize.width.value, newSize.width.value).toDouble(),
                max(oldSize.height.value, newSize.height.value).toDouble()
            )
            if (!CGRectEqualToRect(metalView.view.frame, targetRect)) {
                setNeedsSynchronousDraw()
                performWithoutAnimation {
                    metalView.view.setFrame(targetRect)
                }
            }
        } else {
            if (!CGRectEqualToRect(metalView.view.frame, bounds)) {
                setNeedsSynchronousDraw()
                performWithoutAnimation {
                    metalView.view.setFrame(bounds)
                }
            }
        }
    }

    fun animateCrossFadeTransition(scope: CoroutineScope): () -> Unit {
        val image = viewContentImage()
        val imageView = UIImageView(frame = bounds).also(::addSubview)
        imageView.image = image
        imageView.setContentMode(UIViewContentMode.UIViewContentModeScaleToFill)

        setClipsToBounds(false)

        scope.launch {
            try {
                awaitCancellation()
            } finally {
                setClipsToBounds(true)
                imageView.removeFromSuperview()
            }
        }

        return {
            imageView.alpha = 0.0
        }
    }

    fun animateSizeTransition(scope: CoroutineScope, animations: suspend () -> Unit) {
        val metalView = metalView ?: return
        isAnimating = true
        updateLayout()
        metalView.redrawer.isForcedToPresentWithTransactionEveryFrame = true
        scope.launch {
            try {
                animations()
            } finally {
                isAnimating = false
                updateLayout()
                metalView.view.layoutIfNeeded()
                needsDisablePresentWithTransactionOnNextDraw = true
                setNeedsSynchronousDraw()
            }
        }
    }

    override fun hitTest(point: CValue<CGPoint>, withEvent: UIEvent?): UIView? {
        return super.hitTest(point, withEvent).takeUnless { transparentForTouches && it == this }
    }

    private fun viewContentImage(): UIImage {
        val renderer = UIGraphicsImageRenderer(bounds = bounds)
        return renderer.imageWithActions {
            this.drawViewHierarchyInRect(bounds, false)
        }
    }
}

private class NativeGraphicsChunkView(
    private val renderer: NativeGraphicsRenderer,
    private val useLayerContents: Boolean,
) : UIView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0)) {
    private var chunk: NativeGraphicsRenderChunk? = null

    init {
        setOpaque(false)
        backgroundColor = UIColor.clearColor
        userInteractionEnabled = false
        layer.drawsAsynchronously = !useLayerContents
        layer.allowsGroupOpacity = false
    }

    fun updateChunk(
        chunk: NativeGraphicsRenderChunk,
        sourceScale: Double,
        rasterScale: Double,
    ) {
        this.chunk = chunk
        contentScaleFactor = sourceScale
        layer.contentsScale = rasterScale
        val frame = CGRectMake(
            (chunk.left / sourceScale).toDouble(),
            (chunk.top / sourceScale).toDouble(),
            (chunk.width / sourceScale).toDouble(),
            (chunk.height / sourceScale).toDouble(),
        )
        if (!CGRectEqualToRect(this.frame, frame)) {
            setFrame(frame)
        }
        if (useLayerContents) {
            val image = renderer.renderChunkImage(chunk, sourceScale, rasterScale) ?: return
            releaseContentsImage()
            cmp_setNativeGraphicsLayerContents(layer, image)
            CGImageRelease(image)
        } else {
            setNeedsDisplay()
        }
    }

    override fun drawRect(rect: CValue<CGRect>) {
        if (!useLayerContents) {
            chunk?.let { renderer.drawRenderChunk(it, rect) }
        }
    }

    override fun removeFromSuperview() {
        releaseContentsImage()
        super.removeFromSuperview()
    }

    @Suppress("unused")
    override fun finalize() {
        releaseContentsImage()
    }

    private fun releaseContentsImage() {
        cmp_setNativeGraphicsLayerContents(layer, null)
    }
}

@OptIn(BetaInteropApi::class)
private fun UIView.nativeDebugName(): String =
    this.`class`()?.let { NSStringFromClass(it) } ?: "<unknown>"

private fun UIView.dumpNativeViewTree(depth: Int, maxDepth: Int) {
    if (depth > maxDepth) return
    val indent = "  ".repeat(depth)
    val frameString = frame.useContents {
        "x=${origin.x.rounded1()} y=${origin.y.rounded1()} w=${size.width.rounded1()} h=${size.height.rounded1()}"
    }
    val boundsString = bounds.useContents {
        "w=${size.width.rounded1()} h=${size.height.rounded1()}"
    }
    NSLog(
        "[native-render-viewtree] $indent${nativeDebugName()} frame=[$frameString] bounds=[$boundsString] " +
            "opaque=$opaque hidden=$hidden alpha=${alpha.rounded2()} clips=$clipsToBounds " +
            "subviews=${subviews.size} layerScale=${layer.contentsScale.rounded1()}"
    )
    subviews.forEach { subview ->
        (subview as? UIView)?.dumpNativeViewTree(depth + 1, maxDepth)
    }
}

private fun Double.rounded1(): String = ((this * 10.0).toLong().toDouble() / 10.0).toString()

private fun Double.rounded2(): String = ((this * 100.0).toLong().toDouble() / 100.0).toString()

private fun CValue<CGRect>.nativeLifecycleRectString(): String =
    useContents {
        "x=${origin.x.rounded1()} y=${origin.y.rounded1()} " +
            "w=${size.width.rounded1()} h=${size.height.rounded1()}"
    }
