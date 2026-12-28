package com.github.laxika.magicalvibes.ai.simulation;

import com.github.laxika.magicalvibes.cards.a.AuguryRaven;
import com.github.laxika.magicalvibes.cards.b.BolassCitadel;
import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.c.CourserOfKruphix;
import com.github.laxika.magicalvibes.cards.c.CrucibleOfWorlds;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.f.Firebolt;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.g.GeologicalAppraiser;
import com.github.laxika.magicalvibes.cards.g.GuffRewritesHistory;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.cards.r.RodOfAbsorption;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.t.ThinkTwice;
import com.github.laxika.magicalvibes.cards.y.YawgmothsWill;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromTopOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.cast.CastOption;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
@DisplayName("The simulated player casts from the graveyard, exile and the top of a library")
class GameSimulatorZoneCastTest {

    private GameTestHarness harness;
    private Player player1;
    private Player player2;
    private GameData gd;
    private GameSimulator simulator;

    @BeforeEach
    void playerOnesMainPhase() {
        harness = new GameTestHarness();
        player1 = harness.getPlayer1();
        player2 = harness.getPlayer2();
        gd = harness.getGameData();
        harness.skipMulligan();
        simulator = HeadlessSimulationContext.getSimulator();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        mainPhase();
    }

    private void mainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private void lands(int count, Supplier<Card> land) {
        for (int i = 0; i < count; i++) {
            harness.addToBattlefield(player1, land.get());
        }
    }

    private List<SimulationAction> actions() {
        return simulator.getLegalActions(gd, player1.getId());
    }

    private List<CastOption> zoneCasts() {
        return actions().stream().filter(SimulationAction.BeginZoneCast.class::isInstance)
                .map(action -> ((SimulationAction.BeginZoneCast) action).option()).toList();
    }

    private void apply(SimulationAction action) {
        simulator.applyAction(gd, player1.getId(), action);
    }

    private void cast(CastOption option) {
        apply(new SimulationAction.BeginZoneCast(option));
    }

    private void pass() {
        apply(new SimulationAction.PassPriority());
    }

    private long untappedLands() {
        return gd.playerBattlefields.get(player1.getId()).stream().filter(land -> !land.isTapped()).count();
    }

    private boolean onBattlefield(Card card) {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .anyMatch(permanent -> permanent.getOriginalCard().getId().equals(card.getId()));
    }

    private boolean exiled(Card card) {
        return gd.findExiledCard(card.getId()) != null;
    }

    @Test
    @DisplayName("Spells cast from exile without paying, one at a time, are cast one after another until none is left")
    void castsEachSpellOfARoundOfFreeCasts() {
        Permanent rod = harness.addToBattlefieldAndReturn(player1, new RodOfAbsorption());
        Card opt = new Opt();
        Card divination = new Divination();
        gd.addToExile(player1.getId(), opt, rod.getId());
        gd.addToExile(player1.getId(), divination, rod.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, 0, 4, null);

        pass();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(exiled(opt)).isFalse();
        assertThat(exiled(divination)).isFalse();
        assertThat(gd.stack).extracting(entry -> entry.getCard().getId())
                .containsExactly(opt.getId(), divination.getId());
    }

    @Test
    @DisplayName("A sorcery with flashback is cast from the graveyard, its target a decision of the search")
    void castsAFlashbackSorceryAtATarget() {
        lands(5, Mountain::new);
        Firebolt firebolt = new Firebolt();
        harness.setGraveyard(player1, List.of(new Forest(), firebolt));
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThat(zoneCasts()).singleElement()
                .satisfies(option -> assertThat(option.cardId()).isEqualTo(firebolt.getId()));
        cast(zoneCasts().getFirst());
        SimulationAction atBears = new SimulationAction.AnswerCastStep(CastStep.TARGETS,
                new InteractionAnswer.PermanentChosen(bears.getId()));
        assertThat(actions()).contains(atBears);
        apply(atBears);
        pass();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(exiled(firebolt)).isTrue();
        assertThat(untappedLands()).isZero();
    }

    @Test
    @DisplayName("A flashback cost the player can't pay offers no cast")
    void offersNoUnaffordableFlashback() {
        lands(4, Mountain::new);
        harness.setGraveyard(player1, List.of(new Firebolt()));

        assertThat(zoneCasts()).isEmpty();
    }

