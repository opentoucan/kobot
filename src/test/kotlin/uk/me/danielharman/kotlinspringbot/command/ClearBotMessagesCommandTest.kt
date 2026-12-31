package uk.me.danielharman.kotlinspringbot.command

import net.dv8tion.jda.api.entities.Message
import net.dv8tion.jda.api.entities.MessageHistory
import net.dv8tion.jda.api.entities.User
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel
import net.dv8tion.jda.api.requests.RestAction
import net.dv8tion.jda.api.requests.restaction.AuditableRestAction
import org.junit.jupiter.api.Test
import org.mockito.Mockito.anyInt
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import uk.me.danielharman.kotlinspringbot.events.DiscordMessageEvent
import uk.me.danielharman.kotlinspringbot.helpers.Failure
import uk.me.danielharman.kotlinspringbot.helpers.Success
import uk.me.danielharman.kotlinspringbot.properties.KotlinBotProperties
import uk.me.danielharman.kotlinspringbot.services.DiscordActionService

internal class ClearBotMessagesCommandTest {
    private val discordService = mock(DiscordActionService::class.java)
    private val properties =
        KotlinBotProperties(
            commandPrefix = "!",
            voiceCommandPrefix = "~",
            privilegedCommandPrefix = "$",
            primaryPrivilegedUserId = "admin-1",
            token = "test-token",
        )
    private val command = ClearBotMessagesCommand(discordService, properties)

    private fun stubMessage(
        authorId: String,
        isBot: Boolean,
        content: String,
    ): Pair<Message, AuditableRestAction<Void>> {
        val message = mock(Message::class.java)
        val author = mock(User::class.java)

        @Suppress("UNCHECKED_CAST")
        val deleteAction = mock(AuditableRestAction::class.java) as AuditableRestAction<Void>
        `when`(author.id).thenReturn(authorId)
        `when`(author.isBot).thenReturn(isBot)
        `when`(message.author).thenReturn(author)
        `when`(message.contentStripped).thenReturn(content)
        `when`(message.delete()).thenReturn(deleteAction)
        return Pair(message, deleteAction)
    }

    private fun stubEvent(messages: List<Message>): DiscordMessageEvent {
        val event = mock(DiscordMessageEvent::class.java)
        val channel = mock(MessageChannel::class.java)
        val history = mock(MessageHistory::class.java)

        @Suppress("UNCHECKED_CAST")
        val retrieveAction = mock(RestAction::class.java) as RestAction<List<Message>>
        `when`(event.channel).thenReturn(channel)
        `when`(channel.history).thenReturn(history)
        `when`(history.retrievePast(anyInt())).thenReturn(retrieveAction)
        `when`(retrieveAction.complete()).thenReturn(messages)
        return event
    }

    @Test
    fun shouldStillClearBotAndCommandMessagesWhenSelfUserLookupFails() {
        val (botMessage, botDelete) = stubMessage("other-bot", isBot = true, content = "hello")
        val (cmdMessage, cmdDelete) = stubMessage("user-1", isBot = false, content = "!ping")
        val (userMessage, userDelete) = stubMessage("user-2", isBot = false, content = "normal chat")
        val event = stubEvent(listOf(botMessage, cmdMessage, userMessage))
        `when`(discordService.getSelfUser()).thenReturn(Failure("JDA not ready"))

        command.execute(event)

        verify(botDelete).queue()
        verify(cmdDelete).queue()
        verify(userDelete, never()).queue()
        verify(event).reply("Deleting content", true)
    }

    @Test
    fun shouldClearOwnMessagesWhenSelfUserLookupSucceeds() {
        val selfUser = mock(User::class.java)
        `when`(selfUser.id).thenReturn("self-id")
        `when`(discordService.getSelfUser()).thenReturn(Success(selfUser))
        val (selfMessage, selfDelete) = stubMessage("self-id", isBot = false, content = "own message")
        val (userMessage, userDelete) = stubMessage("user-2", isBot = false, content = "normal chat")
        val event = stubEvent(listOf(selfMessage, userMessage))

        command.execute(event)

        verify(selfDelete).queue()
        verify(userDelete, never()).queue()
        verify(event).reply("Deleting content", true)
    }
}
