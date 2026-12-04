package com.trux.launcher

import android.app.Activity
import android.os.Bundle
import android.widget.GridView

class HomeActivity : Activity() {

    private lateinit var adapter: AppGridAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        adapter = AppGridAdapter(this)
        findViewById<GridView>(R.id.app_grid).apply {
            adapter = this@HomeActivity.adapter
            setOnItemClickListener { _, _, position, _ ->
                startActivity(this@HomeActivity.adapter.getItem(position).launchIntent)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        adapter.reload()
    }
}
