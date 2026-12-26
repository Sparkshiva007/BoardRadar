package com.boardradar.app.domain

import com.boardradar.app.core.JsonCodec
import com.boardradar.app.data.local.InterestWeightEntity
import com.boardradar.app.data.local.OpportunityEntity
import com.boardradar.app.data.local.TrackerRecordEntity
import com.boardradar.app.data.local.UserBehaviorEventEntity
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min

/**
 * Zero-API, local behavioural recommendation engine.
 * Combines:
 *  - Exponential time-decayed behavioural weights (dwell, open, save, share, apply, complete, dismiss, never-show)
 *  - Content feature similarity against user's saved/applied competitions
 *  - User profile preference priors (preferred categories, free hardware priority, India/UG eligibility)
 *  - Controlled exploration boost so emerging categories stay discoverable
 *  - Transparent human-readable explanations for every recommendation
 */
object RecommendationEngine {

    private const val HALF_LIFE_DAYS = 30.0
    private val LN2 = kotlin.math.ln(2.0)

    data class ScoredOpportunity(
        val opportunity: OpportunityEntity,
        val score: Float,
        val matchPercent: Int,
        val primaryReason: String,
        val reasons: List<String>,
        val isBlocked: Boolean
    )

    data class FeatureVector(
        val key: String,
        val label: String,
        val type: String
    )

    fun extractFeatures(opp: OpportunityEntity): List<FeatureVector> {
        val features = mutableListOf<FeatureVector>()
        features.add(FeatureVector("cat:${opp.category}", opp.category, "CATEGORY"))
        parseStringList(opp.categoriesJson).forEach { cat ->
            if (!cat.equals(opp.category, ignoreCase = true)) {
                features.add(FeatureVector("cat:$cat", cat, "CATEGORY"))
            }
        }
        parseStringList(opp.technologiesJson).forEach { tech ->
            features.add(FeatureVector("tech:$tech", tech, "TECH"))
        }
        if (opp.hardwareSupportType != "UNKNOWN" && opp.hardwareSupportType != "NONE") {
            features.add(
                FeatureVector(
                    "hw:${opp.hardwareSupportType}",
                    HardwareSupportType.from(opp.hardwareSupportType).shortLabel,
                    "HARDWARE"
                )
            )
        }
        opp.eventFormat?.takeIf { it != "UNKNOWN" }?.let { fmt ->
            features.add(FeatureVector("fmt:$fmt", fmt.lowercase().replaceFirstChar(Char::uppercase), "FORMAT"))
        }
        features.add(FeatureVector("org:${opp.organiser}", opp.organiser, "ORGANISER"))
        return features.distinctBy { it.key }
    }

