package com.padc.moments.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.play.core.review.ReviewManagerFactory
import com.padc.moments.R

internal class AppReview(private val context: Context) {
    private val prefs = context.getSharedPreferences("app_review", Context.MODE_PRIVATE)

    fun recordLaunch() {
        prefs.edit().putInt("launches", prefs.getInt("launches", 0) + 1).apply()
    }

    fun requestIfEligible(fragment: Fragment) {
        val launches = prefs.getInt("launches", 0)
        if (launches < 3 || prefs.getBoolean("handled", false) ||
            prefs.getInt("last_attempt", 0) == launches) return

        val activity = fragment.activity ?: return
        prefs.edit().putInt("last_attempt", launches).apply()
        val manager = ReviewManagerFactory.create(context)
        manager.requestReviewFlow().addOnSuccessListener(activity) { info ->
            if (fragment.isResumed && fragment.isVisible && !prefs.getBoolean("handled", false)) {
                // Play doesn't disclose whether the dialog appeared or a review was submitted.
                prefs.edit().putBoolean("handled", true).apply()
                manager.launchReviewFlow(activity, info)
            }
        }
    }

    fun openListing() {
        val url = Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")
        val intent = Intent(Intent.ACTION_VIEW, url)
        try {
            context.startActivity(intent.setPackage("com.android.vending"))
        } catch (_: ActivityNotFoundException) {
            try {
                context.startActivity(intent.setPackage(null))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, R.string.review_unavailable, Toast.LENGTH_LONG).show()
                return
            }
        }
        prefs.edit().putBoolean("handled", true).apply()
    }
}
