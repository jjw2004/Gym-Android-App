package ie.setu.gymtracker.views.workout

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import ie.setu.gymtracker.AppData
import ie.setu.gymtracker.R
import ie.setu.gymtracker.api.WgerApi
import ie.setu.gymtracker.helpers.PhotoHelpers
import ie.setu.gymtracker.models.ExerciseModel
import ie.setu.gymtracker.models.WorkoutModel
import ie.setu.gymtracker.views.editlocation.EditLocationView
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File
import java.time.LocalDate

// PRESENTER for the workout form.
// It keeps everything about the workout being made (date, photos, location),
// decides whether we're adding or editing, talks to the store and wger,
// and tells the view what to show. Methods starting with "do" are called by the view
class WorkoutPresenter(private val view: WorkoutView) {

    // id of the workout being edited, or null when logging a new one
    private var editingId: Long? = null

    // the date picked with the date button (today by default)
    private var selectedDate: LocalDate = LocalDate.now()

    // exercise names downloaded from wger.de - empty until the download finishes
    private var wgerNames: List<String> = emptyList()

    // where the gym is (null = no location picked)
    private var latitude: Double? = null
    private var longitude: Double? = null

    // addresses of the chosen photos (null = no photo)
    private var beforePhotoUri: String? = null
    private var afterPhotoUri: String? = null

    // which photo box was tapped - true = before, false = after
    private var choosingBefore = true

    // the file the camera is saving into right now
    private var cameraFile: File? = null

    // the screens we open and wait for an answer from (same idea as the lab's
    // imageIntentLauncher / mapIntentLauncher - set up below in init)
    private lateinit var mapLauncher: ActivityResultLauncher<Intent>
    private lateinit var cameraLauncher: ActivityResultLauncher<Uri>
    private lateinit var galleryLauncher: ActivityResultLauncher<Array<String>>

    // runs when the view creates the presenter (in the view's onCreate)
    init {
        // these have to be set up before the screen starts, so they're done first
        registerMapCallback()
        registerCameraCallback()
        registerGalleryCallback()

        // your own exercise names straight away (wger's are added when they download)
        view.showSuggestions(getSuggestions())

        // an id was sent = edit mode, no id (-1) = new workout
        editingId = view.intent.getLongExtra("id", -1L).takeIf { it != -1L }

        val id = editingId
        if (id != null) {
            loadWorkout(id)
        } else {
            view.addExerciseRow()   // start with one empty exercise row
        }

        loadWgerNames()
        view.showDate(selectedDate)
        showPhotos()
        showLocation()
    }

    // Edit mode: finds the workout by its id and tells the view to fill in the form
    private fun loadWorkout(id: Long) {
        val workout = AppData.workouts.findOne(id)

        if (workout == null) {
            view.showMessage(R.string.workout_not_found)
            view.finish()
            return
        }

        selectedDate = workout.date
        beforePhotoUri = workout.beforePhotoUri
        afterPhotoUri = workout.afterPhotoUri
        latitude = workout.latitude
        longitude = workout.longitude

        view.showWorkout(workout)
    }

    // ---------- saving ----------

    // Saves a new workout or updates the one being edited, then closes the form.
    // The view has already checked the boxes and passes in what was typed
    fun doAddOrSave(gymName: String, exercises: List<ExerciseModel>) {

        val workout = WorkoutModel(
            id = editingId ?: 0L,      // 0 for a new workout - the store gives it a real id
            gymName = gymName,
            date = selectedDate,
            exercises = exercises,
            beforePhotoUri = beforePhotoUri,
            afterPhotoUri = afterPhotoUri,
            latitude = latitude,
            longitude = longitude
        )

        // the store calls validate() - if anything is wrong it throws an error instead of saving
        try {
            if (editingId == null) {
                AppData.workouts.create(workout)
                view.showMessage(R.string.workout_logged)
            } else {
                AppData.workouts.update(workout)
                view.showMessage(R.string.workout_updated)
            }

            view.finish()

        } catch (e: IllegalArgumentException) {
            Timber.w("Validation failed: ${e.message}")
            view.showError(e.message)
        }
    }

    fun doCancel() {
        view.finish()
    }

    // ---------- date and exercises ----------

    fun doPickDate() {
        view.showDatePicker(selectedDate)
    }

    fun doSetDate(date: LocalDate) {
        selectedDate = date
        view.showDate(date)
    }

    fun doAddExercise() {
        view.addExerciseRow()
    }

    /** Suggestions for an exercise name box: your own exercises first, then wger's, no duplicates. */
    private fun getSuggestions(): List<String> =
        (AppData.workouts.exerciseNames() + wgerNames)
            .distinctBy { it.lowercase() }

    /** Downloads wger exercise names in the background, then gives the view the new list. */
    private fun loadWgerNames() {
        // lifecycleScope belongs to the view, so the download stops if the screen closes
        view.lifecycleScope.launch {
            wgerNames = WgerApi.exerciseNames()
            view.showSuggestions(getSuggestions())
        }
    }

    // ---------- gym location ----------

