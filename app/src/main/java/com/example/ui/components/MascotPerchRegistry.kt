package com.example.ui.components

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import java.util.concurrent.ConcurrentHashMap

@Stable
class MascotPerchRegistry {
    private val perches = ConcurrentHashMap<String, Rect>()

    fun register(id: String, rect: Rect) {
        if (rect.width >= 48f && rect.height >= 24f) {
            perches[id] = rect
        } else {
            perches.remove(id)
        }
    }

    fun unregister(id: String) {
        perches.remove(id)
    }

    fun clear() {
        perches.clear()
    }

    fun snapshotVisibleLedges(
        stageWidth: Float,
        stageHeight: Float,
        topSafePx: Float,
        bottomSafePx: Float
    ): List<Rect> {
        if (stageWidth <= 0f || stageHeight <= 0f) return emptyList()
        return perches.values.filter { rect ->
            rect.width >= 72f &&
                rect.right > 24f &&
                rect.left < stageWidth - 24f &&
                rect.top >= topSafePx &&
                rect.top <= bottomSafePx
        }.sortedBy { it.top }
    }
}

val LocalMascotPerchRegistry = staticCompositionLocalOf<MascotPerchRegistry?> { null }

fun Modifier.mascotPerchable(id: String): Modifier = composed {
    val registry = LocalMascotPerchRegistry.current
    if (registry == null) {
        this
    } else {
        DisposableEffect(registry, id) {
            onDispose { registry.unregister(id) }
        }
        this.onGloballyPositioned { coords ->
            if (coords.isAttached) {
                registry.register(id, coords.boundsInRoot())
            } else {
                registry.unregister(id)
            }
        }
    }
}
