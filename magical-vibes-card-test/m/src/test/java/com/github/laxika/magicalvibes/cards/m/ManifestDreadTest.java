package com.github.laxika.magicalvibes.cards.m;

import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.w.WormsOfTheEarth;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import java.util.ArrayList;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.model.event.GameEventEnvelope;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.b.BashfulBeastie;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ManifestDread.class, Forest.class, BashfulBeastie.class, GrafdiggersCage.class, WormsOfTheEarth.class})
class ManifestDreadTest extends BaseCardTest {

    @Test
    void manifestsOneOfTopTwoAndPutsTheOtherIntoGraveyard() {
        Card manifestedCard = new BashfulBeastie();
        Card graveyardCard = new Forest();
        harness.setHand(player1, List.of(new ManifestDread()));
        harness.setLibrary(player1, List.of(manifestedCard, graveyardCard));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castAndResolveSorcery(player1, 0, 0);

        PendingInteraction.LibraryRevealChoice choice = gd.interaction
                .activeInteraction(PendingInteraction.LibraryRevealChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.allCards()).containsExactly(manifestedCard, graveyardCard);

        harness.handleMultipleCardsChosen(player1, List.of(manifestedCard.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.isManifested()
                        && permanent.getCard().getId().equals(manifestedCard.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(graveyardCard);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    void canManifestTheSecondCardEvenWhenItIsALand() {
        Card firstCard = new BashfulBeastie();
        Card secondCard = new Forest();
        Card untouchedCard = new ManifestDread();
        harness.setHand(player1, List.of(new ManifestDread()));
        harness.setLibrary(player1, List.of(firstCard, secondCard, untouchedCard));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(secondCard.getId()));

        Permanent manifested = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(manifested.getCard()).isSameAs(secondCard);
        assertThat(manifested.isFaceDown()).isTrue();
        assertThat(manifested.isManifested()).isTrue();
        assertThat(gqs.getEffectivePower(gd, manifested)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, manifested)).isEqualTo(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(firstCard).doesNotContain(secondCard);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(untouchedCard);
        assertThatThrownBy(() -> harness.turnFaceUp(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(manifested.isFaceDown()).isTrue();
    }

    @Test
    @DisplayName("Manifests the only card without putting it into the graveyard")
    void manifestsTheOnlyCardWithoutPuttingItIntoTheGraveyard() {
        Card onlyCard = new BashfulBeastie();
        harness.setHand(player1, List.of(new ManifestDread()));
        harness.setLibrary(player1, List.of(onlyCard));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId()).getFirst().getCard()).isSameAs(onlyCard);
        assertThat(gd.playerBattlefields.get(player1.getId()).getFirst().isManifested()).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(onlyCard);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void emptyLibraryDoesNothingAndDoesNotRequireAChoice() {
        harness.setHand(player1, List.of(new ManifestDread()));
        harness.setLibrary(player1, List.of());
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Manifest Dread");
    }

    @Test
    void creatureCanTurnFaceUpForItsManaCostWithoutUsingTheStack() {
        Card creature = new BashfulBeastie();
        harness.setHand(player1, List.of(new ManifestDread()));
        harness.setLibrary(player1, List.of(creature, new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));

        Permanent manifested = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(gqs.getEffectivePower(gd, manifested)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, manifested)).isEqualTo(2);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        assertThatThrownBy(() -> harness.turnFaceUp(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(manifested.isFaceDown()).isTrue();

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.turnFaceUp(player1, 0);

        assertThat(manifested.isFaceDown()).isFalse();
        assertThat(manifested.isManifested()).isFalse();
        assertThat(manifested.getCard()).isSameAs(creature);
        assertThat(gqs.getEffectivePower(gd, manifested)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, manifested)).isEqualTo(4);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Both cards are still in the library while one is chosen, and the log never names the manifested one")
    void cardsStayInTheLibraryUntilOneIsManifested() {
        Card manifestedCard = new BashfulBeastie();
        Card graveyardCard = new Forest();
        Card untouchedCard = new ManifestDread();
        castWithLibrary(manifestedCard, graveyardCard, untouchedCard);

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(manifestedCard, graveyardCard, untouchedCard);
        harness.handleMultipleCardsChosen(player1, List.of(manifestedCard.getId()));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(untouchedCard);
        assertThat(gd.gameLog).noneMatch(entry -> entry.plainText().contains("Bashful Beastie"))
                .anyMatch(entry -> entry.plainText().contains("Forest"));
    }

    @Test
    @DisplayName("The only card of a library is manifested unasked and shown to its player alone")
    void onlyCardIsShownToItsPlayer() throws Exception {
        Card onlyCard = new BashfulBeastie();
        List<GameEventEnvelope> looks = new ArrayList<>();

        try (AutoCloseable ignored = harness.subscribeToGameEvents(batch -> batch.events().stream()
                .filter(event -> event.fact() instanceof GameEventFact.PrivateReveal)
                .forEach(looks::add))) {
            castWithLibrary(onlyCard);
        }

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement()
                .satisfies(permanent -> assertThat(permanent.isManifested()).isTrue());
        assertThat(looks).singleElement().satisfies(look -> {
            assertThat(((GameEventFact.PrivateReveal) look.fact()).cards())
                    .extracting(GameEventFact.CardSnapshot::cardId).containsExactly(onlyCard.getId());
            assertThat(look.audience().playerIds()).containsExactly(player1.getId());
        });
        assertThat(gd.gameLog).noneMatch(entry -> entry.plainText().contains("Bashful Beastie"));
    }

    @Test
    @DisplayName("With Grafdigger's Cage neither card can be manifested, so both are put into the graveyard unasked")
    void bothGoToTheGraveyardWhenNeitherCanBeManifested() {
        harness.addToBattlefield(player2, new GrafdiggersCage());
        Card first = new BashfulBeastie();
        Card second = new Forest();
        Card untouchedCard = new ManifestDread();

        castWithLibrary(first, second, untouchedCard);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(first, second);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(untouchedCard);
    }

    @Test
    @DisplayName("Worms of the Earth doesn't stop a land card from being manifested, as it enters as a creature")
    void landIsManifestedWhileLandsCannotEnter() {
        harness.addToBattlefield(player2, new WormsOfTheEarth());
        Card land = new Forest();
        Card other = new BashfulBeastie();
        castWithLibrary(land, other);

        harness.handleMultipleCardsChosen(player1, List.of(land.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement().satisfies(permanent -> {
            assertThat(permanent.getCard()).isSameAs(land);
            assertThat(permanent.isManifested()).isTrue();
        });
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(other).doesNotContain(land);
    }

    private void castWithLibrary(Card... library) {
        harness.setHand(player1, List.of(new ManifestDread()));
        harness.setLibrary(player1, List.of(library));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castAndResolveSorcery(player1, 0, 0);
    }
}
