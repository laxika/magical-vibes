package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.model.effect.YouAndOpponentChooseCardNamesOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardTypeOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardNameOnEnterEffect;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.SourceWasCastWithEscape;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCounterTypeOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseSubtypeOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantChosenSubtypeToOwnCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.TributeEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import org.springframework.test.util.ReflectionTestUtils;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PreEntryChoiceSupportTest {

    private static final EnterWithCountersEffect ONE_COUNTER =
            new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(1));

    private static Card cardWithStatic(CardEffect effect) {
        Card card = new Card();
        card.setName("Entering Permanent");
        card.addStaticEffect(effect);
        return card;
    }

    private static ReturnPermanentToHandCost returnOne() {
        return ReturnPermanentToHandCost.youControl(new PermanentTruePredicate(), "permanent you control");
    }

    @Nested
    @DisplayName("asEntersPayment: \"as this enters, you may [cost]. If you do, it enters with [counters]\"")
    class AsEntersPayment {

        @Test
        @DisplayName("Finds a static \"you may return ... If you do, it enters with counters\"")
        void findsReturnForCounters() {
            UnlessPaysEffect payment = UnlessPaysEffect.youMayPay(returnOne(), ONE_COUNTER);

            assertThat(PreEntryChoiceSupport.asEntersPayment(cardWithStatic(payment))).isEqualTo(payment);
        }

        @Test
        @DisplayName("A static \"you may ... If you do\" without entry counters isn't an as-enters payment")
        void ignoresOtherIfYouDo() {
            Card card = cardWithStatic(UnlessPaysEffect.youMayPay(returnOne(), new DrawCardEffect(1)));

            assertThat(PreEntryChoiceSupport.asEntersPayment(card)).isNull();
        }

        @Test
        @DisplayName("A payment another player makes can't be asked as the permanent enters")
        void rejectsOtherPayer() {
            Card card = cardWithStatic(UnlessPaysEffect.mayPay(Subjects.eachOpponent(), returnOne(), ONE_COUNTER));

            assertThatThrownBy(() -> PreEntryChoiceSupport.asEntersPayment(card))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("A cost other than returning permanents can't be asked as the permanent enters")
        void rejectsOtherCost() {
            Card card = cardWithStatic(UnlessPaysEffect.youMayPay("{1}", ONE_COUNTER));

            assertThatThrownBy(() -> PreEntryChoiceSupport.asEntersPayment(card))
                    .isInstanceOf(IllegalStateException.class);
        }
    }

    @Nested
    @DisplayName("begin: the as-enters choices asked before the permanent enters")
    class Begin {

        private final UUID controllerId = UUID.randomUUID();
        private final UUID opponentId = UUID.randomUUID();
        private GameQueryService gameQueryService;
        private PlayerInputService playerInputService;
        private CardRevealService cardRevealService;
        private BattlefieldPlacementService placement;
        private GameData gameData;
        private PreEntryChoiceSupport support;

        @BeforeEach
        void setUp() {
            gameQueryService = mock(GameQueryService.class);
            playerInputService = mock(PlayerInputService.class);
            support = new PreEntryChoiceSupport(gameQueryService, playerInputService,
                    mock(PredicateEvaluationService.class), mock(AmountEvaluationService.class),
                    mock(DestructionSupport.class), mock(PermanentRemovalService.class),
                    mock(DepartureService.class), mock(PermanentCounterSupport.class), mock(GameLogService.class));
            cardRevealService = mock(CardRevealService.class);
            ReflectionTestUtils.setField(support, "cardRevealService", cardRevealService);
            placement = mock(BattlefieldPlacementService.class);
            when(placement.resolveEnteringController(any(), eq(controllerId), any())).thenReturn(controllerId);
            ReflectionTestUtils.setField(support, "battlefieldPlacementService", placement);
            gameData = new GameData(UUID.randomUUID(), "test", controllerId, "Player");
            gameData.orderedPlayerIds.add(controllerId);
            gameData.playerBattlefields.put(controllerId, Collections.synchronizedList(new ArrayList<>()));
        }

        private Card creature(CardEffect... effects) {
            Card card = new Card();
            card.setName("Entering Creature");
            card.setType(CardType.CREATURE);
            for (CardEffect effect : effects) {
                card.addStaticEffect(effect);
            }
            return card;
        }

        private BattlefieldEntryRequest request(Permanent permanent) {
            return new BattlefieldEntryRequest(controllerId, permanent, Set.of(), List.of(), 0, false, List.of(),
                    0, null, null, null, null);
        }

        @Test
        @DisplayName("Tribute asks the chosen opponent before the creature enters, carrying the paused entry")
        void tributeAsksTheOpponentBeforeEntry() {
            Permanent entering = new Permanent(creature(new TributeEffect(2)));
            when(gameQueryService.getOpponentId(gameData, controllerId)).thenReturn(opponentId);

            boolean asked = support.begin(gameData, request(entering));

            assertThat(asked).isTrue();
            assertThat(gameData.pendingMayAbilities).hasSize(1);
            PendingMayAbility question = gameData.pendingMayAbilities.getFirst();
            assertThat(question.choicePlayerId()).isEqualTo(opponentId);
            TributeEffect tribute = (TributeEffect) question.effects().getFirst();
            assertThat(tribute.counterCount()).isEqualTo(2);
            assertThat(tribute.entryRequest().permanent()).isSameAs(entering);
            verify(playerInputService).processNextMayAbility(gameData);
        }

        @Test
        @DisplayName("With no opponent to choose, tribute isn't asked and the entry goes on")
        void tributeWithoutOpponentIsNotAsked() {
            Permanent entering = new Permanent(creature(new TributeEffect(1)));

            boolean asked = support.begin(gameData, request(entering));

            assertThat(asked).isFalse();
            assertThat(gameData.pendingMayAbilities).isEmpty();
            assertThat(entering.isEntryChoiceAnswered(TributeEffect.class)).isTrue();
        }

        @Test
        @DisplayName("\"Enters with your choice of\" asks the required number of distinct counter types before entry")
        void counterTypesAreAskedBeforeEntry() {
            Permanent entering = new Permanent(creature(new ChooseCounterTypeOnEnterEffect(2,
                    CounterType.MENACE, CounterType.DEATHTOUCH, CounterType.LIFELINK)));

            boolean asked = support.begin(gameData, request(entering));

            assertThat(asked).isTrue();
            var context = forClass(ChoiceContext.AsEntersCounterTypeChoice.class);
            verify(playerInputService).beginAsEntersCounterTypeChoice(eq(gameData), context.capture());
            assertThat(context.getValue().choicesLeft()).isEqualTo(2);
            assertThat(context.getValue().counterTypes()).containsExactly(
                    CounterType.MENACE, CounterType.DEATHTOUCH, CounterType.LIFELINK);
            assertThat(context.getValue().requireDifferentCounterTypes()).isTrue();
            assertThat(context.getValue().entryRequest().permanent()).isSameAs(entering);
            assertThat(support.begin(gameData, request(entering))).isFalse();
        }

        @Test
        @DisplayName("\"Escapes with your choice of\" is asked only for a permanent that escaped")
        void escapeCounterChoiceNeedsEscape() {
            Card card = creature(new ConditionalEffect(new SourceWasCastWithEscape(),
                    new ChooseCounterTypeOnEnterEffect(CounterType.PLUS_ONE_PLUS_ONE, CounterType.FLYING)));
            Permanent cast = new Permanent(card);
            Permanent escaped = new Permanent(card);
            escaped.setEscaped(true);

            assertThat(support.begin(gameData, request(cast))).isFalse();
            verify(playerInputService, never()).beginAsEntersCounterTypeChoice(any(), any());
            assertThat(support.begin(gameData, request(escaped))).isTrue();
        }

        @Test
        @DisplayName("A creature that is the chosen type chooses its creature type before it enters")
        void subtypeChoiceShapingEntryCountersIsAskedBeforeEntry() {
            ChooseSubtypeOnEnterEffect choice = new ChooseSubtypeOnEnterEffect();
            Permanent entering = new Permanent(creature(choice, GrantChosenSubtypeToOwnCreaturesEffect.toSelf()));

            boolean asked = support.begin(gameData, request(entering));

            assertThat(asked).isTrue();
            verify(playerInputService).beginAsEntersSubtypeChoice(eq(gameData), eq(controllerId),
                    any(BattlefieldEntryRequest.class), eq(choice));
        }

        @Test
        @DisplayName("A card name is chosen before entry by the player the permanent enters under")
        void cardNameIsAskedOfTheEnteringControllerBeforeEntry() {
            ChooseCardNameOnEnterEffect choice = new ChooseCardNameOnEnterEffect();
            Permanent entering = new Permanent(creature(choice));
            when(placement.resolveEnteringController(any(), eq(controllerId), any())).thenReturn(opponentId);
            when(playerInputService.beginCardNameChoice(any(), any(), any(), any())).thenReturn(true);

            assertThat(support.begin(gameData, request(entering))).isTrue();

            var paused = forClass(BattlefieldEntryRequest.class);
            verify(playerInputService).beginCardNameChoice(eq(gameData), eq(opponentId), eq(choice),
                    paused.capture());
            assertThat(paused.getValue().permanent()).isSameAs(entering);
            assertThat(paused.getValue().controllerId()).isEqualTo(opponentId);
        }

        @Test
        @DisplayName("With no revealed card to name, the entry goes on and the hands aren't revealed again")
        void nothingRevealedToNameIsAskedOnce() {
            gameData.orderedPlayerIds.add(opponentId);
            Permanent entering = new Permanent(creature(new ChooseCardNameOnEnterEffect(List.of(CardType.LAND),
                    ChooseCardNameOnEnterEffect.HandAccess.REVEAL_OPPONENT_HAND)));

            assertThat(support.begin(gameData, request(entering))).isFalse();
            assertThat(support.begin(gameData, request(entering))).isFalse();

            verify(cardRevealService).revealHandToAllPlayers(gameData, opponentId);
            verify(playerInputService).beginCardNameChoice(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Two card names are asked of the controller first, until the permanent has them")
        void twoCardNamesAreAskedBeforeEntry() {
            Permanent entering = new Permanent(creature(new YouAndOpponentChooseCardNamesOnEnterEffect()));

            assertThat(support.begin(gameData, request(entering))).isTrue();
            var context = forClass(ChoiceContext.DualCardNameChoice.class);
            verify(playerInputService).beginDualCardNameChoice(eq(gameData), context.capture());
            assertThat(context.getValue().choosingPlayerId()).isEqualTo(controllerId);
            assertThat(context.getValue().entryRequest().permanent()).isSameAs(entering);

            entering.setChosenName("Shock");
            assertThat(support.begin(gameData, request(entering))).isFalse();
        }

        @Test
        @DisplayName("A card type is chosen before entry, after looking at an opponent's hand when the card says so")
        void cardTypeIsAskedBeforeEntry() {
            Permanent entering = new Permanent(creature(
                    new ChooseCardTypeOnEnterEffect(List.of(CardType.LAND), true)));

            assertThat(support.begin(gameData, request(entering))).isTrue();

            verify(cardRevealService).lookAtOpponentHand(gameData, controllerId);
            verify(playerInputService).beginCardTypeOnEnterChoice(eq(gameData), eq(controllerId),
                    eq(List.of(CardType.LAND)), any(BattlefieldEntryRequest.class));
        }

        @Test
        @DisplayName("A permanent that will have lost its abilities asks for no card name or card type")
        void lostAbilitiesAskForNothing() {
            Permanent entering = new Permanent(creature(new ChooseCardNameOnEnterEffect(),
                    new ChooseCardTypeOnEnterEffect(List.of()), new YouAndOpponentChooseCardNamesOnEnterEffect()));
            when(gameQueryService.hasLostPrintedAbilitiesAsEntering(gameData, controllerId, entering))
                    .thenReturn(true);

            assertThat(support.begin(gameData, request(entering))).isFalse();
            assertThat(entering.isEntryChoiceAnswered(ChooseCardNameOnEnterEffect.class)).isFalse();
        }

        @Test
        @DisplayName("A creature type an opponent chooses is still asked once the permanent is on the battlefield")
        void opponentsSubtypeChoiceIsNotAskedBeforeEntry() {
            Permanent entering = new Permanent(creature(new ChooseSubtypeOnEnterEffect(true),
                    GrantChosenSubtypeToOwnCreaturesEffect.toSelf()));

            assertThat(support.begin(gameData, request(entering))).isFalse();
            verify(playerInputService, never()).beginAsEntersSubtypeChoice(any(), any(), any(), any());
        }
    }

    @Nested
    @DisplayName("subtypeChoiceShapesEntryCounters: whether the creature type chosen can change the entry counters")
    class SubtypeChoiceShapesEntryCounters {

        @Test
        @DisplayName("An \"enters with a counter for each creature of the chosen type\" amount depends on it")
        void chosenTypeCountDependsOnIt() {
            Card banner = cardWithStatic(new ChooseSubtypeOnEnterEffect());
            banner.addStaticEffect(new EnterWithCountersEffect(CounterType.FELLOWSHIP, new PermanentCount(
                    new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                            new PermanentHasSourceChosenSubtypePredicate())), CountScope.CONTROLLER)));

            assertThat(PreEntryChoiceSupport.subtypeChoiceShapesEntryCounters(banner)).isTrue();
        }

        @Test
        @DisplayName("A creature that is the chosen type depends on it; a noncreature granting the type doesn't")
        void selfGrantDependsOnItOnlyForACreature() {
            Card creature = cardWithStatic(GrantChosenSubtypeToOwnCreaturesEffect.toSelf());
            creature.setType(CardType.CREATURE);
            Card enchantment = cardWithStatic(new GrantChosenSubtypeToOwnCreaturesEffect());
            enchantment.setType(CardType.ENCHANTMENT);

            assertThat(PreEntryChoiceSupport.subtypeChoiceShapesEntryCounters(creature)).isTrue();
            assertThat(PreEntryChoiceSupport.subtypeChoiceShapesEntryCounters(enchantment)).isFalse();
        }

        @Test
        @DisplayName("A creature-type choice nothing about its entry counters reads doesn't")
        void plainChoiceDoesNot() {
            assertThat(PreEntryChoiceSupport.subtypeChoiceShapesEntryCounters(
                    cardWithStatic(new ChooseSubtypeOnEnterEffect()))).isFalse();
        }
    }

    @Nested
    @DisplayName("begin: what a permanent entering attacking attacks")
    class AttackTarget {

        private final UUID controllerId = UUID.randomUUID();
        private final UUID opponentId = UUID.randomUUID();
        private final Permanent entering = new Permanent(cardWithStatic(new DrawCardEffect(1)));
        private final Permanent planeswalker = new Permanent(new Card());
        private GameQueryService gameQueryService;
        private PlayerInputService playerInputService;
        private GameData gameData;
        private PreEntryChoiceSupport support;

        @BeforeEach
        void setUp() {
            gameQueryService = mock(GameQueryService.class);
            playerInputService = mock(PlayerInputService.class);
            support = new PreEntryChoiceSupport(gameQueryService, playerInputService,
                    mock(PredicateEvaluationService.class), mock(AmountEvaluationService.class),
                    mock(DestructionSupport.class), mock(PermanentRemovalService.class),
                    mock(DepartureService.class), mock(PermanentCounterSupport.class), mock(GameLogService.class));
            BattlefieldPlacementService placement = mock(BattlefieldPlacementService.class);
            when(placement.resolveEnteringController(any(), eq(controllerId), any())).thenReturn(controllerId);
            ReflectionTestUtils.setField(support, "battlefieldPlacementService", placement);
            gameData = new GameData(UUID.randomUUID(), "test", controllerId, "Player");
            gameData.orderedPlayerIds.addAll(List.of(controllerId, opponentId));
            for (UUID playerId : gameData.orderedPlayerIds) {
                gameData.playerBattlefields.put(playerId, Collections.synchronizedList(new ArrayList<>()));
            }
            gameData.activePlayerId = controllerId;
            gameData.currentStep = TurnStep.DECLARE_ATTACKERS;
            entering.setFaceDown(2, 2, Set.of(CardType.CREATURE));
            entering.enterAttacking(true);
            when(gameQueryService.entersAsCreature(eq(gameData), eq(controllerId), any())).thenReturn(true);
            when(gameQueryService.isPlaneswalker(gameData, planeswalker)).thenReturn(true);
        }

        private boolean begin() {
            return support.begin(gameData, new BattlefieldEntryRequest(controllerId, entering, Set.of(), List.of(), 0,
                    false, List.of(), 0, null, null, null, null));
        }

        @Test
        @DisplayName("With a player and a planeswalker to attack, its controller is asked before it enters")
        void asksItsController() {
            gameData.playerBattlefields.get(opponentId).add(planeswalker);

            assertThat(begin()).isTrue();

            var context = forClass(PermanentChoiceContext.class);
            verify(playerInputService).beginRuleAnyTargetChoice(eq(gameData), eq(controllerId),
                    eq(List.of(planeswalker.getId())), eq(List.of(opponentId)), context.capture(), any(GameText.class));
            assertThat(((PermanentChoiceContext.EntryAttackTarget) context.getValue()).entryRequest().permanent())
                    .isSameAs(entering);
        }

        @Test
        @DisplayName("The only opponent is attacked without a question")
        void attacksTheOnlyChoice() {
            assertThat(begin()).isFalse();
            assertThat(entering.isAttacking()).isTrue();
            assertThat(entering.getAttackTarget()).isEqualTo(opponentId);
        }

        @Test
        @DisplayName("An effect that specifies a player leaves out the planeswalkers they control")
        void specifiedPlayerIsAttacked() {
            gameData.playerBattlefields.get(opponentId).add(planeswalker);
            entering.setEntryAttackSide(new AttackTargetRestriction.Side(opponentId, false));

            assertThat(begin()).isFalse();
            assertThat(entering.getAttackTarget()).isEqualTo(opponentId);
        }

        @Test
        @DisplayName("\"That player or a planeswalker they control\" offers the player and their planeswalker, but no battle")
        void specifiedPlayerOrPlaneswalkerOffersNoBattle() {
            Permanent battle = new Permanent(new Card());
            battle.setProtectorPlayerId(opponentId);
            gameData.playerBattlefields.get(opponentId).addAll(List.of(planeswalker, battle));
            when(gameQueryService.isBattle(gameData, battle)).thenReturn(true);
            entering.setEntryAttackSide(new AttackTargetRestriction.Side(opponentId, true));

            assertThat(begin()).isTrue();

            verify(playerInputService).beginRuleAnyTargetChoice(eq(gameData), eq(controllerId),
                    eq(List.of(planeswalker.getId())), eq(List.of(opponentId)), any(), any(GameText.class));
        }

        @Test
        @DisplayName("When the effect names no player to attack, it enters without attacking")
        void noSpecifiedPlayer() {
            entering.setEntryAttackSide(new AttackTargetRestriction.Side(null, true));

            assertDoesNotAttack();
        }

        @Test
        @DisplayName("When what the effect specified is gone, it enters without attacking")
        void specifiedTargetGone() {
            entering.setAttackTarget(planeswalker.getId());

            assertDoesNotAttack();
        }

        @Test
        @DisplayName("A permanent that isn't a creature enters without attacking")
        void noncreatureDoesNotAttack() {
            when(gameQueryService.entersAsCreature(eq(gameData), eq(controllerId), any())).thenReturn(false);

            assertDoesNotAttack();
        }

        @Test
        @DisplayName("A planeswalker that is a creature while it has loyalty counters attacks as it enters with them")
        void judgedWithTheLoyaltyItEntersWith() {
            Card card = new Card();
            card.setLoyalty(4);
            Permanent kaito = new Permanent(card);
            kaito.enterAttacking(true);
            when(gameQueryService.entersAsCreature(eq(gameData), eq(controllerId), any())).thenAnswer(call ->
                    call.<Permanent>getArgument(2).getCounterCount(CounterType.LOYALTY) == 4);

            support.begin(gameData, new BattlefieldEntryRequest(controllerId, kaito, Set.of(), List.of(), 0,
                    false, List.of(), 0, null, null, null, null));

            assertThat(kaito.getAttackTarget()).isEqualTo(opponentId);
            assertThat(kaito.getCounterCount(CounterType.LOYALTY)).isZero();
        }

        @Test
        @DisplayName("A creature entering under a player who isn't attacking enters without attacking")
        void nonattackingPlayersCreatureDoesNotAttack() {
            gameData.activePlayerId = opponentId;

            assertDoesNotAttack();
        }

        @Test
        @DisplayName("A creature entering outside combat enters without attacking")
        void outsideCombatDoesNotAttack() {
            gameData.currentStep = TurnStep.POSTCOMBAT_MAIN;

            assertDoesNotAttack();
        }

        private void assertDoesNotAttack() {
            assertThat(begin()).isFalse();
            assertThat(entering.isAttacking()).isFalse();
            assertThat(entering.getAttackTarget()).isNull();
        }
    }
}
