package ie.setu.gymtracker.views.workoutlist

import android.content.Intent
import ie.setu.gymtracker.AppData
import ie.setu.gymtracker.models.WorkoutModel
import ie.setu.gymtracker.views.workout.WorkoutView
import java.time.LocalDate

// PRESENTER for the list of workouts.
// It keeps track of the filters, gets the workouts from the store, and tells the
// view what to show. The view never touches the store itself
class WorkoutListPresenter(private val view: WorkoutListView) {

    // the two filters - the list only shows workouts that match both
    private var filterDate: LocalDate? = null   // null = no date picked, any date
    private var searchText = ""                 // "" = nothing typed, any gym

    /** Workouts matching the search and date filter, newest first. */
    fun getWorkouts(): List<WorkoutModel> {
        // the store does the filtering - with no search and no date it returns everything
        return AppData.workouts.search(searchText, filterDate)
            .sortedByDescending { it.date }
    }

    /** Reloads the list on the screen. */
    fun doRefresh() {
        // true if either filter is switched on
        val filtering = filterDate != null || searchText.isNotEmpty()
        view.showWorkouts(getWorkouts(), filterDate, filtering)
    }

    // the search box changed
    fun doSearch(text: String) {
        searchText = text.trim()
        doRefresh()
    }

    // "Filter by Date" tapped: open the calendar on the current filter date, or today
    fun doPickDate() {
        view.showDatePicker(filterDate ?: LocalDate.now())
    }

    // a day was picked in the calendar
    fun doFilterByDate(date: LocalDate) {
        filterDate = date
        doRefresh()
    }

    // "Show All" turns off both filters
    fun doShowAll() {
        filterDate = null
        searchText = ""
        view.clearSearch()
        doRefresh()
    }

    // Opens the form in edit mode by sending the workout's id
    fun doEditWorkout(workout: WorkoutModel) {
        val intent = Intent(view, WorkoutView::class.java)
        intent.putExtra("id", workout.id)
        view.startActivity(intent)
    }

    // Delete tapped: ask first
    fun doDeleteWorkout(workout: WorkoutModel) {
        view.confirmDelete(workout)
    }

    // the user said yes in the "are you sure?" box
    fun doConfirmDelete(workout: WorkoutModel) {
        AppData.workouts.delete(workout.id)
        doRefresh()
    }
}
