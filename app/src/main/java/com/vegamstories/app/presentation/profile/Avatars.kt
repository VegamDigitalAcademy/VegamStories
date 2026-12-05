package com.vegamstories.app.presentation.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The avatars to pick from. Saved on the server by [id], so ids must never change; the look can.
 * Placeholders for now (an emoji on a coloured circle): swap in drawn art later, keeping the ids.
 */
enum class Avatar(val id: String, val emoji: String, val color: Color) {
    FOX("fox", "🦊", Color(0xFFFFD8B8)),
    LION("lion", "🦁", Color(0xFFFFE6A8)),
    TIGER("tiger", "🐯", Color(0xFFFFD1A1)),
    PANDA("panda", "🐼", Color(0xFFDDE3EA)),
    KOALA("koala", "🐨", Color(0xFFD9DEE8)),
    OWL("owl", "🦉", Color(0xFFE6D5C3)),
    PENGUIN("penguin", "🐧", Color(0xFFCFE3F5)),
    DOLPHIN("dolphin", "🐬", Color(0xFFC4E6F2)),
    TURTLE("turtle", "🐢", Color(0xFFCDEBC8)),
    FROG("frog", "🐸", Color(0xFFD5F0C2)),
    BUTTERFLY("butterfly", "🦋", Color(0xFFD6DDFA)),
    PEACOCK("peacock", "🦚", Color(0xFFC9EBDF)),
    ELEPHANT("elephant", "🐘", Color(0xFFE1DCEF)),
    MONKEY("monkey", "🐵", Color(0xFFF1DCC6)),
    RABBIT("rabbit", "🐰", Color(0xFFF7DDE6)),
    UNICORN("unicorn", "🦄", Color(0xFFF3D9F5)),
    ;

    companion object {
        /** An unknown id (an avatar removed since) shows as the first one. */
        fun of(id: String?): Avatar = entries.firstOrNull { it.id == id } ?: FOX

        fun random(): Avatar = entries.random()
    }
}

/** [avatar] in a circle of [size]; a ring around it when [selected]. */
@Composable
fun AvatarImage(avatar: Avatar, size: Dp, modifier: Modifier = Modifier, selected: Boolean = false) {
    val emojiSize = with(LocalDensity.current) { (size * 0.56f).toSp() }
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier,
            )
            .clip(CircleShape)
            .background(avatar.color),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = avatar.emoji, fontSize = emojiSize)
    }
}
