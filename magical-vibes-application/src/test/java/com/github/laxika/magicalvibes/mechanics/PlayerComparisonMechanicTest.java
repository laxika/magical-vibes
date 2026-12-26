package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.a.AjaniGoldmane;
import com.github.laxika.magicalvibes.cards.f.FiveKidsInATrenchcoat;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMachines;
import com.github.laxika.magicalvibes.cards.m.MindStone;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.PlayerComparison;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** A {@link PlayerComparison} as the condition of each kind of ability, on a card put together for the test. */
class PlayerComparisonMechanicTest extends BaseCardTest {

    private static final DynamicAmount LIFE = new ControllerLifeTotal();
    private static final Condition DEFENDER_HAS_LESS_LIFE = Conditions.defendingPlayerHasLess(LIFE);

    @BeforeEach
    void emptyHands() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
    }

    @Test
    @DisplayName("A static ability compares the creatures as the layers leave them")
    void staticAbility() {
        Card card = new GrizzlyBears();
        card.addStaticEffect(new ConditionalEffect(Conditions.anOpponentHasMore(PermanentCount.creaturesYouControl()),
                new StaticBoostEffect(5, 5, Subjects.source())));
        Permanent bears = harness.addToBattlefieldAndReturn(player1, card);
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new MindStone());
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);

        harness.addToBattlefield(player2, new MarchOfTheMachines());

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(7);
    }

    @Test
    @DisplayName("A creature that counts as five creatures does so for both players compared")
    void creatureThatCountsAsMore() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        ConditionContext context = ConditionContext.forPermanent(source, player1.getId());
        Condition theyHaveMore = Conditions.anOpponentHasMore(PermanentCount.creaturesYouControl());

        harness.addToBattlefield(player2, new FiveKidsInATrenchcoat());
        assertThat(met(theyHaveMore, context)).isTrue();

        harness.addToBattlefield(player1, new FiveKidsInATrenchcoat());
        assertThat(met(theyHaveMore, context)).isFalse();
        assertThat(met(Conditions.anOpponentHasLess(PermanentCount.creaturesYouControl()), context)).isTrue();
    }

    @Test
    @DisplayName("An ability can be activated only while an opponent has more")
    void activation() {
        Card card = new GrizzlyBears();
        card.addActivatedAbility(new ActivatedAbility(false, null, List.of(new DrawCardEffect(1)), "Draw a card.")
                .withActivationCondition(Conditions.anOpponentHasMore(LIFE),
                        "Activate only if an opponent has more life than you."));
        harness.addToBattlefield(player1, card);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.setLife(player2, 21);
        harness.activateAbility(player1, 0, null, null);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("An attack ability's intervening \"if\" about defending player is judged as it triggers and as it resolves")
    void attackAbility() {
        harness.setLife(player2, 19);
        addCreatureReady(player1, drawsWhenItAttacksIf(DEFENDER_HAS_LESS_LIFE));
        declareAttackers(player1, List.of(0));
        assertThat(gd.stack).hasSize(1);

        harness.setLife(player2, 20);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Defending player stays the attacked planeswalker's controller after it left the battlefield")
    void attackedPlaneswalkerLeft() {
        harness.setLife(player2, 19);
        attackPlaneswalkerThatLeaves(DEFENDER_HAS_LESS_LIFE);

        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("What defending player controls is read of the same player after the attacked planeswalker left")
    void attackedPlaneswalkerLeftAndDefenderGotACreature() {
        attackPlaneswalkerThatLeaves(
                Conditions.defendingPlayer(Conditions.controlsAtMost(0, new PermanentIsCreaturePredicate())));

        harness.addToBattlefield(player2, new GrizzlyBears());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    private void attackPlaneswalkerThatLeaves(Condition condition) {
        addCreatureReady(player1, drawsWhenItAttacksIf(condition));
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new AjaniGoldmane());
        planeswalker.setCounterCount(CounterType.LOYALTY, 4);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> gs.declareAttackers(gd, player1, List.of(0), Map.of(0, planeswalker.getId())));
        assertThat(gd.stack).hasSize(1);
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, planeswalker));
    }

    private static Card drawsWhenItAttacksIf(Condition condition) {
        Card card = new GrizzlyBears();
        card.addTrigger(Triggers.attacks(), TriggerOptions.DEFAULT.withInterveningIf(condition),
                new DrawCardEffect(1));
        return card;
    }

    @Test
    @DisplayName("Creatures of negative power can have the greatest power, and with no creatures nobody controls it")
    void greatestPower() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new MindStone());
        ConditionContext context = ConditionContext.forPermanent(source, player1.getId());
        assertThat(met(Conditions.controlsGreatestPower(), context)).isFalse();

        Permanent mine = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent theirs = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        mine.setCounterCount(CounterType.MINUS_ONE_MINUS_ZERO, 3);
        theirs.setCounterCount(CounterType.MINUS_ONE_MINUS_ZERO, 4);
        assertThat(met(Conditions.controlsGreatestPower(), context)).isTrue();
        assertThat(met(Conditions.anOpponent(Conditions.controlsGreatestPower()), context)).isFalse();

        theirs.setCounterCount(CounterType.MINUS_ONE_MINUS_ZERO, 3);
        assertThat(met(Conditions.anOpponent(Conditions.controlsGreatestPower()), context)).isTrue();
    }

    private boolean met(Condition condition, ConditionContext context) {
        return GameTestEngineContext.get().getBean(ConditionEvaluationService.class).isMet(gd, condition, context);
    }
}
