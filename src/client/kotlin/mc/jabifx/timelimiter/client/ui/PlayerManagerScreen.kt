package mc.jabifx.timelimiter.client.ui

import io.wispforest.owo.ui.base.BaseOwoScreen
import io.wispforest.owo.ui.component.Components
import io.wispforest.owo.ui.component.LabelComponent
import io.wispforest.owo.ui.component.TextBoxComponent
import io.wispforest.owo.ui.component.CheckboxComponent
import io.wispforest.owo.ui.container.Containers
import io.wispforest.owo.ui.container.FlowLayout
import io.wispforest.owo.ui.core.*
import mc.jabifx.timelimiter.client.ClientPlayerDataStore
import mc.jabifx.timelimiter.client.TimelimiterClient
import mc.jabifx.timelimiter.network.RequestPlayersC2SPayload
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.MinecraftClient
import net.minecraft.client.network.ClientPlayerEntity
import net.minecraft.client.network.OtherClientPlayerEntity
import net.minecraft.text.Text
import java.util.*

class PlayerManagerScreen : BaseOwoScreen<FlowLayout>() {

    private val timerLabels = mutableMapOf<UUID, LabelComponent>()
    private var tickCounter = 0

    // 🎯 Estado de selección
    private var selectedPlayerUUID: UUID? = null
    private var selectedPlayerName: String = ""
    private var selectedPlayerTime: Int = 0
    private var selectedPlayerIsOnline: Boolean = false

    private lateinit var inputBox: TextBoxComponent

    // 🔍 Filtros para Online
    private var filterOnlinePaused = false
    private var filterOnlineZeroTime = false

    // 🔍 Filtros para Offline
    private var filterOfflinePaused = false
    private var filterOfflineZeroTime = false

    // Labels del panel lateral
    private lateinit var mainPlayerNameLabel: LabelComponent
    private lateinit var mainPlayerTimeLabel: LabelComponent
    private lateinit var mainPlayerModelContainer: FlowLayout

    // Contenedores de jugadores para refrescar
    private lateinit var onlinePlayersContainer: FlowLayout
    private lateinit var offlinePlayersContainer: FlowLayout

    // 🔑 Cache de jugadores dummy para evitar recrearlos constantemente
    private val dummyPlayersCache = mutableMapOf<UUID, OtherClientPlayerEntity>()

    override fun createAdapter(): OwoUIAdapter<FlowLayout> {
        return OwoUIAdapter.create(this, Containers::verticalFlow)
    }

    fun rebuildUI() {
        println("[DEBUG] Rebuilding UI with ${ClientPlayerDataStore.players.size} players")
        val root = this.uiAdapter.rootComponent
        root.clearChildren()
        timerLabels.clear()
        dummyPlayersCache.clear()
        this.build(root)
    }

    override fun tick() {
        super.tick()
        tickCounter++

        if (tickCounter >= 20) {
            tickCounter = 0
            updateTimers()
        }
    }

    private fun updateTimers() {
        if (!::mainPlayerTimeLabel.isInitialized) return

        ClientPlayerDataStore.players.forEach { (uuid, data) ->
            val isOnline = MinecraftClient.getInstance().networkHandler?.playerList?.any { it.profile.id == uuid } == true
            val shouldDecrement = !data.paused && isOnline

            timerLabels[uuid]?.let { label ->
                if (shouldDecrement) {
                    val newTime = maxOf(0, data.remainingSeconds - 1)
                    data.remainingSeconds = newTime
                    label.text(Text.literal(formatTime(newTime.toInt())))

                    if (uuid == selectedPlayerUUID) {
                        selectedPlayerTime = data.remainingSeconds.toInt()
                        selectedPlayerIsOnline = isOnline
                        val statusText = when {
                            !isOnline -> "${formatTime(data.remainingSeconds.toInt())} (OFFLINE)"
                            data.paused -> "${formatTime(data.remainingSeconds.toInt())} (PAUSED)"
                            else -> formatTime(data.remainingSeconds.toInt())
                        }
                        mainPlayerTimeLabel.text(Text.literal(statusText))
                    }

                } else {
                    label.text(Text.literal(formatTime(data.remainingSeconds.toInt())))

                    if (uuid == selectedPlayerUUID) {
                        selectedPlayerTime = data.remainingSeconds.toInt()
                        selectedPlayerIsOnline = isOnline
                        val statusText = when {
                            !isOnline -> "${formatTime(data.remainingSeconds.toInt())} (OFFLINE)"
                            data.paused -> "${formatTime(data.remainingSeconds.toInt())} (PAUSED)"
                            else -> formatTime(data.remainingSeconds.toInt())
                        }
                        mainPlayerTimeLabel.text(Text.literal(statusText))
                    }
                }
            }
        }
    }

