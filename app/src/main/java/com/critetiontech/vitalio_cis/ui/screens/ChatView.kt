package com.critetiontech.ctvitalio.ui.screens

import androidx.compose.foundation.lazy.itemsIndexed
import com.critetiontech.ctvitalio.ui.components.uniqueKeys
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.critetiontech.ctvitalio.R
import com.critetiontech.ctvitalio.domain.model.ChatMessage
import com.critetiontech.ctvitalio.domain.model.ChatMessageStatus
import com.critetiontech.ctvitalio.ui.theme.LocalMyColorScheme
import com.critetiontech.ctvitalio.viewmodel.ChatUiState
import com.critetiontech.ctvitalio.viewmodel.ChatViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FailedRed = Color(0xFFD64545)

/**
 * Chat tab: the patient's conversation with their nurse. [nurseId] is the dashboard's
 * activeMember; null while the dashboard loads ([dashboardLoaded] false) or when none is assigned.
 */
@Composable
fun ChatView(
    nurseId: Int?,
    dashboardLoaded: Boolean,
    dashboardFailed: Boolean = false,
    onRetryDashboard: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ChatViewModel = viewModel(),
) {
    LaunchedEffect(nurseId, dashboardLoaded) { viewModel.bind(nurseId, dashboardLoaded) }
    val state by viewModel.state.collectAsState()

    Column(modifier.fillMaxSize().imePadding()) {
        ChatHeader(live = state.live, showStatus = !state.noCareTeam)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            // Offline before the nurse was ever known: say so instead of "no nurse assigned"
            val cantTell = (nurseId == null || nurseId <= 0) && dashboardFailed
            when {
                cantTell -> com.critetiontech.ctvitalio.ui.components.LoadFailedMessage(
                    title = stringResource(R.string.load_failed_chat),
                    onRetry = onRetryDashboard,
                )
                state.noCareTeam -> ChatPlaceholder(
                    title = stringResource(R.string.chat_no_care_team_title),
                    body = stringResource(R.string.chat_no_care_team_body),
                )
                // Anything on screen (including a message that failed to send) beats an error page.
                state.messages.isNotEmpty() -> MessageList(state, onRetry = viewModel::retry)
                state.loading -> CircularProgressIndicator(
                    Modifier.align(Alignment.Center),
                    color = LocalMyColorScheme.current.primaryBlueColor,
                )
                state.loadError != null -> ChatPlaceholder(
                    title = state.loadError.orEmpty(),
                    body = null,
                    action = stringResource(R.string.chat_retry) to viewModel::retryLoad,
                )
                else -> ChatPlaceholder(
                    title = stringResource(R.string.chat_empty_title),
                    body = stringResource(R.string.chat_empty_body),
                )
            }
        }
        if (!state.noCareTeam && !((nurseId == null || nurseId <= 0) && dashboardFailed)) ChatInputBar(enabled = !state.loading || state.messages.isNotEmpty(), onSend = viewModel::send)
    }
}

@Composable
private fun ChatHeader(live: Boolean, showStatus: Boolean) {
    val colors = LocalMyColorScheme.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(colors.primaryBlueColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.MedicalServices, contentDescription = null, tint = colors.primaryBlueColor)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                stringResource(R.string.chat_peer_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.textDarkColor,
            )
            if (showStatus) Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(8.dp).clip(CircleShape)
                        .background(if (live) Color(0xFF2EB872) else colors.textGreyColor)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(if (live) R.string.chat_status_live else R.string.chat_status_connecting),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textGreyColor,
                )
            }
        }
    }
}

@Composable
private fun MessageList(state: ChatUiState, onRetry: (String) -> Unit) {
    val listState = rememberLazyListState()
    val today = stringResource(R.string.chat_today)
    val yesterday = stringResource(R.string.chat_yesterday)
    val rows = remember(state.messages, today) { buildRows(state.messages, today, yesterday) }
    // Follow the conversation: jump to the newest message whenever one is added.
    LaunchedEffect(rows.size) { if (rows.isNotEmpty()) listState.animateScrollToItem(rows.lastIndex) }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val keys = rows.uniqueKeys { it.key }
        itemsIndexed(rows, key = { i, _ -> keys[i] }) { _, row ->
            when (row) {
                is ChatRow.Day -> DayDivider(row.label)
                is ChatRow.Message -> MessageBubble(row.message, onRetry)
            }
        }
    }
}

