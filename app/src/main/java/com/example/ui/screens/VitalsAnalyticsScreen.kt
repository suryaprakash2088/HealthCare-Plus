package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HealthMetricEntity
import com.example.data.model.MetricType
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun VitalsAnalyticsScreen(
    healthMetrics: List<HealthMetricEntity>,
    onAddMetric: (HealthMetricEntity) -> Unit
) {
    var selectedMetricType by remember { mutableStateOf(MetricType.BLOOD_PRESSURE) }
    var selectedRangeDays by remember { mutableIntStateOf(14) }
    var selectedDataPointIndex by remember { mutableStateOf<Int?>(null) }
    var showLogDialog by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("MMM dd", Locale.getDefault()) }

    // Filter metrics by type and time range, sorted chronologically for trends
    val typeMetrics = remember(healthMetrics, selectedMetricType, selectedRangeDays) {
        val cutoff = System.currentTimeMillis() - (selectedRangeDays * 86400000L)
        healthMetrics
            .filter { it.metricType == selectedMetricType && it.measuredAt >= cutoff }
            .sortedBy { it.measuredAt }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("screen_vitals_trends")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Vitals Health Trends",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Interactive Compose charts backed by Room database",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = { showLogDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("btn_log_vital_reading")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Log", fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Metric Category Selector Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(MetricType.values().toList()) { metric ->
                FilterChip(
                    selected = selectedMetricType == metric,
                    onClick = {
                        selectedMetricType = metric
                        selectedDataPointIndex = null
                    },
                    label = { Text(metricDisplayName(metric), fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("chip_metric_${metric.name}")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Time Range Filter Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Time Range:",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.outline
            )
            listOf(7 to "7D", 14 to "14D", 30 to "30D", 90 to "90D").forEach { (days, label) ->
                Surface(
                    color = if (selectedRangeDays == days) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            selectedRangeDays = days
                            selectedDataPointIndex = null
                        }
                        .testTag("btn_range_$label")
                ) {
                    Text(
                        text = label,
                        color = if (selectedRangeDays == days) Color.White else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // VISUAL TREND CHART CARD
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_vitals_canvas_chart"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        val latest = typeMetrics.lastOrNull()
                        val valueDisplay = if (latest != null) {
                            if (latest.secondaryValue != null) {
                                "${latest.primaryValue.toInt()}/${latest.secondaryValue.toInt()} ${latest.unit}"
                            } else {
                                "${latest.primaryValue} ${latest.unit}"
                            }
                        } else {
                            "No Data"
                        }

                        Text(
                            text = "Latest: $valueDisplay",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (latest != null) "Status: ${latest.statusNote}" else "Add readings to track progress",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Surface(
                        color = StatusSuccessContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusSuccess, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Target Corridor", fontSize = 10.sp, color = StatusSuccess, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Legend Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChartLegendItem(
                        color = MaterialTheme.colorScheme.primary,
                        label = if (selectedMetricType == MetricType.BLOOD_PRESSURE) "Systolic" else metricDisplayName(selectedMetricType)
                    )
                    if (selectedMetricType == MetricType.BLOOD_PRESSURE) {
                        ChartLegendItem(color = StatusInfo, label = "Diastolic")
                    }
                    ChartLegendItem(color = Color(0xFF10B981), label = "Normal Range")
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Custom Interactive Compose Chart with Y & X Axes
                if (typeMetrics.isNotEmpty()) {
                    VitalsChartWithAxes(
                        metrics = typeMetrics,
                        metricType = selectedMetricType,
                        selectedIndex = selectedDataPointIndex,
                        dateFormat = dateFormat,
                        onPointSelected = { selectedDataPointIndex = it }
                    )

                    // Selected point inspection detail
                    if (selectedDataPointIndex != null && selectedDataPointIndex!! in typeMetrics.indices) {
                        val pt = typeMetrics[selectedDataPointIndex!!]
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_selected_vital_point")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Selected: ${dateFormat.format(Date(pt.measuredAt))} • ${pt.source}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    val valText = if (pt.secondaryValue != null) {
                                        "${pt.primaryValue.toInt()}/${pt.secondaryValue.toInt()} ${pt.unit}"
                                    } else {
                                        "${pt.primaryValue} ${pt.unit}"
                                    }
                                    Text(valText, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                }
                                Surface(color = StatusSuccess, shape = RoundedCornerShape(4.dp)) {
                                    Text(
                                        text = pt.statusNote,
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No entries recorded in selected range.",
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // STATISTICAL SUMMARY TILES
        if (typeMetrics.isNotEmpty()) {
            val avg = typeMetrics.map { it.primaryValue }.average()
            val maxVal = typeMetrics.maxOf { it.primaryValue }
            val minVal = typeMetrics.minOf { it.primaryValue }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile(
                    title = "Average",
                    value = String.format(Locale.US, "%.1f", avg),
                    unit = typeMetrics.first().unit,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    title = "Peak High",
                    value = String.format(Locale.US, "%.1f", maxVal),
                    unit = typeMetrics.first().unit,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    title = "Lowest",
                    value = String.format(Locale.US, "%.1f", minVal),
                    unit = typeMetrics.first().unit,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // CLINICAL INSIGHTS CARD
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Clinical Target Adherence",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Trend lines are dynamically computed from your encrypted local Room database readings. Tap any point on the graph to inspect details.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // RECENT READINGS LOG
        Text(
            text = "Historical Measurements (${typeMetrics.size})",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )

        Spacer(modifier = Modifier.height(8.dp))

        typeMetrics.reversed().forEach { reading ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        val readingVal = if (reading.secondaryValue != null) {
                            "${reading.primaryValue.toInt()}/${reading.secondaryValue.toInt()} ${reading.unit}"
                        } else {
                            "${reading.primaryValue} ${reading.unit}"
                        }
                        Text(readingVal, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${dateFormat.format(Date(reading.measuredAt))} • Source: ${reading.source}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    Surface(
                        color = StatusSuccessContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = reading.statusNote,
                            color = StatusSuccess,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))
    }

    if (showLogDialog) {
        LogVitalMetricDialog(
            initialType = selectedMetricType,
            onDismiss = { showLogDialog = false },
            onConfirm = { metric ->
                onAddMetric(metric)
                selectedMetricType = metric.metricType
                selectedDataPointIndex = null
                showLogDialog = false
            }
        )
    }
}

@Composable
fun DashboardVitalsTrendPreview(
    healthMetrics: List<HealthMetricEntity>,
    onOpenFullTrends: () -> Unit,
    modifier: Modifier = Modifier
) {
    var previewType by remember { mutableStateOf(MetricType.BLOOD_PRESSURE) }
    val dateFormat = remember { SimpleDateFormat("MMM dd", Locale.getDefault()) }

    val chartMetrics = remember(healthMetrics, previewType) {
        healthMetrics
            .filter { it.metricType == previewType }
            .sortedBy { it.measuredAt }
            .takeLast(8)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_dashboard_vitals_trend_preview"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ShowChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Room Vitals Trend",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        MetricType.BLOOD_PRESSURE to "BP",
                        MetricType.HEART_RATE to "HR"
                    ).forEach { (type, shortLabel) ->
                        val active = previewType == type
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { previewType = type }
                                .testTag("chip_preview_${type.name}")
                        ) {
                            Text(
                                text = shortLabel,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (chartMetrics.isNotEmpty()) {
                val latest = chartMetrics.last()
                val latestLabel = if (latest.secondaryValue != null) {
                    "${latest.primaryValue.toInt()}/${latest.secondaryValue.toInt()} ${latest.unit}"
                } else {
                    "${latest.primaryValue} ${latest.unit}"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${metricDisplayName(previewType)}: $latestLabel",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${chartMetrics.size} readings",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                VitalsChartWithAxes(
                    metrics = chartMetrics,
                    metricType = previewType,
                    selectedIndex = null,
                    dateFormat = dateFormat,
                    chartHeightDp = 130,
                    onPointSelected = { onOpenFullTrends() }
                )
            } else {
                Text(
                    text = "No ${metricDisplayName(previewType)} readings logged yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
fun VitalsChartWithAxes(
    metrics: List<HealthMetricEntity>,
    metricType: MetricType,
    selectedIndex: Int?,
    dateFormat: SimpleDateFormat,
    chartHeightDp: Int = 200,
    onPointSelected: (Int) -> Unit
) {
    val primaryValues = metrics.map { it.primaryValue.toFloat() }
    val secondaryValues = metrics.mapNotNull { it.secondaryValue?.toFloat() }
    val minVal = min(primaryValues.minOrNull() ?: 60f, secondaryValues.minOrNull() ?: 60f) * 0.9f
    val maxVal = max(primaryValues.maxOrNull() ?: 140f, secondaryValues.maxOrNull() ?: 140f) * 1.1f
    val midVal = (minVal + maxVal) / 2f

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeightDp.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Y-Axis Numeric Ticks
            Column(
                modifier = Modifier
                    .width(38.dp)
                    .fillMaxHeight()
                    .padding(top = 12.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = maxVal.roundToInt().toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.outline
                )
                Text(
                    text = midVal.roundToInt().toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.outline
                )
                Text(
                    text = minVal.roundToInt().toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                InteractiveVitalsCanvas(
                    metrics = metrics,
                    metricType = metricType,
                    selectedIndex = selectedIndex,
                    onPointSelected = onPointSelected
                )
            }
        }

        // X-Axis Date Labels
        if (metrics.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 44.dp, top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = dateFormat.format(Date(metrics.first().measuredAt)),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.outline
                )
                if (metrics.size >= 3) {
                    Text(
                        text = dateFormat.format(Date(metrics[metrics.size / 2].measuredAt)),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                if (metrics.size >= 2) {
                    Text(
                        text = dateFormat.format(Date(metrics.last().measuredAt)),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}

@Composable
fun InteractiveVitalsCanvas(
    metrics: List<HealthMetricEntity>,
    metricType: MetricType,
    selectedIndex: Int?,
    onPointSelected: (Int) -> Unit
) {
    if (metrics.isEmpty()) return

    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryValues = metrics.map { it.primaryValue.toFloat() }
    val secondaryValues = metrics.mapNotNull { it.secondaryValue?.toFloat() }

    val minVal = min(primaryValues.minOrNull() ?: 60f, secondaryValues.minOrNull() ?: 60f) * 0.9f
    val maxVal = max(primaryValues.maxOrNull() ?: 140f, secondaryValues.maxOrNull() ?: 140f) * 1.1f
    val range = if (maxVal > minVal) maxVal - minVal else 1f

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(metrics) {
                detectTapGestures { offset ->
                    if (metrics.size == 1) {
                        onPointSelected(0)
                    } else {
                        val stepX = size.width / (metrics.size - 1)
                        val clickedIndex = (offset.x / stepX).roundToInt().coerceIn(0, metrics.size - 1)
                        onPointSelected(clickedIndex)
                    }
                }
            }
    ) {
        val width = size.width
        val height = size.height
        val paddingBottom = 20.dp.toPx()
        val paddingTop = 12.dp.toPx()
        val availableHeight = (height - paddingTop - paddingBottom).coerceAtLeast(1f)
        val stepX = if (metrics.size > 1) width / (metrics.size - 1) else 0f

        fun pointX(index: Int): Float = if (metrics.size == 1) width / 2f else index * stepX
        fun pointY(value: Float): Float = paddingTop + availableHeight * (1f - (value - minVal) / range)

        // 1. Draw Target Normal Corridor Band
        val (targetMin, targetMax) = when (metricType) {
            MetricType.BLOOD_PRESSURE -> Pair(90f, 120f)
            MetricType.HEART_RATE -> Pair(60f, 100f)
            MetricType.BLOOD_SUGAR -> Pair(70f, 100f)
            MetricType.SPO2 -> Pair(95f, 100f)
            MetricType.WEIGHT -> Pair(65f, 80f)
        }
        val targetYTop = pointY(targetMax).coerceIn(paddingTop, height - paddingBottom)
        val targetYBottom = pointY(targetMin).coerceIn(paddingTop, height - paddingBottom)
        drawRect(
            color = Color(0xFF10B981).copy(alpha = 0.09f),
            topLeft = Offset(0f, targetYTop),
            size = Size(width, (targetYBottom - targetYTop).coerceAtLeast(8f))
        )

        // 2. Draw Horizontal Grid Lines
        for (i in 0..4) {
            val y = paddingTop + availableHeight * (i / 4f)
            drawLine(
                color = Color.LightGray.copy(alpha = 0.35f),
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        // 3. Draw Primary Spline Line & Gradient Fill (when > 1 points)
        if (metrics.size > 1) {
            val primaryPath = Path()
            val fillPath = Path()

            metrics.forEachIndexed { i, pt ->
                val x = pointX(i)
                val y = pointY(pt.primaryValue.toFloat())

                if (i == 0) {
                    primaryPath.moveTo(x, y)
                    fillPath.moveTo(x, height - paddingBottom)
                    fillPath.lineTo(x, y)
                } else {
                    val prevX = pointX(i - 1)
                    val prevY = pointY(metrics[i - 1].primaryValue.toFloat())
                    val cX1 = prevX + (x - prevX) / 2f
                    val cX2 = prevX + (x - prevX) / 2f
                    primaryPath.cubicTo(cX1, prevY, cX2, y, x, y)
                    fillPath.cubicTo(cX1, prevY, cX2, y, x, y)
                }
            }
            fillPath.lineTo(width, height - paddingBottom)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.25f),
                        primaryColor.copy(alpha = 0.02f)
                    ),
                    startY = paddingTop,
                    endY = height - paddingBottom
                )
            )

            drawPath(
                path = primaryPath,
                color = primaryColor,
                style = Stroke(width = 3.dp.toPx())
            )

            // Blood Pressure Diastolic Curve
            if (metricType == MetricType.BLOOD_PRESSURE) {
                val diastolicPath = Path()
                metrics.forEachIndexed { i, pt ->
                    val dia = pt.secondaryValue?.toFloat() ?: 75f
                    val x = pointX(i)
                    val y = pointY(dia)
                    if (i == 0) {
                        diastolicPath.moveTo(x, y)
                    } else {
                        val prevX = pointX(i - 1)
                        val prevY = pointY(metrics[i - 1].secondaryValue?.toFloat() ?: 75f)
                        val cX1 = prevX + (x - prevX) / 2f
                        val cX2 = prevX + (x - prevX) / 2f
                        diastolicPath.cubicTo(cX1, prevY, cX2, y, x, y)
                    }
                }
                drawPath(
                    path = diastolicPath,
                    color = StatusInfo,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }

        // 4. Draw Point Circles & Highlight Indicator
        metrics.forEachIndexed { i, pt ->
            val x = pointX(i)
            val y = pointY(pt.primaryValue.toFloat())
            val isSelected = (i == selectedIndex)

            if (isSelected) {
                drawLine(
                    color = primaryColor.copy(alpha = 0.5f),
                    start = Offset(x, paddingTop),
                    end = Offset(x, height - paddingBottom),
                    strokeWidth = 1.5.dp.toPx()
                )
                drawCircle(
                    color = primaryColor.copy(alpha = 0.25f),
                    radius = 9.dp.toPx(),
                    center = Offset(x, y)
                )
            }

            drawCircle(
                color = Color.White,
                radius = 5.dp.toPx(),
                center = Offset(x, y)
            )
            drawCircle(
                color = primaryColor,
                radius = 3.5.dp.toPx(),
                center = Offset(x, y)
            )

            if (metricType == MetricType.BLOOD_PRESSURE && pt.secondaryValue != null) {
                val diaY = pointY(pt.secondaryValue.toFloat())
                drawCircle(
                    color = Color.White,
                    radius = 4.dp.toPx(),
                    center = Offset(x, diaY)
                )
                drawCircle(
                    color = StatusInfo,
                    radius = 2.5.dp.toPx(),
                    center = Offset(x, diaY)
                )
            }
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun LogVitalMetricDialog(
    initialType: MetricType,
    onDismiss: () -> Unit,
    onConfirm: (HealthMetricEntity) -> Unit
) {
    var selectedType by remember { mutableStateOf(initialType) }
    var primaryVal by remember(selectedType) {
        mutableStateOf(
            when (selectedType) {
                MetricType.BLOOD_PRESSURE -> "118"
                MetricType.HEART_RATE -> "72"
                MetricType.BLOOD_SUGAR -> "95"
                MetricType.SPO2 -> "99"
                MetricType.WEIGHT -> "74.5"
            }
        )
    }
    var secondaryVal by remember { mutableStateOf("76") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Vital Reading", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Select Metric Type:", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MetricType.values().toList()) { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(metricDisplayName(type), fontSize = 11.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = primaryVal,
                    onValueChange = { primaryVal = it },
                    label = {
                        Text(
                            if (selectedType == MetricType.BLOOD_PRESSURE) "Systolic (mmHg)"
                            else "${metricDisplayName(selectedType)} (${metricUnit(selectedType)})"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_analytics_primary")
                )

                if (selectedType == MetricType.BLOOD_PRESSURE) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = secondaryVal,
                        onValueChange = { secondaryVal = it },
                        label = { Text("Diastolic (mmHg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("input_analytics_secondary")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = primaryVal.toDoubleOrNull() ?: return@Button
                    val s = if (selectedType == MetricType.BLOOD_PRESSURE) secondaryVal.toDoubleOrNull() ?: 78.0 else null
                    val status = when (selectedType) {
                        MetricType.BLOOD_PRESSURE -> if (p <= 120) "Optimal" else "Elevated"
                        MetricType.HEART_RATE -> if (p in 60.0..100.0) "Normal (60-100)" else "Review"
                        MetricType.BLOOD_SUGAR -> if (p < 100) "Fasting Normal" else "Slightly Elevated"
                        MetricType.SPO2 -> if (p >= 95) "Normal (95-100%)" else "Low SpO2"
                        MetricType.WEIGHT -> "Logged"
                    }
                    onConfirm(
                        HealthMetricEntity(
                            patientId = "pat_default_01",
                            metricType = selectedType,
                            primaryValue = p,
                            secondaryValue = s,
                            unit = metricUnit(selectedType),
                            source = "PATIENT_ENTERED",
                            statusNote = status
                        )
                    )
                },
                modifier = Modifier.testTag("btn_confirm_analytics_metric")
            ) {
                Text("Save to Room")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun StatTile(
    title: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                    fontSize = 10.sp
                )
            }
        }
    }
}

private fun metricDisplayName(metric: MetricType): String = when (metric) {
    MetricType.BLOOD_PRESSURE -> "Blood Pressure"
    MetricType.HEART_RATE -> "Heart Rate"
    MetricType.BLOOD_SUGAR -> "Blood Sugar"
    MetricType.SPO2 -> "Oxygen (SpO2)"
    MetricType.WEIGHT -> "Body Weight"
}

private fun metricUnit(metric: MetricType): String = when (metric) {
    MetricType.BLOOD_PRESSURE -> "mmHg"
    MetricType.HEART_RATE -> "BPM"
    MetricType.BLOOD_SUGAR -> "mg/dL"
    MetricType.SPO2 -> "%"
    MetricType.WEIGHT -> "kg"
}
