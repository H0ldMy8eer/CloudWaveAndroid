package com.cloudwave.android.playback

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import java.io.File

/**
 * A single process-wide audio cache. Two reasons it matters beyond saving bandwidth:
 * seeking backwards into already-downloaded bytes never hits the network, and the
 * backend logs an analytics "play" on *every* Range request — so the cache directly
 * reduces the noise in `/api/history`.
 */
@UnstableApi
object StreamCache {

    private const val MAX_BYTES = 256L * 1024 * 1024

    @Volatile
    private var instance: SimpleCache? = null

    fun get(context: Context): SimpleCache = instance ?: synchronized(this) {
        instance ?: SimpleCache(
            File(context.cacheDir, "media"),
            LeastRecentlyUsedCacheEvictor(MAX_BYTES),
            StandaloneDatabaseProvider(context),
        ).also { instance = it }
    }
}
