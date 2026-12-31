package uk.me.danielharman.kotlinspringbot.services

import net.dv8tion.jda.api.entities.Guild
import net.dv8tion.jda.api.entities.User
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import uk.me.danielharman.kotlinspringbot.helpers.Failure
import uk.me.danielharman.kotlinspringbot.helpers.OperationResult
import uk.me.danielharman.kotlinspringbot.helpers.Success
import uk.me.danielharman.kotlinspringbot.helpers.flatMap
import uk.me.danielharman.kotlinspringbot.listeners.MoveListener
import uk.me.danielharman.kotlinspringbot.objects.DiscordObject

@Service
class DiscordActionService {
    private val logger: Logger = LoggerFactory.getLogger(this::class.java)

    fun getTextChannel(channelId: String): OperationResult<GuildChannel, String> {
        val channel = DiscordObject.jda.getGuildChannelById(channelId)

        return if (channel == null) {
            Failure("Could not find channel")
        } else {
            Success(channel)
        }
    }

    fun getSelfUser(): OperationResult<User, String> = Success(DiscordObject.jda.selfUser)

    fun getUserById(creatorId: String): OperationResult<User, String> {
        if (creatorId.isEmpty()) {
            return Failure("Failed to get user: Id was empty")
        }

        return try {
            Success(DiscordObject.jda.retrieveUserById(creatorId).complete())
        } catch (e: NumberFormatException) {
            logger.error(e.message)
            Failure("Failed to get user: Invalid id number format")
        }
    }

    fun getGuild(id: String): OperationResult<Guild, String> {
        val guild = DiscordObject.jda.getGuildById(id) ?: return Failure("No such guild $id")
        return Success(guild)
    }

    fun getBotVoiceChannel(guildId: String): OperationResult<VoiceChannel, String> = getGuild(guildId).flatMap { guild ->
        val channel =
            guild
                .retrieveMemberById(DiscordObject.jda.selfUser.id)
                .complete()
                ?.voiceState
                ?.channel
        if (channel == null) {
            Failure("Could not find channel")
        } else {
            Success(channel.asVoiceChannel())
        }
    }

    fun enableVoiceMove() {
        DiscordObject.jda.addEventListener(MoveListener())
    }
}
