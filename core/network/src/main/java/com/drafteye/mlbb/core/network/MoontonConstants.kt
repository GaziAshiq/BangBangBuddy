package com.drafteye.mlbb.core.network

object MoontonConstants {
    const val BASE_URL: String = "https://api.gms.moontontech.com/"
    const val APP_ID: String = "2669606"
    const val ACT_ID: String = "2669607"
    const val LANG: String = "en"
    const val ORIGIN: String = "https://www.mobilelegends.com"

    const val HEADER_APP_ID: String = "X-AppId"
    const val HEADER_ACT_ID: String = "X-ActId"
    const val HEADER_LANG: String = "X-Lang"
    const val HEADER_ORIGIN: String = "Origin"
    const val HEADER_AUTHORIZATION: String = "Authorization"
    const val HEADER_CONTENT_TYPE: String = "Content-Type"
    const val CONTENT_TYPE_JSON: String = "application/json"

    /** Path that returns the enigma key. Never signed. */
    const val PATH_BASEV4: String = "/api/act/basev4"

    /** Default ranking source id (7-day window). */
    const val DEFAULT_SOURCE_ID: String = "2756569"
}
