package app.tgcompose.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.tgcompose.data.model.ChatType
import kotlin.math.abs

private val AvatarPalette = listOf(
    Color(0xFFE17076), Color(0xFFEDA86C), Color(0xFFA695E7), Color(0xFF7BC862),
    Color(0xFF6EC9CB), Color(0xFF65AADD), Color(0xFFEE7AAE), Color(0xFFFAA774),
)

/** Deterministic avatar color per name/id. Pure, unit-tested. */
fun avatarColorIndex(seed: String): Int =
    if (seed.isEmpty()) 0 else abs(seed.hashCode()) % AvatarPalette.size

@Composable
fun Avatar(
    title: String,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    type: ChatType = ChatType.PRIVATE,
    online: Boolean = false,
) {
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    if (type == ChatType.SAVED) MaterialTheme.colorScheme.primary
                    else AvatarPalette[avatarColorIndex(title)]
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (type == ChatType.SAVED) {
                Icon(
                    Icons.Filled.Bookmark, contentDescription = "收藏夹",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(size * 0.5f),
                )
            } else {
                Text(
                    text = title.trim().take(1).uppercase().ifEmpty { "?" },
                    color = Color.White,
                    fontSize = (size.value * 0.42f).sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        if (online) {
            Box(
                modifier = Modifier
                    .size(size * 0.26f)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(size * 0.19f)
                        .clip(CircleShape)
                        .background(Color(0xFF4CAF50))
                )
            }
        }
    }
}
