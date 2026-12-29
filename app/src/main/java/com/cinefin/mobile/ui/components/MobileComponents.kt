package com.cinefin.mobile.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.cinefin.mobile.data.api.JellyfinRepository
import com.cinefin.mobile.data.model.BaseItemDto
import com.cinefin.mobile.ui.theme.CinefinColors
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CinefinBrandLogo(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .border(2.5.dp, CinefinColors.Accent, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(CinefinColors.Accent, CircleShape)
            )
        }
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = CinefinColors.TextPrimary, fontWeight = FontWeight.ExtraBold)) {
                    append("CINE")
                }
                withStyle(SpanStyle(color = CinefinColors.Accent, fontWeight = FontWeight.ExtraBold)) {
                    append("FIN")
                }
            },
            fontSize = 18.sp,
            letterSpacing = 2.sp
        )
    }
}

@Composable
fun CinefinFilmReelLoader(
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    tint: Color = CinefinColors.Accent
) {
    val transition = rememberInfiniteTransition(label = "reel")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "angle"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.68f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "pulse"
    )
    Canvas(modifier = modifier.size(size)) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension / 2f - 3f
        val color = tint.copy(alpha = pulse)
        drawCircle(color = color, radius = r, center = c, style = Stroke(width = 4f))
        rotate(angle, pivot = c) {
            for (i in 0 until 6) {
                val rad = Math.toRadians((i * 60).toDouble())
                val hx = c.x + (r * 0.56f) * cos(rad).toFloat()
                val hy = c.y + (r * 0.56f) * sin(rad).toFloat()
                drawCircle(color = color.copy(alpha = pulse * 0.85f), radius = r * 0.16f, center = Offset(hx, hy))
            }
        }
        drawCircle(color = color, radius = r * 0.14f, center = c)
    }
}

@Composable
fun CinefinButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = false,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(8.dp)
    if (primary) {
        Button(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = shape,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CinefinColors.Accent,
                contentColor = CinefinColors.TextOnAccent,
                disabledContainerColor = CinefinColors.SurfaceHighlight,
                disabledContentColor = CinefinColors.TextMuted
            )
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(7.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = shape,
            border = BorderStroke(1.dp, CinefinColors.Border),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = CinefinColors.SurfaceElevated,
                contentColor = CinefinColors.TextPrimary
            )
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(7.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun MobileChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) CinefinColors.AccentSoft else CinefinColors.SurfaceElevated,
        border = BorderStroke(1.dp, if (selected) CinefinColors.Accent else CinefinColors.Border)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            fontSize = 12.sp,
            color = if (selected) CinefinColors.AccentFocus else CinefinColors.TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
fun EyebrowText(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(2.dp)
                .background(CinefinColors.Accent)
        )
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = CinefinColors.Accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    eyebrow: String? = null,
    actionLabel: String? = null,
    onScrollLeft: (() -> Unit)? = null,
    onScrollRight: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (!eyebrow.isNullOrBlank()) EyebrowText(eyebrow)
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontSize = 20.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (onScrollLeft != null && onScrollRight != null) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(CinefinColors.SurfaceElevated)
                        .border(1.dp, CinefinColors.Border, CircleShape)
                        .clickable(onClick = onScrollLeft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Anterior", tint = CinefinColors.Accent, modifier = Modifier.size(18.dp))
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(CinefinColors.SurfaceElevated)
                        .border(1.dp, CinefinColors.Border, CircleShape)
                        .clickable(onClick = onScrollRight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Siguiente", tint = CinefinColors.Accent, modifier = Modifier.size(18.dp))
                }
            }
            if (actionLabel != null && onAction != null) {
                Text(
                    text = actionLabel,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, CinefinColors.Accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onAction)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = CinefinColors.Accent
                )
            }
        }
    }
}

@Composable
fun RatingPill(
    label: String? = null,
    value: String,
    accentColor: Color = CinefinColors.Gold,
    showStar: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = if (onClick != null) Modifier.clip(RoundedCornerShape(5.dp)).clickable(onClick = onClick) else Modifier,
        shape = RoundedCornerShape(5.dp),
        color = CinefinColors.SurfaceElevated,
        border = BorderStroke(1.dp, CinefinColors.Border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (!label.isNullOrBlank()) {
                Text(label, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = CinefinColors.TextMuted)
            }
            if (showStar) {
                Icon(Icons.Rounded.Star, null, tint = accentColor, modifier = Modifier.size(12.dp))
            }
            Text(value, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CinefinColors.TextPrimary)
        }
    }
}

