package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BaskingRootwalla;
import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.e.EverybodyLives;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.l.LibraryOfLeng;
import com.github.laxika.magicalvibes.cards.u.UndergroundRiver;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AetherRift.class, GrizzlyBears.class, LlanowarElves.class, UndergroundRiver.class,
        LibraryOfLeng.class, EverybodyLives.class, Disenchant.class, BaskingRootwalla.class})
class AetherRiftTest extends BaseCardTest {

    @Test
    @DisplayName("A creature discarded at upkeep returns unless a player pays 5 life")
    void creatureReturnsWhenNobodyPays() {
        harness.addToBattlefield(player1, new AetherRift());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, false);

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A player paying 5 life prevents the discarded creature from returning")
    void paymentPreventsReturn() {
        harness.addToBattlefield(player1, new AetherRift());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, true);

        harness.assertLife(player2, 15);
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A noncreature discarded at upkeep is not returned or offered a payment")
    void noncreatureIsNotReturned() {
        harness.addToBattlefield(player1, new AetherRift());
        harness.setHand(player1, List.of(new UndergroundRiver()));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Underground River");
    }

    @Test
    @DisplayName("An empty hand produces no discard or payment choice")
    void emptyHandDoesNothing() {
        harness.addToBattlefield(player1, new AetherRift());
        harness.setHand(player1, List.of());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A player unable to pay is skipped and the next player can pay")
    void unablePlayerIsSkipped() {
        harness.addToBattlefield(player1, new AetherRift());
        harness.setHand(player1, List.of(new LlanowarElves()));
        harness.setLife(player1, 4);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, true);

        harness.assertLife(player2, 15);
        harness.assertInGraveyard(player1, "Llanowar Elves");
    }

    @Test
    @DisplayName("The controller may pay, and the other player is still given the option (its ruling, CR 101.4)")
    void controllerPaysAndTheOtherPlayerIsStillAsked() {
        harness.addToBattlefield(player1, new AetherRift());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, false);

        harness.assertLife(player1, 15);
        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The creature returns without a payment choice when no player has 5 life to pay")
    void creatureReturnsImmediatelyWhenNeitherPlayerCanPay() {
        harness.addToBattlefield(player1, new AetherRift());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setLife(player1, 4);
        harness.setLife(player2, 4);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotInHand(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
        harness.assertLife(player1, 4);
        harness.assertLife(player2, 4);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The ability doesn't trigger during an opponent's upkeep")
    void doesNotTriggerDuringOpponentsUpkeep() {
        harness.addToBattlefield(player1, new AetherRift());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Declining Library of Leng's replacement puts the creature into the graveyard, from which it returns")
    void decliningLibraryOfLengReplacementAllowsCreatureToReturn() {
        harness.addToBattlefield(player1, new AetherRift());
        harness.addToBattlefield(player1, new LibraryOfLeng());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setLife(player2, 4);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
        harness.assertLife(player1, 20);
        assertThat(gd.playerDecks.get(player1.getId()))
                .noneMatch(card -> card instanceof GrizzlyBears);
    }

    @Test
    @DisplayName("A creature card discarded unrevealed onto the library by Library of Leng isn't a creature card discarded this way: no payment is offered")
    void acceptingLibraryOfLengReplacementOffersNoPayment() {
        harness.addToBattlefield(player1, new AetherRift());
        harness.addToBattlefield(player1, new LibraryOfLeng());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        // The card went to a hidden zone without being revealed, so its characteristics are undefined (CR 701.9c).
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isInstanceOf(GrizzlyBears.class);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Only one card is discarded from a larger hand, and only that creature returns")
    void discardsOnlyOneCard() {
        harness.addToBattlefield(player1, new AetherRift());
        harness.setHand(player1, List.of(new GrizzlyBears(), new LlanowarElves()));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
        Card discarded = gd.playerGraveyards.get(player1.getId()).getFirst();
        Card kept = gd.playerHands.get(player1.getId()).getFirst();
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, false);

        harness.assertOnBattlefield(player1, discarded.getName());
        harness.assertNotOnBattlefield(player1, kept.getName());
        harness.assertInHand(player1, kept.getName());
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The ability still discards and returns the creature after Aether Rift is destroyed in response")
    @CardUsed({Disenchant.class})
    void resolvesAfterSourceIsDestroyed() {
        Permanent rift = harness.addToBattlefieldAndReturn(player1, new AetherRift());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of(new Disenchant()));

        advanceToUpkeep(player1);
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castInstant(player2, 0, rift.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Aether Rift");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, false);

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Aether Rift");
    }

    @Test
    @DisplayName("A creature card discarded into exile by madness offers the payment but isn't returned from exile")
    @CardUsed({BaskingRootwalla.class})
    void madnessCreatureIsNotReturnedFromExile() {
        Card rootwalla = new BaskingRootwalla();
        harness.addToBattlefield(player1, new AetherRift());
        harness.setHand(player1, List.of(rootwalla));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, false);

        harness.assertNotOnBattlefield(player1, "Basking Rootwalla");
        harness.assertNotInGraveyard(player1, "Basking Rootwalla");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(rootwalla);
    }

    @Test
    @DisplayName("Players who can't lose life can't pay 5 life, so the creature returns without a choice")
    void playersWhoCannotLoseLifeCannotPreventReturnByPayingLife() {
        harness.addToBattlefield(player1, new AetherRift());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of(new EverybodyLives()));

        advanceToUpkeep(player1);
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castInstant(player2, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Every player is asked in turn order, the next one even after another paid (its ruling, CR 101.4)")
    void everyPlayerIsAskedEvenAfterOnePaid() {
        Player player3 = harness.addOpponent("Charlie");
        harness.addToBattlefield(player1, new AetherRift());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player3.getId());
        harness.handleMayAbilityChosen(player3, false);

        harness.assertLife(player2, 15);
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }
}
