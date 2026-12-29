package com.loyltworks.cricketgame.render

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.loyltworks.cricketgame.R

/** Loads the pictures of the players once, and keeps them in memory. */
class PlayerBitmaps(resources: Resources) {
    private val bitmaps = HashMap<PlayerImage, Bitmap>()

    init {
        for (image in PlayerImage.entries) {
            bitmaps[image] = BitmapFactory.decodeResource(resources, drawableId(image))
        }
    }

    fun get(image: PlayerImage): Bitmap {
        return bitmaps.getValue(image)
    }

    private fun drawableId(image: PlayerImage): Int {
        return when (image) {
            PlayerImage.BATSMAN_BODY -> R.drawable.cricket_batsman_body
            PlayerImage.BATSMAN_UPPER_ARM -> R.drawable.cricket_batsman_upper_arm
            PlayerImage.BATSMAN_LOWER_ARM -> R.drawable.cricket_batsman_lower_arm
            PlayerImage.BATSMAN_BAT -> R.drawable.cricket_batsman_bat
            PlayerImage.BATSMAN_FRONT_LEG -> R.drawable.cricket_batsman_front_leg
            PlayerImage.BATSMAN_BACK_LEG -> R.drawable.cricket_batsman_back_leg
            PlayerImage.BOWLER_BODY -> R.drawable.cricket_bowler_body
            PlayerImage.BOWLER_UPPER_ARM -> R.drawable.cricket_bowler_upper_arm
            PlayerImage.BOWLER_LOWER_ARM -> R.drawable.cricket_bowler_lower_arm
            PlayerImage.BOWLER_UPPER_LEG -> R.drawable.cricket_bowler_upper_leg
            PlayerImage.BOWLER_LOWER_LEG -> R.drawable.cricket_bowler_lower_leg
            PlayerImage.FIELDER_BODY -> R.drawable.cricket_fielder_body
            PlayerImage.FIELDER_UPPER_ARM -> R.drawable.cricket_fielder_upper_arm
            PlayerImage.FIELDER_LOWER_ARM -> R.drawable.cricket_fielder_lower_arm
            PlayerImage.FIELDER_UPPER_LEG -> R.drawable.cricket_fielder_upper_leg
            PlayerImage.FIELDER_LOWER_LEG -> R.drawable.cricket_fielder_lower_leg
            PlayerImage.FIELDER_IDLE -> R.drawable.cricket_fielder_idle
        }
    }
}
