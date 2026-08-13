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

#import "CMPNativeGraphicsText.h"
#import <CoreText/CoreText.h>
#import <QuartzCore/QuartzCore.h>
#import <math.h>
#import <stdlib.h>
#import <string.h>

static BOOL cmp_nativeGraphicsDiagnosticsEnabled(void) {
    static BOOL enabled;
    static dispatch_once_t onceToken;
    dispatch_once(&onceToken, ^{
        enabled = [NSProcessInfo.processInfo.environment[@"CMP_NATIVE_GRAPHICS_DIAGNOSTICS"] isEqualToString:@"1"];
    });
    return enabled;
}

static BOOL cmp_nativeGraphicsGlyphFastPathEnabled(void) {
    static BOOL enabled;
    static dispatch_once_t onceToken;
    dispatch_once(&onceToken, ^{
        enabled = ![NSProcessInfo.processInfo.environment[@"CMP_NATIVE_GRAPHICS_GLYPH_FAST_PATH"] isEqualToString:@"0"];
    });
    return enabled;
}

static NSUInteger cmp_nativeGraphicsCGFloatHash(CGFloat value) {
    union {
        CGFloat cgFloatValue;
#if CGFLOAT_IS_DOUBLE
        uint64_t bits;
#else
        uint32_t bits;
#endif
    } storage;
    storage.cgFloatValue = value;
#if CGFLOAT_IS_DOUBLE
    return (NSUInteger)(storage.bits ^ (storage.bits >> 32));
#else
    return (NSUInteger)storage.bits;
#endif
}

@interface CMPNativeGraphicsTextCacheKey : NSObject <NSCopying>

- (instancetype)initWithText:(NSString *)text
              fontFamilyName:(NSString *)fontFamilyName
                    fontSize:(CGFloat)fontSize
                  fontWeight:(CGFloat)fontWeight
                    fontStyle:(NSInteger)fontStyle
                letterSpacing:(CGFloat)letterSpacing
                         red:(CGFloat)red
                       green:(CGFloat)green
                        blue:(CGFloat)blue
                       alpha:(CGFloat)alpha;

@end

@implementation CMPNativeGraphicsTextCacheKey {
    NSString *_text;
    NSString *_fontFamilyName;
    CGFloat _fontSize;
    CGFloat _fontWeight;
    NSInteger _fontStyle;
    CGFloat _letterSpacing;
    CGFloat _red;
    CGFloat _green;
    CGFloat _blue;
    CGFloat _alpha;
}

- (instancetype)initWithText:(NSString *)text
              fontFamilyName:(NSString *)fontFamilyName
                    fontSize:(CGFloat)fontSize
                  fontWeight:(CGFloat)fontWeight
                    fontStyle:(NSInteger)fontStyle
                letterSpacing:(CGFloat)letterSpacing
                         red:(CGFloat)red
                       green:(CGFloat)green
                        blue:(CGFloat)blue
                       alpha:(CGFloat)alpha {
    self = [super init];
    if (self != nil) {
        _text = [text copy];
        _fontFamilyName = [fontFamilyName copy];
        _fontSize = fontSize;
        _fontWeight = fontWeight;
        _fontStyle = fontStyle;
        _letterSpacing = letterSpacing;
        _red = red;
        _green = green;
        _blue = blue;
        _alpha = alpha;
    }
    return self;
}

- (id)copyWithZone:(NSZone *)zone {
    return self;
}

- (NSUInteger)hash {
    NSUInteger hash = _text.hash;
    hash = hash * 31u + _fontFamilyName.hash;
    hash = hash * 31u + cmp_nativeGraphicsCGFloatHash(_fontSize);
    hash = hash * 31u + cmp_nativeGraphicsCGFloatHash(_fontWeight);
    hash = hash * 31u + (NSUInteger)_fontStyle;
    hash = hash * 31u + cmp_nativeGraphicsCGFloatHash(_letterSpacing);
    hash = hash * 31u + cmp_nativeGraphicsCGFloatHash(_red);
    hash = hash * 31u + cmp_nativeGraphicsCGFloatHash(_green);
    hash = hash * 31u + cmp_nativeGraphicsCGFloatHash(_blue);
    hash = hash * 31u + cmp_nativeGraphicsCGFloatHash(_alpha);
    return hash;
}

- (BOOL)isEqual:(id)object {
    if (self == object) {
        return YES;
    }
    if (![object isKindOfClass:CMPNativeGraphicsTextCacheKey.class]) {
        return NO;
    }
    CMPNativeGraphicsTextCacheKey *other = (CMPNativeGraphicsTextCacheKey *)object;
    return _fontSize == other->_fontSize &&
        _fontWeight == other->_fontWeight &&
        _fontStyle == other->_fontStyle &&
        _letterSpacing == other->_letterSpacing &&
        _red == other->_red &&
        _green == other->_green &&
        _blue == other->_blue &&
        _alpha == other->_alpha &&
        [_fontFamilyName isEqualToString:other->_fontFamilyName] &&
        [_text isEqualToString:other->_text];
}

@end

@interface CMPNativeGraphicsGlyphRunCacheKey : NSObject <NSCopying>

- (instancetype)initWithText:(NSString *)text
              fontFamilyName:(NSString *)fontFamilyName
                    fontSize:(CGFloat)fontSize
                  fontWeight:(CGFloat)fontWeight
                    fontStyle:(NSInteger)fontStyle;

@end

@implementation CMPNativeGraphicsGlyphRunCacheKey {
    NSString *_text;
    NSString *_fontFamilyName;
    CGFloat _fontSize;
    CGFloat _fontWeight;
    NSInteger _fontStyle;
}

- (instancetype)initWithText:(NSString *)text
              fontFamilyName:(NSString *)fontFamilyName
                    fontSize:(CGFloat)fontSize
                  fontWeight:(CGFloat)fontWeight
                    fontStyle:(NSInteger)fontStyle {
    self = [super init];
    if (self != nil) {
        _text = [text copy];
        _fontFamilyName = [fontFamilyName copy];
        _fontSize = fontSize;
        _fontWeight = fontWeight;
        _fontStyle = fontStyle;
    }
    return self;
}

- (id)copyWithZone:(NSZone *)zone {
    return self;
}

- (NSUInteger)hash {
    NSUInteger hash = _text.hash;
    hash = hash * 31u + _fontFamilyName.hash;
    hash = hash * 31u + cmp_nativeGraphicsCGFloatHash(_fontSize);
    hash = hash * 31u + cmp_nativeGraphicsCGFloatHash(_fontWeight);
    hash = hash * 31u + (NSUInteger)_fontStyle;
    return hash;
}

- (BOOL)isEqual:(id)object {
    if (self == object) {
        return YES;
    }
    if (![object isKindOfClass:CMPNativeGraphicsGlyphRunCacheKey.class]) {
        return NO;
    }
    CMPNativeGraphicsGlyphRunCacheKey *other = (CMPNativeGraphicsGlyphRunCacheKey *)object;
    return _fontSize == other->_fontSize &&
        _fontWeight == other->_fontWeight &&
        _fontStyle == other->_fontStyle &&
        [_fontFamilyName isEqualToString:other->_fontFamilyName] &&
        [_text isEqualToString:other->_text];
}

@end

@interface CMPNativeGraphicsTextStyleKey : NSObject <NSCopying>

- (instancetype)initWithFontFamilyName:(NSString *)fontFamilyName
                               fontSize:(CGFloat)fontSize
                             fontWeight:(CGFloat)fontWeight
                               fontStyle:(NSInteger)fontStyle
                           letterSpacing:(CGFloat)letterSpacing
                                    red:(CGFloat)red
                                  green:(CGFloat)green
                                   blue:(CGFloat)blue
                                  alpha:(CGFloat)alpha;

@end

@implementation CMPNativeGraphicsTextStyleKey {
    NSString *_fontFamilyName;
    CGFloat _fontSize;
    CGFloat _fontWeight;
    NSInteger _fontStyle;
    CGFloat _letterSpacing;
    CGFloat _red;
    CGFloat _green;
    CGFloat _blue;
    CGFloat _alpha;
}

- (instancetype)initWithFontFamilyName:(NSString *)fontFamilyName
                               fontSize:(CGFloat)fontSize
                             fontWeight:(CGFloat)fontWeight
                               fontStyle:(NSInteger)fontStyle
                           letterSpacing:(CGFloat)letterSpacing
                                    red:(CGFloat)red
                                  green:(CGFloat)green
                                   blue:(CGFloat)blue
                                  alpha:(CGFloat)alpha {
    self = [super init];
    if (self != nil) {
        _fontFamilyName = [fontFamilyName copy];
        _fontSize = fontSize;
        _fontWeight = fontWeight;
        _fontStyle = fontStyle;
        _letterSpacing = letterSpacing;
        _red = red;
        _green = green;
        _blue = blue;
        _alpha = alpha;
    }
    return self;
}

- (id)copyWithZone:(NSZone *)zone {
    return self;
}

- (NSUInteger)hash {
    NSUInteger hash = _fontFamilyName.hash;
    hash = hash * 31u + cmp_nativeGraphicsCGFloatHash(_fontSize);
    hash = hash * 31u + cmp_nativeGraphicsCGFloatHash(_fontWeight);
    hash = hash * 31u + (NSUInteger)_fontStyle;
    hash = hash * 31u + cmp_nativeGraphicsCGFloatHash(_letterSpacing);
    hash = hash * 31u + cmp_nativeGraphicsCGFloatHash(_red);
    hash = hash * 31u + cmp_nativeGraphicsCGFloatHash(_green);
    hash = hash * 31u + cmp_nativeGraphicsCGFloatHash(_blue);
    hash = hash * 31u + cmp_nativeGraphicsCGFloatHash(_alpha);
    return hash;
}

- (BOOL)isEqual:(id)object {
    if (self == object) {
        return YES;
    }
    if (![object isKindOfClass:CMPNativeGraphicsTextStyleKey.class]) {
        return NO;
    }
    CMPNativeGraphicsTextStyleKey *other = (CMPNativeGraphicsTextStyleKey *)object;
    return [_fontFamilyName isEqualToString:other->_fontFamilyName] &&
        _fontSize == other->_fontSize &&
        _fontWeight == other->_fontWeight &&
        _fontStyle == other->_fontStyle &&
        _letterSpacing == other->_letterSpacing &&
        _red == other->_red &&
        _green == other->_green &&
        _blue == other->_blue &&
        _alpha == other->_alpha;
}

@end