    @Test
    @DisplayName("Instants and lands in another zone are left to other decisions")
    void offersNoInstantsOrLands() {
        lands(3, Island::new);
        harness.setGraveyard(player1, List.of(new ThinkTwice(), new Forest()));
        harness.addToBattlefield(player1, new CrucibleOfWorlds());

        assertThat(zoneCasts()).isEmpty();
    }

    @Test
    @DisplayName("A foretold card is cast from exile for its foretell cost")
    void castsAForetoldCard() {
        AuguryRaven raven = new AuguryRaven();
        harness.setHand(player1, List.of(raven));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.foretell(player1, 0);
        gd.turnNumber++;
        lands(4, Island::new);

        assertThat(zoneCasts()).hasSize(1);
        cast(zoneCasts().getFirst());
        pass();

        assertThat(onBattlefield(raven)).isTrue();
        assertThat(untappedLands()).isEqualTo(3);
    }

    @Test
    @DisplayName("A creature card its player may cast from exile is cast, its instant Adventure isn't offered")
    void castsACreatureFromExile() {
        BonecrusherGiant giant = new BonecrusherGiant();
        gd.addToExile(player1.getId(), giant);
        gd.grantExilePlayPermission(giant.getId(), new ExilePlayPermissionEffect(player1.getId()), null,
                player1.getId(), Duration.PERMANENT);
        lands(3, Mountain::new);

        assertThat(zoneCasts()).singleElement()
                .satisfies(option -> assertThat(option.face()).isEqualTo(CastOption.Face.FRONT));
        cast(zoneCasts().getFirst());
        pass();

        assertThat(onBattlefield(giant)).isTrue();
    }

    @Test
    @DisplayName("Bolas's Citadel casts the top card of the library for life")
    void castsTheTopCardForLife() {
        harness.addToBattlefield(player1, new BolassCitadel());
        HillGiant giant = new HillGiant();
        harness.setLibrary(player1, List.of(giant, new Forest()));
        int life = gd.getLife(player1.getId());

        assertThat(zoneCasts()).singleElement()
                .satisfies(option -> assertThat(option.cardId()).isEqualTo(giant.getId()));
        cast(zoneCasts().getFirst());
        pass();

        assertThat(onBattlefield(giant)).isTrue();
        assertThat(gd.getLife(player1.getId())).isEqualTo(life - 4);
    }

