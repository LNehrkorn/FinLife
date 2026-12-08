package finlife.engine

/** Weekly hours bound by school and jobs, and what that leaves for the year. */
class Schedule(
    private val content: GameContent,
    private val careers: Careers,
) {
    private val businesses = Businesses(content)

    fun occupiedHours(state: GameState) =
        content.stagesAt(state.age).sumOf { it.weeklyHours } +
            (state.school?.let { content.school(it.schoolId).weeklyHours } ?: 0) +
            careers.weeklyHours(state) +
            businesses.weeklyHours(state) +
            (state.athlete?.weeklyHours ?: 0) +
            state.sideJobs.sumOf { content.sideJob(it).weeklyHours }

    /** About 40 hours, more when relaxed, less when stressed. */
    fun capacity(state: GameState) = 40 + (50 - state.stats[Stat.STRESS]) / 5

    fun timePerYear(state: GameState) = 12 - occupiedHours(state) / 8
}
