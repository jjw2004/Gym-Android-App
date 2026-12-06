package ie.setu.gymtracker.adapters

import ie.setu.gymtracker.models.WorkoutModel

// What the workout list can tell its screen about.
// WorkoutListView implements this, so the adapter never needs to know
// what editing or deleting actually does - it just calls these
interface WorkoutListener {

    // tapping the row
    fun onEditWorkout(workout: WorkoutModel)

    // long-pressing the row
    fun onDeleteWorkout(workout: WorkoutModel)
}
