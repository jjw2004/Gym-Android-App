package ie.setu.gymtracker.views.editlocation

import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import ie.setu.gymtracker.R
import ie.setu.gymtracker.models.WorkoutModel
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

// VIEW for picking where your gym is on a map (this used to be MapPickerActivity).
// Tap (or long press) to move the pin, then "Use This Location".
// It draws the map and the pins; EditLocationPresenter decides where the pin goes
// and sends the location back to the workout form
class EditLocationView : AppCompatActivity() {

    private lateinit var presenter: EditLocationPresenter
    private lateinit var map: MapView

    // the pin you're moving (made the first time it's shown)
    private var marker: Marker? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // OSM asks every app to identify itself when downloading map tiles
        Configuration.getInstance().userAgentValue = packageName
        setContentView(R.layout.activity_map_picker)

        map = findViewById(R.id.map)
        map.setTileSource(TileSourceFactory.MAPNIK)
        map.setMultiTouchControls(true)          // pinch to zoom
        map.overlays.add(CopyrightOverlay(this)) // "© OpenStreetMap contributors"

        // listens for taps on the map itself (not on a marker) and passes them on.
        // Added before the presenter draws any pins, so it sits underneath them
        val receiver = object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(point: GeoPoint): Boolean {
                presenter.doSelectLocation(point)
                return true
            }

            override fun longPressHelper(point: GeoPoint): Boolean {
                presenter.doSelectLocation(point)
                return true
            }
        }
        map.overlays.add(MapEventsOverlay(receiver))

        findViewById<Button>(R.id.confirmLocationButton).setOnClickListener {
            presenter.doConfirm()
        }

        // made last: it moves the map and draws the pins straight away
        presenter = EditLocationPresenter(this)
    }

    // ---------- the presenter calls these to update the map ----------

    /** Moves the map to this point, zoomed in close. */
    fun centreMap(point: GeoPoint) {
        map.controller.setZoom(17.0)
        map.controller.setCenter(point)
    }

    /** Shows every gym you've already been to (faded). Tapping one moves your pin onto it. */
    fun showOtherGyms(gyms: List<WorkoutModel>) {
        gyms.forEach { workout ->
            val point = GeoPoint(workout.latitude!!, workout.longitude!!)   // !! is safe: these all have a location

            val existing = Marker(map).apply {
                position = point
                title = workout.gymName
                alpha = 0.5f   // faded, so they look different from the pin you're placing
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                setOnMarkerClickListener { _, _ ->
                    presenter.doSelectLocation(point)
                    true
                }
            }

            map.overlays.add(existing)
        }
    }

    /** Moves the pin to this point (creates the pin the first time). */
    fun showPin(point: GeoPoint, title: String) {
        if (marker == null) {
            marker = Marker(map).apply {
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
            map.overlays.add(marker)
        }

        marker?.position = point
        marker?.title = title
        map.invalidate()   // redraw the map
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
}
