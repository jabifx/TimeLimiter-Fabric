package mc.jabifx.timelimiter

import mc.jabifx.timelimiter.data.ConfigManager

object Formatter {
    fun formatTime(format: String, totalSeconds: Long): String {
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60

        var result = format
            .replace("%HH%", hours.toString().padStart(2, '0'))
            .replace("%MM%", minutes.toString().padStart(2, '0'))
            .replace("%SS%", seconds.toString().padStart(2, '0'))

        if (hours == 0L) {
            result = result.replace(Regex("0{2}:?"), "")
        }

        return result
    }

    fun formatTimeMessage(): String {
        val nextReset = ConfigManager.getNextResetTime()
        val now = java.time.ZonedDateTime.now(java.time.ZoneId.of(ConfigManager.config.timezone))
        val secondsLeft = java.time.Duration.between(now, nextReset).seconds

        val resetTimeStr = "%02d:%02d %s".format(
            nextReset.hour,
            nextReset.minute,
            ConfigManager.config.timezone
        )

        val formattedLeft = formatTime("%HH%:%MM%:%SS%", secondsLeft)

        return ConfigManager.config.baseCommandMessage
            .replace("%RESET_TIME%", resetTimeStr)
            .replace("%TIME_LEFT%", formattedLeft)
    }

    fun formatCheckMessage(playerName: String, remainingSeconds: Long): String {
        val formattedTime = formatTime("%HH%:%MM%:%SS%", remainingSeconds)
        return ConfigManager.config.checkCommandMessage
            .replace("%PLAYER%", playerName)
            .replace("%TIME_LEFT%", formattedTime)
    }

    fun formatResetPlayerMessage(playerName: String): String {
        return ConfigManager.config.resetPlayerMessage
            .replace("%PLAYER%", playerName)
    }

    fun formatResetAllMessage(): String {
        return ConfigManager.config.resetAllMessage
    }

    fun format(template: String, playerName: String? = null, amount: Long? = null, time: Long? = null): String {
        var msg = template

        if (playerName != null) msg = msg.replace("%PLAYER%", playerName)
        if (amount != null) msg = msg.replace("%AMOUNT%", amount.toString())
        if (time != null) {
            val formatted = formatTime("%HH%:%MM%:%SS%", time)
            msg = msg.replace("%TIME%", formatted)
        }

        return msg
    }
}