package com.madhusiri.app.utils

import android.view.View
import com.google.android.material.snackbar.Snackbar
import com.madhusiri.app.R

object AnimUtils {

    fun pulse(view: View) {
        try {
            view.animate().scaleX(0.95f).scaleY(0.95f).setDuration(100).withEndAction {
                view.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
            }.start()
        } catch (_: Exception) {}
    }

    fun shake(view: View) {
        try {
            val anim = android.view.animation.AnimationUtils
                .loadAnimation(view.context, R.anim.shake)
            view.startAnimation(anim)
        } catch (_: Exception) {}
    }

    fun bounceIcon(view: View) {
        try {
            view.animate().scaleX(1.2f).scaleY(1.2f).setDuration(120).withEndAction {
                view.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
            }.start()
        } catch (_: Exception) {}
    }

    fun showSuccessSnackbar(root: View, message: String) {
        try {
            val snack = Snackbar.make(root, message, Snackbar.LENGTH_LONG)
            snack.setBackgroundTint(root.context.getColor(R.color.nature_primary))
            snack.setTextColor(root.context.getColor(R.color.text_on_dark))
            snack.show()
        } catch (_: Exception) {}
    }

    fun showErrorSnackbar(root: View, message: String) {
        try {
            val snack = Snackbar.make(root, message, Snackbar.LENGTH_LONG)
            snack.setBackgroundTint(root.context.getColor(R.color.alert_red))
            snack.setTextColor(root.context.getColor(R.color.text_on_dark))
            snack.show()
        } catch (_: Exception) {}
    }
}
