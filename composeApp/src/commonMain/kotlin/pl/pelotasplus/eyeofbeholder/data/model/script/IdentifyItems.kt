package pl.pelotasplus.eyeofbeholder.data.model.script

/**
 * Everything the party carry becomes known for what it is.
 *
 * It reads no bytes of its own, though a square is written after it in the
 * data: those two bytes are read as what follows, and are no command.
 */
data object IdentifyItems : ScriptToken