    // Opens the map so the user can pin where the gym is
    fun doSetLocation(gymName: String) {
        val intent = Intent(view, EditLocationView::class.java)
        intent.putExtra("gymName", gymName)   // shown on the pin

        // where should the map start?
        // 1. the location already picked for this workout
        // 2. otherwise, where this gym was last time (if you've logged it with a location before)
        // 3. otherwise the map uses its default (SETU Waterford)
        val lat = latitude
        val lon = longitude
        if (lat != null && lon != null) {
            intent.putExtra("latitude", lat)
            intent.putExtra("longitude", lon)
        } else {
            val sameGym = AppData.workouts.latestWorkoutPerGym()
                .find { it.gymName.trim().equals(gymName, ignoreCase = true) }
            val gymLat = sameGym?.latitude
            val gymLon = sameGym?.longitude
            if (gymLat != null && gymLon != null) {
                intent.putExtra("latitude", gymLat)
                intent.putExtra("longitude", gymLon)
            }
        }

        mapLauncher.launch(intent)
    }

    fun doRemoveLocation() {
        latitude = null
        longitude = null
        showLocation()
    }

    private fun showLocation() {
        view.showLocation(latitude, longitude)
    }

    // Gets the picked location back when the map screen closes
    private fun registerMapCallback() {
        mapLauncher =
            view.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    val data = result.data ?: return@registerForActivityResult
                    latitude = data.getDoubleExtra("latitude", 0.0)
                    longitude = data.getDoubleExtra("longitude", 0.0)
                    Timber.d("Location returned from map: $latitude, $longitude")
                    showLocation()
                } else {
                    Timber.d("Map picker cancelled")
                }
            }
    }

    // ---------- progress photos ----------

    // A photo box was tapped: remember which one, then let the view ask what to do
    fun doChoosePhoto(before: Boolean) {
        choosingBefore = before
        val current = if (before) beforePhotoUri else afterPhotoUri
        view.showPhotoOptions(before, hasPhoto = current != null)
    }

    // Makes an empty file, then opens the camera app to save a photo into it
    fun doTakePhoto() {
        val file = PhotoHelpers.newPhotoFile(view)
        cameraFile = file
        try {
            cameraLauncher.launch(PhotoHelpers.uriFor(view, file))
        } catch (e: ActivityNotFoundException) {
            Timber.w("No camera app: ${e.message}")
            view.showMessage(R.string.no_camera_app)
            file.delete()
            cameraFile = null
        }
    }

    fun doPickFromGallery() {
        galleryLauncher.launch(arrayOf("image/*"))   // only show images
    }

    fun doRemovePhoto() {
        setPhoto(null)
    }

    // Saves the new photo address in the box that was tapped (null = remove it)
    private fun setPhoto(uri: String?) {
        if (choosingBefore) {
            beforePhotoUri = uri
        } else {
            afterPhotoUri = uri
        }
        showPhotos()
    }

    private fun showPhotos() {
        view.showPhotos(beforePhotoUri, afterPhotoUri)
    }

    // The camera app saves the photo into the file we gave it
    private fun registerCameraCallback() {
        cameraLauncher =
            view.registerForActivityResult(ActivityResultContracts.TakePicture()) { photoTaken: Boolean ->
                val file = cameraFile
                if (photoTaken && file != null) {
                    Timber.d("Photo taken")
                    setPhoto(PhotoHelpers.uriFor(view, file).toString())
                } else {
                    Timber.d("Camera cancelled")
                    file?.delete()   // nothing was saved, so remove the empty file
                }
                cameraFile = null
            }
    }

    // The gallery / files app gives back the photo the user picked
    private fun registerGalleryCallback() {
        galleryLauncher =
            view.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
                if (uri != null) {
                    // keep permission to read this photo later, when the workout is opened again
                    try {
                        view.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    } catch (_: SecurityException) {
                        // some apps don't allow it - the photo still works for now
                    }
                    Timber.d("Photo picked from gallery")
                    setPhoto(uri.toString())
                } else {
                    Timber.d("Gallery cancelled")
                }
            }
    }

    // ---------- keeping things when the screen is rebuilt ----------

    // called from the view's onSaveInstanceState
    fun saveState(outState: Bundle) {
        outState.putString("beforePhotoUri", beforePhotoUri)
        outState.putString("afterPhotoUri", afterPhotoUri)
        outState.putBoolean("choosingBefore", choosingBefore)
        outState.putString("cameraFile", cameraFile?.absolutePath)
        latitude?.let { outState.putDouble("latitude", it) }
        longitude?.let { outState.putDouble("longitude", it) }
    }

    // called from the view's onCreate when the screen was rebuilt
    fun restoreState(savedState: Bundle) {
        beforePhotoUri = savedState.getString("beforePhotoUri")
        afterPhotoUri = savedState.getString("afterPhotoUri")
        choosingBefore = savedState.getBoolean("choosingBefore", true)
        cameraFile = savedState.getString("cameraFile")?.let { File(it) }
        // a Bundle can't hold a null Double, so a missing key means "no location"
        latitude = savedState.takeIf { it.containsKey("latitude") }?.getDouble("latitude")
        longitude = savedState.takeIf { it.containsKey("longitude") }?.getDouble("longitude")

        showPhotos()
        showLocation()
    }
}
