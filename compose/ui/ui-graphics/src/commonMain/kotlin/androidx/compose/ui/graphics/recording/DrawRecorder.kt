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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint

/**
 * Internal escape hatch for non-Skia graphics backends that record Compose visual output without
 * depending on higher-level Compose UI tree or component semantics.
 */
@InternalComposeUiApi
interface DrawRecorder

@InternalComposeUiApi
object NativeGraphicsRecording {
    var enabled: Boolean = false
    var meshTargetPxPerSegment: Float? = null
}

@InternalComposeUiApi
interface TextDrawRecorder : DrawRecorder {
    fun recordText(
        text: String,
        color: Color,
        size: Size,
        fontSize: Float,
        baseline: Float,
        fontFamilyName: String? = null,
        fontWeight: Int = 400,
        fontStyle: Int = 0,
        letterSpacing: Float = 0f,
        paint: Paint? = null,
        left: Float = 0f,
        top: Float = 0f,
        drawLeft: Float = left,
        drawTop: Float = top,
        drawSize: Size = size,
        paintLeft: Float = drawLeft,
        paintTop: Float = drawTop,
        paintSize: Size = drawSize,
        horizontalAlignment: Float = 0f,
    )
}
