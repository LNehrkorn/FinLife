package finlife.app.service

import finlife.app.dto.GameDto
import finlife.app.entity.GameEntity
import finlife.app.mapper.GameDtoMapper
import finlife.app.mapper.GameStateMapper
import finlife.app.repository.GameRepository
import finlife.app.repository.GameStateRepository
import finlife.app.repository.PlayerRepository
import finlife.engine.Activities
import finlife.engine.Businesses
import finlife.engine.Careers
import finlife.engine.Decisions
import finlife.engine.Doctor
import finlife.engine.Finances
import finlife.engine.Gambling
import finlife.engine.GameState
import finlife.engine.Inheritance
import finlife.engine.Investments
import finlife.engine.LifeFactory
import finlife.engine.Payout
import finlife.engine.Pensions
import finlife.engine.Relationships
import finlife.engine.SideJobs
import finlife.engine.Sports
import finlife.engine.Track
import finlife.engine.Travel
import finlife.engine.year.YearPipeline
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.util.UUID
import kotlin.random.Random

enum class OfferAnswer { ACCEPT, REJECT, NEGOTIATE }

/** Loads a life, lets the engine apply one decision, stores the result. No game rules live here. */
@Service
@Transactional
class GameService(
    private val players: PlayerRepository,
    private val games: GameRepository,
    private val states: GameStateRepository,
    private val stateMapper: GameStateMapper,
    private val dtoMapper: GameDtoMapper,
    private val lives: LifeFactory,
    private val year: YearPipeline,
    private val activities: Activities,
    private val relationships: Relationships,
    private val decisions: Decisions,
    private val careers: Careers,
    private val finances: Finances,
    private val sideJobs: SideJobs,
    private val investments: Investments,
    private val sports: Sports,
    private val doctor: Doctor,
    private val pensions: Pensions,
    private val gambling: Gambling,
    private val businesses: Businesses,
    private val inheritance: Inheritance,
) {
    fun start(playerId: UUID): GameDto {
        if (!players.exists(playerId)) throw notFound("Spieler")
        val game = GameEntity(UUID.randomUUID(), playerId).also(games::save)
        return save(game, lives.create(Random.nextInt(Int.MAX_VALUE).toLong()))
    }

    /** After death: a new game as one of the children, carrying the inheritance and the economy over. */
    fun continueAs(
        playerId: UUID,
        gameId: UUID,
        child: Int,
    ): GameDto {
        val dead = load(games.findByIdAndPlayer(gameId, playerId) ?: throw notFound("Spielstand"))
        val heir = inheritance.continueAs(dead, child)
        return save(GameEntity(UUID.randomUUID(), playerId).also(games::save), heir)
    }

    fun bequeath(
        playerId: UUID,
        gameId: UUID,
        child: Int?,
    ) = update(playerId, gameId) { inheritance.bequeath(it, child) }

    @Transactional(readOnly = true)
    fun current(playerId: UUID) =
        (games.findLatestByPlayer(playerId) ?: throw notFound("Spielstand")).let { dtoMapper.toDto(it.id, load(it)) }

    fun advance(
        playerId: UUID,
        gameId: UUID,
    ) = update(playerId, gameId, year::advance)

    fun perform(
        playerId: UUID,
        gameId: UUID,
        activity: String,
        travel: Travel,
    ) = update(playerId, gameId) { activities.perform(it, activity, travel) }

    fun interact(
        playerId: UUID,
        gameId: UUID,
        person: Int,
        action: String,
    ) = update(playerId, gameId) { relationships.interact(it, person, action) }

    fun meet(
        playerId: UUID,
        gameId: UUID,
        activity: String,
        female: Boolean?,
    ) = update(playerId, gameId) { relationships.meet(it, activity, female) }

    fun answer(
        playerId: UUID,
        gameId: UUID,
        decision: Int,
        option: String,
    ) = update(playerId, gameId) { decisions.answer(it, decision, option) }

    fun startCareer(
        playerId: UUID,
        gameId: UUID,
        track: Track,
        path: String,
    ) = update(playerId, gameId) { careers.start(it, track, path) }

    fun switchEmployer(
        playerId: UUID,
        gameId: UUID,
    ) = update(playerId, gameId) { careers.switchEmployer(it) }

    fun quitCareer(
        playerId: UUID,
        gameId: UUID,
    ) = update(playerId, gameId, careers::quit)

    fun overtime(
        playerId: UUID,
        gameId: UUID,
        on: Boolean,
    ) = update(playerId, gameId) { careers.overtime(it, on) }

    fun moveTo(
        playerId: UUID,
        gameId: UUID,
        home: String,
        cash: Boolean,
        letOld: Boolean,
    ) = update(playerId, gameId) { finances.moveTo(it, home, cash, letOld) }

    fun moveHome(
        playerId: UUID,
        gameId: UUID,
        letOld: Boolean,
    ) = update(playerId, gameId) { finances.moveHome(it, letOld) }

    fun buyToLet(
        playerId: UUID,
        gameId: UUID,
        home: String,
        cash: Boolean,
    ) = update(playerId, gameId) { finances.buyToLet(it, home, cash) }

    fun sellRental(
        playerId: UUID,
        gameId: UUID,
        home: String,
    ) = update(playerId, gameId) { finances.sellRental(it, home) }

    fun buyCar(
        playerId: UUID,
        gameId: UUID,
        car: String,
    ) = update(playerId, gameId) { finances.buyCar(it, car) }

    fun sellCar(
        playerId: UUID,
        gameId: UUID,
    ) = update(playerId, gameId, finances::sellCar)

    fun borrow(
        playerId: UUID,
        gameId: UUID,
        offer: String,
    ) = update(playerId, gameId) { finances.borrow(it, offer) }

    fun repay(
        playerId: UUID,
        gameId: UUID,
        index: Int,
    ) = update(playerId, gameId) { finances.repay(it, index) }

    fun buy(
        playerId: UUID,
        gameId: UUID,
        product: String,
        euros: Int,
    ) = update(playerId, gameId) { investments.buy(it, product, euros) }

    fun sell(
        playerId: UUID,
        gameId: UUID,
        product: String,
        euros: Int,
    ) = update(playerId, gameId) { investments.sell(it, product, euros) }

    fun plan(
        playerId: UUID,
        gameId: UUID,
        product: String,
        monthly: Int,
    ) = update(playerId, gameId) { investments.plan(it, product, monthly) }

    fun joinSport(
        playerId: UUID,
        gameId: UUID,
        sport: String,
    ) = update(playerId, gameId) { sports.join(it, sport) }

    fun quitSport(
        playerId: UUID,
        gameId: UUID,
    ) = update(playerId, gameId, sports::quit)

    fun applyToTeam(
        playerId: UUID,
        gameId: UUID,
        team: String,
    ) = update(playerId, gameId) { sports.apply(it, team) }

    fun answerOffer(
        playerId: UUID,
        gameId: UUID,
        index: Int,
        answer: OfferAnswer,
    ) = update(playerId, gameId) {
        when (answer) {
            OfferAnswer.ACCEPT -> sports.accept(it, index)
            OfferAnswer.REJECT -> sports.reject(it, index)
            OfferAnswer.NEGOTIATE -> sports.negotiate(it, index)
        }
    }

    fun found(
        playerId: UUID,
        gameId: UUID,
        type: String,
    ) = update(playerId, gameId) { businesses.found(it, type) }

    fun staff(
        playerId: UUID,
        gameId: UUID,
        delta: Int,
    ) = update(playerId, gameId) { businesses.staff(it, delta) }

    fun sellBusiness(
        playerId: UUID,
        gameId: UUID,
    ) = update(playerId, gameId, businesses::sell)

    fun gamble(
        playerId: UUID,
        gameId: UUID,
        gamble: String,
        stake: Int,
    ) = update(playerId, gameId) { gambling.play(it, gamble, stake) }

    fun checkUp(
        playerId: UUID,
        gameId: UUID,
    ) = update(playerId, gameId, doctor::checkUp)

    fun treat(
        playerId: UUID,
        gameId: UUID,
        illness: String,
    ) = update(playerId, gameId) { doctor.treat(it, illness) }

    fun insure(
        playerId: UUID,
        gameId: UUID,
        plan: String,
    ) = update(playerId, gameId) { doctor.insure(it, plan) }

    fun retire(
        playerId: UUID,
        gameId: UUID,
        payout: Payout,
    ) = update(playerId, gameId) { pensions.retire(it, payout) }

    fun provide(
        playerId: UUID,
        gameId: UUID,
        product: String,
        monthly: Int,
    ) = update(playerId, gameId) { pensions.provide(it, product, monthly) }

    fun cancelProvision(
        playerId: UUID,
        gameId: UUID,
        product: String,
    ) = update(playerId, gameId) { pensions.cancel(it, product) }

    fun takeSideJob(
        playerId: UUID,
        gameId: UUID,
        job: String,
    ) = update(playerId, gameId) { sideJobs.take(it, job) }

    fun quitSideJob(
        playerId: UUID,
        gameId: UUID,
        job: String,
    ) = update(playerId, gameId) { sideJobs.quit(it, job) }

    private fun load(game: GameEntity) = stateMapper.toDomain(states.findLatest(game.id))

    private fun save(
        game: GameEntity,
        state: GameState,
    ): GameDto {
        states.save(stateMapper.toEntity(game.id, state))
        return dtoMapper.toDto(game.id, state)
    }

    private fun update(
        playerId: UUID,
        gameId: UUID,
        change: (GameState) -> GameState,
    ) = (games.findByIdAndPlayer(gameId, playerId) ?: throw notFound("Spielstand")).let { save(it, change(load(it))) }

    private fun notFound(what: String) = ResponseStatusException(HttpStatus.NOT_FOUND, "$what nicht gefunden.")
}
