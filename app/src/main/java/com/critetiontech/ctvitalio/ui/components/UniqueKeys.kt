package com.critetiontech.ctvitalio.ui.components

/**
 * One key per item for a lazy list, never repeated: Compose crashes ("Key was already used") when two
 * items share one, and server ids do repeat. The first item with an id keeps it, later ones get "#2",
 * "#3"…, so every row still shows. Use for any list keyed by something the server sends.
 */
fun <T> List<T>.uniqueKeys(key: (T) -> Any?): List<String> {
    val used = HashSet<String>(size)
    return map { item ->
        val base = key(item).toString()
        var candidate = base
        var n = 2
        while (!used.add(candidate)) candidate = "$base#${n++}"
        candidate
    }
}
