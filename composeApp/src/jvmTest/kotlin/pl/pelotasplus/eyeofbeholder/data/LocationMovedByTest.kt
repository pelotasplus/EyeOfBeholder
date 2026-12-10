package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.Location
import kotlin.test.Test
import kotlin.test.assertEquals

/** A maze is one run of 1024 squares walked by index, 32 to a row. */
class LocationMovedByTest {

    @Test
    fun `a step off any edge lands where the run of squares goes on`() {
        assertEquals(Location(30, 0), Location(30, 31).movedBy(0, 1))
        assertEquals(Location(30, 31), Location(30, 0).movedBy(0, -1))
        assertEquals(Location(0, 6), Location(31, 5).movedBy(1, 0))
        assertEquals(Location(31, 5), Location(0, 6).movedBy(-1, 0))
        assertEquals(Location(31, 31), Location(0, 0).movedBy(-1, 0))
        assertEquals(Location(0, 0), Location(31, 31).movedBy(1, 0))
        assertEquals(Location(11, 9), Location(10, 10).movedBy(1, -1))
    }

    @Test
    fun `a square already off the map is counted along the run too`() {
        assertEquals(Location(0, 1), Location(32, 0).movedBy(0, 0))
        assertEquals(Location(31, 31), Location(-1, 0).movedBy(0, 0))
    }
}
