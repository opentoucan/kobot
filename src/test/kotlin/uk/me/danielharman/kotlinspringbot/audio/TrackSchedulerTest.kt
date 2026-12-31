package uk.me.danielharman.kotlinspringbot.audio

import com.sedmelluq.discord.lavaplayer.player.AudioPlayer
import com.sedmelluq.discord.lavaplayer.track.AudioTrack
import com.sedmelluq.discord.lavaplayer.track.AudioTrackInfo
import net.dv8tion.jda.api.entities.Guild
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.`is`
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import uk.me.danielharman.kotlinspringbot.helpers.Failure
import uk.me.danielharman.kotlinspringbot.helpers.Success
import uk.me.danielharman.kotlinspringbot.services.DiscordActionService

internal class TrackSchedulerTest {
    private val player = mock(AudioPlayer::class.java)
    private val discordService = mock(DiscordActionService::class.java)
    private val scheduler = TrackScheduler(player, "guild-1", discordService)

    private fun stubTrack(title: String): AudioTrack {
        val track = mock(AudioTrack::class.java)
        `when`(track.info).thenReturn(AudioTrackInfo(title, "artist", 1000L, "id", false, "uri"))
        return track
    }

    @Test
    fun nextTrackShouldStillStartTrackWhenGuildLookupFails() {
        val track = stubTrack("Test Song")
        scheduler.queue.offer(Pair(track, "channel-1"))
        `when`(discordService.getGuild("guild-1")).thenReturn(Failure("No such guild guild-1"))

        val started = scheduler.nextTrack()

        assertThat(started, `is`(true))
        verify(player).startTrack(track, false)
    }

    @Test
    fun nextTrackShouldAnnounceAndStartTrackWhenGuildLookupSucceeds() {
        val track = stubTrack("Test Song")
        val guild = mock(Guild::class.java)
        val channel = mock(TextChannel::class.java)
        val action = mock(MessageCreateAction::class.java)
        scheduler.queue.offer(Pair(track, "channel-1"))
        `when`(discordService.getGuild("guild-1")).thenReturn(Success(guild))
        `when`(guild.getTextChannelById("channel-1")).thenReturn(channel)
        `when`(channel.sendMessage("Now playing Test Song")).thenReturn(action)

        val started = scheduler.nextTrack()

        assertThat(started, `is`(true))
        verify(action).queue()
        verify(player).startTrack(track, false)
    }
}
