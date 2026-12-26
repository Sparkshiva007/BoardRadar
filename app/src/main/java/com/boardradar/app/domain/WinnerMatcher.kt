package com.boardradar.app.domain

import com.boardradar.app.data.local.AnnouncementEntity
import com.boardradar.app.data.local.TrackerRecordEntity

/**
 * Deterministic entity matcher for checking official announcements & published winner/shortlist lists
 * against user-supplied non-sensitive identifiers (team name, project name, application code).
 *
 * Strictly honest:
 *  - Never confirms a win on an ambiguous/partial match.
 *  - Only marks CONFIRMED_WIN when an official WINNER_LIST/RESULTS announcement contains an exact
 *    boundary-matched identifier.
 *  - Partial/fuzzy matches are surfaced as POSSIBLE_MATCH for manual verification.
 */
object WinnerMatcher {

    data class MatchResult(
        val matchStatus: String, // NONE, POSSIBLE_MATCH, CONFIRMED_WIN, CONFIRMED_SHORTLIST
        val reason: String?
    )

    fun evaluate(
        announcement: AnnouncementEntity,
        tracker: TrackerRecordEntity?
    ): MatchResult {
        if (tracker == null) return MatchResult("NONE", null)
        val team = tracker.teamName.trim()
        val project = tracker.projectName.trim()
        val appCode = tracker.applicationCode.trim()
        if (team.isEmpty() && project.isEmpty() && appCode.isEmpty()) {
            return MatchResult("NONE", null)
        }

        val corpus = buildString {
            append(announcement.title).append(' ')
            append(announcement.summary).append(' ')
            append(announcement.evidenceSnippet.orEmpty()).append(' ')
            append(announcement.rawTextForMatching.orEmpty())
        }
        val normCorpus = normalize(corpus)

        val isWinnerAnnouncement = announcement.announcementType in setOf("WINNER_LIST", "RESULTS")
        val isShortlistAnnouncement = announcement.announcementType in setOf("SHORTLIST", "FINALIST", "INTERVIEW")

        val exactHits = mutableListOf<String>()
        val partialHits = mutableListOf<String>()

        if (appCode.length >= 3) {
            if (containsExactPhrase(normCorpus, normalize(appCode))) {
                exactHits.add("application ID \"$appCode\"")
            }
        }
        if (team.length >= 3) {
            val normTeam = normalize(team)
            if (containsExactPhrase(normCorpus, normTeam)) {
                exactHits.add("team name \"$team\"")
            } else if (hasTokenOverlap(normCorpus, normTeam)) {
                partialHits.add("team name \"$team\"")
            }
        }
        if (project.length >= 4) {
            val normProject = normalize(project)
            if (containsExactPhrase(normCorpus, normProject)) {
                exactHits.add("project \"$project\"")
            } else if (hasTokenOverlap(normCorpus, normProject)) {
                partialHits.add("project \"$project\"")
            }
        }

        if (exactHits.isNotEmpty()) {
            // Require official winner-type context + non-ambiguous exact match for CONFIRMED_WIN
            val isNegativeContext = normCorpus.contains("not selected") && !normCorpus.contains("winners")
            return when {
                isWinnerAnnouncement && !isNegativeContext && (exactHits.size >= 1) && isWinnerLineContext(normCorpus, listOf(team, project, appCode)) ->
                    MatchResult(
                        "CONFIRMED_WIN",
                        "Official results match ${exactHits.joinToString(" and ")}"
                    )
                isWinnerAnnouncement ->
                    MatchResult(
                        "POSSIBLE_MATCH",
                        "Found ${exactHits.joinToString(" and ")} in results announcement — please verify on the official page"
                    )
                isShortlistAnnouncement ->
                    MatchResult(
                        "CONFIRMED_SHORTLIST",
                        "Official shortlist/finalist update mentions ${exactHits.joinToString(" and ")}"
                    )
                else ->
                    MatchResult(
                        "POSSIBLE_MATCH",
                        "Mentioned ${exactHits.joinToString(" and ")} in official announcement"
                    )
            }
        }

        if (partialHits.isNotEmpty()) {
            return MatchResult(
                "POSSIBLE_MATCH",
                "Possible partial match for ${partialHits.joinToString(" and ")} — manual verification required"
            )
        }

        return MatchResult("NONE", null)
    }

    private fun isWinnerLineContext(normCorpus: String, terms: List<String>): Boolean {
        val winnerKeywords = listOf("winner", "winners", "1st place", "first place", "2nd place", "3rd place", "grand prize", "awarded to", "champion", "laureate")
        val hasWinnerKeyword = winnerKeywords.any { normCorpus.contains(it) }
        if (!hasWinnerKeyword) return false
        return terms.filter { it.length >= 3 }.any { t ->
            val nt = normalize(t)
            val idx = normCorpus.indexOf(nt)
            if (idx < 0) false
            else {
                val windowStart = (idx - 140).coerceAtLeast(0)
                val windowEnd = (idx + nt.length + 140).coerceAtMost(normCorpus.length)
                val window = normCorpus.substring(windowStart, windowEnd)
                winnerKeywords.any { window.contains(it) }
            }
        }
    }

    private fun containsExactPhrase(normCorpus: String, normTerm: String): Boolean {
        if (normTerm.isBlank()) return false
        val pattern = Regex("(?<![a-z0-9])${Regex.escape(normTerm)}(?![a-z0-9])")
        return pattern.containsMatchIn(normCorpus)
    }

    private fun hasTokenOverlap(normCorpus: String, normTerm: String): Boolean {
        val tokens = normTerm.split(" ").filter { it.length >= 4 }
        if (tokens.size < 2) return false
        val matched = tokens.count { containsExactPhrase(normCorpus, it) }
        return matched.toFloat() / tokens.size.toFloat() >= 0.6f
    }

    private fun normalize(input: String): String =
        input.lowercase()
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
}
