package ie.setu.gymtracker.models

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import timber.log.Timber
import java.io.File
import java.time.LocalDate

// A WorkoutJSONStore that ALSO keeps a copy of every workout in the cloud (Firebase Cloud Firestore).
//
// - The phone still has workouts.json, so the app opens instantly and works with no internet
// - Firestore is the cloud copy: each workout is one "document" in the "workouts" "collection",
//   named by its id (e.g. workouts/3)
// - When the app starts, it downloads the cloud copy and merges it in
// - Every create / update / delete is done on the phone first (super), then sent to the cloud
//
// All the finding / searching code is still reused from WorkoutMemStore
class WorkoutFireStore(file: File) : WorkoutJSONStore(file) {

    // the "workouts" collection in our Firebase project.
    // (google-services.json tells Firebase which project that is)
    private val cloud = FirebaseFirestore.getInstance().collection("workouts")

    // runs after WorkoutJSONStore has loaded the JSON file
    init {
        syncWithCloud()
    }

    // ---------- saving: phone first, then the cloud ----------

    override fun create(workout: WorkoutModel) {
        super.create(workout)   // gives it an id and saves the JSON file
        upload(workout)
    }

    override fun update(workout: WorkoutModel): Boolean {
        val updated = super.update(workout)
        if (updated) {
            findOne(workout.id)?.let { upload(it) }   // upload the saved version
        }
        return updated
    }

    override fun delete(id: Long): Boolean {
        val removed = super.delete(id)
        if (removed) {
            cloud.document(id.toString()).delete()
                .addOnSuccessListener { Timber.d("Deleted workout $id from the cloud") }
                .addOnFailureListener { e -> Timber.w(e, "Could not delete workout $id from the cloud") }
        }
        return removed
    }

    // Sends one workout to the cloud. set() creates the document, or replaces it if it's already there.
    // This happens in the background - the Listeners run when Firebase answers.
    // (With no internet, Firebase keeps it and sends it when the phone is back online)
    private fun upload(workout: WorkoutModel) {
        cloud.document(workout.id.toString()).set(toMap(workout))
            .addOnSuccessListener { Timber.d("Uploaded workout ${workout.id} to the cloud") }
            .addOnFailureListener { e -> Timber.w(e, "Could not upload workout ${workout.id}") }
    }

    // ---------- loading from the cloud ----------

    // Downloads every workout from the cloud and merges it with the phone's copy:
    // - a workout in the cloud replaces the phone's version (the cloud copy wins)
    // - a workout only on the phone (e.g. saved before Firebase was added) gets uploaded
    // The screens reload the store in onResume, so they show the merged list next time they open
    private fun syncWithCloud() {
        cloud.get()
            .addOnSuccessListener { result ->
                // turn each document back into a WorkoutModel (skip any that are broken)
                val fromCloud = result.documents.mapNotNull { fromDocument(it) }
                val cloudIds = fromCloud.map { it.id }.toSet()

                // workouts on the phone that the cloud doesn't have yet
                val onlyOnPhone = workouts.filter { it.id !in cloudIds }

                workouts.clear()
                workouts.addAll(fromCloud)
                workouts.addAll(onlyOnPhone)
                workouts.sortBy { it.id }

                // carry on numbering after the biggest id, so new workouts don't reuse an old id
                lastId.set(workouts.maxOfOrNull { it.id } ?: 0L)

                save()                          // update workouts.json with the merged list
                onlyOnPhone.forEach { upload(it) }

                Timber.i("Cloud sync: ${fromCloud.size} from the cloud, ${onlyOnPhone.size} uploaded")
            }
            .addOnFailureListener { e ->
                // no internet or a Firebase problem - the phone's copy still works
                Timber.w(e, "Could not reach the cloud - using the phone's copy")
            }
    }

    // ---------- converting between WorkoutModel and a Firestore document ----------

    // Firestore stores maps of simple values (text, numbers, lists, maps).
    // It doesn't know LocalDate, so the date is stored as text like "2026-11-16" (same as the JSON file)
    private fun toMap(workout: WorkoutModel): Map<String, Any?> = mapOf(
        "id" to workout.id,
        "gymName" to workout.gymName,
        "date" to workout.date.toString(),
        "exercises" to workout.exercises.map { exercise ->
            mapOf(
                "name" to exercise.name,
                "sets" to exercise.sets,
                "reps" to exercise.reps,
                "weightKg" to exercise.weightKg
            )
        },
        "beforePhotoUri" to workout.beforePhotoUri,   // photos stay on the phone - only their address is stored
        "afterPhotoUri" to workout.afterPhotoUri,
        "latitude" to workout.latitude,
        "longitude" to workout.longitude
    )

    // The opposite of toMap. Returns null if the document is broken, so one bad document
    // can't crash the app. (Firestore gives whole numbers back as Long, hence the "as Number")
    private fun fromDocument(doc: DocumentSnapshot): WorkoutModel? = try {
        @Suppress("UNCHECKED_CAST")
        val exercises = (doc.get("exercises") as? List<Map<String, Any?>>).orEmpty().map { e ->
            ExerciseModel(
                name = e["name"] as String,
                sets = (e["sets"] as Number).toInt(),
                reps = (e["reps"] as Number).toInt(),
                weightKg = (e["weightKg"] as Number).toDouble()
            )
        }

        WorkoutModel(
            id = doc.getLong("id")!!,
            gymName = doc.getString("gymName")!!,
            date = LocalDate.parse(doc.getString("date")!!),
            exercises = exercises,
            beforePhotoUri = doc.getString("beforePhotoUri"),
            afterPhotoUri = doc.getString("afterPhotoUri"),
            latitude = doc.getDouble("latitude"),
            longitude = doc.getDouble("longitude")
        )
    } catch (e: Exception) {
        Timber.w(e, "Skipping broken workout document ${doc.id}")
        null
    }
}
