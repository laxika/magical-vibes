package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Cloudshift;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AcrobaticCheerleader.class, Cloudshift.class})
class AcrobaticCheerleaderTest extends BaseCardTest {

    @Test
    @DisplayName("Gets a flying counter at your second main phase while tapped")
    void tappedCreatureGetsFlyingCounterAtPostcombatMain() {
        Permanent cheerleader = harness.addToBattlefieldAndReturn(player1, new AcrobaticCheerleader());
        cheerleader.tap();

        advanceToPostcombatMain(player1);

        assertThat(gd.stack).singleElement().satisfies(entry ->
                assertThat(entry.getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY));

        harness.passBothPriorities();

        assertThat(cheerleader.getCounterCount(CounterType.FLYING)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, cheerleader, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Doesn't trigger while untapped, and can still trigger at a later second main phase")
    void untappedCreatureCanTriggerAtALaterSecondMainPhase() {
        Permanent cheerleader = harness.addToBattlefieldAndReturn(player1, new AcrobaticCheerleader());

        advanceToPostcombatMain(player1);

        assertThat(gd.stack).isEmpty();
        cheerleader.tap();
        assertThat(gd.stack).isEmpty();
        assertThat(cheerleader.getCounterCount(CounterType.FLYING)).isZero();

        advanceToPostcombatMain(player1);

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(cheerleader.getCounterCount(CounterType.FLYING)).isEqualTo(1);
    }

    @Test
    @DisplayName("Gets no counter if it is untapped before the ability resolves")
    void untappingBeforeResolutionPreventsCounter() {
        Permanent cheerleader = harness.addToBattlefieldAndReturn(player1, new AcrobaticCheerleader());
        cheerleader.tap();

        advanceToPostcombatMain(player1);
        cheerleader.untap();
        harness.passBothPriorities();

        assertThat(cheerleader.getCounterCount(CounterType.FLYING)).isZero();
    }

    @Test
    @DisplayName("Doesn't trigger again after it has triggered once")
    void abilityTriggersOnlyOnceForThePermanentObject() {
        Permanent cheerleader = harness.addToBattlefieldAndReturn(player1, new AcrobaticCheerleader());
        cheerleader.tap();

        advanceToPostcombatMain(player1);
        harness.passBothPriorities();

        cheerleader.untap();
        cheerleader.tap();
        advanceToPostcombatMain(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(cheerleader.getCounterCount(CounterType.FLYING)).isEqualTo(1);
    }

    @Test
    @DisplayName("An opponent's second main phase neither triggers the ability nor uses it up")
    void opponentSecondMainPhaseDoesNotTriggerOrConsumeAbility() {
        Permanent cheerleader = harness.addToBattlefieldAndReturn(player1, new AcrobaticCheerleader());
        cheerleader.tap();

        advanceToPostcombatMain(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(cheerleader.getCounterCount(CounterType.FLYING)).isZero();

        advanceToPostcombatMain(player1);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(cheerleader.getCounterCount(CounterType.FLYING)).isEqualTo(1);
    }

    @Test
    @DisplayName("Doesn't trigger again even if the only trigger did nothing on resolution")
    void failedResolutionStillConsumesTheOnlyTrigger() {
        Permanent cheerleader = harness.addToBattlefieldAndReturn(player1, new AcrobaticCheerleader());
        cheerleader.tap();

        advanceToPostcombatMain(player1);
        assertThat(gd.stack).hasSize(1);
        cheerleader.untap();
        harness.passBothPriorities();
        assertThat(cheerleader.getCounterCount(CounterType.FLYING)).isZero();

        cheerleader.tap();
        advanceToPostcombatMain(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(cheerleader.getCounterCount(CounterType.FLYING)).isZero();
    }

    @Test
    @DisplayName("Each Acrobatic Cheerleader can trigger once on its own")
    void eachPermanentHasItsOwnOnceOnlyTrigger() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new AcrobaticCheerleader());
        first.tap();
        advanceToPostcombatMain(player1);
        harness.passBothPriorities();

        Permanent second = harness.addToBattlefieldAndReturn(player1, new AcrobaticCheerleader());
        second.tap();
        advanceToPostcombatMain(player1);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(first.getCounterCount(CounterType.FLYING)).isEqualTo(1);
        assertThat(second.getCounterCount(CounterType.FLYING)).isEqualTo(1);
    }

    @Test
    @DisplayName("Doesn't trigger at the third main phase of a turn")
    void thirdMainPhaseDoesNotTrigger() {
        Permanent cheerleader = harness.addToBattlefieldAndReturn(player1, new AcrobaticCheerleader());
        cheerleader.tap();

        advanceToPostcombatMain(player1, 2);

        assertThat(gd.stack).isEmpty();
        assertThat(cheerleader.getCounterCount(CounterType.FLYING)).isZero();
    }

    @Test
    @DisplayName("Blinked in response, the returned creature gets no counter but can trigger again")
    void returnedCreatureIsANewObjectThatCanTriggerAgain() {
        Permanent original = harness.addToBattlefieldAndReturn(player1, new AcrobaticCheerleader());
        original.tap();
        advanceToPostcombatMain(player1);
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player1, List.of(new Cloudshift()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, original.getId());

        Permanent returned = findPermanent(player1, "Acrobatic Cheerleader");
        assertThat(returned.getId()).isNotEqualTo(original.getId());
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
        assertThat(returned.getCounterCount(CounterType.FLYING)).isZero();

        returned.tap();
        advanceToPostcombatMain(player1);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(returned.getCounterCount(CounterType.FLYING)).isEqualTo(1);
    }

    /** Moves to the second main phase of a new turn of {@code activePlayer}, whose first main phase has begun. */
    private void advanceToPostcombatMain(Player activePlayer) {
        advanceToPostcombatMain(activePlayer, 1);
    }

    /** Moves to a postcombat main phase of {@code activePlayer} that follows {@code mainPhasesBegun} main phases. */
    private void advanceToPostcombatMain(Player activePlayer, int mainPhasesBegun) {
        harness.forceActivePlayer(activePlayer);
        PhaseFixtures.setMainPhasesBegun(gd, mainPhasesBegun);
        harness.forceStep(TurnStep.END_OF_COMBAT);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.POSTCOMBAT_MAIN);
    }
}
