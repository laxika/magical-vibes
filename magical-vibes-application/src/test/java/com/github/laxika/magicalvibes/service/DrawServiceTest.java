package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.testutil.LibraryHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.CardsInHandAtMost;
import com.github.laxika.magicalvibes.model.condition.MaxSpeed;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.PendingCardDraw;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.DrawFromBottomOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.DrawRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.DrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsChooseOneToHandDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.WinGameOnEmptyLibraryDrawEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentsCanDrawOnlyOneCardEachTurnEffect;
import com.github.laxika.magicalvibes.model.effect.FirstNonDrawStepDrawFourReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SkipDrawsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.OpponentDrawTwoOrMoreReplacedEffect;
import com.github.laxika.magicalvibes.model.effect.QuantumRiddlerDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectDrawsEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.DredgeSupport;
import com.github.laxika.magicalvibes.service.effect.GrantedTriggeredAbilitySupport;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityRequest;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.model.EffectRegistration;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.RegisterNextDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class DrawServiceTest {

    @Test
    void emptyLibraryLossWaitsUntilResolutionFinishes() {
        gd.playerDecks.put(player1Id, new ArrayList<>());
        gd.deferPlayerLossCheck = true;

        sut.performDrawCard(gd, player1Id);

        assertThat(gd.playersAttemptedDrawFromEmptyLibrary).contains(player1Id);
        verify(gameOutcomeService, never()).resolveLoss(any(), any(), any());
        verify(gameOutcomeService, never()).declareWinner(any(), any());
    }

    @Test
    void drawFromBottomReplacementUsesTheControllerBottomOfLibrary() {
        Card lantern = createCard("Lantern of Undersight", CardType.ARTIFACT);
        DrawFromBottomOfLibraryEffect fromBottom = new DrawFromBottomOfLibraryEffect();
        lantern.addStaticEffect(fromBottom);
        Permanent lanternPermanent = new Permanent(lantern);
        gd.playerBattlefields.get(player1Id).add(lanternPermanent);
        lenient().when(gameQueryService.activeStaticEffects(gd, player1Id, DrawFromBottomOfLibraryEffect.class)).thenReturn(
                List.of(new GameQueryService.ActiveStaticEffect<>(fromBottom, lanternPermanent, player1Id)));
        Card top = createCard("Top", CardType.CREATURE);
        Card bottom = createCard("Bottom", CardType.CREATURE);
        gd.playerDecks.put(player1Id, new ArrayList<>(List.of(top, bottom)));
        gd.playerHands.put(player1Id, new ArrayList<>());

        sut.resolveDrawCard(gd, player1Id);

        assertThat(gd.playerHands.get(player1Id)).containsExactly(bottom);
        assertThat(gd.playerDecks.get(player1Id)).containsExactly(top);
    }

    /** Puts a permanent with the static draw replacement {@code replacement} under {@code controllerId}'s control. */
    private Permanent addReplacement(String name, UUID controllerId, DrawReplacementEffect replacement) {
        Card card = createCard(name, CardType.ENCHANTMENT);
        card.addStaticEffect(replacement);
        Permanent permanent = new Permanent(card);
        gd.playerBattlefields.get(controllerId).add(permanent);
        List<GameQueryService.ActiveStaticEffect<DrawReplacementEffect>> active = new ArrayList<>(
                gameQueryService.activeStaticEffects(gd, DrawReplacementEffect.class));
        active.add(new GameQueryService.ActiveStaticEffect<>(replacement, permanent, controllerId));
        lenient().when(gameQueryService.activeStaticEffects(gd, DrawReplacementEffect.class)).thenReturn(active);
        lenient().when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(controllerId);
        return permanent;
    }

    @Test
    @DisplayName("Another player's draw instruction waits behind the optional replacement offered for the current draw")
    void anotherPlayersDrawInstructionWaitsBehindCurrentReplacement() {
        addReplacement("Abundance", player1Id, DrawReplacementEffect.mayInstead());
        Card first = createCard("First", CardType.CREATURE);
        Card second = createCard("Second", CardType.CREATURE);
        gd.playerDecks.put(player1Id, new ArrayList<>(List.of(first, second)));
        gd.playerHands.put(player1Id, new ArrayList<>());

        sut.resolveDrawCards(gd, player1Id, 2);
        sut.resolveDrawCards(gd, player2Id, 2);

        assertThat(gd.pendingMayAbilities).hasSize(1);
        assertThat(gd.pendingCardDraws).containsExactly(PendingCardDraw.single(player1Id),
                PendingCardDraw.instruction(player2Id, 2));
    }

    @Test
    @DisplayName("A draw instruction that waited behind a choice is performed whole when the draws resume")
    void waitingInstructionIsPerformedWhenResumed() {
        Card first = createCard("First", CardType.CREATURE);
        Card second = createCard("Second", CardType.CREATURE);
        gd.playerDecks.put(player2Id, new ArrayList<>(List.of(first, second)));
        gd.playerHands.put(player2Id, new ArrayList<>());
        gd.pendingCardDraws.add(PendingCardDraw.instruction(player2Id, 2));

        sut.resumePendingCardDraws(gd);

        assertThat(gd.playerHands.get(player2Id)).containsExactly(first, second);
        assertThat(gd.pendingCardDraws).isEmpty();
    }

    @Test
    @DisplayName("Each draw of a multi-card draw waits for its own optional replacement offer")
    void multipleDrawsWaitForEachReplacementChoice() {
        addReplacement("Abundance", player1Id, DrawReplacementEffect.mayInstead());
        Card first = createCard("First", CardType.CREATURE);
        Card second = createCard("Second", CardType.CREATURE);
        gd.playerDecks.put(player1Id, new ArrayList<>(List.of(first, second)));
        gd.playerHands.put(player1Id, new ArrayList<>());

        sut.resolveDrawCards(gd, player1Id, 2);

        assertThat(gd.pendingMayAbilities).hasSize(1);
        assertThat(gd.playerHands.get(player1Id)).isEmpty();
        gd.pendingMayAbilities.clear();
        sut.resolveDrawCardWithoutStaticReplacementCheck(gd, player1Id);
        sut.resumePendingCardDraws(gd);

        assertThat(gd.playerHands.get(player1Id)).containsExactly(first);
        assertThat(gd.pendingMayAbilities).hasSize(1);
        gd.pendingMayAbilities.clear();
        sut.resolveDrawCardWithoutStaticReplacementCheck(gd, player1Id);
        sut.resumePendingCardDraws(gd);

        assertThat(gd.playerHands.get(player1Id)).containsExactly(first, second);
        assertThat(gd.pendingCardDraws).isEmpty();
    }

    @Test
    void opponentMultiCardDrawIsReplacedWithOneCardForEachPlayer() {
        // The replacement's source is found on the battlefield of each opponent in the game.
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        Card almsCollector = createCard("Alms Collector", CardType.CREATURE);
        almsCollector.addStaticEffect(new OpponentDrawTwoOrMoreReplacedEffect());
        gd.playerBattlefields.get(player1Id).add(new Permanent(almsCollector));
        gd.playerHands.put(player1Id, new ArrayList<>());
        gd.playerHands.put(player2Id, new ArrayList<>());
        Card player1Card = createCard("Player 1 card", CardType.CREATURE);
        Card player2Card = createCard("Player 2 card", CardType.CREATURE);
        gd.playerDecks.put(player1Id, new ArrayList<>(List.of(player1Card)));
        gd.playerDecks.put(player2Id, new ArrayList<>(List.of(player2Card)));

        sut.resolveDrawCards(gd, player2Id, 2);

        assertThat(gd.playerHands.get(player1Id)).containsExactly(player1Card);
        assertThat(gd.playerHands.get(player2Id)).containsExactly(player2Card);
        assertThat(gd.playerDecks.get(player1Id)).isEmpty();
        assertThat(gd.playerDecks.get(player2Id)).isEmpty();
    }

    @Mock
    private GameQueryService gameQueryService;

    @Mock
    private GameLogService gameLogService;

    @Mock
    private GameOutcomeService gameOutcomeService;

    @Mock
    private TriggeredAbilityQueueService triggeredAbilityQueueService;

    @Mock
    private InteractionHandlerRegistry interactionHandlerRegistry;

    @Mock
    private ConditionEvaluationService conditionEvaluationService;

    @Mock
    private DredgeSupport dredgeSupport;

    @Mock
    private GrantedTriggeredAbilitySupport grantedTriggeredAbilitySupport;


    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    @Mock
    private TriggeredAbilityStackService triggeredAbilityStackService;

    @InjectMocks
    private DrawService sut;

    /** The requests the draw collectors handed to the stack door, in order. */
    private final List<TriggeredAbilityRequest> doorRequests = new ArrayList<>();

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        // A query scope runs its queries; these tests have no layered pass to share.
        lenient().when(gameQueryService.withQueryScope(any(GameData.class), any()))
                .thenAnswer(invocation -> ((java.util.function.Supplier<?>) invocation.getArgument(1)).get());
        // The draw collectors judge each ability's event condition through the service.
        lenient().when(conditionEvaluationService.triggerConditionsMet(any(), any(TriggerOptions.class), any()))
                .thenAnswer(invocation -> {
                    TriggerOptions options = invocation.getArgument(1);
                    return options.interveningIf() == null && options.eventCondition() == null;
                });
        lenient().when(conditionEvaluationService.triggerConditionsMet(any(), any(com.github.laxika.magicalvibes.model.TriggeredAbility.class), any()))
                .thenAnswer(invocation -> {
                    TriggerOptions options = invocation.<com.github.laxika.magicalvibes.model.TriggeredAbility>getArgument(1).options();
                    return options.interveningIf() == null && options.eventCondition() == null;
                });
        lenient().when(conditionEvaluationService.eventConditionMet(any(), any(TriggerOptions.class), any()))
                .thenAnswer(invocation -> ((TriggerOptions) invocation.getArgument(1)).eventCondition() == null);
        lenient().when(conditionEvaluationService.eventConditionMet(any(), any(com.github.laxika.magicalvibes.model.TriggeredAbility.class), any()))
                .thenAnswer(invocation -> invocation.<com.github.laxika.magicalvibes.model.TriggeredAbility>getArgument(1).options().eventCondition() == null);
        // The stack door, as far as these collectors rely on it: it judges and marks the ability's limit and puts one
        // entry of its effects as written, stamped with the collector's record, on the stack.
        lenient().when(triggeredAbilityStackService.put(any(), any())).thenAnswer(invocation -> {
            GameData game = invocation.getArgument(0);
            TriggeredAbilityRequest request = invocation.getArgument(1);
            doorRequests.add(request);
            TriggeredAbility ability = request.ability();
            UUID limitSource = request.sourcePermanent() != null ? request.sourcePermanentId()
                    : request.sourceCard().getId();
            if (TriggeredAbilityStackService.limitReached(game, ability.options().limit(), limitSource,
                    ability.limitKey())) {
                return false;
            }
            StackEntry entry = TestStackDoor.triggered(request.sourceCard(),
                    request.controllerId(), request.description(),
                    new ArrayList<>(ability.effects().stream().map(EffectRegistration::effect).toList()), null,
                    request.sourcePermanentId());
            request.record().stamp(entry);
            game.stack.add(entry);
            TriggeredAbilityStackService.markLimit(game, ability.options().limit(), limitSource, ability.limitKey());
            return true;
        });
        var doorField = DrawService.class.getDeclaredField("triggeredAbilityStackService");
        doorField.setAccessible(true);
        doorField.set(sut, triggeredAbilityStackService);
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
    }

    // ===== Helpers =====

    // Effects must be added before wrapping in a Permanent — the Permanent constructor
    // freezes the card.
    private static Card createCard(String name, CardType type) {
        Card card = new Card();
        card.setName(name);
        card.setType(type);
        return card;
    }

    @Test
    @DisplayName("draws already chosen but not yet made count toward a one-card-each-turn limit")
    void committedDrawsCountTowardDrawLimit() {
        Card narsetCard = createCard("Narset", CardType.PLANESWALKER);
        OpponentsCanDrawOnlyOneCardEachTurnEffect limit = new OpponentsCanDrawOnlyOneCardEachTurnEffect();
        narsetCard.addStaticEffect(limit);
        Permanent narset = new Permanent(narsetCard);
        lenient().when(gameQueryService.activeStaticEffects(gd, DrawRestrictionEffect.class)).thenReturn(
                List.of(new GameQueryService.ActiveStaticEffect<>(limit, narset, player2Id)));

        assertThat(sut.isDrawPrevented(gd, player1Id)).isFalse();
        assertThat(sut.isDrawPrevented(gd, player1Id, 1)).isTrue();
        assertThat(sut.isDrawPrevented(gd, player2Id, 1)).isFalse();
    }

    @Test
    @DisplayName("a card revealed by a permanent's reveal ability is logged and emitted as the reveal event")
    void aRevealedCardIsLoggedAndEmitted() {
        Card rowenCard = createCard("Rowen", CardType.ENCHANTMENT);
        Permanent rowen = new Permanent(rowenCard);
        Card forest = createCard("Forest", CardType.LAND);

        sut.revealDrawnCard(gd, rowen, player1Id, forest);

        verify(gameLogService).append(eq(gd), argThat((GameLogEntry e) ->
                e.plainText().equals("Player1 reveals Forest with Rowen.")));
        assertThat(gd.rulesEvents.pending().stream().flatMap(batch -> batch.events().stream()))
                .containsExactly(new LibraryEvent.RevealedDrawnCard(player1Id, rowen, forest));
    }

    @Test
    @DisplayName("a draw is emitted with the drawn card, whether it is the draw step's first and the turn's count")
    void aDrawIsEmitted() {
        Card top = createCard("Top", CardType.CREATURE);
        gd.playerDecks.put(player1Id, new ArrayList<>(List.of(top)));
        gd.playerHands.put(player1Id, new ArrayList<>());
        LibraryHistoryFixtures.drew(gd, player1Id, 1);

        sut.resolveDrawCard(gd, player1Id);

        assertThat(gd.rulesEvents.pending().stream().flatMap(batch -> batch.events().stream()))
                .filteredOn(LibraryEvent.Drew.class::isInstance)
                .containsExactly(new LibraryEvent.Drew(player1Id, top, false, 2));
    }

    @Test
    void conditionalDoubleDrawReplacementOnlyAppliesWhenConditionIsMet() {
        Card sourceCard = createCard("Vnwxt, Verbose Host", CardType.CREATURE);
        sourceCard.addStaticEffect(new ConditionalEffect(
                new MaxSpeed(), new DoubleDrawReplacementEffect()));
        gd.playerBattlefields.get(player1Id).add(new Permanent(sourceCard));

        Card firstCard = createCard("First card", CardType.CREATURE);
        Card secondCard = createCard("Second card", CardType.CREATURE);
        gd.playerDecks.put(player1Id, new ArrayList<>(List.of(firstCard, secondCard)));
        gd.playerHands.put(player1Id, new ArrayList<>());
        when(conditionEvaluationService.isMet(eq(gd), any(), any())).thenReturn(true);

        sut.resolveDrawCard(gd, player1Id);

        assertThat(gd.playerHands.get(player1Id)).containsExactly(firstCard, secondCard);
        assertThat(gd.playerDecks.get(player1Id)).isEmpty();
    }

    @Test
    @DisplayName("Each of two draw doublers applies to every draw the other made, and never again to its own")
    void drawDoublersMultiply() {
        addStaticPermanent("First doubler", new DoubleDrawReplacementEffect());
        addStaticPermanent("Second doubler", new DoubleDrawReplacementEffect());
        List<Card> library = libraryOf(5);

        sut.resolveDrawCard(gd, player1Id);

        assertThat(gd.playerHands.get(player1Id)).containsExactlyElementsOf(library.subList(0, 4));
        assertThat(gd.unreplacedDrawnCards).isEmpty();
    }

    @Test
    @DisplayName("Two token copies of a draw doubler that share one card both apply")
    void doublersSharingACardBothApply() {
        Permanent first = addStaticPermanent("Doubler", new DoubleDrawReplacementEffect());
        gd.playerBattlefields.get(player1Id).add(new Permanent(first.getCard()));
        libraryOf(5);

        sut.resolveDrawCard(gd, player1Id);

        assertThat(gd.playerHands.get(player1Id)).hasSize(4);
    }

    @Test
    @DisplayName("A draw choice among replacements of a whole instruction is answered for that instruction")
    void collectorAndRiddlerAreChosenBetweenForTheInstruction() {
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        Permanent riddler = addStaticPermanent("Riddler", new QuantumRiddlerDrawReplacementEffect());
        Card collectorCard = createCard("Collector", CardType.CREATURE);
        collectorCard.addStaticEffect(new OpponentDrawTwoOrMoreReplacedEffect());
        Permanent collector = new Permanent(collectorCard);
        gd.playerBattlefields.get(player2Id).add(collector);
        libraryOf(5);
        gd.playerDecks.put(player2Id, new ArrayList<>(List.of(createCard("Theirs", CardType.CREATURE))));
        gd.playerHands.put(player2Id, new ArrayList<>());

        sut.resolveDrawCards(gd, player1Id, 2);

        ArgumentCaptor<com.github.laxika.magicalvibes.model.PendingInteraction> asked =
                ArgumentCaptor.forClass(com.github.laxika.magicalvibes.model.PendingInteraction.class);
        verify(interactionHandlerRegistry).begin(eq(gd), asked.capture());
        var choice = (com.github.laxika.magicalvibes.model.ChoiceContext.DrawReplacementSourceChoice)
                ((com.github.laxika.magicalvibes.model.PendingInteraction.ColorChoice) asked.getValue()).context();
        assertThat(choice.sourcePermanentIds().values()).containsExactly(riddler.getId(), collector.getId());
        assertThat(choice.instruction()).isEqualTo(PendingCardDraw.instruction(player1Id, 2));
        assertThat(sut.canResolveChosenDrawReplacementSource(gd, player1Id, collector.getId(), choice.instruction()))
                .isTrue();

        sut.resolveChosenDrawReplacementSource(gd, player1Id, collector.getId(), choice.instruction());

        assertThat(gd.playerHands.get(player1Id)).hasSize(2);
        assertThat(gd.playerHands.get(player2Id)).hasSize(1);
    }

    private Permanent addStaticPermanent(String name, CardEffect effect) {
        Card card = createCard(name, CardType.ENCHANTMENT);
        card.addStaticEffect(effect);
        Permanent permanent = new Permanent(card);
        gd.playerBattlefields.get(player1Id).add(permanent);
        return permanent;
    }

    private List<Card> libraryOf(int cards) {
        List<Card> library = new ArrayList<>();
        for (int i = 0; i < cards; i++) {
            library.add(createCard("Card " + i, CardType.CREATURE));
        }
        gd.playerDecks.put(player1Id, new ArrayList<>(library));
        gd.playerHands.put(player1Id, new ArrayList<>());
        return library;
    }

    @Test
    @DisplayName("Quantum Riddler adds one card to the whole draw instruction, none of its draws an unreplaced one")
    void quantumRiddlerAddsOneCardToTheWholeDrawInstruction() {
        Card sourceCard = createCard("Quantum Riddler", CardType.CREATURE);
        sourceCard.addStaticEffect(new ConditionalEffect(
                new CardsInHandAtMost(1), new QuantumRiddlerDrawReplacementEffect()));
        gd.playerBattlefields.get(player1Id).add(new Permanent(sourceCard));

        Card firstCard = createCard("First card", CardType.CREATURE);
        Card secondCard = createCard("Second card", CardType.CREATURE);
        Card thirdCard = createCard("Third card", CardType.CREATURE);
        gd.playerDecks.put(player1Id, new ArrayList<>(List.of(firstCard, secondCard, thirdCard)));
        gd.playerHands.put(player1Id, new ArrayList<>());
        when(conditionEvaluationService.isMet(eq(gd), any(), any())).thenReturn(true);

        sut.resolveDrawCards(gd, player1Id, 2);

        assertThat(gd.playerHands.get(player1Id)).containsExactly(firstCard, secondCard, thirdCard);
        assertThat(gd.playerDecks.get(player1Id)).isEmpty();
        assertThat(gd.unreplacedDrawnCards).isEmpty();
    }

    @Test
    void firstNonDrawStepReplacementAppliesOnlyOncePerTurn() {
        Card sourceCard = createCard("Reed Richards, Smartest Man", CardType.CREATURE);
        sourceCard.addStaticEffect(new FirstNonDrawStepDrawFourReplacementEffect());
        gd.playerBattlefields.get(player1Id).add(new Permanent(sourceCard));

        Card firstCard = createCard("First card", CardType.CREATURE);
        Card secondCard = createCard("Second card", CardType.CREATURE);
        Card thirdCard = createCard("Third card", CardType.CREATURE);
        Card fourthCard = createCard("Fourth card", CardType.CREATURE);
        Card fifthCard = createCard("Fifth card", CardType.CREATURE);
        gd.playerDecks.put(player1Id, new ArrayList<>(List.of(
                firstCard, secondCard, thirdCard, fourthCard, fifthCard)));
        gd.playerHands.put(player1Id, new ArrayList<>());
        gd.currentStep = TurnStep.PRECOMBAT_MAIN;

        sut.resolveDrawCard(gd, player1Id);
        sut.resolveDrawCard(gd, player1Id);

        assertThat(gd.playerHands.get(player1Id)).hasSize(5);
        assertThat(gd.playerDecks.get(player1Id)).isEmpty();
    }

    @Test
    void emptyLibraryDrawReplacementOnlySkipsControllerDraw() {
        Card sourceCard = createCard("Living Conundrum", CardType.CREATURE);
        Permanent source = new Permanent(sourceCard);
        gd.playerBattlefields.get(player1Id).add(source);
        lenient().when(gameQueryService.activeStaticEffects(gd, SkipDrawsEffect.class)).thenReturn(List.of(
                new GameQueryService.ActiveStaticEffect<>(new SkipDrawsEffect(Subjects.you()), source, player1Id)));
        gd.playerDecks.put(player1Id, new ArrayList<>());
        gd.playerHands.put(player1Id, new ArrayList<>());

        Card opponentCard = createCard("Opponent card", CardType.CREATURE);
        gd.playerDecks.put(player2Id, new ArrayList<>(List.of(opponentCard)));
        gd.playerHands.put(player2Id, new ArrayList<>());

        sut.resolveDrawCard(gd, player1Id);
        sut.resolveDrawCard(gd, player2Id);

        assertThat(gd.playerHands.get(player1Id)).isEmpty();
        assertThat(gd.playersAttemptedDrawFromEmptyLibrary).doesNotContain(player1Id);
        assertThat(gd.playerHands.get(player2Id)).containsExactly(opponentCard);
    }

    @Nested
    @DisplayName("Next-draw replacements")
    class NextDrawReplacements {

        @Mock
        private com.github.laxika.magicalvibes.service.effect.EffectResolutionService effectResolutionService;

        private Card words;

        @BeforeEach
        void injectResolution() throws ReflectiveOperationException {
            var field = DrawService.class.getDeclaredField("effectResolutionService");
            field.setAccessible(true);
            field.set(sut, effectResolutionService);
            words = createCard("Words of Worship", CardType.ENCHANTMENT);
            gd.playerDecks.put(player1Id, new ArrayList<>(List.of(createCard("Top", CardType.CREATURE))));
            gd.playerHands.put(player1Id, new ArrayList<>());
        }

        private FloatingContinuousEffect register(Card source, CardEffect... effects) {
            return gd.addFloatingEffect(FloatingContinuousEffect.onPlayer(source.getName(), null, player2Id,
                    RegisterNextDrawReplacementEffect.of(effects).bound(source, null), player1Id,
                    Duration.UNTIL_END_OF_TURN));
        }

        @Test
        @DisplayName("Its effects resolve instead of the draw, controlled by its controller, about the drawing player")
        void effectsResolveInsteadOfTheDraw() {
            register(words, new GainLifeEffect(5));

            sut.resolveDrawCard(gd, player1Id);

            ArgumentCaptor<StackEntry> entry = ArgumentCaptor.forClass(StackEntry.class);
            verify(effectResolutionService).resolveNestedInCurrentResolution(eq(gd), entry.capture());
            assertThat(entry.getValue().getEffectsToResolve()).containsExactly(new GainLifeEffect(5));
            assertThat(entry.getValue().getControllerId()).isEqualTo(player2Id);
            assertThat(entry.getValue().getCard()).isSameAs(words);
            assertThat(entry.getValue().getTriggeringPlayerId()).isEqualTo(player1Id);
            assertThat(entry.getValue().isDrawReplacement()).isTrue();
            assertThat(gd.floatingPlayerEffects(player1Id, RegisterNextDrawReplacementEffect.class)).isEmpty();
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
            assertThat(gd.playerDecks.get(player1Id)).hasSize(1);
        }

        @Test
        @DisplayName("A chosen replacement that is still registered can be resolved; a gone or unnamed one can't")
        void chosenReplacementIsResolvableOnlyWhileRegistered() {
            FloatingContinuousEffect replacement = register(words, new GainLifeEffect(5));

            assertThat(sut.canResolveChosenDrawReplacementSource(gd, player1Id, replacement.id(), null)).isTrue();
            assertThat(sut.canResolveChosenDrawReplacementSource(gd, player1Id, UUID.randomUUID(), null)).isFalse();
            assertThat(sut.canResolveChosenDrawReplacementSource(gd, player1Id, null, null)).isFalse();

            gd.endFloatingEffect(replacement);

            assertThat(sut.canResolveChosenDrawReplacementSource(gd, player1Id, replacement.id(), null)).isFalse();
        }

        @Test
        @DisplayName("Two different replacements make the drawing player choose which applies")
        void differentReplacementsAreChosenBetween() {
            register(words, new GainLifeEffect(5));
            register(createCard("Words of Wilding", CardType.ENCHANTMENT), new GainLifeEffect(1));

            sut.resolveDrawCard(gd, player1Id);

            ArgumentCaptor<com.github.laxika.magicalvibes.model.PendingInteraction> choice =
                    ArgumentCaptor.forClass(com.github.laxika.magicalvibes.model.PendingInteraction.class);
            verify(interactionHandlerRegistry).begin(eq(gd), choice.capture());
            assertThat(((com.github.laxika.magicalvibes.model.PendingInteraction.ColorChoice) choice.getValue())
                    .options()).containsExactly("Words of Worship", "Words of Wilding");
            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
            assertThat(gd.floatingPlayerEffects(player1Id, RegisterNextDrawReplacementEffect.class)).hasSize(2);
        }

        @Test
        @DisplayName("Replacements that would do the same are one option, the oldest applying")
        void identicalReplacementsAreOneOption() {
            FloatingContinuousEffect oldest = register(words, new GainLifeEffect(5));
            register(words, new GainLifeEffect(5));

            sut.resolveDrawCard(gd, player1Id);

            verify(effectResolutionService).resolveNestedInCurrentResolution(eq(gd), any());
            assertThat(gd.floatingEffectsOnPlayer(player1Id, RegisterNextDrawReplacementEffect.class))
                    .hasSize(1).doesNotContain(oldest);
        }

        @Test
        @DisplayName("Its X is bound onto the entry that resolves its effects, and shown in the option")
        void boundXReachesTheEntry() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer(words.getName(), null, player2Id,
                    RegisterNextDrawReplacementEffect.of(new GainLifeEffect(5)).bound(words, null, 3), player1Id,
                    Duration.UNTIL_END_OF_TURN));

            sut.resolveDrawCard(gd, player1Id);

            ArgumentCaptor<StackEntry> entry = ArgumentCaptor.forClass(StackEntry.class);
            verify(effectResolutionService).resolveNestedInCurrentResolution(eq(gd), entry.capture());
            assertThat(entry.getValue().getXValue()).isEqualTo(3);
        }

        @Test
        @DisplayName("Replacements of different X or different source permanents are separate options")
        void replacementsOfDifferentXOrSourceAreChosenBetween() {
            UUID firstPermanent = UUID.randomUUID();
            UUID secondPermanent = UUID.randomUUID();
            Card lamp = createCard("Lamp", CardType.ARTIFACT);
            for (var registration : List.of(
                    java.util.Map.entry(firstPermanent, 2), java.util.Map.entry(firstPermanent, 3),
                    java.util.Map.entry(secondPermanent, 3))) {
                gd.addFloatingEffect(FloatingContinuousEffect.onPlayer(lamp.getName(), registration.getKey(),
                        player1Id, RegisterNextDrawReplacementEffect.of(new GainLifeEffect(1))
                                .bound(lamp, null, registration.getValue()), player1Id, Duration.UNTIL_END_OF_TURN));
            }

            sut.resolveDrawCard(gd, player1Id);

            ArgumentCaptor<com.github.laxika.magicalvibes.model.PendingInteraction> choice =
                    ArgumentCaptor.forClass(com.github.laxika.magicalvibes.model.PendingInteraction.class);
            verify(interactionHandlerRegistry).begin(eq(gd), choice.capture());
            assertThat(((com.github.laxika.magicalvibes.model.PendingInteraction.ColorChoice) choice.getValue())
                    .options()).containsExactly("Lamp (X=2)", "Lamp (X=3)", "Lamp (X=3) (2)");
        }

        @Test
        @DisplayName("A draw waits while a replacement's effects wait for an answer")
        void drawWaitsBehindAParkedReplacement() {
            StackEntry parked = new StackEntry(StackEntryType.ACTIVATED_ABILITY, words, player1Id,
                    "Words of Worship's draw replacement", new ArrayList<>());
            parked.setDrawReplacement(true);
            gd.pendingEffectResolutionEntry = parked;

            sut.resolveDrawCards(gd, player1Id, 1);

            assertThat(gd.pendingCardDraws).containsExactly(PendingCardDraw.instruction(player1Id, 1));
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
        }
    }

    @Nested
    @DisplayName("Static draw replacements")
    class StaticDrawReplacements {

        @Mock
        private com.github.laxika.magicalvibes.service.effect.EffectResolutionService effectResolutionService;

        private Card top;

        @BeforeEach
        void injectResolution() throws ReflectiveOperationException {
            var field = DrawService.class.getDeclaredField("effectResolutionService");
            field.setAccessible(true);
            field.set(sut, effectResolutionService);
            top = createCard("Top", CardType.CREATURE);
            gd.playerDecks.put(player1Id, new ArrayList<>(List.of(top)));
            gd.playerHands.put(player1Id, new ArrayList<>());
        }

        @Test
        @DisplayName("A mandatory one resolves its effects instead of the draw, about the drawing player")
        void mandatoryReplacementResolvesInsteadOfTheDraw() {
            Permanent source = addReplacement("Sanctum", player1Id,
                    DrawReplacementEffect.instead(new GainLifeEffect(2)));

            sut.resolveDrawCard(gd, player1Id);

            ArgumentCaptor<StackEntry> entry = ArgumentCaptor.forClass(StackEntry.class);
            verify(effectResolutionService).resolveNestedInCurrentResolution(eq(gd), entry.capture());
            assertThat(entry.getValue().getEffectsToResolve()).containsExactly(new GainLifeEffect(2));
            assertThat(entry.getValue().getControllerId()).isEqualTo(player1Id);
            assertThat(entry.getValue().getSourcePermanentId()).isEqualTo(source.getId());
            assertThat(entry.getValue().getTriggeringPlayerId()).isEqualTo(player1Id);
            assertThat(entry.getValue().isDrawReplacement()).isTrue();
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
            assertThat(gd.playerDecks.get(player1Id)).containsExactly(top);
        }

        @Test
        @DisplayName("An optional one is offered to the drawing player before anything is drawn")
        void optionalReplacementIsOffered() {
            DrawReplacementEffect replacement = DrawReplacementEffect.mayInstead(new GainLifeEffect(2));
            Permanent source = addReplacement("Sanctum", player1Id, replacement);

            sut.resolveDrawCard(gd, player1Id);

            assertThat(gd.pendingMayAbilities).singleElement().satisfies(offer -> {
                assertThat(offer.controllerId()).isEqualTo(player1Id);
                assertThat(offer.effects()).containsExactly(replacement);
                assertThat(offer.sourcePermanentId()).isEqualTo(source.getId());
            });
            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
        }

        @Test
        @DisplayName("Accepting the offer resolves its effects instead of the draw")
        void acceptedOfferResolvesTheEffects() {
            addReplacement("Sanctum", player1Id, DrawReplacementEffect.mayInstead(new GainLifeEffect(2)));
            sut.resolveDrawCard(gd, player1Id);

            sut.answerStaticDrawReplacement(gd, player1Id, true, gd.pendingMayAbilities.removeFirst());

            ArgumentCaptor<StackEntry> entry = ArgumentCaptor.forClass(StackEntry.class);
            verify(effectResolutionService).resolveNestedInCurrentResolution(eq(gd), entry.capture());
            assertThat(entry.getValue().getEffectsToResolve()).containsExactly(new GainLifeEffect(2));
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
        }

        @Test
        @DisplayName("Declining the offer draws the card, the replacement not applying again to that draw")
        void declinedOfferDrawsTheCard() {
            addReplacement("Sanctum", player1Id, DrawReplacementEffect.mayInstead(new GainLifeEffect(2)));
            sut.resolveDrawCard(gd, player1Id);

            sut.answerStaticDrawReplacement(gd, player1Id, false, gd.pendingMayAbilities.removeFirst());

            assertThat(gd.playerHands.get(player1Id)).containsExactly(top);
            assertThat(gd.pendingMayAbilities).isEmpty();
            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
        }

        @Test
        @DisplayName("Accepting one with no effects skips the draw")
        void acceptedSkipLeavesTheLibrary() {
            addReplacement("Familiar", player1Id, DrawReplacementEffect.mayInstead());
            sut.resolveDrawCard(gd, player1Id);

            sut.answerStaticDrawReplacement(gd, player1Id, true, gd.pendingMayAbilities.removeFirst());

            assertThat(gd.playerHands.get(player1Id)).isEmpty();
            assertThat(gd.playerDecks.get(player1Id)).containsExactly(top);
            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
        }

        @Test
        @DisplayName("One of the controller's own draws leaves an opponent's draw alone")
        void ownDrawReplacementLeavesOpponentsDraw() {
            addReplacement("Sanctum", player2Id, DrawReplacementEffect.instead(new GainLifeEffect(2)));

            sut.resolveDrawCard(gd, player1Id);

            assertThat(gd.playerHands.get(player1Id)).containsExactly(top);
            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
        }

        @Test
        @DisplayName("One of each player's draws replaces an opponent's draw too")
        void anyPlayerReplacementReplacesOpponentsDraw() {
            addReplacement("Sanctum", player2Id, new DrawReplacementEffect(PlayerRelation.ANY, false,
                    List.of(new GainLifeEffect(2))));

            sut.resolveDrawCard(gd, player1Id);

            ArgumentCaptor<StackEntry> entry = ArgumentCaptor.forClass(StackEntry.class);
            verify(effectResolutionService).resolveNestedInCurrentResolution(eq(gd), entry.capture());
            assertThat(entry.getValue().getControllerId()).isEqualTo(player2Id);
            assertThat(entry.getValue().getTriggeringPlayerId()).isEqualTo(player1Id);
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
        }

        @Test
        @DisplayName("A static and a next-draw replacement make the drawing player choose which applies")
        void staticAndNextDrawReplacementsAreChosenBetween() {
            addReplacement("Sanctum", player1Id, DrawReplacementEffect.instead(new GainLifeEffect(2)));
            Card words = createCard("Words of Worship", CardType.ENCHANTMENT);
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer(words.getName(), null, player1Id,
                    RegisterNextDrawReplacementEffect.of(new GainLifeEffect(5)).bound(words, null), player1Id,
                    Duration.UNTIL_END_OF_TURN));

            sut.resolveDrawCard(gd, player1Id);

            ArgumentCaptor<com.github.laxika.magicalvibes.model.PendingInteraction> choice =
                    ArgumentCaptor.forClass(com.github.laxika.magicalvibes.model.PendingInteraction.class);
            verify(interactionHandlerRegistry).begin(eq(gd), choice.capture());
            assertThat(((com.github.laxika.magicalvibes.model.PendingInteraction.ColorChoice) choice.getValue())
                    .options()).containsExactly("Words of Worship", "Sanctum");
            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
        }

        @Test
        @DisplayName("One and an older draw redirect make the drawing player choose, the chosen redirect then applying")
        void competesWithADrawRedirect() {
            addReplacement("Sanctum", player1Id, DrawReplacementEffect.instead(new GainLifeEffect(2)));
            FloatingContinuousEffect redirect = gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Plagiarize",
                    null, player2Id, new RedirectDrawsEffect(), player1Id, Duration.UNTIL_END_OF_TURN));
            Card opponentsTop = createCard("Opponent's Top", CardType.CREATURE);
            gd.playerDecks.put(player2Id, new ArrayList<>(List.of(opponentsTop)));
            gd.playerHands.put(player2Id, new ArrayList<>());

            sut.resolveDrawCard(gd, player1Id);

            assertThat(chosenOptions()).containsExactly("Sanctum", "Plagiarize");
            assertThat(gd.playerDecks.get(player1Id)).containsExactly(top);

            sut.resolveChosenDrawReplacementSource(gd, player1Id, redirect.id(), null);

            assertThat(gd.playerHands.get(player2Id)).containsExactly(opponentsTop);
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
            assertThat(gd.playerDecks.get(player1Id)).containsExactly(top);
            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
        }

        @Test
        @DisplayName("A mandatory replacement of another kind alone applies without asking")
        void aLoneReplacementOfAnotherKindIsNotAsked() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Plagiarize",
                    null, player2Id, new RedirectDrawsEffect(), player1Id, Duration.UNTIL_END_OF_TURN));
            Card opponentsTop = createCard("Opponent's Top", CardType.CREATURE);
            gd.playerDecks.put(player2Id, new ArrayList<>(List.of(opponentsTop)));
            gd.playerHands.put(player2Id, new ArrayList<>());

            sut.resolveDrawCard(gd, player1Id);

            verify(interactionHandlerRegistry, never()).begin(any(), any());
            assertThat(gd.playerHands.get(player2Id)).containsExactly(opponentsTop);
            assertThat(gd.playerDecks.get(player1Id)).containsExactly(top);
        }

        @Test
        @DisplayName("Identical ones of the same controller are one option")
        void identicalStaticReplacementsAreOneOption() {
            addReplacement("Sanctum", player1Id, DrawReplacementEffect.instead(new GainLifeEffect(2)));
            addReplacement("Sanctum", player1Id, DrawReplacementEffect.instead(new GainLifeEffect(2)));

            sut.resolveDrawCard(gd, player1Id);

            verify(interactionHandlerRegistry, never()).begin(any(), any());
            verify(effectResolutionService).resolveNestedInCurrentResolution(eq(gd), any());
        }

        @Test
        @DisplayName("Identical ones of the same controller whose effects are tied to their sources are separate options")
        void identicalReplacementsTiedToTheirSourcesAreSeparateOptions() {
            DrawReplacementEffect exile = DrawReplacementEffect.instead(
                    ExileTopCardOfOwnLibraryEffect.linkedToSource(Subjects.you()).exiledFaceDown());
            addReplacement("Fate", player1Id, exile);
            addReplacement("Fate", player1Id, exile);

            sut.resolveDrawCard(gd, player1Id);

            assertThat(chosenOptions()).containsExactly("Fate", "Fate (2)");
            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
        }

        @Test
        @DisplayName("One and a look-at-the-top replacement make the drawing player choose which applies")
        void competesWithALookAtTopReplacement() {
            addReplacement("Sanctum", player1Id, DrawReplacementEffect.instead(new GainLifeEffect(2)));
            Card tomorrow = createCard("Tomorrow", CardType.CREATURE);
            tomorrow.addStaticEffect(new LookAtTopCardsChooseOneToHandDrawReplacementEffect(3, false));
            Permanent lookAtTop = new Permanent(tomorrow);
            gd.playerBattlefields.get(player1Id).add(lookAtTop);
            lenient().when(gameQueryService.hasActiveStaticEffect(gd, lookAtTop,
                    LookAtTopCardsChooseOneToHandDrawReplacementEffect.class)).thenReturn(true);

            sut.resolveDrawCard(gd, player1Id);

            assertThat(chosenOptions()).containsExactlyInAnyOrder("Tomorrow", "Sanctum");
            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
        }

        @Test
        @DisplayName("With an empty library one and a win-instead replacement make the drawing player choose")
        void competesWithAWinInsteadReplacementOnAnEmptyLibrary() {
            gd.playerDecks.get(player1Id).clear();
            addReplacement("Sanctum", player1Id, DrawReplacementEffect.instead(new GainLifeEffect(2)));
            Card maniac = createCard("Maniac", CardType.CREATURE);
            maniac.addStaticEffect(new WinGameOnEmptyLibraryDrawEffect());
            Permanent winInstead = new Permanent(maniac);
            gd.playerBattlefields.get(player1Id).add(winInstead);
            lenient().when(gameQueryService.hasActiveStaticEffect(gd, winInstead,
                    WinGameOnEmptyLibraryDrawEffect.class)).thenReturn(true);

            sut.resolveDrawCard(gd, player1Id);

            assertThat(chosenOptions()).containsExactlyInAnyOrder("Maniac", "Sanctum");
            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
        }

        @Test
        @DisplayName("A card that could dredge is an option of its own beside another replacement, and choosing it dredges")
        void dredgeIsAnOptionBesideAnotherReplacement() {
            addReplacement("Sanctum", player1Id, DrawReplacementEffect.instead(new GainLifeEffect(2)));
            Card thug = givenDredgeCard();

            sut.resolveDrawCard(gd, player1Id);

            assertThat(chosenOptions()).containsExactly("Sanctum", "Dredge 1 \u2014 Thug");

            sut.resolveChosenDrawReplacementSource(gd, player1Id, thug.getId(), null);

            verify(dredgeSupport).dredge(gd, player1Id, thug);
            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
        }

        @Test
        @DisplayName("Dredge alone is offered as a graveyard choice the player may decline")
        void dredgeAloneKeepsItsGraveyardPrompt() {
            givenDredgeCard();

            sut.resolveDrawCard(gd, player1Id);

            ArgumentCaptor<com.github.laxika.magicalvibes.model.PendingInteraction> choice =
                    ArgumentCaptor.forClass(com.github.laxika.magicalvibes.model.PendingInteraction.class);
            verify(interactionHandlerRegistry).begin(eq(gd), choice.capture());
            assertThat(choice.getValue()).isInstanceOfSatisfying(
                    com.github.laxika.magicalvibes.model.PendingInteraction.GraveyardChoice.class, graveyardChoice -> {
                        assertThat(graveyardChoice.destination())
                                .isEqualTo(com.github.laxika.magicalvibes.model.GraveyardChoiceDestination.DREDGE);
                        assertThat(graveyardChoice.validIndices()).containsExactly(0);
                    });
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
        }

        @Test
        @DisplayName("Once dredge is declined the draw goes on through the other replacements, dredge not offered again")
        void declinedDredgeIsNotOfferedAgain() {
            Card thug = givenDredgeCard();
            sut.resolveDrawCard(gd, player1Id);
            addReplacement("Sanctum", player1Id, DrawReplacementEffect.instead(new GainLifeEffect(2)));

            sut.continueDrawAfterDecliningDredge(gd, player1Id);

            verify(interactionHandlerRegistry).begin(eq(gd), any());
            verify(effectResolutionService).resolveNestedInCurrentResolution(eq(gd), any());
            verify(dredgeSupport, never()).dredge(any(), any(), any());
            assertThat(gd.playerGraveyards.get(player1Id)).containsExactly(thug);
        }

        /** Puts a card whose dredge 1 could replace player 1's draw into their graveyard. */
        private Card givenDredgeCard() {
            Card thug = createCard("Thug", CardType.CREATURE);
            gd.playerGraveyards.put(player1Id, new ArrayList<>(List.of(thug)));
            lenient().when(dredgeSupport.eligibleGraveyardIndices(gd, player1Id)).thenReturn(List.of(0));
            lenient().when(dredgeSupport.dredgeCount(gd, thug)).thenReturn(1);
            return thug;
        }

        private List<String> chosenOptions() {
            ArgumentCaptor<com.github.laxika.magicalvibes.model.PendingInteraction> choice =
                    ArgumentCaptor.forClass(com.github.laxika.magicalvibes.model.PendingInteraction.class);
            verify(interactionHandlerRegistry).begin(eq(gd), choice.capture());
            return ((com.github.laxika.magicalvibes.model.PendingInteraction.ColorChoice) choice.getValue()).options();
        }

        @Test
        @DisplayName("The entry resolving its effects carries the replacements that already applied, its own included")
        void entryCarriesTheAppliedReplacements() {
            Permanent source = addReplacement("Sanctum", player1Id,
                    DrawReplacementEffect.instead(new GainLifeEffect(2)));

            sut.resolveDrawCard(gd, player1Id);

            ArgumentCaptor<StackEntry> entry = ArgumentCaptor.forClass(StackEntry.class);
            verify(effectResolutionService).resolveNestedInCurrentResolution(eq(gd), entry.capture());
            assertThat(entry.getValue().getDrawReplacementsApplied()).containsExactly(source.getCard().getId());
        }

        @Test
        @DisplayName("A draw its effects make is replaced by another copy, not by the one that made it")
        void payloadDrawIsReplacedOnlyByAnotherCopy() {
            Permanent first = addReplacement("Chains", player1Id,
                    DrawReplacementEffect.instead(PlayerRelation.ANY, new DrawCardEffect(1, Subjects.triggeringPlayer())));
            Permanent second = addReplacement("Chains", player2Id,
                    DrawReplacementEffect.instead(PlayerRelation.ANY, new DrawCardEffect(1, Subjects.triggeringPlayer())));
            gd.resolvingEntry = payloadOf(first);

            sut.resolveDrawCard(gd, player1Id);

            ArgumentCaptor<StackEntry> entry = ArgumentCaptor.forClass(StackEntry.class);
            verify(effectResolutionService).resolveNestedInCurrentResolution(eq(gd), entry.capture());
            assertThat(entry.getValue().getSourcePermanentId()).isEqualTo(second.getId());
            assertThat(entry.getValue().getDrawReplacementsApplied())
                    .containsExactlyInAnyOrder(first.getCard().getId(), second.getCard().getId());
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
        }

        @Test
        @DisplayName("A draw the effects of every applicable replacement made is drawn as the payload's own unreplaced draw")
        void payloadDrawWithNoReplacementLeftIsDrawn() {
            Permanent first = addReplacement("Chains", player1Id,
                    DrawReplacementEffect.instead(PlayerRelation.ANY, new DrawCardEffect(1, Subjects.triggeringPlayer())));
            gd.resolvingEntry = payloadOf(first);

            sut.resolveDrawCard(gd, player1Id);

            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
            assertThat(gd.playerHands.get(player1Id)).containsExactly(top);
            assertThat(gd.unreplacedDrawnCards).containsEntry(top.getId(), Set.of(first.getCard().getId()));
        }

        @Test
        @DisplayName("A draw its effects make that waits behind a choice keeps the replacements that already applied")
        void waitingPayloadDrawKeepsTheAppliedReplacements() {
            Permanent first = addReplacement("Chains", player1Id,
                    DrawReplacementEffect.instead(PlayerRelation.ANY, new DrawCardEffect(1, Subjects.triggeringPlayer())));
            StackEntry payload = payloadOf(first);
            gd.resolvingEntry = payload;
            gd.pendingEffectResolutionEntry = payload;

            sut.resolveDrawCards(gd, player1Id, 1);

            assertThat(gd.pendingCardDraws).containsExactly(
                    PendingCardDraw.instruction(player1Id, 1, java.util.Set.of(first.getCard().getId())));
        }

        @Test
        @DisplayName("One except the first draw in each draw step leaves that draw alone and replaces the next")
        void exceptFirstDrawStepDrawLeavesThatDrawAlone() {
            addReplacement("Chains", player1Id,
                    DrawReplacementEffect.instead(PlayerRelation.ANY, new GainLifeEffect(2))
                            .exceptFirstDrawInEachDrawStep());
            gd.activePlayerId = player1Id;
            gd.currentStep = TurnStep.DRAW;

            sut.resolveDrawCard(gd, player1Id);

            assertThat(gd.playerHands.get(player1Id)).containsExactly(top);
            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());

            gd.playerDecks.get(player1Id).add(createCard("Next", CardType.CREATURE));
            sut.resolveDrawCard(gd, player1Id);

            verify(effectResolutionService).resolveNestedInCurrentResolution(eq(gd), any());
        }

        @Nested
        @DisplayName("Of a cycling ability's draws only")
        class OfCyclingDraws {

            private final CardPredicate nonland = new CardNotPredicate(new CardTypePredicate(CardType.LAND));

            private Card cycled;
            private Permanent source;

            @BeforeEach
            void addCyclingReplacement() {
                cycled = createCard("Cycled", CardType.CREATURE);
                source = addReplacement("Cyclone", player1Id,
                        DrawReplacementEffect.instead(new GainLifeEffect(2)).ofDrawsCausedByCycling(nonland));
            }

            private StackEntry cyclingAbilityOf(Card card, UUID controllerId) {
                StackEntry ability = new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, controllerId,
                        "Cycling", new ArrayList<>());
                ability.setCyclingAbility(true);
                return ability;
            }

            private void cycledCardMatches(boolean matches) {
                when(predicateEvaluationService.matchesCardPredicate(eq(cycled), eq(nonland),
                        eq(source.getCard().getId()), eq(gd), any())).thenReturn(matches);
            }

            @Test
            @DisplayName("Replaces a draw of its controller's cycling ability of a matching card, naming that card")
            void replacesAMatchingCyclingDraw() {
                gd.resolvingEntry = cyclingAbilityOf(cycled, player1Id);
                cycledCardMatches(true);

                sut.resolveDrawCard(gd, player1Id);

                ArgumentCaptor<StackEntry> entry = ArgumentCaptor.forClass(StackEntry.class);
                verify(effectResolutionService).resolveNestedInCurrentResolution(eq(gd), entry.capture());
                assertThat(entry.getValue().getSourcePermanentId()).isEqualTo(source.getId());
                assertThat(entry.getValue().getTriggeringCards()).containsExactly(cycled);
                assertThat(gd.playerHands.get(player1Id)).isEmpty();
            }

            @Test
            @DisplayName("Replaces a draw of a cycling ability waiting for an answer mid-resolution")
            void replacesADrawOfAParkedCyclingAbility() {
                gd.pendingEffectResolutionEntry = cyclingAbilityOf(cycled, player1Id);
                cycledCardMatches(true);

                sut.resolveDrawCard(gd, player1Id);

                verify(effectResolutionService).resolveNestedInCurrentResolution(eq(gd), any());
                assertThat(gd.playerHands.get(player1Id)).isEmpty();
            }

            @Test
            @DisplayName("Leaves alone a cycling draw of a card that doesn't match")
            void leavesANonMatchingCyclingDraw() {
                gd.resolvingEntry = cyclingAbilityOf(cycled, player1Id);
                cycledCardMatches(false);

                sut.resolveDrawCard(gd, player1Id);

                verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
                assertThat(gd.playerHands.get(player1Id)).containsExactly(top);
            }

            @Test
            @DisplayName("Leaves alone a draw no cycling ability causes")
            void leavesANonCyclingDraw() {
                gd.resolvingEntry = new StackEntry(StackEntryType.SORCERY_SPELL, cycled, player1Id, "Divination",
                        new ArrayList<>());

                sut.resolveDrawCard(gd, player1Id);

                verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
                assertThat(gd.playerHands.get(player1Id)).containsExactly(top);
            }

            @Test
            @DisplayName("Leaves alone the draw of a player who doesn't control the cycling ability")
            void leavesAnotherPlayersDraw() {
                gd.resolvingEntry = cyclingAbilityOf(cycled, player2Id);

                sut.resolveDrawCard(gd, player1Id);

                verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
                assertThat(gd.playerHands.get(player1Id)).containsExactly(top);
            }

            @Test
            @DisplayName("Leaves alone a draw the payload of another replacement makes during a cycling ability")
            void leavesAPayloadsDraw() {
                gd.pendingEffectResolutionEntry = cyclingAbilityOf(cycled, player1Id);
                StackEntry payload = new StackEntry(StackEntryType.ACTIVATED_ABILITY, createCard("Chains",
                        CardType.ENCHANTMENT), player1Id, "Chains's draw replacement", new ArrayList<>());
                payload.setDrawReplacement(true);
                gd.resolvingEntry = payload;

                sut.resolveDrawCard(gd, player1Id);

                verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
                assertThat(gd.playerHands.get(player1Id)).containsExactly(top);
            }
        }

        private StackEntry payloadOf(Permanent source) {
            StackEntry payload = new StackEntry(StackEntryType.ACTIVATED_ABILITY, source.getCard(), player1Id,
                    "Chains's draw replacement", new ArrayList<>());
            payload.setDrawReplacement(true);
            payload.setDrawReplacementsApplied(java.util.Set.of(source.getCard().getId()));
            return payload;
        }
    }
}
