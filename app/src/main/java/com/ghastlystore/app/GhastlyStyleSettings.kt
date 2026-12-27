package com.ghastlystore.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Карточка выбора стиля GhastlyStore в «Оформлении»:
 * MD3 / Liquid Glass применяются сразу, без перезапуска приложения.
 * Пресеты показателя преломления видны только в режиме Liquid Glass.
 */
@Composable
fun GhastlyStyleSettingsSection(state: StoreState) {
    val c = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Стиль интерфейса",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = c.onSurface
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Переключается мгновенно, без перезапуска",
            style = MaterialTheme.typography.labelSmall,
            color = c.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GhastlyUiStyle.values().forEach { style ->
                val selected = state.ghastlyUiStyle == style
                val interaction = remember { MutableInteractionSource() }
                val bg = if (selected) c.primaryContainer else c.surfaceContainerHigh
                val fg = if (selected) c.onPrimaryContainer else c.onSurface
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(bg)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = { state.selectGhastlyUiStyle(style) }
                        )
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (style == GhastlyUiStyle.MD3) {
                                        c.primary.copy(alpha = 0.22f)
                                    } else {
                                        if (selected) c.primary else c.tertiary.copy(alpha = 0.35f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (style == GhastlyUiStyle.MD3) {
                                Text(
                                    text = "M3",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = c.primary
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.75f))
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = fg,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Выбрано",
                                tint = fg,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = style.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) fg.copy(alpha = 0.82f) else c.onSurfaceVariant,
                        maxLines = 2
                    )
                }
            }
        }

        if (state.ghastlyUiStyle == GhastlyUiStyle.LIQUID_GLASS) {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Показатель преломления",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = c.onSurface
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Закон Снеллиуса для линзы капсулы и активной капли",
                style = MaterialTheme.typography.labelSmall,
                color = c.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GhastlyRefractionPreset.values().forEach { preset ->
                    val selected = state.ghastlyRefraction == preset
                    val interaction = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) c.primaryContainer else c.surfaceContainerHigh)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = { state.selectGhastlyRefraction(preset) }
                            )
                            .padding(horizontal = 8.dp, vertical = 11.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) c.onPrimaryContainer else c.onSurface,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "n = ${preset.n}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) {
                                c.onPrimaryContainer.copy(alpha = 0.8f)
                            } else {
                                c.onSurfaceVariant
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = when (state.ghastlyUiStyle) {
                GhastlyUiStyle.MD3 -> "MD3: плотные тональные поверхности, динамические карточки, волнистый прогресс и пружинные группы кнопок."
                GhastlyUiStyle.LIQUID_GLASS -> "Liquid Glass: AGSL-линза (Android 13+), плавающая капсула навигации, перетаскиваемая капля и растущие кнопки."
            },
            style = MaterialTheme.typography.labelSmall,
            color = c.onSurfaceVariant
        )
    }
}
