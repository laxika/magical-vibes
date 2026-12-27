package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.testutil.LibraryHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DrawCardEffectHandlerTest extends AbstractPlayerInteractionHandlerTest {

    @Test
            @DisplayName("Draws the specified number of cards for the controller")
            void drawsSpecifiedAmount() {
                Card card = createCard("Divination");
                DrawCardEffect effect = new DrawCardEffect(3);
                StackEntry entry = createEntry(card, player1Id, List.of(effect));

                resolveEffect(gd, entry, effect);

                verify(drawService).resolveDrawCards(gd, player1Id, 3);
            }

            @Test
            @DisplayName("Draws 1 card for single draw")
            void drawsSingleCard() {
                Card card = createCard("Opt");
                DrawCardEffect effect = new DrawCardEffect(1);
                StackEntry entry = createEntry(card, player1Id, List.of(effect));

                resolveEffect(gd, entry, effect);

                verify(drawService).resolveDrawCards(gd, player1Id, 1);
            }

            @Test
            @DisplayName("Draws X cards based on the entry's xValue")
            void drawsXCards() {
                Card card = createCard("Stroke of Genius");
                DrawCardEffect effect = new DrawCardEffect(new XValue());
                StackEntry entry = createEntryWithXValue(card, player1Id, List.of(effect), 5);

                resolveEffect(gd, entry, effect);

                verify(drawService).resolveDrawCards(gd, player1Id, 5);
            }

            @Test
            @DisplayName("Draws nothing when X is 0")
            void drawsNothingWhenXIsZero() {
                Card card = createCard("Stroke of Genius");
                DrawCardEffect effect = new DrawCardEffect(new XValue());
                StackEntry entry = createEntryWithXValue(card, player1Id, List.of(effect), 0);

                resolveEffect(gd, entry, effect);

                verify(drawService).resolveDrawCards(gd, player1Id, 0);
            }

            @Test
            @DisplayName("CountersOnSource amount falls back to the source snapshot after the source left the battlefield")
            void countersOnSourceUsesSnapshotAfterSourceLeft() {
                Card card = createCard("Culling Dais");
                Permanent source = new Permanent(card);
                source.setCounterCount(CounterType.CHARGE, 3);
                DrawCardEffect effect = new DrawCardEffect(new CountersOnSource(CounterType.CHARGE));
                StackEntry entry = createTriggeredEntry(card, player1Id, List.of(effect), source.getId());
                entry.setSourcePermanentSnapshot(source);

                resolveEffect(gd, entry, effect);

                verify(drawService).resolveDrawCards(gd, player1Id, 3);
            }

            @Test
            @DisplayName("The target player draws, not the controller")
            void targetPlayerDraws() {
                Card card = createCard("Sign in Blood");
                DrawCardEffect effect = new DrawCardEffect(2, Subjects.targetPlayer());
                StackEntry entry = createEntryWithTarget(card, player1Id, List.of(effect), player2Id);

                resolveEffect(gd, entry, effect);

                verify(drawService).resolveDrawCards(gd, player2Id, 2);
                verify(drawService, never()).resolveDrawCards(eq(gd), eq(player1Id), anyInt());
            }

            @Test
            @DisplayName("The target player draws X cards from the entry's xValue")
            void targetPlayerDrawsXCards() {
                Card card = createCard("Blue Sun's Zenith");
                DrawCardEffect effect = new DrawCardEffect(new XValue(), Subjects.targetPlayer());
                StackEntry entry = createEntryWithXValueAndTarget(card, player1Id, List.of(effect), 4, player2Id);

                resolveEffect(gd, entry, effect);

                verify(drawService).resolveDrawCards(gd, player2Id, 4);
            }

            @Test
            @DisplayName("Each opponent of the triggering player draws; the triggering player does not")
            void opponentsOfTriggeringPlayerDraw() {
                Card card = createCard("Standstill");
                DrawCardEffect effect = new DrawCardEffect(3, Subjects.opponentsOf(Subjects.triggeringPlayer()));
                StackEntry entry = createTriggeredEntryWithTarget(card, player1Id, List.of(effect), player2Id, null);

                resolveEffect(gd, entry, effect);

                verify(drawService).resolveDrawCards(gd, player1Id, 3);
                verify(drawService, never()).resolveDrawCards(eq(gd), eq(player2Id), anyInt());
            }

    @Test
    @DisplayName("Each player draws the same number, starting with the active player (CR 101.4)")
    void eachPlayerDrawsInApnapOrder() {
        gd.activePlayerId = player2Id;
        Card card = createCard("Howling Mine");
        DrawCardEffect effect = new DrawCardEffect(2, Subjects.eachPlayer());

        resolveEffect(gd, createEntry(card, player1Id, List.of(effect)), effect);

        var order = inOrder(drawService);
        order.verify(drawService).resolveDrawCards(gd, player2Id, 2);
        order.verify(drawService).resolveDrawCards(gd, player1Id, 2);
    }

    @Test
    @DisplayName("The opponents draw in APNAP order, not in seating order (CR 101.4)")
    void opponentsDrawInApnapOrder() {
        UUID player3Id = UUID.randomUUID();
        gd.playerIds.add(player3Id);
        gd.orderedPlayerIds.add(player3Id);
        gd.playerHands.put(player3Id, new ArrayList<>());
        gd.activePlayerId = player3Id;
        Card card = createCard("Wingbright Thief");
        DrawCardEffect effect = new DrawCardEffect(1, Subjects.eachOpponent());

        resolveEffect(gd, createEntry(card, player1Id, List.of(effect)), effect);

        var order = inOrder(drawService);
        order.verify(drawService).resolveDrawCards(gd, player3Id, 1);
        order.verify(drawService).resolveDrawCards(gd, player2Id, 1);
        verify(drawService, never()).resolveDrawCards(eq(gd), eq(player1Id), anyInt());
    }

    @Test
    @DisplayName("An amount evaluated for each player counts each drawing player's own cards")
    void eachEvaluatedForReadsEachDrawingPlayer() {
        gd.playerHands.get(player1Id).addAll(List.of(createCard("Island"), createCard("Island")));
        gd.playerHands.get(player2Id).clear();
        Card card = createCard("Words of Wind");
        DrawCardEffect effect = DrawCardEffect.eachEvaluatedFor(new CardsInHand(CountScope.CONTROLLER),
                Subjects.eachPlayer());

        resolveEffect(gd, createEntry(card, player1Id, List.of(effect)), effect);

        verify(drawService).resolveDrawCards(gd, player1Id, gd.playerHands.get(player1Id).size());
        verify(drawService).resolveDrawCards(gd, player2Id, 0);
    }

    @Test
    @DisplayName("An amount per player is refused for a targeted player")
    void eachEvaluatedForRefusesATargetedPlayer() {
        assertThatThrownBy(() -> DrawCardEffect.eachEvaluatedFor(new CardsInHand(CountScope.CONTROLLER),
                Subjects.targetPlayer()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A draw step waiting for an answer is run again and then records the card drawn after it")
    void drawWaitingForAnAnswerRecordsTheCardWhenRunAgain() {
        Card top = givenLibraryTop();
        DrawCardEffect effect = new DrawCardEffect(1);
        StackEntry entry = createEntry(createCard("Sindbad"), player1Id, List.of(effect));
        doAnswer(invocation -> {
            gd.interaction.beginInteraction(new PendingInteraction.MayAbilityChoice(player1Id, GameText.plain("Abundance"), null));
            return null;
        }).when(drawService).resolveDrawCards(gd, player1Id, 1);
        gd.stepDepartureEffect = effect;

        resolveEffect(gd, entry, effect);

        assertThat(gd.rerunCurrentEffectAfterInteraction).isTrue();
        assertThat(entry.getDrawsAwaitingAnswer()).hasSize(1);
        assertThat(entry.getResolutionResults().outcome(StepKind.DRAW)).isEqualTo(StepOutcome.NONE);

        gd.interaction.clearAwaitingInput();
        draw(top, true);
        resolveEffect(gd, entry, effect);

        verify(drawService, times(1)).resolveDrawCards(gd, player1Id, 1);
        assertThat(gd.rerunCurrentEffectAfterInteraction).isFalse();
        assertThat(entry.getDrawsAwaitingAnswer()).isEmpty();
        StepOutcome outcome = entry.getResolutionResults().outcome(StepKind.DRAW);
        assertThat(outcome.objectIds()).containsExactly(top.getId());
        assertThat(outcome.movedCards()).extracting(MovedCard::cardId).containsExactly(top.getId());
    }

    @Test
    @DisplayName("A draw step whose replacement waits for an answer is the next instruction again, and records the card then")
    void drawWaitingForAReplacementRecordsTheCardAfterIt() {
        Card top = givenLibraryTop();
        DrawCardEffect effect = new DrawCardEffect(1);
        StackEntry entry = createEntry(createCard("Truce"), player1Id, List.of(effect));
        entry.setResolvingEffectIndex(0);
        StackEntry payload = createEntry(createCard("Zur's Weirding"), player1Id, List.of());
        payload.setDrawReplacement(true);
        doAnswer(invocation -> {
            gd.pendingEffectResolutionEntry = payload;
            gd.interaction.beginInteraction(new PendingInteraction.MayAbilityChoice(player1Id, GameText.plain("Pay 2 life?"), null));
            return null;
        }).when(drawService).resolveDrawCards(gd, player1Id, 1);
        gd.stepDepartureEffect = effect;

        resolveEffect(gd, entry, effect);

        assertThat(gd.rerunCurrentEffectAfterInteraction).isFalse();
        assertThat(entry.getEffectsToResolve()).containsExactly(effect, effect);
        assertThat(entry.getResolutionResults().outcome(StepKind.DRAW)).isEqualTo(StepOutcome.NONE);

        gd.interaction.clearAwaitingInput();
        gd.pendingEffectResolutionEntry = null;
        draw(top, true);
        entry.setResolvingEffectIndex(1);
        resolveEffect(gd, entry, effect);

        verify(drawService, times(1)).resolveDrawCards(gd, player1Id, 1);
        assertThat(entry.getDrawsAwaitingAnswer()).isEmpty();
        assertThat(entry.getResolutionResults().outcome(StepKind.DRAW).objectIds()).containsExactly(top.getId());
    }

    @Test
    @DisplayName("A draw a wrapper runs that waits for an answer records what was drawn so far and is not run again")
    void drawNotAStepIsNotRunAgain() {
        givenLibraryTop();
        DrawCardEffect effect = new DrawCardEffect(1);
        StackEntry entry = createEntry(createCard("Sindbad"), player1Id, List.of(effect));
        doAnswer(invocation -> {
            gd.interaction.beginInteraction(new PendingInteraction.MayAbilityChoice(player1Id, GameText.plain("Abundance"), null));
            return null;
        }).when(drawService).resolveDrawCards(gd, player1Id, 1);

        resolveEffect(gd, entry, effect);

        assertThat(gd.rerunCurrentEffectAfterInteraction).isFalse();
        assertThat(entry.getDrawsAwaitingAnswer()).isEmpty();
        assertThat(entry.getResolutionResults().outcome(StepKind.DRAW).amount()).isZero();
    }

    @Test
    @DisplayName("A card a replacement drew is drawn this way but is not \"that card\" of the draw (CR 121.6c)")
    void replacementDrawnCardIsNotThatCard() {
        Card top = givenLibraryTop();
        DrawCardEffect effect = new DrawCardEffect(1);
        StackEntry entry = createEntry(createCard("Sindbad"), player1Id, List.of(effect));
        doAnswer(invocation -> {
            draw(top, false);
            return null;
        }).when(drawService).resolveDrawCards(gd, player1Id, 1);

        resolveEffect(gd, entry, effect);

        StepOutcome outcome = entry.getResolutionResults().outcome(StepKind.DRAW);
        assertThat(outcome.objectIds()).containsExactly(top.getId());
        assertThat(outcome.movedCards()).isEmpty();
    }

    @Test
    @DisplayName("Every card drawn counts as drawn this resolution, but only an unreplaced draw is one an additional action acts on (CR 614.11b)")
    void onlyUnreplacedDrawsAreRecordedForAdditionalActions() {
        Card replacedDraw = createCard("Grizzly Bears");
        Card unreplacedDraw = createCard("Llanowar Elves");
        gd.playerDecks.put(player1Id, new ArrayList<>(List.of(replacedDraw, unreplacedDraw)));
        gd.playerHands.get(player1Id).clear();
        DrawCardEffect effect = new DrawCardEffect(2);
        StackEntry entry = createEntry(createCard("Sindbad"), player1Id, List.of(effect));
        doAnswer(invocation -> {
            draw(replacedDraw, false);
            draw(unreplacedDraw, true);
            return null;
        }).when(drawService).resolveDrawCards(gd, player1Id, 2);

        resolveEffect(gd, entry, effect);

        assertThat(entry.getDrawnCardIdsThisResolution())
                .containsExactly(replacedDraw.getId(), unreplacedDraw.getId());
        assertThat(entry.getUnreplacedDrawnCardIdsThisResolution()).containsExactly(unreplacedDraw.getId());
    }

    @Test
    @DisplayName("The cards drawn are counted for each player who drew")
    void countsWhatEachPlayerDrew() {
        Card top = givenLibraryTop();
        DrawCardEffect effect = new DrawCardEffect(1, Subjects.eachPlayer());
        StackEntry entry = createEntry(createCard("Howling Mine"), player1Id, List.of(effect));
        doAnswer(invocation -> {
            draw(top, true);
            return null;
        }).when(drawService).resolveDrawCards(gd, player1Id, 1);

        resolveEffect(gd, entry, effect);

        assertThat(entry.getResolutionResults().outcome(StepKind.DRAW).amountByPlayer())
                .containsOnly(java.util.Map.entry(player1Id, 1));
    }

    private Card givenLibraryTop() {
        Card top = createCard("Grizzly Bears");
        gd.playerDecks.put(player1Id, new ArrayList<>(List.of(top)));
        gd.playerHands.get(player1Id).clear();
        return top;
    }

    private void draw(Card card, boolean unreplaced) {
        gd.playerDecks.get(player1Id).remove(card);
        gd.playerHands.get(player1Id).add(card);
        LibraryHistoryFixtures.drewCard(gd, player1Id, card);
        if (unreplaced) {
            gd.turnRecords.replacementsAppliedToDraw.put(card.getId(), java.util.Set.of());
        }
    }
}
