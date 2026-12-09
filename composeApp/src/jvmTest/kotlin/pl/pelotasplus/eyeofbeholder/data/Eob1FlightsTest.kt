package pl.pelotasplus.eyeofbeholder.data

import kotlinx.coroutines.runBlocking
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.model.Abilities
import pl.pelotasplus.eyeofbeholder.data.model.Ability
import pl.pelotasplus.eyeofbeholder.data.model.ArmorClass
import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.ChampionFlags
import pl.pelotasplus.eyeofbeholder.data.model.CharacterClass
import pl.pelotasplus.eyeofbeholder.data.model.ClassLevel
import pl.pelotasplus.eyeofbeholder.data.model.Dice
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.Flies
import pl.pelotasplus.eyeofbeholder.data.model.Food
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.HitPoints
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.LevelScriptRunner
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSpell
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.PortraitId
import pl.pelotasplus.eyeofbeholder.data.model.Projectile
import pl.pelotasplus.eyeofbeholder.data.model.ScriptEvent
import pl.pelotasplus.eyeofbeholder.data.model.Spell
import pl.pelotasplus.eyeofbeholder.data.model.SpellList
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.model.Trigger
import pl.pelotasplus.eyeofbeholder.data.model.TriggerFlags
import pl.pelotasplus.eyeofbeholder.data.model.WhereASpellLands
import pl.pelotasplus.eyeofbeholder.data.model.XpPoints
import pl.pelotasplus.eyeofbeholder.data.model.script.Launcher
import pl.pelotasplus.eyeofbeholder.data.model.script.ScriptOffset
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
 * The first game numbers what flies differently from the second: a script's
 * flight 5 is a lightning bolt, not an ice storm, and its 6 an ice storm, not a
 * hold monster.
 */
@Category(NeedsGameData::class)
class Eob1FlightsTest {

    private val game = GameTitle.EOB1
    private val resources = ResourceRepositoryImpl(game)
    private val infs = InfRepositoryImpl(
        resources, MazRepositoryImpl(resources), VmpRepositoryImpl(resources), VcnRepositoryImpl(resources),
        PalRepositoryImpl(resources), CpsRepositoryImpl(resources), DecRepositoryImpl(resources), game = game,
    )

    private fun champion() = Champion(
        name = "Anselm",
        portrait = PortraitId(0),
        abilities = Abilities(strength = Ability(10, 10), dexterity = Ability(10, 10)),
        hitPoints = HitPoints(50, 50),
        armorClass = ArmorClass(10),
        food = Food(100),
        characterClass = CharacterClass.FIGHTER,
        levels = listOf(ClassLevel(1, XpPoints(0))),
        carrying = List(27) { ItemIndex(ItemIndex.NOTHING) },
        flags = ChampionFlags(1),
    )

    /** What the launcher at [offset] on [level] puts in the air, run through the script runner from there. */
    private fun loosedBy(level: Int, offset: Int): Projectile = runBlocking {
        val inf = infs.loadInf("LEVEL$level.INF").getOrThrow()
        val launcher = inf.script.single { it.offset == ScriptOffset(offset) }
        val token = launcher.token as Launcher.MagicObject
        val world = GameState(
            party = PartyState(Location(0, 0), Direction.NORTH),
            champions = listOf(champion()),
        ).arrivingAt(level, places = emptyList(), maz = inf.subLevels.first().maz)
        val trigger = Trigger(token.location, TriggerFlags(ANY_EVENT), launcher)

        LevelScriptRunner(script = inf.script, level = level, game = game)
            .onEvent(listOf(trigger), ScriptEvent.entries.first { trigger.flags.reactsTo(it) }, world, at = token.location)
            .state.inFlight.single()
    }

    @Test
    fun `level twelve's flight 5 is a lightning bolt`() {
        val bolt = loosedBy(level = 12, offset = 0x0465)

        assertTrue(bolt.harm.carriesOn, "it stopped at the first thing it met")
        assertEquals(6, bolt.squaresLeft)
        assertTrue(bolt.countsHalfSquares, "a reach of six went six squares rather than three")
        assertEquals(Spell.LIGHTNING_BOLT, SpellList.EOB1.flights.getValue(5).spell)
    }

    @Test
    fun `level ten's flight 6 is an ice storm`() {
        val storm = loosedBy(level = 10, offset = 0x09FB)

        assertTrue(storm.harm.spreads, "it did not settle over the squares beside it")
        assertEquals(Spell.ICE_STORM, SpellList.EOB1.flights.getValue(6).spell)
    }

