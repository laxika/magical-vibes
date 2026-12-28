package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.PendingCardDraw;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawFromBottomOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.DrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.FirstNonDrawStepDrawFourReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.OfferedDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentDrawTwoOrMoreReplacedEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentsCanDrawOnlyOneCardEachTurnEffect;
import com.github.laxika.magicalvibes.model.effect.QuantumRiddlerDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectDrawsEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterNextDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.SkipDrawsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.WinGameOnEmptyLibraryDrawEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.replacement.DrawEvent;
import com.github.laxika.magicalvibes.model.replacement.DrawInstructionEvent;
import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.DredgeSupport;
import com.github.laxika.magicalvibes.service.effect.EffectResolutionService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LibrarySearchSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.replacement.draw.DrawReplacementSources;
import com.github.laxika.magicalvibes.service.effect.replacement.draw.PayloadDrawReplacements;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.replacement.ReplacementCandidateSource;
import com.github.laxika.magicalvibes.service.replacement.ReplacementOrderService;
import com.github.laxika.magicalvibes.testutil.LibraryHistoryFixtures;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DrawServiceTest {

    @Test
    @DisplayName("The loss for a draw from an empty library waits until the resolution finishes")
    void emptyLibraryLossWaitsUntilResolutionFinishes() {
        gd.playerDecks.put(player1Id, new ArrayList<>());
        gd.deferPlayerLossCheck = true;

        sut.resolveDrawCard(gd, player1Id);

        assertThat(gd.playersAttemptedDrawFromEmptyLibrary).contains(player1Id);
        verify(gameOutcomeService, never()).resolveLoss(any(), any(), any());
        verify(gameOutcomeService, never()).declareWinner(any(), any());
    }

    @Test
    @DisplayName("Drawing from the bottom takes the bottom card of the controller's library")
    void drawFromBottomReplacementUsesTheControllerBottomOfLibrary() {
        Card lantern = createCard("Lantern of Undersight", CardType.ARTIFACT);
        DrawFromBottomOfLibraryEffect fromBottom = new DrawFromBottomOfLibraryEffect();
        activate(lantern, player1Id, fromBottom);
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
        return activate(createCard(name, CardType.ENCHANTMENT), controllerId, replacement);
    }

    /** Puts {@code card} with the active static ability {@code effect} under {@code controllerId}'s control. */
    private Permanent activate(Card card, UUID controllerId, CardEffect effect) {
        card.addStaticEffect(effect);
        return activate(new Permanent(card), controllerId, effect);
    }

    private Permanent activate(Permanent permanent, UUID controllerId, CardEffect effect) {
        gd.playerBattlefields.get(controllerId).add(permanent);
        active.add(new GameQueryService.ActiveStaticEffect<>(effect, permanent, controllerId));
        lenient().when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(controllerId);
        lenient().when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
        return permanent;
    }

    private static PendingCardDraw instruction(UUID playerId, int amount) {
        return new PendingCardDraw.Instruction(new DrawInstructionEvent(playerId, amount, Set.of()));
    }

    private static String keyOf(Permanent source) {
        return "Draw:" + source.getId();
    }

    /** The drawing player accepts the optional replacement offered for their draw. */
    private void acceptOffer() {
        PendingMayAbility offer = gd.pendingMayAbilities.removeFirst();
        payloads.applyOffered(gd, offer, (OfferedDrawReplacementEffect) offer.effects().getFirst());
    }

    private void declineOffer() {
        var offered = (OfferedDrawReplacementEffect) gd.pendingMayAbilities.removeFirst().effects().getFirst();
        sut.draw(gd, offered.draw().declining(offered.key()));
    }

    /** The one choice among replacements asked so far. */
    private PendingInteraction.ColorChoice askedChoice() {
        ArgumentCaptor<PendingInteraction> asked = ArgumentCaptor.forClass(PendingInteraction.class);
        verify(interactionHandlerRegistry).begin(eq(gd), asked.capture());
        return (PendingInteraction.ColorChoice) asked.getValue();
    }

    private List<String> chosenOptions() {
        return askedChoice().options();
    }

    private void choose(String label) {
        PendingInteraction.ColorChoice asked = askedChoice();
        var order = (ChoiceContext.ReplacementEffectOrder) asked.context();
        sut.answerReplacementOrder(gd, order, order.options().get(asked.options().indexOf(label)).key());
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
        assertThat(gd.pendingCardDraws).containsExactly(new PendingCardDraw.OneDraw(DrawEvent.of(player1Id, Set.of())),
                instruction(player2Id, 2));
    }

    @Test
    @DisplayName("A draw instruction that waited behind a choice is performed whole when the draws resume")
    void waitingInstructionIsPerformedWhenResumed() {
        Card first = createCard("First", CardType.CREATURE);
        Card second = createCard("Second", CardType.CREATURE);
        gd.playerDecks.put(player2Id, new ArrayList<>(List.of(first, second)));
        gd.playerHands.put(player2Id, new ArrayList<>());
        gd.pendingCardDraws.add(instruction(player2Id, 2));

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
        declineOffer();
        sut.resumePendingCardDraws(gd);

        assertThat(gd.playerHands.get(player1Id)).containsExactly(first);
        assertThat(gd.pendingMayAbilities).hasSize(1);
        declineOffer();
        sut.resumePendingCardDraws(gd);

        assertThat(gd.playerHands.get(player1Id)).containsExactly(first, second);
        assertThat(gd.pendingCardDraws).isEmpty();
    }

    @Test
    @DisplayName("Alms Collector turns an opponent's two-card draw into one card for each player")
    void opponentMultiCardDrawIsReplacedWithOneCardForEachPlayer() {
        // The replacement's source is found on the battlefield of each opponent in the game.
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        Card almsCollector = createCard("Alms Collector", CardType.CREATURE);
        activate(almsCollector, player1Id, new OpponentDrawTwoOrMoreReplacedEffect());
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
    private InteractionHandlerRegistry interactionHandlerRegistry;

    @Mock
    private DredgeSupport dredgeSupport;

    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    @Mock
    private EffectResolutionService effectResolutionService;

    @Mock
    private LibrarySearchSupport librarySearchSupport;

    private DrawService sut;
    private PayloadDrawReplacements payloads;

    /** Every active static ability. */
    private final List<GameQueryService.ActiveStaticEffect<?>> active = new ArrayList<>();

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        // A query scope runs its queries; these tests have no layered pass to share.
        lenient().when(gameQueryService.withQueryScope(any(GameData.class), any()))
                .thenAnswer(invocation -> ((java.util.function.Supplier<?>) invocation.getArgument(1)).get());
        lenient().doAnswer(invocation -> active.stream()
                        .filter(ability -> invocation.<Class<?>>getArgument(1).isInstance(ability.effect())).toList())
                .when(gameQueryService).activeStaticEffects(any(GameData.class), any());
        lenient().doAnswer(invocation -> active.stream()
                        .filter(ability -> ability.controllerId().equals(invocation.getArgument(1))
                                && invocation.<Class<?>>getArgument(2).isInstance(ability.effect())).toList())
                .when(gameQueryService).activeStaticEffects(any(GameData.class), any(UUID.class), any());
        lenient().when(dredgeSupport.dredgeCards(any(), any())).thenReturn(List.of());
        payloads = new PayloadDrawReplacements(gameQueryService, predicateEvaluationService, librarySearchSupport,
                effectResolutionService, gameLogService);
        List<ReplacementCandidateSource<?>> replacements = new ArrayList<>();
        sut = new DrawService(gameQueryService, gameLogService, gameOutcomeService, interactionHandlerRegistry,
                mock(LifeSupport.class), dredgeSupport,
                new ReplacementOrderService(replacements, interactionHandlerRegistry, gameQueryService));
        replacements.addAll(DrawReplacementSources.all(gameQueryService, gameLogService, gameOutcomeService,
                interactionHandlerRegistry, dredgeSupport, sut, payloads));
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
        activate(narsetCard, player2Id, limit);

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
    @DisplayName("Each of two draw doublers applies to every draw the other made, and never again to its own")
    void drawDoublersMultiply() {
        addStaticPermanent("First doubler", new DoubleDrawReplacementEffect());
        addStaticPermanent("Second doubler", new DoubleDrawReplacementEffect());
        List<Card> library = libraryOf(5);

        sut.resolveDrawCard(gd, player1Id);

        assertThat(gd.playerHands.get(player1Id)).containsExactlyElementsOf(library.subList(0, 4));
        assertThat(gd.turnRecords.replacementsAppliedToDraw.values()).isNotEmpty().noneMatch(Set::isEmpty);
    }

    @Test
    @DisplayName("Two token copies of a draw doubler that share one card both apply")
    void doublersSharingACardBothApply() {
        Permanent first = addStaticPermanent("Doubler", new DoubleDrawReplacementEffect());
        activate(new Permanent(first.getCard()), player1Id, new DoubleDrawReplacementEffect());
        libraryOf(5);

        sut.resolveDrawCard(gd, player1Id);

        assertThat(gd.playerHands.get(player1Id)).hasSize(4);
    }

    @Test
    @DisplayName("A draw choice among replacements of a whole instruction is answered for that instruction")
    void collectorAndRiddlerAreChosenBetweenForTheInstruction() {
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        addStaticPermanent("Riddler", new QuantumRiddlerDrawReplacementEffect());
        Card collectorCard = createCard("Collector", CardType.CREATURE);
        activate(collectorCard, player2Id, new OpponentDrawTwoOrMoreReplacedEffect());
        libraryOf(5);
        gd.playerDecks.put(player2Id, new ArrayList<>(List.of(createCard("Theirs", CardType.CREATURE))));
        gd.playerHands.put(player2Id, new ArrayList<>());

        sut.resolveDrawCards(gd, player1Id, 2);

        assertThat(chosenOptions()).containsExactly("Riddler", "Collector (Player2)");
        assertThat(((ChoiceContext.ReplacementEffectOrder) askedChoice().context()).event())
                .isEqualTo(new DrawInstructionEvent(player1Id, 2, Set.of()));

        choose("Collector (Player2)");

        assertThat(gd.playerHands.get(player1Id)).hasSize(2);
        assertThat(gd.playerHands.get(player2Id)).hasSize(1);
    }

    private Permanent addStaticPermanent(String name, CardEffect effect) {
        return activate(createCard(name, CardType.ENCHANTMENT), player1Id, effect);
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
        activate(sourceCard, player1Id, new QuantumRiddlerDrawReplacementEffect());

        Card firstCard = createCard("First card", CardType.CREATURE);
        Card secondCard = createCard("Second card", CardType.CREATURE);
        Card thirdCard = createCard("Third card", CardType.CREATURE);
        gd.playerDecks.put(player1Id, new ArrayList<>(List.of(firstCard, secondCard, thirdCard)));
        gd.playerHands.put(player1Id, new ArrayList<>());

        sut.resolveDrawCards(gd, player1Id, 2);

        assertThat(gd.playerHands.get(player1Id)).containsExactly(firstCard, secondCard, thirdCard);
        assertThat(gd.playerDecks.get(player1Id)).isEmpty();
        assertThat(gd.turnRecords.replacementsAppliedToDraw.values()).isNotEmpty().noneMatch(Set::isEmpty);
    }

    @Test
    @DisplayName("A first-draw-each-turn replacement applies only once per turn")
    void firstNonDrawStepReplacementAppliesOnlyOncePerTurn() {
        Card sourceCard = createCard("Reed Richards, Smartest Man", CardType.CREATURE);
        activate(sourceCard, player1Id, new FirstNonDrawStepDrawFourReplacementEffect());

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
    @DisplayName("Skipping draws leaves the opponent's draw alone and an empty library harmless")
    void emptyLibraryDrawReplacementOnlySkipsControllerDraw() {
        Card sourceCard = createCard("Living Conundrum", CardType.CREATURE);
        activate(sourceCard, player1Id, new SkipDrawsEffect(Subjects.you()));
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

        private Card words;

        @BeforeEach
        void setUpLibrary() {
            words = createCard("Words of Worship", CardType.ENCHANTMENT);
            gd.playerDecks.put(player1Id, new ArrayList<>(List.of(createCard("Top", CardType.CREATURE))));
            gd.playerHands.put(player1Id, new ArrayList<>());
        }

        private FloatingContinuousEffect register(Card source, CardEffect... effects) {
            return gd.addFloatingEffect(FloatingContinuousEffect.onPlayer(source.getName(), null, player2Id,
                    RegisterNextDrawReplacementEffect.of(effects).bound(source, null, 0), player1Id,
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
        @DisplayName("Two different replacements make the drawing player choose which applies")
        void differentReplacementsAreChosenBetween() {
            register(words, new GainLifeEffect(5));
            register(createCard("Words of Wilding", CardType.ENCHANTMENT), new GainLifeEffect(1));

            sut.resolveDrawCard(gd, player1Id);

            assertThat(chosenOptions()).containsExactly("Words of Worship", "Words of Wilding");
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

            assertThat(chosenOptions()).containsExactly("Lamp (X=2)", "Lamp (X=3) (1)", "Lamp (X=3) (2)");
        }

        @Test
        @DisplayName("A draw waits while a replacement's effects wait for an answer")
        void drawWaitsBehindAParkedReplacement() {
            StackEntry parked = new StackEntry(StackEntryType.ACTIVATED_ABILITY, words, player1Id,
                    "Words of Worship's draw replacement", new ArrayList<>());
            parked.setDrawReplacement(true);
            gd.pendingEffectResolutionEntry = parked;

            sut.resolveDrawCards(gd, player1Id, 1);

            assertThat(gd.pendingCardDraws).containsExactly(instruction(player1Id, 1));
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
        }
    }

    @Nested
    @DisplayName("Static draw replacements")
    class StaticDrawReplacements {

        private Card top;

        @BeforeEach
        void setUpLibrary() {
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
                assertThat(offer.effects()).containsExactly(new OfferedDrawReplacementEffect(replacement,
                        new DrawEvent(player1Id, Set.of(keyOf(source)), Set.of(), false), keyOf(source)));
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

            acceptOffer();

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

            declineOffer();

            assertThat(gd.playerHands.get(player1Id)).containsExactly(top);
            assertThat(gd.pendingMayAbilities).isEmpty();
            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
        }

        @Test
        @DisplayName("Declining one of two token copies that share a card still offers the other")
        void copiesSharingACardAreDeclinedOneByOne() {
            DrawReplacementEffect replacement = DrawReplacementEffect.mayInstead(new GainLifeEffect(2));
            Permanent first = addReplacement("Sanctum", player1Id, replacement);
            Permanent second = activate(new Permanent(first.getCard()), player1Id, replacement);
            sut.resolveDrawCard(gd, player1Id);

            declineOffer();

            assertThat(gd.pendingMayAbilities).singleElement()
                    .satisfies(offer -> assertThat(offer.sourcePermanentId()).isEqualTo(second.getId()));

            declineOffer();

            assertThat(gd.playerHands.get(player1Id)).containsExactly(top);
        }

        @Test
        @DisplayName("Accepting one with no effects skips the draw")
        void acceptedSkipLeavesTheLibrary() {
            addReplacement("Familiar", player1Id, DrawReplacementEffect.mayInstead());
            sut.resolveDrawCard(gd, player1Id);

            acceptOffer();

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
                    RegisterNextDrawReplacementEffect.of(new GainLifeEffect(5)).bound(words, null, 0), player1Id,
                    Duration.UNTIL_END_OF_TURN));

            sut.resolveDrawCard(gd, player1Id);

            assertThat(chosenOptions()).containsExactly("Words of Worship", "Sanctum");
            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
        }

        @Test
        @DisplayName("One and an older draw redirect make the drawing player choose, the chosen redirect then applying")
        void competesWithADrawRedirect() {
            addReplacement("Sanctum", player1Id, DrawReplacementEffect.instead(new GainLifeEffect(2)));
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Plagiarize",
                    null, player2Id, new RedirectDrawsEffect(), player1Id, Duration.UNTIL_END_OF_TURN));
            Card opponentsTop = createCard("Opponent's Top", CardType.CREATURE);
            gd.playerDecks.put(player2Id, new ArrayList<>(List.of(opponentsTop)));
            gd.playerHands.put(player2Id, new ArrayList<>());

            sut.resolveDrawCard(gd, player1Id);

            assertThat(chosenOptions()).containsExactly("Sanctum", "Plagiarize");
            assertThat(gd.playerDecks.get(player1Id)).containsExactly(top);

            choose("Plagiarize");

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

            assertThat(chosenOptions()).containsExactly("Fate (1)", "Fate (2)");
            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
        }

        @Test
        @DisplayName("One and a look-at-the-top replacement make the drawing player choose which applies")
        void competesWithALookAtTopReplacement() {
            addReplacement("Sanctum", player1Id, DrawReplacementEffect.instead(new GainLifeEffect(2)));
            Card tomorrow = createCard("Tomorrow", CardType.CREATURE);
            activate(tomorrow, player1Id, DrawReplacementEffect.instead(
                    LookAtTopCardsEffect.chooseOneToHandRestOnBottom(new Fixed(3))));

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
            activate(maniac, player1Id, new WinGameOnEmptyLibraryDrawEffect());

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

            choose("Dredge 1 \u2014 Thug");

            verify(dredgeSupport).dredge(gd, player1Id, thug);
            verify(effectResolutionService, never()).resolveNestedInCurrentResolution(any(), any());
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
        }

        @Test
        @DisplayName("Dredge alone is offered as a graveyard choice the player may decline")
        void dredgeAloneIsOffered() {
            givenDredgeCard();

            sut.resolveDrawCard(gd, player1Id);

            verify(dredgeSupport).offer(gd, DrawEvent.of(player1Id, Set.of()));
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
        }

        @Test
        @DisplayName("Once dredge is declined the draw goes on through the other replacements, dredge not offered again")
        void declinedDredgeIsNotOfferedAgain() {
            Card thug = givenDredgeCard();
            sut.resolveDrawCard(gd, player1Id);
            addReplacement("Sanctum", player1Id, DrawReplacementEffect.instead(new GainLifeEffect(2)));

            sut.draw(gd, DrawEvent.of(player1Id, Set.of()).declining(DredgeSupport.key(thug)));

            verify(dredgeSupport).offer(any(), any());
            verify(effectResolutionService).resolveNestedInCurrentResolution(eq(gd), any());
            verify(dredgeSupport, never()).dredge(any(), any(), any());
            assertThat(gd.playerGraveyards.get(player1Id)).containsExactly(thug);
        }

        /** Puts a card whose dredge 1 could replace player 1's draw into their graveyard. */
        private Card givenDredgeCard() {
            Card thug = createCard("Thug", CardType.CREATURE);
            gd.playerGraveyards.put(player1Id, new ArrayList<>(List.of(thug)));
            lenient().when(dredgeSupport.dredgeCards(eq(gd), any())).thenAnswer(invocation ->
                    invocation.<DrawEvent>getArgument(1).spent(DredgeSupport.key(thug)) ? List.of() : List.of(thug));
            lenient().when(dredgeSupport.dredgeCount(gd, thug)).thenReturn(1);
            return thug;
        }

        @Test
        @DisplayName("The entry resolving its effects carries the replacements that already applied, its own included")
        void entryCarriesTheAppliedReplacements() {
            Permanent source = addReplacement("Sanctum", player1Id,
                    DrawReplacementEffect.instead(new GainLifeEffect(2)));

            sut.resolveDrawCard(gd, player1Id);

            ArgumentCaptor<StackEntry> entry = ArgumentCaptor.forClass(StackEntry.class);
            verify(effectResolutionService).resolveNestedInCurrentResolution(eq(gd), entry.capture());
            assertThat(entry.getValue().getDrawReplacementsApplied()).containsExactly(keyOf(source));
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
                    .containsExactlyInAnyOrder(keyOf(first), keyOf(second));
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
            assertThat(gd.turnRecords.replacementsAppliedToDraw).containsEntry(top.getId(), Set.of(keyOf(first)));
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
                    new PendingCardDraw.Instruction(
                            new DrawInstructionEvent(player1Id, 1, Set.of(keyOf(first)))));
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
            payload.setDrawReplacementsApplied(Set.of(keyOf(source)));
            return payload;
        }
    }
}
