package com.pico.spatial.core.ecs

import com.pico.spatial.core.math.Vector3

class AttachmentPanelComponent {
    enum class Alignment {
        CENTER,
    }
}

class TransformComponent {
    fun setPosition(position: Vector3) = Unit

    fun setScaleVector(scale: Vector3) = Unit
}

class ComponentStore {
    operator fun get(type: Class<TransformComponent>): TransformComponent? = TransformComponent()
}

class Entity {
    val components = ComponentStore()

    fun addChild(child: Entity) = Unit

    fun destroy() = Unit

    companion object {
        suspend fun loadSuspend(uri: String): Entity = Entity()
    }
}
