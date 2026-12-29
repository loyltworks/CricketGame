package com.loyltworks.cricketgame.util

/*
 * An Android colour is one whole number that contains four parts:
 *
 *   0xFF1D4ED8
 *     FF        alpha  (FF = solid, 00 = invisible)
 *       1D      red
 *         4E    green
 *           D8  blue
 *
 * Every part goes from 0 to 255. "shr" and "shl" move the parts to the right or to the left.
 * This is the only file that needs them.
 */

fun alphaOf(color: Int): Int {
    return (color shr 24) and 255
}

fun redOf(color: Int): Int {
    return (color shr 16) and 255
}

fun greenOf(color: Int): Int {
    return (color shr 8) and 255
}

fun blueOf(color: Int): Int {
    return color and 255
}

/** Puts the four parts together. Every part goes from 0 to 255. */
fun makeColor(alpha: Int, red: Int, green: Int, blue: Int): Int {
    return (alpha shl 24) or (red shl 16) or (green shl 8) or blue
}

/** Lets us write a colour as 0xFF1D4ED8. */
fun color(hex: Long): Int {
    return hex.toInt()
}

/** Returns the same colour with a new alpha. 0 is invisible and 1 is solid. */
fun withAlpha(alpha: Float, color: Int): Int {
    val safeAlpha = limit(alpha, 0f, 1f)
    val alphaPart = (safeAlpha * 255f + 0.5f).toInt()
    return makeColor(alphaPart, redOf(color), greenOf(color), blueOf(color))
}

/** Mixes two colours. Amount 0 gives the first colour and amount 1 gives the second colour. */
fun mixColors(first: Int, second: Int, amount: Float): Int {
    val safeAmount = limit(amount, 0f, 1f)
    return makeColor(
        alpha = mixPart(alphaOf(first), alphaOf(second), safeAmount),
        red = mixPart(redOf(first), redOf(second), safeAmount),
        green = mixPart(greenOf(first), greenOf(second), safeAmount),
        blue = mixPart(blueOf(first), blueOf(second), safeAmount),
    )
}

private fun mixPart(first: Int, second: Int, amount: Float): Int {
    val difference = second - first
    return (first + difference * amount).toInt()
}
