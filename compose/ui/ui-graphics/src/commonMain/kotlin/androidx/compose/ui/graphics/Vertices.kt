/*
 * Copyright 2018 The Android Open Source Project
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

package androidx.compose.ui.graphics

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.util.fastAny

/** A set of vertex data used by [Canvas.drawVertices]. */
class Vertices /*extends NativeFieldWrapperClass2*/ {

    val vertexMode: VertexMode
    val positions: FloatArray
    val textureCoordinates: FloatArray
    val colors: IntArray
    val indices: ShortArray
    @InternalComposeUiApi
    internal val boundsLeft: Float
    @InternalComposeUiApi
    internal val boundsTop: Float
    @InternalComposeUiApi
    internal val boundsRight: Float
    @InternalComposeUiApi
    internal val boundsBottom: Float

    constructor(
        vertexMode: VertexMode,
        positions: List<Offset>,
        textureCoordinates: List<Offset>,
        colors: List<Color>,
        indices: List<Int>,
    ) {
        if (textureCoordinates.size != positions.size)
            throwIllegalArgumentException("positions and textureCoordinates lengths must match.")
        if (colors.size != positions.size)
            throwIllegalArgumentException("positions and colors lengths must match.")
        if (indices.fastAny { it < 0 || it >= positions.size })
            throwIllegalArgumentException(
                "indices values must be valid indices " + "in the positions list."
            )

        this.vertexMode = vertexMode
        val encodedPositions = encodePointListAndBounds(positions)
        this.positions = encodedPositions.points
        this.textureCoordinates = encodePointList(textureCoordinates)
        this.colors = encodeColorList(colors)
        this.indices = ShortArray(indices.size) { i -> indices[i].toShort() }
        this.boundsLeft = encodedPositions.left
        this.boundsTop = encodedPositions.top
        this.boundsRight = encodedPositions.right
        this.boundsBottom = encodedPositions.bottom
    }

    @InternalComposeUiApi
    constructor(
        vertexMode: VertexMode,
        positions: FloatArray,
        textureCoordinates: FloatArray,
        colors: IntArray,
        indices: ShortArray,
        vertexCount: Int,
        indexCount: Int,
    ) {
        val positionSize = vertexCount * 2
        if (vertexCount < 0 || positionSize > positions.size)
            throwIllegalArgumentException("vertexCount is out of bounds.")
        if (positionSize > textureCoordinates.size)
            throwIllegalArgumentException("textureCoordinates length must match positions length.")
        if (vertexCount > colors.size)
            throwIllegalArgumentException("colors length must match vertex count.")
        if (indexCount < 0 || indexCount > indices.size)
            throwIllegalArgumentException("indexCount is out of bounds.")

        this.vertexMode = vertexMode
        val copiedPositions = copyPositionsAndBounds(positions, positionSize)
        this.positions = copiedPositions.points
        this.textureCoordinates =
            if (textureCoordinates === positions) copiedPositions.points else textureCoordinates.copyOf(positionSize)
        this.colors = colors.copyOf(vertexCount)
        this.indices = indices.copyOf(indexCount)
        this.boundsLeft = copiedPositions.left
        this.boundsTop = copiedPositions.top
        this.boundsRight = copiedPositions.right
        this.boundsBottom = copiedPositions.bottom
    }

    private fun encodeColorList(colors: List<Color>): IntArray {
        return IntArray(colors.size) { i -> colors[i].toArgb() }
    }

    private fun encodePointList(points: List<Offset>): FloatArray {
        return FloatArray(points.size * 2) { i ->
            val pointIndex = i / 2
            val point = points[pointIndex]
            if (i % 2 == 0) {
                point.x
            } else {
                point.y
            }
        }
    }

    private fun encodePointListAndBounds(points: List<Offset>): PositionData {
        val encoded = FloatArray(points.size * 2)
        var left = Float.POSITIVE_INFINITY
        var top = Float.POSITIVE_INFINITY
        var right = Float.NEGATIVE_INFINITY
        var bottom = Float.NEGATIVE_INFINITY
        points.forEachIndexed { index, point ->
            val offset = index * 2
            val x = point.x
            val y = point.y
            encoded[offset] = x
            encoded[offset + 1] = y
            left = minOf(left, x)
            top = minOf(top, y)
            right = maxOf(right, x)
            bottom = maxOf(bottom, y)
        }
        return PositionData(encoded, left, top, right, bottom)
    }

    private fun copyPositionsAndBounds(positions: FloatArray, positionSize: Int): PositionData {
        val copied = FloatArray(positionSize)
        var left = Float.POSITIVE_INFINITY
        var top = Float.POSITIVE_INFINITY
        var right = Float.NEGATIVE_INFINITY
        var bottom = Float.NEGATIVE_INFINITY
        var index = 0
        while (index + 1 < positionSize) {
            val x = positions[index]
            val y = positions[index + 1]
            copied[index] = x
            copied[index + 1] = y
            left = minOf(left, x)
            top = minOf(top, y)
            right = maxOf(right, x)
            bottom = maxOf(bottom, y)
            index += 2
        }
        return PositionData(copied, left, top, right, bottom)
    }

    private data class PositionData(
        val points: FloatArray,
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
    )
}
