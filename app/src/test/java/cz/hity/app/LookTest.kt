package cz.hity.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LookTest {
    @Test fun originalIsDefault() {
        for (key in listOf(null, "old")) {
            assertEquals(GameSkin.ORIGINAL, LookChoice(key, "NEON").active)
        }
    }

    @Test fun explicitChoiceWins() {
        for (skin in GameSkin.entries) {
            val state = LookChoice(skin.name, null)
            state.begin { error("Pevný motiv se nelosuje") }
            assertEquals(skin, state.active)
        }
    }

    @Test fun randomOnlyAtStart() {
        val state = LookChoice("VINYL", null)
        state.choose(null)
        assertNull(state.selected)
        assertEquals(GameSkin.VINYL, state.active)
        state.begin { GameSkin.NEON }
        val restored = LookChoice(GameSkin.RANDOM, state.active.name)
        assertEquals(GameSkin.NEON, restored.active)
        restored.begin { GameSkin.MINIMAL }
        assertEquals(GameSkin.MINIMAL, restored.active)
        restored.choose(GameSkin.ORIGINAL)
        assertEquals(GameSkin.ORIGINAL, restored.active)
    }
}