@Composable
private fun DayDivider(label: String) {
    val colors = LocalMyColorScheme.current
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(
            label,
            modifier = Modifier.clip(RoundedCornerShape(12.dp))
                .background(colors.dashboardContainerColor)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textGreyColor,
        )
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, onRetry: (String) -> Unit) {
    val colors = LocalMyColorScheme.current
    val mine = message.isMine
    val failed = message.status == ChatMessageStatus.FAILED
    val shape = RoundedCornerShape(
        topStart = 18.dp, topEnd = 18.dp,
        bottomStart = if (mine) 18.dp else 4.dp,
        bottomEnd = if (mine) 4.dp else 18.dp,
    )
    Column(
        Modifier.fillMaxWidth()
            .then(if (failed) Modifier.clickable { onRetry(message.key) } else Modifier),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        Text(
            message.text,
            modifier = Modifier.widthIn(max = 300.dp)
                .clip(shape)
                .background(if (mine) colors.primaryBlueColor else colors.dashboardContainerColor)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = if (mine) Color.White else colors.textDarkColor,
        )
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (failed) {
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = FailedRed, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(
                when (message.status) {
                    ChatMessageStatus.SENDING -> stringResource(R.string.chat_sending)
                    ChatMessageStatus.FAILED -> stringResource(R.string.chat_not_sent)
                    ChatMessageStatus.SENT -> timeLabel(message)
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (failed) FailedRed else colors.textGreyColor,
            )
        }
    }
}

@Composable
private fun ChatInputBar(enabled: Boolean, onSend: (String) -> Unit) {
    val colors = LocalMyColorScheme.current
    var text by rememberSaveable { mutableStateOf("") }
    val canSend = enabled && text.isNotBlank()
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.weight(1f),
            placeholder = { Text(stringResource(R.string.chat_input_hint)) },
            shape = RoundedCornerShape(24.dp),
            maxLines = 4,
            enabled = enabled,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primaryBlueColor,
                unfocusedBorderColor = colors.borderGreyLightColor,
                cursorColor = colors.primaryBlueColor,
                focusedTextColor = colors.textDarkColor,
                unfocusedTextColor = colors.textDarkColor,
            ),
        )
        Spacer(Modifier.width(8.dp))
        IconButton(
            onClick = { onSend(text); text = "" },
            enabled = canSend,
            modifier = Modifier.size(48.dp).clip(CircleShape)
                .background(if (canSend) colors.primaryBlueColor else colors.borderGreyLightColor),
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.Send,
                contentDescription = stringResource(R.string.chat_send),
                tint = Color.White,
            )
        }
    }
}

@Composable
private fun ChatPlaceholder(title: String, body: String?, action: Pair<String, () -> Unit>? = null) {
    val colors = LocalMyColorScheme.current
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.textDarkColor,
            textAlign = TextAlign.Center,
        )
        if (body != null) {
            Spacer(Modifier.height(6.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = colors.textGreyColor, textAlign = TextAlign.Center)
        }
        if (action != null) {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = action.second) { Text(action.first, color = colors.primaryBlueColor) }
        }
    }
}

// ── Rows: messages with a date divider before each new day ─────────────────────

private sealed interface ChatRow {
    val key: String
    data class Day(val label: String, override val key: String) : ChatRow
    data class Message(val message: ChatMessage) : ChatRow { override val key get() = message.key }
}

private val TimeFormat = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
private val DayFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())

private fun ChatMessage.localDate(): LocalDate? =
    sentAtMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() }

private fun timeLabel(message: ChatMessage): String =
    message.sentAtMillis?.let { TimeFormat.format(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())) }
        ?: message.serverTime.orEmpty()

private fun buildRows(messages: List<ChatMessage>, today: String, yesterday: String): List<ChatRow> {
    val now = LocalDate.now()
    val rows = mutableListOf<ChatRow>()
    var lastDay: String? = null
    for (m in messages) {
        val date = m.localDate()
        val label = when {
            date == null -> m.serverDate
            date == now -> today
            date == now.minusDays(1) -> yesterday
            else -> DayFormat.format(date)
        }
        if (label != null && label != lastDay) {
            rows += ChatRow.Day(label, key = "day-$label-${rows.size}")
            lastDay = label
        }
        rows += ChatRow.Message(m)
    }
    return rows
}
