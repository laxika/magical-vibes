package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.r.ReinsOfPower;
import com.github.laxika.magicalvibes.cards.v.VorinclexMonstrousRaider;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SkeletonScavengers.class, SpinedWurm.class, ReinsOfPower.class, VorinclexMonstrousRaider.class})
class SkeletonScavengersTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with a +1/+1 counter")
    void entersWithCounter() {
        castScavengers();

        Permanent scavengers = findPermanent(player1, "Skeleton Scavengers");
        assertThat(scavengers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Regeneration costs one mana per +1/+1 counter")
    void regenerationCostScalesWithCounters() {
        Permanent scavengers = addScavengersReady();
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(scavengers.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot activate regeneration without paying for each counter")
    void cannotActivateWithoutEnoughMana() {
        addScavengersReady();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("The regeneration rider adds a +1/+1 counter only when its shield is spent")
    void regenerationAddsCounterWhenShieldIsSpent() {
        Permanent scavengers = addScavengersReady();
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(scavengers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);

        blockWithSpinedWurm(findPermanent(player1, "Skeleton Scavengers"));

        Permanent regenerated = findPermanent(player1, "Skeleton Scavengers");
        assertThat(gd.regenerationShieldCount(regenerated.getId())).isZero();
        assertThat(regenerated.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Regeneration costs more after its rider adds a counter")
    void regenerationCostIncreasesWithRiderCounter() {
        Permanent scavengers = addScavengersReady();
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        blockWithSpinedWurm(scavengers);

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.regenerationShieldCount(scavengers.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("The counter rider waits for regeneration to occur")
    void counterRiderWaitsForRegeneration() {
        Permanent scavengers = addScavengersReady();
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        scavengers.setMarkedDamage(1);
        harness.runStateBasedActions();

        assertThat(scavengers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(scavengers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("A foreign regeneration shield does not trigger the rider")
    void foreignShieldDoesNotAddCounter() {
        Permanent scavengers = addScavengersReady();
        WaitingEffects.addRegenerationShields(gd, scavengers.getId(), 1);

        blockWithSpinedWurm(scavengers);

        Permanent regenerated = findPermanent(player1, "Skeleton Scavengers");
        assertThat(gd.regenerationShieldCount(regenerated.getId())).isZero();
        assertThat(regenerated.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Multiple shields add only one counter per regeneration")
    void multipleShieldsTriggerSeparately() {
        Permanent scavengers = addScavengersReady();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        scavengers.setMarkedDamage(1);
        harness.runStateBasedActions();
        assertThat(gd.regenerationShieldCount(scavengers.getId())).isEqualTo(1);
        assertThat(scavengers.getMarkedDamage()).isZero();
        assertThat(scavengers.isTapped()).isTrue();
        assertThat(scavengers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        assertThat(scavengers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);

        scavengers.setMarkedDamage(2);
        harness.runStateBasedActions();
        assertThat(gd.regenerationShieldCount(scavengers.getId())).isZero();
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        assertThat(scavengers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Regeneration with two counters cannot be activated for one mana")
    void insufficientManaAfterRegeneration() {
        Permanent scavengers = addScavengersReady();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();
        scavengers.setMarkedDamage(1);
        harness.runStateBasedActions();
        resolveAllTriggers();

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("The delayed counter trigger retains the regeneration ability's controller")
    void delayedTriggerControllerSurvivesControlChange() {
        Permanent scavengers = addScavengersReady();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        harness.setHand(player1, List.of(new ReinsOfPower()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(scavengers);

        scavengers.setMarkedDamage(1);
        harness.runStateBasedActions();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
        resolveAllTriggers();
        assertThat(scavengers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Nested
    @DisplayName("With shields from two different activators")
    class ShieldsFromTwoActivators {

        private Permanent scavengers;

        /**
         * Player 1 activates, player 2 gains control and activates too, and player 1 controls a Vorinclex that
         * doubles the counters player 1 puts and halves (rounding down) those player 2 puts.
         */
        private void destroyWithTwoShields() {
            scavengers = addScavengersReady();
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.activateAbility(player1, 0, null, null);
            resolveAllTriggers();

            harness.setHand(player1, List.of(new ReinsOfPower()));
            harness.addMana(player1, ManaColor.BLUE, 2);
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.castAndResolveInstant(player1, 0, player2.getId());
            assertThat(gd.playerBattlefields.get(player2.getId())).contains(scavengers);
            harness.addToBattlefield(player1, new VorinclexMonstrousRaider());

            harness.addMana(player2, ManaColor.COLORLESS, 1);
            harness.activateAbilityOfPermanent(player2, scavengers, 0, null, null);
            resolveAllTriggers();
            assertThat(gd.regenerationShieldCount(scavengers.getId())).isEqualTo(2);

            scavengers.setMarkedDamage(1);
            harness.runStateBasedActions();
        }

        private String shieldOf(Player activator) {
            return "Regenerate and put a +1/+1 counter on it ("
                    + gd.playerIdToName.get(activator.getId()) + "'s ability)";
        }

        @Test
        @DisplayName("The controller is offered each activator's shield")
        void bothShieldsAreOffered() {
            destroyWithTwoShields();

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                    .isEqualTo(player2.getId());
            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactlyInAnyOrder(shieldOf(player1), shieldOf(player2));
        }

        @Test
        @DisplayName("Choosing the older shield gives its activator the +1/+1 counter trigger")
        void olderShieldTriggersForItsActivator() {
            destroyWithTwoShields();
            harness.handleListChoice(player2, shieldOf(player1));

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
            resolveAllTriggers();
            assertThat(scavengers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
            assertThat(gd.regenerationShieldCount(scavengers.getId())).isEqualTo(1);
        }

        @Test
        @DisplayName("Choosing the newer shield gives its activator the +1/+1 counter trigger")
        void newerShieldTriggersForItsActivator() {
            destroyWithTwoShields();
            harness.handleListChoice(player2, shieldOf(player2));

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player2.getId());
            resolveAllTriggers();
            assertThat(scavengers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
            assertThat(gd.regenerationShieldCount(scavengers.getId())).isEqualTo(1);
        }
    }

    private Permanent addScavengersReady() {
        castScavengers();
        return findPermanent(player1, "Skeleton Scavengers");
    }

    private void castScavengers() {
        harness.castFromHand(player1, new SkeletonScavengers(), "{2}{B}");
        harness.passBothPriorities();
    }

    private void blockWithSpinedWurm(Permanent scavengers) {
        Permanent attacker = addCreatureReady(player2, new SpinedWurm());
        int attackerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(attacker);
        int blockerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(scavengers);

        declareAttackersAndPrepareBlockers(player2, List.of(attackerIndex));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(blockerIndex, attackerIndex)));
        harness.passBothPriorities();
        resolveAllTriggers();
    }
}
