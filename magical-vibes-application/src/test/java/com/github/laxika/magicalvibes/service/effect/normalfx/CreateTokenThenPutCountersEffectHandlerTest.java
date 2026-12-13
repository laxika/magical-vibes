package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenThenPutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.replacement.TokenCreationEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateTokenThenPutCountersEffectHandlerTest {

    @Mock
    private PermanentControlSupport permanentControlSupport;
    @Mock
    private PermanentCounterSupport permanentCounterSupport;
    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private AmountEvaluationService amountEvaluationService;
    @Mock
    private SubjectResolutionService subjectResolutionService;

    private CreateTokenThenPutCountersEffectHandler handler;
    private GameData gd;
    private UUID playerId;
    private UUID opponentId;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        opponentId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        for (UUID id : List.of(playerId, opponentId)) {
            gd.orderedPlayerIds.add(id);
            gd.playerIds.add(id);
            gd.playerBattlefields.put(id, Collections.synchronizedList(new ArrayList<>()));
        }
        handler = new CreateTokenThenPutCountersEffectHandler(permanentControlSupport, permanentCounterSupport,
                gameQueryService, amountEvaluationService, subjectResolutionService);
    }

    @Test
    @DisplayName("A creation resolved again after a player ordered the replacements uses the counter amounts read the first time")
    void rerunUsesTheAmountsReadTheFirstTime() {
        CreateTokenEffect token = new CreateTokenEffect("Fractal", 0, 0, CardColor.GREEN,
                List.of(CardSubtype.FRACTAL), Set.of(), Set.of()).forController(Subjects.eachPlayer());
        CreateTokenThenPutCountersEffect effect =
                new CreateTokenThenPutCountersEffect(token, CounterType.PLUS_ONE_PLUS_ONE, new Fixed(3));
        Card source = new Card();
        source.setName("Fractals");
        source.setSetCode("C21");
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, source, playerId, "Fractals",
                List.of(effect), 0);
        gd.effectResolutionDepth = 1;
        gd.resolvingEntry = entry;
        TokenCreationEvent ordered = new TokenCreationEvent(opponentId, 2, Set.of(), token, 0, 0, "C21", List.of(),
                true);
        UUID playerToken = UUID.randomUUID();
        UUID opponentToken = UUID.randomUUID();
        Permanent playerPermanent = new Permanent(new Card());
        Permanent opponentPermanent = new Permanent(new Card());

        when(subjectResolutionService.players(gd, entry, effect, Subjects.eachPlayer()))
                .thenReturn(List.of(playerId, opponentId));
        // The amount the game would give if it were read again once the opponent has answered.
        when(amountEvaluationService.evaluate(eq(gd), eq(effect.amount()), any())).thenReturn(3, 3, 7, 7);
        when(permanentControlSupport.applyCreateToken(gd, playerId, token, "C21")).thenReturn(List.of(playerToken));
        when(permanentControlSupport.applyCreateToken(gd, opponentId, token, "C21")).thenAnswer(invocation -> {
            if (gd.orderedTokenCreation != null) {
                gd.orderedTokenCreation = null;
                return List.of(opponentToken);
            }
            gd.interaction.beginInteraction(new PendingInteraction.ColorChoice(opponentId, null, null,
                    new ChoiceContext.ReplacementEffectOrder(ordered, List.of(), List.of()),
                    List.of(), GameText.plain("Order")));
            return List.of();
        });
        org.mockito.Mockito.lenient().when(gameQueryService.findPermanentById(gd, playerToken))
                .thenReturn(playerPermanent);
        org.mockito.Mockito.lenient().when(gameQueryService.findPermanentById(gd, opponentToken))
                .thenReturn(opponentPermanent);

        handler.resolve(gd, entry, effect);

        assertThat(gd.rerunCurrentEffectAfterInteraction).isTrue();

        gd.interaction.clearAwaitingInput();
        gd.orderedTokenCreation = ordered;
        handler.resolve(gd, entry, effect);

        verify(permanentCounterSupport).placeCounterOnPermanentForPlayer(
                gd, entry, playerPermanent, CounterType.PLUS_ONE_PLUS_ONE, 3, playerId);
        verify(permanentCounterSupport).placeCounterOnPermanentForPlayer(
                gd, entry, opponentPermanent, CounterType.PLUS_ONE_PLUS_ONE, 3, opponentId);
        verify(permanentCounterSupport, never()).placeCounterOnPermanentForPlayer(
                any(), any(), any(), any(), eq(7), any());
        assertThat(entry.getCreatedPermanentIds()).containsExactly(playerToken, opponentToken);
        assertThat(gd.rerunCurrentEffectAfterInteraction).isFalse();
    }

    @Test
    @DisplayName("Puts no counters on any token until every player's tokens are created")
    void noCountersWhileAPlayerStillHasToCreate() {
        CreateTokenEffect token = new CreateTokenEffect("Fractal", 0, 0, CardColor.GREEN,
                List.of(CardSubtype.FRACTAL), Set.of(), Set.of()).forController(Subjects.eachPlayer());
        CreateTokenThenPutCountersEffect effect =
                new CreateTokenThenPutCountersEffect(token, CounterType.PLUS_ONE_PLUS_ONE, new Fixed(3));
        Card source = new Card();
        source.setName("Fractals");
        source.setSetCode("C21");
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, source, playerId, "Fractals",
                List.of(effect), 0);
        gd.effectResolutionDepth = 1;
        gd.resolvingEntry = entry;
        TokenCreationEvent ordered = new TokenCreationEvent(opponentId, 2, Set.of(), token, 0, 0, "C21", List.of(),
                true);

        when(subjectResolutionService.players(gd, entry, effect, Subjects.eachPlayer()))
                .thenReturn(List.of(playerId, opponentId));
        UUID playerToken = UUID.randomUUID();
        when(amountEvaluationService.evaluate(eq(gd), eq(effect.amount()), any())).thenReturn(3);
        when(permanentControlSupport.applyCreateToken(gd, playerId, token, "C21")).thenReturn(List.of(playerToken));
        org.mockito.Mockito.lenient().when(gameQueryService.findPermanentById(gd, playerToken))
                .thenReturn(new Permanent(new Card()));
        when(permanentControlSupport.applyCreateToken(gd, opponentId, token, "C21")).thenAnswer(invocation -> {
            gd.interaction.beginInteraction(new PendingInteraction.ColorChoice(opponentId, null, null,
                    new ChoiceContext.ReplacementEffectOrder(ordered, List.of(), List.of()),
                    List.of(), GameText.plain("Order")));
            return List.of();
        });

        handler.resolve(gd, entry, effect);

        verify(permanentCounterSupport, never()).placeCounterOnPermanentForPlayer(
                any(), any(), any(), any(), anyInt(), any());
        assertThat(gd.rerunCurrentEffectAfterInteraction).isTrue();
    }
}
