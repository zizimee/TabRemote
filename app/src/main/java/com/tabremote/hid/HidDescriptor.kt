package com.tabremote.hid

object HidDescriptor {
    const val ID_MOUSE: Byte = 1
    const val ID_KEYBOARD: Byte = 2
    const val ID_CONSUMER: Byte = 3

    const val MOD_LEFT_SHIFT: Byte = 0x02

    val DESCRIPTOR = byteArrayOf(
        // --- Report ID 1: Mouse (Buttons, X, Y, Wheel) ---
        0x05, 0x01,
        0x09, 0x02,
        0xA1.toByte(), 0x01,
        0x85.toByte(), ID_MOUSE,
        0x09, 0x01,
        0xA1.toByte(), 0x00,
        0x05, 0x09,
        0x19, 0x01,
        0x29, 0x03,
        0x15, 0x00,
        0x25, 0x01,
        0x95.toByte(), 0x03,
        0x75, 0x01,
        0x81.toByte(), 0x02,
        0x95.toByte(), 0x01,
        0x75, 0x05,
        0x81.toByte(), 0x03,
        0x05, 0x01,
        0x09, 0x30,
        0x09, 0x31,
        0x09, 0x38,
        0x15, 0x81.toByte(),
        0x25, 0x7F,
        0x75, 0x08,
        0x95.toByte(), 0x03,
        0x81.toByte(), 0x06,
        0xC0.toByte(),
        0xC0.toByte(),

        // --- Report ID 2: Keyboard (Modifier + Keycode) ---
        0x05, 0x01,
        0x09, 0x06,
        0xA1.toByte(), 0x01,
        0x85.toByte(), ID_KEYBOARD,
        0x05, 0x07,
        0x19, 0xE0.toByte(),
        0x29, 0xE7.toByte(),
        0x15, 0x00,
        0x25, 0x01,
        0x75, 0x01,
        0x95.toByte(), 0x08,
        0x81.toByte(), 0x02,
        0x95.toByte(), 0x01,
        0x75, 0x08,
        0x81.toByte(), 0x03,
        0x95.toByte(), 0x06,
        0x75, 0x08,
        0x15, 0x00,
        0x25, 0x65,
        0x05, 0x07,
        0x19, 0x00,
        0x29, 0x65,
        0x81.toByte(), 0x00,
        0xC0.toByte(),

        // --- Report ID 3: Consumer Control (Media & Volume) ---
        0x05, 0x0C,
        0x09, 0x01,
        0xA1.toByte(), 0x01,
        0x85.toByte(), ID_CONSUMER,
        0x15, 0x00,
        0x26, 0xFF.toByte(), 0x03,
        0x19, 0x00,
        0x2A, 0xFF.toByte(), 0x03,
        0x75, 0x10,
        0x95.toByte(), 0x01,
        0x81.toByte(), 0x00,
        0xC0.toByte()
    )

    // HID Keyboard Keycodes
    const val KEY_ENTER: Byte = 0x28
    const val KEY_ESC: Byte = 0x29
    const val KEY_BACKSPACE: Byte = 0x2A
    const val KEY_TAB: Byte = 0x2B
    const val KEY_SPACE: Byte = 0x2C
    const val KEY_RIGHT: Byte = 0x4F
    const val KEY_LEFT: Byte = 0x50
    const val KEY_DOWN: Byte = 0x51
    const val KEY_UP: Byte = 0x52
    const val KEY_HANGUL_TOGGLE: Byte = 0x90.toByte()

    // Consumer Media Usages
    const val MEDIA_PLAY_PAUSE: Int = 0x00CD
    const val MEDIA_NEXT_TRACK: Int = 0x00B5
    const val MEDIA_PREV_TRACK: Int = 0x00B6
    const val MEDIA_VOL_UP: Int = 0x00E9
    const val MEDIA_VOL_DOWN: Int = 0x00EA
    const val MEDIA_HOME: Int = 0x0223
    const val MEDIA_BACK: Int = 0x0224

    fun charToHidKey(ch: Char): Pair<Byte, Byte>? {
        return when (ch) {
            in 'a'..'z' -> ((0x04 + (ch - 'a')).toByte() to 0x00)
            in 'A'..'Z' -> ((0x04 + (ch - 'A')).toByte() to MOD_LEFT_SHIFT)
            '1' -> (0x1E.toByte() to 0x00)
            '2' -> (0x1F.toByte() to 0x00)
            '3' -> (0x20.toByte() to 0x00)
            '4' -> (0x21.toByte() to 0x00)
            '5' -> (0x22.toByte() to 0x00)
            '6' -> (0x23.toByte() to 0x00)
            '7' -> (0x24.toByte() to 0x00)
            '8' -> (0x25.toByte() to 0x00)
            '9' -> (0x26.toByte() to 0x00)
            '0' -> (0x27.toByte() to 0x00)
            '!' -> (0x1E.toByte() to MOD_LEFT_SHIFT)
            '@' -> (0x1F.toByte() to MOD_LEFT_SHIFT)
            '#' -> (0x20.toByte() to MOD_LEFT_SHIFT)
            '$' -> (0x21.toByte() to MOD_LEFT_SHIFT)
            '%' -> (0x22.toByte() to MOD_LEFT_SHIFT)
            '^' -> (0x23.toByte() to MOD_LEFT_SHIFT)
            '&' -> (0x24.toByte() to MOD_LEFT_SHIFT)
            '*' -> (0x25.toByte() to MOD_LEFT_SHIFT)
            '(' -> (0x26.toByte() to MOD_LEFT_SHIFT)
            ')' -> (0x27.toByte() to MOD_LEFT_SHIFT)
            '\n' -> (KEY_ENTER to 0x00)
            '\t' -> (KEY_TAB to 0x00)
            ' ' -> (KEY_SPACE to 0x00)
            '-' -> (0x2D.toByte() to 0x00)
            '_' -> (0x2D.toByte() to MOD_LEFT_SHIFT)
            '=' -> (0x2E.toByte() to 0x00)
            '+' -> (0x2E.toByte() to MOD_LEFT_SHIFT)
            '[' -> (0x2F.toByte() to 0x00)
            '{' -> (0x2F.toByte() to MOD_LEFT_SHIFT)
            ']' -> (0x30.toByte() to 0x00)
            '}' -> (0x30.toByte() to MOD_LEFT_SHIFT)
            '\\' -> (0x31.toByte() to 0x00)
            '|' -> (0x31.toByte() to MOD_LEFT_SHIFT)
            ';' -> (0x33.toByte() to 0x00)
            ':' -> (0x33.toByte() to MOD_LEFT_SHIFT)
            '\'' -> (0x34.toByte() to 0x00)
            '"' -> (0x34.toByte() to MOD_LEFT_SHIFT)
            ',' -> (0x36.toByte() to 0x00)
            '<' -> (0x36.toByte() to MOD_LEFT_SHIFT)
            '.' -> (0x37.toByte() to 0x00)
            '>' -> (0x37.toByte() to MOD_LEFT_SHIFT)
            '/' -> (0x38.toByte() to 0x00)
            '?' -> (0x38.toByte() to MOD_LEFT_SHIFT)
            else -> null
        }
    }
}
