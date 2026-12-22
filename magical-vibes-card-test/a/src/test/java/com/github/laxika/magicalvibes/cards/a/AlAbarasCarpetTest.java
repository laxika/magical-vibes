package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Fissure;
import com.github.laxika.magicalvibes.cards.f.FrostGiant;
import com.github.laxika.magicalvibes.cards.j.Jump;
import com.github.laxika.magicalvibes.cards.p.ProdigalSorcerer;
import com.github.laxika.magicalvibes.cards.p.Pyrotechnics;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AlAbarasCarpet.class, FrostGiant.class, AzureDrake.class, Pyrotechnics.class, ProdigalSorcerer.class,
        Jump.class, Fissure.class})
class AlAbarasCarpetTest extends BaseCardTest {

    @Test
    @DisplayName("Prevents damage from non-flying attackers but not flying attackers")
    void preventsDamageFromNonFlyingAttackersOnly() {
        Permanent carpet = harness.addToBattlefieldAndReturn(player1, new AlAbarasCarpet());
        addCreatureReady(player2, new FrostGiant());
        addCreatureReady(player2, new AzureDrake());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(carpet), null, null);
        assertThat(carpet.isTapped()).isTrue();
        harness.passBothPriorities();

        declareAttackers(player2, List.of(0, 1));
        resolveCombat(player2);

        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Prevention expires at end of turn")
    void preventionExpiresAtEndOfTurn() {
        Permanent carpet = harness.addToBattlefieldAndReturn(player1, new AlAbarasCarpet());
        addCreatureReady(player2, new FrostGiant());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(carpet), null, null);
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        declareAttackers(player2, List.of(0));
        resolveCombat(player2);

        harness.assertLife(player1, 16);
    }

    @Test
    @DisplayName("Does not prevent damage from noncreature sources")
    void doesNotPreventDamageFromNoncreatureSources() {
        Permanent carpet = harness.addToBattlefieldAndReturn(player1, new AlAbarasCarpet());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(carpet), null, null);
        harness.passBothPriorities();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Pyrotechnics()));
        harness.addMana(player2, ManaColor.COLORLESS, 4);
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castSorcery(player2, 0, Map.of(player1.getId(), 4));
        harness.passBothPriorities();

        harness.assertLife(player1, 16);
    }

    @Test
    @DisplayName("Does not protect the controller's blocking creatures")
    void doesNotPreventDamageToBlockers() {
        Permanent carpet = harness.addToBattlefieldAndReturn(player1, new AlAbarasCarpet());
        addCreatureReady(player1, new FrostGiant());
        addCreatureReady(player2, new FrostGiant());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(carpet), null, null);
        harness.passBothPriorities();

        declareAttackersAndPrepareBlockers(player2, List.of(0));
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(1, 0)));
            resolveAllTriggers();
        });
        resolveCombat(player2);

        harness.assertLife(player1, 20);
        harness.assertInGraveyard(player1, "Frost Giant");
        harness.assertInGraveyard(player2, "Frost Giant");
    }

    @Test
    @DisplayName("Does not protect the opponent from the controller's attackers")
    void doesNotPreventDamageToOpponent() {
        Permanent carpet = harness.addToBattlefieldAndReturn(player1, new AlAbarasCarpet());
        addCreatureReady(player1, new FrostGiant());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(carpet), null, null);
        harness.passBothPriorities();

        declareAttackers(player1, List.of(1));
        resolveCombat(player1);

        harness.assertLife(player2, 16);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Prevents noncombat damage from an attacking creature without flying")
    void preventsNoncombatDamageFromAttacker() {
        harness.addToBattlefield(player1, new AlAbarasCarpet());
        Permanent sorcerer = addCreatureReady(player2, new ProdigalSorcerer());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            attackWithSorcererAndActivateCarpet(sorcerer);
            harness.activateAbility(player2, 0, null, player1.getId());
            harness.passBothPriorities();

            assertThat(gd.stack).isEmpty();
            harness.assertLife(player1, 20);
        });
    }

    @Test
    @DisplayName("Does not prevent noncombat damage from a creature that isn't attacking")
    void doesNotPreventNoncombatDamageFromNonattackingCreature() {
        harness.addToBattlefield(player1, new AlAbarasCarpet());
        addCreatureReady(player2, new ProdigalSorcerer());
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 19);
    }

    @Test
    @DisplayName("Does not prevent damage from an attacker that gains flying after the ability resolves")
    void doesNotPreventDamageFromAttackerThatGainsFlyingLater() {
        harness.addToBattlefield(player1, new AlAbarasCarpet());
        Permanent sorcerer = addCreatureReady(player2, new ProdigalSorcerer());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            attackWithSorcererAndActivateCarpet(sorcerer);
            harness.setHand(player2, List.of(new Jump()));
            harness.addMana(player2, ManaColor.BLUE, 1);
            harness.castAndResolveInstant(player2, 0, sorcerer.getId());
            harness.activateAbility(player2, 0, null, player1.getId());
            harness.passBothPriorities();

            harness.assertLife(player1, 19);
        });
    }

    @Test
    @DisplayName("Prevents damage from an ability whose source was attacking when it was destroyed")
    void preventsDamageFromAttackerThatLeftTheBattlefield() {
        harness.addToBattlefield(player1, new AlAbarasCarpet());
        Permanent sorcerer = addCreatureReady(player2, new ProdigalSorcerer());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            attackWithSorcererAndActivateCarpet(sorcerer);
            harness.activateAbility(player2, 0, null, player1.getId());
            harness.setHand(player1, List.of(new Fissure()));
            harness.addMana(player1, ManaColor.RED, 5);
            harness.castAndResolveInstant(player1, 0, sorcerer.getId());
            harness.assertInGraveyard(player2, "Prodigal Sorcerer");
            harness.passBothPriorities();

            assertThat(gd.stack).isEmpty();
            harness.assertLife(player1, 20);
        });
    }

    private void attackWithSorcererAndActivateCarpet(Permanent sorcerer) {
        declareAttackers(player2, List.of(0));
        sorcerer.untap();
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(sorcerer.isAttacking()).isTrue();
    }
}
