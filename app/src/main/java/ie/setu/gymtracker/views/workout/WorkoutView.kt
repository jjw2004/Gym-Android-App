package ie.setu.gymtracker.views.workout

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import ie.setu.gymtracker.R
import ie.setu.gymtracker.helpers.PhotoHelpers
import ie.setu.gymtracker.models.ExerciseModel
import ie.setu.gymtracker.models.WorkoutModel
import java.time.LocalDate

// VIEW for logging a new workout or editing one (this used to be AddEditActivity).
// It finds the views, reads what was typed, and shows what the presenter tells it to.
// Every decision (adding or editing? saving, photos, location, wger) is in WorkoutPresenter
class WorkoutView : AppCompatActivity() {

    /** The input boxes for one exercise row (item_exercise_input.xml). */
    private class ExerciseRow(view: View) {
        val nameInput: AutoCompleteTextView = view.findViewById(R.id.exerciseNameInput)
        val setsInput: EditText = view.findViewById(R.id.setsInput)
        val repsInput: EditText = view.findViewById(R.id.repsInput)
        val weightInput: EditText = view.findViewById(R.id.weightInput)
        val removeButton: Button = view.findViewById(R.id.removeExerciseButton)
    }

    private lateinit var presenter: WorkoutPresenter

    // views from the layout, set in onCreate
    private lateinit var formTitle: TextView
    private lateinit var gymNameInput: EditText
    private lateinit var dateButton: Button
    private lateinit var exercisesContainer: LinearLayout
    private lateinit var locationText: TextView
    private lateinit var setLocationButton: Button
    private lateinit var removeLocationButton: Button
    private lateinit var beforePhotoImage: ImageView
    private lateinit var afterPhotoImage: ImageView

    // every exercise row currently on the form
    private val exerciseRows = ArrayList<ExerciseRow>()