@Composable
fun PosterCard(
    item: BaseItemDto,
    repository: JellyfinRepository,
    modifier: Modifier = Modifier,
    width: Dp = 128.dp,
    showRatings: Boolean = true,
    onClick: () -> Unit
) {
    val ctx = LocalContext.current
    val imageUrl = repository.primaryImageUrl(item, maxWidth = 360)
    val played = item.userData?.played == true
    val fav = item.userData?.isFavorite == true
    val progress = ((item.userData?.playedPercentage ?: 0.0) / 100.0).coerceIn(0.0, 1.0).toFloat()

    Column(
        modifier = modifier
            .then(if (width != Dp.Unspecified) Modifier.width(width) else Modifier.fillMaxWidth())
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(8.dp))
                .background(CinefinColors.SurfaceElevated)
                .border(0.8.dp, CinefinColors.Border.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
        ) {
            if (imageUrl != null) {
                AsyncImage(
                    model = ImageRequest.Builder(ctx).data(imageUrl).crossfade(true).build(),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF171922), Color(0xFF0B0C10))))
                        .padding(10.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium, fontSize = 13.sp, maxLines = 3)
                }
            }
            if (played || fav) {
                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (fav) {
                        Box(
                            modifier = Modifier.size(20.dp).background(Color.Black.copy(alpha = 0.72f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Favorite, null, tint = CinefinColors.Accent, modifier = Modifier.size(12.dp))
                        }
                    }
                    if (played) {
                        Box(
                            modifier = Modifier.size(20.dp).background(CinefinColors.Accent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Check, null, tint = CinefinColors.TextOnAccent, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
            if (progress > 0.01f && !played) {
                Box(
                    modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp)
                        .background(Color.White.copy(alpha = 0.2f))
                ) {
                    Box(modifier = Modifier.fillMaxWidth(progress).height(3.dp).background(CinefinColors.Accent))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.name,
            style = MaterialTheme.typography.titleMedium,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val sub = listOfNotNull(
            item.productionYear?.toString(),
            item.normalizedCountries.firstOrNull()
        ).joinToString(" · ")
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (sub.isNotBlank()) {
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 11.sp,
                    color = CinefinColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            if (showRatings && (item.communityRating ?: 0f) > 0f) {
                Text(
                    text = "★ ${"%.1f".format(item.communityRating)}",
                    fontSize = 11.sp,
                    color = CinefinColors.Gold,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun LandscapeCard(
    item: BaseItemDto,
    repository: JellyfinRepository,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badge: String? = null,
    width: Dp = 240.dp,
    onClick: () -> Unit
) {
    val ctx = LocalContext.current
    val img = repository.thumbOrBackdropUrl(item, maxWidth = 640)
    val progress = ((item.userData?.playedPercentage ?: 0.0) / 100.0).coerceIn(0.0, 1.0).toFloat()
    val remMins = rememberRemainingMinutes(item)
    val displayTitle = if (item.type == "Episode" && !item.seriesName.isNullOrBlank()) item.seriesName else item.name
    val displaySub = subtitle ?: if (item.type == "Episode") {
        "T${item.parentIndexNumber ?: 1} · E${item.indexNumber ?: 1} · ${item.name}"
    } else {
        listOfNotNull(item.productionYear?.toString(), if (remMins > 0) "$remMins min rest." else null).joinToString(" · ")
    }

    Box(
        modifier = modifier
            .width(width)
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(10.dp))
            .background(CinefinColors.SurfaceElevated)
            .border(0.8.dp, CinefinColors.Border.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        if (img != null) {
            AsyncImage(
                model = ImageRequest.Builder(ctx).data(img).crossfade(true).build(),
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))))
        )
        val pill = badge ?: if (remMins > 0 && progress > 0.01f) "${remMins} min" else null
        if (!pill.isNullOrBlank()) {
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                shape = RoundedCornerShape(4.dp),
                color = Color(0xC7090A0D),
                border = BorderStroke(1.dp, CinefinColors.Accent.copy(alpha = 0.45f))
            ) {
                Text(
                    pill,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = CinefinColors.AccentFocus
                )
            }
        }
        Column(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(10.dp)
        ) {
            Text(displayTitle, style = MaterialTheme.typography.titleMedium, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (displaySub.isNotBlank()) {
                Text(displaySub, fontSize = 11.sp, color = CinefinColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (progress > 0.01f) {
            Box(
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp)
                    .background(Color.White.copy(alpha = 0.2f))
            ) {
                Box(modifier = Modifier.fillMaxWidth(progress).height(3.dp).background(CinefinColors.Accent))
            }
        }
    }
}

private fun rememberRemainingMinutes(item: BaseItemDto): Int {
    val total = item.runTimeTicks ?: return 0
    val pos = item.userData?.playbackPositionTicks ?: 0L
    val rem = (total - pos).coerceAtLeast(0L)
    return (rem / 600_000_000L).toInt()
}

@Composable
fun PersonAvatarCard(
    personId: String,
    name: String,
    role: String?,
    imageTag: String?,
    repository: JellyfinRepository,
    onClick: () -> Unit
) {
    val url = repository.personImageUrl(personId, imageTag, maxWidth = 220)
    Column(
        modifier = Modifier.width(86.dp).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(CinefinColors.SurfaceElevated)
                .border(1.dp, CinefinColors.Border, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (url != null) {
                AsyncImage(
                    model = url,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Rounded.Person, null, tint = CinefinColors.TextMuted, modifier = Modifier.size(30.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(name, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = CinefinColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!role.isNullOrBlank()) {
            Text(role, fontSize = 10.sp, color = CinefinColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun LoadingView(text: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            CinefinFilmReelLoader(size = 52.dp)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = CinefinColors.TextSecondary)
        }
    }
}

@Composable
fun ErrorView(message: String, retryLabel: String, modifier: Modifier = Modifier, onRetry: () -> Unit) {
    Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(message, style = MaterialTheme.typography.bodyLarge, color = CinefinColors.TextSecondary)
            CinefinButton(text = retryLabel, onClick = onRetry, primary = true)
        }
    }
}
