/*
 * Copyright (c) 2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.utilities

const val MARKER_BUNDLE_ADDRESS = "address"
const val MARKER_BUNDLE_LABEL = "label"
const val MARKER_BUNDLE_TYPE = "type"

enum class MarkerBundleType(val value: String) {
    LOCATION("location"), FAVORITE("favorite"), LAST_SIGNED("lastSigned");

    override fun toString(): String {
        return value
    }
}