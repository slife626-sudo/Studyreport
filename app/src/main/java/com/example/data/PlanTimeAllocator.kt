package com.example.data

private const val STEP_MINUTES = 5

/**
 * Splits [targetMinutes] across [tasks] in proportion to each task's own estimate.
 * Every share is rounded to 5 minutes and the shares always add up to exactly [targetMinutes].
 * If the target is too small to give every task a share, the original estimates are kept.
 */
fun allocateDailyTarget(tasks: List<PlanTaskItem>, targetMinutes: Int): List<PlanTaskItem> {
    val totalWeight = tasks.sumOf { it.estimatedMinutes.coerceAtLeast(1) }
    val totalSteps = targetMinutes / STEP_MINUTES
    if (tasks.isEmpty() || totalSteps < tasks.size) return tasks

    val weights = tasks.map { it.estimatedMinutes.coerceAtLeast(1) }
    val steps = weights.map { totalSteps * it / totalWeight }.toMutableList()
    val byLargestRemainder = tasks.indices.sortedByDescending { totalSteps * weights[it] % totalWeight }
    repeat(totalSteps - steps.sum()) { i -> steps[byLargestRemainder[i]] += 1 }
    if (steps.any { it == 0 }) return tasks

    val minutes = steps.map { it * STEP_MINUTES }.toMutableList()
    minutes[weights.indexOf(weights.max())] += targetMinutes % STEP_MINUTES
    return tasks.mapIndexed { i, task -> task.copy(estimatedMinutes = minutes[i]) }
}