    // names for the exercise name dropdown (given to us by the presenter)
    private var suggestions: List<String> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_add_edit)

        formTitle = findViewById(R.id.formTitle)
        gymNameInput = findViewById(R.id.gymNameInput)
        dateButton = findViewById(R.id.dateButton)
        exercisesContainer = findViewById(R.id.exercisesContainer)
        locationText = findViewById(R.id.locationText)
        setLocationButton = findViewById(R.id.setLocationButton)
        removeLocationButton = findViewById(R.id.removeLocationButton)
        beforePhotoImage = findViewById(R.id.beforePhotoImage)
        afterPhotoImage = findViewById(R.id.afterPhotoImage)

        // the presenter fills in the form straight away, so it's made AFTER the views are found
        presenter = WorkoutPresenter(this)

        // the screen was rebuilt (phone rotated, or the camera app was open) -
        // the presenter puts the photos and location back
        if (savedInstanceState != null) {
            presenter.restoreState(savedInstanceState)
        }

        // every button just tells the presenter what was tapped
        dateButton.setOnClickListener { presenter.doPickDate() }
        findViewById<Button>(R.id.addExerciseButton).setOnClickListener { presenter.doAddExercise() }
        setLocationButton.setOnClickListener { presenter.doSetLocation(gymNameInput.text.toString().trim()) }
        removeLocationButton.setOnClickListener { presenter.doRemoveLocation() }
        beforePhotoImage.setOnClickListener { presenter.doChoosePhoto(before = true) }
        afterPhotoImage.setOnClickListener { presenter.doChoosePhoto(before = false) }
        findViewById<Button>(R.id.saveButton).setOnClickListener { onSaveTapped() }
        findViewById<Button>(R.id.cancelButton).setOnClickListener { presenter.doCancel() }
    }

    // Save: check the boxes aren't empty, then hand what was typed to the presenter.
    // (Same as the lab: the "is the title empty?" check stays in the view,
    // because it puts the red error message on the box itself)
    private fun onSaveTapped() {
        val gymName = gymNameInput.text.toString().trim()

        if (gymName.isEmpty()) {
            gymNameInput.error = getString(R.string.error_gym_name_required)
            return
        }

        val exercises = readExercises() ?: return

        presenter.doAddOrSave(gymName, exercises)
    }

    /** Reads the exercise rows. Returns null if any row has invalid input. */
    private fun readExercises(): List<ExerciseModel>? {

        val exercises = ArrayList<ExerciseModel>()

        for (row in exerciseRows) {

            val name = row.nameInput.text.toString().trim()

            if (name.isEmpty()) continue   // skip blank rows

            val sets = row.setsInput.text.toString().toIntOrNull()

            if (sets == null || sets <= 0) {
                row.setsInput.error = getString(R.string.error_enter_sets)
                return null
            }

            val reps = row.repsInput.text.toString().toIntOrNull()

            if (reps == null || reps <= 0) {
                row.repsInput.error = getString(R.string.error_enter_reps)
                return null
            }

            // weight is optional (e.g. bodyweight exercises)
            val weightText = row.weightInput.text.toString()
            val weightKg = if (weightText.isEmpty()) 0.0 else weightText.toDoubleOrNull()

            if (weightKg == null) {
                row.weightInput.error = getString(R.string.error_invalid_number)
                return null
            }

            exercises.add(ExerciseModel(name = name, sets = sets, reps = reps, weightKg = weightKg))
        }

        return exercises
    }

    // Android can rebuild this screen (rotation, or while the camera app is open),
    // which would lose the photos - so the presenter saves them here
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        presenter.saveState(outState)
    }

    // ---------- the presenter calls these to update the screen ----------

    /** Edit mode: fills the form with a saved workout. */
    fun showWorkout(workout: WorkoutModel) {
        formTitle.text = getString(R.string.edit_workout)
        gymNameInput.setText(workout.gymName)
        workout.exercises.forEach { addExerciseRow(it) }
    }

    /** Adds one exercise row to the form. If an exercise is passed in, its values are filled in. */
    fun addExerciseRow(exercise: ExerciseModel? = null) {

        val view = LayoutInflater.from(this)
            .inflate(
                R.layout.item_exercise_input,
                exercisesContainer,
                false
            )

        val row = ExerciseRow(view)

        row.nameInput.setAdapter(makeSuggestionsAdapter())

        if (exercise != null) {
            row.nameInput.setText(exercise.name)
            row.setsInput.setText(exercise.sets.toString())
            row.repsInput.setText(exercise.reps.toString())
            if (exercise.weightKg > 0) {
                row.weightInput.setText(exercise.weightKg.toString())
            }
        }

        // removing a row only changes the screen, so the view handles it itself
        row.removeButton.setOnClickListener {
            exercisesContainer.removeView(view)
            exerciseRows.remove(row)
        }

        exercisesContainer.addView(view)
        exerciseRows.add(row)
    }

    /** New names for the exercise dropdown - every row already on the form gets them too. */
    fun showSuggestions(names: List<String>) {
        suggestions = names
        for (row in exerciseRows) {
            row.nameInput.setAdapter(makeSuggestionsAdapter())
        }
    }

    // the dropdown list under an exercise name box
    private fun makeSuggestionsAdapter() =
        ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, suggestions)

    /** Shows the picked date on the date button. */
    fun showDate(date: LocalDate) {
        dateButton.text = getString(R.string.date_label, date.toString())
    }

    /** Opens a calendar on the given day; the picked day goes back to the presenter. */
    fun showDatePicker(start: LocalDate) {
        // DatePickerDialog months are 0-based, LocalDate months are 1-based
        DatePickerDialog(
            this,
            { _, year, month, day ->
                presenter.doSetDate(LocalDate.of(year, month + 1, day))
            },
            start.year,
            start.monthValue - 1,
            start.dayOfMonth
        ).show()
    }

    /** Shows the gym location (or "No location set") and the right buttons. */
    fun showLocation(latitude: Double?, longitude: Double?) {
        if (latitude != null && longitude != null) {
            locationText.text = getString(R.string.location_value, latitude, longitude)
            setLocationButton.text = getString(R.string.change_gym_location)
            removeLocationButton.visibility = View.VISIBLE
        } else {
            locationText.text = getString(R.string.no_location_set)
            setLocationButton.text = getString(R.string.set_gym_location)
            removeLocationButton.visibility = View.GONE
        }
    }

    /** Shows both photos, or a camera icon in a box with no photo. */
    fun showPhotos(beforePhotoUri: String?, afterPhotoUri: String?) {
        PhotoHelpers.showPhoto(beforePhotoImage, beforePhotoUri)
        PhotoHelpers.showPhoto(afterPhotoImage, afterPhotoUri)
    }

    /** Asks: take a photo, pick one from the gallery, or remove the current one. */
    fun showPhotoOptions(before: Boolean, hasPhoto: Boolean) {
        val options = mutableListOf(getString(R.string.take_photo), getString(R.string.choose_from_gallery))
        if (hasPhoto) {
            options.add(getString(R.string.remove_photo))   // only offer "remove" if there's a photo
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(if (before) R.string.before_photo_title else R.string.after_photo_title)
            .setItems(options.toTypedArray()) { _, which ->
                when (which) {
                    0 -> presenter.doTakePhoto()
                    1 -> presenter.doPickFromGallery()
                    2 -> presenter.doRemovePhoto()
                }
            }
            .show()
    }

    /** A short pop-up message, e.g. "Workout logged". */
    fun showMessage(@StringRes message: Int) {
        Toast.makeText(this, getString(message), Toast.LENGTH_SHORT).show()
    }

    /** A longer pop-up for when saving failed. */
    fun showError(message: String?) {
        Toast.makeText(this, message ?: getString(R.string.error_check_workout), Toast.LENGTH_LONG).show()
    }
}
