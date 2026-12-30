package cz.hity.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LookTest {
    @Test fun originalIsDefault() {
        for (key in listOf(null, "old")) {
            assertEquals(Look.ORIGINAL, LookChoice(key, "NEON").active)
        }
    }

    @Test fun explicitChoiceWins() {
        for (look in Look.entries) {
            val state = LookChoice(look.name, null)
            state.begin { error("Pevný motiv se nelosuje") }
            assertEquals(look, state.active)
        }
    }

    @Test fun randomOnlyAtStart() {
        val state = LookChoice("VINYL", null)
        state.choose(null)
        assertNull(state.selected)
        assertEquals(Look.VINYL, state.active)
        state.begin { Look.NEON }
        val restored = LookChoice(Look.RANDOM, state.active.name)
        assertEquals(Look.NEON, restored.active)
        restored.begin { Look.MINIMAL }
        assertEquals(Look.MINIMAL, restored.active)
        restored.choose(Look.ORIGINAL)
        assertEquals(Look.ORIGINAL, restored.active)
    }
}
