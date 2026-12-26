package com.watrooshkadev.musichub

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

/** Round, ripple-less button that springs down while pressed. */
@Composable
internal fun PlayerIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 56.dp,
    content: @Composable () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.84f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "press-scale"
    )
    Box(
        modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.38f
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) { content() }
}

/** White play/pause button: the shape morphs circle <-> soft square and the icon cross-scales. */
@Composable
internal fun PlayPauseButton(isPlaying: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val corner by animateIntAsState(
        targetValue = if (isPlaying) 34 else 50,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "play-corner"
    )
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "play-press"
    )
    Box(
        modifier
            .size(78.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(percent = corner))
            .background(Color.White)
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isPlaying,
            transitionSpec = {
                (fadeIn(tween(170, delayMillis = 60)) + scaleIn(animationSpec = tween(220), initialScale = 0.6f)) togetherWith
                    (fadeOut(tween(110)) + scaleOut(animationSpec = tween(110), targetScale = 0.6f))
            },
            label = "play-icon"
        ) { playing ->
            Icon(
                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playing) "Пауза" else "Продолжить",
                tint = Color.Black,
                modifier = Modifier.size(44.dp)
            )
        }
    }
}

/** Heart with a colour fade and a bouncy "pop" when the track becomes liked. */
@Composable
internal fun LikeButton(liked: Boolean, onClick: () -> Unit) {
    val tint by animateColorAsState(
        targetValue = if (liked) Color(0xFFFF4D6D) else Color.White,
        animationSpec = tween(260),
        label = "like-tint"
    )
    val pop = remember { Animatable(1f) }
    var previous by remember { mutableStateOf(liked) }
    LaunchedEffect(liked) {
        if (liked && !previous) {
            pop.snapTo(0.55f)
            pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium))
        }
        previous = liked
    }
    PlayerIconButton(onClick = onClick, size = 48.dp) {
        Icon(
            if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = if (liked) "Убрать отметку «Нравится»" else "Нравится",
            tint = tint,
            modifier = Modifier.size(28.dp).graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
        )
    }
}

/**
 * Rounded cover with a soft shadow. It "breathes": full size while playing, slightly smaller on pause.
 * Covers cross-fade when the track changes.
 */
@Composable
internal fun PlayerArtwork(artwork: String?, isPlaying: Boolean, modifier: Modifier = Modifier) {
    val scale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.86f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow),
        label = "artwork-scale"
    )
    Box(
        modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                shadowElevation = 32.dp.toPx() * scale
                shape = RoundedCornerShape(22.dp)
                clip = true
                ambientShadowColor = Color.Black
                spotShadowColor = Color.Black
            }
            .background(Color.White.copy(alpha = 0.08f))
    ) {
        Crossfade(targetState = artwork, animationSpec = tween(450), label = "artwork-fade") { url ->
            AsyncImage(
                model = url,
                contentDescription = "Обложка композиции",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

/** Title and artist slide/fade into place whenever the track changes. */
@Composable
internal fun AnimatedTrackInfo(title: String, artist: String, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = title to artist,
        modifier = modifier,
        transitionSpec = {
            (fadeIn(tween(340, delayMillis = 80)) + slideInVertically(tween(340, delayMillis = 80)) { it / 3 }) togetherWith
                (fadeOut(tween(140)) + slideOutVertically(tween(140)) { -it / 4 })
        },
        label = "track-info"
    ) { (currentTitle, currentArtist) ->
        Column(Modifier.fillMaxWidth()) {
            Text(
                currentTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                currentArtist,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Fades content in while sliding it up; [index] staggers the start so the player assembles top to bottom. */
@Composable
internal fun StaggerIn(index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(70L * index)
        shown = true
    }
    val fade by animateFloatAsState(if (shown) 1f else 0f, tween(420), label = "stagger-fade")
    val lift by animateFloatAsState(if (shown) 0f else 1f, tween(560, easing = FastOutSlowInEasing), label = "stagger-lift")
    Box(
        modifier.fillMaxWidth().graphicsLayer {
            alpha = fade
            translationY = lift * 32.dp.toPx()
        }
    ) { content() }
}

/**
 * Clickable that springs slightly down while pressed. Put it FIRST in the chain (before background/clip)
 * so the whole element scales, not only its content.
 */
internal fun Modifier.pressClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    ripple: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "press-click"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = source,
            indication = if (ripple) LocalIndication.current else null,
            enabled = enabled,
            onClick = onClick
        )
}

/** Soft entrance for list/grid items: fade, rise and a tiny zoom, lightly staggered by position. */
internal fun Modifier.fadeInOnAppear(index: Int): Modifier = composed {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index.coerceIn(0, 10) * 35L)
        progress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
    }
    graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * 36.dp.toPx()
        scaleX = 0.94f + 0.06f * p
        scaleY = 0.94f + 0.06f * p
    }
}

/** Play/pause icon that cross-scales when the state changes (used in the mini player). */
@Composable
internal fun AnimatedPlayPauseIcon(isPlaying: Boolean, tint: Color, size: Dp) {
    AnimatedContent(
        targetState = isPlaying,
        transitionSpec = {
            (fadeIn(tween(160, delayMillis = 50)) + scaleIn(animationSpec = tween(200), initialScale = 0.6f)) togetherWith
                (fadeOut(tween(100)) + scaleOut(animationSpec = tween(100), targetScale = 0.6f))
        },
        label = "mini-play-icon"
    ) { playing ->
        Icon(
            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (playing) "Пауза" else "Продолжить",
            tint = tint,
            modifier = Modifier.size(size)
        )
    }
}

/** Compact title/artist block of the mini player, animated on track change. */
@Composable
internal fun AnimatedMiniTrackInfo(title: String, artist: String, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = title to artist,
        modifier = modifier,
        transitionSpec = {
            (fadeIn(tween(280, delayMillis = 60)) + slideInVertically(tween(280, delayMillis = 60)) { it / 3 }) togetherWith
                (fadeOut(tween(120)) + slideOutVertically(tween(120)) { -it / 3 })
        },
        label = "mini-track-info"
    ) { (currentTitle, currentArtist) ->
        Column(Modifier.fillMaxWidth()) {
            Text(
                currentTitle, maxLines = 1, overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Bold, color = Color.White,
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                currentArtist, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = Color.White.copy(alpha = 0.70f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/** Bottom-navigation icon that pops slightly when its tab is selected. */
@Composable
internal fun NavIcon(icon: ImageVector, selected: Boolean) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "nav-icon"
    )
    Icon(icon, contentDescription = null, modifier = Modifier.graphicsLayer {
        scaleX = scale
        scaleY = scale
    })
}
