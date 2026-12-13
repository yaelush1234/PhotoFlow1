package com.photoflow.app.ui.navigation

const val SETTINGS_ROUTE = "settings"
const val TIMETRAVEL_ROUTE = "timetravel"
const val PICKER_ROUTE = "picker"
const val EDITOR_ROUTE = "editor/{photoId}"

fun editorRoute(photoId: Long) = "editor/$photoId"
const val MISSIONS_ROUTE = "missions"
const val COLLAGE_ROUTE = "collage"
