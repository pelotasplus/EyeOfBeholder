package pl.pelotasplus.eyeofbeholder.data.model

/**
 * What the first game says once it has been won: the last of its texts, held
 * up over the view, with a sound of its own as it goes up.
 */
object TheFirstEnding {

    val TEXT = DialogueTextId(51)
    val HEARD = TrackIndex(20)

    /** The text a boxful at a time, each written from the top of a cleared box. */
    fun pages(text: DialogueText, font: Font): List<String> =
        DialogueScene.pagesThatFit(text.pages.joinToString("\n"), font, DialogueScene.ReadOff.APageOverTheView)
}
