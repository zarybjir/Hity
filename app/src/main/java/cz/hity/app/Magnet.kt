package cz.hity.app

/** Přitažení neovlivní výběr mezery, ten se při každém pohybu počítá z prstu. */
internal fun snapToGap(pointer: Float, target: Float, open: Float): Float {
    if (open <= .5f) return pointer
    if (open >= 1f) return target
    val t = (open - .5f) * 2f
    return pointer + (target - pointer) * t * t * (3f - 2f * t)
}
