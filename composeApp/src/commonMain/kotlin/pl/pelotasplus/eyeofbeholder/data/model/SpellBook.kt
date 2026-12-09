package pl.pelotasplus.eyeofbeholder.data.model

/**
 * A champion's spells open over the compass: a mage's book or a cleric's
 * holy symbol, read a level at a time.
 *
 * The book shows the champion's own places on the page, six at a time and
 * nine in all, closed up so that what is ready comes first and the places
 * still being learned or left empty fall to the end. [at] is the page, how far it is
 * scrolled and which line is picked; [ABORT] is the line below the list that
 * closes the book.
 */
data class SpellBook(
    val whose: PartySlot,
    val discipline: Discipline,
    val pages: SpellPages,
    val at: BookPosition,
) {
    /** The six lines showing, each the spell ready there or nothing. */
    val lines: List<Spell?> get() = List(LINES) { readyAt(at.scrolledBy + it) }

    /** Whether the second half of the page has anything, which is what the scroll buttons are for. */
    val canScroll: Boolean get() = readyAt(LINES) != null

    val onAbort: Boolean get() = at.line == ABORT

    /** The tab clicked: its first ready line picked, or the way out where it has none. */
    fun onTab(page: Int): SpellBook {
        val opened = copy(at = BookPosition(page = page, scrolledBy = 0, line = 0))
        val first = (0 until LINES).firstOrNull { opened.readyAt(it) != null } ?: ABORT
        return opened.copy(at = opened.at.copy(line = first))
    }

    /**
     * The list moved to the other half of the page. Nine places make two
     * halves, so either button goes round to the other one; with nothing on
     * the second half it goes back to, or stays on, the first.
     */
    fun scrolled(): SpellBook {
        val by = if (at.scrolledBy == 0 && canScroll) LINES else 0
        if (by == at.scrolledBy) return this
        return copy(at = at.copy(scrolledBy = by, line = 0))
    }

    /** [line] picked, if a spell is ready on it. */
    fun picked(line: Int): SpellBook? {
        if (line !in 0 until LINES || lines[line] == null) return null
        return copy(at = at.copy(line = line))
    }

    val pickedSpell: Spell? get() = if (onAbort) null else lines.getOrNull(at.line)

    /**
     * The picked spell cast: its place used up and the rest of the page
     * closed up behind it, the spell gone to the end of the page to be learned
     * again. If what now sits on the picked line is still being learned, the
     * line above is picked instead, or the way out from the top. Turn undead
     * is a cleric's to keep and is never used up.
     */
    fun cast(): SpellBook {
        val spell = pickedSpell ?: return this
        if (spell == Spell.TURN_UNDEAD) return this

        val base = at.page * SpellPages.PER_PAGE
        val from = at.scrolledBy + at.line
        val slots = pages.slots.toMutableList()
        for (i in from until LAST) slots[base + i] = slots[base + i + 1]
        slots[base + LAST] = SpellSlot.Learning(spell)
        val used = copy(pages = SpellPages(slots).readyFirst())

        if (used.pages.slots[base + from] !is SpellSlot.Learning) return used
        val line = at.line - 1
        return used.copy(
            at = when {
                line >= 0 -> at.copy(line = line)
                at.scrolledBy > 0 -> at.copy(scrolledBy = 0, line = LINES - 1)
                else -> at.copy(line = ABORT)
            },
        )
    }

    private fun readyAt(onThePage: Int): Spell? {
        if (onThePage !in 0 until SHOWN) return null
        return (pages.slots[at.page * SpellPages.PER_PAGE + onThePage] as? SpellSlot.Ready)?.spell
    }

    companion object {
        const val LINES = 6

        /** The line under the list, which is the way out. */
        const val ABORT = LINES

        /** How many places of a page the book shows; the last of the ten is never read. */
        private const val SHOWN = 9

        /** Where a spell used up goes to be learned again. */
        private const val LAST = 8

        /**
         * [whose]'s book opened where they left it. A line with nothing ready
         * on it — the page may have been chosen afresh since — moves to the
         * nearest ready spell before it, or the first after it, onto the other
         * half if that is where it is, and a page with nothing ready opens on
         * the way out.
         */
        fun opened(champion: Champion, whose: PartySlot, discipline: Discipline): SpellBook {
            val book = SpellBook(whose, discipline, champion.spellsOf(discipline), champion.bookLeftAt)
            val ready = (0 until SHOWN).filter { book.readyAt(it) != null }
            if (ready.isEmpty()) return book.copy(at = book.at.copy(scrolledBy = 0, line = ABORT))

            val by = book.at.scrolledBy.takeIf { it <= ready.last() } ?: 0
            if (book.onAbort) return book.copy(at = book.at.copy(scrolledBy = by))

            val left = by + book.at.line
            val place = ready.lastOrNull { it <= left } ?: ready.first()
            val half = if (place >= LINES) LINES else 0
            return book.copy(at = book.at.copy(scrolledBy = half, line = place - half))
        }

        /**
         * The level a champion casts at from their own book: their level as a
         * mage, or as a cleric. A paladin prays as a cleric eight levels below
         * their own, and as a first-level one before that.
         */
        fun casterLevel(champion: Champion, discipline: Discipline): Int = when (discipline) {
            Discipline.MAGE -> champion.levelIn(CharacterClass.MAGE) ?: 1
            Discipline.CLERIC -> champion.levelIn(CharacterClass.CLERIC)
                ?: champion.levelIn(CharacterClass.PALADIN)?.takeIf { it > PALADIN_LAG }?.minus(PALADIN_LAG)
                ?: 1
        }

        private const val PALADIN_LAG = 8
    }
}

