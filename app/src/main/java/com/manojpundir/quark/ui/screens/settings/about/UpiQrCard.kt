package com.manojpundir.quark.ui.screens.settings.about

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.manojpundir.quark.R

private val CardPadding = 20.dp
private val CardSpacing = 16.dp
private val HeaderSpacing = 10.dp
private val AvatarSize = 36.dp
private val QrMaxSize = 240.dp
private val QrFramePadding = 12.dp
private val CenterHaloSize = 44.dp
private val CenterBadgeSize = 36.dp
private val CenterIconSize = 20.dp
private val BorderWidth = 1.dp
private const val QUIET_ZONE_MODULES = 4
private const val FINDER_SIZE_MODULES = 7
private const val MODULE_CORNER_FACTOR = 0.28f
private const val FINDER_OUTER_CORNER_FACTOR = 1.8f
private const val FINDER_MIDDLE_CORNER_FACTOR = 1.2f
private const val FINDER_INNER_CORNER_FACTOR = 0.8f
private const val CENTER_CLEAR_RATIO = 0.22f

/** Native Material 3 card displaying a crisp vector-drawn UPI QR code generated with ZXing. */
@Composable
internal fun UpiQrCard(
    payeeName: String,
    upiUri: String,
    modifier: Modifier = Modifier,
) {
    val qrDescription = stringResource(R.string.donation_upi_qr_desc)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(BorderWidth, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(CardPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CardSpacing),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HeaderSpacing),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(AvatarSize),
                )
                Column {
                    Text(
                        text = payeeName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.donations_upi),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Surface(
                modifier = Modifier.widthIn(max = QrMaxSize).fillMaxWidth().aspectRatio(1f),
                shape = MaterialTheme.shapes.large,
                color = Color.White,
                border = BorderStroke(BorderWidth, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(QrFramePadding)
                            .semantics { contentDescription = qrDescription },
                    contentAlignment = Alignment.Center,
                ) {
                    StyledUpiQrCanvas(
                        payload = upiUri,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier.size(CenterHaloSize).background(Color.White, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            modifier = Modifier.size(CenterBadgeSize),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.VolunteerActivism,
                                    contentDescription = null,
                                    modifier = Modifier.size(CenterIconSize),
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.donation_upi_scan_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun StyledUpiQrCanvas(
    payload: String,
    modifier: Modifier = Modifier,
) {
    val matrix = remember(payload) { encodeQrMatrix(payload) } ?: return
    val moduleColor = Color.Black
    val backgroundColor = Color.White

    Canvas(modifier = modifier) {
        val count = matrix.width
        val totalModules = count + QUIET_ZONE_MODULES * 2
        val moduleSize = minOf(size.width, size.height) / totalModules
        val offsetX = (size.width - moduleSize * totalModules) / 2f
        val offsetY = (size.height - moduleSize * totalModules) / 2f
        val startX = offsetX + QUIET_ZONE_MODULES * moduleSize
        val startY = offsetY + QUIET_ZONE_MODULES * moduleSize

        val centerStart = count * (0.5f - CENTER_CLEAR_RATIO / 2f)
        val centerEnd = count * (0.5f + CENTER_CLEAR_RATIO / 2f)

        val dotCorner = CornerRadius(moduleSize * MODULE_CORNER_FACTOR, moduleSize * MODULE_CORNER_FACTOR)
        val dotSize = Size(moduleSize * 0.96f, moduleSize * 0.96f)
        val dotInset = moduleSize * 0.02f

        for (y in 0 until count) {
            for (x in 0 until count) {
                if (!matrix.get(x, y)) continue
                if (isInFinderPattern(x, y, count)) continue
                if (x >= centerStart && x < centerEnd && y >= centerStart && y < centerEnd) continue
                drawRoundRect(
                    color = moduleColor,
                    topLeft = Offset(startX + x * moduleSize + dotInset, startY + y * moduleSize + dotInset),
                    size = dotSize,
                    cornerRadius = dotCorner,
                )
            }
        }

        drawFinderPattern(startX, startY, moduleSize, moduleColor, backgroundColor)
        drawFinderPattern(startX + (count - FINDER_SIZE_MODULES) * moduleSize, startY, moduleSize, moduleColor, backgroundColor)
        drawFinderPattern(startX, startY + (count - FINDER_SIZE_MODULES) * moduleSize, moduleSize, moduleColor, backgroundColor)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFinderPattern(
    left: Float,
    top: Float,
    moduleSize: Float,
    moduleColor: Color,
    backgroundColor: Color,
) {
    val outer = moduleSize * FINDER_SIZE_MODULES
    val middle = moduleSize * 5f
    val inner = moduleSize * 3f

    drawRoundRect(
        color = moduleColor,
        topLeft = Offset(left, top),
        size = Size(outer, outer),
        cornerRadius = CornerRadius(moduleSize * FINDER_OUTER_CORNER_FACTOR, moduleSize * FINDER_OUTER_CORNER_FACTOR),
    )
    drawRoundRect(
        color = backgroundColor,
        topLeft = Offset(left + moduleSize, top + moduleSize),
        size = Size(middle, middle),
        cornerRadius = CornerRadius(moduleSize * FINDER_MIDDLE_CORNER_FACTOR, moduleSize * FINDER_MIDDLE_CORNER_FACTOR),
    )
    drawRoundRect(
        color = moduleColor,
        topLeft = Offset(left + moduleSize * 2f, top + moduleSize * 2f),
        size = Size(inner, inner),
        cornerRadius = CornerRadius(moduleSize * FINDER_INNER_CORNER_FACTOR, moduleSize * FINDER_INNER_CORNER_FACTOR),
    )
}

private fun isInFinderPattern(
    x: Int,
    y: Int,
    count: Int,
): Boolean {
    val inTopLeft = x < FINDER_SIZE_MODULES && y < FINDER_SIZE_MODULES
    val inTopRight = x >= count - FINDER_SIZE_MODULES && y < FINDER_SIZE_MODULES
    val inBottomLeft = x < FINDER_SIZE_MODULES && y >= count - FINDER_SIZE_MODULES
    return inTopLeft || inTopRight || inBottomLeft
}

private fun encodeQrMatrix(text: String): BitMatrix? =
    runCatching {
        val hints =
            mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
                EncodeHintType.MARGIN to 0,
            )
        QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, hints)
    }.getOrNull()
