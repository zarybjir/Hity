package cz.hity.app

import org.junit.Assert.assertEquals
import org.junit.Test

class MagnetTest {
    @Test fun noPullOutsideDropZone() {
        for (open in listOf(0f, .25f, .5f)) assertEquals(20f, snapToGap(20f, 90f, open), 0f)
    }

    @Test fun symmetricAndContinuous() {
        for (direction in listOf(-1f, 1f)) {
            val end = 50f + direction * 40f
            assertEquals(50f + direction * 20f, snapToGap(50f, end, .75f), .001f)
            assertEquals(end, snapToGap(50f, end, 1f), 0f)
            var last = 50f
            for (step in 0..100) {
                val x = snapToGap(50f, end, step / 100f)
                check((x - last) * direction in 0f..1.21f)
                last = x
            }
        }
    }
}
