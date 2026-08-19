package com.cloudwave.android.domain.model

/**
 * What kind of release a track belongs to.
 *
 * The backend sends a free-form string and admins do not always fill it in, so
 * anything unrecognised is treated as a single — the safe default, since a single
 * never groups other tracks around it.
 */
enum class ReleaseType(val label: String) {
    Single("Сингл"),
    Album("Альбом"),
    Ep("EP"),
    ;

    companion object {
        fun parse(raw: String?): ReleaseType = when (raw?.trim()?.lowercase()) {
            "album" -> Album
            "ep" -> Ep
            else -> Single
        }
    }
}
