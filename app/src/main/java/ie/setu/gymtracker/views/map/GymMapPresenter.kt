package ie.setu.gymtracker.views.map

import android.content.Intent
import ie.setu.gymtracker.AppData
import ie.setu.gymtracker.models.WorkoutModel
import ie.setu.gymtracker.views.workout.WorkoutView
import timber.log.Timber

// PRESENTER for "My Gyms".
// It gets the gyms from the store, remembers which one was tapped,
// and opens its last workout when you tap "Edit Last Workout"
class GymMapPresenter(private val view: GymMapView) {

    // id of the workout shown in the details panel (null = no gym tapped yet)
    private var selectedWorkoutId: Long? = null

    // Loads every gym onto the map. Called each time the screen comes back
    fun doLoadGyms() {
        val gyms = AppData.workouts.latestWorkoutPerGym()
        view.showGyms(gyms)

        // if a gym was selected before, refresh its details (it may have been edited)
        val selected = selectedWorkoutId?.let { id -> gyms.find { it.id == id } }
        if (selected != null) {
            doSelectGym(selected)
        } else {
            selectedWorkoutId = null
            view.clearGym()
        }
    }

    // a marker was tapped
    fun doSelectGym(workout: WorkoutModel) {
        selectedWorkoutId = workout.id
        view.showGym(workout, AppData.workouts.visitCount(workout.gymName))
    }

    // open the selected gym's last workout in the workout form
    fun doEditLastWorkout() {
        val id = selectedWorkoutId ?: return
        Timber.d("Editing workout id=$id from the map")
        view.startActivity(Intent(view, WorkoutView::class.java).putExtra("id", id))
    }
}
