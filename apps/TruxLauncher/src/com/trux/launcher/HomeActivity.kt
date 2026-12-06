package com.trux.launcher

import android.app.Activity
import android.content.ActivityNotFoundException
import android.os.Bundle
import android.util.Log
import android.widget.GridView
import android.widget.TextView

class HomeActivity : Activity() {

    private lateinit var adapter: AppGridAdapter
    private lateinit var speedCard: SpeedCardController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        adapter = AppGridAdapter(this)
        findViewById<GridView>(R.id.app_grid).apply {
            adapter = this@HomeActivity.adapter
            setOnItemClickListener { _, _, position, _ -> launch(position) }
        }

        speedCard = SpeedCardController(
            this,
            findViewById<TextView>(R.id.speed_value),
            findViewById<TextView>(R.id.speed_hint),
        )
    }

    override fun onStart() {
        super.onStart()
        speedCard.start()
    }

    override fun onResume() {
        super.onResume()
        adapter.reload()
    }

    private fun launch(position: Int) {
        try {
            startActivity(adapter.getItem(position).launchIntent)
        } catch (e: ActivityNotFoundException) {
            // The app was removed after the grid was loaded.
            Log.w(TAG, "Cannot launch app at position $position", e)
            adapter.reload()
        }
    }

    override fun onStop() {
        speedCard.stop()
        super.onStop()
    }

    private companion object {
        const val TAG = "TruxLauncher"
    }
}
