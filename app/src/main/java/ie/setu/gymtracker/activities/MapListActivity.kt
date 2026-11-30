package ie.setu.gymtracker.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import ie.setu.gymtracker.AppData
import ie.setu.gymtracker.R
import ie.setu.gymtracker.helpers.BottomNav
import ie.setu.gymtracker.helpers.PhotoHelpers
import ie.setu.gymtracker.models.WorkoutModel
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import timber.log.Timber

// "My Gyms": every gym you've logged a workout at, on one map (one marker per gym).
// Tapping a marker fills in the details panel underneath
// (gym name, number of visits, last workout's exercises and photo)
class MapListActivity : AppCompatActivity() {

    private lateinit var mapView: MapView

    private lateinit var txtTitle: TextView
    private lateinit var txtVisits: TextView
    private lateinit var txtDescription: TextView
    private lateinit var imgGym: ImageView
    private lateinit var emptyText: TextView
    private lateinit var editButton: Button

    // id of the workout shown in the details panel (null = no gym tapped yet)
    private var selectedWorkoutId: Long? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // OSM asks every app to identify itself when downloading map tiles
        Configuration.getInstance().userAgentValue = packageName
        setContentView(R.layout.activity_map_list)

        // Initialise views
        mapView = findViewById(R.id.mapList)
        txtTitle = findViewById(R.id.mapTitleText)
        txtVisits = findViewById(R.id.mapVisitsText)
        txtDescription = findViewById(R.id.mapDescText)
        imgGym = findViewById(R.id.mapImageView)
        emptyText = findViewById(R.id.mapEmptyText)
        editButton = findViewById(R.id.mapEditButton)

        // Configure OpenStreetMap
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)   // pinch to zoom

        // open the gym's last workout in the normal add/edit form
        editButton.setOnClickListener {
            val id = selectedWorkoutId ?: return@setOnClickListener
            Timber.d("Editing workout id=$id from the map")
            startActivity(
                Intent(this, AddEditActivity::class.java).putExtra("id", id)
            )
        }

        // the tabs along the bottom (replaces the old "Back to Menu" button)
        BottomNav.setup(this, findViewById(R.id.bottomNav), R.id.nav_map)
    }

    // Puts one marker on the map for every gym.
    // Runs every time the screen comes back, so changes made in AddEditActivity show up
    private fun loadMarkers() {

        val gyms = AppData.workouts.latestWorkoutPerGym()

        // start from a clean map, then add the copyright text + markers again
        mapView.overlays.clear()
        mapView.overlays.add(CopyrightOverlay(this))

        // no gyms with a location yet: show the message over the map
        emptyText.visibility = if (gyms.isEmpty()) View.VISIBLE else View.GONE

        gyms.forEach { workout ->

            val marker = Marker(mapView)

            marker.position = GeoPoint(workout.latitude!!, workout.longitude!!)   // !! is safe: every one has a location
            marker.title = workout.gymName

            marker.setAnchor(
                Marker.ANCHOR_CENTER,
                Marker.ANCHOR_BOTTOM
            )

            // Handle marker selection
            marker.setOnMarkerClickListener { _, _ ->
                displayGym(workout)
                true   // true = we handled the click, so the default popup doesn't open
            }

            mapView.overlays.add(marker)
        }

        zoomToShowAll(gyms)

        // if a gym was selected before, refresh its details (it may have been edited)
        val selected = selectedWorkoutId?.let { id -> gyms.find { it.id == id } }
        if (selected != null) displayGym(selected) else clearGym()

        mapView.invalidate()
    }

    // Zooms the map so every gym fits on screen
    private fun zoomToShowAll(gyms: List<WorkoutModel>) {
        if (gyms.isEmpty()) {
            // nothing to show - default to SETU Waterford
            mapView.controller.setZoom(12.0)
            mapView.controller.setCenter(GeoPoint(MapPickerActivity.DEFAULT_LAT, MapPickerActivity.DEFAULT_LON))
            return
        }

        if (gyms.size == 1) {
            // a box around one point has no size, so just centre on it
            val only = gyms.first()
            mapView.controller.setZoom(15.0)
            mapView.controller.setCenter(GeoPoint(only.latitude!!, only.longitude!!))
            return
        }

        val box = BoundingBox.fromGeoPoints(gyms.map { GeoPoint(it.latitude!!, it.longitude!!) })

        // the map needs to know its own size before it can zoom to a box,
        // so wait until it has been laid out on screen
        mapView.post {
            mapView.zoomToBoundingBox(box.increaseByScale(1.6f), false)   // 1.6 = space around the edges so no pin is cut off
        }
    }

    // Fills the details panel with the tapped gym
    private fun displayGym(workout: WorkoutModel) {
        selectedWorkoutId = workout.id
        editButton.isEnabled = true

        txtTitle.text = workout.gymName
        txtVisits.text = getString(
            R.string.gym_visits,
            AppData.workouts.visitCount(workout.gymName),
            workout.date.toString()
        )

        // the exercise names from the last workout, e.g. "Bench Press, Squat"
        txtDescription.text =
            if (workout.exercises.isEmpty()) getString(R.string.no_exercises)
            else workout.exercises.joinToString(", ") { it.name }

        // after photo if there is one, otherwise the before photo (camera icon if neither)
        PhotoHelpers.showPhoto(imgGym, workout.afterPhotoUri ?: workout.beforePhotoUri, maxSizePx = 360)
    }

    // Nothing selected: show the hint text instead
    private fun clearGym() {
        selectedWorkoutId = null
        editButton.isEnabled = false
        txtTitle.text = getString(R.string.tap_a_gym)
        txtVisits.text = ""
        txtDescription.text = getString(R.string.tap_a_gym_hint)
        imgGym.setImageDrawable(null)
    }

    // the map has to be told when the screen is shown/hidden
    override fun onResume() {
        super.onResume()
        mapView.onResume()
        loadMarkers()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onDestroy() {
        mapView.onDetach()
        super.onDestroy()
    }
}
