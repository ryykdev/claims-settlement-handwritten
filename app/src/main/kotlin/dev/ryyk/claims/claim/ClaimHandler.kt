package dev.ryyk.claims.claim

import dev.ryyk.claims.contract.ClaimRepository
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.server.ServerRequest
import org.springframework.web.reactive.function.server.ServerResponse
import reactor.core.publisher.Mono

@Component
class ClaimHandler(
    private val claimRepository: ClaimRepository
) {

    fun getClaims(request: ServerRequest): Mono<ServerResponse> {
        val typeFilter = request.queryParam("type")
            .map { parseType(it) }
            .orElse(null)
        val stateFilter = request.queryParam("state")
            .map { parseState(it) }
            .orElse(null)
        // invalid parameters return 400 BAD_REQUEST
        if (request.queryParam("type").isPresent && typeFilter == null) {
            return ServerResponse.badRequest()
                .bodyValue("Unknown claim type")
        }
        if (request.queryParam("state").isPresent && stateFilter == null) {
            return ServerResponse.badRequest()
                .bodyValue("Unknown claim state")
        }
        val claims = when {
           typeFilter != null && stateFilter != null  ->
               claimRepository.findByClaimTypeAndClaimState(typeFilter, stateFilter)
            typeFilter != null ->
                claimRepository.findByClaimType(typeFilter)
            stateFilter != null ->
                claimRepository.findByClaimState(stateFilter)
            else ->
                claimRepository.findAll()
        }
        return ServerResponse.ok().contentType(MediaType.APPLICATION_JSON)
            .body(claims, ClaimEntity::class.java)
    }

}

private fun parseType(raw: String): ClaimType? =
    ClaimType.entries.find { it.name.equals(raw, ignoreCase = true) }

private fun parseState(raw: String): ClaimState? =
    ClaimState.entries.find { it.name.equals(raw, ignoreCase = true) }