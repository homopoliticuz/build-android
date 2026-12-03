package com.fingrad.app.ui.components

import androidx.compose.ui.graphics.Color
import com.fingrad.app.domain.Category
import com.fingrad.app.domain.CategorySum
import com.fingrad.app.ui.iso.PieSlice

data class PieEntry(val label: String, val color: Color, val amount: Long, val count: Int, val category: Category?)

/** Top categories plus an aggregated "Остальное" slice. */
fun pieEntries(sums: List<CategorySum>, max: Int = 5): List<PieEntry> {
    val positive = sums.filter { it.amount > 0 }
    if (positive.size <= max) return positive.map { PieEntry(it.category.title, it.category.color, it.amount, it.count, it.category) }
    val head = positive.take(max - 1).map { PieEntry(it.category.title, it.category.color, it.amount, it.count, it.category) }
    val tail = positive.drop(max - 1)
    return head + PieEntry("Остальное", Color(0xFF9AA9C7), tail.sumOf { it.amount }, tail.sumOf { it.count }, null)
}

fun List<PieEntry>.toSlices(): List<PieSlice> {
    val total = sumOf { it.amount }.toFloat()
    if (total <= 0f) return emptyList()
    return map { PieSlice(it.amount / total, it.color) }
}
