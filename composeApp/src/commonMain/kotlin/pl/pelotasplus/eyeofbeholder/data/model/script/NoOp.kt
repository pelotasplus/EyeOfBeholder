package pl.pelotasplus.eyeofbeholder.data.model.script

/** A byte that is no command: it is passed over, and does nothing. */
data class NoOp(val byte: Int) : ScriptToken