static NSUInteger cmp_textAttributeRequests = 0;
static NSUInteger cmp_textAttributeHits = 0;
static NSUInteger cmp_textAttributeMisses = 0;
static NSUInteger cmp_textLineRequests = 0;
static NSUInteger cmp_textLineHits = 0;
static NSUInteger cmp_textLineMisses = 0;
static NSUInteger cmp_textRawDraws = 0;
static NSUInteger cmp_textBatchDraws = 0;
static NSUInteger cmp_textClippedBatchDraws = 0;
static NSUInteger cmp_textSequenceDraws = 0;
static NSUInteger cmp_textGlyphFastAttempts = 0;
static NSUInteger cmp_textGlyphFastHits = 0;
static NSUInteger cmp_textGlyphRunRequests = 0;
static NSUInteger cmp_textGlyphRunHits = 0;
static NSUInteger cmp_textGlyphRunMisses = 0;
static NSUInteger cmp_textGlyphFallbackFontHits = 0;
static NSUInteger cmp_textGlyphFallbackCacheRequests = 0;
static NSUInteger cmp_textGlyphFallbackCacheHits = 0;
static NSUInteger cmp_textGlyphFallbackCacheMisses = 0;
static CFTimeInterval cmp_textLineLookupSeconds = 0.0;
static CFTimeInterval cmp_textLineCreateSeconds = 0.0;
static CFTimeInterval cmp_textCTLineDrawSeconds = 0.0;
static CFTimeInterval cmp_textClipStateSeconds = 0.0;
static CFTimeInterval cmp_textGlyphDrawSeconds = 0.0;
static CFTimeInterval cmp_textGlyphCanUseSeconds = 0.0;
static CFTimeInterval cmp_textGlyphAttributeSeconds = 0.0;
static CFTimeInterval cmp_textGlyphRunLookupSeconds = 0.0;
static CFTimeInterval cmp_textGlyphRunCreateSeconds = 0.0;
static CFTimeInterval cmp_textGlyphFallbackCreateSeconds = 0.0;
static const NSUInteger CMPNativeGraphicsSimpleGlyphMaxLength = 64;

@interface CMPNativeGraphicsGlyphRun : NSObject

- (instancetype)initWithFont:(CTFontRef)font glyphs:(const CGGlyph *)glyphs advances:(const CGSize *)advances length:(NSUInteger)length;
- (BOOL)drawInContext:(CGContextRef)context color:(CGColorRef)color x:(CGFloat)x baselineY:(CGFloat)baselineY letterSpacing:(CGFloat)letterSpacing;
- (BOOL)drawInContext:(CGContextRef)context color:(CGColorRef)color x:(CGFloat)x baselineY:(CGFloat)baselineY letterSpacing:(CGFloat)letterSpacing horizontalScale:(CGFloat)horizontalScale;
- (CGFloat)widthWithLetterSpacing:(CGFloat)letterSpacing;

@end

@implementation CMPNativeGraphicsGlyphRun {
    CTFontRef _font;
    CGGlyph *_glyphs;
    CGSize *_advances;
    NSUInteger _length;
}

- (instancetype)initWithFont:(CTFontRef)font glyphs:(const CGGlyph *)glyphs advances:(const CGSize *)advances length:(NSUInteger)length {
    self = [super init];
    if (self != nil) {
        _font = CFRetain(font);
        _length = length;
        _glyphs = malloc(sizeof(CGGlyph) * length);
        _advances = malloc(sizeof(CGSize) * length);
        if (_glyphs == NULL || _advances == NULL) {
            free(_glyphs);
            free(_advances);
            CFRelease(_font);
            return nil;
        }
        memcpy(_glyphs, glyphs, sizeof(CGGlyph) * length);
        memcpy(_advances, advances, sizeof(CGSize) * length);
    }
    return self;
}

- (void)dealloc {
    if (_font != nil) {
        CFRelease(_font);
    }
    free(_glyphs);
    free(_advances);
}

- (BOOL)drawInContext:(CGContextRef)context color:(CGColorRef)color x:(CGFloat)x baselineY:(CGFloat)baselineY letterSpacing:(CGFloat)letterSpacing {
    return [self drawInContext:context
                         color:color
                             x:x
                     baselineY:baselineY
                 letterSpacing:letterSpacing
               horizontalScale:1.0];
}

- (BOOL)drawInContext:(CGContextRef)context color:(CGColorRef)color x:(CGFloat)x baselineY:(CGFloat)baselineY letterSpacing:(CGFloat)letterSpacing horizontalScale:(CGFloat)horizontalScale {
    if (context == nil || color == nil || _font == nil || _glyphs == NULL || _advances == NULL || _length == 0) {
        return NO;
    }
    CGPoint positions[64];
    CGFloat currentX = horizontalScale == 1.0 ? x : 0.0;
    CGFloat drawBaselineY = horizontalScale == 1.0 ? baselineY : 0.0;
    for (NSUInteger index = 0; index < _length; index++) {
        positions[index] = CGPointMake(currentX, drawBaselineY);
        currentX += _advances[index].width;
        if (index + 1 < _length) {
            currentX += letterSpacing;
        }
    }
    CGContextSetFillColorWithColor(context, color);
    CFTimeInterval start = CACurrentMediaTime();
    if (horizontalScale != 1.0) {
        CGContextSaveGState(context);
        CGContextTranslateCTM(context, x, baselineY);
        CGContextScaleCTM(context, horizontalScale, 1.0);
    }
    CTFontDrawGlyphs(_font, _glyphs, positions, _length, context);
    if (horizontalScale != 1.0) {
        CGContextRestoreGState(context);
    }
    cmp_textGlyphDrawSeconds += CACurrentMediaTime() - start;
    return YES;
}

- (CGFloat)widthWithLetterSpacing:(CGFloat)letterSpacing {
    if (_advances == NULL || _length == 0) {
        return 0.0;
    }
    CGFloat width = 0.0;
    for (NSUInteger index = 0; index < _length; index++) {
        width += _advances[index].width;
    }
    if (_length > 1) {
        width += letterSpacing * (CGFloat)(_length - 1);
    }
    return width;
}

@end

static BOOL cmp_nativeGraphicsTextCanUseSimpleGlyphs(NSString *text, NSInteger fontStyle, CGFloat letterSpacing);
static CMPNativeGraphicsGlyphRun *cmp_nativeGraphicsGlyphRun(
    NSString *text,
    NSString *fontFamilyName,
    CGFloat fontWeight,
    NSInteger fontStyle,
    CGFloat fontSize,
    CTFontRef baseFont
);
static inline void cmp_drawNativeGraphicsLineInFlippedContext(
    CGContextRef context,
    CTLineRef line,
    CGRect flippedRect,
    CGFloat height,
    CGFloat baseline
);

static NSString *cmp_nativeGraphicsResolvedFontFamilyName(NSString * _Nullable fontFamilyName) {
    return fontFamilyName.length > 0 ? fontFamilyName : @".AppleSystemUIFont";
}

static CTFontRef cmp_createNativeGraphicsFontFromFile(NSString *path, CGFloat fontSize) {
    NSURL *url = [NSURL fileURLWithPath:path];
    if (url == nil) {
        return nil;
    }
    CGDataProviderRef provider = CGDataProviderCreateWithURL((__bridge CFURLRef)url);
    if (provider == nil) {
        return nil;
    }
    CGFontRef cgFont = CGFontCreateWithDataProvider(provider);
    CGDataProviderRelease(provider);
    if (cgFont == nil) {
        return nil;
    }
    CTFontRef font = CTFontCreateWithGraphicsFont(cgFont, fontSize, NULL, NULL);
    CGFontRelease(cgFont);
    return font;
}

static CTFontRef cmp_createNativeGraphicsFontFromNames(NSArray<NSString *> *names, CGFloat fontSize) {
    for (NSString *name in names) {
        CTFontRef candidate = CTFontCreateWithName((__bridge CFStringRef)name, fontSize, NULL);
        if (candidate != nil) {
            NSString *postScriptName = CFBridgingRelease(CTFontCopyPostScriptName(candidate));
            if (![postScriptName isEqualToString:@"Helvetica"] || [name isEqualToString:@"Helvetica"]) {
                return candidate;
            }
            CFRelease(candidate);
        }
    }
    return nil;
}

static CTFontRef cmp_createNativeGraphicsCursiveFont(CGFloat fontSize) {
    CTFontRef font = cmp_createNativeGraphicsFontFromNames(@[
        @"Apple Chancery",
        @"AppleChancery",
        @"Snell Roundhand",
        @"SnellRoundhand",
        @"SnellRoundhand-Regular",
    ], fontSize);
    if (font != nil) {
        return font;
    }

    font = cmp_createNativeGraphicsFontFromFile(@"/System/Library/Fonts/Supplemental/Apple Chancery.ttf", fontSize);
    if (font != nil) {
        return font;
    }
    return cmp_createNativeGraphicsFontFromFile(@"/System/Library/Fonts/Supplemental/SnellRoundhand.ttc", fontSize);
}

static void cmp_logNativeGraphicsResolvedFontIfNeeded(NSString *requestedFontFamilyName, CTFontRef font) {
    if (!cmp_nativeGraphicsDiagnosticsEnabled() || font == nil) {
        return;
    }
    static NSMutableSet<NSString *> *loggedFonts;
    static dispatch_once_t onceToken;
    dispatch_once(&onceToken, ^{
        loggedFonts = [[NSMutableSet alloc] init];
    });

    NSString *postScriptName = CFBridgingRelease(CTFontCopyPostScriptName(font));
    NSString *familyName = CFBridgingRelease(CTFontCopyFamilyName(font));
    NSString *displayName = CFBridgingRelease(CTFontCopyDisplayName(font));
    NSString *key = [NSString stringWithFormat:@"%@|%@|%@|%@",
                                               requestedFontFamilyName ?: @"",
                                               postScriptName ?: @"",
                                               familyName ?: @"",
                                               displayName ?: @""];
    @synchronized (loggedFonts) {
        if ([loggedFonts containsObject:key]) {
            return;
        }
        if (loggedFonts.count >= 32) {
            return;
        }
        [loggedFonts addObject:key];
    }
    NSLog(
        @"[native-render] resolvedFont requested=%@ postscript=%@ family=%@ display=%@",
        requestedFontFamilyName,
        postScriptName,
        familyName,
        displayName
    );
}

static CTFontRef cmp_createNativeGraphicsFont(NSString *resolvedFontFamilyName, CGFloat fontSize) {
    CTFontRef font = nil;
    if ([resolvedFontFamilyName isEqualToString:@".AppleSystemUIFont"] ||
        [resolvedFontFamilyName isEqualToString:@"sans-serif"]) {
        font = CTFontCreateUIFontForLanguage(kCTFontUIFontSystem, fontSize, NULL);
    } else if ([resolvedFontFamilyName isEqualToString:@"serif"] ||
               [resolvedFontFamilyName isEqualToString:@".AppleSystemUIFontSerif"]) {
        font = CTFontCreateWithName(CFSTR("Times New Roman"), fontSize, NULL);
        if (font == nil) {
            font = CTFontCreateWithName(CFSTR("TimesNewRomanPSMT"), fontSize, NULL);
        }
    } else if ([resolvedFontFamilyName isEqualToString:@"monospace"] ||
               [resolvedFontFamilyName isEqualToString:@".AppleSystemUIFontMonospaced"]) {
        font = CTFontCreateUIFontForLanguage(kCTFontUIFontUserFixedPitch, fontSize, NULL);
    } else if ([resolvedFontFamilyName isEqualToString:@"cursive"] ||
               [resolvedFontFamilyName isEqualToString:@"Apple Chancery"] ||
               [resolvedFontFamilyName isEqualToString:@"Snell Roundhand"]) {
        font = cmp_createNativeGraphicsCursiveFont(fontSize);
    } else {
        font = CTFontCreateWithName((__bridge CFStringRef)resolvedFontFamilyName, fontSize, NULL);
    }
    if (font == nil) {
        font = CTFontCreateWithName(CFSTR("Helvetica"), fontSize, NULL);
    }
    cmp_logNativeGraphicsResolvedFontIfNeeded(resolvedFontFamilyName, font);
    return font;
}

