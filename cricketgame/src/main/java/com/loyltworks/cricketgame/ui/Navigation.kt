package com.loyltworks.cricketgame.ui

import androidx.annotation.IdRes
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController

/**
 * Opens another screen or dialog. [actionId] is an action from nav_graph.xml.
 *
 * When the user taps a button twice very quickly, the second tap comes after we have already
 * left this screen. Then the action does not exist any more and navigate() would crash.
 * So we check it first.
 */
fun Fragment.navigateTo(@IdRes actionId: Int) {
    val navController = findNavController()
    val action = navController.currentDestination?.getAction(actionId)
    if (action != null) {
        navController.navigate(actionId)
    }
}
