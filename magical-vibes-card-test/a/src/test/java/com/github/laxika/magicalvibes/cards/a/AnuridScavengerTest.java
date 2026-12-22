package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DarkBanishing;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.s.ScatheZombies;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AnuridScavenger.class, DarkBanishing.class, GrizzlyBears.class, HillGiant.class, ScatheZombies.class})
class AnuridScavengerTest extends BaseCardTest {

    @Test
    @DisplayName("Putting a card from its controller's graveyard on the library bottom keeps it")
    void putsOwnGraveyardCardOnLibraryBottom() {
        Permanent scavenger = addCreatureReady(player1, new AnuridScavenger());
        Card graveyardCard = new GrizzlyBears();
        Card opponentGraveyardCard = new HillGiant();
        Card libraryCard = new HillGiant();
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.setGraveyard(player2, List.of(opponentGraveyardCard));
        harness.setLibrary(player1, new ArrayList<>(List.of(libraryCard)));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.GraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.GraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIndices()).containsExactly(0);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(scavenger);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opponentGraveyardCard);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard, graveyardCard);
    }

    @Test
    @DisplayName("The upkeep payment can use a noncreature card chosen from multiple cards")
    void canChooseNoncreatureCardForPayment() {
        Permanent scavenger = addCreatureReady(player1, new AnuridScavenger());
        Card creatureCard = new GrizzlyBears();
        Card instantCard = new DarkBanishing();
        Card libraryCard = new HillGiant();
        harness.setGraveyard(player1, List.of(creatureCard, instantCard));
        harness.setLibrary(player1, new ArrayList<>(List.of(libraryCard)));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.GraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.GraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIndices()).containsExactly(0, 1);
        harness.handleGraveyardCardChosen(player1, 1);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(scavenger);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(creatureCard);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard, instantCard);
    }

    @Test
    @DisplayName("Anurid Scavenger does not require payment during its opponent's upkeep")
    void doesNotTriggerDuringOpponentsUpkeep() {
        Permanent scavenger = addCreatureReady(player1, new AnuridScavenger());

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(scavenger);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Declining the payment sacrifices Anurid Scavenger")
    void decliningPaymentSacrificesIt() {
        Permanent scavenger = addCreatureReady(player1, new AnuridScavenger());
        Card graveyardCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(graveyardCard));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(scavenger);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(graveyardCard, scavenger.getCard());
    }

    @Test
    @DisplayName("An empty graveyard causes Anurid Scavenger to be sacrificed")
    void emptyGraveyardSacrificesIt() {
        Permanent scavenger = addCreatureReady(player1, new AnuridScavenger());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(scavenger);
    }

    @Test
    @DisplayName("Cards in an opponent's graveyard can't pay for Anurid Scavenger")
    void opponentsGraveyardCannotPay() {
        Permanent scavenger = addCreatureReady(player1, new AnuridScavenger());
        Card opponentGraveyardCard = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(opponentGraveyardCard));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(scavenger);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opponentGraveyardCard);
    }

    @Test
    @DisplayName("An Anurid Scavenger sacrificed to its own trigger can pay for a second one")
    void sacrificedScavengerPaysForSecondScavenger() {
        addCreatureReady(player1, new AnuridScavenger());
        addCreatureReady(player1, new AnuridScavenger());
        Card libraryCard = new HillGiant();
        harness.setLibrary(player1, List.of(libraryCard));

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Anurid Scavenger")).isEqualTo(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
        Card sacrificed = gd.playerGraveyards.get(player1.getId()).getFirst();

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(countPermanents(player1, "Anurid Scavenger")).isEqualTo(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard, sacrificed);
    }

    @Test
    @DisplayName("Protection from black prevents black spells from targeting it")
    void protectionFromBlackPreventsTargeting() {
        Permanent scavenger = harness.addToBattlefieldAndReturn(player2, new AnuridScavenger());

        harness.setHand(player1, List.of(new DarkBanishing()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, scavenger.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Protection from black prevents black creatures from blocking it")
    void protectionFromBlackPreventsBlocking() {
        Permanent scavenger = addCreatureReady(player1, new AnuridScavenger());
        Permanent zombies = addCreatureReady(player2, new ScatheZombies());

        declareAttackersAndPrepareBlockers(player1, List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(zombies),
                gd.playerBattlefields.get(player1.getId()).indexOf(scavenger)))))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Protection from black prevents combat damage from black creatures")
    void protectionFromBlackPreventsCombatDamage() {
        Permanent scavenger = addCreatureReady(player1, new AnuridScavenger());
        Permanent zombies = addCreatureReady(player2, new ScatheZombies());

        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player1.getId()).indexOf(scavenger),
                gd.playerBattlefields.get(player2.getId()).indexOf(zombies))));
        harness.passBothPriorities();

        assertThat(scavenger.getMarkedDamage()).isZero();
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(zombies);
    }
}