    /**
     * Recomputes the full local interest profile from raw behavioural events using exponential decay.
     * Preserves explicit user blocks ("Never show this type again").
     */
    fun recomputeWeights(
        events: List<UserBehaviorEventEntity>,
        opportunitiesById: Map<String, OpportunityEntity>,
        existingWeights: Map<String, InterestWeightEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<InterestWeightEntity> {
        val scoreMap = mutableMapOf<String, Float>()
        val labelMap = mutableMapOf<String, String>()
        val typeMap = mutableMapOf<String, String>()
        val blockedSet = existingWeights.filterValues { it.isBlocked }.keys.toMutableSet()

        for (event in events) {
            val ageDays = max(0.0, (nowMillis - event.timestampEpoch) / 86_400_000.0)
            val decay = exp(-LN2 * ageDays / HALF_LIFE_DAYS).toFloat()

            if (event.eventType == "NEVER_SHOW_CATEGORY" && !event.targetKey.isNullOrBlank()) {
                val key = if (event.targetKey.contains(":")) event.targetKey else "cat:${event.targetKey}"
                blockedSet.add(key)
                labelMap.putIfAbsent(key, event.targetKey.substringAfter(":"))
                typeMap.putIfAbsent(key, "CATEGORY")
                scoreMap[key] = -100f
                continue
            }

            val opp = opportunitiesById[event.opportunityId] ?: continue
            val baseWeight = when (event.eventType) {
                "OPEN" -> 0.4f
                "DWELL" -> min(2.5f, (event.durationMs / 10_000f) * 0.6f)
                "SAVE" -> 3.0f
                "UNSAVE" -> -1.5f
                "SHARE" -> 2.5f
                "APPLY_CLICK" -> 2.8f
                "APPLIED" -> 5.0f
                "SHORTLISTED", "SELECTED", "WON" -> 5.5f
                "COMPLETE" -> 4.0f
                "MORE_LIKE_THIS" -> 6.0f
                "EXPLORE_CATEGORY" -> 1.5f
                "NOT_INTERESTED" -> -4.5f
                "IGNORE" -> -3.0f
                else -> event.weightValue
            }
            val contribution = baseWeight * decay
            for (f in extractFeatures(opp)) {
                val typeMultiplier = when (f.type) {
                    "CATEGORY" -> 1.0f
                    "TECH" -> 0.9f
                    "HARDWARE" -> 0.7f
                    "FORMAT" -> 0.4f
                    "ORGANISER" -> 0.5f
                    else -> 0.5f
                }
                scoreMap[f.key] = (scoreMap[f.key] ?: 0f) + contribution * typeMultiplier
                labelMap.putIfAbsent(f.key, f.label)
                typeMap.putIfAbsent(f.key, f.type)
            }
        }

        val allKeys = scoreMap.keys + blockedSet
        return allKeys.map { key ->
            InterestWeightEntity(
                featureKey = key,
                label = labelMap[key] ?: existingWeights[key]?.label ?: key.substringAfter(":"),
                featureType = typeMap[key] ?: existingWeights[key]?.featureType ?: "CATEGORY",
                score = if (key in blockedSet) -100f else (scoreMap[key] ?: 0f),
                isBlocked = key in blockedSet,
                updatedAtEpoch = nowMillis
            )
        }.sortedByDescending { it.score }
    }

    /**
     * Ranks all opportunities with transparent explanations.
     */
    fun scoreOpportunities(
        opportunities: List<OpportunityEntity>,
        weights: List<InterestWeightEntity>,
        trackerMap: Map<String, TrackerRecordEntity>,
        preferredCategories: Set<String>,
        freeHardwarePriority: Boolean,
        personalisationEnabled: Boolean
    ): List<ScoredOpportunity> {
        val weightByKey = weights.associateBy { it.featureKey }
        val savedOrApplied = trackerMap.values.filter {
            it.isBookmarked || LifecycleStage.from(it.status).isAppliedOrLater
        }.map { it.opportunityId }.toSet()

        val savedFeatures = mutableSetOf<String>()
        opportunities.filter { it.id in savedOrApplied }.forEach { opp ->
            extractFeatures(opp).forEach { if (it.type == "TECH" || it.type == "CATEGORY") savedFeatures.add(it.key) }
        }

        return opportunities.map { opp ->
            val features = extractFeatures(opp)
            val blocked = features.any { weightByKey[it.key]?.isBlocked == true }
            val reasons = mutableListOf<String>()
            var score = 10f

            // 1. India & Undergraduate eligibility alignment
            when (opp.indiaEligibility) {
                "ELIGIBLE" -> {
                    score += 12f
                    reasons.add("Confirmed open to India")
                }
                "EXCLUDED" -> score -= 50f
                else -> score += 2f
            }
            if (opp.studentEligibility == "UNDERGRADUATE" || opp.studentEligibility == "ALL_STUDENTS") {
                score += 6f
            }

            // 2. Verification reliability boost
            when (opp.verificationStatus) {
                "VERIFIED" -> score += 8f
                "PARTIALLY_VERIFIED" -> score += 4f
                "EXPIRED" -> score -= 60f
            }

            // 3. Free hardware priority
            val hwType = HardwareSupportType.from(opp.hardwareSupportType)
            if (freeHardwarePriority && hwType.isHardwareListing) {
                val hwBoost = when (hwType) {
                    HardwareSupportType.DIRECT_FREE -> 14f
                    HardwareSupportType.FREE_AFTER_SELECTION -> 11f
                    HardwareSupportType.PURCHASE_REBATE -> 8f
                    HardwareSupportType.WAITLIST -> 5f
                    HardwareSupportType.SELECTIVE_ASSISTANCE -> 4f
                    HardwareSupportType.HARDWARE_PRIZE_ONLY -> 2f
                    else -> 0f
                }
                score += hwBoost
                if (hwBoost >= 8f) reasons.add(hwType.shortLabel)
            }

            // 4. Profile preferred categories
            if (preferredCategories.any { it.equals(opp.category, ignoreCase = true) }) {
                score += 9f
                reasons.add("Matches ${opp.category}")
            }

            // 5. Behavioural learning signal
            if (personalisationEnabled) {
                var learnedBoost = 0f
                var topLearnedLabel: String? = null
                var topLearnedScore = 0f
                for (f in features) {
                    val w = weightByKey[f.key] ?: continue
                    if (!w.isBlocked) {
                        val clamped = w.score.coerceIn(-12f, 16f)
                        learnedBoost += clamped * 0.7f
                        if (clamped > topLearnedScore) {
                            topLearnedScore = clamped
                            topLearnedLabel = w.label
                        }
                    }
                }
                score += learnedBoost.coerceIn(-25f, 30f)
                if (topLearnedScore >= 2.0f && topLearnedLabel != null) {
                    reasons.add(0, "Because you engaged with $topLearnedLabel")
                }

                // Content similarity to saved/applied competitions
                if (opp.id !in savedOrApplied && savedFeatures.isNotEmpty()) {
                    val overlap = features.count { it.key in savedFeatures }
                    if (overlap >= 2) {
                        score += min(10f, overlap * 2.5f)
                        reasons.add("Similar to competitions you saved")
                    }
                }

                // Mild exploration bonus for unseen categories (prevents echo chambers)
                val catWeight = weightByKey["cat:${opp.category}"]
                if (catWeight == null && opp.indiaEligibility == "ELIGIBLE") {
                    score += 3.5f
                    if (reasons.isEmpty()) reasons.add("New area to explore: ${opp.category}")
                }
            }

            // 6. Suppress ignored opportunities
            val tracker = trackerMap[opp.id]
            if (tracker?.status == LifecycleStage.IGNORED.name || blocked) {
                score -= 45f
            }

            val matchPercent = ((score / 65f) * 100f).toInt().coerceIn(5, 99)
            val primaryReason = reasons.firstOrNull()
                ?: if (opp.indiaEligibility == "UNKNOWN") "Global candidate — verify eligibility"
                else "Hardware competition in ${opp.category}"

            ScoredOpportunity(
                opportunity = opp,
                score = score,
                matchPercent = matchPercent,
                primaryReason = primaryReason,
                reasons = reasons.distinct().take(3),
                isBlocked = blocked
            )
        }.sortedByDescending { it.score }
    }

    fun findSimilar(
        target: OpportunityEntity,
        candidates: List<OpportunityEntity>,
        limit: Int = 5
    ): List<OpportunityEntity> {
        val targetFeatures = extractFeatures(target).map { it.key }.toSet()
        return candidates
            .filter { it.id != target.id && it.status != "EXPIRED" }
            .map { cand ->
                val candFeatures = extractFeatures(cand).map { it.key }.toSet()
                val intersection = targetFeatures.intersect(candFeatures).size
                val union = max(1, targetFeatures.union(candFeatures).size)
                cand to (intersection.toFloat() / union.toFloat())
            }
            .filter { it.second > 0.1f }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    fun parseStringList(json: String): List<String> {
        if (json.isBlank() || json == "[]") return emptyList()
        return runCatching {
            JsonCodec.json.decodeFromString(ListSerializer(String.serializer()), json)
        }.getOrDefault(emptyList())
    }
}
