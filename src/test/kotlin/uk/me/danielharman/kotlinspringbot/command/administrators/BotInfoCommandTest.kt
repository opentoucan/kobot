package uk.me.danielharman.kotlinspringbot.command.administrators

import net.dv8tion.jda.api.entities.MessageEmbed
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion
import net.dv8tion.jda.api.events.message.MessageReceivedEvent
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import uk.me.danielharman.kotlinspringbot.helpers.Failure
import uk.me.danielharman.kotlinspringbot.helpers.Success
import uk.me.danielharman.kotlinspringbot.services.admin.AdministratorService
import java.time.LocalDateTime

internal class BotInfoCommandTest {
    private val administratorService = mock(AdministratorService::class.java)
    private val command = BotInfoCommand(administratorService)

    private fun executeAndCaptureEmbed(): MessageEmbed {
        val event = mock(MessageReceivedEvent::class.java)
        val channel = mock(MessageChannelUnion::class.java)
        val action = mock(MessageCreateAction::class.java)
        `when`(event.channel).thenReturn(channel)
        `when`(channel.sendMessageEmbeds(any(MessageEmbed::class.java))).thenReturn(action)

        command.execute(event)

        val captor = ArgumentCaptor.forClass(MessageEmbed::class.java)
        verify(channel).sendMessageEmbeds(captor.capture())
        verify(action).queue()
        return captor.value
    }

    @Test
    fun shouldDisplayVersionAndUptimeOnSuccess() {
        `when`(administratorService.getBotStartTime()).thenReturn(Success(LocalDateTime.now().minusSeconds(10)))
        `when`(administratorService.getBotVersion()).thenReturn(Success("1.2.3"))

        val description = executeAndCaptureEmbed().description

        assertThat(description, containsString("Bot version: 1.2.3"))
        assertThat(description, containsString("Bot uptime:"))
        assertThat(description, not(containsString("unavailable")))
    }

    @Test
    fun shouldDisplayUnavailableWithReasonOnFailure() {
        `when`(administratorService.getBotStartTime()).thenReturn(Failure("no start time"))
        `when`(administratorService.getBotVersion()).thenReturn(Failure("no version"))

        val description = executeAndCaptureEmbed().description

        assertThat(description, containsString("Bot version: unavailable (no version)"))
        assertThat(description, containsString("Bot uptime: unavailable (no start time)"))
    }
}
