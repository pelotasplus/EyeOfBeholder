package pl.pelotasplus.eyeofbeholder.data.model

/** A rectangle of a picture sheet, in its pixels. */
data class SheetBox(val left: Int, val top: Int, val width: Int, val height: Int)

/**
 * Somebody standing in the view while they speak: [box] cut from [sheet],
 * drawn with its middle at [middle] and its feet at [feet] across the view.
 */
data class MetFigure(val sheet: String, val box: SheetBox, val middle: Int, val feet: Int) {
    val left: Int get() = middle - box.width / 2
    val top: Int get() = feet - box.height

    /** The same, cut from [cps], which is the loaded [sheet]. */
    fun drawnFrom(cps: Cps) = DialogueScene.Picture(
        cps = cps,
        sourceLeft = box.left,
        sourceTop = box.top,
        goes = DialogueScene.PictureFrame.Standing(left = left, top = top, width = box.width, height = box.height),
    )
}
