package com.example.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CurrencyFormatter

/**
 * Full-screen Blue & White Glassmorphism ambient backdrop with luminous translucent orbs.
 */
@Composable
fun GlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFFD6E8FF),
                        0.28f to Color(0xFFEAF3FF),
                        0.68f to Color(0xFFF6FAFF),
                        1.0f to Color(0xFFE4F0FF)
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top-left luminous cobalt orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x552E7BFF), Color(0x002E7BFF)),
                    center = Offset(size.width * 0.12f, size.height * 0.08f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.12f, size.height * 0.08f)
            )
            // Mid-right translucent cyan glass orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x4438BDF8), Color(0x0038BDF8)),
                    center = Offset(size.width * 0.92f, size.height * 0.34f),
                    radius = size.width * 0.58f
                ),
                radius = size.width * 0.58f,
                center = Offset(size.width * 0.92f, size.height * 0.34f)
            )
            // Lower-left soft sapphire glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x33155EEF), Color(0x00155EEF)),
                    center = Offset(size.width * 0.18f, size.height * 0.85f),
                    radius = size.width * 0.60f
                ),
                radius = size.width * 0.60f,
                center = Offset(size.width * 0.18f, size.height * 0.85f)
            )
        }
        content()
    }
}

/**
 * Frosted white glass card with specular white edge highlight and soft blue elevation.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .shadow(
            elevation = 10.dp,
            shape = shape,
            ambientColor = Color(0x28155EEF),
            spotColor = Color(0x26155EEF)
        )
        .clip(shape)
        .background(
            Brush.linearGradient(
                colors = listOf(
                    Color(0xE8FFFFFF),
                    Color(0xC9F3F8FF)
                )
            )
        )
        .border(
            width = 1.25.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xF5FFFFFF),
                    Color(0x6693C5FD),
                    Color(0xAAFFFFFF)
                )
            ),
            shape = shape
        )
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Column(
        modifier = baseModifier.padding(contentPadding),
        content = content
    )
}

/**
 * Mastercard-inspired Premium Blue Glass Balance Card displaying Available Cash Balance & Total Earned Coins.
 */
