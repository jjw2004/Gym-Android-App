package ie.setu.gymtracker.views.workoutlist

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import ie.setu.gymtracker.R
import ie.setu.gymtracker.adapters.WorkoutAdapter
import ie.setu.gymtracker.adapters.WorkoutListener
import ie.setu.gymtracker.helpers.BottomNav
import ie.setu.gymtracker.models.WorkoutModel
import java.time.LocalDate

// VIEW for the list of workouts (this used to be WorkoutListActivity).
// It sets up the search box, buttons and list, and shows whatever the presenter gives it.
// The filters, deleting and opening the form are all decided in WorkoutListPresenter
class WorkoutListView : AppCompatActivity(), WorkoutListener {

    private lateinit var presenter: WorkoutListPresenter

    // views from the layout, set in onCreate
    private lateinit var adapter: WorkoutAdapter
    private lateinit var emptyText: TextView
    private lateinit var clearFilterButton: Button
    private lateinit var filterText: TextView
    private lateinit var searchInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_workout_list)

        presenter = WorkoutListPresenter(this)

        val recyclerView = findViewById<RecyclerView>(R.id.workoutsRecyclerView)
        emptyText = findViewById(R.id.emptyText)
        clearFilterButton = findViewById(R.id.clearFilterButton)
        filterText = findViewById(R.id.filterText)
        searchInput = findViewById(R.id.searchInput)

        // doAfterTextChanged runs every time the text in the search bar changes,
        // so the list updates as you type.
        // text can be null: ?. skips the call if it is, and orEmpty() turns null into ""
        searchInput.doAfterTextChanged { text ->
            presenter.doSearch(text?.toString().orEmpty())
        }

        findViewById<Button>(R.id.filterDateButton).setOnClickListener { presenter.doPickDate() }

        // "Show All" turns off both filters
        clearFilterButton.setOnClickListener { presenter.doShowAll() }

        // "this" is the listener: Edit / Delete taps on a row come to
        // onEditWorkout / onDeleteWorkout below
        adapter = WorkoutAdapter(workouts = presenter.getWorkouts(), listener = this)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        // the tabs along the bottom
        BottomNav.setup(this, findViewById(R.id.bottomNav), R.id.nav_workouts)
    }

    // Runs every time this screen comes back into view (e.g. after editing a workout),
    // so the list is always up to date
    override fun onResume() {
        super.onResume()
        presenter.doRefresh()
    }

    // ---------- taps on a row (from WorkoutListener) - passed straight to the presenter ----------

    override fun onEditWorkout(workout: WorkoutModel) = presenter.doEditWorkout(workout)

    override fun onDeleteWorkout(workout: WorkoutModel) = presenter.doDeleteWorkout(workout)

    // ---------- the presenter calls these to update the screen ----------

    /** Shows the workouts, plus the date label, Show All button and empty message. */
    fun showWorkouts(workouts: List<WorkoutModel>, filterDate: LocalDate?, filtering: Boolean) {
        adapter.updateWorkouts(workouts)

        if (filterDate == null) {
            filterText.visibility = View.GONE
        } else {
            filterText.text = getString(R.string.showing_date, filterDate.toString())
            filterText.visibility = View.VISIBLE
        }

        // only show "Show All" when there's something to clear
        clearFilterButton.visibility = if (filtering) View.VISIBLE else View.GONE

        // different empty message depending on whether you're filtering or not
        emptyText.text = getString(
            if (filtering) R.string.no_matching_workouts else R.string.no_workouts
        )
        emptyText.visibility = if (workouts.isEmpty()) View.VISIBLE else View.GONE
    }

    /** Empties the search box. */
    fun clearSearch() {
        searchInput.setText("")
    }

    /** Opens a calendar on the given day; picking a day is passed back to the presenter. */
    fun showDatePicker(start: LocalDate) {
        DatePickerDialog(
            this,
            { _, year, month, day ->
                presenter.doFilterByDate(LocalDate.of(year, month + 1, day))   // months start at 0!
            },
            start.year,
            start.monthValue - 1,
            start.dayOfMonth
        ).show()
    }

    /** Asks "are you sure?" - the presenter only deletes if the user taps Delete. */
    fun confirmDelete(workout: WorkoutModel) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_title)
            .setMessage(getString(R.string.delete_message, workout.gymName, workout.date.toString()))

            // Cancel: null means "do nothing" - the dialog just closes
            .setNegativeButton(R.string.cancel, null)

            // Delete: this code only runs if the user taps Delete
            .setPositiveButton(R.string.delete) { _, _ ->
                presenter.doConfirmDelete(workout)
            }

            .show()
    }
}
