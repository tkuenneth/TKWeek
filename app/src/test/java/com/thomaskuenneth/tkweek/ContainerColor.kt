package com.thomaskuenneth.tkweek

import android.graphics.Color
import com.google.android.material.button.MaterialButton

fun MaterialButton.containerColor() =
    checkNotNull(backgroundTintList) { "The button has no container colour" }
        .getColorForState(drawableState, Color.MAGENTA)
