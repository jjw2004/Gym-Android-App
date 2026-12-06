package ie.setu.gymtracker.helpers

import android.app.Activity
import android.content.Intent
import com.google.android.material.bottomnavigation.BottomNavigationView
import ie.setu.gymtracker.R
import ie.setu.gymtracker.views.home.HomeView
import ie.setu.gymtracker.views.map.GymMapView
import ie.setu.gymtracker.views.workout.WorkoutView
import ie.setu.gymtracker.views.workoutlist.WorkoutListView
import timber.log.Timber

// The bottom navigation bar (Home / Workouts / Log / Map) is on three screens,
// so the code that makes the tabs work lives here once instead of being copied 3 times.
//
// How it works:
// - Home (HomeView) is always at the bottom of the back stack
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
                    val intent = Intent(activity, HomeView::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    open(activity, intent)
                }

                R.id.nav_workouts -> switchTab(activity, Intent(activity, WorkoutListView::class.java))

                R.id.nav_map -> switchTab(activity, Intent(activity, GymMapView::class.java))

                // a new workout: the form opens on top, and Save / Cancel brings you back here
                R.id.nav_log -> activity.startActivity(Intent(activity, WorkoutView::class.java))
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
        if (activity !is HomeView) {
            activity.finish()
        }
    }

    // Starts the screen (with Android's normal screen animation)
    private fun open(activity: Activity, intent: Intent) {
        activity.startActivity(intent)
    }
}
