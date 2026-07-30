package com.cloudwave.android.domain.model

data class UserProfile(
    val userId: String,
    val username: String,
    val email: String,
    val role: String,
    /** Absolute, or null when the user has no avatar. */
    val avatarUrl: String?,
) {
    val isAdmin: Boolean get() = role == "ADMIN"
}
