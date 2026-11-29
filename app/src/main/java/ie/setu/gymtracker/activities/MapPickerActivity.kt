package ie.setu.gymtracker.activities

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import ie.setu.gymtracker.AppData
import ie.setu.gymtracker.R
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import timber.log.Timber

// Full screen map for picking where your gym is.
// Tap (or long press) to move the pin, then "Use This Location" sends the
// latitude/longitude back to AddEditActivity
class MapPickerActivity : AppCompatActivity() {

    private lateinit var map: MapView
    private var selectedPoint: GeoPoint? = null
    private var marker: Marker? = null
    private var pinTitle: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // OSM asks every app to identify itself when downloading map tiles
        Configuration.getInstance().userAgentValue = packageName
        setContentView(R.layout.activity_map_picker)

        map = findViewById(R.id.map)
        map.setTileSource(TileSourceFactory.MAPNIK)
        map.setMultiTouchControls(true)          // pinch to zoom
        map.overlays.add(CopyrightOverlay(this)) // "© OpenStreetMap contributors"

        // start where AddEditActivity tells us (the gym being edited), otherwise SETU Waterford
        val lat = intent.getDoubleExtra("latitude", DEFAULT_LAT)
        val lon = intent.getDoubleExtra("longitude", DEFAULT_LON)
        // the pin shows the gym name typed on the form
        pinTitle = intent.getStringExtra("gymName")
            ?.takeIf { it.isNotBlank() }
            ?: getString(R.string.selected_location)
        val start = GeoPoint(lat, lon)

        map.controller.setZoom(17.0)
        map.controller.setCenter(start)

        // listens for taps on the map itself (not on a marker).
        // Added first so it sits underneath the markers
        val receiver = object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(point: GeoPoint): Boolean {
                setSelectedPoint(point)
                return true
            }

            override fun longPressHelper(point: GeoPoint): Boolean {
                setSelectedPoint(point)
                return true
            }
        }
        map.overlays.add(MapEventsOverlay(receiver))

        // your other gyms first, so the pin you're moving is drawn on top of them
        showExistingGyms()
        setSelectedPoint(start)

        findViewById<Button>(R.id.confirmLocationButton).setOnClickListener {
            val point = selectedPoint ?: return@setOnClickListener
            Timber.d("Gym location picked: ${point.latitude}, ${point.longitude}")

            // send the location back to the screen that opened us
            val result = intent
                .putExtra("latitude", point.latitude)
                .putExtra("longitude", point.longitude)

            setResult(Activity.RESULT_OK, result)
            finish()
        }
    }

    // Moves the pin to the tapped point (creates the pin the first time)
    private fun setSelectedPoint(point: GeoPoint) {
        selectedPoint = point

        if (marker == null) {
            marker = Marker(map).apply {
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
            map.overlays.add(marker)
        }

        marker?.position = point
        marker?.title = pinTitle
        map.invalidate()   // redraw the map
    }

    // Shows every gym you've already been to (faded), so you can see what's nearby.
    // Tapping one moves your pin onto it - handy if it's the same gym
    private fun showExistingGyms() {
        AppData.workouts.latestWorkoutPerGym().forEach { workout ->
            val point = GeoPoint(workout.latitude!!, workout.longitude!!)   // !! is safe: these all have a location

            val existing = Marker(map).apply {
                position = point
                title = workout.gymName
                alpha = 0.5f   // faded, so they look different from the pin you're placing
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                setOnMarkerClickListener { _, _ ->
                    setSelectedPoint(point)
                    true
                }
            }

            map.overlays.add(existing)
        }
    }

    // the map has to be told when the screen is shown/hidden
    override fun onResume() {
        super.onResume()
        map.onResume()
    }

    override fun onPause() {
        map.onPause()
        super.onPause()
    }

    // "companion object" = values that belong to the class, not one screen - like static in Java
    companion object {
        // SETU Waterford - where the map starts if there's no location yet
        const val DEFAULT_LAT = 52.245954
        const val DEFAULT_LON = -7.139539
    }
}
