package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.f.FiveKidsInATrenchcoat;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HolyStrength;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMachines;
import com.github.laxika.magicalvibes.cards.m.MindStone;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DepartureSnapshot;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.GreatestPowerAmongControlled;
import com.github.laxika.magicalvibes.model.amount.GreatestToughnessAmongControlled;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.amount.SourceToughness;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.TriggeringPermanentPower;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantedPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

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

    @Test
    @DisplayName("A static ability's count sees what is attached to the permanents it counts")
    void staticCountReadingAttachments() {
        PermanentCount enchanted = new PermanentCount(new PermanentIsEnchantedPredicate(), CountScope.CONTROLLER);
        Card card = new GrizzlyBears();
        card.addStaticEffect(new SetPowerToughnessToAmountEffect(new Sum(enchanted, new Fixed(1)), new Fixed(4)));
        Permanent counting = harness.addToBattlefieldAndReturn(player1, card);
        Permanent other = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        assertThat(gqs.getEffectivePower(gd, counting)).isEqualTo(1);

        harness.addToBattlefieldAndReturn(player1, new HolyStrength()).setAttachedTo(other.getId());

        assertThat(gqs.getEffectivePower(gd, counting)).isEqualTo(2);
    }

    @Test
    @DisplayName("A creature that counts as five creatures does so for an opponent's count of its controller's creatures")
    void opponentsCreaturesThatCountAsMore() {
        Card card = new GrizzlyBears();
        card.addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(Conditions.controlsAtLeast(5, new PermanentIsCreaturePredicate())),
                new StaticBoostEffect(5, 5, Subjects.source())));
        Permanent bears = harness.addToBattlefieldAndReturn(player1, card);
        harness.addToBattlefield(player2, new GrizzlyBears());
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);

        harness.addToBattlefield(player2, new FiveKidsInATrenchcoat());

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(7);
    }

    @Test
    @DisplayName("Static abilities read creatures' total power as the layers leave it, their sources included")
    void staticTotalPower() {
        assertFliesOnceMindStoneIsACreature(Conditions.creaturesTotalPowerAtLeast(9));
    }

    @Test
    @DisplayName("Static abilities read creatures' total toughness as the layers leave it, their sources included")
    void staticTotalToughness() {
        assertFliesOnceMindStoneIsACreature(Conditions.creaturesTotalToughnessAtLeast(9));
    }

    @Test
    @DisplayName("Static abilities read the greatest power and toughness among creatures, their own sources included")
    void staticGreatestPowerAndToughness() {
        Permanent power = harness.addToBattlefieldAndReturn(player1,
                fliesIf(AmountComparison.atLeast(new GreatestPowerAmongControlled(), 3)));
        Permanent toughness = harness.addToBattlefieldAndReturn(player1,
                fliesIf(AmountComparison.atLeast(new GreatestToughnessAmongControlled(), 3)));
        assertThat(gqs.hasKeyword(gd, power, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, toughness, Keyword.FLYING)).isFalse();

        harness.addToBattlefield(player1, new GloriousAnthem());

        assertThat(gqs.hasKeyword(gd, power, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, toughness, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Static abilities read their own source's power and toughness as the layers leave them")
    void staticAbilityReadingItsOwnPowerAndToughness() {
        Permanent power = harness.addToBattlefieldAndReturn(player1, fliesIf(Conditions.sourcePowerAtLeast(3)));
        Permanent toughness = harness.addToBattlefieldAndReturn(player1,
                fliesIf(AmountComparison.atLeast(new SourceToughness(), 3)));
        assertThat(gqs.hasKeyword(gd, power, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, toughness, Keyword.FLYING)).isFalse();

        harness.addToBattlefield(player1, new GloriousAnthem());

        assertThat(gqs.hasKeyword(gd, power, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, toughness, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("An intervening \"if\" reads the triggering creature's power as the event happens")
    void interveningIfReadingTheTriggeringPermanent() {
        Card watcher = new GrizzlyBears();
        watcher.addTrigger(Triggers.enters(Triggers.CREATURE, ObjectRelation.ANOTHER_YOU_CONTROL),
                TriggerOptions.DEFAULT.withInterveningIf(AmountComparison.atLeast(new TriggeringPermanentPower(), 3)),
                new DrawCardEffect(1));
        harness.addToBattlefield(player1, watcher);
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();

        harness.addToBattlefield(player1, new GloriousAnthem());
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("\"Other\" leaves the source out of a count, and a count of the whole battlefield adds each player's")
    void otherPermanents() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        ConditionContext context = ConditionContext.forPermanent(source, player1.getId());
        PermanentIsCreaturePredicate creature = new PermanentIsCreaturePredicate();

        assertThat(met(Conditions.controlsAtLeast(1, creature), context)).isTrue();
        assertThat(met(Conditions.controlsNoOther(creature), context)).isTrue();
        assertThat(met(Conditions.controlsOtherAtLeast(1, creature), context)).isFalse();
        assertThat(met(Conditions.permanentsOnBattlefieldAtLeast(2, creature), context)).isTrue();
        assertThat(met(Conditions.permanentsOnBattlefieldAtMost(1, creature), context)).isFalse();
        assertThat(met(Conditions.otherPermanentsOnBattlefieldAtLeast(2, creature), context)).isFalse();

        harness.addToBattlefield(player1, new GrizzlyBears());

        assertThat(met(Conditions.controlsNoOther(creature), context)).isFalse();
        assertThat(met(Conditions.controlsOtherAtLeast(1, creature), context)).isTrue();
        assertThat(met(Conditions.otherPermanentsOnBattlefieldAtLeast(2, creature), context)).isTrue();
    }

    @Test
    @DisplayName("One creature that counts as five decides a comparison at once, whichever creature comes first")
    void creatureThatCountsAsSeveralAtTheEdges() {
        PermanentIsCreaturePredicate creature = new PermanentIsCreaturePredicate();
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new FiveKidsInATrenchcoat());
        ConditionContext context = ConditionContext.forPermanent(source, player1.getId());

        assertThat(met(Conditions.controlsAtLeast(6, creature), context)).isTrue();
        assertThat(met(Conditions.controlsAtLeast(7, creature), context)).isFalse();
        assertThat(met(Conditions.controlsAtMost(6, creature), context)).isTrue();
        assertThat(met(Conditions.controlsAtMost(5, creature), context)).isFalse();
        assertThat(met(Conditions.controlsOtherAtLeast(5, creature), context)).isTrue();
        assertThat(met(Conditions.controlsOtherAtLeast(6, creature), context)).isFalse();
        assertThat(met(AmountComparison.exactly(PermanentCount.creaturesYouControl(), 6), context)).isTrue();
        assertThat(met(AmountComparison.exactly(PermanentCount.creaturesYouControl(), 3), context)).isFalse();
    }

    @Test
    @DisplayName("A count as its source died has the source and what died with it, unless it counts others")
    void countAsTheSourceDied() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent together = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        gd.playerBattlefields.get(player1.getId()).removeAll(List.of(source, together));
        gd.leavingTogether.put(together.getId(), new DepartureSnapshot(together, player1.getId(), true,
                Map.of(), List.of()));
        PermanentCount creatures = PermanentCount.creaturesYouControl();
        AmountEvaluationService amounts = GameTestEngineContext.get().getBean(AmountEvaluationService.class);

        assertThat(amounts.evaluateAtDeath(gd, creatures, player1.getId(), source)).isEqualTo(3);
        assertThat(amounts.evaluateAtDeath(gd, new PermanentCount(creatures.filter(), CountScope.CONTROLLER, true),
                player1.getId(), source)).isEqualTo(2);
    }

    @Test
    @DisplayName("Permanents with different names are counted once for each name")
    void differentNames() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        ConditionContext context = ConditionContext.forPermanent(source, player1.getId());
        Condition twoNames = Conditions.controlsWithDifferentNamesAtLeast(2, new PermanentIsCreaturePredicate());
        assertThat(met(twoNames, context)).isFalse();

        harness.addToBattlefield(player1, new FiveKidsInATrenchcoat());

        assertThat(met(twoNames, context)).isTrue();
    }

    @Test
    @DisplayName("Devotion to two colors counts the symbols of either")
    void devotionToTwoColors() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new HolyStrength());
        ConditionContext context = ConditionContext.forPermanent(source, player1.getId());

        assertThat(met(Conditions.devotionAtLeast(2, ManaColor.GREEN), context)).isFalse();
        assertThat(met(Conditions.devotionAtLeast(2, ManaColor.GREEN, ManaColor.WHITE), context)).isTrue();
        assertThat(met(Conditions.devotionAtLeast(3, ManaColor.GREEN, ManaColor.WHITE), context)).isFalse();
    }

    private boolean met(Condition condition, ConditionContext context) {
        return GameTestEngineContext.get().getBean(ConditionEvaluationService.class).isMet(gd, condition, context);
    }

    /** Two 2/2s with the ability, an anthem, and a Mind Stone that March of the Machines makes a 2/2 creature. */
    private void assertFliesOnceMindStoneIsACreature(Condition condition) {
        Permanent first = harness.addToBattlefieldAndReturn(player1, fliesIf(condition));
        Permanent second = harness.addToBattlefieldAndReturn(player1, fliesIf(condition));
        harness.addToBattlefield(player1, new GloriousAnthem());
        harness.addToBattlefield(player1, new MindStone());
        harness.addToBattlefield(player2, new GrizzlyBears());
        assertThat(gqs.hasKeyword(gd, first, Keyword.FLYING)).isFalse();

        harness.addToBattlefield(player1, new MarchOfTheMachines());

        assertThat(gqs.hasKeyword(gd, first, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, second, Keyword.FLYING)).isTrue();
    }

    private static Card fliesIf(Condition condition) {
        Card card = new GrizzlyBears();
        card.addStaticEffect(new ConditionalEffect(condition,
                new StaticBoostEffect(0, 0, Set.of(Keyword.FLYING), Subjects.source())));
        return card;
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
