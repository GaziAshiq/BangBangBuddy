package com.drafteye.mlbb.feature.meta

import kotlinx.serialization.Serializable

/** Nested destinations inside the Meta tab graph. Typed args round-trip through Navigation Compose 2.8+. */
object MetaRoutes {
    @Serializable data object Dashboard
    @Serializable data class Detail(val heroName: String)
}
