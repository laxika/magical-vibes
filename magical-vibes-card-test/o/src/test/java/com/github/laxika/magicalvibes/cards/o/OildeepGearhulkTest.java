package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.t.TamiyoCollectorOfTales;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({OildeepGearhulk.class, GrizzlyBears.class, Forest.class, Island.class, TamiyoCollectorOfTales.class})
class OildeepGearhulkTest extends BaseCardTest {

    @Test
    @DisplayName("ETB lets the controller choose any card from the target's hand")
    void promptsForAnyHandCard() {
        harness.setHand(player2, new ArrayList<>(List.of(new GrizzlyBears(), new Forest())));
        resolveOildeepGearhulkTargeting(player2.getId());

        PendingInteraction.RevealedHandChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.RevealedHandChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.choosingPlayerId()).isEqualTo(player1.getId());
        assertThat(choice.optional()).isTrue();
        assertThat(choice.validIndices()).containsExactly(0, 1);
    }

    @Test
    @DisplayName("Choosing a card makes the target discard it and draw a card")
    void discardsChosenCardAndDraws() {
        harness.setHand(player2, new ArrayList<>(List.of(new GrizzlyBears(), new Forest())));
        harness.setLibrary(player2, List.of(new Island()));
        resolveOildeepGearhulkTargeting(player2.getId());

        harness.handleCardChosen(player1, 1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player2, "Forest");
        assertThat(gd.playerHands.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactly("Grizzly Bears", "Island");
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Declining the optional choice does not discard or draw")
    void decliningDoesNothing() {
        harness.setHand(player2, new ArrayList<>(List.of(new GrizzlyBears())));
        harness.setLibrary(player2, List.of(new Island()));
        resolveOildeepGearhulkTargeting(player2.getId());

        harness.handleCardChosen(player1, -1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactly("Grizzly Bears");
        assertThat(gd.playerDecks.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactly("Island");
    }

    @Test
    @DisplayName("An empty hand produces no choice and no draw")
    void emptyHandDoesNothing() {
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new Island()));
        resolveOildeepGearhulkTargeting(player2.getId());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactly("Island");
    }

    @Test
    @DisplayName("The controller can target themselves and discard their own card to draw")
    void canTargetOwnHand() {
        harness.setHand(player1, List.of(new OildeepGearhulk(), new Forest()));
        harness.setLibrary(player1, List.of(new Island()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castCreature(player1, 0, player1.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Forest");
        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Island");
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Choosing the only card still draws after the hand becomes empty")
    void discardingLastCardStillDraws() {
        harness.setHand(player2, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new Island()));
        resolveOildeepGearhulkTargeting(player2.getId());

        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player2, "Forest");
        assertThat(gd.playerHands.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactly("Island");
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A player whose opponents can't cause them to discard keeps the chosen card and still draws")
    void opponentCantCauseDiscardUnderTamiyoStillDraws() {
        harness.addToBattlefieldAndReturn(player2, new TamiyoCollectorOfTales())
                .setCounterCount(CounterType.LOYALTY, 5);
        harness.setHand(player2, new ArrayList<>(List.of(new GrizzlyBears())));
        harness.setLibrary(player2, List.of(new Island()));
        resolveOildeepGearhulkTargeting(player2.getId());

        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactly("Grizzly Bears", "Island");
    }

    private void resolveOildeepGearhulkTargeting(UUID targetPlayerId) {
        harness.setHand(player1, new ArrayList<>(List.of(new OildeepGearhulk())));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castCreature(player1, 0, targetPlayerId);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    @Test
    @CardUsed({OildeepGearhulk.class, Unsummon.class})
    @DisplayName("Ward counters an opponent's spell that targets it when they can't pay {1}")
    void wardCountersAnOpponentsSpell() {
        Permanent warded = harness.addToBattlefieldAndReturn(player1, new OildeepGearhulk());
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castInstant(player2, 0, warded.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(warded);
        harness.assertInGraveyard(player2, "Unsummon");
    }
}
