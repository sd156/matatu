package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.GameRuleSettings
import com.example.model.PlayingCard
import com.example.model.Rank
import com.example.model.Suit
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.CardEdge
import com.example.ui.theme.CharcoalSuit
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonSuit
import com.example.ui.theme.FeltDeep
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.IvoryWarm
import com.example.ui.theme.JadeWin
import com.example.ui.theme.PlayfairDisplayFontFamily

@Composable
fun PlayingCardFace(
    card: PlayingCard,
    width: Dp = 74.dp,
    height: Dp = 108.dp,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    isCutCard: Boolean = false,
    isDimmed: Boolean = false,
    rules: GameRuleSettings? = null,
    showPowerTag: Boolean = true
) {
    val suitColor = if (card.suit.isRed) CrimsonSuit else CharcoalSuit
    val shape = RoundedCornerShape(10.dp)
    val scale = (width.value / 74f).coerceIn(0.62f, 1.35f)

    val borderStroke = when {
        isCutCard -> BorderStroke(2.2.dp, BrassGoldBright)
        isHighlighted -> BorderStroke(2.2.dp, BrassGold)
        else -> BorderStroke(1.dp, CardEdge)
    }

    val powerBadge = if (showPowerTag && rules != null) {
        when {
            card.isJoker && rules.enableJokers -> {
                if (rules.jokerPower.cards > 0) "+${rules.jokerPower.cards}" to CrimsonAlert
                else "WILD" to BrassGold
            }
            card.isAceOfSpades && rules.enableAceSpadesShield -> "SHIELD" to BrassGold
            card.rank == Rank.ACE && rules.enableWildAce -> "WILD" to BrassGold
            card.rank == Rank.TWO && rules.enablePickTwo -> "+2" to CrimsonAlert
            card.rank == Rank.THREE && rules.enablePickThree -> "+3" to CrimsonAlert
            card.isSkipCard(rules.enableSkipCards) -> "SKIP" to JadeWin
            else -> null
        }
    } else null

    val cardBgBrush = Brush.linearGradient(
        colors = when {
            card.isJoker && card.suit.isRed -> listOf(Color(0xFFFFF8F2), Color(0xFFF6E0D6))
            card.isJoker -> listOf(Color(0xFFF8F9FC), Color(0xFFE2E6F0))
            card.isAceOfSpades -> listOf(Color(0xFFFFFDF7), Color(0xFFF3EAD3))
            else -> listOf(IvoryCream, IvoryWarm)
        }
    )

    Surface(
        modifier = modifier
            .width(width)
            .height(height)
            .then(
                if (isHighlighted || isCutCard) {
                    Modifier.border(
                        width = 1.dp,
                        color = BrassGoldBright.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp)
                    )
                } else Modifier
            ),
        shape = shape,
        shadowElevation = if (isHighlighted || isCutCard) 12.dp else 5.dp,
        border = borderStroke,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(cardBgBrush)
                .drawBehind {
                    // Subtle inner gilded hairline frame for luxury cards
                    if (card.isAceOfSpades || isCutCard) {
                        drawRoundRect(
                            color = BrassGold.copy(alpha = 0.45f),
                            topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
                            size = androidx.compose.ui.geometry.Size(
                                size.width - 8.dp.toPx(),
                                size.height - 8.dp.toPx()
                            ),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(7.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }
        ) {
            // Top-left corner index
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = (5 * scale).dp, top = (3 * scale).dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = card.rank.label,
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (16 * scale).sp,
                    lineHeight = (17 * scale).sp,
                    color = suitColor
                )
                Text(
                    text = card.suit.symbol,
                    fontSize = (11 * scale).sp,
                    lineHeight = (11 * scale).sp,
                    color = suitColor
                )
            }

            // Center emblem
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = (2 * scale).dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    card.isJoker -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size((38 * scale).dp)
                                    .background(
                                        (if (card.suit.isRed) CrimsonSuit else CharcoalSuit).copy(alpha = 0.14f),
                                        CircleShape
                                    )
                                    .border(1.4.dp, BrassGold, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "★",
                                    fontSize = (24 * scale).sp,
                                    color = if (card.suit.isRed) CrimsonSuit else CharcoalSuit
                                )
                            }
                            Spacer(modifier = Modifier.height((2 * scale).dp))
                            Text(
                                text = "JOKER",
                                fontFamily = PlayfairDisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (9 * scale).sp,
                                letterSpacing = 1.sp,
                                color = if (card.suit.isRed) CrimsonSuit else CharcoalSuit
                            )
                        }
                    }
                    card.isAceOfSpades -> {
                        Box(
                            modifier = Modifier
                                .size((38 * scale).dp)
                                .background(BrassGold.copy(alpha = 0.16f), CircleShape)
                                .border(1.2.dp, BrassGold.copy(alpha = 0.8f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "♠",
                                fontSize = (28 * scale).sp,
                                color = CharcoalSuit
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = card.suit.symbol,
                            fontSize = when (card.rank) {
                                Rank.ACE, Rank.KING, Rank.QUEEN, Rank.JACK -> (32 * scale).sp
                                else -> (28 * scale).sp
                            },
                            color = suitColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Subtle power micro-tag or cut crown at bottom center / top right
            if (isCutCard) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = (4 * scale).dp, end = (4 * scale).dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(FeltDeep)
                        .padding(horizontal = (4 * scale).dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "CUT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = (7 * scale).sp,
                            letterSpacing = 0.5.sp
                        ),
                        color = BrassGoldBright
                    )
                }
            } else if (powerBadge != null && width >= 60.dp) {
                val (label, badgeColor) = powerBadge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = (4 * scale).dp, end = (4 * scale).dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(badgeColor.copy(alpha = 0.16f))
                        .border(0.75.dp, badgeColor.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                        .padding(horizontal = (3.5 * scale).dp, vertical = 0.5.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = (7 * scale).sp,
                            letterSpacing = 0.2.sp
                        ),
                        color = if (badgeColor == BrassGold) Color(0xFF7D5C10)
                        else if (badgeColor == JadeWin) Color(0xFF0E683D)
                        else CrimsonSuit
                    )
                }
            }

            // Bottom-right rotated index
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = (5 * scale).dp, bottom = (3 * scale).dp)
                    .rotate(180f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = card.rank.label,
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (15 * scale).sp,
                    lineHeight = (16 * scale).sp,
                    color = suitColor
                )
                Text(
                    text = card.suit.symbol,
                    fontSize = (10 * scale).sp,
                    lineHeight = (10 * scale).sp,
                    color = suitColor
                )
            }

            // Subtle dim scrim for unplayable cards during player's turn
            if (isDimmed) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF062119).copy(alpha = 0.36f))
                )
            }
        }
    }
}

