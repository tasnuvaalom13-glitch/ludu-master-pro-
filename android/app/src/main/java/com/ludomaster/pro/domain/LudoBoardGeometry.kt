package com.ludomaster.pro.domain

data class GridCoord(val row: Float, val col: Float)

object LudoBoardGeometry {
    val SAFE_TRACK_INDICES = setOf(0, 8, 13, 21, 26, 34, 39, 47)
    val STAR_TRACK_INDICES = setOf(8, 21, 34, 47)

    val OUTER_TRACK: List<GridCoord> = listOf(
        GridCoord(6f, 1f), GridCoord(6f, 2f), GridCoord(6f, 3f), GridCoord(6f, 4f), GridCoord(6f, 5f),
        GridCoord(5f, 6f), GridCoord(4f, 6f), GridCoord(3f, 6f), GridCoord(2f, 6f), GridCoord(1f, 6f), GridCoord(0f, 6f),
        GridCoord(0f, 7f),
        GridCoord(0f, 8f), GridCoord(1f, 8f), GridCoord(2f, 8f), GridCoord(3f, 8f), GridCoord(4f, 8f), GridCoord(5f, 8f),
        GridCoord(6f, 9f), GridCoord(6f, 10f), GridCoord(6f, 11f), GridCoord(6f, 12f), GridCoord(6f, 13f), GridCoord(6f, 14f),
        GridCoord(7f, 14f),
        GridCoord(8f, 14f), GridCoord(8f, 13f), GridCoord(8f, 12f), GridCoord(8f, 11f), GridCoord(8f, 10f), GridCoord(8f, 9f),
        GridCoord(9f, 8f), GridCoord(10f, 8f), GridCoord(11f, 8f), GridCoord(12f, 8f), GridCoord(13f, 8f), GridCoord(14f, 8f),
        GridCoord(14f, 7f),
        GridCoord(14f, 6f), GridCoord(13f, 6f), GridCoord(12f, 6f), GridCoord(11f, 6f), GridCoord(10f, 6f), GridCoord(9f, 6f),
        GridCoord(8f, 5f), GridCoord(8f, 4f), GridCoord(8f, 3f), GridCoord(8f, 2f), GridCoord(8f, 1f), GridCoord(8f, 0f),
        GridCoord(7f, 0f), GridCoord(6f, 0f)
    )

    val HOME_COLUMNS: Map<PlayerColor, List<GridCoord>> = mapOf(
        PlayerColor.RED to listOf(
            GridCoord(7f, 1f), GridCoord(7f, 2f), GridCoord(7f, 3f), GridCoord(7f, 4f), GridCoord(7f, 5f)
        ),
        PlayerColor.GREEN to listOf(
            GridCoord(1f, 7f), GridCoord(2f, 7f), GridCoord(3f, 7f), GridCoord(4f, 7f), GridCoord(5f, 7f)
        ),
        PlayerColor.YELLOW to listOf(
            GridCoord(7f, 13f), GridCoord(7f, 12f), GridCoord(7f, 11f), GridCoord(7f, 10f), GridCoord(7f, 9f)
        ),
        PlayerColor.BLUE to listOf(
            GridCoord(13f, 7f), GridCoord(12f, 7f), GridCoord(11f, 7f), GridCoord(10f, 7f), GridCoord(9f, 7f)
        )
    )

    val YARD_SLOTS: Map<PlayerColor, List<GridCoord>> = mapOf(
        PlayerColor.RED to listOf(
            GridCoord(1.75f, 1.75f), GridCoord(1.75f, 3.25f), GridCoord(3.25f, 1.75f), GridCoord(3.25f, 3.25f)
        ),
        PlayerColor.GREEN to listOf(
            GridCoord(1.75f, 10.75f), GridCoord(1.75f, 12.25f), GridCoord(3.25f, 10.75f), GridCoord(3.25f, 12.25f)
        ),
        PlayerColor.YELLOW to listOf(
            GridCoord(10.75f, 10.75f), GridCoord(10.75f, 12.25f), GridCoord(12.25f, 10.75f), GridCoord(12.25f, 12.25f)
        ),
        PlayerColor.BLUE to listOf(
            GridCoord(10.75f, 1.75f), GridCoord(10.75f, 3.25f), GridCoord(12.25f, 1.75f), GridCoord(12.25f, 3.25f)
        )
    )

    val FINISHED_SPOTS: Map<PlayerColor, GridCoord> = mapOf(
        PlayerColor.RED to GridCoord(7f, 6.15f),
        PlayerColor.GREEN to GridCoord(6.15f, 7f),
        PlayerColor.YELLOW to GridCoord(7f, 7.85f),
        PlayerColor.BLUE to GridCoord(7.85f, 7f)
    )

    fun getGlobalTrackIndex(color: PlayerColor, progress: Int): Int? {
        if (progress !in 0..50) return null
        return (color.startOffset + progress) % 52
    }

    /**
     * Maps a shared outer-track index (0..51) to its strictly-open Station Zone
     * computed from each player's startOffset in normal clockwise movement order,
     * excluding both boundary token-entry cells:
     * RED: 1..12, GREEN: 14..25, YELLOW: 27..38, BLUE: 40..51.
     * Token-entry cells (0, 13, 26, 39) return null.
     */
    fun getStationZoneForTrackIndex(trackIndex: Int?): PlayerColor? {
        if (trackIndex == null || trackIndex !in 0..51) return null
        val ordered = PlayerColor.entries.sortedBy { it.startOffset }
        for (i in ordered.indices) {
            val owner = ordered[i]
            val start = owner.startOffset
            val nextStart = ordered[(i + 1) % ordered.size].startOffset
            val zoneLength = (nextStart - start + 52) % 52
            val offsetFromStart = (trackIndex - start + 52) % 52
            if (offsetFromStart == 0) return null // Token-entry cell excluded
            if (offsetFromStart in 1 until zoneLength) return owner
        }
        return null
    }

    fun getTokenStationZone(color: PlayerColor, progress: Int): PlayerColor? {
        val trackIdx = getGlobalTrackIndex(color, progress) ?: return null
        return getStationZoneForTrackIndex(trackIdx)
    }

    fun getTokenCoord(color: PlayerColor, slotIndex: Int, progress: Int): GridCoord {
        return when {
            progress < 0 -> YARD_SLOTS.getValue(color)[slotIndex]
            progress <= 50 -> OUTER_TRACK[(color.startOffset + progress) % 52]
            progress <= 55 -> HOME_COLUMNS.getValue(color)[progress - 51]
            else -> FINISHED_SPOTS.getValue(color)
        }
    }
}
