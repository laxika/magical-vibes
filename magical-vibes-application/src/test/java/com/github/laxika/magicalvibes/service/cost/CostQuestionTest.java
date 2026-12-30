package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardXCardsCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.RemoveOneOrMoreCountersFromControlledPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesWithTotalPowerCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** What the cost handlers ask a caster to choose ({@link CostHandler#question}) and how the question reads. */
@CardUsed({Forest.class, GrizzlyBears.class, HillGiant.class, Island.class})
@DisplayName("Cost questions")
class CostQuestionTest extends BaseCardTest {

    private static final PermanentIsLandPredicate LAND = new PermanentIsLandPredicate();

    private final CostHandlerRegistry registry = GameTestEngineContext.get().getBean(CostHandlerRegistry.class);
    private final Card spell = new Island();

    @BeforeEach
    void mainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of());
    }

    private CostContext cast() {
        return CostContext.spellCast(gd, player1, spell);
    }

    private <C extends CostEffect> CostQuestion question(C cost, int xValue) {
        return registry.handlerFor(cost).question(cast(), cost, xValue).orElseThrow();
    }

    private <C extends CostEffect> XBounds xBounds(C cost, CostObjects free) {
        return registry.handlerFor(cost).xBounds(cast(), cost, free).orElseThrow();
    }

    private UUID land() {
        return harness.addToBattlefieldAndReturn(player1, new Forest()).getId();
    }

    @Test
    @DisplayName("Half the lands, rounded up, asks for exactly that many of them")
    void halfOfThem() {
        List<UUID> lands = List.of(land(), land(), land());

        CostQuestion question = question(SacrificePermanentCost.halfRoundedUp(LAND), 0);

        assertThat(question.candidates().permanentIds()).containsExactlyElementsOf(lands);
        assertThat(List.of(question.minimum(), question.maximum())).containsExactly(2, 2);
        assertThat(question.sentence()).isEqualTo("Choose two permanents to sacrifice");
    }

    @Test
    @DisplayName("A cost that may be declined says so, and one of any number offers none of them too")
    void optionalAndAnyNumber() {
        CostQuestion optional = question(SacrificePermanentCost.optional(LAND, "a land"), 0);
        CostQuestion any = question(SacrificePermanentCost.anyNumber(LAND), 0);

        assertThat(List.of(optional.minimum(), optional.maximum())).containsExactly(0, 1);
        assertThat(optional.sentence()).isEqualTo("You may choose a land to sacrifice");
        assertThat(List.of(any.minimum(), any.maximum())).containsExactly(0, Integer.MAX_VALUE);
        assertThat(any.sentence()).isEqualTo("Choose any number of permanents to sacrifice");
        assertThat(any.atLeast(1).sentence()).isEqualTo("Choose one or more permanents to sacrifice");
        assertThat(question(SacrificePermanentCost.upTo(3, LAND), 0).atLeast(2).sentence())
                .isEqualTo("Choose two to three permanents to sacrifice");
    }

    @Test
    @DisplayName("Permanents and cards are named with their article or their number")
    void namesWhatItTakes() {
        assertThat(question(ReturnPermanentToHandCost.youControl(LAND, "Island you control"), 0).sentence())
                .isEqualTo("Choose an Island you control to return to its owner's hand");
        assertThat(question(ReturnPermanentToHandCost.youControl(2, LAND, "lands you control"), 0).sentence())
                .isEqualTo("Choose two lands you control to return to their owner's hand");
        assertThat(question(new DiscardCardTypeCost(null, "Island"), 0).sentence())
                .isEqualTo("Choose an Island card to discard");
        assertThat(question(new DiscardXCardsCost(null, "blue"), 2).sentence())
                .isEqualTo("Choose two blue cards to discard");
    }

    @Test
    @DisplayName("A total asked of the objects together is named instead of their number")
    void totals() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new HillGiant()));

        CostQuestion teamwork = question(new TeamworkCost(3), 0);
        CostQuestion evidence = question(new CollectEvidenceCost(4), 0);
        CostQuestion types = question(ExileCardsFromGraveyardCost.anyNumberWithCardTypes(4), 0);

        assertThat(teamwork.minimumTotalPower()).isEqualTo(3);
        assertThat(teamwork.sentence())
                .isEqualTo("You may choose untapped creatures with total power 3 or greater to tap for teamwork");
        assertThat(List.of(evidence.minimum(), evidence.minimumTotalManaValue())).containsExactly(1, 4);
        assertThat(types.minimumCardTypes()).isEqualTo(4);
        assertThat(types.sentence())
                .isEqualTo("Choose cards with four or more card types among them to exile from your graveyard");
    }

    @Test
    @DisplayName("X of a random discard goes up to the hand cards beside the spell, though none are offered")
    void boundsOfXOfARandomDiscard() {
        harness.setHand(player1, List.of(spell, new GrizzlyBears(), new HillGiant()));

        assertThat(question(new DiscardXCardsCost(), 0).candidates().handCards()).hasSize(2);
        assertThat(xBounds(DiscardXCardsCost.random(), CostObjects.NONE)).isEqualTo(new XBounds(0, 2));
    }

    @Test
    @DisplayName("X goes up to the objects no other cost takes, the counters on them or the life left")
    void boundsOfX() {
        UUID first = land();
        land();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        giant.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.setLife(player1, 7);
        var counters = new RemoveOneOrMoreCountersFromControlledPermanentsCost(CounterType.PLUS_ONE_PLUS_ONE,
                new PermanentIsCreaturePredicate());

        assertThat(xBounds(SacrificePermanentCost.x(LAND), CostObjects.permanents(List.of(first))))
                .isEqualTo(new XBounds(0, 1));
        assertThat(xBounds(SacrificePermanentCost.xAtLeastOne(LAND), CostObjects.NONE)).isEqualTo(new XBounds(1, 0));
        assertThat(xBounds(counters, CostObjects.permanents(List.of(bears.getId(), giant.getId()))).maximum())
                .isEqualTo(5);
        assertThat(xBounds(counters, CostObjects.permanents(List.of(giant.getId()))).maximum()).isEqualTo(2);
        assertThat(xBounds(new PayLifeCost(new XValue()), CostObjects.NONE)).isEqualTo(new XBounds(0, 7, true));
    }

    @Test
    @DisplayName("Creatures sacrificed for their total power are asked for by that power, not by a number")
    void creaturesWithTotalPower() {
        UUID bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId();
        UUID giant = harness.addToBattlefieldAndReturn(player1, new HillGiant()).getId();

        CostQuestion question = question(new SacrificeCreaturesWithTotalPowerCost(4), 0);

        assertThat(question.candidates().permanentIds()).containsExactly(bears, giant);
        assertThat(question.sentence()).isEqualTo("Choose creatures with total power 4 or greater to sacrifice");
    }

    @Test
    @DisplayName("Exiling a whole graveyard takes every card of it, so nothing is left to choose")
    void wholeGraveyard() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new HillGiant()));

        CostQuestion question = question(ExileCardsFromGraveyardCost.all(), 0);

        assertThat(question.minimum()).isEqualTo(2);
        assertThat(question.candidates().graveyardCards()).hasSize(2);
    }

    @Test
    @DisplayName("A permanent described without its article is asked for with it")
    void descriptionGetsItsArticle() {
        land();

        assertThat(question(new SacrificePermanentCost(LAND, "untapped land", false), 0).sentence())
                .isEqualTo("Choose an untapped land to sacrifice");
        assertThat(question(new SacrificePermanentCost(LAND, "another land", false), 0).sentence())
                .isEqualTo("Choose another land to sacrifice");
    }
}
