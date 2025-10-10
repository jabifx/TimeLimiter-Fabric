package mc.jabifx.timelimiter.client.ui

import io.wispforest.owo.ui.base.BaseComponent
import io.wispforest.owo.ui.core.OwoUIDrawContext
import io.wispforest.owo.ui.core.Sizing
import net.minecraft.client.MinecraftClient
import net.minecraft.client.render.entity.EntityRenderer
import net.minecraft.entity.player.PlayerEntity
import net.minecraft.util.math.RotationAxis
import org.lwjgl.glfw.GLFW
import java.util.*

internal class PlayerModelComponent(
    private val renderer: EntityRenderer<in PlayerEntity?>,
    private val sizeX: Int,
    private val sizeY: Int,
    private val drag: Boolean,
    private val playerUUID: UUID? = null
) :
    BaseComponent() {

    companion object {
        private var rotation = 0f
        private var lastMouseX = 0.0
    }

    init {
        this.sizing(Sizing.fixed(sizeX), Sizing.fixed(sizeY))
    }

    override fun draw(context: OwoUIDrawContext, mouseX: Int, mouseY: Int, partialTicks: Float, delta: Float) {
        val client = MinecraftClient.getInstance()

        // intentar obtener el jugador real
        val player = if (playerUUID != null) {
            client.world?.getPlayerByUuid(playerUUID)
        } else {
            client.player
        }

        // si no hay jugador válido → dibujar "?"
        if (player == null || player.isRemoved) {
            val textRenderer = client.textRenderer
            val matrices = context.matrices

            matrices.push()
            val text = "?"
            val textWidth = textRenderer.getWidth(text)
            val textX = (x + width / 2f - textWidth / 2f)
            val textY = (y + height / 2f - 4f)

            context.drawText(textRenderer, text, textX.toInt(), textY.toInt(), 0xFFFFFF, true)
            matrices.pop()
            return
        }

        val window = client.window.handle
        val isMouseButtonDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS
        val isHovered = mouseX >= this.x && mouseX <= this.x + this.width &&
                mouseY >= this.y && mouseY <= this.y + this.height

        val dragging = drag && isMouseButtonDown && isHovered

        if (dragging) {
            val deltaX = mouseX - lastMouseX
            rotation += (deltaX * 2f).toFloat()
            lastMouseX = mouseX.toDouble()
        } else lastMouseX = mouseX.toDouble()

        val posX = this.x + sizeX / 2f
        val posY = (this.y + sizeY - 20).toFloat()

        val matrices = context.matrices
        matrices.push()

        matrices.translate(posX.toDouble(), posY.toDouble(), 50.0)
        val scale = sizeY / 2.5f
        matrices.scale(scale, -scale, scale)
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f + rotation))

        val vertexConsumers = context.vertexConsumers ?: client.bufferBuilders.entityVertexConsumers
        renderer.render(player, 0f, 0f, matrices, vertexConsumers, 15728880)

        matrices.pop()
        context.draw()
    }

}