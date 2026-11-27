package com.paysaathi.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paysaathi.app.domain.model.RiskVerdict
import com.paysaathi.app.ui.theme.AlertRed
import com.paysaathi.app.ui.theme.AlertRedBg
import com.paysaathi.app.ui.theme.AlertRedBgDark
import com.paysaathi.app.ui.theme.AlertRedBorder
import com.paysaathi.app.ui.theme.CautionAmber
import com.paysaathi.app.ui.theme.CautionAmberBg
import com.paysaathi.app.ui.theme.CautionAmberBgDark
import com.paysaathi.app.ui.theme.CautionAmberBorder
import com.paysaathi.app.ui.theme.SafeEmerald
import com.paysaathi.app.ui.theme.SafeEmeraldBg
import com.paysaathi.app.ui.theme.SafeEmeraldBgDark
import com.paysaathi.app.ui.theme.SafeEmeraldBorder

/**
 * Large senior-friendly action card with >= 56dp touch height, icon, clear title, and subtitle.
 */
@Composable
fun SeniorActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    iconBackgroundColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 112.dp)
            .semantics { contentDescription = "$title. $subtitle" },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = iconBackgroundColor,
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                        tint = contentColor,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor.copy(alpha = 0.84f),
            )
        }
    }
}

/**
 * Always pairs RiskVerdict with icon + explicit text label (never communicates risk by color alone).
 */
@Composable
fun VerdictBadge(
    verdict: RiskVerdict,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val (bg, border, fg, icon, label) = when (verdict) {
        RiskVerdict.GREEN -> listOf(
            if (isDark) SafeEmeraldBgDark else SafeEmeraldBg,
            SafeEmeraldBorder,
            if (isDark) Color(0xFFA7F3D0) else SafeEmerald,
            Icons.Rounded.CheckCircle,
            "GREEN · LOW RISK",
        )
        RiskVerdict.AMBER -> listOf(
            if (isDark) CautionAmberBgDark else CautionAmberBg,
            CautionAmberBorder,
            if (isDark) Color(0xFFFDE68A) else CautionAmber,
            Icons.Rounded.Warning,
            "AMBER · VERIFY",
        )
        RiskVerdict.RED -> listOf(
            if (isDark) AlertRedBgDark else AlertRedBg,
            AlertRedBorder,
            if (isDark) Color(0xFFFECACA) else AlertRed,
            Icons.Rounded.Error,
            "RED · STOP",
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = bg as Color,
        border = BorderStroke(1.dp, border as Color),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon as ImageVector,
                contentDescription = null,
                tint = fg as Color,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label as String,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.ExtraBold,
                color = fg,
            )
        }
    }
}

/**
 * Prominent Saathi Voice Assistant Bar on the Dashboard.
 */
@Composable
fun SaathiVoiceAssistantBar(
    buttonLabel: String,
    hintText: String,
    isListening: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val barColor by animateColorAsState(
        targetValue = if (isListening) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        label = "saathi_bar_color",
    )

    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 76.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = barColor,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.18f),
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
        }
    }
}