    @Test
    @DisplayName("A top card the player could cast but can't see is never offered")
    void neverOffersAHiddenTopCard() {
        lands(2, Forest::new);
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new Forest()));
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer(null, null, player1.getId(),
                AllowCastFromTopOfLibraryEffect.anySpell(), player1.getId(), Duration.PERMANENT));

        assertThat(zoneCasts()).isEmpty();

        harness.addToBattlefield(player1, new FutureSight());
        assertThat(zoneCasts()).hasSize(1);
    }

    @Test
    @DisplayName("A graveyard opened whole offers only the six casts worth most")
    void capsTheCastsFromAWholeGraveyard() {
        SerraAngel angel = new SerraAngel();
        List<Card> graveyard = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            graveyard.add(new GrizzlyBears());
        }
        graveyard.add(angel);
        harness.setGraveyard(player1, graveyard);
        harness.setHand(player1, List.of(new YawgmothsWill()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
        mainPhase();
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThat(zoneCasts()).hasSize(6).extracting(CastOption::cardId).contains(angel.getId());
    }

    @Test
    @DisplayName("A cast found in one simulated game finds its card in another, or casts nothing without it")
    void findsTheCardAgain() {
        lands(5, Mountain::new);
        Firebolt firebolt = new Firebolt();
        harness.setGraveyard(player1, List.of(new Forest(), new GrizzlyBears(), firebolt));
        CastOption option = zoneCasts().getFirst();

        harness.setGraveyard(player1, List.of(new Forest(), new GrizzlyBears()));
        cast(option);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();

        harness.setGraveyard(player1, List.of(firebolt));
        cast(option);
        assertThat(CastStepPrompt.of(gd).spell().getId()).isEqualTo(firebolt.getId());
    }

    @Test
    @DisplayName("The rollout values a cast by the characteristics it uses")
    void scoresTheSpellCast() {
        MCTSEngine engine = new MCTSEngine(simulator, 1, 1);
        lands(5, Mountain::new);
        SerraAngel angel = new SerraAngel();
        harness.setLibrary(player1, List.of(angel, new Forest()));
        harness.addToBattlefield(player1, new FutureSight());
        harness.addMana(player1, ManaColor.WHITE, 2);
        CastOption option = zoneCasts().getFirst();

        assertThat(engine.scoreRolloutAction(gd, new SimulationAction.BeginZoneCast(option), player1.getId()))
                .isEqualTo(simulator.getSpellEvaluator().estimateSpellValue(gd, angel, player1.getId()))
                .isGreaterThan(0.1);
        harness.setLibrary(player1, List.of());
        assertThat(engine.scoreRolloutAction(gd, new SimulationAction.BeginZoneCast(option), player1.getId()))
                .isEqualTo(0.1);
    }

    @Test
    @DisplayName("The search finds the flashback that wins the game")
    void findsTheWinningFlashback() {
        lands(5, Mountain::new);
        Firebolt firebolt = new Firebolt();
        harness.setGraveyard(player1, List.of(firebolt));
        harness.setLife(player2, 2);

        SimulationAction best = new MCTSEngine(simulator, 7, 60).search(gd, player1.getId(), 60);

        assertThat(best).isInstanceOfSatisfying(SimulationAction.BeginZoneCast.class,
                cast -> assertThat(cast.option().cardId()).isEqualTo(firebolt.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(firebolt);
    }

    @Test
    @DisplayName("A land on top of the library is played when it hides the next cast, while a land play is left")
    void playsTheLandInTheWayOfTheNextCast() {
        harness.addToBattlefield(player1, new BolassCitadel());
        Forest forest = new Forest();
        HillGiant giant = new HillGiant();
        harness.setLibrary(player1, List.of(forest, giant, new Forest()));

        CastOption land = zoneCasts().getFirst();
        assertThat(land.cardId()).isEqualTo(forest.getId());
        assertThat(new MCTSEngine(simulator, 1, 1).scoreRolloutAction(gd, new SimulationAction.BeginZoneCast(land),
                player1.getId())).as("a rollout plays it rather than pass").isGreaterThan(1);
        cast(land);
        assertThat(onBattlefield(forest)).isTrue();
        assertThat(zoneCasts()).extracting(CastOption::cardId).containsExactly(giant.getId());

        cast(land);
        assertThat(gd.stack).as("another card on top").isEmpty();

        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        assertThat(zoneCasts()).as("the land play is used").isEmpty();
    }

    @Test
    @DisplayName("A top land isn't offered where only lands may be played from there")
    void leavesATopLandWithoutCastsBehindIt() {
        harness.addToBattlefield(player1, new CourserOfKruphix());
        harness.setLibrary(player1, List.of(new Forest(), new HillGiant()));

        assertThat(zoneCasts()).isEmpty();
    }

    private Card castAppraiserAboveGuff(Player caster) {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new SerraAngel());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new HillGiant());
        Card guff = new GuffRewritesHistory();
        harness.forceActivePlayer(caster);
        harness.setLibrary(caster, List.of(guff));
        harness.setHand(caster, List.of(new GeologicalAppraiser()));
        harness.addMana(caster, ManaColor.RED, 4);
        harness.castCreature(caster, 0);
        return guff;
    }

    private void assertTargetsOnePermanentOfEachPlayer(GameData game, Card spell) {
        assertThat(game.stack).filteredOn(entry -> entry.getCard().getId().equals(spell.getId())).singleElement()
                .satisfies(entry -> assertThat(entry.getTargetIds())
                        .extracting(id -> harness.getGameQueryService().findPermanentController(game, id))
                        .containsExactlyInAnyOrder(player1.getId(), player2.getId()));
    }

    @Test
    @DisplayName("Every choice of targets offered for a spell with one target for each player has one of each")
    void offersOneTargetForEachPlayer() {
        Card guff = castAppraiserAboveGuff(player1);
        while (!gd.stack.isEmpty() && !gd.interaction.isAwaitingInput()) {
            harness.passBothPriorities();
        }
        harness.handleCardChosen(player1, 0);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();

        assertThat(actions()).isNotEmpty().allSatisfy(action -> {
            GameData copy = simulator.copyOf(gd);
            simulator.applyAction(copy, player1.getId(), action);
            assertTargetsOnePermanentOfEachPlayer(copy, guff);
        });
    }

    @Test
    @DisplayName("The simulated opponent casts a spell with one target for each player at one permanent of each")
    void opponentChoosesOneTargetForEachPlayer() {
        Card guff = castAppraiserAboveGuff(player2);
        harness.passPriority(player2);

        for (int i = 0; i < 4 && gd.stack.stream().noneMatch(entry -> entry.getCard() == guff); i++) {
            pass();
        }

        assertTargetsOnePermanentOfEachPlayer(gd, guff);
    }
}
