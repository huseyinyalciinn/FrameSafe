package com.huseyindev.framesafe.data.catalog

/**
 * Compares dot-separated catalog version strings such as "2026.12.13.1" vs "2026.12.07.1".
 */
object CatalogVersionComparator {

    fun isNewer(candidate: String, current: String): Boolean {
        return compare(candidate, current) > 0
    }

    fun compare(left: String, right: String): Int {
        val leftParts = left.trim().split('.').filter { it.isNotEmpty() }
        val rightParts = right.trim().split('.').filter { it.isNotEmpty() }
        val maxLen = maxOf(leftParts.size, rightParts.size)

        for (i in 0 until maxLen) {
            val lPart = leftParts.getOrNull(i) ?: "0"
            val rPart = rightParts.getOrNull(i) ?: "0"

            val lNum = lPart.toLongOrNull()
            val rNum = rPart.toLongOrNull()

            val cmp = if (lNum != null && rNum != null) {
                lNum.compareTo(rNum)
            } else {
                lPart.compareTo(rPart, ignoreCase = true)
            }
            if (cmp != 0) return cmp
        }
        return 0
    }
}
