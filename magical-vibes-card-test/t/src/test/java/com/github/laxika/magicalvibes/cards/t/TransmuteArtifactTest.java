package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.m.Millstone;
import com.github.laxika.magicalvibes.cards.m.MyrBattlesphere;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TransmuteArtifact.class, Millstone.class, Ornithopter.class,
        Triskelion.class, GrafdiggersCage.class, MyrBattlesphere.class})
class TransmuteArtifactTest extends BaseCardTest {

    @Test
    @DisplayName("An artifact with lower mana value than the sacrificed one is put onto the battlefield")
    void putsArtifactWithLowerManaValueOntoBattlefield() {
        harness.addToBattlefield(player1, new Millstone());
        harness.setLibrary(player1, List.of(new Ornithopter()));
        castTransmuteArtifact();

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Millstone");
        harness.assertOnBattlefield(player1, "Ornithopter");
    }

    @Test
    @DisplayName("Paying the difference puts a more expensive artifact onto the battlefield")
    void paysDifferenceToPutMoreExpensiveArtifactOntoBattlefield() {
        harness.addToBattlefield(player1, new Ornithopter());
        harness.setLibrary(player1, List.of(new Millstone()));
        castTransmuteArtifact();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Ornithopter");
        harness.assertOnBattlefield(player1, "Millstone");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The library is shuffled only once the found artifact has left it")
    void shufflesAfterTheArtifactIsPut() {
        harness.addToBattlefield(player1, new Ornithopter());
        harness.setLibrary(player1, List.of(new Millstone(), new Ornithopter()));
        castTransmuteArtifact();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        assertThat(gameLogContains("shuffles their library.")).isFalse();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Millstone");
        assertThat(gameLogContains("shuffles their library.")).isTrue();
    }

    @Test
    @DisplayName("Declining to pay the difference puts the more expensive artifact into its owner's graveyard")
    void decliningThePaymentPutsTheArtifactIntoItsOwnersGraveyard() {
        harness.addToBattlefield(player1, new Ornithopter());
        harness.setLibrary(player1, List.of(new Millstone()));
        castTransmuteArtifact();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Millstone");
        harness.assertNotOnBattlefield(player1, "Millstone");
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    @DisplayName("With no mana source and an empty pool the difference can't be paid: nothing is asked and the more expensive artifact goes to its owner's graveyard")
    void declinesDifferencePaymentAndPutsMoreExpensiveArtifactIntoOwnersGraveyard() {
        harness.addToBattlefield(player1, new Ornithopter());
        harness.setLibrary(player1, List.of(new Millstone()));
        castTransmuteArtifact();

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        harness.assertInGraveyard(player1, "Ornithopter");
        harness.assertInGraveyard(player1, "Millstone");
        harness.assertNotOnBattlefield(player1, "Millstone");
    }

    @Test
    @DisplayName("An artifact with equal mana value needs no payment")
    void equalManaValueNeedsNoPayment() {
        harness.addToBattlefield(player1, new Millstone());
        harness.setLibrary(player1, List.of(new Millstone()));
        castTransmuteArtifact();

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Millstone");
        harness.assertOnBattlefield(player1, "Millstone");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("With no artifact to sacrifice nothing is searched for")
    void noArtifactToSacrificeDoesNotSearch() {
        Millstone libraryCard = new Millstone();
        harness.setLibrary(player1, List.of(libraryCard));
        castTransmuteArtifact();

        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
        harness.assertNotOnBattlefield(player1, "Millstone");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("May fail to find an artifact after sacrificing")
    void mayFailToFindAfterSacrificing() {
        harness.addToBattlefield(player1, new Ornithopter());
        Millstone libraryCard = new Millstone();
        harness.setLibrary(player1, List.of(libraryCard));
        castTransmuteArtifact();

        harness.passBothPriorities();
        harness.handleCardChosen(player1, -1);

        harness.assertInGraveyard(player1, "Ornithopter");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
        harness.assertNotOnBattlefield(player1, "Millstone");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An empty library still sacrifices the artifact")
    void emptyLibraryStillSacrificesArtifact() {
        harness.addToBattlefield(player1, new Ornithopter());
        harness.setLibrary(player1, List.of());
        castTransmuteArtifact();

        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Ornithopter");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The found artifact stays in the library until the payment is decided")
    void selectedArtifactStaysInLibraryUntilPaymentIsDecided() {
        giveManaSource(player1);
        harness.addToBattlefield(player1, new Ornithopter());
        Millstone libraryCard = new Millstone();
        harness.setLibrary(player1, List.of(libraryCard));
        castTransmuteArtifact();

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.assertNotInHand(player1, "Millstone");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
    }

    @Test
    @DisplayName("Grafdigger's Cage doesn't stop finding the creature; with no way to pay nothing is asked and it goes to the graveyard")
    void cageDoesNotPreventFindingCreatureAndDecliningPayment() {
        harness.addToBattlefield(player2, new GrafdiggersCage());
        harness.addToBattlefield(player1, new Ornithopter());
        harness.setLibrary(player1, List.of(new Triskelion()));
        castTransmuteArtifact();

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        harness.handleCardChosen(player1, 0);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        harness.assertInGraveyard(player1, "Triskelion");
        harness.assertNotOnBattlefield(player1, "Triskelion");
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A paid-for artifact creature's enters ability triggers")
    void paidArtifactCreatureTriggersItsEntersAbility() {
        harness.addToBattlefield(player1, new Ornithopter());
        harness.setLibrary(player1, List.of(new MyrBattlesphere()));
        castTransmuteArtifact();
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Myr Battlesphere");
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(4);
    }

    @Test
    @DisplayName("The chosen artifact's mana value, as it last existed, is what the found card is compared to")
    void comparesWithTheChosenSacrificedArtifact() {
        harness.addToBattlefield(player1, new Ornithopter());
        harness.addToBattlefield(player1, new Millstone());
        Permanent millstone = findPermanent(player1, "Millstone");
        harness.setLibrary(player1, List.of(new Millstone()));
        castTransmuteArtifact();

        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(millstone.getId()));
        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Ornithopter");
        harness.assertInGraveyard(player1, "Millstone");
        harness.assertOnBattlefield(player1, "Millstone");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    private void castTransmuteArtifact() {
        harness.castFromHand(player1, new TransmuteArtifact(), "{U}{U}");
    }

}
