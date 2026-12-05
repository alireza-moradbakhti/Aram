package com.cashman.feature.goals.presentation

const val GOAL_ID_ARG = "goalId"

const val GOAL_EDITOR_ROUTE = "goal-editor?$GOAL_ID_ARG={$GOAL_ID_ARG}"
const val CONTRIBUTE_ROUTE = "contribute/{$GOAL_ID_ARG}"
const val GOAL_DETAIL_ROUTE = "goal/{$GOAL_ID_ARG}"

fun goalEditorRoute(goalId: String? = null): String =
    if (goalId == null) "goal-editor" else "goal-editor?$GOAL_ID_ARG=$goalId"

fun contributeRoute(goalId: String): String = "contribute/$goalId"

fun goalDetailRoute(goalId: String): String = "goal/$goalId"
