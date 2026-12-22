package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.Greed;
import com.github.laxika.magicalvibes.cards.h.Hatred;
import com.github.laxika.magicalvibes.cards.l.LaeliaTheBladeReforged;
import com.github.laxika.magicalvibes.cards.m.Mintstrosity;
import com.github.laxika.magicalvibes.cards.n.NotDeadAfterAll;
import com.github.laxika.magicalvibes.cards.y.YawgmothsBargain;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AshiokWickedManipulator.class, Forest.class, Greed.class, Hatred.class, LaeliaTheBladeReforged.class,
        Mintstrosity.class, NotDeadAfterAll.class, YawgmothsBargain.class})
class AshiokWickedManipulatorTest extends BaseCardTest {

    @Test
    @DisplayName("+1 puts one of the top two cards into hand and exiles the other")
    void plusOneChoosesOneCardForHandAndExilesTheOther() {
        Permanent ashiok = addReadyAshiok(player1, 3);
        Card exiled = new Forest();
        Card toHand = new Mintstrosity();
        harness.setLibrary(player1, List.of(exiled, toHand));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        assertThat(ashiok.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryRevealChoice.class);

        harness.handleMultipleCardsChosen(player1, List.of(toHand.getId()));

        assertThat(gd.playerHands.get(player1.getId())).contains(toHand);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(exiled);
    }

    @Test
    @DisplayName("-2 creates Nightmare tokens that get counters at combat after an exile")
    void minusTwoCreatesNightmaresThatGetCountersAtBeginningOfCombat() {
        Permanent ashiok = addReadyAshiok(player1, 3);
        gd.addToExile(player1.getId(), new NotDeadAfterAll());

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        List<Permanent> nightmares = findPermanents(player1, "Nightmare");
        assertThat(ashiok.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
        assertThat(nightmares).hasSize(2);
        assertThat(nightmares).allSatisfy(token ->
                assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero());

        harness.passUntil(TurnStep.BEGINNING_OF_COMBAT);
        resolveAllTriggers();

        assertThat(nightmares).allSatisfy(token ->
                assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1));
    }

