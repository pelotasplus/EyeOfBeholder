package pl.pelotasplus.eyeofbeholder.agent

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.experimental.categories.Category
import pl.pelotasplus.eyeofbeholder.NeedsGameData
import pl.pelotasplus.eyeofbeholder.data.ThePlayField
import pl.pelotasplus.eyeofbeholder.data.model.CarrySlot
import pl.pelotasplus.eyeofbeholder.data.model.CharacterClass
import pl.pelotasplus.eyeofbeholder.data.model.Projectile
import pl.pelotasplus.eyeofbeholder.data.model.Dice
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.ItemTypeId
import pl.pelotasplus.eyeofbeholder.data.model.ThrownSpell
import pl.pelotasplus.eyeofbeholder.data.model.TurningUndead
import pl.pelotasplus.eyeofbeholder.data.model.Holding
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.Preferences
import pl.pelotasplus.eyeofbeholder.data.model.RunningSpell
import pl.pelotasplus.eyeofbeholder.data.model.Spell
import pl.pelotasplus.eyeofbeholder.data.model.SpellSlot
import pl.pelotasplus.eyeofbeholder.data.model.ThePortal
import pl.pelotasplus.eyeofbeholder.data.model.SpellsRunning
import pl.pelotasplus.eyeofbeholder.data.model.AWallOfForce
import pl.pelotasplus.eyeofbeholder.data.model.WALL_OF_FORCE_BYTE
import pl.pelotasplus.eyeofbeholder.data.model.WallSide
import pl.pelotasplus.eyeofbeholder.data.model.WallsOfForce
import pl.pelotasplus.eyeofbeholder.data.model.WhatABlowLeaves
import pl.pelotasplus.eyeofbeholder.data.repository.SaveSlot
import pl.pelotasplus.eyeofbeholder.data.repository.SavedGameRepositoryImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The shortcuts and the looking-behind that QA mode gives an agent, on the
 * real play field.
 */
@Category(NeedsGameData::class)
class WhatQaModeDoesTest {

    private fun field(level: String, at: Location, facing: Direction): ThePlayField = runBlocking {
        ThePlayField().apply {
            opened(level, at, facing)
            until("the party") { viewModel.state.value.game.champions.isNotEmpty() }
        }
    }

