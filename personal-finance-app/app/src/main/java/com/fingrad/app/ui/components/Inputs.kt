package com.fingrad.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Dates
import com.fingrad.app.domain.Money
import com.fingrad.app.ui.theme.Palette
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Groups thousands visually: "1250000,5" is shown as "1 250 000,5". */
object AmountTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val sep = raw.indexOfFirst { it == ',' || it == '.' }
        val intPart = if (sep >= 0) raw.substring(0, sep) else raw
        val sb = StringBuilder()
        val o2t = IntArray(raw.length + 1)
        for (i in intPart.indices) {
            if (i > 0 && (intPart.length - i) % 3 == 0) sb.append(' ')
            o2t[i] = sb.length
            sb.append(intPart[i])
        }
        for (j in intPart.length until raw.length) {
            o2t[j] = sb.length
            sb.append(raw[j])
        }
        o2t[raw.length] = sb.length
        val out = sb.toString()
        val t2o = IntArray(out.length + 1) { t -> (0 until raw.length).count { o2t[it] < t } }
        return TransformedText(
            AnnotatedString(out),
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int) = o2t[offset.coerceIn(0, raw.length)]
                override fun transformedToOriginal(offset: Int) = t2o[offset.coerceIn(0, out.length)]
            },
        )
    }
}

/** Keeps only digits and a single decimal separator with up to two decimals. */
fun sanitizeAmount(input: String): String {
    val sb = StringBuilder()
    var sepSeen = false
    var decimals = 0
    for (ch in input) {
        when {
            ch.isDigit() -> {
                if (sepSeen) {
                    if (decimals < 2) {
                        sb.append(ch)
                        decimals++
                    }
                } else if (sb.length < 12) {
                    sb.append(ch)
                }
            }
            (ch == ',' || ch == '.') && !sepSeen -> {
                sepSeen = true
                if (sb.isEmpty()) sb.append('0')
                sb.append(',')
            }
        }
    }
    val str = sb.toString()
    val sepIdx = str.indexOf(',')
    val intPart = if (sepIdx >= 0) str.substring(0, sepIdx) else str
    val rest = if (sepIdx >= 0) str.substring(sepIdx) else ""
    val trimmed = intPart.trimStart('0')
    val fixedInt = if (trimmed.isEmpty() && intPart.isNotEmpty()) "0" else trimmed
    return fixedInt + rest
}

@Composable
fun AmountField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    currency: Currency?,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Next,
    focusRequester: FocusRequester? = null,
    supporting: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(sanitizeAmount(it)) },
        label = { Text(label) },
        singleLine = true,
        visualTransformation = AmountTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = imeAction),
        suffix = currency?.let { { Text(it.symbol, fontWeight = FontWeight.Bold) } },
        supportingText = supporting?.let { { Text(it) } },
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
    )
}

@Composable
fun TextInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    supporting: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            capitalization = if (keyboardType == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
            imeAction = ImeAction.Next,
        ),
        supportingText = supporting?.let { { Text(it) } },
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth(),
    )
}

fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
fun utcMillisToDate(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerSheet(initial: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initial.toUtcMillis())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(utcMillisToDate(it)) }
                onDismiss()
            }) { Text("Готово", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    ) {
        DatePicker(state = state, showModeToggle = false)
    }
}

/** Read-only field that opens a date picker. */
@Composable
fun DateField(
    date: LocalDate?,
    onChange: (LocalDate?) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    clearable: Boolean = true,
) {
    var open by remember { mutableStateOf(false) }
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { open = true },
    ) {
        OutlinedTextField(
            value = date?.let { Dates.short(it) } ?: "",
            onValueChange = {},
            readOnly = true,
            enabled = false,
            label = { Text(label) },
            leadingIcon = { Icon(Icons.Rounded.CalendarMonth, null) },
            trailingIcon = if (clearable && date != null) {
                { IconButton(onClick = { onChange(null) }) { Icon(Icons.Rounded.Close, "Очистить") } }
            } else {
                null
            },
            placeholder = { Text("Не выбрано") },
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledBorderColor = MaterialTheme.colorScheme.outline,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledLeadingIconColor = MaterialTheme.colorScheme.primary,
                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (open) {
        DatePickerSheet(date ?: LocalDate.now(), onPick = { onChange(it) }, onDismiss = { open = false })
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.ExtraBold) },
        text = { Text(text) },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = if (destructive) ButtonDefaults.buttonColors(containerColor = Palette.Red) else ButtonDefaults.buttonColors(),
            ) { Text(confirm, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

/** Asks for one amount (deposit, payment, repayment…). */
@Composable
fun AmountDialog(
    title: String,
    currency: Currency,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit,
    initial: Long = 0,
    confirm: String = "Готово",
    hint: String? = null,
    max: Long? = null,
    accent: Color = Palette.Blue,
) {
    var text by rememberSaveable { mutableStateOf(Money.toInput(initial)) }
    val value = Money.parse(text) ?: 0
    val tooMuch = max != null && value > max
    val focus = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column {
                if (hint != null) {
                    Text(hint, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                }
                AmountField(
                    value = text,
                    onValueChange = { text = it },
                    label = "Сумма",
                    currency = currency,
                    imeAction = ImeAction.Done,
                    focusRequester = focus,
                    supporting = if (tooMuch) "Не больше ${Money.format(max!!, currency)}" else null,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(value)
                    onDismiss()
                },
                enabled = value > 0 && !tooMuch,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
            ) { Text(confirm, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
    androidx.compose.runtime.LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
}
