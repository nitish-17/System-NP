package com.np.process.data.db

import kotlin.enums.enumEntries

@OptIn(ExperimentalStdlibApi::class)
internal inline fun <reified T : Enum<T>> parseEnumOrDefault(
    raw: String,
    defaultValue: T,
): T = enumEntries<T>().firstOrNull { it.name == raw } ?: defaultValue
