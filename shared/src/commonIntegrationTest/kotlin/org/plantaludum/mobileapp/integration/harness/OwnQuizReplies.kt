package org.plantaludum.mobileapp.integration.harness

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode

internal fun quizPath(id: String): String = "/api/v1/quizzes/$id"

/** The species of a quiz of [author] as each read of the API gives them: "1" to "4", the first with a pinned observation. */
internal class OwnQuiz(val id: String, private val name: String, private val author: String) {
    private val taxonIds = listOf("1", "2", "3", "4")

    private val basicJson = """{"id":"$id","name":"$name","type":"USER_REGISTERED","visibility":"PRIVATE","author":"$author",""" +
        """"createdAt":"1969-12-01T10:00:00","updatedAt":"1970-01-01T00:00:00","species":[""" +
        taxonIds.joinToString(",") { """{"taxonId":"$it","observationIds":[${if (it == "1") "71" else ""}]}""" } + "]}"

    private val detailJson = """{"id":"$id","name":"$name","type":"USER_REGISTERED","visibility":"PRIVATE","authorId":"$author",""" +
        """"createdAt":"1969-12-01T10:00:00","species":[""" +
        taxonIds.joinToString(",") {
            """{"taxonId":"$it","scientificName":"Species $it","observationsStatus":"UNAVAILABLE","observations":[]}"""
        } + "]}"

    fun detailReply() = Reply(quizPath(id) + "/detail", detailJson)

    /** The two reads that the edit form merges. */
    fun editFormReplies() = listOf(Reply(quizPath(id), basicJson), detailReply())

    /** The answer to a save that gave the quiz this content. */
    fun savedReply() = Reply(quizPath(id), basicJson, method = HttpMethod.Put)

    fun deletedReply() = Reply(quizPath(id), json = "", status = HttpStatusCode.NoContent, method = HttpMethod.Delete)
}
