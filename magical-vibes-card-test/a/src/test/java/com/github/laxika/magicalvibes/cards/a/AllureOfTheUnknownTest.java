package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FinalDeath;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.n.NyxbornBrute;
import com.github.laxika.magicalvibes.cards.t.ThrillOfPossibility;
import com.github.laxika.magicalvibes.cards.w.WalkingBallista;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AllureOfTheUnknown.class, Forest.class, NyxbornBrute.class, ThrillOfPossibility.class})
class AllureOfTheUnknownTest extends BaseCardTest {

    @Test
    @DisplayName("An opponent exiles a revealed nonland, the rest go to hand, and they may cast it free")
    void opponentExilesNonlandAndMayCastIt() {
        Forest forest1 = new Forest();
        NyxbornBrute firstBear = new NyxbornBrute();
        Forest forest2 = new Forest();
        NyxbornBrute chosenBear = new NyxbornBrute();
        Forest forest3 = new Forest();
        Forest forest4 = new Forest();
        NyxbornBrute untouched = new NyxbornBrute();
        setLibrary(forest1, firstBear, forest2, chosenBear, forest3, forest4, untouched);

        castAndResolve();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.cards()).containsExactly(firstBear, chosenBear);

        harness.handleMultipleCardsChosen(player2, List.of(chosenBear.getId()));

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(chosenBear);
        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactlyInAnyOrder(forest1, firstBear, forest2, forest3, forest4);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(untouched);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Nyxborn Brute");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Allure of the Unknown");
    }

    @Test
    @DisplayName("If the revealed cards are all lands, they all go to the controller's hand")
    void allLandsGoToHandWithoutAnOpponentChoice() {
        Forest forest1 = new Forest();
        Forest forest2 = new Forest();
        Forest forest3 = new Forest();
        Forest forest4 = new Forest();
        Forest forest5 = new Forest();
        Forest forest6 = new Forest();
        NyxbornBrute untouched = new NyxbornBrute();
        setLibrary(forest1, forest2, forest3, forest4, forest5, forest6, untouched);

        castAndResolve();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactlyInAnyOrder(forest1, forest2, forest3, forest4, forest5, forest6);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(untouched);
    }

    @Test
    @DisplayName("Declining the cast leaves the chosen card only in exile")
    void decliningLeavesCardExiledWithoutDuplicatingRevealedCards() {
        NyxbornBrute chosen = new NyxbornBrute();
        Forest rest = new Forest();
        setLibrary(chosen, rest);
        harness.setLibrary(player2, List.of());

        castAndResolve();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(rest);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        harness.handleMayAbilityChosen(player2, false);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(chosen);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Allure of the Unknown");
    }

    @Test
    @DisplayName("An empty library reveals nothing and does not cause a draw loss")
    void emptyLibraryDoesNothing() {
        setLibrary();

        castAndResolve();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Allure of the Unknown");
    }

    @Test
    @DisplayName("A free spell cannot be cast if its mandatory discard cost cannot be paid")
    void cannotCastThrillWithoutACardToDiscard() {
        ThrillOfPossibility chosen = new ThrillOfPossibility();
        setLibrary(chosen);
        harness.setHand(player2, List.of());

        castAndResolve();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(chosen);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Allure of the Unknown");
    }

    @Test
    @DisplayName("The opponent pays a mandatory additional cost with their own card, and the spell draws for them")
    void opponentPaysTheAdditionalCostOfTheFreeSpell() {
        ThrillOfPossibility chosen = new ThrillOfPossibility();
        Forest rest = new Forest();
        setLibrary(chosen, rest);
        Forest discarded = new Forest();
        harness.setHand(player2, List.of(discarded));
        NyxbornBrute firstDraw = new NyxbornBrute();
        NyxbornBrute secondDraw = new NyxbornBrute();
        harness.setLibrary(player2, List.of(firstDraw, secondDraw));

        castAndResolve();
        harness.handleMayAbilityChosen(player2, true);
        // The Forest is the only card to discard, so it is discarded unasked.
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(discarded);
        assertThat(gd.playerHands.get(player2.getId())).containsExactlyInAnyOrder(firstDraw, secondDraw);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(rest);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(chosen);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @CardUsed({FinalDeath.class})
    @DisplayName("The opponent chooses the target of the spell they cast free")
    void opponentChoosesTheTargetOfTheFreeSpell() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new NyxbornBrute());
        Permanent spared = harness.addToBattlefieldAndReturn(player2, new NyxbornBrute());
        FinalDeath chosen = new FinalDeath();
        setLibrary(chosen);

        castAndResolve();
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, target.getId());

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(chosen);
            assertThat(entry.getControllerId()).isEqualTo(player2.getId());
        });
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(target);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(spared);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(chosen);
    }

    @Test
    @CardUsed({WalkingBallista.class})
    @DisplayName("X is 0 for an exiled card with {X} in its mana cost, even if the opponent has mana available")
    void freeSpellIsCastWithXEqualToZero() {
        WalkingBallista chosen = new WalkingBallista();
        setLibrary(chosen);
        harness.addMana(player2, ManaColor.COLORLESS, 4);

        castAndResolve();
        harness.handleMayAbilityChosen(player2, true);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerManaPools.get(player2.getId()).getTotalAllMana()).isEqualTo(4);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Walking Ballista");
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(chosen);
    }

    private void castAndResolve() {
        harness.castFromHand(player1, new AllureOfTheUnknown(), "{3}{B}{R}");
        harness.passBothPriorities();
    }

    private void setLibrary(Card... cards) {
        harness.setLibrary(player1, List.of(cards));
    }
}
