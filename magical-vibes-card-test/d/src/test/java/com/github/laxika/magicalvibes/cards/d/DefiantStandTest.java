package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DefiantStand.class, GrizzlyBears.class, Forest.class})
class DefiantStandTest extends BaseCardTest {

    @Test
    @DisplayName("Cast during declare attackers while attacked: target gets +1/+3 and untaps")
    void boostsAndUntapsWhenAttacked() {
        harness.forceActivePlayer(player1);
        addAttackerTargeting(player1, player2);
        Permanent blocker = tappedCreature(player2);
        harness.setHand(player2, List.of(new DefiantStand()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);

        harness.castAndResolveInstant(player2, 0, blocker.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, blocker)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, blocker)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, blocker)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, blocker)).isEqualTo(5);
        assertThat(blocker.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can target an opponent's creature")
    void canTargetOpponentsCreature() {
        harness.forceActivePlayer(player1);
        Permanent attacker = addAttackerTargeting(player1, player2);
        attacker.tap();
        harness.setHand(player2, List.of(new DefiantStand()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);

        harness.castAndResolveInstant(player2, 0, attacker.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, attacker)).isEqualTo(3);
        assertThat(attacker.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The boost wears off at end of turn")
    void boostExpiresAtEndOfTurn() {
        harness.forceActivePlayer(player1);
        addAttackerTargeting(player1, player2);
        Permanent target = tappedCreature(player2);
        harness.setHand(player2, List.of(new DefiantStand()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);

        harness.castAndResolveInstant(player2, 0, target.getId());
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(3);

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of());
        harness.passUntil(player1, TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Fizzles if the target leaves before resolution")
    void fizzlesIfTargetLeavesBeforeResolution() {
        harness.forceActivePlayer(player1);
        addAttackerTargeting(player1, player2);
        Permanent target = tappedCreature(player2);
        harness.setHand(player2, List.of(new DefiantStand()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);

        harness.castInstant(player2, 0, target.getId());
        gd.playerBattlefields.get(player2.getId()).remove(target);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
        assertThat(target.isTapped()).isTrue();
        assertThat(gameLogContains("fizzles")).isTrue();
    }

    @Test
    @DisplayName("Cannot cast during declare attackers if not attacked")
    void cannotCastWhenNotAttacked() {
        harness.forceActivePlayer(player1);
        Permanent target = tappedCreature(player2);
        harness.setHand(player2, List.of(new DefiantStand()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    @DisplayName("Cannot cast outside the declare attackers step")
    void cannotCastOutsideDeclareAttackers() {
        harness.forceActivePlayer(player1);
        addAttackerTargeting(player1, player2);
        Permanent target = tappedCreature(player2);
        harness.setHand(player2, List.of(new DefiantStand()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNonCreaturePermanent() {
        harness.forceActivePlayer(player1);
        addAttackerTargeting(player1, player2);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player2, List.of(new DefiantStand()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature");
    }

    @Test
    @DisplayName("Can boost an already untapped creature")
    void canTargetUntappedCreature() {
        harness.forceActivePlayer(player1);
        addAttackerTargeting(player1, player2);
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new DefiantStand()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);

        harness.castAndResolveInstant(player2, 0, target.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(3);
        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can cast after the last declared attacker leaves during the same step")
    void canCastAfterLastAttackerLeaves() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent target = tappedCreature(player2);
        harness.setHand(player2, List.of(new DefiantStand()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> declareAttackers(player1, List.of(0)));
        assertThat(gd.currentStep).isEqualTo(TurnStep.DECLARE_ATTACKERS);
        assertThat(attacker.isAttacking()).isTrue();
        assertThat(attacker.getAttackTarget()).isEqualTo(player2.getId());

        gd.playerBattlefields.get(player1.getId()).remove(attacker);
        gd.playerGraveyards.get(player1.getId()).add(attacker.getCard());
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> harness.castAndResolveInstant(player2, 0, target.getId()));

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(3);
        assertThat(target.isTapped()).isFalse();
    }

    private Permanent addAttackerTargeting(Player attackerController, Player defender) {
        Permanent perm = addCreatureReady(attackerController, new GrizzlyBears());
        perm.setAttacking(true);
        perm.setAttackTarget(defender.getId());
        CombatHistoryFixtures.attackedPlayerWith(gd, attackerController.getId(), defender.getId(), perm);
        return perm;
    }

    private Permanent tappedCreature(Player player) {
        Permanent perm = addCreatureReady(player, new GrizzlyBears());
        perm.tap();
        return perm;
    }

    @Test
    @CardUsed(FutureSight.class)
    @DisplayName("Can't be cast from the top of the library outside the declare attackers step")
    void cannotBeCastFromLibraryTopOutsideDeclareAttackers() {
        harness.addToBattlefield(player1, new FutureSight());
        Permanent bears = tappedCreature(player1);
        DefiantStand stand = new DefiantStand();
        harness.setLibrary(player1, List.of(stand));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(stand);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can't be cast from exile outside the declare attackers step")
    void cannotBeCastFromExileOutsideDeclareAttackers() {
        Permanent bears = tappedCreature(player1);
        DefiantStand stand = exileWithPlayPermission(player1, new DefiantStand());
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.castFromExile(player1, stand.getId(), bears.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(stand.getId())).isNotNull();
        assertThat(gd.stack).isEmpty();
    }
}
