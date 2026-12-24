package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.b.BalothGorger;
import com.github.laxika.magicalvibes.cards.t.TeferiHeroOfDominaria;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({WarcryPhoenix.class, BalothGorger.class, TeferiHeroOfDominaria.class})
class WarcryPhoenixTest extends BaseCardTest {

    @Test
    @DisplayName("Triggers when attacking with 3 creatures and Phoenix is in graveyard")
    void triggersWithThreeAttackers() {
        Permanent bear1 = harness.addToBattlefieldAndReturn(player1, new BalothGorger());
        bear1.setSummoningSick(false);

        Permanent bear2 = harness.addToBattlefieldAndReturn(player1, new BalothGorger());
        bear2.setSummoningSick(false);

        Permanent bear3 = harness.addToBattlefieldAndReturn(player1, new BalothGorger());
        bear3.setSummoningSick(false);

        harness.setGraveyard(player1, List.of(new WarcryPhoenix()));

        declareAttackers(List.of(0, 1, 2));

        // Resolve the UnlessPaysEffect from stack
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId()).isEqualTo(player1.getId());
        assertThat(gd.pendingMayAbilities).hasSize(1);
        assertThat(gd.pendingMayAbilities.getFirst().sourceCard().getName()).isEqualTo("Warcry Phoenix");
        assertThat(gd.pendingMayAbilities.getFirst().manaCost()).isEqualTo("{2}{R}");
    }

    @Test
    @DisplayName("Does not trigger when attacking with only 2 creatures")
    void doesNotTriggerWithTwoAttackers() {
        Permanent bear1 = harness.addToBattlefieldAndReturn(player1, new BalothGorger());
        bear1.setSummoningSick(false);

        Permanent bear2 = harness.addToBattlefieldAndReturn(player1, new BalothGorger());
        bear2.setSummoningSick(false);

        harness.setGraveyard(player1, List.of(new WarcryPhoenix()));

        declareAttackers(List.of(0, 1));

        // No trigger should have been pushed
        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.stack.stream().noneMatch(
                e -> e.getCard().getName().equals("Warcry Phoenix"))).isTrue();
    }

    @Test
    @DisplayName("Accepting and paying {2}{R} returns Phoenix to battlefield tapped and attacking")
    void acceptingReturnsPhoenixTappedAndAttacking() {
        WarcryPhoenix phoenix = new WarcryPhoenix();

        Permanent bear1 = harness.addToBattlefieldAndReturn(player1, new BalothGorger());
        bear1.setSummoningSick(false);

        Permanent bear2 = harness.addToBattlefieldAndReturn(player1, new BalothGorger());
        bear2.setSummoningSick(false);

        Permanent bear3 = harness.addToBattlefieldAndReturn(player1, new BalothGorger());
        bear3.setSummoningSick(false);

        harness.setGraveyard(player1, List.of(phoenix));
        harness.addMana(player1, ManaColor.RED, 3);

        declareAttackers(List.of(0, 1, 2));

        // Resolve the UnlessPaysEffect from stack
        harness.passBothPriorities();
        // Accept the may ability
        harness.handleMayAbilityChosen(player1, true);

        // Phoenix should be on the battlefield â€” it entered tapped and attacking
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getId().equals(phoenix.getId()));
        Permanent phoenixPerm = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getId().equals(phoenix.getId()))
                .findFirst().orElseThrow();
        assertThat(phoenixPerm.isTapped()).isTrue();
        // CR 508.4: a creature put onto the battlefield attacking is attacking but never "attacked".
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), phoenixPerm.getId())).isFalse();

        // Verify the game log recorded "tapped and attacking"
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("Warcry Phoenix") && log.contains("tapped and attacking"));

        // Phoenix should no longer be in the graveyard
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(c -> c.getId().equals(phoenix.getId()));
    }

    @Test
    @DisplayName("Declining keeps Phoenix in graveyard")
    void decliningKeepsPhoenixInGraveyard() {
        WarcryPhoenix phoenix = new WarcryPhoenix();

        Permanent bear1 = harness.addToBattlefieldAndReturn(player1, new BalothGorger());
        bear1.setSummoningSick(false);

        Permanent bear2 = harness.addToBattlefieldAndReturn(player1, new BalothGorger());
        bear2.setSummoningSick(false);

        Permanent bear3 = harness.addToBattlefieldAndReturn(player1, new BalothGorger());
        bear3.setSummoningSick(false);

        harness.setGraveyard(player1, List.of(phoenix));
        harness.addMana(player1, ManaColor.RED, 3);

        declareAttackers(List.of(0, 1, 2));

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        // Phoenix should still be in the graveyard
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(phoenix.getId()));
        harness.assertNotOnBattlefield(player1, "Warcry Phoenix");
    }

    @Test
    @DisplayName("Does not trigger when Phoenix is on the battlefield (not in graveyard)")
    void doesNotTriggerFromBattlefield() {
        Permanent phoenix = harness.addToBattlefieldAndReturn(player1, new WarcryPhoenix());
        phoenix.setSummoningSick(false);

        Permanent bear1 = harness.addToBattlefieldAndReturn(player1, new BalothGorger());
        bear1.setSummoningSick(false);

        Permanent bear2 = harness.addToBattlefieldAndReturn(player1, new BalothGorger());
        bear2.setSummoningSick(false);

        // Phoenix is on the battlefield, not in the graveyard
        declareAttackers(List.of(0, 1, 2));

        // No graveyard trigger should fire
        assertThat(gd.pendingMayAbilities).isEmpty();
    }

    @Test
    @DisplayName("Does not trigger during opponent's attack even with 3+ attackers")
    void doesNotTriggerDuringOpponentAttack() {
        Permanent bear1 = harness.addToBattlefieldAndReturn(player2, new BalothGorger());
        bear1.setSummoningSick(false);

        Permanent bear2 = harness.addToBattlefieldAndReturn(player2, new BalothGorger());
        bear2.setSummoningSick(false);

        Permanent bear3 = harness.addToBattlefieldAndReturn(player2, new BalothGorger());
        bear3.setSummoningSick(false);

        // Phoenix in player1's graveyard, but player2 is attacking
        harness.setGraveyard(player1, List.of(new WarcryPhoenix()));

        declareAttackers(player2, List.of(0, 1, 2));

        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.stack.stream().noneMatch(
                e -> e.getCard().getName().equals("Warcry Phoenix"))).isTrue();
    }

    @Test
    @DisplayName("Cannot return if player cannot pay {2}{R}")
    void cannotReturnWithoutMana() {
        WarcryPhoenix phoenix = new WarcryPhoenix();

        Permanent bear1 = harness.addToBattlefieldAndReturn(player1, new BalothGorger());
        bear1.setSummoningSick(false);

        Permanent bear2 = harness.addToBattlefieldAndReturn(player1, new BalothGorger());
        bear2.setSummoningSick(false);

        Permanent bear3 = harness.addToBattlefieldAndReturn(player1, new BalothGorger());
        bear3.setSummoningSick(false);

        harness.setGraveyard(player1, List.of(phoenix));
        // No mana added

        declareAttackers(List.of(0, 1, 2));

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        // Phoenix stays in graveyard because mana cannot be paid
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(phoenix.getId()));
        harness.assertNotOnBattlefield(player1, "Warcry Phoenix");
    }

    @Test
    @DisplayName("Each graveyard Phoenix requires its own payment")
    void payingForOneCopyDoesNotReturnAnother() {
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefieldAndReturn(player1, new BalothGorger()).setSummoningSick(false);
        }
        WarcryPhoenix first = new WarcryPhoenix();
        WarcryPhoenix second = new WarcryPhoenix();
        harness.setGraveyard(player1, List.of(first, second));
        harness.addMana(player1, ManaColor.RED, 3);

        declareAttackers(List.of(0, 1, 2));
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(p -> p.getCard() instanceof WarcryPhoenix).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Losing an attacker after declaration does not prevent returning Phoenix")
    void attackerCountIsCheckedAtDeclaration() {
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefieldAndReturn(player1, new BalothGorger()).setSummoningSick(false);
        }
        harness.setGraveyard(player1, List.of(new WarcryPhoenix()));
        harness.addMana(player1, ManaColor.RED, 3);
        declareAttackers(List.of(0, 1, 2));
        Permanent removed = gd.playerBattlefields.get(player1.getId()).removeFirst();
        gd.playerGraveyards.get(player1.getId()).add(removed.getCard());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Warcry Phoenix");
        harness.assertNotInGraveyard(player1, "Warcry Phoenix");
    }

    @Test
    @DisplayName("Returning Phoenix offers a choice of attacking the opponent or their planeswalker")
    void choosesWhatReturnedPhoenixAttacks() {
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefieldAndReturn(player1, new BalothGorger()).setSummoningSick(false);
        }
        Permanent teferi = harness.addToBattlefieldAndReturn(player2, new TeferiHeroOfDominaria());
        teferi.setCounterCount(CounterType.LOYALTY, 4);
        harness.setGraveyard(player1, List.of(new WarcryPhoenix()));
        harness.addMana(player1, ManaColor.RED, 3);

        declareAttackers(List.of(0, 1, 2));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }
}