    @Test
    @DisplayName("-7 exiles as many cards as the mana value of owned exiled cards")
    void minusSevenExilesCardsBasedOnOwnedExile() {
        addReadyAshiok(player1, 7);
        Card ownedExile = new Mintstrosity();
        gd.addToExile(player1.getId(), ownedExile);
        Card first = new Forest();
        Card second = new NotDeadAfterAll();
        Card third = new Forest();
        harness.setLibrary(player2, List.of(first, second, third));

        harness.activateAbility(player1, 0, 2, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(third);
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(first, second);
    }

    @Test
    @DisplayName("Ashiok replaces a life payment with exiling from the library")
    void replacesLifePaymentWithExile() {
        addReadyAshiok(player1, 3);
        harness.addToBattlefield(player1, new YawgmothsBargain());
        Card paidInstead = new Forest();
        Card drawn = new Mintstrosity();
        harness.setLibrary(player1, List.of(paidInstead, drawn));
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(paidInstead);
        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("+1 exiles the only card in the library")
    void plusOneExilesTheOnlyCardInLibrary() {
        addReadyAshiok(player1, 5);
        Card onlyCard = new Mintstrosity();
        harness.setLibrary(player1, List.of(onlyCard));
        harness.setHand(player1, List.of());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(onlyCard);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("+1 with an empty library does nothing")
    void plusOneWithEmptyLibraryDoesNotDrawOrLoseTheGame() {
        Permanent ashiok = addReadyAshiok(player1, 5);
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(ashiok.getCounterCount(CounterType.LOYALTY)).isEqualTo(6);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("-7 doesn't count face-down exiled cards or cards an opponent owns")
    void minusSevenIgnoresFaceDownExiledCardsAndOpponentsCards() {
        addReadyAshiok(player1, 7);
        gd.addToExile(player1.getId(), new Mintstrosity(), null, true);
        gd.addToExile(player2.getId(), new Mintstrosity());
        Card first = new Forest();
        Card second = new NotDeadAfterAll();
        harness.setLibrary(player2, List.of(first, second));

        harness.activateAbility(player1, 0, 2, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(first, second);
    }

    @Test
    @DisplayName("-7 can target its controller and counts exiled cards as it resolves")
    void minusSevenUsesExileTotalAtResolutionAndCanTargetItsController() {
        addReadyAshiok(player1, 7);
        Card first = new Forest();
        Card second = new Forest();
        Card third = new Forest();
        harness.setLibrary(player1, List.of(first, second, third));

        harness.activateAbility(player1, 0, 2, null, player1.getId());
        gd.addToExile(player1.getId(), new Mintstrosity());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(third);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(first, second);
    }

    @Test
    @DisplayName("-7 exiles the entire library when X exceeds its size")
    void minusSevenExilesEntireLibraryWhenTotalExceedsItsSize() {
        addReadyAshiok(player1, 7);
        gd.addToExile(player1.getId(), new Mintstrosity());
        Card onlyCard = new Forest();
        harness.setLibrary(player2, List.of(onlyCard));

        harness.activateAbility(player1, 0, 2, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(onlyCard);
    }

    @Test
    @DisplayName("Nightmares don't trigger when no card was exiled before combat")
    void nightmaresDoNotTriggerWithoutAnExileBeforeCombat() {
        addReadyAshiok(player1, 5);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        harness.passUntil(TurnStep.BEGINNING_OF_COMBAT);

        assertThat(gd.stack).isEmpty();
        gd.addToExile(player1.getId(), new NotDeadAfterAll());
        assertThat(findPermanents(player1, "Nightmare")).allSatisfy(token ->
                assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero());
    }

    @Test
    @DisplayName("Nightmares trigger for an opponent's exiled card even after Ashiok left")
    void nightmaresTriggerForAnOpponentsExileEvenAfterAshiokLeaves() {
        Permanent ashiok = addReadyAshiok(player1, 5);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        gd.playerBattlefields.get(player1.getId()).remove(ashiok);
        gd.addToExile(player2.getId(), new Forest());

        harness.passUntil(TurnStep.BEGINNING_OF_COMBAT);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Nightmare")).hasSize(2).allSatisfy(token ->
                assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1));
    }

    @Test
    @DisplayName("Nightmares don't trigger at combat on an opponent's turn")
    void nightmaresDoNotTriggerOnOpponentsTurn() {
        addReadyAshiok(player1, 5);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        gd.addToExile(player1.getId(), new Forest());
        harness.forceActivePlayer(player2);

        harness.passUntil(TurnStep.BEGINNING_OF_COMBAT);

        assertThat(gd.stack).isEmpty();
        assertThat(findPermanents(player1, "Nightmare")).allSatisfy(token ->
                assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero());
    }

    @Test
    @DisplayName("Life is paid normally with an empty library")
    void paysLifeNormallyWhenLibraryCannotSupplyReplacement() {
        addReadyAshiok(player1, 5);
        harness.addToBattlefield(player1, new YawgmothsBargain());
        harness.setLibrary(player1, List.of());
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 1, null, null);

        assertThat(gd.getLife(player1.getId())).isEqualTo(19);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("An opponent's life payments aren't replaced")
    void opponentsLifePaymentsAreNotReplaced() {
        addReadyAshiok(player1, 5);
        harness.addToBattlefield(player2, new YawgmothsBargain());
        Card drawn = new Forest();
        harness.setLibrary(player2, List.of(drawn));
        harness.setLife(player2, 20);
        harness.ensurePriority(player2);

        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(19);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).contains(drawn);
    }

    @Test
    @DisplayName("A payment equal to the library's size exiles the whole library instead of costing life")
    void replacesPaymentEqualToLibrarySize() {
        addReadyAshiok(player1, 5);
        harness.addToBattlefield(player1, new Greed());
        Card first = new Forest();
        Card second = new Mintstrosity();
        harness.setLibrary(player1, List.of(first, second));
        harness.setLife(player1, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 1, null, null);

        harness.assertLife(player1, 2);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(first, second);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("A payment larger than the library is paid entirely with life")
    void doesNotSplitPaymentBetweenLifeAndCards() {
        addReadyAshiok(player1, 5);
        harness.addToBattlefield(player1, new Greed());
        Card onlyCard = new Forest();
        harness.setLibrary(player1, List.of(onlyCard));
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 1, null, null);

        harness.assertLife(player1, 18);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(onlyCard);
    }

    @Test
    @DisplayName("Ashiok doesn't allow a payment greater than the player's life total")
    void cannotPayMoreThanLifeTotal() {
        addReadyAshiok(player1, 5);
        harness.addToBattlefield(player1, new Greed());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setLife(player1, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertLife(player1, 1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Cards exiled instead of paying life for a spell are exiled at the same time")
    void spellLifePaymentExilesCardsSimultaneously() {
        addReadyAshiok(player1, 5);
        Permanent laelia = harness.addToBattlefieldAndReturn(player1, new LaeliaTheBladeReforged());
        Card first = new Forest();
        Card second = new Forest();
        Card third = new Forest();
        harness.setLibrary(player1, List.of(first, second, third));
        harness.setHand(player1, List.of(new Hatred()));
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castInstant(player1, 0, 2, laelia.getId());
        resolveAllTriggers();

        harness.assertLife(player1, 20);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(first, second);
        assertThat(laelia.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    private Permanent addReadyAshiok(Player player, int loyalty) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new AshiokWickedManipulator());
        perm.setCounterCount(CounterType.LOYALTY, loyalty);
        perm.setSummoningSick(false);
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return perm;
    }
}
