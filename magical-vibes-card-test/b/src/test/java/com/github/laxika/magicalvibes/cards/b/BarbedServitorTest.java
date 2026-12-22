package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.Galvanize;
import com.github.laxika.magicalvibes.cards.g.GriffnautTracker;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BarbedServitor.class, Galvanize.class, GriffnautTracker.class, Shock.class})
class BarbedServitorTest extends BaseCardTest {

    @Test
    @DisplayName("Entering the battlefield suspects Barbed Servitor")
    void enteringTheBattlefieldSuspectsIt() {
        Permanent servitor = castServitor(player1);

        assertThat(servitor.isSuspected()).isTrue();
        assertThat(gqs.hasKeyword(gd, servitor, Keyword.MENACE)).isTrue();
        assertThat(bls.canBlock(gd, servitor)).isFalse();
    }

    @Test
    @DisplayName("Combat damage draws a card and makes its controller lose 1 life")
    void combatDamageDrawsAndLosesLife() {
        Permanent servitor = addReadyServitor(player1);
        servitor.setAttacking(true);
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();

        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore + 1);
        assertThat(gd.getLife(player1.getId())).isEqualTo(19);
        assertThat(gd.getLife(player2.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("Being dealt damage makes a chosen opponent lose that much life")
    void dealtDamageMakesChosenOpponentLoseThatMuchLife() {
        Permanent servitor = addReadyServitor(player1);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, servitor.getId());
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).contains(player2.getId()).doesNotContain(player1.getId());

        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
        harness.assertOnBattlefield(player1, "Barbed Servitor");
    }

    @Test
    @DisplayName("Damage greater than its toughness makes the opponent lose the full amount")
    void excessDamageCountsInFull() {
        Permanent servitor = addReadyServitor(player1);
        harness.setHand(player2, List.of(new Galvanize()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castInstant(player2, 0, servitor.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        resolveAllTriggers();

        harness.assertLife(player2, 17);
        harness.assertLife(player1, 20);
        harness.assertOnBattlefield(player1, "Barbed Servitor");
    }

    @Test
    @DisplayName("Combat damage from two blockers at once triggers a single life loss for the total")
    void simultaneousCombatDamageTriggersOnceForTheTotal() {
        Permanent servitor = addReadyServitor(player1);
        servitor.setAttacking(true);
        Permanent firstBlocker = addCreatureReady(player2, new GriffnautTracker());
        Permanent secondBlocker = addCreatureReady(player2, new GriffnautTracker());
        for (Permanent blocker : List.of(firstBlocker, secondBlocker)) {
            blocker.setBlocking(true);
            blocker.addBlockingTarget(0);
        }

        resolveCombat();
        harness.handleCombatDamageAssigned(player1, 0, Map.of(firstBlocker.getId(), 1));
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        harness.assertLife(player2, 14);
        harness.assertLife(player1, 20);
        harness.assertOnBattlefield(player1, "Barbed Servitor");
    }

    @Test
    @DisplayName("Its controller damaging it makes an opponent of its controller lose the life")
    void damageTargetsOpponentOfServitorsControllerEvenWhenControllerDealsDamage() {
        Permanent servitor = addReadyServitor(player2);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, servitor.getId());
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactly(player1.getId());
        harness.handlePermanentChosen(player2, player1.getId());
        resolveAllTriggers();

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
        harness.assertOnBattlefield(player2, "Barbed Servitor");
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Each separate damage event causes life loss even with lethal damage already marked")
    void separateDamageEventsEachCauseLifeLossDespiteAlreadyLethalMarkedDamage() {
        Permanent servitor = addReadyServitor(player1);
        for (int i = 0; i < 2; i++) {
            harness.setHand(player2, List.of(new Shock()));
            harness.addMana(player2, ManaColor.RED, 1);
            harness.castInstant(player2, 0, servitor.getId());
            harness.passBothPriorities();
            harness.handlePermanentChosen(player1, player2.getId());
            resolveAllTriggers();
        }

        harness.assertLife(player2, 16);
        harness.assertLife(player1, 20);
        harness.assertOnBattlefield(player1, "Barbed Servitor");
    }

    @Test
    @DisplayName("Blocked combat damage causes life loss but draws no card")
    void combatDamageReceivedTriggersLifeLossWithoutDrawingWhenCombatIsBlocked() {
        Permanent attacker = addReadyServitor(player1);
        attacker.setAttacking(true);
        Permanent blocker = addReadyServitor(player2);
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);
        int firstHandSize = gd.playerHands.get(player1.getId()).size();
        int secondHandSize = gd.playerHands.get(player2.getId()).size();

        harness.resolveCombatDamage();
        harness.runStateBasedActions();
        harness.passBothPriorities();
        for (int i = 0; i < 2; i++) {
            PendingInteraction.PermanentChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
            assertThat(choice).isNotNull();
            if (choice.validIds().contains(player2.getId())) {
                harness.handlePermanentChosen(player1, player2.getId());
            } else {
                assertThat(choice.validIds()).containsExactly(player1.getId());
                harness.handlePermanentChosen(player2, player1.getId());
            }
        }
        resolveAllTriggers();

        harness.assertLife(player1, 19);
        harness.assertLife(player2, 19);
        harness.assertOnBattlefield(player1, "Barbed Servitor");
        harness.assertOnBattlefield(player2, "Barbed Servitor");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(firstHandSize);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(secondHandSize);
    }

    private Permanent castServitor(com.github.laxika.magicalvibes.model.Player player) {
        harness.castFromHand(player, new BarbedServitor(), "{3}{B}");
        resolveAllTriggers();
        return findPermanent(player, "Barbed Servitor");
    }

    private Permanent addReadyServitor(com.github.laxika.magicalvibes.model.Player player) {
        return addCreatureReady(player, new BarbedServitor());
    }
}