    private fun getOrCreateDummyPlayer(uuid: UUID): OtherClientPlayerEntity? {
        val client = MinecraftClient.getInstance()
        val world = client.world ?: return null

        dummyPlayersCache[uuid]?.let { return it }

        val profile = client.networkHandler?.playerList
            ?.firstOrNull { it.profile.id == uuid }
            ?.profile ?: return null

        val dummy = OtherClientPlayerEntity(world, profile).apply {
            headYaw = 0f
            bodyYaw = 0f
            prevHeadYaw = 0f
            prevBodyYaw = 0f
            pitch = 0f
            prevPitch = 0f
            yaw = 180f
            prevYaw = 180f
        }

        dummyPlayersCache[uuid] = dummy
        return dummy
    }

    private fun selectPlayer(uuid: UUID, name: String, time: Int, isOnline: Boolean) {
        selectedPlayerUUID = uuid
        selectedPlayerName = name
        selectedPlayerTime = time
        selectedPlayerIsOnline = isOnline

        if (::mainPlayerNameLabel.isInitialized && ::mainPlayerTimeLabel.isInitialized) {
            mainPlayerNameLabel.text(Text.literal(name))
            val statusText = when {
                !isOnline -> "${formatTime(time)} (OFFLINE)"
                ClientPlayerDataStore.players[uuid]?.paused == true -> "${formatTime(time)} (PAUSED)"
                else -> formatTime(time)
            }
            mainPlayerTimeLabel.text(Text.literal(statusText))
        }

        if (::mainPlayerModelContainer.isInitialized) {
            mainPlayerModelContainer.clearChildren()

            val client = MinecraftClient.getInstance()
            val realPlayer = client.world?.getPlayerByUuid(uuid)
            val playerToRender = realPlayer ?: getOrCreateDummyPlayer(uuid)

            if (playerToRender != null) {
                mainPlayerModelContainer.child(
                    PlayerModelComponent(
                        client.entityRenderDispatcher.getRenderer(playerToRender),
                        200, 292,
                        true,
                        uuid
                    )
                )
            } else {
                mainPlayerModelContainer.child(
                    Components.label(Text.literal("?"))
                        .horizontalTextAlignment(HorizontalAlignment.CENTER)
                        .margins(Insets.of(0, 130, 0, 130))
                )
            }
        }

        println("[DEBUG] Jugador seleccionado: $name (${if(isOnline) "Online" else "Offline"})")
    }

    private fun createPlayerCard(playerId: UUID, playerName: String, remainingSeconds: Int): Component? {
        val client = MinecraftClient.getInstance()
        val networkHandler = client.networkHandler ?: return Containers.verticalFlow(Sizing.content(), Sizing.content())

        val timeLabel = Components.label(Text.literal(formatTime(remainingSeconds)))
            .shadow(true)
            .horizontalTextAlignment(HorizontalAlignment.CENTER)
            .margins(Insets.of(0, 0, 8, 0))

        val nameLabel = Components.label(Text.literal(playerName))
            .shadow(true)
            .horizontalTextAlignment(HorizontalAlignment.CENTER)
            .maxWidth(130)
            .margins(Insets.of(4, 3, 2, 0))

        timerLabels[playerId] = timeLabel as LabelComponent

        val realPlayer = client.world?.getPlayerByUuid(playerId)
        val playerToRender = realPlayer ?: getOrCreateDummyPlayer(playerId)

        val card = Containers.verticalFlow(Sizing.fixed(140), Sizing.content())
            .child(
                if (playerToRender != null) {
                    PlayerModelComponent(
                        client.entityRenderDispatcher.getRenderer(playerToRender),
                        100, 146,
                        false,
                        playerId
                    )
                } else {
                    Components.label(Text.literal("?"))
                        .horizontalTextAlignment(HorizontalAlignment.CENTER)
                        .margins(Insets.of(50, 50, 50, 50))
                }
            )
            .child(nameLabel)
            .child(timeLabel)
            .horizontalAlignment(HorizontalAlignment.CENTER)
            .surface(Surface.DARK_PANEL)
            .padding(Insets.of(8))
            .margins(Insets.of(4))
            .cursorStyle(CursorStyle.HAND)

        val isOnlineNow = client.networkHandler?.playerList?.any { it.profile.id == playerId } == true
        card.mouseDown().subscribe { _, _, _ ->
            selectPlayer(playerId, playerName, remainingSeconds.toInt(), isOnlineNow)
            true
        }

        return card
    }

