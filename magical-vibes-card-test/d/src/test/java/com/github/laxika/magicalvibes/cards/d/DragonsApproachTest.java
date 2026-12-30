package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.l.LoreholdExcavation;
import com.github.laxika.magicalvibes.cards.t.TheWarDoctor;
import com.github.laxika.magicalvibes.cards.t.Twincast;
import com.github.laxika.magicalvibes.cards.v.VelomachusLorehold;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DragonsApproach.class, VelomachusLorehold.class, LoreholdExcavation.class})
class DragonsApproachTest extends BaseCardTest {

    @Test
    @DisplayName("Deals damage to each opponent and can exile four same-name cards to search for a Dragon")
    void dealsDamageAndExilesCardsToSearch() {
        Card approach = new DragonsApproach();
        List<Card> graveyardApproaches = List.of(
                new DragonsApproach(), new DragonsApproach(), new DragonsApproach(), new DragonsApproach());
        Card dragon = new VelomachusLorehold();
        Card nonDragon = new LoreholdExcavation();
        harness.setLife(player2, 20);
        harness.setGraveyard(player1, graveyardApproaches);
        harness.setLibrary(player1, List.of(dragon, nonDragon));
        harness.setHand(player1, List.of(approach));
        addMana();

        harness.castAndResolveSorcery(player1, 0, 0);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);

        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .extracting(Card::getId)
                .containsExactly(dragon.getId());

        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(dragon.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(approach.getId())
                        || graveyardApproaches.stream().anyMatch(other -> other.getId().equals(card.getId())));
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getId)
                .containsExactlyInAnyOrder(
                        approach.getId(),
                        graveyardApproaches.get(0).getId(),
                        graveyardApproaches.get(1).getId(),
                        graveyardApproaches.get(2).getId(),
                        graveyardApproaches.get(3).getId());
    }

    @Test
    @DisplayName("Declining the optional exile leaves the spell and graveyard cards in place")
    void mayBeDeclined() {
        Card approach = new DragonsApproach();
        List<Card> graveyardApproaches = List.of(
                new DragonsApproach(), new DragonsApproach(), new DragonsApproach(), new DragonsApproach());
        harness.setGraveyard(player1, graveyardApproaches);
        harness.setHand(player1, List.of(approach));
        addMana();

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getId)
                .containsExactlyInAnyOrder(approach.getId(),
                        graveyardApproaches.get(0).getId(), graveyardApproaches.get(1).getId(),
                        graveyardApproaches.get(2).getId(), graveyardApproaches.get(3).getId());
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("With fewer than four same-name cards in the graveyard nothing is offered")
    void withoutFourCardsNothingIsOffered() {
        Card approach = new DragonsApproach();
        harness.setGraveyard(player1, List.of(new DragonsApproach(), new DragonsApproach(), new DragonsApproach()));
        harness.setLibrary(player1, List.of(new VelomachusLorehold()));
        harness.setHand(player1, List.of(approach));
        addMana();

        harness.castAndResolveSorcery(player1, 0, 0);

        harness.assertLife(player2, 17);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(4).contains(approach);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @CardUsed(Twincast.class)
    @DisplayName("A copy can be exiled along with four cards, and then ceases to exist")
    void copyIsExiledWithFourCards() {
        Card approach = new DragonsApproach();
        Card dragon = new VelomachusLorehold();
        harness.setGraveyard(player1, List.of(
                new DragonsApproach(), new DragonsApproach(), new DragonsApproach(), new DragonsApproach()));
        harness.setLibrary(player1, List.of(dragon));
        harness.setHand(player1, List.of(approach, new Twincast()));
        addMana();
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, 0);
        harness.castAndResolveInstant(player1, 0, approach.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Velomachus Lorehold");
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(4).doesNotContain(approach);
        assertThat(gd.stack).extracting(entry -> entry.getCard().getId()).containsExactly(approach.getId());
    }

    @Test
    @CardUsed(TheWarDoctor.class)
    @DisplayName("The spell and the four cards the player picks are exiled in one event")
    void exilesFiveCardsInOneEvent() {
        Permanent doctor = harness.addToBattlefieldAndReturn(player1, new TheWarDoctor());
        harness.setGraveyard(player1, List.of(new DragonsApproach(), new DragonsApproach(), new DragonsApproach(),
                new DragonsApproach(), new DragonsApproach()));
        harness.setLibrary(player1, List.of(new LoreholdExcavation()));
        harness.setHand(player1, List.of(new DragonsApproach()));
        addMana();

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, gd.playerGraveyards.get(player1.getId()).subList(0, 4).stream()
                .map(Card::getId).toList());
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(5);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(doctor.getCounterCount(CounterType.TIME)).isEqualTo(1);
    }

    @Test
    @DisplayName("The resolving spell is in exile before the library is searched")
    void exilesTheResolvingSpellBeforeSearching() {
        Card approach = new DragonsApproach();
        List<Card> graveyardApproaches = List.of(
                new DragonsApproach(), new DragonsApproach(), new DragonsApproach(), new DragonsApproach());
        harness.setGraveyard(player1, graveyardApproaches);
        harness.setLibrary(player1, List.of(new VelomachusLorehold()));
        harness.setHand(player1, List.of(approach));
        addMana();

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(Card::getId).contains(approach.getId());
    }

    @Test
    @DisplayName("With more than four copies the player picks four of their own, and the search can fail to find")
    void exilesOnlyFourChosenCopiesAndCanFailToFind() {
        Card approach = new DragonsApproach();
        Card spare = new DragonsApproach();
        Card unrelated = new LoreholdExcavation();
        List<Card> chosen = List.of(
                new DragonsApproach(), new DragonsApproach(), new DragonsApproach(), new DragonsApproach());
        harness.setGraveyard(player1, List.of(chosen.get(0), chosen.get(1), chosen.get(2), chosen.get(3), spare, unrelated));
        Card opposingCopy = new DragonsApproach();
        harness.setGraveyard(player2, List.of(opposingCopy));
        Card dragon = new VelomachusLorehold();
        harness.setLibrary(player1, List.of(dragon));
        harness.setHand(player1, List.of(approach));
        addMana();

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 17);
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.CardPick.class).cards())
                .hasSize(5).doesNotContain(unrelated, opposingCopy);
        harness.handleMultipleCardsChosen(player1, chosen.stream().map(Card::getId).toList());
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId)
                .containsExactlyInAnyOrder(spare.getId(), unrelated.getId());
        assertThat(gd.playerGraveyards.get(player2.getId())).extracting(Card::getId)
                .containsExactly(opposingCopy.getId());
        assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getId)
                .containsExactlyInAnyOrder(approach.getId(), chosen.get(0).getId(), chosen.get(1).getId(), chosen.get(2).getId(), chosen.get(3).getId());
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId).containsExactly(dragon.getId());
        harness.assertNotOnBattlefield(player1, "Velomachus Lorehold");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("All five cards are exiled even when the library has no Dragon")
    void stillExilesFiveCardsWhenLibraryHasNoDragon() {
        Card approach = new DragonsApproach();
        List<Card> chosen = List.of(
                new DragonsApproach(), new DragonsApproach(), new DragonsApproach(), new DragonsApproach());
        Card nonDragon = new LoreholdExcavation();
        harness.setGraveyard(player1, chosen);
        harness.setLibrary(player1, List.of(nonDragon));
        harness.setHand(player1, List.of(approach));
        addMana();

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getId)
                .containsExactlyInAnyOrder(approach.getId(), chosen.get(0).getId(), chosen.get(1).getId(), chosen.get(2).getId(), chosen.get(3).getId());
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId).containsExactly(nonDragon.getId());
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }
}