    /**
     * A page holds nine spells and the book shows six, so what is memorised
     * past the sixth is only reached by the arrow under the list. Without it
     * a spell put there — as a cast and a rest put Bless there — cannot be cast.
     */
    @Test
    fun `the other half of a page is reached by scrolling`() = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)
        // until the page is full, whatever it started with
        while (field.viewModel.setUp(QaSetup.GiveSpell(champion = 3, spell = "magic missile")) == null) Unit

        assertNull(field.viewModel.act(AgentAction.UseHand(champion = 3, hand = 1)))
        field.until("the book open") { field.viewModel.observation()?.book != null }
        assertNull(field.viewModel.act(AgentAction.BookTab(page = 0)))
        assertTrue(requireNotNull(field.viewModel.observation()?.book).canScroll, "a page of more than six did not say it scrolls")

        assertNull(field.viewModel.act(AgentAction.BookScroll(down = true)))
        val book = requireNotNull(field.viewModel.observation()?.book)
        assertTrue(book.secondHalf, "the book did not turn to the second half")
        assertEquals("Magic Missile", book.lines.first())
    }

    @Test
    fun `a book put down while open goes on casting`() = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)
        delay(THE_OPENING)
        assertNull(field.viewModel.setUp(QaSetup.GiveSpell(champion = 3, spell = "magic missile")))

        assertNull(field.viewModel.act(AgentAction.UseHand(champion = 3, hand = 1)))
        field.until("the book open") { field.viewModel.observation()?.book != null }
        assertNull(field.viewModel.act(AgentAction.BookTab(page = 0)))
        assertNull(field.viewModel.act(AgentAction.TakeHand(champion = 3, hand = 1)))
        assertNull(field.viewModel.act(AgentAction.Reach(ahead = 0, side = AgentAction.Side.LEFT)))

        val line = requireNotNull(field.viewModel.observation()?.book).lines.indexOf("Magic Missile")
        assertNull(field.viewModel.act(AgentAction.BookLine(line = line)))
        field.until("the casting") { field.viewModel.observation()?.messages?.any { "casts magic missile" in it } == true }
        assertTrue(field.viewModel.observation()?.book != null, "the book shut once it was out of the hand")
    }

    @Test
    fun `a teleport puts the party where it says`() = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)

        assertNull(field.viewModel.setUp(QaSetup.Teleport(level = 5, x = 13, y = 12, facing = Direction.NORTH)))
        field.until("level 5") { field.viewModel.observation()?.let { it.level == 5 && it.at == Location(13, 12) } == true }
    }

    /** On the fourth floor, which places wolves: one put two squares ahead stands there, facing the party. */
    @Test
    fun `a monster can be put in front of the party`() = runBlocking {
        val field = field("LEVEL4.INF", Location(18, 14), Direction.NORTH)

        assertNull(field.viewModel.setUp(QaSetup.SpawnMonster(looksLike = "wolf", ahead = 2)))

        val wolf = requireNotNull(field.viewModel.inspection()).monsters.single { it.at == Location(18, 12) }
        assertEquals("wolf", wolf.looksLike)
        assertEquals(Direction.SOUTH, wolf.facing)
    }

    /** The view draws nothing beside the party, but a monster there strikes that side of it. */
    @Test
    fun `a monster at the party's shoulder is told`() = runBlocking {
        val field = field("LEVEL4.INF", Location(18, 14), Direction.NORTH)
        assertNull(field.viewModel.setUp(QaSetup.SpawnMonster(looksLike = "wolf", ahead = 1)))

        assertNull(field.viewModel.act(AgentAction.Turn(AgentAction.Side.RIGHT)))
        field.until("facing east") { field.viewModel.observation()?.facing == Direction.EAST }

        assertTrue(
            requireNotNull(field.viewModel.inspection()).monsters.any { it.looksLike == "wolf" && it.at == Location(18, 13) },
            "the wolf moved off the square to the party's left",
        )
        val beside = requireNotNull(field.viewModel.observation()).inSight.single { it.ahead == 0 && it.across == -1 }
        assertEquals("wolf", beside.monsters.single().looksLike)
    }

    /** The slot says what a blow came to for a moment only; the agent is told it until the next swing. */
    @Test
    fun `a blow is told after its slot has stopped saying it`() = runBlocking {
        val field = field("LEVEL4.INF", Location(18, 14), Direction.NORTH)
        assertNull(field.viewModel.setUp(QaSetup.SpawnMonster(looksLike = "wolf", ahead = 1)))

        assertNull(field.viewModel.act(AgentAction.UseHand(champion = 0, hand = 0)))
        field.until("the hand back at rest") {
            val world = field.viewModel.state.value.game
            !world.isRecovering(PartySlot(0), CarrySlot.BOTH_HANDS.first())
        }

        val hand = requireNotNull(field.viewModel.observation()).party.first { it.slot == 0 }.hands.first()
        assertTrue("(last: " in hand, "the blow was not told once the slot stopped saying it: $hand")
    }

    /**
     * What the party do while an arm is coming down at them waits for the
     * blow to land rather than being thrown away. A squareful of monsters
     * swing back to back, and a party whose every move mid-swing was refused
     * could never get one in between.
     */
    @Test
    fun `a turn made mid-swing is done once the blow lands`() = runBlocking {
        val field = field("LEVEL4.INF", Location(18, 14), Direction.NORTH)
        field.untilSwungAt()

        assertNull(field.viewModel.act(AgentAction.Turn(AgentAction.Side.RIGHT)), "a turn mid-swing was refused")
        assertEquals(Direction.NORTH, field.viewModel.observation()?.facing, "the turn went in under the swing")

        withTimeout(ALL_THE_READINGS) {
            while (field.viewModel.observation()?.facing != Direction.EAST) field.agentTime.advance(20)
        }
    }

    /** The camp key both opens and shuts it, so a late one would do the opposite of what was meant. */
    @Test
    fun `the camp asked for mid-swing is refused rather than held`() = runBlocking {
        val field = field("LEVEL4.INF", Location(18, 14), Direction.NORTH)
        field.untilSwungAt()

        assertEquals("Not done: the party are being swung at.", field.viewModel.act(AgentAction.Camp))
        field.agentTime.advance(1_000)
        assertNull(field.viewModel.state.value.menu, "the camp opened after the swing")
    }

    @Test
    fun `a look the floor does not place is refused, naming those it does`() {
        val field = field("LEVEL4.INF", Location(18, 14), Direction.NORTH)

        val refused = requireNotNull(field.viewModel.setUp(QaSetup.SpawnMonster(looksLike = "dragon")))

        assertTrue("wolf" in refused, refused)
    }

    /**
     * A spell with no effect, read off a scroll: the casting is noted as
     * reaching nothing. A book has no tab for a spell this high.
     */
    @Test
    fun `a spell with no effect is noted when cast`() = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)
        val before = Diagnostics.since(0).lastOrNull()?.number ?: 0
        val nothingYet = Spell.BIGBYS_CLENCHED_FIST

        // A casting straight after the floor opens can be lost to the opening.
        delay(THE_OPENING)
        field.read(nothingYet)
        field.until("the note") { Diagnostics.since(before).any { nothingYet.calledIt in it.said } }
    }

    /**
     * A power word read at a wolf two squares off, through the whole of a
     * casting: the wiring from the spell to the stone, on the floor's real
     * walls. Read until it takes, since the wolf gets a throw and real dice.
     */
    @Test
    fun `a power word turns a wolf two squares off to stone`() = runBlocking {
        val field = field("LEVEL4.INF", Location(18, 14), Direction.NORTH)
        assertNull(field.viewModel.setUp(QaSetup.SpawnMonster(looksLike = "wolf", ahead = 2)))

        fun aWolfIsStone() = requireNotNull(field.viewModel.inspection()).monsters
            .any { it.looksLike == "wolf" && it.stone }

        withTimeout(ALL_THE_READINGS) {
            while (!aWolfIsStone()) {
                field.read(Spell.POWER_WORD_STUN)
                delay(A_CASTING)
                assertNull(field.viewModel.act(AgentAction.TakeHand(champion = THE_MAGE, hand = 0)))
            }
        }
    }

    @Test
    fun `a turn undead read in play with nothing ahead has been written`() = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)
        delay(THE_OPENING)
        val before = Diagnostics.since(0).lastOrNull()?.number ?: 0

        field.read(Spell.TURN_UNDEAD)

        field.until("the words") { field.viewModel.observation()?.messages?.any { "turn undead" in it } == true }
        assertTrue(Diagnostics.since(before).none { Spell.TURN_UNDEAD.calledIt in it.said })
    }

    /** Read until it takes: the wolf can make its throw and only be wounded, and the dice are real. */
    @Test
    fun `a finger of death read in play reaches a wolf two squares off`() = runBlocking {
        val field = field("LEVEL4.INF", Location(18, 14), Direction.NORTH)
        delay(THE_OPENING)
        fun monsters() = field.viewModel.state.value.game.monsters
        val alreadyHere = monsters().map { it.index }.toSet()
        assertNull(field.viewModel.setUp(QaSetup.SpawnMonster(looksLike = "wolf", ahead = 2)))
        val wolf = monsters().single { it.index !in alreadyHere }

        fun struck() = monsters().firstOrNull { it.index == wolf.index }
            ?.let { it.hitPoints.current < wolf.hitPoints.current } ?: true

        assertFalse(struck())
        withTimeout(ALL_THE_READINGS) {
            while (!struck()) {
                field.read(Spell.FINGER_OF_DEATH)
                delay(A_CASTING)
                assertNull(field.viewModel.act(AgentAction.TakeHand(champion = THE_MAGE, hand = 0)))
            }
        }
    }

    /** The floor only ever conjures these, so the spawn has to find one in its scripts. */
    @Test
    fun `a turn undead read in play reaches a real skeleton warrior`() = runBlocking {
        val field = field("LEVEL2.INF", Location(12, 3), Direction.NORTH)
        delay(THE_OPENING)
        assertNull(field.viewModel.setUp(QaSetup.SpawnMonster(looksLike = "skelwar")))

        field.read(Spell.TURN_UNDEAD)

        field.until("the skeleton to be asked") {
            field.viewModel.state.value.game.monsters.any { it.location == Location(12, 2) && it.askedToTurn }
        }
    }

    /** Resistance 8 at the level a scroll reads at, 9, needs a 7. */
    @Test
    fun `a real skeleton warrior turns on the throw its own numbers ask for`() = runBlocking {
        val field = field("LEVEL2.INF", Location(12, 3), Direction.NORTH)
        delay(THE_OPENING)
        assertNull(field.viewModel.setUp(QaSetup.SpawnMonster(looksLike = "skelwar")))

        val state = field.viewModel.state.value
        val kinds = requireNotNull(state.inf).subLevels[state.subLevel].monsters
        fun castThrowing(thrown: Int) = TurningUndead(kinds, level = 2, dice = Dice { _, _, _ -> thrown })
            .castAt(state.game, ThrownSpell.AS_READ_FROM_A_SCROLL)

        assertFalse(castThrowing(6).reachedAny)
        val turned = castThrowing(7)
        assertTrue(turned.reachedAny)
        assertEquals(40, turned.world.monsters.single { it.location == Location(12, 2) }.afraidFor)
    }

    @Test
    fun `a remove paralysis read in play frees whoever is held`() = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)
        delay(THE_OPENING)
        assertNull(field.viewModel.setUp(QaSetup.Paralyse(THE_MAGE)))

        fun world() = field.viewModel.state.value.game
        assertTrue(world().championIn(PartySlot(THE_MAGE))!!.paralysed)

        field.read(Spell.REMOVE_PARALYSIS, by = THE_CLERIC)

        field.until("the mage to be let go") { !world().championIn(PartySlot(THE_MAGE))!!.paralysed }
        assertEquals(emptyList(), world().holding)
        assertTrue(
            field.viewModel.observation()!!.messages.none { "no longer paralyzed" in it },
            "the grip wore off by itself, which only a grip's own clock announces",
        )
    }

    /**
     * A slow poison read through the whole of a casting: turned away from
     * somebody with no poison and the scroll kept for the next try, then
     * settled on the poisoned mage.
     */
    @Test
    fun `a slow poison is refused the healthy and settles on the poisoned`() = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)
        delay(THE_OPENING)
        assertNull(field.viewModel.setUp(QaSetup.Poison(THE_MAGE)))

        fun slowed() = requireNotNull(field.viewModel.inspection()).running.toString().contains("slow poison", ignoreCase = true)

        field.read(Spell.SLOW_POISON, by = THE_CLERIC)
        assertNull(field.viewModel.act(AgentAction.CastOn(champion = 0)))
        field.until("the refusal") { field.viewModel.observation()?.messages?.last()?.contains("no effect") == true }
        assertFalse(slowed())

        assertNull(field.viewModel.act(AgentAction.UseHand(champion = THE_CLERIC, hand = 0)))
        assertNull(field.viewModel.act(AgentAction.CastOn(champion = THE_MAGE)))
        field.until("the spell to settle") { slowed() }
    }

    /** A dispel magic ends what runs on every champion, not only on whoever cast it. */
    @Test
    fun `a dispel magic ends the party's own spells`() = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)
        delay(THE_OPENING)
        assertNull(field.viewModel.setUp(QaSetup.Poison(ANOTHER)))

        fun slowed() = requireNotNull(field.viewModel.inspection()).running.toString().contains("slow poison", ignoreCase = true)

        field.read(Spell.SLOW_POISON, by = THE_CLERIC)
        assertNull(field.viewModel.act(AgentAction.CastOn(champion = ANOTHER)))
        field.until("the spell to settle") { slowed() }
        // what the cleric held went onto the pointer for the scroll
        assertNull(field.viewModel.act(AgentAction.TakeHand(champion = THE_CLERIC, hand = 0)))

        field.until("the casting to be over") {
            field.viewModel.observation()?.party?.get(THE_CLERIC)?.hands?.first()?.contains("recovering") == false
        }

        field.read(Spell.DISPEL_MAGIC, by = THE_MAGE)
        field.until("the slow poison to be dispelled") { !slowed() }
    }

    /**
     * The venom's live clock, held still until the spell is on: its first bite
     * takes the unslowed champion and passes over the slowed one.
     */
    @Test
    fun `the venom's clock bites past a slow poison`() = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)
        delay(THE_OPENING)
        field.agentTime.takeOver()

        assertNull(field.viewModel.setUp(QaSetup.Poison(THE_MAGE)))
        assertNull(field.viewModel.setUp(QaSetup.Poison(ANOTHER)))
        field.read(Spell.SLOW_POISON, by = THE_CLERIC)
        assertNull(field.viewModel.act(AgentAction.CastOn(champion = THE_MAGE)))

        fun hitPointsOf(slot: Int) = requireNotNull(field.viewModel.observation()).party[slot].hitPoints
        val mage = hitPointsOf(THE_MAGE)
        val other = hitPointsOf(ANOTHER)

        withTimeout(ALL_THE_READINGS) {
            while (hitPointsOf(ANOTHER) == other) field.agentTime.advance(A_CASTING)
        }

        assertEquals(mage, hitPointsOf(THE_MAGE), "the venom bit through the slow poison")
    }

    /**
     * A game loaded through the menus with a spell and a grip about to run
     * out: both clocks have to be going again, or neither would ever end.
     */
    @Test
    fun `a loaded game's spell runs out and its grip lets go`() = runBlocking {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)
        delay(THE_OPENING)
        val whose = PartySlot(THE_MAGE)
        val game = field.viewModel.state.value.game
        val heldMage = game.champions.mapIndexed { slot, who -> if (slot == THE_MAGE) who.paralysed(true) else who }
        val shut = Location(19, 16)
        val walled = game.wallsChanged(12, shut, WALL_OF_FORCE_BYTE)

        SavedGameRepositoryImpl(field.saves, GameTitle.EOB2).save(
            slot = SaveSlot.numberedFor(GameTitle.EOB2).first(),
            description = "Back later",
            savedAt = 0,
            level = 12,
            subLevel = field.viewModel.state.value.subLevel,
            champions = heldMage,
            world = walled.copy(
                champions = heldMage,
                running = SpellsRunning(listOf(RunningSpell(Spell.BLUR, whose, ticksLeft = A_FEW_TICKS, on = whose))),
                holding = listOf(Holding(whose, WhatABlowLeaves.PARALYSIS, ticksLeft = A_FEW_TICKS)),
                wallsOfForce = WallsOfForce(listOf(AWallOfForce(12, shut, ticksLeft = A_FEW_TICKS))),
            ),
            messages = emptyList(),
            preferences = Preferences(),
        ).getOrThrow()

        fun world() = field.viewModel.state.value.game

        assertNull(field.viewModel.act(AgentAction.Camp))
        for (line in listOf("Game Options", "Load Game", "Back later")) {
            field.until("\"$line\" to be offered") { field.viewModel.state.value.menu?.entries?.any { line in it.label } == true }
            assertNull(field.viewModel.act(AgentAction.Choose(field.viewModel.state.value.menu!!.entries.first { line in it.label }.label)))
        }

        field.until("the save to come back") { world().running.isOn(Spell.BLUR, whose) }
        assertTrue(world().championIn(whose)!!.paralysed)
        assertEquals(WALL_OF_FORCE_BYTE, world().wallByte(12, shut, WallSide.NORTH))

        field.until("the spell to run out") { !world().running.isOn(Spell.BLUR, whose) }
        field.until("the grip to let go") { !world().championIn(whose)!!.paralysed }
        field.until("the wall to come down") { world().wallByte(12, shut, WallSide.NORTH) != WALL_OF_FORCE_BYTE }
    }

    @Test
    fun `a scroll given is of the discipline its spell belongs to`() {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)

        assertNull(field.viewModel.setUp(QaSetup.GiveScroll(Spell.SLOW_POISON.calledIt)))
        assertEquals("Cleric Scroll of slow poison", field.viewModel.observation()?.holding)
    }

    /**
     * The first game numbers a cleric's scroll along the cleric's own list,
     * so cure light wounds, second on it, is a scroll worth 2.
     */
    @Test
    fun `an EoB1 scroll given is the first game's number`() = runBlocking {
        val game = GameTitle.EOB1
        val field = ThePlayField(game).apply {
            opened(game.startingLevel, game.startingAt, game.startingFacing)
            until("the party") { viewModel.state.value.game.champions.any { it.inTheParty } }
        }
        try {
            assertNull(field.viewModel.setUp(QaSetup.GiveScroll("Cure Light Wounds")))

            val held = requireNotNull(field.viewModel.state.value.game.held)
            assertEquals(EOB1_CLERIC_SCROLL, held.type)
            assertEquals(2, held.value)
        } finally {
            field.leave()
        }
    }

    /**
     * A wolf in front swinging at the party, on the agent's time. A spawned
     * wolf only fights once struck, and a lucky blow can kill it outright, so
     * a new one is put there and struck until one is swinging.
     */
    private suspend fun ThePlayField.untilSwungAt() {
        delay(THE_OPENING)
        val ahead = Location(18, 13)
        withTimeout(ALL_THE_READINGS) {
            while (!viewModel.state.value.game.pinnedByASwing) {
                if (viewModel.state.value.game.monsters.none { it.location == ahead && it.hitPoints.current > 0 }) {
                    agentTime.handBack()
                    assertNull(viewModel.setUp(QaSetup.SpawnMonster(looksLike = "wolf", ahead = 1)))
                    assertNull(viewModel.act(AgentAction.UseHand(champion = 0, hand = 0)))
                    agentTime.takeOver()
                }
                agentTime.advance(20)
            }
        }
    }

    /** A scroll is read at ninth level, but what it throws lands at the reader's own mage level. */
    @Test
    fun `a fireball read off a scroll lands at the reader's own mage level`() = runBlocking {
        val field = field("LEVEL4.INF", Location(18, 14), Direction.NORTH)
        delay(THE_OPENING)
        val mageLevel = requireNotNull(field.viewModel.state.value.game.champions[THE_MAGE].levelIn(CharacterClass.MAGE))
        assertTrue(mageLevel != ThrownSpell.AS_READ_FROM_A_SCROLL, "the mage reads at the scroll's own level")

        field.read(Spell.FIREBALL)

        var times: Int? = null
        field.until("the fireball") {
            times = field.viewModel.state.value.game.inFlight
                .firstOrNull { it.thrownBy == Projectile.Thrower.AChampion(PartySlot(THE_MAGE)) }
                ?.harm?.times
            times != null
        }
        assertEquals(mageLevel, times)
    }

    /** A scroll of [spell] swapped into the mage's free hand and read. */
    private suspend fun ThePlayField.read(spell: Spell, by: Int = THE_MAGE) {
        until("the hand to come back to rest") {
            viewModel.observation()?.party?.get(by)?.hands?.first()?.contains("recovering") == false
        }
        assertNull(viewModel.setUp(QaSetup.GiveScroll(spell.calledIt)))
        assertNull(viewModel.act(AgentAction.TakeHand(champion = by, hand = 0)))
        assertNull(viewModel.act(AgentAction.UseHand(champion = by, hand = 0)))
    }

    @Test
    fun `the game's own warnings are noted, and its quieter lines are not`() {
        Diagnostics.listen()
        val before = Diagnostics.since(0).lastOrNull()?.number ?: 0

        co.touchlab.kermit.Logger.w("QaTest") { "a warning worth seeing" }
        co.touchlab.kermit.Logger.d("QaTest") { "a line nobody needs" }

        val noted = Diagnostics.since(before).map { it.said }
        assertTrue(noted.any { "a warning worth seeing" in it }, "$noted")
        assertTrue(noted.none { "a line nobody needs" in it }, "$noted")
    }

    @Test
    fun `an item can be put on the pointer`() {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)

        assertNull(field.viewModel.setUp(QaSetup.GiveItem("dagger")))

        assertNotNull(field.viewModel.observation()?.holding)
    }

    @Test
    fun `a cleric's spell given goes among the prayers, not into a book`() {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)

        assertNull(field.viewModel.setUp(QaSetup.GiveSpell(champion = THE_CLERIC, spell = "bless")))

        val cleric = requireNotNull(field.viewModel.state.value.game.championIn(PartySlot(THE_CLERIC)))
        assertTrue(SpellSlot.Ready(Spell.BLESS) in cleric.clericSpells.slots, "bless is not among the prayers")
        assertFalse(SpellSlot.Ready(Spell.BLESS) in cleric.mageSpells.slots, "bless was written into a book")
    }

    /**
     * The frost giants' stone door: a Stone Gem in it plays the archway, then
     * the script moves the party to 17x23 on the third floor facing east. Under
     * the agent's clock that takes the archway's own length of waits, no more.
     */
    @Test
    fun `the prison portal goes through under the agent clock`() = runBlocking {
        val field = field("LEVEL14.INF", Location(14, 14), Direction.SOUTH)
        assertNull(field.viewModel.setUp(QaSetup.GiveItem("Stone Gem")))
        field.agentTime.takeOver()
        assertNull(field.viewModel.act(AgentAction.TouchWall))

        val archway = ThePortal.BEFORE_IT_STIRS.inMilliseconds + ThePortal.OPENS.size * ThePortal.A_STEP.inMilliseconds
        var waited = 0L
        while (field.viewModel.observation()?.level != 3 && waited < archway + A_MARGIN) {
            field.agentTime.advance(PORTAL_POLL)
            waited += PORTAL_POLL
        }

        val arrived = requireNotNull(field.viewModel.observation())
        assertEquals(3, arrived.level, "still on level ${arrived.level} after $waited ms of waits")
        assertEquals(Location(17, 23), arrived.at)
        assertEquals(Direction.EAST, arrived.facing)
    }

    @Test
    fun `healing mends everybody to the full`() {
        val field = field("LEVEL12.INF", Location(19, 15), Direction.SOUTH)

        assertNull(field.viewModel.setUp(QaSetup.Heal))

        requireNotNull(field.viewModel.inspection()).party.forEach { champion ->
            val (current, most) = champion.hitPoints.split("/")
            assertEquals(most, current, "${champion.name} was not mended")
        }
    }

    private companion object {
        /** Which of the saved party keeps a spellbook in hand. */
        const val THE_MAGE = 3
        const val THE_CLERIC = 2
        const val ANOTHER = 0
        const val A_FEW_TICKS = 40

        /** The first game's ITEM.DAT kind for a cleric's scroll. */
        val EOB1_CLERIC_SCROLL = ItemTypeId(35)

        const val THE_OPENING = 1_000L
        const val A_CASTING = 300L
        const val ALL_THE_READINGS = 60_000L

        const val PORTAL_POLL = 50L
        const val A_MARGIN = 2_000L
    }
}
