package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.e.ExplosiveProdigy;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SanarInnovativeFirstYear.class, ExplosiveProdigy.class, Island.class, DryadArbor.class,
        GrizzlyBears.class})
class SanarInnovativeFirstYearTest extends BaseCardTest {

    @Test
    @DisplayName("Reveals past lands to X nonland cards and exiles one card for each color among your permanents")
    void revealsThroughLandsAndExilesOneCardForEachColor() {
        Card blue = new SanarInnovativeFirstYear();
        Card red = new ExplosiveProdigy();
        Card land = new Island();
        Card unrevealed = new ExplosiveProdigy();
        harness.addToBattlefield(player1, new SanarInnovativeFirstYear());
        harness.setLibrary(player1, List.of(land, blue, red, unrevealed));

        trigger();
        harness.passBothPriorities();
        assertThat(offeredIds()).containsExactly(blue.getId());
        harness.handleMultipleCardsChosen(player1, List.of(blue.getId()));
        assertThat(offeredIds()).containsExactly(red.getId());
        harness.handleMultipleCardsChosen(player1, List.of(red.getId()));

        assertThat(gd.findExiledCard(blue.getId())).isNotNull();
        assertThat(gd.findExiledCard(red.getId())).isNotNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(land, unrevealed);
    }

    @Test
    @DisplayName("Declining every color shuffles all revealed cards back")
    void mayDeclineEveryColorAndReturnsAllRevealedCards() {
        Card blue = new SanarInnovativeFirstYear();
        Card red = new ExplosiveProdigy();
        harness.addToBattlefield(player1, new SanarInnovativeFirstYear());
        harness.setLibrary(player1, List.of(blue, red));
        trigger();
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.findExiledCard(blue.getId())).isNull();
        assertThat(gd.findExiledCard(red.getId())).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(blue, red);
    }

    @Test
    @DisplayName("A multicolored card exiled for one color isn't offered for another")
    void multicolorCardCannotBeExiledAgainForAnotherColor() {
        Card multicolor = new SanarInnovativeFirstYear();
        Card red = new ExplosiveProdigy();
        harness.addToBattlefield(player1, new SanarInnovativeFirstYear());
        harness.setLibrary(player1, List.of(multicolor, red));
        trigger();
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(multicolor.getId()));

        assertThat(offeredIds()).containsExactly(red.getId());
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(multicolor.getId())))
                .isInstanceOf(IllegalStateException.class);
        harness.handleMultipleCardsChosen(player1, List.of(red.getId()));
        assertThat(gd.findExiledCard(multicolor.getId())).isNotNull();
    }

    @Test
    @DisplayName("A library with fewer nonland cards than colors reveals all of it")
    void handlesLibraryWithFewerNonlandsThanColors() {
        Card red = new ExplosiveProdigy();
        Card land = new Island();
        harness.addToBattlefield(player1, new SanarInnovativeFirstYear());
        harness.setLibrary(player1, List.of(land, red));
        trigger();
        harness.passBothPriorities();
        assertThat(offeredIds()).containsExactly(red.getId());
        harness.handleMultipleCardsChosen(player1, List.of(red.getId()));

        assertThat(gd.findExiledCard(red.getId())).isNotNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
    }

    @Test
    @DisplayName("Colors are counted on resolution among your permanents only; colorless lands add none")
    void countsColorsOnResolutionAndIgnoresOpponentPermanentsAndColorlessLands() {
        Card red = new ExplosiveProdigy();
        Card unrevealed = new SanarInnovativeFirstYear();
        var sanar = harness.addToBattlefieldAndReturn(player1, new SanarInnovativeFirstYear());
        harness.addToBattlefield(player1, new ExplosiveProdigy());
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player2, new SanarInnovativeFirstYear());
        harness.setLibrary(player1, List.of(red, unrevealed));
        trigger();
        gd.playerBattlefields.get(player1.getId()).remove(sanar);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(red.getId()));

        assertThat(gd.findExiledCard(red.getId())).isNotNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(unrevealed);
    }

    @Test
    @DisplayName("With no colors among your permanents nothing is revealed or chosen")
    void zeroColorsRevealsNothingAndCreatesNoChoice() {
        Card top = new ExplosiveProdigy();
        var sanar = harness.addToBattlefieldAndReturn(player1, new SanarInnovativeFirstYear());
        harness.setLibrary(player1, List.of(top));
        trigger();
        gd.playerBattlefields.get(player1.getId()).remove(sanar);
        harness.passBothPriorities();

        assertThat(choice()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(top);
        assertThat(gd.findExiledCard(top.getId())).isNull();
    }

    @Test
    @DisplayName("An exiled card may be cast this turn by paying its mana cost")
    void exiledCardRequiresNormalManaAndCanBeCastThisTurn() {
        Card red = new ExplosiveProdigy();
        harness.addToBattlefield(player1, new SanarInnovativeFirstYear());
        harness.setLibrary(player1, List.of(red));
        trigger();
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(red.getId()));
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castFromExile(player1, red.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromExile(player1, red.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Explosive Prodigy");
        assertThat(gd.findExiledCard(red.getId())).isNull();
    }

    @Test
    @DisplayName("A green land card exiled for green may not be played: the exiled cards may only be cast")
    void exiledLandCardCannotBePlayed() {
        Card arbor = new DryadArbor();
        Card red = new ExplosiveProdigy();
        harness.addToBattlefield(player1, new SanarInnovativeFirstYear());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setLibrary(player1, List.of(arbor, red));
        trigger();
        harness.passBothPriorities();
        assertThat(offeredIds()).containsExactly(red.getId());
        chooseOfferedCards(player1);
        assertThat(offeredIds()).containsExactly(arbor.getId());
        chooseOfferedCards(player1, 0);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThat(gd.findExiledCard(arbor.getId())).isNotNull();
        assertThatThrownBy(() -> harness.castFromExile(player1, arbor.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(arbor.getId())).isNotNull();
    }

    @Test
    @DisplayName("An empty library finishes without a choice")
    void emptyLibraryFinishesWithoutAChoice() {
        harness.addToBattlefield(player1, new SanarInnovativeFirstYear());
        harness.setLibrary(player1, List.of());
        trigger();
        harness.passBothPriorities();

        assertThat(choice()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The cast permission keeps the card's timing rules")
    void castingPermissionDoesNotOverrideCreatureTiming() {
        Card red = new ExplosiveProdigy();
        harness.addToBattlefield(player1, new SanarInnovativeFirstYear());
        harness.setLibrary(player1, List.of(red));
        trigger();
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(red.getId()));
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castFromExile(player1, red.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(red.getId())).isNotNull();
    }

    @Test
    @DisplayName("The cast permission ends with the turn and the card stays exiled")
    void permissionExpiresAfterTheTurnWithoutReturningTheCard() {
        Card red = new ExplosiveProdigy();
        harness.addToBattlefield(player1, new SanarInnovativeFirstYear());
        harness.setLibrary(player1, List.of(red));
        trigger();
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(red.getId()));
        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);

        assertThat(gd.findExiledCard(red.getId())).isNotNull();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        assertThatThrownBy(() -> harness.castFromExile(player1, red.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Doesn't trigger in an opponent's first main phase")
    void doesNotTriggerOnOpponentsFirstMainPhase() {
        harness.addToBattlefield(player1, new SanarInnovativeFirstYear());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gd.stack).isEmpty();
        assertThat(choice()).isNull();
    }

    private void trigger() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        assertThat(gd.stack).hasSize(1);
    }

    private PendingInteraction.MultiGraveyardChoice choice() {
        return gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
    }

    private List<UUID> offeredIds() {
        return choice().cards().stream().map(Card::getId).toList();
    }
}
