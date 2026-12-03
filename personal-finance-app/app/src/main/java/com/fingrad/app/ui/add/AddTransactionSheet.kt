package com.fingrad.app.ui.add

import com.fingrad.app.ui.components.AutoText
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fingrad.app.data.db.TxEntity
import com.fingrad.app.domain.Category
import com.fingrad.app.domain.Currency
import com.fingrad.app.domain.Dates
import com.fingrad.app.domain.Money
import com.fingrad.app.domain.TxSource
import com.fingrad.app.ui.AddRequest
import com.fingrad.app.ui.components.AmountTransformation
import com.fingrad.app.ui.components.CategoryBadge
import com.fingrad.app.ui.components.ConfirmDialog
import com.fingrad.app.ui.components.DatePickerSheet
import com.fingrad.app.ui.components.PillToggle
import com.fingrad.app.ui.components.sanitizeAmount
import com.fingrad.app.ui.iso.darken
import com.fingrad.app.ui.theme.Palette
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Bottom sheet with a big custom keypad for fast entry of income and expenses. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionSheet(
    request: AddRequest,
    currency: Currency,
    onDismiss: () -> Unit,
    onSave: (TxEntity) -> Unit,
    onDelete: (TxEntity) -> Unit,
) {
    val editing = request.editing
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var income by rememberSaveable { mutableStateOf(editing?.income ?: request.category?.income ?: request.income) }
    var amount by rememberSaveable { mutableStateOf(Money.toInput(editing?.amount ?: request.amount)) }
    var categoryId by rememberSaveable {
        mutableStateOf(editing?.category ?: request.category?.id ?: if (income) Category.SALARY.id else Category.LUNCH.id)
    }
    var note by rememberSaveable { mutableStateOf(editing?.note ?: "") }
    var date by rememberSaveable { mutableStateOf(editing?.let { Dates.toDate(it.timestamp) } ?: LocalDate.now()) }
    var pickDate by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current

    val accent = if (income) Palette.Income else Palette.Expense
    val value = Money.parse(amount) ?: 0L
    val category = Category.of(categoryId)

    fun close() {
        scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss() }
    }

    fun save() {
        if (value <= 0) return
        val today = LocalDate.now()
        val ts = when {
            editing != null && Dates.toDate(editing.timestamp) == date -> editing.timestamp
            date == today -> System.currentTimeMillis()
            else -> Dates.atNowTime(date)
        }
        onSave(
            TxEntity(
                id = editing?.id ?: 0,
                amount = value,
                income = income,
                category = category.id,
                note = note.trim(),
                timestamp = ts,
                source = editing?.source ?: TxSource.MANUAL,
            ),
        )
        close()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (editing == null) "Новая операция" else "Редактирование",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f),
                )
                if (editing != null) {
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Rounded.DeleteOutline, "Удалить", tint = Palette.Red)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            PillToggle(
                listOf("Расход", "Доход"),
                if (income) 1 else 0,
                { i ->
                    val newIncome = i == 1
                    if (newIncome != income) {
                        income = newIncome
                        categoryId = if (newIncome) Category.SALARY.id else Category.LUNCH.id
                    }
                },
                colors = listOf(Palette.Expense, Palette.Income),
            )
            Spacer(Modifier.height(12.dp))
            AmountDisplay(amount, currency, accent)
            Spacer(Modifier.height(10.dp))
            CategoryGrid(
                if (income) Category.incomePickable else Category.expensePickable,
                category,
                onPick = { categoryId = it.id },
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(80) },
                placeholder = { Text("Комментарий (необязательно)") },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Notes, null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val today = LocalDate.now()
                DateChip("Сегодня", date == today, Modifier.weight(1f)) { date = today }
                DateChip("Вчера", date == today.minusDays(1), Modifier.weight(1f)) { date = today.minusDays(1) }
                val custom = date != today && date != today.minusDays(1)
                DateChip(if (custom) Dates.short(date) else "Дата", custom, Modifier.weight(1.2f), icon = true) {
                    focus.clearFocus()
                    pickDate = true
                }
            }
            Spacer(Modifier.height(12.dp))
            Keypad(
                onKey = { k ->
                    focus.clearFocus()
                    amount = sanitizeAmount(amount + k)
                },
                onBackspace = { amount = amount.dropLast(1) },
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = ::save,
                enabled = value > 0,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(vertical = 16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Check, null)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (value > 0) "Сохранить ${Money.format(value, currency)}" else "Введите сумму",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (pickDate) {
        DatePickerSheet(date, onPick = { date = it }, onDismiss = { pickDate = false })
    }
    if (confirmDelete && editing != null) {
        ConfirmDialog(
            "Удалить операцию?",
            "${category.title}: ${Money.format(editing.amount, currency)}",
            "Удалить",
            onConfirm = {
                onDelete(editing)
                close()
            },
            onDismiss = { confirmDelete = false },
            destructive = true,
        )
    }
}

@Composable
private fun AmountDisplay(amount: String, currency: Currency, accent: Color) {
    val shown = if (amount.isEmpty()) "0" else AmountTransformation.filter(androidx.compose.ui.text.AnnotatedString(amount)).text.text
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(accent.copy(alpha = 0.10f))
            .padding(vertical = 14.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AutoText(
            if (currency.prefix) "${currency.symbol}$shown" else "$shown ${currency.symbol}",
            fontSize = 38.sp,
            fontWeight = FontWeight.Black,
            color = if (amount.isEmpty()) accent.copy(alpha = 0.45f) else accent.darken(0.05f),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CategoryGrid(list: List<Category>, selected: Category, onPick: (Category) -> Unit) {
    val state = rememberLazyGridState()
    LaunchedEffect(list) {
        val idx = list.indexOf(selected)
        if (idx > 5) state.scrollToItem(idx)
    }
    LazyHorizontalGrid(
        rows = GridCells.Fixed(2),
        state = state,
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(list, key = { it.id }) { c ->
            val active = c == selected
            val scale by animateFloatAsState(if (active) 1.08f else 1f, label = "scale")
            val border by animateColorAsState(if (active) c.color else Color.Transparent, label = "border")
            Column(
                Modifier
                    .width(76.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (active) c.color.copy(alpha = 0.14f) else Color.Transparent)
                    .clickable { onPick(c) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .scale(scale)
                        .border(2.5.dp, border, CircleShape)
                        .padding(3.dp),
                ) { CategoryBadge(c, size = 44.dp) }
                Spacer(Modifier.height(4.dp))
                Text(
                    c.title,
                    fontSize = 11.sp,
                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun DateChip(text: String, active: Boolean, modifier: Modifier, icon: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) Palette.Blue else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon) {
            Icon(
                Icons.Rounded.CalendarMonth, null,
                tint = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text,
            color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 1,
        )
    }
}

private val keys = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9"),
    listOf("000", "0", "⌫"),
)

@Composable
private fun Keypad(onKey: (String) -> Unit, onBackspace: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        keys.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { k ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (k == "⌫") Brush.linearGradient(listOf(Palette.Red.copy(alpha = 0.16f), Palette.Red.copy(alpha = 0.10f)))
                                else Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant)),
                            )
                            .clickable { if (k == "⌫") onBackspace() else onKey(k) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (k == "⌫") {
                            Icon(Icons.AutoMirrored.Rounded.Backspace, "Стереть", tint = Palette.Red)
                        } else {
                            Text(k, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onKey(",") },
                contentAlignment = Alignment.Center,
            ) { Text("Копейки / центы  ,", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}
