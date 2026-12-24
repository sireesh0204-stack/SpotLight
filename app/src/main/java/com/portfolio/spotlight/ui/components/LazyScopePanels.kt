package com.portfolio.spotlight.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.portfolio.spotlight.data.FileMediaRepository
import com.portfolio.spotlight.model.FileItem
import com.portfolio.spotlight.model.MediaItem
import com.portfolio.spotlight.ui.glass.LiquidGlassContainer
import com.portfolio.spotlight.ui.glass.LiquidGlassPill
import com.portfolio.spotlight.ui.motion.rubberBandOverscroll
import com.portfolio.spotlight.ui.motion.tactilePress
import com.portfolio.spotlight.ui.theme.LocalSpotLightSkin
import com.portfolio.spotlight.ui.theme.SpotLightRadii
import com.portfolio.spotlight.ui.theme.SpotLightSpacing
import com.portfolio.spotlight.ui.theme.SpotLightTypography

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
    LiquidGlassContainer(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 260.dp),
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
                if (!hasAllFilesAccess) {
                    LiquidGlassPill(
                        modifier = Modifier.tactilePress(onClick = onGrantAllFiles),
                    ) {
                        Text(
                            text = "All files access",
                            style = SpotLightTypography.metaMono,
                            color = skin.textPrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                } else {
                    Text(
                        text = "${files.size} matched",
                        style = SpotLightTypography.metaMono,
                        color = skin.textMuted,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = skin.textPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                files.isEmpty() -> {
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

                else -> {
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

@Composable
private fun FileResultRow(
    file: FileItem,
    onOpen: () -> Unit,
    onShare: () -> Unit,
) {
    val skin = LocalSpotLightSkin.current
    val (icon, badgeColor) = when (file.extension) {
        "PDF" -> Icons.Rounded.PictureAsPdf to Color(0xFFEA4335)
        "XLS", "XLSX", "CSV" -> Icons.Rounded.TableChart to Color(0xFF34A853)
        "PNG", "JPG", "JPEG", "WEBP" -> Icons.Rounded.Image to Color(0xFF508FF9)
        else -> Icons.Rounded.Description to Color(0xFFFBBC04)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SpotLightRadii.card))
            .background(skin.keyFill.copy(alpha = skin.keyFill.alpha * 0.55f))
            .tactilePress(onClick = onOpen)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeColor.copy(alpha = 0.22f)),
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
    LiquidGlassContainer(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 280.dp),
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

            when {
                !hasMediaPermission -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        LiquidGlassPill(
                            active = true,
                            modifier = Modifier.tactilePress(onClick = onRequestPermission),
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

                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = skin.textPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                media.isEmpty() -> {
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

                else -> {
                    // Featured hero tile + 3-column bento row
                    val hero = media.first()
                    MediaBentoTile(
                        item = hero,
                        fileMediaRepo = fileMediaRepo,
                        onOpen = { onOpenMedia(hero) },
                        onShare = { onShareMedia(hero) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                    )
                    val rest = media.drop(1).take(3)
                    if (rest.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rest.forEach { item ->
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
                            repeat(3 - rest.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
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

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(SpotLightRadii.card))
            .background(
                Brush.linearGradient(listOf(skin.swatchCore, skin.glassEnd))
            )
            .tactilePress(onClick = onOpen),
    ) {
        bitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Subtle share orb in top-right
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(Color(0x88141416))
                .tactilePress(onClick = onShare),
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
                .background(Color(0x99121214))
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
