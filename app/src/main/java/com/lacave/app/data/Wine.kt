
package com.lacave.app.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Wine(
    val id: String,

    @SerialName("group_id")
    val groupId: String,

    val name: String,

    val producer: String? = null,
    val vintage: Int? = null,
    val denomination: String? = null,
    val region: String? = null,
    val country: String? = null,

    @SerialName("grape_varieties")
    val grapeVarieties: List<String>? = null,

    val alcohol: Double? = null,
    val description: String? = null,

    @SerialName("label_photo")
    val labelPhoto: String? = null
)

data class WineWithImage(
    val wine: Wine,
    val imageUrl: String?
)
