package com.fantasticefive.calma.feature.baseline.data

import com.fantasticefive.calma.BuildConfig

interface AppInfoRepository {
    val versionName: String
}

object BuildInfoRepository : AppInfoRepository {
    override val versionName: String = BuildConfig.VERSION_NAME
}
