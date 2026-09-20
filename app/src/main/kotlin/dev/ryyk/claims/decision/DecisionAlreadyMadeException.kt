package dev.ryyk.claims.decision

class DecisionAlreadyMadeException(
    val id: Long,
    message: String = "Decision has already been made."
): RuntimeException(message)