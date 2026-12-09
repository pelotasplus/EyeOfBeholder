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
import pl.pelotasplus.eyeofbeholder.data.model.Eob1MonsterKinds
import pl.pelotasplus.eyeofbeholder.data.model.Flies
import pl.pelotasplus.eyeofbeholder.data.model.Food
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.HitPoints
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.MonsterInstance
import pl.pelotasplus.eyeofbeholder.data.model.MonsterRules
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSlot
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSpell
import pl.pelotasplus.eyeofbeholder.data.model.MonsterTypeId
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.PortraitId
import pl.pelotasplus.eyeofbeholder.data.model.SHOOTS_FOREVER
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.model.TakingAShot
import pl.pelotasplus.eyeofbeholder.data.model.XpPoints
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.DecRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.InfRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ItemsRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.MazRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.PalRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.ResourceRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VcnRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.VmpRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** What the first game's monsters shoot, kind by kind, and how often. */
@Category(NeedsGameData::class)
class Eob1ShootingTest {

    private val game = GameTitle.EOB1
    private val resources = ResourceRepositoryImpl(game)
    private val infs = InfRepositoryImpl(
        resources, MazRepositoryImpl(resources), VmpRepositoryImpl(resources), VcnRepositoryImpl(resources),
        PalRepositoryImpl(resources), CpsRepositoryImpl(resources), DecRepositoryImpl(resources), game = game,
    )
    private val levelOne = runBlocking { infs.loadInf("LEVEL1.INF").getOrThrow() }
    private val dungeon = runBlocking { ItemsRepositoryImpl(resources, game).loadItems().getOrThrow() }.items
    private val kinds = Eob1MonsterKinds.all

    private val everyDieHighest = Dice { times, pips, modifier -> times * pips + modifier }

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

    /** A monster of [type] on the square ahead, facing the party, as it arrives. */
    private fun shooter(type: Int) = MonsterInstance(
        index = MonsterSlot(0),
        unit = 0,
        location = AHEAD,
        place = SquarePlace.MIDDLE,
        direction = Direction.SOUTH,
        type = MonsterTypeId(type),
        gfxIndex = 0,
        mode = 0,
        pause = 0,
        weapon = 0,
        pocketItem = 0,
    ).rolledFor(kinds[type], everyDieHighest, MonsterRules.EOB1.shotReadiness)

    private fun facing(monster: MonsterInstance) = GameState(
        party = PartyState(Location(5, 6), Direction.NORTH),
        champions = listOf(champion(), champion()),
        monsters = listOf(monster),
        items = dungeon,
    )

    private fun shooting(dice: Dice = everyDieHighest) =
        TakingAShot(levelOne.subLevels.single(), level = 1, kinds = kinds, dice = dice, rules = MonsterRules.EOB1, flights = Flies.EOB1)

    /** What [type] looses at its first shot. */
    private fun firstShotOf(type: Int, dice: Dice = everyDieHighest): TakingAShot.Loosed {
        val monster = shooter(type)
        val world = facing(monster)
        val shot = assertIs<TakingAShot.Shot.Looses>(shooting(dice).taken(world, monster))
        return shooting(dice).loosed(world, shot)
    }

    private fun TakingAShot.Loosed.flying() = world.inFlight.single().spell

    @Test
    fun `kuo-toa fire a flat lightning`() {
        assertEquals(MonsterSpell.A_FLAT_LIGHTNING, firstShotOf(KUO_TOA).flying())
    }

    @Test
    fun `the mage casts its eight spells in order`() {
        var monster = shooter(MAGE)
        assertEquals(8, monster.shotsLeft)
        val cast = mutableListOf<MonsterSpell?>()

        repeat(8) {
            val world = facing(monster)
            val shot = assertIs<TakingAShot.Shot.Looses>(shooting().taken(world, monster))
            cast += shooting().loosed(world, shot).flying()
            monster = shot.monster.copy(stepsTillItShoots = 5)
        }

        assertEquals(
            listOf<MonsterSpell?>(MonsterSpell.ICE_STORM, MonsterSpell.LIGHTNING_BOLT, MonsterSpell.FIREBALL, MonsterSpell.FIREBALL) +
                List(4) { MonsterSpell.MAGIC_MISSILE },
            cast,
        )
        assertEquals(TakingAShot.Shot.NotThisTurn, shooting().taken(facing(monster), monster))
    }

