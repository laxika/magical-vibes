package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.n.NefariousLich;
import java.util.List;
import com.github.laxika.magicalvibes.cards.p.PlatinumEmperion;
import com.github.laxika.magicalvibes.cards.o.OrbsOfWarding;
import com.github.laxika.magicalvibes.cards.r.RampagingFerocidon;
import com.github.laxika.magicalvibes.cards.t.TaintedRemedy;
import com.github.laxika.magicalvibes.cards.f.FlamesOfTheBloodHand;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PlayersCantLoseLifeThisTurnEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;


import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AxisOfMortality.class, PlatinumEmperion.class, OrbsOfWarding.class,
        RampagingFerocidon.class, TaintedRemedy.class, FlamesOfTheBloodHand.class, AjanisPridemate.class})
class AxisOfMortalityTest extends BaseCardTest {

    /**
     * Triggers Axis of Mortality's upkeep ability, selects two players as targets,
     * and optionally accepts/declines the may effect, then resolves.
     */
    private void triggerAndTargetBothPlayers(Player controller, Player firstTarget, Player secondTarget, boolean accept) {
        advanceToUpkeep(controller);
        // Choose both target players in one choice
        harness.handleMultiplePermanentsChosen(controller, List.of(firstTarget.getId(), secondTarget.getId()));
        // Trigger is now on the stack — pass priorities to resolve
        harness.passBothPriorities();
        // MayEffect prompts the controller — accept or decline
        harness.handleMayAbilityChosen(controller, accept);
    }

    // ===== Exchange life totals (accepted) =====

