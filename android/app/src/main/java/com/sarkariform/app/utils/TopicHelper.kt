package com.sarkariform.app.utils

object TopicHelper {
    private fun sanitize(input: String): String {
        return input.trim().lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifEmpty { "general" }
    }

    fun buildUserTopics(state: String, qualification: String): List<String> {
        val stateSlug = sanitize(state)
        val qualSlug = sanitize(qualification)
        val topics = linkedSetOf(
            "topic_all_india",
            "topic_all_india_$qualSlug",
            "topic_$stateSlug",
            "topic_${stateSlug}_$qualSlug"
        )
        return topics.toList()
    }
}
