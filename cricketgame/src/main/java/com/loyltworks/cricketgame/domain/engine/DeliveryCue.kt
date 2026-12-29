package com.loyltworks.cricketgame.domain.engine

import com.loyltworks.cricketgame.domain.model.Delivery
import com.loyltworks.cricketgame.domain.model.DeliveryLength
import com.loyltworks.cricketgame.domain.model.Difficulty
import com.loyltworks.cricketgame.domain.model.Pace

/** The text above the LEG and OFF buttons. Higher tiers give less help. */
object DeliveryCue {
    /** From this tier on, the text does not tell the side any more. */
    private const val FIRST_TIER_WITHOUT_SIDE = 6

    /** Returns null when no text should be shown. */
    fun textFor(delivery: Delivery, tier: Int): String? {
        return when (Tiers.difficulty(tier)) {
            Difficulty.EASY -> fullText(delivery)
            Difficulty.MEDIUM -> shortText(delivery, tier)
            Difficulty.HARD -> null
        }
    }

    /** For example "Full ball outside off" or "Slower full ball at the stumps". */
    private fun fullText(delivery: Delivery): String {
        val line = delivery.line.label

        // Yorkers and bouncers are always fast, so the pace is not important for them.
        val isYorker = delivery.length == DeliveryLength.YORKER
        val isBouncer = delivery.length == DeliveryLength.BOUNCER
        val isSlowPace = delivery.pace == Pace.SLOWER || delivery.pace == Pace.SPIN
        if (isSlowPace && !isYorker && !isBouncer) {
            val pace = delivery.pace.label
            val length = delivery.length.label.lowercase()
            return "$pace $length $line"
        }
        return "${delivery.length.label} $line"
    }

    /** For example "Full · Off", or only "Full" in higher tiers. */
    private fun shortText(delivery: Delivery, tier: Int): String {
        val length = delivery.length.shortLabel
        if (tier >= FIRST_TIER_WITHOUT_SIDE) {
            return length
        }
        return "$length · ${delivery.line.shortLabel}"
    }
}
