package com.ghastlystore.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Заявка в разработчики: открывается после семи быстрых тапов по заголовку
 * «GhastlyStore», если бейджа dev ещё нет. Текст уходит в Supabase
 * уведомлением !Ghastly и всем модераторам.
 */
@Composable
fun DevApplicationDialog(state: StoreState) {
    if (!state.devApplicationOpen) return
    var text by remember { mutableStateOf("") }
    val error = state.devApplyError
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val dark = LocalGhastlyDark.current
    val fieldShape = RoundedCornerShape(if (glass) 22.dp else 18.dp)

    AlertDialog(
        onDismissRequest = { state.closeDevApplication() },
        icon = {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.tertiary
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "Хотите стать разработчиком?",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Бейдж Developer выдаётся только после одобрения заявки. " +
                        "Модераторы прочитают письмо и ответят уведомлением.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (glass) Modifier.ghastlyTopGlint(fieldShape, dark) else Modifier)
                ) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { if (it.length <= 1_200) text = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Расскажите о себе") },
                        placeholder = {
                            Text("Почему вы хотите стать разработчиком и какие моды или приложения планируете публиковать")
                        },
                        minLines = 4,
                        maxLines = 9,
                        shape = fieldShape,
                        colors = if (glass) {
                            OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = ghastlyGlassCardColor(dark),
                                unfocusedContainerColor = ghastlyGlassCardColor(dark),
                                disabledContainerColor = ghastlyGlassCardColor(dark),
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                disabledBorderColor = Color.Transparent
                            )
                        } else {
                            OutlinedTextFieldDefaults.colors()
                        },
                        supportingText = {
                            Row(Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Минимум 20 символов",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${text.length}/1200",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    )
                }
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { state.submitDevApplication(text) },
                enabled = !state.devApplySending && text.isNotBlank(),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (state.devApplySending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = if (state.devApplySending) "Отправляем…" else "Отправить заявку",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = { state.closeDevApplication() },
                enabled = !state.devApplySending
            ) {
                Text("Позже")
            }
        }
    )
}

/**
 * Развёрнутое письмо-заявка для !Ghastly и модераторов: полный текст,
 * одобрение в один тап или отказ с обязательной причиной.
 */
@Composable
fun DevLetterDialog(state: StoreState) {
    val note = state.devLetter ?: return
    val pending = note.devApplicationPending

    AlertDialog(
        onDismissRequest = { state.closeDevLetter() },
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = if (pending) "Заявка в разработчики" else "Заявка (решена)",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "@" + note.applicantName.ifBlank { "неизвестный" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = note.date,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = note.body.ifBlank { "Текст заявки пуст" },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp),
                        lineHeight = 20.sp
                    )
                }
                Spacer(Modifier.height(10.dp))
                when (note.kind) {
                    NotificationKinds.DEV_APPLY_APPROVED -> DevStatusLine(
                        text = "Вы одобрили эту заявку",
                        color = MaterialTheme.colorScheme.primary
                    )
                    NotificationKinds.DEV_APPLY_REJECTED -> DevStatusLine(
                        text = "Вы отклонили эту заявку",
                        color = MaterialTheme.colorScheme.error
                    )
                    else -> Text(
                        text = "Решение уйдёт заявителю отдельным уведомлением.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (pending && state.canModerate) {
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { state.approveDevApplication(note) },
                        enabled = !state.devLetterBusy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        if (state.devLetterBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text("Сделать разработчиком", fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { state.openDevReject() },
                        enabled = !state.devLetterBusy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Отклонить с причиной",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { state.closeDevLetter() }) {
                Text("Закрыть")
            }
        }
    )

    if (state.devRejectOpen) {
        DevRejectDialog(state = state, note = note)
    }
}

@Composable
private fun DevStatusLine(text: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

/** Отказ с причиной: без объяснения заявку отклонить нельзя. */
@Composable
private fun DevRejectDialog(state: StoreState, note: AppNotification) {
    val error = state.devRejectError
    val glass = LocalGhastlyUiStyle.current == GhastlyUiStyle.LIQUID_GLASS && !LocalSlopStyle.current
    val dark = LocalGhastlyDark.current
    val fieldShape = RoundedCornerShape(if (glass) 22.dp else 18.dp)
    AlertDialog(
        onDismissRequest = { state.closeDevReject() },
        icon = {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Отклонить с причиной", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column {
                Text(
                    text = "Причина уйдёт заявителю уведомлением. Напишите по делу: " +
                        "что улучшить в заявке или почему пока рано.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (glass) Modifier.ghastlyTopGlint(fieldShape, dark) else Modifier)
                ) {
                    OutlinedTextField(
                        value = state.devRejectReason,
                        onValueChange = {
                            if (it.length <= 400) state.devRejectReason = it
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Причина отказа") },
                        placeholder = { Text("Например: мало опыта, пришлите примеры модов") },
                        minLines = 3,
                        maxLines = 6,
                        shape = fieldShape,
                        colors = if (glass) {
                            OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = ghastlyGlassCardColor(dark),
                                unfocusedContainerColor = ghastlyGlassCardColor(dark),
                                disabledContainerColor = ghastlyGlassCardColor(dark),
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                disabledBorderColor = Color.Transparent
                            )
                        } else {
                            OutlinedTextFieldDefaults.colors()
                        }
                    )
                }
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Заявитель: @" + note.applicantName.ifBlank { "неизвестный" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { state.rejectDevApplication(note, state.devRejectReason) },
                enabled = !state.devLetterBusy,
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Отправить отказ", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = { state.closeDevReject() },
                enabled = !state.devLetterBusy
            ) {
                Text("Отмена")
            }
        }
    )
}
