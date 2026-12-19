package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.s.ScroungingSkyray;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CatharticReunion.class, Forest.class, Island.class, Mountain.class, BloodbraidElf.class, ScroungingSkyray.class})
class CatharticReunionTest extends BaseCardTest {

    @Test
    @DisplayName("Discards two cards as a cost, then draws three cards")
    void discardsTwoThenDrawsThree() {
        CatharticReunion reunion = new CatharticReunion();
        Forest forest = new Forest();
        Island island = new Island();
        Mountain mountain = new Mountain();
        harness.setHand(player1, List.of(reunion, forest, island, mountain));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castSorceryWithDiscards(player1, 0, 0, (java.util.UUID) null, List.of(1, 2));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getId)
                .contains(reunion.getId(), forest.getId(), island.getId());
        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getId)
                .contains(mountain.getId())
                .hasSize(4);
    }

    @Test
    @DisplayName("Cannot be cast without two other cards to discard")
    void cannotCastWithoutTwoCardsToDiscard() {
        harness.setHand(player1, List.of(new CatharticReunion(), new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castSorceryWithDiscards(player1, 0, 0, (java.util.UUID) null, List.of(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Must discard 2");

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(2);
    }

    @Test
    @DisplayName("Pays the discard cost before resolution, even with exactly two other cards")
    void paysDiscardsBeforeDrawing() {
        CatharticReunion reunion = new CatharticReunion();
        Forest forest = new Forest();
        Island island = new Island();
        Mountain firstDraw = new Mountain();
        Forest secondDraw = new Forest();
        Island thirdDraw = new Island();
        harness.setHand(player1, List.of(forest, reunion, island));
        harness.setLibrary(player1, List.of(firstDraw, secondDraw, thirdDraw, new Mountain()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castSorceryWithDiscards(player1, 1, 0, (java.util.UUID) null, List.of(2, 0));

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyInAnyOrder(forest, island);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(4);

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactlyInAnyOrder(firstDraw, secondDraw, thirdDraw);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .containsExactlyInAnyOrder(forest, island, reunion);
    }

    @Test
    @DisplayName("Cannot discard the same card twice to pay the cost")
    void cannotDiscardSameCardTwice() {
        harness.setHand(player1, List.of(new CatharticReunion(), new Forest(), new Island()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castSorceryWithDiscards(
                player1, 0, 0, (java.util.UUID) null, List.of(1, 1)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(2);
    }

    @Test
    @DisplayName("Cannot discard Cathartic Reunion itself to pay its cost")
    void cannotDiscardSpellItself() {
        harness.setHand(player1, List.of(new CatharticReunion(), new Forest(), new Island()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castSorceryWithDiscards(
                player1, 0, 0, (java.util.UUID) null, List.of(0, 1)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(2);
    }

    @Test
    @DisplayName("A cascade cast asks which two cards to discard, then draws three")
    void cascadeCastAsksTheTwoDiscards() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setLibrary(player1, List.of(new CatharticReunion(), new Island(), new Island(), new Island()));
        harness.castFromHand(player1, new BloodbraidElf(), "{2}{R}{G}");
        Card first = new Forest();
        Card second = new Mountain();
        Card kept = new Mountain();
        harness.setHand(player1, List.of(first, second, kept));
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.minCount()).isEqualTo(2);
        assertThat(choice.maxCount()).isEqualTo(2);
        harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(first, second);
        assertThat(gd.playerHands.get(player1.getId())).contains(kept).hasSize(4);
    }

    @Test
    @DisplayName("The two cards discarded for the cost are one discard, so a \"one or more cards\" ability triggers once")
    void discardCostIsOneDiscardEvent() {
        Permanent skyray = harness.addToBattlefieldAndReturn(player1, new ScroungingSkyray());
        harness.setHand(player1, List.of(new CatharticReunion(), new Forest(), new Island(), new Mountain()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castSorceryWithDiscards(player1, 0, 0, (java.util.UUID) null, List.of(1, 2));

        assertThat(gd.stack).filteredOn(entry -> skyray.getId().equals(entry.getSourcePermanentId())).hasSize(1);
        resolveAllTriggers();
        assertThat(skyray.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }
}
