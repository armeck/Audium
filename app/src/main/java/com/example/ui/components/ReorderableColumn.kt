package com.example.ui.components

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

/**
 * Audium's standard manual-sorting component.
 *
 * Preferred UX whenever manual reordering/sorting is required: long-press and
 * drag any row to reposition it, with haptic feedback on lift and each swap,
 * and persist the resulting order on drop.
 */
@Composable
fun <T, K : Any> ReorderableColumn(
    items: List<T>,
    itemKey: (T) -> K,
    onOrderChange: (List<T>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    verticalSpacing: Dp = 6.dp,
    content: @Composable (index: Int, item: T, isDragging: Boolean) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val rowSpacingPx = with(LocalDensity.current) { verticalSpacing.toPx() }
    val draggableList = remember { mutableStateListOf<T>() }
    val rowHeights = remember { mutableStateMapOf<K, Int>() }
    var draggingKey by remember { mutableStateOf<K?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(items, draggingKey) {
        if (draggingKey == null) {
            draggableList.clear()
            draggableList.addAll(items)
        }
    }

    val currentOnOrderChange by rememberUpdatedState(onOrderChange)
    val currentItemKey by rememberUpdatedState(itemKey)
    val displayedList = if (enabled && draggableList.isNotEmpty()) draggableList else items

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
    ) {
        displayedList.forEachIndexed { index, item ->
            val id = itemKey(item)
            key(id) {
                val isDragging = draggingKey == id
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 1f else 0f)
                        .onGloballyPositioned { coords ->
                            rowHeights[id] = coords.size.height
                        }
                        // Keep pointerInput before graphicsLayer so drag deltas stay in
                        // un-transformed layout coordinates and avoid jitter during translation.
                        .then(
                            if (enabled) {
                                Modifier.pointerInput(id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggingKey = id
                                            dragOffsetY = 0f
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetY += dragAmount.y
                                            val currentIdx = draggableList.indexOfFirst {
                                                currentItemKey(it) == id
                                            }
                                            if (currentIdx == -1) return@detectDragGesturesAfterLongPress

                                            val ownHeight = (rowHeights[id] ?: 120).toFloat()
                                            val stepThreshold = (ownHeight * 0.65f).coerceAtLeast(32f)

                                            if (dragOffsetY > stepThreshold && currentIdx < draggableList.lastIndex) {
                                                val nextId = currentItemKey(draggableList[currentIdx + 1])
                                                val nextStep = (rowHeights[nextId] ?: ownHeight.toInt()).toFloat() + rowSpacingPx
                                                val moved = draggableList.removeAt(currentIdx)
                                                draggableList.add(currentIdx + 1, moved)
                                                dragOffsetY -= nextStep
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            } else if (dragOffsetY < -stepThreshold && currentIdx > 0) {
                                                val prevId = currentItemKey(draggableList[currentIdx - 1])
                                                val prevStep = (rowHeights[prevId] ?: ownHeight.toInt()).toFloat() + rowSpacingPx
                                                val moved = draggableList.removeAt(currentIdx)
                                                draggableList.add(currentIdx - 1, moved)
                                                dragOffsetY += prevStep
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        },
                                        onDragEnd = {
                                            draggingKey = null
                                            dragOffsetY = 0f
                                            currentOnOrderChange(draggableList.toList())
                                        },
                                        onDragCancel = {
                                            draggingKey = null
                                            dragOffsetY = 0f
                                        },
                                    )
                                }
                            } else {
                                Modifier
                            },
                        )
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                            scaleX = if (isDragging) 1.02f else 1f
                            scaleY = if (isDragging) 1.02f else 1f
                        },
                ) {
                    content(index, item, isDragging)
                }
            }
        }
    }
}
