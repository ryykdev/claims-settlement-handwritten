package dev.ryyk.claims.contract


import dev.ryyk.claims.claim.ClaimEntity
import dev.ryyk.claims.claim.ClaimState
import dev.ryyk.claims.claim.ClaimType
import org.springframework.data.repository.reactive.ReactiveCrudRepository
import org.springframework.stereotype.Repository
import reactor.core.publisher.Flux

@Repository
interface ClaimRepository : ReactiveCrudRepository<ClaimEntity, Long> {
    fun findBySaleOrderNumber(saleOrderNumber: String): Flux<ClaimEntity>
    fun findByClaimType(claimType: ClaimType?): Flux<ClaimEntity>
    fun findByClaimState(claimState: ClaimState?): Flux<ClaimEntity>
    fun findByClaimTypeAndClaimState(claimType: ClaimType?, claimState: ClaimState?): Flux<ClaimEntity>
}
