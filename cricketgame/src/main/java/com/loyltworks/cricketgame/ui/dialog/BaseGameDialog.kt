package com.loyltworks.cricketgame.ui.dialog

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentDialog
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.loyltworks.cricketgame.R
import com.loyltworks.cricketgame.ui.GameViewModel

/** Shared behaviour of all popups: size, background, the Back button and leaving the match. */
abstract class BaseGameDialog : DialogFragment() {
    protected val viewModel: GameViewModel by activityViewModels()

    /** True when the layout fills the whole screen. */
    protected open val isFullScreen = false

    /** Space at the left and right of the popup. */
    protected open val sideMargin = R.dimen.cricket_dialog_side_margin

    /** Part of the screen height, for example 0.6. Null means: as high as the content. */
    protected open val heightShare: Float? = null

    /** What the Back button does in this dialog. */
    abstract fun onBackPressed()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NO_TITLE, 0)

        // A tap outside the dialog does nothing.
        isCancelable = false
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setUpBackButton()
    }

    override fun onStart() {
        super.onStart()
        setUpWindow()
    }

    private fun setUpBackButton() {
        val backCallback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                onBackPressed()
            }
        }
        val componentDialog = requireDialog() as ComponentDialog
        componentDialog.onBackPressedDispatcher.addCallback(viewLifecycleOwner, backCallback)
    }

    /** Almost as wide as the screen, with the dark game behind it. */
    private fun setUpWindow() {
        val window = requireDialog().window
        if (window == null) {
            return
        }
        if (isFullScreen) {
            window.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        } else {
            window.setLayout(popupWidth(), popupHeight())
        }

        // The rounded background comes from the layout, so the window itself is transparent.
        window.setBackgroundDrawableResource(android.R.color.transparent)
        window.setDimAmount(0.5f)
    }

    private fun popupWidth(): Int {
        val screenWidth = resources.displayMetrics.widthPixels
        val margin = resources.getDimensionPixelSize(sideMargin)
        return screenWidth - margin * 2
    }

    private fun popupHeight(): Int {
        val share = heightShare
        if (share == null) {
            return ViewGroup.LayoutParams.WRAP_CONTENT
        }
        val screenHeight = resources.displayMetrics.heightPixels
        return (screenHeight * share).toInt()
    }

    // ---- Used by more than one popup ----

    /** Closes all popups and continues the match. */
    protected fun continueMatch() {
        findNavController().popBackStack(R.id.gameFragment, false)
        viewModel.resume()
    }

    /** Leaves the match and goes to the home screen. */
    protected fun goHome() {
        findNavController().popBackStack(R.id.homeFragment, false)
        viewModel.leaveMatch()
    }
}
