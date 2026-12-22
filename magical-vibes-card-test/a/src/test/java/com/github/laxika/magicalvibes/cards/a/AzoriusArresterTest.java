package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BellowsLizard;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AzoriusArrester.class, BellowsLizard.class, GrizzlyBears.class, LlanowarElves.class})
class AzoriusArresterTest extends BaseCardTest {

    @Test
    @DisplayName("ETB trigger goes on the stack when Azorius Arrester enters")
    void etbTriggerGoesOnStack() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        castArrester("Grizzly Bears");
        harness.passBothPriorities(); // resolve creature spell

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Azorius Arrester");
    }

    @Test
    @DisplayName("Detained creature can't attack")
    void detainedCreatureCannotAttack() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent bears = detain("Grizzly Bears");

        assertThatThrownBy(() -> declareAttack(bears))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @DisplayName("Detained creature can't block")
    void detainedCreatureCannotBlock() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        detain("Grizzly Bears");

        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attacker.setAttacking(true);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't block");
    }

    @Test
    @DisplayName("Detained creature can't activate its abilities")
    void detainedCreatureCannotActivateAbilities() {
        addCreatureReady(player2, new LlanowarElves());
        detain("Llanowar Elves");

        assertThatThrownBy(() -> harness.tapPermanent(player2, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be activated");
    }

    @Test
    @DisplayName("Detain wears off at the Arrester controller's next turn")
    void detainWearsOffAtControllersNextTurn() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent bears = detain("Grizzly Bears");

        gd.rulesEvents.occur(new TurnEvent.Began(player1.getId()));

        assertThatCode(() -> declareAttack(bears)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Detain lasts through cleanup and the start of the opponent's turn")
    void detainPersistsThroughCleanupAndOpponentsTurnStart() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent bears = detain("Grizzly Bears");

        gd.rulesEvents.occur(new TurnEvent.Cleanup(gd.activePlayerId));
        gd.rulesEvents.occur(new TurnEvent.Began(player2.getId()));

        assertThatThrownBy(() -> declareAttack(bears))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @DisplayName("Detain persists after Azorius Arrester leaves the battlefield")
    void detainPersistsAfterArresterLeavesBattlefield() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent bears = detain("Grizzly Bears");

        harness.getPermanentRemovalService().removePermanentToGraveyard(
                gd, findPermanent(player1, "Azorius Arrester"));

        assertThatThrownBy(() -> declareAttack(bears))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @DisplayName("The trigger still detains when Azorius Arrester leaves before it resolves")
    void triggerResolvesAfterArresterLeavesBattlefield() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        castArrester("Grizzly Bears");
        harness.passBothPriorities();

        harness.getPermanentRemovalService().removePermanentToGraveyard(
                gd, findPermanent(player1, "Azorius Arrester"));
        harness.passBothPriorities();

        assertThatThrownBy(() -> declareAttack(findPermanent(player2, "Grizzly Bears")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @DisplayName("Detain doesn't tap the creature")
    void detainDoesNotTapCreature() {
        harness.addToBattlefield(player2, new GrizzlyBears());

        assertThat(detain("Grizzly Bears").isTapped()).isFalse();
    }

    @Test
    @DisplayName("Detained creature can't activate a nonmana ability without a tap cost")
    void detainedCreatureCannotActivateNonManaAbility() {
        addCreatureReady(player2, new BellowsLizard());
        detain("Bellows Lizard");
        harness.addMana(player2, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be activated");
    }

    @Test
    @DisplayName("A creature that wasn't targeted can still attack")
    void untargetedCreatureCanAttack() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent other = harness.addToBattlefieldAndReturn(player2, new BellowsLizard());
        detain("Grizzly Bears");

        assertThatCode(() -> declareAttack(other)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Can be cast with no creature to detain, and nothing goes on the stack as it enters")
    void entersWithoutLegalTarget() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.castFromHand(player1, new AzoriusArrester(), "{1}{W}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Azorius Arrester");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A target that comes under your control before the trigger resolves isn't detained")
    void targetChangingControllerIsNotDetained() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castArrester("Grizzly Bears");
        harness.passBothPriorities();
        gd.playerBattlefields.get(player2.getId()).remove(bears);
        gd.playerBattlefields.get(player1.getId()).add(bears);
        harness.passBothPriorities();

        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        attacker.setAttacking(true);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();
        int blockerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(bears);

        assertThatCode(() -> gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(blockerIndex, 0))))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Cannot target a creature you control")
    void cannotTargetOwnCreature() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        UUID ownBearId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.setHand(player1, List.of(new AzoriusArrester()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castCreature(player1, 0, 0, ownBearId))
                .isInstanceOf(IllegalStateException.class);
    }

    private void castArrester(String targetName) {
        UUID targetId = harness.getPermanentId(player2, targetName);
        harness.setHand(player1, List.of(new AzoriusArrester()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castCreature(player1, 0, 0, targetId);
    }

    /** Casts the Arrester targeting the named player2 creature and resolves both spell and trigger. */
    private Permanent detain(String targetName) {
        castArrester(targetName);
        harness.passBothPriorities(); // resolve creature spell
        harness.passBothPriorities(); // resolve ETB trigger
        return findPermanent(player2, targetName);
    }

    /** Attempts to declare the given player2 creature as an attacker. */
    private void declareAttack(Permanent creature) {
        creature.setSummoningSick(false);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        int index = gd.playerBattlefields.get(player2.getId()).indexOf(creature);
        gs.declareAttackers(gd, player2, List.of(index));
    }
}
