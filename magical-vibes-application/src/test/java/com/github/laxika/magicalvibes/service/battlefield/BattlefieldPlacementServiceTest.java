package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.effect.RevealSubtypeOrEntersTappedEffect;
import com.github.laxika.magicalvibes.model.effect.MayPayLifeOrEntersTappedEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.LifeHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;

import com.github.laxika.magicalvibes.model.effect.ExileUncastEnteringCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.testutil.TestCards;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.CreatureDeathsThisTurn;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.LandsEnteredBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanentCountAtMost;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.SpellXAtLeast;
import com.github.laxika.magicalvibes.model.condition.Raid;
import com.github.laxika.magicalvibes.model.effect.CantHaveCountersEffect;
import com.github.laxika.magicalvibes.model.rules.CounterHistory;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ControlledCreaturesEnterWithAdditionalCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ControlledPermanentEntryReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.ControlledPermanentsEnterWithAdditionalCountersByAmountEffect;
import com.github.laxika.magicalvibes.model.effect.CreaturesEnterAsCopyOfSourceEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.NoteControllerLifeTotalEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseRandomNumberOnEnterEffect;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import com.github.laxika.magicalvibes.service.effect.StaticEffectHandlerRegistry;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.enteredEarlierThisTurn;

@ExtendWith(MockitoExtension.class)
class BattlefieldPlacementServiceTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private PlayerInputService playerInputService;
    @Mock private PermanentCopierService permanentCopierService;
    @Mock private GraveyardTargetingService graveyardTargetingService;
    @Mock private ETBTokenTargetService etbTokenTargetService;
    @Mock private com.github.laxika.magicalvibes.service.graveyard.GraveyardService graveyardService;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private com.github.laxika.magicalvibes.service.effect.normalfx.BecomeDayAsEntersEffectHandler becomeDayAsEntersEffectHandler;
    @Mock private AsEntersDiscardSupport asEntersDiscardSupport;
    @Mock private PreEntryChoiceSupport preEntryChoiceSupport;
    @Mock private ResolvedPermanentSpellEntrySupport resolvedPermanentSpellEntrySupport;

    private BattlefieldPlacementService service;
    private GameData gd;
    private UUID player1Id;

    @BeforeEach
    void setUp() {
        org.mockito.Mockito.lenient().when(gameQueryService.asTextChanged(org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.<List<CardEffect>>any()))
                .thenAnswer(invocation -> invocation.getArgument(2));
        PredicateEvaluationService predicateEvaluationService = new PredicateEvaluationService(gameQueryService);
        ConditionEvaluationService conditionEvaluationService = new ConditionEvaluationService(
                gameQueryService, predicateEvaluationService);
        service = createPlacementService(gameQueryService, predicateEvaluationService, conditionEvaluationService);

        player1Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        lenient().when(gameQueryService.replaceCounters(any(), any(), any(), any(), anyInt()))
                .thenAnswer(invocation -> invocation.getArgument(4));
        lenient().when(gameQueryService.computeStaticBonus(any(), any()))
                .thenReturn(GameQueryService.StaticBonus.NONE);
        lenient().when(gameQueryService.withFreshQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
        lenient().when(gameQueryService.withQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
        lenient().when(gameQueryService.withEnteringPermanent(any(), any(), any(), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(3).get());
        lenient().when(gameQueryService.resolveGatherSpecimensController(any(), any()))
                .thenAnswer(invocation -> invocation.getArgument(1));
        lenient().when(gameQueryService.resolveTokenCreationController(any(), any(), anyBoolean()))
                .thenAnswer(invocation -> invocation.getArgument(1));
    }

    private BattlefieldPlacementService createPlacementService(
            GameQueryService queryService,
            PredicateEvaluationService predicateService,
            ConditionEvaluationService conditionService) {
        AmountEvaluationService amountService = new AmountEvaluationService(predicateService, queryService);
        var counterSupport = new com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport(
                queryService, predicateService, gameLogService, playerInputService);
        BattlefieldPlacementService placementService = new BattlefieldPlacementService(
                queryService, gameLogService, playerInputService, permanentCopierService,
                amountService, conditionService, predicateService,
                counterSupport, graveyardService, permanentRemovalService, becomeDayAsEntersEffectHandler);
        ReflectionTestUtils.setField(placementService, "asEntersDiscardSupport", asEntersDiscardSupport);
        ReflectionTestUtils.setField(placementService, "preEntryChoiceSupport", preEntryChoiceSupport);
        ReflectionTestUtils.setField(placementService, "resolvedPermanentSpellEntrySupport",
                resolvedPermanentSpellEntrySupport);
        return placementService;
    }

    private void putPermanentOntoBattlefield(
            BattlefieldPlacementService target, GameData gameData, UUID controllerId, Permanent permanent) {
        target.place(gameData, new BattlefieldEntryRequest(controllerId, permanent,
                target.snapshotEnterTappedTypes(gameData), List.of(), 0, false, List.of()));
    }

    private void putPermanentOntoBattlefield(
            BattlefieldPlacementService target, GameData gameData, UUID controllerId, Permanent permanent,
            int xValue, boolean kicked) {
        target.place(gameData, new BattlefieldEntryRequest(controllerId, permanent,
                target.snapshotEnterTappedTypes(gameData), List.of(), xValue, kicked, List.of()));
    }

    private void putPermanentOntoBattlefield(
            BattlefieldPlacementService target, GameData gameData, UUID controllerId, Permanent permanent,
            Set<CardType> enterTappedTypes, List<Permanent> simultaneouslyEntered) {
        target.place(gameData, new BattlefieldEntryRequest(controllerId, permanent,
                enterTappedTypes, simultaneouslyEntered, 0, false, List.of()));
    }

    @Nested
    @DisplayName("A resolving permanent spell's cast context")
    class SpellCastContext {

        private Permanent enteringSpellPermanent() {
            Card creature = new Card();
            creature.setName("Resolving creature");
            creature.setType(CardType.CREATURE);
            creature.setOwnerId(player1Id);
            return new Permanent(creature);
        }

        private BattlefieldEntryRequest spellRequest(Permanent permanent, StackEntry spell) {
            return new BattlefieldEntryRequest(player1Id, permanent, service.snapshotEnterTappedTypes(gd),
                    List.of(), 0, false, List.of(), 0, null, null, null, spell);
        }

        @Test
        @DisplayName("Is handed to the permanent as it enters")
        void handedToThePermanentAsItEnters() {
            Permanent permanent = enteringSpellPermanent();
            StackEntry spell = new StackEntry(StackEntryType.CREATURE_SPELL, permanent.getCard(), player1Id,
                    permanent.getCard().getName(), List.of());

            service.place(gd, spellRequest(permanent, spell));

            assertThat(gd.playerBattlefields.get(player1Id)).containsExactly(permanent);
            verify(resolvedPermanentSpellEntrySupport).applyCastContext(gd, player1Id, permanent, spell);
        }

        @Test
        @DisplayName("Waits while the entry is paused for a choice made before it enters")
        void waitsWhileTheEntryIsPaused() {
            Permanent permanent = enteringSpellPermanent();
            StackEntry spell = new StackEntry(StackEntryType.CREATURE_SPELL, permanent.getCard(), player1Id,
                    permanent.getCard().getName(), List.of());
            BattlefieldEntryRequest request = spellRequest(permanent, spell);
            when(preEntryChoiceSupport.begin(gd, request)).thenReturn(true);

            service.place(gd, request);

            assertThat(gd.playerBattlefields.get(player1Id)).isEmpty();
            verify(resolvedPermanentSpellEntrySupport, never()).applyCastContext(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Is not asked for an entry that no spell made")
        void notAskedWithoutASpell() {
            putPermanentOntoBattlefield(service, gd, player1Id, enteringSpellPermanent());

            verify(resolvedPermanentSpellEntrySupport, never()).applyCastContext(any(), any(), any(), any());
        }
    }

    @Test
    @DisplayName("A permanent entering the battlefield forgets the card it had imprinted before")
    void enteringPermanentForgetsItsPreviousImprint() {
        Card artifact = new Card();
        artifact.setName("Returning imprint artifact");
        artifact.setType(CardType.ARTIFACT);
        Card oldImprint = new Card();
        oldImprint.setName("Old imprint");
        gd.setImprintedCard(artifact, oldImprint);

        putPermanentOntoBattlefield(service, gd, player1Id, new Permanent(artifact));

        assertThat(gd.getImprintedCard(artifact)).isNull();
    }

    @Test
    @DisplayName("A card barred from entering from exile stays in exile")
    void cardBarredFromEnteringFromExileStaysInExile() {
        Card artifact = new Card();
        artifact.setName("Exiled artifact");
        artifact.setType(CardType.ARTIFACT);
        artifact.setOwnerId(player1Id);
        Permanent entering = new Permanent(artifact);
        entering.setEnteredFromExile(true);
        when(gameQueryService.isCardBlockedFromEnteringFromZone(gd, artifact,
                com.github.laxika.magicalvibes.model.Zone.EXILE)).thenReturn(true);

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(gd.playerBattlefields.get(player1Id)).isEmpty();
        assertThat(gd.findExiledCard(artifact.getId())).isNotNull();
    }

    @Test
    @DisplayName("An uncast creature exiled instead of entering is asked none of its pre-entry choices")
    void uncastCreatureExiledInsteadOfEnteringSkipsPreEntryChoices() {
        Card priest = new Card();
        priest.setName("Exiling watcher");
        priest.setType(CardType.CREATURE);
        priest.addStaticEffect(new ExileUncastEnteringCreaturesEffect(true));
        gd.playerBattlefields.get(player1Id).add(new Permanent(priest));
        Card creature = new Card();
        creature.setName("Uncast devourer");
        creature.setType(CardType.CREATURE);
        creature.setOwnerId(player1Id);
        Permanent entering = new Permanent(creature);
        when(gameQueryService.isCreature(eq(gd), eq(entering), eq(player1Id))).thenReturn(true);

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        verify(preEntryChoiceSupport, never()).begin(any(), any());
        assertThat(gd.playerBattlefields.get(player1Id)).doesNotContain(entering);
        assertThat(gd.findExiledCard(creature.getId())).isNotNull();
    }

    @Test
    @DisplayName("Remembers the only opponent as the chosen player as the permanent enters")
    void remembersTheOpponentAsThePermanentEnters() {
        UUID opponentId = UUID.randomUUID();
        gd.playerIds.add(player1Id);
        gd.playerIds.add(opponentId);
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(opponentId);
        Card card = new Card();
        card.setName("Opponent choice");
        card.addStaticEffect(com.github.laxika.magicalvibes.model.effect.ChoosePlayerOnEnterEffect.opponent());
        Permanent entering = new Permanent(card);

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(entering.getRememberedTargetPlayerId()).isEqualTo(opponentId);
        assertThat(entering.getChosenPlayerIds()).containsExactly(opponentId);
        assertThat(entering.getAsEntersPlayerChooserId()).isEqualTo(player1Id);
        assertThat(gd.stack).isEmpty();
    }

    private Permanent creatureOwnedBy(UUID ownerId, Zone enteredFrom) {
        Card card = new Card();
        card.setName("Creature");
        card.setType(CardType.CREATURE);
        card.setOwnerId(ownerId);
        return new Permanent(card, enteredFrom);
    }

    @Test
    @DisplayName("A permanent entering under a player who doesn't own it stays theirs and remembers its owner")
    void entryUnderANonOwnerIsRecorded() {
        UUID ownerId = UUID.randomUUID();
        Permanent entering = creatureOwnedBy(ownerId, Zone.LIBRARY);

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(gd.stolenCreatures).containsEntry(entering.getId(), ownerId);
        assertThat(gd.deriveControllerOf(entering.getId())).isEqualTo(player1Id);
    }

    @Test
    @DisplayName("A permanent entering under its owner has no control effect to record")
    void entryUnderTheOwnerRecordsNothing() {
        Permanent entering = creatureOwnedBy(player1Id, Zone.LIBRARY);

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(gd.stolenCreatures).isEmpty();
        assertThat(gd.floatingEffects).isEmpty();
    }

    @Test
    @DisplayName("A permanent put from a graveyard records its owner's graveyard; one from elsewhere records none")
    void entryFromAGraveyardRecordsWhoseItWas() {
        UUID ownerId = UUID.randomUUID();
        Permanent fromGraveyard = creatureOwnedBy(ownerId, Zone.GRAVEYARD);
        Permanent fromLibrary = creatureOwnedBy(ownerId, Zone.LIBRARY);

        putPermanentOntoBattlefield(service, gd, player1Id, fromGraveyard);
        putPermanentOntoBattlefield(service, gd, player1Id, fromLibrary);

        assertThat(fromGraveyard.getEnteredFromGraveyardOwnerId()).isEqualTo(ownerId);
        assertThat(fromLibrary.getEnteredFromGraveyardOwnerId()).isNull();
    }

    @Test
    @DisplayName("Notes the controller's life total as the permanent enters")
    void notesControllerLifeTotalAsPermanentEnters() {
        service.setNoteControllerLifeTotalEffectHandler(
                new com.github.laxika.magicalvibes.service.effect.normalfx.NoteControllerLifeTotalEffectHandler());
        gd.playerLifeTotals.put(player1Id, 17);

        Card card = new Card();
        card.setName("Life Note");
        card.setType(CardType.ENCHANTMENT);
        card.addStaticEffect(new NoteControllerLifeTotalEffect());
        Permanent entering = new Permanent(card);

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(entering.getChosenNumber()).isEqualTo(17);
    }

    @Test
    @DisplayName("Chooses a random number when the permanent enters")
    void choosesRandomNumberWhenPermanentEnters() {
        Card card = new Card();
        card.setName("Random Number Permanent");
        card.addStaticEffect(new ChooseRandomNumberOnEnterEffect(2, 4));
        Permanent entering = new Permanent(card);

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(entering.getChosenNumber()).isBetween(2, 4);
    }

    @Test
    @DisplayName("Enters tapped when controller does not control a matching permanent")
    void entersTappedWhenPredicateNotSatisfied() {
        var predicate = new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.SWAMP, CardSubtype.MOUNTAIN));
        Card land = new Card();
        land.setName("Dragonskull Summit");
        land.setType(CardType.LAND);
        land.addStaticEffect(new ConditionalReplacementEffect(
                new ControlsPermanentCountAtMost(0, predicate), new EntersTappedEffect()));
        Permanent entering = new Permanent(land);

        // Empty battlefield — controls zero matching permanents, so it enters tapped.
        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(entering.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Enters untapped when controller controls a matching permanent")
    void entersUntappedWhenPredicateSatisfied() {
        var predicate = new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.SWAMP, CardSubtype.MOUNTAIN));
        Card land = new Card();
        land.setName("Dragonskull Summit");
        land.setType(CardType.LAND);
        land.addStaticEffect(new ConditionalReplacementEffect(
                new ControlsPermanentCountAtMost(0, predicate), new EntersTappedEffect()));
        Permanent entering = new Permanent(land);

        // Controller already controls a matching Swamp, so the land enters untapped.
        Card swamp = new Card();
        swamp.setName("Swamp");
        swamp.setType(CardType.LAND);
        swamp.setSubtypes(List.of(CardSubtype.SWAMP));
        gd.playerBattlefields.get(player1Id).add(new Permanent(swamp));
        when(gameQueryService.hasEffectiveSubtype(eq(gd), any(Permanent.class), any(CardSubtype.class)))
                .thenAnswer(invocation -> invocation.<Permanent>getArgument(1).getCard().getSubtypes()
                        .contains(invocation.<CardSubtype>getArgument(2)));

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(entering.isTapped()).isFalse();
    }

    // ===== "Enters with … counters" replacement effects (CR 614.1c / 614.12) =====

    private Permanent enteringWithEffect(com.github.laxika.magicalvibes.model.effect.CardEffect effect) {
        Card card = new Card();
        card.setName("Entering Permanent");
        card.setType(CardType.ARTIFACT);
        card.addStaticEffect(effect);
        return new Permanent(card);
    }

    @Test
    @DisplayName("Enters with a fixed number of counters")
    void entersWithFixedCounters() {
        Permanent entering = enteringWithEffect(
                new EnterWithCountersEffect(CounterType.CHARGE, new Fixed(3)));

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(entering.getCounterCount(CounterType.CHARGE)).isEqualTo(3);
    }

    @Test
    @DisplayName("A permanent entering with counters is one its controller put counters on this turn")
    void enteringWithCountersRecordsTheControllerPuttingThem() {
        Permanent entering = enteringWithEffect(
                new EnterWithCountersEffect(CounterType.CHARGE, new Fixed(3)));

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(CounterHistory.putCountersOn(gd.turnHistory(), player1Id, entering.getId())).isTrue();
        assertThat(CounterHistory.putCountersOnCreature(gd.turnHistory(), player1Id)).isFalse();
    }

    @Test
    @DisplayName("A permanent entering without counters is not one anyone put counters on")
    void enteringWithoutCountersRecordsNoPlacement() {
        Permanent entering = enteringWithEffect(
                new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new XValue()));

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(CounterHistory.putCountersOn(gd.turnHistory(), player1Id, entering.getId())).isFalse();
    }

    @Test
    @DisplayName("An enters-with-counters behind an as-enters \"you may ... If you do\" adds no counters by itself")
    void entersWithCountersBehindAsEntersPaymentAddsNothingByItself() {
        Permanent entering = enteringWithEffect(UnlessPaysEffect.youMayPay(
                ReturnPermanentToHandCost.youControl(new PermanentTruePredicate(), "permanent you control"),
                new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(1))));

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(entering.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Enters with X counters read from the spell's cast context")
    void entersWithXCounters() {
        Permanent entering = enteringWithEffect(
                new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new XValue()));

        putPermanentOntoBattlefield(service, gd, player1Id, entering, 4, false);

        assertThat(entering.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Enters with 0 counters when not cast (X defaults to 0)")
    void entersWithZeroCountersWhenNotCast() {
        Permanent entering = enteringWithEffect(
                new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new XValue()));

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(entering.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Kicked conditional applies counters only when the spell was kicked")
    void kickedConditionalCounters() {
        Permanent kicked = enteringWithEffect(new ConditionalEffect(new Kicked(),
                new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(2))));
        Permanent notKicked = enteringWithEffect(new ConditionalEffect(new Kicked(),
                new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(2))));

        putPermanentOntoBattlefield(service, gd, player1Id, kicked, 0, true);
        putPermanentOntoBattlefield(service, gd, player1Id, notKicked, 0, false);

        assertThat(kicked.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(notKicked.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Raid conditional applies counters only when the controller attacked this turn")
    void raidConditionalCounters() {
        Permanent entering = enteringWithEffect(new ConditionalEffect(new Raid(),
                new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(1))));
        putPermanentOntoBattlefield(service, gd, player1Id, entering);
        assertThat(entering.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        CombatHistoryFixtures.attacked(gd, player1Id);
        Permanent enteringAfterRaid = enteringWithEffect(new ConditionalEffect(new Raid(),
                new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(1))));
        putPermanentOntoBattlefield(service, gd, player1Id, enteringAfterRaid);
        assertThat(enteringAfterRaid.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Enters with a counter for each creature that died this turn (all players)")
    void entersWithCreatureDeathCounters() {
        UUID player2Id = UUID.randomUUID();
        TurnHistoryFixtures.creaturesDied(gd, player1Id, 2);
        TurnHistoryFixtures.creaturesDied(gd, player2Id, 1);
        gd.orderedPlayerIds.add(player2Id);
        Permanent entering = enteringWithEffect(new EnterWithCountersEffect(
                CounterType.PLUS_ONE_PLUS_ONE, new CreatureDeathsThisTurn(CountScope.ANY_PLAYER)));

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(entering.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("CantHaveCountersEffect prevents enters-with counters")
    void cantHaveCountersPreventsEntersWithCounters() {
        Permanent entering = enteringWithEffect(
                new EnterWithCountersEffect(CounterType.CHARGE, new Fixed(3)));
        TestCards.mutableCard(entering).addStaticEffect(new CantHaveCountersEffect());
        when(gameQueryService.cantHaveCountersForController(gd, entering, player1Id)).thenReturn(true);

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(entering.getCounterCount(CounterType.CHARGE)).isZero();
    }

    @Test
    @DisplayName("Counters from several sources are put on an entering permanent as one replaced event")
    void countersFromSeveralSourcesAreOneReplacedEvent() {
        Permanent entering = enteringWithEffect(
                new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(2)));
        StackEntry spell = new StackEntry(StackEntryType.ARTIFACT_SPELL, entering.getCard(), player1Id,
                "Entering Permanent", List.of());
        spell.grantEntryCounters(CounterType.PLUS_ONE_PLUS_ONE, 1);
        when(gameQueryService.replaceCounters(gd, entering, player1Id, CounterType.PLUS_ONE_PLUS_ONE, 3))
                .thenReturn(4);

        service.place(gd, new BattlefieldEntryRequest(player1Id, entering, service.snapshotEnterTappedTypes(gd),
                List.of(), 0, false, List.of(), 0, null, null, null, spell));

        assertThat(entering.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Counters an entering permanent was instructed to enter with join its other entry counters as one replaced event")
    void instructedCountersJoinTheEntryEvent() {
        Permanent entering = enteringWithEffect(
                new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(2)));
        entering.enterWithCounters(CounterType.PLUS_ONE_PLUS_ONE, 1);
        when(gameQueryService.replaceCounters(gd, entering, player1Id, CounterType.PLUS_ONE_PLUS_ONE, 3))
                .thenReturn(4);

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(entering.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(entering.takeInstructedEntryCounters()).isEmpty();
    }

    @Test
    @DisplayName("A planeswalker enters with loyalty counters equal to its printed loyalty")
    void planeswalkerEntersWithPrintedLoyalty() {
        Permanent entering = enteringPlaneswalker(4);

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(entering.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @DisplayName("An instructed starting loyalty replaces the planeswalker's printed loyalty")
    void instructedStartingLoyaltyReplacesPrintedLoyalty() {
        Permanent entering = enteringPlaneswalker(4);
        entering.enterWithCounters(CounterType.LOYALTY, 6);

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(entering.getCounterCount(CounterType.LOYALTY)).isEqualTo(6);
    }

    private Permanent enteringPlaneswalker(int loyalty) {
        Card card = new Card();
        card.setName("Entering Planeswalker");
        card.setType(CardType.PLANESWALKER);
        card.setLoyalty(loyalty);
        return new Permanent(card);
    }

    @Test
    @DisplayName("Dynamic battlefield entry counters use the number of lands entered this turn")
    void dynamicBattlefieldEntryCountersUseLandsEnteredThisTurn() {
        Card sourceCard = new Card();
        sourceCard.setName("Dynamic Counter Source");
        sourceCard.setType(CardType.ENCHANTMENT);
        var byAmount = new ControlledPermanentsEnterWithAdditionalCountersByAmountEffect(
                new PermanentIsCreaturePredicate(), new LandsEnteredBattlefieldThisTurn());
        sourceCard.addStaticEffect(byAmount);
        Permanent source = new Permanent(sourceCard);
        gd.playerBattlefields.get(player1Id).add(source);
        when(gameQueryService.activeStaticEffects(eq(gd), eq(player1Id), any()))
                .thenAnswer(invocation -> invocation.getArgument(2) == ControlledPermanentEntryReplacementEffect.class
                        ? List.of(new GameQueryService.ActiveStaticEffect<ControlledPermanentEntryReplacementEffect>(
                                byAmount, source, player1Id))
                        : List.of());
        when(gameQueryService.activeStaticEffects(eq(gd), any())).thenReturn(List.of());

        Card landOne = new Card();
        landOne.setType(CardType.LAND);
        Card landTwo = new Card();
        landTwo.setType(CardType.LAND);
        enteredEarlierThisTurn(gd, player1Id,
                new ArrayList<>(List.of(landOne, landTwo)));

        Card enteringCard = new Card();
        enteringCard.setName("Entering Creature");
        enteringCard.setType(CardType.CREATURE);
        Permanent entering = new Permanent(enteringCard);
        when(gameQueryService.isCreature(gd, entering)).thenReturn(true);
        when(gameQueryService.isCreature(gd, entering, player1Id)).thenReturn(true);

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(entering.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    /**
     * Tests for {@link BattlefieldPlacementService#permanentWouldHaveSubtype} — the CR 614.12
     * replacement-effect lookahead that determines what subtypes a permanent would have
     * on the battlefield before it actually enters.
     *
     * <p>Builds its own service graph around a real {@link StaticEffectHandlerRegistry} with
     * manually registered handlers, rather than the mocked {@link GameQueryService} the outer
     * class uses — the lookahead's whole job is to run the real static-bonus computation.
     */
    @Nested
    @DisplayName("permanentWouldHaveSubtype — CR 614.12 lookahead")
    class PermanentWouldHaveSubtype {

        private StaticEffectHandlerRegistry realRegistry;
        private BattlefieldPlacementService lookaheadService;
        private GameData lookaheadGameData;
        private UUID playerId;
        private UUID opponentId;

        @BeforeEach
        void setUp() {
            realRegistry = new StaticEffectHandlerRegistry();
            realRegistry.register(GrantSubtypeEffect.class, (context, effect, accumulator) -> {
                var grant = (GrantSubtypeEffect) effect;
                boolean matches = grant.subject() instanceof PermanentSubject.ControlledBy set
                        && switch (set.players()) {
                            case PlayerSubject.You ignored -> context.targetOnSameBattlefield();
                            case PlayerSubject.Each each -> each.relation() == PlayerSubject.Relation.ALL
                                    || !context.targetOnSameBattlefield();
                            default -> false;
                        };
                if (matches) {
                    accumulator.addGrantedSubtype(grant.subtype());
                }
            });
            realRegistry.register(GrantKeywordEffect.class, (context, effect, accumulator) -> {
                var grant = (GrantKeywordEffect) effect;
                boolean matches = grant.subject() instanceof PermanentSubject.ControlledBy set
                        && switch (set.players()) {
                            case PlayerSubject.You ignored -> context.targetOnSameBattlefield();
                            case PlayerSubject.Each each -> each.relation() == PlayerSubject.Relation.ALL;
                            default -> false;
                        };
                if (matches) {
                    accumulator.addKeywords(grant.keywords());
                }
            });

            GameQueryService lookaheadGqs = new GameQueryService(realRegistry);
            PredicateEvaluationService lookaheadEvaluator = new PredicateEvaluationService(lookaheadGqs);
            ReflectionTestUtils.setField(lookaheadGqs, "predicateEvaluationService", lookaheadEvaluator);
            LayerSystemService lookaheadLayerSystem = new LayerSystemService();
            ReflectionTestUtils.setField(lookaheadLayerSystem, "predicateEvaluationService", lookaheadEvaluator);
            ReflectionTestUtils.setField(lookaheadLayerSystem, "staticEffectRegistry", realRegistry);
            ReflectionTestUtils.setField(lookaheadLayerSystem, "gameQueryService", lookaheadGqs);
            ReflectionTestUtils.setField(lookaheadGqs, "layerSystemService", lookaheadLayerSystem);
            SubjectResolutionService lookaheadSubjects =
                    new SubjectResolutionService(lookaheadGqs, lookaheadEvaluator, null);
            ReflectionTestUtils.setField(lookaheadLayerSystem, "subjectResolutionService", lookaheadSubjects);
            ReflectionTestUtils.setField(lookaheadGqs, "subjectResolutionService", lookaheadSubjects);

            ConditionEvaluationService lookaheadConditions =
                    new ConditionEvaluationService(lookaheadGqs, lookaheadEvaluator);
            ReflectionTestUtils.setField(lookaheadGqs, "conditionEvaluationService", lookaheadConditions);
            lookaheadService = createPlacementService(lookaheadGqs, lookaheadEvaluator, lookaheadConditions);

            playerId = UUID.randomUUID();
            opponentId = UUID.randomUUID();
            lookaheadGameData = new GameData(UUID.randomUUID(), "test", playerId, "TestPlayer");
            lookaheadGameData.orderedPlayerIds.add(playerId);
            lookaheadGameData.orderedPlayerIds.add(opponentId);
            lookaheadGameData.playerBattlefields.put(playerId, Collections.synchronizedList(new ArrayList<>()));
            lookaheadGameData.playerBattlefields.put(opponentId, Collections.synchronizedList(new ArrayList<>()));
        }

        private Card createCreatureCard(String name, List<CardSubtype> subtypes) {
            Card card = new Card();
            card.setName(name);
            card.setType(CardType.CREATURE);
            card.setSubtypes(subtypes);
            return card;
        }

        private Card createCreatureCardWithKeywords(String name, List<CardSubtype> subtypes, Keyword... keywords) {
            Card card = createCreatureCard(name, subtypes);
            card.setKeywords(java.util.EnumSet.copyOf(java.util.Set.of(keywords)));
            return card;
        }

        @Test
        @DisplayName("Returns true when permanent has the subtype naturally")
        void naturalSubtype() {
            Permanent entering = new Permanent(createCreatureCard("Elite Vanguard", List.of(CardSubtype.HUMAN, CardSubtype.SOLDIER)));

            assertThat(lookaheadService.permanentWouldHaveSubtype(
                    lookaheadGameData, entering, playerId, List.of(), CardSubtype.HUMAN)).isTrue();
        }

        @Test
        @DisplayName("Returns false when permanent does not have the subtype and no effects grant it")
        void noMatchingSubtype() {
            Permanent entering = new Permanent(createCreatureCard("Grizzly Bears", List.of(CardSubtype.BEAR)));

            assertThat(lookaheadService.permanentWouldHaveSubtype(
                    lookaheadGameData, entering, playerId, List.of(), CardSubtype.HUMAN)).isFalse();
        }

        @Test
        @DisplayName("Returns true when permanent has Changeling keyword (all creature subtypes)")
        void changelingHasAllCreatureSubtypes() {
            Permanent entering = new Permanent(
                    createCreatureCardWithKeywords("Changeling Outcast", List.of(CardSubtype.SHAPESHIFTER), Keyword.CHANGELING));

            assertThat(lookaheadService.permanentWouldHaveSubtype(
                    lookaheadGameData, entering, playerId, List.of(), CardSubtype.HUMAN)).isTrue();
            assertThat(lookaheadService.permanentWouldHaveSubtype(
                    lookaheadGameData, entering, playerId, List.of(), CardSubtype.GOBLIN)).isTrue();
        }

        @Test
        @DisplayName("Changeling does not match non-creature subtypes (e.g., Equipment, Aura)")
        void changelingDoesNotMatchNonCreatureSubtypes() {
            Permanent entering = new Permanent(
                    createCreatureCardWithKeywords("Changeling Outcast", List.of(CardSubtype.SHAPESHIFTER), Keyword.CHANGELING));

            assertThat(lookaheadService.permanentWouldHaveSubtype(
                    lookaheadGameData, entering, playerId, List.of(), CardSubtype.EQUIPMENT)).isFalse();
        }

        @Test
        @DisplayName("Returns true when a battlefield permanent grants the subtype to own creatures")
        void subtypeGrantedByBattlefieldPermanent() {
            Card xenograftCard = new Card();
            xenograftCard.setName("Xenograft");
            xenograftCard.setType(CardType.ENCHANTMENT);
            xenograftCard.addStaticEffect(new GrantSubtypeEffect(CardSubtype.HUMAN, Subjects.otherCreaturesYouControl()));
            Permanent xenograft = new Permanent(xenograftCard);
            lookaheadGameData.playerBattlefields.get(playerId).add(xenograft);

            Permanent entering = new Permanent(createCreatureCard("Grizzly Bears", List.of(CardSubtype.BEAR)));

            assertThat(lookaheadService.permanentWouldHaveSubtype(
                    lookaheadGameData, entering, playerId, List.of(), CardSubtype.HUMAN)).isTrue();
        }

        @Test
        @DisplayName("Subtype lookahead does not mutate the battlefield iteration for additional counters")
        void additionalCounterSubtypeLookaheadDoesNotMutateBattlefieldIteration() {
            Card counterSourceCard = new Card();
            counterSourceCard.setName("Counter Source");
            counterSourceCard.setType(CardType.CREATURE);
            counterSourceCard.addStaticEffect(new ControlledCreaturesEnterWithAdditionalCountersEffect(CardSubtype.WIZARD, 1));
            Permanent counterSource = new Permanent(counterSourceCard);
            lookaheadGameData.playerBattlefields.get(playerId).add(counterSource);

            Card subtypeSourceCard = new Card();
            subtypeSourceCard.setName("Subtype Source");
            subtypeSourceCard.setType(CardType.ENCHANTMENT);
            subtypeSourceCard.addStaticEffect(new GrantSubtypeEffect(CardSubtype.WIZARD, Subjects.otherCreaturesYouControl()));
            Permanent subtypeSource = new Permanent(subtypeSourceCard);
            lookaheadGameData.playerBattlefields.get(playerId).add(subtypeSource);

            Permanent entering = new Permanent(createCreatureCard("Grizzly Bears", List.of(CardSubtype.BEAR)));

            putPermanentOntoBattlefield(lookaheadService, lookaheadGameData, playerId, entering);

            assertThat(entering.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isOne();
            assertThat(lookaheadGameData.playerBattlefields.get(playerId)).containsExactly(
                    counterSource, subtypeSource, entering);
        }

        @Test
        @DisplayName("Chosen-subtype additional-counter source applies only to the type its source chose")
        void chosenSubtypeAdditionalCounterSourceUsesSourceChoice() {
            Card counterSourceCard = new Card();
            counterSourceCard.setName("Chosen Counter Source");
            counterSourceCard.setType(CardType.CREATURE);
            counterSourceCard.addStaticEffect(ControlledCreaturesEnterWithAdditionalCountersEffect.ofChosenSubtype(1));
            Permanent counterSource = new Permanent(counterSourceCard);
            counterSource.setChosenSubtype(CardSubtype.BEAR);
            lookaheadGameData.playerBattlefields.get(playerId).add(counterSource);

            Permanent bear = new Permanent(createCreatureCard("Grizzly Bears", List.of(CardSubtype.BEAR)));
            putPermanentOntoBattlefield(lookaheadService, lookaheadGameData, playerId, bear);
            assertThat(bear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isOne();

            Permanent goblin = new Permanent(createCreatureCard("Goblin Piker", List.of(CardSubtype.GOBLIN)));
            putPermanentOntoBattlefield(lookaheadService, lookaheadGameData, playerId, goblin);
            assertThat(goblin.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        }

        @Test
        @DisplayName("Chosen-subtype additional-counter source grants nothing before a type is chosen")
        void chosenSubtypeAdditionalCounterSourceInertWithoutChoice() {
            Card counterSourceCard = new Card();
            counterSourceCard.setName("Chosen Counter Source");
            counterSourceCard.setType(CardType.CREATURE);
            counterSourceCard.addStaticEffect(ControlledCreaturesEnterWithAdditionalCountersEffect.ofChosenSubtype(1));
            lookaheadGameData.playerBattlefields.get(playerId).add(new Permanent(counterSourceCard));

            Permanent bear = new Permanent(createCreatureCard("Grizzly Bears", List.of(CardSubtype.BEAR)));
            putPermanentOntoBattlefield(lookaheadService, lookaheadGameData, playerId, bear);

            assertThat(bear.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        }

        @Test
        @DisplayName("Multiple additional-counter sources matching a looked-ahead subtype all apply")
        void multipleAdditionalCounterSourcesStack() {
            Card firstSourceCard = new Card();
            firstSourceCard.setName("First Counter Source");
            firstSourceCard.setType(CardType.CREATURE);
            firstSourceCard.addStaticEffect(new ControlledCreaturesEnterWithAdditionalCountersEffect(CardSubtype.WIZARD, 1));
            lookaheadGameData.playerBattlefields.get(playerId).add(new Permanent(firstSourceCard));

            Card secondSourceCard = new Card();
            secondSourceCard.setName("Second Counter Source");
            secondSourceCard.setType(CardType.CREATURE);
            secondSourceCard.addStaticEffect(new ControlledCreaturesEnterWithAdditionalCountersEffect(CardSubtype.WIZARD, 2));
            lookaheadGameData.playerBattlefields.get(playerId).add(new Permanent(secondSourceCard));

            Card subtypeSourceCard = new Card();
            subtypeSourceCard.setName("Subtype Source");
            subtypeSourceCard.setType(CardType.ENCHANTMENT);
            subtypeSourceCard.addStaticEffect(new GrantSubtypeEffect(CardSubtype.WIZARD, Subjects.otherCreaturesYouControl()));
            lookaheadGameData.playerBattlefields.get(playerId).add(new Permanent(subtypeSourceCard));

            Permanent entering = new Permanent(createCreatureCard("Grizzly Bears", List.of(CardSubtype.BEAR)));

            putPermanentOntoBattlefield(lookaheadService, lookaheadGameData, playerId, entering);

            assertThat(entering.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        }

        @Test
        @DisplayName("Opponent's subtype-granting effect with OWN_CREATURES scope does not affect your creatures")
        void opponentOwnCreaturesScopeDoesNotAffect() {
            Card xenograftCard = new Card();
            xenograftCard.setName("Xenograft");
            xenograftCard.setType(CardType.ENCHANTMENT);
            xenograftCard.addStaticEffect(new GrantSubtypeEffect(CardSubtype.HUMAN, Subjects.otherCreaturesYouControl()));
            Permanent xenograft = new Permanent(xenograftCard);
            lookaheadGameData.playerBattlefields.get(opponentId).add(xenograft);

            Permanent entering = new Permanent(createCreatureCard("Grizzly Bears", List.of(CardSubtype.BEAR)));

            assertThat(lookaheadService.permanentWouldHaveSubtype(
                    lookaheadGameData, entering, playerId, List.of(), CardSubtype.HUMAN)).isFalse();
        }

        @Test
        @DisplayName("ALL_CREATURES scope grants subtype regardless of controller")
        void allCreaturesScopeAffectsEveryone() {
            Card conspiracyCard = new Card();
            conspiracyCard.setName("Conspiracy");
            conspiracyCard.setType(CardType.ENCHANTMENT);
            conspiracyCard.addStaticEffect(new GrantSubtypeEffect(CardSubtype.HUMAN, Subjects.otherCreatures()));
            Permanent conspiracy = new Permanent(conspiracyCard);
            lookaheadGameData.playerBattlefields.get(opponentId).add(conspiracy);

            Permanent entering = new Permanent(createCreatureCard("Grizzly Bears", List.of(CardSubtype.BEAR)));

            assertThat(lookaheadService.permanentWouldHaveSubtype(
                    lookaheadGameData, entering, playerId, List.of(), CardSubtype.HUMAN)).isTrue();
        }

        @Test
        @DisplayName("Returns true when a battlefield permanent grants Changeling to own creatures")
        void changelingGrantedByStaticEffect() {
            Card maskCard = new Card();
            maskCard.setName("Maskwood Nexus");
            maskCard.setType(CardType.ARTIFACT);
            maskCard.addStaticEffect(new GrantKeywordEffect(Keyword.CHANGELING, Subjects.otherCreaturesYouControl()));
            Permanent mask = new Permanent(maskCard);
            lookaheadGameData.playerBattlefields.get(playerId).add(mask);

            Permanent entering = new Permanent(createCreatureCard("Grizzly Bears", List.of(CardSubtype.BEAR)));

            assertThat(lookaheadService.permanentWouldHaveSubtype(
                    lookaheadGameData, entering, playerId, List.of(), CardSubtype.HUMAN)).isTrue();
            assertThat(lookaheadService.permanentWouldHaveSubtype(
                    lookaheadGameData, entering, playerId, List.of(), CardSubtype.GOBLIN)).isTrue();
        }

        @Test
        @DisplayName("Simultaneously-entered permanent with subtype grant is excluded from lookahead")
        void simultaneouslyEnteredExcludedFromLookahead() {
            Card xenograftCard = new Card();
            xenograftCard.setName("Xenograft");
            xenograftCard.setType(CardType.ENCHANTMENT);
            xenograftCard.addStaticEffect(new GrantSubtypeEffect(CardSubtype.HUMAN, Subjects.otherCreaturesYouControl()));
            Permanent xenograft = new Permanent(xenograftCard);
            lookaheadGameData.playerBattlefields.get(playerId).add(xenograft);

            Permanent entering = new Permanent(createCreatureCard("Grizzly Bears", List.of(CardSubtype.BEAR)));

            assertThat(lookaheadService.permanentWouldHaveSubtype(
                    lookaheadGameData, entering, playerId, List.of(xenograft), CardSubtype.HUMAN)).isFalse();
        }

        @Test
        @DisplayName("Pre-existing battlefield permanent IS visible even when other simultaneous entries are excluded")
        void preExistingPermanentVisibleDespiteSimultaneousExclusion() {
            Card xenograftCard = new Card();
            xenograftCard.setName("Xenograft");
            xenograftCard.setType(CardType.ENCHANTMENT);
            xenograftCard.addStaticEffect(new GrantSubtypeEffect(CardSubtype.HUMAN, Subjects.otherCreaturesYouControl()));
            Permanent preExistingXenograft = new Permanent(xenograftCard);
            lookaheadGameData.playerBattlefields.get(playerId).add(preExistingXenograft);

            Permanent simultaneousCreature = new Permanent(createCreatureCard("Elvish Mystic", List.of(CardSubtype.ELF)));
            lookaheadGameData.playerBattlefields.get(playerId).add(simultaneousCreature);

            Permanent entering = new Permanent(createCreatureCard("Grizzly Bears", List.of(CardSubtype.BEAR)));

            assertThat(lookaheadService.permanentWouldHaveSubtype(
                    lookaheadGameData, entering, playerId, List.of(simultaneousCreature), CardSubtype.HUMAN)).isTrue();
        }

        @Test
        @DisplayName("Empty simultaneous list means all battlefield permanents are visible")
        void emptySimultaneousListMeansAllVisible() {
            Permanent entering = new Permanent(createCreatureCard("Grizzly Bears", List.of(CardSubtype.BEAR)));

            assertThat(lookaheadService.permanentWouldHaveSubtype(
                    lookaheadGameData, entering, playerId, List.of(), CardSubtype.HUMAN)).isFalse();
        }

        @Test
        @DisplayName("Lookahead restores battlefield exactly: entering removed, excluded re-added")
        void lookaheadCleansUpTemporaryPermanents() {
            Permanent simEntry = new Permanent(createCreatureCard("Another Bear", List.of(CardSubtype.BEAR)));
            lookaheadGameData.playerBattlefields.get(playerId).add(simEntry);

            Permanent entering = new Permanent(createCreatureCard("Grizzly Bears", List.of(CardSubtype.BEAR)));

            List<Permanent> bfBefore = new ArrayList<>(lookaheadGameData.playerBattlefields.get(playerId));

            lookaheadService.permanentWouldHaveSubtype(lookaheadGameData, entering, playerId, List.of(simEntry), CardSubtype.HUMAN);

            assertThat(lookaheadGameData.playerBattlefields.get(playerId)).containsExactlyElementsOf(bfBefore);
        }

        @Test
        @DisplayName("Lookahead restores battlefield even when static bonus computation fails")
        void lookaheadCleansUpOnException() {
            realRegistry.register(GrantSubtypeEffect.class, (context, effect, accumulator) -> {
                throw new RuntimeException("simulated failure");
            });

            Card badCard = new Card();
            badCard.setName("Bad Enchantment");
            badCard.setType(CardType.ENCHANTMENT);
            badCard.addStaticEffect(new GrantSubtypeEffect(CardSubtype.HUMAN, Subjects.otherCreaturesYouControl()));
            lookaheadGameData.playerBattlefields.get(playerId).add(new Permanent(badCard));

            Permanent entering = new Permanent(createCreatureCard("Grizzly Bears", List.of(CardSubtype.BEAR)));
            List<Permanent> bfBefore = new ArrayList<>(lookaheadGameData.playerBattlefields.get(playerId));

            try {
                lookaheadService.permanentWouldHaveSubtype(lookaheadGameData, entering, playerId, List.of(), CardSubtype.HUMAN);
            } catch (RuntimeException ignored) {
                // expected
            }

            assertThat(lookaheadGameData.playerBattlefields.get(playerId)).containsExactlyElementsOf(bfBefore);
        }

        /**
         * The excluded permanents sit in the middle of the battlefield, not at the end. Restoring
         * by re-appending them would leave the list reordered, and battlefield order is
         * load-bearing (CR 613.7 equal-timestamp tiebreak, trigger stack order, and the index the
         * wire protocol addresses permanents by). No production caller passes a non-empty
         * simultaneous batch yet, so this guards the parameter for whoever first wires it up.
         */
        @Test
        @DisplayName("Lookahead restores battlefield order when excluded permanents sit mid-list")
        void lookaheadRestoresOrderWithExcludedPermanentsMidList() {
            Permanent first = new Permanent(createCreatureCard("First Bear", List.of(CardSubtype.BEAR)));
            Permanent excludedA = new Permanent(createCreatureCard("Excluded A", List.of(CardSubtype.BEAR)));
            Permanent middle = new Permanent(createCreatureCard("Middle Bear", List.of(CardSubtype.BEAR)));
            Permanent excludedB = new Permanent(createCreatureCard("Excluded B", List.of(CardSubtype.BEAR)));
            Permanent last = new Permanent(createCreatureCard("Last Bear", List.of(CardSubtype.BEAR)));

            List<Permanent> battlefield = lookaheadGameData.playerBattlefields.get(playerId);
            battlefield.addAll(List.of(first, excludedA, middle, excludedB, last));

            Permanent entering = new Permanent(createCreatureCard("Grizzly Bears", List.of(CardSubtype.BEAR)));

            lookaheadService.permanentWouldHaveSubtype(lookaheadGameData, entering, playerId,
                    List.of(excludedA, excludedB), CardSubtype.HUMAN);

            assertThat(battlefield).containsExactly(first, excludedA, middle, excludedB, last);
        }

        /**
         * CR 614.12 / official ruling: "If Bramblewood Paragon enters at the same time as another
         * Warrior (due to Living End, for example), that creature doesn't get a +1/+1 counter."
         * The source is physically on the battlefield by the time the batch's later members enter,
         * so it must be hidden for the replacement-effect window.
         */
        @Test
        @DisplayName("A counter source entering in the same batch does not grant the counter")
        void simultaneousCounterSourceDoesNotApply() {
            Permanent counterSource = counterSourcePermanent();
            List<Permanent> battlefield = lookaheadGameData.playerBattlefields.get(playerId);
            battlefield.add(counterSource);

            Permanent entering = new Permanent(createCreatureCard("Warrior Recruit", List.of(CardSubtype.WARRIOR)));

            putPermanentOntoBattlefield(lookaheadService,
                    lookaheadGameData, playerId, entering, Set.of(), List.of(counterSource));

            assertThat(entering.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        }

        /** Control for {@link #simultaneousCounterSourceDoesNotApply} — the same source already on
         *  the battlefield (not part of the batch) does grant the counter. */
        @Test
        @DisplayName("A counter source already on the battlefield still grants the counter")
        void preexistingCounterSourceStillApplies() {
            Permanent counterSource = counterSourcePermanent();
            lookaheadGameData.playerBattlefields.get(playerId).add(counterSource);

            Permanent entering = new Permanent(createCreatureCard("Warrior Recruit", List.of(CardSubtype.WARRIOR)));

            putPermanentOntoBattlefield(lookaheadService,
                    lookaheadGameData, playerId, entering, Set.of(), List.of());

            assertThat(entering.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isOne();
        }

        @Test
        @DisplayName("An enters-as-copy source entering in the same batch does not copy")
        void simultaneousEnterAsCopySourceDoesNotApply() {
            Card essenceCard = new Card();
            essenceCard.setName("Essence Source");
            essenceCard.setType(CardType.CREATURE);
            essenceCard.addStaticEffect(new CreaturesEnterAsCopyOfSourceEffect());
            Permanent essence = new Permanent(essenceCard);
            lookaheadGameData.playerBattlefields.get(playerId).add(essence);

            Permanent entering = new Permanent(createCreatureCard("Grizzly Bears", List.of(CardSubtype.BEAR)));

            putPermanentOntoBattlefield(lookaheadService,
                    lookaheadGameData, playerId, entering, Set.of(), List.of(essence));

            verify(permanentCopierService, never()).applyCloneCopy(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Hiding the batch restores every battlefield in its original order")
        void hidingBatchRestoresBattlefieldOrder() {
            Permanent first = new Permanent(createCreatureCard("First Bear", List.of(CardSubtype.BEAR)));
            Permanent batchMate = counterSourcePermanent();
            Permanent last = new Permanent(createCreatureCard("Last Bear", List.of(CardSubtype.BEAR)));

            List<Permanent> battlefield = lookaheadGameData.playerBattlefields.get(playerId);
            battlefield.addAll(List.of(first, batchMate, last));

            Permanent opponentPermanent = new Permanent(createCreatureCard("Opposing Bear", List.of(CardSubtype.BEAR)));
            lookaheadGameData.playerBattlefields.get(opponentId).add(opponentPermanent);

            Permanent entering = new Permanent(createCreatureCard("Warrior Recruit", List.of(CardSubtype.WARRIOR)));

            putPermanentOntoBattlefield(lookaheadService,
                    lookaheadGameData, playerId, entering, Set.of(), List.of(batchMate));

            assertThat(battlefield).containsExactly(first, batchMate, last, entering);
            assertThat(lookaheadGameData.playerBattlefields.get(opponentId)).containsExactly(opponentPermanent);
        }

        @Test
        @DisplayName("A conditional additional-counter source grants its counter only while its condition is met")
        void conditionalCounterSourceAppliesOnlyWhileConditionMet() {
            Card sourceCard = new Card();
            sourceCard.setName("Conditional Counter Source");
            sourceCard.setType(CardType.CREATURE);
            sourceCard.setSubtypes(List.of(CardSubtype.VAMPIRE));
            sourceCard.addStaticEffect(new ConditionalEffect(
                    Conditions.anOpponent(Conditions.lostLifeThisTurn()),
                    new ControlledCreaturesEnterWithAdditionalCountersEffect(CardSubtype.VAMPIRE, 1)));
            lookaheadGameData.playerBattlefields.get(playerId).add(new Permanent(sourceCard));

            Permanent beforeLifeLoss = new Permanent(createCreatureCard("First Vampire", List.of(CardSubtype.VAMPIRE)));
            putPermanentOntoBattlefield(lookaheadService,
                    lookaheadGameData, playerId, beforeLifeLoss, Set.of(), List.of());

            LifeHistoryFixtures.lostLife(lookaheadGameData, opponentId, 1);
            Permanent afterLifeLoss = new Permanent(createCreatureCard("Second Vampire", List.of(CardSubtype.VAMPIRE)));
            putPermanentOntoBattlefield(lookaheadService,
                    lookaheadGameData, playerId, afterLifeLoss, Set.of(), List.of());

            assertThat(beforeLifeLoss.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
            assertThat(afterLifeLoss.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isOne();
        }

        private Permanent counterSourcePermanent() {
            Card sourceCard = new Card();
            sourceCard.setName("Counter Source");
            sourceCard.setType(CardType.CREATURE);
            sourceCard.addStaticEffect(new ControlledCreaturesEnterWithAdditionalCountersEffect(CardSubtype.WARRIOR, 1));
            return new Permanent(sourceCard);
        }

        @Test
        @DisplayName("Lookahead restores mid-list order even when static bonus computation fails")
        void lookaheadRestoresOrderOnExceptionWithExcludedPermanents() {
            realRegistry.register(GrantSubtypeEffect.class, (context, effect, accumulator) -> {
                throw new RuntimeException("simulated failure");
            });

            Permanent first = new Permanent(createCreatureCard("First Bear", List.of(CardSubtype.BEAR)));
            Permanent excluded = new Permanent(createCreatureCard("Excluded Bear", List.of(CardSubtype.BEAR)));

            Card badCard = new Card();
            badCard.setName("Bad Enchantment");
            badCard.setType(CardType.ENCHANTMENT);
            badCard.addStaticEffect(new GrantSubtypeEffect(CardSubtype.HUMAN, Subjects.otherCreaturesYouControl()));
            Permanent thrower = new Permanent(badCard);

            List<Permanent> battlefield = lookaheadGameData.playerBattlefields.get(playerId);
            battlefield.addAll(List.of(first, excluded, thrower));

            Permanent entering = new Permanent(createCreatureCard("Grizzly Bears", List.of(CardSubtype.BEAR)));

            try {
                lookaheadService.permanentWouldHaveSubtype(lookaheadGameData, entering, playerId,
                        List.of(excluded), CardSubtype.HUMAN);
            } catch (RuntimeException ignored) {
                // expected
            }

            assertThat(battlefield).containsExactly(first, excluded, thrower);
        }
    }

    @Test
    @DisplayName("Conditional enters-tapped replacement uses the spell's X value")
    void conditionalEntersTappedUsesSpellXValue() {
        Card card = new Card();
        card.setName("X-dependent Permanent");
        card.setType(CardType.ARTIFACT);
        card.addStaticEffect(new ConditionalReplacementEffect(
                new NotCondition(new SpellXAtLeast(3)), new EntersTappedEffect()));

        Permanent enteringAtTwo = new Permanent(card);
        putPermanentOntoBattlefield(service, gd, player1Id, enteringAtTwo, 2, false);

        Permanent enteringAtThree = new Permanent(card);
        putPermanentOntoBattlefield(service, gd, player1Id, enteringAtThree, 3, false);

        assertThat(enteringAtTwo.isTapped()).isTrue();
        assertThat(enteringAtThree.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A card that perpetually gained \"This permanent enters tapped\" enters tapped")
    void perpetuallyGrantedEntersTappedTapsTheEnteringPermanent() {
        Card card = new Card();
        card.setName("Perpetually Slow Bear");
        card.setType(CardType.CREATURE);
        gd.grantPerpetualAbility(card.getId(), StaticAbility.of(new EntersTappedEffect()));
        Permanent entering = new Permanent(card);

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(entering.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A perpetually granted \"enters tapped\" does nothing while the permanent enters without its abilities")
    void perpetuallyGrantedEntersTappedIsLostWithAbilities() {
        Card card = new Card();
        card.setName("Perpetually Slow Bear");
        card.setType(CardType.CREATURE);
        gd.grantPerpetualAbility(card.getId(), StaticAbility.of(new EntersTappedEffect()));
        Permanent entering = new Permanent(card);
        when(gameQueryService.hasLostPrintedAbilitiesAsEntering(eq(gd), any(), eq(entering))).thenReturn(true);

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(entering.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A card that can't enter from a graveyard is put back there")
    void cardThatCantEnterFromGraveyardStaysThere() {
        Card artifact = barredArtifact(com.github.laxika.magicalvibes.model.Zone.GRAVEYARD);
        gd.playerGraveyards.put(player1Id, new ArrayList<>());

        putPermanentOntoBattlefield(service, gd, player1Id,
                new Permanent(artifact, com.github.laxika.magicalvibes.model.Zone.GRAVEYARD));

        assertThat(gd.playerBattlefields.get(player1Id)).isEmpty();
        assertThat(gd.playerGraveyards.get(player1Id)).containsExactly(artifact);
    }

    @Test
    @DisplayName("A card that can't enter from a library is put back on top, once")
    void cardThatCantEnterFromLibraryStaysOnTop() {
        Card artifact = barredArtifact(com.github.laxika.magicalvibes.model.Zone.LIBRARY);
        Card other = new Card();
        gd.playerDecks.put(player1Id, new ArrayList<>(List.of(other)));

        putPermanentOntoBattlefield(service, gd, player1Id,
                new Permanent(artifact, com.github.laxika.magicalvibes.model.Zone.LIBRARY));
        putPermanentOntoBattlefield(service, gd, player1Id,
                new Permanent(artifact, com.github.laxika.magicalvibes.model.Zone.LIBRARY));

        assertThat(gd.playerBattlefields.get(player1Id)).isEmpty();
        assertThat(gd.playerDecks.get(player1Id)).containsExactly(artifact, other);
    }

    private Card barredArtifact(com.github.laxika.magicalvibes.model.Zone origin) {
        Card artifact = new Card();
        artifact.setName("Barred artifact");
        artifact.setType(CardType.ARTIFACT);
        artifact.setOwnerId(player1Id);
        when(gameQueryService.isCardBlockedFromEnteringFromZone(gd, artifact, origin)).thenReturn(true);
        return artifact;
    }

    @Test
    @DisplayName("A restriction entering at the same time doesn't keep a card in its zone")
    void restrictionEnteringAtTheSameTimeDoesNotApply() {
        Card artifact = new Card();
        artifact.setName("Artifact");
        artifact.setType(CardType.ARTIFACT);
        artifact.setOwnerId(player1Id);
        Card cageCard = new Card();
        cageCard.setName("Cage");
        cageCard.setType(CardType.ARTIFACT);
        Permanent cage = new Permanent(cageCard);
        gd.playerBattlefields.get(player1Id).add(cage);
        lenient().when(gameQueryService.isCardBlockedFromEnteringFromZone(
                        gd, artifact, com.github.laxika.magicalvibes.model.Zone.GRAVEYARD))
                .thenAnswer(ignored -> gd.playerBattlefields.get(player1Id).contains(cage));
        Permanent entering = new Permanent(artifact, com.github.laxika.magicalvibes.model.Zone.GRAVEYARD);

        putPermanentOntoBattlefield(service, gd, player1Id, entering, Set.of(), List.of(cage));

        assertThat(gd.playerBattlefields.get(player1Id)).containsExactlyInAnyOrder(cage, entering);
    }

    private Permanent land(CardEffect effect) {
        Card card = new Card();
        card.setName("Entry question land");
        card.setType(CardType.LAND);
        card.addStaticEffect(effect);
        return new Permanent(card);
    }

    @Test
    @DisplayName("Asks for the life payment that keeps a land untapped once the land is placed")
    void asksForTheLifePayment() {
        gd.playerLifeTotals.put(player1Id, 20);
        when(gameQueryService.canPlayerLoseLife(gd, player1Id)).thenReturn(true);
        Permanent land = land(new MayPayLifeOrEntersTappedEffect(2));

        putPermanentOntoBattlefield(service, gd, player1Id, land);

        assertThat(land.isTapped()).isFalse();
        assertThat(gd.pendingMayAbilities).singleElement()
                .satisfies(question -> assertThat(question.sourcePermanentId()).isEqualTo(land.getId()));
    }

    @Test
    @DisplayName("A land whose controller can't pay the life enters tapped unasked")
    void entersTappedWhenLifeCantBePaid() {
        gd.playerLifeTotals.put(player1Id, 1);
        lenient().when(gameQueryService.canPlayerLoseLife(gd, player1Id)).thenReturn(true);
        Permanent land = land(new MayPayLifeOrEntersTappedEffect(2));

        putPermanentOntoBattlefield(service, gd, player1Id, land);

        assertThat(land.isTapped()).isTrue();
        assertThat(gd.pendingMayAbilities).isEmpty();
    }

    @Test
    @DisplayName("A land that loses its abilities as it enters asks for no reveal or life and enters untapped")
    void lostAbilitiesAskForNothing() {
        gd.playerLifeTotals.put(player1Id, 20);
        when(gameQueryService.hasLostPrintedAbilitiesAsEntering(eq(gd), any(), any())).thenReturn(true);
        Permanent payLand = land(new MayPayLifeOrEntersTappedEffect(2));
        Permanent revealLand = land(new RevealSubtypeOrEntersTappedEffect(CardSubtype.GIANT));

        putPermanentOntoBattlefield(service, gd, player1Id, payLand);
        putPermanentOntoBattlefield(service, gd, player1Id, revealLand);

        assertThat(payLand.isTapped()).isFalse();
        assertThat(revealLand.isTapped()).isFalse();
        assertThat(gd.pendingMayAbilities).isEmpty();
    }

    @Test
    @DisplayName("Without its abilities a permanent remembers no opponent and chooses no random number")
    void lostAbilitiesMakeNoUnaskedChoice() {
        UUID opponentId = UUID.randomUUID();
        gd.playerIds.addAll(List.of(player1Id, opponentId));
        gd.orderedPlayerIds.add(opponentId);
        when(gameQueryService.hasLostPrintedAbilitiesAsEntering(eq(gd), any(), any())).thenReturn(true);
        Card card = new Card();
        card.setName("Choices");
        card.addStaticEffect(com.github.laxika.magicalvibes.model.effect.ChoosePlayerOnEnterEffect.opponent());
        card.addStaticEffect(new ChooseRandomNumberOnEnterEffect(2, 4));
        Permanent entering = new Permanent(card);

        putPermanentOntoBattlefield(service, gd, player1Id, entering);

        assertThat(entering.getChosenPlayerIds()).isEmpty();
        assertThat(entering.getChosenNumber()).isEqualTo(new Permanent(card).getChosenNumber());
    }

    @Test
    @DisplayName("Declining taps the land, or asks which effect applies last when another has it enter untapped")
    void decliningTapsOrAsks() {
        var registry = org.mockito.Mockito.mock(
                com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry.class);
        ReflectionTestUtils.setField(service, "interactionHandlerRegistry", registry);
        Permanent land = land(new MayPayLifeOrEntersTappedEffect(2));
        when(gameQueryService.findPermanentById(gd, land.getId())).thenReturn(land);
        PendingMayAbility declined = new PendingMayAbility(land.getCard(), player1Id,
                land.getCard().getStaticEffects(), GameText.plain("Pay 2 life?"), null, null, land.getId());

        land.setMayEnterUntappedAfterDeclining(true);
        assertThat(service.enterAfterDeclining(gd, declined)).isTrue();
        assertThat(land.isTapped()).isFalse();
        verify(registry).begin(eq(gd), org.mockito.ArgumentMatchers.<PendingInteraction.ColorChoice>argThat(choice ->
                choice.context().equals(new ChoiceContext.DeclinedEntersTappedChoice(declined))));

        land.setMayEnterUntappedAfterDeclining(false);
        assertThat(service.enterAfterDeclining(gd, declined)).isFalse();
        assertThat(land.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A land already chosen to enter untapped stays untapped when its controller declines")
    void decliningKeepsAChosenUntappedEntry() {
        Permanent land = land(new MayPayLifeOrEntersTappedEffect(2));
        land.setChosenTappedEntryState(false);
        when(gameQueryService.findPermanentById(gd, land.getId())).thenReturn(land);

        assertThat(service.enterAfterDeclining(gd, new PendingMayAbility(land.getCard(), player1Id,
                land.getCard().getStaticEffects(), GameText.plain("Pay 2 life?"), null, null, land.getId()))).isFalse();
        assertThat(land.isTapped()).isFalse();
    }
}
