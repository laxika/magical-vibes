package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.testutil.SpentMana;
import com.github.laxika.magicalvibes.cards.g.GhostWarden;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HobgoblinCaptain;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.o.OgreSavant;
import com.github.laxika.magicalvibes.cards.s.StormscapeBattlemage;
import com.github.laxika.magicalvibes.cards.t.TyrantGuard;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Thresholds on what a trigger event was (its value, the attackers declared, the mana spent on a spell): what changes
 * between the event and the ability's resolution doesn't change them.
 */
class EventThresholdMechanicTest extends BaseCardTest {

    @BeforeEach
    void emptyHands() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
    }

    @Test
    @DisplayName("An intervening \"if\" about the event's value holds for every effect, whatever value an earlier one leaves")
    void eventValue() {
        Card card = new GrizzlyBears();
        card.addTrigger(Triggers.dealtDamage(),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.eventValueAtLeast(3)),
                DrawCardEffect.rememberingAmount(new Fixed(1)), new GainLifeEffect(5));
        Permanent bears = harness.addToBattlefieldAndReturn(player2, card);
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, bears.getId());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        harness.assertLife(player2, 25);
    }

    @Test
    @DisplayName("An intervening \"if\" about the number of attackers holds after an attacker left combat")
    void numberOfAttackers() {
        attacksWithBearsThatLeaveCombat(Conditions.attackersAtLeast(2));

        harness.assertLife(player1, 25);
    }

    @Test
    @DisplayName("An intervening \"if\" about exactly two attackers holds after an attacker left combat")
    void exactNumberOfAttackers() {
        attacksWithBearsThatLeaveCombat(Conditions.attackersExactly(2));

        harness.assertLife(player1, 25);
    }

    @Test
    @DisplayName("Which time an ability resolves is counted as it resolves, not as it triggers")
    void nthResolution() {
        Card card = new GrizzlyBears();
        card.addTrigger(Triggers.youCastSpell().anySpell(),
                new ConditionalEffect(Conditions.nthResolutionThisTurn(2), new GainLifeEffect(5)));
        harness.addToBattlefield(player1, card);
        harness.setHand(player1, List.of(new LightningBolt(), new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castInstant(player1, 0, player2.getId());
        harness.castInstant(player1, 0, player2.getId());
        assertThat(gd.stack).hasSize(4);

        harness.passBothPriorities();
        harness.assertLife(player1, 20);
        while (!gd.stack.isEmpty()) {
            harness.passBothPriorities();
        }

        harness.assertLife(player1, 25);
    }

    @Test
    @DisplayName("The X a permanent was cast with is judged as it enters, also when it leaves before its ability resolves")
    void announcedX() {
        harness.setHand(player1, List.of(new TyrantGuard()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 8);
        harness.castCreature(player1, 0, 5);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        gd.playerBattlefields.get(player1.getId()).clear();
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("An intervening \"if\" about matching attackers holds after the attacker left combat")
    void matchingAttackers() {
        attacksWithBearsThatLeaveCombat(Conditions.attackedWith(new PermanentHasSubtypePredicate(CardSubtype.BEAR)));

        harness.assertLife(player1, 25);
    }

    private void attacksWithBearsThatLeaveCombat(Condition interveningIf) {
        Card card = new GhostWarden();
        card.addTrigger(Triggers.attacks(), TriggerOptions.DEFAULT.withInterveningIf(interveningIf),
                new GainLifeEffect(5));
        addCreatureReady(player1, card);
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0, 1)));
        assertThat(gd.stack).hasSize(1);
        bears.setAttacking(false);
        resolveAllTriggers();
    }

    @Test
    @DisplayName("An intervening \"if\" about the attackers' total power reads the power they attacked with")
    void totalPowerOfAttackers() {
        Permanent captain = addCreatureReady(player1, new HobgoblinCaptain());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1));
            assertThat(gd.stack).hasSize(1);
            bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);
            resolveAllTriggers();
        });

        assertThat(gqs.hasKeyword(gd, captain, Keyword.FIRST_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("The mana spent on a cast spell is read from the spell, as the ability triggers and once it left the stack")
    void manaSpentOnTheTriggeringSpell() {
        castBoltWithTwoManaWatcher(2);
        assertThat(gd.stack).hasSize(1);

        gd.stack.clear();
        castBoltWithTwoManaWatcher(1);
        assertThat(gd.stack).hasSize(2);
        gd.stack.removeFirst();
        resolveAllTriggers();
        harness.assertLife(player1, 25);
    }

    /** Lightning Bolt, for {R}, cast with a creature that cost six and watches for spells {@code minimum} was spent on. */
    private void castBoltWithTwoManaWatcher(int minimum) {
        gd.playerBattlefields.get(player1.getId()).clear();
        Card card = new GrizzlyBears();
        card.addTrigger(Triggers.youCastSpell().anySpell(),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.manaSpentOnThatSpellAtLeast(minimum)),
                new GainLifeEffect(5));
        harness.addToBattlefieldAndReturn(player1, card).setManaSpentOnCast(SpentMana.of(ManaColor.COLORLESS, 6));
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
    }

    @Test
    @DisplayName("The color of mana spent on a permanent is judged as it enters, also when it leaves before its ability resolves")
    void colorOfManaSpent() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GhostWarden());
        harness.setHand(player1, List.of(new OgreSavant()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0, target.getId());
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        gd.playerBattlefields.get(player1.getId()).clear();
        resolveAllTriggers();

        harness.assertInHand(player2, "Ghost Warden");
    }

    @Test
    @DisplayName("A kicker payment is judged as the permanent enters, also when it leaves before its ability resolves")
    void repeatedCostPaid() {
        harness.setHand(player1, List.of(new StormscapeBattlemage()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{W}"));
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        gd.playerBattlefields.get(player1.getId()).clear();
        resolveAllTriggers();

        harness.assertLife(player1, 23);
    }
}
