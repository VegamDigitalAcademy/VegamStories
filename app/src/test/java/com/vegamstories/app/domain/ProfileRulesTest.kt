package com.vegamstories.app.domain

import com.vegamstories.app.domain.model.UsernameProblem
import com.vegamstories.app.domain.model.UsernameRules
import com.vegamstories.app.domain.model.needsProfileToOpen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileRulesTest {

    @Test
    fun `good usernames have no problem`() {
        listOf("ajay", "Ajay_27", "abc", "a".repeat(20), "story_reader").forEach {
            assertNull(it, UsernameRules.problem(it))
        }
    }

    @Test
    fun `bad usernames say what is wrong`() {
        assertEquals(UsernameProblem.TOO_SHORT, UsernameRules.problem("ab"))
        assertEquals(UsernameProblem.TOO_LONG, UsernameRules.problem("a".repeat(21)))
        assertEquals(UsernameProblem.BAD_CHARACTERS, UsernameRules.problem("ajay kumar"))
        assertEquals(UsernameProblem.BAD_CHARACTERS, UsernameRules.problem("అజయ్_1"))
        assertEquals(UsernameProblem.BAD_CHARACTERS, UsernameRules.problem("ajay.k"))
    }

    @Test
    fun `official looking and rude names are not allowed, in any case`() {
        listOf("Admin", "vegam_team", "VegamStories", "the_support", "null", "Anonymous").forEach {
            assertEquals(it, UsernameProblem.NOT_ALLOWED, UsernameRules.problem(it))
        }
    }

    @Test
    fun `suggestions are valid and distinct`() {
        val suggestions = UsernameRules.suggestions("ajay") { 27 }
        assertEquals(listOf("ajay_27", "ajay_reads", "ajay27", "the_ajay", "ajay_stories"), suggestions)
        UsernameRules.suggestions("a_very_long_username").forEach { assertNull(it, UsernameRules.problem(it)) }
    }

    @Test
    fun `first story is free, the next needs a profile`() {
        assertFalse(needsProfileToOpen(enabled = true, hasProfile = false, otherStoriesStarted = 0))
        assertTrue(needsProfileToOpen(enabled = true, hasProfile = false, otherStoriesStarted = 1))
        assertFalse(needsProfileToOpen(enabled = true, hasProfile = true, otherStoriesStarted = 5))
    }

    @Test
    fun `profiles switched off never asks`() {
        assertFalse(needsProfileToOpen(enabled = false, hasProfile = false, otherStoriesStarted = 9))
    }
}
