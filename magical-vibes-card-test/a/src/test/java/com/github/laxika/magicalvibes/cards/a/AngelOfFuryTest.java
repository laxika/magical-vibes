package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.LeylineOfTheVoid;
import com.github.laxika.magicalvibes.cards.p.PsychogenicProbe;
import com.github.laxika.magicalvibes.cards.s.Snakeform;
import com.github.laxika.magicalvibes.cards.y.YixlidJailer;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AngelOfFury.class, LeylineOfTheVoid.class, PsychogenicProbe.class, Snakeform.class, YixlidJailer.class})
class AngelOfFuryTest extends BaseCardTest {

    @Test
    @DisplayName("When Angel of Fury dies and the may ability is accepted, it is shuffled into its owner's library")
    void diesAndAcceptShufflesIntoLibrary() {
        harness.setLibrary(player2, new ArrayList<>());
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new AngelOfFury());
        var angelId = angel.getCard().getId();
        // Mark lethal damage (3/5) and let state-based actions destroy it.
        angel.setMarkedDamage(5);

        harness.runStateBasedActions();

        // It actually enters the graveyard; the death trigger waits on the stack.
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .anyMatch(c -> c.getId().equals(angelId));
        assertThat(gd.stack).isNotEmpty();

        // Resolve the MayEffect from the stack → may prompt for the owner.
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());

        // Accept — the source is shuffled from the graveyard into its owner's library.
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerGraveyards.get(player2.getId()))
                .noneMatch(c -> c.getId().equals(angelId));
        assertThat(gd.playerDecks.get(player2.getId()))
                .anyMatch(c -> c.getId().equals(angelId));
    }

    @Test
    @DisplayName("When Angel of Fury dies and the may ability is declined, it stays in its owner's graveyard")
    void diesAndDeclineStaysInGraveyard() {
        harness.setLibrary(player2, new ArrayList<>());
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new AngelOfFury());
        var angelId = angel.getCard().getId();
        angel.setMarkedDamage(5);

        harness.runStateBasedActions();
        assertThat(gd.stack).isNotEmpty();

        harness.passBothPriorities();

        // Decline the may ability — the card remains in the graveyard.
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerGraveyards.get(player2.getId()))
                .anyMatch(c -> c.getId().equals(angelId));
        assertThat(gd.playerDecks.get(player2.getId()))
                .noneMatch(c -> c.getId().equals(angelId));
    }

    @Test
    @DisplayName("When a player controls an opponent-owned Angel of Fury, its accepted trigger uses the owner's library")
    void diesAndAcceptShufflesIntoOwnersLibrary() {
        harness.setLibrary(player1, new ArrayList<>());
        harness.setLibrary(player2, new ArrayList<>());

        AngelOfFury card = new AngelOfFury();
        card.setOwnerId(player1.getId());
        Permanent angel = harness.addToBattlefieldAndReturn(player2, card);
        var angelId = card.getId();
        angel.setMarkedDamage(5);

        harness.runStateBasedActions();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(angelId));
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .noneMatch(c -> c.getId().equals(angelId));

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(c -> c.getId().equals(angelId));
        assertThat(gd.playerDecks.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(angelId));
        assertThat(gd.playerDecks.get(player2.getId()))
                .noneMatch(c -> c.getId().equals(angelId));
    }

    @Test
    @DisplayName("An accepted death trigger cannot retrieve Angel of Fury after it leaves the graveyard")
    void acceptedTriggerDoesNothingAfterAngelLeavesGraveyard() {
        harness.setLibrary(player2, new ArrayList<>());
        AngelOfFury card = new AngelOfFury();
        Permanent angel = harness.addToBattlefieldAndReturn(player2, card);
        angel.setMarkedDamage(5);

        harness.runStateBasedActions();
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(card);
        assertThat(gd.stack).hasSize(1);

        harness.setGraveyard(player2, java.util.List.of());
        harness.setExile(player2, java.util.List.of(card));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerGraveyards.get(player2.getId())).doesNotContain(card);
        assertThat(gd.playerDecks.get(player2.getId())).doesNotContain(card);
        assertThat(gd.exiledCards).anyMatch(entry -> entry.card().getId().equals(card.getId()));
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An accepted death trigger does not shuffle in an Angel of Fury that left the graveyard and returned")
    void acceptedTriggerIgnoresAngelThatReturnedToGraveyard() {
        harness.setLibrary(player2, List.of());
        AngelOfFury card = new AngelOfFury();
        harness.addToBattlefieldAndReturn(player2, card).setMarkedDamage(5);
        harness.runStateBasedActions();
        assertThat(gd.stack).hasSize(1);

        // Model the card leaving the graveyard and being put there again while the ability is pending.
        gd.markGraveyardExit(card.getId());
        gd.markGraveyardEntry(card);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(card);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Accepting still shuffles the owner's library when Angel of Fury was exiled before resolution")
    void acceptingAfterAngelWasExiledStillShufflesOwnersLibrary() {
        harness.setLibrary(player2, List.of());
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new PsychogenicProbe());
        AngelOfFury card = new AngelOfFury();
        harness.addToBattlefieldAndReturn(player2, card).setMarkedDamage(5);
        harness.runStateBasedActions();

        harness.setGraveyard(player2, List.of());
        harness.setExile(player2, List.of(card));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(card);
    }

    @Test
    @DisplayName("Declining does not shuffle the owner's library")
    void decliningDoesNotShuffleLibrary() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new PsychogenicProbe());
        harness.addToBattlefieldAndReturn(player2, new AngelOfFury()).setMarkedDamage(5);
        harness.runStateBasedActions();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.stack).isEmpty();
        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player2, "Angel of Fury");
    }

    @Test
    @DisplayName("Angel of Fury that lost its abilities before dying does not trigger")
    void doesNotTriggerAfterLosingAbilities() {
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new AngelOfFury());
        harness.setHand(player1, List.of(new Snakeform()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castAndResolveInstant(player1, 0, angel.getId());
        angel.setMarkedDamage(1);

        harness.runStateBasedActions();

        harness.assertInGraveyard(player2, "Angel of Fury");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The death trigger still works when cards in graveyards lose all abilities")
    void triggersWhenGraveyardCardsLoseAbilities() {
        harness.setLibrary(player2, List.of());
        harness.addToBattlefield(player1, new YixlidJailer());
        AngelOfFury card = new AngelOfFury();
        harness.addToBattlefieldAndReturn(player2, card).setMarkedDamage(5);

        harness.runStateBasedActions();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        harness.assertNotInGraveyard(player2, "Angel of Fury");
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(card);
    }

    @Test
    @DisplayName("Angel of Fury does not trigger when it is exiled instead of dying")
    void doesNotTriggerWhenExiledInsteadOfDying() {
        harness.addToBattlefield(player1, new LeylineOfTheVoid());
        AngelOfFury card = new AngelOfFury();
        harness.addToBattlefieldAndReturn(player2, card).setMarkedDamage(5);

        harness.runStateBasedActions();

        harness.assertNotOnBattlefield(player2, "Angel of Fury");
        harness.assertNotInGraveyard(player2, "Angel of Fury");
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(card);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }
}
