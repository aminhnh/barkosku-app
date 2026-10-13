package com.barkosku.app.data

import com.barkosku.app.model.ItemCondition

fun itemConditionToDbValue(display: String): ItemCondition? = when (display) {
    "Baru" -> ItemCondition.BARU
    "Seperti Baru" -> ItemCondition.SEPERTI_BARU
    "Jarang Dipakai" -> ItemCondition.JARANG_DIPAKAI
    "Sering Dipakai" -> ItemCondition.SERING_DIPAKAI
    else -> null
}

fun ItemCondition.toDisplayLabel(): String = when (this) {
    ItemCondition.BARU -> "Baru"
    ItemCondition.SEPERTI_BARU -> "Seperti Baru"
    ItemCondition.JARANG_DIPAKAI -> "Jarang Dipakai"
    ItemCondition.SERING_DIPAKAI -> "Sering Dipakai"
}

fun ItemCondition.toDbValue(): String = when (this) {
    ItemCondition.BARU -> "baru"
    ItemCondition.SEPERTI_BARU -> "seperti_baru"
    ItemCondition.JARANG_DIPAKAI -> "jarang_dipakai"
    ItemCondition.SERING_DIPAKAI -> "sering_dipakai"
}
