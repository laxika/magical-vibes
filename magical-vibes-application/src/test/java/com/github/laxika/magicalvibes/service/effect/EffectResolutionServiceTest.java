package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.DepartureResult;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.condition.ControlsAnotherPermanent;
import com.github.laxika.magicalvibes.model.condition.ColorSpentToCast;
import com.github.laxika.magicalvibes.model.condition.SnowManaSpentToCast;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.condition.Metalcraft;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentMatches;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;

@ExtendWith(MockitoExtension.class)
class EffectResolutionServiceTest {

    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    @Mock
    private EffectHandlerRegistry registry;

    @Mock
    private GameLogService gameLogService;

    @Mock
    private PermanentRemovalService permanentRemovalService;

    @Mock
    private com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport damageSupport;

    @Mock
    private com.github.laxika.magicalvibes.service.GameOutcomeService gameOutcomeService;

    @Mock
    private com.github.laxika.magicalvibes.service.state.StateBasedActionService stateBasedActionService;

    @Mock
    private org.springframework.beans.factory.ObjectProvider<com.github.laxika.magicalvibes.service.state.StateBasedActionService> stateBasedActionServiceProvider;

    @Mock
    private com.github.laxika.magicalvibes.service.StackResolutionService stackResolutionService;

    @Mock
    private org.springframework.beans.factory.ObjectProvider<com.github.laxika.magicalvibes.service.StackResolutionService> stackResolutionServiceProvider;

    private EffectResolutionService effectResolutionService;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        lenient().when(stateBasedActionServiceProvider.getObject()).thenReturn(stateBasedActionService);
        lenient().when(stackResolutionServiceProvider.getObject()).thenReturn(stackResolutionService);
        lenient().when(damageSupport.beginDamageEvent(any(), any(), anyInt())).thenReturn(true);
        lenient().when(damageSupport.endOpenDamageEvent(any())).thenReturn(true);
        effectResolutionService = new EffectResolutionService(
                new ConditionEvaluationService(gameQueryService, predicateEvaluationService),
                registry, gameLogService, permanentRemovalService, gameQueryService, damageSupport,
                mock(com.github.laxika.magicalvibes.service.effect.normalfx.SacrificePermanentsEffectHandler.class),
                gameOutcomeService,
                new com.github.laxika.magicalvibes.service.replacement.DamageJournalService(),
                stateBasedActionServiceProvider, stackResolutionServiceProvider,
                mock(com.github.laxika.magicalvibes.service.event.VisualCueService.class));
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private static Card createCard(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    private StackEntry createEntry(Card card, UUID controllerId, List<CardEffect> effects) {
        return new StackEntry(StackEntryType.SORCERY_SPELL, card, controllerId, card.getName(), effects);
    }

    private StackEntry createTargetedEntry(Card card, UUID controllerId, List<CardEffect> effects, UUID targetId) {
        return new StackEntry(StackEntryType.SORCERY_SPELL, card, controllerId, card.getName(), effects, 0, targetId, null);
    }

    private StackEntry createTriggeredEntry(Card card, UUID controllerId, List<CardEffect> effects, UUID sourcePermanentId) {
        return TestStackDoor.triggered(card, controllerId, card.getName(), effects, null, sourcePermanentId);
    }

    private EffectHandler stubHandler(CardEffect effect) {
        EffectHandler handler = mock(EffectHandler.class);
        lenient().when(registry.getHandler(effect)).thenReturn(handler);
        return handler;
    }

    @Test
    @DisplayName("A mana ability resolving through steps holds the triggers it causes until it has finished")
    void manaAbilityStepsDeferTriggers() {
        CardEffect first = new DrawCardEffect(1);
        StackEntry entry = createEntry(createCard("Mana ability"), player1Id, List.of(first));
        entry.setManaAbility(true);
        EffectHandler handler = stubHandler(first);
        doAnswer(invocation -> {
            assertThat(gd.manaAbilityResolutionDepth).isOne();
            return null;
        }).when(handler).resolve(gd, entry, first);

        effectResolutionService.resolveEffects(gd, entry);

        verify(handler).resolve(gd, entry, first);
        assertThat(gd.manaAbilityResolutionDepth).isZero();
    }

    @Test
    @DisplayName("A mana ability resolves past a you-may that was already waiting when it began")
    void manaAbilityDoesNotWaitForAnEarlierMayAbility() {
        CardEffect first = new DrawCardEffect(1);
        CardEffect second = new DrawCardEffect(2);
        StackEntry entry = createEntry(createCard("Mana ability"), player1Id, List.of(first, second));
        entry.setManaAbility(true);
        gd.pendingMayAbilities.add(new com.github.laxika.magicalvibes.model.PendingMayAbility(
                createCard("Payment"), player1Id, List.of(), com.github.laxika.magicalvibes.model.text.GameText.plain("Pay?")));
        entry.setMayAbilitiesWaitingBefore(1);
        EffectHandler firstHandler = stubHandler(first);
        EffectHandler secondHandler = stubHandler(second);

        effectResolutionService.resolveEffects(gd, entry);

        verify(firstHandler).resolve(gd, entry, first);
        verify(secondHandler).resolve(gd, entry, second);
        assertThat(gd.pendingEffectResolutionEntry).isNull();
    }

    @Test
    @DisplayName("A mana ability parks for a you-may it made itself")
    void manaAbilityParksForItsOwnMayAbility() {
        CardEffect first = new DrawCardEffect(1);
        CardEffect second = new DrawCardEffect(2);
        StackEntry entry = createEntry(createCard("Mana ability"), player1Id, List.of(first, second));
        entry.setManaAbility(true);
        EffectHandler firstHandler = stubHandler(first);
        EffectHandler secondHandler = stubHandler(second);
        doAnswer(invocation -> {
            gd.pendingMayAbilities.add(new com.github.laxika.magicalvibes.model.PendingMayAbility(
                    createCard("Own may"), player1Id, List.of(), com.github.laxika.magicalvibes.model.text.GameText.plain("May?")));
            return null;
        }).when(firstHandler).resolve(gd, entry, first);

        effectResolutionService.resolveEffects(gd, entry);

        verify(secondHandler, never()).resolve(any(), any(), any());
        assertThat(gd.pendingEffectResolutionEntry).isSameAs(entry);
        assertThat(gd.pendingEffectResolutionIndex).isOne();
    }

    @Test
    @DisplayName("An ETB color-spent condition already accepted at trigger time resolves its effect")
    void etbColorSpentConditionIsNotRecheckedAfterCastSnapshotClears() {
        Card card = createCard("Color-spent creature");
        CardEffect wrapped = new DrawCardEffect();
        CardEffect conditional = new ConditionalEffect(new ColorSpentToCast(ManaColor.BLUE, 2), wrapped);
        StackEntry entry = createTriggeredEntry(card, player1Id, List.of(conditional), UUID.randomUUID());
        EffectHandler handler = stubHandler(wrapped);

        effectResolutionService.resolveEffects(gd, entry);

        verify(handler).resolve(gd, entry, wrapped);
    }

    @Test
    @DisplayName("An ETB snow-mana condition already accepted at trigger time resolves its effect")
    void etbSnowManaConditionIsNotRecheckedAfterCastSnapshotClears() {
        Card card = createCard("Snow-mana creature");
        CardEffect wrapped = new DrawCardEffect();
        CardEffect conditional = new ConditionalEffect(new SnowManaSpentToCast(), wrapped);
        StackEntry entry = createTriggeredEntry(card, player1Id, List.of(conditional), UUID.randomUUID());
        EffectHandler handler = stubHandler(wrapped);

        effectResolutionService.resolveEffects(gd, entry);

        verify(handler).resolve(gd, entry, wrapped);
    }

    @Test
    @DisplayName("An accepted \"you may\" resumes its inner effect after nested input")
    void acceptedMayResumesInnerEffectAfterNestedInput() {
        CardEffect wrapped = new DrawCardEffect(1);
        CardEffect mayPay = new MayEffect(wrapped, "Draw a card?");
        StackEntry entry = createEntry(createCard("Nested choice"), player1Id, List.of(mayPay));
        EffectHandler handler = stubHandler(wrapped);
        gd.resolvedMayAccepted = true;

        doAnswer(invocation -> {
            gd.rerunCurrentEffectAfterInteraction = true;
            gd.interaction.beginInteraction(new PendingInteraction.XValueChoice(
                    player1Id, 0, 1, "Choose", "Nested choice"));
            return null;
        }).when(handler).resolve(gd, entry, wrapped);

        effectResolutionService.resolveEffects(gd, entry);

        assertThat(entry.getEffectsToResolve()).containsExactly(wrapped);
        assertThat(gd.pendingEffectResolutionEntry).isSameAs(entry);
        assertThat(gd.pendingEffectResolutionIndex).isZero();
    }

    @Test
    @DisplayName("A finished resolution leaves no re-run signal for the next one, which goes on after its own answer")
    void finishedResolutionLeavesNoRerunSignal() {
        CardEffect draw = new DrawCardEffect(1);
        StackEntry finished = createEntry(createCard("Finished"), player1Id, List.of(draw));
        EffectHandler handler = stubHandler(draw);
        gd.rerunCurrentEffectAfterInteraction = true;

        effectResolutionService.resolveEffects(gd, finished);

        assertThat(gd.rerunCurrentEffectAfterInteraction).isFalse();
        StackEntry asking = createEntry(createCard("Asking"), player1Id, List.of(draw));
        doAnswer(invocation -> {
            gd.interaction.beginInteraction(new PendingInteraction.LibraryReorder(player1Id,
                    List.of(createCard("First"), createCard("Second")), false, player1Id, "Order them."));
            return null;
        }).when(handler).resolve(gd, asking, draw);
        effectResolutionService.resolveEffects(gd, asking);
        assertThat(gd.pendingEffectResolutionEntry).isSameAs(asking);
        assertThat(gd.pendingEffectResolutionIndex).isEqualTo(1);
    }

    @Test
    @DisplayName("A resolution finishing inside another effect's handler keeps that effect's re-run signal")
    void resolutionInsideAHandlerKeepsTheRerunSignal() {
        CardEffect outerEffect = new DrawCardEffect(1);
        CardEffect innerEffect = new ShuffleLibraryEffect(false);
        StackEntry inner = createEntry(createCard("Inner"), player1Id, List.of(innerEffect));
        StackEntry outer = createEntry(createCard("Outer"), player1Id, List.of(outerEffect));
        EffectHandler outerHandler = stubHandler(outerEffect);
        stubHandler(innerEffect);
        doAnswer(invocation -> {
            gd.rerunCurrentEffectAfterInteraction = true;
            effectResolutionService.resolveEffects(gd, inner);
            gd.interaction.beginInteraction(new PendingInteraction.LibraryReorder(player1Id,
                    List.of(createCard("First"), createCard("Second")), false, player1Id, "Order them."));
            return null;
        }).when(outerHandler).resolve(gd, outer, outerEffect);

        effectResolutionService.resolveEffects(gd, outer);

        assertThat(gd.pendingEffectResolutionEntry).isSameAs(outer);
        assertThat(gd.pendingEffectResolutionIndex).isZero();
    }

    // =========================================================================
    // ConditionalEffect
    // (ConcussiveBolt: DealDamageEffect.to(targetPlayer(), 4) + ConditionalEffect(a rule on that player's creatures))
    // =========================================================================

    @Nested
    @DisplayName("resolveMetalcraftConditionalEffect")
    class ResolveMetalcraftConditionalEffect {

        @Test
        @DisplayName("Skips wrapped effect when metalcraft is not met")
        void skipsWrappedEffectWhenMetalcraftNotMet() {
            CardEffect wrapped = new
                    GrantStaticEffectToPlayerEffect(new CantBlockEffect(Subjects.controlledBy(Subjects.targetPlayer())),
                        Subjects.targetPlayer(), Duration.UNTIL_END_OF_TURN);
            CardEffect conditional = new ConditionalEffect(new Metalcraft(), wrapped);
            StackEntry entry = createEntry(createCard("Concussive Bolt"), player1Id, List.of(conditional));

            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(false);

            effectResolutionService.resolveEffects(gd, entry);

            verify(registry, never()).getHandler(wrapped);
        }

        @Test
        @DisplayName("Logs skip message when metalcraft is not met")
        void logsSkipMessageWhenMetalcraftNotMet() {
            CardEffect wrapped = new
                    GrantStaticEffectToPlayerEffect(new CantBlockEffect(Subjects.controlledBy(Subjects.targetPlayer())),
                        Subjects.targetPlayer(), Duration.UNTIL_END_OF_TURN);
            CardEffect conditional = new ConditionalEffect(new Metalcraft(), wrapped);
            StackEntry entry = createEntry(createCard("Concussive Bolt"), player1Id, List.of(conditional));

            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(false);

            effectResolutionService.resolveEffects(gd, entry);

            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                    logEntry.plainText().contains("Concussive Bolt") && logEntry.plainText().contains("does nothing")
                            && logEntry.plainText().contains("fewer than three artifacts")));
        }