    @Test
    fun `driders throw spears`() {
        val thrown = firstShotOf(DRIDER).world
        val spear = thrown.item(thrown.inFlight.single().what!!)!!

        assertEquals(dungeon[SPEAR].type, spear.type)
    }

    @Test
    fun `kenku fire magic missiles`() {
        assertEquals(MonsterSpell.MAGIC_MISSILE, firstShotOf(KENKU).flying())
    }

    @Test
    fun `the mind flayer blasts`() {
        val monster = shooter(MIND_FLAYER)
        val world = facing(monster)
        val shot = assertIs<TakingAShot.Shot.Looses>(shooting().taken(world, monster))

        assertIs<TakingAShot.Unflown.MindBlast>(shooting().loosed(world, shot).unflown)
        assertEquals(SHOOTS_FOREVER, shot.monster.shotsLeft)
    }

    @Test
    fun `Xanathar picks one of four`() {
        fun rolling(d4: Int) = Dice { times, pips, modifier -> if (pips == 4) d4 + 1 + modifier else times * pips + modifier }

        assertEquals(MonsterSpell.FIREBALL, firstShotOf(XANATHAR, rolling(0)).flying())
        assertEquals(MonsterSpell.MONSTER_DEATH_SPELL, firstShotOf(XANATHAR, rolling(1)).flying())
        assertEquals(MonsterSpell.MONSTER_DISINTEGRATE, firstShotOf(XANATHAR, rolling(2)).flying())

        val wounding = firstShotOf(XANATHAR, rolling(3))
        assertEquals(emptyList(), wounding.world.inFlight)
        val wounded = assertIs<TakingAShot.Unflown.EveryoneWounded>(wounding.unflown)
        assertEquals(listOf(PartySlot(0), PartySlot(1)), wounded.hurt)
        // two dice of eight and one more, all at their highest
        assertEquals(listOf(50 - 17, 50 - 17), wounding.world.champions.map { it.hitPoints.current })
    }

    @Test
    fun `kobolds never shoot`() {
        assertEquals(TakingAShot.Shot.NotThisTurn, shooting().taken(facing(shooter(KOBOLD)), shooter(KOBOLD)))
    }

    @Test
    fun `a shooter waits five turns between shots, the first at once`() {
        var monster = shooter(KUO_TOA)
        val turns = (1..7).map {
            val shot = shooting().taken(facing(monster), monster)
            monster = when (shot) {
                is TakingAShot.Shot.Looses -> shot.monster
                is TakingAShot.Shot.StillWaiting -> shot.monster
                TakingAShot.Shot.NotThisTurn -> monster
            }
            shot is TakingAShot.Shot.Looses
        }

        assertEquals(listOf(true, false, false, false, false, false, true), turns)
    }

    @Test
    fun `nothing else shoots`() {
        val shooters = kinds.filter { it.remoteWeapons.isNotEmpty() }.map { it.id }
        assertEquals(listOf(KUO_TOA, MAGE, DRIDER, KENKU, MIND_FLAYER, XANATHAR), shooters)
        assertNull(kinds[KOBOLD].remoteWeapons.firstOrNull())
    }

    private companion object {
        val AHEAD = Location(5, 5)
        const val KOBOLD = 0
        const val KUO_TOA = 4
        const val MAGE = 14
        const val DRIDER = 15
        const val KENKU = 16
        const val MIND_FLAYER = 17
        const val XANATHAR = 21
        const val SPEAR = 60
    }
}
