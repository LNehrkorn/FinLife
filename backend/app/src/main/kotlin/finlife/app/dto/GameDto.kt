package finlife.app.dto

import finlife.engine.ActivityKind
import finlife.engine.Degree
import finlife.engine.FeedEntry
import finlife.engine.Role
import finlife.engine.Stat
import finlife.engine.Track
import java.util.UUID

data class PlayerDto(
    val id: UUID,
)

data class OptionDto(
    val id: String,
    val name: String,
    val description: String?,
    val kind: ActivityKind?,
    val timeCost: Int,
    val cost: Int,
    val blocker: String?,
    val usesLeft: Int?,
)

data class SideJobDto(
    val id: String,
    val name: String,
    val description: String,
    val weeklyHours: Int,
    val monthlyPay: Int,
    val active: Boolean,
    val blocker: String?,
)

data class PersonDto(
    val id: Int,
    val name: String,
    val role: Role,
    val female: Boolean,
    val age: Int,
    val bond: Int,
    val look: Int,
    val actions: List<OptionDto>,
)

data class AnswerDto(
    val id: String,
    val label: String,
)

data class DecisionDto(
    val id: Int,
    val text: String,
    val person: PersonDto?,
    val options: List<AnswerDto>,
)

data class SchoolDto(
    val name: String,
    val grades: List<Double>,
    val average: Double?,
    val untilAge: Int,
    val degree: String?,
)

/** What you do now: training, studies or a job. */
data class CareerDto(
    val track: Track,
    val name: String,
    val title: String,
    val since: Int,
    val years: Int?,
    val monthlyGross: Int,
    val overtime: Boolean,
    val grades: List<Double>,
)

/** A training, study or job you could start, with what it needs and pays. */
data class PathDto(
    val track: Track,
    val id: String,
    val name: String,
    val description: String,
    val years: Int?,
    val weeklyHours: Int,
    val monthlyGross: Int,
    val requires: String?,
    val blocker: String?,
)

data class BudgetLineDto(
    val label: String,
    val monthlyCents: Long,
)

/** Everything the main screen shows, with the server deciding what is possible. */
data class GameDto(
    val id: UUID,
    val seed: Long,
    val name: String,
    val female: Boolean,
    val look: Int,
    val age: Int,
    val stage: String,
    val alive: Boolean,
    val stats: Map<Stat, Int>,
    val moneyCents: Long,
    val budget: List<BudgetLineDto>,
    val timeLeft: Int,
    val weeklyHours: Int,
    val weeklyCapacity: Int,
    val feed: List<FeedEntry>,
    val people: List<PersonDto>,
    val decisions: List<DecisionDto>,
    val school: SchoolDto?,
    val degrees: List<Degree>,
    val career: CareerDto?,
    val paths: List<PathDto>,
    val activities: List<OptionDto>,
    val sideJobs: List<SideJobDto>,
)
