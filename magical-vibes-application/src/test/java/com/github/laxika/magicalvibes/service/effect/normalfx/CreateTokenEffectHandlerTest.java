package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.cards.m.MoonlitMeditation;
import com.github.laxika.magicalvibes.model.Card;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
                chosenCreatureTokenCopyHandler, esixTokenReplacementSupport, subjectResolutionService);
    }

    @Test
    @DisplayName("Creates the tokens for the resolving entry, whose step they are")
    void createsForTheResolvingEntry() {
        CreateTokenEffect effect = CreateTokenEffect.creature("Soldier", 1, 1, CardColor.WHITE, CardSubtype.SOLDIER);
        Card source = new Card();
        source.setName("Raise the Alarm");
        source.setSetCode("M10");
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, source, playerId, "Raise the Alarm",
                List.of(effect), 0);

        when(amountEvaluationService.evaluate(eq(gd), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any())).thenReturn(1);
        
        handler.resolve(gd, entry, effect);

        verify(permanentControlSupport).createByStep(gd, entry, playerId, effect, 1, 1, 1, null);
    }

    @Test
    @DisplayName("Checks investigate triggers when creating Clue tokens")
    void checksInvestigateTriggersForClues() {
        CreateTokenEffect effect = CreateTokenEffect.investigate(1);
        Card source = new Card();
        source.setName("Investigate");
        source.setSetCode("SOI");
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, source, playerId, "Investigate",
                List.of(effect), 0);

        when(amountEvaluationService.evaluate(eq(gd), eq(effect.amount()),
                org.mockito.ArgumentMatchers.any())).thenReturn(1);
        when(amountEvaluationService.evaluate(eq(gd), eq(effect.profile().power()),
                org.mockito.ArgumentMatchers.any())).thenReturn(0);
        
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
        CreateTokenEffect effect = CreateTokenEffect.investigate(1).forController(Subjects.targetPlayer());
        Card source = new Card();
        source.setName("Panther Pounce");
        source.setSetCode("MSH");
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, source, playerId, "Panther Pounce",
                List.of(effect), opponentId, (UUID) null);

        when(subjectResolutionService.players(gd, entry, effect, Subjects.targetPlayer()))
                .thenReturn(List.of(opponentId));
        when(amountEvaluationService.evaluate(eq(gd), eq(effect.amount()), any())).thenReturn(1);
        when(amountEvaluationService.evaluate(eq(gd), eq(effect.profile().power()), any())).thenReturn(0);
        
        handler.resolve(gd, entry, effect);

        // CR 111.2: the player who creates a token is its owner and controller.
        verify(permanentControlSupport).createByStep(gd, entry, opponentId, effect, 1, 0, 0, null);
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

        CreateTokenEffect effect = CreateTokenEffect.creature("Soldier", 1, 1, CardColor.WHITE, CardSubtype.SOLDIER);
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
    @DisplayName("Each player's creation is a step of its own, with the amounts read for all of them before the first")
    void eachPlayerCreatesInTheirOwnStep() {
        UUID opponentId = UUID.randomUUID();
        CreateTokenEffect effect = CreateTokenEffect.creature("Soldier", 1, 1, CardColor.WHITE, CardSubtype.SOLDIER)
                .withAmount(new XValue()).forController(Subjects.eachPlayer());
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), playerId, "Each Player Soldiers",
                List.of(effect), 0);
        entry.setResolvingEffectIndex(0);

        when(subjectResolutionService.players(gd, entry, effect, Subjects.eachPlayer()))
                .thenReturn(List.of(playerId, opponentId));
        when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);
        when(amountEvaluationService.evaluate(eq(gd), eq(new XValue()), any())).thenReturn(3, 4);

        handler.resolve(gd, entry, effect);

        assertThat(entry.getEffectsToResolve()).containsExactly(effect,
                effect.withAmount(3).forController(Subjects.player(playerId)),
                effect.withAmount(4).forController(Subjects.player(opponentId)),
                new RepeatEffect(new RepeatEffect.AddingUpEnds(StepKind.CREATE_TOKEN), null));
        verifyNoInteractions(permanentControlSupport);
    }

    /** The rules events emitted into {@code gameData} and not yet matched. */
    private static List<RulesEvent> emitted(GameData gameData) {
        return gameData.rulesEvents.pending().stream().flatMap(batch -> batch.events().stream()).toList();
    }
}
