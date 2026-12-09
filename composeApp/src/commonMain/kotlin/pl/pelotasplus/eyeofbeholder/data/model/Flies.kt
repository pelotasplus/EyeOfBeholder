package pl.pelotasplus.eyeofbeholder.data.model

/**
 * One of the numbered things that can be conjured into the air.
 *
 * One table per game, read from both ends: a spell a champion casts names a
 * row of it, and so does a script when a trap in the wall looses something.
 * That is why a trap's fireball and a champion's are the same fireball — the
 * same row, the same throw against it, the same half to whoever makes theirs.
 * Only how hard it lands differs, and that is the floor's doing rather than
 * the row's.
 *
 * Not [ConjuredBolt], which is how one of these is drawn. This is which one it
 * is, and how far it goes in half squares.
 *
 * The rows are data, one game's numbering each, and the two games number them
 * differently: the first game's flight 5 is a lightning bolt, the second's an
 * ice storm. A script naming a number outside its game's table looses nothing
 * anybody has written down.
 */
data class Flies(val spell: Spell?, val monsterSpell: MonsterSpell?, val reach: Int) {

    companion object {
        /** A row whose reach is the one its bolt is drawn with. */
        fun of(spell: Spell, monsterSpell: MonsterSpell) = Flies(spell, monsterSpell, monsterSpell.reach)

        val EOB1: Map<Int, Flies> = listOf(
            of(Spell.MAGIC_MISSILE, MonsterSpell.MAGIC_MISSILE),
            of(Spell.MELFS_ACID_ARROW, MonsterSpell.MELFS_ACID_ARROW),
            of(Spell.FIREBALL, MonsterSpell.FIREBALL),
            of(Spell.FLAME_ARROW, MonsterSpell.MELFS_ACID_ARROW),
            of(Spell.HOLD_PERSON, MonsterSpell.HOLD_PERSON),
            of(Spell.LIGHTNING_BOLT, MonsterSpell.LIGHTNING_BOLT),
            of(Spell.ICE_STORM, MonsterSpell.ICE_STORM),
            of(Spell.HOLD_MONSTER, MonsterSpell.HOLD_MONSTER),
            of(Spell.FLAME_STRIKE, MonsterSpell.FLAME_STRIKE),

            // And the three nobody learns, which monsters throw. All three go
            // until they hit something.
            of(Spell.A_FLAT_LIGHTNING, MonsterSpell.A_FLAT_LIGHTNING),
            Flies(Spell.A_DEATH_SPELL, MonsterSpell.MONSTER_DEATH_SPELL, Projectile.UNTIL_IT_HITS),
            Flies(Spell.A_DISINTEGRATION, MonsterSpell.MONSTER_DISINTEGRATE, Projectile.UNTIL_IT_HITS),
        ).withIndex().associate { (number, row) -> number to row }

        val EOB2: Map<Int, Flies> = listOf(
            of(Spell.MAGIC_MISSILE, MonsterSpell.MAGIC_MISSILE),
            of(Spell.MELFS_ACID_ARROW, MonsterSpell.MELFS_ACID_ARROW),
            of(Spell.FIREBALL, MonsterSpell.FIREBALL),
            of(Spell.HOLD_PERSON, MonsterSpell.HOLD_PERSON),
            of(Spell.LIGHTNING_BOLT, MonsterSpell.LIGHTNING_BOLT),
            of(Spell.ICE_STORM, MonsterSpell.ICE_STORM),
            of(Spell.HOLD_MONSTER, MonsterSpell.HOLD_MONSTER),
            of(Spell.FLAME_STRIKE, MonsterSpell.FLAME_STRIKE),

            // And the six nobody learns, which monsters throw.
            of(Spell.A_MONSTERS_FIREBALL, MonsterSpell.MONSTER_FIREBALL),
            of(Spell.A_LESSER_FIREBALL, MonsterSpell.MONSTER_LESSER_FIREBALL),
            of(Spell.A_DEATH_SPELL, MonsterSpell.MONSTER_DEATH_SPELL),
            of(Spell.A_DISINTEGRATION, MonsterSpell.MONSTER_DISINTEGRATE),
            of(Spell.WOUNDS_CAUSED_AT_A_DISTANCE, MonsterSpell.MONSTER_CAUSE_CRITICAL_WOUNDS),
            of(Spell.STONE_AT_A_DISTANCE, MonsterSpell.MONSTER_FLESH_TO_STONE),
        ).withIndex().associate { (number, row) -> number to row }
    }
}
