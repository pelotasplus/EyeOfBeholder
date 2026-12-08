package pl.pelotasplus.eyeofbeholder.data

import pl.pelotasplus.eyeofbeholder.data.model.ClickedWall
import pl.pelotasplus.eyeofbeholder.data.model.Cps
import pl.pelotasplus.eyeofbeholder.data.model.DoorShapeSet
import pl.pelotasplus.eyeofbeholder.data.model.Eob1DoorHeader
import pl.pelotasplus.eyeofbeholder.data.model.eob1DoorGeometry
import pl.pelotasplus.eyeofbeholder.data.model.eob1Doors
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * A door that parts carries its switch on the half that slides right, so the
 * place to click moves with the door: nine pixels a step straight ahead.
 */
class Eob1DoorSwitchTest {

    private val sheet = Cps(name = "DOOR.CPS", width = 0, height = 0, pixels = emptyList())
    private val door = eob1Doors(Eob1DoorHeader(first = DoorShapeSet(2), second = null), sheet).single()
    private val switch = door.buttons.first()

    @Test
    fun `a shut door's switch is where its picture puts it`() {
        val shift = eob1DoorGeometry(level = 4).switchShift(opened = 0, stuck = false)

        assertTrue(ClickedWall.hitsDoorButton(door, switch.posX, switch.posY, shiftedBy = shift))
    }

    @Test
    fun `a door two steps parted has carried its switch eighteen pixels right`() {
        val shift = eob1DoorGeometry(level = 4).switchShift(opened = 2, stuck = false)

        assertTrue(ClickedWall.hitsDoorButton(door, switch.posX + 18, switch.posY, shiftedBy = shift))
        assertFalse(ClickedWall.hitsDoorButton(door, switch.posX - 10, switch.posY, shiftedBy = shift))
    }

    @Test
    fun `a door that lifts leaves its switch where it was`() {
        val shift = eob1DoorGeometry(level = 1).switchShift(opened = 2, stuck = false)

        assertTrue(ClickedWall.hitsDoorButton(door, switch.posX, switch.posY, shiftedBy = shift))
    }
}
