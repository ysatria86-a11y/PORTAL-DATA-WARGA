package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AgeBucketCount
import com.example.data.model.AgeGroup
import kotlin.math.ceil

@Composable
fun AgeDistributionChartCard(
    ageDistribution: List<AgeBucketCount>,
    unknownAgeCount: Int,
    onSelectAgeGroup: (AgeGroup) -> Unit,
    modifier: Modifier = Modifier
) {
    val buckets = remember(ageDistribution) {
        if (ageDistribution.isEmpty()) AgeGroup.entries.map { AgeBucketCount(it) } else ageDistribution
    }
    val totalWithAge = remember(buckets) { buckets.sumOf { it.count } }
    val defaultSelected = remember(buckets) {
        buckets.maxByOrNull { it.count }?.group ?: AgeGroup.DEWASA_MUDA
    }
    var selectedGroup by remember(defaultSelected) { mutableStateOf(defaultSelected) }
    val selectedBucket = remember(buckets, selectedGroup) {
        buckets.firstOrNull { it.group == selectedGroup } ?: buckets.first()
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("age_distribution_chart_card"),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Distribusi Umur Warga",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val subtitle = buildString {
                        append("$totalWithAge warga terdata berdasarkan tanggal lahir")
                        if (unknownAgeCount > 0) {
                            append(" • $unknownAgeCount tanpa tgl lahir")
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.BarChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (totalWithAge == 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "Belum ada data tanggal lahir warga untuk ditampilkan pada grafik batang.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                }
            } else {
                AgeDistributionBarChartCanvas(
                    buckets = buckets,
                    selectedGroup = selectedGroup,
                    onSelectBar = { selectedGroup = it }
                )

                val percentage = if (totalWithAge > 0) (selectedBucket.count * 100) / totalWithAge else 0
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${selectedBucket.group.label} • ${selectedBucket.count} warga ($percentage%)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Laki-laki: ${selectedBucket.maleCount} • Perempuan: ${selectedBucket.femaleCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = { onSelectAgeGroup(selectedBucket.group) },
                            modifier = Modifier.testTag("filter_by_selected_age_button")
                        ) {
                            Text("Lihat Warga")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgeDistributionBarChartCanvas(
    buckets: List<AgeBucketCount>,
    selectedGroup: AgeGroup,
    onSelectBar: (AgeGroup) -> Unit
) {
    val rawMax = remember(buckets) { (buckets.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1) }
    val scaleMax = remember(rawMax) {
        when {
            rawMax <= 4 -> 4
            rawMax % 2 == 1 -> rawMax + 1
            else -> ceil(rawMax.toDouble() / 2.0).toInt() * 2
        }
    }
    val midTick = scaleMax / 2

    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    val primaryTop = MaterialTheme.colorScheme.tertiary
    val primaryBottom = MaterialTheme.colorScheme.primary
    val secondaryTop = MaterialTheme.colorScheme.secondary
    val secondaryBottom = MaterialTheme.colorScheme.primary
    val selectedStroke = MaterialTheme.colorScheme.onSurface

    val animatedFractions = buckets.map { bucket ->
        val fraction by animateFloatAsState(
            targetValue = (bucket.count.toFloat() / scaleMax.toFloat()).coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            label = "age_bar_height_${bucket.group.name}"
        )
        fraction
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Count labels cleanly centered above each column
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            buckets.forEach { bucket ->
                val isSelected = bucket.group == selectedGroup
                Text(
                    text = bucket.count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Y-axis ticks + Canvas Bars + Interactive Tap Overlays
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier
                    .width(28.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = scaleMax.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 6.dp)
                )
                Text(
                    text = midTick.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 6.dp)
                )
                Text(
                    text = "0",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 6.dp)
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val chartWidth = size.width
                    val chartHeight = size.height
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                    // Horizontal dashed guide lines at max, mid, and solid baseline at 0
                    listOf(0f, chartHeight / 2f).forEach { y ->
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(chartWidth, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, chartHeight - 1.dp.toPx()),
                        end = Offset(chartWidth, chartHeight - 1.dp.toPx()),
                        strokeWidth = 1.2.dp.toPx()
                    )

                    val count = buckets.size.coerceAtLeast(1)
                    val gapPx = 6.dp.toPx()
                    val slotWidth = (chartWidth - gapPx * (count - 1)) / count
                    val barWidth = (slotWidth * 0.68f).coerceAtMost(42.dp.toPx())
                    val cornerRadiusPx = 7.dp.toPx()

                    buckets.forEachIndexed { index, bucket ->
                        val slotLeft = index * (slotWidth + gapPx)
                        val barLeft = slotLeft + (slotWidth - barWidth) / 2f
                        val isSelected = bucket.group == selectedGroup

                        // Subtle background column track
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(barLeft, 0f),
                            size = Size(barWidth, chartHeight),
                            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
                        )

                        val fraction = animatedFractions[index]
                        if (fraction > 0f) {
                            val barHeight = (fraction * chartHeight).coerceAtLeast(6.dp.toPx())
                            val barTop = chartHeight - barHeight
                            val brush = if (bucket.group == AgeGroup.BALITA || bucket.group == AgeGroup.LANSIA) {
                                Brush.verticalGradient(
                                    colors = listOf(secondaryTop, secondaryBottom),
                                    startY = barTop,
                                    endY = chartHeight
                                )
                            } else {
                                Brush.verticalGradient(
                                    colors = listOf(primaryTop, primaryBottom),
                                    startY = barTop,
                                    endY = chartHeight
                                )
                            }

                            drawRoundRect(
                                brush = brush,
                                topLeft = Offset(barLeft, barTop),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx)
                            )

                            if (isSelected) {
                                drawRoundRect(
                                    color = selectedStroke.copy(alpha = 0.85f),
                                    topLeft = Offset(barLeft, barTop),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                                    style = Stroke(width = 1.8.dp.toPx())
                                )
                            }
                        }
                    }
                }

                // Transparent full-column touch targets (>= 48.dp tall) for bar selection
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    buckets.forEach { bucket ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .semantics {
                                    contentDescription =
                                        "Kelompok umur ${bucket.group.label}: ${bucket.count} warga"
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { onSelectBar(bucket.group) }
                                )
                                .testTag("age_bar_${bucket.group.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // X-axis age bracket labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            buckets.forEach { bucket ->
                val isSelected = bucket.group == selectedGroup
                Text(
                    text = bucket.group.shortRange,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
