package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SwordsToPlowshares;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BaldinCenturyHerdmaster.class, GrizzlyBears.class, FountainOfYouth.class, SwordsToPlowshares.class})
class BaldinCenturyHerdmasterTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking lets you boost up to one hundred target creatures by your hand size")
    void attackBoostsSelectedCreaturesByHandSize() {
        Permanent baldin = addReadyPermanent(player1, new BaldinCenturyHerdmaster());
        Permanent ownTarget = addReadyStats(player1, 1, 1);
        Permanent opposingTarget = addReadyStats(player2, 1, 1);
        Permanent artifact = addReadyPermanent(player2, new FountainOfYouth());
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        beginCombat(player1);
        gs.declareAttackers(gd, player1, List.of(indexOf(player1, baldin)), null, null);

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(ownTarget.getId(), opposingTarget.getId())
                .doesNotContain(artifact.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(ownTarget.getId(), opposingTarget.getId()));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, ownTarget)).isEqualTo(0);
        assertThat(PermanentGrants.toughnessBoostOf(gd, ownTarget)).isEqualTo(3);
        assertThat(PermanentGrants.toughnessBoostOf(gd, opposingTarget)).isEqualTo(3);

        gd.interaction.clearAwaitingInput();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(PermanentGrants.toughnessBoostOf(gd, ownTarget)).isEqualTo(0);
        assertThat(PermanentGrants.toughnessBoostOf(gd, opposingTarget)).isEqualTo(0);
    }

    @Test
    @DisplayName("During your turn every creature assigns combat damage equal to its toughness")
    void usesToughnessForAllCreaturesDuringYourTurn() {
        addReadyPermanent(player1, new BaldinCenturyHerdmaster());
        Permanent attacker = addReadyStats(player1, 1, 5);
        Permanent blocker = addReadyStats(player2, 1, 4);
        attacker.setAttacking(true);
        blocker.setBlocking(true);
        blockAttackerAt(blocker, indexOf(player1, attacker));

        beginCombatDamage(player1);
        harness.passBothPriorities();

        assertThat(attacker.getMarkedDamage()).isEqualTo(4);
    }

    @Test
    @DisplayName("Baldin's combat-damage replacement is inactive during another player's turn")
    void doesNotUseToughnessDuringOpponentsTurn() {
        addReadyPermanent(player1, new BaldinCenturyHerdmaster());
        Permanent attacker = addReadyStats(player2, 1, 4);
        Permanent blocker = addReadyStats(player1, 1, 5);
        attacker.setAttacking(true);
        blocker.setBlocking(true);
        blockAttackerAt(blocker, indexOf(player2, attacker));

        beginCombatDamage(player2);
        harness.passBothPriorities();

        assertThat(blocker.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("The attack trigger uses the controller's hand size at resolution and can target Baldin")
    void attackUsesHandSizeAtResolution() {
        Permanent baldin = addReadyPermanent(player1, new BaldinCenturyHerdmaster());
        Permanent opposingTarget = addReadyPermanent(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of());

        beginCombat(player1);
        gs.declareAttackers(gd, player1, List.of(indexOf(player1, baldin)), null, null);
        harness.handleMultiplePermanentsChosen(player1, List.of(baldin.getId(), opposingTarget.getId()));
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.passBothPriorities();

        assertThat(PermanentGrants.toughnessBoostOf(gd, baldin)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, opposingTarget)).isEqualTo(2);
        assertThat(PermanentGrants.powerBoostOf(gd, baldin)).isZero();
    }

    @Test
    @DisplayName("Baldin may attack without choosing any targets")
    void attackCanChooseNoTargets() {
        Permanent baldin = addReadyPermanent(player1, new BaldinCenturyHerdmaster());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        beginCombat(player1);
        gs.declareAttackers(gd, player1, List.of(indexOf(player1, baldin)), null, null);
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(PermanentGrants.toughnessBoostOf(gd, baldin)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An empty hand grants no boost to selected creatures")
    void attackWithEmptyHandGrantsNoBoost() {
        Permanent baldin = addReadyPermanent(player1, new BaldinCenturyHerdmaster());
        harness.setHand(player1, List.of());

        beginCombat(player1);
        gs.declareAttackers(gd, player1, List.of(indexOf(player1, baldin)), null, null);
        harness.handleMultiplePermanentsChosen(player1, List.of(baldin.getId()));
        harness.passBothPriorities();

        assertThat(PermanentGrants.toughnessBoostOf(gd, baldin)).isZero();
        assertThat(PermanentGrants.powerBoostOf(gd, baldin)).isZero();
    }

    @Test
    @DisplayName("Baldin itself deals combat damage equal to its toughness")
    void baldinDealsToughnessDamage() {
        Permanent baldin = addReadyPermanent(player1, new BaldinCenturyHerdmaster());
        baldin.setAttacking(true);
        harness.setLife(player2, 20);
        harness.forceActivePlayer(player1);

        harness.resolveCombatDamage();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(13);
    }

    @Test
    @DisplayName("During your turn a creature with greater power still assigns damage equal to its toughness")
    void usesLowerToughnessInsteadOfPower() {
        addReadyPermanent(player1, new BaldinCenturyHerdmaster());
        Permanent attacker = addReadyStats(player1, 5, 1);
        attacker.setAttacking(true);
        harness.setLife(player2, 20);
        harness.forceActivePlayer(player1);

        harness.resolveCombatDamage();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("During your turn an opponent's blocker assigns damage equal to its toughness")
    void opposingBlockerUsesToughnessDuringYourTurn() {
        Permanent baldin = addReadyPermanent(player1, new BaldinCenturyHerdmaster());
        Permanent blocker = addReadyStats(player2, 1, 4);
        baldin.setAttacking(true);
        blocker.setBlocking(true);
        blockAttackerAt(blocker, indexOf(player1, baldin));

        beginCombatDamage(player1);
        harness.passBothPriorities();

        assertThat(baldin.getMarkedDamage()).isEqualTo(4);
    }

    @Test
    @DisplayName("The boost is fixed on resolution and raises the combat damage Baldin assigns")
    void boostIsLockedInAndRaisesCombatDamage() {
        Permanent baldin = addReadyPermanent(player1, new BaldinCenturyHerdmaster());
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.setLife(player2, 20);

        declareAttackers(player1, List.of(indexOf(player1, baldin)));
        harness.handleMultiplePermanentsChosen(player1, List.of(baldin.getId()));
        harness.passBothPriorities();
        harness.setHand(player1, List.of());
        resolveCombat(player1);

        assertThat(PermanentGrants.toughnessBoostOf(gd, baldin)).isEqualTo(3);
        harness.assertLife(player2, 10);
    }

    @Test
    @DisplayName("Another creature attacking without Baldin does not trigger the boost")
    void otherAttackerDoesNotTriggerBoost() {
        addReadyPermanent(player1, new BaldinCenturyHerdmaster());
        Permanent attacker = addReadyPermanent(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        declareAttackers(player1, List.of(indexOf(player1, attacker)));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.toughnessBoostOf(gd, attacker)).isZero();
    }

    @Test
    @CardUsed({BaldinCenturyHerdmaster.class, GrizzlyBears.class, SwordsToPlowshares.class})
    @DisplayName("Exiling Baldin in response still boosts the remaining target by the cards left in hand")
    void exilingBaldinInResponseStillBoostsRemainingTarget() {
        Permanent baldin = addReadyPermanent(player1, new BaldinCenturyHerdmaster());
        Permanent remaining = addReadyPermanent(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new SwordsToPlowshares(), new GrizzlyBears()));

        declareAttackers(player1, List.of(indexOf(player1, baldin)));
        harness.handleMultiplePermanentsChosen(player1, List.of(baldin.getId(), remaining.getId()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castInstant(player1, 0, baldin.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(baldin);
        harness.passBothPriorities();

        assertThat(PermanentGrants.toughnessBoostOf(gd, remaining)).isEqualTo(1);
        assertThat(PermanentGrants.powerBoostOf(gd, remaining)).isZero();
    }

    private Permanent addReadyPermanent(Player player, Card card) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player, card);
        permanent.setSummoningSick(false);
        return permanent;
    }

    private Permanent addReadyStats(Player player, int power, int toughness) {
        GrizzlyBears card = new GrizzlyBears();
        card.setPower(power);
        card.setToughness(toughness);
        return addReadyPermanent(player, card);
    }

    private int indexOf(Player player, Permanent permanent) {
        return gd.playerBattlefields.get(player.getId()).indexOf(permanent);
    }

    private void beginCombat(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
    }

    private void beginCombatDamage(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
    }
}
