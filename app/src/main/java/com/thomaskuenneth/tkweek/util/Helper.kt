/*
 * Helper.kt
 *
 * Copyright 2022 - 2025 Thomas Künneth
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of
 * this software and associated documentation files (the "Software"), to deal in
 * the Software without restriction, including without limitation the rights to use,
 * copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the
 * Software, and to permit persons to whom the Software is furnished to do so,
 * subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies
 * or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
 * INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A
 * PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT
 * HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF
 * CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE
 * OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */
package com.thomaskuenneth.tkweek.util

import android.app.Activity
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.util.Log
import android.util.TypedValue
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.appcompat.R as appcompatR
import androidx.core.content.edit
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import com.thomaskuenneth.tkweek.R
import com.thomaskuenneth.tkweek.TKWeekCompose
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

private const val TAG = "Helper"

private const val INFINITY_SYMBOL = "infinity_symbol"

object Helper {

    const val CLAZZ = "clazz"
    const val DATE = "date"

    const val DASHES = "---"

    const val MINUTES_PER_DAY = 24 * 60

    @JvmField
    val FORMAT_YYYY_MM_DD: DateFormat = SimpleDateFormat(
        "yyyyMMdd", Locale.US
    )

    @JvmStatic
    val FORMAT_FULL: DateFormat
        get() = DateFormat.getDateInstance(DateFormat.FULL)

    @JvmStatic
    val FORMAT_DEFAULT: DateFormat
        get() = DateFormat.getDateInstance()

    @JvmStatic
    val FORMAT_DATE_SHORT: DateFormat
        get() = DateFormat.getDateInstance(DateFormat.SHORT)

    @JvmStatic
    val FORMAT_TIME_SHORT: DateFormat
        get() = SimpleDateFormat.getTimeInstance(SimpleDateFormat.SHORT)

    @JvmStatic
    val FORMAT_DAY_OF_WEEK: DateFormat
        get() = SimpleDateFormat("EEEE", Locale.getDefault())

    @JvmStatic
    val FORMAT_DAY_OF_WEEK_SHORT: DateFormat
        get() = SimpleDateFormat("EEE", Locale.getDefault())

    @JvmStatic
    val FORMAT_MONTH: DateFormat
        get() = SimpleDateFormat("MMMM", Locale.getDefault())

    @JvmStatic
    val FORMAT_MONTH_SHORT: DateFormat
        get() = SimpleDateFormat("MMM", Locale.getDefault())

    @JvmStatic
    val FORMAT_DATE_TIME_SHORT: DateFormat
        get() = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)

    @JvmStatic
    val FORMAT_EEE_D_MMM_YYYY: DateFormat
        get() = SimpleDateFormat(
            android.text.format.DateFormat.getBestDateTimePattern(
                Locale.getDefault(), "EEEddMMMyyyy"
            ),
            Locale.getDefault()
        )

    @JvmStatic
    fun getInfinitySymbol(context: Context): String? {
        val prefs = PreferenceManager
            .getDefaultSharedPreferences(context)
        return prefs.getString(
            INFINITY_SYMBOL,
            context.getString(R.string.infinity)
        )
    }

    @JvmStatic
    fun setInfinitySymbol(context: Context, value: String?) {
        putString(context, INFINITY_SYMBOL, value)
    }

    @JvmStatic
    fun putString(context: Context, key: String?, value: String?) {
        val prefs = PreferenceManager
            .getDefaultSharedPreferences(context)
        prefs.edit {
            putString(key, value)
        }
    }

    @JvmStatic
    fun putInt(context: Context, key: String?, value: Int) {
        val prefs = PreferenceManager
            .getDefaultSharedPreferences(context)
        prefs.edit {
            putInt(key, value)
        }
    }

    @JvmStatic
    fun getIntFromSharedPreferences(
        prefs: SharedPreferences,
        key: String?, defaultValue: Int
    ): Int {
        var result = defaultValue
        val string = prefs.getString(key, defaultValue.toString())
        try {
            result = string!!.toInt()
        } catch (tr: Throwable) {
            Log.e(TAG, "getIntFromSharedPreferences()", tr)
        }
        return result
    }

    @JvmStatic
    @JvmOverloads
    fun startActivityCatching(
        context: Context,
        intent: Intent,
        @StringRes message: Int = R.string.something_went_wrong,
    ) {
        try {
            if (context !is Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "startActivityCatching(): ${intent.action}", e)
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    fun appBarHeight(context: Context): Int {
        val value = TypedValue()
        val resolved =
            context.theme.resolveAttribute(appcompatR.attr.actionBarSize, value, true)
        return if (resolved) {
            TypedValue.complexToDimensionPixelSize(value.data, context.resources.displayMetrics)
        } else {
            0
        }
    }

    @JvmStatic
    fun createPendingIntentToLaunchTKWeek(
        context: Context,
        requestCode: Int,
        clazz: Class<*>
    ): PendingIntent {
        val intent = Intent(context, TKWeekCompose::class.java)
        intent.putExtra(CLAZZ, clazz.name)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            intent.identifier = UUID.randomUUID().toString()
        }
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        return PendingIntent.getActivity(
            context, requestCode,
            intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun startActivityForResultCatching(fragment: Fragment, intent: Intent, requestCode: Int) {
        try {
            @Suppress("DEPRECATION")
            fragment.startActivityForResult(intent, requestCode)
        } catch (e: ActivityNotFoundException) {
            Log.e(TAG, "startActivityForResultCatching(): ${intent.action}", e)
            Toast.makeText(
                fragment.requireContext(),
                R.string.something_went_wrong,
                Toast.LENGTH_LONG,
            ).show()
        }
    }
}
