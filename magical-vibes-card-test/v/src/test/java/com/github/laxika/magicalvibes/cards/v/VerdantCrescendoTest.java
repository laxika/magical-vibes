package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.cards.a.AvenMindcensor;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeoninArbiter;
import com.github.laxika.magicalvibes.cards.n.NissaNaturesArtisan;
import com.github.laxika.magicalvibes.cards.o.ObNixilisUnshackled;
import com.github.laxika.magicalvibes.cards.p.PsychogenicProbe;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({VerdantCrescendo.class, Forest.class, NissaNaturesArtisan.class, ObNixilisUnshackled.class,
        AvenMindcensor.class, GrizzlyBears.class, LeoninArbiter.class, PsychogenicProbe.class})
class VerdantCrescendoTest extends BaseCardTest {

    @Test
    @DisplayName("Puts a basic land onto the battlefield tapped, then finds Nissa from the library")
    void searchesBasicLandAndNissaFromLibrary() {
        Card forest = new Forest();
        Card nissa = new NissaNaturesArtisan();
        harness.setLibrary(player1, List.of(forest, nissa));
        castVerdantCrescendo();

        harness.passBothPriorities();

        PendingInteraction.LibrarySearch basicLandSearch =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(basicLandSearch).isNotNull();
        assertThat(basicLandSearch.params().cards()).containsExactly(forest);
        assertThat(basicLandSearch.params().destination())
                .isEqualTo(LibrarySearchDestination.BATTLEFIELD_TAPPED);

        harness.handleCardChosen(player1, 0);

        PendingInteraction.LibrarySearch nissaSearch =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(nissaSearch).isNotNull();
        assertThat(nissaSearch.params().limits().filter())
                .isEqualTo(new CardNamedPredicate("Nissa, Nature's Artisan"));
        assertThat(nissaSearch.params().destination()).isEqualTo(LibrarySearchDestination.HAND);

        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anySatisfy(permanent -> {
                    assertThat(permanent.getCard()).isSameAs(forest);
                    assertThat(permanent.isTapped()).isTrue();
                });
        assertThat(gd.playerHands.get(player1.getId())).contains(nissa);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Takes Nissa from the graveyard when the library has no basic land")
    void searchesGraveyardForNissaWhenBasicLandIsUnavailable() {
        Card nissa = new NissaNaturesArtisan();
        harness.setGraveyard(player1, List.of(nissa));
        harness.setLibrary(player1, List.of());
        castVerdantCrescendo();

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).contains(nissa);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(nissa);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Its two searches before the one shuffle are one library search (CR 701.23h)")
    void bothSearchesAreOneLibrarySearch() {
        harness.addToBattlefield(player2, new ObNixilisUnshackled());
        Card forest = new Forest();
        Card nissa = new NissaNaturesArtisan();
        harness.setLibrary(player1, List.of(forest, nissa));
        harness.setLife(player1, 30);
        castVerdantCrescendo();

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("A library with no basic land is still searched once, not once per part")
    void noBasicLandIsStillOneSearch() {
        harness.addToBattlefield(player2, new ObNixilisUnshackled());
        Card nissa = new NissaNaturesArtisan();
        harness.setLibrary(player1, List.of(nissa));
        harness.setLife(player1, 30);
        castVerdantCrescendo();

        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).contains(nissa);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("An empty library is one search, and Nissa is still taken from the graveyard")
    void emptyLibraryIsOneSearch() {
        harness.addToBattlefield(player2, new ObNixilisUnshackled());
        Card nissa = new NissaNaturesArtisan();
        harness.setGraveyard(player1, List.of(nissa));
        harness.setLibrary(player1, List.of());
        harness.setLife(player1, 30);
        castVerdantCrescendo();

        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).contains(nissa);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Under Leonin Arbiter the library isn't searched but still shuffles once, and the graveyard is searched")
    void leoninArbiterPreventsTheLibrarySearchButStillShufflesOnce() {
        harness.addToBattlefield(player2, new LeoninArbiter());
        harness.addToBattlefield(player2, new ObNixilisUnshackled());
        harness.addToBattlefield(player2, new PsychogenicProbe());
        Card forest = new Forest();
        Card nissa = new NissaNaturesArtisan();
        harness.setLibrary(player1, List.of(forest));
        harness.setGraveyard(player1, List.of(nissa));
        harness.setLife(player1, 30);
        castVerdantCrescendo();

        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(forest);
        assertThat(gd.playerHands.get(player1.getId())).contains(nissa);
        assertThat(gd.turnHistory().events(LibraryEvent.Searched.class)).isEmpty();
        // Only Psychogenic Probe's 2 for the one shuffle; no Ob Nixilis trigger.
        harness.assertLife(player1, 28);
    }

    @Test
    @DisplayName("Under an opponent's Aven Mindcensor a basic land outside the top four isn't found; still one search")
    void avenMindcensorHidesADeepBasicLand() {
        harness.addToBattlefield(player2, new AvenMindcensor());
        harness.addToBattlefield(player2, new ObNixilisUnshackled());
        Card nissa = new NissaNaturesArtisan();
        Card forest = new Forest();
        harness.setLibrary(player1, List.of(nissa, new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                forest));
        harness.setLife(player1, 30);
        castVerdantCrescendo();

        harness.passBothPriorities();

        PendingInteraction.LibrarySearch nissaSearch =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(nissaSearch).isNotNull();
        assertThat(nissaSearch.params().limits().filter())
                .isEqualTo(new CardNamedPredicate("Nissa, Nature's Artisan"));
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).contains(nissa);
        assertThat(gd.playerDecks.get(player1.getId())).contains(forest);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Under an opponent's Aven Mindcensor the Nissa part keeps to the top four the land part began with")
    void avenMindcensorTopFourStayTheSameForTheNissaPart() {
        harness.addToBattlefield(player2, new AvenMindcensor());
        Card forest = new Forest();
        Card nissa = new NissaNaturesArtisan();
        harness.setLibrary(player1, List.of(forest, new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                nissa));
        castVerdantCrescendo();

        harness.passBothPriorities();
        PendingInteraction.LibrarySearch basicLandSearch =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(basicLandSearch.params().cards()).containsExactly(forest);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).contains(nissa);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(nissa);
    }

    private void castVerdantCrescendo() {
        harness.castFromHand(player1, new VerdantCrescendo(), "{3}{G}");
    }
}
