package com.omnichat.app.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidatePlacement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Tactile iOS-inspired spring press feedback (`scale` on press down, bouncy release)
 * implemented as a zero-allocation [Modifier.Node] with GPU layer placement, zero idle coroutines,
 * automatic [LocalReducedMotion] compliance, and optional Accessibility semantics.
 */
fun Modifier.springClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    role: Role? = null,
    contentDescription: String? = null,
    onClick: () -> Unit
): Modifier = this
    .then(
        if (role != null || contentDescription != null) {
            Modifier.semantics {
                role?.let { this.role = it }
                contentDescription?.let { this.contentDescription = it }
            }
        } else {
            Modifier
        }
    )
    .then(
        if (enabled) SpringScaleElement(pressedScale) else Modifier
    )
    .clickable(
        interactionSource = null,
        indication = null,
        enabled = enabled,
        onClick = onClick
    )

private data class SpringScaleElement(
    val pressedScale: Float
) : ModifierNodeElement<SpringScaleNode>() {
    override fun create(): SpringScaleNode = SpringScaleNode(pressedScale)

    override fun update(node: SpringScaleNode) {
        node.pressedScale = pressedScale
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "springScale"
        properties["pressedScale"] = pressedScale
    }
}

private class SpringScaleNode(
    var pressedScale: Float
) : Modifier.Node(), PointerInputModifierNode, LayoutModifierNode, CompositionLocalConsumerModifierNode {

    private var scaleAnim: Animatable<Float, *>? = null
    private var animJob: Job? = null
    private var isPressed = false

    private val springSpec = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            val s = scaleAnim?.value ?: 1f
            if (s == 1f) {
                placeable.place(0, 0)
            } else {
                placeable.placeWithLayer(0, 0) {
                    scaleX = s
                    scaleY = s
                }
            }
        }
    }

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize
    ) {
        if (pass != PointerEventPass.Main) return
        if (runCatching { currentValueOf(LocalReducedMotion) }.getOrDefault(false)) return
        val anyPressed = pointerEvent.changes.any { it.pressed }
        if (anyPressed && !isPressed) {
            isPressed = true
            animateToScale(pressedScale)
        } else if (!anyPressed && isPressed) {
            isPressed = false
            animateToScale(1f)
        }
    }

    override fun onCancelPointerInput() {
        if (isPressed) {
            isPressed = false
            animateToScale(1f)
        }
    }

    override fun onDetach() {
        animJob?.cancel()
        animJob = null
        isPressed = false
        super.onDetach()
    }

    private fun animateToScale(target: Float) {
        if (!isAttached) return
        val anim = scaleAnim ?: Animatable(1f).also { scaleAnim = it }
        animJob?.cancel()
        animJob = coroutineScope.launch {
            anim.animateTo(target, springSpec) {
                if (isAttached) invalidatePlacement()
            }
            if (target == 1f && anim.value == 1f && isAttached) {
                invalidatePlacement()
            }
        }
    }
}
