package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.c.CloudcrownOak;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.s.ScionOfOona;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({EntanglingTrap.class, CloudcrownOak.class, Forest.class, ScionOfOona.class})
class EntanglingTrapTest extends BaseCardTest {

    // ===== Won clash — tap target + it doesn't untap next untap step =====

    @Test
    @DisplayName("Won clash taps target opponent creature and prevents its next untap")
    void wonClashTapsAndLocksUntap() {
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player1, new EntanglingTrap());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new CloudcrownOak());
        Permanent otherOpponentCreature = harness.addToBattlefieldAndReturn(player2, new CloudcrownOak());

        // Higher mana value on top for player1 (Cloudcrown Oak MV 4 > Forest MV 0) → player1 wins.
        harness.setLibrary(player1, List.of(new CloudcrownOak()));
        harness.setLibrary(player2, List.of(new Forest()));

        harness.inMutationScope(() -> harness.getClashSupport().performClash(gd, player1.getId(), player2.getId()));
        harness.beginTriggerChoices();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, opponentCreature.getId());
        harness.passBothPriorities();

        assertThat(opponentCreature.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, opponentCreature.getId())).isEqualTo(1);
        assertThat(otherOpponentCreature.isTapped()).isFalse();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, otherOpponentCreature.getId())).isZero();

        harness.performUntapStep(player2);
        assertThat(opponentCreature.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, opponentCreature.getId())).isZero();

        harness.performUntapStep(player2);
        assertThat(opponentCreature.isTapped()).isFalse();
    }

    // ===== Lost clash — tap only, no untap lock =====

    @Test
    @DisplayName("Lost clash taps target but does not prevent untap")
    void lostClashTapsOnly() {
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player1, new EntanglingTrap());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new CloudcrownOak());

        // Lower mana value on top for player1 (Forest MV 0 < Cloudcrown Oak MV 4) → player1 loses.
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new CloudcrownOak()));

        harness.inMutationScope(() -> harness.getClashSupport().performClash(gd, player1.getId(), player2.getId()));
        harness.beginTriggerChoices();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, opponentCreature.getId());
        harness.passBothPriorities();

        assertThat(opponentCreature.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, opponentCreature.getId())).isEqualTo(0);

        harness.performUntapStep(player2);
        assertThat(opponentCreature.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The log names the opponent as the winner when the opponent revealed the higher mana value")
    void logNamesOpponentAsWinner() {
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player1, new EntanglingTrap());
        harness.addToBattlefieldAndReturn(player2, new CloudcrownOak());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new CloudcrownOak()));

        harness.inMutationScope(() -> harness.getClashSupport().performClash(gd, player1.getId(), player2.getId()));
        harness.beginTriggerChoices();

        assertThat(gameLogContains(player2.getUsername() + " won the clash.")).isTrue();
        assertThat(gameLogContains("No one won the clash.")).isFalse();
    }

    @Test
    @DisplayName("Tied clash taps target but does not prevent untap")
    void tiedClashTapsOnly() {
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player1, new EntanglingTrap());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new CloudcrownOak());

        harness.setLibrary(player1, List.of(new CloudcrownOak()));
        harness.setLibrary(player2, List.of(new CloudcrownOak()));

        harness.inMutationScope(() -> harness.getClashSupport().performClash(gd, player1.getId(), player2.getId()));
        harness.beginTriggerChoices();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, opponentCreature.getId());
        harness.passBothPriorities();

        assertThat(opponentCreature.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, opponentCreature.getId())).isZero();

        harness.performUntapStep(player2);
        assertThat(opponentCreature.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Clash trigger fizzles if its target is no longer controlled by an opponent")
    void targetMustStillBeControlledByOpponentOnResolution() {
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player1, new EntanglingTrap());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new CloudcrownOak());

        harness.setLibrary(player1, List.of(new CloudcrownOak()));
        harness.setLibrary(player2, List.of(new Forest()));
        harness.inMutationScope(() -> harness.getClashSupport().performClash(gd, player1.getId(), player2.getId()));
        harness.beginTriggerChoices();

        harness.handlePermanentChosen(player1, opponentCreature.getId());

        // Simulate a control-changing effect resolving above the pending clash trigger.
        gd.playerBattlefields.get(player2.getId()).remove(opponentCreature);
        gd.playerBattlefields.get(player1.getId()).add(opponentCreature);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getId().equals(opponentCreature.getId()));

        harness.passBothPriorities();

        assertThat(opponentCreature.isTapped()).isFalse();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, opponentCreature.getId())).isZero();
    }

    // ===== Targeting is restricted to opponent creatures =====

    @Test
    @DisplayName("Clash trigger can only target creatures an opponent controls")
    void targetsOnlyOpponentCreatures() {
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player1, new EntanglingTrap());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new CloudcrownOak());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new CloudcrownOak());

        harness.setLibrary(player1, List.of(new CloudcrownOak()));
        harness.setLibrary(player2, List.of(new Forest()));

        harness.inMutationScope(() -> harness.getClashSupport().performClash(gd, player1.getId(), player2.getId()));
        harness.beginTriggerChoices();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(opponentCreature.getId())
                .doesNotContain(ownCreature.getId());
    }

    // ===== No opponent creature — trigger is skipped =====

    @Test
    @DisplayName("Clash trigger is skipped when the opponent controls no creatures")
    void triggerSkippedWhenNoTargets() {
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player1, new EntanglingTrap());

        harness.setLibrary(player1, List.of(new CloudcrownOak()));
        harness.setLibrary(player2, List.of(new Forest()));

        harness.inMutationScope(() -> harness.getClashSupport().performClash(gd, player1.getId(), player2.getId()));
        harness.beginTriggerChoices();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
    }

    @Test
    @DisplayName("Winning a clash initiated by an opponent taps and locks the target")
    void winningOpponentInitiatedClashTriggers() {
        harness.forceActivePlayer(player2);
        harness.addToBattlefield(player1, new EntanglingTrap());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new CloudcrownOak());
        harness.setLibrary(player1, List.of(new CloudcrownOak()));
        harness.setLibrary(player2, List.of(new Forest()));

        // Entangling Trap's "whenever you clash" is controlled by player1, so player1 must be the clasher
        // (the opponent's spell or ability causing the clash still lets the trigger fire, per the 2013-09-20 ruling).
        harness.inMutationScope(() -> harness.getClashSupport().performClash(gd, player1.getId(), player2.getId()));
        harness.beginTriggerChoices();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(target.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Losing a clash initiated by an opponent still taps the target")
    void losingOpponentInitiatedClashTriggers() {
        harness.forceActivePlayer(player2);
        harness.addToBattlefield(player1, new EntanglingTrap());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new CloudcrownOak());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new CloudcrownOak()));

        // Entangling Trap's "whenever you clash" is controlled by player1, so player1 must be the clasher
        // (the opponent's spell or ability causing the clash still lets the trigger fire, per the 2013-09-20 ruling).
        harness.inMutationScope(() -> harness.getClashSupport().performClash(gd, player1.getId(), player2.getId()));
        harness.beginTriggerChoices();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Clash trigger excludes creatures with shroud from target selection")
    void shroudedCreaturesAreNotLegalTargets() {
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player1, new EntanglingTrap());
        Permanent firstScion = harness.addToBattlefieldAndReturn(player2, new ScionOfOona());
        Permanent secondScion = harness.addToBattlefieldAndReturn(player2, new ScionOfOona());
        Permanent legalTarget = harness.addToBattlefieldAndReturn(player2, new CloudcrownOak());
        harness.setLibrary(player1, List.of(new CloudcrownOak()));
        harness.setLibrary(player2, List.of(new Forest()));

        harness.inMutationScope(() -> harness.getClashSupport().performClash(gd, player1.getId(), player2.getId()));
        harness.beginTriggerChoices();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(legalTarget.getId())
                .doesNotContain(firstScion.getId(), secondScion.getId());
    }

    @Test
    @DisplayName("Winning a clash locks an already tapped creature through its next untap")
    void alreadyTappedCreatureStillReceivesUntapRestriction() {
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player1, new EntanglingTrap());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new CloudcrownOak());
        target.tap();
        harness.setLibrary(player1, List.of(new CloudcrownOak()));
        harness.setLibrary(player2, List.of(new Forest()));

        harness.inMutationScope(() -> harness.getClashSupport().performClash(gd, player1.getId(), player2.getId()));
        harness.beginTriggerChoices();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        harness.performUntapStep(player2);
        assertThat(target.isTapped()).isTrue();
        harness.performUntapStep(player2);
        assertThat(target.isTapped()).isFalse();
    }
}
