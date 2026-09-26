package dev.ryyk.claims.decision

import org.springframework.data.annotation.Id
import org.springframework.data.domain.Persistable
import org.springframework.data.relational.core.mapping.Table
import java.math.BigDecimal
import java.time.LocalDateTime
import org.springframework.data.annotation.Transient


@Table("decision")
data class DecisionEntity(
    @Id val id: Long, // claim.external_id
    val datetime: LocalDateTime = LocalDateTime.now(),
    val status: DecisionStatus,
    val payout: BigDecimal = BigDecimal.ZERO,
    val reason: DecisionReason,
): Persistable<Long> {
    @Transient
    private var isNewEntity: Boolean = true
    override fun getId(): Long = id
    override fun isNew(): Boolean = isNewEntity
    fun markExisting() {
        isNewEntity = false
    }
}

enum class DecisionStatus {
    APPROVED,
    REJECTED,
    MANUAL_REVIEW,
}

enum class DecisionReason {
    NONE,
    CONTRACT_NOT_ACTIVE,
    ORPHAN_CLAIM,
    IMPLAUSIBLE_DATE,
    INCIDENT_OUTSIDE_LEASE,
    CLAIM_STATE_FINAL,
    MISSING_POLICE_REPORT,
    NOT_FULLY_CONTAINED_MONTHS,
    REPAIR_COST_INSIDE_DEDUCTIBLE,
    MISSING_REPAIR_COST,
    PAYMENT_DEFAULT,
    UNKNOWN_CLAIM_TYPE,
    MULTIPLE_CONTRACT_ENDING_CLAIMS,
    AFTER_CONTRACT_ENDING_CLAIM
}