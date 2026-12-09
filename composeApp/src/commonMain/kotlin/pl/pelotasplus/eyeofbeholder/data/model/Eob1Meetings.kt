package pl.pelotasplus.eyeofbeholder.data.model

/**
 * The first game's meetings, by the number a script names them with. Each is
 * its own short exchange, put through the same questions any script asks.
 *
 * The view is drawn before anyone appears in it: the script usually turns the
 * party to face them just before, and they stand in the view that turn leaves.
 */
internal object Eob1Meetings {

    /** The world after meeting [npc], or null for a meeting not written yet. */
    suspend fun held(npc: NpcId, state: GameState, stage: ScriptStage): GameState? {
        val meeting = MEETINGS[npc] ?: return null
        stage.show(state)
        return meeting(state, stage)
    }

    private val MEETINGS: Map<NpcId, suspend (GameState, ScriptStage) -> GameState> = mapOf(
        NpcId(6) to { state, stage ->
            stage.reads(21, standing(DARK_ROBED_MAGE))
            state.globalFlagSet(FlagBit(24))
        },
    )

    private suspend fun ScriptStage.reads(text: Int, vararg figures: MetFigure) {
        ask(
            ScriptQuestion(
                textId = DialogueTextId(text),
                buttons = emptyList(),
                words = listOf(DialogueScene.MORE),
                scene = emptyList(),
                waitsToBeRead = true,
                figures = figures.toList(),
            ),
        )
    }

    private fun standing(shape: Int, middle: Int = MIDDLE, feet: Int = FLOOR) =
        MetFigure(SHEET, SHAPES[shape], middle, feet)

    private const val SHEET = "OUTTAKE.CPS"
    private const val MIDDLE = 88
    private const val FLOOR = 104

    private const val DARK_ROBED_MAGE = 17

    /**
     * Every figure on the sheet, in the order the meetings number them. This
     * is data: nothing works the boxes out, and a number changed by eye shows
     * only as somebody cut off or wearing a strip of a neighbour.
     */
    private val SHAPES = listOf(
        SheetBox(0, 0, 48, 64), SheetBox(48, 0, 56, 72), SheetBox(104, 0, 48, 48), SheetBox(152, 0, 40, 56),
        SheetBox(192, 0, 40, 56), SheetBox(232, 0, 40, 56), SheetBox(272, 0, 48, 72), SheetBox(0, 72, 48, 86),
        SheetBox(48, 72, 40, 64), SheetBox(88, 72, 40, 64), SheetBox(128, 72, 40, 48),
        SheetBox(48, 136, 24, 24), SheetBox(72, 136, 24, 24), SheetBox(96, 136, 24, 24),
        SheetBox(120, 136, 24, 24), SheetBox(144, 136, 24, 24), SheetBox(168, 136, 24, 24),
        SheetBox(192, 72, 48, 88), SheetBox(240, 72, 80, 72),
    )
}
