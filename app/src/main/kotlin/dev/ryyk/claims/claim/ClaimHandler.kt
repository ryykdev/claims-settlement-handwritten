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
            .map { parseClaim(it) }
            .orElse(null)
        val statusFilter = request.queryParam("status")
            .map { parseStatus(it) }
            .orElse(null)
        // invalid parameters return 400 BAD_REQUEST
        if (request.queryParam("type").isPresent && typeFilter == null) {
            return ServerResponse.badRequest()
                .bodyValue("Unknown claim type")
        }
        if (request.queryParam("status").isPresent && statusFilter == null) {
            return ServerResponse.badRequest()
                .bodyValue("Unknown claim status")
        }
        val claims = claimRepository.findAll()
            .filter { claimEntity -> typeFilter?.let { claimEntity.claimType == it } ?: true }
            .filter { claimEntity -> statusFilter?.let { claimEntity.claimState == it  } ?: true }
        return ServerResponse.ok().contentType(MediaType.APPLICATION_JSON)
            .body(claims, ClaimEntity::class.java)
    }

}

private fun parseClaim(raw: String): ClaimType? =
    ClaimType.entries.find { it.name.equals(raw, ignoreCase = true) }

private fun parseStatus(raw: String): ClaimState? =
    ClaimState.entries.find { it.name.equals(raw, ignoreCase = true) }