package com.bluex.data.db

/** Runs a block in one database transaction. Injected so repositories stay testable without Room. */
interface TransactionRunner {
    suspend operator fun <R> invoke(block: suspend () -> R): R
}

/** Runs the block directly; for tests and fakes. */
object NoTransactionRunner : TransactionRunner {
    override suspend fun <R> invoke(block: suspend () -> R): R = block()
}