static NSDictionary *cmp_nativeGraphicsTextAttributes(
    NSString *fontFamilyName,
    CGFloat fontSize,
    CGFloat fontWeight,
    NSInteger fontStyle,
    CGFloat letterSpacing,
    CGFloat red,
    CGFloat green,
    CGFloat blue,
    CGFloat alpha
) {
    static NSCache<CMPNativeGraphicsTextStyleKey *, NSDictionary *> *cache;
    static CGColorSpaceRef colorSpace;
    static dispatch_once_t onceToken;
    dispatch_once(&onceToken, ^{
        cache = [[NSCache alloc] init];
        cache.countLimit = 256;
        cache.totalCostLimit = 256 * 1024;
        colorSpace = CGColorSpaceCreateDeviceRGB();
    });

    NSString *resolvedFontFamilyName = cmp_nativeGraphicsResolvedFontFamilyName(fontFamilyName);
    CMPNativeGraphicsTextStyleKey *key = [[CMPNativeGraphicsTextStyleKey alloc] initWithFontFamilyName:resolvedFontFamilyName
                                                                                              fontSize:fontSize
                                                                                            fontWeight:fontWeight
                                                                                              fontStyle:fontStyle
                                                                                          letterSpacing:letterSpacing
                                                                                                   red:red
                                                                                                 green:green
                                                                                                  blue:blue
                                                                                                 alpha:alpha];
    cmp_textAttributeRequests++;
    NSDictionary *attributes = [cache objectForKey:key];
    if (attributes != nil) {
        cmp_textAttributeHits++;
        return attributes;
    }
    cmp_textAttributeMisses++;

    CGFloat components[] = { red, green, blue, alpha };
    CGColorRef color = CGColorCreate(colorSpace, components);
    CTFontRef font = cmp_createNativeGraphicsFont(resolvedFontFamilyName, fontSize);
    BOOL needsSyntheticTraits = fabs(fontWeight - 400.0) > 0.5 || fontStyle == 1;
    if (needsSyntheticTraits) {
        CGFloat normalizedWeight = (fontWeight - 400.0) / 500.0;
        if (normalizedWeight < -1.0) {
            normalizedWeight = -1.0;
        } else if (normalizedWeight > 1.0) {
            normalizedWeight = 1.0;
        }
        CTFontSymbolicTraits symbolicTraits = fontStyle == 1 ? kCTFontItalicTrait : 0;
        CTFontDescriptorRef descriptor = CTFontCopyFontDescriptor(font);
        NSDictionary *traits = @{
            (__bridge id)kCTFontWeightTrait: @(normalizedWeight),
            (__bridge id)kCTFontSymbolicTrait: @(symbolicTraits),
        };
        CTFontDescriptorRef styledDescriptor = CTFontDescriptorCreateCopyWithAttributes(
            descriptor,
            (__bridge CFDictionaryRef)@{ (__bridge id)kCTFontTraitsAttribute: traits }
        );
        CTFontRef styledFont = CTFontCreateWithFontDescriptor(styledDescriptor, fontSize, NULL);
        if (styledFont != nil) {
            CFRelease(font);
            font = styledFont;
        }
        CFRelease(styledDescriptor);
        CFRelease(descriptor);
    }

    NSMutableDictionary *mutableAttributes = [@{
        (__bridge id)kCTFontAttributeName: (__bridge id)font,
        (__bridge id)kCTForegroundColorAttributeName: (__bridge id)color,
    } mutableCopy];
    if (letterSpacing != 0.0) {
        mutableAttributes[(__bridge id)kCTKernAttributeName] = @(letterSpacing);
    }
    attributes = [mutableAttributes copy];
    [cache setObject:attributes forKey:key cost:128];
    CFRelease(font);
    CGColorRelease(color);
    return attributes;
}

static CTLineRef cmp_createNativeGraphicsTextLine(
    NSString *text,
    NSString *fontFamilyName,
    CGFloat fontSize,
    CGFloat fontWeight,
    NSInteger fontStyle,
    CGFloat letterSpacing,
    CGFloat red,
    CGFloat green,
    CGFloat blue,
    CGFloat alpha
) {
    CFTimeInterval start = CACurrentMediaTime();
    CFAttributedStringRef attributedText = CFAttributedStringCreate(
        kCFAllocatorDefault,
        (__bridge CFStringRef)text,
        (__bridge CFDictionaryRef)cmp_nativeGraphicsTextAttributes(
            fontFamilyName,
            fontSize,
            fontWeight,
            fontStyle,
            letterSpacing,
            red,
            green,
            blue,
            alpha
        )
    );
    CTLineRef line = CTLineCreateWithAttributedString(attributedText);

    CFRelease(attributedText);

    cmp_textLineCreateSeconds += CACurrentMediaTime() - start;
    return line;
}

static CTLineRef cmp_nativeGraphicsTextLine(
    NSString *text,
    NSString *fontFamilyName,
    CGFloat fontSize,
    CGFloat fontWeight,
    NSInteger fontStyle,
    CGFloat letterSpacing,
    CGFloat red,
    CGFloat green,
    CGFloat blue,
    CGFloat alpha
) {
    CFTimeInterval lookupStart = CACurrentMediaTime();
    static NSCache<CMPNativeGraphicsTextCacheKey *, id> *cache;
    static dispatch_once_t onceToken;
    dispatch_once(&onceToken, ^{
        cache = [[NSCache alloc] init];
        cache.countLimit = 1024;
        cache.totalCostLimit = 2 * 1024 * 1024;
    });

    NSString *resolvedFontFamilyName = cmp_nativeGraphicsResolvedFontFamilyName(fontFamilyName);
    CMPNativeGraphicsTextCacheKey *key = [[CMPNativeGraphicsTextCacheKey alloc] initWithText:text
                                                                              fontFamilyName:resolvedFontFamilyName
                                                                                    fontSize:fontSize
                                                                                  fontWeight:fontWeight
                                                                                    fontStyle:fontStyle
                                                                                letterSpacing:letterSpacing
                                                                                         red:red
                                                                                       green:green
                                                                                        blue:blue
                                                                                       alpha:alpha];
    cmp_textLineRequests++;
    id cachedLine = [cache objectForKey:key];
    if (cachedLine != nil) {
        cmp_textLineHits++;
        cmp_textLineLookupSeconds += CACurrentMediaTime() - lookupStart;
        return (__bridge CTLineRef)cachedLine;
    }
    cmp_textLineMisses++;

    CTLineRef line = cmp_createNativeGraphicsTextLine(
        text,
        resolvedFontFamilyName,
        fontSize,
        fontWeight,
        fontStyle,
        letterSpacing,
        red,
        green,
        blue,
        alpha
    );
    [cache setObject:(__bridge id)line forKey:key cost:(NSUInteger)(64 + text.length * 4)];
    CFRelease(line);
    CTLineRef cachedCreatedLine = (__bridge CTLineRef)[cache objectForKey:key];
    cmp_textLineLookupSeconds += CACurrentMediaTime() - lookupStart;
    return cachedCreatedLine;
}

static inline void cmp_drawNativeGraphicsLineMeasured(CTLineRef line, CGContextRef context) {
    CFTimeInterval start = CACurrentMediaTime();
    CTLineDraw(line, context);
    cmp_textCTLineDrawSeconds += CACurrentMediaTime() - start;
}

static inline CGFloat cmp_nativeGraphicsAlignedTextOffsetX(
    CTLineRef line,
    CGFloat width,
    CGFloat horizontalAlignment
) {
    if (line == nil || horizontalAlignment <= 0.0 || width <= 0.0) {
        return 0.0;
    }
    CGFloat lineWidth = (CGFloat)CTLineGetTypographicBounds(line, NULL, NULL, NULL);
    CGFloat extraWidth = width - lineWidth;
    if (extraWidth <= 0.0) {
        return 0.0;
    }
    return extraWidth * MIN(1.0, horizontalAlignment);
}

static inline CGFloat cmp_nativeGraphicsTextHorizontalScale(
    CTLineRef line,
    CGFloat width,
    BOOL fitTextToWidth
) {
    if (line == nil || !fitTextToWidth || width <= 0.0) {
        return 1.0;
    }
    CGFloat lineWidth = (CGFloat)CTLineGetTypographicBounds(line, NULL, NULL, NULL);
    if (lineWidth <= 0.0) {
        return 1.0;
    }
    CGFloat scale = width / lineWidth;
    if (!isfinite(scale) || scale <= 0.0) {
        return 1.0;
    }
    if (scale < 0.75 || scale > 1.35) {
        return 1.0;
    }
    return scale;
}

static inline CGFloat cmp_nativeGraphicsTextWidthScale(CGFloat contentWidth, CGFloat targetWidth) {
    if (contentWidth <= 0.0 || targetWidth <= 0.0) {
        return 1.0;
    }
    CGFloat scale = targetWidth / contentWidth;
    if (!isfinite(scale) || scale <= 0.0) {
        return 1.0;
    }
    if (scale < 0.75 || scale > 1.35) {
        return 1.0;
    }
    return scale;
}

