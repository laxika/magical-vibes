package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.testutil.DelayedPermanentMoves;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.state.StateTriggerService;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.SpellExileReplacement;
import com.github.laxika.magicalvibes.model.effect.TriggeringSpellExile;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileReplacementEffect;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.ChooseCardNameOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ControlEnchantedCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.CloneService;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.LegendRuleService;
import com.github.laxika.magicalvibes.service.battlefield.SagaChapterService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.AttachmentTriggers;
import com.github.laxika.magicalvibes.service.effect.EffectResolutionService;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import com.github.laxika.magicalvibes.model.CounterType;

@ExtendWith(MockitoExtension.class)
class StackResolutionServiceTest {

    @Mock private BattlefieldEntryService battlefieldEntryService;
    @Mock private CloneService cloneService;
    @Mock private GraveyardService graveyardService;
    @Mock private LegendRuleService legendRuleService;
    @Mock private StateBasedActionService stateBasedActionService;
    @Mock private GameQueryService gameQueryService;
    @Mock private TargetLegalityService targetLegalityService;
    @Mock private GameLogService gameLogService;
    @Mock private EffectResolutionService effectResolutionService;
    @Mock private PlayerInputService playerInputService;
    @Mock private TriggeredAbilityQueueService triggeredAbilityQueueService;
    @Mock private CreatureControlService creatureControlService;
    @Mock private StateTriggerService stateTriggerService;
    @Mock private ExileService exileService;
    @Mock private GameMutationCoordinator mutationCoordinator;
    @Mock private AttachmentTriggers attachmentTriggers;
    private SagaChapterService sagaChapterService;
    private StackResolutionService svc;

    @Captor private ArgumentCaptor<Permanent> permanentCaptor;

    private GameData gd;

    private static final UUID PLAYER1_ID = UUID.randomUUID();
    private static final UUID PLAYER2_ID = UUID.randomUUID();

    @Test
    void enteringRoomRetainsItsDoorAbilityTargetGroupsAfterModalCasting() {
        Card physical = createEnchantment("Room");
        physical.setSubtypes(List.of(CardSubtype.ROOM));
        physical.setRoomDoorManaCosts(List.of("{1}{W}", "{2}{W}"));
        var effect = new com.github.laxika.magicalvibes.model.effect.PutCountersEffect(
                CounterType.PLUS_ONE_PLUS_ONE);
        physical.target(com.github.laxika.magicalvibes.model.filter.TargetFilters.creature(), 0, 2)
                .addTrigger(Triggers.doorUnlocked(1), effect);
        Card spell = physical.createRuntimeCopy();
        spell.setSelectedRoomDoor(0);
        spell.clearRuntimeSpellTargets();
        StackEntry entry = new StackEntry(StackEntryType.ENCHANTMENT_SPELL, spell,
                PLAYER1_ID, spell.getName(), List.of());
        entry.setPhysicalCard(physical);
        gd.stack.addLast(entry);

        svc.resolveTopOfStack(gd);

        verify(battlefieldEntryService).putPermanentOntoBattlefield(
                eq(gd), eq(PLAYER1_ID), permanentCaptor.capture(), eq(0), eq(false), any(StackEntry.class));
        Permanent room = permanentCaptor.getValue();
        assertThat(room.isRoomDoorUnlocked(0)).isTrue();
        assertThat(room.getCard().getMaxTargets()).isEqualTo(2);
        assertThat(room.getCard().getMinTargets()).isZero();
    }

    @BeforeEach
    void setUp() {
        sagaChapterService = new SagaChapterService(gameQueryService, gameLogService, triggeredAbilityQueueService);
        svc = new StackResolutionService(
                battlefieldEntryService, sagaChapterService, cloneService, graveyardService,
                legendRuleService, stateBasedActionService, gameQueryService, targetLegalityService,
                gameLogService, effectResolutionService, playerInputService, triggeredAbilityQueueService,
                creatureControlService, stateTriggerService, exileService, null,
                mutationCoordinator, null, attachmentTriggers, null);
        gd = new GameData(UUID.randomUUID(), "test-game", PLAYER1_ID, "Player1");
        gd.playerIds.addAll(List.of(PLAYER1_ID, PLAYER2_ID));
        gd.orderedPlayerIds.addAll(List.of(PLAYER1_ID, PLAYER2_ID));
        gd.playerIdToName.put(PLAYER1_ID, "Player1");
        gd.playerIdToName.put(PLAYER2_ID, "Player2");
        gd.playerBattlefields.put(PLAYER1_ID, new ArrayList<>());
        gd.playerBattlefields.put(PLAYER2_ID, new ArrayList<>());
        gd.playerGraveyards.put(PLAYER1_ID, new ArrayList<>());
        gd.playerGraveyards.put(PLAYER2_ID, new ArrayList<>());
        gd.playerDecks.put(PLAYER1_ID, new ArrayList<>());
        gd.playerDecks.put(PLAYER2_ID, new ArrayList<>());
        gd.playerHands.put(PLAYER1_ID, new ArrayList<>());
        gd.playerHands.put(PLAYER2_ID, new ArrayList<>());

        // Permanents entering the battlefield resolve their effective controller through this call
        // (CR: control-changing gathers such as Gather Specimens); with a bare mock it returns null
        // and blanks out controllerId. Default it to the passed-in controller. Lenient: spells that
        // never reach battlefield entry (countered, fizzled) don't call it.
        lenient().when(battlefieldEntryService.resolveEnteringController(any(), any(), any()))
                .thenAnswer(inv -> inv.getArgument(1));
        lenient().when(gameQueryService.replaceCounters(any(), any(), any(), anyInt()))
                .thenAnswer(inv -> inv.getArgument(3));
        lenient().when(gameQueryService.replaceCounters(any(), any(), any(), any(), anyInt()))
                .thenAnswer(inv -> inv.getArgument(4));
        lenient().when(gameQueryService.replaceCounters(any(), any(), any(), anyInt(), any()))
                .thenAnswer(inv -> inv.getArgument(3));
        lenient().when(gameQueryService.replaceCounters(any(), any(), any(), any(), anyInt(), any()))
                .thenAnswer(inv -> inv.getArgument(4));
    }

    private Card createCreature(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("1G");
        card.setPower(2);
        card.setToughness(2);
        return card;
    }

