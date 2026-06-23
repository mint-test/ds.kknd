package com.example.deepseekbalance.ui.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.deepseekbalance.data.local.BalanceSnapshot
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("余额历史") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (val state = uiState) {
                is HistoryUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is HistoryUiState.Empty -> {
                    EmptyHistoryContent(modifier = Modifier.align(Alignment.Center))
                }
                is HistoryUiState.DataAvailable -> {
                    HistoryContent(
                        currencies = state.currencies,
                        selectedCurrency = state.selectedCurrency,
                        snapshots = state.snapshots,
                        lastUpdateTime = state.lastUpdateTime,
                        onSelectCurrency = { viewModel.selectCurrency(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHistoryContent(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.AutoMirrored.Filled.ShowChart,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "暂无历史数据",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "手动刷新余额后将自动记录，\n数据积累后可在此查看曲线图。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun HistoryContent(
    currencies: List<String>,
    selectedCurrency: String,
    snapshots: Map<String, List<BalanceSnapshot>>,
    lastUpdateTime: Long?,
    onSelectCurrency: (String) -> Unit
) {
    val currentSnapshots = snapshots[selectedCurrency] ?: emptyList()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Currency tabs
        if (currencies.size > 1) {
            ScrollableTabRow(
                selectedTabIndex = currencies.indexOf(selectedCurrency).coerceAtLeast(0),
                modifier = Modifier.fillMaxWidth(),
                edgePadding = 0.dp
            ) {
                currencies.forEach { currency ->
                    Tab(
                        selected = currency == selectedCurrency,
                        onClick = { onSelectCurrency(currency) },
                        text = { Text(currency) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Chart
        if (currentSnapshots.size < 2) {
            // Need at least 2 points to draw a line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (currentSnapshots.isEmpty()) "暂无数据"
                    else "仅有一个数据点，\n再多刷新几次即可看到曲线",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            BalanceChart(
                snapshots = currentSnapshots,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Legend
        ChartLegend()

        Spacer(modifier = Modifier.height(8.dp))

        // Summary
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "数据点数: ${currentSnapshots.size}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (lastUpdateTime != null) {
                val dateStr = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
                    .format(Date(lastUpdateTime))
                Text(
                    text = "最近更新: $dateStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BalanceChart(
    snapshots: List<BalanceSnapshot>,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
    ) {
        val canvasWidth = size.width
        val canvasHeight = size.height

        // Chart area margins
        val leftMargin = 50f
        val rightMargin = 16f
        val topMargin = 16f
        val bottomMargin = 36f
        val chartWidth = canvasWidth - leftMargin - rightMargin
        val chartHeight = canvasHeight - topMargin - bottomMargin

        if (chartWidth <= 0 || chartHeight <= 0) return@Canvas

        // Calculate Y range across all 3 series
        val allValues = snapshots.flatMap {
            listOf(it.totalBalance, it.grantedBalance, it.toppedUpBalance)
        }
        val minY = allValues.min()
        val maxY = allValues.max()
        val yRange = if (maxY == minY) 1.0 else maxY - minY
        val yPadding = yRange * 0.1
        val yBottom = (minY - yPadding).coerceAtLeast(0.0)
        val yTop = maxY + yPadding

        // Helper: value → canvas Y coordinate
        fun valueToY(value: Double): Float {
            val ratio = ((value - yBottom) / (yTop - yBottom)).toFloat()
            return topMargin + chartHeight * (1f - ratio)
        }

        // Helper: index → canvas X coordinate
        fun indexToX(index: Int): Float {
            val ratio = if (snapshots.size == 1) 0.5f
            else index.toFloat() / (snapshots.size - 1)
            return leftMargin + chartWidth * ratio
        }

        // Draw horizontal grid lines
        val gridLines = 4
        for (i in 0..gridLines) {
            val ratio = i.toFloat() / gridLines
            val y = topMargin + chartHeight * (1f - ratio)
            val value = yBottom + yRange * ratio

            // Grid line
            drawLine(
                color = surfaceVariant,
                start = Offset(leftMargin, y),
                end = Offset(leftMargin + chartWidth, y),
                strokeWidth = 1f
            )

            // Y label
            val label = formatChartValue(value)
            drawContext.canvas.nativeCanvas.drawText(
                label,
                4f,
                y + 5f,
                android.graphics.Paint().apply {
                    color = onSurfaceVariant.hashCode()
                    textSize = 24f
                    isAntiAlias = true
                }
            )
        }

        // Draw X axis labels (dates)
        val dateFormat = SimpleDateFormat("MM/dd", Locale.getDefault())
        val labelCount = minOf(5, snapshots.size)
        if (labelCount > 0) {
            val step = (snapshots.size - 1).toFloat() / (labelCount - 1).coerceAtLeast(1)
            for (i in 0 until labelCount) {
                val idx = (i * step).toInt().coerceIn(0, snapshots.size - 1)
                val x = indexToX(idx)
                val dateStr = dateFormat.format(Date(snapshots[idx].timestamp))
                drawContext.canvas.nativeCanvas.drawText(
                    dateStr,
                    x - 20f,
                    canvasHeight - 4f,
                    android.graphics.Paint().apply {
                        color = onSurfaceVariant.hashCode()
                        textSize = 22f
                        isAntiAlias = true
                    }
                )
            }
        }

        // Draw the 3 lines
        fun drawSeries(values: List<Double>, color: Color) {
            if (values.size < 2) return
            val path = Path()
            values.forEachIndexed { index, value ->
                val x = indexToX(index)
                val y = valueToY(value)
                if (index == 0) path.moveTo(x, y)
                else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = 3f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            // Draw data points
            values.forEachIndexed { index, value ->
                val x = indexToX(index)
                val y = valueToY(value)
                drawCircle(
                    color = color,
                    radius = 4f,
                    center = Offset(x, y)
                )
            }
        }

        drawSeries(snapshots.map { it.totalBalance }, primaryColor)
        drawSeries(snapshots.map { it.toppedUpBalance }, secondaryColor)
        drawSeries(snapshots.map { it.grantedBalance }, tertiaryColor)
    }
}

@Composable
private fun ChartLegend() {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendItem(color = primaryColor, label = "总余额")
        Spacer(modifier = Modifier.width(16.dp))
        LegendItem(color = secondaryColor, label = "充值余额")
        Spacer(modifier = Modifier.width(16.dp))
        LegendItem(color = tertiaryColor, label = "赠送余额")
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(modifier = Modifier.size(16.dp)) {
            drawCircle(color = color, radius = 5f)
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Format a balance value for Y-axis labels.
 * Values >= 1000 are shown as e.g. "1.2k".
 */
private fun formatChartValue(value: Double): String {
    return when {
        value >= 10000 -> "${"%.1f".format(Locale.US, value / 1000)}k"
        value >= 1000 -> "${"%.2f".format(Locale.US, value / 1000)}k"
        value >= 1 -> "${"%.0f".format(Locale.US, value)}"
        else -> "${"%.2f".format(Locale.US, value)}"
    }
}