static void cmp_logNativeGraphicsTextWidthIfNeeded(
    NSString *text,
    NSString *fontFamilyName,
    CGFloat fontWeight,
    NSInteger fontStyle,
    CGFloat letterSpacing,
    CGFloat fontSize,
    CGFloat width,
    CGFloat height,
    CGFloat baseline,
    CGFloat horizontalAlignment,
    CTLineRef line
) {
    if (!cmp_nativeGraphicsDiagnosticsEnabled() || text.length == 0 || line == nil) {
        return;
    }

    static NSUInteger loggedCount = 0;
    static NSMutableSet<NSString *> *loggedTextWidths;
    static dispatch_once_t onceToken;
    dispatch_once(&onceToken, ^{
        loggedTextWidths = [[NSMutableSet alloc] init];
    });

    NSString *resolvedFontFamilyName = cmp_nativeGraphicsResolvedFontFamilyName(fontFamilyName);
    CGFloat coreTextWidth = (CGFloat)CTLineGetTypographicBounds(line, NULL, NULL, NULL);
    CGFloat glyphWidth = -1.0;
    if (cmp_nativeGraphicsTextCanUseSimpleGlyphs(text, fontStyle, letterSpacing)) {
        NSDictionary *attributes = cmp_nativeGraphicsTextAttributes(
            resolvedFontFamilyName,
            fontSize,
            fontWeight,
            fontStyle,
            letterSpacing,
            0.0,
            0.0,
            0.0,
            1.0
        );
        CTFontRef font = (__bridge CTFontRef)attributes[(__bridge id)kCTFontAttributeName];
        if (font != nil) {
            CMPNativeGraphicsGlyphRun *run = cmp_nativeGraphicsGlyphRun(
                text,
                resolvedFontFamilyName,
                fontWeight,
                fontStyle,
                fontSize,
                font
            );
            if (run != nil) {
                glyphWidth = [run widthWithLetterSpacing:letterSpacing];
            }
        }
    }

    NSString *key = [NSString stringWithFormat:@"%@|%@|%.2f|%.2f|%.2f|%.2f",
                                               text,
                                               resolvedFontFamilyName,
                                               fontSize,
                                               width,
                                               coreTextWidth,
                                               glyphWidth];
    @synchronized (loggedTextWidths) {
        if (loggedCount >= 48 || [loggedTextWidths containsObject:key]) {
            return;
        }
        loggedCount++;
        [loggedTextWidths addObject:key];
    }

    CGFloat delta = width - coreTextWidth;
    CGFloat scale = coreTextWidth > 0.0 ? width / coreTextWidth : 1.0;
    NSLog(
        @"[native-render] textWidth text=%@ font=%@ size=%.2f weight=%.1f style=%ld letterSpacing=%.3f recorded=%.3f ct=%.3f glyph=%.3f delta=%.3f scale=%.4f height=%.3f baseline=%.3f align=%.2f",
        text,
        resolvedFontFamilyName,
        fontSize,
        fontWeight,
        (long)fontStyle,
        letterSpacing,
        width,
        coreTextWidth,
        glyphWidth,
        delta,
        scale,
        height,
        baseline,
        horizontalAlignment
    );
}

static inline void cmp_nativeGraphicsClipLineScaled(
    CTLineRef line,
    CGContextRef context,
    CGFloat x,
    CGFloat baselineY,
    CGFloat horizontalScale
) {
    if (horizontalScale == 1.0) {
        CGContextSetTextPosition(context, x, baselineY);
        CTLineDraw(line, context);
        return;
    }
    CGContextTranslateCTM(context, x, baselineY);
    CGContextScaleCTM(context, horizontalScale, 1.0);
    CGContextSetTextPosition(context, 0.0, 0.0);
    CTLineDraw(line, context);
    CGContextScaleCTM(context, 1.0 / horizontalScale, 1.0);
    CGContextTranslateCTM(context, -x, -baselineY);
}

static BOOL cmp_nativeGraphicsTextCanUseSimpleGlyphs(NSString *text, NSInteger fontStyle, CGFloat letterSpacing) {
    if (text.length == 0 || text.length > CMPNativeGraphicsSimpleGlyphMaxLength || fontStyle != 0 || !isfinite(letterSpacing)) {
        return NO;
    }

    for (NSUInteger index = 0; index < text.length; index++) {
        unichar character = [text characterAtIndex:index];
        BOOL isPrintableAscii = character >= 0x20 && character <= 0x7E;
        BOOL isCjkUnified = character >= 0x4E00 && character <= 0x9FFF;
        BOOL isCjkCompatibility = character >= 0xF900 && character <= 0xFAFF;
        BOOL isHiragana = character >= 0x3040 && character <= 0x309F;
        BOOL isKatakana = character >= 0x30A0 && character <= 0x30FF;
        BOOL isHangul = character >= 0xAC00 && character <= 0xD7AF;
        BOOL isCjkPunctuation = character >= 0x3000 && character <= 0x303F;
        BOOL isFullwidthAscii = character >= 0xFF01 && character <= 0xFF5E;
        if (
            !isPrintableAscii &&
            !isCjkUnified &&
            !isCjkCompatibility &&
            !isHiragana &&
            !isKatakana &&
            !isHangul &&
            !isCjkPunctuation &&
            !isFullwidthAscii
        ) {
            return NO;
        }
    }
    return YES;
}

static NSString *cmp_nativeGraphicsFallbackScriptBucketForCharacter(unichar character) {
    if (character >= 0xAC00 && character <= 0xD7AF) {
        return @"hangul";
    }
    if (
        (character >= 0x4E00 && character <= 0x9FFF) ||
        (character >= 0xF900 && character <= 0xFAFF) ||
        (character >= 0x3000 && character <= 0x303F) ||
        (character >= 0xFF01 && character <= 0xFF5E)
    ) {
        return @"cjk";
    }
    if (
        (character >= 0x3040 && character <= 0x309F) ||
        (character >= 0x30A0 && character <= 0x30FF)
    ) {
        return @"kana";
    }
    return @"default";
}

static NSString *cmp_nativeGraphicsFallbackScriptBucket(NSString *text) {
    BOOL hasHangul = NO;
    BOOL hasCjk = NO;
    BOOL hasKana = NO;
    for (NSUInteger index = 0; index < text.length; index++) {
        NSString *bucket = cmp_nativeGraphicsFallbackScriptBucketForCharacter([text characterAtIndex:index]);
        if ([bucket isEqualToString:@"hangul"]) {
            hasHangul = YES;
        } else if ([bucket isEqualToString:@"cjk"]) {
            hasCjk = YES;
        } else if ([bucket isEqualToString:@"kana"]) {
            hasKana = YES;
        }
    }
    if (hasHangul) {
        return @"hangul";
    }
    if (hasCjk) {
        return @"cjk";
    }
    if (hasKana) {
        return @"kana";
    }
    return @"default";
}

static NSArray<NSString *> *cmp_nativeGraphicsFallbackFontNames(NSString *scriptBucket) {
    if ([scriptBucket isEqualToString:@"hangul"]) {
        return @[
            @"AppleSDGothicNeo-Regular",
            @"AppleSDGothicNeo-SemiBold",
            @"AppleSDGothicNeo-Bold",
            @"HelveticaNeue"
        ];
    }
    if ([scriptBucket isEqualToString:@"cjk"]) {
        return @[
            @"PingFangSC-Regular",
            @"PingFangSC-Semibold",
            @"HiraginoSansGB-W3",
            @"HiraginoSansGB-W6",
            @"HelveticaNeue"
        ];
    }
    if ([scriptBucket isEqualToString:@"kana"]) {
        return @[
            @"HiraginoSans-W3",
            @"HiraginoSans-W6",
            @"PingFangSC-Regular",
            @"HelveticaNeue"
        ];
    }
    return @[ @"HelveticaNeue", @"Helvetica" ];
}

static CTFontRef cmp_nativeGraphicsCreateNamedFallbackFont(
    NSString *scriptBucket,
    CGFloat fontSize,
    const unichar *characters,
    CGGlyph *glyphs,
    NSUInteger length
) {
    NSArray<NSString *> *fontNames = cmp_nativeGraphicsFallbackFontNames(scriptBucket);
    for (NSString *fontName in fontNames) {
        CTFontRef candidate = CTFontCreateWithName((__bridge CFStringRef)fontName, fontSize, NULL);
        if (candidate != nil && CTFontGetGlyphsForCharacters(candidate, characters, glyphs, length)) {
            return candidate;
        }
        if (candidate != nil) {
            CFRelease(candidate);
        }
    }
    return nil;
}

static CTFontRef cmp_nativeGraphicsFallbackFont(
    NSString *text,
    NSString *fontFamilyName,
    CGFloat fontWeight,
    NSInteger fontStyle,
    CGFloat fontSize,
    CTFontRef baseFont,
    const unichar *characters,
    CGGlyph *glyphs,
    NSUInteger length
) {
    static NSCache<CMPNativeGraphicsGlyphRunCacheKey *, id> *cache;
    static dispatch_once_t onceToken;
    dispatch_once(&onceToken, ^{
        cache = [[NSCache alloc] init];
        cache.countLimit = 64;
        cache.totalCostLimit = 64 * 1024;
    });

    NSString *scriptBucket = cmp_nativeGraphicsFallbackScriptBucket(text);
    NSString *resolvedFontFamilyName = cmp_nativeGraphicsResolvedFontFamilyName(fontFamilyName);
    CMPNativeGraphicsGlyphRunCacheKey *key = [[CMPNativeGraphicsGlyphRunCacheKey alloc] initWithText:scriptBucket
                                                                                       fontFamilyName:resolvedFontFamilyName
                                                                                             fontSize:fontSize
                                                                                           fontWeight:fontWeight
                                                                                             fontStyle:fontStyle];
    cmp_textGlyphFallbackCacheRequests++;
    id cachedFont = [cache objectForKey:key];
    if (cachedFont != nil) {
        CTFontRef font = (__bridge CTFontRef)cachedFont;
        if (font != nil && CTFontGetGlyphsForCharacters(font, characters, glyphs, length)) {
            cmp_textGlyphFallbackCacheHits++;
            return (CTFontRef)CFRetain(font);
        }
    }
    cmp_textGlyphFallbackCacheMisses++;

    CFTimeInterval fallbackStart = CACurrentMediaTime();
    CTFontRef fallbackFont = cmp_nativeGraphicsCreateNamedFallbackFont(
        scriptBucket,
        fontSize,
        characters,
        glyphs,
        length
    );
    if (fallbackFont == nil || !CTFontGetGlyphsForCharacters(fallbackFont, characters, glyphs, length)) {
        if (fallbackFont != nil) {
            CFRelease(fallbackFont);
        }
        fallbackFont = CTFontCreateForString(baseFont, (__bridge CFStringRef)text, CFRangeMake(0, (CFIndex)length));
    }
    if (fallbackFont == nil || !CTFontGetGlyphsForCharacters(fallbackFont, characters, glyphs, length)) {
        if (fallbackFont != nil) {
            CFRelease(fallbackFont);
        }
        cmp_textGlyphFallbackCreateSeconds += CACurrentMediaTime() - fallbackStart;
        return nil;
    }
    cmp_textGlyphFallbackCreateSeconds += CACurrentMediaTime() - fallbackStart;

    [cache setObject:(__bridge id)fallbackFont forKey:key cost:256];
    return fallbackFont;
}

