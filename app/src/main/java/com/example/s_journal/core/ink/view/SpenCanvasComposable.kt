package com.example.s_journal.core.ink.view

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.s_journal.core.ink.model.PageTemplate
import com.example.s_journal.core.ink.model.SpenTool
import com.example.s_journal.core.ink.model.Stroke

@Composable
fun SpenCanvasComposable(
    strokes: List<Stroke>,
    externalLoadVersion: Long,
    currentTool: SpenTool,
    currentColor: Int,
    currentStrokeWidth: Float,
    isDarkCanvas: Boolean,
    onStrokesChanged: (strokes: List<Stroke>, canUndo: Boolean, canRedo: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    pageTemplate: PageTemplate = PageTemplate.RULED,
    strictPalmRejection: Boolean = true,
    adaptDarkInk: Boolean = true,
    isReadOnly: Boolean = false,
    onActiveDrawingChanged: (Boolean) -> Unit = {},
    canvasViewRef: ((SpenCanvasView) -> Unit)? = null
) {
    val context = LocalContext.current
    val canvasView = remember {
        SpenCanvasView(context).apply {
            canvasViewRef?.invoke(this)
        }
    }

    LaunchedEffect(externalLoadVersion) {
        canvasView.setStrokes(strokes)
    }

    AndroidView(
        factory = {
            canvasView.apply {
                this.isDarkCanvas = isDarkCanvas
                this.adaptDarkInk = adaptDarkInk
                this.pageTemplate = pageTemplate
                this.strictPalmRejection = strictPalmRejection
                this.isReadOnly = isReadOnly
                onStrokesChangedListener = {
                    onStrokesChanged(strokeBuffer.strokes, strokeBuffer.canUndo, strokeBuffer.canRedo)
                }
                onActiveDrawingStateChanged = { isDrawing ->
                    onActiveDrawingChanged(isDrawing)
                }
            }
        },
        update = { view ->
            view.currentTool = currentTool
            view.currentColor = currentColor
            view.currentStrokeWidth = currentStrokeWidth
            view.isDarkCanvas = isDarkCanvas
            view.adaptDarkInk = adaptDarkInk
            view.pageTemplate = pageTemplate
            view.strictPalmRejection = strictPalmRejection
            view.isReadOnly = isReadOnly
        },
        modifier = modifier.fillMaxSize()
    )
}
