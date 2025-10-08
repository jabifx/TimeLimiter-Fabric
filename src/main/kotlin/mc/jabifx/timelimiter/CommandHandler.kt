package mc.jabifx.timelimiter

import com.mojang.brigadier.arguments.IntegerArgumentType
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.minecraft.command.argument.EntityArgumentType
import net.minecraft.server.command.CommandManager
import net.minecraft.text.Text

object CommandHandler {

    fun register() {
        CommandRegistrationCallback.EVENT.register { dispatcher, _, _ ->
            val prefix = ConfigManager.config.commandPrefix

            val root = CommandManager.literal(prefix)
                // /tl
                .executes { ctx ->
                    val msg = Formatter.formatTimeMessage()
                    ctx.source.sendFeedback({ Text.of(msg) }, false)
                    1
                }

                // /tl check <player>
                .then(
                    CommandManager.literal("check")
                        .then(
                            CommandManager.argument("player", EntityArgumentType.player())
                                .executes { ctx ->
                                    val player = EntityArgumentType.getPlayer(ctx, "player")
                                    val data = PlayerDataManager.get(player.uuid)

                                    if (data != null) {
                                        val msg = Formatter.formatCheckMessage(
                                            player.name.string,
                                            data.remainingSeconds
                                        )
                                        ctx.source.sendFeedback({ Text.of(msg) }, false)
                                    }
                                    else {
                                        ctx.source.sendFeedback({ Text.of("§cNo se encontró información del jugador.") }, false)
                                    }
                                    1
                                }
                        )
                )


                // /tl info HACER GUI AQUI
                .then(
                    CommandManager.literal("admin")
                        .executes { ctx ->
                            // 👉 Mostrar información general del mod (config actual, reset, timezone, etc)
                            ctx.source.sendFeedback({ Text.of("§aInfo del TimeLimiter...") }, false)
                            1
                        }
                )

                // /tl reset <player>
                .then(
                    CommandManager.literal("reset")
                        .then(
                            CommandManager.argument("player", EntityArgumentType.player())
                                .executes { ctx ->
                                    val player = EntityArgumentType.getPlayer(ctx, "player")
                                    PlayerDataManager.resetPlayer(player.uuid)
                                    val msg = Formatter.formatResetPlayerMessage(player.name.string)
                                    ctx.source.sendFeedback({ Text.of(msg) }, false)
                                    1
                                }
                        )
                        .executes { ctx ->
                            PlayerDataManager.resetAll()
                            val msg = Formatter.formatResetAllMessage()
                            ctx.source.sendFeedback({ Text.of(msg) }, false)
                            1
                        }
                )

                .then(
                    CommandManager.literal("pause")
                        .then(
                            CommandManager.argument("player", EntityArgumentType.player())
                                .executes { ctx ->
                                    val player = EntityArgumentType.getPlayer(ctx, "player")
                                    val uuid = player.uuid

                                    PlayerDataManager.pause(uuid)

                                    val msg = ConfigManager.config.pauseMessage
                                        .replace("%PLAYER%", player.name.string)

                                    ctx.source.sendFeedback({ Text.of(msg) }, false)
                                    1
                                }
                        )
                )
                .then(
                    CommandManager.literal("pauseall")
                        .executes { ctx ->
                            PlayerDataManager.pauseAll()

                            val msg = ConfigManager.config.pauseAllMessage
                            ctx.source.sendFeedback({ Text.of(msg) }, false)
                            1
                        }
                )

                .then(
                    CommandManager.literal("resume")
                        .then(
                            CommandManager.argument("player", EntityArgumentType.player())
                                .executes { ctx ->
                                    val player = EntityArgumentType.getPlayer(ctx, "player")
                                    val uuid = player.uuid

                                    PlayerDataManager.resume(uuid)

                                    val msg = ConfigManager.config.resumeMessage
                                        .replace("%PLAYER%", player.name.string)

                                    ctx.source.sendFeedback({ Text.of(msg) }, false)
                                    1
                                }
                        )
                )

                .then(
                    CommandManager.literal("resumeall")
                        .executes { ctx ->
                            PlayerDataManager.resumeAll()

                            val msg = ConfigManager.config.resumeAllMessage
                            ctx.source.sendFeedback({ Text.of(msg) }, false)
                            1
                        }
                )

                // /tl addtime <player> <integer>
                .then(
                    CommandManager.literal("addtime")
                        .then(
                            CommandManager.argument("player", EntityArgumentType.player())
                                .then(
                                    CommandManager.argument("amount", IntegerArgumentType.integer(1))
                                        .executes { ctx ->
                                            val player = EntityArgumentType.getPlayer(ctx, "player")
                                            val amount = IntegerArgumentType.getInteger(ctx, "amount")

                                            PlayerDataManager.addTime(player.uuid, amount.toLong())

                                            ctx.source.sendFeedback(
                                                { Text.of(Formatter.format(
                                                    ConfigManager.config.addTimeMessage,
                                                    playerName = player.name.string,
                                                    amount = amount.toLong()
                                                )) },
                                                false
                                            )
                                            1
                                        }
                                )
                        )
                )

                // /tl rmtime <player> <integer>
                .then(
                    CommandManager.literal("rmtime")
                        .then(
                            CommandManager.argument("player", EntityArgumentType.player())
                                .then(
                                    CommandManager.argument("amount", IntegerArgumentType.integer(1))
                                        .executes { ctx ->
                                            val player = EntityArgumentType.getPlayer(ctx, "player")
                                            val amount = IntegerArgumentType.getInteger(ctx, "amount")

                                            PlayerDataManager.removeTime(player.uuid, amount.toLong())

                                            ctx.source.sendFeedback(
                                                { Text.of(Formatter.format(
                                                    ConfigManager.config.removeTimeMessage,
                                                    playerName = player.name.string,
                                                    amount = amount.toLong()
                                                )) },
                                                false
                                            )
                                            1
                                        }
                                )
                        )
                )

            dispatcher.register(root)
        }
    }
}
