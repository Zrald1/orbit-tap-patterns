package com.pico.spatial.ui.foundation.content

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.Dp
import com.pico.spatial.core.ecs.Entity
import kotlin.math.min

class PanelSize(val width: Dp, val height: Dp)

fun panelSize(width: Dp, height: Dp): PanelSize = PanelSize(width, height)

class SceneContent {
    fun addEntity(entity: Entity) = Unit
}

class SceneAttachments {
    fun entity(id: String): Entity? = null
}

class AndroidAttachmentScope {
    @Composable
    fun AttachmentPanel(
        id: String,
        size: PanelSize,
        alignment: Any,
        content: @Composable () -> Unit,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthScale = maxWidth / size.width
            val heightScale = maxHeight / size.height
            val fitScale = min(widthScale, heightScale)
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .requiredSize(size.width, size.height)
                    .scale(fitScale),
            ) {
                content()
            }
        }
    }
}

@Composable
fun SpatialView(
    attachments: @Composable AndroidAttachmentScope.() -> Unit,
    initial: (SceneContent, SceneAttachments) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        AndroidAttachmentScope().attachments()
    }
}
