package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.a.AngelsFeather;
import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Smother;
import com.github.laxika.magicalvibes.cards.s.SpellBlast;
import com.github.laxika.magicalvibes.cards.u.Unearth;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.event.GameEventEnvelope;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ThoughtPartition.class, GrizzlyBears.class, Forest.class, Clone.class, Smother.class, SpellBlast.class,
        AngelsFeather.class, Unearth.class})
class ThoughtPartitionTest extends BaseCardTest {

    @Test
    @DisplayName("The chosen card stays in hand, perpetually white with mana cost {5}")
    void selectedNonlandCardStaysInHandAndPerpetuallyChangesCharacteristics() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(new ThoughtPartition()));
        harness.setHand(player2, List.of(bears));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.RevealedHandChoice.class);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player2.getId())).containsExactly(bears);
        assertThat(gqs.getEffectiveCardColors(gd, bears)).containsExactly(CardColor.WHITE);
        assertThat(gd.manaValueOf(bears)).isEqualTo(5);

        harness.addMana(player2, ManaColor.COLORLESS, 5);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castCreature(player2, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> permanent.getCard() == bears);
    }

    @Test
    @DisplayName("Declining the choice changes and removes nothing")
    void mayDeclineWithoutChangingOrRemovingTheCard() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(new ThoughtPartition()));
        harness.setHand(player2, List.of(bears));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player2.getId())).containsExactly(bears);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An empty hand resolves without a choice")
    void emptyHandResolvesWithoutAChoice() {
        harness.setHand(player1, List.of(new ThoughtPartition()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Reveals only the nonland cards, to both players")
    void revealsOnlyNonlandCardsToBothPlayers() throws Exception {
        GrizzlyBears bears = new GrizzlyBears();
        Forest forest = new Forest();
        harness.setHand(player1, List.of(new ThoughtPartition()));
        harness.setHand(player2, List.of(forest, bears));
        harness.addMana(player1, ManaColor.WHITE, 1);
        List<GameEventEnvelope> events = new ArrayList<>();

        try (AutoCloseable ignored = harness.subscribeToGameEvents(batch -> events.addAll(batch.events()))) {
            harness.castAndResolveSorcery(player1, 0, player2.getId());
        }

        assertThat(events)
                .filteredOn(event -> event.fact() instanceof GameEventFact.PrivateReveal reveal
                        && reveal.zone() == GameEventFact.RevealZone.HAND
                        && reveal.subjectPlayerId().equals(player2.getId()))
                .isNotEmpty()
                .allSatisfy(event -> {
                    GameEventFact.PrivateReveal reveal = (GameEventFact.PrivateReveal) event.fact();
                    assertThat(reveal.cards()).extracting(GameEventFact.CardSnapshot::cardId)
                            .containsExactly(bears.getId());
                    assertThat(event.audience().playerIds())
                            .containsExactlyInAnyOrder(player1.getId(), player2.getId());
                });
    }

    @Test
    @DisplayName("A copy of the changed creature copies its printed colour and mana cost")
    void copyOfChangedCreatureCopiesPrintedValues() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(new ThoughtPartition()));
        harness.setHand(player2, List.of(bears));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);

        harness.addMana(player2, ManaColor.COLORLESS, 5);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castCreature(player2, 0);
        harness.passBothPriorities();
        Permanent changedBears = findPermanent(player2, "Grizzly Bears");

        harness.setHand(player1, List.of(new Clone()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, changedBears.getId());

        Permanent cloneBears = findPermanent(player1, "Grizzly Bears");
        assertThat(gqs.getEffectiveColors(gd, cloneBears)).containsExactly(CardColor.GREEN);
        assertThat(gqs.getPermanentManaValue(gd, cloneBears)).isEqualTo(2);
        assertThat(gqs.getEffectiveColors(gd, changedBears)).containsExactly(CardColor.WHITE);
        assertThat(gqs.getPermanentManaValue(gd, changedBears)).isEqualTo(5);
    }

    @Test
    @DisplayName("The chosen card can no longer be cast for its printed mana cost")
    void changedCardCantBeCastForPrintedCost() {
        harness.setHand(player1, List.of(new ThoughtPartition()));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);

        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castCreature(player2, 0)).isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Nested
    @DisplayName("Every zone reads the changed card as white with mana value 5")
    class ChangedCardReaders {

        @Test
        @DisplayName("On the battlefield it is not a creature with mana value 3 or less for Smother")
        void battlefieldManaValueIsTheChangedOne() {
            GrizzlyBears bears = changeOpponentsBears();
            harness.setHand(player2, List.of());
            Permanent changed = harness.addToBattlefieldAndReturn(player2, bears);
            harness.setHand(player1, List.of(new Smother()));
            harness.addMana(player1, ManaColor.BLACK, 2);

            assertThatThrownBy(() -> harness.castInstant(player1, 0, changed.getId()))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("As a spell its mana value is 5 for Spell Blast")
        void spellManaValueIsTheChangedOne() {
            GrizzlyBears bears = changeOpponentsBears();
            castChangedBears();
            harness.setHand(player1, List.of(new SpellBlast()));
            harness.addMana(player1, ManaColor.BLUE, 6);

            assertThatThrownBy(() -> harness.castInstant(player1, 0, 2, bears.getId()))
                    .isInstanceOf(IllegalStateException.class);
            harness.castInstant(player1, 0, 5, bears.getId());
            harness.passBothPriorities();

            harness.assertInGraveyard(player2, "Grizzly Bears");
            harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        }

        @Test
        @DisplayName("As a spell it is white for Angel's Feather")
        void spellColorIsTheChangedOne() {
            changeOpponentsBears();
            harness.addToBattlefield(player1, new AngelsFeather());
            int lifeBefore = gd.playerLifeTotals.get(player1.getId());
            castChangedBears();
            harness.passBothPriorities();

            harness.handleMayAbilityChosen(player1, true);

            assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore + 1);
        }

        @Test
        @DisplayName("In the graveyard it is not a creature card with mana value 3 or less for Unearth")
        void graveyardManaValueIsTheChangedOne() {
            GrizzlyBears bears = changeOpponentsBears();
            harness.setHand(player2, List.of(new Unearth()));
            harness.setGraveyard(player2, List.of(bears));
            harness.addMana(player2, ManaColor.BLACK, 1);
            harness.forceActivePlayer(player2);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();

            assertThatThrownBy(() -> harness.castSorcery(player2, 0, bears.getId()))
                    .isInstanceOf(IllegalStateException.class);
        }

        private GrizzlyBears changeOpponentsBears() {
            GrizzlyBears bears = new GrizzlyBears();
            harness.setHand(player1, List.of(new ThoughtPartition()));
            harness.setHand(player2, List.of(bears));
            harness.addMana(player1, ManaColor.WHITE, 1);
            harness.castAndResolveSorcery(player1, 0, player2.getId());
            harness.handleCardChosen(player1, 0);
            return bears;
        }

        private void castChangedBears() {
            harness.addMana(player2, ManaColor.COLORLESS, 5);
            harness.forceActivePlayer(player2);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            harness.castCreature(player2, 0);
            harness.passPriority(player2);
        }
    }
}
