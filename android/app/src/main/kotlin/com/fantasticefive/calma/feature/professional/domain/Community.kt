package com.fantasticefive.calma.feature.professional.domain

import com.fantasticefive.calma.feature.auth.data.Role
import com.fantasticefive.calma.feature.auth.data.Session

internal fun Session.canReadCommunity(): Boolean = this is Session.Active && role == Role.Student

data class CommunityStory(
    val id: String,
    val pseudonym: String,
    val topic: String,
    val title: String,
    val excerpt: String,
    val publishedAtMillis: Long,
)

sealed interface CommunityFeed {
    data object Loading : CommunityFeed
    data object Empty : CommunityFeed
    data object Denied : CommunityFeed
    data object Unavailable : CommunityFeed
    data object Error : CommunityFeed
    data class Ready(val stories: List<CommunityStory>) : CommunityFeed
}
