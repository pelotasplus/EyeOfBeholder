package pl.pelotasplus.eyeofbeholder.features.view_cone_debug

import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random
import pl.pelotasplus.eyeofbeholder.data.model.CampMenu
import pl.pelotasplus.eyeofbeholder.data.model.Ailment
import pl.pelotasplus.eyeofbeholder.data.model.CarrySlot
import pl.pelotasplus.eyeofbeholder.data.model.LaidOnAChampion
import pl.pelotasplus.eyeofbeholder.data.model.Race
import pl.pelotasplus.eyeofbeholder.data.model.Champion
import pl.pelotasplus.eyeofbeholder.data.model.CutScene
import pl.pelotasplus.eyeofbeholder.data.model.FadeToBlack
import pl.pelotasplus.eyeofbeholder.data.model.FlagBit
import pl.pelotasplus.eyeofbeholder.data.model.PartySlot
import pl.pelotasplus.eyeofbeholder.data.model.PaletteIndex
import pl.pelotasplus.eyeofbeholder.data.model.CharacterSheet
import pl.pelotasplus.eyeofbeholder.data.model.OpenSheet
import pl.pelotasplus.eyeofbeholder.data.model.SheetChoice
import pl.pelotasplus.eyeofbeholder.data.model.SlotTakes
import pl.pelotasplus.eyeofbeholder.data.model.championBoxes
import pl.pelotasplus.eyeofbeholder.data.model.MenuChoice
import pl.pelotasplus.eyeofbeholder.data.model.MetFigure
import pl.pelotasplus.eyeofbeholder.data.model.Naming
import pl.pelotasplus.eyeofbeholder.data.model.Typing
import pl.pelotasplus.eyeofbeholder.data.model.canTypeIntoTheGame
import pl.pelotasplus.eyeofbeholder.data.model.Cps
import pl.pelotasplus.eyeofbeholder.data.model.Dice
import pl.pelotasplus.eyeofbeholder.data.model.DialogAnswer
import pl.pelotasplus.eyeofbeholder.data.model.DialogueScene
import pl.pelotasplus.eyeofbeholder.data.model.DialogueScene.Companion.MORE
import pl.pelotasplus.eyeofbeholder.data.model.DialogueScene.Companion.OK
import pl.pelotasplus.eyeofbeholder.data.model.OnAParchment
import pl.pelotasplus.eyeofbeholder.data.model.DialogueTextId
import pl.pelotasplus.eyeofbeholder.data.model.DialogueText
import pl.pelotasplus.eyeofbeholder.data.model.DamageShown
import pl.pelotasplus.eyeofbeholder.data.model.Direction
import pl.pelotasplus.eyeofbeholder.data.model.Blow
import pl.pelotasplus.eyeofbeholder.data.model.AConeOfCold
import pl.pelotasplus.eyeofbeholder.data.model.AFanOfFlame
import pl.pelotasplus.eyeofbeholder.data.model.ALightningColumn
import pl.pelotasplus.eyeofbeholder.data.model.nimbleness
import pl.pelotasplus.eyeofbeholder.data.model.BurningHands
import pl.pelotasplus.eyeofbeholder.data.model.AWallOfForce
import pl.pelotasplus.eyeofbeholder.data.model.Disintegration
import pl.pelotasplus.eyeofbeholder.data.model.AVortex
import pl.pelotasplus.eyeofbeholder.data.model.Burst
import pl.pelotasplus.eyeofbeholder.data.model.AScroll
import pl.pelotasplus.eyeofbeholder.data.model.CampSpellMessages
import pl.pelotasplus.eyeofbeholder.data.model.CampSpellWork
import pl.pelotasplus.eyeofbeholder.data.model.Discipline
import pl.pelotasplus.eyeofbeholder.data.model.Fighting
import pl.pelotasplus.eyeofbeholder.data.model.Ring
import pl.pelotasplus.eyeofbeholder.data.model.Scribing
import pl.pelotasplus.eyeofbeholder.data.model.SpellChoosing
import pl.pelotasplus.eyeofbeholder.data.model.WhoDoesIt
import pl.pelotasplus.eyeofbeholder.data.model.WhoDoesTheWork
import pl.pelotasplus.eyeofbeholder.data.model.FleshToStone
import pl.pelotasplus.eyeofbeholder.data.model.Frightening
import pl.pelotasplus.eyeofbeholder.data.model.TurningUndead
import pl.pelotasplus.eyeofbeholder.data.model.THROWN_CPS
import pl.pelotasplus.eyeofbeholder.data.model.HandRecovering
import pl.pelotasplus.eyeofbeholder.data.model.MonsterInstance
import pl.pelotasplus.eyeofbeholder.data.model.MonsterPose
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSlot
import pl.pelotasplus.eyeofbeholder.data.model.NpcId
import pl.pelotasplus.eyeofbeholder.data.model.NpcMeeting
import pl.pelotasplus.eyeofbeholder.data.model.MonsterPathing
import pl.pelotasplus.eyeofbeholder.data.model.MonsterStepping
import pl.pelotasplus.eyeofbeholder.data.model.MonstersTurn
import pl.pelotasplus.eyeofbeholder.data.model.DoorMessages
import pl.pelotasplus.eyeofbeholder.data.model.DoorSounds
import pl.pelotasplus.eyeofbeholder.data.model.FloorClocks
import pl.pelotasplus.eyeofbeholder.data.model.FloorReach
import pl.pelotasplus.eyeofbeholder.data.model.Projectile
import pl.pelotasplus.eyeofbeholder.data.model.ThrownSpell
import pl.pelotasplus.eyeofbeholder.data.model.ViewPlace
import pl.pelotasplus.eyeofbeholder.data.model.ForcingADoor
import pl.pelotasplus.eyeofbeholder.data.model.Font
import pl.pelotasplus.eyeofbeholder.data.model.GameState
import pl.pelotasplus.eyeofbeholder.data.model.GameTitle
import pl.pelotasplus.eyeofbeholder.data.model.GroupTurns
import pl.pelotasplus.eyeofbeholder.data.model.eob1StartingParty
import pl.pelotasplus.eyeofbeholder.data.model.laidOut
import pl.pelotasplus.eyeofbeholder.data.model.HandUse
import pl.pelotasplus.eyeofbeholder.data.model.TheBeholderBonus
import pl.pelotasplus.eyeofbeholder.data.model.TheFirstEnding
import pl.pelotasplus.eyeofbeholder.data.model.ThePortal
import pl.pelotasplus.eyeofbeholder.data.model.XanatharsDeath
import pl.pelotasplus.eyeofbeholder.data.model.Inf
import pl.pelotasplus.eyeofbeholder.data.model.InventorySlot
import pl.pelotasplus.eyeofbeholder.data.model.inventorySlotAt
import pl.pelotasplus.eyeofbeholder.data.model.inventorySlotPositions
import pl.pelotasplus.eyeofbeholder.data.model.Item
import pl.pelotasplus.eyeofbeholder.data.model.SquarePlace
import pl.pelotasplus.eyeofbeholder.data.model.ItemIndex
import pl.pelotasplus.eyeofbeholder.data.model.WallAction
import pl.pelotasplus.eyeofbeholder.data.model.doesWhenClicked
import pl.pelotasplus.eyeofbeholder.data.model.inTheFrontRank
import pl.pelotasplus.eyeofbeholder.data.model.ChampionMessages
import pl.pelotasplus.eyeofbeholder.data.model.Damage
import pl.pelotasplus.eyeofbeholder.data.model.ItemKind
import pl.pelotasplus.eyeofbeholder.data.model.TurningToStone
import pl.pelotasplus.eyeofbeholder.data.model.script.ItemOverrides
import pl.pelotasplus.eyeofbeholder.data.model.SubLevel
import pl.pelotasplus.eyeofbeholder.data.model.ItemMessages
import pl.pelotasplus.eyeofbeholder.data.model.Potion
import pl.pelotasplus.eyeofbeholder.data.model.ItemNames
import pl.pelotasplus.eyeofbeholder.data.model.ItemTypes
import pl.pelotasplus.eyeofbeholder.data.model.OriginalSave
import pl.pelotasplus.eyeofbeholder.data.model.ClickedWall
import pl.pelotasplus.eyeofbeholder.data.model.LevelScriptRunner
import pl.pelotasplus.eyeofbeholder.data.model.worthNoticing
import pl.pelotasplus.eyeofbeholder.data.model.Maz
import pl.pelotasplus.eyeofbeholder.data.model.WallSide
import pl.pelotasplus.eyeofbeholder.data.model.WhatABlowLeaves
import pl.pelotasplus.eyeofbeholder.data.model.WhereASpellLands
import pl.pelotasplus.eyeofbeholder.data.model.Location
import pl.pelotasplus.eyeofbeholder.data.model.OnAPlate
import pl.pelotasplus.eyeofbeholder.data.model.Palette
import pl.pelotasplus.eyeofbeholder.data.model.PartyState
import pl.pelotasplus.eyeofbeholder.data.model.PlayField
import pl.pelotasplus.eyeofbeholder.data.model.RGB
import pl.pelotasplus.eyeofbeholder.data.model.imageOf
import pl.pelotasplus.eyeofbeholder.data.model.Debugging
import pl.pelotasplus.eyeofbeholder.data.model.Preferences
import pl.pelotasplus.eyeofbeholder.data.model.Rest
import pl.pelotasplus.eyeofbeholder.data.model.Resting
import pl.pelotasplus.eyeofbeholder.data.model.RunningSpell
import pl.pelotasplus.eyeofbeholder.data.model.SettlesOn
import pl.pelotasplus.eyeofbeholder.data.model.TheGameIsWatched
import pl.pelotasplus.eyeofbeholder.agent.AgentTime
import pl.pelotasplus.eyeofbeholder.agent.AgentAction
import pl.pelotasplus.eyeofbeholder.agent.AgentLink
import pl.pelotasplus.eyeofbeholder.agent.Diagnostics
import pl.pelotasplus.eyeofbeholder.agent.InspectedChampion
import pl.pelotasplus.eyeofbeholder.agent.InspectedMonster
import pl.pelotasplus.eyeofbeholder.agent.Inspection
import pl.pelotasplus.eyeofbeholder.agent.QaSetup
import pl.pelotasplus.eyeofbeholder.data.model.MonsterMode
import pl.pelotasplus.eyeofbeholder.data.model.SpellCapacity
import pl.pelotasplus.eyeofbeholder.data.model.SpellPages
import pl.pelotasplus.eyeofbeholder.data.model.SpellSlot
import pl.pelotasplus.eyeofbeholder.data.model.script.CreateMonster
import pl.pelotasplus.eyeofbeholder.agent.Observation
import pl.pelotasplus.eyeofbeholder.agent.Png
import pl.pelotasplus.eyeofbeholder.agent.SeenDialogue
import pl.pelotasplus.eyeofbeholder.agent.toldAs
import pl.pelotasplus.eyeofbeholder.data.model.ChampionBox
import pl.pelotasplus.eyeofbeholder.agent.observe
import pl.pelotasplus.eyeofbeholder.data.model.tintedAsMagical
import pl.pelotasplus.eyeofbeholder.data.model.anybodyStillHurt
import pl.pelotasplus.eyeofbeholder.data.model.inSight
import pl.pelotasplus.eyeofbeholder.data.model.night
import pl.pelotasplus.eyeofbeholder.data.model.RestQuestion
import pl.pelotasplus.eyeofbeholder.data.model.SpellBook
import pl.pelotasplus.eyeofbeholder.data.model.SpellBookLayout
import pl.pelotasplus.eyeofbeholder.data.model.withBook
import pl.pelotasplus.eyeofbeholder.data.model.Wounding
import pl.pelotasplus.eyeofbeholder.data.model.Wounds
import pl.pelotasplus.eyeofbeholder.data.model.WatchingTheRest
import pl.pelotasplus.eyeofbeholder.data.model.SoundBank
import pl.pelotasplus.eyeofbeholder.data.model.TrackIndex
import pl.pelotasplus.eyeofbeholder.data.model.Volume
import pl.pelotasplus.eyeofbeholder.data.model.SavedGame
import pl.pelotasplus.eyeofbeholder.data.model.rightNow
import pl.pelotasplus.eyeofbeholder.data.model.ScriptEvent
import pl.pelotasplus.eyeofbeholder.data.model.ScriptTimer
import pl.pelotasplus.eyeofbeholder.data.model.ScriptQuestion
import pl.pelotasplus.eyeofbeholder.data.model.MonsterSpell
import pl.pelotasplus.eyeofbeholder.data.model.ScriptSpeech
import pl.pelotasplus.eyeofbeholder.data.model.Spell
import pl.pelotasplus.eyeofbeholder.data.model.SpellMessages
import pl.pelotasplus.eyeofbeholder.data.model.SparksInTheRoom
import pl.pelotasplus.eyeofbeholder.data.model.SparksOverTheParty
import pl.pelotasplus.eyeofbeholder.data.model.insalGoneInTheNight
import pl.pelotasplus.eyeofbeholder.data.model.spellsEndedByARest
import pl.pelotasplus.eyeofbeholder.data.model.ScriptStage
import pl.pelotasplus.eyeofbeholder.data.model.ScriptsInTurn
import pl.pelotasplus.eyeofbeholder.data.model.TELEPORTER_PULSE
import pl.pelotasplus.eyeofbeholder.data.model.TeleporterPulse
import pl.pelotasplus.eyeofbeholder.data.model.Ticks
import pl.pelotasplus.eyeofbeholder.data.model.TakingAShot
import pl.pelotasplus.eyeofbeholder.data.model.ViewPort
import pl.pelotasplus.eyeofbeholder.data.model.levelNumber
import pl.pelotasplus.eyeofbeholder.data.model.pushedBack
import pl.pelotasplus.eyeofbeholder.data.model.Flight
import pl.pelotasplus.eyeofbeholder.data.model.canBeReachedOnto
import pl.pelotasplus.eyeofbeholder.data.model.canBeWalkedOnto
import pl.pelotasplus.eyeofbeholder.data.model.speakerFrom
import pl.pelotasplus.eyeofbeholder.data.model.spokenBy
import pl.pelotasplus.eyeofbeholder.data.model.teleportersInView
import pl.pelotasplus.eyeofbeholder.data.model.wallsInSight
import pl.pelotasplus.eyeofbeholder.data.model.script.Dialog
import pl.pelotasplus.eyeofbeholder.data.model.itemIcon
import pl.pelotasplus.eyeofbeholder.data.model.toImageBitmap
import pl.pelotasplus.eyeofbeholder.data.repository.CpsRepository
import pl.pelotasplus.eyeofbeholder.data.repository.DialogueTextRepository
import pl.pelotasplus.eyeofbeholder.data.repository.FontRepository
import pl.pelotasplus.eyeofbeholder.data.repository.AudioSink
import pl.pelotasplus.eyeofbeholder.data.repository.ItemsRepository
import pl.pelotasplus.eyeofbeholder.data.repository.PlayingSound
import pl.pelotasplus.eyeofbeholder.data.repository.ItemTypesRepository
import pl.pelotasplus.eyeofbeholder.data.repository.SavedGameRepository
import pl.pelotasplus.eyeofbeholder.data.repository.SoundRepository
import pl.pelotasplus.eyeofbeholder.data.model.sequence.FinaleFrames
import pl.pelotasplus.eyeofbeholder.data.model.sequence.SequenceCommand
import pl.pelotasplus.eyeofbeholder.data.model.sequence.SequenceScreen
import pl.pelotasplus.eyeofbeholder.data.model.sequence.TheCredits
import pl.pelotasplus.eyeofbeholder.data.model.sequence.TheFinale
import pl.pelotasplus.eyeofbeholder.data.model.sequence.TheFinaleScript
import pl.pelotasplus.eyeofbeholder.data.model.sequence.toImageBitmap
import pl.pelotasplus.eyeofbeholder.data.repository.CreditsRepository
import pl.pelotasplus.eyeofbeholder.data.repository.OriginalSaveRepository
import pl.pelotasplus.eyeofbeholder.data.repository.OriginalSaveRepositoryImpl
import pl.pelotasplus.eyeofbeholder.data.repository.PalRepository
import pl.pelotasplus.eyeofbeholder.data.repository.ViewConeRepository