static CMPNativeGraphicsGlyphRun *cmp_nativeGraphicsGlyphRun(
    NSString *text,
    NSString *fontFamilyName,
    CGFloat fontWeight,
    NSInteger fontStyle,
    CGFloat fontSize,
    CTFontRef baseFont
) {
    CFTimeInterval lookupStart = CACurrentMediaTime();
    static NSCache<CMPNativeGraphicsGlyphRunCacheKey *, CMPNativeGraphicsGlyphRun *> *cache;
    static dispatch_once_t onceToken;
    dispatch_once(&onceToken, ^{
        cache = [[NSCache alloc] init];
        cache.countLimit = 1024;
        cache.totalCostLimit = 512 * 1024;
    });

    NSString *resolvedFontFamilyName = cmp_nativeGraphicsResolvedFontFamilyName(fontFamilyName);
    CMPNativeGraphicsGlyphRunCacheKey *key = [[CMPNativeGraphicsGlyphRunCacheKey alloc] initWithText:text
                                                                                       fontFamilyName:resolvedFontFamilyName
                                                                                             fontSize:fontSize
                                                                                           fontWeight:fontWeight
                                                                                             fontStyle:fontStyle];
    cmp_textGlyphRunRequests++;
    CMPNativeGraphicsGlyphRun *cachedRun = [cache objectForKey:key];
    if (cachedRun != nil) {
        cmp_textGlyphRunHits++;
        cmp_textGlyphRunLookupSeconds += CACurrentMediaTime() - lookupStart;
        return cachedRun;
    }
    cmp_textGlyphRunMisses++;
    cmp_textGlyphRunLookupSeconds += CACurrentMediaTime() - lookupStart;

    CFTimeInterval createStart = CACurrentMediaTime();
    NSUInteger length = text.length;
    if (length == 0 || length > CMPNativeGraphicsSimpleGlyphMaxLength) {
        cmp_textGlyphRunCreateSeconds += CACurrentMediaTime() - createStart;
        return nil;
    }
    unichar characters[CMPNativeGraphicsSimpleGlyphMaxLength];
    CGGlyph glyphs[CMPNativeGraphicsSimpleGlyphMaxLength];
    CGSize advances[CMPNativeGraphicsSimpleGlyphMaxLength];
    [text getCharacters:characters range:NSMakeRange(0, length)];

    CTFontRef drawFont = baseFont;
    CTFontRef fallbackFont = nil;
    if (!CTFontGetGlyphsForCharacters(drawFont, characters, glyphs, length)) {
        fallbackFont = cmp_nativeGraphicsFallbackFont(
            text,
            fontFamilyName,
            fontWeight,
            fontStyle,
            fontSize,
            baseFont,
            characters,
            glyphs,
            length
        );
        if (fallbackFont == nil) {
            cmp_textGlyphRunCreateSeconds += CACurrentMediaTime() - createStart;
            return nil;
        }
        drawFont = fallbackFont;
        cmp_textGlyphFallbackFontHits++;
    }
    CTFontGetAdvancesForGlyphs(drawFont, kCTFontOrientationHorizontal, glyphs, advances, length);

    CMPNativeGraphicsGlyphRun *run = [[CMPNativeGraphicsGlyphRun alloc] initWithFont:drawFont
                                                                              glyphs:glyphs
                                                                            advances:advances
                                                                              length:length];
    if (fallbackFont != nil) {
        CFRelease(fallbackFont);
    }
    if (run != nil) {
        [cache setObject:run forKey:key cost:(NSUInteger)(64 + length * (sizeof(CGGlyph) + sizeof(CGSize)))];
    }
    cmp_textGlyphRunCreateSeconds += CACurrentMediaTime() - createStart;
    return run;
}

static BOOL cmp_drawNativeGraphicsSimpleGlyphText(
    CGContextRef context,
    NSString *text,
    NSString *fontFamilyName,
    CGFloat fontWeight,
    NSInteger fontStyle,
    CGFloat letterSpacing,
    CGFloat fontSize,
    CGFloat red,
    CGFloat green,
    CGFloat blue,
    CGFloat alpha,
    CGFloat x,
    CGFloat baselineY,
    CGFloat targetWidth
) {
    cmp_textGlyphFastAttempts++;
    if (!cmp_nativeGraphicsGlyphFastPathEnabled()) {
        return NO;
    }
    CFTimeInterval canUseStart = CACurrentMediaTime();
    if (!cmp_nativeGraphicsTextCanUseSimpleGlyphs(text, fontStyle, letterSpacing)) {
        cmp_textGlyphCanUseSeconds += CACurrentMediaTime() - canUseStart;
        return NO;
    }
    cmp_textGlyphCanUseSeconds += CACurrentMediaTime() - canUseStart;

    CFTimeInterval attributesStart = CACurrentMediaTime();
    NSDictionary *attributes = cmp_nativeGraphicsTextAttributes(
        fontFamilyName,
        fontSize,
        fontWeight,
        fontStyle,
        letterSpacing,
        red,
        green,
        blue,
        alpha
    );
    cmp_textGlyphAttributeSeconds += CACurrentMediaTime() - attributesStart;
    CTFontRef font = (__bridge CTFontRef)attributes[(__bridge id)kCTFontAttributeName];
    CGColorRef color = (__bridge CGColorRef)attributes[(__bridge id)kCTForegroundColorAttributeName];
    if (font == nil || color == nil) {
        return NO;
    }

    CMPNativeGraphicsGlyphRun *run = cmp_nativeGraphicsGlyphRun(
        text,
        fontFamilyName,
        fontWeight,
        fontStyle,
        fontSize,
        font
    );
    if (run == nil) {
        return NO;
    }
    CGFloat horizontalScale = cmp_nativeGraphicsTextWidthScale([run widthWithLetterSpacing:letterSpacing], targetWidth);
    if (![run drawInContext:context
                      color:color
                          x:x
                  baselineY:baselineY
              letterSpacing:letterSpacing
            horizontalScale:horizontalScale]) {
        return NO;
    }
    cmp_textGlyphFastHits++;
    return YES;
}

void cmp_drawNativeGraphicsText(
    CGContextRef context,
    NSString *text,
    CGRect rect,
    CGFloat fontSize,
    CGFloat red,
    CGFloat green,
    CGFloat blue,
    CGFloat alpha
) {
    cmp_drawNativeGraphicsTextRaw(
        context,
        text,
        nil,
        400.0,
        0,
        0.0,
        rect.origin.x,
        rect.origin.y,
        rect.size.width,
        rect.size.height,
        fontSize,
        fontSize,
        0.0,
        red,
        green,
        blue,
        alpha
    );
}

void cmp_drawNativeGraphicsTextRaw(
    CGContextRef context,
    NSString *text,
    NSString *fontFamilyName,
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
) {
    CGRect rect = CGRectMake(x, y, width, height);
    if (context == nil || text.length == 0 || CGRectIsEmpty(rect) || fontSize <= 0) {
        return;
    }
    cmp_textRawDraws++;

    CFTimeInterval clipStart = CACurrentMediaTime();
    CGContextSaveGState(context);
    CGContextClipToRect(context, rect);
    CGContextTranslateCTM(context, rect.origin.x, rect.origin.y + rect.size.height);
    CGContextScaleCTM(context, 1.0, -1.0);
    cmp_textClipStateSeconds += CACurrentMediaTime() - clipStart;
    BOOL didDrawSimpleGlyphText = horizontalAlignment == 0.0 && cmp_drawNativeGraphicsSimpleGlyphText(
        context,
        text,
        fontFamilyName,
        fontWeight,
        fontStyle,
        letterSpacing,
        fontSize,
        red,
        green,
        blue,
        alpha,
        0.0,
        rect.size.height - baseline,
        rect.size.width
    );
    if (!didDrawSimpleGlyphText) {
        CTLineRef line = cmp_nativeGraphicsTextLine(
            text,
            fontFamilyName,
            fontSize,
            fontWeight,
            fontStyle,
            letterSpacing,
            red,
            green,
            blue,
            alpha
        );
        CGFloat alignedX = cmp_nativeGraphicsAlignedTextOffsetX(line, rect.size.width, horizontalAlignment);
        CGFloat horizontalScale = horizontalAlignment == 0.0 ?
            cmp_nativeGraphicsTextHorizontalScale(line, rect.size.width, YES) :
            1.0;
        cmp_nativeGraphicsClipLineScaled(line, context, alignedX, rect.size.height - baseline, horizontalScale);
        cmp_logNativeGraphicsTextWidthIfNeeded(
            text,
            fontFamilyName,
            fontWeight,
            fontStyle,
            letterSpacing,
            fontSize,
            rect.size.width,
            rect.size.height,
            baseline,
            horizontalAlignment,
            line
        );
    } else if (cmp_nativeGraphicsDiagnosticsEnabled()) {
        CTLineRef line = cmp_nativeGraphicsTextLine(
            text,
            fontFamilyName,
            fontSize,
            fontWeight,
            fontStyle,
            letterSpacing,
            red,
            green,
            blue,
            alpha
        );
        cmp_logNativeGraphicsTextWidthIfNeeded(
            text,
            fontFamilyName,
            fontWeight,
            fontStyle,
            letterSpacing,
            fontSize,
            rect.size.width,
            rect.size.height,
            baseline,
            horizontalAlignment,
            line
        );
    }
    clipStart = CACurrentMediaTime();
    CGContextRestoreGState(context);
    cmp_textClipStateSeconds += CACurrentMediaTime() - clipStart;
}

void cmp_clipNativeGraphicsTextRaw(
    CGContextRef context,
    NSString *text,
    NSString *fontFamilyName,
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
) {
    CGRect rect = CGRectMake(x, y, width, height);
    if (context == nil || text.length == 0 || CGRectIsEmpty(rect) || fontSize <= 0) {
        return;
    }

    CTLineRef line = cmp_nativeGraphicsTextLine(
        text,
        fontFamilyName,
        fontSize,
        fontWeight,
        fontStyle,
        letterSpacing,
        0.0,
        0.0,
        0.0,
        1.0
    );
    if (line == nil) {
        return;
    }

    CGContextClipToRect(context, rect);
    CGContextTranslateCTM(context, rect.origin.x, rect.origin.y + rect.size.height);
    CGContextScaleCTM(context, 1.0, -1.0);
    CGContextSetTextDrawingMode(context, kCGTextClip);
    CGFloat alignedX = fitTextToWidth ? 0.0 : cmp_nativeGraphicsAlignedTextOffsetX(line, rect.size.width, horizontalAlignment);
    CGFloat horizontalScale = cmp_nativeGraphicsTextHorizontalScale(line, rect.size.width, fitTextToWidth);
    cmp_nativeGraphicsClipLineScaled(line, context, alignedX, rect.size.height - baseline, horizontalScale);
    CGContextScaleCTM(context, 1.0, -1.0);
    CGContextTranslateCTM(context, -rect.origin.x, -(rect.origin.y + rect.size.height));
}

