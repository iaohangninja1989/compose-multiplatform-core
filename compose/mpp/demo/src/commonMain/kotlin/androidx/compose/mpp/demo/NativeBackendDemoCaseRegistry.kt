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

package androidx.compose.mpp.demo

import androidx.compose.mpp.demo.components.AdaptiveExample
import androidx.compose.mpp.demo.components.LazyLayouts
import androidx.compose.mpp.demo.components.NestedScrollExample
import androidx.compose.mpp.demo.components.PagerExample
import androidx.compose.mpp.demo.components.PenInputExample
import androidx.compose.mpp.demo.components.PointerIconExample
import androidx.compose.mpp.demo.components.SelectionExample
import androidx.compose.mpp.demo.bug.BackspaceIssue
import androidx.compose.mpp.demo.bug.CodeViewerReproducer
import androidx.compose.mpp.demo.bug.DropdownMenuIssue
import androidx.compose.mpp.demo.bug.IOSDynamicKeyboardType
import androidx.compose.mpp.demo.bug.IOSSelectionContainerCrash
import androidx.compose.mpp.demo.bug.KeyboardIMEActionPopup
import androidx.compose.mpp.demo.bug.NoPressInteractionInOutlinedTextField
import androidx.compose.mpp.demo.bug.NoRecompositionInLazyGrid
import androidx.compose.mpp.demo.bug.RoundedCornerCrashOnJS
import androidx.compose.mpp.demo.bug.WebBaselineAlways0
import androidx.compose.mpp.demo.components.dialog.DialogWithTextField
import androidx.compose.mpp.demo.components.dialog.Dialogs
import androidx.compose.mpp.demo.components.material.AlertDialogExample
import androidx.compose.mpp.demo.components.material.DropdownMenuExample
import androidx.compose.mpp.demo.components.material3.AlertDialog3Example
import androidx.compose.mpp.demo.components.material3.BottomSheetScaffoldExample
import androidx.compose.mpp.demo.components.material3.DateTimePickerExample
import androidx.compose.mpp.demo.components.material3.DropdownMenu3Example
import androidx.compose.mpp.demo.components.material3.ListDetailPaneScaffoldExample
import androidx.compose.mpp.demo.components.material3.ModalBottomSheetExample
import androidx.compose.mpp.demo.components.material3.ModalNavigationDrawerExample
import androidx.compose.mpp.demo.components.material3.SearchBarExample
import androidx.compose.mpp.demo.components.material3.WindowSizeClassExample
import androidx.compose.mpp.demo.components.popup.FixedSizePopup
import androidx.compose.mpp.demo.components.popup.HalfScreenPopup
import androidx.compose.mpp.demo.components.popup.Popups
import androidx.compose.mpp.demo.components.text.FontFamilies
import androidx.compose.mpp.demo.components.text.FontRasterization
import androidx.compose.mpp.demo.components.text.LineHeightStyleDemo
import androidx.compose.mpp.demo.components.text.TextDirection
import androidx.compose.mpp.demo.components.text.TextOverflow
import androidx.compose.mpp.demo.components.text.VariableFonts
import androidx.compose.mpp.demo.graphics.Blending
import androidx.compose.mpp.demo.graphics.BrushAndShadows
import androidx.compose.mpp.demo.graphics.GraphicsLayerOutsets
import androidx.compose.mpp.demo.graphics.GraphicsLayerSettings
import androidx.compose.mpp.demo.graphics.MeshGradientDemo
import androidx.compose.mpp.demo.textfield.TextFields
import androidx.compose.mpp.demo.textfield.android.AndroidTextFieldSamples
import androidx.compose.mpp.demo.textfield.android.BasicTextFieldMinMaxDemo
import androidx.compose.mpp.demo.textfield.android.BrushDemo
import androidx.compose.mpp.demo.textfield.android.BrushGraphicalEmoji
import androidx.compose.mpp.demo.textfield.android.FullScreenTextFieldDemo
import androidx.compose.mpp.demo.textfield.android.MultiLineSpanBrush
import androidx.compose.mpp.demo.textfield.android.MultiParagraphBrush
import androidx.compose.mpp.demo.textfield.android.ShadowAndBrush
import androidx.compose.mpp.demo.textfield.android.SingleLineSpanBrush
import androidx.compose.mpp.demo.textfield.android.TextBrushDemo
import androidx.compose.mpp.demo.textfield.android.TextFieldCursorBlinkingDemo
import androidx.compose.mpp.demo.textfield.android.TextFieldsInDialogDemo
import androidx.compose.mpp.demo.textfield.android.TextFieldsInScrollableDemo
import androidx.compose.mpp.demo.textfield.android.TextStyleBrushSample
import androidx.compose.mpp.demo.textfield.android.TextStyleSample
import androidx.compose.mpp.demo.textfield.android.VisualTransformationDemo
import androidx.compose.runtime.Composable

