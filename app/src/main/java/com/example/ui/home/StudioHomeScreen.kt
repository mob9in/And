package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SamplePhoto
import com.example.model.StudioSamples

@Composable
fun StudioHomeScreen(
    isLoading: Boolean,
    onOpenPhotoClick: () -> Unit,
    onSampleSelected: (SamplePhoto) -> Unit,
    modifier: Modifier = Modifier
) {
    val amberGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    val cyanGlow = MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f)
    val backgroundColor = MaterialTheme.colorScheme.background

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = backgroundColor,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .drawBehind {
                    drawRect(backgroundColor)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(amberGlow, Color.Transparent),
                            center = Offset(size.width * 0.85f, size.height * 0.12f),
                            radius = size.maxDimension * 0.55f
                        ),
                        radius = size.maxDimension * 0.55f,
                        center = Offset(size.width * 0.85f, size.height * 0.12f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(cyanGlow, Color.Transparent),
                            center = Offset(size.width * 0.1f, size.height * 0.65f),
                            radius = size.maxDimension * 0.45f
                        ),
                        radius = size.maxDimension * 0.45f,
                        center = Offset(size.width * 0.1f, size.height * 0.65f)
                    )
                }
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                val isWide = maxWidth >= 720.dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = if (isWide) 40.dp else 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 920.dp)
                    ) {
                        StudioBrandHeader()

                        Spacer(modifier = Modifier.height(24.dp))

                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(28.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    HeroCopyAndCta(onOpenPhotoClick = onOpenPhotoClick)
                                }
                                HeroShowcaseCard(
                                    sample = StudioSamples.all.first(),
                                    onClick = { onSampleSelected(StudioSamples.all.first()) },
                                    modifier = Modifier.weight(1.1f)
                                )
                            }
                        } else {
                            HeroShowcaseCard(
                                sample = StudioSamples.all.first(),
                                onClick = { onSampleSelected(StudioSamples.all.first()) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            HeroCopyAndCta(onOpenPhotoClick = onOpenPhotoClick)
                        }

                        Spacer(modifier = Modifier.height(28.dp))

                        FeatureStrip()

                        Spacer(modifier = Modifier.height(30.dp))

                        Text(
                            text = stringResource(R.string.home_try_sample),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(end = 8.dp),
                            modifier = Modifier.testTag("sample_photos_row")
                        ) {
                            items(StudioSamples.all, key = { it.id }) { sample ->
                                SamplePhotoCard(
                                    sample = sample,
                                    onClick = { onSampleSelected(sample) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(28.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.home_privacy_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.78f))
                        .clickable(enabled = false, onClick = {}),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.loading_photo),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioBrandHeader() {
    val primary = MaterialTheme.colorScheme.primary
    val onBg = MaterialTheme.colorScheme.onBackground

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(38.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                    val stroke = 2.dp.toPx()
                    val arm = size.minDimension * 0.34f
                    // Top-left bracket
                    drawLine(onBg, Offset(0f, arm), Offset(0f, 0f), stroke, StrokeCap.Square)
                    drawLine(onBg, Offset(0f, 0f), Offset(arm, 0f), stroke, StrokeCap.Square)
                    // Bottom-right bracket
                    drawLine(onBg, Offset(size.width, size.height - arm), Offset(size.width, size.height), stroke, StrokeCap.Square)
                    drawLine(onBg, Offset(size.width - arm, size.height), Offset(size.width, size.height), stroke, StrokeCap.Square)
                    // Center amber aperture diamond
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.28f
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(cx, cy - r)
                        lineTo(cx + r, cy)
                        lineTo(cx, cy + r)
                        lineTo(cx - r, cy)
                        close()
                    }
                    drawPath(path, primary, style = Stroke(width = stroke))
                }
            }

            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.home_tagline),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun HeroShowcaseCard(
    sample: SamplePhoto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val amber = MaterialTheme.colorScheme.primary
    val gridColor = Color.White.copy(alpha = 0.28f)

    Surface(
        modifier = modifier
            .aspectRatio(16f / 11f)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("hero_sample_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = sample.drawableRes),
                contentDescription = stringResource(R.string.cd_hero_photo),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Bottom subtle dark vignette for legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.12f),
                            0.55f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.68f)
                        )
                    )
            )

            // Decorative darkroom crop viewfinder brackets
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                val thirdW = size.width / 3f
                val thirdH = size.height / 3f
                drawLine(gridColor, Offset(thirdW, 0f), Offset(thirdW, size.height), 0.75.dp.toPx())
                drawLine(gridColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), 0.75.dp.toPx())
                drawLine(gridColor, Offset(0f, thirdH), Offset(size.width, thirdH), 0.75.dp.toPx())
                drawLine(gridColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), 0.75.dp.toPx())

                val bLen = 16.dp.toPx()
                val bStroke = 2.5.dp.toPx()
                // Top-left
                drawLine(amber, Offset(0f, bLen), Offset(0f, 0f), bStroke, StrokeCap.Square)
                drawLine(amber, Offset(0f, 0f), Offset(bLen, 0f), bStroke, StrokeCap.Square)
                // Top-right
                drawLine(amber, Offset(size.width - bLen, 0f), Offset(size.width, 0f), bStroke, StrokeCap.Square)
                drawLine(amber, Offset(size.width, 0f), Offset(size.width, bLen), bStroke, StrokeCap.Square)
                // Bottom-left
                drawLine(amber, Offset(0f, size.height - bLen), Offset(0f, size.height), bStroke, StrokeCap.Square)
                drawLine(amber, Offset(0f, size.height), Offset(bLen, size.height), bStroke, StrokeCap.Square)
                // Bottom-right
                drawLine(amber, Offset(size.width - bLen, size.height), Offset(size.width, size.height), bStroke, StrokeCap.Square)
                drawLine(amber, Offset(size.width, size.height - bLen), Offset(size.width, size.height), bStroke, StrokeCap.Square)
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                    Text(
                        text = stringResource(R.string.home_hero_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroCopyAndCta(onOpenPhotoClick: () -> Unit) {
    Text(
        text = stringResource(R.string.home_headline),
        style = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = stringResource(R.string.home_subtitle),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(22.dp))
    Button(
        onClick = onOpenPhotoClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag("open_photo_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Icon(
            imageVector = Icons.Filled.AddPhotoAlternate,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.home_open_photo),
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun FeatureStrip() {
    val features = listOf(
        Icons.Filled.Crop to R.string.home_feature_crop,
        Icons.AutoMirrored.Filled.RotateRight to R.string.home_feature_transform,
        Icons.Filled.Tune to R.string.home_feature_adjust,
        Icons.Filled.AutoFixHigh to R.string.home_feature_filters
    )
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(features) { (icon, labelRes) ->
            FeaturePill(icon = icon, label = stringResource(labelRes))
        }
    }
}

@Composable
private fun FeaturePill(icon: ImageVector, label: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SamplePhotoCard(
    sample: SamplePhoto,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(164.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("sample_card_${sample.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Image(
                painter = painterResource(id = sample.drawableRes),
                contentDescription = stringResource(sample.titleRes),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
            )
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(
                    text = stringResource(sample.titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(sample.metaRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
