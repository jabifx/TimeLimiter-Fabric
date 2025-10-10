package mc.jabifx.timelimiter.commands

import com.mojang.brigadier.arguments.IntegerArgumentType
import mc.jabifx.timelimiter.Formatter
import mc.jabifx.timelimiter.data.ConfigManager
import mc.jabifx.timelimiter.data.PlayerDataManager
import mc.jabifx.timelimiter.network.NetworkHandler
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

                // /tl check <player> (solo OP)
                .then(
                    CommandManager.literal("check")
                        .requires { source -> source.hasPermissionLevel(2) }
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
                                    } else {
                                        ctx.source.sendFeedback({ Text.of("§cNo se encontró información del jugador.") }, false)
                                    }
                                    1
                                }
                        )
                )

                // /tl admin (solo OP)
                .then(
                    CommandManager.literal("admin")
                        .requires { source -> source.hasPermissionLevel(2) }
                        .executes { ctx ->
                            val player = ctx.source.player
                            if (player != null) {
                                NetworkHandler.sendOpenGui(player)
                            } else {
                                ctx.source.sendFeedback({ Text.literal("Only players can use this command.") }, false)
                            }
                            1
                        }
                )

                // /tl reset (solo OP)
                .then(
                    CommandManager.literal("reset")
                        .requires { source -> source.hasPermissionLevel(2) }
                        .then(
                            CommandManager.argument("player", EntityArgumentType.player())
                                .executes { ctx ->
                                    val player = EntityArgumentType.getPlayer(ctx, "player")
                                    PlayerDataManager.resetPlayer(player.uuid, player.name)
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

                // /tl pause (solo OP)
                .then(
                    CommandManager.literal("pause")
                        .requires { source -> source.hasPermissionLevel(2) }
                        .then(
                            CommandManager.argument("player", EntityArgumentType.player())
                                .executes { ctx ->
                                    val player = EntityArgumentType.getPlayer(ctx, "player")
                                    val uuid = player.uuid
                                    PlayerDataManager.pause(uuid)
                                    val msg = ConfigManager.config.pauseMessage.replace("%PLAYER%", player.name.string)
                                    ctx.source.sendFeedback({ Text.of(msg) }, false)
                                    1
                                }
                        )
                )

                // /tl pauseall (solo OP)
                .then(
                    CommandManager.literal("pauseall")
                        .requires { source -> source.hasPermissionLevel(2) }
                        .executes { ctx ->
                            PlayerDataManager.pauseAll()
                            val msg = ConfigManager.config.pauseAllMessage
                            ctx.source.sendFeedback({ Text.of(msg) }, false)
                            1
                        }
                )

                // /tl resume (solo OP)
                .then(
                    CommandManager.literal("resume")
                        .requires { source -> source.hasPermissionLevel(2) }
                        .then(
                            CommandManager.argument("player", EntityArgumentType.player())
                                .executes { ctx ->
                                    val player = EntityArgumentType.getPlayer(ctx, "player")
                                    PlayerDataManager.resume(player.uuid)
                                    val msg = ConfigManager.config.resumeMessage.replace("%PLAYER%", player.name.string)
                                    ctx.source.sendFeedback({ Text.of(msg) }, false)
                                    1
                                }
                        )
                )

                // /tl resumeall (solo OP)
                .then(
                    CommandManager.literal("resumeall")
                        .requires { source -> source.hasPermissionLevel(2) }
                        .executes { ctx ->
                            PlayerDataManager.resumeAll()
                            val msg = ConfigManager.config.resumeAllMessage
                            ctx.source.sendFeedback({ Text.of(msg) }, false)
                            1
                        }
                )

                // /tl addtime (solo OP)
                .then(
                    CommandManager.literal("addtime")
                        .requires { source -> source.hasPermissionLevel(2) }
                        .then(
                            CommandManager.argument("player", EntityArgumentType.player())
                                .then(
                                    CommandManager.argument("amount", IntegerArgumentType.integer(1))
                                        .executes { ctx ->
                                            val player = EntityArgumentType.getPlayer(ctx, "player")
                                            val amount = IntegerArgumentType.getInteger(ctx, "amount")

                                            PlayerDataManager.addTime(player.uuid, player.name, amount.toLong())

                                            ctx.source.sendFeedback(
                                                {
                                                    Text.of(
                                                        Formatter.format(
                                                            ConfigManager.config.addTimeMessage,
                                                            playerName = player.name.string,
                                                            amount = amount.toLong()
                                                        )
                                                    )
                                                },
                                                false
                                            )
                                            1
                                        }
                                )
                        )
                )

                // /tl rmtime (solo OP)
                .then(
                    CommandManager.literal("rmtime")
                        .requires { source -> source.hasPermissionLevel(2) }
                        .then(
                            CommandManager.argument("player", EntityArgumentType.player())
                                .then(
                                    CommandManager.argument("amount", IntegerArgumentType.integer(1))
                                        .executes { ctx ->
                                            val player = EntityArgumentType.getPlayer(ctx, "player")
                                            val amount = IntegerArgumentType.getInteger(ctx, "amount")

                                            PlayerDataManager.removeTime(player.uuid, player.name, amount.toLong())

                                            ctx.source.sendFeedback(
                                                {
                                                    Text.of(
                                                        Formatter.format(
                                                            ConfigManager.config.removeTimeMessage,
                                                            playerName = player.name.string,
                                                            amount = amount.toLong()
                                                        )
                                                    )
                                                },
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
