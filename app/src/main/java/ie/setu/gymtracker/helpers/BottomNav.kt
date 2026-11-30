package ie.setu.gymtracker.helpers

import android.app.Activity
import android.app.ActivityOptions
import android.content.Intent
import android.os.Build
import com.google.android.material.bottomnavigation.BottomNavigationView
import ie.setu.gymtracker.R
import ie.setu.gymtracker.activities.AddEditActivity
import ie.setu.gymtracker.activities.MainActivity
import ie.setu.gymtracker.activities.MapListActivity
import ie.setu.gymtracker.activities.WorkoutListActivity
import timber.log.Timber

// The bottom navigation bar (Home / Workouts / Log / Map) is on three screens,
// so the code that makes the tabs work lives here once instead of being copied 3 times.
//
// How it works:
// - Home (MainActivity) is always at the bottom of the back stack
// - going to Workouts or Map from another tab closes that tab, so Back always takes you Home
// - "Log" isn't a real tab - it just opens the form for a new workout on top
object BottomNav {

    // Call this in onCreate of each screen that has the bar.
    // currentItemId = the tab for this screen, so it shows as selected (green)
    fun setup(activity: Activity, nav: BottomNavigationView, currentItemId: Int) {

        // set the selected tab BEFORE adding the listener, so it doesn't fire
        nav.selectedItemId = currentItemId

        nav.setOnItemSelectedListener { item ->
            Timber.d("Bottom nav tapped: ${item.title}")

            when (item.itemId) {
                // already on this screen - nothing to do
                currentItemId -> {}

                R.id.nav_home -> {
                    // CLEAR_TOP closes every screen above Home, SINGLE_TOP reuses the Home
                    // that's already there instead of making a new one
                    val intent = Intent(activity, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    open(activity, intent)
                }

                R.id.nav_workouts -> switchTab(activity, Intent(activity, WorkoutListActivity::class.java))

                R.id.nav_map -> switchTab(activity, Intent(activity, MapListActivity::class.java))

                // a new workout: the form opens on top, and Save / Cancel brings you back here
                R.id.nav_log -> activity.startActivity(Intent(activity, AddEditActivity::class.java))
            }

            // false = don't move the green highlight on THIS screen.
            // The screen we're opening highlights its own tab, and this one keeps its own
            // (otherwise Home would show "Map" selected when you come back to it)
            false
        }
    }

    // Opens another tab. Home stays open underneath; any other tab closes itself,
    // so the back stack never fills up with old tabs
    private fun switchTab(activity: Activity, intent: Intent) {
        open(activity, intent)
        if (activity !is MainActivity) {
            activity.finish()
            fadeOnClose(activity)
        }
    }

    // Starts the screen with a quick fade instead of the normal slide (a screen transition)
    private fun open(activity: Activity, intent: Intent) {
        val fade = ActivityOptions.makeCustomAnimation(
            activity,
            android.R.anim.fade_in,
            android.R.anim.fade_out
        )
        activity.startActivity(intent, fade.toBundle())
    }

    // Makes the closing screen fade out too.
    // Android 14 (API 34) added a new way to do this; older phones use the old way
    private fun fadeOnClose(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            activity.overrideActivityTransition(
                Activity.OVERRIDE_TRANSITION_CLOSE,
                android.R.anim.fade_in,
                android.R.anim.fade_out
            )
        } else {
            @Suppress("DEPRECATION")
            activity.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }
}