void cmp_drawNativeGraphicsTextBatch(
    CGContextRef context,
    NSArray<NSString *> *texts,
    NSArray<NSString *> *fontFamilyNames,
    const CGFloat *textStyles,
    const CGFloat *rects,
    const CGFloat *styles,
    NSUInteger count
) {
    if (context == nil || texts.count == 0 || textStyles == NULL || rects == NULL || styles == NULL || count == 0) {
        return;
    }
    cmp_textBatchDraws++;

    NSUInteger limit = MIN(count, texts.count);
    limit = MIN(limit, fontFamilyNames.count);
    CGContextSaveGState(context);
    CGContextScaleCTM(context, 1.0, -1.0);
    for (NSUInteger index = 0; index < limit; index++) {
        NSString *text = texts[index];
        NSString *fontFamilyName = fontFamilyNames[index];
        CGRect rect = CGRectMake(
            rects[index * 4],
            rects[index * 4 + 1],
            rects[index * 4 + 2],
            rects[index * 4 + 3]
        );
        CGFloat fontSize = styles[index * 6];
        if (text.length == 0 || CGRectIsEmpty(rect) || fontSize <= 0) {
            continue;
        }

        CGFloat baseline = styles[index * 6 + 1];
        CGFloat red = styles[index * 6 + 2];
        CGFloat green = styles[index * 6 + 3];
        CGFloat blue = styles[index * 6 + 4];
        CGFloat alpha = styles[index * 6 + 5];
        CGFloat fontWeight = textStyles[index * 3];
        NSInteger fontStyle = (NSInteger)textStyles[index * 3 + 1];
        CGFloat letterSpacing = textStyles[index * 3 + 2];
        CGRect textRect = CGRectMake(
            rect.origin.x,
            -rect.origin.y - rect.size.height,
            rect.size.width,
            rect.size.height
        );

        CFTimeInterval clipStart = CACurrentMediaTime();
        CGContextSaveGState(context);
        CGContextClipToRect(context, textRect);
        cmp_textClipStateSeconds += CACurrentMediaTime() - clipStart;
        if (!cmp_drawNativeGraphicsSimpleGlyphText(
            context,
            text,
            fontFamilyName,
            fontWeight,
            fontStyle,
            letterSpacing,
            fontSize,
            red,
            green,
            blue,
            alpha,
            textRect.origin.x,
            textRect.origin.y + rect.size.height - baseline,
            textRect.size.width
        )) {
            CTLineRef line = cmp_nativeGraphicsTextLine(
                text,
                fontFamilyName,
                fontSize,
                fontWeight,
                fontStyle,
                letterSpacing,
                red,
                green,
                blue,
                alpha
            );
            cmp_drawNativeGraphicsLineInFlippedContext(context, line, textRect, rect.size.height, baseline);
        }
        clipStart = CACurrentMediaTime();
        CGContextRestoreGState(context);
        cmp_textClipStateSeconds += CACurrentMediaTime() - clipStart;
    }
    CGContextRestoreGState(context);
}

void cmp_drawNativeGraphicsTextClippedBatch(
    CGContextRef context,
    NSArray<NSString *> *texts,
    NSArray<NSString *> *fontFamilyNames,
    const CGFloat *textStyles,
    const CGFloat *textRects,
    const CGFloat *clipRects,
    const CGFloat *styles,
    NSUInteger count
) {
    if (context == nil || texts.count == 0 || textStyles == NULL || textRects == NULL || clipRects == NULL || styles == NULL || count == 0) {
        return;
    }
    cmp_textClippedBatchDraws++;

    NSUInteger limit = MIN(count, texts.count);
    limit = MIN(limit, fontFamilyNames.count);
    CGContextSaveGState(context);
    CGContextScaleCTM(context, 1.0, -1.0);
    for (NSUInteger index = 0; index < limit; index++) {
        NSString *text = texts[index];
        NSString *fontFamilyName = fontFamilyNames[index];
        CGRect textRect = CGRectMake(
            textRects[index * 4],
            textRects[index * 4 + 1],
            textRects[index * 4 + 2],
            textRects[index * 4 + 3]
        );
        CGRect clipRect = CGRectMake(
            clipRects[index * 4],
            clipRects[index * 4 + 1],
            clipRects[index * 4 + 2],
            clipRects[index * 4 + 3]
        );
        CGFloat fontSize = styles[index * 6];
        if (text.length == 0 || CGRectIsEmpty(textRect) || CGRectIsEmpty(clipRect) || fontSize <= 0) {
            continue;
        }

        CGFloat baseline = styles[index * 6 + 1];
        CGFloat red = styles[index * 6 + 2];
        CGFloat green = styles[index * 6 + 3];
        CGFloat blue = styles[index * 6 + 4];
        CGFloat alpha = styles[index * 6 + 5];
        CGFloat fontWeight = textStyles[index * 3];
        NSInteger fontStyle = (NSInteger)textStyles[index * 3 + 1];
        CGFloat letterSpacing = textStyles[index * 3 + 2];
        CGRect flippedTextRect = CGRectMake(
            textRect.origin.x,
            -textRect.origin.y - textRect.size.height,
            textRect.size.width,
            textRect.size.height
        );
        CGRect flippedClipRect = CGRectMake(
            clipRect.origin.x,
            -clipRect.origin.y - clipRect.size.height,
            clipRect.size.width,
            clipRect.size.height
        );

        CFTimeInterval clipStart = CACurrentMediaTime();
        CGContextSaveGState(context);
        CGContextClipToRect(context, flippedClipRect);
        CGContextClipToRect(context, flippedTextRect);
        cmp_textClipStateSeconds += CACurrentMediaTime() - clipStart;
        if (!cmp_drawNativeGraphicsSimpleGlyphText(
            context,
            text,
            fontFamilyName,
            fontWeight,
            fontStyle,
            letterSpacing,
            fontSize,
            red,
            green,
            blue,
            alpha,
            flippedTextRect.origin.x,
            flippedTextRect.origin.y + textRect.size.height - baseline,
            flippedTextRect.size.width
        )) {
            CTLineRef line = cmp_nativeGraphicsTextLine(
                text,
                fontFamilyName,
                fontSize,
                fontWeight,
                fontStyle,
                letterSpacing,
                red,
                green,
                blue,
                alpha
            );
            cmp_drawNativeGraphicsLineInFlippedContext(context, line, flippedTextRect, textRect.size.height, baseline);
        }
        clipStart = CACurrentMediaTime();
        CGContextRestoreGState(context);
        cmp_textClipStateSeconds += CACurrentMediaTime() - clipStart;
    }
    CGContextRestoreGState(context);
}

enum {
    CMPNativeGraphicsTextSequenceSave = 1,
    CMPNativeGraphicsTextSequenceRestore = 2,
    CMPNativeGraphicsTextSequenceClipRect = 3,
    CMPNativeGraphicsTextSequenceText = 4,
    CMPNativeGraphicsTextSequenceRectStroke = 5,
};

static inline CGRect cmp_nativeGraphicsFlippedTextRect(CGRect rect) {
    return CGRectMake(
        rect.origin.x,
        -rect.origin.y - rect.size.height,
        rect.size.width,
        rect.size.height
    );
}

static inline BOOL cmp_nativeGraphicsClipBoundFitsInRect(CGRect clip, CGRect rect) {
    if (CGRectIsNull(clip) || CGRectIsInfinite(clip)) {
        return NO;
    }

    CGRect expandedRect = CGRectInset(rect, -0.5, -0.5);
    return CGRectContainsRect(expandedRect, clip);
}

static inline void cmp_drawNativeGraphicsLineInFlippedContext(
    CGContextRef context,
    CTLineRef line,
    CGRect flippedRect,
    CGFloat height,
    CGFloat baseline
) {
    CGFloat horizontalScale = cmp_nativeGraphicsTextHorizontalScale(line, flippedRect.size.width, YES);
    cmp_nativeGraphicsClipLineScaled(
        line,
        context,
        flippedRect.origin.x,
        flippedRect.origin.y + height - baseline,
        horizontalScale
    );
}

void cmp_drawNativeGraphicsTextSequence(
    CGContextRef context,
    NSArray<NSString *> *texts,
    NSArray<NSString *> *fontFamilyNames,
    const CGFloat *textStyles,
    const int *opCodes,
    const CGFloat *opData,
    NSUInteger opCount
) {
    if (context == nil || textStyles == NULL || opCodes == NULL || opData == NULL || opCount == 0) {
        return;
    }
    cmp_textSequenceDraws++;

    NSUInteger textIndex = 0;
    NSUInteger clipStackCapacity = opCount + 1;
    CGRect *clipStack = malloc(sizeof(CGRect) * clipStackCapacity);
    BOOL *clipKnownStack = malloc(sizeof(BOOL) * clipStackCapacity);
    BOOL tracksClip = clipStack != NULL && clipKnownStack != NULL;
    BOOL currentClipKnown = NO;
    CGRect currentClip = CGRectNull;
    NSUInteger clipStackDepth = 0;

    CGContextSaveGState(context);
    CGContextScaleCTM(context, 1.0, -1.0);
    for (NSUInteger index = 0; index < opCount; index++) {
        int opCode = opCodes[index];
        const CGFloat *data = opData + index * 12;
        switch (opCode) {
            case CMPNativeGraphicsTextSequenceSave:
                if (tracksClip && clipStackDepth < clipStackCapacity) {
                    clipStack[clipStackDepth] = currentClip;
                    clipKnownStack[clipStackDepth] = currentClipKnown;
                    clipStackDepth++;
                }
                CGContextSaveGState(context);
                break;
            case CMPNativeGraphicsTextSequenceRestore:
                if (tracksClip && clipStackDepth > 0) {
                    clipStackDepth--;
                    currentClip = clipStack[clipStackDepth];
                    currentClipKnown = clipKnownStack[clipStackDepth];
                }
                CGContextRestoreGState(context);
                break;
            case CMPNativeGraphicsTextSequenceClipRect: {
                CGRect rect = CGRectMake(data[0], data[1], data[2], data[3]);
                if (!CGRectIsEmpty(rect)) {
                    CGRect flippedRect = cmp_nativeGraphicsFlippedTextRect(rect);
                    if (tracksClip) {
                        currentClip = currentClipKnown ? CGRectIntersection(currentClip, flippedRect) : flippedRect;
                        currentClipKnown = !CGRectIsNull(currentClip);
                    }
                    CGContextClipToRect(context, flippedRect);
                }
                break;
            }
            case CMPNativeGraphicsTextSequenceText: {
                if (textIndex >= texts.count) {
                    break;
                }
                NSString *text = texts[textIndex++];
                NSString *fontFamilyName = textIndex <= fontFamilyNames.count ? fontFamilyNames[textIndex - 1] : nil;
                const CGFloat *textStyle = textStyles + (textIndex - 1) * 3;
                CGRect rect = CGRectMake(data[0], data[1], data[2], data[3]);
                CGFloat fontSize = data[4];
                CGFloat baseline = data[5];
                if (text.length == 0 || CGRectIsEmpty(rect) || fontSize <= 0) {
                    break;
                }
                CGRect flippedRect = cmp_nativeGraphicsFlippedTextRect(rect);

                if (tracksClip && currentClipKnown && cmp_nativeGraphicsClipBoundFitsInRect(currentClip, flippedRect)) {
                    if (!cmp_drawNativeGraphicsSimpleGlyphText(
                        context,
                        text,
                        fontFamilyName,
                        textStyle[0],
                        (NSInteger)textStyle[1],
                        textStyle[2],
                        fontSize,
                        data[6],
                        data[7],
                        data[8],
                        data[9],
                        flippedRect.origin.x,
                        flippedRect.origin.y + rect.size.height - baseline,
                        flippedRect.size.width
                    )) {
                        CTLineRef line = cmp_nativeGraphicsTextLine(
                            text,
                            fontFamilyName,
                            fontSize,
                            textStyle[0],
                            (NSInteger)textStyle[1],
                            textStyle[2],
                            data[6],
                            data[7],
                            data[8],
                            data[9]
                        );
                        cmp_drawNativeGraphicsLineInFlippedContext(context, line, flippedRect, rect.size.height, baseline);
                    }
                } else {
                    CGContextSaveGState(context);
                    CGContextClipToRect(context, flippedRect);
                    if (!cmp_drawNativeGraphicsSimpleGlyphText(
                        context,
                        text,
                        fontFamilyName,
                        textStyle[0],
                        (NSInteger)textStyle[1],
                        textStyle[2],
                        fontSize,
                        data[6],
                        data[7],
                        data[8],
                        data[9],
                        flippedRect.origin.x,
                        flippedRect.origin.y + rect.size.height - baseline,
                        flippedRect.size.width
                    )) {
                        CTLineRef line = cmp_nativeGraphicsTextLine(
                            text,
                            fontFamilyName,
                            fontSize,
                            textStyle[0],
                            (NSInteger)textStyle[1],
                            textStyle[2],
                            data[6],
                            data[7],
                            data[8],
                            data[9]
                        );
                        cmp_drawNativeGraphicsLineInFlippedContext(context, line, flippedRect, rect.size.height, baseline);
                    }
                    CGContextRestoreGState(context);
                }
                break;
            }
            case CMPNativeGraphicsTextSequenceRectStroke: {
                CGRect rect = CGRectMake(data[0], data[1], data[2], data[3]);
                CGFloat width = data[4];
                if (CGRectIsEmpty(rect) || width <= 0) {
                    break;
                }
                CGRect flippedRect = cmp_nativeGraphicsFlippedTextRect(rect);
                CGContextSetRGBStrokeColor(context, data[5], data[6], data[7], data[8]);
                CGContextSetLineWidth(context, width);
                CGContextStrokeRectWithWidth(context, flippedRect, width);
                break;
            }
            default:
                break;
        }
    }
    CGContextRestoreGState(context);
    if (clipStack != NULL) {
        free(clipStack);
    }
    if (clipKnownStack != NULL) {
        free(clipKnownStack);
    }
}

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
) {
    if (
        context == nil ||
        positions == NULL ||
        indices == NULL ||
        triangleOffsets == NULL ||
        triangleCount == 0 ||
        alpha <= 0.0
    ) {
        return;
    }

    CGContextSetRGBFillColor(context, red, green, blue, alpha);
    CGContextBeginPath(context);
    for (NSUInteger bucketIndex = 0; bucketIndex < triangleCount; bucketIndex++) {
        int index = triangleOffsets[bucketIndex];
        int offset0 = indices[index] * 2;
        int offset1 = indices[index + 1] * 2;
        int offset2 = indices[index + 2] * 2;
        CGContextMoveToPoint(context, positions[offset0], positions[offset0 + 1]);
        CGContextAddLineToPoint(context, positions[offset1], positions[offset1 + 1]);
        CGContextAddLineToPoint(context, positions[offset2], positions[offset2 + 1]);
        CGContextClosePath(context);
    }
    CGContextFillPath(context);
}

