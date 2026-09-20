package dev.ryyk.claims.decision

import dev.ryyk.claims.claim.ClaimEntity
import dev.ryyk.claims.claim.ClaimType
import dev.ryyk.claims.contract.ContractEntity
import dev.ryyk.claims.contract.ContractStatus
import org.springframework.stereotype.Component
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.LocalDateTime

@Component
class DecisionRules {
    // this call requires that all arguments are not-null
    fun processClaim(
        claim: ClaimEntity,
        contract: ContractEntity?,
        associatedClaims: List<ClaimEntity>
    ): DecisionEntity {
        // REJECT if contract null
        if (contract == null) return DecisionEntity(
            id = claim.externalId,
            datetime = LocalDateTime.now(),
            status = DecisionStatus.REJECTED,
            payout = BigDecimal.ZERO,
            reason = DecisionReason.ORPHAN_CLAIM,
        )
        // REJECT if contract status not active
        if (contract.status != ContractStatus.ACTIVE) return DecisionEntity(
            id = claim.externalId,
            datetime = LocalDateTime.now(),
            status = DecisionStatus.REJECTED,
            payout = BigDecimal.ZERO,
            reason = DecisionReason.CONTRACT_NOT_ACTIVE,
        )

        // MANUAL_REVIEW if claim or contract dates are implausible
        val validStartDate = LocalDate.of(2000, 1, 1)
        val validEndDate = LocalDate.now().plusYears(10)
        val contractStart = contract.startLeasing
        val contractEnd = contract.endLeasing
        val incidentDate = claim.incidentDate

        if (contractEnd == null || incidentDate == null)
            return DecisionEntity(
                id = claim.externalId,
                datetime = LocalDateTime.now(),
                status = DecisionStatus.MANUAL_REVIEW,
                payout = BigDecimal.ZERO,
                reason = DecisionReason.IMPLAUSIBLE_DATE,
            )

        if ((contractStart !in validStartDate..validEndDate)
            || incidentDate !in validStartDate..validEndDate
        )
            return DecisionEntity(
                id = claim.externalId,
                datetime = LocalDateTime.now(),
                status = DecisionStatus.MANUAL_REVIEW,
                payout = BigDecimal.ZERO,
                reason = DecisionReason.IMPLAUSIBLE_DATE,
            )

        // REJECT if incident is not within leasing term
        if (incidentDate !in contractStart..contractEnd)
            return DecisionEntity(
                id = claim.externalId,
                datetime = LocalDateTime.now(),
                status = DecisionStatus.REJECTED,
                payout = BigDecimal.ZERO,
                reason = DecisionReason.INCIDENT_OUTSIDE_LEASE,
            )

        // HTTP-CONFLICT 409 if claim is not in decidable state
        if (!claim.claimState.isDecidable) throw ClaimNotDecidableException(
            claim.externalId, "Claim ${claim.externalId} is in a final state ${claim.claimState}"
        )

        // REJECT if not fully contained months
        if (!hasFullyContainedMonths(contractStart, contractEnd, contract.term))
            return DecisionEntity(
                id = claim.externalId,
                datetime = LocalDateTime.now(),
                status = DecisionStatus.MANUAL_REVIEW,
                payout = BigDecimal.ZERO,
                reason = DecisionReason.NOT_FULLY_CONTAINED_MONTHS,
            )

        // REJECT if more than one THEFT, TOTAL_DAMAGE or PAYMENT_DEFAULT
        if (associatedClaimsHaveMultipleContractEndingClaims(claim, associatedClaims))
            return DecisionEntity(
                id = claim.externalId,
                datetime = LocalDateTime.now(),
                status = DecisionStatus.MANUAL_REVIEW,
                payout = BigDecimal.ZERO,
                reason = DecisionReason.MULTIPLE_CONTRACT_ENDING_CLAIMS,
            )

        // REJECT if claim is same day or after THEFT, TOTAL_DAMAGE, PAYMENT_DEFAULT
        if (isOnSameDayOrAfterContractEndingClaim(claim.incidentDate, associatedClaims))
            return DecisionEntity(
                id = claim.externalId,
                datetime = LocalDateTime.now(),
                status = DecisionStatus.MANUAL_REVIEW,
                payout = BigDecimal.ZERO,
                reason = DecisionReason.AFTER_CONTRACT_ENDING_CLAIM,
            )

        // else decide
        return when (claim.claimType) {
            ClaimType.THEFT -> decideTheft(claim, contract, associatedClaims)
            ClaimType.TOTAL_DAMAGE -> decideTotalDamage(claim, contract, associatedClaims)
            ClaimType.PARTIAL_DAMAGE -> decidePartialDamage(claim, contract, associatedClaims)
            ClaimType.PAYMENT_DEFAULT -> decideDefaultPayment(claim, contract, associatedClaims)
            ClaimType.UNKNOWN ->
                return DecisionEntity(
                    id = claim.externalId,
                    datetime = LocalDateTime.now(),
                    status = DecisionStatus.MANUAL_REVIEW,
                    payout = BigDecimal.ZERO,
                    reason = DecisionReason.UNKNOWN_CLAIM_TYPE,
                )

        }
    }


}

// ClaimTypes that end contract: THEFT, TOTAL_DAMAGE, PAYMENT_DEFAULT
private fun isOnSameDayOrAfterContractEndingClaim(
    claimIncidentDate: LocalDate,
    associatedClaims: List<ClaimEntity>
): Boolean {
    for (associated in associatedClaims) {
        if (associated.claimType.isContractEnding && associated.incidentDate != null) {
            if (claimIncidentDate >= associated.incidentDate) return true
        }
    }
    return false
}