@Stable
class ViewConeDebugViewModel(
    private val viewConeRepository: ViewConeRepository,
    private val cpsRepository: CpsRepository,
    private val dialogueTextRepository: DialogueTextRepository,
    private val fontRepository: FontRepository,
    /** For the one scene whose colours come from a file of their own. */
    private val palRepository: PalRepository,
    private val creditsRepository: CreditsRepository,
    private val originalSaveRepository: OriginalSaveRepository,
    private val savedGames: SavedGameRepository,
    private val itemTypesRepository: ItemTypesRepository,
    private val itemsRepository: ItemsRepository,
    private val soundRepository: SoundRepository,
    private val audioSink: AudioSink,
    private val debugging: Debugging,
    private val watched: TheGameIsWatched,
    private val agentTime: AgentTime,
    agentLink: AgentLink,
    private val game: GameTitle = GameTitle.EOB2,
) : ViewModel(), AgentLink.Game {

    init {
        agentLink.attach(this)
    }

    // The speaker outlives the game; whatever this one set going would play
    // on over the next.
    override fun onCleared() {
        audioSink.stopAll()
    }

    /**
     * One beat of a clock: the wait, and then however long nobody was looking.
     *
     * Every clock in here goes through this rather than waiting directly, so
     * that a game nobody is watching stops happening — see [TheGameIsWatched].
     * A hidden tab costs at most the one beat already in flight; after that
     * each clock stands still exactly where it was and carries on from there.
     *
     * The waiting comes after the delay rather than before it so that a clock
     * started while hidden does not fire its first beat immediately on being
     * looked at again.
     *
     * While an agent is playing, the game runs only when it says to wait —
     * see [AgentTime] — and whether anybody is looking does not come into it.
     * The wait itself is then counted in the agent's time, so a clock does
     * not fire the moment a wait starts.
     */
    private suspend fun tick(wait: Long) {
        if (agentTime.driving.value) {
            agentTime.runFor(wait)
            return
        }

        delay(wait)

        if (agentTime.driving.value) {
            agentTime.mayRun()
            return
        }

        if (watched.watched.value) return

        // One line per clock, so eight of them on a tab being hidden. Kept at
        // debug for that reason: the transition itself is said once, over in
        // TheGameIsWatched, and that is the line worth reading.
        Logger.d(TAG) { "A clock stops: nobody is looking" }
        watched.watched.first { it }
        Logger.d(TAG) { "A clock carries on" }
    }

    private suspend fun tick(wait: Ticks) = tick(wait.inMilliseconds)

    private var playFieldBackground: Cps? = null
    private var decorations: Cps? = null
    private var dialogueFrame: Cps? = null
    private var portraits: Cps? = null
    private var metPortraits: Cps? = null
    private var invent: Cps? = null
    private var carriedItemIcons: Cps? = null

    /** The sheet the splash a blow is reported on is cut from. */
    private var thrownShapes: Cps? = null
    private var itemTypes: ItemTypes? = null

    /** What every item in the game is called, which no save carries. */
    private var itemNames: ItemNames? = null

    private var font: Font? = null
    private var menuFont: Font? = null
    private var scriptRunner: LevelScriptRunner? = null
    private var speaker: DialogueScene.Picture? = null

    /** Whether the script running has put a speech up, which it holds until it ends. */
    private var scriptIsSpeaking = false

    private var drawnFrom: Pair<String, Cps>? = null

    /**
     * The speeches standing in the dialogue box, which stay in it until the
     * script draws the box again.
     *
     * Saying a thing and waiting for it to be acknowledged are two
     * instructions, and the second of them usually has nothing of its own to
     * say — so without this the words would go up and then be wiped by the
     * button that answers them.
     */
    private var standingInTheBox = emptyList<String>()

    /**
     * How many lines of what stands in the box have been read already.
     *
     * The box scrolls and never goes back: what is said next is written on
     * from here rather than from the top of the conversation. Without it a
     * reply sends the reader back to the beginning of the speech it answers.
     */
    private var linesReadInTheBox = 0

    /** The archway standing over the view, while one is opening. */
    private var portalShowing: ThePortal.Showing? = null
    private var lightningShowing: ALightningColumn? = null
    private var xanatharDying: XanatharsDeath.Drawing? = null

    /** The scripts the floor has set off, the front one holding the world. */
    private val playing = ScriptsInTurn(viewModelScope)

    /** How many times the game has been begun again, which a script set off before that belongs to none of. */
    private var gamesBegun = 0

    /** From the moment the game is won until a new one is begun. */
    private var theGameIsOver = false

    /** Steps taken since the floor last restocked — see [countedTheStep]. */
    private var stepsWalked = 0

    /**
     * Whether the script running has taken the party over.
     *
     * A script owns the world it is changing, but not the party standing in
     * it — they can walk away from a door it is opening. Once it moves or
     * turns them the two cannot both steer, and it wins until it ends.
     */
    private var scriptHasTheParty = false

    /** Whether the game has been set going, so that asking twice does nothing. */
    private var started = false

    /** Redrawing the view for a teleporter's flicker, while one is in sight. */
    private var flickering: Job? = null

    /** Counting down whatever walls of force are standing, while any are. */
    private var walling: Job? = null

    /** Moving whatever doors are on their way somewhere. */
    private var swingingDoors: Job? = null

    /** Flickering the name of whoever is waiting to change places. */
    private var flickeringName: Job? = null

    /** Counting whatever hands have swung back to rest. */
    private var recoveringHands: Job? = null
    private var defending: Job? = null
    private var fadingDamage: Job? = null
    private var burning: Job? = null

    /**
     * A casting, from the sparks going up to the square being asked what it
     * makes of the spell. One at a time, so a second click while the first is
     * still sparking does not have two squares answering at once.
     */
    private var casting: Job? = null

    /** Taking the silhouette off whatever was struck. */
    private var fading: Job? = null

    /** The clock the party's step and the monsters' turns are wound by. */
    private var fighting: Job? = null

    /**
     * Kept here rather than by [fighting], which stops for every menu and box:
     * a floor's clock waits out a pause and goes on from where it was.
     */
    private val floorClocks = FloorClocks()

    /**
     * How much of the party's own step is still to run.
     *
     * Not in the world, for all that it is the world it holds up: a script is
     * handed the world and hands one back, so a number the party's clock wrote
     * into it would be restored to whatever it was when the script began — and
     * a step that never finishes is a party that can never move again.
     */
    private var stepStillRunning = 0

    /**
     * What the party did while an arm was coming down at them, done the moment
     * it lands and before any other monster's turn comes round. Without it a
     * squareful of monsters swing back to back and nothing the party try ever
     * finds a gap. Only the first is kept: one thing gets done per gap.
     */
    private var heldForTheSwing: Event? = null

    /** How long until the venom takes its next bite out of everyone it has. */
    private var untilPoisonBites = 0
    private var pulse = TeleporterPulse.AS_LAID_OUT
    private var tickNow = 0

    /** The last thing said about each monster's turn, so it is not said twice. */
    private val lastTurnLine = mutableMapOf<MonsterSlot, String>()
    private var stepsTaken = 0
    private var goingRight = true

    /** The view as last drawn, which a script's words are written over. */
    private var drawn: ViewPort? = null

    /** The clock the party sleep on, while they are asleep. */
    private var sleeping: Job? = null

    /** How long they have slept this rest, so waking early can say so. */
    private var hoursSlept = 0

    /** The starving question, while one is waiting to be answered. */
    private var sleepingOnHungry: CompletableDeferred<Boolean>? = null

    /** What the camp is asking who is to do, while the portraits wait to be clicked. */
    private var spellWorkAsked: CampSpellWork? = null

    /** Who stays checkered over from the question until the camp is back. */
    private var spellWorkGreyed: Set<PartySlot> = emptySet()

    /** The spells a champion is choosing, while Memorize or Pray is open. */
    private var choosingSpells: SpellChoosing? = null

    /** The mage scribing, and the scrolls they are offered. */
    private var scribingMage: PartySlot? = null
    private var scrollsOffered: List<AScroll> = emptyList()

    /**
     * Whether spells were chosen this time in camp and not yet rested for,
     * which leaving the camp says something about. Each camp starts without.
     */
    private var spellsWantARest = false

    /** What a message box gives way to when it is read, and the clock that reads it unasked. */
    private var afterTheMessage: CampMenu? = null
    private var messageTimeout: Job? = null

    /** Emptying the party's stomachs, which runs for as long as the game does. */
    private var hungering: Job? = null

    /** Whatever is being heard, so that the next thing can take its place. */
    private var sounding: PlayingSound? = null

    /** What a script asked, waiting on the click that answers it. */
    private val awaiting = PendingQuestion()

    private val _state = MutableStateFlow(
        State(game = GameState(party = PartyState(position = game.startingAt, facing = game.startingFacing))),
    )
    val state = _state.asStateFlow()

    // The game is won wherever the killing blow came from — a swing, a spell
    // landing on the fight clock, the floor making room, a script — so it is
    // noticed here rather than at each of them. And it is acted on from here,
    // in a coroutine of its own: beginning again stops the clocks, and a clock
    // that stopped itself would be stopped halfway through its own turn.
    init {
        viewModelScope.launch {
            _state.map { it.game.theEndingIsOwed }.distinctUntilChanged().collect { owed ->
                if (owed) theGameIsWon()
            }
        }
    }

    /**
     * Why [event] would be turned away now, or nothing where it would be
     * done. Asked before anything else of an event, in this order, which is
     * also what an agent is told when what it did came to nothing.
     */
    private fun turnedAway(event: Event): String? {
        // A scene that has taken the whole screen has taken the keyboard with
        // it. There is no dungeon on screen to act on, and the party are not
        // standing anywhere yet — swinging at the room they will be put back
        // into is how a fight starts in the forest before the ending is over.
        if (theScreenIsGivenOver && event !is Event.Initialize) return "a scene has the screen"

        // Once the game is won its ending is read, and nothing else is done.
        if (theGameIsOver && event !is Event.DialogAnswered && event !is Event.Initialize) return "the game has been won"

        // A script running is not a reason to stand still: a door swinging
        // somewhere can be watched, or turned away from, while it swings. Only
        // a script that has taken the party — walked them somewhere, turned
        // them to face something — steers them, and then they are its until it
        // is done. Answering is never steering; it is what a script asking a
        // question waits for.
        // A script waiting to be answered is not one of those, and saying it
        // was sends whoever is playing looking for a party that is going
        // nowhere. The dialogue is the thing in the way, so it is what is said.
        // A script's box still being written has nothing to click yet, and a
        // click on it only wipes it until the script draws it again.
        if (event is Event.DialogAnswered && _state.value.dialog?.scene?.buttons?.isEmpty() == true &&
            !awaiting.isWaiting && (playing.running || aSceneIsPlaying)
        ) {
            return "the dialogue has no buttons yet"
        }

        if (scriptHasTheParty && event !is Event.DialogAnswered) {
            return if (_state.value.dialog != null) "a dialogue is up" else "a script is moving the party"
        }

        // Anything wakes a sleeping party, which is doing something.
        if (sleeping?.isActive == true && sleepingOnHungry == null && event.isTheirOwnDoing) return null

        // An open menu takes clicks, typing and the camp, and nothing else.
        val menu = _state.value.menu
        if (menu != null && event !is Event.Initialize) {
            return if (event is Event.ClickedTheView || event is Event.Typed || event is Event.Camp) null
            else "a menu is open"
        }

        // A dialogue owns the screen the same way, and goes the same two ways
        // it came: one of its own words is clicked, or the script that put it
        // up finishes. A key pressed under it does nothing — the party do not
        // walk out from under a speech, and a step that took them out of one
        // was a step that answered nothing.
        if (_state.value.dialog != null && event.isTheirOwnDoing) return "a dialogue is up"

        // And between one page of a speech and the next, with nothing on
        // screen for a moment: the script that is speaking works on the world
        // as it was when it began, and puts that back when it ends, so a thing
        // done in the gap would be undone.
        if (scriptIsSpeaking && playing.running && event.isTheirOwnDoing && event !is Event.DialogAnswered) {
            return "a dialogue is up"
        }

        // Nothing the party do gets done while an arm is coming down at them.
        // Only the party are held: the doors and the other monsters carry on
        // underneath, which keeps them from hitching.
        if (event.isTheirOwnDoing && _state.value.game.pinnedByASwing) return BEING_SWUNG_AT

        // Nor while a spell's show is up: the dungeon stands still for it,
        // and the party with it, so nothing is done before the spell lands.
        // The front rank's strike is held here too, though a coming swing
        // does not hold it.
        if ((event.isTheirOwnDoing || event is Event.FrontRankStrikes) && aSpellIsShowing()) {
            return SPELL_STILL_BEING_CAST
        }

        // A spell picked while the last is still being cast is dropped on the floor.
        if (event is Event.ClickedTheView && openBook != null && casting?.isActive == true &&
            game.playField.book.partAt(event.x, event.y) is SpellBookLayout.Part.Line
        ) {
            return SPELL_STILL_BEING_CAST
        }

        // A spell is spent before its sparks and lands after them, so a game
        // saved in between keeps the spending and loses what it gave.
        if (event is Event.Camp && casting?.isActive == true) return SPELL_STILL_BEING_CAST

        // A party do not move as fast as a key repeats. Four ticks a step is
        // transcribed rather than tuned, and it is what makes stepping round a
        // monster a matter of timing rather than of holding a key down.
        if (event.isAStep && stepStillRunning > 0) return STEP_STILL_RUNNING

        return null
    }

    /** The last play field drawn, which is what an agent is shown as the screen. */
    private var lastScreen: PlayField? = null

    /** The screen as it was last drawn, as a PNG, or none before the first. */
    override fun frame(): ByteArray? = (sceneScreen?.getRows() ?: fadedScreen ?: lastScreen?.getRows())?.let(Png::of)

    /**
     * An agent doing what a player does — see [AgentAction] — by the same
     * click or key the player's would be. Says why it could not, or nothing
     * where it was done.
     */
    override fun act(action: AgentAction): String? {
        val event: Event = when (action) {
            is AgentAction.Step -> when (action.way) {
                AgentAction.Way.FORWARD -> Event.MoveForward
                AgentAction.Way.BACK -> Event.MoveBackwards
                AgentAction.Way.LEFT -> Event.StrafeLeft
                AgentAction.Way.RIGHT -> Event.StrafeRight
            }
            is AgentAction.Turn -> if (action.toThe == AgentAction.Side.LEFT) Event.RotateLeft else Event.RotateRight
            AgentAction.FrontRankStrikes -> {
                turnedAway(Event.FrontRankStrikes)?.let { why -> return "Not done: $why." }
                onEvent(Event.FrontRankStrikes)
                return if (handsThatLastWent > 0) null
                else "No hand in the front rank went: each is recovering, holds nothing that swings, or belongs to a champion who cannot strike."
            }
            AgentAction.Camp -> Event.Camp
            is AgentAction.Answer -> Event.DialogAnswered(DialogAnswer.forButton(action.button))
            is AgentAction.UseHand -> handPoint(action.champion, action.hand)?.let { (x, y) -> Event.UsedWhatIsAt(x, y) }
                ?: return "There is no hand ${action.hand} on champion ${action.champion}."
            is AgentAction.TakeHand -> handPoint(action.champion, action.hand)?.let { (x, y) -> Event.ClickedTheView(x, y) }
                ?: return "There is no hand ${action.hand} on champion ${action.champion}."
            is AgentAction.PutInPack -> return putInPack(action.champion)
            is AgentAction.TakeFromPack -> return takeFromPack(action.champion, action.item)
            is AgentAction.Wear -> return wear(action.champion)
            is AgentAction.TakeOff -> return takeOff(action.champion, action.item)
            is AgentAction.Reach -> return reachedByName(action.ahead, action.side)
            is AgentAction.Swap -> return swappedByName(action.champion, action.with)
            is AgentAction.Throw -> {
                if (_state.value.game.held == null) return "Nothing is on the pointer."
                Event.Threw(fromTheLeft = action.side == AgentAction.Side.LEFT)
            }
            AgentAction.TouchWall -> aimAtTheWallAhead()?.let { (x, y) -> Event.ClickedTheView(x, y) }
                ?: return "Nothing on the wall ahead answers a hand."
            is AgentAction.CastOn -> championBoxes.getOrNull(action.champion)
                ?.let { Event.ClickedTheView(it.left + BOX_INSET, it.top + BOX_INSET) }
                ?: return "There is no champion ${action.champion}."
            is AgentAction.Choose -> {
                val menu = _state.value.menu ?: return "No menu is open."
                val world = _state.value.game
                val entry = menu.entries.firstOrNull { it.toldAs(world).equals(action.label.trim(), ignoreCase = true) }
                    ?: return "The menu has no \"${action.label}\": ${menu.entries.map { it.toldAs(world) }.filter { it.isNotBlank() }}"
                Event.ClickedTheView(menu.left + entry.left + entry.width / 2, menu.top + entry.top + entry.height / 2)
            }
            is AgentAction.BookTab -> {
                if (openBook == null) return "No book is open."
                val layout = game.playField.book
                Event.ClickedTheView(
                    layout.tabLeft + action.page * layout.tabWidth + layout.tabWidth / 2,
                    layout.top + layout.tabHeight / 2,
                )
            }
            is AgentAction.BookLine -> {
                if (openBook == null) return "No book is open."
                val layout = game.playField.book
                Event.ClickedTheView(
                    layout.lineLeft + BOX_INSET,
                    layout.lineTop + action.line * SpellBookLayout.LINE_HEIGHT + SpellBookLayout.LINE_HEIGHT / 2,
                )
            }
            AgentAction.BookAbort -> {
                if (openBook == null) return "No book is open."
                val layout = game.playField.book
                Event.ClickedTheView(layout.abortLeft + BOX_INSET, layout.abortTop + layout.abortHeight / 2)
            }
            is AgentAction.BookScroll -> {
                val book = openBook ?: return "No book is open."
                if (!game.playField.book.hasButtons) {
                    turnTo(book.scrolled())
                    return null
                }
                Event.ClickedTheView(
                    if (action.down) SpellBookLayout.DOWN_LEFT + BOX_INSET else SpellBookLayout.UP_LEFT + BOX_INSET,
                    game.playField.book.abortTop + SpellBookLayout.BUTTON_HEIGHT / 2,
                )
            }
            is AgentAction.Press -> return pressed(
                when (action.key) {
                    AgentAction.Stroke.ACCEPT -> Typing.Accept
                    AgentAction.Stroke.RUBOUT -> Typing.Rubout
                    AgentAction.Stroke.ABANDON -> Typing.Abandon
                },
                action.times,
            )
            is AgentAction.Click -> Event.ClickedTheView(action.x, action.y)
            is AgentAction.Use -> Event.UsedWhatIsAt(action.x, action.y)
            is AgentAction.Type -> return typeOut(action.text)
        }
        turnedAway(event)?.let { why ->
            if (!heldUntilTheSwingLands(event, why)) return "Not done: $why."
            return null
        }
        onEvent(event)
        return null
    }

    /** Whether [event], turned away for [why], was kept to be done once the swing lands. */
    private fun heldUntilTheSwingLands(event: Event, why: String): Boolean {
        // The camp opens and shuts on the same key, so one pressed late would
        // flip it the other way from whatever the presser meant.
        if (why != BEING_SWUNG_AT || event is Event.Camp) return false
        // only the clock lands a swing, and a stopped one would pin the party forever
        keepTheFightGoing()
        if (heldForTheSwing != null) return false
        heldForTheSwing = event
        return true
    }

    /**
     * What is on the pointer into the first empty pocket, which is the one a
     * player would drop it in: everything a pack refuses — a cursed hand, a
     * slot that will not take it — is refused by the same code a click goes
     * through.
     */
    private fun putInPack(champion: Int): String? {
        val world = _state.value.game
        val whose = PartySlot(champion)
        val who = world.championIn(whose) ?: return "There is no champion $champion."
        if (world.held == null) return "Nothing is on the pointer."

        val pocket = CarrySlot.THE_PACK.firstOrNull { world.item(who.holding(it)) == null }
            ?: return "${who.name}'s pack is full."

        swapHandWith(whose, inventorySlotPositions[pocket.index])
        return null
    }

    /** The pocket holding something told as [item], clicked as a player clicks it. */
    private fun takeFromPack(champion: Int, item: String): String? {
        val world = _state.value.game
        val whose = PartySlot(champion)
        val who = world.championIn(whose) ?: return "There is no champion $champion."
        val names = itemNames ?: return "The items are not loaded."

        val pocket = CarrySlot.THE_PACK.firstOrNull { pocket ->
            world.item(who.holding(pocket))?.let { names.of(it, itemTypes) }.equals(item.trim(), ignoreCase = true)
        } ?: return "${who.name} has no \"$item\" in the pack."

        swapHandWith(whose, inventorySlotPositions[pocket.index])
        return null
    }

    /**
     * What is on the pointer onto the box on the body that takes it, an empty
     * one first, so a second ring goes on the other hand rather than over
     * the first.
     */
    private fun wear(champion: Int): String? {
        val world = _state.value.game
        val whose = PartySlot(champion)
        val who = world.championIn(whose) ?: return "There is no champion $champion."
        val held = world.held ?: return "Nothing is on the pointer."
        val types = itemTypes ?: return "The items are not loaded."

        val places = inventorySlotPositions.filter { place ->
            place.slot.isWornOnTheBody && place.takes is SlotTakes.Only && types.mayGoIn(place.takes, held)
        }
        val called = itemNames?.of(held, types) ?: "That"
        val place = places.firstOrNull { world.item(who.holding(it.slot)) == null }
            ?: places.firstOrNull()
            ?: return "$called is not worn."

        // The click would only say so, and an agent told "done" would believe it.
        if (!types.willSwap(who, place, held, world.item(who.holding(place.slot)))) {
            return "$called will not go on ${who.name}."
        }

        swapHandWith(whose, place)
        return null
    }

    /** What is worn told as [item], clicked off as a player clicks its box. */
    private fun takeOff(champion: Int, item: String): String? {
        val world = _state.value.game
        val whose = PartySlot(champion)
        val who = world.championIn(whose) ?: return "There is no champion $champion."
        val names = itemNames ?: return "The items are not loaded."

        val place = CarrySlot.EVERY_ONE.filter { it.isWornOnTheBody }.firstOrNull { place ->
            world.item(who.holding(place))?.let { names.of(it, itemTypes) }.equals(item.trim(), ignoreCase = true)
        } ?: return "${who.name} is not wearing \"$item\"."

        swapHandWith(whose, inventorySlotPositions[place.index])
        return null
    }

    /** A piece of floor by name, answered by whether anything came of reaching into it. */
    private fun reachedByName(ahead: Int, side: AgentAction.Side): String? {
        val reach = when {
            ahead == 0 && side == AgentAction.Side.LEFT -> FloorReach.OWN_LEFT
            ahead == 0 -> FloorReach.OWN_RIGHT
            ahead == 1 && side == AgentAction.Side.LEFT -> FloorReach.AHEAD_LEFT
            ahead == 1 -> FloorReach.AHEAD_RIGHT
            else -> return "Only the party's own square and the one ahead can be reached, not $ahead ahead."
        }
        val event = Event.ReachedInto(reach)
        turnedAway(event)?.let { why -> return "Not done: $why." }

        val before = _state.value.game
        onEvent(event)
        return if (_state.value.game == before) "Nothing came of it: nothing lies there, or it cannot go there." else null
    }

    /**
     * A point on the view that works what the wall ahead holds, found the
     * way a click is answered. Outside [ClickedWall.comesBeforeTheFloor],
     * floor a click would reach into first is passed over, or a held thing
     * would be put down instead — but floor that would let the click through
     * is not: a button low on a wall can sit over it.
     */
    private fun aimAtTheWallAhead(): Pair<Int, Int>? {
        for (y in 0 until ViewPort.ROWS step AIM_STEP) {
            for (x in 0 until ViewPort.COLS step AIM_STEP) {
                val floor = aimedAt(x, y) ?: FloorReach.at(x, y)
                val reached = ClickedWall.comesBeforeTheFloor(x, y) || floor == null || !floorTakes(floor)
                if (worksTheWallAhead(x, y) && reached) return x to y
            }
        }
        return null
    }

    /** Whether a click on [reach] would be answered by the floor, as [reachedInto] answers it. */
    private fun floorTakes(reach: FloorReach): Boolean {
        val inf = _state.value.inf ?: return false
        val level = levelNumber(inf.name)
        val world = _state.value.game
        val at = squareReached(reach)

        if (reach.aheadOfTheParty && !canReachOnto(inf, level, at)) return false
        return world.inHand.isSomething || world.lyingAt(level, at, reach.placeFacing(party.facing)) != null
    }

    private fun squareReached(reach: FloorReach): Location =
        if (!reach.aheadOfTheParty) party.position else party.facing.oneStepFrom(party.position)

    /** Whether a click at [x], [y] lands on whatever the wall ahead is worked by. */
    private fun worksTheWallAhead(x: Int, y: Int): Boolean {
        val inf = _state.value.inf ?: return false
        val sublevel = inf.subLevels[_state.value.subLevel]
        val ahead = party.facing.oneStepFrom(party.position)
        val wall = _state.value.game.wall(levelNumber(inf.name), ahead, party.facing.transformWallSide(WallSide.SOUTH))

        if (wall is Maz.WallType.Door) {
            val door = sublevel.doors.getOrNull(wall.doorIndex.value) ?: return false
            return wall.hasButton && ClickedWall.hitsDoorButton(door, x, y)
        }
        if (wall !is Maz.WallType.Decoration) return false

        val decoration = sublevel.decorations
            .firstOrNull { it.decorationWallIndex == wall.decorationWallIndex }
            ?: return false
        val hanging = decoration.dec.decorations.firstOrNull { it.index == decoration.decorationID }
        val does = decoration.doesWhenClicked
        return when {
            does.answersAnyClick -> true
            does.isShoved -> ClickedWall.hitsTheDoorway(x, y)
            else -> hanging != null && ClickedWall.hits(hanging, decoration.dec.rectangles, x, y)
        }
    }

    /** A key pressed [times] over, which is what holding it down does. */
    private fun pressed(typing: Typing, times: Int): String? {
        if (times < 1) return "A key cannot be pressed $times times."

        repeat(times) {
            val event = Event.Typed(typing)
            turnedAway(event)?.let { why -> return "Not done: $why." }
            onEvent(event)
        }
        return null
    }

    /** Each letter as its own key press, stopping at the first one turned away. */
    private fun typeOut(text: String): String? {
        if (_state.value.menu?.naming == null) return "Nothing is being typed into."

        val unTypeable = text.filterNot { it.code in TYPEABLE }
        if (unTypeable.isNotEmpty()) return "The game has no letter for \"$unTypeable\"."

        text.forEach { character ->
            val event = Event.Typed(Typing.Letter(character))
            turnedAway(event)?.let { why -> return "Not done: $why." }
            onEvent(event)
        }
        return null
    }

    /** A point on the screen inside [champion]'s [hand] slot, found the way a click is. */
    private fun swappedByName(champion: Int, with: Int): String? {
        if (champion == with) return "A champion cannot change places with themselves."
        if (_state.value.swapping != null) return "A change of places is already half made."
        val names = listOf(champion, with).map { namePoint(it) ?: return "There is no champion $it." }

        val before = _state.value.game
        for ((x, y) in names) {
            val event = Event.UsedWhatIsAt(x, y)
            turnedAway(event)?.let { why -> return "Not done: $why." }
            onEvent(event)
        }
        return if (_state.value.game.championIn(PartySlot(champion)) == before.championIn(PartySlot(champion))) {
            "Nothing came of it: they did not change places."
        } else {
            null
        }
    }

    private fun namePoint(champion: Int): Pair<Int, Int>? {
        val box = championBoxes.getOrNull(champion) ?: return null
        if (_state.value.game.championIn(PartySlot(champion)) == null) return null
        return box.left + ChampionBox.WIDTH / 2 to box.top + 1
    }

    private fun handPoint(champion: Int, hand: Int): Pair<Int, Int>? {
        val box = championBoxes.getOrNull(champion) ?: return null
        if (_state.value.game.championIn(PartySlot(champion)) == null || hand !in 0 until Champion.HANDS) return null
        val inside = (box.top until box.top + ChampionBox.HEIGHT).flatMap { y ->
            (box.left until box.left + ChampionBox.WIDTH).map { x -> x to y }
        }.filter { (x, y) -> box.holdsHandAt(x, y, hand) }
        return inside.getOrNull(inside.size / 2)
    }

    override fun inspection(): Inspection? {
        val now = _state.value
        val inf = now.inf ?: return null
        val sublevel = inf.subLevels.getOrNull(now.subLevel) ?: return null
        val world = now.game
        return Inspection(
            level = levelNumber(inf.name),
            at = world.party.position,
            facing = world.party.facing,
            monsters = world.monsters.map { monster ->
                InspectedMonster(
                    slot = monster.index.value,
                    looksLike = sublevel.monsterGfx.getOrNull(monster.gfxIndex)?.name ?: "picture ${monster.gfxIndex}",
                    kind = monster.type.value,
                    at = monster.location,
                    place = monster.place.name.lowercase(),
                    facing = monster.direction,
                    hitPoints = "${monster.hitPoints.current}/${monster.hitPoints.max}",
                    mode = monster.mode,
                    provoked = monster.provoked,
                    stone = monster.stone,
                    heldFor = monster.heldFor,
                )
            },
            party = world.champions.mapIndexedNotNull { slot, champion ->
                if (!champion.inTheParty) return@mapIndexedNotNull null
                InspectedChampion(
                    slot = slot,
                    name = champion.name,
                    characterClass = champion.characterClass?.name?.lowercase() ?: "none",
                    levels = champion.levels.map { it.level },
                    hitPoints = "${champion.hitPoints.current}/${champion.hitPoints.max}",
                    food = champion.food.value,
                    armorClass = world.armourClassOf(PartySlot(slot)).value,
                    carrying = champion.carrying.mapNotNull { world.item(it) }
                        .map { itemNames?.of(it, itemTypes, evenIfUnknown = true) ?: "item of type ${it.type}" },
                )
            },
            running = world.running.all.map { running ->
                "${running.spell.calledIt}, cast by ${running.castBy.index}" + (running.on?.let { " on ${it.index}" } ?: "")
            },
        )
    }

    override fun setUp(setup: QaSetup): String? {
        val now = _state.value
        val inf = now.inf ?: return "No level is open."
        val sublevel = inf.subLevels.getOrNull(now.subLevel) ?: return "No level is open."
        val level = levelNumber(inf.name)
        val world = now.game

        when (setup) {
            is QaSetup.Teleport -> {
                val event = Event.JumpTo("LEVEL${setup.level}.INF", setup.x, setup.y, setup.facing)
                turnedAway(event)?.let { why -> return "Not done: $why." }
                onEvent(event)
                return null
            }

            is QaSetup.GlobalFlag -> {
                if (setup.bit !in 0 until Int.SIZE_BITS) return "A flag word has bits 0 to ${Int.SIZE_BITS - 1}."
                _state.update { it.copy(game = it.game.globalFlagSet(FlagBit(setup.bit))) }
            }

            QaSetup.BringLow -> {
                val ahead = world.party.facing.oneStepFrom(world.party.position)
                if (world.monsters.none { it.location == ahead && it.couldBeHurt }) return "Nothing stands in front of the party."
                _state.update {
                    it.copy(
                        game = it.game.copy(
                            monsters = it.game.monsters.map { monster ->
                                if (monster.location == ahead && monster.couldBeHurt) {
                                    monster.copy(hitPoints = monster.hitPoints.copy(current = 1))
                                } else {
                                    monster
                                }
                            },
                        ),
                    )
                }
            }

            QaSetup.Heal -> _state.update {
                it.copy(
                    game = it.game.copy(
                        champions = it.game.champions.map { champion ->
                            champion.copy(hitPoints = champion.hitPoints.copy(current = champion.hitPoints.max))
                        },
                    ),
                )
            }

            is QaSetup.GiveSpell -> {
                val spell = spellCalled(setup.spell) ?: return "No spell is called \"${setup.spell}\"."
                val discipline = Discipline.of(spell, game.spells)
                val page = SpellCapacity.pageOf(spell, discipline, game.spells)
                    ?: return "${spell.calledIt} has no level to learn it at."
                val whose = PartySlot(setup.champion)
                val champion = world.championIn(whose) ?: return "There is no champion ${setup.champion}."
                val pages = champion.spellsOf(discipline)
                val free = (0 until SpellPages.PER_PAGE).map { page * SpellPages.PER_PAGE + it }
                    .firstOrNull { pages.slots[it] == SpellSlot.Empty }
                    ?: return "Page ${page + 1} of ${champion.name}'s ${discipline.name.lowercase()} spells is full."
                val written = pages.with(free, if (setup.ready) SpellSlot.Ready(spell) else SpellSlot.Learning(spell))
                _state.update {
                    it.copy(
                        game = it.game.withChampion(whose) { who ->
                            when (discipline) {
                                Discipline.MAGE -> who.copy(mageSpells = written, knownMageSpells = who.knownMageSpells + spell)
                                Discipline.CLERIC -> who.copy(clericSpells = written)
                            }
                        },
                    )
                }
            }

            is QaSetup.GiveItem -> {
                val names = itemNames ?: return "The items are not loaded."
                if (world.inHand.isSomething) return "Something is on the pointer already; put it down first."
                val found = world.items.indexOfFirst {
                    names.of(it, itemTypes, evenIfUnknown = true).contains(setup.name, ignoreCase = true)
                }
                if (found < 0) return "No item in the world is called anything like \"${setup.name}\"."
                _state.update { it.copy(game = it.game.itemCopiedIntoTheHand(ItemIndex(found), level, SquarePlace.MIDDLE)) }
            }

            is QaSetup.GiveScroll -> {
                val spell = spellCalled(setup.spell) ?: return "No spell is called \"${setup.spell}\"."
                if (world.inHand.isSomething) return "Something is on the pointer already; put it down first."
                val kind = if (SpellCapacity.pageOf(spell, Discipline.CLERIC, game.spells) != null) {
                    ItemKind.CLERIC_SCROLL
                } else {
                    ItemKind.MAGE_SCROLL
                }
                val value = game.spells.scrollValueOf(spell, kind) ?: return "${spell.calledIt} is on no scroll."
                val found = world.items.indexOfFirst { itemTypes?.kindOf(it) == kind }
                if (found < 0) return "No scroll of that kind is in the world to copy."
                _state.update {
                    it.copy(
                        game = it.game.itemCopiedIntoTheHand(
                            ItemIndex(found),
                            level,
                            SquarePlace.MIDDLE,
                            ItemOverrides(value = value),
                        ),
                    )
                }
            }

            is QaSetup.Poison -> {
                val whose = PartySlot(setup.champion)
                val who = world.championIn(whose) ?: return "There is no champion ${setup.champion}."
                if (!who.canBeHurt) return "${who.name} is past being poisoned."
                _state.update { it.copy(game = it.game.championPoisoned(whose)) }
            }

            is QaSetup.Paralyse -> {
                val whose = PartySlot(setup.champion)
                val who = world.championIn(whose) ?: return "There is no champion ${setup.champion}."
                if (!who.canBeHurt) return "${who.name} is past being paralysed."
                _state.update { state ->
                    val held = state.game.champions.mapIndexed { slot, it -> if (slot == whose.index) it.paralysed(true) else it }
                    state.copy(game = state.game.copy(champions = held).gripsFoundForTheHeld())
                }
            }

            is QaSetup.SpawnMonster -> {
                val placed = inf.monsterInstances.filter { it.subLevel == now.subLevel }.map { it.type to it.gfxIndex }
                // Some kinds are never placed and only ever arrive by a script,
                // and a level's script is shared by sublevels with their own kinds.
                val conjured = inf.script.map { it.token }.filterIsInstance<CreateMonster>()
                    .filter { spawned -> sublevel.monsters.any { it.id == spawned.type.value } }
                    .map { it.type to it.gfxIndex }
                val known = placed + conjured
                fun looksOf(gfx: Int) = sublevel.monsterGfx.getOrNull(gfx)?.name
                val (type, gfxIndex) = known.firstOrNull { looksOf(it.second).equals(setup.looksLike, ignoreCase = true) }
                    ?: return "Nothing on this level looks like \"${setup.looksLike}\"; it has ${known.mapNotNull { looksOf(it.second) }.distinct()}."

                var at = world.party.position
                repeat(setup.ahead.coerceAtLeast(1)) { at = world.party.facing.oneStepFrom(at) }
                val spawn = CreateMonster(
                    unit = 0,
                    location = at,
                    place = SquarePlace.MIDDLE,
                    direction = world.party.facing.turnedBy(HALF_TURN),
                    type = type,
                    gfxIndex = gfxIndex,
                    mode = MonsterMode.HUNTING.asWritten,
                    pause = 0,
                    weapon = 0,
                    pocketItem = 0,
                )
                val before = world.monsters.size
                _state.update { it.copy(game = it.game.monsterCreated(spawn, it.subLevel, sublevel.monsters, level = level, rules = game.monsterRules)) }
                if (_state.value.game.monsters.size == before) return "That square could not take it."
            }
        }
        renderViewPort()
        return null
    }

    /** What an agent playing is told of the game as it stands — see [Observation]. */
    override fun observation(): Observation? {
        val now = _state.value
        val inf = now.inf ?: return null
        val sublevel = inf.subLevels.getOrNull(now.subLevel) ?: return null
        return observe(
            world = now.game,
            level = levelNumber(inf.name),
            sublevel = sublevel,
            names = itemNames,
            types = itemTypes,
            messages = now.messages.map { it.text },
            menu = now.menu,
            book = openBook,
            bookResting = openBook?.whose in restingBooks,
            dialogue = now.dialog?.let { asked ->
                SeenDialogue(
                    says = asked.scene.lines.map { it.trim() }.filter { it.isNotEmpty() },
                    buttons = asked.scene.buttons.map { it.label },
                    moreToRead = asked.unread.isNotEmpty(),
                )
            },
            busy = turnedAway(Event.MoveForward),
            spells = game.spells,
        )
    }

    fun onEvent(event: Event) {
        // Every event but the one that starts the game is the player doing
        // something, and some speakers may only be started from inside one of
        // those. It goes before anything that can turn an event away: a step
        // refused by a wall is still a key that was pressed, and it is the
        // pressing that the speaker is waiting for.
        if (event !is Event.Initialize) audioSink.wake()

        turnedAway(event)?.let { why ->
            if (!heldUntilTheSwingLands(event, why)) Logger.d(TAG) { "Ignoring $event: $why" }
            return
        }

        // Anything at all wakes a sleeping party — there is no way out drawn on
        // the box because everything is one. A question put to them while they
        // sleep is its own box and answers for itself, so it is left alone.
        if (sleeping?.isActive == true && sleepingOnHungry == null &&
            event.isTheirOwnDoing && event !is Event.Initialize
        ) {
            viewModelScope.launch { wakeUp(hoursSlept) }
            return
        }

        // an open menu owns the screen: the party do not walk about behind it
        val menu = _state.value.menu
        if (menu != null && event !is Event.Initialize) {
            when {
                event is Event.Typed -> viewModelScope.launch { onTyping(event.typing) }

                event is Event.ClickedTheView -> menu.clicked(event.x, event.y)?.let { choice ->
                    viewModelScope.launch { onMenuChoice(choice) }
                }

                // naming has the keyboard, so Camp cannot pull the menu away
                event is Event.Camp && menu.naming == null -> showMenu(null)
            }
            return
        }

        if (event.isAStep) {
            stepStillRunning = GameState.A_STEP.value
            keepTheFightGoing()
        }

        // A mending waiting on an answer is answered by pointing at one of the
        // six and by nothing else. A click is left alone because a click is
        // how it is answered; anything else the party do instead — a step, a
        // turn, the camp, a swing — is them thinking better of it, and the
        // question goes rather than hanging over whatever they did next.
        if (castingWaitingOnAnAnswer != null &&
            event !is Event.ClickedTheView &&
            event !is Event.Initialize
        ) {
            letTheCastingGo()
        }

        when (event) {
            is Event.Initialize -> onInitialize(
                level = event.level,
                startX = event.startX,
                startY = event.startY,
                startDirection = event.startDirection,
            )

            is Event.DialogAnswered -> onDialogAnswered(event.answer)
            is Event.OnLevelSelected -> onVmpSelected(event.name)

            is Event.JumpTo -> onVmpSelected(
                name = event.level,
                playerX = event.x ?: game.startingAt.x,
                playerY = event.y ?: game.startingAt.y,
                direction = event.facing ?: game.startingFacing,
                jumped = true,
            )
            is Event.ClickedTheView -> onClickedTheView(event.x, event.y)
            is Event.UsedWhatIsAt -> onUsedWhatIsAt(event.x, event.y)
            Event.Camp -> onCamped()
            Event.MoveForward -> onMoveForward()
            Event.MoveBackwards -> onMoveBackwards()
            Event.StrafeLeft -> onStrafe(left = true)
            Event.StrafeRight -> onStrafe(left = false)
            Event.RotateRight -> onRotateRight()
            Event.RotateLeft -> onRotateLeft()
            Event.FrontRankStrikes -> theFrontRankStrikes()
            is Event.ReachedInto -> reachedInto(event.reach)
            is Event.Threw -> letFly(if (event.fromTheLeft) 0 else ViewPort.COLS - 1)

            // there is nothing to type into with no menu open
            is Event.Typed -> Unit
        }
    }

    /**
     * [level] is the INF picked from the Levels screen, or null to open the
     * default level at its hardcoded start position. A start coordinate left
     * null keeps the one the party already stands on.
     */
    private fun onInitialize(
        level: String?,
        startX: Int? = null,
        startY: Int? = null,
        startDirection: Direction? = null,
    ) {
        // Once only, however many times it is asked for. Leaving this screen
        // and coming back takes it out of the composition and puts it back,
        // which asks again — and starting again would hand back the party the
        // game ships with, standing at the entrance, whatever had been played
        // up to then.
        if (started) return
        started = true

        viewModelScope.launch {
            cpsRepository.loadCps(PLAY_FIELD_CPS)
                .onSuccess { playFieldBackground = it }
                .onFailure { Logger.e(it) { "Error while loading $PLAY_FIELD_CPS" } }
            cpsRepository.loadCps(DECORATIONS_CPS)
                .onSuccess { decorations = it }
                .onFailure { Logger.e(it) { "Error while loading $DECORATIONS_CPS" } }
            game.playField.dialogueFrame?.let { sheet ->
                cpsRepository.loadCps(sheet)
                    .onSuccess { dialogueFrame = it }
                    .onFailure { Logger.e(it) { "Error while loading $sheet" } }
            }
            fontRepository.loadFont(DIALOGUE_FONT)
                .onSuccess { font = it }
                .onFailure { Logger.e(it) { "Error while loading $DIALOGUE_FONT" } }
            fontRepository.loadFont(MENU_FONT)
                .onSuccess { menuFont = it }
                .onFailure { Logger.e(it) { "Error while loading $MENU_FONT" } }
            cpsRepository.loadCps(PORTRAITS_CPS)
                .onSuccess { portraits = it }
                .onFailure { Logger.e(it) { "Error while loading $PORTRAITS_CPS" } }

            cpsRepository.loadCps(game.playField.metFaces.sheet)
                .onSuccess { metPortraits = it }
                .onFailure { Logger.e(it) { "Error while loading ${game.playField.metFaces.sheet}" } }
            cpsRepository.loadCps(INVENTORY_CPS)
                .onSuccess { invent = it }
                .onFailure { Logger.e(it) { "Error while loading $INVENTORY_CPS" } }
            cpsRepository.loadCps(CARRIED_ITEM_ICONS_CPS)
                .onSuccess { carriedItemIcons = it }
                .onFailure { Logger.e(it) { "Error while loading $CARRIED_ITEM_ICONS_CPS" } }
            cpsRepository.loadCps(THROWN_CPS)
                .onSuccess { thrownShapes = it }
                .onFailure { Logger.e(it) { "Error while loading $THROWN_CPS" } }
            itemTypesRepository.loadItemTypes()
                .onSuccess { itemTypes = it }
                .onFailure { Logger.e(it) { "Error while loading the item types" } }
            itemsRepository.loadItems()
                .onSuccess { itemNames = it.names }
                .onFailure { Logger.e(it) { "Error while loading the item names" } }
            // Nothing is picked up by itself. A game comes back by being
            // loaded from one of the six slots, so opening the app is always
            // the party the game ships with, standing where it starts them.
            resumeNothing()

            onVmpSelected(
                name = level ?: game.startingLevel,
                playerX = startX ?: game.startingAt.x,
                playerY = startY ?: game.startingAt.y,
                direction = startDirection ?: game.startingFacing,
            )

            // Started once and never stopped. A party are hungry from here on
            // whatever else is or is not happening to them.
            keepThemGettingHungry()
        }
    }

    /** Picks the game up where a save left it. */
    private suspend fun resume(saved: SavedGame) {
        Logger.i(TAG) { "Resuming ${saved.description} on level ${saved.level}" }
        // The level goes with the world. What is loaded already remembers
        // which floor its monsters were on, and leaving a level files them
        // under whichever one is open — so an open level left over from before
        // the load would take the saved floor's monsters for its own, and the
        // floor they belong to would never people itself from its file again.
        _state.update {
            it.copy(
                inf = null,
                game = GameState.restoredFrom(saved.world, on = saved.level)
                    .copy(champions = saved.champions)
                    .gripsFoundForTheHeld(),
                messages = saved.messages,
                preferences = saved.preferences,
            )
        }

        // a save written before the items were part of the world has none, and
        // its champions would be carrying nothing they could be asked about
        if (saved.world.items.isEmpty()) newItems()

        keepTheSpellsRunning()
        keepTheWallsOfForceStanding()
    }

    /**
     * The party the game ships with, and their belongings with them.
     *
     * The second game's quick start party's own gear lives past the end of
     * ITEM.DAT, in the save's table, which is why the items come from there
     * too and not from the file. The first game has no such save: its party
     * is made here, and its dungeon is ITEM.DAT laid out.
     */
    private suspend fun resumeNothing() {
        when (game) {
            GameTitle.EOB1 -> {
                val types = itemTypes ?: return
                itemsRepository.loadItems()
                    .onSuccess { defs ->
                        val party = eob1StartingParty(defs.items, types)
                        _state.update { it.copy(game = it.game.copy(champions = party.champions, items = party.items)) }
                    }
                    .onFailure { Logger.e(it) { "Error while making the starting party" } }
            }

            GameTitle.EOB2 -> {
                val save = quickStart() ?: return
                _state.update { it.copy(game = it.game.copy(champions = save.party)) }
                carry(save)
            }
        }
    }

    private suspend fun newItems() {
        when (game) {
            GameTitle.EOB1 -> itemsRepository.loadItems()
                .onSuccess { defs -> _state.update { it.copy(game = it.game.copy(items = laidOut(defs.items))) } }
                .onFailure { Logger.e(it) { "Error while laying out ITEM.DAT" } }

            GameTitle.EOB2 -> quickStart()?.let(::carry)
        }
    }

    private suspend fun quickStart(): OriginalSave? =
        originalSaveRepository.loadOriginalSave(OriginalSaveRepositoryImpl.QUICK_START)
            .onFailure { Logger.e(it) { "Error while loading the quick start party" } }
            .getOrNull()

    private fun carry(save: OriginalSave) {
        _state.update {
            it.copy(game = it.game.copy(items = save.items, inHand = save.inHand))
        }
    }

    private fun onVmpSelected(
        name: String,
        subLevel: Int = 0,
        playerX: Int? = null,
        playerY: Int? = null,
        direction: Direction? = null,
        /**
         * Whether the party walked in, as against the floor merely being
         * opened.
         *
         * A party who walked in are standing on a square, and the square is
         * entitled to notice — the welcome on the seventh floor is a script on
         * the square the stairs come up on, and there is nothing else to set
         * it off. A floor opened from the menu, or picked up out of a save, is
         * nobody arriving anywhere.
         */
        walkingIn: Boolean = false,
        /**
         * Whether the party were put here off the Levels screen rather than
         * walking in — see [GameState.jumpingTo], which says why such a floor
         * is peopled from its file rather than from what is remembered of it.
         */
        jumped: Boolean = false,
    ) {
        viewModelScope.launch {
            viewConeRepository
                .loadLevel(name = name)
                .onSuccess { inf ->
                    val arrivingAt = levelNumber(inf.name)
                    val showing = subLevel.coerceIn(inf.subLevels.indices)

                    // Which floor's monsters the party arrive among, and where
                    // they came from: the file, or what was left here last
                    // time. A floor that people themselves from the wrong list
                    // is invisible otherwise — its own monsters simply are not
                    // there, and somebody else's are.
                    val leaving = _state.value.inf?.let { levelNumber(it.name) }
                    val remembered = _state.value.game.remembersOn(arrivingAt)
                    Logger.i(TAG) {
                        "Arriving on $arrivingAt.$showing from ${leaving ?: "nowhere"}, " +
                            "taking ${remembered ?: inf.monsterInstances.size} monsters from " +
                            (if (remembered != null) "what was left there" else "the file") +
                            (leaving?.let { ", filing ${_state.value.game.monsters.size} under $it" }
                                ?: "")
                    }

                    // What a remembered floor is remembered as holding, beside
                    // what its file puts there. Two floors can share a type
                    // number and mean different creatures by it, so the kinds
                    // alone cannot say whose list this is — where they stand
                    // can.
                    _state.value.game
                        .remembersOn(arrivingAt, inf.subLevels[showing].monsters)
                        ?.let { held ->
                            val standing = held.map { "${it.location.x}x${it.location.y}" }
                            val onFile = inf.monsterInstances
                                .map { "${it.location.x}x${it.location.y}" }
                            Logger.i(TAG) {
                                "  remembered: ${standing.sorted().joinToString(" ")}"
                            }
                            Logger.i(TAG) {
                                "  on file:    ${onFile.sorted().joinToString(" ")}"
                            }
                        }
                    inf.groupTurns?.let { groupTurnsKept = it }
                    floorClocks.startAfresh(inf.subLevels[showing].scriptTimers)
                    scriptRunner = LevelScriptRunner(
                        script = inf.script,
                        level = arrivingAt,
                        subLevel = showing,
                        kinds = inf.subLevels[showing].monsters,
                        itemTypes = itemTypes,
                        game = game,
                    )
                    _state.update {
                        val was = it.game.party
                        val leftBehind =
                            it.inf?.let { open -> it.game.leaving(levelNumber(open.name)) }

                        it.copy(
                            inf = inf,
                            cannotOpen = null,
                            subLevel = showing,
                            game = (leftBehind ?: it.game)
                                .let { world ->
                                    if (jumped) {
                                        world.jumpingTo(
                                            level = arrivingAt,
                                            places = inf.monsterInstances,
                                            maz = inf.subLevels[showing].maz,
                                            subLevel = showing,
                                            kinds = inf.subLevels[showing].monsters,
                                            rules = game.monsterRules,
                                        )
                                    } else {
                                        world.arrivingAt(
                                            level = arrivingAt,
                                            places = inf.monsterInstances,
                                            maz = inf.subLevels[showing].maz,
                                            subLevel = showing,
                                            kinds = inf.subLevels[showing].monsters,
                                            rules = game.monsterRules,
                                        )
                                    }
                                }
                                .copy(
                                    party = was.copy(
                                        position = Location(
                                            x = playerX ?: was.position.x,
                                            y = playerY ?: was.position.y,
                                        ),
                                        facing = direction ?: was.facing,
                                    ),
                                    // a level change passes no time, so the last blows' numbers
                                    // would otherwise be the first thing shown on the new floor
                                    showingDamage = emptyList(),
                                ),
                        )
                    }
                    monstersFoundStandingSomewhere(inf)
                    renderViewPort()
                    if (walkingIn) runTriggers()
                }
                .onFailure { failure ->
                    Logger.e(failure) { "Error while loading vmp: $name" }
                    _state.update { it.copy(cannotOpen = "$name cannot be opened: ${failure.message}") }
                }
        }
    }

    /**
     * A step the party take themselves, which a wall may refuse.
     *
     * Only their own steps are asked: a script that moves them is not walking
     * and is not stopped by anything, which is how a teleporter puts a party
     * inside a sealed room.
     */
    private fun onWalked(way: Direction) {
        val to = way.oneStepFrom(party.position)
        if (debugging.wallsArePassable.value) {
            onPlayerPositionChanged(to)
            return
        }

        // A monster stops them as surely as a wall, and is refused the same
        // way: the party neither walk through one nor swap places with it.
        val standing = _state.value.game.anythingStandingOn(to, _state.value.subLevel)
        if (wallBetweenPartyAnd(to, way) || standing) {
            bumpedIntoAWall()
            return
        }

        onPlayerPositionChanged(to)
    }

    /**
     * Whether something stands between the party and where they are stepping.
     *
     * It is the wall on the far square turning back towards them that decides,
     * not the one on the square they are leaving: a doorway carries its door
     * on the side it is entered from.
     */
    private fun wallBetweenPartyAnd(to: Location, way: Direction): Boolean {
        val inf = _state.value.inf ?: return false
        val sublevel = inf.subLevels.getOrNull(_state.value.subLevel) ?: return false

        // Taken from the way walked, not the two squares: across an edge of
        // the maze their coordinates run the other way.
        val wall = _state.value.game.wall(levelNumber(inf.name), to, way.wallSideFacingBack)
        return !sublevel.canBeWalkedOnto(wall)
    }

    /** What a refused step comes to: a line, and a thud. */
    private fun bumpedIntoAWall() {
        viewModelScope.launch { playTrack(WALL_BUMP) }
    }

    /**
     * Cuts whatever a dialogue was saying when the dialogue goes.
     *
     * It is cut at both ends: before a dialogue goes up, and on taking one
     * down, where what is played is the track the banks keep empty — a program
     * that makes no noise, whose whole purpose is to end the one already
     * playing. A speech is worth hearing while its speaker is on
     * screen and not after the player has dismissed them.
     */
    private fun silenceEffects() {
        sounding?.stop()
        sounding = null
    }

    private fun onPlayerPositionChanged(steppedTo: Location) {
        val steppedOff = party.position
        _state.update { it.copy(game = it.game.partyMovedTo(steppedTo)) }

        // The square being left is told after the party have gone, not before:
        // it is what holds a plate open while it is stood on, and what it does
        // about being stepped off is decided with the party already elsewhere.
        val toldLeaving = runTriggersAt(steppedOff, ScriptEvent.PARTY_LEFT)

        // A square with something to say draws for itself, and may draw
        // something other than the view — putting the new position up first
        // shows the party standing where the script is about to explain.
        val toldArriving = runTriggers()

        // And the floor counts the step, whoever else did. It is asked last
        // because what it does is not about this square: a floor restocking
        // itself has nothing to say about where the party have just put their
        // feet, and would talk over the square that has.
        val restocked = countedTheStep()

        if (!toldArriving && !toldLeaving && !restocked) {
            renderViewPort()
        }
    }

    /**
     * One step counted against the floor's own reckoning, and the floor told
     * when enough of them have been walked.
     *
     * The count is the party's rather than each square's, and it is kept here
     * rather than in the world because it is not part of the world: a save
     * does not carry it, and a floor arrived at starts counting afresh — which
     * is the game's, and is why walking back and forth across a threshold does
     * not restock a floor faster than walking through it.
     */
    private fun countedTheStep(): Boolean {
        val every = _state.value.inf
            ?.subLevels
            ?.getOrNull(_state.value.subLevel)
            ?.stepsUntilScriptCall
            ?: return false

        if (every <= 0) return false

        stepsWalked++
        if (stepsWalked <= every) return false

        stepsWalked = 0
        val ran = runTriggersAt(THE_FLOOR_ITSELF, ScriptEvent.ENOUGH_STEPS_WALKED)

        // after the floor's script, which is queued and has not run yet
        if (game.monsterRules.cullsWhenFull) {
            playing.next {
                val inf = _state.value.inf ?: return@next
                val kinds = inf.subLevels.getOrNull(_state.value.subLevel)?.monsters.orEmpty()
                _state.update {
                    it.copy(
                        game = it.game.farMonsterCulled(
                            levelNumber(inf.name), it.subLevel, kinds, Dice.random, game.monsterRules,
                        ),
                    )
                }
            }
        }
        return ran
    }

    private val party get() = _state.value.game.party

    /** Who the party are, as against [party], which is where they stand. */
    private val roster get() = _state.value.game.champions


    /**
     * Whichever champion answers this time. Rolled per line, so two remarks
     * in a row need not come from one mouth.
     */
    private fun whoeverSpeaks(): Champion? =
        roster.speakerFrom(Random.nextInt(Champion.PARTY_SLOTS))

    /**
     * Whether the party have just been lost, and offering the way out if so.
     *
     * Asked after anything that takes hit points, and asked of the whole party
     * at once: a champion knocked senseless or turned to stone counts as down
     * along with one past raising, so a party can be lost with every one of
     * them still raisable and nobody left to do it.
     *
     * What is offered is the load screen, which is where the game goes from
     * here. Declining it has nowhere sensible to go — there is no quitting a
     * tab — so it begins again where a new game begins. That half is a
     * stand-in rather than a rule: nothing else in the game ever restarts a
     * party, and if quitting ever means something here, this is what changes.
     *
     * A party who took the twelfth floor's advice are answered before any of
     * that, by the one whose advice it was — see [CutScene.THE_TRICK_ON_THE_TWELFTH].
     * The floor sets a flag when they agree to it, and dying with it set is
     * the only way to see the scene.
     */
    private suspend fun theyAreLost(): Boolean {
        if (!_state.value.game.nobodyIsStanding) return false
        if (offeredAfterLosing) return true

        Logger.i(TAG) { "The party are lost" }
        offeredAfterLosing = true
        say("The party has been defeated.")

        val tricked = _state.value.game.isGlobalFlagSet(TOOK_THE_TWELFTHS_ADVICE)
        Logger.i(TAG) { "Took the twelfth's advice: $tricked" }
        if (tricked) play(CutScene.THE_TRICK_ON_THE_TWELFTH)

        // Nothing is cancelled here. One of the two places this is asked from
        // is the clock's own coroutine, and cancelling that from inside it
        // takes down the suspend call below with it — the menu is asked for
        // and never arrives. The clock stops of its own accord instead: a menu
        // being up is already the thing that stops it.
        showSlots(saving = false)
        return true
    }

    /**
     * Whether the load screen that is up was put there by the party being lost
     * rather than by the player asking for it, which is what decides where
     * leaving it goes.
     */
    private var offeredAfterLosing = false

    /**
     * Plays a scene, a picture at a time, and comes back when it is over.
     *
     * Each beat is put up the way a script's own picture-and-speech is, which
     * is the whole of why this is short: a scene is not a kind of thing the
     * game did not already have, only one that no level holds. A beat with a
     * word on its button waits for that to be pressed; one without is held for
     * its own count and then replaced.
     */
    private suspend fun play(scene: CutScene) = try {
        aSceneIsPlaying = true

        // Whatever the floor was making a noise about is not part of this.
        // Nothing is cancelled: one of the two places a scene is played from
        // is the clock's own coroutine, and the flag above is what stops that
        // — it reads it at the top of its next turn and gives up.
        silenceEffects()
        Logger.i(TAG) { "Playing a scene of ${scene.beats.size} beats" }

        scene.beats.forEachIndexed { which, beat ->
            Logger.i(TAG) {
                "  beat $which: ${beat.shows.pictureName} at ${beat.shows.x}x${beat.shows.y}, " +
                    "says ${beat.says ?: beat.spoken}, read on ${beat.readOn}, " +
                    "held ${beat.holdsFor.value}"
            }
            beat.heardAs?.let { playTrack(it) }

            if (beat.readOn == null) {
                showDialog(
                    ScriptQuestion(
                        textId = beat.says,
                        buttons = emptyList(),
                        scene = listOf(beat.shows),
                        spoken = beat.spoken,
                    ),
                )
                tick(beat.holdsFor)
                return@forEachIndexed
            }

            // Held for its own count first even where it is read off, so the
            // last picture has settled before the words that go with it.
            if (beat.holdsFor.value > 0) tick(beat.holdsFor)

            awaiting.ask {
                showDialog(
                    ScriptQuestion(
                        textId = beat.says,
                        buttons = emptyList(),
                        scene = listOf(beat.shows),
                        spoken = beat.spoken,
                        words = listOf(beat.readOn),
                    ),
                )
            }
        }

        speaker = null
        standingInTheBox = emptyList()
        linesReadInTheBox = 0
        _state.update { it.copy(dialog = null) }
        drawWords()
    } finally {
        aSceneIsPlaying = false
    }

    /**
     * Whether a scene is being played over the view, which holds the world
     * still while it runs — see [stillFighting].
     */
    private var aSceneIsPlaying = false

    /**
     * Whether something has taken the whole screen rather than being drawn
     * over the view, which stops the play field being painted at all.
     *
     * Separate from [aSceneIsPlaying], which the scenes played *in* the frame
     * also set: those are drawn by the play field and would disappear if it
     * stopped.
     */
    private var theScreenIsGivenOver = false
    private var sceneScreen: SequenceScreen? = null

    /**
     * Plays the ending, then the credits, and starts the game again when they
     * are over.
     *
     * It is not a scene played over the view like the others: it takes the
     * whole screen, so what it paints goes where the play field's picture
     * goes and the play field is simply not drawn while it runs.
     */
    private suspend fun playTheEnding() = takingTheWholeScreen { screen, sheet, paint ->
        suspend fun heard(track: Int, alongside: Boolean = false) =
            playTrack(TrackIndex(track), alongside = alongside, from = SoundBank(TheFinaleScript.BANK))

        val font = fontRepository.loadFont(THE_ENDINGS_FONT).getOrNull()
            ?: error("the ending has no font to be written in")

        Logger.i(TAG) { "Playing the ending, ${TheFinaleScript.BEATS.size} beats of it" }

        TheFinaleScript.BEATS.forEach { beat ->
                when (beat) {
                    is TheFinaleScript.Beat.Opens -> sheet(beat.scene)?.let {
                        screen.load(it)
                        FinaleFrames.SHAPES[beat.scene]?.let(screen::cut)
                    }

                    is TheFinaleScript.Beat.OpensAlongside ->
                        sheet(beat.scene)?.let(screen::loadAlongside)

                    TheFinaleScript.Beat.KeepsTheView -> screen.keepWhatIsShowing()

                    TheFinaleScript.Beat.Shows -> {
                        screen.show()
                        paint()
                    }

                    is TheFinaleScript.Beat.Moves ->
                        FinaleFrames.MOVES[beat.list].forEach { move ->
                            if (move.what == SequenceCommand.Sounds) heard(move.obj, alongside = true)
                            screen.perform(move) { paint() }
                            tick(Ticks(move.delay))
                        }

                    is TheFinaleScript.Beat.Says -> {
                        screen.clearTheStrip()
                        TheFinale.WORDS[beat.line]
                            .split(TheFinale.A_LINE_BREAK)
                            .forEachIndexed { row, line ->
                                screen.write(line, font, PaletteIndex(beat.colour), row)
                            }
                        paint()
                    }

                    TheFinaleScript.Beat.Hushes -> {
                        screen.clearTheStrip()
                        paint()
                    }

                    is TheFinaleScript.Beat.Waits -> tick(Ticks(beat.ticks))

                    // The tune runs under the whole thing rather than being one
                    // of its noises, so it is not the single voice the effects
                    // take turns on.
                    TheFinaleScript.Beat.Strikes -> heard(TheFinaleScript.THE_TUNE, alongside = true)

                    is TheFinaleScript.Beat.Sounds -> heard(beat.track, alongside = true)
                }
        }

        rollTheCredits(screen, sheet, paint)
        startAgain()
    }

    /**
     * Lends the whole screen to [play], and takes it back afterwards however
     * that ends.
     *
     * Claimed before anything is read off disk. The first sheet takes a moment
     * to arrive, and the play field is still being redrawn behind this by
     * clocks the last blow started; letting any of that through would put the
     * dungeon back on screen after the scene had begun.
     */
    private suspend fun takingTheWholeScreen(
        play: suspend (
            screen: SequenceScreen,
            sheet: suspend (Int) -> Cps?,
            paint: () -> Unit,
        ) -> Unit,
    ) {
        aSceneIsPlaying = true
        theScreenIsGivenOver = true
        silenceEffects()

        // The little map is drawn over the corner of the window rather than
        // into the picture, so refusing the play field the screen does not
        // take it down. Put back afterwards, since it is the player's switch
        // and not this scene's to keep.
        val mapWasShowing = debugging.showingMap.value
        debugging.showMap(false)

        val screen = SequenceScreen()
        sceneScreen = screen
        val sheets = mutableMapOf<Int, Cps>()

        // Kept as they are opened: a scene goes back to several of them.
        suspend fun sheet(which: Int): Cps? {
            sheets[which]?.let { return it }
            val loaded = cpsRepository.loadCps(TheFinale.PICTURES[which]).getOrNull() ?: return null
            sheets[which] = loaded
            return loaded
        }

        fun paint() = _state.update { it.copy(viewPort = screen.toImageBitmap()) }

        try {
            palRepository.loadPal(TheFinale.COLOURS.first()).getOrNull()?.let { screen.light(it) }
            play(screen, ::sheet, ::paint)
        } finally {
            aSceneIsPlaying = false
            // Given back before whatever follows, since what puts the dungeon
            // back is the play field being drawn.
            theScreenIsGivenOver = false
            sceneScreen = null
            debugging.showMap(mapWasShowing)
        }
    }

    /**
     * The names, rolled up whatever the ending left on screen.
     *
     * Two sheets are opened for their titles and neither is shown; what stays
     * behind the names is the last picture of the ending, which is kept so
     * that it can be put back under them on every frame of the roll.
     *
     * It reads to a tune of its own out of a bank of its own, so the ending's
     * is stopped rather than played under it.
     */
    private suspend fun rollTheCredits(
        screen: SequenceScreen,
        sheet: suspend (Int) -> Cps?,
        paint: () -> Unit,
    ) {
        screen.keepWhatIsShowing()
        listOf(TheCredits.TITLES, TheCredits.MORE_TITLES).forEach { which ->
            sheet(which)?.let {
                screen.load(it)
                FinaleFrames.SHAPES[which]?.let(screen::cut)
            }
        }
        // Opening those sheets replaced what a background is put back from, so
        // the picture the names roll over is put there again.
        screen.keepWhatIsShowing()

        // And the light changes: the titles are gold under the table the
        // ending finishes on and speckled under the one it began in.
        palRepository.loadPal(TheCredits.COLOURS).getOrNull()?.let { screen.light(it) }

        val small = fontRepository.loadFont(THE_SMALLER_FONT).getOrNull() ?: return
        val ordinary = fontRepository.loadFont(THE_ENDINGS_FONT).getOrNull() ?: return

        val heightOf = { shape: Int -> screen.sizeOf(shape)?.deep ?: 0 }
        val items = creditsRepository.credits().getOrNull() ?: return
        val down = TheCredits.stackedUnder(items, heightOf).toIntArray()
        Logger.i(TAG) { "Rolling ${items.size} lines of credits" }

        silenceEffects()
        playTrack(TrackIndex(TheCredits.THE_TUNE), alongside = true, from = SoundBank(TheCredits.BANK))

        var left = TheCredits.risesUntil(items, heightOf)
        while (left > 0) {
            left -= TheCredits.A_PIXEL
            screen.restorePicture()

            screen.insideThePicture {
                items.forEachIndexed { which, item ->
                    val top = down[which]
                    val deep = TheCredits.deepOf(item, heightOf)
                    if (top >= TheCredits.HEIGHT || top + deep <= 0) return@forEachIndexed

                    when (item) {
                        is TheCredits.Line.Picture -> screen.draw(
                            shape = item.shape,
                            left = TheCredits.LEFT + TheCredits.acrossFor(
                                screen.sizeOf(item.shape)?.wide ?: 0,
                            ),
                            top = TheCredits.TOP + top,
                        )

                        is TheCredits.Line.Words -> {
                            val font = if (item.small) small else ordinary
                            val left = TheCredits.LEFT + TheCredits.acrossFor(item)
                            // Twice: a shadow a pixel up and to the left, and
                            // the names over it. Without the shadow they are
                            // lost against the cloud they roll across.
                            screen.writeAt(
                                item.words, font, PaletteIndex(TheCredits.SHADOW),
                                left - 1, TheCredits.TOP + top + 1,
                            )
                            screen.writeAt(
                                item.words, font, PaletteIndex(TheCredits.INK),
                                left, TheCredits.TOP + top,
                            )
                        }
                    }
                }
            }

            paint()
            down.indices.forEach { down[it] -= TheCredits.A_PIXEL }
            tick(Ticks(TheCredits.FRAME_TICKS))
        }

        // The mark that closes it is left standing rather than scrolled away.
        tick(Ticks(TheCredits.HELD_AT_THE_END))
    }

    /** The smaller of the two fonts, which some lines of the roll ask for. */
    private val THE_SMALLER_FONT = "FONT6.FNT"

    /** The font the ending is written in, which is the larger of the two. */
    private val THE_ENDINGS_FONT = "FONT8.FNT"

    /**
     * Plays the ending the game has just been won, and begins a new one.
     *
     * The game is over from the moment it is won, before a word of the ending
     * is up: the killing blow can have set off more on the floor in the same
     * turn, and none of it is played.
     */
    private suspend fun theGameIsWon() {
        _state.update { it.copy(game = it.game.copy(theEndingIsOwed = false)) }
        theGameIsOver = true
        stopTheGame()
        when (game) {
            GameTitle.EOB2 -> playTheEnding()
            GameTitle.EOB1 -> {
                playTheFirstEnding()
                fadeToBlack()
                startAgain()
            }
        }
    }

    /**
     * Text 51 held up over the view where the game was won, its tune started
     * first, and after it the Beholder Bonus page for a party that earned it.
     * Every page is read off with MORE, the last one too: nothing here is
     * answered, and an OK would say there was a question.
     */
    private suspend fun playTheFirstEnding() {
        val text = dialogueTextRepository.text(TheFirstEnding.TEXT)
            .onFailure { Logger.e(it) { "No ending to read" } }
            .getOrNull() ?: return
        val font = font ?: run {
            Logger.e(TAG) { "No font to read the ending in" }
            return
        }

        standingInTheBox = emptyList()
        linesReadInTheBox = 0
        playTrack(TheFirstEnding.HEARD)

        val pages = TheFirstEnding.pages(text, font) + TheBeholderBonus.pages(_state.value.game, font)
        awaiting.ask {
            _state.update {
                it.copy(
                    dialog = DialogPrompt(
                        scene = sceneFor(
                            scene = emptyList(),
                            text = pages.first(),
                            buttonLabels = listOf(MORE),
                            waitsToBeRead = true,
                            readOff = DialogueScene.ReadOff.APageOverTheView,
                        ),
                        unread = pages.drop(1),
                        buttons = listOf(MORE),
                        waitsToBeRead = true,
                        readOff = DialogueScene.ReadOff.APageOverTheView,
                    ),
                )
            }
            drawWords()
            true
        }
    }

    /**
     * The play field as the ending left it, its colours taken down to black.
     *
     * The screen is the fade's until it is over: a door, a teleporter or a
     * page turned still redraw the play field on clocks of their own, and any
     * of them would put the dungeon back at full brightness mid-fade.
     */
    private suspend fun fadeToBlack() {
        val inf = _state.value.inf ?: return
        val viewPort = drawn ?: return
        paint(viewPort, inf.subLevels[_state.value.subLevel].palette)
        val screen = lastScreen?.getRows() ?: return
        theScreenIsGivenOver = true
        try {
            FadeToBlack(screen).steps.forEach { step ->
                fadedScreen = step.rows
                _state.update { it.copy(viewPort = imageOf(step.rows, PlayField.WIDTH, PlayField.HEIGHT), held = null) }
                tick(step.thenWait)
            }
        } finally {
            theScreenIsGivenOver = false
        }
    }

    /** What the screen shows from the fade until the play field is next drawn. */
    private var fadedScreen: List<List<RGB>>? = null

    /**
     * Everything the game had going stopped: its clocks, its sounds, and the
     * scripts set off in it, which would otherwise go on to run in the next
     * one, on the floor they were set off on.
     */
    private fun stopTheGame() {
        listOf(fighting, casting, sleeping, fading, defending, recoveringHands, fadingDamage, burning)
            .forEach { it?.cancel() }
        gamesBegun++
        scriptHasTheParty = false
        scriptIsSpeaking = false
        speaker = null
        audioSink.stopAll()
        sounding = null
    }

    /** The party as a new game has them, standing where a new game starts. */
    private suspend fun startAgain() {
        offeredAfterLosing = false
        heldForTheSwing = null
        stopTheGame()
        theGameIsOver = false
        stepsWalked = 0
        stepStillRunning = 0

        // No floor is open until the first one is: the one that was open
        // would otherwise be filed as left empty in a game never played on it.
        _state.update {
            it.copy(
                inf = null,
                game = GameState(
                    party = PartyState(
                        position = game.startingAt,
                        facing = game.startingFacing,
                    ),
                ),
                messages = emptyList(),
                menu = null,
                dialog = null,
            )
        }

        resumeNothing()
        onVmpSelected(
            name = game.startingLevel,
            playerX = game.startingAt.x,
            playerY = game.startingAt.y,
            direction = game.startingFacing,
        )
    }

    /** Opens the camp menu, or shuts it if it is already open. */
    private fun onCamped() {
        val opening = _state.value.menu == null

        viewModelScope.launch {
            // camping puts a champion's page down and the party back up
            _state.update { it.copy(sheet = null) }
            if (opening) {
                spellsWantARest = false
                // the camp changes what the book would show
                openBook = null
            }
            showMenu(if (opening) CampMenu.camp() else null)
        }
    }

    /** Whatever is held, offered to a champion on the plate. */
    private fun plateOffered(whose: PartySlot) {
        val champion = _state.value.game.championIn(whose) ?: return
        val held = _state.value.game.item(_state.value.game.inHand)

        when (val answer = itemTypes?.offeredOnAPlate(champion, held) ?: return) {
            is OnAPlate.Eaten -> eatFromHand(whose, answer.food)
            is OnAPlate.Refused -> {
                say(answer.says)
                drawWords()
            }

            OnAPlate.NothingOffered -> Unit
        }
    }

    /** Food offered on the plate, which is food being carried. */
    private fun eatFromHand(whose: PartySlot, food: Item) =
        eat(whose, food) { it.handEmptied() }

    /**
     * Food used where it sits, which is the game's own way: rations already
     * put away are eaten by the champion whose pocket they came out of.
     */
    private fun eatFromSlot(whose: PartySlot, slot: CarrySlot, food: Item) =
        eat(whose, food) { it.slotEmptied(whose, slot) }

    /**
     * A potion drunk out of the pocket it is in, by whoever's pocket it is.
     *
     * The bottle goes whatever was in it, and the champion is told what they
     * feel — the game says that much for every one of the eight, including the
     * ones whose effect is nothing they would notice.
     */
    private fun drink(whose: PartySlot, slot: CarrySlot, potion: Item) {
        val what = game.spells.potionOf(potion.value)
        val champion = _state.value.game.championIn(whose) ?: return

        _state.update { it.copy(game = it.game.slotEmptied(whose, slot)) }
        viewModelScope.launch { playTrack(DRINK) }

        when (what) {
            // The two that mend, by the dice the table gives them.
            Potion.HEALING, Potion.EXTRA_HEALING ->
                _state.update {
                    it.copy(game = it.game.championMended(whose, what.mends(Dice.random)))
                }

            // Vitality fills the stomach outright rather than adding to it.
            Potion.VITALITY -> _state.update { it.copy(game = it.game.championSated(whose)) }

            Potion.CURE_POISON ->
                _state.update { it.copy(game = it.game.championPoisoned(whose, yes = false)) }

            // Drinking the poison is being poisoned, which is the same thing a
            // spider does and works itself off the same way.
            Potion.POISON -> {
                _state.update { it.copy(game = it.game.poisonDrunk(whose)) }
                sayOf(whose) { ChampionMessages.nowIs(it, WhatABlowLeaves.POISON.calledIt) }
            }

            Potion.SPEED -> {
                _state.update {
                    it.copy(game = it.game.speedDrunk(whose, what.hastensFor(Dice.random)!!))
                }
                keepTheSpellsRunning()
                game.spells.heardAs(Spell.HASTE)?.let { viewModelScope.launch { playTrack(it) } }
            }

            Potion.INVISIBILITY -> _state.update { it.copy(game = it.game.invisibilityDrunk(whose)) }

            // A strength that wears off is something a champion does not
            // carry yet. The bottle still empties.
            Potion.GIANT_STRENGTH,
            null -> Logger.w(TAG) {
                "Nothing is written for a potion of ${what ?: "value ${potion.value}"}"
            }
        }

        // Every one of them is drunk out loud, whatever it turned out to do.
        what?.let {
            say(Potion.said(champion.name, it.feels))
            drawWords()
        }
        renderViewPort()
    }

    /**
     * A champion the fuller for eating [food], and the food gone. Rotten food
     * is worth nothing and so is not eaten.
     *
     * [consume] is where it goes from, and is the only difference between the
     * two ways of eating: the hand holds what the world is carrying, a pocket
     * holds what a champion is.
     */
    private fun eat(whose: PartySlot, food: Item, consume: (GameState) -> GameState) {
        if (food.value < 0) {
            say("That food is rotten.")
            drawWords()
            return
        }

        _state.update { it.copy(game = consume(it.game.championFed(whose, food.value))) }
        viewModelScope.launch { playTrack(EAT) }
        renderViewPort()
    }

    /**
     * The party lie down where they stand, and the rest runs ten minutes at a
     * time until there is nothing more to learn or mend, a question is
     * answered no, a monster comes near, or the player does anything at all.
     *
     * It is watched rather than added up at once: the hours count up on the
     * box, and what is learned and healed is said as it happens.
     */
    private fun onRest() {
        val inf = _state.value.inf
        val kinds = inf?.subLevels?.getOrNull(_state.value.subLevel)?.monsters.orEmpty()
        val resting = Resting(
            kinds = kinds,
            stepping = stepping(),
            types = itemTypes,
            level = inf?.let { levelNumber(it.name) },
            game = game,
        )

        sleeping?.cancel()
        hoursSlept = 0

        sleeping = viewModelScope.launch {
            showMenu(CampMenu.resting(hoursSlept))

            when (val ended = resting.night(_state.value.game, walking(), watchingTheRest)) {
                Rest.NotHere -> {
                    sleeping = null
                    showMenu(null)
                    say(CANNOT_REST_HERE)
                    renderViewPort()
                }

                is Rest.SomethingIsNear -> {
                    sleeping = null
                    _state.update { it.copy(game = ended.world.asAScriptLeaves(it.game)) }
                    showMenu(null)
                    say(MONSTERS_ARE_NEAR)
                    renderViewPort()
                }

                is Rest.ThoughtBetter -> {
                    sleeping = null
                    _state.update { it.copy(game = ended.world.asAScriptLeaves(it.game)) }
                    showMenu(CampMenu.camp())
                    renderViewPort()
                }

                is Rest.Dreamt -> {
                    sleeping = null
                    _state.update { it.copy(game = ended.world.asAScriptLeaves(it.game)) }
                    showMenu(null)
                    play(CutScene.THE_NIGHTMARE)
                    renderViewPort()
                }

                is Rest.Woke -> wakeUp(ended.hours, ended.fullyRested)
                is Rest.Slept -> wakeUp(hoursSlept)
            }
        }
    }

    private val watchingTheRest = object : WatchingTheRest {
        override suspend fun asked(question: RestQuestion, hours: Int): Boolean {
            val answer = asking(
                when (question) {
                    RestQuestion.POISONED -> CampMenu.poisoned(hours, game)
                    RestQuestion.HEALERS -> CampMenu.healers(hours)
                    RestQuestion.STILL_INJURED -> CampMenu.stillInjured(hours)
                    RestQuestion.STARVING -> CampMenu.starving(hours)
                },
            )
            // a no to the venom question is the end of the rest, and the camp menu comes back instead
            if (answer || question != RestQuestion.POISONED) showMenu(CampMenu.resting(hours))
            return answer
        }

        override suspend fun said(words: String) {
            say(words)
            drawWords()
            tick(A_LINE_OF_REST)
        }

        override suspend fun anHourPassed(hours: Int) {
            hoursSlept = hours
            showMenu(CampMenu.resting(hours))
            tick(AN_HOUR_OF_SLEEP)
        }

        // The rest carries the world it lay down in, so the hands and blows
        // on their own clocks are kept as they are now rather than put back.
        override suspend fun stepped(world: GameState) {
            _state.update { it.copy(game = world.asAScriptLeaves(it.game)) }
        }
    }

    /**
     * The party growing hungry, a mouthful at a time, for as long as the game
     * is being played.
     *
     * The one clock with nothing to stop it: a fight ends, a spell runs out,
     * a door finishes opening, but a party are hungry from the moment they
     * arrive until the moment the floor is left behind. What stops it is
     * nobody looking, which every clock here answers to.
     */
    private fun keepThemGettingHungry() {
        if (hungering?.isActive == true) return

        hungering = viewModelScope.launch {
            while (true) {
                tick(GameState.A_MOUTHFUL_LASTS)

                val before = _state.value.game
                _state.update { it.copy(game = it.game.hungrier(itemTypes)) }

                // Only when it shows. The bar is drawn in hundredths and a
                // mouthful moves it by one, so this is a redraw a minute and
                // not one that can be skipped — somebody watching their last
                // few should see them go.
                if (_state.value.game !== before) drawViewPort()
            }
        }
    }

    /** Puts a question to a sleeping party and waits for its answer. */
    private suspend fun asking(question: CampMenu): Boolean {
        val asked = CompletableDeferred<Boolean>()
        sleepingOnHungry = asked
        showMenu(question)

        return asked.await().also { sleepingOnHungry = null }
    }

    /**
     * The party up again, back in the camp, however the rest ended short of a
     * monster. Only a party with nobody left to mend are told anything.
     */
    private suspend fun wakeUp(hours: Int, fullyRested: Boolean = !_state.value.game.anybodyStillHurt) {
        val clock = sleeping
        sleeping = null
        sleepingOnHungry = null
        clock?.cancel()

        // The spells on the party are told how long they slept only now they
        // are up, so one that ran out says so after the rest rather than during
        // it. Saying so is the spell's own clock's business.
        val (rested, ended) = _state.value.game.spellsEndedByARest(hours)
        _state.update { it.copy(game = rested) }
        ended.forEach { tellItEnded(it) }
        spellsWantARest = false

        showMenu(CampMenu.camp())
        val level = _state.value.inf?.let { levelNumber(it.name) }
        val robbed = level?.let { _state.value.game.insalGoneInTheNight(game, hours, it, Dice.random) }
        if (robbed != null) _state.update { it.copy(game = robbed) }

        if (robbed != null) {
            readInTurn(
                listOfNotNull(CampSpellMessages.FULLY_RESTED.takeIf { fullyRested }) +
                    listOf(CampSpellMessages.INSAL_IS_GONE, CampSpellMessages.EQUIPMENT_STOLEN),
                then = CampMenu.camp(),
            )
        } else if (fullyRested) {
            showMessage(CampSpellMessages.FULLY_RESTED, then = CampMenu.camp())
        }
        renderViewPort()
    }

    private suspend fun onMenuChoice(choice: MenuChoice) {
        when (choice) {
            // Leaving a camp in which spells were chosen and not rested for is
            // told why the book is still empty.
            MenuChoice.Close ->
                if (spellsWantARest) showMessage(CampSpellMessages.NEEDS_A_REST, then = null)
                else showMenu(null)

            is MenuChoice.DoSpellWork -> startSpellWork(choice.work)
            is MenuChoice.ThisOneDoesIt -> spellWorkAsked?.let { work -> clickedForSpellWork(work, choice.whose) }
            is MenuChoice.SpellPage -> showChoosing { it.onPage(choice.page) }
            is MenuChoice.SpellLine -> showChoosing { it.onLine(choice.line).added() }
            MenuChoice.ClearSpellPage -> showChoosing { it.cleared() }
            MenuChoice.LeaveSpells -> leaveChoosing()
            is MenuChoice.ScribeLine -> scribe(choice.line)
            MenuChoice.Dismiss -> {
                messageTimeout?.cancel()
                if (messagesWaiting.isEmpty()) showMenu(afterTheMessage) else readInTurn(messagesWaiting, afterTheMessage)
            }

            MenuChoice.OpenCamp -> showMenu(CampMenu.camp())
            // Leaving the load screen is ordinarily going back to the menu it
            // was reached from. Over a lost party there is no menu behind it
            // and nothing to go back to — see [theyAreLost].
            MenuChoice.OpenGameOptions ->
                if (offeredAfterLosing) startAgain() else showMenu(CampMenu.gameOptions())
            MenuChoice.OpenPreferences -> showMenu(CampMenu.preferences(_state.value.preferences))

            // the line that was clicked is the setting, so the menu is put up
            // again for it to say the other thing
            is MenuChoice.Toggle -> {
                _state.update { it.copy(preferences = it.preferences.toggling(choice.setting)) }
                if (!_state.value.preferences.sounds) {
                    audioSink.stopAll()
                    sounding = null
                }
                showMenu(CampMenu.preferences(_state.value.preferences))
            }

            MenuChoice.RestParty -> onRest()

            // The hours already slept are kept: waking early is not undoing
            // them. Said to a starving party's question, it is the answer no.
            MenuChoice.StopResting -> {
                val asked = sleepingOnHungry
                if (asked == null) wakeUp(hoursSlept) else asked.complete(false)
            }

            MenuChoice.KeepResting -> {
                sleepingOnHungry?.complete(true)
            }
            is MenuChoice.HoursRested -> Unit

            is MenuChoice.OpenSlots -> showSlots(choice.saving)
            is MenuChoice.UseSlot ->
                if (!choice.saving) loadFrom(choice.slot)
                else if (canTypeIntoTheGame) startNaming(choice.slot) else saveTo(choice.slot, suggestedName())
            MenuChoice.DropCharacter -> showMenu(whoCouldLeave())
            is MenuChoice.DropThisOne -> dropChampion(choice.whose)

            // Said where the player can see it. A line that is drawn, takes a
            // click and then does nothing reads as a bug from the outside;
            // saying so is the difference between missing and broken.
            is MenuChoice.NotYet -> {
                Logger.i(TAG) { "${choice.what} is not implemented" }
                say("${choice.what} is not implemented yet.")
                // Saying it only puts it in the list; the bar is part of the
                // screen's one picture, so it is not on screen until that
                // picture is drawn again.
                drawWords()
            }
        }
    }

    /**
     * Memorize Spells, Pray for Spells or Scribe Scrolls chosen from the camp:
     * who is to do it, asked or answered without asking.
     *
     * Scribing first looks for anything to scribe at all — a party with no
     * scrolls are told so before anybody is asked who.
     */
    private fun startSpellWork(work: CampSpellWork) {
        val world = _state.value.game

        if (work == CampSpellWork.SCRIBE) {
            val types = itemTypes ?: return
            if (Scribing.scrollsIn(world, types, game.spells).isEmpty()) {
                showMessage(CampSpellMessages.NO_SCROLLS, then = CampMenu.camp())
                return
            }
        }

        spellWorkGreyed = WhoDoesTheWork.greyed(work, world.champions)
        when (val who = WhoDoesTheWork.asked(work, world.champions)) {
            is WhoDoesIt.Refused -> {
                // a lone paladin too young to pray is refused with the others greyed behind
                if (spellWorkGreyed.isNotEmpty()) showMenu(CampMenu.camp().copy(greyed = spellWorkGreyed))
                showMessage(who.says, then = CampMenu.camp())
            }
            is WhoDoesIt.Only -> beginSpellWork(work, who.whose)
            is WhoDoesIt.Ask -> {
                spellWorkAsked = work
                showMenu(CampMenu.whoDoesIt(who, spellWorkGreyed))
            }
        }
    }

    /** A portrait clicked as the one to do it, which may still be turned down. */
    private fun clickedForSpellWork(work: CampSpellWork, whose: PartySlot) {
        val world = _state.value.game
        val champion = world.championIn(whose) ?: return
        val types = itemTypes

        val carriesABook = types != null && champion.carrying.any { slot ->
            world.item(slot)?.let { types.kindOf(it) == ItemKind.SPELLBOOK } == true
        }

        spellWorkAsked = null
        val refused = WhoDoesTheWork.refusalOnceClicked(work, champion, carriesABook)
        if (refused != null) showMessage(refused, then = CampMenu.camp())
        else beginSpellWork(work, whose)
    }

    private fun beginSpellWork(work: CampSpellWork, whose: PartySlot) {
        val world = _state.value.game
        val champion = world.championIn(whose) ?: return

        when (work) {
            CampSpellWork.MEMORIZE, CampSpellWork.PRAY -> {
                val choosing = SpellChoosing.opening(
                    champion = champion,
                    whose = whose,
                    discipline = work.discipline,
                    wearingWizardry = world.isWearing(whose, Ring.WIZARDRY, itemTypes),
                    list = game.spells,
                )
                choosingSpells = choosing
                showMenu(CampMenu.choosingSpells(choosing, spellWorkGreyed))
            }

            CampSpellWork.SCRIBE -> {
                val types = itemTypes ?: return
                scribingMage = whose
                scrollsOffered = Scribing.offeredTo(champion, Scribing.scrollsIn(world, types, game.spells))
                if (scrollsOffered.isEmpty()) showMessage(CampSpellMessages.NO_SCROLLS_THIS_MAGE_NEEDS, then = CampMenu.camp())
                else showScribing()
            }
        }
    }

    private fun showChoosing(change: (SpellChoosing) -> SpellChoosing) {
        val choosing = choosingSpells?.let(change) ?: return
        choosingSpells = choosing
        showMenu(CampMenu.choosingSpells(choosing, spellWorkGreyed))
    }

    /** Exit: what is chosen written into the champion's pages, and back to the camp. */
    private fun leaveChoosing() {
        val choosing = choosingSpells ?: return
        val pages = choosing.chosenPages()

        _state.update {
            it.copy(
                game = it.game.withChampion(choosing.whose) { champion ->
                    when (choosing.discipline) {
                        Discipline.MAGE -> champion.copy(mageSpells = pages)
                        Discipline.CLERIC -> champion.copy(clericSpells = pages)
                    }
                },
            )
        }
        if (choosing.needsARest) spellsWantARest = true
        choosingSpells = null
        showMenu(CampMenu.camp())
    }

    private fun showScribing() {
        showMenu(
            CampMenu.scribing(
                names = scrollsOffered.map { CampSpellMessages.menuNameOf(it.spell, game.spells) },
                picked = 0,
                greyed = spellWorkGreyed,
            ),
        )
    }

    /**
     * A scroll copied into the mage's book and used up. The list is asked for
     * again, since the scroll is gone and another of the same may now be
     * offered from elsewhere; when nothing is left, it closes.
     */
    private fun scribe(line: Int) {
        val mage = scribingMage ?: return
        val scroll = scrollsOffered.getOrNull(line) ?: return
        val types = itemTypes ?: return

        _state.update { it.copy(game = Scribing.copied(it.game, mage, scroll, types)) }

        val world = _state.value.game
        val champion = world.championIn(mage) ?: return
        scrollsOffered = Scribing.offeredTo(champion, Scribing.scrollsIn(world, types, game.spells))
        if (scrollsOffered.isEmpty()) {
            scribingMage = null
            showMenu(CampMenu.camp())
        } else {
            showScribing()
        }
    }

    /**
     * A message box over whatever is showing, read by a click or taken down by
     * itself a moment later, giving way to [then] — or to nothing, closing the
     * camp, where that is what was asked for.
     */
    private fun showMessage(says: List<String>, then: CampMenu?) {
        val under = _state.value.menu ?: CampMenu.camp()
        afterTheMessage = then
        messagesWaiting = emptyList()
        showMenu(CampMenu.message(says, over = under))

        messageTimeout?.cancel()
        messageTimeout = viewModelScope.launch {
            tick(CampMenu.MESSAGE_LASTS_MILLIS)
            if (_state.value.menu?.entries?.singleOrNull()?.choice == MenuChoice.Dismiss) showMenu(then)
        }
    }

    /** Messages one after another, each up until it is clicked rather than for a while. */
    private fun readInTurn(messages: List<List<String>>, then: CampMenu?) {
        messageTimeout?.cancel()
        afterTheMessage = then
        messagesWaiting = messages.drop(1)
        showMenu(CampMenu.message(messages.first(), over = CampMenu.camp()))
    }

    private var messagesWaiting = emptyList<List<String>>()

    /**
     * The party to choose from, or the refusal where there are too few of them
     * to lose one. The count is taken before the question is put, which is why
     * a party of four are told rather than offered a list they may not use.
     */
    private fun whoCouldLeave(): CampMenu {
        val party = _state.value.game.champions
        val standing = party.count { it.inTheParty }

        if (standing <= CampMenu.NEVER_FEWER_THAN) return CampMenu.tooFewToDrop()

        return CampMenu.whoLeaves(party.filter { it.inTheParty }.map { it.name })
    }

    /**
     * Sends one of them away, everything they carried landing on the square
     * underfoot — see [GameState.championDropped].
     *
     * The slot the menu names is a place in the list of those still standing,
     * not a place in the party: an empty slot is nobody and was never offered.
     */
    private suspend fun dropChampion(chosen: PartySlot) {
        val party = _state.value.game.champions
        val whose = party.indices
            .filter { party[it].inTheParty }
            .getOrNull(chosen.index)
            ?.let(::PartySlot)
            ?: return

        val level = _state.value.inf?.let { levelNumber(it.name) } ?: return
        val who = party[whose.index].name

        _state.update {
            it.copy(
                game = it.game.championDropped(
                    whose = whose,
                    level = level,
                    at = it.game.party.position,
                    facing = it.game.party.facing,
                    dice = Dice.random,
                ),
            )
        }
        Logger.i(TAG) { "$who was dropped from the party at ${party.size} strong" }

        showMenu(CampMenu.gameOptions())
        drawViewPort()
    }

    private suspend fun showSlots(saving: Boolean) {
        val saved = savedGames.saved()
        showMenu(
            CampMenu.slots(saving) { slot ->
                saved[savedGames.slots[slot]]?.description
            }
        )
    }

    private fun showMenu(menu: CampMenu?) {
        _state.update { it.copy(menu = menu) }
        drawWords()

        // Everything the floor was doing stopped when the menu went up, and
        // each of those clocks is started by drawing the view. Nothing else
        // would wind them again, so a party who camped mid-fight would walk
        // out into a corridor where nothing moved.
        if (menu == null) renderViewPort()
    }

    /**
     * Puts the caret on a slot's row, starting from what is already there or,
     * for an empty one, from where the party stand. Pressing return alone is
     * then a sensible name rather than a refusal.
     */
    private suspend fun startNaming(slot: Int) {
        val existing = savedGames.saved()[savedGames.slots[slot]]?.description

        _state.update {
            it.copy(
                menu = it.menu?.copy(
                    naming = Naming(slot, existing ?: suggestedName()),
                )
            )
        }
        drawWords()
    }

    private suspend fun onTyping(typing: Typing) {
        val naming = _state.value.menu?.naming ?: return

        when (typing) {
            Typing.Abandon -> showSlots(saving = true)
            Typing.Accept -> if (naming.nameable) saveTo(naming.slot, naming.typed) else Unit
            else -> {
                _state.update { it.copy(menu = it.menu?.copy(naming = naming.after(typing))) }
                drawWords()
            }
        }
    }

    /** Where the party are, which is what tells two saves of one level apart. */
    private fun suggestedName(): String {
        val inf = _state.value.inf ?: return "SAVE"
        return "${inf.name.removeSuffix(".INF")} ${party.position.x}x${party.position.y}"
    }

    private suspend fun saveTo(slot: Int, description: String) {
        val inf = _state.value.inf ?: return

        savedGames.save(
            slot = savedGames.slots[slot],
            description = description,
            savedAt = rightNow(),
            level = levelNumber(inf.name),
            subLevel = _state.value.subLevel,
            champions = roster,
            world = _state.value.game,
            messages = _state.value.messages,
            preferences = _state.value.preferences,
        ).onFailure { Logger.e(it) { "Could not save" } }

        showMenu(null)
    }

    private suspend fun loadFrom(slot: Int) {
        val saved = savedGames.load(savedGames.slots[slot])
            .onFailure { Logger.e(it) { "Could not load slot $slot" } }
            .getOrNull() ?: return

        offeredAfterLosing = false
        heldForTheSwing = null
        resume(saved)
        showMenu(null)
        onVmpSelected(
            name = "LEVEL${saved.level}.INF",
            subLevel = saved.subLevel,
            playerX = saved.world.party.position.x,
            playerY = saved.world.party.position.y,
            direction = saved.world.party.facing,
        )
    }

    /**
     * A click anywhere on the play field that no button claimed.
     *
     * An open page has first refusal, then the six faces — clicking one opens
     * its owner's page — and what is left is the 3D view.
     */
    private fun onClickedTheView(x: Int, y: Int) {
        val sheet = sheetOnShow

        if (sheet == null) {
            // A mending has asked which champion, and until it is answered the
            // six boxes mean one thing each and nothing else. The whole box
            // counts — the face, the name, the bar and the two slots — because
            // what is being pointed at is a person, and the sword they happen
            // to be holding is them. Nothing can be picked up out from under
            // the question, which is how the scroll used to be lost.
            if (castingWaitingOnAnAnswer != null) {
                val box = championBoxes.indexOfFirst { it.covers(x, y) }
                if (box >= 0) castItOn(PartySlot(box)) else letTheCastingGo()
                return
            }

            if (openBook != null && SpellBookLayout.covers(x, y)) {
                bookClicked(x, y)
                return
            }

            handAt(x, y)?.let { hand ->
                swapHandWith(hand.champion, hand.holds)
                return
            }

            val face = championBoxes.indexOfFirst { it.showsFaceAt(x, y) }
            if (face >= 0) {
                val whose = PartySlot(face)

                // A click on the face is the way onto the page, and only that,
                // whatever is being carried at the time. The game asks nothing
                // about the hand here — a face is not somewhere a thing is
                // used — and while it did, food could not be carried past a
                // champion to be put away: offering it was eating it.
                if (_state.value.game.championIn(whose) != null) {
                    showSheet(CharacterSheet(whose))
                }
                return
            }
        } else {
            sheet.clicked(x, y)?.let { choice ->
                onSheetChoice(sheet, choice)
                return
            }

            // an open page puts all twenty-seven of a champion's slots within
            // reach, the two hands among them
            if (sheet.page == CharacterSheet.Page.BELONGINGS) {
                inventorySlotAt(x, y)?.let { slot ->
                    swapHandWith(sheet.slot, slot)
                    return
                }
            }
        }

        if (x >= ViewPort.COLS || y >= ViewPort.ROWS) return

        // The wall ahead is offered the click before the floor, and a full
        // hand throws only what both turn down. Reaching a keyhole, a niche or
        // a button is aiming at something and is why anybody walks up to one
        // holding something at all; the rest of a wall is somewhere to throw
        // past.
        val wallFirst = ClickedWall.comesBeforeTheFloor(x, y)
        if (wallFirst && onClickedTheWorld(x, y)) return

        // A piece of floor answers a click only when there is something to do
        // with it — otherwise the click is the wall's, so a lever low on one
        // stays clickable with an empty hand.
        (aimedAt(x, y) ?: FloorReach.at(x, y))?.let { reach ->
            if (reachedInto(reach)) return
        }

        if (!wallFirst && onClickedTheWorld(x, y)) return

        if (_state.value.game.inHand.isSomething) letFly(x)
    }

    /**
     * Lets go of what is held, into the air ahead of the party.
     *
     * The upper part of the view is two halves and which was clicked decides
     * which of the two corners ahead it is loosed from — the same pair a thing
     * simply dropped scatters between. It travels on the same clock everything
     * else in the air does, hurting whatever it meets and stopping there.
     */
    private fun letFly(x: Int) {
        val held = _state.value.game.inHand
        if (!held.isSomething) return

        val thrower = _state.value.game.throwerOfWhatIsHeld ?: return

        val from = if (x < ViewPort.COLS / 2) ViewPlace.FAR_LEFT else ViewPlace.FAR_RIGHT

        _state.update {
            val party = it.game.party
            it.copy(
                game = it.game.copy(
                    inFlight = it.game.inFlight + Projectile(
                        what = held,
                        at = party.position,
                        place = from.onASquareFacing(party.facing),
                        going = party.facing,
                        thrownBy = Projectile.Thrower.AChampion(thrower),
                    ),
                    inHand = ItemIndex(ItemIndex.NOTHING),
                ),
            )
        }

        Logger.d(TAG) { "Threw $held ${party.facing} from ${party.position}" }

        // Drawn on the click rather than on the clock's next turn: letting go
        // of a thing is seen at the moment it is heard, and the clock's first
        // turn is a whole tick away. The two go separately so that neither
        // waits on the other.
        viewModelScope.launch { playTrack(LOOSED) }
        viewModelScope.launch { renderViewPort() }
        keepTheFightGoing()
    }

    /** What [whose] holds in [hand], thrown the way the party face. */
    private fun throwFrom(whose: PartySlot, hand: CarrySlot) {
        if (_state.value.game.isRecovering(whose, hand)) return
        if (_state.value.game.championIn(whose)?.canAct != true) return

        val before = _state.value.game
        _state.update { it.copy(game = it.game.thrownFromHand(whose, hand, itemTypes)) }
        Logger.d(TAG) { "$whose throws from $hand ${_state.value.game.party.facing}" }
        sayWhatGaveThemAway(before)

        viewModelScope.launch { playTrack(LOOSED) }
        viewModelScope.launch { renderViewPort() }
        keepHandsRecovering()
        keepTheFightGoing()
    }

    private fun shootFrom(whose: PartySlot, hand: CarrySlot) {
        val types = itemTypes ?: return
        if (_state.value.game.isRecovering(whose, hand)) return
        if (_state.value.game.championIn(whose)?.canAct != true) return

        val before = _state.value.game
        val shooting = before.shotFromHand(whose, hand, types)
        _state.update { it.copy(game = shooting.world) }
        Logger.d(TAG) { "$whose shoots from $hand: ${shooting.heard?.let { "loosed" } ?: "nothing to shoot"}" }
        sayWhatGaveThemAway(before)

        // A shot is sounded twice over, which is what gives a bowstring its
        // body. The second goes alongside rather than taking the voice off
        // the first: one effect holds the voice at a time, so a plain second
        // call would stop the first and start it again — a restart, and no
        // louder than one.
        shooting.heard?.let { heard ->
            viewModelScope.launch {
                playTrack(heard)
                playTrack(heard, alongside = true)
            }
        }
        viewModelScope.launch { renderViewPort() }
        keepHandsRecovering()
        keepTheFightGoing()
    }

    /** Which champion's which hand a click landed on, if it landed on one. */
    private fun handAt(x: Int, y: Int): HandOnThePanel? {
        championBoxes.forEachIndexed { slot, box ->
            val whose = PartySlot(slot)
            if (_state.value.game.championIn(whose) == null) return@forEachIndexed

            repeat(Champion.HANDS) { hand ->
                if (box.holdsHandAt(x, y, hand)) {
                    return HandOnThePanel(whose, inventorySlotPositions[hand])
                }
            }
        }
        return null
    }

    /** One of the two slots beside a face on the party panel. */
    private data class HandOnThePanel(val champion: PartySlot, val holds: InventorySlot)

    /**
     * A click on a name, which is how two champions change places.
     *
     * The first names somebody and leaves their strip flickering between their
     * own name and the word for what is being done to them; the second names
     * who they change places with. Naming the same one twice is how the party
     * change their mind, since otherwise there is no way back out of it.
     *
     * @return whether the click was a name, and so is not also something else.
     */
    private fun swappedAt(x: Int, y: Int): Boolean {
        val whose = championBoxes
            .indexOfFirst { it.showsNameAt(x, y) }
            .takeIf { it >= 0 }
            ?.let(::PartySlot)
            ?: return false

        // An empty box has no name to click and nobody to move.
        if (_state.value.game.championIn(whose) == null) return false

        val waiting = _state.value.swapping

        _state.update {
            when (waiting) {
                null -> it.copy(swapping = whose)
                whose -> it.copy(swapping = null)
                else -> it.copy(
                    game = it.game.championsSwapped(waiting, whose),
                    swapping = null,
                )
            }
        }

        // A book is open on a place in the party rather than on a person, so
        // it is put away rather than left open on whoever moved into it.
        if (waiting != null && waiting != whose) {
            if (openBook?.whose == waiting || openBook?.whose == whose) closeTheBook()
            restingBooks = restingBooks.mapKeys { (slot, _) -> if (slot == waiting) whose else if (slot == whose) waiting else slot }
        }

        keepTheNameFlickering(_state.value.swapping != null)
        drawWords()
        return true
    }

    /**
     * The clock that flickers the name of whoever is waiting to be moved.
     *
     * It is the only thing on the panel that moves without the party doing
     * anything, so it needs a clock of its own — and must not have one when
     * nobody is waiting, or the panel is redrawn for ever.
     */
    private fun keepTheNameFlickering(anyWaiting: Boolean) {
        if (anyWaiting == (flickeringName?.isActive == true)) return

        flickeringName?.cancel()
        flickeringName = if (!anyWaiting) {
            null
        } else {
            viewModelScope.launch {
                while (_state.value.swapping != null) {
                    tick(SWAP_FLICKER)
                    _state.update { it.copy(swapShowing = !it.swapShowing) }
                    drawWords()
                }
            }
        }
    }

    /**
     * The other click, which uses what a slot holds where it lies instead of
     * taking it out.
     *
     * Reading and striking are the uses there are so far. Everything else a
     * thing can be — drunk, aimed, eaten — is left alone rather than answered
     * with the line about using a thing wrongly, which would say the wrong
     * thing about a potion that simply is not modelled yet.
     */
    private fun onUsedWhatIsAt(x: Int, y: Int) {
        val sheet = sheetOnShow

        if (sheet == null && swappedAt(x, y)) return

        val used = when {
            sheet == null -> handAt(x, y)?.let { it.champion to it.holds }
            sheet.page == CharacterSheet.Page.BELONGINGS ->
                inventorySlotAt(x, y)?.let { sheet.slot to it }

            else -> null
        } ?: return

        val (whose, slot) = used
        val world = _state.value.game
        val champion = world.championIn(whose) ?: return
        val held = world.item(champion.holding(slot.slot))

        // What this hand does with what it holds, which is one thing. Without
        // an item table nothing is known about anything, and a hand swings.
        val doing = itemTypes?.whatAHandDoesWith(held, game.spells) ?: HandUse.Swing

        // A thing read is a thing read and nothing else: the page goes up and
        // the wall in front is left alone. Asking the wall's triggers here runs
        // a script that ends by clearing the box — which closes the page the
        // instant it opened, every time but the first, when reading the text
        // file for the first time is slow enough to win the race.
        if (doing is HandUse.Read) {
            viewModelScope.launch {
                when (val parchment = doing.what) {
                    is OnAParchment.Writing -> read(parchment.page)
                    is OnAParchment.Map -> lookAt(parchment)
                }
            }
            return
        }

        // Whether this champion is of a class that may use the thing at all,
        // which refuses the whole click: they are told, and nothing else
        // happens — no swing, no casting, and the wall in front is not offered
        // it either. A wand of lightning is a mage's, and a fighter waving one
        // should not set off what a wall would have answered.
        if (held != null && itemTypes?.isUsableBy(champion, held) == false) {
            say(ItemMessages.cannotUse(champion.name))
            drawWords()
            return
        }

        var said = false

        // And what kind of thing it is, for the two answers that are nothing
        // but something to say. A kind nothing here has been written for yet
        // says nothing, which is not the same as the game having a line about
        // it.
        val aboutTheKind = when (doing) {
            HandUse.WorksByBeingWorn -> ItemMessages.WORKS_BY_BEING_WORN
            HandUse.NotUsedThisWay -> ItemMessages.NOT_USED_THIS_WAY
            HandUse.NothingLeftInIt -> ItemMessages.NO_APPARENT_EFFECT
            else -> null
        }
        aboutTheKind?.let {
            say(it)
            said = true
        }

        // Nothing below is bound to draw — a swing that was refused does not,
        // and neither does a wall with nothing to say — so what has just been
        // written is put up here rather than left for the next thing that
        // happens to repaint.
        if (said) drawWords()

        // A horn is blown rather than swung, and blowing it is heard. What the
        // sound is for is the wall's business, asked for below like any other
        // thing taken to one — a puzzle listening for a horn wants the right
        // one, and the sound alone is all the horn itself does.
        // The one thing this hand does. Rations and potions are had out of the
        // pocket they are in, by whoever's pocket it is: that is the game's own
        // way of eating and drinking and wants nothing held, the plate being
        // for food carried and this for food put away.
        //
        // Only a swing is a swing, which is why the key that sets the whole
        // front rank going comes at [strike] from somewhere else.
        when (doing) {
            is HandUse.Blow -> {
                say(doing.horn.sounds)
                viewModelScope.launch { playTrack(doing.horn.heardAs) }
            }

            HandUse.Eat -> held?.let { eatFromSlot(whose, slot.slot, it) }
            HandUse.Drink -> held?.let { drink(whose, slot.slot, it) }

            HandUse.Swing -> if (slot.slot.isAHand) strike(whose, slot.slot)

            HandUse.Throw -> {
                if (slot.slot.isAHand) throwFrom(whose, slot.slot)
                return
            }

            HandUse.Shoot -> {
                if (slot.slot.isAHand) shootFrom(whose, slot.slot)
                return
            }

            is HandUse.Cast -> castSpell(whose, doing.spell, CastFrom.AScroll(slot.slot))

            HandUse.PushBack -> pushBackWhatIsAhead()

            // Opening a book is not taking anything to the wall ahead.
            is HandUse.OpenTheBook -> {
                if (slot.slot.isAHand) openTheBook(whose, slot.slot, doing.discipline)
                return
            }

            // A wand with nothing in it is waved and says so, which is all it
            // says: the line does not admit the thing is a wand, so waving one
            // tells the party nothing they could not have guessed.
            HandUse.NothingLeftInIt -> say(ItemMessages.NO_APPARENT_EFFECT)

            HandUse.NotWrittenYet -> held?.let {
                Diagnostics.notWrittenYet("using ${itemTypes?.kindOf(it) ?: "an item of type ${it.type}"} from a hand")
            }

            is HandUse.Read,
            HandUse.WorksByBeingWorn,
            HandUse.NotUsedThisWay -> Unit
        }

        // And whatever it was, the wall in front of the party is asked what it
        // makes of it. That is how a window is broken: not by pointing at it,
        // which reads the carving, but by taking something to it.
        usedOnTheWallAhead(whose, champion.holding(slot.slot))
    }

    /**
     * The wall the party face, asked what it makes of the thing just used.
     *
     * A weapon is only offered by the front rank — the two who can reach it —
     * which is a rule of the game and not a guess at one.
     */
    private fun usedOnTheWallAhead(whose: PartySlot, used: ItemIndex) {
        if (!game.spellRules.usingRunsTheSquareAhead) return
        val held = _state.value.game.item(used)
        val swung = held != null && itemTypes?.isSwungByHand(held) == true

        if (swung && !whose.inTheFrontRank) return

        val party = _state.value.game.party
        runTriggersAt(
            at = party.facing.oneStepFrom(party.position),
            event = ScriptEvent.ITEM_USED_ON_WALL,
            used = used,
        )
    }

    /**
     * Everybody who can reach swings at once, which no button in the game does.
     *
     * A fight is fought a hand at a time, and clicking four slots to see what
     * one round comes to is most of the time it takes to test one. This is the
     * bench's own key, and it stands in for those four clicks: each hand of
     * the front rank is asked to swing and then to take what it holds to
     * whatever is in front, which is the pair of questions one click asks.
     *
     * Each still refuses on its own terms — a hand still coming back to rest,
     * a shield, a champion who is down — so this adds a way in and no rules.
     * What it does not do is say the lines a click says about a thing that is
     * not used that way: those answer somebody who pointed at one slot, and
     * four of them at once would be noise rather than an answer.
     */
    private var handsThatLastWent = 0

    /** @return how many hands actually went. */
    private fun theFrontRankStrikes(): Int {
        var went = 0
        handsThatLastWent = 0
        _state.value.game.champions.indices
            .map(::PartySlot)
            .filter { it.inTheFrontRank }
            .forEach { whose ->
                repeat(CarrySlot.HANDS) { slot ->
                    val hand = CarrySlot(slot)

                    // Swinging at a thing and taking a thing to it are two
                    // different questions, and a barrel only answers the
                    // second: it is broken by what is brought to it rather
                    // than by being hit at. A click on a hand asks both, so a
                    // key standing in for those clicks asks both too.
                    //
                    // Only for a hand that actually went, though. A shield or
                    // an arm still coming back to rest took nothing to the
                    // wall, and asking on its behalf would run the wall's
                    // script once for every hand that did nothing.
                    if (strike(whose, hand)) {
                        went++
                        handsThatLastWent = went
                        _state.value.game.championIn(whose)?.let {
                            usedOnTheWallAhead(whose, it.holding(hand))
                        }
                    }
                }
            }
        return went
    }

    /**
     * [whose] swings what is in [hand] at whatever stands in front of the party.
     *
     * @return whether the arm actually went. A hand that was refused — still
     *   coming back to rest, holding something that is not swung, belonging to
     *   somebody who is down — did nothing, and a caller deciding what a swing
     *   leads on to wants to know that.
     */
    private fun strike(whose: PartySlot, hand: CarrySlot): Boolean {
        val inf = _state.value.inf ?: return false
        val types = itemTypes ?: return false

        val sublevel = inf.subLevels[_state.value.subLevel]
        val struck = Fighting(
            itemTypes = types,
            kinds = sublevel.monsters,
            level = levelNumber(inf.name),
            wallsThatGiveWay = sublevel.wallsThatGiveWay,
            rules = game.monsterRules,
            spellRules = game.spellRules,
        ).strike(_state.value.game, whose, hand)

        Logger.d(TAG) { "$whose swings with $hand: ${struck.blow}" }
        // None of these is a swing, so nothing is heard and nothing moves.
        if (struck.blow == Blow.StillRecovering ||
            struck.blow == Blow.Unable ||
            struck.blow == Blow.NotAWeapon
        ) {
            return false
        }

        val wasBefore = _state.value.game
        val before = wasBefore.champions
        _state.update { it.copy(game = struck.world) }
        if (struck.blow is Blow.Shattered) say(SpellMessages.CRUMBLES_TO_DUST)
        announceAnyLevelGained(before, struck.world.champions)
        sayWhatGaveThemAway(wasBefore)
        Logger.d(TAG) { "Roused: ${struck.world.monsters.filter { m -> m.provoked }.map { m -> m.index }}" }

        // The blow is heard whether or not it lands. What a landed one looks
        // like, and what a monster sounds like, are still to come.
        viewModelScope.launch { playTrack(SWING) }
        renderViewPort()
        keepHandsRecovering()
        letTheDamageFade()
        letTheFlashFade()
        keepTheFightGoing()
        viewModelScope.launch { showAnyChangeOwed() }
        return true
    }

    /**
     * Plays the scene a creature that came back from a killing blow is owed,
     * and puts the fight back on afterwards.
     *
     * The blow has already been struck and the thing already changed when this
     * runs: the scene is what the party are shown about it, not what decides
     * it. Nothing is owed on almost every blow ever struck, so this is a read
     * of one flag and out again.
     */
    private suspend fun showAnyChangeOwed() {
        if (_state.value.game.theEndingIsOwed) return

        val changed = _state.value.game.anythingChanging ?: return

        Logger.i(TAG) { "m${changed.index.value} came back as kind ${changed.type.value}" }
        _state.update { it.copy(game = it.game.theChangeShown()) }

        play(CutScene.WHAT_THE_LAST_ONE_TURNS_INTO)
        renderViewPort()
        keepTheFightGoing()
    }

    /**
     * The clock the fight runs on.
     *
     * Three things are wound by it and they are deliberately separate: the
     * party's own step, the frames of a monster's swing, and the turn that
     * starts one. A monster's turn comes round as often as its level times
     * its group, whatever the party do — stepping does not hurry it and
     * being hit does not delay it, so a party who dance well are not slowing
     * anything down, only standing somewhere else when the blow falls.
     */
    private fun keepTheFightGoing() {
        if (fighting?.isActive == true || theGameIsOver) return

        // Nothing to keep going. This is asked after every draw, so starting a
        // clock that would find nothing to do and stop again is a clock per
        // frame — and a line in the log saying a fight nobody was in is over.
        if (!stillFighting()) return

        fighting = viewModelScope.launch {
            // A monster roused this instant has its whole turn ahead of it,
            // not the tail of one it never took.
            // The four groups start spread across a turn rather than together,
            // which is what stops a pair of monsters moving as one body.
            val untilTheirTurn = WHEN_EACH_GROUP_STARTS.toIntArray()
            var untilTheNextFrame = A_SWING_FRAME.value

            // Ticks since this fight started, so the log reads as a rhythm
            // rather than as a pile of unrelated lines. The party stamp their
            // own steps with it, which is the comparison worth having.
            tickNow = 0
            lastTurnLine.clear()

            // The party's own step winds this clock too, so most of the time it
            // runs there is no fight at all. Only one that had something in it
            // is worth saying is over.
            var anybodyFought = false

            while (stillFighting()) {
                anybodyFought = anybodyFought || _state.value.game.monsters.any { it.provoked }
                tick(GameState.CLOCK_STEP)
                if (theWorldStandsStill()) continue

                // The held action takes this tick to itself: a camp it opens
                // must find the floor between swings, not under a new one.
                // A swing or a step still finishing only delays it; anything
                // else in the way now is in the way for good.
                heldForTheSwing?.let { held ->
                    val why = turnedAway(held)
                    if (why != BEING_SWUNG_AT && why != STEP_STILL_RUNNING) {
                        heldForTheSwing = null
                        if (why == null) {
                            onEvent(held)
                            continue
                        }
                    }
                }

                tickNow += GameState.CLOCK_STEP.value
                untilTheNextFrame -= GameState.CLOCK_STEP.value

                // A script hands back its own copy of the world when it ends,
                // which would undo a turning made while it waits.
                if (!playing.running) turnTheUndeadUnbidden()

                floorClocks.nowKeeping(timersHere())

                val cameRound = floorClocks.stepped(
                    by = GameState.CLOCK_STEP,
                    // a script owns the screen while it runs, and a waking
                    // that talked over it would take down what it had up
                    held = playing.running,
                )

                val aFrame = untilTheNextFrame <= 0
                if (aFrame) untilTheNextFrame = A_SWING_FRAME.value

                // A blow coming down at the party holds the rest of the floor
                // still: their turns wait rather than being lost, so nothing
                // else swings until this one lands. The swing above still runs.
                // A script hands back its own copy of the world when it ends,
                // so a blow landed while it waits would be undone.
                val theirTurn = if (_state.value.game.pinnedByASwing || playing.running) {
                    emptyList()
                } else {
                    untilTheirTurn.indices.filter { group ->
                        untilTheirTurn[group] -= GameState.CLOCK_STEP.value
                        (untilTheirTurn[group] <= 0).also {
                            if (it) untilTheirTurn[group] = groupTurns().of(group).value
                        }
                    }
                }

                // Everything the clock does to the world happens in one go.
                // Read it, change it and write it back separately and whatever
                // a swing landing in between did is thrown away.
                stepStillRunning = (stepStillRunning - GameState.CLOCK_STEP.value)
                    .coerceAtLeast(0)

                // The venom works on its own clock, not the monsters': it goes
                // on biting long after whatever bit them is dead, and it is
                // why this clock keeps running with nothing else left to do.
                untilPoisonBites -= GameState.CLOCK_STEP.value
                val poisonBites = untilPoisonBites <= 0
                if (poisonBites) untilPoisonBites = POISON_BITES.value

                var landed = emptyList<MonstersTurn.Struck>()
                var left = emptyList<MonstersTurn.Left>()
                var freed = emptyList<PartySlot>()
                var bitten = emptyList<PartySlot>()
                var ruined = emptyList<MonstersTurn.Ruined>()
                var swungAndMissed = emptyList<MonsterSlot>()
                var roused = emptyList<MonsterInstance>()
                var walked = emptyList<MonsterInstance>()

                /** Where each of [walked] was standing before it took its step. */
                var cameFrom = emptyMap<MonsterSlot, Location>()
                var took = emptyList<String>()
                var loosed = emptyList<Projectile>()
                var moved = false
                var flewOnto = emptyList<Location>()
                var struckWalls = emptyList<Flight.StruckWall>()
                var settled = emptyList<Location>()
                var struckInFlight = emptyList<Flight.Hurt>()
                var stoodBefore = emptyList<Champion>()
                var spellsLeft = emptyList<WhereASpellLands.Left>()
                var spellsLanded = emptyList<Flight.Landing>()
                var blasted = emptyList<TakingAShot.Unflown>()

                // Settled before the world is touched: an update that loses a
                // race runs its block again, and the way round a corner would
                // otherwise flip a second time on the retry.
                val walking = if (theirTurn.isEmpty()) null else walking()
                val wayRound = if (theirTurn.isEmpty()) {
                    MonsterPathing.WayRound.RIGHT_FIRST
                } else {
                    wayRound()
                }

                _state.update { state ->
                    // an update can be run again, and a blast it threw away is no blast
                    blasted = emptyList()
                    var world = state.game
                    stoodBefore = state.game.champions

                    if (aFrame) {
                        world = world.swingsCarriedOn()

                        val landing = world.landingThisFrame

                        if (landing.isNotEmpty()) {
                            val taken = monstersTurn().landed(world, landing)
                            landed = taken.struck
                            ruined = taken.ruined
                            swungAndMissed = taken.missed
                            left = taken.left
                            world = taken.world
                        }
                    }

                    if (theirTurn.isNotEmpty()) {
                        val already = world.monsters.filter { it.striking != null }.map { it.index }
                        val stood = world.monsters.associate { it.index to it.location }
                        val was = world.monsters.associateBy { it.index }

                        // A shot is only ever added to the end of what is in
                        // the air, and nothing takes anything out of it until
                        // the flight below. So whatever is past this mark when
                        // the turns are done was loosed on this tick.
                        val flyingAlready = world.inFlight.size

                        theirTurn.forEach { group ->
                            val turned = monstersTurn().begun(
                                world = world,
                                walking = walking,
                                wayRound = wayRound,
                                group = group,
                            )

                            world = turned.world
                            blasted = blasted + turned.blasted
                        }

                        roused = world.monsters.filter {
                            it.striking != null && it.index !in already
                        }
                        walked = world.monsters.filter {
                            stood[it.index]?.let { at -> at != it.location } == true
                        }
                        cameFrom = stood

                        loosed = world.inFlight.drop(flyingAlready)

                        took = world.monsters
                            .filter { it.turnGroup in theirTurn && it.provoked }
                            .mapNotNull { now ->
                                was[now.index]?.let { before ->
                                    whatItDidWithItsTurn(tickNow, before, now, world.party)
                                }
                            } + loosed.map { whatWasLoosed(tickNow, it) }
                    }

                    // What the venom takes, it takes from everyone it has hold
                    // of at once, and takes the same from each: a flat five,
                    // rolled for by nobody and saved against by nobody.
                    if (poisonBites) {
                        bitten = world.bittenByVenom
                        bitten.forEach { world = world.championHurt(it, POISON_TAKES) }
                    }

                    // And whatever has hold of somebody loosens by a tick.
                    world.gripsStepped().let { (loosened, letGo) ->
                        world = loosened
                        freed = letGo
                    }

                    // Whatever is in the air crosses one more square. What it
                    // flew onto is kept rather than acted on: each of those
                    // squares has its script to run, and running one is not
                    // something to do while holding the world still.
                    state.inf?.subLevels?.getOrNull(state.subLevel)?.let { here ->
                        val flown = Flight(
                            sublevel = here,
                            level = levelNumber(state.inf.name),
                            itemTypes = itemTypes,
                            kinds = here.monsters,
                            landing = WhereASpellLands(level = levelNumber(state.inf.name)),
                            rules = game.monsterRules,
                            spellRules = game.spellRules,
                        ).onward(world)

                        world = flown.world
                        spellsLeft = flown.left
                        spellsLanded = flown.landed
                        flewOnto = flown.flewOnto
                        struckWalls = flown.struckWalls
                        struckInFlight = flown.hurt
                        settled = flown.settled
                    }


                    moved = world.somethingMoved(state.game)
                    state.copy(game = world)
                }

                landed.forEach {
                    Logger.d(TAG) { "$tickNow  m${it.monster} lands on ${it.at} for ${it.damage}" }
                }

                // A spell is heard being cast, and the sound belongs to the
                // spell rather than to whatever cast it — the same four rays
                // out of a beholder are one sound as well as one picture.
                loosed.mapNotNull { it.spell?.heardAs }.forEach { playTrack(it) }

                // A blow that landed puts a number on a portrait, and the
                // clock that takes it off again is not this one: this one
                // stops with the fight, and a splat left when it did would
                // stay on the face until something else started it.
                if (landed.isNotEmpty() || bitten.isNotEmpty() || struckInFlight.isNotEmpty()) {
                    letTheDamageFade()
                }

                heardTakingIt(stoodBefore, _state.value.game.champions)

                if (theyAreLost()) return@launch

                // A monster lit by anything at all has to be put out again,
                // and a hand is not the only thing that lights one: something
                // thrown does, and nothing else here was taking it off.
                //
                // Only where one has just been lit. This starts a wait and
                // throws away the wait before it, so asking every turn of the
                // clock would put the moment off for as long as the clock ran
                // — and a monster roused by the blow is what keeps it running.
                if (struckInFlight.isNotEmpty()) letTheFlashFade()
                ruined.forEach { sayWhatWasRuined(it) }

                // A spell can be what kills the thing that does not die, so
                // the scene is owed from here as much as from a hand's swing.
                showAnyChangeOwed()

                // A square something has just flown over gets its say. This is
                // how a trap reaches further than it stands: the bolt is what
                // travels, and each square it crosses is asked what it makes
                // of that.
                flewOnto.forEach { where ->
                    Logger.d(TAG) { "$tickNow  something flew onto $where" }
                    runTriggersAt(where, ScriptEvent.SOMETHING_FLEW_IN)
                }

                // And the wall it stopped against. A wall is worked by a thing
                // that hits it exactly as by a hand laid on it, and whether it
                // may be worked that way at all is the square's own business:
                // one that does not answer to something flying in is simply
                // something a thrown thing bounces off. That is the whole of
                // how a button out of arm's reach is pressed.
                struckWalls.forEach { struck ->
                    Logger.d(TAG) { "$tickNow  something struck ${struck.at} ${struck.side}" }
                    runTriggersAt(struck.at, ScriptEvent.SOMETHING_FLEW_IN)
                }

                // A thing that has come down has been put down, and the square
                // it lies on is told so in those words. Anything a hand could
                // set on a plate can therefore be thrown onto one instead.
                settled.forEach { where ->
                    Logger.d(TAG) { "$tickNow  something landed on $where" }
                    viewModelScope.launch { playTrack(SOMETHING_LANDED) }
                    runTriggersAt(where, ScriptEvent.ITEM_PUT_DOWN)
                }

                // And a square the floor keeps coming back to gets its say,
                // whether or not anybody is near it. This is the only thing a
                // level does on its own.
                cameRound.forEach { where ->
                    runTriggersAt(
                        at = where,
                        event = ScriptEvent.THE_CLOCK_CAME_ROUND,
                        byItself = true,
                    )
                }

                if (_state.value.game.bursting.isNotEmpty()) letTheBurstsBurn()

                struckInFlight.forEach { hit ->
                    Logger.d(TAG) { "$tickNow  in flight: $hit" }
                }

                // What a blow left is said once, when it takes hold. Only the
                // venom is said again after that: what it costs is said every
                // time it costs anything, which is the only sign the player
                // gets that it is still working.
                left.forEach { what ->
                    sayOf(what.whose) { ChampionMessages.nowIs(it, what.what.calledIt) }
                }
                spellsLeft.forEach { what ->
                    sayOf(what.whose) { ChampionMessages.nowIs(it, what.what.calledIt) }
                }

                // Said once for the party and then once for each of them it
                // caught, because the second half is the part that matters:
                // a blast everybody shrugs off is only a noise.
                blasted.forEach { blast ->
                    // Heard alongside whatever else the tick is making, and
                    // not launched off on its own. It is the only warning a
                    // blast gives — nothing crosses the room and nothing is
                    // drawn — so a second monster winding up later in the same
                    // tick must not take the voice from it.
                    when (blast) {
                        is TakingAShot.Unflown.MindBlast -> {
                            playTrack(MIND_BLAST, alongside = true)
                            say(SpellMessages.A_MIND_BLAST)

                            blast.held.forEach { whose ->
                                sayOf(whose) {
                                    ChampionMessages.nowIs(it, WhatABlowLeaves.PARALYSIS.calledIt)
                                }
                            }
                        }

                        is TakingAShot.Unflown.EveryoneWounded -> {
                            playTrack(EVERYONE_WOUNDED, alongside = true)
                            blast.hurt.forEach { whose -> sayOf(whose, SpellMessages::hitByCauseSeriousWounds) }
                        }
                    }
                }
                spellsLanded.forEach { landing ->
                    Logger.d(TAG) {
                        "$tickNow  ${landing.spell.name} LANDS" +
                            "\thurt ${landing.hurt.map { it.index }}" +
                            "\tleft ${landing.left.map { "${it.whose.index}:${it.what}" }}"
                    }
                    sayWhatTheSpellDid(landing)
                }
                bitten.forEach { whose -> sayOf(whose, ChampionMessages::feelsThePoison) }
                freed.forEach { whose -> sayOf(whose, ChampionMessages::isNoLongerParalysed) }
                swungAndMissed.forEach { slot -> Logger.d(TAG) { "$tickNow  m${slot.value} misses" } }
                took.forEach { line -> Logger.d(TAG) { line } }

                roused.forEach { monster ->
                    monsterSound(monster)?.let { playTrack(it, asFarOffAs(monster)) }
                }

                // There is one voice, and a new sound takes it from whatever
                // had it. So a swing keeps it: an attack holds the world for
                // its length and nothing is heard over it, and without this a
                // monster stepping somewhere in the dark silences the one in
                // front winding up. One pair of feet at a
                // time, too, for the same reason.
                if (roused.isEmpty()) {
                    walked.minByOrNull { squaresOff(it) }?.let { monster ->
                        movingSound(monster)?.let { playTrack(it, asFarOffAs(monster)) }
                    }
                }

                // And the two squares each of them crossed between get their
                // say, the one left before the one arrived on. A monster's
                // weight is the party's weight as far as the floor is
                // concerned, so this is what lets something wandering hold a
                // plate down that nobody is standing on.
                walked.forEach { monster ->
                    cameFrom[monster.index]?.let { from ->
                        Logger.d(TAG) { "$tickNow  m${monster.index.value} left $from" }
                        runTriggersAt(from, ScriptEvent.A_MONSTER_LEFT)
                    }
                    Logger.d(TAG) { "$tickNow  m${monster.index.value} arrived ${monster.location}" }
                    runTriggersAt(monster.location, ScriptEvent.A_MONSTER_ARRIVED)
                }

                if (moved) drawViewPort()
            }

            // a menu or a box stopped the clock, and what was held is not
            // what anybody means once it is taken down again
            heldForTheSwing = null
            if (anybodyFought) Logger.d(TAG) { "The fight is over" }
        }
    }

    /**
     * One line for one monster's turn, for reading the rhythm of a fight off
     * the log rather than off the tables.
     *
     * Everything needed to see why it chose what it chose is on the line:
     * where it was and where it went, which way it looks, which corner it
     * stands on, where the party are, and whether its arm reaches them from
     * there. A turn where it does nothing is a line too — that is the half of
     * the rhythm nothing else shows.
     *
     * The same line twice running is not, though. Something roused that
     * cannot reach the party and has not been let walk waits for ever, and
     * saying so once a turn until the party do something buries the fight it
     * was written to show. So a line is kept back while it would repeat, and
     * the next one that differs is printed.
     */
    private fun whatItDidWithItsTurn(
        tick: Int,
        before: MonsterInstance,
        after: MonsterInstance,
        party: PartyState,
    ): String? {
        val did = when {
            after.striking != null && before.striking == null -> "SWINGS"
            before.location != after.location -> "steps "
            before.direction != after.direction -> "turns "
            before.place != after.place -> "shifts"
            else -> "waits "
        }

        fun <T> both(was: T, now: T) = if (was == now) "$now" else "$was->$now"

        val line = "m${after.index} $did" +
            "\t${both("${before.x}x${before.y}", "${after.x}x${after.y}")}" +
            "\t${both(before.direction, after.direction)}" +
            "\t${both(before.place, after.place)}" +
            "\tparty ${party.position.x}x${party.position.y} ${party.facing}" +
            "\treach=${kindOf(after)?.let { after.canReach(party, it.size, game.monsterRules) }}" +
            " ready=${after.readyToStrike}"

        if (lastTurnLine[after.index] == line) return null
        lastTurnLine[after.index] = line

        return "$tick\t$line"
    }

    /**
     * The line for something a monster has just loosed.
     *
     * Named rather than described, because which of the fourteen it was is the
     * one thing the screen will not tell you: four of them are the same
     * picture and the same sound, so a beholder's ray is only ever identified
     * here.
     */
    private fun whatWasLoosed(tick: Int, flying: Projectile): String {
        val who = (flying.thrownBy as? Projectile.Thrower.AMonster)?.slot

        return "$tick\tm$who SHOOTS" +
            "\t${flying.spell?.name ?: flying.what?.let { "thrown item $it" } ?: "?"}" +
            "\t${flying.at.x}x${flying.at.y} ${flying.place} ${flying.going}" +
            "\treach=${flying.squaresLeft} heard=${flying.spell?.heardAs?.value}"
    }

    /** The clocks the sublevel the party are standing in keeps. */
    private fun groupTurns(): GroupTurns = groupTurnsKept

    /** A level that names no group delays keeps the ones the last level named. */
    private var groupTurnsKept = GroupTurns()

    private fun timersHere(): List<ScriptTimer> =
        _state.value.inf?.subLevels?.getOrNull(_state.value.subLevel)?.scriptTimers.orEmpty()

    /**
     * Whether anything is still going that the clock has to keep winding.
     *
     * Once monsters walk it never stops while any of them is awake, because
     * noticing the party is itself something a turn does — a clock that waited
     * for a fight would be waiting for the thing it is supposed to start.
     */
    private fun stillFighting(): Boolean {
        if (theWorldStandsStill()) return false

        val monsters = _state.value.game.monsters

        // A floor with a clock of its own never finishes: its squares go on
        // being woken with nobody near them, which is what a floor that does
        // something by itself is.
        if (timersHere().isNotEmpty()) return true

        // Poison outlasts whatever gave it: this clock is the only thing that
        // winds it, so it has to keep running for a party standing perfectly
        // still in an empty corridor with somebody quietly dying on it.
        if (_state.value.game.poisoned.isNotEmpty()) return true

        // And so does whatever has hold of somebody, for the same reason and
        // more urgently: nothing else lets go of a paralysed champion, so a
        // clock stopped over one leaves them held for the rest of the game.
        if (_state.value.game.holding.isNotEmpty()) return true

        // And a thing in the air has to come down, whether or not anybody is
        // fighting over it — and a burst has to finish burning.
        if (_state.value.game.inFlight.isNotEmpty()) return true
        if (_state.value.game.bursting.isNotEmpty()) return true

        // Stone is out of it, roused or not: a monster turned mid-fight would
        // otherwise keep the clock turning for something that will never act.
        val active = monsters.filterNot { it.stone }
        if (active.any { it.provoked } || stepStillRunning > 0) return true

        return debugging.monstersMayWalk.value && active.any { !it.standingBy }
    }

    /**
     * Whether nothing in the dungeon may happen at all just now.
     *
     * Asked again after each beat's wait as well as before it: something put
     * up during the wait stops the beat that wait was for.
     */
    private fun theWorldStandsStill(): Boolean {
        // Camp stops the world. Nothing takes a turn, nothing in the air comes
        // down, no venom bites and no floor keeps its own time, because a
        // party reading a menu are not standing in the corridor to be shot at.
        // The hours a rest passes are counted by the rest itself and are the
        // only time that goes by in here.
        if (_state.value.menu != null) return true

        // And so does anything read in a box, which is the same rule: a
        // conversation is not a moment the party stand in a corridor being
        // shot at. The game holds its dungeon still for as long as a box is
        // up and starts winding it again on the click that takes the box
        // down, so a speech cannot be interrupted by a blow and nothing gets
        // a free turn out of a party who stopped to read.
        //
        // A box rather than a script, because most scripts put nothing up: one
        // that only opens a door or moves a wall is over in an instant and has
        // no business stopping anybody.
        if (_state.value.dialog != null) return true

        // A scene is played over the view rather than in it, and holds
        // everything for the same reason.
        if (aSceneIsPlaying) return true

        // Sparks too, and a cone of cold's swirl, until the spell under them
        // has landed: a push the monster could step back out of before it
        // came would be no push. The last frame starts the clock again, and
        // its first beat comes after the spell is done.
        return aSpellIsShowing()
    }

    private fun aSpellIsShowing(): Boolean {
        val game = _state.value.game
        return game.sparkling != null || game.sparklingOverTheParty != null || game.vortex != null
    }

    /**
     * The line for a thing a monster's blow destroyed.
     *
     * Read after the world has lost it: a slot is emptied rather than the
     * thing itself unmade, so it is still there to be named.
     */
    private fun sayWhatWasRuined(lost: MonstersTurn.Ruined) {
        val world = _state.value.game
        val item = world.item(lost.what) ?: return
        val whose = world.championIn(lost.whose) ?: return
        val called = itemNamed(item) ?: return

        say(ItemMessages.ruined(whose.name, whose.sex, called))
    }

    private fun monstersTurn() = MonstersTurn(
        kinds = _state.value.inf?.subLevels?.getOrNull(_state.value.subLevel)?.monsters.orEmpty(),
        itemTypes = itemTypes,
        stepping = stepping(),
        shooting = shooting(),
        rules = game.monsterRules,
    )

    /** Whether a monster looses anything at the party, and what. */
    private fun shooting(): TakingAShot? {
        val inf = _state.value.inf ?: return null
        val sublevel = inf.subLevels.getOrNull(_state.value.subLevel) ?: return null
        return TakingAShot(
            sublevel,
            levelNumber(inf.name),
            sublevel.monsters,
            rules = game.monsterRules,
            flights = game.spells.flights,
        )
    }

    /** How a monster shifts its feet on its own square, rooted or not. */
    private fun stepping(): MonsterStepping? {
        val inf = _state.value.inf ?: return null
        val sublevel = inf.subLevels.getOrNull(_state.value.subLevel) ?: return null
        return MonsterStepping(levelNumber(inf.name), sublevel, sublevel.monsters, game.monsterRules)
    }

    /**
     * How to walk across the floor, or null while monsters are rooted where
     * they were placed.
     */
    private fun walking(): MonsterPathing? {
        if (!debugging.monstersMayWalk.value) return null

        val inf = _state.value.inf ?: return null
        val sublevel = inf.subLevels.getOrNull(_state.value.subLevel) ?: return null
        val kinds = sublevel.monsters

        return MonsterPathing(
            stepping = MonsterStepping(levelNumber(inf.name), sublevel, kinds, game.monsterRules),
            kinds = kinds,
            rules = game.monsterRules,
        )
    }

    /**
     * Which way monsters go round things this turn.
     *
     * It flips every so often so that two given the same problem do not solve
     * it the same way for ever. The count is here rather than in the world
     * because a script writing the world back would undo it.
     */
    private fun wayRound(): MonsterPathing.WayRound {
        if (++stepsTaken > STEPS_BEFORE_SWAPPING) {
            stepsTaken = 0
            goingRight = !goingRight
        }

        return if (goingRight) {
            MonsterPathing.WayRound.RIGHT_FIRST
        } else {
            MonsterPathing.WayRound.LEFT_FIRST
        }
    }

    /** How far off a monster is, as the game measures what can be heard. */
    private fun squaresOff(monster: MonsterInstance) =
        monster.location.blocksFrom(_state.value.game.party.position)

    /** And so how loud it is here, or silent for something too far off. */
    private fun asFarOffAs(monster: MonsterInstance) = Volume.asFarOffAs(squaresOff(monster))

    /** What a monster sounds like swinging. */
    private fun monsterSound(monster: MonsterInstance): TrackIndex? =
        kindOf(monster)?.sound1?.takeIf { it > 0 }?.let(::TrackIndex)

    /** And what it sounds like taking a step, which is its other sound. */
    private fun movingSound(monster: MonsterInstance): TrackIndex? =
        kindOf(monster)?.sound2?.takeIf { it > 0 }?.let(::TrackIndex)

    private fun kindOf(monster: MonsterInstance) =
        _state.value.inf?.subLevels?.getOrNull(_state.value.subLevel)?.monsters
            ?.firstOrNull { it.id == monster.type.value }

    /**
     * Takes the silhouette off whatever was struck, a moment after it was.
     *
     * The flash is not an animation with steps to it — the shape is drawn in
     * one colour and then drawn properly again — so this is one wait and one
     * redraw rather than a clock.
     */
    private fun letTheFlashFade() {
        if (!_state.value.game.anythingFlashing) return

        fading?.cancel()
        fading = viewModelScope.launch {
            tick(FLASH)
            _state.update { it.copy(game = it.game.flashesFaded()) }
            renderViewPort()
        }
    }

    /**
     * Scatters a casting's sparks, and does not come back until they have gone
     * out.
     *
     * Waiting is the point. A casting is one beat — heard, seen, and only then
     * answered — and the square is asked what it makes of the spell after this
     * returns. Asking it while the sparks are still going lets its answer talk
     * over them: one effect sounds at a time, so a square that answers with a
     * sound cuts the spell's own off in its first frame.
     */
    private suspend fun showTheSparksOverTheParty(over: PartySlot? = null) {
        _state.update { it.copy(game = it.game.sparksOverThePartyBegun(over)) }

        while (_state.value.game.sparklingOverTheParty != null) {
            tick(SparksOverTheParty.A_FRAME)

            _state.update { it.copy(game = it.game.sparksOverThePartyStepped()) }
            drawViewPort()
        }
    }

    /**
     * A wound laid on the creature ahead, or loosed at one up to two squares
     * off — see [Wounds]. What is wounded is roused by it, so the fight is
     * kept going.
     */
    private fun woundWhatIsAhead(whose: PartySlot, wounding: Wounding) {
        val inf = _state.value.inf ?: return
        val level = levelNumber(inf.name)
        val sublevel = inf.subLevels.getOrNull(_state.value.subLevel) ?: return
        val wounds = Wounds(kinds = sublevel.monsters, level = level, rules = game.monsterRules)
        val world = _state.value.game

        val dealt = if (wounding == Wounding.Slays) {
            wounds.slainBy(world, whose, withinReach(sublevel, level))
        } else {
            wounds.touchBy(world, whose, wounding)
        }

        val said = when (dealt.came) {
            Wounds.CameTo.NOT_IN_THE_FRONT_RANK -> SpellMessages::mustBeInTheFront
            Wounds.CameTo.NOTHING_THERE -> SpellMessages::missedTheMonster.takeIf { wounding != Wounding.Slays }
            Wounds.CameTo.CAME_TO_NOTHING, Wounds.CameTo.LANDED -> null
        }
        if (said != null) {
            sayOf(whose) { said(it) }
            viewModelScope.launch { playTrack(WARNING) }
            drawWords()
            return
        }

        _state.update { it.copy(game = dealt.world) }
        renderViewPort()
        letTheFlashFade()
        keepTheFightGoing()
    }

    /** A disintegrate: the square ahead unmade — see [Disintegration]. */
    private fun unmakeTheSquareAhead() {
        val inf = _state.value.inf ?: return
        val level = levelNumber(inf.name)
        val sublevel = inf.subLevels.getOrNull(_state.value.subLevel) ?: return
        val ahead = theSquareAhead()

        val reachable = withinReach(sublevel, level)(ahead)

        val unmade = Disintegration(
            kinds = sublevel.monsters,
            itemTypes = itemTypes,
            monsterRules = game.monsterRules,
        ).castAheadOf(_state.value.game, level, reachable)

        _state.update { it.copy(game = unmade.world) }
        renderViewPort()
    }

    /**
     * The creature on the square ahead nearest [whose] turned to stone, or
     * the caster told there is none. One that escapes says nothing: the
     * party see a monster still moving, which is the answer.
     */
    private fun turnTheNearestAheadToStone(whose: PartySlot) {
        val sublevel = _state.value.inf?.subLevels?.getOrNull(_state.value.subLevel) ?: return

        val cast = FleshToStone(kinds = sublevel.monsters).castBy(_state.value.game, whose)

        if (cast.came == FleshToStone.CameTo.NOTHING_IN_REACH) {
            say(SpellMessages.NO_MONSTER_WITHIN_REACH)
            viewModelScope.launch { playTrack(WARNING) }
            drawWords()
            return
        }

        _state.update { it.copy(game = cast.world) }
        renderViewPort()
    }

    /** A power word: nothing is said either way, whether or not anything was there. */
    private fun speakTheNearestToStone(whose: PartySlot) {
        val inf = _state.value.inf ?: return
        val level = levelNumber(inf.name)
        val sublevel = inf.subLevels.getOrNull(_state.value.subLevel) ?: return

        val cast = FleshToStone(kinds = sublevel.monsters)
            .spokenBy(_state.value.game, whose, withinReach(sublevel, level))

        _state.update { it.copy(game = cast.world) }
        renderViewPort()
    }

    /** A spell of this game's list, by what it is called, its menu name, or its constant. */
    private fun spellCalled(name: String): Spell? = Spell.entries.filter { game.spells.indexOf(it) != null }.firstOrNull {
        it.calledIt.equals(name, ignoreCase = true) ||
            game.spells.menuNameOf(it).equals(name, ignoreCase = true) ||
            it.name.equals(name.replace(' ', '_'), ignoreCase = true)
    }

    /** Reach is the party's own: what they could not walk onto, a spell cannot pick a creature off. */
    private fun withinReach(sublevel: SubLevel, level: Int): (Location) -> Boolean {
        val world = _state.value.game
        val facingBack = world.party.facing.wallSideFacingBack
        return { at -> sublevel.canBeWalkedOnto(world.wall(level, at, facingBack)) }
    }

    /**
     * The hand the spell was not read from, charged. It was found free before
     * anything was spent, so this only fails for a charge already running.
     */
    private suspend fun chargeTheOtherHand(whose: PartySlot, readFrom: CarrySlot, spell: Spell, casterLevel: Int) {
        val other = CarrySlot.BOTH_HANDS.first { it != readFrom }
        val charged = _state.value.game.handCharged(whose, other, spell, casterLevel)
            ?: return

        _state.update { it.copy(game = charged) }
        drawViewPort()
        keepTheSpellsRunning()
    }

    /**
     * Everything on the square ahead frightened off. What is frightened is
     * roused by it, so the fight is kept going for it to run away in.
     */
    private fun frightenWhatIsAhead() {
        val sublevel = _state.value.inf?.subLevels?.getOrNull(_state.value.subLevel) ?: return

        _state.update { it.copy(game = Frightening(kinds = sublevel.monsters, rules = game.spellRules).castAt(it.game)) }
        renderViewPort()
        keepTheFightGoing()
    }

    private fun turnTheUndeadAhead(casterLevel: Int) {
        val inf = _state.value.inf ?: return
        val sublevel = inf.subLevels.getOrNull(_state.value.subLevel) ?: return

        val cast = TurningUndead(kinds = sublevel.monsters, level = levelNumber(inf.name), monsterRules = game.monsterRules)
            .castAt(_state.value.game, casterLevel)

        _state.update { it.copy(game = cast.world) }
        if (!cast.reachedAny) return

        viewModelScope.launch { playTrack(UNDEAD_TURNED) }
        renderViewPort()
        keepTheFightGoing()
    }

    /** A held holy symbol turning what is ahead by itself, on the floors where it does. */
    private fun turnTheUndeadUnbidden() {
        val inf = _state.value.inf ?: return
        val sublevel = inf.subLevels.getOrNull(_state.value.subLevel) ?: return
        val types = itemTypes ?: return

        val came = TurningUndead(kinds = sublevel.monsters, level = levelNumber(inf.name), monsterRules = game.monsterRules)
            .unbidden(_state.value.game, game.spellRules, types) ?: return

        _state.update { it.copy(game = came.cast.world) }
        if (!came.cast.reachedAny) return

        sayOf(came.by) { SpellMessages.turnsUndead(it) }
        viewModelScope.launch { playTrack(UNDEAD_TURNED) }
        viewModelScope.launch { showTheSparks() }
        renderViewPort()
    }

    /** The square the party are looking at, which is the only one aimed at. */
    private fun theSquareAhead(): Location =
        _state.value.game.party.facing.oneStepFrom(_state.value.game.party.position)

    private fun theSquareAheadCouldBeShutOff(): Boolean {
        val inf = _state.value.inf ?: return false
        return _state.value.game.couldHoldAWallOfForce(levelNumber(inf.name), theSquareAhead())
    }

    /**
     * A wall of force raised on the square ahead, and kept running until it
     * goes again.
     *
     * Whether it can stand there at all was asked before the scroll was
     * spent, so by here it can — but it is asked again rather than assumed,
     * because between the two a creature may have stepped onto the square.
     */
    private fun shutOffTheSquareAhead(casterLevel: Int) {
        val inf = _state.value.inf ?: return
        val raised = _state.value.game
            .wallOfForceRaised(levelNumber(inf.name), theSquareAhead(), casterLevel)
            ?: return

        _state.update { it.copy(game = raised) }
        renderViewPort()
        keepTheWallsOfForceStanding()
    }

    /**
     * The one clock every wall of force runs down by, which stops of its own
     * accord once the last of them has gone.
     */
    private fun keepTheWallsOfForceStanding() {
        if (walling?.isActive == true) return

        walling = viewModelScope.launch {
            while (_state.value.game.wallsOfForce.standing.isNotEmpty()) {
                tick(GameState.CLOCK_STEP)

                var gone = emptyList<AWallOfForce>()
                _state.update {
                    val (world, ended) = it.game.wallsOfForceRunDown(GameState.CLOCK_STEP)
                    gone = ended
                    it.copy(game = world)
                }

                // Only when one actually goes: the square it stood on opens
                // again, and until that happens nothing about the view has
                // changed for a wall quietly counting down.
                if (gone.isNotEmpty()) renderViewPort()
            }
        }
    }

    /**
     * A cone of cold: the swirl over the view, and then everything in the
     * seven squares in front of the party frozen at once.
     *
     * Nothing is thrown and nothing travels. The swirl is played where it is
     * rather than sent anywhere, and what it reaches is decided by where the
     * party stand and which way they face — so there is no square to aim at,
     * nothing to intercept it, and no time in which to get out of its way.
     */
    private suspend fun freezeWhatIsInFront(casterLevel: Int) {
        val kinds = _state.value.inf
            ?.subLevels?.getOrNull(_state.value.subLevel)?.monsters.orEmpty()

        // The swirl plays over the room as it stands, and the cold is dealt
        // once it clears. Dealing it first would take anything killed off the
        // screen before the spell that killed it had finished being drawn.
        _state.update { it.copy(game = it.game.vortexBegun()) }

        while (_state.value.game.vortex != null) {
            drawViewPort()
            tick(AVortex.A_FRAME_MILLISECONDS)
            _state.update {
                var stepping = it.game
                repeat(AVortex.STEPS_A_FRAME) { stepping = stepping.vortexStepped() }
                it.copy(game = stepping)
            }
        }

        val level = _state.value.inf?.name?.let(::levelNumber) ?: 0
        val struck = AConeOfCold(
            kinds = kinds, itemTypes = itemTypes, level = level,
            rules = game.spellRules, monsterRules = game.monsterRules,
        )
            .castBy(_state.value.game, casterLevel)

        // The swirl is gone from the world by here, so this is the frame that
        // takes it off the screen and shows what the cold left. Without it the
        // last sparks stay lit until something else happens to redraw — and
        // with the monsters held still nothing else will.
        _state.update { it.copy(game = struck.world) }
        drawViewPort()

        // Everything the cold caught is white for a moment, which is the only
        // thing that says which of them it reached. It has to be taken off
        // again from here: a silhouette is cleared by whatever set it, and
        // nothing else in the game will come along and do it.
        letTheFlashFade()
    }

    /**
     * Burning hands: the fan of flame over the view, held a moment, and then
     * whatever it reached on the square ahead burnt.
     *
     * The fan goes up before the harm for the reason the cone's swirl does:
     * dealing it first would take anything killed off the screen before the
     * spell that killed it had finished being drawn.
     */
    private suspend fun burnWhatIsAhead(casterLevel: Int) {
        val kinds = _state.value.inf
            ?.subLevels?.getOrNull(_state.value.subLevel)?.monsters.orEmpty()

        _state.update { it.copy(game = it.game.flamesThrownUp()) }
        drawViewPort()
        tick(AFanOfFlame.HELD_FOR)

        val level = _state.value.inf?.name?.let(::levelNumber) ?: 0
        val struck = BurningHands(
            kinds = kinds, itemTypes = itemTypes, level = level,
            rules = game.spellRules, monsterRules = game.monsterRules,
        )
            .castBy(_state.value.game, casterLevel)

        // The fan comes off in the same frame that shows what it left, so the
        // flame is never drawn over a square it has already emptied.
        _state.update { it.copy(game = struck.world.flamesGone()) }
        drawViewPort()

        letTheFlashFade()
    }

    /** A shield already up refuses the casting, and says so as a warning is said. */
    private suspend fun shieldTheParty(whose: PartySlot, spell: Spell) {
        val shielded = _state.value.game.mysticDefenceCast(whose)

        if (shielded == null) {
            say(SpellMessages.alreadyOnTheParty(spell.calledIt))
            viewModelScope.launch { playTrack(WARNING) }
            drawWords()
            return
        }

        _state.update { it.copy(game = shielded) }
        drawViewPort()
        keepTheSpellsRunning()
    }

    /**
     * A spell that goes on running settled where it settles — over the party
     * for some, on whoever read it for others — or the caster told it is
     * already in force.
     *
     * Refused rather than begun again, which is what keeps a scroll from
     * being spent on something already had. What is refused is asked of the
     * place it would have gone: one champion's blur is no reason to refuse
     * another champion theirs.
     */
    private suspend fun runOverTheParty(whose: PartySlot, spell: Spell, casterLevel: Int) {
        val begun = _state.value.game.spellBegunWhereItSettles(
            spell = spell,
            by = whose,
            casterLevel = casterLevel,
        )

        if (begun == null) {
            say(SpellMessages.alreadyOnTheParty(spell.calledIt))
            viewModelScope.launch { playTrack(WARNING) }
            drawWords()
            return
        }

        _state.update { it.copy(game = begun) }
        drawViewPort()
        keepTheSpellsRunning()
    }

    /**
     * The one clock every running spell is counted down by.
     *
     * One loop rather than one per spell: they all tick at the same rate, and
     * a loop apiece would redraw the view once for each of them on the step
     * where two happen to end together.
     */
    private fun keepTheSpellsRunning() {
        if (defending?.isActive == true) return

        defending = viewModelScope.launch {
            while (true) {
                // Stops on there being no clock left to turn, which is not
                // the same as nothing running: a hiding has no clock, and a
                // party who carry one across half the floor should not be
                // carrying a clock that will never finish anything with it.
                if (!_state.value.game.running.anyOnAClock) return@launch
                val wasShielded = _state.value.game.partyShielded
                tick(GameState.CLOCK_STEP)

                val ended = mutableListOf<RunningSpell>()
                _state.update {
                    val (world, justEnded) = it.game.spellsRunDown(GameState.CLOCK_STEP)
                    ended += justEnded
                    it.copy(game = world)
                }

                ended.forEach { tellItEnded(it) }

                // Redrawn where what is on screen turned on it: the shield's
                // frame, and the blue a detect magic puts on what is carried.
                if (ended.isNotEmpty() || wasShielded != _state.value.game.partyShielded) {
                    drawViewPort()
                    drawWords()
                }
            }
        }
    }

    // Named for whoever was carrying it rather than whoever cast it: a
    // champion under somebody else's scroll is the one it has just left.
    private suspend fun tellItEnded(over: RunningSpell) {
        sayOf(over.on ?: over.castBy) {
            if (over.drunk) Potion.slowsDown(it) else SpellMessages.expires(it, over.spell.calledIt)
        }
        playTrack(WARNING)
    }

    private suspend fun showTheSparks() {
        _state.update { it.copy(game = it.game.sparksBegun()) }

        while (_state.value.game.sparkling != null) {
            tick(SparksInTheRoom.A_FRAME)

            _state.update { it.copy(game = it.game.sparksStepped()) }
            drawViewPort()
        }
    }

    /**
     * Burns the bursts down on a clock of their own, faster than the world's.
     *
     * A fireball is over in a third of a second, which is three turns of the
     * world's clock and so three pictures of it — a blink rather than an
     * explosion. On its own clock it gets a dozen, and the same third of a
     * second buys something worth watching.
     */
    private fun letTheBurstsBurn() {
        if (burning?.isActive == true) return

        burning = viewModelScope.launch {
            viewModelScope.launch { playTrack(BURSTING) }

            while (_state.value.game.bursting.isNotEmpty()) {
                tick(Burst.A_FRAME)

                _state.update { state ->
                    state.copy(
                        game = state.game.copy(
                            bursting = state.game.bursting
                                .map { it.onward() }
                                .filter { it.stillBurning },
                        ),
                    )
                }
                drawViewPort()
            }
        }
    }

    /**
     * The party heard taking it, comparing who was standing before with who
     * is standing now.
     *
     * Once for the lot of them rather than once each: a burst that reaches
     * all six is one cry, not six over the top of one another. Somebody put
     * down is what is heard where both happened at once, that being the news.
     *
     * Asked of the world before and after rather than of the blow itself, so
     * that it covers a monster's arm, a venom's bite, a thing out of the air
     * and a script's own damage without any of them having to remember to say
     * so.
     */
    private fun heardTakingIt(before: List<Champion>, after: List<Champion>) {
        val hurt = after.indices.filter { slot ->
            val was = before.getOrNull(slot) ?: return@filter false
            val now = after[slot]
            now.hitPoints.current < was.hitPoints.current
        }

        if (hurt.isEmpty()) return

        val track = if (hurt.any { after[it].deadForGood }) PUT_DOWN else HURT
        viewModelScope.launch { playTrack(track) }
    }

    /**
     * Takes the splat off a champion's portrait once its moment has passed.
     *
     * The same countdown the weapon hands report on, and the same length:
     * both hang on one timer.
     */
    private fun letTheDamageFade() {
        if (fadingDamage?.isActive == true) return

        fadingDamage = viewModelScope.launch {
            while (_state.value.game.showingDamage.isNotEmpty()) {
                tick(DamageShown.STEP)

                val before = _state.value.game.showingDamage
                _state.update { it.copy(game = it.game.damageFaded()) }
                if (_state.value.game.showingDamage != before) drawWords()
            }
        }
    }

    /**
     * Says so where acting has cost somebody their hiding.
     *
     * Named for whoever lost it rather than whoever cast it: a champion hidden
     * by somebody else's scroll is the one who just stepped out of cover. The
     * wording is the wording a spell running out gets, because from the
     * party's side it has ended either way.
     */
    private fun sayWhatGaveThemAway(before: GameState) {
        _state.value.game.hidingsGoneSince(before).forEach { over ->
            sayOf(over.on ?: over.castBy) { SpellMessages.expires(it, over.spell.calledIt) }
        }
    }

    /**
     * The book open over the compass, or none. One at a time: opening
     * another champion's closes this one.
     */
    private var openBook: SpellBook? = null

    /**
     * Whose books are resting after a casting, and cannot be cast from yet.
     * Each rest is its own object, so the clock ending it finds it wherever
     * a change of places has moved it.
     */
    private var restingBooks: Map<PartySlot, BookRest> = emptyMap()

    private class BookRest

    private fun openTheBook(whose: PartySlot, hand: CarrySlot, discipline: Discipline) {
        val champion = _state.value.game.championIn(whose) ?: return
        openBook = SpellBook.opened(champion, whose, discipline)
        bookHand = hand
        renderViewPort()
    }

    /** Which hand the open book was opened from, which a spell wanting a free hand asks about. */
    private var bookHand: CarrySlot = CarrySlot.BOTH_HANDS.first()

    /**
     * Whether [book]'s owner can still read from it. Only being knocked
     * down, held or turned to stone shuts it: a book put down while open
     * goes on casting.
     */
    private fun stillReadable(book: SpellBook): Boolean {
        val owner = _state.value.game.championIn(book.whose) ?: return false
        return owner.hitPoints.current > 0 && !owner.petrified && !owner.paralysed
    }

    /**
     * The hand an open book is read from. Once the book is put down its hand
     * is empty, and the other one is named instead so that a spell charging
     * "the other hand" lands in the one the book left free.
     */
    private fun readFrom(whose: PartySlot): CarrySlot =
        if (_state.value.game.handIsFree(whose, bookHand)) CarrySlot.BOTH_HANDS.first { it != bookHand } else bookHand

    private fun closeTheBook() {
        if (openBook == null) return
        openBook = null
        renderViewPort()
    }

    /** [book] put where its owner keeps it, and shown. */
    private fun turnTo(book: SpellBook) {
        openBook = book
        _state.update { it.copy(game = it.game.withChampion(book.whose) { champion -> champion.withBook(book) }) }
        renderViewPort()
    }

    /**
     * A click on the open book: a tab, a line, the way out, or the scroll
     * buttons beside it. Clicking a line both picks it and casts it, unless
     * the book is resting, when it is only picked.
     */
    private fun bookClicked(x: Int, y: Int) {
        val book = openBook ?: return
        if (!stillReadable(book)) {
            closeTheBook()
            return
        }
        when (val part = game.playField.book.partAt(x, y)) {
            is SpellBookLayout.Part.Tab -> turnTo(book.onTab(part.page))
            is SpellBookLayout.Part.Line -> {
                val picked = book.picked(part.line) ?: return
                turnTo(picked)
                val spell = picked.pickedSpell ?: return
                castSpell(book.whose, spell, CastFrom.TheBook(readFrom(book.whose), book.discipline))
            }
            SpellBookLayout.Part.Abort -> closeTheBook()
            SpellBookLayout.Part.Scroll -> turnTo(book.scrolled())
            null -> Unit
        }
    }

    /** The book out of use for a moment after a casting, shown with the grid over it. */
    private fun restTheBook(whose: PartySlot) {
        val rest = BookRest()
        restingBooks = restingBooks + (whose to rest)
        viewModelScope.launch {
            tick(SpellBookLayout.RESTS_FOR)
            restingBooks = restingBooks.filterValues { it !== rest }
            renderViewPort()
        }
    }

    /**
     * Counts the swung hands back to rest, and redraws as each comes back so
     * the grid over it lifts.
     *
     * The same shape as the door clock, and for the same reason: the party are
     * free while it runs.
     */
    private fun keepHandsRecovering() {
        if (recoveringHands?.isActive == true) return

        recoveringHands = viewModelScope.launch {
            while (_state.value.game.recovering.isNotEmpty()) {
                tick(HandRecovering.STEP)

                // Two things a step can change on screen: a hand coming back
                // to use, and one of them giving up saying what it came to.
                val before = _state.value.game.asTheSlotsRead
                _state.update { it.copy(game = it.game.recoveryStepped()) }
                if (_state.value.game.asTheSlotsRead != before) drawWords()
            }
        }
    }

    /**
     * Puts a page up to be read, with a word in the corner to close it.
     *
     * Nothing waits on it being closed — this is not a script's question — and
     * a page part way through is the dialogue box's own business, so all this
     * has to do is put the first one up.
     */
    private suspend fun read(page: DialogueTextId) {
        val text = dialogueTextRepository.text(page)
            .onFailure { Logger.e(it) { "No dialogue text $page" } }
            .getOrNull() ?: return

        // nobody is speaking, and nothing said before stands in the box behind
        speaker = null
        standingInTheBox = emptyList()
        linesReadInTheBox = 0

        val unread = text.pages.drop(1)

        _state.update {
            it.copy(
                dialog = DialogPrompt(
                    scene = sceneFor(
                        scene = emptyList(),
                        text = text.first,
                        buttonLabels = listOf(if (unread.isEmpty()) OK else MORE),
                        waitsToBeRead = true,
                        readOff = DialogueScene.ReadOff.APageOverTheView,
                    ),
                    unread = unread,
                    buttons = listOf(OK),
                    waitsToBeRead = true,
                    readOff = DialogueScene.ReadOff.APageOverTheView,
                )
            )
        }
        drawWords()
    }

    /** Holds a map up. It is looked at rather than read, and any click ends that. */
    private suspend fun lookAt(map: OnAParchment.Map) {
        val sheet = pictureCalled(OnAParchment.Map.SHEET) ?: return
        val frame = dialogueFrame ?: return

        speaker = null
        standingInTheBox = emptyList()
        linesReadInTheBox = 0

        _state.update {
            it.copy(
                dialog = DialogPrompt(
                    scene = DialogueScene.aPicture(
                        frame = frame,
                        picture = DialogueScene.Picture(
                            cps = sheet,
                            sourceLeft = map.sourceLeft,
                            sourceTop = map.sourceTop,
                            goes = DialogueScene.PictureFrame.SPEAKER,
                        ),
                    ),
                )
            )
        }
        drawWords()
    }

    /**
     * Swaps what is being held with what is in one of a champion's slots.
     *
     * With an empty hand that is taking what was there, and with an empty slot
     * it is putting something down; the three cases are not told apart, and neither does this.
     */
    private fun swapHandWith(champion: PartySlot, slot: InventorySlot) {
        val world = _state.value.game
        val who = world.championIn(champion) ?: return
        val inSlot = who.holding(slot.slot)

        if (slot.isQuiver) {
            useQuiver(champion, slot, inSlot)
            return
        }

        // A charged hand takes nothing and gives nothing up, the way a hand a
        // curse holds does: the charge is in it, though nothing is.
        val charged = world.running.chargeOn(champion, slot.slot) != null

        val refused = charged || itemTypes?.willSwap(
            champion = who,
            slot = slot,
            held = world.held,
            inSlot = world.item(inSlot),
        ) == false

        if (refused) {
            say(ItemMessages.WILL_NOT_GO_THERE)
            // Nothing moved, so nothing else will draw and the line would sit
            // unseen until something did. Only the words are new.
            drawWords()
            return
        }

        _state.update {
            it.copy(
                game = world.holding(inSlot, from = champion)
                    .carrying(champion, slot.slot, world.inHand, itemTypes),
            )
        }
        announceTaking(world.item(inSlot))
        renderViewPort()
    }

    /**
     * The quiver, which holds a stack rather than one thing. An arrow in the
     * hand joins the ones already in it and the tally goes up; an empty hand
     * takes one back out and the tally goes down.
     */
    private fun useQuiver(champion: PartySlot, slot: InventorySlot, head: ItemIndex) {
        val world = _state.value.game

        val stacked = if (world.inHand.isSomething) {
            if (itemTypes?.mayGoIn(slot.takes, world.held) == false) {
                say(ItemMessages.WILL_NOT_GO_THERE)
                drawWords()
                return
            }
            world.stacking(head)
        } else {
            if (!head.isSomething) return
            announceTaking(world.item(head))
            world.unstacking(head, from = champion)
        }

        _state.update {
            it.copy(game = stacked.world.carrying(champion, slot.slot, stacked.head, itemTypes))
        }
        renderViewPort()
    }

    /** Whatever comes into the hand says what it is. */
    private fun announceTaking(item: Item?) {
        if (item == null) return

        itemNamed(item)?.let { say(ItemMessages.taken(it)) }
    }

    /**
     * What to call an item, or null with no names loaded.
     *
     * A thing the party have not identified is called what it looks like,
     * unless the debug switch is set — see [Debugging.everythingIdentified].
     */
    private fun itemNamed(item: Item): String? = itemNames?.of(
        item = item,
        types = itemTypes,
        evenIfUnknown = debugging.everythingIdentified.value,
    )

    /**
     * The line a spell puts up on arriving, for the three that have one.
     *
     * The rest arrive in silence, which is why a beholder is so hard to read:
     * two of its four rays announce themselves by name and two say nothing at
     * all. The death spell names nobody however many it takes, and says so
     * whether or not it found anybody it was allowed to kill.
     */
    private fun sayWhatTheSpellDid(landing: Flight.Landing) {
        when (landing.spell) {
            MonsterSpell.MONSTER_DISINTEGRATE ->
                landing.hurt.forEach { whose -> sayOf(whose, SpellMessages::disintegrated) }

            MonsterSpell.MONSTER_DEATH_SPELL -> say(SpellMessages.A_DEATH_SPELL)

            MonsterSpell.MONSTER_CAUSE_CRITICAL_WOUNDS ->
                landing.hurt.forEach { whose -> sayOf(whose, SpellMessages::seriousWounds) }

            else -> Unit
        }
    }

    /** A line about one champion, which wants their name in it. */
    private fun sayOf(whose: PartySlot, line: (String) -> String) {
        _state.value.game.championIn(whose)?.let { say(line(it.name)) }
    }

    private fun say(line: String, ink: PaletteIndex = ScriptSpeech.DEFAULT_INK) {
        _state.update {
            it.copy(
                messages = (it.messages + PlayField.Message(line, ink))
                    .takeLast(MESSAGES_KEPT),
            )
        }
    }

    /**
     * Whoever has just climbed a level says so and is heard.
     *
     * A multi-class champion says it once however many of their classes came up
     * together, which is what the line is: they gained a level, not a level in
     * something.
     */
    private fun announceAnyLevelGained(was: List<Champion>, now: List<Champion>) {
        val climbed = now.filterIndexed { slot, champion ->
            val before = was.getOrNull(slot) ?: return@filterIndexed false
            champion.levels.zip(before.levels).any { (after, then) -> after.level > then.level }
        }
        if (climbed.isEmpty()) return

        climbed.forEach { say("${it.name} has gained a level.", LEVEL_GAINED_INK) }
        viewModelScope.launch { playTrack(LEVEL_GAINED) }
    }

    /**
     * The piece of floor a click is aimed at, when it lands on the picture of
     * something lying within reach.
     *
     * A click otherwise reaches whichever of the four strips of floor it fell
     * in, and a thing is drawn centred on its corner rather than inside a
     * strip — so the top of a thing on the party's own square is drawn up in
     * the strip belonging to the square ahead, and clicking it reaches past
     * it. Aiming at what is drawn is what a player means by the click; the
     * strips still answer everywhere else, so bare floor works as it did.
     *
     * Only what the party could reach anyway: a thing on a corner no strip
     * names is looked at rather than picked up, exactly as before.
     */
    private fun aimedAt(x: Int, y: Int): FloorReach? {
        val world = _state.value.game

        // A full hand is putting down rather than picking up, and what it is
        // aimed at is the floor the thing would stand on. Where two of those
        // overlap — a thing on the party's own square is drawn over the feet
        // of one on the square ahead — the nearer middle wins.
        if (world.inHand.isSomething) {
            return drawn?.landingSpots
                ?.filter { it.where.covers(x, y) }
                ?.minByOrNull { it.where.howFarFrom(x, y) }
                ?.reach
        }

        val ahead = party.facing.oneStepFrom(party.position)

        // the last drawn is the one on top, which is the one being looked at
        val clicked = drawn?.itemsOnTheFloor?.lastOrNull { it.covers(x, y) } ?: return null
        val item = world.item(clicked.slot) ?: return null

        return FloorReach.entries.firstOrNull { reach ->
            val square = if (reach.aheadOfTheParty) ahead else party.position
            item.location == square && item.place == reach.placeFacing(party.facing)
        }
    }

    /**
     * Puts down what is being held on a piece of floor, or picks up what is
     * lying there.
     *
     * @return false when there was nothing to do, so the click belongs to
     *   whatever is behind the floor.
     */
    private fun reachedInto(reach: FloorReach): Boolean {
        val inf = _state.value.inf ?: return false
        val level = levelNumber(inf.name)
        val world = _state.value.game
        val at = squareReached(reach)

        // nothing can be put through the wall a square turns towards the party
        if (reach.aheadOfTheParty && !canReachOnto(inf, level, at)) return false

        val place = reach.placeFacing(party.facing)

        // What the square holds is the half of this worth reading in a log: a
        // click that finds nothing is either the wrong corner or the wrong
        // square, and the two look the same from the outside.
        Logger.d(TAG) {
            "Reached into $reach: $place on $at, holding ${world.inHand}, " +
                "lyingAt=${world.lyingAt(level, at, place)}, square holds " +
                world.items.withIndex()
                    .filter { (_, item) -> item.level == level && item.location == at }
                    .map { (slot, item) -> "$slot:${item.place}:${item.icon.value}" }
        }

        val changed = if (world.inHand.isSomething) {
            world.puttingDown(level, at, place)
        } else {
            val lying = world.lyingAt(level, at, place) ?: return false
            announceTaking(world.item(lying))
            world.takingUp(lying)
        }

        _state.update { it.copy(game = changed) }
        // A square with something to say about what was left on it draws for
        // itself, the way it does when the party step onto it.
        val told = runTriggersAt(
            at = at,
            event = if (world.inHand.isSomething) ScriptEvent.ITEM_PUT_DOWN
            else ScriptEvent.ITEM_TAKEN,
        )
        if (!told) renderViewPort()
        return true
    }

    /** Whether the party can reach onto the square in front to put a thing on it. */
    private fun canReachOnto(inf: Inf, level: Int, at: Location): Boolean {
        val facingUs = party.facing.transformWallSide(WallSide.SOUTH)
        val sublevel = inf.subLevels[_state.value.subLevel]
        return sublevel.canBeReachedOnto(_state.value.game.wall(level, at, facingUs))
    }

    private fun onSheetChoice(sheet: CharacterSheet, choice: SheetChoice) {
        // Eating leaves the page open: the plate is there to be used while a
        // champion's things are being looked through.
        if (choice == SheetChoice.Eat) {
            plateOffered(sheet.slot)
            return
        }

        showSheet(
            when (choice) {
                SheetChoice.Close -> null
                SheetChoice.TurnPage -> sheet.turnedOver
                SheetChoice.Eat -> sheet
                is SheetChoice.Walk -> sheet.walked(choice.step, roster)
            }
        )
    }

    private fun showSheet(sheet: CharacterSheet?) {
        _state.update { it.copy(sheet = sheet) }
        drawWords()
    }

    /**
     * Whose page is on show. A page of a slot nobody fills is no page at all —
     * it would draw as the party panel while still swallowing every click, and
     * there would be no way back to a champion.
     */
    private val sheetOnShow: CharacterSheet?
        get() = _state.value.sheet?.takeIf { _state.value.game.championIn(it.slot) != null }

    /** The champion's page as it is to be drawn, or null with none on show. */
    private fun openSheet(): OpenSheet? {
        val sheet = sheetOnShow ?: return null
        val world = _state.value.game
        val champion = world.championIn(sheet.slot) ?: return null

        return OpenSheet(
            page = sheet.page,
            champion = champion,
            carrying = champion.carrying.map { world.item(it) },
            arrows = world.stackedIn(champion.holding(CarrySlot.QUIVER)),
            charged = CarrySlot.BOTH_HANDS
                .mapNotNull { hand -> world.running.chargeOn(sheet.slot, hand)?.let { hand to it.looksLike } }
                .toMap(),
            armourClass = world.armourClassOf(sheet.slot),
        )
    }

    /**
     * The wall ahead answering a click, and whether it had anything to answer
     * with.
     *
     * A click in the view means the wall of the square ahead that faces the
     * party, whatever part of the view it landed on: where it landed decides
     * only whether it hit what hangs there.
     *
     * Saying so is what keeps a full hand from throwing everything: a key held
     * at a keyhole is a key put in a keyhole, and only a wall with nothing to
     * do with the click leaves it to be a throw.
     */
    private fun onClickedTheWorld(x: Int, y: Int): Boolean {
        val inf = _state.value.inf ?: return false
        val sublevel = inf.subLevels[_state.value.subLevel]

        val ahead = party.facing.oneStepFrom(party.position)
        val facingUs = party.facing.transformWallSide(WallSide.SOUTH)

        val level = levelNumber(inf.name)

        // the world's wall, not the file's: a wall a script has already opened
        // is no longer the one with the button on it
        val wall = _state.value.game.wall(level, ahead, facingUs)

        // A door is worked by the button beside it and by nothing else. One
        // with no button, or a click that misses the button it has, gets the
        // line the game gives a door that will not be opened by hand — but
        // only while it is shut, an open doorway having nothing to say, and
        // only on the doorway, so the party's own floor below it still takes
        // what is put down.
        if (wall is Maz.WallType.Door) {
            val door = sublevel.doors.getOrNull(wall.doorIndex.value) ?: return false
            val shift = sublevel.doorGeometry.switchShift(wall.state, stuck = false)

            return when {
                wall.hasButton && ClickedWall.hitsDoorButton(door, x, y, shiftedBy = shift) -> {
                    swingsTheDoor(level, ahead, facingUs, opening = !wall.isOpen)
                    true
                }

                !wall.isOpen && ClickedWall.hitsTheDoorway(x, y) -> {
                    say(DoorMessages.NO_ONE_CAN_PRY)
                    drawWords()
                    true
                }

                // an open doorway has nothing to say, and nothing to catch a
                // thing thrown through it either
                else -> false
            }
        }

        if (wall !is Maz.WallType.Decoration) return false

        val decoration = sublevel.decorations
            .firstOrNull { it.decorationWallIndex == wall.decorationWallIndex }
            ?: return false

        val hanging = decoration.dec.decorations
            .firstOrNull { it.index == decoration.decorationID }

        val does = decoration.doesWhenClicked

        // Some walls have nothing to aim at and answer a click anywhere on
        // them, a door is shoved by its doorway, and the rest want the thing
        // hanging there hit.
        val hit = when {
            does.answersAnyClick -> true
            does.isShoved -> ClickedWall.hitsTheDoorway(x, y)
            else -> hanging != null && ClickedWall.hits(hanging, decoration.dec.rectangles, x, y)
        }

        Logger.d(TAG) { "Clicked $ahead $facingUs is a $does, hit=$hit" }
        if (!hit) return false

        // Most walls answer with their script and nothing else. These few are
        // worked as well: something on them moves, or something is taken from
        // them, and only then does the script have its say.
        when (does) {
            // what is shelved in a niche is taken, or what is held is put on it
            WallAction.NICHE -> reachedIntoNiche(level, ahead)

            WallAction.LEVER_ON, WallAction.LEVER_OFF ->
                threwTheLever(level, ahead, facingUs, up = does == WallAction.LEVER_ON)

            WallAction.STUCK_DOOR -> forcedTheDoor(level, ahead, facingUs)

            WallAction.JAMMED_DOOR -> {
                say(DoorMessages.NO_ONE_CAN_PRY)
                drawWords()
            }

            else -> runTriggersAt(ahead, ScriptEvent.WALL_CLICKED)
        }

        // A decoration hit is answered whatever it does with it — the aiming
        // was the answer, and a hand held to the right place is not a throw
        // however little comes of it.
        return true
    }

    /**
     * A door set going by its button. The button is what is heard here; the
     * door is heard by the clock that moves it.
     */
    private fun swingsTheDoor(level: Int, at: Location, side: WallSide, opening: Boolean) {
        viewModelScope.launch {
            playTrack(DOOR_BUTTON)

            // The button is pressed and heard whatever comes of it, and a
            // doorway with something standing in it is what comes of nothing —
            // see [GameState.doorwayIsClear]. Both ways: a button is refused
            // whole, so one held down on a monster does not open either.
            if (_state.value.game.doorwayIsClear(at, _state.value.subLevel)) {
                _state.update { it.copy(game = it.game.doorSetGoing(level, at, side, opening)) }
            }
            renderViewPort()
        }
    }

    /**
     * The clock that moves whatever doors are going, a position at a time.
     *
     * A door outlives what started it — a button press, a script that ended
     * two instructions later — so nothing holds it and the party are free to
     * turn and watch. It stops when the last one has arrived, or the game
     * would redraw for ever.
     */
    private fun keepDoorsGoing(anyGoing: Boolean) {
        if (anyGoing == (swingingDoors?.isActive == true)) return

        swingingDoors?.cancel()
        swingingDoors = if (!anyGoing) {
            null
        } else {
            viewModelScope.launch {
                // A door half shut stays half shut while the camp menu is up:
                // it is as much the floor moving as a monster is.
                while (_state.value.game.swinging.isNotEmpty() && _state.value.menu == null) {
                    tick(DOOR_STEP)

                    Logger.d(TAG) { "Door step, going ${_state.value.game.swinging}" }
                    val stepped = _state.value.game.doorsStepped()
                    _state.update { it.copy(game = stepped.world) }
                    stepped.heard.forEach { playTrack(it) }
                    drawViewPort()
                }
            }
        }
    }

    /**
     * A lever, which flips to its other position and then lets the wall's
     * script say what that did.
     */
    private fun threwTheLever(level: Int, at: Location, side: WallSide, up: Boolean) {
        _state.update { it.copy(game = it.game.leverThrown(level, at, side, up)) }

        // the script draws for itself when it has anything to say
        if (!runTriggersAt(at, ScriptEvent.WALL_CLICKED)) renderViewPort()
    }

    /**
     * A door stuck in its frame, which the strongest of the party puts a
     * shoulder to. One that gives becomes a doorway like any other.
     */
    private fun forcedTheDoor(level: Int, at: Location, side: WallSide) {
        val outcome = ForcingADoor.tried(_state.value.game.champions, Dice.random)

        say(outcome.says)
        drawWords()

        if (outcome != ForcingADoor.Outcome.Gives) return

        // a doorway takes the wall's place still shut, and then swings
        _state.update { it.copy(game = it.game.forcedOutOfItsFrame(level, at, side)) }
        swingsTheDoor(level, at, side, opening = true)
    }

    /**
     * The shelf set into a wall: what is on it comes into an empty hand, and
     * what is held goes onto it — but only if it is one of the small shapes,
     * a niche having no room for anything bigger.
     */
    private fun reachedIntoNiche(level: Int, at: Location) {
        val world = _state.value.game

        val changed = if (!world.inHand.isSomething) {
            val shelved = world.lyingAt(level, at, SquarePlace.IN_A_NICHE) ?: return
            announceTaking(world.item(shelved))
            world.takingUp(shelved)
        } else {
            if (game.itemShapes.locate(world.held!!.icon) !is Cps.ShapeLocation.SmallItem) {
                say(ItemMessages.TOO_LARGE_TO_FIT)
                drawWords()
                return
            }
            world.puttingDown(level, at, SquarePlace.IN_A_NICHE)
        }

        _state.update { it.copy(game = changed) }

        val told = runTriggersAt(
            at = at,
            event = if (world.inHand.isSomething) ScriptEvent.ITEM_PUT_DOWN
            else ScriptEvent.ITEM_TAKEN,
        )
        if (!told) renderViewPort()
    }

    /**
     * Plays the script of the square the party has stepped onto, which holds
     * the world for as long as it runs — it may walk the party about and wait
     * between steps, and nothing else may move meanwhile.
     *
     * @return false when there is no level to ask, so the caller still has the
     *   view to draw.
     */
    private fun runTriggers(): Boolean = runTriggersAt(party.position, ScriptEvent.PARTY_ENTERED)

    /**
     * The world as the script has it, with the party as they now stand.
     *
     * A script is handed the world when it starts and gives it back when it
     * ends, so anything the player did meanwhile is in neither copy. Taking
     * the script's walls and the player's party is what keeps a step made
     * while a door swung from being undone when the door finishes.
     *
     * A script that has taken the party is the one steering them, and then its
     * own copy is the true one.
     */
    private fun GameState.withWhoeverStandsThere(live: GameState): GameState =
        if (scriptHasTheParty) this else copy(party = live.party)

    /**
     * The world as the script has it, with each champion it did not touch as
     * they are now.
     *
     * A champion changes while a script runs as readily as the party move —
     * a mouthful eaten, a potion drunk, a spell learnt — and giving back the
     * copy the script started from would undo it. A champion the script did
     * change is the script's, since what it did to them is the point of it.
     */
    private fun GameState.withChampionsItLeftAlone(began: GameState, live: GameState): GameState {
        if (champions.size != began.champions.size || live.champions.size != began.champions.size) return this
        return copy(
            champions = champions.mapIndexed { slot, left ->
                if (left == began.champions[slot]) live.champions[slot] else left
            },
        )
    }

    /**
     * A spell read off a scroll or out of a champion's book — see [CastFrom] —
     * which the square the party stand on is asked what it makes of.
     *
     * The square rather than the wall ahead: casting is not aimed at anything,
     * so a carving that answers a spell answers it from wherever the party are
     * standing. Which way they face is a question the script asks for itself,
     * and level 11's two carvings both ask it.
     *
     * The scroll is not spent. That is ours and not the game's: there is one
     * scroll in the whole dungeon carrying the spell those carvings want, and
     * six squares that each need a casting to open.
     */
    /** The party's own square asked what it makes of [spell], in a game whose squares are asked. */
    private fun askTheSquareAbout(spell: Spell) {
        if (!game.spellRules.castingRunsTheSquare) return
        runTriggersAt(
            at = _state.value.game.party.position,
            event = ScriptEvent.A_SPELL_WAS_CAST,
            cast = spell,
        )
    }

    /**
     * The wand that pushes: its sparks go up whatever happens, and then
     * whatever stands ahead is moved one square on — see [pushedBack] — or
     * the party are told it did nothing.
     */
    private fun pushBackWhatIsAhead() {
        if (casting?.isActive == true) return
        val inf = _state.value.inf ?: return
        val sublevel = inf.subLevels.getOrNull(_state.value.subLevel) ?: return

        viewModelScope.launch { playTrack(PUSHED_BACK) }
        casting = viewModelScope.launch {
            showTheSparks()
            val pushed = _state.value.game.pushedBack(levelNumber(inf.name), sublevel)
            if (pushed == null) {
                say(ItemMessages.NO_EFFECT)
                drawWords()
            } else {
                _state.update { it.copy(game = pushed) }
                drawViewPort()
            }
        }
    }

    private fun castSpell(whose: PartySlot, spell: Spell, from: CastFrom) {
        if (!canCastFrom(whose, from)) return
        if (casting?.isActive == true) return

        Logger.d(TAG) { "Casts ${spell.name} at ${_state.value.game.party.position}" }
        val level = casterLevel(whose, from)
        val hand = from.hand

        // A mending does nothing whatever until it is told who it is for — not
        // the words, not the scroll, not the hand's rest. Asking first and
        // casting afterwards is what keeps a question left unanswered from
        // costing anything: a scroll spent before the answer would be a scroll
        // spent on nobody every time the party thought better of it.
        if (game.spellRules.laidOn(spell) != null || spell.settlesOn == SettlesOn.WHOEVER_IS_POINTED_AT) {
            askWhoItIsFor(whose, from, spell)
            return
        }

        // A spell that charges a hand wants the other one free, and a hand
        // already charged is not free though nothing is in it. Asked in that
        // order, which is why reading a second one off a scroll is answered
        // with the free hand and not with the second charge.
        if (spell.chargesAHand != null) {
            val other = CarrySlot.BOTH_HANDS.first { it != hand }
            val refusal = when {
                !_state.value.game.handIsFree(whose, other) -> SpellMessages.FREE_HAND_WANTED
                _state.value.game.running.hasAChargedHand(whose) -> SpellMessages.ONE_CHARGE_AT_A_TIME
                else -> null
            }
            if (refusal != null) {
                say(refusal)
                viewModelScope.launch { playTrack(WARNING) }
                drawWords()
                return
            }
        }

        // And a spell the party are already under costs nothing either. Asked
        // here rather than where it is put on them, because by then the hand
        // is resting and the scroll is gone: the refusal has to come before
        // anything has been spent on it.
        val alreadyInForce = when {
            spell.lasts == null -> false
            spell.settlesOn == SettlesOn.WHOEVER_CAST_IT ->
                _state.value.game.running.isOn(spell, whose)

            // One that reaches all of them is refused only where it would
            // reach nobody new, so it can still be cast to cover somebody
            // who has joined since.
            spell.settlesOn == SettlesOn.EVERY_CHAMPION ->
                _state.value.game.spellBegunWhereItSettles(spell, whose, level) == null

            else -> _state.value.game.running.isRunning(spell)
        }

        if (alreadyInForce) {
            say(SpellMessages.alreadyOnTheParty(spell.calledIt))
            viewModelScope.launch { playTrack(WARNING) }
            drawWords()
            return
        }

        // Nor does one with nowhere to stand, for the same reason.
        if (spell.shutsOffTheSquareAhead && !theSquareAheadCouldBeShutOff()) {
            say(SpellMessages.theSpellFails())
            viewModelScope.launch { playTrack(WARNING) }
            drawWords()
            return
        }

        val beforeTheWords = _state.value.game
        spend(whose, spell, from)
        sayWhatGaveThemAway(beforeTheWords)

        spell.throws?.let { thrown -> loose(whose, thrown, landsAt(whose, from, level)) }

        // Read last, because reading it is what may take it out of the hand.
        readOut(whose, from)

        sayOf(whose) { SpellMessages.casts(it, spell.calledIt) }

        game.spells.heardAs(spell)?.let { heard -> viewModelScope.launch { playTrack(heard) } }

        casting = viewModelScope.launch {
            if (spell.throwsSparks) showTheSparks()
            if (spell.sparksOverTheParty) showTheSparksOverTheParty()
            if (spell.sparksOverTheCaster) showTheSparksOverTheParty(over = whose)
            // The shield is its own thing: it can be put up again while the
            // spell that raised it still runs, which no other spell can do.
            if (spell == Spell.MYSTIC_DEFENCE) shieldTheParty(whose, spell)
            else if (spell.chargesAHand != null) chargeTheOtherHand(whose, hand, spell, level)
            else if (spell.lasts != null) runOverTheParty(whose, spell, level)
            else if (spell.spreadsAsACone) {
                freezeWhatIsInFront(level)
            } else if (spell.burnsTheSquareAhead) {
                burnWhatIsAhead(level)
            } else if (spell.shutsOffTheSquareAhead) {
                shutOffTheSquareAhead(level)
            } else if (spell.unmakesTheSquareAhead) {
                unmakeTheSquareAhead()
            } else if (spell.feedsThemAll) {
                _state.update { it.copy(game = it.game.partyFedToTheBrim()) }
                drawViewPort()
            } else if (spell.freesTheHeld) {
                _state.update { it.copy(game = it.game.heldFreed()) }
                drawViewPort()
            } else if (spell.dispelsTheParty) {
                _state.update { it.copy(game = it.game.spellsDispelledOnEveryone()) }
                drawViewPort()
            } else if (spell.namesWhatIsHeld) {
                _state.update { it.copy(game = it.game.heldThingsNamed(whose)) }
                drawViewPort()
            } else if (spell.turnsToStone != null) {
                when (spell.turnsToStone) {
                    TurningToStone.ON_THE_SQUARE_AHEAD -> turnTheNearestAheadToStone(whose)
                    TurningToStone.BY_A_WORD -> speakTheNearestToStone(whose)
                }
            } else if (spell.frightensWhatIsAhead) {
                frightenWhatIsAhead()
            } else if (spell.turnsUndead) {
                turnTheUndeadAhead(level)
            } else if (spell.wounds != null) {
                woundWhatIsAhead(whose, spell.wounds)
            } else if (spell.throws == null) {
                Diagnostics.notWrittenYet(
                    "${spell.calledIt} has no effect of its own (a script on the square may still answer it)",
                )
            }

            askTheSquareAbout(spell)
        }

    }

    /**
     * A mending waiting to be told which of the six it is for.
     *
     * Nothing of the casting has happened yet. The scroll is still in the
     * hand, the hand is still rested, and nothing has been said — so a
     * question that is never answered leaves the party exactly as they were.
     *
     * [reading] is the scroll itself and not the slot, because the slot can be
     * emptied while the question stands: a scroll put away between the asking
     * and the answering is a casting that never happened.
     */
    private var castingWaitingOnAnAnswer: WaitingCasting? = null

    private data class WaitingCasting(
        val caster: PartySlot,
        val from: CastFrom,
        val reading: ItemIndex,
        val spell: Spell,
    )

    private fun askWhoItIsFor(caster: PartySlot, from: CastFrom, spell: Spell) {
        val reading = _state.value.game.championIn(caster)?.holding(from.hand) ?: return

        // An open page takes the six boxes' side of the screen, so a scroll
        // read off one leaves the question with nothing to point at. The page
        // closes rather than the question going unanswerable.
        showSheet(null)

        castingWaitingOnAnAnswer = WaitingCasting(caster, from, reading, spell)
        say(SpellMessages.castOnWhom(spell.calledIt))
        drawWords()
    }

    /**
     * Where a spell is cast from: a scroll or wand in a hand, which spends
     * the scroll and rests the hand, or a champion's own book opened from a
     * hand, which uses up the spell's place and rests the book.
     */
    private sealed interface CastFrom {
        val hand: CarrySlot

        data class AScroll(override val hand: CarrySlot) : CastFrom
        data class TheBook(override val hand: CarrySlot, val discipline: Discipline) : CastFrom
    }

    /** Whether [from] is ready: a hand back from its rest, or a book back from its own. */
    private fun canCastFrom(whose: PartySlot, from: CastFrom): Boolean = when (from) {
        is CastFrom.AScroll -> !_state.value.game.isRecovering(whose, from.hand)
        is CastFrom.TheBook -> whose !in restingBooks && openBook?.whose == whose && openBook?.let(::stillReadable) == true
    }

    private fun casterLevel(whose: PartySlot, from: CastFrom): Int = when (from) {
        is CastFrom.AScroll -> ThrownSpell.AS_READ_FROM_A_SCROLL
        is CastFrom.TheBook -> _state.value.game.championIn(whose)
            ?.let { SpellBook.casterLevel(it, from.discipline) }
            ?: 1
    }

    /**
     * How practised a spell is where it lands, which for a scroll is not how
     * it was read: the ninth level lasts only as long as the reading, and
     * what it threw lands afterwards as hard as the reader's own mage level
     * makes it — once over for a reader who is no mage at all.
     */
    private fun landsAt(whose: PartySlot, from: CastFrom, castAt: Int): Int = when (from) {
        is CastFrom.AScroll -> _state.value.game.championIn(whose)
            ?.let { SpellBook.casterLevel(it, Discipline.MAGE) }
            ?: 1
        is CastFrom.TheBook -> castAt
    }

    /**
     * What casting [spell] costs [whose]: a scroll's hand rests, and the
     * book's place is used up and the book rests. Either way the words may
     * give a hidden caster away.
     */
    private fun spend(whose: PartySlot, spell: Spell, from: CastFrom) {
        when (from) {
            is CastFrom.AScroll -> {
                _state.update { it.copy(game = it.game.handCast(whose, from.hand, spell)) }
                keepHandsRecovering()
            }

            is CastFrom.TheBook -> {
                val book = openBook?.takeIf { it.whose == whose }?.cast() ?: return
                openBook = book
                _state.update {
                    val heard = if (spell.givesTheCasterAway) it.game.seenAgain(whose) else it.game
                    it.copy(game = heard.withChampion(whose) { champion -> champion.withBook(book) })
                }
                restTheBook(whose)
            }
        }
    }

    /** A scroll or wand read out of the hand, which may leave it empty; a book is not. */
    private fun readOut(whose: PartySlot, from: CastFrom) {
        if (from !is CastFrom.AScroll) return
        itemTypes?.let { types ->
            _state.update { it.copy(game = it.game.castOutOf(whose, from.hand, types, game.spells)) }
        }
    }

    /**
     * A lasting spell settled on the champion who was pointed at.
     *
     * Refused where it is already on them, and where there is nothing of them
     * left to help — somebody past raising or turned to stone takes nothing
     * from an aid. Either way the scroll stays in the hand.
     */
    private fun settleItOn(waiting: WaitingCasting, whom: PartySlot, pointedAt: Champion) {
        if (!pointedAt.canBeHurt || (waiting.spell == Spell.SLOW_POISON && !pointedAt.poisoned)) {
            say(SpellMessages.ofNoUseTo(pointedAt.name))
            viewModelScope.launch { playTrack(WARNING) }
            drawWords()
            return
        }

        val settled = _state.value.game.spellBegunOn(
            spell = waiting.spell,
            whom = whom,
            by = waiting.caster,
            casterLevel = casterLevel(waiting.caster, waiting.from),
        )

        if (settled == null) {
            say(SpellMessages.alreadyUnder(pointedAt.name, waiting.spell.calledIt))
            viewModelScope.launch { playTrack(WARNING) }
            drawWords()
            return
        }

        sayOf(waiting.caster) { SpellMessages.casts(it, waiting.spell.calledIt) }

        // A suit of conjured armour laid on somebody already better armoured
        // is spent all the same and gone at once, and saying so is the only
        // sign that it bought nothing.
        val (after, wasted) = settled.armourThatStoppedHelpingDropped()
        wasted.firstOrNull()?.spell?.holdsArmourClassAt?.let { held ->
            say(SpellMessages.alreadyBetterArmoured(pointedAt.name, held.forSomeone(pointedAt)))
        }

        _state.update { it.copy(game = after) }
        spend(waiting.caster, waiting.spell, waiting.from)
        keepTheSpellsRunning()

        // Read last, because reading it is what may take it out of the hand.
        readOut(waiting.caster, waiting.from)

        game.spells.heardAs(waiting.spell)?.let { heard -> viewModelScope.launch { playTrack(heard) } }
        casting = viewModelScope.launch {
            showTheSparksOverTheParty(over = whom)

            askTheSquareAbout(waiting.spell)
        }
    }

    /**
     * The whole casting, now that there is somebody to cast it on: the words,
     * the scroll, the hand's rest, and what it gives back.
     *
     * Somebody already whole is told so and the casting is turned down rather
     * than spent — the scroll stays in the hand, which is the answer to
     * pointing at the wrong champion.
     */
    private fun castItOn(whom: PartySlot) {
        val waiting = castingWaitingOnAnAnswer ?: return
        castingWaitingOnAnAnswer = null

        val world = _state.value.game
        val caster = world.championIn(waiting.caster) ?: return
        val pointedAt = world.championIn(whom) ?: return

        // The scroll can have been put away while the question stood, and the
        // hand can have been filled with something else. Either way this is no
        // longer the casting that was asked about.
        val bookMoved = waiting.from is CastFrom.TheBook && openBook?.pickedSpell != waiting.spell
        if (caster.holding(waiting.from.hand) != waiting.reading || !canCastFrom(waiting.caster, waiting.from) || bookMoved) {
            say(SpellMessages.nothingLeftToReadFrom())
            drawWords()
            return
        }

        // A spell that settles on whoever is pointed at goes down a path of
        // its own: it starts running rather than doing something and ending.
        val laidOn = game.spellRules.laidOn(waiting.spell)
        if (laidOn == null) {
            settleItOn(waiting, whom, pointedAt)
            return
        }

        // Asked of the champion and not of the roll. A cure rolls its dice at
        // whoever it is pointed at, hurt or not, so there is nothing in the
        // roll to say whether the casting was worth making.
        if (!laidOn.wouldHelp(pointedAt, _state.value.game)) {
            say(noUseIn(laidOn, pointedAt))
            viewModelScope.launch { playTrack(WARNING) }
            drawWords()
            return
        }

        sayOf(waiting.caster) { SpellMessages.casts(it, waiting.spell.calledIt) }

        _state.update { it.copy(game = it.game.withTheSpellLaidOn(whom, laidOn, caster)) }
        spend(waiting.caster, waiting.spell, waiting.from)
        whatCameOfIt(laidOn, pointedAt, waiting.spell)?.let(::say)

        // Read last, because reading it is what may take it out of the hand.
        readOut(waiting.caster, waiting.from)

        // Heard and seen together, both over the one they were meant for.
        game.spells.heardAs(waiting.spell)?.let { heard -> viewModelScope.launch { playTrack(heard) } }
        casting = viewModelScope.launch {
            showTheSparksOverTheParty(over = whom)

            askTheSquareAbout(waiting.spell)
        }
    }

    /**
     * What is said once the spell has worked, or nothing. A lifted curse says
     * nothing: what shows it is the sword coming out of the hand, and its true
     * name on it afterwards.
     */
    private fun whatCameOfIt(
        laidOn: LaidOnAChampion,
        whom: Champion,
        spell: Spell,
    ): String? = when (laidOn) {
        is LaidOnAChampion.Mends -> SpellMessages.mended(whom.name)
        is LaidOnAChampion.Lifts -> SpellMessages.liftedFrom(whom.name, spell.calledIt)
        LaidOnAChampion.Raises -> SpellMessages.raised(whom.name)
        LaidOnAChampion.Uncurses -> null
        LaidOnAChampion.Dispels -> SpellMessages.dispelledFrom(whom.name)
    }

    /**
     * Why pointing this spell at that champion would do nothing for them.
     *
     * Each refusal names the thing they have not got rather than saying the
     * spell failed: a party who read a cure for poison over somebody hale
     * want to know it was the wrong champion, not that the scroll was bad.
     */
    private fun noUseIn(laidOn: LaidOnAChampion, whom: Champion): String = when (laidOn) {
        is LaidOnAChampion.Mends ->
            if (whom.deadForGood) SpellMessages.beyondMending(whom.name)
            else SpellMessages.alreadyWhole(whom.name)

        is LaidOnAChampion.Lifts -> when (laidOn.what) {
            Ailment.POISON -> SpellMessages.notPoisoned(whom.name)
            Ailment.BEING_STONE -> SpellMessages.notStone(whom.name)
        }

        LaidOnAChampion.Raises ->
            if (whom.race == Race.ELF) SpellMessages.noElfIsRaised(whom.name)
            else SpellMessages.notDead(whom.name)

        LaidOnAChampion.Uncurses -> SpellMessages.nothingCursed(whom.name)

        // never turned down
        LaidOnAChampion.Dispels -> ""
    }

    /** A mending nobody was pointed at, which costs nothing and is not cast. */
    /**
     * The question dropped, costing nothing at all.
     *
     * Deliberate, and ours: thinking better of a casting is free. Neither the
     * scroll nor the hand's rest is spent, so pointing at nobody leaves the
     * party exactly as they were and the scroll can be read again at once.
     *
     * The alternative is to charge the hand for having been opened, which
     * makes the question itself a cost and turns a misclick into a lost turn
     * in a fight. If this is ever changed, that is what changes with it.
     */
    private fun letTheCastingGo() {
        if (castingWaitingOnAnAnswer == null) return
        castingWaitingOnAnAnswer = null
        say(SpellMessages.castOnNobody())
        drawWords()
    }

    /**
     * A spell put in the air, going the way the party face.
     *
     * It leaves from the caster's own quarter of the square, the way a thrown
     * thing does. Which quarter is not how it is drawn — a conjured bolt is
     * drawn down the middle whoever cast it — but it is what decides who a
     * spell that takes either side comes back through.
     *
     * How hard it lands is [casterLevel]'s doing, see [landsAt].
     */
    private fun loose(whose: PartySlot, thrown: ThrownSpell, casterLevel: Int) {
        val party = _state.value.game.party

        _state.update {
            it.copy(
                game = it.game.inTheAir(
                    Projectile(
                        what = null,
                        at = party.position,
                        place = whose.standsIn.onASquareFacing(party.facing),
                        going = party.facing,
                        squaresLeft = thrown.flies.reach,
                        thrownBy = Projectile.Thrower.AChampion(whose),
                        harm = thrown.dealtBy(casterLevel),
                        spell = thrown.flies,
                    ),
                ),
            )
        }
    }

    /**
     * Every square that already has a monster standing on it is told so, as
     * the floor is peopled.
     *
     * Weight is weight whether it walked there or was placed there, and most
     * of them were placed: a floor arrives with its monsters already standing
     * about, and one that came into being on a plate is holding it down before
     * anybody has seen the square.
     *
     * These are run here rather than through [runTriggersAt] because they have
     * to be finished with before the floor is drawn: what they hold down is
     * part of the room the party walk into, and [runTriggersAt] queues a run
     * to happen after the arrival rather than before it.
     */
    private suspend fun monstersFoundStandingSomewhere(inf: Inf) {
        val runner = scriptRunner ?: return

        _state.value.game.monsters
            .map { it.location }
            .distinct()
            .filter { at ->
                inf.triggers.any {
                    it.location == at && it.flags.reactsTo(ScriptEvent.A_MONSTER_ARRIVED)
                }
            }
            .forEach { at ->
                Logger.d(TAG) { "Something is already standing on $at" }

                val began = _state.value.game
                val run = runner.onEvent(
                    triggers = inf.triggers,
                    event = ScriptEvent.A_MONSTER_ARRIVED,
                    state = began,
                    stage = stage,
                    at = at,
                )
                _state.update {
                    it.copy(
                        game = run.state
                            .withWhoeverStandsThere(it.game)
                            .withChampionsItLeftAlone(began, it.game)
                            .asAScriptLeaves(it.game),
                    )
                }
            }
    }

    private fun runTriggersAt(
        at: Location,
        event: ScriptEvent,
        used: ItemIndex? = null,
        /**
         * Whether the floor set this off rather than anybody: see
         * [ScriptTimer]. Such a run that changes nothing leaves no trace at
         * all — neither a line nor a frame.
         */
        byItself: Boolean = false,
        /** Which spell was cast, where the event is one being cast. */
        cast: Spell? = null,
    ): Boolean {
        val inf = _state.value.inf ?: return false
        val runner = scriptRunner ?: return false

        // A square with no answer to this is not a reason to stop the script
        // that is running. Asking is cheap and constant: a monster pacing an
        // empty corridor raises an event on every square it crosses, and every
        // one of those would otherwise take down whatever the party are
        // watching before it had drawn a frame.
        val answered = inf.triggers.any { it.location == at && it.flags.reactsTo(event) }
        if (!answered) return false

        val setOffIn = gamesBegun
        playing.next {
            if (gamesBegun != setOffIn) return@next
            scriptHasTheParty = false
            val began = _state.value.game
            val run = runner.onEvent(
                triggers = inf.triggers,
                event = event,
                state = began,
                stage = stage,
                at = at,
                used = used,
                cast = cast,
                byItself = byItself,
            )
            if (gamesBegun != setOffIn) return@next

            // Whatever the script left on screen goes with it. Scripts end
            // without closing the box they last wrote in — the one that walks
            // the party downstairs says so and changes level on the next
            // instruction — and a box with nothing to click cannot be got rid
            // of by the player.
            val wasSaying = _state.value.dialog != null
            val stood = _state.value.game
            if (wasSaying) silenceEffects()
            _state.update {
                it.copy(
                    game = run.state
                        .withWhoeverStandsThere(it.game)
                        .withChampionsItLeftAlone(began, it.game)
                        .asAScriptLeaves(it.game)
                        .blowsShown(run.hurt),
                    dialog = null,
                )
            }
            speaker = null

            // A script can win the game, and the party are not let go on the
            // floor it was won on: they are held until the new game lets them go.
            if (run.state.theEndingIsOwed) return@next

            scriptHasTheParty = false
            scriptIsSpeaking = false

            // A level is not only won by fighting: the eleventh floor gives one
            // for a kindness, and it has to be said aloud like any other.
            announceAnyLevelGained(stood.champions, _state.value.game.champions)

            if (run.hurt.isNotEmpty()) letTheDamageFade()
            heardTakingIt(stood.champions, _state.value.game.champions)

            // A script kills as readily as a monster — the lightning on the
            // twelfth takes the whole party where they stand — so the same
            // question is asked here as after a turn of the clock.
            if (theyAreLost()) return@next

            val change = run.changeLevel
            if (change == null) {
                if (run.worthNoticing(before = stood, byItself = byItself, aBoxWasUp = wasSaying)) {
                    drawViewPort()
                }
            } else {
                Logger.i(TAG) {
                    "Changing to level ${change.level} sublevel ${change.subLevel} " +
                        "at ${change.location}"
                }
                // The bank goes with the level, so whatever is still sounding
                // belongs to a floor the party has left.
                audioSink.stopAll()
                sounding = null
                onVmpSelected(
                    name = "LEVEL${change.level}.INF",
                    subLevel = change.subLevel,
                    playerX = change.location.x,
                    playerY = change.location.y,
                    direction = change.direction,
                    walkingIn = true,
                )
            }
        }
        return true
    }

    /**
     * Plays a numbered track out of whichever bank the sublevel the party is
     * standing in names.
     *
     * The number alone does not say what will be heard: each level names its
     * own bank, and the same number is a different recording from one floor to
     * the next. A bank that has nothing under that number is not a fault —
     * the forest has no voice for someone who is not out there.
     *
     * There are four ways of playing nothing, and from outside they all look
     * the same: a speaker working perfectly and a track nobody rendered are
     * both silence. Each says which one it was, so the difference can be read
     * rather than guessed at.
     *
     * @param alongside whether this may sound over whatever is still playing
     *   rather than taking its place. For the few effects written to be heard
     *   together: a pair meant as one noise is two clicks if the second stops
     *   the first.
     * @param from which bank to take it out of, for the one scene that is not
     *   played on a floor and so has no floor's bank to use. Everything else
     *   takes the bank of the sublevel the party are standing in.
     */
    private suspend fun playTrack(
        track: TrackIndex,
        volume: Volume = Volume.FULL,
        alongside: Boolean = false,
        from: SoundBank? = null,
    ) {
        if (!_state.value.preferences.sounds) {
            Logger.d(TAG) { "Not playing $track: sounds are switched off" }
            return
        }

        // Too far off is not heard quietly, it is not heard. One effect holds
        // the voice at a time (below), so starting a silent one would take it
        // from whatever is sounding nearby.
        if (volume == Volume.SILENT) {
            Logger.d(TAG) { "Not playing $track: too far off to be heard" }
            return
        }

        val bank = from ?: run {
            val inf = _state.value.inf ?: run {
                Logger.d(TAG) { "Not playing $track: no level loaded" }
                return
            }
            val named = inf.subLevels.getOrNull(_state.value.subLevel)?.sound ?: run {
                Logger.d(TAG) { "Not playing $track: sublevel has no sound bank" }
                return
            }
            SoundBank(named)
        }

        val clip = soundRepository.clip(bank, track)
            .onFailure { Logger.d(TAG) { "Not playing $track: $bank has nothing under it" } }
            .getOrNull() ?: return

        // One effect at a time. The chip the banks were written for had nine
        // voices and a new program took them over, so nothing could pile up on
        // it; here nothing stops it, and a level whose scripts hand out
        // seventeen second drones turns a walk into one long chord.
        //
        // Which leaves nowhere for the handful of effects written to be heard
        // at once, so those say so and are let through. What they start is not
        // held onto: it is short, and stopping it is what they are avoiding.
        if (alongside) {
            audioSink.play(clip, volume)
            return
        }

        sounding?.stop()
        sounding = audioSink.play(clip, volume)
    }

    /**
     * The screen, from a running script's side.
     *
     * A script draws, waits and asks where it stands, so this is what it draws
     * on, what holds its pauses, and what its question is put up as.
     */
    private val stage = object : ScriptStage {

        override val pageOnShow: PartySlot? get() = sheetOnShow?.slot

        override suspend fun show(world: GameState) {
            _state.update { it.copy(game = world.withWhoeverStandsThere(it.game)) }
            drawViewPort()
        }

        override fun takesTheParty() {
            scriptHasTheParty = true
        }

        /**
         * A page or the camp menu comes down before a set piece begins, and
         * the field is drawn again without it — the whole screen is one
         * picture, so what a set piece paints over would otherwise be painted
         * over an open page.
         *
         * A rest is broken rather than covered up. The loop that runs one puts
         * its menu back on every hour, so taking the menu away and leaving the
         * rest going would raise it again over the set piece an hour later.
         */
        override suspend fun takesTheScreen() {
            sleeping?.cancel()
            sleeping = null
            sleepingOnHungry = null

            if (_state.value.sheet == null && _state.value.menu == null) return

            _state.update { it.copy(sheet = null, menu = null) }
            drawViewPort()
        }

        /**
         * A script's sound outlives the script, which is over long before the
         * clip it asked for has been fetched and played: a lever thrown on the
         * way past would otherwise lose its click halfway through.
         */
        override suspend fun play(track: TrackIndex, volume: Volume) {
            viewModelScope.launch { playTrack(track, volume) }
        }

        /**
         * The box a question would be asked in, with no question in it: the
         * script has written a line and will hold the screen while it is read.
         */
        override suspend fun say(speech: ScriptSpeech) {
            val inf = _state.value.inf ?: return

            if (speech.boxJustDrawn) {
                standingInTheBox = emptyList()
                linesReadInTheBox = 0
            }

            if (speech.isEmpty) {
                silenceEffects()
                _state.update { it.copy(dialog = null) }
                speaker = null
                standingInTheBox = emptyList()
                linesReadInTheBox = 0
                drawWords()
                return
            }

            val spoken = (standingInTheBox + speech.said.mapNotNull { inf.message(it) })
                .filter { it.isNotBlank() }
                .joinToString("\n") { it.spokenBy(whoeverSpeaks()) }

            // With no box open the line belongs on the bar along the bottom,
            // which is where a script talks to the party when nobody is
            // speaking to them.
            if (speech.scene.isEmpty()) {
                _state.update {
                    it.copy(
                        dialog = null,
                        messages = (it.messages + PlayField.Message(spoken, speech.colour))
                            .takeLast(MESSAGES_KEPT),
                    )
                }
                speaker = null
                drawWords()
                return
            }

            // Nothing here is read off, so nothing may be held back: the box
            // has scrolled and shows the end of what has been said.
            val shown = font?.let {
                DialogueScene.standingInTheBox(
                    text = spoken,
                    font = it,
                    readOff = DialogueScene.ReadOff.TheStripBelow,
                    canBeReadOff = false,
                ).first
            } ?: spoken

            scriptIsSpeaking = true
            _state.update {
                it.copy(
                    dialog = DialogPrompt(
                        scene = sceneFor(
                            scene = speech.scene,
                            text = shown,
                            buttonLabels = emptyList(),
                            waitsToBeRead = false,
                        ),
                    )
                )
            }
            drawWords()
        }

        // A gap in the interpreter is the log's business and not the bar's.
        // Written on the bar it outlives the square that caused it — the bar
        // keeps its lines across steps, across levels and into the save — so a
        // notice from one floor is still sitting there on the next, read as
        // coming from wherever the party now stand. The runner logs it with
        // the level, the square and the whole instruction, which is what
        // anybody going to write it needs anyway.

        override suspend fun hold(ticks: Ticks) = tick(ticks)

        /**
         * The archway, put up whole and then opened a step at a time.
         *
         * It stands over the view rather than in a box, so the view is drawn
         * again for every step of it — which is what the arch is drawn on top
         * of, and what is left when it goes.
         */
        override suspend fun strikesALightningColumn() {
            try {
                repeat(ALightningColumn.FRAMES) {
                    lightningShowing = ALightningColumn(firstMirrored = Dice.random.roll(1, 2, -1) == 1)
                    drawViewPort()
                    hold(ALightningColumn.A_FRAME)
                }
            } finally {
                lightningShowing = null
                drawViewPort()
            }
        }

        override suspend fun playsXanatharsDeath() {
            val (dying, crumbling, glass) = XanatharsDeath.Sheet.entries.map { pictureCalled(it.file) }
            if (dying == null || crumbling == null || glass == null) {
                notImplemented("Xanathar's death, whose pictures would not load")
                return
            }

            try {
                XanatharsDeath.STEPS.forEachIndexed { at, step ->
                    xanatharDying = XanatharsDeath.Drawing(XanatharsDeath.showingAt(at), dying, crumbling, glass)
                    drawViewPort()
                    step.sounds.forEach { track ->
                        viewModelScope.launch { playTrack(track, alongside = true) }
                    }
                    hold(step.holds)
                }
            } finally {
                xanatharDying = null
                drawViewPort()
            }
        }

        override suspend fun opensThePortal() {
            val arch = pictureCalled("PORTALA.CPS")
            val through = pictureCalled("PORTALB.CPS")

            if (arch == null || through == null) {
                notImplemented("the archway, whose pictures would not load")
                return
            }

            suspend fun draw(step: ThePortal.Step) {
                portalShowing = ThePortal.Showing(step, arch, through)
                drawViewPort()
                step.sounds.forEach { track ->
                    viewModelScope.launch { playTrack(track, alongside = true) }
                }
            }

            try {
                // It appears shut and entire, and stands so before it stirs.
                draw(ThePortal.Step(arch = 0, showing = null))
                ThePortal.AS_IT_APPEARS.forEach { track ->
                    viewModelScope.launch { playTrack(track, alongside = true) }
                }
                hold(ThePortal.BEFORE_IT_STIRS)

                ThePortal.OPENS.forEach { step ->
                    draw(step)
                    hold(ThePortal.A_STEP)
                }
            } finally {
                // Whatever stopped it, the arch does not stay on the screen.
                portalShowing = null
                drawViewPort()
            }
        }

        override suspend fun ask(question: ScriptQuestion): DialogAnswer {
            Logger.i(TAG) { "Script is showing text ${question.textId} with ${question.buttons}" }
            scriptIsSpeaking = true

            return awaiting.ask { showDialog(question) }.also {
                // An answered question leaves the box drawn again behind it, so
                // whatever is said to the answer is said on a clean one rather
                // than under the question it answers. A speech leaves it
                // standing instead — see ScriptQuestion.boxDrawnAgainAfter.
                if (question.boxDrawnAgainAfter) {
                    standingInTheBox = emptyList()
                    linesReadInTheBox = 0
                }
            }
        }
    }

    /**
     * A script stopped to ask something. The speech comes from TEXT.DAT and
     * the button words from the level's own messages.
     *
     * @return whether the script waits for this to be clicked.
     */
    private suspend fun showDialog(question: ScriptQuestion): Boolean {
        val inf = _state.value.inf ?: return false

        val speech = question.textId
            ?.let { asked ->
                dialogueTextRepository.text(asked)
                    .onFailure { Logger.e(it) { "No dialogue text $asked" } }
                    .getOrNull()
            }
            ?: question.spoken?.let { DialogueText(listOf(it)) }
            ?: DialogueText.EMPTY

        val labels = question.words.ifEmpty { question.buttons.mapNotNull { inf.message(it) } }

        val clickable = question.hasSomethingToClick(labels)

        // A speech written in pages is read a page at a time, but only where
        // there is something to press: with no button the whole of it is said
        // at once and the last page is what is left standing.
        val (saidNow, stillToSay) = DialogueScene.whatIsReadFirst(speech.pages, clickable)

        // the party's own line goes in the box above what it answers
        val spoken = (standingInTheBox + question.said.mapNotNull { inf.message(it) } + saidNow)
            .filter { it.isNotBlank() }
            .joinToString("\n") { it.spokenBy(whoeverSpeaks()) }


        // The box is written on from where it was last read, never from the
        // top of the conversation. What is left over is read off a boxful at
        // a time where there is a button, and where there is none the box has
        // simply scrolled to the end of what was said.
        val boxfuls = font?.let {
            DialogueScene.boxfulsLeft(
                text = spoken,
                font = it,
                readOff = DialogueScene.ReadOff.TheStripBelow,
                alreadyRead = linesReadInTheBox,
                // with nothing to press no page is turned, so the box scrolls
                aTurnedPageStartsEmpty = clickable && game.playField.aTurnedPageStartsEmpty,
            )
        } ?: listOf(spoken)

        val shown = if (clickable) boxfuls.first() else boxfuls.last()
        val overflow = if (clickable) boxfuls.drop(1) else emptyList()

        // What stands in the box is what is on the screen, and all of it has
        // been read. Whatever is said next is written on after it.
        standingInTheBox = listOf(shown)
        linesReadInTheBox = font
            ?.let { DialogueScene.linesOf(shown, it, DialogueScene.ReadOff.TheStripBelow) }
            ?: 0

        val unread = overflow + stillToSay

        _state.update {
            it.copy(
                dialog = DialogPrompt(
                    scene = sceneFor(
                        scene = question.scene,
                        text = shown,
                        buttonLabels = when {
                            unread.isNotEmpty() -> listOf(MORE)
                            clickable -> labels
                            else -> emptyList()
                        },
                        waitsToBeRead = unread.isNotEmpty() || question.waitsToBeRead,
                        met = question.met,
                        figures = question.figures,
                    ),
                    unread = unread,
                    buttons = labels,
                    waitsToBeRead = question.waitsToBeRead,
                )
            )
        }
        drawWords()

        return unread.isNotEmpty() || clickable
    }

    /**
     * Whoever the party have run into, standing in the view while they speak.
     *
     * They are not one of the pictures a level names: everybody the dungeon
     * holds is cut from one sheet, at their own size, and stands on the floor
     * of the view rather than inside the frame a speaker is framed in.
     */
    private suspend fun whoeverIsMet(npc: NpcId): DialogueScene.Picture? {
        val meeting = NpcMeeting.called(npc) ?: return null
        val sheet = pictureCalled(NpcMeeting.SHEET) ?: return null

        return DialogueScene.Picture(
            cps = sheet,
            sourceLeft = 0,
            sourceTop = meeting.standing.sourceTop,
            goes = meeting.standing.inTheView(),
        )
    }

    /**
     * Turns the script's drawing instructions into something the play field can
     * put on screen.
     *
     * Speakers are packed four to a file, and the instruction's x and y name the
     * corner to cut out — x in units of eight pixels, as the file counts
     * them — and its rect says which of the two places it goes.
     */
    private suspend fun sceneFor(
        scene: List<Dialog>,
        text: String,
        buttonLabels: List<String>,
        waitsToBeRead: Boolean,
        readOff: DialogueScene.ReadOff.Written = DialogueScene.ReadOff.TheStripBelow,
        met: NpcId? = null,
        figures: List<MetFigure> = emptyList(),
    ): DialogueScene {
        val font = font ?: return DialogueScene(null, null, emptyList(), emptyList())

        val instruction = scene.filterIsInstance<Dialog.DisplayPicture>().lastOrNull()
        val portrait = if (figures.isNotEmpty()) {
            figures.first().let { figure -> pictureCalled(figure.sheet)?.let(figure::drawnFrom) }
        } else if (met != null) {
            whoeverIsMet(met)
        } else if (instruction == null) {
            // a reply draws no one: whoever is speaking stays up while they talk
            speaker
        } else {
            pictureCalled("${instruction.pictureName.uppercase()}.CPS")
                ?.let { cps ->
                    DialogueScene.Picture(
                        cps = cps,
                        sourceLeft = instruction.x * ViewPort.TILE_SIZE,
                        sourceTop = instruction.y,
                        goes = DialogueScene.PictureFrame.of(instruction.rect),
                    )
                }
        }
        speaker = portrait

        return DialogueScene.layout(
            frame = dialogueFrame,
            portrait = portrait,
            text = text,
            buttonLabels = buttonLabels,
            font = font,
            waitsToBeRead = waitsToBeRead,
            readOff = readOff,
            waitButton = game.playField.waitButton,
            alsoStanding = figures.drop(1).mapNotNull { figure -> pictureCalled(figure.sheet)?.let(figure::drawnFrom) },
        )
    }

    /**
     * The file a script draws its pictures from, kept from one to the next.
     *
     * An animation is a run of frames cut from a single sheet, a fifth of a
     * second apart, and unpacking that sheet again for every frame is most of
     * the time between them.
     */
    private suspend fun pictureCalled(name: String): Cps? {
        drawnFrom?.let { (called, cps) -> if (called == name) return cps }

        val cps = cpsRepository.loadCps(name)
            .onFailure { error -> Logger.e(error) { "No picture $name" } }
            .getOrNull()

        drawnFrom = cps?.let { name to it }
        return cps
    }

    /** Puts the next part of a speech up, without letting the script move on. */
    private fun turnThePage(dialog: DialogPrompt) {
        val unread = dialog.unread.drop(1)

        // turning a page empties the box and writes on from there, so the page
        // being read is the whole of what stands in it
        standingInTheBox = listOf(dialog.unread.first())
        linesReadInTheBox = font
            ?.let { DialogueScene.linesOf(dialog.unread.first(), it, dialog.readOff) }
            ?: 0

        viewModelScope.launch {
            _state.update {
                it.copy(
                    dialog = dialog.copy(
                        scene = sceneFor(
                            scene = emptyList(),
                            text = dialog.unread.first(),
                            buttonLabels = if (unread.isEmpty()) dialog.buttons else listOf(MORE),
                            waitsToBeRead = unread.isNotEmpty() || dialog.waitsToBeRead,
                            readOff = dialog.readOff,
                        ).copy(alsoStanding = dialog.scene.alsoStanding),
                        unread = unread,
                    )
                )
            }
            renderViewPort()
        }
    }

    private fun onDialogAnswered(answer: DialogAnswer) {
        val dialog = _state.value.dialog ?: return

        if (dialog.unread.isNotEmpty()) {
            turnThePage(dialog)
            return
        }

        _state.update { it.copy(dialog = null) }

        // A script draws whatever follows its own question. Nothing follows a
        // page read off a thing that was picked up, so without this the box
        // would stay on screen until something else happened to draw.
        if (!awaiting.answer(answer)) drawWords()
    }

    private fun onDirectionChanged(direction: Direction) {
        _state.update { it.copy(game = it.game.partyTurnedTo(direction)) }
        renderViewPort()
    }

    private fun renderViewPort() {
        viewModelScope.launch { drawViewPort() }
    }

    /** Draws the view and waits for it, so a script can hold what it put up. */
    private suspend fun drawViewPort() {
        val inf = _state.value.inf ?: return
        val level = levelNumber(inf.name)
        val wallAt = { at: Location, side: WallSide -> _state.value.game.wall(level, at, side) }

        val sub = followTheWalls(inf, wallAt)
        val sublevel = inf.subLevels[sub]

        _state.update {
            val mapped = it.game.visiting(level, party.position)
            it.copy(game = mapped, visited = mapped.visited(level))
        }

        viewConeRepository.renderPosition(
            items = _state.value.game.items,
            monsters = _state.value.game.monsters
                .inSight(sublevel.monsters, _state.value.game.seesTheHidden),
            sublevel = sublevel,
            playerX = party.position.x,
            playerY = party.position.y,
            direction = party.facing,
            wallAt = wallAt,
            pulse = pulse,
            fromTheBottomUp = _state.value.game.fromTheBottomUp,
            holding = _state.value.game.inHand.takeIf { it.isSomething },
            inFlight = _state.value.game.inFlight,
            bursting = _state.value.game.bursting,
            sparkling = _state.value.game.sparkling,
            vortex = _state.value.game.vortex,
            flames = _state.value.game.flames,
            lightning = lightningShowing,
        ).onSuccess { viewPort ->
            drawn = viewPort
            paint(viewPort, sublevel.palette)
        }.onFailure {
            Logger.e(it) { "Error while rendering position" }
        }

        keepFlickering(teleportersInView(party.position, party.facing, wallAt).isNotEmpty())
        keepDoorsGoing(_state.value.game.swinging.isNotEmpty())

        // A fight can start without the party doing anything: level 5's scene
        // rouses the pair itself once they choose to attack. Asking here means
        // every way of starting one winds the clock, rather than each having
        // to remember to.
        keepTheFightGoing()
    }

    /**
     * Which sublevel to draw, having let the walls in sight correct it.
     *
     * Only walking through one can put the party somewhere no script sent
     * them, so this is asked only while walls are passable. In an ordinary
     * game the sublevel is whatever sent the party here said it was, and
     * guessing it from the walls is not a safer answer than that one — it is
     * a worse one. Where a sublevel maps every wall another maps and more, a
     * single glimpse of a wall only the second draws moves the party to it,
     * and nothing ever moves them back: every monster of the floor they left
     * then stands there undrawn, in a corridor that looks empty.
     */
    private fun followTheWalls(inf: Inf, wallAt: (Location, WallSide) -> Maz.WallType): Int {
        if (!debugging.wallsArePassable.value) return _state.value.subLevel

        val was = _state.value.subLevel
        val showing = inf.subLevelShowing(
            showing = was,
            sight = wallsInSight(party.position, party.facing, wallAt),
        )

        if (showing != was) {
            Logger.i(TAG) { "The walls at ${party.position} are sublevel $showing, not $was" }
            _state.update { it.copy(subLevel = showing) }
        }
        return showing
    }

    /**
     * A teleporter in sight is the one thing on screen that moves without the
     * party doing anything, so it needs a clock of its own — and must not have
     * one when there is none in sight, or the scene is redrawn for ever.
     */
    private fun keepFlickering(anyInSight: Boolean) {
        if (anyInSight == (flickering?.isActive == true)) return

        flickering?.cancel()
        flickering = if (!anyInSight) {
            null
        } else {
            viewModelScope.launch {
                while (true) {
                    tick(TELEPORTER_PULSE)
                    // a script owns the screen while it runs, and draws the
                    // frames it wants seen itself
                    if (playing.running) continue

                    pulse = pulse.next
                    drawViewPort()
                }
            }
        }
    }

    /**
     * Puts a script's words up over the view already on screen.
     *
     * Writing does not redraw the world, and must not: a script writes as the
     * party arrive somewhere they are about to be taken out of, and the view
     * from a staircase they are walking into is not a view anyone is meant to
     * see.
     */
    private fun drawWords() {
        val inf = _state.value.inf ?: return
        val viewPort = drawn ?: return

        paint(viewPort, inf.subLevels[_state.value.subLevel].palette)

        // A box going up stops the floor and a box coming down has to start it
        // again, and the words are what is redrawn either way. Drawing the
        // view would do it too, but a box is taken down without redrawing the
        // view — that is the whole point of writing over it — so nothing else
        // here would wind the clock again and the dungeon would stay stopped
        // for the rest of the game.
        keepTheFightGoing()
    }

    private fun paint(viewPort: ViewPort, palette: Palette) {
        // A scene that has taken the whole screen keeps it. The play field is
        // still being redrawn behind one for a second or two after it starts —
        // a blow's flash and the numbers on the portraits each fade on a clock
        // of their own, and both end in a redraw — and every one of those
        // would otherwise be a frame of dungeon in the middle of the ending.
        if (theScreenIsGivenOver) return

        val background = playFieldBackground
        val decorations = decorations

        val image = if (background != null && decorations != null) {
            PlayField(
                background = background,
                decorations = decorations,
                palette = palette,
                font = font,
                menuFont = menuFont,
                invent = invent,
                itemIcons = carriedItemIcons,
                itemTypes = itemTypes,
                thrown = thrownShapes,
                itemShapes = game.itemShapes,
                fieldLayout = game.playField,
                spells = game.spells,
                preferences = _state.value.preferences,
            )
                .render(
                    viewPort = viewPort,
                    direction = party.facing,
                    dialogue = _state.value.dialog?.scene,
                    messages = _state.value.messages,
                    party = roster,
                    portraits = portraits,
                    metPortraits = metPortraits,
                    menu = _state.value.menu,
                    sheet = openSheet(),
                    carrying = { _state.value.game.item(it) },
                    recovering = { whose, hand -> _state.value.game.isRecovering(whose, hand) },
                    charged = { whose, hand -> _state.value.game.running.chargeOn(whose, hand)?.looksLike },
                    reporting = { whose, hand -> _state.value.game.reportIn(whose, hand) },
                    hurt = { whose -> _state.value.game.damageShownOn(whose) },
                    swapping = _state.value.swapping
                        ?.takeIf { !_state.value.swapShowing },
                    portal = portalShowing,
                    xanatharsDeath = xanatharDying,
                    shielded = _state.value.game.partyShielded,
                    underASpell = { whom -> _state.value.game.running.framedRed(whom) },
                    framedYellow = { whom -> _state.value.game.running.framedYellow(whom) },
                    unseen = { whom -> _state.value.game.running.unseen(whom) },
                    magicShowing = _state.value.game.magicIsShowing,
                    sparksOverTheParty = _state.value.game.sparklingOverTheParty,
                    book = openBook,
                    bookResting = openBook?.whose in restingBooks,
                )
                .also {
                    lastScreen = it
                    fadedScreen = null
                }
                .toImageBitmap()
        } else {
            // the frame art failed to load; still show the raw view
            viewPort.toImageBitmap()
        }
        _state.update { it.copy(viewPort = image, held = heldIcon(palette)) }
    }

    /**
     * The icon of whatever is being held, which the screen draws under the
     * pointer. It is not part of the play field: it is over everything and
     * moves without anything else changing.
     */
    private fun heldIcon(palette: Palette): ImageBitmap? {
        val icons = carriedItemIcons ?: return null
        val held = _state.value.game.held ?: return null

        val colours = icons.palette ?: palette
        val icon = icons.itemIcon(held.icon)
            .let {
                if (_state.value.game.magicIsShowing && held.magical) it.tintedAsMagical(colours)
                else it
            }

        return icon.toImageBitmap(colours)
    }

    private fun onStrafe(left: Boolean) {
        val direction = party.facing
        val sideways = if (left) {
            Direction.entries[(direction.ordinal + 3) % Direction.entries.size]
        } else {
            Direction.entries[(direction.ordinal + 1) % Direction.entries.size]
        }
        onWalked(sideways)
    }

    private fun onMoveForward() {
        onWalked(party.facing)
    }

    private fun onMoveBackwards() {
        onWalked(party.facing.turnedBy(2))
    }

    private fun onRotateRight() {
        val currentDirection = party.facing
        val directions = Direction.entries
        val currentIndex = directions.indexOf(currentDirection)
        val newIndex = (currentIndex + 1) % directions.size
        onDirectionChanged(directions[newIndex])
    }

    private fun onRotateLeft() {
        val currentDirection = party.facing
        val directions = Direction.entries
        val currentIndex = directions.indexOf(currentDirection)
        val newIndex = (currentIndex - 1 + directions.size) % directions.size
        onDirectionChanged(directions[newIndex])
    }

    sealed class Event {
        data class Initialize(
            val level: String?,
            val startX: Int? = null,
            val startY: Int? = null,
            val startDirection: Direction? = null,
        ) : Event()

        data class DialogAnswered(val answer: DialogAnswer) : Event()
        data class OnLevelSelected(val name: String) : Event()

        /**
         * A floor picked off the Levels screen, with the party already here
         * going to it as they are.
         */
        data class JumpTo(
            val level: String,
            val x: Int?,
            val y: Int?,
            val facing: Direction?,
        ) : Event()

        /** A click in the view, in its own 176 by 120 coordinates. */
        data class ClickedTheView(val x: Int, val y: Int) : Event()

        /**
         * The other click, which uses what a slot holds rather than picking it
         * up: reading what is written on a thing, drinking it, aiming it.
         */
        data class UsedWhatIsAt(val x: Int, val y: Int) : Event()
        data object MoveForward : Event()
        data object MoveBackwards : Event()
        data object StrafeLeft : Event()
        data object StrafeRight : Event()
        data object RotateRight : Event()
        data object RotateLeft : Event()

        /** The bench's own: every hand of the front rank swings at once. */
        data object FrontRankStrikes : Event()
        data object Camp : Event()

        /** A key press, while a save is being named. */
        data class Typed(val typing: Typing) : Event()

        /** A piece of floor named rather than clicked, which is the agent's way of reaching it. */
        data class ReachedInto(val reach: FloorReach) : Event()

        /** What is held, let fly from one side or the other. */
        data class Threw(val fromTheLeft: Boolean) : Event()

        /**
         * Whether this is the party moving themselves, which is the one thing
         * they are made to take their time over. Turning counts: it is a step
         * of the same length, and a fight is danced as much with turns as
         * with steps.
         */
        val isAStep: Boolean
            get() = this is MoveForward || this is MoveBackwards ||
                this is StrafeLeft || this is StrafeRight ||
                this is RotateLeft || this is RotateRight

        /**
         * Whether this is the party acting rather than the game being set up
         * or asked a question. It is what a monster's swing suspends.
         */
        val isTheirOwnDoing: Boolean
            get() = isAStep || this is ClickedTheView || this is UsedWhatIsAt ||
                this is Camp || this is ReachedInto || this is Threw
    }

    /** A question a script is waiting on, drawn as [scene] over the play field. */
    data class DialogPrompt(
        val scene: DialogueScene,
        /**
         * What the speaker has not said yet. While there is more, the button
         * turns the page instead of letting the script carry on.
         */
        val unread: List<String> = emptyList(),
        /** The real buttons, kept aside until the last page is on screen. */
        val buttons: List<String> = emptyList(),
        /** True while the speech is being read rather than answered. */
        val waitsToBeRead: Boolean = false,
        /** Where the pages after the first go up, which is where the first did. */
        val readOff: DialogueScene.ReadOff.Written = DialogueScene.ReadOff.TheStripBelow,
    )

    data class State(
        val inf: Inf? = null,

        /**
         * Which of the level's sublevels the party are in. Nothing in the maze
         * says: a script puts them in one, and walking somewhere no script
         * sent them is settled by [Inf.subLevelShowing].
         */
        val subLevel: Int = 0,

        /** Who has been named to change places, while nobody has been named to. */
        val swapping: PartySlot? = null,

        /**
         * Which half of the flicker the named champion's strip is on: their own
         * name, or the word for what is being done to them.
         */
        val swapShowing: Boolean = true,

        val dialog: DialogPrompt? = null,

        /** The camp menu, if it is open, which owns the screen while it is. */
        val menu: CampMenu? = null,

        /**
         * Whose page is open, if anyone's. It stands where the party boxes go
         * and leaves the rest of the screen alone, so the party can be walked
         * about with a champion's things on show.
         */
        val sheet: CharacterSheet? = null,

        /** What the player has chosen under Camp, which no save carries. */
        val preferences: Preferences = Preferences(),

        /**
         * The bar along the bottom, oldest first. A script writes here when it
         * has no box open, and nothing takes a line off again — the bar scrolls
         * as more arrive.
         */
        val messages: List<PlayField.Message> = emptyList(),

        val viewPort: ImageBitmap? = null,

        /** What is being held, drawn under the pointer rather than on the field. */
        val held: ImageBitmap? = null,

        /** The squares the party have stood on in the sublevel they are in. */
        val visited: Set<Location> = emptySet(),

        /**
         * The world, as the scripts see it. There is one, and it is this: a
         * script is handed it and hands back what it changed.
         */
        val game: GameState = GameState(
            party = PartyState(
                position = GameTitle.EOB2.startingAt,
                facing = GameTitle.EOB2.startingFacing,
            )
        ),

        /** Why the level asked for could not be opened, in place of the dungeon. */
        val cannotOpen: String? = null,
    )

    companion object {
        private const val TAG = "ViewConeDebugViewModel"

        /** More than the bar can show, so a long line still has its history. */
        private const val MESSAGES_KEPT = 8

        /** How long a door rests at each of the positions it slides through. */
        private val DOOR_STEP = Ticks(5)

        /** How long each half of a waiting champion's name flicker lasts. */
        private val SWAP_FLICKER = Ticks(9)

        /** How long an hour of sleep takes to watch. */
        private val AN_HOUR_OF_SLEEP = Ticks(3)

        /** How long a spell learned or a healing cast over a rest stays the last thing said. */
        private const val A_LINE_OF_REST = 80L

        /** How far inside a box or button an agent's click lands, clear of its edge. */
        private const val BOX_INSET = 8

        /** Fine enough to land inside the smallest button a wall has. */
        private const val AIM_STEP = 2

        /** Quarter turns from facing the party's way to facing them. */
        private const val HALF_TURN = 2

        private const val CANNOT_REST_HERE = "You do not feel it is safe to rest here."
        private const val MONSTERS_ARE_NEAR = "You can't rest here, monsters are near."

        private val WALL_BUMP = TrackIndex(29)
        private val EAT = TrackIndex(9)
        private val LEVEL_GAINED = TrackIndex(23)
        private val LEVEL_GAINED_INK = ScriptSpeech.inkOf(1)
        private val DOOR_BUTTON = TrackIndex(6)

        /** What a bottle being emptied sounds like. */
        private val DRINK = TrackIndex(10)

        /**
         * How often the venom takes its bite, and how much. Both transcribed:
         * a flat five, nothing rolled and no saving throw, every 546 ticks —
         * which is about half a minute of playing.
         */
        private val POISON_BITES = Ticks(546)
        private val POISON_TAKES = Damage(5)

        /** And under 32: a weapon swung, whether or not it finds anything. */
        private val SWING = TrackIndex(32)

        /** Something being loosed down a corridor, whoever loosed it. */
        private val LOOSED = TrackIndex(11)

        /** And what it sounds like arriving. */
        private val BURSTING = TrackIndex(35)

        /** A thing that was in the air hitting the floor. */
        private val SOMETHING_LANDED = TrackIndex(18)

        /**
         * A champion taking a wound, and the one that puts them down.
         *
         * Which of the two is heard turns on the same number that decides
         * whether they can ever be raised, so a blow heavy enough to take
         * somebody past it sounds different from the one that only hurt.
         *
         * Neither carries from where the blow came: they belong to the party
         * rather than to the room, so they are not made quieter for distance
         * the way a monster's swing is.
         */
        private val HURT = TrackIndex(21)

        /** Played under a line that refuses something, or says it has ended. */
        private val WARNING = TrackIndex(79)
        private val UNDEAD_TURNED = TrackIndex(95)
        private val EVERYONE_WOUNDED = TrackIndex(108)
        private val PUSHED_BACK = TrackIndex(98)
        private val PUT_DOWN = TrackIndex(22)

        /** The blast a mindflayer throws, which is all there is to notice of it. */
        private val MIND_BLAST = TrackIndex(103)

        /**
         * Set by the twelfth floor when the party agree to its advice, and
         * read only when they die — see [CutScene.THE_TRICK_ON_THE_TWELFTH].
         * One of the flags that belongs to the game rather than to a floor,
         * because the floor that sets it is not the one they die on.
         */
        private val TOOK_THE_TWELFTHS_ADVICE = FlagBit(20)

        /** How long a struck monster is drawn as a silhouette. */
        private val FLASH = Ticks(2)

        /** How long one frame of a monster's swing is held. Transcribed. */
        private val A_SWING_FRAME = Ticks(8)

        private const val BEING_SWUNG_AT = "the party are being swung at"
        private const val STEP_STILL_RUNNING = "the last step is still being taken"
        private const val SPELL_STILL_BEING_CAST = "a spell is still being cast"

        /**
         * The square a floor talks to itself through: a corner of the map
         * nobody can walk onto, click, or throw anything at.
         */
        private val THE_FLOOR_ITSELF = Location(0, 0)

        /**
         * How far into the first turn each of the four groups first acts.
         * Transcribed, and the last two share a start.
         */
        private val WHEN_EACH_GROUP_STARTS = listOf(0, 7, 14, 14)

        /** How many steps before monsters try the other way round a corner. */
        private const val STEPS_BEFORE_SWAPPING = 10

        private const val PLAY_FIELD_CPS = "PLAYFLD.CPS"
        private const val DECORATIONS_CPS = "DECORATE.CPS"
        private const val DIALOGUE_FONT = "FONT6.FNT"

        /** The bigger one the interface is set in. */
        private const val MENU_FONT = "FONT8.FNT"
        private const val PORTRAITS_CPS = "CHARGENA.CPS"
        private const val INVENTORY_CPS = "INVENT.CPS"

        /** Carried items are drawn from a sheet of their own, not the floor's. */
        private const val CARRIED_ITEM_ICONS_CPS = "ITEMICN.CPS"
    }
}