static inline int cmp_nativeGraphicsQuantizeComponent(int value, int bucketMax) {
    int quantized = (value * bucketMax + 127) / 255;
    if (quantized < 0) {
        return 0;
    }
    if (quantized > bucketMax) {
        return bucketMax;
    }
    return quantized;
}

static inline int cmp_nativeGraphicsVertexColorKey(
    int color0,
    int color1,
    int color2,
    CGFloat alpha,
    int colorBits
) {
    int bucketMax = (1 << colorBits) - 1;
    int a = (((color0 >> 24) & 0xff) + ((color1 >> 24) & 0xff) + ((color2 >> 24) & 0xff)) / 3;
    int r = (((color0 >> 16) & 0xff) + ((color1 >> 16) & 0xff) + ((color2 >> 16) & 0xff)) / 3;
    int g = (((color0 >> 8) & 0xff) + ((color1 >> 8) & 0xff) + ((color2 >> 8) & 0xff)) / 3;
    int b = ((color0 & 0xff) + (color1 & 0xff) + (color2 & 0xff)) / 3;
    int modulatedAlpha = (int)((CGFloat)a * alpha);
    if (modulatedAlpha < 0) {
        modulatedAlpha = 0;
    }
    if (modulatedAlpha > 255) {
        modulatedAlpha = 255;
    }
    return (cmp_nativeGraphicsQuantizeComponent(modulatedAlpha, bucketMax) << (colorBits * 3)) |
        (cmp_nativeGraphicsQuantizeComponent(r, bucketMax) << (colorBits * 2)) |
        (cmp_nativeGraphicsQuantizeComponent(g, bucketMax) << colorBits) |
        cmp_nativeGraphicsQuantizeComponent(b, bucketMax);
}

static inline CGFloat cmp_nativeGraphicsColorComponentFromKey(int key, int shift, int bucketMax) {
    return (CGFloat)((key >> shift) & bucketMax) / (CGFloat)bucketMax;
}

typedef struct {
    int key;
    int triangleOffset;
} CMPNativeGraphicsTriangleBucketEntry;

static int cmp_compareNativeGraphicsTriangleBucketEntry(const void *lhs, const void *rhs) {
    const CMPNativeGraphicsTriangleBucketEntry *left = (const CMPNativeGraphicsTriangleBucketEntry *)lhs;
    const CMPNativeGraphicsTriangleBucketEntry *right = (const CMPNativeGraphicsTriangleBucketEntry *)rhs;
    if (left->key < right->key) {
        return -1;
    }
    if (left->key > right->key) {
        return 1;
    }
    return 0;
}

static void cmp_drawNativeGraphicsTriangleRun(
    CGContextRef context,
    const float *positions,
    const short *indices,
    const CMPNativeGraphicsTriangleBucketEntry *entries,
    NSUInteger start,
    NSUInteger end,
    int colorBits
) {
    if (start >= end) {
        return;
    }

    int bucketMax = (1 << colorBits) - 1;
    int key = entries[start].key;
    CGFloat alpha = cmp_nativeGraphicsColorComponentFromKey(key, colorBits * 3, bucketMax);
    if (alpha <= 0.0) {
        return;
    }
    CGContextSetRGBFillColor(
        context,
        cmp_nativeGraphicsColorComponentFromKey(key, colorBits * 2, bucketMax),
        cmp_nativeGraphicsColorComponentFromKey(key, colorBits, bucketMax),
        cmp_nativeGraphicsColorComponentFromKey(key, 0, bucketMax),
        alpha
    );
    CGContextBeginPath(context);
    for (NSUInteger index = start; index < end; index++) {
        int triangleOffset = entries[index].triangleOffset;
        int offset0 = indices[triangleOffset] * 2;
        int offset1 = indices[triangleOffset + 1] * 2;
        int offset2 = indices[triangleOffset + 2] * 2;
        CGContextMoveToPoint(context, positions[offset0], positions[offset0 + 1]);
        CGContextAddLineToPoint(context, positions[offset1], positions[offset1 + 1]);
        CGContextAddLineToPoint(context, positions[offset2], positions[offset2 + 1]);
        CGContextClosePath(context);
    }
    CGContextFillPath(context);
}

static inline CGFloat cmp_nativeGraphicsColorAlpha(int color) {
    return (CGFloat)((color >> 24) & 0xff) / 255.0;
}

static inline CGFloat cmp_nativeGraphicsColorRed(int color) {
    return (CGFloat)((color >> 16) & 0xff) / 255.0;
}

static inline CGFloat cmp_nativeGraphicsColorGreen(int color) {
    return (CGFloat)((color >> 8) & 0xff) / 255.0;
}

static inline CGFloat cmp_nativeGraphicsColorBlue(int color) {
    return (CGFloat)(color & 0xff) / 255.0;
}

static inline int cmp_nativeGraphicsClampByte(CGFloat value) {
    int rounded = (int)lrint(value * 255.0);
    if (rounded < 0) {
        return 0;
    }
    if (rounded > 255) {
        return 255;
    }
    return rounded;
}

static inline void cmp_nativeGraphicsBlendSourceOver(uint8_t *pixel, CGFloat red, CGFloat green, CGFloat blue, CGFloat alpha) {
    if (alpha <= 0.0) {
        return;
    }
    CGFloat dstAlpha = (CGFloat)pixel[3] / 255.0;
    CGFloat outAlpha = alpha + dstAlpha * (1.0 - alpha);
    if (outAlpha <= 0.0) {
        pixel[0] = 0;
        pixel[1] = 0;
        pixel[2] = 0;
        pixel[3] = 0;
        return;
    }
    CGFloat dstRed = (CGFloat)pixel[0] / 255.0;
    CGFloat dstGreen = (CGFloat)pixel[1] / 255.0;
    CGFloat dstBlue = (CGFloat)pixel[2] / 255.0;
    pixel[0] = (uint8_t)cmp_nativeGraphicsClampByte((red * alpha + dstRed * dstAlpha * (1.0 - alpha)) / outAlpha);
    pixel[1] = (uint8_t)cmp_nativeGraphicsClampByte((green * alpha + dstGreen * dstAlpha * (1.0 - alpha)) / outAlpha);
    pixel[2] = (uint8_t)cmp_nativeGraphicsClampByte((blue * alpha + dstBlue * dstAlpha * (1.0 - alpha)) / outAlpha);
    pixel[3] = (uint8_t)cmp_nativeGraphicsClampByte(outAlpha);
}

