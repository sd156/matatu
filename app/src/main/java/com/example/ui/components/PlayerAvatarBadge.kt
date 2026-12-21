package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ArenaGoldBright

data class AvatarBadgeSpec(
    val id: Int,
    val label: String,
    val topColor: Color,
    val bottomColor: Color,
    val iconTint: Color,
    val icon: ImageVector
)

val PLAYER_AVATARS: List<AvatarBadgeSpec> = listOf(
    AvatarBadgeSpec(0, "Ace", Color(0xFFDC2626), Color(0xFF7F1D1D), Color(0xFFFEF08A), Icons.Filled.EmojiEvents),
    AvatarBadgeSpec(1, "Champion", Color(0xFFF59E0B), Color(0xFF92400E), Color(0xFFFFFBEB), Icons.Filled.Star),
    AvatarBadgeSpec(2, "Bolt", Color(0xFF0284C7), Color(0xFF0C4A6E), Color(0xFFE0F2FE), Icons.Filled.Bolt),
    AvatarBadgeSpec(3, "Blaze", Color(0xFFEA580C), Color(0xFF7C2D12), Color(0xFFFFEDD5), Icons.Filled.LocalFireDepartment),
    AvatarBadgeSpec(4, "Emerald", Color(0xFF16A34A), Color(0xFF14532D), Color(0xFFDCFCE7), Icons.Filled.Shield),
    AvatarBadgeSpec(5, "Royal", Color(0xFF7C3AED), Color(0xFF4C1D95), Color(0xFFF3E8FF), Icons.Filled.Diamond),
    AvatarBadgeSpec(6, "Rocket", Color(0xFF0F766E), Color(0xFF134E4A), Color(0xFFCCFBF1), Icons.Filled.RocketLaunch),
    AvatarBadgeSpec(7, "Crown", Color(0xFFB45309), Color(0xFF451A03), Color(0xFFFDE68A), Icons.Filled.MilitaryTech),
    AvatarBadgeSpec(8, "Gamer", Color(0xFF2563EB), Color(0xFF1E3A8A), Color(0xFFDBEAFE), Icons.Filled.SportsEsports),
    AvatarBadgeSpec(9, "Heart", Color(0xFFE11D48), Color(0xFF881337), Color(0xFFFFE4E6), Icons.Filled.Favorite),
    AvatarBadgeSpec(10, "Spark", Color(0xFFCA8A04), Color(0xFF713F12), Color(0xFFFEF9C3), Icons.Filled.AutoAwesome),
    AvatarBadgeSpec(11, "Sun", Color(0xFFD97706), Color(0xFF78350F), Color(0xFFFEF3C7), Icons.Filled.WbSunny),
    AvatarBadgeSpec(12, "Moon", Color(0xFF4338CA), Color(0xFF1E1B4B), Color(0xFFE0E7FF), Icons.Filled.Nightlight),
    AvatarBadgeSpec(13, "Wild", Color(0xFF059669), Color(0xFF064E3B), Color(0xFFD1FAE5), Icons.Filled.Pets),
    AvatarBadgeSpec(14, "Vibe", Color(0xFFDB2777), Color(0xFF831843), Color(0xFFFCE7F3), Icons.Filled.Mood),
    AvatarBadgeSpec(15, "Mind", Color(0xFF0891B2), Color(0xFF164E63), Color(0xFFCFFAFE), Icons.Filled.Psychology),
    AvatarBadgeSpec(16, "Lotus", Color(0xFFC026D3), Color(0xFF701A75), Color(0xFFFAE8FF), Icons.Filled.FilterVintage),
    AvatarBadgeSpec(17, "Lucky", Color(0xFF65A30D), Color(0xFF365314), Color(0xFFECFCCB), Icons.Filled.Casino),
    AvatarBadgeSpec(18, "Legend", Color(0xFF475569), Color(0xFF0F172A), Color(0xFFF8FAFC), Icons.Filled.Verified),
    AvatarBadgeSpec(19, "Classic", Color(0xFF991B1B), Color(0xFF450A0A), Color(0xFFFEE2E2), Icons.Filled.Face)
)

fun avatarById(id: Int): AvatarBadgeSpec =
    PLAYER_AVATARS.firstOrNull { it.id == id } ?: PLAYER_AVATARS.first()

@Composable
fun PlayerAvatarBadge(
    avatarId: Int,
    size: Dp = 44.dp,
    borderColor: Color = ArenaGoldBright,
    showActiveRing: Boolean = false,
    ringColor: Color = Color(0xFF22C55E),
    ringSweep: Float = 300f,
    modifier: Modifier = Modifier
) {
    val spec = avatarById(avatarId)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (showActiveRing) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = (size.toPx() * 0.08f).coerceAtLeast(2.5.dp.toPx())
                drawCircle(
                    color = Color.Black.copy(alpha = 0.5f),
                    radius = this.size.minDimension / 2f
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = ringSweep,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Box(
            modifier = Modifier
                .size(if (showActiveRing) size - 6.dp else size)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(spec.topColor, spec.bottomColor)))
                .border(1.4.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = this.size.minDimension * 0.42f,
                    center = Offset(this.size.width * 0.35f, this.size.height * 0.25f)
                )
            }
            Icon(
                imageVector = spec.icon,
                contentDescription = spec.label,
                tint = spec.iconTint,
                modifier = Modifier.size(size * 0.48f)
            )
        }
    }
}
