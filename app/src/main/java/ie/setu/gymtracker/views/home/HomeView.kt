package ie.setu.gymtracker.views.home

import android.os.Bundle
import android.os.SystemClock
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import ie.setu.gymtracker.R
import ie.setu.gymtracker.helpers.BottomNav
import timber.log.Timber

// VIEW for the home screen (this used to be MainActivity).
// It shows the splash screen and the menu, and passes every button tap to
// HomePresenter - the presenter decides which screen to open
class HomeView : AppCompatActivity() {

    private lateinit var presenter: HomePresenter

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

        presenter = HomePresenter(this)

        // the view doesn't decide anything - it just tells the presenter what was tapped
        findViewById<Button>(R.id.viewWorkoutsButton).setOnClickListener { presenter.doShowWorkouts() }
        findViewById<Button>(R.id.gymMapButton).setOnClickListener { presenter.doShowGymMap() }
        findViewById<Button>(R.id.logWorkoutButton).setOnClickListener { presenter.doLogWorkout() }

        // the tabs along the bottom
        BottomNav.setup(this, findViewById(R.id.bottomNav), R.id.nav_home)
    }

    companion object {
        // shortest time the splash screen stays up, in milliseconds
        private const val SPLASH_MIN_MS = 1000L
    }
}
