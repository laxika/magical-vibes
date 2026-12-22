package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.z.ZombieInfestation;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LibraryHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbominationWorldRavager.class, Mountain.class, Murder.class, ZombieInfestation.class})
class AbominationWorldRavagerTest extends BaseCardTest {

    @Test
    @DisplayName("Mayhem casts Abomination, World Ravager from the graveyard after it was discarded this turn")
    void mayhemCastsAfterDiscarding() {
        AbominationWorldRavager card = new AbominationWorldRavager();
        harness.setGraveyard(player1, List.of(card));
        LibraryHistoryFixtures.discardedCard(gd, player1.getId(), card);
        prepareMainPhase();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castFromGraveyard(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).anyMatch(
                permanent -> permanent.getOriginalCard() == card);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(card);
    }

    @Test
    @DisplayName("Mayhem cannot cast Abomination, World Ravager from the graveyard before it was discarded")
    void mayhemRequiresDiscardThisTurn() {
        harness.setGraveyard(player1, List.of(new AbominationWorldRavager()));
        prepareMainPhase();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Mayhem cannot be cast outside a main phase")
    void mayhemCannotBeCastOutsideMainPhase() {
        AbominationWorldRavager card = new AbominationWorldRavager();
        harness.setGraveyard(player1, List.of(card));
        LibraryHistoryFixtures.discardedCard(gd, player1.getId(), card);
        prepareMainPhase();
        harness.forceStep(TurnStep.UPKEEP);
        harness.addMana(player1, ManaColor.RED, 5);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Mayhem cannot be cast on an opponent's turn")
    void mayhemCannotBeCastOnOpponentsTurn() {
        AbominationWorldRavager card = new AbominationWorldRavager();
        harness.setGraveyard(player1, List.of(card));
        LibraryHistoryFixtures.discardedCard(gd, player1.getId(), card);
        prepareMainPhase();
        harness.forceActivePlayer(player2);
        harness.addMana(player1, ManaColor.RED, 5);
        harness.ensurePriority(player1);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Mayhem cannot be paid with only four mana")
    void mayhemRequiresFiveManaIncludingRed() {
        AbominationWorldRavager card = new AbominationWorldRavager();
        harness.setGraveyard(player1, List.of(card));
        LibraryHistoryFixtures.discardedCard(gd, player1.getId(), card);
        prepareMainPhase();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Mayhem cannot be paid without red mana")
    void mayhemCannotBePaidWithOnlyColorlessMana() {
        AbominationWorldRavager card = new AbominationWorldRavager();
        harness.setGraveyard(player1, List.of(card));
        LibraryHistoryFixtures.discardedCard(gd, player1.getId(), card);
        prepareMainPhase();
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Discarding another copy does not let this card be cast with mayhem")
    void discardingAnotherCopyDoesNotEnableMayhem() {
        AbominationWorldRavager card = new AbominationWorldRavager();
        AbominationWorldRavager discardedCopy = new AbominationWorldRavager();
        harness.setGraveyard(player1, List.of(card, discardedCopy));
        LibraryHistoryFixtures.discardedCard(gd, player1.getId(), discardedCopy);
        prepareMainPhase();
        harness.addMana(player1, ManaColor.RED, 5);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card, discardedCopy);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Mayhem can be cast after discarding the card to pay a cost")
    void mayhemCastsAfterDiscardingAsCost() {
        AbominationWorldRavager card = new AbominationWorldRavager();
        prepareMainPhase();
        harness.addToBattlefield(player1, new ZombieInfestation());
        harness.setHand(player1, List.of(card, new Mountain()));
        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 1);
        harness.passBothPriorities();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castFromGraveyard(player1, card.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).anyMatch(
                permanent -> permanent.getOriginalCard() == card);
    }

    @Test
    @DisplayName("Mayhem cannot cast the card again after it was cast and died in the turn it was discarded")
    void mayhemCannotRecastAfterDying() {
        AbominationWorldRavager card = new AbominationWorldRavager();
        harness.setGraveyard(player1, List.of(card));
        LibraryHistoryFixtures.discardedCard(gd, player1.getId(), card);
        prepareMainPhase();
        harness.addMana(player1, ManaColor.RED, 5);
        harness.castFromGraveyard(player1, card.getId());
        harness.passBothPriorities();
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveInstant(player1, 0,
                harness.getPermanentId(player1, "Abomination, World Ravager"));
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        harness.addMana(player1, ManaColor.RED, 5);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, card.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Mayhem cannot cast a card discarded on an earlier turn")
    void mayhemExpiresAfterTheTurnOfTheDiscard() {
        AbominationWorldRavager card = new AbominationWorldRavager();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Mountain(), new Mountain()));
        harness.setLibrary(player2, List.of(new Mountain(), new Mountain()));
        harness.setGraveyard(player1, List.of(card));
        LibraryHistoryFixtures.discardedCard(gd, player1.getId(), card);
        prepareMainPhase();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 5);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, card.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        assertThat(gd.stack).isEmpty();
    }

    private void prepareMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
