package com.sarkariform.app.utils

import com.sarkariform.app.data.model.NoticeDto
import com.sarkariform.app.data.model.UserProfile

object NoticeFilter {
    fun matches(
        notice: NoticeDto,
        profile: UserProfile,
        category: String,
        query: String,
        showAllPortals: Boolean
    ): Boolean {
        if (notice.category != category) return false

        val matchesQuery = query.isBlank() ||
            notice.title.contains(query, ignoreCase = true) ||
            notice.organization.contains(query, ignoreCase = true) ||
            notice.state.contains(query, ignoreCase = true)
        if (!matchesQuery) return false

        if (showAllPortals) return true

        val matchesState = profile.state == "All-India" ||
            notice.state.equals(profile.state, ignoreCase = true) ||
            notice.state.equals("All-India", ignoreCase = true)

        val matchesQual = notice.qualifications.any {
            it.equals(profile.qualification, ignoreCase = true)
        }

        return matchesState && matchesQual
    }

    /**
     * Round-robins notices across organizations so no single portal floods the top of the feed.
     */
    fun interleaveByOrganization(notices: List<NoticeDto>): List<NoticeDto> {
        if (notices.size <= 2) return notices
        val buckets = LinkedHashMap<String, ArrayDeque<NoticeDto>>()
        for (item in notices) {
            buckets.getOrPut(item.organization) { ArrayDeque() }.addLast(item)
        }
        val result = ArrayList<NoticeDto>(notices.size)
        while (result.size < notices.size) {
            var addedAny = false
            for (queue in buckets.values) {
                if (queue.isNotEmpty()) {
                    result.add(queue.removeFirst())
                    addedAny = true
                }
            }
            if (!addedAny) break
        }
        return result
    }
}