@Composable
fun MastercardGlassBalanceCard(
    availableCashRupees: Double,
    availableCoins: Long,
    totalEarnedCoins: Long,
    coinsPerRupee: Long,
    holderName: String,
    userIdShort: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 20.dp,
                shape = shape,
                ambientColor = Color(0x550A2E5C),
                spotColor = Color(0x66155EEF)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0A2E5C),
                        Color(0xFF155EEF),
                        Color(0xFF2E8BFF)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 650f)
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xCCFFFFFF),
                        Color(0x33FFFFFF),
                        Color(0x8838BDF8)
                    )
                ),
                shape = shape
            )
    ) {
        // Glass decorative card geometry (overlapping frosted waves & sheen)
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x45FFFFFF), Color(0x00FFFFFF)),
                    center = Offset(size.width * 0.85f, size.height * 0.15f),
                    radius = size.width * 0.55f
                ),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.85f, size.height * 0.15f)
            )
            drawCircle(
                color = Color(0x18FFFFFF),
                radius = size.width * 0.42f,
                center = Offset(size.width * 0.12f, size.height * 0.95f)
            )
            // Subtle glass metallic EMV chip outline on top-left
            val chipLeft = 24.dp.toPx()
            val chipTop = 22.dp.toPx()
            val chipW = 40.dp.toPx()
            val chipH = 28.dp.toPx()
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0x66FFFFFF), Color(0x22FFFFFF))
                ),
                topLeft = Offset(chipLeft, chipTop),
                size = androidx.compose.ui.geometry.Size(chipW, chipH),
                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
            )
            drawRoundRect(
                color = Color(0x99FFFFFF),
                topLeft = Offset(chipLeft, chipTop),
                size = androidx.compose.ui.geometry.Size(chipW, chipH),
                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp)
        ) {
            // Top Row: Chip spacer + Mastercard-inspired overlapping translucent circles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.width(48.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = Color(0x2EFFFFFF),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Color(0x55FFFFFF))
                    ) {
                        Text(
                            text = "$coinsPerRupee Coins = ₹1",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    // Mastercard-inspired overlapping frosted azure/white rings
                    Box(modifier = Modifier.size(width = 46.dp, height = 28.dp)) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .align(Alignment.CenterStart)
                                .clip(CircleShape)
                                .background(Color(0xD9FFFFFF))
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .align(Alignment.CenterEnd)
                                .clip(CircleShape)
                                .background(Color(0xCC38BDF8))
                                .border(1.dp, Color(0x88FFFFFF), CircleShape)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "AVAILABLE CASH BALANCE",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                color = Color(0xCCDBEAFE)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = CurrencyFormatter.formatRupees(availableCashRupees),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold
                ),
                color = PureWhite
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Frosted Glass Inner Metric Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x26FFFFFF))
                    .border(1.dp, Color(0x45FFFFFF), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "WALLET COINS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xCCDBEAFE)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = "Wallet coins",
                            tint = Color(0xFFFDE047),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = CurrencyFormatter.formatCoins(availableCoins),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                            color = PureWhite
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(28.dp)
                        .background(Color(0x44FFFFFF))
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "TOTAL EARNED COINS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xCCDBEAFE)
                    )
                    Text(
                        text = "${CurrencyFormatter.formatCoins(totalEarnedCoins)} pts",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                        color = PureWhite
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Card footer: Holder name + Masked Account ID
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ACCOUNT HOLDER",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = Color(0xAADBEAFE)
                    )
                    Text(
                        text = holderName.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhite,
                        maxLines = 1
                    )
                }
                Text(
                    text = "•••• ${userIdShort.takeLast(4).uppercase()}",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMono,
                        letterSpacing = 1.5.sp
                    ),
                    color = Color(0xE6FFFFFF)
                )
            }
        }
    }
}

/**
 * Large rounded glowing "WATCH ADS & EARN" primary action button with spring press physics.
 */
@Composable
fun PrimaryWatchAdsButton(
    coinsPerAd: Long,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 450f),
        label = "watch_ads_scale"
    )
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .shadow(
                elevation = if (enabled) 16.dp else 4.dp,
                shape = shape,
                ambientColor = AzurePrimary,
                spotColor = AzurePrimary
            )
            .clip(shape)
            .background(
                if (enabled) {
                    Brush.horizontalGradient(
                        colors = listOf(AzurePrimary, AzureVibrant, CyanGlow)
                    )
                } else {
                    Brush.horizontalGradient(
                        colors = listOf(SlateSoft, OutlineMist)
                    )
                }
            )
            .border(1.2.dp, Color(0x99FFFFFF), shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = PureWhite),
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag("watch_ads_earn_button")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0x33FFFFFF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircleFilled,
                        contentDescription = "Watch ads and earn",
                        tint = PureWhite,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = "WATCH ADS & EARN",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        ),
                        color = PureWhite
                    )
                    Text(
                        text = "Complete eligible rewarded ad",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xE6EFF6FF)
                    )
                }
            }
            Surface(
                color = PureWhite,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "+$coinsPerAd Coins",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold
                    ),
                    color = AzurePrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun StatusBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (label.uppercase()) {
        "COMPLETED", "VERIFIED", "ACTIVE" -> EmeraldSoftBg to EmeraldSuccess
        "PENDING", "OPEN" -> AmberSoftBg to AmberGold
        "PROCESSING" -> IndigoSoftBg to IndigoProcessing
        "REJECTED", "SUSPENDED", "FLAGGED" -> CoralSoftBg to CoralDanger
        else -> AzureIce to AzurePrimary
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun GlassDisclosureBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xA6EFF6FF))
            .border(1.dp, Color(0xCCBFDBFE), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = "Policy disclosure",
            tint = AzurePrimary,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = SlateMuted
        )
    }
}
