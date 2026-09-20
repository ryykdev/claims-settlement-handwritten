package dev.ryyk.claims.decision

import dev.ryyk.claims.claim.ClaimEntity
import dev.ryyk.claims.claim.ClaimState
import dev.ryyk.claims.claim.ClaimType
import dev.ryyk.claims.contract.ContractEntity
import dev.ryyk.claims.contract.ContractStatus
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DecisionTest {

    private val rules = DecisionRules()

    @Test
    fun `reject if claim is orphan - contract is null`() {
        val updated = LocalDateTime.now()
        val externalId = 780110L
        val claimType = ClaimType.PARTIAL_DAMAGE
        val claimState = ClaimState.INVESTIGATION
        val claim = ClaimEntity(
            updated = updated,
            externalId = externalId,
            claimType = claimType,
            claimState = claimState,
            saleOrderNumber = "KAU-003945",
            incidentDate = LocalDate.of(2026, 4, 2),
            reportedDate = LocalDate.of(2026, 4, 4),
            policeReportNumber = "",
            repairCost = BigDecimal("412.50"),
            description = "Sturz auf Radweg, Schaltwerk und Laufrad beschädigt"
        )
        val contract = null

        val result = rules.processClaim(claim, contract, emptyList())

        assertEquals(externalId, result.id)
        assertEquals(DecisionStatus.REJECTED, result.status)
        assertEquals(BigDecimal.ZERO, result.payout)
        assertEquals(DecisionReason.ORPHAN_CLAIM, result.reason)
    }

    @Test
    fun `REJECT if contract status not active`() {
        val updated = LocalDateTime.now()
        val externalId = 780110L
        val claim = ClaimEntity(
            updated = updated,
            externalId = externalId,
            claimType = ClaimType.PARTIAL_DAMAGE,
            claimState = ClaimState.INVESTIGATION,
            saleOrderNumber = "KAU-003945",
            incidentDate = LocalDate.of(2026, 4, 2),
            reportedDate = LocalDate.of(2026, 4, 4),
            policeReportNumber = "",
            repairCost = BigDecimal("412.50"),
            description = "Sturz auf Radweg, Schaltwerk und Laufrad beschädigt"
        )
        val contract = ContractEntity(
            updated = updated,
            name = "ELV-100377",
            saleOrderNumber = "KAU-004311",
            partnerId = 3001,
            partnerName = "René Böhm",
            customerCompanyId = 214,
            customerCompanyName = "Kanzlei Böttcher & Partner",
            frameNumber = "SPZ4412",
            brand = "Specialized",
            model = "Turbo Vado 4.0",
            netValue = BigDecimal("4650.00"),
            startLeasing = LocalDate.of(2023,5,1),
            endLeasing = LocalDate.of(2026,4,3),
            term = 36,
            insuranceRate = BigDecimal("5.80"),
            status = ContractStatus.DONE,
        )

        val result = rules.processClaim(claim, contract, emptyList())

        assertEquals(externalId, result.id)
        assertEquals(DecisionStatus.REJECTED, result.status)
        assertEquals(BigDecimal.ZERO, result.payout)
        assertEquals(DecisionReason.CONTRACT_NOT_ACTIVE, result.reason)
    }

    @Test
    fun `MANUAL_REVIEW if claim has implausible date`() {
        val updated = LocalDateTime.now()
        val externalId = 780110L
        val claim = ClaimEntity(
            updated = updated,
            externalId = 780110,
            claimType = ClaimType.PARTIAL_DAMAGE,
            claimState = ClaimState.INVESTIGATION,
            saleOrderNumber = "KAU-003945",
            incidentDate = LocalDate.of(204, 4, 2),
            reportedDate = LocalDate.of(2026, 4, 4),
            policeReportNumber = "",
            repairCost = BigDecimal("412.50"),
            description = "Sturz auf Radweg, Schaltwerk und Laufrad beschädigt"
        )
        val contract = ContractEntity(
            updated = updated,
            name = "ELV-100377",
            saleOrderNumber = "KAU-004311",
            partnerId = 3001,
            partnerName = "René Böhm",
            customerCompanyId = 214,
            customerCompanyName = "Kanzlei Böttcher & Partner",
            frameNumber = "SPZ4412",
            brand = "Specialized",
            model = "Turbo Vado 4.0",
            netValue = BigDecimal("4650.00"),
            startLeasing = LocalDate.of(2023,5,1),
            endLeasing = LocalDate.of(2026,4,3),
            term = 36,
            insuranceRate = BigDecimal("5.80"),
            status = ContractStatus.ACTIVE,
        )

        val result = rules.processClaim(claim, contract, emptyList())

        assertEquals(externalId, result.id)
        assertEquals(DecisionStatus.MANUAL_REVIEW, result.status)
        assertEquals(BigDecimal.ZERO, result.payout)
        assertEquals(DecisionReason.IMPLAUSIBLE_DATE, result.reason)
    }

    @Test
    fun `REJECT if claim incident is not within leasing term`() {
        val updated = LocalDateTime.now()
        val externalId = 780110L
        val claim = ClaimEntity(
            updated = updated,
            externalId = 780110,
            claimType = ClaimType.PARTIAL_DAMAGE,
            claimState = ClaimState.INVESTIGATION,
            saleOrderNumber = "KAU-003945",
            incidentDate = LocalDate.of(2022, 4, 2),
            reportedDate = LocalDate.of(2026, 4, 4),
            policeReportNumber = "",
            repairCost = BigDecimal("412.50"),
            description = "Sturz auf Radweg, Schaltwerk und Laufrad beschädigt"
        )
        val contract = ContractEntity(
            updated = updated,
            name = "ELV-100377",
            saleOrderNumber = "KAU-004311",
            partnerId = 3001,
            partnerName = "René Böhm",
            customerCompanyId = 214,
            customerCompanyName = "Kanzlei Böttcher & Partner",
            frameNumber = "SPZ4412",
            brand = "Specialized",
            model = "Turbo Vado 4.0",
            netValue = BigDecimal("4650.00"),
            startLeasing = LocalDate.of(2023,5,1),
            endLeasing = LocalDate.of(2026,4,3),
            term = 36,
            insuranceRate = BigDecimal("5.80"),
            status = ContractStatus.ACTIVE,
        )

        val result = rules.processClaim(claim, contract, emptyList())

        assertEquals(externalId, result.id)
        assertEquals(DecisionStatus.REJECTED, result.status)
        assertEquals(BigDecimal.ZERO, result.payout)
        assertEquals(DecisionReason.INCIDENT_OUTSIDE_LEASE, result.reason)
    }

    @Test
    fun `REJECT if claim is not in decidable state`() {
        val updated = LocalDateTime.now()
        val externalId = 785210L
        val claim = ClaimEntity(
            updated = updated,
            externalId = 785210,
            claimType = ClaimType.PARTIAL_DAMAGE,
            claimState = ClaimState.SETTLED,
            saleOrderNumber = "KAU-003945",
            incidentDate = LocalDate.of(2022, 11, 8),
            reportedDate = LocalDate.of(2025,11,10),
            policeReportNumber = "",
            repairCost = BigDecimal("89.90"),
            description = "Sturz auf Radweg, Schaltwerk und Laufrad beschädigt"
        )
        val contract = ContractEntity(
            updated = updated,
            name = "ELV-100377",
            saleOrderNumber = "KAU-004311",
            partnerId = 3001,
            partnerName = "René Böhm",
            customerCompanyId = 214,
            customerCompanyName = "Kanzlei Böttcher & Partner",
            frameNumber = "SPZ4412",
            brand = "Specialized",
            model = "Turbo Vado 4.0",
            netValue = BigDecimal("4650.00"),
            startLeasing = LocalDate.of(2024,5,1),
            endLeasing = LocalDate.of(2027,4,3),
            term = 36,
            insuranceRate = BigDecimal("5.80"),
            status = ContractStatus.ACTIVE,
        )

        val result = rules.processClaim(claim, contract, emptyList())

        assertEquals(externalId, result.id)
        assertEquals(DecisionStatus.REJECTED, result.status)
        assertEquals(BigDecimal.ZERO, result.payout)
        assertEquals(DecisionReason.INCIDENT_OUTSIDE_LEASE, result.reason)
    }

    @Test
    fun `REJECT if contract duration and term is not fully contained months`() {
        val updated = LocalDateTime.now()
        val externalId = 785210L
        val claim = ClaimEntity(
            updated = updated,
            externalId = 785210,
            claimType = ClaimType.PARTIAL_DAMAGE,
            claimState = ClaimState.AWAITING_DOCUMENTS,
            saleOrderNumber = "KAU-003945",
            incidentDate = LocalDate.of(2024, 11, 8),
            reportedDate = LocalDate.of(2024,11,8),
            policeReportNumber = "",
            repairCost = BigDecimal("89.90"),
            description = "Sturz auf Radweg, Schaltwerk und Laufrad beschädigt"
        )
        val contract = ContractEntity(
            updated = updated,
            name = "ELV-100377",
            saleOrderNumber = "KAU-004311",
            partnerId = 3001,
            partnerName = "René Böhm",
            customerCompanyId = 214,
            customerCompanyName = "Kanzlei Böttcher & Partner",
            frameNumber = "SPZ4412",
            brand = "Specialized",
            model = "Turbo Vado 4.0",
            netValue = BigDecimal("4650.00"),
            startLeasing = LocalDate.of(2024,5,15),
            endLeasing = LocalDate.of(2027,4,30),
            term = 36,
            insuranceRate = BigDecimal("5.80"),
            status = ContractStatus.ACTIVE,
        )

        val should = DecisionEntity(
            id = 780110,
            datetime = updated,
            status = DecisionStatus.MANUAL_REVIEW,
            payout = BigDecimal.ZERO,
            reason = DecisionReason.NOT_FULLY_CONTAINED_MONTHS)

        val result = rules.processClaim(claim, contract, emptyList())

        assertEquals(externalId, result.id)
        assertEquals(DecisionStatus.MANUAL_REVIEW, result.status)
        assertEquals(BigDecimal.ZERO, result.payout)
        assertEquals(DecisionReason.NOT_FULLY_CONTAINED_MONTHS, result.reason)
    }

    @Test
    fun `APPROVE if contract duration and term is not fully contained months`() {
        val updated = LocalDateTime.now()
        val externalId = 785210L
        val repairCost = BigDecimal("89.90")
        val claim = ClaimEntity(
            updated = updated,
            externalId = 785210,
            claimType = ClaimType.PARTIAL_DAMAGE,
            claimState = ClaimState.AWAITING_DOCUMENTS,
            saleOrderNumber = "KAU-003945",
            incidentDate = LocalDate.of(2024, 11, 8),
            reportedDate = LocalDate.of(2024,11,8),
            policeReportNumber = "",
            repairCost = repairCost,
            description = "Sturz auf Radweg, Schaltwerk und Laufrad beschädigt"
        )
        val contract = ContractEntity(
            updated = updated,
            name = "ELV-100377",
            saleOrderNumber = "KAU-004311",
            partnerId = 3001,
            partnerName = "René Böhm",
            customerCompanyId = 214,
            customerCompanyName = "Kanzlei Böttcher & Partner",
            frameNumber = "SPZ4412",
            brand = "Specialized",
            model = "Turbo Vado 4.0",
            netValue = BigDecimal("4650.00"),
            startLeasing = LocalDate.of(2024,2,1),
            endLeasing = LocalDate.of(2027,1,31),
            term = 36,
            insuranceRate = BigDecimal("5.80"),
            status = ContractStatus.ACTIVE,
        )

        val result = rules.processClaim(claim, contract, emptyList())

        assertEquals(externalId, result.id)
        assertEquals(DecisionStatus.APPROVED, result.status)
        assertEquals(repairCost - BigDecimal("50.00"), result.payout)
        assertEquals(DecisionReason.NONE, result.reason)
    }

    @Test
    fun `TOTAL DAMAGE RESIDUAL VALUE calculate NOTES example`() {
        val updated = LocalDateTime.now()
        val externalId = 778120L
        val claim = ClaimEntity(
            updated = updated,
            externalId = 778120,
            claimType = ClaimType.THEFT,
            claimState = ClaimState.AWAITING_DOCUMENTS,
            saleOrderNumber = "KAU-003945",
            incidentDate = LocalDate.of(2026,3,23),
            reportedDate = LocalDate.of(2026,3,27),
            policeReportNumber = "BE-2026-193482",
            repairCost = BigDecimal("89.90"),
            description = "Fahrrad aus Tiefgarage entwendet, Schloss aufgebrochen"
        )
        val contract = ContractEntity(
            updated = updated,
            name = "ELV-100234",
            saleOrderNumber = "KAU-003945",
            partnerId = 3001,
            partnerName = "René Böhm",
            customerCompanyId = 214,
            customerCompanyName = "Kanzlei Böttcher & Partner",
            frameNumber = "SPZ4412",
            brand = "Specialized",
            model = "Turbo Vado 4.0",
            netValue = BigDecimal("3499.00"),
            startLeasing = LocalDate.of(2024,9,1),
            endLeasing = LocalDate.of(2027,8,31),
            term = 36,
            insuranceRate = BigDecimal("4.53"),
            status = ContractStatus.ACTIVE,
        )

        val result = rules.processClaim(claim, contract, emptyList())

        assertEquals(778120, result.id)
        assertEquals(DecisionStatus.APPROVED, result.status)
        assertEquals(BigDecimal("1652.31"), result.payout)
        assertEquals(DecisionReason.NONE, result.reason)
    }


    @Test
    fun `DECIDE PARTIAL DAMAGE`() {
        val updated = LocalDateTime.now()
        val claim = ClaimEntity(
            updated = updated,
            externalId = 780110,
            claimType = ClaimType.PARTIAL_DAMAGE,
            claimState = ClaimState.AWAITING_DOCUMENTS,
            saleOrderNumber = "KAU-003945",
            incidentDate = LocalDate.of(2026,4,2),
            reportedDate = LocalDate.of(2026,4,4),
            policeReportNumber = "",
            repairCost = BigDecimal("412.50"),
            description = "Sturz auf Radweg, Schaltwerk und Laufrad beschädigt"
        )
        val contract = ContractEntity(
            updated = updated,
            name = "ELV-100234",
            saleOrderNumber = "KAU-003945",
            partnerId = 3001,
            partnerName = "René Böhm",
            customerCompanyId = 214,
            customerCompanyName = "Kanzlei Böttcher & Partner",
            frameNumber = "SPZ4412",
            brand = "Specialized",
            model = "Turbo Vado 4.0",
            netValue = BigDecimal("3499.00"),
            startLeasing = LocalDate.of(2024,9,1),
            endLeasing = LocalDate.of(2027,8,31),
            term = 36,
            insuranceRate = BigDecimal("4.53"),
            status = ContractStatus.ACTIVE,
        )

        val result = rules.processClaim(claim, contract, emptyList())

        assertEquals(780110, result.id)
        assertEquals(DecisionStatus.APPROVED, result.status)
        assertEquals(BigDecimal("362.50"), result.payout)
        assertEquals(DecisionReason.NONE, result.reason)
    }

    @Test
    fun `DECIDE TOTAL_DAMAGE`() {
        val updated = LocalDateTime.now()
        val claim = ClaimEntity(
            updated = updated,
            externalId = 781020,
            claimType = ClaimType.TOTAL_DAMAGE,
            claimState = ClaimState.AWAITING_DOCUMENTS,
            saleOrderNumber = "KAU-004601",
            incidentDate = LocalDate.of(2026,5,14),
            reportedDate = LocalDate.of(2026,5,16),
            policeReportNumber = "",
            repairCost = null,
            description = "Unfall mit PKW, Rahmen gebrochen, wirtschaftlicher Totalschaden"
        )
        val contract = ContractEntity(
            updated = updated,
            name = "ELV-100489",
            saleOrderNumber = "KAU-004601",
            partnerId = 3001,
            partnerName = "René Böhm",
            customerCompanyId = 214,
            customerCompanyName = "Kanzlei Böttcher & Partner",
            frameNumber = "SPZ4412",
            brand = "Specialized",
            model = "Turbo Vado 4.0",
            netValue = BigDecimal("5200.00"),
            startLeasing = LocalDate.of(2025,7,1),
            //                                          2026-6-01 -> 25months / 36 * 5200.00 - 150.00
            endLeasing = LocalDate.of(2028,6,30),
            term = 36,
            insuranceRate = BigDecimal("6.10"),
            status = ContractStatus.ACTIVE,
        )

        val result = rules.processClaim(claim, contract, emptyList())

        assertEquals(781020, result.id)
        assertEquals(DecisionStatus.APPROVED, result.status)
        assertEquals(BigDecimal("3461.11"), result.payout)
        assertEquals(DecisionReason.NONE, result.reason)
    }

    @Test
    fun `DECIDE claim that is after contract ending claim`() {
        val updated = LocalDateTime.now()
        val claim = ClaimEntity(
            updated = updated,
            externalId = 781020,
            claimType = ClaimType.PARTIAL_DAMAGE,
            claimState = ClaimState.AWAITING_DOCUMENTS,
            saleOrderNumber = "KAU-004601",
            incidentDate = LocalDate.of(2026,6,14),
            reportedDate = LocalDate.of(2026,5,16),
            policeReportNumber = "",
            repairCost = BigDecimal("333.33"),
            description = "Unfall mit PKW, Rahmen gebrochen, wirtschaftlicher Totalschaden"
        )
        val claimContractEnding = ClaimEntity(
            updated = updated,
            externalId = 781020,
            claimType = ClaimType.TOTAL_DAMAGE,
            claimState = ClaimState.AWAITING_DOCUMENTS,
            saleOrderNumber = "KAU-004601",
            incidentDate = LocalDate.of(2026,5,14),
            reportedDate = LocalDate.of(2026,5,16),
            policeReportNumber = "",
            repairCost = BigDecimal("565.90"),
            description = "Unfall mit PKW, Rahmen gebrochen, wirtschaftlicher Totalschaden"
        )
        val contract = ContractEntity(
            updated = updated,
            name = "ELV-100489",
            saleOrderNumber = "KAU-004601",
            partnerId = 3001,
            partnerName = "René Böhm",
            customerCompanyId = 214,
            customerCompanyName = "Kanzlei Böttcher & Partner",
            frameNumber = "SPZ4412",
            brand = "Specialized",
            model = "Turbo Vado 4.0",
            netValue = BigDecimal("5200.00"),
            startLeasing = LocalDate.of(2025,7,1),
            //                                          2026-6-01 -> 25months / 36 * 5200.00 - 150.00
            endLeasing = LocalDate.of(2028,6,30),
            term = 36,
            insuranceRate = BigDecimal("6.10"),
            status = ContractStatus.ACTIVE,
        )

        val result = rules.processClaim(claim, contract, listOf(claimContractEnding))

        assertEquals(781020, result.id)
        assertEquals(DecisionStatus.MANUAL_REVIEW, result.status)
        assertEquals(BigDecimal.ZERO, result.payout)
        assertEquals(DecisionReason.AFTER_CONTRACT_ENDING_CLAIM, result.reason)
    }

    @Test
    fun `DECIDE claim that is on some day of contract ending claim`() {
        val updated = LocalDateTime.now()
        val claim = ClaimEntity(
            updated = updated,
            externalId = 781020,
            claimType = ClaimType.PARTIAL_DAMAGE,
            claimState = ClaimState.AWAITING_DOCUMENTS,
            saleOrderNumber = "KAU-004601",
            incidentDate = LocalDate.of(2026,5,14),
            reportedDate = LocalDate.of(2026,5,16),
            policeReportNumber = "",
            repairCost = BigDecimal("333.33"),
            description = "Unfall mit PKW, Rahmen gebrochen, wirtschaftlicher Totalschaden"
        )
        val claimContractEnding = ClaimEntity(
            updated = updated,
            externalId = 781020,
            claimType = ClaimType.TOTAL_DAMAGE,
            claimState = ClaimState.AWAITING_DOCUMENTS,
            saleOrderNumber = "KAU-004601",
            incidentDate = LocalDate.of(2026,5,14),
            reportedDate = LocalDate.of(2026,5,16),
            policeReportNumber = "",
            repairCost = BigDecimal("565.90"),
            description = "Unfall mit PKW, Rahmen gebrochen, wirtschaftlicher Totalschaden"
        )
        val contract = ContractEntity(
            updated = updated,
            name = "ELV-100489",
            saleOrderNumber = "KAU-004601",
            partnerId = 3001,
            partnerName = "René Böhm",
            customerCompanyId = 214,
            customerCompanyName = "Kanzlei Böttcher & Partner",
            frameNumber = "SPZ4412",
            brand = "Specialized",
            model = "Turbo Vado 4.0",
            netValue = BigDecimal("5200.00"),
            startLeasing = LocalDate.of(2025,7,1),
            //                                          2026-6-01 -> 25months / 36 * 5200.00 - 150.00
            endLeasing = LocalDate.of(2028,6,30),
            term = 36,
            insuranceRate = BigDecimal("6.10"),
            status = ContractStatus.ACTIVE,
        )

        val result = rules.processClaim(claim, contract, listOf(claimContractEnding))

        assertEquals(781020, result.id)
        assertEquals(DecisionStatus.MANUAL_REVIEW, result.status)
        assertEquals(BigDecimal.ZERO, result.payout)
        assertEquals(DecisionReason.AFTER_CONTRACT_ENDING_CLAIM, result.reason)
    }

    @Test
    fun `DECIDE claim with multiple contract ending claims`() {
        val updated = LocalDateTime.now()
        val claim = ClaimEntity(
            updated = updated,
            externalId = 781020,
            claimType = ClaimType.TOTAL_DAMAGE,
            claimState = ClaimState.AWAITING_DOCUMENTS,
            saleOrderNumber = "KAU-004601",
            incidentDate = LocalDate.of(2026,6,14),
            reportedDate = LocalDate.of(2026,5,16),
            policeReportNumber = "",
            repairCost = BigDecimal("333.33"),
            description = "Unfall mit PKW, Rahmen gebrochen, wirtschaftlicher Totalschaden"
        )
        val claimContractEnding = ClaimEntity(
            updated = updated,
            externalId = 781020,
            claimType = ClaimType.TOTAL_DAMAGE,
            claimState = ClaimState.AWAITING_DOCUMENTS,
            saleOrderNumber = "KAU-004601",
            incidentDate = LocalDate.of(2026,5,14),
            reportedDate = LocalDate.of(2026,5,16),
            policeReportNumber = "",
            repairCost = BigDecimal("565.90"),
            description = "Unfall mit PKW, Rahmen gebrochen, wirtschaftlicher Totalschaden"
        )
        val contract = ContractEntity(
            updated = updated,
            name = "ELV-100489",
            saleOrderNumber = "KAU-004601",
            partnerId = 3001,
            partnerName = "René Böhm",
            customerCompanyId = 214,
            customerCompanyName = "Kanzlei Böttcher & Partner",
            frameNumber = "SPZ4412",
            brand = "Specialized",
            model = "Turbo Vado 4.0",
            netValue = BigDecimal("5200.00"),
            startLeasing = LocalDate.of(2025,7,1),
            //                                          2026-6-01 -> 25months / 36 * 5200.00 - 150.00
            endLeasing = LocalDate.of(2028,6,30),
            term = 36,
            insuranceRate = BigDecimal("6.10"),
            status = ContractStatus.ACTIVE,
        )

        val result = rules.processClaim(claim, contract, listOf(claimContractEnding))

        assertEquals(781020, result.id)
        assertEquals(DecisionStatus.MANUAL_REVIEW, result.status)
        assertEquals(BigDecimal.ZERO, result.payout)
        assertEquals(DecisionReason.MULTIPLE_CONTRACT_ENDING_CLAIMS, result.reason)
    }

    @Test
    fun `decideClaim in final state throws 409`() {
        val updated = LocalDateTime.now()
        val claim = ClaimEntity(
            updated = updated,
            externalId = 778120,
            claimType = ClaimType.THEFT,
            claimState = ClaimState.SETTLED,
            saleOrderNumber = "KAU-003945",
            incidentDate = LocalDate.of(2026,6,14),
            reportedDate = LocalDate.of(2026,5,16),
            policeReportNumber = "",
            repairCost = BigDecimal("333.33"),
            description = "Unfall mit PKW, Rahmen gebrochen, wirtschaftlicher Totalschaden"
        )
        val contract = ContractEntity(
            updated = updated,
            name = "ELV-100489",
            saleOrderNumber = "KAU-004601",
            partnerId = 3001,
            partnerName = "René Böhm",
            customerCompanyId = 214,
            customerCompanyName = "Kanzlei Böttcher & Partner",
            frameNumber = "SPZ4412",
            brand = "Specialized",
            model = "Turbo Vado 4.0",
            netValue = BigDecimal("5200.00"),
            startLeasing = LocalDate.of(2025,7,1),
            endLeasing = LocalDate.of(2028,6,30),
            term = 36,
            insuranceRate = BigDecimal("6.10"),
            status = ContractStatus.ACTIVE,
        )

        val ex = assertFailsWith<ClaimNotDecidableException> {
            rules.processClaim(claim, contract, emptyList())
        }

        assertEquals(778120L, ex.internalId)
    }

    @Test
    fun `REJECT if contract is cancel`() {
        val updated = LocalDateTime.now()
        val claim = ClaimEntity(
            updated = updated,
            externalId = 780110,
            claimType = ClaimType.PARTIAL_DAMAGE,
            claimState = ClaimState.AWAITING_DOCUMENTS,
            saleOrderNumber = "KAU-003945",
            incidentDate = LocalDate.of(2026,4,2),
            reportedDate = LocalDate.of(2026,4,4),
            policeReportNumber = "",
            repairCost = BigDecimal("412.50"),
            description = "Unfall mit PKW, Rahmen gebrochen, wirtschaftlicher Totalschaden"
        )
        val contract = ContractEntity(
            updated = updated,
            name = "ELV-100455",
            saleOrderNumber = "KAU-004521",
            partnerId = 3188,
            partnerName = "Tobias Krüger",
            customerCompanyId = 301,
            customerCompanyName = "Möbelhaus Schäfer KG",
            frameNumber = "SPZ4412",
            brand = "Specialized",
            model = "Turbo Vado 4.0",
            netValue = BigDecimal("5200.00"),
            startLeasing = LocalDate.of(2024,6,1),
            endLeasing = LocalDate.of(2027,5,31),
            term = 36,
            insuranceRate = BigDecimal("6.10"),
            status = ContractStatus.CANCEL,
        )

        val decision = rules.processClaim(claim, contract, emptyList())

        assertEquals(DecisionReason.CONTRACT_NOT_ACTIVE, decision.reason)
        assertEquals(DecisionStatus.REJECTED, decision.status)
    }
}