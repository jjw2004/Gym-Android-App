package ie.setu.gymtracker.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import ie.setu.gymtracker.R
import timber.log.Timber

// The menu screen - the first screen you see when the app opens
class MainActivity : AppCompatActivity() {

    // Shows the menu and makes the three buttons open the other screens
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
    }
}