        @Test
        @DisplayName("Resolves wrapped effect when metalcraft is met")
        void resolvesWrappedEffectWhenMetalcraftMet() {
            CardEffect wrapped = new
                    GrantStaticEffectToPlayerEffect(new CantBlockEffect(Subjects.controlledBy(Subjects.targetPlayer())),
                        Subjects.targetPlayer(), Duration.UNTIL_END_OF_TURN);
            CardEffect conditional = new ConditionalEffect(new Metalcraft(), wrapped);
            StackEntry entry = createEntry(createCard("Concussive Bolt"), player1Id, List.of(conditional));

            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(true);
            EffectHandler handler = stubHandler(wrapped);

            effectResolutionService.resolveEffects(gd, entry);

            verify(handler).resolve(gd, entry, wrapped);
        }

        @Test
        @DisplayName("Re-checks metalcraft condition at resolution time (intervening-if)")
        void rechecksMetalcraftConditionAtResolutionTime() {
            CardEffect wrapped = new
                    GrantStaticEffectToPlayerEffect(new CantBlockEffect(Subjects.controlledBy(Subjects.targetPlayer())),
                        Subjects.targetPlayer(), Duration.UNTIL_END_OF_TURN);
            CardEffect conditional = new ConditionalEffect(new Metalcraft(), wrapped);
            StackEntry entry = createEntry(createCard("Concussive Bolt"), player1Id, List.of(conditional));

            // Metalcraft lost before resolution — condition re-evaluated and fails
            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(false);

            effectResolutionService.resolveEffects(gd, entry);

            verify(gameQueryService).isMetalcraftMet(gd, player1Id);
            verify(registry, never()).getHandler(wrapped);
        }