    // 🔄 Función para refrescar la lista de jugadores online
    private fun refreshOnlinePlayers() {
        if (!::onlinePlayersContainer.isInitialized) return

        onlinePlayersContainer.clearChildren()

        val players = ClientPlayerDataStore.players
        val onlineNames = MinecraftClient.getInstance().networkHandler
            ?.playerList
            ?.map { it.profile.name }
            ?.toSet() ?: emptySet()

        var currentRow = Containers.horizontalFlow(Sizing.fill(100), Sizing.content()).gap(8)
        var cardsInRow = 0
        val maxCardsPerRow = 4

        players.forEach { (uuid, data) ->
            val nick = data.name.toString()
                .removePrefix("literal{")
                .removeSuffix("}")
                .trim()
            val time = data.remainingSeconds

            if (nick in onlineNames) {
                // Aplicar filtros
                if (filterOnlinePaused && !data.paused) return@forEach
                if (filterOnlineZeroTime && time != 0L) return@forEach

                if (cardsInRow >= maxCardsPerRow) {
                    onlinePlayersContainer.child(currentRow)
                    currentRow = Containers.horizontalFlow(Sizing.fill(100), Sizing.content()).gap(8)
                    cardsInRow = 0
                }

                currentRow.child(createPlayerCard(uuid, nick, time.toInt()))
                cardsInRow++
            }
        }

        if (cardsInRow > 0) onlinePlayersContainer.child(currentRow)
    }

    // 🔄 Función para refrescar la lista de jugadores offline
    private fun refreshOfflinePlayers() {
        if (!::offlinePlayersContainer.isInitialized) return

        offlinePlayersContainer.clearChildren()

        val players = ClientPlayerDataStore.players
        val onlineNames = MinecraftClient.getInstance().networkHandler
            ?.playerList
            ?.map { it.profile.name }
            ?.toSet() ?: emptySet()

        players.forEach { (uuid, data) ->
            val nick = data.name.toString()
                .removePrefix("literal{")
                .removeSuffix("}")
                .trim()
            val time = data.remainingSeconds

            if (nick !in onlineNames) {
                // Aplicar filtros - ahora chequea explícitamente data.paused
                if (filterOfflinePaused && !data.paused) return@forEach
                if (filterOfflineZeroTime && time != 0L) return@forEach

                val offlineTimeLabel = Components.label(Text.literal(formatTime(time.toInt()))).shadow(true)
                timerLabels[uuid] = offlineTimeLabel

                val offlineCard = Containers.horizontalFlow(Sizing.fill(100), Sizing.content())
                    .child(Components.label(Text.literal(nick)).shadow(true))
                    .child(offlineTimeLabel)
                    .gap(8)
                    .horizontalAlignment(HorizontalAlignment.CENTER)
                    .surface(Surface.DARK_PANEL)
                    .padding(Insets.of(6))
                    .margins(Insets.of(2))
                    .cursorStyle(CursorStyle.HAND)

                offlineCard.mouseDown().subscribe { _, _, _ ->
                    selectPlayer(uuid, nick, time.toInt(), false)
                    true
                }

                offlinePlayersContainer.child(offlineCard)
            }
        }
    }