@Composable
fun PlayingCardBack(
    width: Dp = 74.dp,
    height: Dp = 108.dp,
    modifier: Modifier = Modifier,
    highlightBorder: Boolean = false,
    skin: com.example.model.CardSkinOption = com.example.model.CardSkinOption.RED_BERET
) {
    val shape = RoundedCornerShape(10.dp)
    Surface(
        modifier = modifier
            .width(width)
            .height(height),
        shape = shape,
        shadowElevation = 6.dp,
        border = BorderStroke(
            width = if (highlightBorder) 2.2.dp else 1.4.dp,
            color = if (highlightBorder) BrassGoldBright else BrassGold.copy(alpha = 0.8f)
        ),
        color = FeltDeep
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (skin) {
                com.example.model.CardSkinOption.UGANDA_CREST -> {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        val stripeH = size.height / 6f
                        val stripeColors = listOf(
                            Color(0xFF141414),
                            Color(0xFFF2C12E),
                            Color(0xFFBF1E2E),
                            Color(0xFF141414),
                            Color(0xFFF2C12E),
                            Color(0xFFBF1E2E)
                        )
                        stripeColors.forEachIndexed { i, col ->
                            drawRect(
                                color = col,
                                topLeft = Offset(0f, i * stripeH),
                                size = androidx.compose.ui.geometry.Size(size.width, stripeH + 1f)
                            )
                        }
                        // Dark medallion center diamond
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val rx = size.width * 0.28f
                        val ry = size.height * 0.2f
                        val diamond = androidx.compose.ui.graphics.Path().apply {
                            moveTo(cx, cy - ry)
                            lineTo(cx + rx, cy)
                            lineTo(cx, cy + ry)
                            lineTo(cx - rx, cy)
                            close()
                        }
                        drawPath(diamond, color = Color(0xFF111111))
                        drawPath(diamond, color = BrassGoldBright, style = Stroke(width = 2.dp.toPx()))
                        drawCircle(color = BrassGoldBright, radius = minOf(rx, ry) * 0.35f, center = Offset(cx, cy))
                    }
                }
                com.example.model.CardSkinOption.ROYAL_BRASS -> {
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(color = Color(0xFF11151E))
                        val step = maxOf(size.width / 4f, 10f)
                        var y = -step
                        while (y < size.height + step) {
                            var x = -step
                            while (x < size.width + step) {
                                val diamond = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(x + step / 2f, y)
                                    lineTo(x + step, y + step / 2f)
                                    lineTo(x + step / 2f, y + step)
                                    lineTo(x, y + step / 2f)
                                    close()
                                }
                                drawPath(
                                    diamond,
                                    color = BrassGold.copy(alpha = 0.55f),
                                    style = Stroke(width = 1.dp.toPx())
                                )
                                drawCircle(
                                    color = BrassGoldBright.copy(alpha = 0.45f),
                                    radius = 1.8.dp.toPx(),
                                    center = Offset(x + step / 2f, y + step / 2f)
                                )
                                x += step
                            }
                            y += step
                        }
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        drawCircle(color = Color(0xFF11151E), radius = size.width * 0.24f, center = Offset(cx, cy))
                        drawCircle(color = BrassGoldBright, radius = size.width * 0.22f, center = Offset(cx, cy), style = Stroke(width = 1.4.dp.toPx()))
                        drawCircle(color = BrassGold, radius = size.width * 0.08f, center = Offset(cx, cy))
                    }
                }
                else -> {
                    Image(
                        painter = painterResource(id = skin.drawableRes()),
                        contentDescription = skin.label,
                        contentScale = ContentScale.Crop,
                        alignment = if (skin.isPortrait) Alignment.TopCenter else Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(shape)
                    )
                }
            }
            // Subtle inner gold collector border around portrait & custom art skins
            if ((skin.isPortrait || skin.isCustomArt) && width >= 38.dp) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                        .border(
                            width = 0.8.dp,
                            color = BrassGoldBright.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(7.dp)
                        )
                )
            }
        }
    }
}

@Composable
fun SuitBadgePill(
    suit: Suit,
    label: String,
    modifier: Modifier = Modifier,
    emphasize: Boolean = false
) {
    val suitColor = if (suit.isRed) CrimsonSuit else CharcoalSuit
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (emphasize) IvoryCream else FeltDeep.copy(alpha = 0.85f))
            .border(
                width = if (emphasize) 1.5.dp else 1.dp,
                color = if (emphasize) BrassGold else BrassGold.copy(alpha = 0.45f),
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (emphasize) FeltDeep else BrassGoldBright
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = suit.symbol,
            fontSize = 15.sp,
            color = if (emphasize) suitColor else if (suit.isRed) Color(0xFFFF7A7A) else IvoryCream
        )
    }
}

@Composable
fun MiniCardRow(
    cards: List<PlayingCard>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy((-14).dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        cards.take(9).forEach { card ->
            PlayingCardFace(
                card = card,
                width = 44.dp,
                height = 62.dp,
                showPowerTag = false
            )
        }
        if (cards.size > 9) {
            Spacer(modifier = Modifier.width(18.dp))
            Text(
                text = "+${cards.size - 9}",
                style = MaterialTheme.typography.labelMedium,
                color = BrassGoldBright
            )
        }
    }
}
