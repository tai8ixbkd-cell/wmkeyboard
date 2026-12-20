package com.wasimaster.wmkeyboard.core.input.composer

// [siya-custom] item e: live date / time / weekday candidates on the 9-key
// (T9) Pinyin pad. The built-in Pinyin board already answers `rq` / `sj` / `xq`
// through [PinyinShortcuts]; the 9-key pad never did, because its buffer holds
// keypad digits. This reads the buffer as digits (a syllable already picked
// from the column counts by its letters' keys) and answers the full spellings
// riqi / shijian / xingqi, on the built-in engine and under RIME alike (RIME's
// own date script is Lua, which this build of librime does not carry).
object SiyaT9Shortcuts {

    private val CODES: Map<String, String> = mapOf(
        T9Pinyin.encode("shijian") to "sj", // 7445426
        T9Pinyin.encode("riqi") to "rq", // 7474
        T9Pinyin.encode("xingqi") to "xq", // 946474
        T9Pinyin.encode("rili") to "rq", // 7454 (日历)
    )

    /** The keypad digits [buffer] stands for, or null when it holds anything else. */
    fun digitsOf(buffer: String): String? {
        val out = StringBuilder(buffer.length)
        for (c in buffer) {
            when {
                c == '\'' -> Unit
                c in '0'..'9' -> out.append(c)
                c.isLetter() -> out.append(T9Pinyin.encode(c.toString()).ifEmpty { return null })
                else -> return null
            }
        }
        return out.toString()
    }

    /** What [buffer] on the 9-key pad offers besides its words, or empty. */
    fun expand(buffer: String): List<String> {
        if (!CjkConfig.pinyinShortcuts) return emptyList()
        val digits = digitsOf(buffer) ?: return emptyList()
        val key = CODES[digits] ?: return emptyList()
        return PinyinShortcuts.expand(key)
    }
}
