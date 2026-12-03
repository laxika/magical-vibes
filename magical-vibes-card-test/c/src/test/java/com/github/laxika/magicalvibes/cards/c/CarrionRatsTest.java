package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.testutil.Prevention;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.laxika.magicalvibes.cards.f.FlaringPain;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@CardUsed({CarrionRats.class, CabalSurgeon.class, FlaringPain.class})
class CarrionRatsTest extends BaseCardTest {

    @Test
    @DisplayName("An opponent may exile a card when Carrion Rats attacks")
    void opponentMayExileCardWhenRatsAttack() {
        Permanent rats = addCreatureReady(player1, new CarrionRats());
        Card card = new CabalSurgeon();
        harness.setGraveyard(player2, List.of(card));

        attackUnblocked(rats);

        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(card);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(Prevention.preventedFromDealingCombat(gd)).contains(rats.getId());
        resolveCombat();
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("The attack trigger leaves the stack once the graveyard exile is accepted")
    void acceptedExileFinishesTheTriggersResolution() {
        Permanent rats = addCreatureReady(player1, new CarrionRats());
        harness.setGraveyard(player2, List.of(new CabalSurgeon()));

        attackUnblocked(rats);
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("An accepted choice can select one of several graveyard cards")
    void acceptedChoiceSelectsOneOfSeveralGraveyardCards() {
        Permanent rats = addCreatureReady(player1, new CarrionRats());
        Card first = new CabalSurgeon();
        Card second = new CabalSurgeon();
        harness.setGraveyard(player2, List.of(first, second));

        attackUnblocked(rats);

        harness.handleMayAbilityChosen(player2, true);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);

        harness.handleMultipleCardsChosen(player2, List.of(second.getId()));

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(second);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(first);
        assertThat(Prevention.preventedFromDealingCombat(gd)).contains(rats.getId());
    }

    @Test
    @DisplayName("Each player receives the choice in turn order")
    void eachPlayerReceivesChoiceInTurnOrder() {
        Permanent rats = addCreatureReady(player1, new CarrionRats());
        Card ownCard = new CabalSurgeon();
        Card opponentCard = new CabalSurgeon();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of(opponentCard));

        attackUnblocked(rats);

        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(ownCard);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opponentCard);
        assertThat(Prevention.preventedFromDealingCombat(gd)).contains(rats.getId());
    }

    @Test
    @DisplayName("Declining the graveyard exile leaves Carrion Rats able to deal combat damage")
    void decliningExileDoesNotSuppressCombatDamage() {
        Permanent rats = addCreatureReady(player1, new CarrionRats());
        Card card = new CabalSurgeon();
        harness.setGraveyard(player1, List.of(card));

        attackUnblocked(rats);

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(card);
        assertThat(Prevention.preventedFromDealingCombat(gd)).doesNotContain(rats.getId());
        resolveCombat();
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("No player is offered the choice when both graveyards are empty")
    void noChoiceWhenBothGraveyardsAreEmpty() {
        Permanent rats = addCreatureReady(player1, new CarrionRats());

        declareAttackers(player1, List.of(gd.playerBattlefields.get(player1.getId()).indexOf(rats)));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.passBothPriorities();
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("The block trigger also lets a player exile a card")
    void blockingTriggersGraveyardExileChoice() {
        Permanent attacker = addCreatureReady(player1, new CabalSurgeon());
        attacker.setAttacking(true);
        Permanent rats = addCreatureReady(player2, new CarrionRats());
        Card card = new CabalSurgeon();
        harness.setGraveyard(player2, List.of(card));

        prepareDeclareBlockers(player1);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(card);
        assertThat(Prevention.preventedFromDealingCombat(gd)).contains(rats.getId());
    }

    @Test
    @CardUsed({FlaringPain.class})
    @DisplayName("Unpreventable damage does not override assigning no combat damage")
    void unpreventableDamageDoesNotOverrideNoAssignment() {
        harness.castFromHand(player1, new FlaringPain(), "{1}{R}");
        harness.passBothPriorities();
        Permanent rats = addCreatureReady(player1, new CarrionRats());
        Card card = new CabalSurgeon();
        harness.setGraveyard(player2, List.of(card));

        attackUnblocked(rats);
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, true);
        resolveCombat();

        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(card);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Both players may exile a card from the same attack trigger")
    void bothPlayersMayExileFromSameTrigger() {
        Permanent rats = addCreatureReady(player1, new CarrionRats());
        Card ownCard = new CabalSurgeon();
        Card opponentCard = new CabalSurgeon();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of(opponentCard));

        attackUnblocked(rats);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player2, true);
        resolveCombat();

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(ownCard);
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(opponentCard);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Exiling for a block suppresses only the Rats' combat damage")
    void exilingForBlockLeavesAttackerDamageIntact() {
        Permanent attacker = addCreatureReady(player1, new CabalSurgeon());
        attacker.setAttacking(true);
        addCreatureReady(player2, new CarrionRats());
        Card card = new CabalSurgeon();
        harness.setGraveyard(player2, List.of(card));

        prepareDeclareBlockers(player1);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        resolveCombat();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(attacker);
        harness.assertInGraveyard(player2, "Carrion Rats");
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(card);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Declining the block trigger allows both creatures to deal damage")
    void decliningForBlockAllowsBothCreaturesToDealDamage() {
        Permanent attacker = addCreatureReady(player1, new CabalSurgeon());
        attacker.setAttacking(true);
        addCreatureReady(player2, new CarrionRats());
        harness.setGraveyard(player2, List.of(new CabalSurgeon()));

        prepareDeclareBlockers(player1);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);
        resolveCombat();

        harness.assertInGraveyard(player1, "Cabal Surgeon");
        harness.assertInGraveyard(player2, "Carrion Rats");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        harness.assertLife(player2, 20);
    }

    private void attackUnblocked(Permanent rats) {
        declareAttackers(player1, List.of(gd.playerBattlefields.get(player1.getId()).indexOf(rats)));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }
}
