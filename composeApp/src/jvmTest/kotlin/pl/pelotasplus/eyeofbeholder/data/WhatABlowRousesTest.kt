package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Dice
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.Inf
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.MonsterMode
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSlot
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DecRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.InfRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.MazRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.PalRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VcnRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VmpRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Who is set on the party when one monster is. The first game's level 5 has a
 * dwarf camp standing by to see whether the party are friendly, and other
 * monsters that are not.
 *
 * A blow at one of the camp turns the whole camp; a blow at anything else, or
 * a scene setting a single monster on the party, turns only that one.
 */
@Category(NeedsGameData::class)
class WhatABlowRousesTest {

    private val resources = ResourceRepositoryImpl(GameTitle.EOB1)

    private val level: Inf = runBlocking {
        InfRepositoryImpl(
            resourceRepository = resources,
            mazRepository = MazRepositoryImpl(resources),
            vmpRepository = VmpRepositoryImpl(resources),
            vcnRepository = VcnRepositoryImpl(resources),
            palRepository = PalRepositoryImpl(resources),
            cpsRepository = CpsRepositoryImpl(resources),
            decRepository = DecRepositoryImpl(resources),
            game = GameTitle.EOB1,
        ).loadInf("LEVEL5.INF").getOrThrow()
    }

    private val world = GameState(party = PartyState(Location(0, 0), Direction.NORTH)).arrivingAt(
        level = 5,
        places = level.monsterInstances,
        maz = level.subLevels[0].maz,
        kinds = level.subLevels[0].monsters,
        dice = Dice { times, pips, modifier -> times * pips + modifier },
    )

    private val camp = world.monsters.filter { it.standingBy }.map { it.index }
    private val others = world.monsters.filterNot { it.standingBy }.map { it.index }

    private fun GameState.hunting(slot: MonsterSlot) =
        monsters.first { it.index == slot }.let { it.provoked && it.whatItDoes == MonsterMode.HUNTING }

    @Test
    fun `the level has a camp of more than one standing by, and others that are not`() {
        assertTrue(camp.size > 1)
        assertTrue(others.isNotEmpty())
    }

    @Test
    fun `a blow at a monster going its own way leaves the camp waiting`() {
        val after = world.rousedBy(others.first())

        assertTrue(after.hunting(others.first()))
        assertTrue(after.monsters.filter { it.index in camp }.all { it.standingBy && !it.provoked })
    }

    @Test
    fun `a blow at one of the camp sets every one of them on the party, and nothing else`() {
        val after = world.rousedBy(camp.first())

        assertTrue(camp.all { after.hunting(it) })
        assertEquals(
            world.monsters.filter { it.index in others && it.provoked }.map { it.index },
            after.monsters.filter { it.index in others && it.provoked }.map { it.index },
        )
    }

    @Test
    fun `a scene setting one of the camp on the party leaves the rest of it waiting`() {
        val after = world.setOnTheParty(camp.first())

        assertTrue(after.hunting(camp.first()))
        assertTrue(after.monsters.filter { it.index in camp.drop(1) }.all { it.standingBy && !it.provoked })
    }
}