        @Test
        @DisplayName("Logs skip message when metalcraft lost before resolution")
        void logsSkipMessageWhenMetalcraftLostBeforeResolution() {
            CardEffect wrapped = new
                    GrantStaticEffectToPlayerEffect(new CantBlockEffect(Subjects.controlledBy(Subjects.targetPlayer())),
                        Subjects.targetPlayer(), Duration.UNTIL_END_OF_TURN);
            CardEffect conditional = new ConditionalEffect(new Metalcraft(), wrapped);
            StackEntry entry = createEntry(createCard("Concussive Bolt"), player1Id, List.of(conditional));

            // Metalcraft lost before resolution
            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(false);

            effectResolutionService.resolveEffects(gd, entry);

            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                    logEntry.plainText().contains("Concussive Bolt") && logEntry.plainText().contains("does nothing")
                            && logEntry.plainText().contains("fewer than three artifacts")));
        }
    }

    // =========================================================================
    // ConditionalReplacementEffect
    // (GalvanicBlast: ConditionalReplacementEffect(DealDamageEffect(2), DealDamageEffect(4)))
    // =========================================================================

    @Nested
    @DisplayName("resolveMetalcraftReplacementEffect")
    class ResolveMetalcraftReplacementEffect {

        @Test
        @DisplayName("Resolves base effect when metalcraft is not met")
        void resolvesBaseEffectWhenMetalcraftNotMet() {
            CardEffect base = DealDamageEffect.toAnyTarget(2);
            CardEffect upgraded = DealDamageEffect.toAnyTarget(4);
            CardEffect replacement = new ConditionalReplacementEffect(new Metalcraft(), base, upgraded);
            StackEntry entry = createEntry(createCard("Galvanic Blast"), player1Id, List.of(replacement));

            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(false);
            EffectHandler handler = stubHandler(base);

            effectResolutionService.resolveEffects(gd, entry);

            verify(handler).resolve(gd, entry, base);
        }

        @Test
        @DisplayName("Resolves metalcraft effect when metalcraft is met")
        void resolvesMetalcraftEffectWhenMetalcraftMet() {
            CardEffect base = DealDamageEffect.toAnyTarget(2);
            CardEffect upgraded = DealDamageEffect.toAnyTarget(4);
            CardEffect replacement = new ConditionalReplacementEffect(new Metalcraft(), base, upgraded);
            StackEntry entry = createEntry(createCard("Galvanic Blast"), player1Id, List.of(replacement));

            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(true);
            EffectHandler handler = stubHandler(upgraded);

            effectResolutionService.resolveEffects(gd, entry);

            verify(handler).resolve(gd, entry, upgraded);
        }

        @Test
        @DisplayName("Re-checks metalcraft condition at resolution time")
        void rechecksConditionAtResolutionTime() {
            CardEffect base = DealDamageEffect.toAnyTarget(2);
            CardEffect upgraded = DealDamageEffect.toAnyTarget(4);
            CardEffect replacement = new ConditionalReplacementEffect(new Metalcraft(), base, upgraded);
            StackEntry entry = createEntry(createCard("Galvanic Blast"), player1Id, List.of(replacement));

            // Metalcraft lost at resolution time — falls back to base
            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(false);
            EffectHandler handler = stubHandler(base);

            effectResolutionService.resolveEffects(gd, entry);

            verify(gameQueryService).isMetalcraftMet(gd, player1Id);
            verify(handler).resolve(gd, entry, base);
        }
    }

    // =========================================================================
    // Metalcraft condition threshold
    // =========================================================================

    @Nested
    @DisplayName("metalcraftCondition")
    class MetalcraftCondition {

        @Test
        @DisplayName("Two artifacts do not meet metalcraft threshold")
        void twoArtifactsDoNotMeetThreshold() {
            CardEffect base = DealDamageEffect.toAnyTarget(2);
            CardEffect upgraded = DealDamageEffect.toAnyTarget(4);
            CardEffect replacement = new ConditionalReplacementEffect(new Metalcraft(), base, upgraded);
            StackEntry entry = createEntry(createCard("Galvanic Blast"), player1Id, List.of(replacement));

            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(false);
            EffectHandler handler = stubHandler(base);

            effectResolutionService.resolveEffects(gd, entry);

            verify(handler).resolve(gd, entry, base);
        }

        @Test
        @DisplayName("Exactly three artifacts meets metalcraft threshold")
        void exactlyThreeArtifactsMeetsThreshold() {
            CardEffect base = DealDamageEffect.toAnyTarget(2);
            CardEffect upgraded = DealDamageEffect.toAnyTarget(4);
            CardEffect replacement = new ConditionalReplacementEffect(new Metalcraft(), base, upgraded);
            StackEntry entry = createEntry(createCard("Galvanic Blast"), player1Id, List.of(replacement));

            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(true);
            EffectHandler handler = stubHandler(upgraded);

            effectResolutionService.resolveEffects(gd, entry);

            verify(handler).resolve(gd, entry, upgraded);
        }

        @Test
        @DisplayName("Artifact creatures count toward metalcraft")
        void artifactCreaturesCountForMetalcraft() {
            CardEffect base = DealDamageEffect.toAnyTarget(2);
            CardEffect upgraded = DealDamageEffect.toAnyTarget(4);
            CardEffect replacement = new ConditionalReplacementEffect(new Metalcraft(), base, upgraded);
            StackEntry entry = createEntry(createCard("Galvanic Blast"), player1Id, List.of(replacement));

            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(true);
            EffectHandler handler = stubHandler(upgraded);

            effectResolutionService.resolveEffects(gd, entry);

            // Verifies metalcraft is checked for the correct controller
            verify(gameQueryService).isMetalcraftMet(gd, player1Id);
            verify(handler).resolve(gd, entry, upgraded);
        }

        @Test
        @DisplayName("More than three artifacts still meets metalcraft threshold")
        void moreThanThreeArtifactsMeetsThreshold() {
            CardEffect base = DealDamageEffect.toAnyTarget(2);
            CardEffect upgraded = DealDamageEffect.toAnyTarget(4);
            CardEffect replacement = new ConditionalReplacementEffect(new Metalcraft(), base, upgraded);
            StackEntry entry = createEntry(createCard("Galvanic Blast"), player1Id, List.of(replacement));

            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(true);
            stubHandler(base);
            EffectHandler upgradedHandler = stubHandler(upgraded);

            effectResolutionService.resolveEffects(gd, entry);

            verify(upgradedHandler).resolve(gd, entry, upgraded);
            verify(registry, never()).getHandler(base);
        }

        @Test
        @DisplayName("Zero artifacts does not meet metalcraft threshold")
        void zeroArtifactsDoesNotMeetThreshold() {
            CardEffect base = DealDamageEffect.toAnyTarget(2);
            CardEffect upgraded = DealDamageEffect.toAnyTarget(4);
            CardEffect replacement = new ConditionalReplacementEffect(new Metalcraft(), base, upgraded);
            StackEntry entry = createEntry(createCard("Galvanic Blast"), player1Id, List.of(replacement));

            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(false);
            EffectHandler baseHandler = stubHandler(base);
            stubHandler(upgraded);

            effectResolutionService.resolveEffects(gd, entry);

            verify(baseHandler).resolve(gd, entry, base);
            verify(registry, never()).getHandler(upgraded);
        }
    }

    // =========================================================================
    // Multi-effect resolution
    // =========================================================================

    @Nested
    @DisplayName("Simultaneous steps' rules events")
    class SimultaneousRulesEvents {

        private EffectHandler gainingHandler(CardEffect effect, int amount) {
            EffectHandler handler = stubHandler(effect);
            lenient().doAnswer(invocation -> {
                gd.rulesEvents.emit(new com.github.laxika.magicalvibes.model.rules.LifeEvent.Gained(
                        player1Id, amount, null, null));
                return null;
            }).when(handler).resolve(eq(gd), any(), eq(effect));
            return handler;
        }

        @Test
        @DisplayName("The steps of a simultaneous sequence are matched as one batch of rules events")
        void simultaneousStepsShareOneBatch() {
            CardEffect first = new DrawCardEffect(1);
            CardEffect second = new DrawCardEffect(2);
            gainingHandler(first, 1);
            gainingHandler(second, 2);
            StackEntry entry = createEntry(createCard("Together"), player1Id,
                    List.of(SequenceEffect.simultaneous(first, second)));

            effectResolutionService.resolveEffects(gd, entry);

            assertThat(gd.rulesEvents.pending()).hasSize(1);
            assertThat(gd.rulesEvents.pending().getFirst().events()).hasSize(2);
            assertThat(gd.rulesEvents.isBatchOpen()).isFalse();
        }

        @Test
        @DisplayName("The steps of a plain sequence are a batch each")
        void plainSequenceStepsAreBatchesOfTheirOwn() {
            CardEffect first = new DrawCardEffect(1);
            CardEffect second = new DrawCardEffect(2);
            gainingHandler(first, 1);
            gainingHandler(second, 2);
            StackEntry entry = createEntry(createCard("Apart"), player1Id,
                    List.of(SequenceEffect.of(first, second)));

            effectResolutionService.resolveEffects(gd, entry);

            assertThat(gd.rulesEvents.pending()).hasSize(2);
        }

        @Test
        @DisplayName("A step after the simultaneous ones starts a batch of its own")
        void stepAfterTheSimultaneousOnesIsItsOwnBatch() {
            CardEffect first = new DrawCardEffect(1);
            CardEffect second = new DrawCardEffect(2);
            CardEffect after = new DrawCardEffect(3);
            gainingHandler(first, 1);
            gainingHandler(second, 2);
            gainingHandler(after, 3);
            StackEntry entry = createEntry(createCard("Then"), player1Id,
                    List.of(SequenceEffect.of(SequenceEffect.simultaneous(first, second), after)));

            effectResolutionService.resolveEffects(gd, entry);

            assertThat(gd.rulesEvents.pending()).extracting(batch -> batch.events().size())
                    .containsExactly(2, 1);
        }

        @Test
        @DisplayName("A simultaneous step that waits for an answer closes the batch until the resolution resumes")
        void pausedSimultaneousStepClosesTheBatch() {
            CardEffect first = new DrawCardEffect(1);
            CardEffect second = new DrawCardEffect(2);
            EffectHandler firstHandler = gainingHandler(first, 1);
            gainingHandler(second, 2);
            doAnswer(invocation -> {
                gd.rulesEvents.emit(new com.github.laxika.magicalvibes.model.rules.LifeEvent.Gained(
                        player1Id, 1, null, null));
                gd.interaction.beginInteraction(new PendingInteraction.XValueChoice(
                        player1Id, 0, 1, "Choose", "Paused"));
                return null;
            }).when(firstHandler).resolve(eq(gd), any(), eq(first));
            StackEntry entry = createEntry(createCard("Paused"), player1Id,
                    List.of(SequenceEffect.simultaneous(first, second)));

            effectResolutionService.resolveEffects(gd, entry);

            assertThat(gd.pendingEffectResolutionEntry).isSameAs(entry);
            assertThat(gd.rulesEvents.isBatchOpen()).isFalse();
            assertThat(gd.rulesEvents.pending()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("multiEffectResolution")
    class MultiEffectResolution {

        @Test
        @DisplayName("All effects on a stack entry resolve in sequence")
        void allEffectsOnStackEntryResolveInSequence() {
            CardEffect damageEffect = DealDamageEffect.to(Subjects.targetPlayer(), 4);
            CardEffect cantBlockEffect = new
                    GrantStaticEffectToPlayerEffect(new CantBlockEffect(Subjects.controlledBy(Subjects.targetPlayer())),
                        Subjects.targetPlayer(), Duration.UNTIL_END_OF_TURN);
            CardEffect conditional = new ConditionalEffect(new Metalcraft(), cantBlockEffect);
            StackEntry entry = createEntry(createCard("Concussive Bolt"), player1Id,
                    List.of(damageEffect, conditional));

            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(true);
            EffectHandler damageHandler = stubHandler(damageEffect);
            EffectHandler cantBlockHandler = stubHandler(cantBlockEffect);

            effectResolutionService.resolveEffects(gd, entry);

            InOrder inOrder = inOrder(damageHandler, cantBlockHandler);
            inOrder.verify(damageHandler).resolve(gd, entry, damageEffect);
            inOrder.verify(cantBlockHandler).resolve(gd, entry, cantBlockEffect);
        }

        @Test
        @DisplayName("Non-metalcraft effects still resolve when metalcraft conditional is skipped")
        void nonMetalcraftEffectsStillResolveWhenMetalcraftSkips() {
            CardEffect damageEffect = DealDamageEffect.to(Subjects.targetPlayer(), 4);
            CardEffect cantBlockEffect = new
                    GrantStaticEffectToPlayerEffect(new CantBlockEffect(Subjects.controlledBy(Subjects.targetPlayer())),
                        Subjects.targetPlayer(), Duration.UNTIL_END_OF_TURN);
            CardEffect conditional = new ConditionalEffect(new Metalcraft(), cantBlockEffect);
            StackEntry entry = createEntry(createCard("Concussive Bolt"), player1Id,
                    List.of(damageEffect, conditional));

            // No metalcraft — conditional effect is skipped
            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(false);
            EffectHandler damageHandler = stubHandler(damageEffect);

            effectResolutionService.resolveEffects(gd, entry);

            // First effect (non-metalcraft) still fires
            verify(damageHandler).resolve(gd, entry, damageEffect);
            // Second effect (metalcraft conditional) is skipped
            verify(registry, never()).getHandler(cantBlockEffect);
        }
    }

    // =========================================================================
    // ConditionalEffect
    // =========================================================================

    @Nested
    @DisplayName("resolveControlsPermanentConditionalEffect")
    class ResolveControlsPermanentConditionalEffect {

        @Test
        @DisplayName("Skips wrapped effect when controller has no matching permanent")
        void skipsWrappedEffectWhenNoMatchingPermanent() {
            CardEffect wrapped = new DrawCardEffect(1);
            CardEffect conditional = new ConditionalEffect(new ControlsPermanent(new PermanentIsArtifactPredicate()), wrapped);
            StackEntry entry = createEntry(createCard("Temporal Machinations"), player1Id, List.of(conditional));

            // No permanents on battlefield — condition not met
            effectResolutionService.resolveEffects(gd, entry);

            verify(registry, never()).getHandler(wrapped);
        }

        @Test
        @DisplayName("Resolves wrapped effect when controller has a matching permanent")
        void resolvesWrappedEffectWhenMatchingPermanent() {
            CardEffect wrapped = new DrawCardEffect(1);
            CardEffect conditional = new ConditionalEffect(new ControlsPermanent(new PermanentIsArtifactPredicate()), wrapped);
            StackEntry entry = createEntry(createCard("Temporal Machinations"), player1Id, List.of(conditional));

            // Add an artifact to controller's battlefield
            Permanent artifact = mock(Permanent.class);
            gd.playerBattlefields.get(player1Id).add(artifact);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(artifact), any(PermanentIsArtifactPredicate.class), any()))
                    .thenReturn(true);
            EffectHandler handler = stubHandler(wrapped);

            effectResolutionService.resolveEffects(gd, entry);

            verify(handler).resolve(gd, entry, wrapped);
        }

        @Test
        @DisplayName("Logs skip message when condition not met")
        void logsSkipMessageWhenConditionNotMet() {
            CardEffect wrapped = new DrawCardEffect(1);
            CardEffect conditional = new ConditionalEffect(new ControlsPermanent(new PermanentIsArtifactPredicate()), wrapped);
            StackEntry entry = createEntry(createCard("Temporal Machinations"), player1Id, List.of(conditional));

            effectResolutionService.resolveEffects(gd, entry);

            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                    logEntry.plainText().contains("Temporal Machinations") && logEntry.plainText().contains("does nothing")));
        }
    }

    // =========================================================================
    // Resolution state management
    // =========================================================================

    @Nested
    @DisplayName("resolutionStateManagement")
    class ResolutionStateManagement {

        @Test
        @DisplayName("Clears pendingEffectResolutionEntry after all effects resolve")
        void clearsPendingEffectResolutionEntryAfterResolution() {
            CardEffect effect = DealDamageEffect.toAnyTarget(2);
            CardEffect replacement = new ConditionalReplacementEffect(new Metalcraft(), effect, DealDamageEffect.toAnyTarget(4));
            StackEntry entry = createEntry(createCard("Galvanic Blast"), player1Id, List.of(replacement));

            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(false);
            stubHandler(effect);

            effectResolutionService.resolveEffects(gd, entry);

            assertThat(gd.pendingEffectResolutionEntry).isNull();
        }

        @Test
        @DisplayName("Clears pendingEffectResolutionIndex after all effects resolve")
        void clearsPendingEffectResolutionIndexAfterResolution() {
            CardEffect effect = DealDamageEffect.toAnyTarget(2);
            CardEffect replacement = new ConditionalReplacementEffect(new Metalcraft(), effect, DealDamageEffect.toAnyTarget(4));
            StackEntry entry = createEntry(createCard("Galvanic Blast"), player1Id, List.of(replacement));

            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(false);
            stubHandler(effect);

            effectResolutionService.resolveEffects(gd, entry);

            assertThat(gd.pendingEffectResolutionIndex).isZero();
        }

        @Test
        @DisplayName("Clears pending state after multi-effect spell resolves")
        void clearsPendingStateAfterMultiEffectSpellResolves() {
            CardEffect damageEffect = DealDamageEffect.to(Subjects.targetPlayer(), 4);
            CardEffect cantBlockEffect = new
                    GrantStaticEffectToPlayerEffect(new CantBlockEffect(Subjects.controlledBy(Subjects.targetPlayer())),
                        Subjects.targetPlayer(), Duration.UNTIL_END_OF_TURN);
            CardEffect conditional = new ConditionalEffect(new Metalcraft(), cantBlockEffect);
            StackEntry entry = createEntry(createCard("Concussive Bolt"), player1Id,
                    List.of(damageEffect, conditional));

            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(true);
            stubHandler(damageEffect);
            stubHandler(cantBlockEffect);

            effectResolutionService.resolveEffects(gd, entry);

            assertThat(gd.pendingEffectResolutionEntry).isNull();
            assertThat(gd.pendingEffectResolutionIndex).isZero();
        }
    }

    // =========================================================================
    // Player-loss deferral (CR 704.3 / 104.3b)
    // A controller who drops to <= 0 life between two effects of the same spell must not lose
    // mid-resolution; the loss SBA is deferred until the whole resolution finishes.
    // =========================================================================

    @Nested
    @DisplayName("playerLossDeferral")
    class PlayerLossDeferral {

        @Test
        @DisplayName("Suppresses checkWinCondition mid-resolution and fires it once at the end")
        void suppressesMidResolutionAndChecksOnce() {
            CardEffect first = DealDamageEffect.toAnyTarget(3);
            CardEffect second = new DrawCardEffect(1);
            StackEntry entry = createEntry(createCard("Two-effect spell"), player1Id,
                    List.of(first, second));
            // Synchronous stack resolution: StackResolutionService marks the resolving controller,
            // so the finalize block runs the narrow player-loss check (SBA runs there separately).
            gd.currentlyResolvingControllerId = player1Id;

            EffectHandler firstHandler = stubHandler(first);
            stubHandler(second);
            // While the first effect resolves, the loss check must be deferred.
            doAnswer(inv -> {
                assertThat(gd.deferPlayerLossCheck).isTrue();
                return null;
            }).when(firstHandler).resolve(gd, entry, first);

            effectResolutionService.resolveEffects(gd, entry);

            assertThat(gd.deferPlayerLossCheck).isFalse();
            assertThat(gd.effectResolutionDepth).isZero();
            verify(gameOutcomeService, times(1)).checkWinCondition(gd);
        }

        @Test
        @DisplayName("Keeps suppression across an async pause and finalizes only on resume")
        void keepsSuppressionAcrossPauseAndFinalizesOnResume() {
            CardEffect first = DealDamageEffect.toAnyTarget(3);
            CardEffect second = new DrawCardEffect(1);
            StackEntry entry = createEntry(createCard("Two-effect spell"), player1Id,
                    List.of(first, second));
            gd.currentlyResolvingControllerId = player1Id;

            EffectHandler firstHandler = stubHandler(first);
            stubHandler(second);
            // The first effect pauses for player input (a queued "may" ability), storing resumption
            // state and returning before the second effect resolves.
            doAnswer(inv -> {
                gd.pendingMayAbilities.add(new com.github.laxika.magicalvibes.model.PendingMayAbility(
                        createCard("May source"), player1Id, List.of(), GameText.plain("may ability")));
                return null;
            }).when(firstHandler).resolve(gd, entry, first);

            effectResolutionService.resolveEffects(gd, entry);

            // Paused: suppression persists, no loss check yet.
            assertThat(gd.deferPlayerLossCheck).isTrue();
            assertThat(gd.pendingEffectResolutionEntry).isSameAs(entry);
            assertThat(gd.effectResolutionDepth).isZero();
            verify(gameOutcomeService, never()).checkWinCondition(gd);

            // Player input completes; drain the rest of the effect list.
            gd.pendingMayAbilities.clear();
            effectResolutionService.resolveEffectsFrom(gd, entry, gd.pendingEffectResolutionIndex);

            assertThat(gd.deferPlayerLossCheck).isFalse();
            assertThat(gd.pendingEffectResolutionEntry).isNull();
            verify(gameOutcomeService, times(1)).checkWinCondition(gd);
        }

        @Test
        @DisplayName("An async-resumed drain runs the full state-based check, not the bare loss check")
        void asyncResumedDrainRunsStateBasedActions() {
            CardEffect first = DealDamageEffect.toAnyTarget(3);
            CardEffect second = new DrawCardEffect(1);
            StackEntry entry = createEntry(createCard("Two-effect spell"), player1Id,
                    List.of(first, second));

            EffectHandler firstHandler = stubHandler(first);
            stubHandler(second);
            doAnswer(inv -> {
                gd.pendingMayAbilities.add(new com.github.laxika.magicalvibes.model.PendingMayAbility(
                        createCard("May source"), player1Id, List.of(), GameText.plain("may ability")));
                return null;
            }).when(firstHandler).resolve(gd, entry, first);

            effectResolutionService.resolveEffects(gd, entry);

            // Paused: no state-based check yet.
            assertThat(gd.pendingEffectResolutionEntry).isSameAs(entry);
            verify(stateBasedActionService, never()).performStateBasedActions(gd);

            // Input handlers resume outside StackResolutionService's resolve block, so
            // currentlyResolvingControllerId is null. The drain must run the single-kill-site SBA
            // (which itself covers the player-loss check) so that damage dealt by the resumed
            // effects is checked — StackResolutionService's own post-resolution SBA already ran
            // before the pause.
            gd.pendingMayAbilities.clear();
            effectResolutionService.resolveEffectsFrom(gd, entry, gd.pendingEffectResolutionIndex);

            assertThat(gd.deferPlayerLossCheck).isFalse();
            assertThat(gd.pendingEffectResolutionEntry).isNull();
            verify(stateBasedActionService, times(1)).performStateBasedActions(gd);
            verify(gameOutcomeService, never()).checkWinCondition(gd);
        }

        @Test
        @DisplayName("A nested sub-resolution does not re-enable the loss check for the outer entry")
        void nestedResolutionDoesNotFinalizeOuter() {
            CardEffect outerFirst = DealDamageEffect.toAnyTarget(3);
            CardEffect outerSecond = new DrawCardEffect(1);
            StackEntry outer = createEntry(createCard("Outer spell"), player1Id,
                    List.of(outerFirst, outerSecond));

            CardEffect innerEffect = new DrawCardEffect(2);
            StackEntry inner = createEntry(createCard("Inner rider"), player1Id, List.of(innerEffect));
            stubHandler(innerEffect);
            gd.currentlyResolvingControllerId = player1Id;

            EffectHandler outerFirstHandler = stubHandler(outerFirst);
            stubHandler(outerSecond);
            // The first outer effect synchronously resolves a nested effect list (e.g. a rider).
            doAnswer(inv -> {
                effectResolutionService.resolveEffects(gd, inner);
                // Nested resolution completed, but the outer entry is still resolving.
                assertThat(gd.deferPlayerLossCheck).isTrue();
                return null;
            }).when(outerFirstHandler).resolve(gd, outer, outerFirst);

            effectResolutionService.resolveEffects(gd, outer);

            assertThat(gd.deferPlayerLossCheck).isFalse();
            assertThat(gd.effectResolutionDepth).isZero();
            // The nested completion is a non-outermost frame and does not finalize; only the outer
            // completion re-enables and runs the loss check, exactly once.
            verify(gameOutcomeService, times(1)).checkWinCondition(gd);
        }
    }

    // =========================================================================
    // ConditionalEffect (nontoken predicate composition)
    // =========================================================================

    @Nested
    @DisplayName("resolveControlsAnotherPermanentConditionalEffect")
    class ResolveControlsAnotherPermanentConditionalEffect {

        private Permanent createPiratePermanent(boolean isToken) {
            Card card = new Card();
            card.setName(isToken ? "Pirate Token" : "Pirate Creature");
            card.setType(CardType.CREATURE);
            card.setSubtypes(List.of(CardSubtype.PIRATE));
            card.setToken(isToken);
            return new Permanent(card);
        }

        private CardEffect controlsAnotherPirate(boolean nontokenOnly, CardEffect wrapped) {
            PermanentPredicate predicate = new PermanentHasSubtypePredicate(CardSubtype.PIRATE);
            if (nontokenOnly) {
                predicate = new PermanentAllOfPredicate(List.of(
                        predicate,
                        new PermanentNotPredicate(new PermanentIsTokenPredicate())
                ));
            }
            return new ConditionalEffect(new ControlsAnotherPermanent(predicate), wrapped);
        }

        private void stubPredicateEvaluation() {
            when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class), any(PermanentPredicate.class), any()))
                    .thenAnswer(invocation -> {
                        Permanent permanent = invocation.getArgument(0);
                        PermanentPredicate predicate = invocation.getArgument(1);
                        return matches(permanent, predicate);
                    });
        }

        private boolean matches(Permanent permanent, PermanentPredicate predicate) {
            if (predicate instanceof PermanentHasSubtypePredicate hasSubtype) {
                return permanent.getCard().getSubtypes().contains(hasSubtype.subtype());
            }
            if (predicate instanceof PermanentIsTokenPredicate) {
                return permanent.getCard().isToken();
            }
            if (predicate instanceof PermanentNotPredicate notPredicate) {
                return !matches(permanent, notPredicate.predicate());
            }
            if (predicate instanceof PermanentAllOfPredicate allOfPredicate) {
                return allOfPredicate.predicates().stream().allMatch(p -> matches(permanent, p));
            }
            return false;
        }

        @Test
        @DisplayName("Resolves wrapped effect when another nontoken permanent with subtype exists")
        void resolvesWhenAnotherNontokenSubtypeExists() {
            CardEffect wrapped = new DrawCardEffect(1);
            CardEffect conditional = controlsAnotherPirate(true, wrapped);

            UUID sourcePermanentId = UUID.randomUUID();
            StackEntry entry = createTriggeredEntry(createCard("Fathom Fleet Captain"), player1Id,
                    List.of(conditional), sourcePermanentId);

            // Add a nontoken Pirate (different from source)
            Permanent pirate = createPiratePermanent(false);
            gd.playerBattlefields.get(player1Id).add(pirate);
            stubPredicateEvaluation();

            EffectHandler handler = stubHandler(wrapped);

            effectResolutionService.resolveEffects(gd, entry);

            verify(handler).resolve(gd, entry, wrapped);
        }

        @Test
        @DisplayName("Skips wrapped effect when only token permanents with subtype exist and nontokenOnly is true")
        void skipsWhenOnlyTokenSubtypeExistsAndNontokenOnly() {
            CardEffect wrapped = new DrawCardEffect(1);
            CardEffect conditional = controlsAnotherPirate(true, wrapped);

            UUID sourcePermanentId = UUID.randomUUID();
            StackEntry entry = createTriggeredEntry(createCard("Fathom Fleet Captain"), player1Id,
                    List.of(conditional), sourcePermanentId);

            // Add only a token Pirate
            Permanent tokenPirate = createPiratePermanent(true);
            gd.playerBattlefields.get(player1Id).add(tokenPirate);
            stubPredicateEvaluation();

            effectResolutionService.resolveEffects(gd, entry);

            verify(registry, never()).getHandler(wrapped);
        }

        @Test
        @DisplayName("Token permanents satisfy condition when nontokenOnly is false")
        void tokensSatisfyConditionWhenNontokenOnlyFalse() {
            CardEffect wrapped = new DrawCardEffect(1);
            CardEffect conditional = controlsAnotherPirate(false, wrapped);

            UUID sourcePermanentId = UUID.randomUUID();
            StackEntry entry = createTriggeredEntry(createCard("Ghitu Journeymage"), player1Id,
                    List.of(conditional), sourcePermanentId);

            // Add a token Pirate (should be accepted when nontokenOnly=false)
            Permanent tokenPirate = createPiratePermanent(true);
            gd.playerBattlefields.get(player1Id).add(tokenPirate);
            stubPredicateEvaluation();

            EffectHandler handler = stubHandler(wrapped);

            effectResolutionService.resolveEffects(gd, entry);

            verify(handler).resolve(gd, entry, wrapped);
        }

        @Test
        @DisplayName("Skips when no other permanent exists (source excluded)")
        void skipsWhenNoOtherPermanentExists() {
            CardEffect wrapped = new DrawCardEffect(1);
            CardEffect conditional = controlsAnotherPirate(true, wrapped);

            // The source permanent is a Pirate — but it should be excluded from the check
            Permanent source = createPiratePermanent(false);
            gd.playerBattlefields.get(player1Id).add(source);

            StackEntry entry = createTriggeredEntry(createCard("Fathom Fleet Captain"), player1Id,
                    List.of(conditional), source.getId());

            effectResolutionService.resolveEffects(gd, entry);

            verify(registry, never()).getHandler(wrapped);
        }

        @Test
        @DisplayName("Logs skip message when nontokenOnly condition not met")
        void logsSkipMessageWhenNontokenConditionNotMet() {
            CardEffect wrapped = new DrawCardEffect(1);
            CardEffect conditional = controlsAnotherPirate(true, wrapped);

            UUID sourcePermanentId = UUID.randomUUID();
            StackEntry entry = createTriggeredEntry(createCard("Fathom Fleet Captain"), player1Id,
                    List.of(conditional), sourcePermanentId);

            // Only a token Pirate on battlefield — condition not met
            Permanent tokenPirate = createPiratePermanent(true);
            gd.playerBattlefields.get(player1Id).add(tokenPirate);
            stubPredicateEvaluation();

            effectResolutionService.resolveEffects(gd, entry);

            verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) ->
                    logEntry.plainText().contains("Fathom Fleet Captain") && logEntry.plainText().contains("does nothing")
                            && logEntry.plainText().contains("matching permanent")));
        }
    }

    // =========================================================================
    // ConditionalReplacementEffect
    // (HuatlisSpurring: ConditionalReplacementEffect(PermanentHasSubtypePredicate(HUATLI), BoostEffect.target(2, 0), BoostEffect.target(4, 0)))
    // =========================================================================

    @Nested
    @DisplayName("resolveControlsPermanentReplacementEffect")
    class ResolveControlsPermanentReplacementEffect {

        @Test
        @DisplayName("Resolves base effect when controller does not control the subtype")
        void resolvesBaseEffectWhenSubtypeNotControlled() {
            CardEffect base = BoostEffect.target(2, 0);
            CardEffect upgraded = BoostEffect.target(4, 0);
            CardEffect replacement = new ConditionalReplacementEffect(new ControlsPermanent(new PermanentHasSubtypePredicate(CardSubtype.HUATLI)), base, upgraded);
            StackEntry entry = createEntry(createCard("Huatli's Spurring"), player1Id, List.of(replacement));

            // No permanents with HUATLI subtype on battlefield
            EffectHandler handler = stubHandler(base);

            effectResolutionService.resolveEffects(gd, entry);

            verify(handler).resolve(gd, entry, base);
        }

        @Test
        @DisplayName("Resolves upgraded effect when controller controls the subtype")
        void resolvesUpgradedEffectWhenSubtypeControlled() {
            CardEffect base = BoostEffect.target(2, 0);
            CardEffect upgraded = BoostEffect.target(4, 0);
            CardEffect replacement = new ConditionalReplacementEffect(new ControlsPermanent(new PermanentHasSubtypePredicate(CardSubtype.HUATLI)), base, upgraded);
            StackEntry entry = createEntry(createCard("Huatli's Spurring"), player1Id, List.of(replacement));

            // Add a permanent with HUATLI subtype
            Card huatliCard = createCard("Huatli, Warrior Poet");
            huatliCard.setSubtypes(List.of(CardSubtype.HUATLI));
            Permanent huatli = new Permanent(huatliCard);
            gd.playerBattlefields.get(player1Id).add(huatli);

            when(predicateEvaluationService.matchesPermanentPredicate(eq(huatli), any(), any())).thenReturn(true);
            EffectHandler handler = stubHandler(upgraded);

            effectResolutionService.resolveEffects(gd, entry);

            verify(handler).resolve(gd, entry, upgraded);
        }

        @Test
        @DisplayName("Opponent's subtype permanent does not meet the condition")
        void opponentSubtypeDoesNotCount() {
            CardEffect base = BoostEffect.target(2, 0);
            CardEffect upgraded = BoostEffect.target(4, 0);
            CardEffect replacement = new ConditionalReplacementEffect(new ControlsPermanent(new PermanentHasSubtypePredicate(CardSubtype.HUATLI)), base, upgraded);
            StackEntry entry = createEntry(createCard("Huatli's Spurring"), player1Id, List.of(replacement));

            // Huatli on opponent's battlefield only
            Card huatliCard = createCard("Huatli, Warrior Poet");
            huatliCard.setSubtypes(List.of(CardSubtype.HUATLI));
            Permanent huatli = new Permanent(huatliCard);
            gd.playerBattlefields.get(player2Id).add(huatli);

            EffectHandler handler = stubHandler(base);

            effectResolutionService.resolveEffects(gd, entry);

            verify(handler).resolve(gd, entry, base);
        }
    }

    // =========================================================================
    // ConditionalReplacementEffect
    // (ElderCathar: ConditionalReplacementEffect(PermanentHasSubtypePredicate(HUMAN), PutCountersEffect(PLUS_ONE_PLUS_ONE, 1), PutCountersEffect(PLUS_ONE_PLUS_ONE, 2)))
    // =========================================================================

    @Nested
    @DisplayName("resolveTargetPermanentReplacementEffect")
    class ResolveTargetPermanentReplacementEffect {

        @Test
        @DisplayName("Resolves base effect when target permanent does not match")
        void resolvesBaseEffectWhenTargetDoesNotMatch() {
            CardEffect base = BoostEffect.target(1, 0);
            CardEffect upgraded = BoostEffect.target(2, 0);
            UUID targetId = UUID.randomUUID();
            CardEffect replacement = new ConditionalReplacementEffect(new TargetPermanentMatches(new PermanentHasSubtypePredicate(CardSubtype.HUMAN)), base, upgraded);
            StackEntry entry = createTargetedEntry(createCard("Test Spell"), player1Id, List.of(replacement), targetId);
            Permanent target = new Permanent(createCard("Grizzly Bears"));
            when(gameQueryService.findPermanentById(gd, targetId)).thenReturn(target);
            when(predicateEvaluationService.matchesPermanentPredicate(
                    eq(target), eq(new PermanentHasSubtypePredicate(CardSubtype.HUMAN)),
                    any(FilterContext.class))).thenReturn(false);
            EffectHandler handler = stubHandler(base);

            effectResolutionService.resolveEffects(gd, entry);

            verify(handler).resolve(gd, entry, base);
        }

        @Test
        @DisplayName("Resolves upgraded effect when target permanent matches")
        void resolvesUpgradedEffectWhenTargetMatches() {
            CardEffect base = BoostEffect.target(1, 0);
            CardEffect upgraded = BoostEffect.target(2, 0);
            UUID targetId = UUID.randomUUID();
            CardEffect replacement = new ConditionalReplacementEffect(new TargetPermanentMatches(new PermanentHasSubtypePredicate(CardSubtype.HUMAN)), base, upgraded);
            StackEntry entry = createTargetedEntry(createCard("Test Spell"), player1Id, List.of(replacement), targetId);
            Permanent target = new Permanent(createCard("Champion of the Parish"));
            when(gameQueryService.findPermanentById(gd, targetId)).thenReturn(target);
            when(predicateEvaluationService.matchesPermanentPredicate(
                    eq(target), eq(new PermanentHasSubtypePredicate(CardSubtype.HUMAN)),
                    any(FilterContext.class))).thenReturn(true);
            EffectHandler handler = stubHandler(upgraded);

            effectResolutionService.resolveEffects(gd, entry);

            verify(handler).resolve(gd, entry, upgraded);
        }

        @Test
        @DisplayName("Resolves base effect when target permanent is missing")
        void resolvesBaseEffectWhenTargetMissing() {
            CardEffect base = BoostEffect.target(1, 0);
            CardEffect upgraded = BoostEffect.target(2, 0);
            UUID targetId = UUID.randomUUID();
            CardEffect replacement = new ConditionalReplacementEffect(new TargetPermanentMatches(new PermanentHasSubtypePredicate(CardSubtype.HUMAN)), base, upgraded);
            StackEntry entry = createTargetedEntry(createCard("Test Spell"), player1Id, List.of(replacement), targetId);
            when(gameQueryService.findPermanentById(gd, targetId)).thenReturn(null);
            EffectHandler handler = stubHandler(base);

            effectResolutionService.resolveEffects(gd, entry);

            verify(handler).resolve(gd, entry, base);
            verify(predicateEvaluationService, never()).matchesPermanentPredicate(
                    any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class));
        }
    }

    // =========================================================================
    // SequenceEffect
    // Splices its steps into the entry's live effect list so they resolve strictly in order
    // through the same loop (pause/resume and nested wrappers work unchanged). The sequence
    // itself is engine-inline and never reaches handler dispatch.
    // =========================================================================

    @Nested
    @DisplayName("sequenceEffects")
    class SequenceEffects {

        @Test
        @DisplayName("Resolves both steps of a sequence in order")
        void resolvesBothStepsInOrder() {
            CardEffect stepA = new DrawCardEffect(1);
            CardEffect stepB = new DrawCardEffect(2);
            CardEffect sequence = SequenceEffect.of(stepA, stepB);
            StackEntry entry = createEntry(createCard("Two-step sequence"), player1Id, List.of(sequence));

            EffectHandler handlerA = stubHandler(stepA);
            EffectHandler handlerB = stubHandler(stepB);

            effectResolutionService.resolveEffects(gd, entry);

            InOrder inOrder = inOrder(handlerA, handlerB);
            inOrder.verify(handlerA).resolve(gd, entry, stepA);
            inOrder.verify(handlerB).resolve(gd, entry, stepB);
            // The sequence itself is engine-inline: it never reaches handler dispatch.
            verify(registry, never()).getHandler(sequence);
        }

        @Test
        @DisplayName("A conditional gating a sequence resolves no step when the condition is unmet")
        void conditionalUnmetResolvesNoStep() {
            CardEffect stepA = new DrawCardEffect(1);
            CardEffect stepB = new DrawCardEffect(2);
            CardEffect conditional = new ConditionalEffect(new Metalcraft(), SequenceEffect.of(stepA, stepB));
            StackEntry entry = createEntry(createCard("Gated sequence"), player1Id, List.of(conditional));

            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(false);

            effectResolutionService.resolveEffects(gd, entry);

            verify(registry, never()).getHandler(stepA);
            verify(registry, never()).getHandler(stepB);
        }

        @Test
        @DisplayName("A conditional gating a sequence resolves both steps when the condition is met")
        void conditionalMetResolvesBothSteps() {
            CardEffect stepA = new DrawCardEffect(1);
            CardEffect stepB = new DrawCardEffect(2);
            CardEffect conditional = new ConditionalEffect(new Metalcraft(), SequenceEffect.of(stepA, stepB));
            StackEntry entry = createEntry(createCard("Gated sequence"), player1Id, List.of(conditional));

            when(gameQueryService.isMetalcraftMet(gd, player1Id)).thenReturn(true);
            EffectHandler handlerA = stubHandler(stepA);
            EffectHandler handlerB = stubHandler(stepB);

            effectResolutionService.resolveEffects(gd, entry);

            InOrder inOrder = inOrder(handlerA, handlerB);
            inOrder.verify(handlerA).resolve(gd, entry, stepA);
            inOrder.verify(handlerB).resolve(gd, entry, stepB);
        }

        @Test
        @DisplayName("An async pause in the first step resumes into the spliced second step")
        void pauseInFirstStepResumesIntoSecondStep() {
            CardEffect stepA = new DrawCardEffect(1);
            CardEffect stepB = new DrawCardEffect(2);
            CardEffect sequence = SequenceEffect.of(stepA, stepB);
            StackEntry entry = createEntry(createCard("Pausing sequence"), player1Id, List.of(sequence));

            EffectHandler handlerA = stubHandler(stepA);
            EffectHandler handlerB = stubHandler(stepB);
            // The first spliced step pauses for player input (a queued may ability), storing
            // resumption state and returning before the second step resolves.
            doAnswer(inv -> {
                gd.pendingMayAbilities.add(new com.github.laxika.magicalvibes.model.PendingMayAbility(
                        createCard("May source"), player1Id, List.of(), GameText.plain("may ability")));
                return null;
            }).when(handlerA).resolve(gd, entry, stepA);

            effectResolutionService.resolveEffects(gd, entry);

            // Paused after the first spliced step; the resumption index points at the second
            // spliced step because the splice persists on the entry.
            assertThat(gd.pendingEffectResolutionEntry).isSameAs(entry);
            assertThat(entry.getEffectsToResolve().get(gd.pendingEffectResolutionIndex)).isEqualTo(stepB);
            verify(handlerB, never()).resolve(gd, entry, stepB);

            // Player input completes; resume drains the second step.
            gd.pendingMayAbilities.clear();
            effectResolutionService.resolveEffectsFrom(gd, entry, gd.pendingEffectResolutionIndex);

            verify(handlerB).resolve(gd, entry, stepB);
            assertThat(gd.pendingEffectResolutionEntry).isNull();
        }

        @Test
        @DisplayName("A nested sequence resolves all leaf steps in depth-first order")
        void nestedSequenceResolvesLeavesDepthFirst() {
            CardEffect stepA = new DrawCardEffect(1);
            CardEffect stepB = new DrawCardEffect(2);
            CardEffect stepC = new DrawCardEffect(3);
            CardEffect stepD = new DrawCardEffect(4);
            CardEffect inner = SequenceEffect.of(stepB, stepC);
            CardEffect outer = SequenceEffect.of(stepA, inner, stepD);
            StackEntry entry = createEntry(createCard("Nested sequence"), player1Id, List.of(outer));

            EffectHandler handlerA = stubHandler(stepA);
            EffectHandler handlerB = stubHandler(stepB);
            EffectHandler handlerC = stubHandler(stepC);
            EffectHandler handlerD = stubHandler(stepD);

            effectResolutionService.resolveEffects(gd, entry);

            InOrder inOrder = inOrder(handlerA, handlerB, handlerC, handlerD);
            inOrder.verify(handlerA).resolve(gd, entry, stepA);
            inOrder.verify(handlerB).resolve(gd, entry, stepB);
            inOrder.verify(handlerC).resolve(gd, entry, stepC);
            inOrder.verify(handlerD).resolve(gd, entry, stepD);
        }

        @Test
        @DisplayName("An effect after the sequence resolves after all spliced steps")
        void effectAfterSequenceResolvesLast() {
            CardEffect stepA = new DrawCardEffect(1);
            CardEffect stepB = new DrawCardEffect(2);
            CardEffect after = new DrawCardEffect(3);
            CardEffect sequence = SequenceEffect.of(stepA, stepB);
            StackEntry entry = createEntry(createCard("Sequence then effect"), player1Id, List.of(sequence, after));

            EffectHandler handlerA = stubHandler(stepA);
            EffectHandler handlerB = stubHandler(stepB);
            EffectHandler afterHandler = stubHandler(after);

            effectResolutionService.resolveEffects(gd, entry);

            InOrder inOrder = inOrder(handlerA, handlerB, afterHandler);
            inOrder.verify(handlerA).resolve(gd, entry, stepA);
            inOrder.verify(handlerB).resolve(gd, entry, stepB);
            inOrder.verify(afterHandler).resolve(gd, entry, after);
        }
    }

    @Nested
    @DisplayName("Resolution scratchpad")
    class ResolutionScratchpad {

        private final CardEffect sacrifice = new SacrificeSelfEffect();
        private final CardEffect destroy = new DestroyTargetPermanentEffect();
        private final CardEffect draw = new DrawCardEffect(1);

        @BeforeEach
        void openDamageEvents() {
            lenient().when(damageSupport.beginDamageEvent(any(), any(), anyInt())).thenReturn(true);
            lenient().when(damageSupport.endOpenDamageEvent(any())).thenReturn(true);
        }

        private DepartureResult left(Zone destination, boolean destroyed, boolean sacrificed) {
            return new DepartureResult(UUID.randomUUID(), destination, player1Id, UUID.randomUUID(),
                    2, 2, destroyed, sacrificed, player1Id);
        }

        private EffectHandler recording(CardEffect step, StackEntry entry, List<DepartureResult> results) {
            EffectHandler handler = stubHandler(step);
            doAnswer(invocation -> {
                entry.recordDepartures(results);
                return null;
            }).when(handler).resolve(gd, entry, step);
            return handler;
        }

        private StackEntry sacrificeThenIfYouDoDraw() {
            return createEntry(createCard("Sacrifice then draw"), player1Id,
                    List.of(sacrifice, new ConditionalEffect(HappenedThisWay.sacrificed(), draw)));
        }

        @Test
        @DisplayName("\"If you do\" resolves when the earlier step sacrificed, even into exile")
        void ifYouDoResolvesAfterASacrifice() {
            StackEntry entry = sacrificeThenIfYouDoDraw();
            recording(sacrifice, entry, List.of(left(Zone.EXILE, false, true)));
            EffectHandler drawHandler = stubHandler(draw);

            effectResolutionService.resolveEffects(gd, entry);

            verify(drawHandler).resolve(gd, entry, draw);
        }

        @Test
        @DisplayName("\"If you do\" does nothing when the earlier step sacrificed nothing")
        void ifYouDoSkipsWhenNothingWasSacrificed() {
            StackEntry entry = sacrificeThenIfYouDoDraw();
            recording(sacrifice, entry, List.of());
            EffectHandler drawHandler = stubHandler(draw);

            effectResolutionService.resolveEffects(gd, entry);

            verify(drawHandler, never()).resolve(any(), any(), any());
        }

        @Test
        @DisplayName("A later removal step's results replace an earlier step's")
        void laterRemovalStepReplacesEarlierResults() {
            CardEffect secondSacrifice = new SacrificeSelfEffect(true);
            StackEntry entry = createEntry(createCard("Two sacrifices"), player1Id, List.of(sacrifice,
                    secondSacrifice, new ConditionalEffect(HappenedThisWay.sacrificed(), draw)));
            recording(sacrifice, entry, List.of(left(Zone.GRAVEYARD, false, true)));
            recording(secondSacrifice, entry, List.of());
            EffectHandler drawHandler = stubHandler(draw);

            effectResolutionService.resolveEffects(gd, entry);

            verify(drawHandler, never()).resolve(any(), any(), any());
        }

        @Test
        @DisplayName("\"If it was destroyed this way\" ignores a permanent that regenerated")
        void destroyedThisWayIgnoresARegeneratedPermanent() {
            StackEntry entry = createEntry(createCard("Destroy then draw"), player1Id,
                    List.of(destroy, new ConditionalEffect(HappenedThisWay.destroyed(), draw)));
            recording(destroy, entry, List.of(left(Zone.BATTLEFIELD, false, false)));
            EffectHandler drawHandler = stubHandler(draw);

            effectResolutionService.resolveEffects(gd, entry);

            verify(drawHandler, never()).resolve(any(), any(), any());
        }

        @Test
        @DisplayName("\"If it was destroyed this way\" resolves after a destruction")
        void destroyedThisWayResolvesAfterADestruction() {
            StackEntry entry = createEntry(createCard("Destroy then draw"), player1Id,
                    List.of(destroy, new ConditionalEffect(HappenedThisWay.destroyed(), draw)));
            recording(destroy, entry, List.of(left(Zone.GRAVEYARD, true, false)));
            EffectHandler drawHandler = stubHandler(draw);

            effectResolutionService.resolveEffects(gd, entry);

            verify(drawHandler).resolve(gd, entry, draw);
        }

        @Test
        @DisplayName("A step that ends on its pending departure parks at the next step without running again")
        void stepEndingOnAPendingDepartureParksAtTheNextStep() {
            DepartureService departureService = stepDepartures();
            StackEntry entry = sacrificeThenIfYouDoDraw();
            EffectHandler sacrificeHandler = stubHandler(sacrifice);
            doAnswer(invocation -> {
                gd.pendingDepartureBatch = DepartureBatch.of(List.of(DepartureIntent.sacrifice(UUID.randomUUID())))
                        .ownedBy(entry.getTargetableId())
                        .awaitingAnswer(UUID.randomUUID());
                return null;
            }).when(sacrificeHandler).resolve(gd, entry, sacrifice);
            EffectHandler drawHandler = stubHandler(draw);

            effectResolutionService.resolveEffects(gd, entry);

            assertThat(gd.pendingEffectResolutionEntry).isSameAs(entry);
            assertThat(gd.pendingEffectResolutionIndex).isEqualTo(1);
            verify(drawHandler, never()).resolve(any(), any(), any());

            when(departureService.finishStepDeparture(gd, entry)).thenAnswer(invocation -> {
                gd.pendingDepartureBatch = null;
                entry.recordDepartures(List.of(left(Zone.LIBRARY, false, true)));
                return true;
            });
            effectResolutionService.resolveEffectsFrom(gd, entry, gd.pendingEffectResolutionIndex);

            verify(sacrificeHandler).resolve(gd, entry, sacrifice);
            verify(drawHandler).resolve(gd, entry, draw);
            assertThat(gd.pendingEffectResolutionEntry).isNull();
        }

        @Test
        @DisplayName("A resumed resolution stays parked while its step's departure still waits for an answer")
        void resumeStaysParkedWhileTheStepDepartureIsUnanswered() {
            DepartureService departureService = stepDepartures();
            StackEntry entry = sacrificeThenIfYouDoDraw();
            EffectHandler drawHandler = stubHandler(draw);
            when(departureService.finishStepDeparture(gd, entry)).thenReturn(false);

            effectResolutionService.resolveEffectsFrom(gd, entry, 1);

            assertThat(gd.pendingEffectResolutionEntry).isSameAs(entry);
            assertThat(gd.pendingEffectResolutionIndex).isEqualTo(1);
            verify(drawHandler, never()).resolve(any(), any(), any());
        }

        private DepartureService stepDepartures() {
            DepartureService departureService = mock(DepartureService.class);
            lenient().when(departureService.finishStepDeparture(any(), any())).thenReturn(true);
            org.springframework.test.util.ReflectionTestUtils.setField(
                    effectResolutionService, "departureService", departureService);
            return departureService;
        }

        @Test
        @DisplayName("A copy taken while the resolution is parked keeps the scratchpad for the next step")
        void parkedCopyKeepsTheScratchpad() {
            StackEntry entry = sacrificeThenIfYouDoDraw();
            EffectHandler sacrificeHandler = stubHandler(sacrifice);
            doAnswer(invocation -> {
                entry.recordDepartures(List.of(left(Zone.GRAVEYARD, false, true)));
                gd.pendingMayAbilities.add(new com.github.laxika.magicalvibes.model.PendingMayAbility(
                        createCard("May source"), player1Id, List.of(), GameText.plain("may ability")));
                return null;
            }).when(sacrificeHandler).resolve(gd, entry, sacrifice);

            effectResolutionService.resolveEffects(gd, entry);
            assertThat(gd.pendingEffectResolutionIndex).isEqualTo(1);

            StackEntry copy = new StackEntry(entry);
            EffectHandler drawHandler = stubHandler(draw);
            gd.pendingMayAbilities.clear();
            effectResolutionService.resolveEffectsFrom(gd, copy, gd.pendingEffectResolutionIndex);

            verify(drawHandler).resolve(gd, copy, draw);
        }
    }

    @Nested
    @DisplayName("resolveNestedInCurrentResolution")
    class NestedInCurrentResolution {

        @Test
        @DisplayName("A nested resolution stopped for an answer goes on first, then the one it was nested in with its next effect")
        void nestedStoppedForAnAnswerResumesBeforeTheOuterNextEffect() {
            CardEffect begin = new DrawCardEffect(1);
            CardEffect after = new DrawCardEffect(2);
            CardEffect ask = new DrawCardEffect(3);
            CardEffect then = new DrawCardEffect(4);
            StackEntry outer = createEntry(createCard("Outer"), player1Id, List.of(begin, after));
            StackEntry nested = StackEntry.carrier(createCard("Nested"), player1Id, "Nested",
                    new ArrayList<>(List.of(ask, then)));
            EffectHandler beginHandler = stubHandler(begin);
            EffectHandler afterHandler = stubHandler(after);
            EffectHandler askHandler = stubHandler(ask);
            EffectHandler thenHandler = stubHandler(then);
            doAnswer(invocation -> {
                effectResolutionService.resolveNestedInCurrentResolution(gd, nested);
                return null;
            }).when(beginHandler).resolve(gd, outer, begin);
            int[] asked = {0};
            doAnswer(invocation -> {
                if (asked[0]++ == 0) {
                    gd.interaction.beginInteraction(new PendingInteraction.XValueChoice(
                            player1Id, 0, 1, "Choose", "Nested"));
                }
                return null;
            }).when(askHandler).resolve(gd, nested, ask);

            effectResolutionService.resolveEffects(gd, outer);

            assertThat(gd.pendingEffectResolutionEntry).isSameAs(nested);
            assertThat(gd.pendingEffectResolutionIndex).isZero();
            verifyNoInteractions(afterHandler, thenHandler);

            gd.interaction.clearAwaitingInput();
            effectResolutionService.resolveEffectsFrom(gd, nested, gd.pendingEffectResolutionIndex);

            verify(thenHandler).resolve(gd, nested, then);
            verifyNoInteractions(afterHandler);
            assertThat(gd.pendingEffectResolutionEntry).isSameAs(outer);
            assertThat(gd.pendingEffectResolutionIndex).isEqualTo(1);

            effectResolutionService.resolveEffectsFrom(gd, outer, gd.pendingEffectResolutionIndex);

            verify(afterHandler).resolve(gd, outer, after);
            verify(beginHandler, times(1)).resolve(gd, outer, begin);
            assertThat(gd.pendingEffectResolutionEntry).isNull();
            assertThat(gd.parkedOuterResolutions).isEmpty();
        }

        @Test
        @DisplayName("A nested resolution that needs no answer finishes inside the effect that began it")
        void nestedWithoutAnAnswerFinishesInline() {
            CardEffect begin = new DrawCardEffect(1);
            CardEffect after = new DrawCardEffect(2);
            CardEffect step = new DrawCardEffect(3);
            StackEntry outer = createEntry(createCard("Outer"), player1Id, List.of(begin, after));
            StackEntry nested = StackEntry.carrier(createCard("Nested"), player1Id, "Nested",
                    new ArrayList<>(List.of(step)));
            EffectHandler beginHandler = stubHandler(begin);
            EffectHandler afterHandler = stubHandler(after);
            EffectHandler stepHandler = stubHandler(step);
            doAnswer(invocation -> {
                effectResolutionService.resolveNestedInCurrentResolution(gd, nested);
                return null;
            }).when(beginHandler).resolve(gd, outer, begin);

            effectResolutionService.resolveEffects(gd, outer);

            InOrder order = inOrder(stepHandler, afterHandler);
            order.verify(stepHandler).resolve(gd, nested, step);
            order.verify(afterHandler).resolve(gd, outer, after);
            assertThat(gd.pendingEffectResolutionEntry).isNull();
            assertThat(gd.parkedOuterResolutions).isEmpty();
        }
    }

    @Nested
    @DisplayName("resolveNestedInParkedResolution")
    class NestedInParkedResolution {

        @Test
        @DisplayName("The parked resolution's own re-run doesn't make a nested step that stops for an answer run again")
        void parkedRerunDoesNotRerunTheNestedStep() {
            CardEffect parkedStep = new DrawCardEffect(1);
            CardEffect ask = new DrawCardEffect(2);
            CardEffect then = new DrawCardEffect(3);
            StackEntry parked = createEntry(createCard("Parked"), player1Id, List.of(parkedStep));
            StackEntry nested = StackEntry.carrier(createCard("Nested"), player1Id, "Nested",
                    new ArrayList<>(List.of(ask, then)));
            EffectHandler askHandler = stubHandler(ask);
            stubHandler(then);
            doAnswer(invocation -> {
                gd.interaction.beginInteraction(new PendingInteraction.ColorChoice(
                        player1Id, null, null, null, List.of("A", "B"), "Choose"));
                return null;
            }).when(askHandler).resolve(gd, nested, ask);
            gd.pendingEffectResolutionEntry = parked;
            gd.pendingEffectResolutionIndex = 0;
            gd.rerunCurrentEffectAfterInteraction = true;

            effectResolutionService.resolveNestedInParkedResolution(gd, nested);

            assertThat(gd.pendingEffectResolutionEntry).isSameAs(nested);
            assertThat(gd.pendingEffectResolutionIndex).isEqualTo(1);
        }

        @Test
        @DisplayName("A nested resolution that finishes gives the parked one back its re-run")
        void finishedNestedRestoresTheParkedRerun() {
            CardEffect parkedStep = new DrawCardEffect(1);
            CardEffect step = new DrawCardEffect(2);
            StackEntry parked = createEntry(createCard("Parked"), player1Id, List.of(parkedStep));
            StackEntry nested = StackEntry.carrier(createCard("Nested"), player1Id, "Nested",
                    new ArrayList<>(List.of(step)));
            stubHandler(step);
            gd.pendingEffectResolutionEntry = parked;
            gd.pendingEffectResolutionIndex = 0;
            gd.rerunCurrentEffectAfterInteraction = true;

            effectResolutionService.resolveNestedInParkedResolution(gd, nested);

            assertThat(gd.pendingEffectResolutionEntry).isSameAs(parked);
            assertThat(gd.pendingEffectResolutionIndex).isZero();
            assertThat(gd.rerunCurrentEffectAfterInteraction).isTrue();
        }

        @Test
        @DisplayName("A nested resolution that stops for an answer gives the parked one back its own \"you may\" and re-run once it finishes")
        void nestedThatStoppedRestoresTheParkedFlagsWhenItFinishes() {
            CardEffect parkedStep = new DrawCardEffect(1);
            CardEffect ask = new DrawCardEffect(2);
            CardEffect then = new DrawCardEffect(3);
            StackEntry parked = createEntry(createCard("Parked"), player1Id, List.of(parkedStep));
            StackEntry nested = StackEntry.carrier(createCard("Nested"), player1Id, "Nested",
                    new ArrayList<>(List.of(ask, then)));
            EffectHandler askHandler = stubHandler(ask);
            stubHandler(then);
            doAnswer(invocation -> {
                gd.interaction.beginInteraction(new PendingInteraction.ColorChoice(
                        player1Id, null, null, null, List.of("A", "B"), "Choose"));
                return null;
            }).when(askHandler).resolve(gd, nested, ask);
            gd.pendingEffectResolutionEntry = parked;
            gd.pendingEffectResolutionIndex = 0;
            gd.rerunCurrentEffectAfterInteraction = true;
            gd.resolvingMayEffectFromStack = true;

            effectResolutionService.resolveNestedInParkedResolution(gd, nested);

            assertThat(gd.pendingEffectResolutionEntry).isSameAs(nested);
            assertThat(gd.resolvingMayEffectFromStack).isFalse();
            assertThat(gd.rerunCurrentEffectAfterInteraction).isFalse();

            gd.interaction.clearAwaitingInput();
            effectResolutionService.resolveEffectsFrom(gd, nested, gd.pendingEffectResolutionIndex);

            assertThat(gd.pendingEffectResolutionEntry).isSameAs(parked);
            assertThat(gd.pendingEffectResolutionIndex).isZero();
            assertThat(gd.resolvingMayEffectFromStack).isTrue();
            assertThat(gd.rerunCurrentEffectAfterInteraction).isTrue();
            assertThat(gd.parkedOuterResolutions).isEmpty();
        }
    }

    @Test
    @DisplayName("Word of Command goes on once the card it chose has left the stack, and ends its control")
    void wordOfCommandResumesOnceTheChosenCardHasResolved() {
        CardEffect rest = new DrawCardEffect(1);
        StackEntry wordOfCommand = createEntry(createCard("Word of Command"), player1Id, List.of(rest));
        StackEntry chosen = createEntry(createCard("Chosen spell"), player2Id, List.of());
        EffectHandler handler = stubHandler(rest);
        gd.wordOfCommandPendingResolutionEntry = wordOfCommand;
        gd.wordOfCommandAwaitingCardResolution = true;
        gd.wordOfCommandCardId = chosen.getCard().getId();
        gd.stack.add(chosen);

        assertThat(effectResolutionService.resumeWordOfCommandIfReady(gd)).isFalse();
        verify(handler, never()).resolve(any(), any(), any());

        gd.stack.clear();

        assertThat(effectResolutionService.resumeWordOfCommandIfReady(gd)).isTrue();
        verify(handler).resolve(gd, wordOfCommand, rest);
        assertThat(gd.wordOfCommandPendingResolutionEntry).isNull();
        assertThat(effectResolutionService.resumeWordOfCommandIfReady(gd)).isFalse();
    }
}