static BOOL cmp_drawNativeGraphicsVerticesInterpolated(
    CGContextRef context,
    const float *positions,
    NSUInteger positionCount,
    const int *colors,
    NSUInteger colorCount,
    const short *indices,
    NSUInteger indexCount,
    CGFloat alpha
) {
    NSUInteger maxVertexIndex = positionCount / 2;
    CGFloat minX = CGFLOAT_MAX;
    CGFloat minY = CGFLOAT_MAX;
    CGFloat maxX = -CGFLOAT_MAX;
    CGFloat maxY = -CGFLOAT_MAX;
    for (NSUInteger index = 0; index < maxVertexIndex; index++) {
        CGFloat x = positions[index * 2];
        CGFloat y = positions[index * 2 + 1];
        if (!isfinite(x) || !isfinite(y)) {
            continue;
        }
        minX = MIN(minX, x);
        minY = MIN(minY, y);
        maxX = MAX(maxX, x);
        maxY = MAX(maxY, y);
    }
    if (minX == CGFLOAT_MAX || maxX <= minX || maxY <= minY) {
        return NO;
    }

    int bitmapLeft = (int)floor(minX);
    int bitmapTop = (int)floor(minY);
    int width = (int)ceil(maxX) - bitmapLeft;
    int height = (int)ceil(maxY) - bitmapTop;
    if (width <= 0 || height <= 0 || width > 4096 || height > 4096) {
        return NO;
    }

    const CGFloat epsilon = -0.0001;
    CGColorSpaceRef colorSpace = CGColorSpaceCreateDeviceRGB();
    if (colorSpace == NULL) {
        return NO;
    }

    static const int StripHeight = 32;
    BOOL didDraw = NO;
    for (int stripTop = 0; stripTop < height; stripTop += StripHeight) {
        int stripHeight = MIN(StripHeight, height - stripTop);
        size_t bytesPerRow = (size_t)width * 4;
        size_t byteCount = bytesPerRow * (size_t)stripHeight;
        uint8_t *pixels = calloc(byteCount, 1);
        if (pixels == NULL) {
            CGColorSpaceRelease(colorSpace);
            return didDraw;
        }

        for (NSUInteger triangleOffset = 0; triangleOffset + 2 < indexCount; triangleOffset += 3) {
            short vertex0 = indices[triangleOffset];
            short vertex1 = indices[triangleOffset + 1];
            short vertex2 = indices[triangleOffset + 2];
            if (
                vertex0 < 0 ||
                vertex1 < 0 ||
                vertex2 < 0 ||
                (NSUInteger)vertex0 >= colorCount ||
                (NSUInteger)vertex1 >= colorCount ||
                (NSUInteger)vertex2 >= colorCount ||
                (NSUInteger)vertex0 >= maxVertexIndex ||
                (NSUInteger)vertex1 >= maxVertexIndex ||
                (NSUInteger)vertex2 >= maxVertexIndex
            ) {
                continue;
            }

            CGFloat x0 = positions[vertex0 * 2];
            CGFloat y0 = positions[vertex0 * 2 + 1];
            CGFloat x1 = positions[vertex1 * 2];
            CGFloat y1 = positions[vertex1 * 2 + 1];
            CGFloat x2 = positions[vertex2 * 2];
            CGFloat y2 = positions[vertex2 * 2 + 1];
            CGFloat denominator = (y1 - y2) * (x0 - x2) + (x2 - x1) * (y0 - y2);
            if (fabs(denominator) < 0.0001) {
                continue;
            }

            int left = MAX(0, (int)floor(MIN(x0, MIN(x1, x2))) - bitmapLeft);
            int right = MIN(width - 1, (int)ceil(MAX(x0, MAX(x1, x2))) - bitmapLeft);
            int top = MAX(stripTop, (int)floor(MIN(y0, MIN(y1, y2))) - bitmapTop);
            int bottom = MIN(stripTop + stripHeight - 1, (int)ceil(MAX(y0, MAX(y1, y2))) - bitmapTop);
            if (left > right || top > bottom) {
                continue;
            }
            int color0 = colors[vertex0];
            int color1 = colors[vertex1];
            int color2 = colors[vertex2];
            for (int y = top; y <= bottom; y++) {
                CGFloat py = (CGFloat)(bitmapTop + y) + 0.5;
                for (int x = left; x <= right; x++) {
                    CGFloat px = (CGFloat)(bitmapLeft + x) + 0.5;
                    CGFloat w0 = ((y1 - y2) * (px - x2) + (x2 - x1) * (py - y2)) / denominator;
                    CGFloat w1 = ((y2 - y0) * (px - x2) + (x0 - x2) * (py - y2)) / denominator;
                    CGFloat w2 = 1.0 - w0 - w1;
                    if (w0 < epsilon || w1 < epsilon || w2 < epsilon) {
                        continue;
                    }
                    CGFloat sourceAlpha = (
                        w0 * cmp_nativeGraphicsColorAlpha(color0) +
                        w1 * cmp_nativeGraphicsColorAlpha(color1) +
                        w2 * cmp_nativeGraphicsColorAlpha(color2)
                    ) * alpha;
                    CGFloat sourceRed =
                        w0 * cmp_nativeGraphicsColorRed(color0) +
                        w1 * cmp_nativeGraphicsColorRed(color1) +
                        w2 * cmp_nativeGraphicsColorRed(color2);
                    CGFloat sourceGreen =
                        w0 * cmp_nativeGraphicsColorGreen(color0) +
                        w1 * cmp_nativeGraphicsColorGreen(color1) +
                        w2 * cmp_nativeGraphicsColorGreen(color2);
                    CGFloat sourceBlue =
                        w0 * cmp_nativeGraphicsColorBlue(color0) +
                        w1 * cmp_nativeGraphicsColorBlue(color1) +
                        w2 * cmp_nativeGraphicsColorBlue(color2);
                    cmp_nativeGraphicsBlendSourceOver(
                        pixels + (size_t)(y - stripTop) * bytesPerRow + (size_t)x * 4,
                        sourceRed,
                        sourceGreen,
                        sourceBlue,
                        sourceAlpha
                    );
                }
            }
        }

        CGContextRef bitmapContext = CGBitmapContextCreate(
            pixels,
            width,
            stripHeight,
            8,
            bytesPerRow,
            colorSpace,
            kCGImageAlphaPremultipliedLast | kCGBitmapByteOrder32Big
        );
        CGImageRef image = bitmapContext == NULL ? NULL : CGBitmapContextCreateImage(bitmapContext);
        if (image != NULL) {
            CGContextSaveGState(context);
            CGContextTranslateCTM(context, bitmapLeft, bitmapTop + stripTop + stripHeight);
            CGContextScaleCTM(context, 1.0, -1.0);
            CGContextDrawImage(context, CGRectMake(0.0, 0.0, width, stripHeight), image);
            CGContextRestoreGState(context);
            didDraw = YES;
        }
        if (image != NULL) {
            CGImageRelease(image);
        }
        if (bitmapContext != NULL) {
            CGContextRelease(bitmapContext);
        }
        free(pixels);
    }
    if (colorSpace != NULL) {
        CGColorSpaceRelease(colorSpace);
    }
    return didDraw;
}

void cmp_drawNativeGraphicsVertices(
    CGContextRef context,
    const float *positions,
    NSUInteger positionCount,
    const int *colors,
    NSUInteger colorCount,
    const short *indices,
    NSUInteger indexCount,
    CGFloat alpha
) {
    if (
        context == nil ||
        positions == NULL ||
        colors == NULL ||
        indices == NULL ||
        positionCount < 6 ||
        colorCount == 0 ||
        indexCount < 3 ||
        alpha <= 0.0
    ) {
        return;
    }

    if (cmp_drawNativeGraphicsVerticesInterpolated(
            context,
            positions,
            positionCount,
            colors,
            colorCount,
            indices,
            indexCount,
            alpha
        )) {
        return;
    }

    NSUInteger maxVertexIndex = positionCount / 2;
    NSUInteger maxTriangleCount = indexCount / 3;
    int colorBits = maxTriangleCount >= 2048 ? 4 : 5;
    CMPNativeGraphicsTriangleBucketEntry *entries = calloc(maxTriangleCount, sizeof(CMPNativeGraphicsTriangleBucketEntry));
    if (entries == NULL) {
        return;
    }

    NSUInteger entryCount = 0;
    for (NSUInteger triangleOffset = 0; triangleOffset + 2 < indexCount; triangleOffset += 3) {
        short vertex0 = indices[triangleOffset];
        short vertex1 = indices[triangleOffset + 1];
        short vertex2 = indices[triangleOffset + 2];
        if (
            vertex0 < 0 ||
            vertex1 < 0 ||
            vertex2 < 0 ||
            (NSUInteger)vertex0 >= colorCount ||
            (NSUInteger)vertex1 >= colorCount ||
            (NSUInteger)vertex2 >= colorCount ||
            (NSUInteger)vertex0 >= maxVertexIndex ||
            (NSUInteger)vertex1 >= maxVertexIndex ||
            (NSUInteger)vertex2 >= maxVertexIndex
        ) {
            continue;
        }
        entries[entryCount].key = cmp_nativeGraphicsVertexColorKey(
            colors[vertex0],
            colors[vertex1],
            colors[vertex2],
            alpha,
            colorBits
        );
        entries[entryCount].triangleOffset = (int)triangleOffset;
        entryCount += 1;
    }

    if (entryCount == 0) {
        free(entries);
        return;
    }

    qsort(entries, entryCount, sizeof(CMPNativeGraphicsTriangleBucketEntry), cmp_compareNativeGraphicsTriangleBucketEntry);
    CGContextSetShouldAntialias(context, false);
    NSUInteger runStart = 0;
    while (runStart < entryCount) {
        NSUInteger runEnd = runStart + 1;
        int key = entries[runStart].key;
        while (runEnd < entryCount && entries[runEnd].key == key) {
            runEnd += 1;
        }
        cmp_drawNativeGraphicsTriangleRun(context, positions, indices, entries, runStart, runEnd, colorBits);
        runStart = runEnd;
    }

    free(entries);
}

void cmp_logNativeGraphicsTextDiagnostics(void) {
    NSLog(
        @"[native-render] textCacheStats attr=%lu/%lu/%lu line=%lu/%lu/%lu draws=raw:%lu,batch:%lu,clipped:%lu,sequence:%lu glyphFast=%lu/%lu glyphRun=%lu/%lu/%lu fallbackFont=%lu fallbackCache=%lu/%lu/%lu timingsMs=lineLookup:%.3f,lineCreate:%.3f,ctDraw:%.3f,glyphDraw:%.3f,clipState:%.3f,glyphCanUse:%.3f,glyphAttr:%.3f,glyphRunLookup:%.3f,glyphRunCreate:%.3f,glyphFallbackCreate:%.3f",
        (unsigned long)cmp_textAttributeRequests,
        (unsigned long)cmp_textAttributeHits,
        (unsigned long)cmp_textAttributeMisses,
        (unsigned long)cmp_textLineRequests,
        (unsigned long)cmp_textLineHits,
        (unsigned long)cmp_textLineMisses,
        (unsigned long)cmp_textRawDraws,
        (unsigned long)cmp_textBatchDraws,
        (unsigned long)cmp_textClippedBatchDraws,
        (unsigned long)cmp_textSequenceDraws,
        (unsigned long)cmp_textGlyphFastHits,
        (unsigned long)cmp_textGlyphFastAttempts,
        (unsigned long)cmp_textGlyphRunRequests,
        (unsigned long)cmp_textGlyphRunHits,
        (unsigned long)cmp_textGlyphRunMisses,
        (unsigned long)cmp_textGlyphFallbackFontHits,
        (unsigned long)cmp_textGlyphFallbackCacheRequests,
        (unsigned long)cmp_textGlyphFallbackCacheHits,
        (unsigned long)cmp_textGlyphFallbackCacheMisses,
        cmp_textLineLookupSeconds * 1000.0,
        cmp_textLineCreateSeconds * 1000.0,
        cmp_textCTLineDrawSeconds * 1000.0,
        cmp_textGlyphDrawSeconds * 1000.0,
        cmp_textClipStateSeconds * 1000.0,
        cmp_textGlyphCanUseSeconds * 1000.0,
        cmp_textGlyphAttributeSeconds * 1000.0,
        cmp_textGlyphRunLookupSeconds * 1000.0,
        cmp_textGlyphRunCreateSeconds * 1000.0,
        cmp_textGlyphFallbackCreateSeconds * 1000.0
    );
}

void cmp_setNativeGraphicsLayerContents(CALayer *layer, CGImageRef image) {
    layer.contents = image == NULL ? nil : (__bridge id)image;
}
