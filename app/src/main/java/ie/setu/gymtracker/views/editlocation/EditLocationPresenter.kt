package ie.setu.gymtracker.views.editlocation

import android.app.Activity
import android.content.Intent
import ie.setu.gymtracker.AppData
import ie.setu.gymtracker.R
import org.osmdroid.util.GeoPoint
import timber.log.Timber

// PRESENTER for picking the gym's location.
// It works out where the map starts, keeps track of the picked point,
// and sends it back to the workout form when you confirm
class EditLocationPresenter(private val view: EditLocationView) {

    // the point the pin is on right now
    private var location: GeoPoint

    // the gym name typed on the form, shown on the pin
    private val pinTitle: String

    init {
        // start where the workout form tells us (the gym being edited), otherwise SETU Waterford
        val lat = view.intent.getDoubleExtra("latitude", DEFAULT_LAT)
        val lon = view.intent.getDoubleExtra("longitude", DEFAULT_LON)
        location = GeoPoint(lat, lon)

        pinTitle = view.intent.getStringExtra("gymName")
            ?.takeIf { it.isNotBlank() }
            ?: view.getString(R.string.selected_location)

        view.centreMap(location)

        // your other gyms first, so the pin you're moving is drawn on top of them
        view.showOtherGyms(AppData.workouts.latestWorkoutPerGym())
        view.showPin(location, pinTitle)
    }

    // the map (or one of your other gyms) was tapped: move the pin there
    fun doSelectLocation(point: GeoPoint) {
        location = point
        view.showPin(point, pinTitle)
    }

    // "Use This Location": send the location back to the screen that opened us
    fun doConfirm() {
        Timber.d("Gym location picked: ${location.latitude}, ${location.longitude}")

        val result = Intent()
            .putExtra("latitude", location.latitude)
            .putExtra("longitude", location.longitude)

        view.setResult(Activity.RESULT_OK, result)
        view.finish()
    }

    // "companion object" = values that belong to the class, not one screen - like static in Java
    companion object {
        // SETU Waterford - where the map starts if there's no location yet
        const val DEFAULT_LAT = 52.245954
        const val DEFAULT_LON = -7.139539
    }
}
