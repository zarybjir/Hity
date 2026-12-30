package cz.hity.app

/** Ukládají se stabilní klíče, nikoli pořadí v nabídce. null znamená náhodnou volbu. */
enum class GameSkin(val title: String, val paper: Int, val ink: Int, val accent: Int, val second: Int, val panel: Int) {
    ORIGINAL("Hity Original", 0xff1b1f3b.toInt(), 0xfffff8ea.toInt(), 0xfff6c445.toInt(), 0xff57ceeb.toInt(), 0xff1b1f3b.toInt()),
    VINYL("Retro Vinyl", 0xffffe8be.toInt(), 0xff171c29.toInt(), 0xffdc4823.toInt(), 0xff006763.toInt(), 0xff302321.toInt()),
    NEON("Neon Party", 0xff100c29.toInt(), 0xfffcf6ff.toInt(), 0xffff49c2.toInt(), 0xff44ecff.toInt(), 0xff180f39.toInt()),
    MINIMAL("Premium Minimal", 0xfff8f6ef.toInt(), 0xff141517.toInt(), 0xffd0ed13.toInt(), 0xff252729.toInt(), 0xff202124.toInt());

    companion object {
        const val RANDOM = "RANDOM"
        fun read(key: String?): GameSkin? = if (key == RANDOM) null else entries.find { it.name == key } ?: ORIGINAL
    }
}

class LookChoice(key: String?, last: String?) {
    var selected = GameSkin.read(key)
        private set
    var active = selected ?: GameSkin.read(last) ?: GameSkin.ORIGINAL
        private set

    fun choose(value: GameSkin?) {
        selected = value
        if (value != null) active = value
    }

    fun begin(draw: () -> GameSkin = { GameSkin.entries.random() }) {
        active = selected ?: draw()
    }
}
