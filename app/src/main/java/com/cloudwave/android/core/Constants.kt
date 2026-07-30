package com.cloudwave.android.core

/**
 * The backend turns `offset`/`limit` into a page with integer division
 * (`PageRequest.of(offset / limit, limit)`), so `offset` must always be a multiple
 * of `limit` or it silently returns the wrong page. Repositories therefore take a
 * page index and derive the offset from this single constant — never the other way round.
 */
const val PAGE_SIZE = 50

/** How many recently-played track ids to ask for on the home screen. */
const val HISTORY_LIMIT = 20

/** Past this position "previous" restarts the current track instead of stepping back. */
const val SEEK_TO_PREVIOUS_THRESHOLD_MS = 3_000L
