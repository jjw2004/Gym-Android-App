package ie.setu.gymtracker.views.map

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import ie.setu.gymtracker.R
import ie.setu.gymtracker.helpers.BottomNav
import ie.setu.gymtracker.helpers.PhotoHelpers
import ie.setu.gymtracker.models.WorkoutModel
import ie.setu.gymtracker.views.editlocation.EditLocationPresenter
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker

// VIEW for "My Gyms" (this used to be MapListActivity): every gym you've logged a
// workout at, on one map. Tapping a marker fills in the details panel underneath.
// It draws the map and the panel; GymMapPresenter decides which gyms and details to show
class GymMapView : AppCompatActivity() {

    private lateinit var presenter: GymMapPresenter

    private lateinit var mapView: MapView
    private lateinit var txtTitle: TextView
    private lateinit var txtVisits: TextView
    private lateinit var txtDescription: TextView
    private lateinit var imgGym: ImageView
    private lateinit var emptyText: TextView
    private lateinit var editButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // OSM asks every app to identify itself when downloading map tiles
        Configuration.getInstance().userAgentValue = packageName
        setContentView(R.layout.activity_map_list)

        presenter = GymMapPresenter(this)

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

        // open the gym's last workout in the normal workout form
        editButton.setOnClickListener { presenter.doEditLastWorkout() }

        // the tabs along the bottom
        BottomNav.setup(this, findViewById(R.id.bottomNav), R.id.nav_map)
    }

    // ---------- the presenter calls these to update the screen ----------

    /** Puts one marker on the map for every gym, and zooms so they all fit. */
    fun showGyms(gyms: List<WorkoutModel>) {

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

            // tapping a marker tells the presenter which gym was picked
            marker.setOnMarkerClickListener { _, _ ->
                presenter.doSelectGym(workout)
                true   // true = we handled the click, so the default popup doesn't open
            }

            mapView.overlays.add(marker)
        }

        zoomToShowAll(gyms)
        mapView.invalidate()
    }

    // Zooms the map so every gym fits on screen
    private fun zoomToShowAll(gyms: List<WorkoutModel>) {
        if (gyms.isEmpty()) {
            // nothing to show - default to SETU Waterford
            mapView.controller.setZoom(12.0)
            mapView.controller.setCenter(
                GeoPoint(EditLocationPresenter.DEFAULT_LAT, EditLocationPresenter.DEFAULT_LON)
            )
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

    /** Fills the details panel with a gym (its latest workout + how many times you've been). */
    fun showGym(workout: WorkoutModel, visits: Int) {
        editButton.isEnabled = true

        txtTitle.text = workout.gymName
        txtVisits.text = getString(R.string.gym_visits, visits, workout.date.toString())

        // the exercise names from the last workout, e.g. "Bench Press, Squat"
        txtDescription.text =
            if (workout.exercises.isEmpty()) getString(R.string.no_exercises)
            else workout.exercises.joinToString(", ") { it.name }

        // after photo if there is one, otherwise the before photo (camera icon if neither)
        PhotoHelpers.showPhoto(imgGym, workout.afterPhotoUri ?: workout.beforePhotoUri, maxSizePx = 360)
    }

    /** Nothing selected: show the hint text instead. */
    fun clearGym() {
        editButton.isEnabled = false
        txtTitle.text = getString(R.string.tap_a_gym)
        txtVisits.text = ""
        txtDescription.text = getString(R.string.tap_a_gym_hint)
        imgGym.setImageDrawable(null)
    }

    // the map has to be told when the screen is shown/hidden.
    // The gyms are reloaded every time, so changes made in the workout form show up
    override fun onResume() {
        super.onResume()
        mapView.onResume()
        presenter.doLoadGyms()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onDestroy() {
        mapView.onDetach()
        super.onDestroy()
    }

    // the phone is running low on memory: throw away the downloaded map tiles
    // (they're downloaded again when needed) - same as the Layouts lab
    override fun onLowMemory() {
        super.onLowMemory()
        mapView.tileProvider.clearTileCache()
        mapView.invalidate()
    }
}
