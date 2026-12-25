package com.github.laxika.magicalvibes.cards.a;

import java.util.Set;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.d.DressDown;
import com.github.laxika.magicalvibes.cards.q.QuantumRiddler;
import com.github.laxika.magicalvibes.cards.t.ThoughtReflection;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AlmsCollector.class, Forest.class, DressDown.class, Abundance.class, Divination.class,
        ThoughtReflection.class, QuantumRiddler.class})
class AlmsCollectorTest extends BaseCardTest {

    @Test
    @DisplayName("Cast with flash in response to Divination, it replaces that spell's two-card draw")
    void flashedInResponseReplacesDivinationDraw() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));
        harness.setHand(player1, List.of(new AlmsCollector()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castFromHand(player2, new Divination(), "{2}{U}");
        harness.passPriority(player2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Thought Reflection doubles the drawer's replaced draw without Alms Collector applying again")
    void doublerAppliesAfterCollectorWithoutCollectorReapplying() {
        harness.addToBattlefield(player1, new AlmsCollector());
        harness.addToBattlefield(player2, new ThoughtReflection());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest(), new Forest()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player2.getId(), 2));

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Replaces the two-card draw that an opponent's Thought Reflection makes of a single draw")
    void replacesTwoCardDrawMadeByThoughtReflection() {
        harness.addToBattlefield(player1, new AlmsCollector());
        harness.addToBattlefield(player2, new ThoughtReflection());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest(), new Forest()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player2.getId()));

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Quantum Riddler does not apply again to the draw left after Alms Collector replaces its two-card draw")
    void quantumRiddlerDoesNotReapplyAfterCollector() {
        harness.addToBattlefield(player1, new AlmsCollector());
        harness.addToBattlefield(player2, new QuantumRiddler());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest(), new Forest()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player2.getId()));

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("For a two-card draw the drawer may apply Alms Collector first and then add a card with Quantum Riddler")
    void drawerMayApplyCollectorBeforeQuantumRiddler() {
        assertThat(cardsDrawnApplyingFirst("Alms Collector")).isEqualTo(2);
    }

    @Test
    @DisplayName("For a two-card draw the drawer who applies Quantum Riddler first ends up with one card")
    void drawerMayApplyQuantumRiddlerBeforeCollector() {
        assertThat(cardsDrawnApplyingFirst("Quantum Riddler")).isEqualTo(1);
    }

    private int cardsDrawnApplyingFirst(String replacement) {
        harness.addToBattlefield(player1, new AlmsCollector());
        harness.addToBattlefield(player2, new QuantumRiddler());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest(), new Forest(), new Forest()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player2.getId(), 2));
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        harness.handleListChoice(player2, choice.options().stream()
                .filter(option -> option.startsWith(replacement)).findFirst().orElseThrow());

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        return gd.playerHands.get(player2.getId()).size();
    }

    @Test
    @DisplayName("Does not replace draws after losing its abilities")
    void doesNotReplaceDrawAfterLosingAbilities() {
        harness.addToBattlefield(player1, new AlmsCollector());
        harness.addToBattlefield(player2, new DressDown());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player2.getId(), 2));

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("The active player draws first when they control Alms Collector")
    void drawsInActivePlayerOrderWhenCollectorControllerIsActive() {
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player1, new AlmsCollector());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));
        gd.gameLog.clear();

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player2.getId(), 2));

        assertThat(gd.gameLog.stream().map(entry -> entry.plainText())
                .filter(text -> text.endsWith(" draws a card.")).toList())
                .containsExactly(gd.playerIdToName.get(player1.getId()) + " draws a card.",
                        gd.playerIdToName.get(player2.getId()) + " draws a card.");
    }

    @Test
    @DisplayName("Two separate single-card draws are not replaced")
    void doesNotCombineSeparateSingleCardDraws() {
        harness.addToBattlefield(player1, new AlmsCollector());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));

        harness.inMutationScope(() -> {
            harness.getDrawService().resolveDrawCard(gd, player2.getId());
            harness.getDrawService().resolveDrawCard(gd, player2.getId());
        });

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Two Alms Collectors under one player replace a seven-card draw only once")
    void multipleCollectorsReplaceLargeDrawOnlyOnce() {
        harness.addToBattlefield(player1, new AlmsCollector());
        harness.addToBattlefield(player1, new AlmsCollector());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player2.getId(), 7));

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Replaces an opponent's draw of two or more cards with one card for each player")
    void replacesOpponentMultiCardDraw() {
        harness.addToBattlefield(player1, new AlmsCollector());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player2.getId(), 2));

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Does not replace a single-card opponent draw")
    void doesNotReplaceSingleCardDraw() {
        harness.addToBattlefield(player1, new AlmsCollector());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new Forest()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player2.getId()));

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Does not replace the controller's multi-card draw")
    void doesNotReplaceControllerDraw() {
        harness.addToBattlefield(player1, new AlmsCollector());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player1.getId(), 2));

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("In a three-player game an Alms Collector of the opponent in the third seat replaces a two-card draw")
    void replacesDrawForThirdSeatOpponent() {
        Player player3 = harness.addOpponent("Charlie");
        harness.addToBattlefield(player3, new AlmsCollector());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));
        harness.setLibrary(player3, List.of(new Forest(), new Forest()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player2.getId(), 2));

        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player3.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("With Alms Collectors under two opponents the drawing player chooses whose applies")
    void drawingPlayerChoosesAmongOpponentsCollectors() {
        Player player3 = harness.addOpponent("Charlie");
        harness.addToBattlefield(player2, new AlmsCollector());
        harness.addToBattlefield(player3, new AlmsCollector());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));
        harness.setLibrary(player3, List.of(new Forest(), new Forest()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player1.getId(), 2));
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        String charlie = gd.playerIdToName.get(player3.getId());
        harness.handleListChoice(player1, choice.options().stream()
                .filter(option -> option.contains(charlie)).findFirst().orElseThrow());

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player3.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A two-card draw that waits behind another draw choice still lets its drawer choose between Alms Collectors")
    void waitingDrawInstructionStillChoosesAmongCollectors() {
        Player player3 = harness.addOpponent("Charlie");
        Player player4 = harness.addOpponent("Dana");
        harness.addToBattlefield(player3, new AlmsCollector());
        harness.addToBattlefield(player4, new AlmsCollector());
        for (Player player : List.of(player1, player2, player3, player4)) {
            harness.setHand(player, List.of());
            harness.setLibrary(player, List.of(new Forest(), new Forest(), new Forest()));
        }

        harness.inMutationScope(() -> {
            harness.getDrawService().resolveDrawCards(gd, player1.getId(), 2);
            harness.getDrawService().resolveDrawCards(gd, player2.getId(), 2);
        });
        PendingInteraction.ColorChoice first = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(first.playerId()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, first.options().stream()
                .filter(option -> option.contains("Charlie")).findFirst().orElseThrow());

        PendingInteraction.ColorChoice second = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(second).isNotNull();
        assertThat(second.playerId()).isEqualTo(player2.getId());
        harness.handleListChoice(player2, second.options().stream()
                .filter(option -> option.contains("Dana")).findFirst().orElseThrow());

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player3.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player4.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Both draws of the replacement are the modified event, also when the first waits for a draw choice")
    void drawsAfterAPausedDrawStayPartOfTheModifiedEvent() {
        harness.forceActivePlayer(player1);
        harness.addToBattlefield(player1, new AlmsCollector());
        harness.addToBattlefield(player1, new Abundance());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player2.getId(), 2));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.turnRecords.replacementsAppliedToDraw.values()).hasSize(2).noneMatch(java.util.Set::isEmpty);
    }

    @Test
    @DisplayName("A face-down Alms Collector has no abilities, so an opponent's two-card draw is not replaced")
    void faceDownCollectorDoesNotReplaceDraws() {
        harness.addToBattlefieldAndReturn(player1, new AlmsCollector()).setFaceDown(2, 2, Set.of(CardType.CREATURE));
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCards(gd, player2.getId(), 2));

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
    }
}
