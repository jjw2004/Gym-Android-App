package ie.setu.gymtracker.views.home

import android.content.Intent
import ie.setu.gymtracker.views.map.GymMapView
import ie.setu.gymtracker.views.workout.WorkoutView
import ie.setu.gymtracker.views.workoutlist.WorkoutListView
import timber.log.Timber

// PRESENTER for the home screen.
// Gets the view in its constructor (like the lab), and decides what each button does.
// Every method starts with "do" - the view calls them when the user taps something
class HomePresenter(private val view: HomeView) {

    // open the list of workouts
    fun doShowWorkouts() {
        Timber.d("Opening workout list")
        view.startActivity(Intent(view, WorkoutListView::class.java))
    }

    // open the map of every gym you've been to
    fun doShowGymMap() {
        Timber.d("Opening gym map")
        view.startActivity(Intent(view, GymMapView::class.java))
    }

    // open the form with no id, so it's a new workout
    fun doLogWorkout() {
        Timber.d("Opening form to log a new workout")
        view.startActivity(Intent(view, WorkoutView::class.java))
    }
}
