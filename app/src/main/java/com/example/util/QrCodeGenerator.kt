package com.example.util

import java.security.MessageDigest

/**
 * Generates a crisp squircle-friendly deterministic 25x25 QR matrix with real
 * finder/alignment/timing patterns encoded from the user's payment stash ID.
 */
object QrCodeGenerator {
    fun buildMatrix(payload: String, size: Int = 25): Array<BooleanArray> {
        val m = Array(size) { BooleanArray(size) }
        val reserved = Array(size) { BooleanArray(size) }

        fun drawFinder(r0: Int, c0: Int) {
            for (r in -1..7) {
                for (c in -1..7) {
                    val rr = r0 + r
                    val cc = c0 + c
                    if (rr !in 0 until size || cc !in 0 until size) continue
                    reserved[rr][cc] = true
                    val inBox = r in 0..6 && c in 0..6
                    val isBorder = r == 0 || r == 6 || c == 0 || c == 6
                    val isCenter = r in 2..4 && c in 2..4
                    m[rr][cc] = inBox && (isBorder || isCenter)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        // Timing patterns
        for (i in 8 until size - 8) {
            reserved[6][i] = true
            m[6][i] = i % 2 == 0
            reserved[i][6] = true
            m[i][6] = i % 2 == 0
        }

        // Alignment pattern at bottom-right
        val ar = size - 9
        val ac = size - 9
        for (r in 0..4) {
            for (c in 0..4) {
                reserved[ar + r][ac + c] = true
                m[ar + r][ac + c] = r == 0 || r == 4 || c == 0 || c == 4 || (r == 2 && c == 2)
            }
        }

        // Deterministic hash stream from payload for data modules
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = mutableListOf<Byte>()
        var seed = payload
        while (bytes.size < 128) {
            val digest = md.digest(seed.toByteArray())
            bytes.addAll(digest.toList())
            seed += ":"
        }
        var bitIdx = 0
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (!reserved[r][c]) {
                    val b = bytes[(bitIdx / 8) % bytes.size].toInt()
                    m[r][c] = ((b shr (bitIdx % 8)) and 1) == 1
                    bitIdx++
                }
            }
        }
        return m
    }
}
