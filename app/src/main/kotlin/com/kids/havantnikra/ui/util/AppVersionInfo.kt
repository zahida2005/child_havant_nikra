package com.kids.havantnikra.ui.util

import com.kids.havantnikra.BuildConfig

object AppVersionInfo {
    const val APP_HEBREW_NAME: String = "בלש הקריאה"
    const val REPOSITORY_NAME: String = "child_havant_nikra"
    val owner: String get() = BuildConfig.APP_OWNER
    val versionName: String get() = BuildConfig.VERSION_NAME
    val versionCode: Int get() = BuildConfig.VERSION_CODE
    val gitTag: String get() = BuildConfig.GIT_TAG
    val displayVersion: String get() = "v$versionName (Build $versionCode)"
}
