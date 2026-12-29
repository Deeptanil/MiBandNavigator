package com.satvik.mibandnavigator.wear

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

/**
 * Lightweight Wear OS companion view prototype for Galaxy Watch / Pixel Watch users
 * who want Waze, OsmAnd, Mappls, or GPX turns on their wrist.
 */
class WearNavActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this).apply {
            text = "Wrist Navigator Wear\nWaiting for phone turn..."
            textSize = 18f
            setPadding(24, 48, 24, 24)
        }
        setContentView(tv)
    }
}
