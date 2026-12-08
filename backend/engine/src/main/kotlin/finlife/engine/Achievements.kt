package finlife.engine

/** Something worth celebrating once per life; [reached] sees the state and its net worth. */
class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val reached: (GameState, Money) -> Boolean,
)

/** Unlocked at this age. */
data class Unlocked(
    val id: String,
    val age: Int,
)

private val STUDIES = listOf("Bachelor", "Master", "Staatsexamen")

/** ponytail: the conditions are code, not content, because each one looks at a different corner of the state. */
val ACHIEVEMENTS =
    listOf(
        Achievement("abitur", "Reifeprüfung", "Das Abitur geschafft.") { s, _ -> s.degrees.any { it.name == "Abitur" } },
        Achievement("graduate", "Akademiker:in", "Ein Studium abgeschlossen.") { s, _ ->
            s.degrees.any { d -> STUDIES.any { d.name.startsWith(it) } }
        },
        Achievement("first-job", "Erstes Gehalt", "Den ersten richtigen Job angetreten.") { s, _ -> s.occupation?.track == Track.JOB },
        Achievement("founder", "Selbst und ständig", "Eine eigene Firma gegründet.") { s, _ -> s.business != null },
        Achievement(
            "employer",
            "Mittelstand",
            "Zehn Leute in der eigenen Firma beschäftigt.",
        ) { s, _ -> (s.business?.employees ?: 0) >= 10 },
        Achievement("athlete", "Profi", "Einen Profivertrag unterschrieben.") { s, _ -> s.athlete?.pro == true },
        Achievement("champion", "Champion", "Einen Titel gewonnen.") { s, _ -> s.athlete?.trophies?.isNotEmpty() == true },
        Achievement("married", "Ja, ich will", "Geheiratet.") { s, _ -> s.people.any { it.role == Role.SPOUSE } },
        Achievement("parent", "Eltern", "Ein Kind bekommen.") { s, _ -> s.people.any { it.role == Role.CHILD } },
        Achievement("big-family", "Großfamilie", "Drei Kinder oder mehr.") { s, _ -> s.people.count { it.role == Role.CHILD } >= 3 },
        Achievement("debt-free", "Schuldenfrei", "Einen Kredit komplett abbezahlt.") { s, _ ->
            s.feed.any {
                it.milestone ==
                    Milestone.DEBT_FREE
            }
        },
        Achievement("landlord", "Vermieter:in", "Eine Immobilie vermietet.") { s, _ -> s.rentals.isNotEmpty() },
        Achievement("mogul", "Immobilienmogul", "Drei Immobilien vermietet.") { s, _ -> s.rentals.size >= 3 },
        Achievement("hundred-k", "Sechsstellig", "100.000 € Vermögen.") { _, worth -> worth >= Money.euros(100_000) },
        Achievement("millionaire", "Millionär:in", "Eine Million Euro Vermögen.") { _, worth -> worth >= Money.euros(1_000_000) },
        Achievement("jackpot", "Glückspilz", "Beim Glücksspiel insgesamt 10.000 € im Plus.") { s, _ -> s.gambling >= Money.euros(10_000) },
        Achievement("schufa", "Musterkund:in", "Schufa-Score 100.") { s, _ -> s.creditScore >= 100 },
        Achievement("retired", "Ruhestand", "In Rente gegangen.") { s, _ -> s.retiredAt != null },
        Achievement("old", "Methusalem", "90 Jahre alt geworden.") { s, _ -> s.age >= 90 },
        Achievement("dynasty", "Dynastie", "In der dritten Generation weitergespielt.") { s, _ -> s.ancestors.size >= 2 },
    )