/** [book]'s pages and where it was left, back on the champion it belongs to. */
fun Champion.withBook(book: SpellBook): Champion = when (book.discipline) {
    Discipline.MAGE -> copy(mageSpells = book.pages, bookLeftAt = book.at)
    Discipline.CLERIC -> copy(clericSpells = book.pages, bookLeftAt = book.at)
}

/**
 * Where the book's parts are on the screen, over the compass, in one game.
 * Every number here is transcribed: the tabs along the top, the list under
 * them a line of the small font apiece, and the way out along the bottom —
 * a button beside two scroll buttons in the second game, a line of words
 * under the list in the first, which has no scrolling.
 *
 * @property top the top of the row of tabs
 * @property picked what the picked line is set on
 */
class SpellBookLayout(
    val tabLabels: List<String>,
    val top: Int,
    val tabLeft: Int,
    val tabWidth: Int,
    val tabHeight: Int,
    val tabLabelLeft: Int,
    val tabLabelTop: Int,
    val listHeight: Int,
    val lineLeft: Int,
    val lineTop: Int,
    val abortLeft: Int,
    val abortTop: Int,
    val abortWidth: Int,
    val abortHeight: Int,
    val abortLabelLeft: Int,
    val abortLabelTop: Int,
    val hasButtons: Boolean,
    val picked: GuiColour,
) {
    sealed interface Part {
        data class Tab(val page: Int) : Part
        data class Line(val line: Int) : Part
        data object Abort : Part
        /** Either of the two buttons: both go round to the other half. */
        data object Scroll : Part
    }

    val tabs: Int get() = tabLabels.size
    val listTop: Int get() = top + tabHeight

    fun partAt(x: Int, y: Int): Part? {
        val right = tabLeft + tabs * tabWidth
        return when {
            x !in tabLeft until right -> null
            y in top until top + tabHeight -> Part.Tab((x - tabLeft) / tabWidth)
            y in lineTop until lineTop + SpellBook.LINES * LINE_HEIGHT -> Part.Line((y - lineTop) / LINE_HEIGHT)
            y !in abortTop until abortTop + abortHeight -> null
            !hasButtons || x < UP_LEFT -> Part.Abort
            else -> Part.Scroll
        }
    }

    companion object {
        const val LEFT = 64
        const val TOP = 121
        const val WIDTH = 112
        const val HEIGHT = 56

        const val LINE_HEIGHT = 6
        const val BUTTON_HEIGHT = 9
        const val ABORT_LABEL = "ABORT SPELL"

        /** The second game's two scroll buttons, side by side, and where each one's arrow sits. */
        const val UP_LEFT = 146
        const val UP_WIDTH = 14
        const val DOWN_LEFT = 160
        const val DOWN_WIDTH = 16
        const val UP_ARROW_LEFT = 150
        const val DOWN_ARROW_LEFT = 165

        /** Where the twelve pieces of the resting grid go: four across, three down. */
        val GRID_LEFTS = listOf(68, 98, 128, 144)
        val GRID_TOPS = listOf(130, 146, 152)

        /** How long a book rests after each casting. */
        val RESTS_FOR = Ticks(72)

        /** Whether [x],[y] is anywhere on the open book, which keeps the click from reaching the compass. */
        fun covers(x: Int, y: Int) = x in LEFT until LEFT + WIDTH && y in TOP until TOP + HEIGHT

        val EOB1 = SpellBookLayout(
            tabLabels = listOf("1ST", "2ND", "3RD", "4TH", "5TH"),
            top = 122,
            tabLeft = 71,
            tabWidth = 21,
            tabHeight = 9,
            tabLabelLeft = 2,
            tabLabelTop = 1,
            listHeight = 44,
            lineLeft = 73,
            lineTop = 132,
            abortLeft = 75,
            abortTop = 168,
            abortWidth = 97,
            abortHeight = 6,
            abortLabelLeft = 73,
            abortLabelTop = 168,
            hasButtons = false,
            picked = GuiColour.DARK_BLUE,
        )

        val EOB2 = SpellBookLayout(
            tabLabels = (1..6).map { "$it" },
            top = 121,
            tabLeft = 68,
            tabWidth = 18,
            tabHeight = 9,
            tabLabelLeft = 7,
            tabLabelTop = 2,
            listHeight = 47,
            lineLeft = 71,
            lineTop = 132,
            abortLeft = 68,
            abortTop = 168,
            abortWidth = 78,
            abortHeight = BUTTON_HEIGHT,
            abortLabelLeft = 74,
            abortLabelTop = 170,
            hasButtons = true,
            picked = GuiColour.DARK_RED,
        )
    }
}
