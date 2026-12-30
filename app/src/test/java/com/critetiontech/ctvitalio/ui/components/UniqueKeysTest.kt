package com.critetiontech.ctvitalio.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class UniqueKeysTest {
    @Test fun `ids that do not repeat are kept as they are`() =
        assertEquals(listOf("1", "2", "3"), listOf(1, 2, 3).uniqueKeys { it })

    @Test fun `a repeated id gets its own key and no item is lost`() =
        assertEquals(listOf("3936570", "7", "3936570#2", "3936570#3"), listOf(3936570, 7, 3936570, 3936570).uniqueKeys { it })

    @Test fun `missing ids do not clash`() =
        assertEquals(listOf("null", "null#2"), listOf<Int?>(null, null).uniqueKeys { it })

    @Test fun `a made-up key never clashes with a real one`() {
        val keys = listOf("a", "a#2", "a", "a").uniqueKeys { it }
        assertEquals(keys.size, keys.toSet().size)
    }
}
