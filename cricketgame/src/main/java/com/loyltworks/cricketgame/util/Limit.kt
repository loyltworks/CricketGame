package com.loyltworks.cricketgame.util

/**
 * Keeps a number between a smallest and a largest value.
 *
 * Examples:
 *   limit(5f, 0f, 10f)   gives 5    (it is already inside)
 *   limit(-3f, 0f, 10f)  gives 0    (it was too small)
 *   limit(25f, 0f, 10f)  gives 10   (it was too big)
 */
fun limit(value: Float, smallest: Float, largest: Float): Float {
    if (value < smallest) {
        return smallest
    }
    if (value > largest) {
        return largest
    }
    return value
}

/** The same for whole numbers. */
fun limit(value: Int, smallest: Int, largest: Int): Int {
    if (value < smallest) {
        return smallest
    }
    if (value > largest) {
        return largest
    }
    return value
}
