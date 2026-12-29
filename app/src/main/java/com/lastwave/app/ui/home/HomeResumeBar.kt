package com.lastwave.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lastwave.app.R
import com.lastwave.app.playback.PlayableTrack
import com.lastwave.app.ui.player.PlayerArtwork
import com.lastwave.app.ui.theme.LayerBackdrop
import com.lastwave.app.ui.theme.LocalIsDarkTheme
import com.lastwave.app.ui.theme.liquidGlass

/**
 * "Last track" bar of the Home tab: 48 dp artwork, bold title (up to two
 * lines), artist underneath, 48 dp play/pause and 48 dp next on the right.
 *
 * Sits on `surfaceContainerHigh` with 18 dp corners, a 2 dp shadow and a 1 dp
 * hairline in `onSurface` at 6 %; when liquid glass is available the same bar
 * is drawn with `Modifier.liquidGlass` and the shadow and hairline stay, which
 * is what lifts it off the background. [isPlaying] comes from the player's
 * chrome state, so the button matches the mini player; the title text is not
 * clickable (there is no app-wide "expand now playing" entry point).
 */
@Composable
internal fun HomeResumeBar(
    track: PlayableTrack,
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    onSkipClick: () -> Unit,
    backdrop: LayerBackdrop?,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    // On glass the bar is a dark (or light) frosted card, so text and icons
    // switch to the same white/black pair the mini player uses.
    val glass = backdrop != null
    val isDark = LocalIsDarkTheme.current
    val titleColor = if (glass) {
        if (isDark) Color.White else Color.Black
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryColor = if (glass) {
        titleColor.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(2.dp, shape, clip = false)
            .clip(shape)
            .then(
                if (backdrop != null) {
                    Modifier.liquidGlass(backdrop = backdrop, shape = shape, interactive = false)
                } else {
                    Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
                },
            )
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.size(48.dp),
        ) {
            PlayerArtwork(
                track = track,
                modifier = Modifier.fillMaxSize(),
                corner = 12.dp,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodySmall,
                color = secondaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        FilledIconButton(
            onClick = onPlayClick,
            modifier = Modifier.size(48.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = stringResource(R.string.desc_play_pause),
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.width(4.dp))
        IconButton(
            onClick = onSkipClick,
            modifier = Modifier.size(48.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.SkipNext,
                contentDescription = stringResource(R.string.desc_next),
                tint = secondaryColor,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}