    @Test
    @DisplayName("Exchanges life totals when controller is lower and accepts")
    void exchangesWhenControllerLower() {
        harness.addToBattlefield(player1, new AxisOfMortality());
        harness.setLife(player1, 5);
        harness.setLife(player2, 20);

        triggerAndTargetBothPlayers(player1, player1, player2, true);

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 5);
    }

    @Test
    @DisplayName("Exchanges life totals when controller is higher and accepts")
    void exchangesWhenControllerHigher() {
        harness.addToBattlefield(player1, new AxisOfMortality());
        harness.setLife(player1, 30);
        harness.setLife(player2, 10);

        triggerAndTargetBothPlayers(player1, player1, player2, true);

        harness.assertLife(player1, 10);
        harness.assertLife(player2, 30);
    }

    @Test
    @DisplayName("Exchange with equal life totals results in no change")
    void exchangeWithEqualLifeTotals() {
        harness.addToBattlefield(player1, new AxisOfMortality());
        harness.setLife(player1, 15);
        harness.setLife(player2, 15);

        triggerAndTargetBothPlayers(player1, player1, player2, true);

        harness.assertLife(player1, 15);
        harness.assertLife(player2, 15);
    }

    // ===== Declined exchange =====

    @Test
    @DisplayName("No exchange when controller declines the may ability")
    void noExchangeWhenDeclined() {
        harness.addToBattlefield(player1, new AxisOfMortality());
        harness.setLife(player1, 5);
        harness.setLife(player2, 20);

        triggerAndTargetBothPlayers(player1, player1, player2, false);

        harness.assertLife(player1, 5);
        harness.assertLife(player2, 20);
    }

    // ===== Stack behavior =====

    @Test
    @DisplayName("Trigger puts ability on the stack with both player targets")
    void triggerPutsOnStack() {
        harness.addToBattlefield(player1, new AxisOfMortality());

        advanceToUpkeep(player1);
        // Choose both targets
        harness.handleMultiplePermanentsChosen(player1, List.of(player1.getId(), player2.getId()));

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(entry.getTargetIds()).containsExactly(player1.getId(), player2.getId());
    }

    // ===== Does not trigger during opponent's upkeep =====

    @Test
    @DisplayName("Does not trigger during opponent's upkeep")
    void doesNotTriggerDuringOpponentsUpkeep() {
        harness.addToBattlefield(player1, new AxisOfMortality());
        harness.setLife(player1, 5);
        harness.setLife(player2, 20);

        advanceToUpkeep(player2);
        // No pending target selection — the ability should not have triggered
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 5);
        harness.assertLife(player2, 20);
    }

    // ===== Life total can't change (Platinum Emperion) =====

    @Test
    @DisplayName("Exchange does not occur when first targeted player's life can't change")
    void exchangeBlockedWhenFirstPlayerLifeCantChange() {
        harness.addToBattlefield(player1, new AxisOfMortality());
        harness.addToBattlefield(player1, new PlatinumEmperion());
        harness.setLife(player1, 5);
        harness.setLife(player2, 20);

        triggerAndTargetBothPlayers(player1, player1, player2, true);

        harness.assertLife(player1, 5);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Exchange does not occur when second targeted player's life can't change")
    void exchangeBlockedWhenSecondPlayerLifeCantChange() {
        harness.addToBattlefield(player1, new AxisOfMortality());
        harness.addToBattlefield(player2, new PlatinumEmperion());
        harness.setLife(player1, 5);
        harness.setLife(player2, 20);

        triggerAndTargetBothPlayers(player1, player1, player2, true);

        harness.assertLife(player1, 5);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Life-gain replacement applies to the exchange")
    void exchangeAppliesLifeGainReplacement() {
        harness.addToBattlefield(player1, new AxisOfMortality());
        harness.addToBattlefield(player2, new TaintedRemedy());
        harness.setLife(player1, 15);
        harness.setLife(player2, 20);

        triggerAndTargetBothPlayers(player1, player1, player2, true);

        harness.assertLife(player1, 10);
        harness.assertLife(player2, 15);
    }

    @Test
    @DisplayName("Neither total changes if the exchange would require prohibited life loss")
    void exchangeBlockedWhenLifeLossIsProhibited() {
        harness.addToBattlefield(player1, new AxisOfMortality());
        harness.setLife(player1, 15);
        harness.setLife(player2, 20);
        advanceToUpkeep(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(player1.getId(), player2.getId()));
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1.getId(),
                new PlayersCantLoseLifeThisTurnEffect(), null, Duration.UNTIL_END_OF_TURN));

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 15);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Neither total changes if a target gains hexproof before resolution")
    void exchangeBlockedWhenOneTargetBecomesIllegal() {
        harness.addToBattlefield(player1, new AxisOfMortality());
        harness.setLife(player1, 15);
        harness.setLife(player2, 20);
        advanceToUpkeep(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(player1.getId(), player2.getId()));
        harness.addToBattlefield(player2, new OrbsOfWarding());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 15);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("The exchange uses life totals at resolution rather than at triggering")
    void exchangesCurrentLifeTotals() {
        harness.addToBattlefield(player1, new AxisOfMortality());
        harness.setLife(player1, 5);
        harness.setLife(player2, 20);
        advanceToUpkeep(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(player1.getId(), player2.getId()));
        harness.setLife(player1, 8);
        harness.setLife(player2, 17);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 17);
        harness.assertLife(player2, 8);
    }

    @Test
    @DisplayName("A player whose life gain is replaced with nothing gains no life while the other player still loses life")
    void exchangeAppliesGainNoLifeInsteadReplacement() {
        harness.addToBattlefield(player1, new AxisOfMortality());
        harness.setLife(player1, 15);
        harness.setLife(player2, 20);
        advanceToUpkeep(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(player1.getId(), player2.getId()));
        harness.setHand(player1, List.of(new FlamesOfTheBloodHand()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player1, 0, player1.getId());
        harness.assertLife(player1, 11);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 11);
        harness.assertLife(player2, 11);
    }

    @Test
    @DisplayName("The gaining player chooses among the replacements of their gain while the other player loses life")
    void exchangeAsksForTheOrderOfLifeGainReplacements() {
        harness.addToBattlefield(player1, new AxisOfMortality());
        harness.addToBattlefield(player1, new AlhammarretsArchive());
        harness.addToBattlefield(player1, new NefariousLich());
        harness.setLife(player1, 5);
        harness.setLife(player2, 7);
        triggerAndTargetBothPlayers(player1, player1, player2, true);

        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        int handBefore = gd.playerHands.get(player1.getId()).size();
        harness.handleListChoice(player1, choice.options().stream()
                .filter(option -> option.startsWith("Alhammarret's Archive")).findFirst().orElseThrow());

        harness.assertLife(player1, 5);
        harness.assertLife(player2, 5);
        // The gain of 2 becomes 4, then four draws, each of them doubled.
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 8);
    }

    @Test
    @DisplayName("The life gained in the exchange triggers life-gain abilities once")
    void exchangeTriggersLifeGainAbility() {
        harness.addToBattlefield(player1, new AxisOfMortality());
        Permanent pridemate = harness.addToBattlefieldAndReturn(player1, new AjanisPridemate());
        harness.setLife(player1, 5);
        harness.setLife(player2, 20);

        triggerAndTargetBothPlayers(player1, player1, player2, true);

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(pridemate.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The ability is removed when two players can't be targeted")
    void removedWithoutTwoLegalTargets() {
        harness.addToBattlefield(player1, new AxisOfMortality());
        harness.addToBattlefield(player2, new OrbsOfWarding());
        harness.setLife(player1, 5);
        harness.setLife(player2, 20);

        advanceToUpkeep(player1);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 5);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Neither total changes if a player would gain life but cannot")
    void exchangeBlockedWhenLifeGainIsProhibited() {
        harness.addToBattlefield(player1, new AxisOfMortality());
        harness.addToBattlefield(player2, new RampagingFerocidon());
        harness.setLife(player1, 15);
        harness.setLife(player2, 20);

        triggerAndTargetBothPlayers(player1, player1, player2, true);

        harness.assertLife(player1, 15);
        harness.assertLife(player2, 20);
    }
}
