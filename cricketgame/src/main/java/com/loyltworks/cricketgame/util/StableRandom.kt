package com.loyltworks.cricketgame.util

import kotlin.math.abs
import kotlin.math.sin

/**
 * Returns a number from 0 to 1 that looks random, but is always the same for the same [seed].
 *
 * We use it for trees and people in the crowd. With real random numbers they would jump around,
 * because the picture is drawn many times per second.
 *
 * The trick: the decimal places of a big sine value look random.
 */
fun stableRandom(seed: Int): Float {
    val bigNumber = abs(sin(seed * 12.9898) * 43758.5453)
    val wholePart = bigNumber.toInt()
    val decimalPlaces = bigNumber - wholePart
    return decimalPlaces.toFloat()
}