data class NativeBackendDemoCase(
    val id: String,
    val label: String,
    val group: String,
    val content: @Composable () -> Unit,
)

val NativeBackendDemoCases = listOf(
    NativeBackendDemoCase(
        id = "DateTimePickers",
        label = "Date & Time Pickers",
        group = "material3",
        content = { DateTimePickerExample() },
    ),
    NativeBackendDemoCase(
        id = "AlertDialog2",
        label = "AlertDialog2",
        group = "material",
        content = { AlertDialogExample() },
    ),
    NativeBackendDemoCase(
        id = "DropdownMenu2",
        label = "DropdownMenu2",
        group = "material",
        content = { DropdownMenuExample() },
    ),
    NativeBackendDemoCase(
        id = "DropdownMenu3",
        label = "DropdownMenu3",
        group = "material3",
        content = { DropdownMenu3Example() },
    ),
    NativeBackendDemoCase(
        id = "SearchBar",
        label = "SearchBar",
        group = "material3",
        content = { SearchBarExample() },
    ),
    NativeBackendDemoCase(
        id = "BottomSheetScaffold",
        label = "BottomSheetScaffold",
        group = "material3",
        content = { BottomSheetScaffoldExample() },
    ),
    NativeBackendDemoCase(
        id = "AlertDialog3",
        label = "AlertDialog3",
        group = "material3",
        content = { AlertDialog3Example() },
    ),
    NativeBackendDemoCase(
        id = "ModalBottomSheet",
        label = "ModalBottomSheet",
        group = "material3",
        content = { ModalBottomSheetExample.Content(title = "ModalBottomSheet", navigate = {}, back = {}) },
    ),
    NativeBackendDemoCase(
        id = "ModalNavigationDrawer",
        label = "ModalNavigationDrawer",
        group = "material3",
        content = { ModalNavigationDrawerExample() },
    ),
    NativeBackendDemoCase(
        id = "WindowSizeClass",
        label = "WindowSizeClass",
        group = "material3",
        content = { WindowSizeClassExample() },
    ),
    NativeBackendDemoCase(
        id = "ListDetailPaneScaffold",
        label = "ListDetailPaneScaffold",
        group = "material3",
        content = { ListDetailPaneScaffoldExample() },
    ),
    NativeBackendDemoCase(
        id = "ApplicationLayouts",
        label = "ApplicationLayouts",
        group = "layout",
        content = { ApplicationLayouts(back = {}) },
    ),
    NativeBackendDemoCase(
        id = "TextFields",
        label = "TextFields",
        group = "components",
        content = { TextFields.Content(title = "TextFields", navigate = {}, back = {}) },
    ),
    NativeBackendDemoCase(
        id = "AndroidTextFieldSamples",
        label = "Android TextField samples",
        group = "components",
        content = {
            AndroidTextFieldSamples.Content(
                title = "Android TextField samples",
                navigate = {},
                back = {},
            )
        },
    ),
    NativeBackendDemoCase(
        id = "TextFieldFullScreen",
        label = "TextField FullScreen",
        group = "textfield-detail",
        content = { FullScreenTextFieldDemo() },
    ),
    NativeBackendDemoCase(
        id = "TextFieldCursorBlinking",
        label = "TextField Cursor Blinking",
        group = "textfield-detail",
        content = { TextFieldCursorBlinkingDemo() },
    ),
    NativeBackendDemoCase(
        id = "TextFieldsInDialog",
        label = "TextFields In Dialog",
        group = "textfield-detail",
        content = { TextFieldsInDialogDemo() },
    ),
    NativeBackendDemoCase(
        id = "TextFieldsInScrollable",
        label = "TextFields In Scrollable",
        group = "textfield-detail",
        content = { TextFieldsInScrollableDemo() },
    ),
    NativeBackendDemoCase(
        id = "TextFieldVisualTransformation",
        label = "TextField Visual Transformation",
        group = "textfield-detail",
        content = { VisualTransformationDemo() },
    ),
    NativeBackendDemoCase(
        id = "BasicTextFieldMinMaxLines",
        label = "BasicTextField MinMax Lines",
        group = "textfield-detail",
        content = { BasicTextFieldMinMaxDemo() },
    ),
    NativeBackendDemoCase(
        id = "TextStyleSample",
        label = "Text Style Sample",
        group = "textfield-detail",
        content = { TextStyleSample() },
    ),
    NativeBackendDemoCase(
        id = "TextStyleBrushSample",
        label = "Text Style Brush Sample",
        group = "textfield-detail",
        content = { TextStyleBrushSample() },
    ),
    NativeBackendDemoCase(
        id = "LazyLayouts",
        label = "LazyLayouts",
        group = "components",
        content = { LazyLayouts.Content(title = "LazyLayouts", navigate = {}, back = {}) },
    ),
    NativeBackendDemoCase(
        id = "NestedScroll",
        label = "NestedScroll",
        group = "components",
        content = { NestedScrollExample() },
    ),
    NativeBackendDemoCase(
        id = "Selection",
        label = "Selection",
        group = "components",
        content = { SelectionExample() },
    ),
    NativeBackendDemoCase(
        id = "Pager",
        label = "Pager",
        group = "components",
        content = { PagerExample() },
    ),
    NativeBackendDemoCase(
        id = "PenInput",
        label = "Pen Input",
        group = "components",
        content = { PenInputExample() },
    ),
    NativeBackendDemoCase(
        id = "Adaptive",
        label = "WindowAdaptiveInfo",
        group = "components",
        content = { AdaptiveExample() },
    ),
    NativeBackendDemoCase(
        id = "PointerIcon",
        label = "PointerIcon",
        group = "components",
        content = { PointerIconExample() },
    ),
    NativeBackendDemoCase(
        id = "Popups",
        label = "Popups",
        group = "components",
        content = { Popups.Content(title = "Popups", navigate = {}, back = {}) },
    ),
    NativeBackendDemoCase(
        id = "FixedSizePopup",
        label = "FixedSizePopup",
        group = "components",
        content = { FixedSizePopup.Content(title = "FixedSizePopup", navigate = {}, back = {}) },
    ),
    NativeBackendDemoCase(
        id = "HalfScreenPopup",
        label = "HalfScreenPopup",
        group = "components",
        content = { HalfScreenPopup.Content(title = "HalfScreenPopup", navigate = {}, back = {}) },
    ),
    NativeBackendDemoCase(
        id = "Dialogs",
        label = "Dialogs",
        group = "components",
        content = { Dialogs.Content(title = "Dialogs", navigate = {}, back = {}) },
    ),
    NativeBackendDemoCase(
        id = "DialogWithTextField",
        label = "DialogWithTextField",
        group = "components",
        content = {
            DialogWithTextField.Content(
                title = "DialogWithTextField",
                navigate = {},
                back = {},
            )
        },
    ),
    NativeBackendDemoCase(
        id = "ImageViewer",
        label = "ImageViewer",
        group = "graphics",
        content = { ImageViewer() },
    ),
    NativeBackendDemoCase(
        id = "FontFamilies",
        label = "FontFamilies",
        group = "text",
        content = { FontFamilies() },
    ),
    NativeBackendDemoCase(
        id = "VariableFonts",
        label = "VariableFonts",
        group = "text",
        content = { VariableFonts() },
    ),
    NativeBackendDemoCase(
        id = "FontRasterization",
        label = "FontRasterization",
        group = "text",
        content = { FontRasterization() },
    ),
    NativeBackendDemoCase(
        id = "LineHeightStyle",
        label = "LineHeightStyle",
        group = "text",
        content = { LineHeightStyleDemo() },
    ),
    NativeBackendDemoCase(
        id = "TextDirection",
        label = "TextDirection",
        group = "text",
        content = { TextDirection() },
    ),
    NativeBackendDemoCase(
        id = "TextOverflow",
        label = "TextOverflow",
        group = "text",
        content = { TextOverflow() },
    ),
    NativeBackendDemoCase(
        id = "TextBrush",
        label = "TextBrush",
        group = "text",
        content = { TextBrushDemo() },
    ),
    NativeBackendDemoCase(
        id = "BrushDemo",
        label = "Brush Demo",
        group = "text-brush",
        content = { BrushDemo() },
    ),
    NativeBackendDemoCase(
        id = "BrushGraphicalEmoji",
        label = "Brush Graphical Emoji",
        group = "text-brush",
        content = { BrushGraphicalEmoji() },
    ),
    NativeBackendDemoCase(
        id = "SingleLineSpanBrush",
        label = "Single Line Span Brush",
        group = "text-brush",
        content = { SingleLineSpanBrush() },
    ),
    NativeBackendDemoCase(
        id = "MultiLineSpanBrush",
        label = "Multi Line Span Brush",
        group = "text-brush",
        content = { MultiLineSpanBrush() },
    ),
    NativeBackendDemoCase(
        id = "MultiParagraphBrush",
        label = "Multi Paragraph Brush",
        group = "text-brush",
        content = { MultiParagraphBrush() },
    ),
    NativeBackendDemoCase(
        id = "ShadowAndBrush",
        label = "Shadow And Brush",
        group = "text-brush",
        content = { ShadowAndBrush() },
    ),
    NativeBackendDemoCase(
        id = "GraphicsLayerSettings",
        label = "GraphicsLayerSettings",
        group = "graphics",
        content = { GraphicsLayerSettings() },
    ),
    NativeBackendDemoCase(
        id = "GraphicsLayerOutsets",
        label = "GraphicsLayer Outsets",
        group = "graphics",
        content = { GraphicsLayerOutsets() },
    ),
    NativeBackendDemoCase(
        id = "BrushShadows",
        label = "Brush & Shadows",
        group = "graphics",
        content = { BrushAndShadows() },
    ),
    NativeBackendDemoCase(
        id = "Blending",
        label = "Blending",
        group = "graphics",
        content = { Blending() },
    ),
    NativeBackendDemoCase(
        id = "MeshGradient",
        label = "MeshGradient",
        group = "graphics",
        content = { MeshGradientDemo() },
    ),
    NativeBackendDemoCase(
        id = "BackspaceIssue",
        label = "BackspaceIssue",
        group = "bug",
        content = { BackspaceIssue.Content(title = "BackspaceIssue", navigate = {}, back = {}) },
    ),
    NativeBackendDemoCase(
        id = "CodeViewerReproducer",
        label = "CodeViewerReproducer",
        group = "bug",
        content = { CodeViewerReproducer.Content(title = "CodeViewerReproducer", navigate = {}, back = {}) },
    ),
    NativeBackendDemoCase(
        id = "DropdownMenuIssue",
        label = "DropdownMenuIssue",
        group = "bug",
        content = { DropdownMenuIssue.Content(title = "DropdownMenuIssue", navigate = {}, back = {}) },
    ),
    NativeBackendDemoCase(
        id = "IOSDynamicKeyboardType",
        label = "IOSDynamicKeyboardType",
        group = "bug",
        content = { IOSDynamicKeyboardType.Content(title = "IOSDynamicKeyboardType", navigate = {}, back = {}) },
    ),
    NativeBackendDemoCase(
        id = "IOSSelectionContainerCrash",
        label = "SelectionContainerCrash",
        group = "bug",
        content = { IOSSelectionContainerCrash.Content(title = "SelectionContainerCrash", navigate = {}, back = {}) },
    ),
    NativeBackendDemoCase(
        id = "KeyboardIMEActionPopup",
        label = "KeyboardIMEActionPopup",
        group = "bug",
        content = { KeyboardIMEActionPopup.Content(title = "KeyboardIMEActionPopup", navigate = {}, back = {}) },
    ),
    NativeBackendDemoCase(
        id = "NoPressInteractionOutlinedTextField",
        label = "No PressInteraction in OutlinedTextField",
        group = "bug",
        content = {
            NoPressInteractionInOutlinedTextField.Content(
                title = "No PressInteraction in OutlinedTextField",
                navigate = {},
                back = {},
            )
        },
    ),
    NativeBackendDemoCase(
        id = "NoRecompositionInLazyGrid",
        label = "No Recomposition in Lazy Grid",
        group = "bug",
        content = { NoRecompositionInLazyGrid.Content(title = "No Recomposition in Lazy Grid", navigate = {}, back = {}) },
    ),
    NativeBackendDemoCase(
        id = "RoundedCornerCrashOnJS",
        label = "RoundedCornerCrashOnJS",
        group = "bug",
        content = { RoundedCornerCrashOnJS.Content(title = "RoundedCornerCrashOnJS", navigate = {}, back = {}) },
    ),
    NativeBackendDemoCase(
        id = "WebBaselineAlways0",
        label = "Web Baseline always 0",
        group = "bug",
        content = { WebBaselineAlways0.Content(title = "Web Baseline always 0", navigate = {}, back = {}) },
    ),
)

fun nativeBackendDemoCaseById(caseId: String): NativeBackendDemoCase? =
    NativeBackendDemoCases.firstOrNull { it.id == caseId }
