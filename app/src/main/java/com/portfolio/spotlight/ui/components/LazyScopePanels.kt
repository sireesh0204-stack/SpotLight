package com.portfolio.spotlight.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.portfolio.spotlight.data.FileMediaRepository
import com.portfolio.spotlight.model.FileItem
import com.portfolio.spotlight.model.MediaItem
import com.portfolio.spotlight.ui.glass.LiquidGlassContainer
import com.portfolio.spotlight.ui.glass.LiquidGlassPill
import com.portfolio.spotlight.ui.motion.SpotLightMotion
import com.portfolio.spotlight.ui.motion.rubberBandOverscroll
import com.portfolio.spotlight.ui.motion.tactilePress
import com.portfolio.spotlight.ui.theme.LocalSpotLightSkin
import com.portfolio.spotlight.ui.theme.SpotLightRadii
import com.portfolio.spotlight.ui.theme.SpotLightSpacing
import com.portfolio.spotlight.ui.theme.SpotLightTypography

private enum class FilesPanelViewState { LOADING, NO_ACCESS_EMPTY, EMPTY, RESULTS }
private enum class MediaPanelViewState { NO_PERMISSION, LOADING, EMPTY, RESULTS }

@Composable
fun FilesResultPanel(
    files: List<FileItem>,
    isLoading: Boolean,
    hasAllFilesAccess: Boolean,
    onOpenFile: (FileItem) -> Unit,
    onShareFile: (FileItem) -> Unit,
    onGrantAllFiles: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    val viewState = when {
        isLoading -> FilesPanelViewState.LOADING
        files.isEmpty() && !hasAllFilesAccess -> FilesPanelViewState.NO_ACCESS_EMPTY
        files.isEmpty() -> FilesPanelViewState.EMPTY
        else -> FilesPanelViewState.RESULTS
    }

    LiquidGlassContainer(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 276.dp),
        shape = RoundedCornerShape(SpotLightRadii.panel),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SpotLightSpacing.gutter),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = skin.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Files",
                        style = SpotLightTypography.panelTitle,
                        color = skin.textSecondary,
                    )
                }
                if (!hasAllFilesAccess && files.isNotEmpty()) {
                    LiquidGlassPill(
                        modifier = Modifier.tactilePress(role = Role.Button, onClick = onGrantAllFiles),
                    ) {
                        Text(
                            text = "All files",
                            style = SpotLightTypography.metaMono,
                            color = skin.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                } else {
                    Text(
                        text = if (hasAllFilesAccess) "${files.size} matched" else "Limited access",
                        style = SpotLightTypography.metaMono,
                        color = skin.textMuted,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            AnimatedContent(
                targetState = viewState,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
                label = "filesPanelContent",
            ) { target ->
                when (target) {
                    FilesPanelViewState.LOADING -> {
                        FilesSkeletonLoader()
                    }

                    FilesPanelViewState.NO_ACCESS_EMPTY -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(74.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            LiquidGlassPill(
                                active = true,
                                modifier = Modifier.tactilePress(role = Role.Button, onClick = onGrantAllFiles),
                            ) {
                                Text(
                                    text = "Allow All Files Access",
                                    style = SpotLightTypography.buttonLabel,
                                    color = skin.activePillInk,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }

                    FilesPanelViewState.EMPTY -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No matching files",
                                style = SpotLightTypography.bodyTitle,
                                color = skin.textMuted,
                            )
                        }
                    }

                    FilesPanelViewState.RESULTS -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .rubberBandOverscroll(),
                        ) {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(files, key = { it.id }) { file ->
                                    FileResultRow(
                                        file = file,
                                        onOpen = { onOpenFile(file) },
                                        onShare = { onShareFile(file) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilesSkeletonLoader() {
    val skin = LocalSpotLightSkin.current
    val pulseTransition = rememberInfiniteTransition(label = "filesShimmer")
    val alphaState = pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = SpotLightMotion.AquamorphicEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "filesShimmerAlpha",
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(2) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = alphaState.value }
                    .clip(RoundedCornerShape(SpotLightRadii.card))
                    .background(skin.nestedSurface)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(skin.divider),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.62f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(skin.divider),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.38f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(skin.divider.copy(alpha = skin.divider.alpha * 0.7f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun FileResultRow(
    file: FileItem,
    onOpen: () -> Unit,
    onShare: () -> Unit,
) {
    val skin = LocalSpotLightSkin.current
    val pdfColor = if (skin.isLight) Color(0xFFDC2626) else Color(0xFFF87171)
    val (icon, badgeColor) = when (file.extension) {
        "PDF" -> Icons.Rounded.PictureAsPdf to pdfColor
        "XLS", "XLSX", "CSV" -> Icons.Rounded.TableChart to skin.iconBrandPositive
        "PNG", "JPG", "JPEG", "WEBP" -> Icons.Rounded.Image to skin.iconBrandSearch
        else -> Icons.Rounded.Description to skin.iconBrandWarning
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SpotLightRadii.card))
            .background(skin.nestedSurface)
            .border(0.6.dp, skin.divider, RoundedCornerShape(SpotLightRadii.card))
            .tactilePress(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeColor.copy(alpha = if (skin.isLight) 0.14f else 0.20f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = badgeColor,
                modifier = Modifier.size(20.dp),
            )
        }

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = file.displayName,
                style = SpotLightTypography.bodyTitle,
                color = skin.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${file.sizeText} · ${file.folderName}",
                style = SpotLightTypography.metaMono,
                color = skin.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.width(8.dp))

        ActionOrbButton(
            onClick = onShare,
            contentDescription = "Share ${file.displayName}",
            size = 38.dp,
        ) {
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = null,
                tint = skin.textPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(6.dp))
        ActionOrbButton(
            onClick = onOpen,
            contentDescription = "Open ${file.displayName}",
            highlighted = true,
            size = 38.dp,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = skin.activePillInk,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
fun MediaResultPanel(
    media: List<MediaItem>,
    isLoading: Boolean,
    hasMediaPermission: Boolean,
    fileMediaRepo: FileMediaRepository,
    onOpenMedia: (MediaItem) -> Unit,
    onShareMedia: (MediaItem) -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    val viewState = when {
        !hasMediaPermission -> MediaPanelViewState.NO_PERMISSION
        isLoading -> MediaPanelViewState.LOADING
        media.isEmpty() -> MediaPanelViewState.EMPTY
        else -> MediaPanelViewState.RESULTS
    }

    LiquidGlassContainer(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 296.dp),
        shape = RoundedCornerShape(SpotLightRadii.panel),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SpotLightSpacing.gutter),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        tint = skin.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Media",
                        style = SpotLightTypography.panelTitle,
                        color = skin.textSecondary,
                    )
                }
                Text(
                    text = if (hasMediaPermission) "${media.size} matched" else "Permission needed",
                    style = SpotLightTypography.metaMono,
                    color = skin.textMuted,
                )
            }

            Spacer(Modifier.height(10.dp))

            AnimatedContent(
                targetState = viewState,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
                label = "mediaPanelContent",
            ) { target ->
                when (target) {
                    MediaPanelViewState.NO_PERMISSION -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(74.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            LiquidGlassPill(
                                active = true,
                                modifier = Modifier.tactilePress(role = Role.Button, onClick = onRequestPermission),
                            ) {
                                Text(
                                    text = "Allow Photos & Videos",
                                    style = SpotLightTypography.buttonLabel,
                                    color = skin.activePillInk,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }

                    MediaPanelViewState.LOADING -> {
                        MediaSkeletonLoader()
                    }

                    MediaPanelViewState.EMPTY -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No matching media",
                                style = SpotLightTypography.bodyTitle,
                                color = skin.textMuted,
                            )
                        }
                    }

                    MediaPanelViewState.RESULTS -> {
                        val hero = media.first()
                        val restRows = media.drop(1).take(9).chunked(3)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .rubberBandOverscroll()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            MediaBentoTile(
                                item = hero,
                                fileMediaRepo = fileMediaRepo,
                                onOpen = { onOpenMedia(hero) },
                                onShare = { onShareMedia(hero) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(114.dp),
                            )
                            restRows.forEach { rowItems ->
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    rowItems.forEach { item ->
                                        MediaBentoTile(
                                            item = item,
                                            fileMediaRepo = fileMediaRepo,
                                            onOpen = { onOpenMedia(item) },
                                            onShare = { onShareMedia(item) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f),
                                        )
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaSkeletonLoader() {
    val skin = LocalSpotLightSkin.current
    val pulseTransition = rememberInfiniteTransition(label = "mediaShimmer")
    val alphaState = pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = SpotLightMotion.AquamorphicEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "mediaShimmerAlpha",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = alphaState.value },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(SpotLightRadii.card))
                .background(skin.nestedSurface),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clip(RoundedCornerShape(SpotLightRadii.card))
                        .background(skin.nestedSurface),
                )
            }
        }
    }
}

@Composable
private fun MediaBentoTile(
    item: MediaItem,
    fileMediaRepo: FileMediaRepository,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val skin = LocalSpotLightSkin.current
    var bitmap by remember(item.uri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(item.uri) {
        bitmap = fileMediaRepo.loadThumbnail(item.uri, sizePx = 420)
    }

    val thumbAlphaState = animateFloatAsState(
        targetValue = if (bitmap != null) 1f else 0f,
        animationSpec = tween(220, easing = SpotLightMotion.AquamorphicEasing),
        label = "mediaThumbAlpha",
    )

    val tileShape = RoundedCornerShape(SpotLightRadii.card)

    Box(
        modifier = modifier
            .clip(tileShape)
            .background(
                Brush.linearGradient(listOf(skin.nestedSurface, skin.surfaceEnd))
            )
            .border(0.6.dp, skin.divider, tileShape)
            .tactilePress(role = Role.Button, onClick = onOpen),
    ) {
        bitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = thumbAlphaState.value },
            )
        }

        // Bottom readability scrim so duration/tag stays legible over bright photos
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(42.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xB805070D)),
                    )
                ),
        )

        // Subtle share orb in top-right
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(Color(0x990D1018))
                .border(0.5.dp, Color(0x4DFFFFFF), CircleShape)
                .tactilePress(role = Role.Button, onClick = onShare),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = "Share",
                tint = Color.White,
                modifier = Modifier.size(14.dp),
            )
        }

        // Duration or tag pill bottom-left
        val badgeText = item.durationText ?: item.subtitleTag
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp)
                .clip(RoundedCornerShape(SpotLightRadii.pill))
                .background(Color(0xAD0B0E16))
                .border(0.5.dp, Color(0x33FFFFFF), RoundedCornerShape(SpotLightRadii.pill))
                .padding(horizontal = 7.dp, vertical = 3.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.isVideo) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp),
                    )
                    Spacer(Modifier.width(2.dp))
                }
                Text(
                    text = badgeText,
                    style = SpotLightTypography.metaMono,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
