package dev.ryyk.claims.decision

class ClaimNotDecidableException(
    val internalId: Long,
            message: String = "Claim cannot be decided as its in a final state."
): RuntimeException(message)