    override fun build(root: FlowLayout) {
        val player: ClientPlayerEntity = MinecraftClient.getInstance().player ?: return
        val players = ClientPlayerDataStore.players
        println(players)

        root.surface(Surface.VANILLA_TRANSLUCENT)
        root.gap(10)

        // 🧭 NAVBAR SUPERIOR
        root.child(
            Containers.horizontalFlow(Sizing.fill(100), Sizing.content())
                .child(Components.button(Text.literal("\u23F8 PAUSE")) {
                    TimelimiterClient.sendCommand("pauseall", "")
                })
                .child(Components.button(Text.literal("\u25B6 RESUME")) {
                    TimelimiterClient.sendCommand("resumeall", "")
                })
                .child(Components.button(Text.literal("\uD83D\uDD04 RESET")) {
                    TimelimiterClient.sendCommand("resetall", "")
                })
                .child(Components.button(Text.literal("\uD83D\uDD04 UPDATE")) {
                    requestPlayers()
                })
                .child(Components.button(Text.literal("\uD83D\uDEAA SALIR")) {
                    MinecraftClient.getInstance().setScreen(null)
                })
                .gap(15)
                .horizontalAlignment(HorizontalAlignment.CENTER)
                .padding(Insets.of(15))
        )

        // 🧱 FILA PRINCIPAL
        root.child(
            Containers.horizontalFlow(Sizing.fill(100), Sizing.content())
                .gap(12)

                // --- COLUMNA IZQUIERDA
                .child(
                    Containers.verticalFlow(Sizing.content(), Sizing.content())
                        .child(
                            Containers.verticalFlow(Sizing.content(), Sizing.content())
                                .apply {
                                    if (selectedPlayerUUID == null) {
                                        selectedPlayerUUID = player.uuid
                                        selectedPlayerName = player.name.string
                                        selectedPlayerTime =
                                            (ClientPlayerDataStore.players[player.uuid]?.remainingSeconds ?: 0).toInt()
                                        selectedPlayerIsOnline = true
                                    }
                                }
                                .child(
                                    Containers.verticalFlow(Sizing.content(), Sizing.content())
                                        .child(
                                            PlayerModelComponent(
                                                MinecraftClient.getInstance().entityRenderDispatcher
                                                    .getRenderer(MinecraftClient.getInstance().player),
                                                200, 292,
                                                true,
                                                player.uuid
                                            )
                                        )
                                        .also { mainPlayerModelContainer = it }
                                )
                                .child(
                                    Containers.verticalFlow(Sizing.content(), Sizing.content())
                                        .child(
                                            Components.label(Text.literal(selectedPlayerName))
                                                .shadow(true)
                                                .horizontalTextAlignment(HorizontalAlignment.CENTER)
                                                .maxWidth(200)
                                                .margins(Insets.of(4, 0, 2, 0))
                                                .also { mainPlayerNameLabel = it as LabelComponent }
                                        )
                                        .child(
                                            Components.label(Text.literal(formatTime(selectedPlayerTime)))
                                                .shadow(true)
                                                .horizontalTextAlignment(HorizontalAlignment.CENTER)
                                                .maxWidth(200)
                                                .margins(Insets.of(2, 0, 4, 0))
                                                .also { mainPlayerTimeLabel = it as LabelComponent }
                                        )
                                )
                                .surface(Surface.DARK_PANEL)
                                .padding(Insets.of(10))
                                .margins(Insets.of(0, 5, 0, 0))
                        )
                        // ⚙️ Panel de control
                        .child(
                            Containers.verticalFlow(Sizing.fixed(220), Sizing.content())
                                .child(
                                    Containers.verticalFlow(Sizing.fill(100), Sizing.content())
                                        .child(
                                            Containers.horizontalFlow(Sizing.fill(100), Sizing.content())
                                                .child(
                                                    Components.button(Text.literal("\u23F8 PAUSE")) {
                                                        TimelimiterClient.sendCommand(
                                                            "pause",
                                                            selectedPlayerUUID.toString(),
                                                            selectedPlayerName
                                                        )
                                                    }.sizing(Sizing.fixed(75), Sizing.fixed(22))
                                                )
                                                .child(
                                                    Components.button(Text.literal("\u25B6 RESUME")) {
                                                        TimelimiterClient.sendCommand(
                                                            "resume",
                                                            selectedPlayerUUID.toString(),
                                                            selectedPlayerName
                                                        )
                                                    }.sizing(Sizing.fixed(75), Sizing.fixed(22))
                                                )
                                                .gap(2)
                                                .horizontalAlignment(HorizontalAlignment.CENTER)
                                        )
                                        .child(
                                            Containers.horizontalFlow(Sizing.fill(100), Sizing.content())
                                                .child(
                                                    Components.button(Text.literal("\uD83D\uDD04 RESET")) {
                                                        TimelimiterClient.sendCommand(
                                                            "reset",
                                                            selectedPlayerUUID.toString(),
                                                            selectedPlayerName
                                                        )
                                                    }.sizing(Sizing.fixed(75), Sizing.fixed(22))
                                                )
                                                .child(
                                                    Components.button(Text.literal("\u2699 SET")) {
                                                        val newTime = inputBox.text.trim()
                                                        TimelimiterClient.sendCommand(
                                                            "set",
                                                            selectedPlayerUUID.toString(),
                                                            newTime
                                                        )
                                                    }.sizing(Sizing.fixed(75), Sizing.fixed(22))
                                                )
                                                .gap(2)
                                                .horizontalAlignment(HorizontalAlignment.CENTER)
                                        )
                                        .gap(2)
                                        .horizontalAlignment(HorizontalAlignment.CENTER)
                                )
                                .child(
                                    Components.textBox(Sizing.fixed(170))
                                        .margins(Insets.of(2, 0, 8, 8))
                                        .also { inputBox = it as TextBoxComponent }
                                )
                                .horizontalAlignment(HorizontalAlignment.CENTER)
                                .surface(Surface.DARK_PANEL)
                                .padding(Insets.of(10))
                                .margins(Insets.of(8, 10, 0, 0))
                        )
                        .margins(Insets.of(0, 0, 10, 0))
                        .horizontalAlignment(HorizontalAlignment.CENTER)
                )

                // --- COLUMNA DERECHA
                .child(
                    Containers.horizontalFlow(Sizing.content(), Sizing.fixed(1300))
                        .gap(10)

                        // 🟢 Online players
                        .child(
                            Containers.verticalFlow(Sizing.fixed(500), Sizing.content())
                                .child(
                                    Containers.horizontalFlow(Sizing.fill(100), Sizing.content())
                                        .child(
                                            Components.label(Text.literal("Online Players"))
                                                .margins(Insets.of(0, 4, 0, 0))
                                        )
                                        .child(
                                            Components.checkbox(Text.literal("Paused"))
                                                .onChanged { checked ->
                                                    filterOnlinePaused = checked
                                                    refreshOnlinePlayers()
                                                }
                                                .margins(Insets.of(8, 4, 0, 0))
                                        )
                                        .child(
                                            Components.checkbox(Text.literal("Time=0"))
                                                .onChanged { checked ->
                                                    filterOnlineZeroTime = checked
                                                    refreshOnlinePlayers()
                                                }
                                                .margins(Insets.of(8, 4, 0, 0))
                                        )
                                        .gap(4)
                                        .horizontalAlignment(HorizontalAlignment.LEFT)
                                        .verticalAlignment(VerticalAlignment.CENTER)
                                )
                                .child(
                                    Containers.verticalScroll(
                                        Sizing.fixed(500),
                                        Sizing.fixed(1000),
                                        Containers.verticalFlow(Sizing.fill(100), Sizing.content())
                                            .also { onlinePlayersContainer = it }
                                            .padding(Insets.of(6))
                                    )
                                        .padding(Insets.of(4))
                                )
                        )

                        // 🔴 Offline players
                        .child(
                            Containers.verticalFlow(Sizing.fixed(200), Sizing.content())
                                .child(
                                    Containers.horizontalFlow(Sizing.fill(100), Sizing.content())
                                        .child(
                                            Components.label(Text.literal("Offline Players"))
                                                .margins(Insets.of(0, 4, 0, 0))
                                        )
                                        .child(
                                            Components.checkbox(Text.literal("Paused"))
                                                .onChanged { checked ->
                                                    filterOfflinePaused = checked
                                                    refreshOfflinePlayers()
                                                }
                                                .margins(Insets.of(8, 4, 0, 0))
                                        )
                                        .child(
                                            Components.checkbox(Text.literal("Time=0"))
                                                .onChanged { checked ->
                                                    filterOfflineZeroTime = checked
                                                    refreshOfflinePlayers()
                                                }
                                                .margins(Insets.of(8, 4, 0, 0))
                                        )
                                        .gap(4)
                                        .horizontalAlignment(HorizontalAlignment.LEFT)
                                        .verticalAlignment(VerticalAlignment.CENTER)
                                )
                                .child(
                                    Containers.verticalScroll(
                                        Sizing.fixed(200),
                                        Sizing.fixed(1000),
                                        Containers.verticalFlow(Sizing.fill(100), Sizing.content())
                                            .also { offlinePlayersContainer = it }
                                            .padding(Insets.of(6))
                                    )
                                        .surface(Surface.PANEL_INSET)
                                        .padding(Insets.of(4))
                                )
                        )
                )
        )

        // Cargar jugadores inicialmente
        refreshOnlinePlayers()
        refreshOfflinePlayers()
    }

    private fun formatTime(seconds: Int): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return String.format("%02d:%02d:%02d", h, m, s)
    }

    override fun init() {
        super.init()
        requestPlayers()
    }

    private fun requestPlayers() {
        ClientPlayNetworking.send(RequestPlayersC2SPayload())
    }

    override fun close() {
        val client = MinecraftClient.getInstance()
        dummyPlayersCache.clear()
        client.execute {
            client.setScreen(null)
        }
    }

    override fun shouldCloseOnEsc(): Boolean = true
}