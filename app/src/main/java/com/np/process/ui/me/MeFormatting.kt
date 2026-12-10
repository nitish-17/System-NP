package com.np.process.ui.me

import com.np.process.domain.me.EyeInputStrings
import com.np.process.domain.me.EyePrescription
import java.util.Locale

internal fun formatInputNumber(value: Double): String =
    if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        value.toString()
    }

internal fun EyePrescription.toInputStrings(): EyeInputStrings =
    EyeInputStrings(
        sph = sph?.let(::formatInputNumber).orEmpty(),
        cyl = cyl?.let(::formatInputNumber).orEmpty(),
        axis = axis?.value?.toString().orEmpty(),
    )

internal fun formatEyePrescription(rx: EyePrescription): String {
    if (rx.isEmpty) return "—"
    val parts = buildList {
        rx.sph?.let { add("SPH ${formatSignedDecimal(it)}") }
        rx.cyl?.let { add("CYL ${formatSignedDecimal(it)}") }
        rx.axis?.let { add("AXIS ${it.value}°") }
    }
    return parts.joinToString(" · ")
}

private fun formatSignedDecimal(value: Double): String {
    val formatted = String.format(Locale.US, "%.2f", value)
    return if (value > 0.0) "+$formatted" else formatted
}
