package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed(WarchiefGiant.class)
class WarchiefGiantTest extends BaseCardTest {

    private Player player3;

    @Test
    @DisplayName("Myriad creates a tapped and attacking copy for another opponent")
    void myriadCreatesCopyForAnotherOpponentAndExilesItAtEndOfCombat() {
        player3 = harness.addOpponent("Charlie");
        Permanent giant = addCreatureReady(player1, new WarchiefGiant());

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            declareAttackers(List.of(0));
            resolveAllTriggers();
            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
            harness.handleMayAbilityChosen(player1, true);
            harness.passBothPriorities();
        });

        Permanent copy = findPermanents(player1, "Warchief Giant").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        assertThat(copy.isTapped()).isTrue();
        assertThat(copy.isAttacking()).isTrue();
        assertThat(copy.getAttackTarget()).isEqualTo(player3.getId());

        harness.forceStep(TurnStep.END_OF_COMBAT);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(copy);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(giant);
    }

    @Test
    @DisplayName("Myriad may be declined")
    void myriadMayBeDeclined() {
        player3 = harness.addOpponent("Charlie");
        addCreatureReady(player1, new WarchiefGiant());

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            declareAttackers(List.of(0));
            resolveAllTriggers();
        });

        harness.handleMayAbilityChosen(player1, false);

        assertThat(findPermanents(player1, "Warchief Giant"))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("Myriad creates no copies in a two-player game")
    void myriadCreatesNoCopiesWithOnlyDefendingOpponent() {
        addCreatureReady(player1, new WarchiefGiant());

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            declareAttackers(List.of(0));
            resolveAllTriggers();
        });

        assertThat(findPermanents(player1, "Warchief Giant")).hasSize(1);
        assertThat(gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice).isFalse();
    }

    @Test
    @DisplayName("Haste allows a newly entered Giant to attack")
    void newlyEnteredGiantCanAttack() {
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new WarchiefGiant());

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            declareAttackers(List.of(0));
            resolveAllTriggers();
        });

        assertThat(giant.isAttacking()).isTrue();
        assertThat(giant.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Myriad still creates a copy after the attacking Giant leaves the battlefield")
    void myriadUsesLastKnownInformationAfterGiantLeaves() {
        player3 = harness.addOpponent("Charlie");
        Permanent giant = addCreatureReady(player1, new WarchiefGiant());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> declareAttackers(List.of(0)));
        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToGraveyard(gd, giant));

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            resolveAllTriggers();
            harness.handleMayAbilityChosen(player1, true);
            harness.passBothPriorities();
        });

        assertThat(findPermanents(player1, "Warchief Giant"))
                .singleElement().satisfies(copy -> {
                    assertThat(copy.getCard().isToken()).isTrue();
                    assertThat(copy.isTapped()).isTrue();
                    assertThat(copy.isAttacking()).isTrue();
                    assertThat(copy.getAttackTarget()).isEqualTo(player3.getId());
                });
    }

    @Test
    @DisplayName("A single Myriad resolution exiles all its copies with one delayed trigger")
    void myriadExilesAllCopiesWithOneDelayedTrigger() {
        player3 = harness.addOpponent("Charlie");
        harness.addOpponent("Dana");
        addCreatureReady(player1, new WarchiefGiant());

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            declareAttackers(List.of(0));
            resolveAllTriggers();
            harness.handleMayAbilityChosen(player1, true);
            harness.handleMayAbilityChosen(player1, true);
            harness.passBothPriorities();
        });

        assertThat(findPermanents(player1, "Warchief Giant")
                .stream().filter(permanent -> permanent.getCard().isToken()).toList()).hasSize(2);

        harness.passUntil(TurnStep.END_OF_COMBAT);

        assertThat(gd.stack).hasSize(1);
        harness.withAutoStop(TurnStep.END_OF_COMBAT, harness::passBothPriorities);
        assertThat(findPermanents(player1, "Warchief Giant"))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }
}
