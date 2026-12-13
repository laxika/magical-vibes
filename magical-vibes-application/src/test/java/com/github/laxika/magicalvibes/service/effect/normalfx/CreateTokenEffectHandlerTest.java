package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.m.MoonlitMeditation;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.replacement.TokenCreationEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.rules.ActionEvent;
import com.github.laxika.magicalvibes.model.rules.RulesEvent;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateTokenEffectHandlerTest {

    @Mock
    private PermanentControlSupport permanentControlSupport;
    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private AmountEvaluationService amountEvaluationService;
    @Mock
    private CreateTokenCopyOfTargetPermanentEffectHandler tokenCopyHandler;
    @Mock
    private CreateTokenCopyOfChosenCreatureEffectHandler chosenCreatureTokenCopyHandler;

    @Mock
    private EsixTokenReplacementSupport esixTokenReplacementSupport;
    @Mock
    private SubjectResolutionService subjectResolutionService;

    private CreateTokenEffectHandler handler;
    private GameData gd;
    private UUID playerId;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        gd.orderedPlayerIds.add(playerId);
        gd.playerIds.add(playerId);
        gd.playerBattlefields.put(playerId, Collections.synchronizedList(new ArrayList<>()));
        // "You": the resolving entry's controller, as the resolver answers it.
        org.mockito.Mockito.lenient().when(subjectResolutionService.players(any(), any(), any(), any()))
                .thenAnswer(invocation -> java.util.List.of(((StackEntry) invocation.getArgument(1)).getControllerId()));
        handler = new CreateTokenEffectHandler(
                permanentControlSupport, gameQueryService, amountEvaluationService, tokenCopyHandler,
                chosenCreatureTokenCopyHandler, esixTokenReplacementSupport, null, subjectResolutionService);
    }

    @Test
    @DisplayName("Passes the source card's set code into token creation")
    void passesSourceSetCode() {
        CreateTokenEffect effect = new CreateTokenEffect("Soldier", 1, 1, CardColor.WHITE,
                List.of(CardSubtype.SOLDIER), Set.of(), Set.of());
        Card source = new Card();
        source.setName("Raise the Alarm");
        source.setSetCode("M10");
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, source, playerId, "Raise the Alarm",
                List.of(effect), 0);

        when(amountEvaluationService.evaluate(eq(gd), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any())).thenReturn(1);
        when(permanentControlSupport.applyCreateToken(eq(gd), eq(playerId), eq(effect), eq(1), eq("M10"), eq(1), eq(1)))
                .thenReturn(List.of());

        handler.resolve(gd, entry, effect);

        verify(permanentControlSupport).applyCreateToken(gd, playerId, effect, 1, "M10", 1, 1);
    }

    @Test
    @DisplayName("Checks investigate triggers when creating Clue tokens")
    void checksInvestigateTriggersForClues() {
        CreateTokenEffect effect = CreateTokenEffect.ofClueToken(1);
        Card source = new Card();
        source.setName("Investigate");
        source.setSetCode("SOI");
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, source, playerId, "Investigate",
                List.of(effect), 0);

        when(amountEvaluationService.evaluate(eq(gd), eq(effect.amount()),
                org.mockito.ArgumentMatchers.any())).thenReturn(1);
        when(amountEvaluationService.evaluate(eq(gd), eq(effect.power()),
                org.mockito.ArgumentMatchers.any())).thenReturn(0);
        when(permanentControlSupport.applyCreateToken(eq(gd), eq(playerId), eq(effect), eq(1), eq("SOI"), eq(0), eq(0)))
                .thenReturn(List.of());

        handler.resolve(gd, entry, effect);

        assertThat(emitted(gd)).contains(new ActionEvent.Investigated(playerId, true));
    }

    @Test
    @DisplayName("A token controller other than you creates the tokens, investigates, and is offered the replacements")
    void otherTokenControllerCreatesInvestigatesAndIsOffered() {
        UUID opponentId = UUID.randomUUID();
        gd.orderedPlayerIds.add(opponentId);
        gd.playerIds.add(opponentId);
        gd.playerBattlefields.put(opponentId, Collections.synchronizedList(new ArrayList<>()));
        CreateTokenEffect effect = CreateTokenEffect.ofClueToken(1).forController(Subjects.targetPlayer());
        Card source = new Card();
        source.setName("Panther Pounce");
        source.setSetCode("MSH");
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, source, playerId, "Panther Pounce",
                List.of(effect), opponentId, (UUID) null);

        when(subjectResolutionService.players(gd, entry, effect, Subjects.targetPlayer()))
                .thenReturn(List.of(opponentId));
        when(amountEvaluationService.evaluate(eq(gd), eq(effect.amount()), any())).thenReturn(1);
        when(amountEvaluationService.evaluate(eq(gd), eq(effect.power()), any())).thenReturn(0);
        when(permanentControlSupport.applyCreateToken(eq(gd), eq(opponentId), eq(effect), eq(1), eq("MSH"), eq(0),
                eq(0))).thenReturn(List.of());

        handler.resolve(gd, entry, effect);

        // CR 111.2: the player who creates a token is its owner and controller.
        verify(permanentControlSupport).applyCreateToken(gd, opponentId, effect, 1, "MSH", 0, 0);
        verify(esixTokenReplacementSupport).offer(gd, opponentId, 1, 0, 0);
        assertThat(emitted(gd)).contains(new ActionEvent.Investigated(opponentId, true));
    }

    @Test
    @DisplayName("Offers Moonlit Meditation's replacement and resolves enchanted copies when accepted")
    void offersAndResolvesMoonlitMeditationReplacement() {
        Permanent enchanted = new Permanent(new Card());
        Permanent moonlit = new Permanent(new MoonlitMeditation());
        moonlit.setAttachedTo(enchanted.getId());
        gd.playerBattlefields.get(playerId).add(enchanted);
        gd.playerBattlefields.get(playerId).add(moonlit);

        CreateTokenEffect effect = new CreateTokenEffect("Soldier", 1, 1, CardColor.WHITE,
                List.of(CardSubtype.SOLDIER), Set.of(), Set.of());
        Card source = new Card();
        source.setName("Raise the Alarm");
        source.setSetCode("M10");
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, source, playerId, "Raise the Alarm",
                List.of(effect), 0);

        when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);
        when(esixTokenReplacementSupport.offerAttachedCopy(gd, playerId, 1, 1, 1)).thenAnswer(invocation -> {
            gd.pendingTokenCreationReplacement = new com.github.laxika.magicalvibes.model.PendingTokenCreationReplacement(
                    moonlit.getId(), 1, 1, 1, false, playerId);
            return true;
        });

        handler.resolve(gd, entry, effect);
        gd.resolvedMayAccepted = true;
        handler.resolve(gd, entry, effect);

        verify(tokenCopyHandler).createCopiesOfHost(eq(gd), eq(entry), eq(moonlit.getId()), eq(1), eq(playerId), any());
    }

    @Test
    @DisplayName("A creator who must order their replacements stops an each-player creation, which creates their ordered tokens and goes on with the next creator on the rerun")
    void eachPlayerCreationResumesWithTheOrderingCreator() {
        UUID opponentId = UUID.randomUUID();
        gd.orderedPlayerIds.add(opponentId);
        gd.playerIds.add(opponentId);
        gd.playerBattlefields.put(opponentId, Collections.synchronizedList(new ArrayList<>()));
        CreateTokenEffect effect = new CreateTokenEffect("Soldier", 1, 1, CardColor.WHITE,
                List.of(CardSubtype.SOLDIER), Set.of(), Set.of()).forController(Subjects.eachPlayer());
        Card source = new Card();
        source.setName("Each Player Soldiers");
        source.setSetCode("M10");
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, source, playerId, "Each Player Soldiers",
                List.of(effect), 0);
        gd.effectResolutionDepth = 1;
        gd.resolvingEntry = entry;
        TokenCreationEvent ordered = new TokenCreationEvent(playerId, 2, Set.of(), effect, 1, 1, "M10", List.of(),
                true);
        UUID orderedToken = UUID.randomUUID();
        Permanent orderedPermanent = new Permanent(new Card());

        when(subjectResolutionService.players(gd, entry, effect, Subjects.eachPlayer()))
                .thenReturn(List.of(playerId, opponentId));
        when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);
        when(permanentControlSupport.applyCreateToken(eq(gd), eq(playerId), eq(effect), eq(1), eq("M10"), eq(1),
                eq(1))).thenAnswer(invocation -> {
            if (gd.orderedTokenCreation != null) {
                // PermanentControlSupport creates the ordered event.
                gd.orderedTokenCreation = null;
                return List.of(orderedToken);
            }
            gd.interaction.beginInteraction(new PendingInteraction.ColorChoice(playerId, null, null,
                    new ChoiceContext.ReplacementEffectOrder(ordered, List.of(), List.of()),
                    List.of(), GameText.plain("Order")));
            return List.of();
        });
        when(permanentControlSupport.applyCreateToken(eq(gd), eq(opponentId), eq(effect), eq(1), eq("M10"), eq(1),
                eq(1))).thenReturn(List.of());
        when(gameQueryService.findPermanentController(gd, orderedToken)).thenReturn(playerId);

        handler.resolve(gd, entry, effect);

        verify(permanentControlSupport, never()).applyCreateToken(gd, opponentId, effect, 1, "M10", 1, 1);
        assertThat(gd.rerunCurrentEffectAfterInteraction).isTrue();

        gd.interaction.clearAwaitingInput();
        gd.orderedTokenCreation = ordered;
        handler.resolve(gd, entry, effect);

        verify(permanentControlSupport, times(2)).applyCreateToken(gd, playerId, effect, 1, "M10", 1, 1);
        verify(permanentControlSupport).applyCreateToken(gd, opponentId, effect, 1, "M10", 1, 1);
        assertThat(gd.rerunCurrentEffectAfterInteraction).isFalse();
        assertThat(entry.getCreatedPermanentIds()).containsExactly(orderedToken);
        assertThat(entry.getResolutionResults().outcome(com.github.laxika.magicalvibes.model.StepKind.CREATE_TOKEN)
                .objectIds()).containsExactly(orderedToken);
    }

    @Test
    @DisplayName("A creation resolved again after its creator ordered the replacements neither investigates nor offers a first-token replacement again")
    void orderedCreationDoesNotInvestigateOrOfferAgain() {
        CreateTokenEffect effect = CreateTokenEffect.ofClueToken(1);
        Card source = new Card();
        source.setName("Investigate");
        source.setSetCode("SOI");
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, source, playerId, "Investigate",
                List.of(effect), 0);
        gd.orderedTokenCreation = new TokenCreationEvent(playerId, 2, Set.of(), effect, 0, 0, "SOI", List.of(),
                false);
        gd.rerunCurrentEffectAfterInteraction = true;

        when(amountEvaluationService.evaluate(eq(gd), eq(effect.amount()), any())).thenReturn(1);
        when(amountEvaluationService.evaluate(eq(gd), eq(effect.power()), any())).thenReturn(0);
        when(permanentControlSupport.applyCreateToken(eq(gd), eq(playerId), eq(effect), eq(1), eq("SOI"), eq(0),
                eq(0))).thenReturn(List.of());

        handler.resolve(gd, entry, effect);

        verify(permanentControlSupport).applyCreateToken(gd, playerId, effect, 1, "SOI", 0, 0);
        verify(esixTokenReplacementSupport, never()).offer(any(), any(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt());
        verify(esixTokenReplacementSupport, never()).offerAttachedCopy(any(), any(),
                org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.anyInt());
        assertThat(emitted(gd)).isEmpty();
        assertThat(gd.rerunCurrentEffectAfterInteraction).isFalse();
    }

    /** The rules events emitted into {@code gameData} and not yet matched. */
    private static List<RulesEvent> emitted(GameData gameData) {
        return gameData.rulesEvents.pending().stream().flatMap(batch -> batch.events().stream()).toList();
    }
}
