package com.drafteye.mlbb.core.hashing

/**
 * Normalized coordinates (0.0f .. 1.0f) for a hero portrait slot on MLBB draft screen in landscape.
 */
data class DraftSlot(
    val id: String,
    val type: SlotType,
    val index: Int, // 0..4
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
) {
    enum class SlotType {
        BLUE_BAN,
        RED_BAN,
        BLUE_PICK,
        RED_PICK,
    }

    companion object {
        /**
         * Standard normalized layout for competitive MLBB draft screens (16:9 / 20:9 landscape).
         */
        fun standardSlots(): List<DraftSlot> {
            val list = mutableListOf<DraftSlot>()

            // 5 Blue Pick slots stacked on the left
            val pickHeight = 0.125f
            val pickSpacing = 0.015f
            val pickTopStart = 0.16f
            for (i in 0 until 5) {
                list.add(
                    DraftSlot(
                        id = "blue_pick_$i",
                        type = SlotType.BLUE_PICK,
                        index = i,
                        left = 0.015f,
                        top = pickTopStart + i * (pickHeight + pickSpacing),
                        width = 0.075f,
                        height = pickHeight,
                    )
                )
            }

            // 5 Red Pick slots stacked on the right
            for (i in 0 until 5) {
                list.add(
                    DraftSlot(
                        id = "red_pick_$i",
                        type = SlotType.RED_PICK,
                        index = i,
                        left = 0.910f,
                        top = pickTopStart + i * (pickHeight + pickSpacing),
                        width = 0.075f,
                        height = pickHeight,
                    )
                )
            }

            // 5 Blue Ban slots (top header, left side)
            val banWidth = 0.045f
            val banHeight = 0.070f
            val banSpacing = 0.008f
            val blueBanLeftStart = 0.120f
            for (i in 0 until 5) {
                list.add(
                    DraftSlot(
                        id = "blue_ban_$i",
                        type = SlotType.BLUE_BAN,
                        index = i,
                        left = blueBanLeftStart + i * (banWidth + banSpacing),
                        top = 0.055f,
                        width = banWidth,
                        height = banHeight,
                    )
                )
            }

            // 5 Red Ban slots (top header, right side)
            val redBanLeftStart = 0.615f
            for (i in 0 until 5) {
                list.add(
                    DraftSlot(
                        id = "red_ban_$i",
                        type = SlotType.RED_BAN,
                        index = i,
                        left = redBanLeftStart + i * (banWidth + banSpacing),
                        top = 0.055f,
                        width = banWidth,
                        height = banHeight,
                    )
                )
            }

            return list
        }
    }
}
