package ie.setu.gymtracker

import android.content.Context
import ie.setu.gymtracker.models.WorkoutFireStore
import ie.setu.gymtracker.models.WorkoutStore
import java.io.File

/**
 * Singleton so every Activity shares the same workout store.
 */
object AppData {

    // the one store every screen uses. "lateinit" because it needs a Context to find the file,
    // so it's set in initialize(). "private set" = only AppData can change it
    lateinit var workouts: WorkoutStore
        private set

    // Creates the store: workouts.json on the phone, plus a copy in the cloud (Firebase Firestore).
    // Called once when the app starts (GymTrackerApp)
    fun initialize(context: Context) {
        if (::workouts.isInitialized) return   // already set up - don't load the file twice

        // the type is still the WorkoutStore interface, so the screens didn't need to change.
        // (before Firebase this line was: WorkoutJSONStore(File(context.filesDir, "workouts.json")))
        workouts = WorkoutFireStore(File(context.filesDir, "workouts.json"))
    }
}