// ClaimTypes that end contract: THEFT, TOTAL_DAMAGE, PAYMENT_DEFAULT
private fun associatedClaimsHaveMultipleContractEndingClaims(
    claim: ClaimEntity,
    associatedClaims: List<ClaimEntity>
): Boolean {
    for (associated in associatedClaims) {
        if (associated.claimType.isContractEnding && claim.claimType == associated.claimType) return true
    }

    return false
}

/// if start is not the first, start will be the first of the next month
private fun hasFullyContainedMonths(start: LocalDate, end: LocalDate, term: Int): Boolean {
    // if start is on the first then fully contained months
    val fullyContainedStart = if (start.dayOfMonth == 1) {
        start
    } else {
        // + 1m with day 01
        start.plusMonths(1).withDayOfMonth(1)
    }

    // 2024-09-14 -> 2024-10-01 +1m -1d + 35 (2024-10-31 + 12 + 12 = 2026-10-31 + 11 = 2027-09-31 )
    val fullyContainedEnd = fullyContainedStart.plusMonths(term.toLong()).minusDays(1)

    return fullyContainedEnd == end
}

// assumes preconditions apply - claims after theft are invalid
private fun decideTheft(
    claim: ClaimEntity,
    contract: ContractEntity,
    associatedClaims: List<ClaimEntity>
): DecisionEntity {
    // requires police report
    if (claim.policeReportNumber == "") return DecisionEntity(
        id = claim.externalId,
        datetime = LocalDateTime.now(),
        status = DecisionStatus.REJECTED,
        payout = BigDecimal.ZERO,
        reason = DecisionReason.MISSING_POLICE_REPORT,
    )
    // calc residual value
    val residualValue = calcResidualValue(
        contract.endLeasing!!,
        contract.term,
        contract.netValue,
        claim.incidentDate!!
    )

    // TODO: theft-preconditions
    // - no other approved THEFT or TOTAL_DAMAGE under contract
    //

    return DecisionEntity(
        id = claim.externalId,
        datetime = LocalDateTime.now(),
        status = DecisionStatus.APPROVED,
        payout = residualValue,
        reason = DecisionReason.NONE
    )
}

// assumes preconditions apply
private fun calcResidualValue(
    fullyContainedContractEnd: LocalDate,
    term: Int,
    netValue: BigDecimal,
    incidentDate: LocalDate
): BigDecimal {
    val fullyContainedIncidentDate = if (incidentDate.dayOfMonth == 1) {
        incidentDate
    } else {
        incidentDate.plusMonths(1).withDayOfMonth(1)
    }
    val remainingMonths = fullyContainedIncidentDate
        .until(
            fullyContainedContractEnd
                // normalize for "until" method
                .plusDays(1)
        )
        .toTotalMonths()
    if (netValue > BigDecimal.ZERO) {
        return netValue
            .multiply(BigDecimal(remainingMonths))
            .divide(BigDecimal(term), 2, RoundingMode.HALF_UP)
    } else return BigDecimal.ZERO
}

// assumes preconditions apply
private fun decidePartialDamage(
    claim: ClaimEntity,
    contract: ContractEntity,
    associatedClaims: List<ClaimEntity>
): DecisionEntity {
    val DEDUCTIBLE = BigDecimal("50.00")

    claim.repairCost ?: return DecisionEntity(
        id = claim.externalId,
        datetime = LocalDateTime.now(),
        status = DecisionStatus.MANUAL_REVIEW,
        payout = BigDecimal(0),
        reason = DecisionReason.MISSING_REPAIR_COST
    )

    if (claim.repairCost!! <= DEDUCTIBLE) return DecisionEntity(
        id = claim.externalId,
        datetime = LocalDateTime.now(),
        status = DecisionStatus.REJECTED,
        payout = BigDecimal(0),
        reason = DecisionReason.REPAIR_COST_INSIDE_DEDUCTIBLE
    )

    return DecisionEntity(
        id = claim.externalId,
        datetime = LocalDateTime.now(),
        status = DecisionStatus.APPROVED,
        payout = (claim.repairCost - DEDUCTIBLE).setScale(2, RoundingMode.HALF_UP),
        reason = DecisionReason.NONE
    )
}

// total damage has side effect contract.done which needs to notify ERP system
// also should also not allow later claims
private fun decideTotalDamage(
    claim: ClaimEntity,
    contract: ContractEntity,
    associatedClaims: List<ClaimEntity>
): DecisionEntity {
    val DEDUCTIBLE = BigDecimal("150.00")

    val residualValue = calcResidualValue(
        contract.endLeasing!!,
        contract.term,
        contract.netValue,
        claim.incidentDate!!
    )

    val payout = maxOf(residualValue - DEDUCTIBLE, BigDecimal.ZERO)
        .setScale(2, RoundingMode.HALF_UP)

    return DecisionEntity(
        id = claim.externalId,
        datetime = LocalDateTime.now(),
        status = DecisionStatus.APPROVED,
        payout = payout,
        reason = DecisionReason.NONE
    )
}

private fun decideDefaultPayment(
    claim: ClaimEntity,
    contract: ContractEntity,
    associatedClaims: List<ClaimEntity>
): DecisionEntity {

    return DecisionEntity(
        id = claim.externalId,
        datetime = LocalDateTime.now(),
        status = DecisionStatus.MANUAL_REVIEW,
        payout = BigDecimal.ZERO,
        reason = DecisionReason.PAYMENT_DEFAULT
    )
}
