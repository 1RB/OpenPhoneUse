package com.phoneuse.ui.chat

import com.phoneuse.chat.Conversation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TopicChoiceTest {
    private val now = 10_000_000L
    private fun c(id: Long, ago: Long) = Conversation(id, "t$id", now - ago)

    @Test fun nothingYetStartsATopic() = assertNull(TopicChoice.target(null, emptyList(), now))

    @Test fun freshNewestContinues() = assertEquals(2L, TopicChoice.target(null, listOf(c(1, 50 * 60_000), c(2, 5 * 60_000)), now))

    @Test fun afterAPauseANewTopicStarts() = assertNull(TopicChoice.target(2, listOf(c(2, TopicChoice.GAP_MS)), now))

    @Test fun aFreshShownTopicIsKept() = assertEquals(1L, TopicChoice.target(1, listOf(c(1, 10 * 60_000), c(2, 60_000)), now))

    @Test fun aStaleShownTopicGivesWayToTheNewest() = assertEquals(2L, TopicChoice.target(1, listOf(c(1, 40 * 60_000), c(2, 60_000)), now))
}
