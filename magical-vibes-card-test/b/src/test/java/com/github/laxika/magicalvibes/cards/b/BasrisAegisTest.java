package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BasrisAegis.class, BasriDevotedPaladin.class, GrizzlyBears.class, Plains.class,
        Shock.class})
class BasrisAegisTest extends BaseCardTest {

    @Test
    @DisplayName("Puts counters on up to two target creatures and finds Basri from the graveyard")
    void countersCreaturesAndFindsBasriFromGraveyard() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card basri = new BasriDevotedPaladin();
        harness.setGraveyard(player1, List.of(basri));
        cast(List.of(first.getId(), second.getId()));

        harness.passBothPriorities();
        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);

        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(basri.getId()));

        harness.assertInHand(player1, "Basri, Devoted Paladin");
        harness.assertNotInGraveyard(player1, "Basri, Devoted Paladin");
    }

    @Test
    @DisplayName("Can choose one creature and decline the optional search")
    void canChooseOneCreatureAndDeclineSearch() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        cast(List.of(creature.getId()));

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Offers Basri from the library when the optional search is accepted")
    void searchesLibraryForBasri() {
        Card basri = new BasriDevotedPaladin();
        harness.setLibrary(player1, List.of(basri));
        cast(List.of());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.SearchLibraryAndOrGraveyardChoice search =
                gd.interaction.activeInteraction(PendingInteraction.SearchLibraryAndOrGraveyardChoice.class);
        assertThat(search.pool()).containsExactly(basri);
        assertThat(search.libraryCardIds()).containsExactly(basri.getId());

        harness.handleMultipleCardsChosen(player1, List.of(basri.getId()));

        harness.assertInHand(player1, "Basri, Devoted Paladin");
    }

    @Test
    @DisplayName("Rejects a non-creature target")
    void rejectsNonCreatureTarget() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Plains());
        harness.setHand(player1, List.of(new BasrisAegis()));
        addMana();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of(land.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Does not resolve or search when its only target has died")
    void doesNotSearchWhenOnlyTargetIsIllegal() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card basri = new BasriDevotedPaladin();
        harness.setLibrary(player1, List.of(basri));
        cast(List.of(creature.getId()));
        shock(creature);

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(basri);
        harness.assertInGraveyard(player1, "Basri's Aegis");
    }

    @Test
    @DisplayName("Puts a counter on the remaining legal target and still searches when the other target has died")
    void resolvesForRemainingLegalTarget() {
        Permanent dying = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent remaining = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card basri = new BasriDevotedPaladin();
        harness.setLibrary(player1, List.of(basri));
        cast(List.of(dying.getId(), remaining.getId()));
        shock(dying);

        harness.passBothPriorities();
        assertThat(remaining.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);

        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(basri.getId()));
        harness.assertInHand(player1, "Basri, Devoted Paladin");
    }

    @Test
    @DisplayName("Can search only the graveyard, leaving the library unsearched")
    void canSearchOnlyGraveyard() {
        Card libraryBasri = new BasriDevotedPaladin();
        Card graveyardBasri = new BasriDevotedPaladin();
        harness.setLibrary(player1, List.of(libraryBasri));
        harness.setGraveyard(player1, List.of(graveyardBasri));
        cast(List.of());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, false);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(libraryBasri.getId())))
                .isInstanceOf(IllegalStateException.class);
        harness.handleMultipleCardsChosen(player1, List.of(graveyardBasri.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(graveyardBasri);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryBasri);
        assertThat(gd.turnHistory().events(LibraryEvent.Searched.class)).isEmpty();
    }

    @Test
    @DisplayName("May fail to find Basri in the library")
    void mayFailToFindInLibrary() {
        Card basri = new BasriDevotedPaladin();
        harness.setLibrary(player1, List.of(basri));
        cast(List.of());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(basri);
        assertThat(gd.turnHistory().events(LibraryEvent.Searched.class)).hasSize(1);
    }

    private void shock(Permanent creature) {
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, creature.getId());
    }

    private void cast(List<UUID> targets) {
        harness.setHand(player1, List.of(new BasrisAegis()));
        addMana();
        harness.castSorcery(player1, 0, targets);
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }
}
