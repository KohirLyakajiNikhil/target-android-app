package com.poojamic.app.audio

import androidx.annotation.RawRes
import com.poojamic.app.R

enum class PoojaSound(
    val id: String,
    val title: String,
    val devotionalName: String,
    val description: String,
    @RawRes val resourceId: Int,
    val durationMs: Long,
    val looping: Boolean
) {
    TEMPLE_BELL(
        "temple_bell", "Temple Bell", "घण्टा", "A long, resonant ghanta",
        R.raw.temple_bell, 5_200, false
    ),
    MANJIRA(
        "manjira", "Manjira", "मञ्जीरा", "Bright hand-cymbal strikes",
        R.raw.manjira, 3_200, false
    ),
    AARTI_BELLS(
        "aarti_bells", "Aarti Bells", "आरती", "A gentle seamless bell rhythm",
        R.raw.aarti_bells, 8_000, true
    );

    companion object {
        fun fromId(id: String?): PoojaSound? = entries.firstOrNull { it.id == id }
    }
}