    private Card createEnchantment(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ENCHANTMENT);
        card.setManaCost("1W");
        return card;
    }

    private Card createAura(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ENCHANTMENT);
        card.setSubtypes(List.of(CardSubtype.AURA));
        card.setManaCost("1W");
        return card;
    }

    private Card createCurseAura(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ENCHANTMENT);
        card.setSubtypes(List.of(CardSubtype.AURA, CardSubtype.CURSE));
        card.setManaCost("2B");
        return card;
    }

    private Card createArtifact(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ARTIFACT);
        card.setManaCost("2");
        return card;
    }

    private Card createPlaneswalker(String name, int loyalty) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.PLANESWALKER);
        card.setManaCost("3U");
        card.setLoyalty(loyalty);
        return card;
    }

    private Card createInstant(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.INSTANT);
        card.setManaCost("R");
        return card;
    }

    private Card createSorcery(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.SORCERY);
        card.setManaCost("1B");
        return card;
    }

    private Card createSaga(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ENCHANTMENT);
        card.setSubtypes(List.of(CardSubtype.SAGA));
        card.setManaCost("3B");
        return card;
    }

    @Nested
    @DisplayName("resolveTopOfStack basics")
    class ResolveTopOfStack {

        @Test
        @DisplayName("Does nothing when the stack is empty")
        void doesNothingWhenStackEmpty() {
            gd.stack.clear();

            svc.resolveTopOfStack(gd);

            assertThat(gd.stack).isEmpty();
            // battlefieldEntryService carries a lenient setUp stub, so verify it via never() rather
            // than verifyNoInteractions (which would trip on the stubbing).
            verify(battlefieldEntryService, never()).putPermanentOntoBattlefield(any(), any(), any());
            verifyNoInteractions(graveyardService,
                    effectResolutionService, stateBasedActionService,
                    gameLogService, stateTriggerService);
        }

        @Test
        @DisplayName("Cleans up state-trigger tracking when entry leaves the stack")
        void cleansUpStateTriggerTracking() {
            Card card = createCreature("Trigger Creature");
            StackEntry entry = new StackEntry(card, PLAYER1_ID);
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(stateTriggerService).cleanupResolvedStateTrigger(gd, entry);
        }

        @Test
        @DisplayName("Broadcasts game state after resolution completes")
        void broadcastsGameStateAfterResolution() {
            Card card = createCreature("Broadcast Creature");
            gd.stack.addLast(new StackEntry(card, PLAYER1_ID));

            svc.resolveTopOfStack(gd);

            verify(mutationCoordinator).invalidateAllPlayerViews(gd);
        }

        @Test
        @DisplayName("Clears priorityPassedBy after resolution")
        void clearsPriorityPassedBy() {
            Card card = createCreature("Test Creature");
            gd.stack.addLast(new StackEntry(card, PLAYER1_ID));
            gd.priorityPassedBy.add(PLAYER1_ID);
            gd.priorityPassedBy.add(PLAYER2_ID);

            svc.resolveTopOfStack(gd);

            assertThat(gd.priorityPassedBy).isEmpty();
        }

        @Test
        @DisplayName("Hands priority back to the active player after resolution")
        void handsPriorityBackToActivePlayer() {
            Card card = createCreature("Test Creature");
            gd.stack.addLast(new StackEntry(card, PLAYER2_ID));
            gd.priorityHolderId = PLAYER2_ID;
            gd.priorityPassedBy.add(PLAYER1_ID);
            gd.priorityPassedBy.add(PLAYER2_ID);

            svc.resolveTopOfStack(gd);

            assertThat(gd.priorityHolderId).isNull();
        }

        @Test
        @DisplayName("Resolves the top (last) entry from the stack")
        void resolvesTopEntry() {
            Card first = createCreature("First Creature");
            Card second = createCreature("Second Creature");
            gd.stack.addLast(new StackEntry(first, PLAYER1_ID));
            gd.stack.addLast(new StackEntry(second, PLAYER1_ID));

            svc.resolveTopOfStack(gd);

            // Second creature (top of stack) should have been passed to battlefield entry
            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER1_ID), permanentCaptor.capture(), anyInt(), anyBoolean(), any(StackEntry.class));
            assertThat(permanentCaptor.getValue().getCard().getName()).isEqualTo("Second Creature");
            // First creature should still be on the stack
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("First Creature");
        }

        @Test
        @DisplayName("Skips SBA when interaction is awaiting input after resolution")
        void skipsStateBasedActionsWhenAwaitingInput() {
            Card card = createCreature("ETB Creature");
            gd.stack.addLast(new StackEntry(card, PLAYER1_ID));
            when(gameQueryService.findPermanentById(eq(gd), any())).thenReturn(new Permanent(card));
            doAnswer(inv -> {
                gd.interaction.beginInteraction(new PendingInteraction.PermanentChoice(null, java.util.List.of(), java.util.List.of(), null, "Choose a permanent."));
                return null;
            }).when(battlefieldEntryService).handleCreatureEnteredBattlefield(
                    any(), any(), any(), any(), anyBoolean(), anyInt(), anyInt(), anyBoolean(), any());

            svc.resolveTopOfStack(gd);

            verify(stateBasedActionService, never()).performStateBasedActions(any());
            verify(legendRuleService, never()).checkLegendRule(any(), any());
        }

        @Test
        @DisplayName("Processes pending may abilities after SBA")
        void processesPendingMayAbilities() {
            Card spell = createInstant("May Instant");
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell,
                    PLAYER1_ID, spell.getName(), List.of());
            gd.stack.addLast(entry);
            gd.pendingMayAbilities.add(
                    new PendingMayAbility(createCreature("May Source"), PLAYER1_ID, List.of(), GameText.plain("May ability")));

            svc.resolveTopOfStack(gd);

            verify(playerInputService).processNextMayAbility(gd);
        }
    }

    @Nested
    @DisplayName("Creature spell resolution")
    class CreatureSpellResolution {

        @Test
        void preservesWaterbendPaymentOnEnteringPermanentAndItsSnapshot() {
            Card card = createCreature("Waterbend creature");
            StackEntry entry = new StackEntry(card, PLAYER1_ID);
            entry.setWaterbendCostPaid(true);
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER1_ID), permanentCaptor.capture(), anyInt(), anyBoolean(), any(StackEntry.class));
            Permanent permanent = permanentCaptor.getValue();
            assertThat(permanent.isWaterbendCostPaid()).isTrue();
            assertThat(new Permanent(permanent).isWaterbendCostPaid()).isTrue();
        }

        @Test
        @DisplayName("Creature enters the battlefield under controller's control")
        void creatureEntersBattlefield() {
            Card card = createCreature("Test Creature");
            gd.stack.addLast(new StackEntry(card, PLAYER1_ID));

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER1_ID), permanentCaptor.capture(), anyInt(), anyBoolean(), any(StackEntry.class));
            assertThat(permanentCaptor.getValue().getCard().getName()).isEqualTo("Test Creature");
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Creature enters under player 2's control when they cast it")
        void creatureEntersForCorrectPlayer() {
            Card card = createCreature("P2 Creature");
            gd.stack.addLast(new StackEntry(card, PLAYER2_ID));

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER2_ID), permanentCaptor.capture(), anyInt(), anyBoolean(), any(StackEntry.class));
            assertThat(permanentCaptor.getValue().getCard().getName()).isEqualTo("P2 Creature");
        }

        @Test
        @DisplayName("Creature spell forwards the X paid to battlefield entry")
        void creatureSpellForwardsXValueToBattlefieldEntry() {
            Card card = createCreature("Hydra");
            card.addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new XValue()));
            StackEntry entry = new StackEntry(StackEntryType.CREATURE_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of(), 3);
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER1_ID), any(Permanent.class), eq(3), eq(false), any(StackEntry.class));
        }

        @Test
        @DisplayName("Creature spell forwards the kicked flag to battlefield entry")
        void creatureSpellForwardsKickedFlagToBattlefieldEntry() {
            Card card = createCreature("Kicked Creature");
            StackEntry entry = new StackEntry(card, PLAYER1_ID);
            entry.setKicked(true);
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER1_ID), any(Permanent.class), eq(0), eq(true), any(StackEntry.class));
        }

        @Test
        @DisplayName("Clone replacement effect skips normal creature resolution")
        void cloneReplacementEffectSkipsCreatureResolution() {
            Card card = createCreature("Clone");
            gd.stack.addLast(new StackEntry(card, PLAYER1_ID));
            when(cloneService.prepareCloneReplacementEffect(
                    any(), any(), any(), any(), anyInt(), anyInt(), any(), anyBoolean())).thenReturn(true);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService, never()).putPermanentOntoBattlefield(
                    any(), any(), any(), anyInt(), anyBoolean());
        }
    }

    @Nested
    @DisplayName("Enchantment spell resolution")
    class EnchantmentSpellResolution {

        /**
         * A Saga's chapter abilities go on the stack through the real trigger pipeline's stack door, so
         * the Saga service gets a real {@link com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService}
         * over this class's mocks, and the layered Saga queries answer with the printed chapters.
         */
        @BeforeEach
        void wireSagaChapterStackDoor() {
            var predicates = new com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService(gameQueryService);
            var conditions = new com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService(
                    gameQueryService, predicates);
            var stackService = new com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService(
                    conditions, gameQueryService,
                    org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.effect.GraveyardTargetingSupport.class),
                    gameLogService,
                    org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.trigger.pipeline.ZoneChangeRequests.class),
                    org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers.class),
                    triggeredAbilityQueueService,
                    new com.github.laxika.magicalvibes.service.effect.AmountEvaluationService(predicates, gameQueryService),
                    predicates,
                    new com.github.laxika.magicalvibes.service.trigger.TriggerTargetCollector(
                            gameQueryService, predicates, targetLegalityService));
            org.springframework.test.util.ReflectionTestUtils.setField(
                    sagaChapterService, "triggeredAbilityStackService", stackService);
            lenient().when(gameQueryService.withQueryScope(any(), any()))
                    .thenAnswer(inv -> inv.<java.util.function.Supplier<?>>getArgument(1).get());
            lenient().when(gameQueryService.sagaFinalChapterNumber(any(), any(Permanent.class)))
                    .thenAnswer(inv -> inv.<Permanent>getArgument(1).getCard().getSagaFinalChapter());
            lenient().when(gameQueryService.sagaChapterAbilities(any(), any(Permanent.class)))
                    .thenAnswer(inv -> inv.<Permanent>getArgument(1).getCard().getTriggeredAbilities());
        }

        @Test
        @DisplayName("Non-aura enchantment enters the battlefield")
        void nonAuraEntersBattlefield() {
            Card card = createEnchantment("Test Enchantment");
            StackEntry entry = new StackEntry(StackEntryType.ENCHANTMENT_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of());
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER1_ID), permanentCaptor.capture(), eq(0), eq(false), any(StackEntry.class));
            assertThat(permanentCaptor.getValue().getCard().getName()).isEqualTo("Test Enchantment");
        }

        @Test
        @DisplayName("Warped enchantment schedules exile at the next end step")
        void warpedEnchantmentSchedulesExile() {
            Card card = createEnchantment("Warped Enchantment");
            StackEntry entry = new StackEntry(StackEntryType.ENCHANTMENT_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of());
            entry.setCastWithWarp(true);
            gd.stack.addLast(entry);
            when(gameQueryService.findPermanentById(eq(gd), any())).thenReturn(new Permanent(card));

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER1_ID), permanentCaptor.capture(), eq(0), eq(false), any(StackEntry.class));
            assertThat(DelayedPermanentMoves.waiting(gd))
                    .anyMatch(action -> action.permanentId().equals(permanentCaptor.getValue().getId()));
        }

        @Test
        @DisplayName("Enchantment spell forwards the X paid to battlefield entry")
        void enchantmentSpellForwardsXValueToBattlefieldEntry() {
            Card card = createEnchantment("Iceberg-like");
            card.addStaticEffect(new EnterWithCountersEffect(CounterType.ICE, new XValue()));
            StackEntry entry = new StackEntry(StackEntryType.ENCHANTMENT_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of(), 3);
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER1_ID), any(Permanent.class), eq(3), eq(false), any(StackEntry.class));
        }

        @Test
        @DisplayName("Aura attaches to its target permanent")
        void auraAttachesToTarget() {
            Card targetCard = createCreature("Target Creature");
            Permanent targetPerm = new Permanent(targetCard);
            UUID targetId = targetPerm.getId();
            gd.playerBattlefields.get(PLAYER2_ID).add(targetPerm);
            when(gameQueryService.findPermanentById(gd, targetId)).thenReturn(targetPerm);

            Card aura = createAura("Test Aura");
            StackEntry entry = new StackEntry(StackEntryType.ENCHANTMENT_SPELL, aura,
                    PLAYER1_ID, aura.getName(), List.of(), 0, targetId, null);
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER1_ID), permanentCaptor.capture(), anyInt(), anyBoolean(), any(StackEntry.class));
            assertThat(permanentCaptor.getValue().getAttachedTo()).isEqualTo(targetId);
        }

        @Test
        @DisplayName("Aura fizzles when target is no longer on the battlefield")
        void auraFizzlesWhenTargetGone() {
            UUID removedTargetId = UUID.randomUUID();

            Card aura = createAura("Fizzle Aura");
            StackEntry entry = new StackEntry(StackEntryType.ENCHANTMENT_SPELL, aura,
                    PLAYER1_ID, aura.getName(), List.of(), 0, removedTargetId, null);
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService, never()).putPermanentOntoBattlefield(
                    any(), any(), any(), anyInt(), anyBoolean());
            verify(graveyardService).addCardToGraveyardFromSpell(gd, PLAYER1_ID, aura, PLAYER1_ID);
        }

        @Test
        @DisplayName("Curse aura enters the battlefield attached to target player")
        void curseAuraEntersAttachedToPlayer() {
            Card curse = createCurseAura("Test Curse");
            StackEntry entry = new StackEntry(StackEntryType.ENCHANTMENT_SPELL, curse,
                    PLAYER1_ID, curse.getName(), List.of(), 0, PLAYER2_ID, null);
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER1_ID), permanentCaptor.capture(), anyInt(), anyBoolean(), any(StackEntry.class));
            assertThat(permanentCaptor.getValue().getAttachedTo()).isEqualTo(PLAYER2_ID);
        }

        @Test
        @DisplayName("Curse aura fizzles when target player is no longer in the game")
        void curseAuraFizzlesWhenTargetPlayerGone() {
            UUID nonExistentPlayerId = UUID.randomUUID();
            Card curse = createCurseAura("Fizzle Curse");
            StackEntry entry = new StackEntry(StackEntryType.ENCHANTMENT_SPELL, curse,
                    PLAYER1_ID, curse.getName(), List.of(), 0, nonExistentPlayerId, null);
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService, never()).putPermanentOntoBattlefield(
                    any(), any(), any(), anyInt(), anyBoolean());
            verify(graveyardService).addCardToGraveyardFromSpell(gd, PLAYER1_ID, curse, PLAYER1_ID);
        }

        @Test
        @DisplayName("Control-changing aura steals the enchanted permanent")
        void controlChangingAuraStealsPermanent() {
            Card targetCard = createCreature("Steal Target");
            Permanent targetPerm = new Permanent(targetCard);
            UUID targetId = targetPerm.getId();
            gd.playerBattlefields.get(PLAYER2_ID).add(targetPerm);
            when(gameQueryService.findPermanentById(gd, targetId)).thenReturn(targetPerm);

            Card aura = createAura("Control Aura");
            aura.addStaticEffect(new ControlEnchantedCreatureEffect());
            StackEntry entry = new StackEntry(StackEntryType.ENCHANTMENT_SPELL, aura,
                    PLAYER1_ID, aura.getName(), List.of(), 0, targetId, null);
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(creatureControlService).applyControlEffect(eq(gd), eq(PLAYER1_ID), eq(targetPerm),
                    any(ControlEnchantedCreatureEffect.class),
                    eq(com.github.laxika.magicalvibes.model.effect.Duration.WHILE_ATTACHED),
                    any(UUID.class), eq("Control Aura"));
        }

        @Test
        @DisplayName("Saga enters the battlefield with 1 lore counter")
        void sagaEntersWithLoreCounter() {
            Card saga = createSaga("Test Saga");
            saga.addTrigger(Triggers.chapter(1), new GainLifeEffect(2));
            StackEntry entry = new StackEntry(StackEntryType.ENCHANTMENT_SPELL, saga,
                    PLAYER1_ID, saga.getName(), List.of());
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER1_ID), permanentCaptor.capture(), eq(0), eq(false), any(StackEntry.class));
            assertThat(permanentCaptor.getValue().getCounterCount(CounterType.LORE)).isEqualTo(1);
        }

        @Test
        @DisplayName("Saga ETB pushes chapter I ability onto the stack")
        void sagaEtbTriggersChapterI() {
            Card saga = createSaga("Test Saga");
            saga.addTrigger(Triggers.chapter(1), DealDamageEffect.to(Subjects.eachOpponent(), 2));
            saga.addTrigger(Triggers.chapter(1), new GainLifeEffect(2));
            saga.addTrigger(Triggers.chapter(2), new GainLifeEffect(3));
            StackEntry entry = new StackEntry(StackEntryType.ENCHANTMENT_SPELL, saga,
                    PLAYER1_ID, saga.getName(), List.of());
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            // Chapter I ability should be on the stack after resolution
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
            assertThat(gd.stack.getFirst().getDescription()).contains("chapter I");
            assertThat(gd.stack.getFirst().getEffectsToResolve()).hasSize(2);
        }

        @Test
        @DisplayName("Non-saga enchantment does not get lore counters")
        void nonSagaDoesNotGetLoreCounters() {
            Card enchantment = createEnchantment("Regular Enchantment");
            StackEntry entry = new StackEntry(StackEntryType.ENCHANTMENT_SPELL, enchantment,
                    PLAYER1_ID, enchantment.getName(), List.of());
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER1_ID), permanentCaptor.capture(), eq(0), eq(false), any(StackEntry.class));
            assertThat(permanentCaptor.getValue().getCounterCount(CounterType.LORE)).isZero();
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Saga ETB logs the lore counter addition")
        void sagaEtbLogsLoreCounter() {
            Card saga = createSaga("Chainer's Torment");
            saga.addTrigger(Triggers.chapter(1), new GainLifeEffect(2));
            StackEntry entry = new StackEntry(StackEntryType.ENCHANTMENT_SPELL, saga,
                    PLAYER1_ID, saga.getName(), List.of());
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Chainer's Torment enters with 1 lore counter(s).")));
            verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Chainer's Torment's chapter I ability triggers.")));
        }

        @Test
        @DisplayName("Saga chapter I ability has correct source permanent ID")
        void sagaChapterHasSourcePermanentId() {
            Card saga = createSaga("Test Saga");
            saga.addTrigger(Triggers.chapter(1), new GainLifeEffect(2));
            StackEntry entry = new StackEntry(StackEntryType.ENCHANTMENT_SPELL, saga,
                    PLAYER1_ID, saga.getName(), List.of());
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER1_ID), permanentCaptor.capture(), eq(0), eq(false), any(StackEntry.class));
            UUID sagaPermanentId = permanentCaptor.getValue().getId();

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getSourcePermanentId()).isEqualTo(sagaPermanentId);
        }
    }

    @Nested
    @DisplayName("Artifact spell resolution")
    class ArtifactSpellResolution {

        @Test
        @DisplayName("Artifact enters the battlefield")
        void artifactEntersBattlefield() {
            Card card = createArtifact("Test Artifact");
            StackEntry entry = new StackEntry(StackEntryType.ARTIFACT_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of());
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER1_ID), permanentCaptor.capture(), anyInt(), anyBoolean(), any(StackEntry.class));
            assertThat(permanentCaptor.getValue().getCard().getName()).isEqualTo("Test Artifact");
        }

        @Test
        @DisplayName("Artifact spell forwards the X paid to battlefield entry")
        void artifactSpellForwardsXValueToBattlefieldEntry() {
            Card card = createArtifact("X Counter Artifact");
            card.addStaticEffect(new EnterWithCountersEffect(CounterType.CHARGE, new XValue()));
            StackEntry entry = new StackEntry(StackEntryType.ARTIFACT_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of(), 5);
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER1_ID), any(Permanent.class), eq(5), eq(false), any(StackEntry.class));
        }

        @Test
        @DisplayName("Clone replacement effect skips normal artifact resolution")
        void cloneReplacementEffectSkipsArtifactResolution() {
            Card card = createArtifact("Clone Artifact");
            StackEntry entry = new StackEntry(StackEntryType.ARTIFACT_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of());
            gd.stack.addLast(entry);
            when(cloneService.prepareCloneReplacementEffect(any(), any(), any(), any(), anyInt())).thenReturn(true);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService, never()).putPermanentOntoBattlefield(
                    any(), any(), any(), anyInt(), anyBoolean());
        }

        @Test
        @DisplayName("ChooseCardNameOnEnterEffect defers resolution for name choice")
        void chooseCardNameOnEnterDefersResolution() {
            Card card = createArtifact("Pithing Needle");
            card.addStaticEffect(new ChooseCardNameOnEnterEffect());
            StackEntry entry = new StackEntry(StackEntryType.ARTIFACT_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of());
            gd.stack.addLast(entry);
            when(playerInputService.beginCardNameChoice(
                    gd, PLAYER1_ID, card, List.of(), false, false, null)).thenReturn(true);

            svc.resolveTopOfStack(gd);

            verify(playerInputService).beginCardNameChoice(
                    gd, PLAYER1_ID, card, List.of(), false, false, null);
            verify(battlefieldEntryService, never()).putPermanentOntoBattlefield(any(), any(), any());
        }

        @Test
        @DisplayName("ChooseCardNameOnEnterEffect forwards a required card type")
        void chooseCardNameOnEnterForwardsRequiredType() {
            Card card = createArtifact("Petrified Hamlet");
            card.addStaticEffect(new ChooseCardNameOnEnterEffect(CardType.LAND));
            StackEntry entry = new StackEntry(StackEntryType.ARTIFACT_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of());
            gd.stack.addLast(entry);
            when(playerInputService.beginCardNameChoice(
                    gd, PLAYER1_ID, card, List.of(), false, false, null, CardType.LAND)).thenReturn(true);

            svc.resolveTopOfStack(gd);

            verify(playerInputService).beginCardNameChoice(
                    gd, PLAYER1_ID, card, List.of(), false, false, null, CardType.LAND);
            verify(battlefieldEntryService, never()).putPermanentOntoBattlefield(any(), any(), any());
        }
    }

    @Nested
    @DisplayName("Planeswalker spell resolution")
    class PlaneswalkerSpellResolution {

        @Test
        @DisplayName("Planeswalker is instructed to enter with its starting loyalty counters")
        void planeswalkerEntersWithLoyalty() {
            Card card = createPlaneswalker("Test Planeswalker", 4);
            StackEntry entry = new StackEntry(StackEntryType.PLANESWALKER_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of());
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER1_ID), permanentCaptor.capture());
            assertThat(permanentCaptor.getValue().takeInstructedEntryCounters())
                    .containsExactly(java.util.Map.entry(CounterType.LOYALTY, 4));
        }

        @Test
        @DisplayName("Planeswalker is not summoning sick")
        void planeswalkerNotSummoningSick() {
            Card card = createPlaneswalker("Active Planeswalker", 3);
            StackEntry entry = new StackEntry(StackEntryType.PLANESWALKER_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of());
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER1_ID), permanentCaptor.capture());
            assertThat(permanentCaptor.getValue().isSummoningSick()).isFalse();
        }

        @Test
        @DisplayName("Planeswalker with null loyalty enters with 0 loyalty counters")
        void planeswalkerNullLoyaltyDefaultsToZero() {
            Card card = createPlaneswalker("Zero PW", 0);
            card.setLoyalty(null);
            StackEntry entry = new StackEntry(StackEntryType.PLANESWALKER_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of());
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(PLAYER1_ID), permanentCaptor.capture());
            assertThat(permanentCaptor.getValue().getCounterCount(CounterType.LOYALTY)).isZero();
            // SBA would destroy the 0-loyalty planeswalker in production
            verify(stateBasedActionService).performStateBasedActions(gd);
        }
    }

    @Nested
    @DisplayName("Spell and ability resolution")
    class SpellAndAbilityResolution {

        @Test
        @DisplayName("Instant resolves and goes to graveyard")
        void instantGoesToGraveyard() {
            Card card = createInstant("Test Instant");
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of());
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(effectResolutionService).resolveEffects(gd, entry);
            verify(graveyardService).addCardToGraveyardFromSpell(gd, PLAYER1_ID, card, PLAYER1_ID);
        }

        @Test
        @DisplayName("Sorcery resolves and goes to graveyard")
        void sorceryGoesToGraveyard() {
            Card card = createSorcery("Test Sorcery");
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of());
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(effectResolutionService).resolveEffects(gd, entry);
            verify(graveyardService).addCardToGraveyardFromSpell(gd, PLAYER1_ID, card, PLAYER1_ID);
        }

        @Test
        @DisplayName("Targeted spell fizzles when target is gone and goes to graveyard")
        void targetedSpellFizzlesGoesToGraveyard() {
            UUID nonExistentTarget = UUID.randomUUID();
            Card card = createInstant("Fizzle Instant");
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of(), 0, nonExistentTarget, null);
            gd.stack.addLast(entry);
            when(targetLegalityService.isTargetIllegalOnResolution(gd, entry)).thenReturn(true);

            svc.resolveTopOfStack(gd);

            verify(graveyardService).addCardToGraveyardFromSpell(gd, PLAYER1_ID, card, PLAYER1_ID);
            verify(effectResolutionService, never()).resolveEffects(any(), any());
        }

        @Test
        @DisplayName("Fizzled copy does not go to graveyard (ceases to exist)")
        void fizzledCopyCeasesToExist() {
            UUID nonExistentTarget = UUID.randomUUID();
            Card card = createInstant("Copy Fizzle");
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of(), 0, nonExistentTarget, null);
            entry.setCopy(true);
            gd.stack.addLast(entry);
            when(targetLegalityService.isTargetIllegalOnResolution(gd, entry)).thenReturn(true);

            svc.resolveTopOfStack(gd);

            verify(graveyardService, never()).addCardToGraveyardFromSpell(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Triggered ability that fizzles does not go to graveyard")
        void triggeredAbilityFizzleNoGraveyard() {
            UUID nonExistentTarget = UUID.randomUUID();
            Card card = createCreature("Trigger Source");
            StackEntry entry = TestStackDoor.triggered(card,
                    PLAYER1_ID, "Trigger Source's ability", List.of(), 0, nonExistentTarget, null);
            gd.stack.addLast(entry);
            when(targetLegalityService.isTargetIllegalOnResolution(gd, entry)).thenReturn(true);

            svc.resolveTopOfStack(gd);

            verify(graveyardService, never()).addCardToGraveyardFromSpell(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Flashback spell that fizzles is exiled instead of going to graveyard")
        void flashbackSpellFizzlesIsExiled() {
            UUID nonExistentTarget = UUID.randomUUID();
            Card card = createInstant("Flashback Fizzle");
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of(), 0, nonExistentTarget, null);
            entry.setCastWithFlashback(true);
            gd.stack.addLast(entry);
            when(targetLegalityService.isTargetIllegalOnResolution(gd, entry)).thenReturn(true);

            svc.resolveTopOfStack(gd);

            verify(exileService).exileCard(gd, PLAYER1_ID, card);
            verify(graveyardService, never()).addCardToGraveyardFromSpell(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Flashback spell resolves and is exiled instead of going to graveyard (CR 702.33a)")
        void flashbackSpellResolvesIsExiled() {
            Card card = createSorcery("Flashback Sorcery");
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of());
            entry.setCastWithFlashback(true);
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            assertThat(gd.getPlayerExiledCards(PLAYER1_ID))
                    .anyMatch(c -> c.getName().equals("Flashback Sorcery"));
            verify(graveyardService, never()).addCardToGraveyardFromSpell(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Flashback overrides return-to-hand (CR 702.33a)")
        void flashbackOverridesReturnToHand() {
            Card card = createSorcery("Flashback Buyback");
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of());
            entry.setCastWithFlashback(true);
            entry.setReturnToHandAfterResolving(true);
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            // Flashback exile overrides return-to-hand per CR 702.33a
            assertThat(gd.getPlayerExiledCards(PLAYER1_ID))
                    .anyMatch(c -> c.getName().equals("Flashback Buyback"));
            assertThat(gd.playerHands.get(PLAYER1_ID))
                    .noneMatch(c -> c.getName().equals("Flashback Buyback"));
        }

        @Test
        @DisplayName("ExileSpellEffect causes spell to be exiled instead of going to graveyard")
        void exileSpellEffectExilesSpell() {
            Card card = createInstant("Exile Instant");
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of(new ExileSpellEffect()));
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            assertThat(gd.getPlayerExiledCards(PLAYER1_ID))
                    .anyMatch(c -> c.getName().equals("Exile Instant"));
            verify(graveyardService, never()).addCardToGraveyardFromSpell(any(), any(), any(), any());
        }

        @Test
        @DisplayName("ReturnToHandAfterResolving sends spell back to hand")
        void returnToHandAfterResolving() {
            Card card = createSorcery("Buyback Sorcery");
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of());
            entry.setReturnToHandAfterResolving(true);
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            assertThat(gd.playerHands.get(PLAYER1_ID))
                    .anyMatch(c -> c.getName().equals("Buyback Sorcery"));
            verify(graveyardService, never()).addCardToGraveyardFromSpell(any(), any(), any(), any());
        }

        @Test
        @DisplayName("ShuffleIntoLibraryEffect shuffles spell into library")
        void shuffleIntoLibraryEffect() {
            Card card = createSorcery("Shuffle Sorcery");
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of(new ShuffleIntoLibraryEffect()));
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            assertThat(gd.playerDecks.get(PLAYER1_ID))
                    .anyMatch(c -> c.getName().equals("Shuffle Sorcery"));
            verify(graveyardService, never()).addCardToGraveyardFromSpell(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Copy of a spell ceases to exist (does not go to graveyard)")
        void copyCeasesToExist() {
            Card card = createInstant("Copied Spell");
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of());
            entry.setCopy(true);
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(graveyardService, never()).addCardToGraveyardFromSpell(any(), any(), any(), any());
            assertThat(gd.getPlayerExiledCards(PLAYER1_ID))
                    .noneMatch(c -> c.getName().equals("Copied Spell"));
        }

        @Test
        @DisplayName("Activated ability resolves without going to graveyard")
        void activatedAbilityDoesNotGoToGraveyard() {
            Card card = createCreature("Ability Source");
            StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, card,
                    PLAYER1_ID, "Ability Source's ability", List.of());
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            verify(graveyardService, never()).addCardToGraveyardFromSpell(any(), any(), any(), any());
        }

        @Test
        @DisplayName("End turn requested exiles the resolving spell")
        void endTurnRequestedExilesSpell() {
            Card card = createSorcery("End Turn Sorcery");
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of());
            gd.stack.addLast(entry);
            gd.endTurnRequested = true;

            svc.resolveTopOfStack(gd);

            verify(exileService).exileCard(gd, PLAYER1_ID, card);
            verify(graveyardService, never()).addCardToGraveyardFromSpell(any(), any(), any(), any());
            assertThat(gd.endTurnRequested).isFalse();
        }

        @Test
        @DisplayName("End turn requested with a copy does not exile (ceases to exist)")
        void endTurnRequestedCopyCeasesToExist() {
            Card card = createInstant("End Turn Copy");
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of());
            entry.setCopy(true);
            gd.stack.addLast(entry);
            gd.endTurnRequested = true;

            svc.resolveTopOfStack(gd);

            verify(exileService, never()).exileCard(any(), any(), any());
            verify(graveyardService, never()).addCardToGraveyardFromSpell(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Non-targeting spell does not fizzle even without valid target")
        void nonTargetingSpellDoesNotFizzle() {
            UUID nonExistentTarget = UUID.randomUUID();
            Card card = createSorcery("Non-Targeting Sorcery");
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of(), 0, nonExistentTarget, null);
            entry.setNonTargeting(true);
            gd.stack.addLast(entry);

            svc.resolveTopOfStack(gd);

            // Spell resolved normally and goes to graveyard (not fizzled)
            verify(effectResolutionService).resolveEffects(gd, entry);
            verify(graveyardService).addCardToGraveyardFromSpell(gd, PLAYER1_ID, card, PLAYER1_ID);
        }
    }

    @Nested
    @DisplayName("Replacements for a resolved instant or sorcery that would go to the graveyard")
    class ResolvedSpellGraveyardReplacements {

        @Captor private ArgumentCaptor<ChoiceContext.ResolvingSpellReplacementChoice> choiceCaptor;

        private StackEntry instantOnStack(Card card) {
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of());
            gd.stack.addLast(entry);
            return entry;
        }

        private Permanent permanentOnBattlefield(String name, UUID controllerId) {
            Permanent permanent = new Permanent(createArtifact(name));
            lenient().when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            lenient().when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(controllerId);
            return permanent;
        }

        private SpellExileReplacement dreamCounter() {
            return new SpellExileReplacement(TriggeringSpellExile.DREAM_COUNTER, null,
                    createCreature("Goliath Daydreamer"), 0);
        }

        private SpellExileReplacement trackedBy(Permanent source) {
            return new SpellExileReplacement(TriggeringSpellExile.TRACKED_BY_SOURCE, source.getId(),
                    source.getCard(), 0);
        }

        @Test
        @DisplayName("A lone replacement applies without asking")
        void loneReplacementAppliesWithoutAsking() {
            Card card = createInstant("Dream Instant");
            StackEntry entry = instantOnStack(card);
            entry.getTriggeredExileReplacements().add(dreamCounter());

            svc.resolveTopOfStack(gd);

            assertThat(gd.exiledCardsWithCounter(CounterType.DREAM)).containsEntry(card.getId(), 1);
            verify(playerInputService, never()).beginResolvingSpellReplacementChoice(any(), any());
            verify(graveyardService, never()).addCardToGraveyardFromSpell(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Replacements with the same outcome apply once without asking")
        void sameOutcomeReplacementsApplyWithoutAsking() {
            Card card = createInstant("Dream Instant");
            StackEntry entry = instantOnStack(card);
            entry.getTriggeredExileReplacements().add(dreamCounter());
            entry.getTriggeredExileReplacements().add(dreamCounter());

            svc.resolveTopOfStack(gd);

            assertThat(gd.exiledCardsWithCounter(CounterType.DREAM)).containsEntry(card.getId(), 1);
            verify(playerInputService, never()).beginResolvingSpellReplacementChoice(any(), any());
        }

        @Test
        @DisplayName("Replacements with different outcomes ask the spell's controller, naming another player's source")
        void differentOutcomesAskTheController() {
            Permanent rod = permanentOnBattlefield("Rod of Absorption", PLAYER2_ID);
            Card card = createInstant("Contested Instant");
            StackEntry entry = instantOnStack(card);
            entry.getTriggeredExileReplacements().add(trackedBy(rod));
            entry.getTriggeredExileReplacements().add(dreamCounter());
            entry.setCastWithFlashback(true);

            svc.resolveTopOfStack(gd);

            verify(playerInputService).beginResolvingSpellReplacementChoice(eq(gd), choiceCaptor.capture());
            assertThat(choiceCaptor.getValue().controllerId()).isEqualTo(PLAYER1_ID);
            assertThat(choiceCaptor.getValue().options())
                    .extracting(ChoiceContext.ResolvingSpellReplacementChoice.Option::label)
                    .containsExactly("Exile it", "Exile it with Rod of Absorption controlled by Player2",
                            "Exile it with a dream counter");
            assertThat(gd.findExiledCard(card.getId())).isNull();
            verify(graveyardService, never()).addCardToGraveyardFromSpell(any(), any(), any(), any());
        }

        @Test
        @DisplayName("A source-tracked exile whose source has left counts as a plain exile")
        void trackedExileWithGoneSourceIsPlainExile() {
            Permanent goneRod = new Permanent(createArtifact("Rod of Absorption"));
            Card card = createInstant("Flashback Instant");
            StackEntry entry = instantOnStack(card);
            entry.getTriggeredExileReplacements().add(trackedBy(goneRod));
            entry.setCastWithFlashback(true);

            svc.resolveTopOfStack(gd);

            verify(playerInputService, never()).beginResolvingSpellReplacementChoice(any(), any());
            assertThat(gd.findExiledCard(card.getId())).isNotNull();
            assertThat(gd.getCardsExiledByPermanent(goneRod.getId())).isEmpty();
        }

        @Test
        @DisplayName("The spell's own exile instruction wins over every graveyard replacement")
        void ownExileInstructionWins() {
            Permanent rod = permanentOnBattlefield("Rod of Absorption", PLAYER2_ID);
            Card card = createInstant("Self-Exiling Instant");
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card,
                    PLAYER1_ID, card.getName(), List.of(new ExileSpellEffect()));
            gd.stack.addLast(entry);
            entry.getTriggeredExileReplacements().add(trackedBy(rod));
            entry.getTriggeredExileReplacements().add(dreamCounter());

            svc.resolveTopOfStack(gd);

            verify(playerInputService, never()).beginResolvingSpellReplacementChoice(any(), any());
            assertThat(gd.findExiledCard(card.getId())).isNotNull();
            assertThat(gd.getCardsExiledByPermanent(rod.getId())).isEmpty();
            assertThat(gd.exiledCardsWithCounter(CounterType.DREAM)).doesNotContainKey(card.getId());
        }

        @Test
        @DisplayName("Answering the choice applies the picked replacement")
        void answeringAppliesThePickedReplacement() {
            Permanent rod = permanentOnBattlefield("Rod of Absorption", PLAYER2_ID);
            Card card = createInstant("Contested Instant");
            var options = List.of(
                    new ChoiceContext.ResolvingSpellReplacementChoice.Option("Exile it with Rod of Absorption",
                            ChoiceContext.ResolvingSpellReplacementChoice.Kind.TRIGGERED, trackedBy(rod)),
                    new ChoiceContext.ResolvingSpellReplacementChoice.Option("Exile it with a dream counter",
                            ChoiceContext.ResolvingSpellReplacementChoice.Kind.TRIGGERED, dreamCounter()));

            svc.resolveResolvingSpellReplacementChoice(gd, new ChoiceContext.ResolvingSpellReplacementChoice(
                    PLAYER1_ID, PLAYER1_ID, card, card, options), "Exile it with Rod of Absorption");

            assertThat(gd.getCardsExiledByPermanent(rod.getId())).containsExactly(card);
            assertThat(gd.exiledCardsWithCounter(CounterType.DREAM)).doesNotContainKey(card.getId());
        }

        private GraveyardService.GraveyardExile staticExile(String sourceName,
                                                            GraveyardExileReplacementEffect.Rider rider) {
            return new GraveyardService.GraveyardExile(new GraveyardExileReplacementEffect(
                    GraveyardExileReplacementEffect.Graveyards.ANY, false, null, null, false, false, false, false,
                    rider), createEnchantment(sourceName), UUID.randomUUID());
        }

        @Test
        @DisplayName("Static graveyard exiles compete with the spell's own replacement in one choice")
        void staticGraveyardExilesCompeteWithOwnReplacement() {
            Card card = createInstant("Dream Instant");
            StackEntry entry = instantOnStack(card);
            entry.getTriggeredExileReplacements().add(dreamCounter());
            when(graveyardService.resolvingSpellGraveyardExiles(eq(gd), eq(PLAYER1_ID), any(Card.class),
                    eq(PLAYER1_ID))).thenReturn(List.of(
                    staticExile("Rest in Peace", GraveyardExileReplacementEffect.Rider.NONE),
                    staticExile("Dauthi Voidwalker", GraveyardExileReplacementEffect.Rider.VOID_COUNTER)));

            svc.resolveTopOfStack(gd);

            verify(playerInputService).beginResolvingSpellReplacementChoice(eq(gd), choiceCaptor.capture());
            assertThat(choiceCaptor.getValue().options())
                    .extracting(ChoiceContext.ResolvingSpellReplacementChoice.Option::label)
                    .containsExactly("Exile it with a dream counter", "Exile it",
                            "Exile it with a void counter (Dauthi Voidwalker)");
            assertThat(gd.findExiledCard(card.getId())).isNull();
            verify(graveyardService, never()).addCardToGraveyardFromSpell(any(), any(), any(), any());
        }

        @Test
        @DisplayName("A plain static graveyard exile is the same outcome as the spell's own plain exile")
        void plainStaticExileMatchesOwnPlainExile() {
            Card card = createInstant("Flashback Instant");
            StackEntry entry = instantOnStack(card);
            entry.setCastWithFlashback(true);
            when(graveyardService.resolvingSpellGraveyardExiles(eq(gd), eq(PLAYER1_ID), any(Card.class),
                    eq(PLAYER1_ID))).thenReturn(List.of(
                    staticExile("Rest in Peace", GraveyardExileReplacementEffect.Rider.NONE)));

            svc.resolveTopOfStack(gd);

            verify(playerInputService, never()).beginResolvingSpellReplacementChoice(any(), any());
            assertThat(gd.findExiledCard(card.getId())).isNotNull();
        }

        @Test
        @DisplayName("Without a replacement of its own, the spell leaves static graveyard exiles to the graveyard move")
        void noOwnReplacementLeavesStaticExilesToGraveyardMove() {
            Card card = createInstant("Plain Instant");
            instantOnStack(card);

            svc.resolveTopOfStack(gd);

            verify(graveyardService, never()).resolvingSpellGraveyardExiles(any(), any(), any(), any());
            verify(graveyardService).addCardToGraveyardFromSpell(gd, PLAYER1_ID, card, PLAYER1_ID);
        }

        @Test
        @DisplayName("Answering with a static graveyard exile applies it with its rider and source")
        void answeringWithStaticExileAppliesIt() {
            Card card = createInstant("Contested Instant");
            UUID voidwalkerId = UUID.randomUUID();
            var options = List.of(
                    new ChoiceContext.ResolvingSpellReplacementChoice.Option("Exile it with rebound",
                            ChoiceContext.ResolvingSpellReplacementChoice.Kind.REBOUND, null),
                    new ChoiceContext.ResolvingSpellReplacementChoice.Option(
                            "Exile it with a void counter (Dauthi Voidwalker)",
                            ChoiceContext.ResolvingSpellReplacementChoice.Kind.STATIC_EXILE, null,
                            new ChoiceContext.GraveyardExileReplacementChoice.Option(
                                    "Exile it with a void counter (Dauthi Voidwalker)",
                                    GraveyardExileReplacementEffect.Rider.VOID_COUNTER, voidwalkerId)));

            svc.resolveResolvingSpellReplacementChoice(gd, new ChoiceContext.ResolvingSpellReplacementChoice(
                    PLAYER1_ID, PLAYER2_ID, card, card, options), "Exile it with a void counter (Dauthi Voidwalker)");

            verify(graveyardService).exileInsteadOfGraveyard(gd, PLAYER2_ID, card,
                    GraveyardExileReplacementEffect.Rider.VOID_COUNTER, voidwalkerId);
            assertThat(gd.temporaryGlobalTriggeredAbilities).isEmpty();
        }

        @Test
        @DisplayName("Answering with a label that isn't offered is rejected")
        void answeringWithUnofferedLabelIsRejected() {
            Card card = createInstant("Contested Instant");
            var options = List.of(new ChoiceContext.ResolvingSpellReplacementChoice.Option("Exile it",
                    ChoiceContext.ResolvingSpellReplacementChoice.Kind.EXILE, null));
            var choice = new ChoiceContext.ResolvingSpellReplacementChoice(
                    PLAYER1_ID, PLAYER1_ID, card, card, options);

            org.assertj.core.api.Assertions.assertThatThrownBy(
                            () -> svc.resolveResolvingSpellReplacementChoice(gd, choice, "Put it in a graveyard"))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(gd.findExiledCard(card.getId())).isNull();
        }
    }
}
