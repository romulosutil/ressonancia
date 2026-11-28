package br.com.ressonancia.core.rules

import br.com.ressonancia.core.model.DeterministicRngSnapshot

object DeterministicRng {
    const val VERSION = "splitmix64-v1"

    fun create(seed: Long): DeterministicRngSnapshot =
        DeterministicRngSnapshot(
            version = VERSION,
            initialSeed = seed,
            currentState = seed,
            stepCount = 0L
        )

    fun nextLong(snapshot: DeterministicRngSnapshot): Pair<Long, DeterministicRngSnapshot> {
        val nextState = snapshot.currentState + -0x61c8864680b583ebL // 0x9E3779B97F4A7C15UL
        var z = nextState
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L // 0xBF58476D1CE4E5B9UL
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L // 0x94D049BB133111EBUL
        val result = z xor (z ushr 31)
        return result to snapshot.copy(
            currentState = nextState,
            stepCount = snapshot.stepCount + 1L
        )
    }

    fun nextInt(snapshot: DeterministicRngSnapshot, bound: Int): Pair<Int, DeterministicRngSnapshot> {
        require(bound > 0) { "bound must be positive: $bound" }
        val (raw, nextSnap) = nextLong(snapshot)
        val positive = raw ushr 1
        val value = (positive % bound.toLong()).toInt()
        return value to nextSnap
    }

    fun rollD6(snapshot: DeterministicRngSnapshot): Pair<Int, DeterministicRngSnapshot> {
        val (zeroToFive, nextSnap) = nextInt(snapshot, 6)
        return (zeroToFive + 1) to nextSnap
    }

    fun <T> shuffle(snapshot: DeterministicRngSnapshot, items: List<T>): Pair<List<T>, DeterministicRngSnapshot> {
        if (items.size <= 1) return items.toList() to snapshot
        val mutable = items.toMutableList()
        var currentSnap = snapshot
        for (i in mutable.size - 1 downTo 1) {
            val (j, nextSnap) = nextInt(currentSnap, i + 1)
            currentSnap = nextSnap
            if (i != j) {
                val tmp = mutable[i]
                mutable[i] = mutable[j]
                mutable[j] = tmp
            }
        }
        return mutable.toList() to currentSnap
    }
}
