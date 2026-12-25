package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** An {@link AmountComparison} as the condition of each kind of ability, on a card put together for the test. */
class AmountComparisonMechanicTest extends BaseCardTest {

    private static final Condition THIRTY_LIFE = AmountComparison.atLeast(new ControllerLifeTotal(), 30);

    @BeforeEach
    void emptyHands() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
    }

    @Test
    @DisplayName("A static ability applies as long as its comparison holds")
    void staticAbility() {
        Card card = new GrizzlyBears();
        card.addStaticEffect(new ConditionalEffect(THIRTY_LIFE, new StaticBoostEffect(5, 5, Subjects.source())));
        Permanent bears = harness.addToBattlefieldAndReturn(player1, card);

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);

        harness.setLife(player1, 30);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(7);
    }

    @Test
    @DisplayName("A static ability's comparison reads the counters on its source")
    void staticAbilityReadingItsSource() {
        Card card = new GrizzlyBears();
        card.addStaticEffect(new ConditionalEffect(
                AmountComparison.atLeast(new CountersOnSource(CounterType.CHARGE), 2),
                new StaticBoostEffect(5, 5, Subjects.source())));
        Permanent bears = harness.addToBattlefieldAndReturn(player1, card);

        bears.setCounterCount(CounterType.CHARGE, 1);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);

        bears.setCounterCount(CounterType.CHARGE, 2);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(7);
    }

    @Test
    @DisplayName("An intervening \"if\" comparison keeps the ability from triggering while it doesn't hold")
    void interveningIfAsTheEventHappens() {
        dies(drawsWhenItDiesIf(THIRTY_LIFE));

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An intervening \"if\" comparison is judged again as the ability resolves")
    void interveningIfAsTheAbilityResolves() {
        harness.setLife(player1, 30);
        dies(drawsWhenItDiesIf(THIRTY_LIFE));
        dies(drawsWhenItDiesIf(THIRTY_LIFE));
        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);

        harness.setLife(player1, 29);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("An ability can be activated only while its comparison holds")
    void activation() {
        Card card = new GrizzlyBears();
        card.addActivatedAbility(new ActivatedAbility(false, null, List.of(new DrawCardEffect(1)), "Draw a card.")
                .withActivationCondition(THIRTY_LIFE, "Activate only if you have 30 or more life."));
        harness.addToBattlefield(player1, card);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.setLife(player1, 30);
        harness.activateAbility(player1, 0, null, null);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A resolving ability's comparison reads its source as it is on the battlefield")
    void resolvingAbilityReadingItsSource() {
        Card card = new GrizzlyBears();
        card.addActivatedAbility(new ActivatedAbility(false, null, List.of(new ConditionalEffect(
                AmountComparison.atLeast(new SourcePower(), 3), new DrawCardEffect(1))),
                "If this creature's power is 3 or more, draw a card."));
        Permanent bears = harness.addToBattlefieldAndReturn(player1, card);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();

        harness.activateAbility(player1, 0, null, null);
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A spell's cost is reduced while its comparison holds as it is cast")
    void casting() {
        Card card = new GrizzlyBears();
        card.addStaticEffect(new ConditionalEffect(THIRTY_LIFE, new ReduceOwnCastCostEffect(new Fixed(1))));
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0)).isInstanceOf(IllegalStateException.class);

        harness.setLife(player1, 30);
        harness.castCreature(player1, 0);
        assertThat(gd.stack).hasSize(1);
    }

    private Permanent drawsWhenItDiesIf(Condition condition) {
        Card card = new GrizzlyBears();
        card.addTrigger(new TriggerCondition(Triggers.dies(ObjectRelation.THIS)),
                TriggerOptions.DEFAULT.withInterveningIf(condition), new DrawCardEffect(1));
        return harness.addToBattlefieldAndReturn(player1, card);
    }

    private void dies(Permanent permanent) {
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, permanent));
    }
}
