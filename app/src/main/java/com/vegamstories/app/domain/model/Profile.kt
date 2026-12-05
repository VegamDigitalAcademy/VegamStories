package com.vegamstories.app.domain.model

/**
 * The user's profile: a unique [username] and one of the app's avatars ([avatarId], e.g. "fox").
 * There's no sign-in yet: the profile belongs to this install's device id. A mobile number can be
 * added to it later.
 */
data class Profile(
    val username: String,
    val avatarId: String,
)

/**
 * A profile is needed to open a story once another story has been opened: the first story is
 * free (and can be reopened), every other one needs a profile.
 * [enabled] is the PROFILES_ENABLED switch: off, nothing is ever asked.
 */
fun needsProfileToOpen(enabled: Boolean, hasProfile: Boolean, otherStoriesStarted: Int): Boolean =
    enabled && !hasProfile && otherStoriesStarted >= FREE_STORIES

/** Stories that can be read before a profile is needed. */
const val FREE_STORIES = 1

/** What the profile screen shows under the name. */
data class ProfileStats(
    val favorites: Int,
    val storiesRead: Int,
)

/** Why a username can't be used, before even asking the server. */
enum class UsernameProblem { TOO_SHORT, TOO_LONG, BAD_CHARACTERS, NOT_ALLOWED }

/** The rules for usernames. The server checks the same ones (supabase/migrations/008_profiles.sql). */
object UsernameRules {
    const val MIN_LENGTH = 3
    const val MAX_LENGTH = 20

    private val allowedCharacters = Regex("^[A-Za-z0-9_]+$")

    /** Names that look official, or are rude. Matched anywhere in the name, ignoring case. */
    private val blockedParts = listOf(
        "admin", "vegam", "support", "official", "moderator", "staff", "system",
        "fuck", "shit", "bitch", "bastard", "asshole", "dick", "pussy", "slut", "whore", "porn", "sex",
        "nude", "rape",
    )
    private val blockedNames = setOf("null", "undefined", "anonymous")

    /** @return what's wrong with [username], or null when it can be used (if nobody has it). */
    fun problem(username: String): UsernameProblem? {
        val lower = username.lowercase()
        return when {
            username.length < MIN_LENGTH -> UsernameProblem.TOO_SHORT
            username.length > MAX_LENGTH -> UsernameProblem.TOO_LONG
            !allowedCharacters.matches(username) -> UsernameProblem.BAD_CHARACTERS
            lower in blockedNames || blockedParts.any { it in lower } -> UsernameProblem.NOT_ALLOWED
            else -> null
        }
    }

    /** What's typed, tidied: spaces become underscores (people type "ajay kumar"). */
    fun tidy(typed: String): String = typed.trim().replace(Regex("\\s+"), "_")

    /**
     * Free-looking variants of [username] to offer when it's taken, e.g. ajay → ajay_27, ajay_reads.
     * [random] picks the numbers, so tests can fix them.
     */
    fun suggestions(username: String, random: (Int) -> Int = { (10..999).random() }): List<String> {
        val base = username.take(MAX_LENGTH - 6).trimEnd('_').ifEmpty { "reader" }
        return listOf(
            "${base}_${random(0)}",
            "${base}_reads",
            "${base}${random(1)}",
            "the_$base",
            "${base}_stories",
        )
            .filter { problem(it) == null }
            .distinct()
    }
}
