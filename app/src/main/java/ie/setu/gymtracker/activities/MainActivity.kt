package ie.setu.gymtracker.activities

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import ie.setu.gymtracker.R
import ie.setu.gymtracker.helpers.BottomNav
import timber.log.Timber

// The home screen - the first screen you see when the app opens (after the splash screen)
class MainActivity : AppCompatActivity() {

    // Shows the splash screen, then the menu, and makes the buttons open the other screens
    override fun onCreate(savedInstanceState: Bundle?) {
        // must run BEFORE super.onCreate. The Manifest starts this screen with the
        // splash theme (Theme.GymTracker.Starting); this swaps to the normal theme once it's done
        val splash = installSplashScreen()

        super.onCreate(savedInstanceState)

        // Only on a fresh start (not when the screen is rebuilt, e.g. phone rotated):
        // keep the splash up for at least 1 second so it doesn't just flash past.
        // The condition is checked every frame - the splash closes once it returns false
        if (savedInstanceState == null) {
            val shownAt = SystemClock.elapsedRealtime()
            splash.setKeepOnScreenCondition {
                SystemClock.elapsedRealtime() - shownAt < SPLASH_MIN_MS
            }
        }

        setContentView(R.layout.activity_main)

        // (logging and the saved workouts are set up in GymTrackerApp, before any screen opens)
        Timber.i("Main menu started")

        val viewWorkoutsButton =
            findViewById<Button>(R.id.viewWorkoutsButton)

        val logWorkoutButton =
            findViewById<Button>(R.id.logWorkoutButton)

        // open the list of workouts
        viewWorkoutsButton.setOnClickListener {
            Timber.d("Opening workout list")
            startActivity(
                Intent(this, WorkoutListActivity::class.java)
            )
        }

        // open the map of every gym you've been to
        findViewById<Button>(R.id.gymMapButton).setOnClickListener {
            Timber.d("Opening gym map")
            startActivity(
                Intent(this, MapListActivity::class.java)
            )
        }

        // open the form with no id, so it's a new workout
        logWorkoutButton.setOnClickListener {
            Timber.d("Opening form to log a new workout")
            startActivity(
                Intent(this, AddEditActivity::class.java)
            )
        }

        // the tabs along the bottom
        BottomNav.setup(this, findViewById(R.id.bottomNav), R.id.nav_home)
    }

    companion object {
        // shortest time the splash screen stays up, in milliseconds
        private const val SPLASH_MIN_MS = 1000L
    }
}
