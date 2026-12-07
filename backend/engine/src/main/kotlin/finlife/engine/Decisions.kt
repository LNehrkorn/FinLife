package finlife.engine

/** Answers open questions with one of the options the choice event offers. */
class Decisions(
    private val content: GameContent,
) {
    fun answer(
        state: GameState,
        decisionId: Int,
        optionId: String,
    ): GameState {
        val decision = state.decisions.find { it.id == decisionId } ?: throw RuleViolation("Diese Frage ist schon beantwortet.")
        val option = content.choice(decision.eventId).option(optionId)
        val person = decision.personId?.let { id -> state.people.find { it.id == id } }
        val name = person?.firstName.orEmpty()
        val answered =
            state
                .copy(decisions = state.decisions - decision, money = state.money + Money.euros(option.money))
                .affect(option.effects)
                .let { s -> person?.let { s.withPerson(it.after(option)) } ?: s }
                .log(option.text.replace("{name}", name), option.tone)
        val risk = option.risk?.takeIf { state.random().chance(it.chance) } ?: return answered
        return answered
            .copy(money = answered.money + Money.euros(risk.money))
            .affect(risk.effects)
            .log(risk.text.replace("{name}", name), Tone.BAD)
    }

    private fun Person.after(option: ChoiceOption) = bondedBy(option.bond).let { if (option.befriend) it.copy(role = Role.FRIEND) else it }
}
