package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.testutil.DelayedPermanentMoves;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;
import com.github.laxika.magicalvibes.testutil.TestDepartures;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.FlickerEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTiming;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.CloneService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit tests for {@link FlickerEffectHandler}'s delayed ({@code AT_STEP}) TARGET and SELF paths.
 * The IMMEDIATE and TARGET_PLAYERS_PERMANENTS paths are covered by the behavioral card tests
 * (Daydream, Siren's Ruse, Sudden Disappearance).
 */
@ExtendWith(MockitoExtension.class)
class FlickerEffectHandlerTest {

    @Mock private GraveyardService graveyardService;
    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private PlayerInputService playerInputService;
    @Mock private BattlefieldEntryService battlefieldEntryService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private DrawService drawService;
    @Mock private AmountEvaluationService amountEvaluationService;
    @Mock private GraveyardReturnSupport graveyardReturnSupport;
    @Mock private GrantKeywordEffectHandler grantKeywordEffectHandler;
    @Mock private CloneService cloneService;
    @Mock private BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    @Mock private PermanentCounterSupport permanentCounterSupport;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private final DepartureService departureService = TestDepartures.moving();
    private FlickerEffectHandler handler;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        handler = new FlickerEffectHandler(gameQueryService,
                gameLogService, permanentRemovalService, departureService, battlefieldEntryService,
                drawService, amountEvaluationService, graveyardReturnSupport, grantKeywordEffectHandler,
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.input.PlayerInputService.class),
                cloneService, battlefieldEntryBatchSupport,
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.state.StateTriggerService.class),
                new com.github.laxika.magicalvibes.service.effect.SubjectResolutionService(gameQueryService,
                        predicateEvaluationService,
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.target.TargetLegalityService.class)),
                permanentCounterSupport);
    }

    private Permanent onBattlefield(Card card) {
        Permanent permanent = new Permanent(card);
        gd.playerBattlefields.get(player1Id).add(permanent);
        return permanent;
    }

    private List<Permanent> onBattlefield() {
        return gd.playerBattlefields.values().stream().flatMap(List::stream).toList();
    }

    private Card createCreatureCard(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setPower(2);
        card.setToughness(2);
        return card;
    }

    private Card createPlaneswalkerCard(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.PLANESWALKER);
        card.setLoyalty(3);
        return card;
    }

    @Test
    @DisplayName("Global delayed flicker exiles matching permanents from every battlefield and returns each under its owner's control")
    void globalDelayedFlickerExilesEveryBattlefield() {
        Permanent first = onBattlefield(createCreatureCard("Grizzly Bears"));
        Permanent second = new Permanent(createCreatureCard("Llanowar Elves"));
        gd.playerBattlefields.get(player2Id).add(second);

        when(predicateEvaluationService.matchesPermanentPredicate(
                any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class)))
                .thenReturn(true);
        when(gameQueryService.findPermanentController(gd, first.getId())).thenReturn(player1Id);
        when(gameQueryService.findPermanentController(gd, second.getId())).thenReturn(player2Id);

        Card sourceCard = createCreatureCard("Planar Guide");
        FlickerEffect effect = FlickerEffect.exileAllPlayersPermanentsReturnAtStep(
                new com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate(), TurnStep.END_STEP);
        StackEntry entry = StackEntry.builder(StackEntryType.ACTIVATED_ABILITY, sourceCard, player1Id,
                sourceCard.getName(), List.of(effect))
                .sourcePermanentId((UUID) null).targetIds(List.<UUID>of()).build();

        handler.resolve(gd, entry, effect);

        assertThat(onBattlefield()).doesNotContain(first);
        assertThat(onBattlefield()).doesNotContain(second);
        verify(departureService).departNow(eq(gd),
                eq(DepartureBatch.moving(List.of(first, second), Destination.exile())), any());
        assertThat(DelayedPermanentMoves.waitingExileReturns(gd))
                .singleElement()
                .satisfies(pending -> {
                    assertThat(pending.cards()).containsExactly(first.getCard(), second.getCard());
                    // No controller named: each returns under its owner's control (CR 610.3c).
                    assertThat(pending.put().controller()).isNull();
                });
    }

    @Nested
    @DisplayName("TARGET, immediate with additional end step")
    class TargetImmediateWithAdditionalEndStep {

        @Test
        @DisplayName("Adds an end step only when the flicker resolves during the first end step")
        void addsEndStepOnlyDuringFirstEndStep() {
            Permanent target = onBattlefield(createCreatureCard("Grizzly Bears"));
            Card sourceCard = createCreatureCard("Y'shtola Rhul");
            FlickerEffect effect = FlickerEffect.flickerTargetWithAdditionalEndStep();
            StackEntry entry = TestStackDoor.triggered(sourceCard, player1Id, sourceCard.getName(),
                    List.of(effect), 0, target.getId(), null);

            gd.activePlayerId = player1Id;
            gd.currentStep = TurnStep.END_STEP;
            PhaseFixtures.begin(gd, StepTrigger.Moment.END_STEP);
            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player1Id);

            handler.resolve(gd, entry, effect);

            assertThat(gd.turnRecords.upcomingPhases.addedSteps()).containsExactly(TurnStep.END_STEP);
        }

        @Test
        @DisplayName("Does not add an end step when the flicker resolves during an additional end step")
        void doesNotAddEndStepDuringAdditionalEndStep() {
            Permanent target = onBattlefield(createCreatureCard("Grizzly Bears"));
            Card sourceCard = createCreatureCard("Y'shtola Rhul");
            FlickerEffect effect = FlickerEffect.flickerTargetWithAdditionalEndStep();
            StackEntry entry = TestStackDoor.triggered(sourceCard, player1Id, sourceCard.getName(),
                    List.of(effect), 0, target.getId(), null);

            gd.activePlayerId = player1Id;
            gd.currentStep = TurnStep.END_STEP;
            PhaseFixtures.begin(gd, StepTrigger.Moment.END_STEP);
            PhaseFixtures.begin(gd, StepTrigger.Moment.END_STEP);
            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player1Id);

            handler.resolve(gd, entry, effect);

            assertThat(gd.turnRecords.upcomingPhases.addedSteps()).isEmpty();
        }
    }

    @Nested
    @DisplayName("TARGET, immediate return")
    class TargetImmediate {

        @Test
        @DisplayName("Applies return-time keyword grants to the new permanent")
        void appliesReturnKeywords() {
            Permanent target = onBattlefield(createCreatureCard("Grizzly Bears"));
            Card sourceCard = createCreatureCard("Justiciar's Portal");
            FlickerEffect effect = FlickerEffect.flickerTargetWithKeywords(Set.of(Keyword.FIRST_STRIKE));
            StackEntry entry = new StackEntry(
                    StackEntryType.INSTANT_SPELL, sourceCard, player1Id, sourceCard.getName(),
                    List.of(effect), 0, target.getId(), null);

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player1Id);

            handler.resolve(gd, entry, effect);

            verify(grantKeywordEffectHandler).grantToPermanent(
                    eq(gd), eq(entry), any(Permanent.class), eq(Set.of(Keyword.FIRST_STRIKE)));
        }

        @Test
        @DisplayName("Returns the permanent tapped when requested")
        void returnsTapped() {
            Permanent target = onBattlefield(createCreatureCard("Grizzly Bears"));
            Card sourceCard = createCreatureCard("Ojutai Exemplars");
            FlickerEffect effect = new FlickerEffect(
                    Subjects.target(), null, ReturnTiming.IMMEDIATE, TurnStep.END_STEP,
                    true, null, null, 0, false, false);
            StackEntry entry = TestStackDoor.triggered(sourceCard, player1Id, sourceCard.getName(),
                    List.of(effect), 0, target.getId(), null);

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player1Id);

            handler.resolve(gd, entry, effect);

            ArgumentCaptor<Permanent> returnedCaptor = ArgumentCaptor.forClass(Permanent.class);
            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(player1Id), returnedCaptor.capture(), anySet(), anyList());
            assertThat(returnedCaptor.getValue().isTapped()).isTrue();
        }

        @Test
        @DisplayName("Returns a copy-on-entry permanent flickered together with the source through the entry batch")
        void returnsCopyOnEntryOfAGroupThroughTheEntryBatch() {
            Card sourceCard = createCreatureCard("Fortune");
            Permanent source = onBattlefield(sourceCard);
            Card cloneCard = createCreatureCard("Clone");
            cloneCard.addStaticEffect(new CopyPermanentOnEnterEffect(new PermanentIsCreaturePredicate(), "creature"));
            Permanent clone = onBattlefield(cloneCard);
            gd.playerBattlefields.get(player1Id).addAll(List.of(source, clone));
            FlickerEffect effect = FlickerEffect.flickerTarget().withSubject(Subjects.allOf(Subjects.source(),
                    Subjects.thisWay(com.github.laxika.magicalvibes.model.StepKind.CHOOSE)));
            StackEntry entry = TestStackDoor.triggered(sourceCard, player1Id, sourceCard.getName(),
                    List.of(effect), null, source.getId());
            entry.addToStep(com.github.laxika.magicalvibes.model.StepKind.CHOOSE,
                    com.github.laxika.magicalvibes.model.StepOutcome.ofObjects(List.of(clone.getId()),
                            List.of(player1Id)));

            when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);
            when(gameQueryService.findPermanentById(gd, clone.getId())).thenReturn(clone);
            when(gameQueryService.findPermanentController(gd, source.getId())).thenReturn(player1Id);
            when(gameQueryService.findPermanentController(gd, clone.getId())).thenReturn(player1Id);

            handler.resolve(gd, entry, effect);

            verify(battlefieldEntryBatchSupport).begin(eq(gd), anyList());
            verify(cloneService, never()).prepareCloneReplacementEffect(any(), any(), any(), any(), anyInt());
        }

        @Test
        @DisplayName("Prepares a self-flickered copy-on-entry permanent for re-entry")
        void preparesCopyOnEntryBeforeSelfReturn() {
            Card targetCard = createCreatureCard("Clone");
            targetCard.addStaticEffect(new CopyPermanentOnEnterEffect(new PermanentIsCreaturePredicate(), "creature"));
            Permanent target = onBattlefield(targetCard);
            Card sourceCard = createCreatureCard("Flicker");
            FlickerEffect effect = new FlickerEffect(
                    Subjects.source(), null, ReturnTiming.IMMEDIATE, TurnStep.END_STEP,
                    false, null, null, 0, false, false);
            StackEntry entry = TestStackDoor.triggered(sourceCard, player1Id, sourceCard.getName(),
                    List.of(effect), null, target.getId());

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player1Id);
            when(cloneService.prepareCloneReplacementEffect(
                    eq(gd), eq(player1Id), eq(targetCard), eq((UUID) null), eq(0))).thenReturn(true);

            handler.resolve(gd, entry, effect);

            verify(cloneService).prepareCloneReplacementEffect(
                    eq(gd), eq(player1Id), eq(targetCard), eq((UUID) null), eq(0));
            verify(battlefieldEntryService, never()).putPermanentOntoBattlefield(
                    any(), any(), any(Permanent.class), anySet(), anyList());
        }

        @Test
        @DisplayName("Returns a self-flickered permanent face down and processes face-down ETB triggers")
        void returnsSelfFaceDown() {
            Permanent target = onBattlefield(createCreatureCard("Shorecrasher Elemental"));
            Card sourceCard = createCreatureCard("Shorecrasher Elemental");
            FlickerEffect effect = FlickerEffect.flickerSelfFaceDown();
            StackEntry entry = new StackEntry(
                    StackEntryType.ACTIVATED_ABILITY, sourceCard, player1Id, sourceCard.getName(),
                    List.of(effect), null, target.getId());

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player1Id);

            handler.resolve(gd, entry, effect);

            ArgumentCaptor<Permanent> returnedCaptor = ArgumentCaptor.forClass(Permanent.class);
            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(player1Id), returnedCaptor.capture(), anySet(), anyList());
            assertThat(returnedCaptor.getValue().isFaceDown()).isTrue();
            verify(battlefieldEntryService).processFaceDownCreatureETBTriggers(
                    eq(gd), eq(player1Id), eq(target.getCard()));
            verify(battlefieldEntryService, never()).handleCreatureEnteredBattlefield(
                    eq(gd), eq(player1Id), eq(target.getCard()), eq(null), eq(false));
        }
    }

    @Nested
    @DisplayName("TARGET, return at end step")
    class TargetAtStep {

        private StackEntry createEntry(Card sourceCard, UUID controllerId, UUID targetId) {
            return TestStackDoor.triggered(sourceCard, controllerId, sourceCard.getName(),
                    List.of(FlickerEffect.exileTargetReturnAtEndStep()), 0, targetId, null);
        }

        @Test
        @DisplayName("Exiles target permanent and adds a pending exile return")
        void exilesAndSchedulesReturn() {
            Card targetCard = createCreatureCard("Grizzly Bears");
            Permanent target = onBattlefield(targetCard);
            Card sourceCard = createCreatureCard("Glimmerpoint Stag");

            StackEntry entry = createEntry(sourceCard, player1Id, target.getId());

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player1Id);

            handler.resolve(gd, entry, entry.getEffectsToResolve().getFirst());

            assertThat(onBattlefield()).doesNotContain(target);
            assertThat(DelayedPermanentMoves.waitingExileReturns(gd))
                    .anyMatch(per -> per.card().getName().equals("Grizzly Bears")
                            && per.put().controller() == null);
        }

        @Test
        @DisplayName("Exiles all targets and batches same-owner returns")
        void exilesAllTargetsAndBatchesSameOwnerReturns() {
            Permanent first = onBattlefield(createCreatureCard("Grizzly Bears"));
            Permanent second = onBattlefield(createCreatureCard("Llanowar Elves"));
            Card sourceCard = createCreatureCard("Morningtide's Light");
            FlickerEffect effect = FlickerEffect.exileTargetReturnAtEndStep(true);
            StackEntry entry = new StackEntry(
                    StackEntryType.SORCERY_SPELL, sourceCard, player1Id, sourceCard.getName(),
                    List.of(effect), 0, List.of(first.getId(), second.getId()));

            when(gameQueryService.findPermanentById(gd, first.getId())).thenReturn(first);
            when(gameQueryService.findPermanentById(gd, second.getId())).thenReturn(second);
            when(gameQueryService.findPermanentController(gd, first.getId())).thenReturn(player1Id);
            when(gameQueryService.findPermanentController(gd, second.getId())).thenReturn(player1Id);

            handler.resolve(gd, entry, effect);

            assertThat(onBattlefield()).doesNotContain(first);
            assertThat(onBattlefield()).doesNotContain(second);
            assertThat(DelayedPermanentMoves.waitingExileReturns(gd))
                    .singleElement()
                    .satisfies(pending -> {
                        assertThat(pending.cards())
                                .extracting(Card::getName)
                                .containsExactly("Grizzly Bears", "Llanowar Elves");
                        assertThat(pending.put().tapped()).isTrue();
                    });
        }

        @Test
        @DisplayName("Returns a creature with an additional +1/+1 counter and a planeswalker with an additional loyalty counter")
        void preservesTypeSpecificReturnCounters() {
            Permanent target = onBattlefield(createPlaneswalkerCard("Jace Beleren"));
            Card sourceCard = createCreatureCard("Semester's End");
            FlickerEffect effect = FlickerEffect.exileTargetReturnAtEndStepWithPlusOnePlusOneAndLoyaltyCounters(1);
            StackEntry entry = new StackEntry(
                    StackEntryType.SORCERY_SPELL, sourceCard, player1Id, sourceCard.getName(),
                    List.of(effect), 0, target.getId(), null);

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player1Id);

            handler.resolve(gd, entry, effect);

            assertThat(DelayedPermanentMoves.waitingExileReturns(gd))
                    .singleElement()
                    .satisfies(pending -> assertThat(pending.put().entering().entryCounters()).containsExactly(
                            new PutCardsOntoBattlefieldEffect.EntryCounter(
                                    CounterType.PLUS_ONE_PLUS_ONE, 1, CardType.CREATURE),
                            new PutCardsOntoBattlefieldEffect.EntryCounter(
                                    CounterType.LOYALTY, 1, CardType.PLANESWALKER)));
        }

        @Test
        @DisplayName("Returns the card with each of several kinds of keyword counter")
        void preservesMultipleKeywordCounters() {
            Permanent target = onBattlefield(createCreatureCard("Grizzly Bears"));
            Card sourceCard = createCreatureCard("Gilraen, Dúnedain Protector");
            FlickerEffect effect = FlickerEffect.exileTargetReturnAtEndStepWithCounters(
                    Map.of(CounterType.VIGILANCE, 1, CounterType.LIFELINK, 1));
            StackEntry entry = new StackEntry(
                    StackEntryType.ACTIVATED_ABILITY, sourceCard, player1Id, sourceCard.getName(),
                    List.of(effect), 0, target.getId(), null);

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player1Id);

            handler.resolve(gd, entry, effect);

            assertThat(DelayedPermanentMoves.waitingExileReturns(gd))
                    .singleElement()
                    .satisfies(pending -> assertThat(pending.put().entering().entryCounters())
                            .containsExactlyInAnyOrder(
                                    new PutCardsOntoBattlefieldEffect.EntryCounter(CounterType.VIGILANCE, 1, null),
                                    new PutCardsOntoBattlefieldEffect.EntryCounter(CounterType.LIFELINK, 1, null)));
        }

        @Test
        @DisplayName("Does nothing when target is removed before resolution")
        void fizzlesWhenTargetRemoved() {
            UUID targetId = UUID.randomUUID();
            Card sourceCard = createCreatureCard("Glimmerpoint Stag");

            StackEntry entry = createEntry(sourceCard, player1Id, targetId);

            when(gameQueryService.findPermanentById(gd, targetId)).thenReturn(null);

            handler.resolve(gd, entry, entry.getEffectsToResolve().getFirst());

            verify(departureService, never()).departNow(any(), argThat(batch -> !batch.intents().isEmpty()), any());
            assertThat(DelayedPermanentMoves.waitingExileReturns(gd)).isEmpty();
        }

        @Test
        @DisplayName("Stolen creature returns under its owner's control, not its controller's")
        void stolenCreatureUsesOriginalOwner() {
            Card targetCard = createCreatureCard("Grizzly Bears");
            Permanent target = onBattlefield(targetCard);
            Card sourceCard = createCreatureCard("Glimmerpoint Stag");

            gd.stolenCreatures.put(target.getId(), player2Id);

            StackEntry entry = createEntry(sourceCard, player1Id, target.getId());

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player1Id);

            handler.resolve(gd, entry, entry.getEffectsToResolve().getFirst());

            assertThat(DelayedPermanentMoves.waitingExileReturns(gd))
                    .anyMatch(per -> per.card().getName().equals("Grizzly Bears")
                            && per.put().controller() == null);
        }

        @Test
        @DisplayName("Logs exile and return message")
        void logsExileAndReturn() {
            Card targetCard = createCreatureCard("Grizzly Bears");
            Permanent target = onBattlefield(targetCard);
            Card sourceCard = createCreatureCard("Glimmerpoint Stag");

            StackEntry entry = createEntry(sourceCard, player1Id, target.getId());

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player1Id);

            handler.resolve(gd, entry, entry.getEffectsToResolve().getFirst());

            verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Grizzly Bears is exiled. It will return at the beginning of the next end step.")));
        }
    }

    @Nested
    @DisplayName("Immediate controller-conditional return rider")
    class ImmediateControllerConditionalReturn {

        @Test
        @DisplayName("Adds a counter when the permanent returns under the effect controller")
        void addsCounterForControllerReturn() {
            Permanent target = onBattlefield(createCreatureCard("Grizzly Bears"));
            Card sourceCard = createCreatureCard("Hallowed Respite");
            FlickerEffect effect = FlickerEffect.flickerTargetWithControllerConditionalCounterOrTap();
            StackEntry entry = new StackEntry(
                    StackEntryType.SORCERY_SPELL, sourceCard, player1Id, sourceCard.getName(),
                    List.of(effect), 0, target.getId(), null);

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player1Id);

            handler.resolve(gd, entry, effect);

            ArgumentCaptor<Permanent> returnedCaptor = ArgumentCaptor.forClass(Permanent.class);
            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(player1Id), returnedCaptor.capture(), anySet(), anyList());
            verify(permanentCounterSupport).placeCounterOnPermanentForPlayer(gd, entry, returnedCaptor.getValue(),
                    com.github.laxika.magicalvibes.model.CounterType.PLUS_ONE_PLUS_ONE, 1, player1Id);
            assertThat(returnedCaptor.getValue().isTapped()).isFalse();
        }

        @Test
        @DisplayName("Taps the permanent when it returns under another player's control")
        void tapsForOpponentReturn() {
            Permanent target = onBattlefield(createCreatureCard("Grizzly Bears"));
            Card sourceCard = createCreatureCard("Hallowed Respite");
            FlickerEffect effect = FlickerEffect.flickerTargetWithControllerConditionalCounterOrTap();
            StackEntry entry = new StackEntry(
                    StackEntryType.SORCERY_SPELL, sourceCard, player1Id, sourceCard.getName(),
                    List.of(effect), 0, target.getId(), null);

            when(gameQueryService.findPermanentById(gd, target.getId())).thenReturn(target);
            when(gameQueryService.findPermanentController(gd, target.getId())).thenReturn(player2Id);

            handler.resolve(gd, entry, effect);

            ArgumentCaptor<Permanent> returnedCaptor = ArgumentCaptor.forClass(Permanent.class);
            verify(battlefieldEntryService).putPermanentOntoBattlefield(
                    eq(gd), eq(player2Id), returnedCaptor.capture(), anySet(), anyList());
            org.mockito.Mockito.verifyNoInteractions(permanentCounterSupport);
            assertThat(returnedCaptor.getValue().isTapped()).isTrue();
        }
    }

    @Nested
    @DisplayName("SELF, return at end step")
    class SelfAtStep {

        private StackEntry createEntry(Card sourceCard, UUID controllerId, UUID sourcePermanentId) {
            return new StackEntry(
                    StackEntryType.ACTIVATED_ABILITY, sourceCard, controllerId, sourceCard.getName(),
                    List.of(FlickerEffect.exileSelfReturnAtEndStep()), null, sourcePermanentId);
        }

        @Test
        @DisplayName("Exiles self and makes a delayed return under its controller's control")
        void exilesSelfAndSchedulesReturn() {
            Card sourceCard = createCreatureCard("Argent Sphinx");
            Permanent source = onBattlefield(sourceCard);

            StackEntry entry = createEntry(sourceCard, player1Id, source.getId());

            when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);
            when(permanentRemovalService.removePermanentToExile(gd, source)).thenAnswer(invocation -> {
                gd.addToExile(player1Id, sourceCard);
                return true;
            });

            handler.resolve(gd, entry, entry.getEffectsToResolve().getFirst());

            verify(permanentRemovalService).removePermanentToExile(gd, source);
            assertThat(DelayedPermanentMoves.waitingExileReturns(gd))
                    .anyMatch(per -> per.card().getName().equals("Argent Sphinx")
                            && Subjects.you().equals(per.put().controller()));
        }

        @Test
        @DisplayName("Does nothing when the source permanent is removed before resolution")
        void fizzlesWhenSourceRemoved() {
            UUID sourceId = UUID.randomUUID();
            Card sourceCard = createCreatureCard("Argent Sphinx");

            StackEntry entry = createEntry(sourceCard, player1Id, sourceId);

            when(gameQueryService.findPermanentById(gd, sourceId)).thenReturn(null);

            handler.resolve(gd, entry, entry.getEffectsToResolve().getFirst());

            verify(departureService, never()).departNow(any(), argThat(batch -> !batch.intents().isEmpty()), any());
            assertThat(DelayedPermanentMoves.waitingExileReturns(gd)).isEmpty();
        }

        @Test
        @DisplayName("Logs exile and return message")
        void logsExileAndReturn() {
            Card sourceCard = createCreatureCard("Argent Sphinx");
            Permanent source = onBattlefield(sourceCard);

            StackEntry entry = createEntry(sourceCard, player1Id, source.getId());

            when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);

            handler.resolve(gd, entry, entry.getEffectsToResolve().getFirst());

            verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) -> e.plainText().equals("Argent Sphinx is exiled. It will return at the beginning of the next end step.")));
        }
    }
}