    @Test
    fun `a monster's lightning is a flat twelve`() {
        val failsTheThrow = Dice { times, pips, modifier -> if (pips == 20) 1 else times * pips + modifier }
        val makesTheThrow = Dice { times, pips, modifier -> if (pips == 20) 20 else times * pips + modifier }
        val world = GameState(party = PartyState(Location(5, 5), Direction.NORTH), champions = listOf(champion()))

        fun taken(dice: Dice) = WhereASpellLands(dice, level = 1)
            .of(MonsterSpell.A_FLAT_LIGHTNING, world, from = SquarePlace.NORTH_WEST)
            .world.championIn(PartySlot(0))!!.hitPoints.let { it.max - it.current }

        assertEquals(12, taken(failsTheThrow))
        assertEquals(6, taken(makesTheThrow))
        assertEquals(MonsterSpell.A_FLAT_LIGHTNING, SpellList.EOB1.flights.getValue(9).monsterSpell)
    }

    /** The enemy mage opens with one: a d6 a level to everyone, at the floor's strength of 5, half on a throw. */
    @Test
    fun `a monster's ice storm hurts everybody`() {
        val failsTheThrow = Dice { times, pips, modifier -> if (pips == 20) 1 else times * pips + modifier }
        val makesTheThrow = Dice { times, pips, modifier -> if (pips == 20) 20 else times * pips + modifier }
        val world = GameState(
            party = PartyState(Location(5, 5), Direction.NORTH),
            champions = listOf(champion(), champion()),
        )

        fun taken(dice: Dice) = WhereASpellLands(dice, level = 1).of(MonsterSpell.ICE_STORM, world)
            .world.champions.map { it.hitPoints.max - it.hitPoints.current }

        assertEquals(listOf(30, 30), taken(failsTheThrow))
        assertEquals(listOf(15, 15), taken(makesTheThrow))
    }

    @Test
    fun `the first game's flights in order`() {
        assertEquals(
            listOf(
                Spell.MAGIC_MISSILE, Spell.MELFS_ACID_ARROW, Spell.FIREBALL, Spell.FLAME_ARROW, Spell.HOLD_PERSON,
                Spell.LIGHTNING_BOLT, Spell.ICE_STORM, Spell.HOLD_MONSTER, Spell.FLAME_STRIKE,
                Spell.A_FLAT_LIGHTNING, Spell.A_DEATH_SPELL, Spell.A_DISINTEGRATION,
            ),
            (0..11).map { SpellList.EOB1.flights.getValue(it).spell },
        )
        // the monsters' death spell and disintegration go until they hit something
        assertEquals(Projectile.UNTIL_IT_HITS, SpellList.EOB1.flights.getValue(10).reach)
        assertEquals(Projectile.UNTIL_IT_HITS, SpellList.EOB1.flights.getValue(11).reach)
    }

    @Test
    fun `EoB2's flights are unchanged`() {
        val rows = listOf(
            Spell.MAGIC_MISSILE to MonsterSpell.MAGIC_MISSILE,
            Spell.MELFS_ACID_ARROW to MonsterSpell.MELFS_ACID_ARROW,
            Spell.FIREBALL to MonsterSpell.FIREBALL,
            Spell.HOLD_PERSON to MonsterSpell.HOLD_PERSON,
            Spell.LIGHTNING_BOLT to MonsterSpell.LIGHTNING_BOLT,
            Spell.ICE_STORM to MonsterSpell.ICE_STORM,
            Spell.HOLD_MONSTER to MonsterSpell.HOLD_MONSTER,
            Spell.FLAME_STRIKE to MonsterSpell.FLAME_STRIKE,
            Spell.A_MONSTERS_FIREBALL to MonsterSpell.MONSTER_FIREBALL,
            Spell.A_LESSER_FIREBALL to MonsterSpell.MONSTER_LESSER_FIREBALL,
            Spell.A_DEATH_SPELL to MonsterSpell.MONSTER_DEATH_SPELL,
            Spell.A_DISINTEGRATION to MonsterSpell.MONSTER_DISINTEGRATE,
            Spell.WOUNDS_CAUSED_AT_A_DISTANCE to MonsterSpell.MONSTER_CAUSE_CRITICAL_WOUNDS,
            Spell.STONE_AT_A_DISTANCE to MonsterSpell.MONSTER_FLESH_TO_STONE,
        )

        assertEquals(
            rows.mapIndexed { at, (spell, flies) -> at to Flies(spell, flies, flies.reach) }.toMap(),
            SpellList.EOB2.flights,
        )
    }

    private companion object {
        const val ANY_EVENT = 0xFFF8
    }
}
