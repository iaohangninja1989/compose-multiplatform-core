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

#import <CoreGraphics/CoreGraphics.h>
#import <Foundation/Foundation.h>

NS_ASSUME_NONNULL_BEGIN

@class CALayer;

void cmp_drawNativeGraphicsText(
    CGContextRef context,
    NSString *text,
    CGRect rect,
    CGFloat fontSize,
    CGFloat red,
    CGFloat green,
    CGFloat blue,
    CGFloat alpha
);

void cmp_drawNativeGraphicsTextRaw(
    CGContextRef context,
    NSString *text,
    NSString * _Nullable fontFamilyName,
    CGFloat fontWeight,
    NSInteger fontStyle,
    CGFloat letterSpacing,
    CGFloat x,
    CGFloat y,
    CGFloat width,
    CGFloat height,
    CGFloat fontSize,
    CGFloat baseline,
    CGFloat horizontalAlignment,
    CGFloat red,
    CGFloat green,
    CGFloat blue,
    CGFloat alpha
);

void cmp_clipNativeGraphicsTextRaw(
    CGContextRef context,
    NSString *text,
    NSString * _Nullable fontFamilyName,
    CGFloat fontWeight,
    NSInteger fontStyle,
    CGFloat letterSpacing,
    CGFloat x,
    CGFloat y,
    CGFloat width,
    CGFloat height,
    CGFloat fontSize,
    CGFloat baseline,
    CGFloat horizontalAlignment,
    BOOL fitTextToWidth
);

void cmp_drawNativeGraphicsTextBatch(
    CGContextRef context,
    NSArray<NSString *> *texts,
    NSArray<NSString *> *fontFamilyNames,
    const CGFloat *textStyles,
    const CGFloat *rects,
    const CGFloat *styles,
    NSUInteger count
);

void cmp_drawNativeGraphicsTextClippedBatch(
    CGContextRef context,
    NSArray<NSString *> *texts,
    NSArray<NSString *> *fontFamilyNames,
    const CGFloat *textStyles,
    const CGFloat *textRects,
    const CGFloat *clipRects,
    const CGFloat *styles,
    NSUInteger count
);

void cmp_drawNativeGraphicsTextSequence(
    CGContextRef context,
    NSArray<NSString *> *texts,
    NSArray<NSString *> *fontFamilyNames,
    const CGFloat *textStyles,
    const int *opCodes,
    const CGFloat *opData,
    NSUInteger opCount
);

void cmp_logNativeGraphicsTextDiagnostics(void);

void cmp_drawNativeGraphicsVertexTriangles(
    CGContextRef context,
    const float *positions,
    const short *indices,
    const int *triangleOffsets,
    NSUInteger triangleCount,
    CGFloat red,
    CGFloat green,
    CGFloat blue,
    CGFloat alpha
);

void cmp_drawNativeGraphicsVertices(
    CGContextRef context,
    const float *positions,
    NSUInteger positionCount,
    const int *colors,
    NSUInteger colorCount,
    const short *indices,
    NSUInteger indexCount,
    CGFloat alpha
);

void cmp_setNativeGraphicsLayerContents(CALayer *layer, CGImageRef _Nullable image);

NS_ASSUME_NONNULL_END
