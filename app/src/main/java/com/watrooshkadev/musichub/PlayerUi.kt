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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.watrooshkadev.musichub.ui.theme.HubAccent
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

/** White play/pause button in Apple style: shape morphs circle <-> soft square with drop shadow. */
@Composable
internal fun PlayPauseButton(isPlaying: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val flowTheme = LocalHubAppearance.current == HubAppearance.FLOW
    val corner by animateIntAsState(
        targetValue = if (isPlaying) 34 else 50,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "play-corner"
    )
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "play-press"
    )
    Box(
        modifier
            .size(78.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                shadowElevation = 24.dp.toPx()
                shape = RoundedCornerShape(percent = corner)
                clip = true
                ambientShadowColor = Color.Black.copy(alpha = 0.6f)
                spotShadowColor = Color.Black.copy(alpha = 0.6f)
            }
            .then(if (flowTheme) Modifier.background(Brush.linearGradient(listOf(FlowAqua, FlowLilac)))
                else Modifier.background(Color.White))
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
                tint = if (flowTheme) FlowInk else Color.Black,
                modifier = Modifier.size(44.dp)
            )
        }
    }
}

/** Animate the active heart in the current theme. */
@Composable
internal fun LikeButton(liked: Boolean, onClick: () -> Unit) {
    val tint by animateColorAsState(
        targetValue = if (!liked) Color.White else if (LocalHubAppearance.current == HubAppearance.FLOW) FlowAqua else HubAccent,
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
 * Apple Music style cover with ambient drop shadow & specular glass border.
 * Breathes: full size while playing, scaled down on pause.
 */
@Composable
internal fun PlayerArtwork(artwork: String?, isPlaying: Boolean, modifier: Modifier = Modifier) {
    val scale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.86f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessLow),
        label = "artwork-scale"
    )
    Box(
        modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                shadowElevation = 38.dp.toPx() * scale
                shape = RoundedCornerShape(22.dp)
                clip = true
                ambientShadowColor = Color.Black
                spotShadowColor = Color.Black
            }
            .background(Color.White.copy(alpha = 0.08f))
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.40f),
                        Color.White.copy(alpha = 0.10f)
                    )
                ),
                RoundedCornerShape(22.dp)
            )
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
            Spacer(Modifier.height(2.dp))
            Text(
                currentArtist,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Fades content in while sliding it up; [index] staggers the start. */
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

/** Clickable that springs down while pressed. */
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

/** Play/pause icon that cross-scales when the state changes. */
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

/** Compact title/artist block of the mini player. */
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
                color = Color.White.copy(alpha = 0.72f),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/** Bottom-navigation icon that pops slightly when selected. */
@Composable
internal fun NavIcon(icon: ImageVector, selected: Boolean) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "nav-icon"
    )
    Icon(
        icon,
        contentDescription = null,
        tint = if (selected) MaterialTheme.colorScheme.primary else Color.White,
        modifier = Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    )
}

/** Apple Music style translucent glass card with specular border */
@Composable
internal fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    backgroundColor: Color = Color(0x24FFFFFF),
    borderColor: Color = Color(0x33FFFFFF),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val baseModifier = if (onClick != null) {
        modifier.pressClickable(onClick = onClick)
    } else {
        modifier
    }
    Box(
        baseModifier
            .clip(shape)
            .background(backgroundColor)
            .border(1.dp, borderColor, shape)
    ) {
        content()
    }
}

/** Floating Glass Bottom Navigation Bar */
@Composable
internal fun FloatingGlassNavigationBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    items: List<Pair<ImageVector, String>>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .height(66.dp)
            .clip(RoundedCornerShape(33.dp))
            .background(if (LocalHubAppearance.current == HubAppearance.FLOW)
                MaterialTheme.colorScheme.surface else Color(0xE6141722))
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.10f))
                ),
                RoundedCornerShape(33.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, (icon, label) ->
                val selected = selectedTab == index
                val alpha by animateFloatAsState(if (selected) 1f else 0.55f, tween(200), label = "nav-alpha")
                val activeBgAlpha by animateFloatAsState(if (selected) 0.22f else 0f, spring(dampingRatio = 0.6f), label = "nav-bg-alpha")

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(vertical = 6.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = activeBgAlpha))
                        .clickable { onTabSelected(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.graphicsLayer { this.alpha = alpha }
                    ) {
                        NavIcon(icon, selected)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.White,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun FullPlayerSwipeArea(
    trackId: String?,
    queueIndex: Int,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onSkip: (Int) -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    val skip by rememberUpdatedState(onSkip)
    var distance by remember(trackId, queueIndex, canGoBack, canGoForward) { mutableFloatStateOf(0f) }
    val offset by animateFloatAsState(
        targetValue = distance * 0.35f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "full-player-swipe"
    )
    Box(Modifier.fillMaxSize().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
        content(Modifier.graphicsLayer { translationX = offset })
        // Keep the touch target fixed, including when a native PlayerView is visible.
        if (canGoBack || canGoForward) {
            Box(Modifier.matchParentSize().pointerInput(trackId, queueIndex, canGoBack, canGoForward) {
                val threshold = (size.width * 0.20f).coerceIn(48.dp.toPx(), 88.dp.toPx())
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f; distance = 0f },
                    onHorizontalDrag = { change, delta ->
                        change.consume()
                        total += delta
                        distance = total.coerceIn(
                            if (canGoForward) -threshold * 2 else 0f,
                            if (canGoBack) threshold * 2 else 0f
                        )
                    },
                    onDragCancel = { distance = 0f },
                    onDragEnd = {
                        val drag = total
                        distance = 0f
                        when {
                            drag <= -threshold && canGoForward -> skip(1)
                            drag >= threshold && canGoBack -> skip(-1)
                        }
                    }
                )
            })
        }
    }
}
