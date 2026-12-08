package finlife.app.controller

import finlife.app.service.GameService
import finlife.app.service.OfferAnswer
import finlife.engine.Payout
import finlife.engine.Track
import finlife.engine.Travel
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/games")
class GameController(
    private val games: GameService,
) {
    @PostMapping
    fun start(
        @RequestHeader(PLAYER) player: UUID,
    ) = games.start(player)

    @GetMapping("/current")
    fun current(
        @RequestHeader(PLAYER) player: UUID,
    ) = games.current(player)

    @PostMapping("/{game}/heirs/{child}")
    fun continueAs(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable child: Int,
    ) = games.continueAs(player, game, child)

    @PutMapping("/{game}/testament")
    fun bequeath(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @RequestParam(required = false) heir: Int?,
    ) = games.bequeath(player, game, heir)

    @PostMapping("/{game}/advance")
    fun advance(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
    ) = games.advance(player, game)

    @PostMapping("/{game}/activities/{activity}")
    fun perform(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable activity: String,
        @RequestParam(defaultValue = "ECONOMY") travel: Travel,
    ) = games.perform(player, game, activity, travel)

    @PostMapping("/{game}/people/{person}/actions/{action}")
    fun interact(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable person: Int,
        @PathVariable action: String,
    ) = games.interact(player, game, person, action)

    @PostMapping("/{game}/dating/{activity}")
    fun meet(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable activity: String,
        @RequestParam(required = false) female: Boolean?,
    ) = games.meet(player, game, activity, female)

    @PostMapping("/{game}/decisions/{decision}/{option}")
    fun answer(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable decision: Int,
        @PathVariable option: String,
    ) = games.answer(player, game, decision, option)

    @PutMapping("/{game}/career/{track}/{path}")
    fun startCareer(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable track: Track,
        @PathVariable path: String,
    ) = games.startCareer(player, game, track, path)

    @PutMapping("/{game}/career/employer")
    fun switchEmployer(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
    ) = games.switchEmployer(player, game)

    @DeleteMapping("/{game}/career")
    fun quitCareer(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
    ) = games.quitCareer(player, game)

    @PutMapping("/{game}/career/overtime/{on}")
    fun overtime(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable on: Boolean,
    ) = games.overtime(player, game, on)

    @PutMapping("/{game}/home/{home}")
    fun moveTo(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable home: String,
        @RequestParam(defaultValue = "false") cash: Boolean,
        @RequestParam(defaultValue = "false") letOld: Boolean,
    ) = games.moveTo(player, game, home, cash, letOld)

    @DeleteMapping("/{game}/home")
    fun moveHome(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @RequestParam(defaultValue = "false") letOld: Boolean,
    ) = games.moveHome(player, game, letOld)

    @PostMapping("/{game}/rentals/{home}")
    fun buyToLet(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable home: String,
        @RequestParam(defaultValue = "false") cash: Boolean,
    ) = games.buyToLet(player, game, home, cash)

    @DeleteMapping("/{game}/rentals/{home}")
    fun sellRental(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable home: String,
    ) = games.sellRental(player, game, home)

    @PutMapping("/{game}/car/{car}")
    fun buyCar(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable car: String,
    ) = games.buyCar(player, game, car)

    @DeleteMapping("/{game}/car")
    fun sellCar(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
    ) = games.sellCar(player, game)

    @PostMapping("/{game}/loans/{offer}")
    fun borrow(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable offer: String,
    ) = games.borrow(player, game, offer)

    @DeleteMapping("/{game}/loans/{index}")
    fun repay(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable index: Int,
    ) = games.repay(player, game, index)

    @PostMapping("/{game}/invest/{product}/buy/{euros}")
    fun buy(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable product: String,
        @PathVariable euros: Int,
    ) = games.buy(player, game, product, euros)

    @PostMapping("/{game}/invest/{product}/sell/{euros}")
    fun sell(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable product: String,
        @PathVariable euros: Int,
    ) = games.sell(player, game, product, euros)

    @PutMapping("/{game}/invest/{product}/plan/{monthly}")
    fun plan(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable product: String,
        @PathVariable monthly: Int,
    ) = games.plan(player, game, product, monthly)

    @PutMapping("/{game}/sport/{sport}")
    fun joinSport(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable sport: String,
    ) = games.joinSport(player, game, sport)

    @DeleteMapping("/{game}/sport")
    fun quitSport(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
    ) = games.quitSport(player, game)

    @PostMapping("/{game}/sport/apply/{team}")
    fun applyToTeam(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable team: String,
    ) = games.applyToTeam(player, game, team)

    @PostMapping("/{game}/sport/offers/{index}/{answer}")
    fun answerOffer(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable index: Int,
        @PathVariable answer: OfferAnswer,
    ) = games.answerOffer(player, game, index, answer)

    @PutMapping("/{game}/business/{type}")
    fun found(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable type: String,
    ) = games.found(player, game, type)

    @PostMapping("/{game}/business/staff/{delta}")
    fun staff(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable delta: Int,
    ) = games.staff(player, game, delta)

    @DeleteMapping("/{game}/business")
    fun sellBusiness(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
    ) = games.sellBusiness(player, game)

    @PostMapping("/{game}/gamble/{gamble}/{stake}")
    fun gamble(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable gamble: String,
        @PathVariable stake: Int,
    ) = games.gamble(player, game, gamble, stake)

    @PostMapping("/{game}/doctor/check-up")
    fun checkUp(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
    ) = games.checkUp(player, game)

    @PostMapping("/{game}/doctor/treat/{illness}")
    fun treat(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable illness: String,
    ) = games.treat(player, game, illness)

    @PutMapping("/{game}/insurance/{plan}")
    fun insure(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable plan: String,
    ) = games.insure(player, game, plan)

    @PostMapping("/{game}/retire/{payout}")
    fun retire(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable payout: Payout,
    ) = games.retire(player, game, payout)

    @PutMapping("/{game}/provisions/{product}/{monthly}")
    fun provide(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable product: String,
        @PathVariable monthly: Int,
    ) = games.provide(player, game, product, monthly)

    @DeleteMapping("/{game}/provisions/{product}")
    fun cancelProvision(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable product: String,
    ) = games.cancelProvision(player, game, product)

    @PutMapping("/{game}/side-jobs/{job}")
    fun takeSideJob(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable job: String,
    ) = games.takeSideJob(player, game, job)

    @DeleteMapping("/{game}/side-jobs/{job}")
    fun quitSideJob(
        @RequestHeader(PLAYER) player: UUID,
        @PathVariable game: UUID,
        @PathVariable job: String,
    ) = games.quitSideJob(player, game, job)
}
