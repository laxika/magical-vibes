package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.rules.ActionEvent;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.model.rules.RulesEvent;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.condition.Overloaded;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.DiscardCardCastingCost;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardCastPermission;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.OracleData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.CastSpellsFromGraveyardPermission;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.ModifyOwnCastCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SpliceEffect;
import com.github.laxika.magicalvibes.model.ExileCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.WaterbendPaymentService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.SpellEvents;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.CloneService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.GraveyardTargetingService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.TargetGroupAssignmentService;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatcher;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;

@ExtendWith(MockitoExtension.class)
class SpellCastingServiceTest {

    @Mock
    private CardRevealService cardRevealService;

    @Mock
    private BattlefieldEntryService battlefieldEntryService;

    @Mock
    private CloneService cloneService;

    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    @Mock
    private GameActionAvailabilityService actionAvailabilityService;

    @Mock
    private GameLogService gameLogService;

    @Mock
    private com.github.laxika.magicalvibes.service.cast.CastingCostService castingCostService;

    @Mock
    private com.github.laxika.magicalvibes.service.cast.CastingPermissionService castingPermissionService;

    @Mock
    private TurnProgressionService turnProgressionService;

    @Mock
    private TargetLegalityService targetLegalityService;

    @Mock
    private PermanentRemovalService permanentRemovalService;

    @Mock
    private SpellEvents spellEvents;
    @Mock
    private TargetTriggers targetTriggers;

    @Mock
    private GraveyardService graveyardService;

    @Mock
    private com.github.laxika.magicalvibes.service.exile.ExileService exileService;

    @Mock
    private GraveyardTargetingService graveyardTargetingService;

    @Mock
    private AmountEvaluationService amountEvaluationService;

    @Mock
    private ConditionEvaluationService conditionEvaluationService;

    @Mock
    private WaterbendPaymentService waterbendPaymentService;

    @Mock
    private GameMutationCoordinator mutationCoordinator;

    @Mock
    private StateBasedActionService stateBasedActionService;

    @Mock
    private LifeSupport lifeSupport;

    @Mock
    private PlayerInputService playerInputService;

    private SpellCastingService svc;
    @Mock
    private com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostAnnouncementSupport
            freeCastCostAnnouncementSupport;

    @Test
    void graveyardCounterPaymentDoesNotRequireSacrificingTheSelectedCreatures() {
        var harness = new com.github.laxika.magicalvibes.testutil.GameTestHarness();
        var player = harness.getPlayer1();
        var game = harness.getGameData();
        harness.skipMulligan();
        game.alwaysOfferPriorityWindows = true;
        Permanent first = harness.addToBattlefieldAndReturn(player,
                new com.github.laxika.magicalvibes.cards.g.GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player,
                new com.github.laxika.magicalvibes.cards.g.GrizzlyBears());
        first.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.PLUS_ONE_PLUS_ONE, 3);
        second.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.PLUS_ONE_PLUS_ONE, 3);
        harness.setGraveyard(player, List.of(new com.github.laxika.magicalvibes.cards.q.QuilledGreatwurm()));
        harness.addMana(player, ManaColor.GREEN, 2);
        harness.addMana(player, ManaColor.COLORLESS, 4);

        harness.castFromGraveyardWithCounterCost(player, 0,
                List.of(first.getId(), first.getId(), first.getId(), second.getId(), second.getId(), second.getId()));

        assertThat(game.playerBattlefields.get(player.getId())).contains(first, second);
        assertThat(first.getCounterCount(com.github.laxika.magicalvibes.model.CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(second.getCounterCount(com.github.laxika.magicalvibes.model.CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(game.playerManaPools.get(player.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("A cast offered during a resolution with an \"if you don't\" asks for its graveyard targets before paying, keeping its follow-up")
    void ifNotCastResolutionCastAsksGraveyardTargetsBeforePaying() {
        var harness = new com.github.laxika.magicalvibes.testutil.GameTestHarness();
        var player = harness.getPlayer1();
        var game = harness.getGameData();
        harness.skipMulligan();
        Card plunder = new com.github.laxika.magicalvibes.cards.m.MorbidPlunder();
        Card bears = new com.github.laxika.magicalvibes.cards.g.GrizzlyBears();
        game.addToExile(player.getId(), plunder);
        harness.setGraveyard(player, List.of(bears));
        harness.addMana(player, ManaColor.BLACK, 3);
        CardEffect ifNotCast = com.github.laxika.magicalvibes.model.effect.DealDamageEffect.to(
                com.github.laxika.magicalvibes.model.effect.Subjects.eachOpponent(), 2);

        var followUp = com.github.laxika.magicalvibes.model.GameData.ResolutionCastFollowUp.ifNotCast(ifNotCast);
        boolean[] cast = {true};

        harness.inMutationScope(() -> cast[0] = harness.getSpellCastingService().playCardFromExileAsResolutionCast(
                game, player, plunder.getId(), 0, null, List.of(), false, false, false, false, followUp));

        assertThat(game.interaction.activeInteraction())
                .isInstanceOf(com.github.laxika.magicalvibes.model.PendingInteraction.MultiGraveyardChoice.class);
        assertThat(game.playerManaPools.get(player.getId()).get(ManaColor.BLACK)).isEqualTo(3);
        assertThat(game.findExiledCard(plunder.getId())).isNotNull();
        assertThat(game.stack).isEmpty();
        assertThat(game.graveyardTargetOperation.stoppedCast)
                .isInstanceOfSatisfying(com.github.laxika.magicalvibes.model.GameData.SpellCastReplay.class,
                        replay -> assertThat(replay.castSource().resolution().followUp()).isSameAs(followUp));
        assertThat(cast[0]).isFalse();
    }

    @Test
    @DisplayName("A paid cast during a resolution with no graveyard targets to ask for is paid and cast at once")
    void resolutionCastWithoutGraveyardTargetsIsCastAtOnce() {
        var harness = new com.github.laxika.magicalvibes.testutil.GameTestHarness();
        var player = harness.getPlayer1();
        var game = harness.getGameData();
        harness.skipMulligan();
        Card bears = new com.github.laxika.magicalvibes.cards.g.GrizzlyBears();
        game.addToExile(player.getId(), bears);
        harness.addMana(player, ManaColor.GREEN, 2);
        boolean[] cast = {false};

        harness.inMutationScope(() -> cast[0] = harness.getSpellCastingService().playCardFromExileAsResolutionCast(
                game, player, bears.getId(), 0, null, List.of(), false, false, false, false,
                com.github.laxika.magicalvibes.model.GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST));

        assertThat(cast[0]).isTrue();
        assertThat(game.playerManaPools.get(player.getId()).getTotalAllMana()).isZero();
        assertThat(game.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(bears));
        assertThat(game.graveyardTargetOperation.stoppedCast).isNull();
    }

    @Test
    @DisplayName("A paid cast during a resolution of a spell that targets an opponent commits a crime")
    void resolutionCastTargetingAnOpponentCommitsACrime() {
        var harness = new com.github.laxika.magicalvibes.testutil.GameTestHarness();
        var player = harness.getPlayer1();
        var game = harness.getGameData();
        harness.skipMulligan();
        harness.addToBattlefield(player, new com.github.laxika.magicalvibes.cards.r.RavenOfFellOmens());
        Card shock = new com.github.laxika.magicalvibes.cards.s.Shock();
        game.addToExile(player.getId(), shock);
        harness.addMana(player, ManaColor.RED, 1);

        harness.inMutationScope(() -> harness.getSpellCastingService().playCardFromExileAsResolutionCast(
                game, player, shock.getId(), 0, harness.getPlayer2().getId(), List.of(), false, false, false, false,
                com.github.laxika.magicalvibes.model.GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST));

        assertThat(game.stack).hasSize(2);
        assertThat(game.stack.getFirst().getCard()).isSameAs(shock);
        assertThat(game.stack.getLast().getCard().getName()).isEqualTo("Raven of Fell Omens");
    }

    @Test
    void preparingRoomDoorPreservesTheUnlockAbilityTargetGroup() {
        Card room = new Card();
        room.setRoomDoorManaCosts(List.of("{1}{W}", "{2}{W}"));
        var counter = new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE);
        room.target(TargetFilters.creature(), 0, 2).addTrigger(Triggers.doorUnlocked(1), counter);
        List<CardEffect> spellEffects = new ArrayList<>(List.of(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("First door", List.of()).withManaCost("{1}{W}"),
                new ChooseOneEffect.ChooseOneOption("Second door", List.of()).withManaCost("{2}{W}")))));

        svc.prepareModalSpellCast(room, spellEffects, 0);

        assertThat(spellEffects).isEmpty();
        assertThat(room.getSelectedRoomDoor()).isZero();
        assertThat(room.getTargetGroups().get(room.getEffectTargetIndex(counter)).getMaxTargets()).isEqualTo(2);
    }

    @Test
    @DisplayName("A split card without fuse can't cast both halves, even from its owner's hand")
    void fusedModeRequiresTheFuseKeyword() {
        Card card = splitCard(Set.of());
        gd.playerHands.get(player1Id).add(card);
        List<CardEffect> spellEffects = new ArrayList<>(card.getCastingCostsAndSpellEffects());

        assertThatThrownBy(() -> svc.prepareModalSpellCast(gd, player1Id, card, spellEffects, 2))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("This card has no fuse ability");
    }

    @Test
    @DisplayName("A split card with fuse can cast both halves only from its owner's hand")
    void fusedModeRequiresCastingFromOwnHand() {
        Card card = splitCard(Set.of(Keyword.FUSE));

        assertThatThrownBy(() -> svc.prepareModalSpellCast(gd, player1Id, card,
                new ArrayList<>(card.getCastingCostsAndSpellEffects()), 2))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("This mode can only be cast from hand");
        assertThatThrownBy(() -> svc.prepareModalSpellCast(gd, player1Id, card,
                new ArrayList<>(card.getCastingCostsAndSpellEffects()), 2, false))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("This mode can only be cast from hand");

        List<CardEffect> fromHand = new ArrayList<>(card.getCastingCostsAndSpellEffects());
        svc.prepareModalSpellCast(gd, player1Id, card, fromHand, 2, true);
        assertThat(fromHand).hasSize(2).allMatch(DrawCardEffect.class::isInstance);

        List<CardEffect> oneHalf = new ArrayList<>(card.getCastingCostsAndSpellEffects());
        svc.prepareModalSpellCast(gd, player1Id, card, oneHalf, 0);
        assertThat(oneHalf).hasSize(1);
    }

    /** "Wax // Wane", two draw-a-card instant halves whose third mode casts both. */
    private static Card splitCard(Set<Keyword> keywords) {
        Card card = new Card();
        card.setName("Wax // Wane");
        card.setType(CardType.INSTANT);
        card.setKeywords(keywords);
        card.setSplitHalves(List.of(splitHalf("Wax", "{G}"), splitHalf("Wane", "{W}")));
        card.addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Wax", List.of(new DrawCardEffect(1))).withManaCost("{G}"),
                new ChooseOneEffect.ChooseOneOption("Wane", List.of(new DrawCardEffect(1))).withManaCost("{W}"),
                new ChooseOneEffect.ChooseOneOption("Fuse — Wax and then Wane",
                        List.of(new DrawCardEffect(1), new DrawCardEffect(1))).withManaCost("{G}{W}"))));
        return card;
    }

    private static OracleData splitHalf(String name, String manaCost) {
        return new OracleData(name, CardType.INSTANT, Set.of(), manaCost, null, List.of(), List.of(),
                Set.of(), List.of(), "", null, null, Set.of(), null, null, null);
    }

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private Player player1;
    private Player player2;

    @BeforeEach
    void setUp() {
        lenient().when(gameQueryService.withQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
        // The mocked total cost change is the stubbed cast cost modifier plus the change priced outside it, as the
        // real one is without a minimum total cost.
        lenient().when(castingCostService.getTotalCostChange(any(), any(), any(), anyInt(), any(), anyBoolean(),
                        anyBoolean(), any(), anyInt()))
                .thenAnswer(inv -> castingCostService.getCastCostModifier(inv.getArgument(0), inv.getArgument(1),
                        inv.getArgument(2), inv.<Integer>getArgument(3), inv.getArgument(4),
                        inv.<Boolean>getArgument(5), inv.<Boolean>getArgument(6)) + inv.<Integer>getArgument(8));
        lenient().when(castingCostService.getTotalCostChange(any(), any(), any(), anyInt(), any(), any(), anyInt()))
                .thenAnswer(inv -> castingCostService.getCastCostModifier(inv.getArgument(0), inv.getArgument(1),
                        inv.getArgument(2), inv.<Integer>getArgument(3), inv.<Zone>getArgument(4))
                        + inv.<Integer>getArgument(6));
        lenient().when(castingPermissionService.canCastWithCastCondition(any(), any(), any())).thenReturn(true);
        lenient().when(castingPermissionService.anyManaSpending(any(), any(), any()))
                .thenReturn(com.github.laxika.magicalvibes.model.AnyManaSpending.NONE);
        lenient().when(castingPermissionService.isFlashCastTargetPermissionSatisfied(
                any(), any(), any(), any(), any())).thenReturn(true);
        lenient().when(gameQueryService.opponentLifeLossMultiplier(any(), any())).thenReturn(1);
        lenient().when(gameQueryService.canSacrificePermanentForCosts(any(), any())).thenReturn(true);
        lenient().when(gameQueryService.canSacrificeCreaturesForCosts(any())).thenReturn(true);
        lenient().when(gameQueryService.canChooseToSacrificeForCosts(any(), any()))
                .thenAnswer(inv -> gameQueryService.canSacrificePermanentForCosts(
                        inv.getArgument(0), inv.getArgument(1)));
        lenient().when(gameQueryService.canChooseToSacrificeForCosts(any(), any(), any()))
                .thenAnswer(inv -> gameQueryService.canSacrificePermanentForCosts(
                        inv.getArgument(0), inv.getArgument(1)));
        lenient().when(gameQueryService.triggeredAbilityCanMoveCreatureToken(any(), any())).thenReturn(true);
        lenient().when(castingPermissionService.graveyardCastSource(any(), any(), any(), any(), any()))
                .thenCallRealMethod();
        // Real cost service (pure logic over two already-mocked collaborators), matching
        // GameActionAvailabilityServiceTest — cast-time cost extraction/validation runs for real.
        AdditionalSpellCostService additionalSpellCostService =
                new AdditionalSpellCostService(gameQueryService, predicateEvaluationService);
        svc = new SpellCastingService(cardRevealService, battlefieldEntryService, cloneService, graveyardTargetingService,
                gameQueryService, predicateEvaluationService,
                new ManaSpendRules(gameQueryService, predicateEvaluationService, castingPermissionService),
                actionAvailabilityService, gameLogService,
                castingCostService, castingPermissionService, turnProgressionService,
                targetLegalityService, new TargetGroupAssignmentService(gameQueryService, predicateEvaluationService),
                permanentRemovalService, spellEvents, targetTriggers, org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService.class),
                graveyardService, exileService, amountEvaluationService, conditionEvaluationService,
                additionalSpellCostService, new CastCosts(castingPermissionService, additionalSpellCostService, castingCostService),
                waterbendPaymentService,
                mutationCoordinator, stateBasedActionService, lifeSupport,
                playerInputService);
        org.springframework.test.util.ReflectionTestUtils.setField(svc, "departureService",
                new com.github.laxika.magicalvibes.service.battlefield.DepartureService(gameQueryService,
                        permanentRemovalService, graveyardService, org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.effect.GrantedTriggeredAbilitySupport.class), gameLogService));
        org.springframework.test.util.ReflectionTestUtils.setField(svc, "freeCastCostAnnouncementSupport",
                freeCastCostAnnouncementSupport);
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        player1 = new Player(player1Id, "Player1");
        player2 = new Player(player2Id, "Player2");
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerManaPools.put(player1Id, new ManaPool());
        lenient().when(castingCostService.applyColoredManaCostReductions(
                        any(GameData.class), any(UUID.class), any(Card.class), any(ManaCost.class)))
                .thenAnswer(invocation -> invocation.getArgument(3));
        lenient().when(castingCostService.applyColoredManaCostReductions(
                        any(GameData.class), any(UUID.class), any(Card.class), any(ManaCost.class), anyBoolean()))
                .thenAnswer(invocation -> invocation.getArgument(3));
        lenient().when(castingCostService.applyColoredManaCostReductions(
                        any(GameData.class), any(UUID.class), any(Card.class), any(ManaCost.class), anyList()))
                .thenAnswer(invocation -> invocation.getArgument(3));
        gd.playerManaPools.put(player2Id, new ManaPool());
        gd.playerLifeTotals.put(player1Id, 20);
        gd.playerLifeTotals.put(player2Id, 20);
        gd.status = GameStatus.RUNNING;
        gd.activePlayerId = player1Id;
        gd.currentStep = TurnStep.PRECOMBAT_MAIN;

        // Preserve the characteristics declared on each test card instead of Mockito's null
        // defaults. Individual tests can set colors/subtypes on their cards as needed.
        lenient().when(gameQueryService.getCardSubtypes(any(Card.class), any(GameData.class), any(UUID.class)))
                .thenAnswer(invocation -> new HashSet<>(
                        ((Card) invocation.getArgument(0)).getSubtypes()));
        lenient().when(gameQueryService.getEffectiveCardColors(any(GameData.class), any(Card.class)))
                .thenAnswer(invocation -> new HashSet<>(((Card) invocation.getArgument(1)).getColors()));
        lenient().when(gameQueryService.getEffectiveColors(any(GameData.class), any(Permanent.class)))
                .thenAnswer(invocation -> new HashSet<>(
                        ((Permanent) invocation.getArgument(1)).getEffectiveColors()));
        lenient().when(gameQueryService.cardHasType(
                        any(Card.class), any(CardType.class), any(GameData.class), any(UUID.class)))
                .thenAnswer(invocation -> ((Card) invocation.getArgument(0))
                        .hasType(invocation.getArgument(1)));
        lenient().when(gameQueryService.canCastSpellFromZone(
                        any(GameData.class), any(Card.class), any(Zone.class), any(UUID.class)))
                .thenReturn(true);
        lenient().when(gameQueryService.canPlayerCastSpellsFromZone(
                        any(GameData.class), any(UUID.class), any(Zone.class)))
                .thenReturn(true);
        lenient().when(castingCostService.getImposedSacrificeRequirementForSpell(
                        any(GameData.class), any(Card.class)))
                .thenReturn(CastingCostService.ImposedSacrificeRequirement.none());
        lenient().when(castingPermissionService.canCastWithSpellTimingRestriction(
                any(GameData.class), any(UUID.class), any(Card.class))).thenReturn(true);
        lenient().when(castingPermissionService.canCastWithTiming(
                any(GameData.class), any(UUID.class), any(Card.class),
                anyBoolean(), anyBoolean(), anyBoolean())).thenReturn(true);
        lenient().when(castingPermissionService.canCastWithTiming(
                any(GameData.class), any(UUID.class), any(Card.class),
                anyBoolean(), anyBoolean(), anyBoolean(), anyInt())).thenReturn(true);
        lenient().when(castingPermissionService.flashTimingRequiresAlternateCast(
                any(GameData.class), any(UUID.class), any(Card.class))).thenReturn(false);
        lenient().when(castingPermissionService.isSpellRestrictedByResolvedFilter(
                any(GameData.class), any(UUID.class), any(Card.class), any())).thenReturn(false);
    }

    @Test
    @DisplayName("Tracks a sacrificed permanent's mana value in the spell stack entry")
    void tracksSacrificedPermanentManaValue() {
        Card spell = createInstant("Forge Armor", "{4}{R}");
        spell.addCastingCost(new SacrificePermanentCost(
                new PermanentIsArtifactPredicate(), "an artifact", false, false, true, false));
        spell.target(TargetFilters.creature())
                .addSpellEffect(new PutCountersEffect(
                                CounterType.PLUS_ONE_PLUS_ONE,
                                new XValue()));
        Permanent artifact = new Permanent(createArtifact("Test Ingot", "{3}"));
        Permanent target = new Permanent(createCreature("Target Creature", "{1}{G}"));
        gd.playerBattlefields.get(player1Id).add(artifact);
        gd.playerBattlefields.get(player2Id).add(target);
        setHand(player1Id, List.of(spell));
        addMana(player1Id, ManaColor.RED, 1);
        addMana(player1Id, ManaColor.COLORLESS, 4);
        when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));
        when(gameQueryService.findPermanentById(gd, artifact.getId())).thenReturn(artifact);
        when(gameQueryService.findPermanentController(gd, artifact.getId())).thenReturn(player1Id);
        when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(artifact), any()))
                .thenReturn(true);
        when(gameQueryService.getPermanentManaValue(gd, artifact)).thenReturn(3);
        when(permanentRemovalService.departToGraveyard(eq(gd), eq(artifact), any(), any())).thenReturn(true);

        svc.playCard(gd, player1, CastRequest.forCard(0).targetId(target.getId())
                .pay(CostPayment.permanent(CostKey.additional(0), artifact.getId()))
                .build());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(3);
    }

    @Test
    @DisplayName("Pays a single-permanent sacrifice cost when casting flashback from the graveyard")
    void paysSinglePermanentSacrificeCostFromGraveyard() {
        Card spell = createSorcery("Graveyard Sacrifice Spell", "{W}{B}");
        spell.addCastingCost(new SacrificePermanentCost(
                new PermanentIsArtifactPredicate(), "an artifact"));
        spell.addSpellEffect(new DrawCardEffect());
        spell.addCastingOption(new FlashbackCast("{2}{W}{B}"));
        Permanent artifact = new Permanent(createArtifact("Test Ingot", "{1}"));
        gd.playerBattlefields.get(player1Id).add(artifact);
        gd.playerGraveyards.get(player1Id).add(spell);
        addMana(player1Id, ManaColor.COLORLESS, 2);
        addMana(player1Id, ManaColor.WHITE, 1);
        addMana(player1Id, ManaColor.BLACK, 1);
        permitGraveyardCast(GraveyardCastPermission.Kind.FLASHBACK);
        when(castingPermissionService.isSpellCastingAllowed(gd, player1Id, spell)).thenReturn(true);
        when(gameQueryService.findPermanentById(gd, artifact.getId())).thenReturn(artifact);
        when(gameQueryService.findPermanentController(gd, artifact.getId())).thenReturn(player1Id);
        when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(artifact), any()))
                .thenReturn(true);
        when(permanentRemovalService.departToGraveyard(eq(gd), eq(artifact), any(), any())).thenReturn(true);

        svc.playFlashbackSpell(gd, player1, CastRequest.forCard(0)
                .pay(CostPayment.permanent(CostKey.additional(0), artifact.getId())).build());

        verify(permanentRemovalService).departToGraveyard(eq(gd), eq(artifact),
                eq(com.github.laxika.magicalvibes.model.DepartureIntent.sacrifice(artifact.getId())), any());
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Pays a discard cost from hand when casting flashback from the graveyard")
    void paysDiscardCostWhenCastingFromGraveyard() {
        Card spell = prepareFlashbackDiscardSpell();
        Card discarded = createCreature("Discarded Creature", "{1}{G}");
        setHand(player1Id, List.of(discarded));

        svc.playFlashbackSpell(gd, player1, CastRequest.forCard(0).damageAssignments(Map.of())
                .pay(CostPayment.handCards(CostKey.additional(0), List.of(0))).build());

        assertThat(gd.playerHands.get(player1Id)).isEmpty();
        assertThat(gd.playerGraveyards.get(player1Id)).doesNotContain(spell);
        verify(graveyardService).discardCard(gd, player1Id, discarded, false);
        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(spell);
            assertThat(entry.isCastWithFlashback()).isTrue();
        });
    }

    @Test
    @DisplayName("Snapshots converge colors when casting flashback")
    void snapshotsConvergeColorsWhenCastingFlashback() {
        Card spell = createSorcery("Converge Flashback Spell", "{1}{R}");
        spell.setKeywords(EnumSet.of(Keyword.CONVERGE));
        spell.addSpellEffect(DealDamageEffect.toAnyTarget(new XValue()));
        spell.addCastingOption(new FlashbackCast("{4}{R}"));
        gd.playerGraveyards.get(player1Id).add(spell);
        addMana(player1Id, ManaColor.RED, 1);
        addMana(player1Id, ManaColor.BLUE, 1);
        addMana(player1Id, ManaColor.COLORLESS, 3);
        permitGraveyardCast(GraveyardCastPermission.Kind.FLASHBACK);
        when(castingPermissionService.isSpellCastingAllowed(gd, player1Id, spell)).thenReturn(true);

        svc.playFlashbackSpell(gd, player1, CastRequest.forCard(0).targetId(player2Id).build());

        assertThat(gd.stack).singleElement().satisfies(entry ->
                assertThat(entry.getXValue()).isEqualTo(2));
        assertThat(gd.getSpellCastConvergeValue(spell.getId())).isEqualTo(2);
        assertThat(gd.getSpellCastColorsSpent(spell.getId()))
                .containsExactlyInAnyOrder(ManaColor.RED, ManaColor.BLUE);
    }

    @Test
    @DisplayName("A flashback cast naming its card by id casts that card wherever it sits in the graveyard")
    void flashbackCastByCardIdFindsTheCard() {
        Card spell = createSorcery("Flashback By Id", "{1}{R}");
        spell.addSpellEffect(new DrawCardEffect());
        spell.addCastingOption(new FlashbackCast("{R}"));
        gd.playerGraveyards.get(player1Id).add(createCreature("Graveyard Filler", "{G}"));
        gd.playerGraveyards.get(player1Id).add(spell);
        addMana(player1Id, ManaColor.RED, 1);
        permitGraveyardCast(GraveyardCastPermission.Kind.FLASHBACK);
        when(castingPermissionService.isSpellCastingAllowed(gd, player1Id, spell)).thenReturn(true);

        svc.playFlashbackSpell(gd, player1, CastRequest.forCard(spell.getId()).build());

        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(spell));
    }

    @Test
    @DisplayName("A flashback cast naming a card id that is in no graveyard it may cast from is refused")
    void flashbackCastByUnknownCardIdIsRefused() {
        assertThatThrownBy(() -> svc.playFlashbackSpell(gd, player1, CastRequest.forCard(UUID.randomUUID()).build()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Card is not in your graveyard");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void invalidGraveyardDiscardSelectionDoesNotSpendManaOrMoveSpell() {
        Card spell = prepareFlashbackDiscardSpell();
        setHand(player1Id, List.of());
        int manaBefore = gd.playerManaPools.get(player1Id).getTotal();

        assertThatThrownBy(() -> svc.playFlashbackSpell(gd, player1, CastRequest.forCard(0).damageAssignments(Map.of())
                .pay(CostPayment.handCards(CostKey.additional(0), List.of(0))).build()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerManaPools.get(player1Id).getTotal()).isEqualTo(manaBefore);
        assertThat(gd.playerGraveyards.get(player1Id)).containsExactly(spell);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Pays a discard-a-card cost that is part of the flashback cost")
    void paysFixedDiscardInFlashbackCost() {
        Card spell = createInstant("Flashback Discard Cost Spell", "{1}{U}");
        spell.addSpellEffect(new DrawCardEffect(1));
        spell.addCastingOption(new FlashbackCast(List.of(
                new com.github.laxika.magicalvibes.model.ManaCastingCost("{1}{U}"),
                new com.github.laxika.magicalvibes.model.DiscardCardCastingCost())));
        gd.playerGraveyards.get(player1Id).add(spell);
        addMana(player1Id, ManaColor.BLUE, 1);
        addMana(player1Id, ManaColor.COLORLESS, 1);
        permitGraveyardCast(GraveyardCastPermission.Kind.FLASHBACK);
        when(castingPermissionService.isSpellCastingAllowed(gd, player1Id, spell)).thenReturn(true);
        Card discarded = createCreature("Discarded Creature", "{1}{G}");
        setHand(player1Id, List.of(discarded));

        svc.playFlashbackSpell(gd, player1, CastRequest.forCard(0).damageAssignments(Map.of())
                .pay(CostPayment.handCard(CostKey.permission(0), 0)).build());

        assertThat(gd.playerHands.get(player1Id)).isEmpty();
        verify(graveyardService).discardCard(gd, player1Id, discarded, false);
        assertThat(gd.stack).singleElement().satisfies(entry ->
                assertThat(entry.isCastWithFlashback()).isTrue());
    }

    @Test
    @DisplayName("A flashback cast naming no card for its flashback cost's discard asks for it before paying")
    void flashbackWithoutFixedDiscardAsksForIt() {
        Card spell = createInstant("Flashback Discard Cost Spell", "{1}{U}");
        spell.addSpellEffect(new DrawCardEffect(1));
        spell.addCastingOption(new FlashbackCast(List.of(
                new com.github.laxika.magicalvibes.model.ManaCastingCost("{1}{U}"),
                new com.github.laxika.magicalvibes.model.DiscardCardCastingCost())));
        gd.playerGraveyards.get(player1Id).add(spell);
        addMana(player1Id, ManaColor.BLUE, 1);
        addMana(player1Id, ManaColor.COLORLESS, 1);
        permitGraveyardCast(GraveyardCastPermission.Kind.FLASHBACK);
        when(castingPermissionService.isSpellCastingAllowed(gd, player1Id, spell)).thenReturn(true);
        setHand(player1Id, List.of(createCreature("Kept Creature", "{1}{G}")));

        svc.playFlashbackSpell(gd, player1, CastRequest.forCard(0).build());

        verify(playerInputService).beginDiscardChoice(eq(gd), eq(player1Id), eq(List.of(0)), anyString(), eq(1), any());
        assertThat(gd.playerGraveyards.get(player1Id)).containsExactly(spell);
        assertThat(gd.playerManaPools.get(player1Id).getTotal()).isEqualTo(2);
        assertThat(gd.stack).isEmpty();
    }

    /** Lets player 1 cast a graveyard card through one permission alone, of kind {@code kind}. */
    private void permitGraveyardCast(GraveyardCastPermission.Kind kind) {
        lenient().when(castingPermissionService.graveyardCastPermissions(eq(gd), eq(player1Id), any()))
                .thenReturn(List.of(new GraveyardCastPermission(kind, null)));
    }

    private Card prepareFlashbackDiscardSpell() {
        Card spell = createInstant("Discard Flashback Spell", "{2}{R}");
        spell.addCastingCost(new com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost(null, null));
        spell.addSpellEffect(new DrawCardEffect(2));
        spell.addCastingOption(new FlashbackCast("{3}{R}"));
        gd.playerGraveyards.get(player1Id).add(spell);
        addMana(player1Id, ManaColor.RED, 1);
        addMana(player1Id, ManaColor.COLORLESS, 3);
        permitGraveyardCast(GraveyardCastPermission.Kind.FLASHBACK);
        when(castingPermissionService.isSpellCastingAllowed(gd, player1Id, spell)).thenReturn(true);
        return spell;
    }

    @Test
    void recastingCreatureClearsCountersGrantedToItsPreviousCast() {
        Card creature = createCreature("Recast creature", "{1}{G}");
        setHand(player1Id, List.of(creature));
        addMana(player1Id, ManaColor.GREEN, 2);
        gd.spellAdditionalEnterCounters.put(creature.getId(), 2);
        when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

        svc.playCard(gd, player1, CastRequest.forCard(0).build());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.spellAdditionalEnterCounters).doesNotContainKey(creature.getId());
    }

    @Test
    @DisplayName("Pays a non-X additional target cost")
    void paysAdditionalTargetCostForNonXSpell() {
        Card spell = createInstant("Strive Spell", "{W}");
        spell.setAdditionalManaCostPerExtraTarget("{2}{W}");
        spell.target(TargetFilters.creature(), 0, 99)
                .addSpellEffect(new DrawCardEffect());
        Permanent firstTarget = new Permanent(createCreature("First Target", "{1}"));
        Permanent secondTarget = new Permanent(createCreature("Second Target", "{1}"));
        gd.playerBattlefields.get(player1Id).add(firstTarget);
        gd.playerBattlefields.get(player1Id).add(secondTarget);
        setHand(player1Id, List.of(spell));
        addMana(player1Id, ManaColor.WHITE, 2);
        addMana(player1Id, ManaColor.COLORLESS, 2);
        when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

        svc.playCard(gd, player1, CastRequest.forCard(0).targetIds(List.of(firstTarget.getId(), secondTarget.getId()))
                .build());

        assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Adds target groups from a spliced spell to the host spell")
    void addsSplicedSpellTargetGroups() {
        Card host = createInstant("Arcane Host", "{1}");
        host.setSubtypes(List.of(CardSubtype.ARCANE));
        host.target(TargetFilters.creature()).addSpellEffect(new DrawCardEffect());

        Card spliced = createInstant("Spliced Spell", "{1}");
        spliced.target(TargetFilters.creature()).addSpellEffect(new DrawCardEffect());
        spliced.addStaticEffect(new SpliceEffect(CardSubtype.ARCANE, "{1}"));

        UUID firstTarget = UUID.randomUUID();
        UUID secondTarget = UUID.randomUUID();
        List<UUID> targetIds = List.of(firstTarget, secondTarget);
        setHand(player1Id, List.of(host, spliced));
        addMana(player1Id, ManaColor.COLORLESS, 3);
        when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

        svc.playCardWithSplice(gd, player1, 0, null, null, null, targetIds, List.of(1));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetIds()).containsExactlyElementsOf(targetIds);
        assertThat(gd.stack.getFirst().getCard().getTargetGroups()).hasSize(2);
        assertThat(gd.playerHands.get(player1Id)).containsExactly(spliced);
    }

    @Test
    @DisplayName("Allows an optional counter distribution to be cast with no targets")
    void allowsOptionalCounterDistributionWithNoTargets() {
        Card spell = createSorcery("Optional Counter Spell", "{2}{G}{G}");
        spell.target(TargetFilters.creatureYouControl(), 0, 4)
                .addSpellEffect(DistributeCountersAmongTargetsEffect.chosenAmongAnyNumberOfTargetCreatures(
                        CounterType.PLUS_ONE_PLUS_ONE, new Fixed(4), null));
        setHand(player1Id, List.of(spell));
        addMana(player1Id, ManaColor.GREEN, 4);
        when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));
        when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(4);

        svc.playCard(gd, player1, CastRequest.forCard(0).damageAssignments(Map.of()).build());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getDamageAssignments()).isEmpty();
    }

    @Test
    @DisplayName("Allows an Adventure with only optional targets to be cast without targets")
    void allowsAdventureWithNoOptionalTargets() {
        Card front = createCreature("Test Creature", "{4}{R}");
        Card adventure = createSorcery("Test Adventure", "{2}{R}");
        adventure.target(TargetFilters.creature(), 0, 2)
                .addSpellEffect(new CantBlockThisTurnEffect(Subjects.target()));
        front.setBackFaceCard(adventure);
        front.addCastingOption(new AdventureCast("{2}{R}"));
        setHand(player1Id, List.of(front));
        addMana(player1Id, ManaColor.RED, 2);
        addMana(player1Id, ManaColor.COLORLESS, 1);
        when(actionAvailabilityService.isCardPlayableWithDeclaredTargets(
                eq(gd), eq(player1Id), eq(adventure), any(ManaPool.class), eq(0))).thenReturn(true);

        svc.playCard(gd, player1, CastRequest.forCard(0).adventure(true).build());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetIds()).isEmpty();
    }

    @Test
    @DisplayName("The fullest cast casts an adventurer card as its Adventure when told to")
    void fullestCastCastsTheAdventure() {
        Card front = setUpAdventurerInHand();

        svc.playCard(gd, player1, CastRequest.forCard(0).adventure(true).build());

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.isCastWithAdventure()).isTrue();
            assertThat(entry.getCard().getName()).isEqualTo("Test Adventure");
        });
        assertThat(gd.playerHands.get(player1Id)).doesNotContain(front);
        assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
    }

    @Test
    @DisplayName("A cast forced onto an alternative cost it doesn't name casts an adventurer card as its Adventure")
    void forcedUnnamedAlternativeCostCastsTheAdventure() {
        setUpAdventurerInHand();

        svc.playCard(gd, player1, CastRequest.forCard(0).forceAlternateCost(true).build());

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.isCastWithAdventure()).isTrue());
        assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
    }

    private Card setUpAdventurerInHand() {
        Card front = createCreature("Test Creature", "{4}{R}");
        Card adventure = createSorcery("Test Adventure", "{2}{R}");
        adventure.addSpellEffect(DealDamageEffect.to(Subjects.you(), 1));
        front.setBackFaceCard(adventure);
        front.addCastingOption(new AdventureCast("{2}{R}"));
        setHand(player1Id, List.of(front));
        addMana(player1Id, ManaColor.RED, 2);
        addMana(player1Id, ManaColor.COLORLESS, 1);
        when(actionAvailabilityService.isCardPlayableWithDeclaredTargets(
                eq(gd), eq(player1Id), eq(adventure), any(ManaPool.class), eq(0))).thenReturn(true);
        return front;
    }

    private Card createCreature(String name, String manaCost) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost(manaCost);
        card.setPower(2);
        card.setToughness(2);
        return card;
    }

    private Card createLand(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.LAND);
        return card;
    }

    private Card createInstant(String name, String manaCost) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.INSTANT);
        card.setManaCost(manaCost);
        return card;
    }

    private Card createSorcery(String name, String manaCost) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.SORCERY);
        card.setManaCost(manaCost);
        return card;
    }

    private Card createEnchantment(String name, String manaCost) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ENCHANTMENT);
        card.setManaCost(manaCost);
        return card;
    }

    private Card createArtifact(String name, String manaCost) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ARTIFACT);
        card.setManaCost(manaCost);
        return card;
    }

    private void setHand(UUID playerId, List<Card> cards) {
        List<Card> hand = gd.playerHands.get(playerId);
        hand.clear();
        hand.addAll(cards);
    }

    private void addMana(UUID playerId, ManaColor color, int amount) {
        gd.playerManaPools.get(playerId).add(color, amount);
    }

    @Nested
    @DisplayName("Opponent-chosen targets")
    class OpponentChosenTargets {

        @Test
        @DisplayName("A cast stopped for an opponent's choice of its target holds every choice it announced")
        void stoppedCastHoldsItsAnnouncedChoices() {
            Card spell = createSorcery("Opponent Chooses", "{4}{W}");
            spell.addSpellEffect(new GainControlOfTargetEffect(Duration.PERMANENT, null, false, null, true, false));
            setHand(player1Id, List.of(spell));
            UUID convoker = UUID.randomUUID();
            UUID chosenObject = UUID.randomUUID();
            when(targetLegalityService.computeValidOpponentChosenTargetPlayers(gd, spell, player1Id, 0, false))
                    .thenReturn(List.of(player2Id));
            gd.announcedAlternativeCostId = "granted-discard";

            svc.playCard(gd, player1, CastRequest.forCard(0).targetId(player2Id).forceAlternateCost(true)
                    .convokeCreatureIds(List.of(convoker)).phyrexianLifeCount(2).kicked(true).buyback(true)
                    .pay(CostPayment.handCard(CostKey.alternativeCost(0), 1)).waterbendPaid(true)
                    .chosenAdditionalCostObjectId(chosenObject).giftPromised(true).build());

            assertThat(gd.interaction.permanentChoiceContext())
                    .isInstanceOfSatisfying(PermanentChoiceContext.OpponentChosenSpellTarget.class, context -> {
                        GameData.SpellCastReplay cast = context.cast();
                        assertThat(context.caster()).isSameAs(player1);
                        assertThat(cast.castCardId()).isEqualTo(spell.getId());
                        assertThat(cast.request().convokeCreatureIds()).containsExactly(convoker);
                        assertThat(cast.request().phyrexianLifeCount()).isEqualTo(2);
                        assertThat(cast.request().kicked()).isTrue();
                        assertThat(cast.request().buyback()).isTrue();
                        assertThat(cast.request().waterbendPaid()).isTrue();
                        assertThat(cast.request().chosenAdditionalCostObjectId()).isEqualTo(chosenObject);
                        assertThat(cast.request().payment(CostKey.alternativeCost(0)).handCardIndex())
                                .isEqualTo(1);
                        assertThat(cast.request().forceAlternateCost()).isTrue();
                        assertThat(cast.request().giftPromised()).isTrue();
                        assertThat(cast.alternativeCostId()).isEqualTo("granted-discard");
                    });
            assertThat(gd.playerHands.get(player1Id)).containsExactly(spell);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("An Adventure cast stops for an opponent's choice of the Adventure's target")
        void adventureCastStopsForTheAdventuresOpponentChosenTarget() {
            Card front = createCreature("Test Creature", "{4}{R}");
            Card adventure = createSorcery("Opponent Chooses", "{2}{R}");
            adventure.addSpellEffect(new GainControlOfTargetEffect(Duration.PERMANENT, null, false, null, true, false));
            front.setBackFaceCard(adventure);
            front.addCastingOption(new AdventureCast("{2}{R}"));
            setHand(player1Id, List.of(front));
            when(targetLegalityService.computeValidOpponentChosenTargetPlayers(gd, adventure, player1Id, 0, false))
                    .thenReturn(List.of(player2Id));

            svc.playCard(gd, player1, CastRequest.forCard(0).targetId(player2Id).adventure(true).build());

            assertThat(gd.interaction.permanentChoiceContext())
                    .isInstanceOfSatisfying(PermanentChoiceContext.OpponentChosenSpellTarget.class, context -> {
                        assertThat(context.cardToCast()).isSameAs(adventure);
                        assertThat(context.cast().request().adventure()).isTrue();
                    });
            assertThat(gd.playerHands.get(player1Id)).containsExactly(front);
            assertThat(gd.stack).isEmpty();
        }
    }

    @Nested
    @DisplayName("playCard validation")
    class PlayCardValidation {

        @Test
        @DisplayName("Throws when game is not running")
        void throwsWhenGameNotRunning() {
            gd.status = GameStatus.FINISHED;

            assertThatThrownBy(() -> svc.playCard(gd, player1, CastRequest.forCard(0).build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Game is not running");

            verifyNoInteractions(battlefieldEntryService, turnProgressionService, spellEvents);
        }

        @Test
        @DisplayName("Throws when card is not playable (insufficient mana)")
        void throwsWhenCardNotPlayable() {
            Card creature = createCreature("Expensive Creature", "{4}{G}{G}");
            setHand(player1Id, List.of(creature));
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of());

            assertThatThrownBy(() -> svc.playCard(gd, player1, CastRequest.forCard(0).build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Card is not playable");

            verifyNoInteractions(battlefieldEntryService, turnProgressionService, spellEvents);
        }

        @Test
        @DisplayName("Rejects an unpayable normal cost without changing the mana pool")
        void rejectsUnpayableNormalCostWithoutChangingManaPool() {
            Card spell = createInstant("Alternate Spell", "{R}");
            spell.addCastingOption(new AlternateHandCast(List.of(
                    new ExileCardsFromHandCastingCost(new CardColorPredicate(CardColor.RED), "red"))));
            setHand(player1Id, List.of(spell));
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            assertThatThrownBy(() -> svc.playCard(gd, player1, CastRequest.forCard(0).build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Not enough mana to pay spell");

            assertThat(gd.playerManaPools.get(player1Id).get(ManaColor.RED)).isZero();
            assertThat(gd.playerHands.get(player1Id)).containsExactly(spell);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Exiles every selected card for a multi-card hand alternate cost")
        void exilesMultipleCardsForAlternateCost() {
            Card spell = createSorcery("Multi-exile Spell", "{5}{W}{W}");
            AlternateHandCast alternate = new AlternateHandCast(List.of(
                    new ExileCardsFromHandCastingCost(new CardColorPredicate(CardColor.WHITE), "white", 2)));
            spell.addCastingOption(alternate);
            offersPrintedAlternativeCost(alternate);
            Card firstWhiteCard = createInstant("White Card One", "{W}");
            firstWhiteCard.setColor(CardColor.WHITE);
            firstWhiteCard.setColors(List.of(CardColor.WHITE));
            Card secondWhiteCard = createInstant("White Card Two", "{1}{W}");
            secondWhiteCard.setColor(CardColor.WHITE);
            secondWhiteCard.setColors(List.of(CardColor.WHITE));
            setHand(player1Id, List.of(spell, firstWhiteCard, secondWhiteCard));
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            svc.playCard(gd, player1, CastRequest.forCard(0).forceAlternateCost(true)
                    .pay(CostPayment.handCards(CostKey.alternativeCost(0), List.of(1, 2))).build());

            verify(exileService, times(2)).exileCard(eq(gd), eq(player1Id), any(Card.class));
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
        }

        @Test
        @DisplayName("Throws when graveyard card is not playable from graveyard")
        void throwsWhenGraveyardCardNotPlayable() {
            Card land = createLand("Test Land");
            gd.playerGraveyards.get(player1Id).add(land);
            when(gameQueryService.findGraveyardOwnerById(gd, land.getId())).thenReturn(player1Id);

            assertThatThrownBy(() -> svc.playGraveyardLand(gd, player1, land.getId(), 0))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Card is not playable from graveyard");
        }

        @Test
        @DisplayName("Applies spell-casting restrictions to graveyard spells")
        void appliesSpellCastingRestrictionsToGraveyardSpells() {
            Card instant = createInstant("Test Instant", "{R}");
            gd.playerGraveyards.get(player1Id).add(instant);
            var permission = mock(CastSpellsFromGraveyardPermission.class);
            when(castingPermissionService.findFilteredGraveyardPermission(gd, player1Id, instant))
                    .thenReturn(Optional.of(new CastingPermissionService.FilteredGraveyardPermission(
                            UUID.randomUUID(), permission)));
            when(castingPermissionService.isSpellCastingAllowed(gd, player1Id, instant)).thenReturn(false);
            permitGraveyardCast(GraveyardCastPermission.Kind.FILTERED_PERMISSION);

            assertThatThrownBy(() -> svc.playFlashbackSpell(gd, player1, CastRequest.forCard(0).build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Card is not playable");
        }
    }

    @Nested
    @DisplayName("Land casting")
    class LandCasting {

        @Test
        @DisplayName("Land bypasses the stack and enters battlefield directly")
        void landBypassesStack() {
            Card land = createLand("Test Plains");
            setHand(player1Id, List.of(land));
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            svc.playCard(gd, player1, CastRequest.forCard(0).build());

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
            verify(battlefieldEntryService).putLandOntoBattlefield(
                    eq(gd), eq(player1Id), any(Permanent.class), eq(Zone.HAND));
            verify(battlefieldEntryService).processLandETBEffects(eq(gd), eq(player1Id), eq(land));
            verify(gameLogService).append(eq(gd), any(GameLogEntry.class));
            verify(turnProgressionService).resolveAutoPass(gd);
        }

        @Test
        @DisplayName("Land increments landsPlayedThisTurn counter")
        void landIncrementsCounter() {
            Card land = createLand("Test Plains");
            setHand(player1Id, List.of(land));
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));
            int beforeCount = gd.landsPlayedThisTurn(player1Id);

            svc.playCard(gd, player1, CastRequest.forCard(0).build());

            assertThat(gd.landsPlayedThisTurn(player1Id)).isEqualTo(beforeCount + 1);
            // Land-play special action fires "when you play a land" triggers, not spell-cast ones
            assertThat(rulesEvents(gd)).anySatisfy(event -> assertThat(event)
                    .isEqualTo(new SpellEvent.LandPlayed(player1Id, land, Zone.HAND, null)));
            verify(spellEvents, never()).cast(any(), any(), any());
            verify(spellEvents, never()).cast(any(), any(), any(), anyBoolean());
        }

        @Test
        @DisplayName("Land played from a graveyard is marked for graveyard-entry triggers")
        void graveyardLandIsMarkedAsEnteringFromGraveyard() {
            Card land = createLand("Test Plains");
            gd.playerGraveyards.get(player1Id).add(land);
            when(gameQueryService.findGraveyardOwnerById(gd, land.getId())).thenReturn(player1Id);
            when(actionAvailabilityService.canPlayGraveyardLand(eq(gd), eq(player1Id), any(Card.class), eq(player1Id)))
                    .thenReturn(true);

            svc.playGraveyardLand(gd, player1, land.getId(), 0);

            ArgumentCaptor<Permanent> permanentCaptor = ArgumentCaptor.forClass(Permanent.class);
            verify(battlefieldEntryService).putLandOntoBattlefield(
                    eq(gd), eq(player1Id), permanentCaptor.capture(), eq(Zone.GRAVEYARD));
            assertThat(permanentCaptor.getValue().getEnteredFromGraveyardOwnerId()).isEqualTo(player1Id);
        }
    }

    @Nested
    @DisplayName("Creature casting")
    class CreatureCasting {

        @Test
        @DisplayName("Creature spell goes on the stack")
        void creatureGoesOnStack() {
            Card creature = createCreature("Test Bear", "{1}{G}");
            setHand(player1Id, List.of(creature));
            addMana(player1Id, ManaColor.GREEN, 2);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            svc.playCard(gd, player1, CastRequest.forCard(0).build());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
            assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Test Bear");
            verify(gameLogService).append(eq(gd), any(GameLogEntry.class));
            verify(mutationCoordinator).invalidateAllPlayerViews(gd);
            verify(spellEvents).cast(eq(gd), eq(creature), eq(player1Id), eq(Zone.HAND), isNull(), anyBoolean());
            verify(targetTriggers).checkBecomesTargetOfSpellTriggers(gd);
            verify(turnProgressionService).resolveAutoPass(gd);
        }

        @Test
        @DisplayName("Creature casting removes card from hand")
        void creatureRemovedFromHand() {
            Card creature = createCreature("Test Bear", "{1}{G}");
            setHand(player1Id, List.of(creature));
            addMana(player1Id, ManaColor.GREEN, 2);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            svc.playCard(gd, player1, CastRequest.forCard(0).build());

            assertThat(gd.playerHands.get(player1Id)).isEmpty();
        }

        @Test
        @DisplayName("Creature casting pays mana cost")
        void creaturePaysMana() {
            Card creature = createCreature("Test Bear", "{1}{G}");
            setHand(player1Id, List.of(creature));
            addMana(player1Id, ManaColor.GREEN, 2);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            svc.playCard(gd, player1, CastRequest.forCard(0).build());

            ManaPool pool = gd.playerManaPools.get(player1Id);
            assertThat(pool.getTotal()).isEqualTo(0);
        }

        @Test
        @DisplayName("Casting a creature announces it as cast once (the turn history counts the cast)")
        void creatureIncrementsSpellCount() {
            Card creature = createCreature("Test Bear", "{1}{G}");
            setHand(player1Id, List.of(creature));
            addMana(player1Id, ManaColor.GREEN, 2);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            svc.playCard(gd, player1, CastRequest.forCard(0).build());

            assertThat(castAnnouncements()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("ETB-only targeting")
    class EtbOnlyTargeting {

        @Test
        @DisplayName("Creature with ETB targeting can be cast without a target")
        void creatureWithEtbCanBeCastWithoutTarget() {
            Card creature = createCreature("Sparkmage", "{1}{R}");
            creature.addTrigger(Triggers.enters(ObjectRelation.THIS), DealDamageEffect.toAnyTarget(1));
            setHand(player1Id, List.of(creature));
            addMana(player1Id, ManaColor.RED, 2);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            svc.playCard(gd, player1, CastRequest.forCard(0).build());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
            assertThat(gd.stack.getLast().getTargetId()).isNull();
        }

        @Test
        @DisplayName("Creature with ETB targeting rejects a target named while casting")
        void creatureWithEtbRejectsCastTimeTarget() {
            Card creature = createCreature("Sparkmage", "{1}{R}");
            creature.addTrigger(Triggers.enters(ObjectRelation.THIS), DealDamageEffect.toAnyTarget(1));
            setHand(player1Id, List.of(creature));
            addMana(player1Id, ManaColor.RED, 2);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            // The ETB ability chooses its target as it is put on the stack (CR 603.3d).
            assertThatThrownBy(() -> svc.playCard(gd, player1, CastRequest.forCard(0).targetId(player2Id).build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("choose their targets when they trigger");
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Sorcery with spell-level targeting validates hexproof at cast time")
        void sorceryWithSpellTargetingValidatesHexproof() {
            Card sorcery = createSorcery("Test Burn", "{R}");
            sorcery.addSpellEffect(DealDamageEffect.toAnyTarget(3));
            setHand(player1Id, List.of(sorcery));
            addMana(player1Id, ManaColor.RED, 1);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            svc.playCard(gd, player1, CastRequest.forCard(0).targetId(player2Id).build());

            // validateSpellTargeting is called with needsTarget=true (spell-level targeting)
            verify(targetLegalityService).validateSpellTargeting(
                    eq(gd), eq(sorcery), anyList(), eq(player2Id), any(), eq(player1Id), eq(true), anyInt(), eq(false), eq(false), eq(false));
        }

        @Test
        @DisplayName("Target-based predicate cost reduction applies to the chosen targets")
        void targetPredicateCostReductionAppliesToChosenControlledFirstTarget() {
            Card sorcery = createSorcery("Test Stomp", "{2}{G}");
            sorcery.target(2, 2);
            var predicate = new PermanentHasSubtypePredicate(CardSubtype.DINOSAUR);
            sorcery.addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                    TargetPredicates.permanents(predicate), 2));
            setHand(player1Id, List.of(sorcery));
            addMana(player1Id, ManaColor.GREEN, 1);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            Permanent dinosaur = new Permanent(createCreature("Dinosaur", "{1}{G}"));
            Permanent opponentCreature = new Permanent(createCreature("Bear", "{1}{G}"));
            gd.playerBattlefields.get(player1Id).add(dinosaur);
            gd.playerBattlefields.get(player2Id).add(opponentCreature);

            when(castingCostService.computeTargetBasedCostReduction(
                    gd, player1Id, sorcery, List.of(dinosaur.getId(), opponentCreature.getId()))).thenReturn(2);

            svc.playCard(gd, player1, CastRequest.forCard(0)
                    .targetIds(List.of(dinosaur.getId(), opponentCreature.getId())).build());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
        }

        @Test
        void coloredCostPaymentUsesChosenCreatureTarget() {
            Card instant = createInstant("Reduced removal", "{1}{B}");
            instant.target(1, 1);
            setHand(player1Id, List.of(instant));
            addMana(player1Id, ManaColor.COLORLESS, 1);
            Permanent creature = new Permanent(createCreature("Bear", "{1}{G}"));
            gd.playerBattlefields.get(player2Id).add(creature);
            List<UUID> targets = List.of(creature.getId());
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));
            when(castingCostService.applyColoredManaCostReductions(
                    eq(gd), eq(player1Id), eq(instant), any(ManaCost.class), eq(targets)))
                    .thenReturn(new ManaCost("{1}"));

            svc.playCard(gd, player1, CastRequest.forCard(0).targetId(creature.getId()).targetIds(targets).build());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
        }

        @Test
        @DisplayName("Target-based predicate cost reduction applies to a matching target")
        void targetPredicateCostReductionAppliesToMatchingFirstTarget() {
            Card instant = createInstant("Test Response", "{4}{W}");
            instant.target(1, 1);
            var predicate = new PermanentIsTappedPredicate();
            instant.addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                    TargetPredicates.permanents(predicate), 3));
            setHand(player1Id, List.of(instant));
            addMana(player1Id, ManaColor.WHITE, 2);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            Permanent tappedCreature = new Permanent(createCreature("Bear", "{1}{G}"));
            tappedCreature.tap();
            gd.playerBattlefields.get(player2Id).add(tappedCreature);

            when(castingCostService.computeTargetBasedCostReduction(
                    gd, player1Id, instant, List.of(tappedCreature.getId()))).thenReturn(3);

            svc.playCard(gd, player1, CastRequest.forCard(0).targetIds(List.of(tappedCreature.getId())).build());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
        }

        @Test
        @DisplayName("Target-based stack spell cost reduction applies to the chosen spell target")
        void targetStackEntryCostReductionAppliesToChosenFirstTarget() {
            Card instant = createInstant("Test Brush Off", "{2}{U}{U}");
            instant.target(1, 1);
            var predicate = new com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate(
                    java.util.Set.of(StackEntryType.INSTANT_SPELL, StackEntryType.SORCERY_SPELL));
            instant.addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                    TargetPredicates.spells(predicate), 2));
            setHand(player1Id, List.of(instant));
            addMana(player1Id, ManaColor.BLUE, 2);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            Card targetInstant = createInstant("Target Bolt", "{R}");
            StackEntry targetEntry = new StackEntry(
                    StackEntryType.INSTANT_SPELL, targetInstant, player2Id, "Target Bolt", List.of(), 0, null, null);
            gd.stack.add(targetEntry);

            when(castingCostService.computeTargetBasedCostReduction(
                    gd, player1Id, instant, List.of(targetInstant.getId()))).thenReturn(2);

            svc.playCard(gd, player1, CastRequest.forCard(0).targetIds(List.of(targetInstant.getId())).build());

            assertThat(gd.stack).hasSize(2);
            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
        }

        @Test
        @DisplayName("Instant with spell-level targeting validates hexproof at cast time")
        void instantWithSpellTargetingValidatesHexproof() {
            Card instant = createInstant("Test Bolt", "{R}");
            instant.addSpellEffect(DealDamageEffect.toAnyTarget(3));
            setHand(player1Id, List.of(instant));
            addMana(player1Id, ManaColor.RED, 1);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            svc.playCard(gd, player1, CastRequest.forCard(0).targetId(player2Id).build());

            // validateSpellTargeting is called with needsTarget=true (spell-level targeting)
            verify(targetLegalityService).validateSpellTargeting(
                    eq(gd), eq(instant), anyList(), eq(player2Id), any(), eq(player1Id), eq(true), anyInt(), eq(false), eq(false), eq(false));
        }
    }

    @Nested
    @DisplayName("Instant casting")
    class InstantCasting {

        @Test
        @DisplayName("Instant goes on the stack as INSTANT_SPELL")
        void instantGoesOnStack() {
            Card instant = createInstant("Test Bolt", "{R}");
            instant.addSpellEffect(DealDamageEffect.toAnyTarget(3));
            setHand(player1Id, List.of(instant));
            addMana(player1Id, ManaColor.RED, 1);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            svc.playCard(gd, player1, CastRequest.forCard(0).targetId(player2Id).build());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.INSTANT_SPELL);
            verify(targetLegalityService).validateSpellTargeting(
                    eq(gd), eq(instant), anyList(), eq(player2Id), any(), eq(player1Id), anyBoolean(), anyInt(), eq(false), eq(false), eq(false));
            verify(spellEvents).cast(eq(gd), eq(instant), eq(player1Id), eq(Zone.HAND), isNull(), anyBoolean());
            verify(turnProgressionService).resolveAutoPass(gd);
        }

        @Test
        @DisplayName("Instant carries its spell effects on the stack entry")
        void instantCarriesEffects() {
            Card instant = createInstant("Test Bolt", "{R}");
            instant.addSpellEffect(DealDamageEffect.toAnyTarget(3));
            setHand(player1Id, List.of(instant));
            addMana(player1Id, ManaColor.RED, 1);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            svc.playCard(gd, player1, CastRequest.forCard(0).targetId(player2Id).build());

            assertThat(gd.stack.getLast().getEffectsToResolve()).hasSize(1);
            assertThat(gd.stack.getLast().getEffectsToResolve().get(0)).isInstanceOf(DealDamageEffect.class);
        }

        @Test
        @DisplayName("Zero per-target life cost is not gated on the life total")
        void zeroPerTargetLifeCostIsNotGatedOnLifeTotal() {
            Card instant = createInstant("Test Bolt", "{R}");
            instant.addSpellEffect(DealDamageEffect.toAnyTarget(3));
            setHand(player1Id, List.of(instant));
            addMana(player1Id, ManaColor.RED, 1);
            // CR 119.4 gates only payments greater than 0 on the life total, so a card with no
            // per-target life cost stays castable whatever the caster's life is. A negative total
            // is the only setup that exposes an ungated `cost > life` check — at 0 life the
            // comparison `0 > 0` is already false — and it is reachable in play, since
            // Phyrexian Unlife and Platinum Angel both stop the CR 704.5a loss.
            gd.playerLifeTotals.put(player1Id, -8);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            svc.playCard(gd, player1, CastRequest.forCard(0).targetId(player2Id).build());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.getLife(player1Id)).isEqualTo(-8);
        }

        @Test
        @DisplayName("Per-target life cost above the life total makes the cast illegal")
        void perTargetLifeCostAboveLifeTotalRejectsCast() {
            Card instant = createInstant("Test Purge", "{R}");
            instant.setAdditionalLifeCostPerTarget(3);
            instant.target(0, 99);
            instant.addSpellEffect(DestroyTargetPermanentEffect.eachTarget());
            setHand(player1Id, List.of(instant));
            addMana(player1Id, ManaColor.RED, 1);
            gd.playerLifeTotals.put(player1Id, 5);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            Permanent first = new Permanent(createCreature("Bear", "{1}{G}"));
            Permanent second = new Permanent(createCreature("Elk", "{1}{G}"));
            gd.playerBattlefields.get(player2Id).add(first);
            gd.playerBattlefields.get(player2Id).add(second);

            assertThatThrownBy(() -> svc.playCard(gd, player1, CastRequest.forCard(0)
                    .targetIds(List.of(first.getId(), second.getId())).build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough life");

            // CR 601.2h: the rejected cast leaves the game state untouched.
            assertThat(gd.stack).isEmpty();
            assertThat(gd.getLife(player1Id)).isEqualTo(5);
            assertThat(gd.playerHands.get(player1Id)).hasSize(1);
            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isEqualTo(1);
        }

        @Test
        @DisplayName("Per-target life cost equal to the life total is payable")
        void perTargetLifeCostEqualToLifeTotalIsPaid() {
            Card instant = createInstant("Test Purge", "{R}");
            instant.setAdditionalLifeCostPerTarget(3);
            instant.target(0, 99);
            instant.addSpellEffect(DestroyTargetPermanentEffect.eachTarget());
            setHand(player1Id, List.of(instant));
            addMana(player1Id, ManaColor.RED, 1);
            // CR 119.4 allows the payment when the life total is greater than or equal to it,
            // so paying the last 6 life is legal; losing at 0 is a separate state-based action.
            gd.playerLifeTotals.put(player1Id, 6);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));
            when(gameQueryService.canPlayerLoseLife(gd, player1Id)).thenReturn(true);

            Permanent first = new Permanent(createCreature("Bear", "{1}{G}"));
            Permanent second = new Permanent(createCreature("Elk", "{1}{G}"));
            gd.playerBattlefields.get(player2Id).add(first);
            gd.playerBattlefields.get(player2Id).add(second);

            svc.playCard(gd, player1, CastRequest.forCard(0).targetIds(List.of(first.getId(), second.getId())).build());

            assertThat(gd.stack).hasSize(1);
            verify(lifeSupport).applyLifePayment(gd, player1Id, 6, "Test Purge");
        }

        @Test
        @DisplayName("An overloaded spell with a declared target group is cast with no target")
        void overloadedSpellWithTargetGroupNeedsNoTarget() {
            Card instant = createInstant("Test Charge", "{R}");
            instant.addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{2}{R}"))));
            instant.addSpellEffect(new ConditionalReplacementEffect(
                    new Overloaded(),
                    BoostEffect.target(2, 0),
                    BoostEffect.creaturesYouControl(2, 0)));
            instant.target(TargetFilters.creatureYouControl());
            setHand(player1Id, List.of(instant));
            addMana(player1Id, ManaColor.RED, 3);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            svc.playCardWithOverload(gd, player1, 0, null);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().isOverloaded()).isTrue();
            assertThat(gd.stack.getLast().getTargetId()).isNull();
        }
    }

    @Nested
    @DisplayName("Sorcery casting")
    class SorceryCasting {

        @Test
        @DisplayName("Sorcery goes on the stack as SORCERY_SPELL")
        void sorceryGoesOnStack() {
            Card sorcery = createSorcery("Test Draw", "{U}");
            sorcery.addSpellEffect(new DrawCardEffect(2));
            setHand(player1Id, List.of(sorcery));
            addMana(player1Id, ManaColor.BLUE, 1);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            svc.playCard(gd, player1, CastRequest.forCard(0).build());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
            verify(spellEvents).cast(eq(gd), eq(sorcery), eq(player1Id), eq(Zone.HAND), isNull(), anyBoolean());
            verify(turnProgressionService).resolveAutoPass(gd);
        }
    }

    @Nested
    @DisplayName("Enchantment casting")
    class EnchantmentCasting {

        @Test
        @DisplayName("Enchantment goes on the stack as ENCHANTMENT_SPELL")
        void enchantmentGoesOnStack() {
            Card enchantment = createEnchantment("Test Enchantment", "{1}{W}");
            setHand(player1Id, List.of(enchantment));
            addMana(player1Id, ManaColor.WHITE, 2);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            svc.playCard(gd, player1, CastRequest.forCard(0).build());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.ENCHANTMENT_SPELL);
            verify(spellEvents).cast(eq(gd), eq(enchantment), eq(player1Id), eq(Zone.HAND), isNull(), anyBoolean());
            verify(turnProgressionService).resolveAutoPass(gd);
        }
    }

    @Nested
    @DisplayName("Artifact casting")
    class ArtifactCasting {

        @Test
        @DisplayName("Artifact goes on the stack as ARTIFACT_SPELL")
        void artifactGoesOnStack() {
            Card artifact = createArtifact("Test Artifact", "{2}");
            setHand(player1Id, List.of(artifact));
            addMana(player1Id, ManaColor.COLORLESS, 2);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            svc.playCard(gd, player1, CastRequest.forCard(0).build());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.ARTIFACT_SPELL);
            verify(spellEvents).cast(eq(gd), eq(artifact), eq(player1Id), eq(Zone.HAND), isNull(), anyBoolean());
            verify(turnProgressionService).resolveAutoPass(gd);
        }
    }

    @Nested
    @DisplayName("X-cost spells")
    class XCostSpells {

        @Test
        @DisplayName("Throws when X value is negative")
        void throwsForNegativeX() {
            Card xSpell = createInstant("Test X Spell", "{X}{R}");
            xSpell.addSpellEffect(DealDamageEffect.toAnyTarget(0));
            setHand(player1Id, List.of(xSpell));
            addMana(player1Id, ManaColor.RED, 5);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            assertThatThrownBy(() -> svc.playCard(gd, player1, CastRequest.forCard(0).xValue(-1).targetId(player2Id)
                    .build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("X value cannot be negative");
        }

        @Test
        @DisplayName("Throws when not enough mana for X cost")
        void throwsWhenNotEnoughManaForX() {
            Card xSpell = createInstant("Test X Spell", "{X}{R}");
            xSpell.addSpellEffect(DealDamageEffect.toAnyTarget(0));
            setHand(player1Id, List.of(xSpell));
            addMana(player1Id, ManaColor.RED, 3);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            // Have 3 red mana: 1R for base cost, leaves 2 for X. Asking for X=3 should fail
            assertThatThrownBy(() -> svc.playCard(gd, player1, CastRequest.forCard(0).xValue(3).targetId(player2Id)
                    .build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough mana");
        }

        @Test
        @DisplayName("Applies an optional hand-exile reduction to an X spell")
        void appliesHandExileReductionToXSpell() {
            Card xSpell = createInstant("Test X Spell", "{X}{U}");
            xSpell.addCastingCost(ExileCardFromHandCost.anyNumber(
                            new CardColorPredicate(CardColor.BLUE), 2));
            Card blueCard = createInstant("Blue Card", "{U}");
            blueCard.setColor(CardColor.BLUE);
            setHand(player1Id, List.of(xSpell, blueCard));
            addMana(player1Id, ManaColor.BLUE, 1);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));
            when(predicateEvaluationService.matchesCardPredicate(any(Card.class), any(), any(), any())).thenReturn(true);

            svc.playCard(gd, player1, CastRequest.forCard(0).xValue(2)
                    .pay(CostPayment.handCards(CostKey.additional(0), List.of(1))).build());

            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
            assertThat(gd.playerHands.get(player1Id)).isEmpty();
            assertThat(gd.exiledCards).extracting(exiled -> exiled.card().getName())
                    .containsExactly("Blue Card");
            assertThat(gd.stack).hasSize(1);
        }
    }

    @Nested
    @DisplayName("Modal spells (ChooseOneEffect)")
    class ModalSpells {

        @Test
        @DisplayName("Throws when mode index is out of range")
        void throwsForInvalidMode() {
            Card modal = createSorcery("Test Modal", "{U}");
            modal.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Draw a card", new DrawCardEffect(1)),
                    new ChooseOneEffect.ChooseOneOption("Deal 2 damage", DealDamageEffect.toAnyTarget(2))
            )));
            setHand(player1Id, List.of(modal));
            addMana(player1Id, ManaColor.BLUE, 1);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            // Mode index 5 is out of bounds (0 and 1 are valid)
            assertThatThrownBy(() -> svc.playCard(gd, player1, CastRequest.forCard(0).xValue(5).build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Invalid mode index: 5");
        }

        @Test
        @DisplayName("Looks up the alternative costs of the back face a modal double-faced card is cast as")
        void looksUpAlternativeCostsOfTheBackFaceCast() {
            Card front = createCreature("Front Face", "{1}{W}{B}{B}");
            Card back = createSorcery("Back Face", "{6}{B}{R}");
            front.setBackFaceCard(back);
            front.setModalDoubleFaced(true);
            front.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Front Face", List.of()),
                    new ChooseOneEffect.ChooseOneOption("Back Face", List.of()))));
            setHand(player1Id, List.of(front));
            gd.announcedAlternativeCostId = "granted-blitz";

            assertThatThrownBy(() -> svc.playCard(gd, player1, CastRequest.forCard(0).xValue(1).build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Card does not have that alternative cost");

            verify(gameQueryService).handAlternativeCosts(eq(gd), eq(player1Id),
                    argThat(card -> card.getName().equals("Back Face") && card.getId().equals(front.getId())),
                    eq(1));
        }

        @Test
        @DisplayName("Casts a modal double-faced card's back face for free, its face choice not counting as X")
        void castsTheBackFaceForFree() {
            Card front = createCreature("Front Face", "{1}{W}");
            Card back = createSorcery("Back Face", "{6}{B}{R}");
            front.setBackFaceCard(back);
            front.setModalDoubleFaced(true);
            front.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Front Face", List.of()).withManaCost("{1}{W}"),
                    new ChooseOneEffect.ChooseOneOption("Back Face", List.of()).withManaCost("{6}{B}{R}"))));
            setHand(player1Id, List.of(front));
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));
            ArgumentMatcher<Card> backFaceAsTheCard = card -> card.getName().equals("Back Face")
                    && card.getId().equals(front.getId());
            lenient().when(castingCostService.hasAlternativeZeroCostFromBattlefield(
                    eq(gd), eq(player1Id), argThat(backFaceAsTheCard))).thenReturn(true);
            lenient().when(castingCostService.hasAlternativeZeroCostFromBattlefield(
                    eq(gd), eq(player1Id), argThat(backFaceAsTheCard), any(Zone.class))).thenReturn(true);
            lenient().when(castingCostService.consumeFreeCastFromBattlefield(
                    eq(gd), eq(player1Id), argThat(backFaceAsTheCard), any(Zone.class))).thenReturn(true);

            svc.playCard(gd, player1, CastRequest.forCard(0).xValue(1).build());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Back Face");
            verify(castingCostService).consumeFreeCastFromBattlefield(
                    eq(gd), eq(player1Id), argThat(backFaceAsTheCard), eq(Zone.HAND));
        }

        @Test
        @DisplayName("Unwraps chosen mode effect into stack entry")
        void unwrapsChosenMode() {
            Card modal = createSorcery("Test Modal", "{U}");
            modal.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Draw a card", new DrawCardEffect(1)),
                    new ChooseOneEffect.ChooseOneOption("Draw two cards", new DrawCardEffect(2))
            )));
            setHand(player1Id, List.of(modal));
            addMana(player1Id, ManaColor.BLUE, 1);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            // Choose mode 1 (second option)
            svc.playCard(gd, player1, CastRequest.forCard(0).xValue(1).build());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getEffectsToResolve()).hasSize(1);
            assertThat(gd.stack.getLast().getEffectsToResolve().get(0)).isInstanceOf(DrawCardEffect.class);
            DrawCardEffect effect = (DrawCardEffect) gd.stack.getLast().getEffectsToResolve().get(0);
            assertThat(effect.amount()).isEqualTo(new Fixed(2));
        }

        @Test
        @DisplayName("Pays the additional cost from the chosen modal mode")
        void paysAdditionalCostFromChosenMode() {
            Card modal = createInstant("Test Modal Sacrifice", "{2}{R}");
            modal.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Sacrifice and draw", List.of(
                            SacrificePermanentCost.creature().trackingPower(), new DrawCardEffect(1))),
                    new ChooseOneEffect.ChooseOneOption("Draw", new DrawCardEffect(1))
            )));
            Permanent creature = new Permanent(createCreature("Sacrifice Creature", "{1}"));
            gd.playerBattlefields.get(player1Id).add(creature);
            setHand(player1Id, List.of(modal));
            addMana(player1Id, ManaColor.RED, 1);
            addMana(player1Id, ManaColor.COLORLESS, 2);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));
            when(gameQueryService.findPermanentById(gd, creature.getId())).thenReturn(creature);
            when(gameQueryService.findPermanentController(gd, creature.getId())).thenReturn(player1Id);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(creature), any())).thenReturn(true);
            when(gameQueryService.getEffectivePower(gd, creature)).thenReturn(2);
            when(permanentRemovalService.departToGraveyard(eq(gd), eq(creature), any(), any())).thenReturn(true);

            svc.playCard(gd, player1, CastRequest.forCard(0)
                    .pay(CostPayment.permanent(CostKey.additional(0), creature.getId())).build());

            verify(permanentRemovalService).departToGraveyard(eq(gd), eq(creature),
                eq(com.github.laxika.magicalvibes.model.DepartureIntent.sacrifice(creature.getId())), any());
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getXValue()).isEqualTo(2);
        }

        @Test
        @DisplayName("Dispatches divided damage from the selected modal mode")
        void dispatchesDividedDamageFromSelectedMode() {
            DealDividedDamageEffect damage = DealDividedDamageEffect.chosenAmongAnyTargets(2);
            Card modal = createInstant("Test Split", "{1}{R}");
            modal.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption(
                            "Fire",
                            List.<CardEffect>of(damage),
                            null, null, 1, 2, false, null
                    ).withManaCost("{1}{R}"),
                    new ChooseOneEffect.ChooseOneOption("Ice", new DrawCardEffect(1))
            )));
            setHand(player1Id, List.of(modal));
            addMana(player1Id, ManaColor.RED, 1);
            addMana(player1Id, ManaColor.COLORLESS, 1);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            svc.playCard(gd, player1, CastRequest.forCard(0).targetIds(List.of(player2Id))
                    .damageAssignments(Map.of(player2Id, 2)).build());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getDamageAssignments())
                    .containsExactlyEntriesOf(Map.of(player2Id, 2));
            assertThat(gd.stack.getLast().getEffectsToResolve()).containsExactly(damage);
        }
    }

    @Nested
    @DisplayName("Convoke")
    class Convoke {

        @Test
        @DisplayName("Throws when convoke creature not found on battlefield")
        void throwsWhenConvokeCreatureNotFound() {
            Card creature = createCreature("Convoke Creature", "{3}{G}");
            creature.setKeywords(EnumSet.of(Keyword.CONVOKE));
            setHand(player1Id, List.of(creature));
            addMana(player1Id, ManaColor.GREEN, 4);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            UUID fakeCreatureId = UUID.randomUUID();

            assertThatThrownBy(() -> svc.playCard(gd, player1, CastRequest.forCard(0)
                    .convokeCreatureIds(List.of(fakeCreatureId)).build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Convoke creature not found on your battlefield");
        }

        @Test
        @DisplayName("Throws when convoke creature is already tapped")
        void throwsWhenConvokeCreatureTapped() {
            Card convokeCard = createCreature("Convoke Beast", "{3}{G}");
            convokeCard.setKeywords(EnumSet.of(Keyword.CONVOKE));
            Card tapper = createCreature("Tapped Helper", "{G}");
            Permanent tapperPerm = new Permanent(tapper);
            tapperPerm.tap();
            gd.playerBattlefields.get(player1Id).add(tapperPerm);

            setHand(player1Id, List.of(convokeCard));
            addMana(player1Id, ManaColor.GREEN, 4);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));
            when(gameQueryService.isCreature(eq(gd), any(Permanent.class))).thenReturn(true);

            assertThatThrownBy(() -> svc.playCard(gd, player1, CastRequest.forCard(0)
                    .convokeCreatureIds(List.of(tapperPerm.getId())).build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("is already tapped");
        }

        @Test
        @DisplayName("Convoke taps creatures and reduces mana cost")
        void convokeTapsCreatures() {
            Card convokeCard = createCreature("Convoke Beast", "{3}{G}");
            convokeCard.setKeywords(EnumSet.of(Keyword.CONVOKE));

            // Put a green creature on the battlefield to tap for convoke
            Card helper = createCreature("Green Helper", "{1}{G}");
            helper.setColor(CardColor.GREEN);
            Permanent helperPerm = new Permanent(helper);
            gd.playerBattlefields.get(player1Id).add(helperPerm);
            UUID helperId = helperPerm.getId();

            setHand(player1Id, List.of(convokeCard));
            // {3}{G} cost, 1 creature convokes for G, so we need 3 mana total (instead of 4)
            addMana(player1Id, ManaColor.GREEN, 3);
            // Card not playable without convoke, but playable with 1 convoke creature
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of());
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id, 1)).thenReturn(List.of(0));
            when(castingCostService.getCastCostModifier(
                    gd, player1Id, convokeCard, 0, null, false, false)).thenReturn(0);
            when(gameQueryService.isCreature(eq(gd), any(Permanent.class))).thenReturn(true);

            svc.playCard(gd, player1, CastRequest.forCard(0).convokeCreatureIds(List.of(helperId)).build());

            // Verify creature was tapped
            Permanent helperResult = gd.playerBattlefields.get(player1Id).stream()
                    .filter(p -> p.getId().equals(helperId))
                    .findFirst().orElse(null);
            assertThat(helperResult).isNotNull();
            assertThat(helperResult.isTapped()).isTrue();

            // Verify spell went on stack
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
            assertThat(rulesEvents(gd)).anyMatch(TapEvent.BecameTapped.class::isInstance);
            verify(spellEvents).cast(eq(gd), eq(convokeCard), eq(player1Id),
                    eq(Zone.HAND), isNull(), anyBoolean());
            verify(turnProgressionService).resolveAutoPass(gd);
        }
    }

    @Nested
    @DisplayName("Improvise")
    class Improvise {

        @Test
        @DisplayName("Improvise taps artifacts and reduces generic mana cost")
        void improviseTapsArtifacts() {
            Card improviseCard = createCreature("Improvise Beast", "{5}{U}");
            improviseCard.setKeywords(EnumSet.of(Keyword.IMPROVISE));
            Card helper = createArtifact("Artifact Helper", "{2}");
            Permanent helperPerm = new Permanent(helper);
            gd.playerBattlefields.get(player1Id).add(helperPerm);

            setHand(player1Id, List.of(improviseCard));
            addMana(player1Id, ManaColor.BLUE, 5);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of());
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id, 1)).thenReturn(List.of(0));
            when(castingCostService.getCastCostModifier(
                    gd, player1Id, improviseCard, 0, null, false, false)).thenReturn(0);
            when(gameQueryService.isArtifact(eq(gd), any(Permanent.class))).thenReturn(true);
            when(gameQueryService.isCreature(eq(gd), any(Permanent.class))).thenReturn(false);

            svc.playCard(gd, player1, CastRequest.forCard(0).convokeCreatureIds(List.of(helperPerm.getId())).build());

            assertThat(helperPerm.isTapped()).isTrue();
            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
            assertThat(gd.stack).hasSize(1);
        }
    }

    @Nested
    @DisplayName("paySpellManaCost")
    class PaySpellManaCost {

        @Test
        @DisplayName("Refuses to pay a missing mana cost, which is unpayable, and spends no mana")
        void refusesToPayMissingManaCost() {
            Card card = createLand("Test Land");
            addMana(player1Id, ManaColor.GREEN, 2);

            assertThatThrownBy(() -> svc.paySpellManaCost(gd, player1Id, card, 0, List.of()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Not enough mana to pay spell");

            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isEqualTo(2);
        }

        @Test
        @DisplayName("Pays colored mana from pool")
        void paysColoredMana() {
            Card card = createCreature("Test Creature", "{1}{G}");
            addMana(player1Id, ManaColor.GREEN, 2);

            svc.paySpellManaCost(gd, player1Id, card, 0, List.of());

            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isEqualTo(0);
        }

        @Test
        @DisplayName("Pays X-cost from pool")
        void paysXCost() {
            Card card = createInstant("Test X Spell", "{X}{R}");
            addMana(player1Id, ManaColor.RED, 4);

            svc.paySpellManaCost(gd, player1Id, card, 3, List.of());

            // Paid {R} (base) + 3 (X) = 4 total
            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isEqualTo(0);
        }

        @Test
        @DisplayName("Does not add effective X to a fixed mana cost")
        void ignoresEffectiveXForFixedManaCost() {
            Card card = createInstant("Test Fixed Cost Spell", "{3}{U}");
            addMana(player1Id, ManaColor.BLUE, 4);

            svc.paySpellManaCost(gd, player1Id, card, 3, List.of());

            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
        }

        @Test
        @DisplayName("Pays X kicker cost from pool")
        void paysXKickerCost() {
            Card card = createCreature("Test Kicker Creature", "{4}{G}{G}");
            card.addStaticEffect(new KickerEffect("{X}"));
            setHand(player1Id, List.of(card));
            addMana(player1Id, ManaColor.GREEN, 9);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));

            svc.playCard(gd, player1, CastRequest.forCard(0).xValue(3).kicked(true).build());

            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().isKicked()).isTrue();
        }
    }

    @Nested
    @DisplayName("finishSpellCast")
    class FinishSpellCast {

        @Test
        @DisplayName("Announces the spell as cast from the hand (the turn history counts the cast)")
        void incrementsSpellCount() {
            Card dummy = createCreature("Dummy", "{G}");

            svc.finishSpellCast(gd, player1Id, player1,
                    gd.playerHands.get(player1Id), dummy);

            verify(gameLogService).append(eq(gd), any(GameLogEntry.class));
            verify(mutationCoordinator).invalidateAllPlayerViews(gd);
            verify(spellEvents).cast(eq(gd), eq(dummy), eq(player1Id), eq(Zone.HAND), isNull(), anyBoolean());
            verify(targetTriggers).checkBecomesTargetOfSpellTriggers(gd);
            verify(stateBasedActionService).performStateBasedActions(gd);
            verify(turnProgressionService).resolveAutoPass(gd);
        }

        @Test
        @DisplayName("Clears priorityPassedBy set")
        void clearsPriorityPassed() {
            gd.priorityPassedBy.add(player1Id);
            gd.priorityPassedBy.add(player2Id);

            svc.finishSpellCast(gd, player1Id, player1,
                    gd.playerHands.get(player1Id), createCreature("Dummy", "{G}"));

            assertThat(gd.priorityPassedBy).isEmpty();
        }

        @Test
        @DisplayName("Flushes pending mana-ability triggers to stack (CR 603.3)")
        void flushesPendingManaAbilityTriggers() {
            // Simulate a mana ability that deferred a trigger (e.g. Viridian Revel from Shrine sacrifice)
            var pendingTrigger = TestStackDoor.triggered(new Card(), player2Id, "Viridian Revel trigger", List.of(new DrawCardEffect(1)));
            gd.pendingManaAbilityTriggers.add(pendingTrigger);

            Card dummy = createCreature("Dummy", "{G}");
            svc.finishSpellCast(gd, player1Id, player1,
                    gd.playerHands.get(player1Id), dummy);

            // The spell is on the stack, plus the flushed trigger on top
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getDescription()).isEqualTo("Viridian Revel trigger");
            assertThat(gd.pendingManaAbilityTriggers).isEmpty();
        }

        @Test
        @DisplayName("No-op when no pending mana-ability triggers")
        void noOpWhenNoPendingManaAbilityTriggers() {
            assertThat(gd.pendingManaAbilityTriggers).isEmpty();

            Card dummy = createCreature("Dummy", "{G}");
            svc.finishSpellCast(gd, player1Id, player1,
                    gd.playerHands.get(player1Id), dummy);

            // Only verify the method completes normally without errors
            assertThat(gd.pendingManaAbilityTriggers).isEmpty();
            verify(spellEvents).cast(eq(gd), eq(dummy), eq(player1Id), eq(Zone.HAND), isNull(), anyBoolean());
        }
    }

    @Nested
    @DisplayName("playCardFromExile")
    class PlayCardFromExile {

        @BeforeEach
        void allowCastingAndLandPlays() {
            lenient().when(castingPermissionService.isSpellCastingAllowed(any(), any(), any())).thenReturn(true);
            lenient().when(castingPermissionService.canPlayLandNow(any(), any(), any())).thenReturn(true);
        }

        @Test
        @DisplayName("Throws when game is not running")
        void throwsWhenGameNotRunning() {
            gd.status = GameStatus.FINISHED;

            assertThatThrownBy(() -> svc.playCardFromExile(gd, player1, CastRequest.forCard(UUID.randomUUID()).build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Game is not running");
        }

        @Test
        @DisplayName("Throws when no exiled cards exist")
        void throwsWhenNoExiledCards() {
            gd.exiledCards.clear();

            assertThatThrownBy(() -> svc.playCardFromExile(gd, player1, CastRequest.forCard(UUID.randomUUID()).build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Card not found in exile");
        }

        @Test
        @DisplayName("Throws when player has no permission to play exiled card")
        void throwsWhenNoPermission() {
            Card exiledCard = createCreature("Exiled Creature", "{1}{G}");
            gd.addToExile(player1Id, exiledCard);

            assertThatThrownBy(() -> svc.playCardFromExile(gd, player1, CastRequest.forCard(exiledCard.getId())
                    .build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("No permission to play this exiled card");
        }

        @Test
        @DisplayName("Throws when card not found in exile")
        void throwsWhenCardNotInExile() {
            UUID fakeId = UUID.randomUUID();
            gd.grantExilePlayPermission(fakeId, player1Id, Duration.PERMANENT);
            // Add a dummy card to exile so the "no exiled cards" check passes
            gd.addToExile(player1Id, createCreature("Dummy Card", "{G}"));

            assertThatThrownBy(() -> svc.playCardFromExile(gd, player1, CastRequest.forCard(fakeId).build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Card not found in exile");
        }

        @Test
        @DisplayName("Land from exile goes directly onto battlefield")
        void landFromExileBypassesStack() {
            Card land = createLand("Exiled Plains");
            gd.addToExile(player1Id, land);
            gd.grantExilePlayPermission(land.getId(), player1Id, Duration.PERMANENT);
            when(castingPermissionService.exilePlayPermissionAdmits(gd, player1Id, land.getId(), land, false)).thenReturn(true);

            svc.playCardFromExile(gd, player1, CastRequest.forCard(land.getId()).build());

            assertThat(gd.stack).isEmpty();
            assertThat(gd.getPlayerExiledCards(player1Id)).isEmpty();
            assertThat(gd.exilePlayPermissionHolders()).doesNotContainKey(land.getId());
            verify(battlefieldEntryService).putLandOntoBattlefield(
                    eq(gd), eq(player1Id), any(Permanent.class), eq(Zone.EXILE));
            verify(battlefieldEntryService).processLandETBEffects(eq(gd), eq(player1Id), eq(land));
            verify(gameLogService).append(eq(gd), any(GameLogEntry.class));
            verify(turnProgressionService).resolveAutoPass(gd);
            // Land-play special action from exile fires land-play triggers, not spell-cast ones
            assertThat(rulesEvents(gd)).anySatisfy(event -> assertThat(event)
                    .isEqualTo(new SpellEvent.LandPlayed(player1Id, land, Zone.EXILE, null)));
            verify(spellEvents, never()).cast(any(), any(), any());
            verify(spellEvents, never()).cast(any(), any(), any(), anyBoolean());
        }

        @Test
        @DisplayName("Outside-game permission still requires the card to exist in the sideboard")
        void rejectsMissingSideboardCardWithOutsideGamePermission() {
            UUID missingCardId = UUID.randomUUID();
            gd.permitPlayFromOutsideGame("Wish", null, player1.getId(), List.of(missingCardId), false, false);

            assertThatThrownBy(() -> svc.playCardFromExile(gd, player1, CastRequest.forCard(missingCardId).build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Card not found outside the game");
        }

        @Test
        @DisplayName("A sideboard card without permission cannot be played")
        void rejectsSideboardCardWithoutPermission() {
            Card card = createCreature("Sideboard Bear", "{1}{G}");
            gd.playerSideboards.put(player1Id, List.of(card));

            assertThatThrownBy(() -> svc.playCardFromExile(gd, player1, CastRequest.forCard(card.getId()).build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("No permission to play this card from outside the game");
        }

        @Test
        @DisplayName("Creature from exile goes on stack and pays mana")
        void creatureFromExileGoesOnStack() {
            Card creature = createCreature("Exiled Bear", "{1}{G}");
            gd.addToExile(player1Id, creature);
            gd.grantExilePlayPermission(creature.getId(), player1Id, Duration.PERMANENT);
            when(castingPermissionService.exilePlayPermissionAdmits(gd, player1Id, creature.getId(), creature, false)).thenReturn(true);
            addMana(player1Id, ManaColor.GREEN, 2);

            svc.playCardFromExile(gd, player1, CastRequest.forCard(creature.getId()).build());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
            assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Exiled Bear");
            assertThat(gd.getPlayerExiledCards(player1Id)).isEmpty();
            assertThat(gd.exilePlayPermissionHolders()).doesNotContainKey(creature.getId());
            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isEqualTo(0);
            verify(gameLogService).append(eq(gd), any(GameLogEntry.class));
            verify(mutationCoordinator).invalidateAllPlayerViews(gd);
            verify(spellEvents).cast(eq(gd), eq(creature), eq(player1Id), eq(Zone.EXILE),
                    argThat(exiled -> exiled.card() == creature && player1Id.equals(exiled.ownerId())), eq(false));
            verify(targetTriggers).checkBecomesTargetOfSpellTriggers(gd);
            verify(turnProgressionService).resolveAutoPass(gd);
        }

        @Test
        @DisplayName("An exiled adventurer card cast as its Adventure goes on the stack as the card, paying the Adventure's cost")
        void adventureFromExileGoesOnStackAsTheCard() {
            Card creature = createCreature("Exiled Giant", "{2}{R}");
            creature.setBackFaceCard(createInstant("Little Stomp", "{R}"));
            creature.addCastingOption(new AdventureCast("{R}"));
            gd.addToExile(player1Id, creature);
            gd.grantExilePlayPermission(creature.getId(), player1Id, Duration.PERMANENT);
            when(castingPermissionService.exilePlayPermissionAdmits(eq(gd), eq(player1Id), eq(creature.getId()),
                    argThat(face -> "Little Stomp".equals(face.getName())), eq(true))).thenReturn(true);
            addMana(player1Id, ManaColor.RED, 1);

            svc.playCardFromExile(gd, player1, CastRequest.forCard(creature.getId()).adventure(true).build());

            StackEntry entry = gd.stack.getLast();
            assertThat(entry.getEntryType()).isEqualTo(StackEntryType.INSTANT_SPELL);
            assertThat(entry.getPhysicalCard()).isSameAs(creature);
            assertThat(entry.getDescription()).isEqualTo("Little Stomp");
            assertThat(entry.isCastWithAdventure()).isTrue();
            assertThat(gd.getPlayerExiledCards(player1Id)).isEmpty();
            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
        }

        @Test
        @DisplayName("An exiled modal double-faced card cast as its back face is that face on the stack, paying its cost")
        void modalDoubleFacedBackFaceFromExileGoesOnStackAsThatFace() {
            Card creature = createCreature("Exiled God", "{2}{W}{W}");
            creature.setBackFaceCard(createArtifact("Exiled Sword", "{1}{W}"));
            creature.setModalDoubleFaced(true);
            gd.addToExile(player1Id, creature);
            gd.grantExilePlayPermission(creature.getId(), player1Id, Duration.PERMANENT);
            when(castingPermissionService.exilePlayPermissionAdmits(eq(gd), eq(player1Id), eq(creature.getId()),
                    argThat(face -> "Exiled Sword".equals(face.getName())), eq(false))).thenReturn(true);
            addMana(player1Id, ManaColor.WHITE, 2);

            svc.playCardFromExile(gd, player1, CastRequest.forCard(creature.getId()).xValue(1).build());

            StackEntry entry = gd.stack.getLast();
            assertThat(entry.getEntryType()).isEqualTo(StackEntryType.ARTIFACT_SPELL);
            assertThat(entry.getCard().getName()).isEqualTo("Exiled Sword");
            assertThat(entry.getCard().getId()).isEqualTo(creature.getId());
            assertThat(entry.getPhysicalCard()).isSameAs(creature);
            assertThat(entry.isCastTransformed()).isTrue();
            assertThat(gd.getPlayerExiledCards(player1Id)).isEmpty();
            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
        }

        @Test
        @DisplayName("A cast made while an effect resolves casts an exiled modal double-faced card as the back face it names")
        void resolutionCastOfModalDoubleFacedBackFaceGoesOnStackAsThatFace() {
            Card creature = createCreature("Exiled God", "{2}{W}{W}");
            creature.setBackFaceCard(createArtifact("Exiled Sword", "{1}{W}"));
            creature.setModalDoubleFaced(true);
            gd.addToExile(player1Id, creature);
            when(castingPermissionService.canCastDuringResolution(eq(gd), eq(player1Id),
                    argThat(face -> "Exiled Sword".equals(face.getName())))).thenReturn(true);
            addMana(player1Id, ManaColor.WHITE, 2);

            svc.playCardFromExileAsResolutionCast(gd, player1, creature.getId(), 0, null, List.of(), false, false,
                    false, true, GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST);

            StackEntry entry = gd.stack.getLast();
            assertThat(entry.getEntryType()).isEqualTo(StackEntryType.ARTIFACT_SPELL);
            assertThat(entry.getCard().getName()).isEqualTo("Exiled Sword");
            assertThat(entry.getCard().getId()).isEqualTo(creature.getId());
            assertThat(entry.getPhysicalCard()).isSameAs(creature);
            assertThat(gd.getPlayerExiledCards(player1Id)).isEmpty();
            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
        }

        @Test
        @DisplayName("A cast naming a back face is refused for a card without a castable back face")
        void resolutionCastNamingBackFaceOfCardWithoutOneIsRefused() {
            Card creature = createCreature("Exiled Bear", "{1}{G}");
            gd.addToExile(player1Id, creature);
            addMana(player1Id, ManaColor.GREEN, 2);

            assertThatThrownBy(() -> svc.playCardFromExileAsResolutionCast(gd, player1, creature.getId(), 0, null,
                    List.of(), false, false, false, true, GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST)).isInstanceOf(IllegalStateException.class);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.getPlayerExiledCards(player1Id)).containsExactly(creature);
        }

        @Test
        @DisplayName("A targeted spell from exile with an illegal target is refused before its mana is paid")
        void illegalTargetFromExileIsRefusedBeforePaying() {
            Card instant = createInstant("Exiled Bolt", "{R}");
            instant.addSpellEffect(DealDamageEffect.toAnyTarget(3));
            gd.addToExile(player1Id, instant);
            gd.grantExilePlayPermission(instant.getId(), player1Id, Duration.PERMANENT);
            when(castingPermissionService.exilePlayPermissionAdmits(gd, player1Id, instant.getId(), instant, false))
                    .thenReturn(true);
            doThrow(new IllegalStateException("Invalid target")).when(targetLegalityService)
                    .validateSpellTargeting(eq(gd), eq(instant), anyList(), eq(player2Id), isNull(), eq(player1Id),
                            eq(true), anyInt(), anyBoolean(), anyBoolean(), anyBoolean());
            addMana(player1Id, ManaColor.RED, 1);

            assertThatThrownBy(() -> svc.playCardFromExile(gd, player1, CastRequest.forCard(instant.getId())
                    .targetId(player2Id).build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Invalid target");

            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isEqualTo(1);
            assertThat(gd.findExiledCard(instant.getId())).isNotNull();
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Free-play card from exile goes on stack without paying its mana cost")
        void freeCardFromExileGoesOnStackWithoutPayingMana() {
            Card creature = createCreature("Free Bear", "{4}{G}{G}");
            gd.addToExile(player1Id, creature);
            gd.grantExilePlayPermission(creature.getId(), player1Id, Duration.PERMANENT);
            when(castingPermissionService.exilePlayPermissionAdmits(gd, player1Id, creature.getId(), creature, false)).thenReturn(true);
            gd.setExilePlayWithoutPayingManaCost(creature.getId(), true);
            // Player has no mana at all — the play must still succeed.

            svc.playCardFromExile(gd, player1, CastRequest.forCard(creature.getId()).build());

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Free Bear");
            assertThat(gd.getPlayerExiledCards(player1Id)).isEmpty();
            assertThat(gd.exilePlayPermissionHolders()).doesNotContainKey(creature.getId());
            assertThat(gd.exilePlayWithoutPayingCardIds()).doesNotContain(creature.getId());
            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isEqualTo(0);
        }

        @Test
        @DisplayName("Casting from exile announces the spell as cast once (the turn history counts the cast)")
        void exilePlayIncrementsSpellCount() {
            Card creature = createCreature("Exiled Bear", "{G}");
            gd.addToExile(player1Id, creature);
            gd.grantExilePlayPermission(creature.getId(), player1Id, Duration.PERMANENT);
            when(castingPermissionService.exilePlayPermissionAdmits(gd, player1Id, creature.getId(), creature, false)).thenReturn(true);
            addMana(player1Id, ManaColor.GREEN, 1);

            svc.playCardFromExile(gd, player1, CastRequest.forCard(creature.getId()).build());

            assertThat(castAnnouncements()).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Spell-casting counter costs")
    class SpellCastingCounterCosts {

        private Permanent creature;

        @BeforeEach
        void addCreatureWithLockedStunCounter() {
            lenient().when(castingPermissionService.isSpellCastingAllowed(any(), any(), any())).thenReturn(true);
            creature = new Permanent(createCreature("Counter Holder", "{1}{G}"));
            creature.setCounterCount(CounterType.STUN, 1);
            gd.playerBattlefields.get(player1Id).add(creature);
            lenient().when(gameQueryService.findPermanentById(gd, creature.getId())).thenReturn(creature);
            lenient().when(gameQueryService.findPermanentController(gd, creature.getId())).thenReturn(player1Id);
            lenient().when(gameQueryService.isCreature(gd, creature)).thenReturn(true);
        }

        /** Lets the creature's time counters, not its stun counter, be removed. */
        private void onlyTimeCountersRemovable(int timeCounters) {
            creature.setCounterCount(CounterType.TIME, timeCounters);
            lenient().when(gameQueryService.removableCounterTotal(gd, creature)).thenReturn(timeCounters);
            lenient().when(gameQueryService.removableCounterKinds(gd, creature, 1))
                    .thenReturn(timeCounters > 0 ? List.of(CounterType.TIME) : List.of());
            lenient().when(gameQueryService.removableCounterCount(gd, creature, CounterType.TIME))
                    .thenReturn(timeCounters);
        }

        private Card exileCardWithCounterCost() {
            Card card = createCreature("Exiled Bear", "{G}");
            gd.addToExile(player1Id, card);
            when(castingPermissionService.findAdditionalCounterCostFromSource(gd, player1Id, card.getId()))
                    .thenReturn(java.util.OptionalInt.of(1));
            addMana(player1Id, ManaColor.GREEN, 1);
            return card;
        }

        private Card graveyardCardWithAnyKindCounterCost() {
            Card card = createCreature("Graveyard Wurm", "{G}");
            card.addCastingOption(new com.github.laxika.magicalvibes.model.GraveyardCast(List.of(
                    com.github.laxika.magicalvibes.model.RemoveCountersFromControlledCreaturesCastingCost.anyKind(1))));
            gd.playerGraveyards.get(player1Id).add(card);
            permitGraveyardCast(GraveyardCastPermission.Kind.GRAVEYARD_CAST);
            addMana(player1Id, ManaColor.GREEN, 1);
            return card;
        }

        @Test
        @DisplayName("An exile cast's counter cost can't be paid with a counter that can't be removed")
        void exileCastCounterCostRejectsUnremovableCounter() {
            onlyTimeCountersRemovable(0);
            Card card = exileCardWithCounterCost();

            assertThatThrownBy(() -> svc.playCardFromExile(gd, player1, CastRequest.forCard(card.getId())
                    .pay(CostPayment.permanents(CostKey.permission(0), List.of(creature.getId()))).build()))
                    .isInstanceOf(IllegalStateException.class);

            assertThat(creature.getCounterCount(CounterType.STUN)).isEqualTo(1);
            assertThat(gd.getPlayerExiledCards(player1Id)).contains(card);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("An exile cast's counter cost removes the only removable kind without asking which")
        void exileCastCounterCostRemovesOnlyRemovableKind() {
            onlyTimeCountersRemovable(1);
            Card card = exileCardWithCounterCost();

            svc.playCardFromExile(gd, player1, CastRequest.forCard(card.getId())
                    .pay(CostPayment.permanents(CostKey.permission(0), List.of(creature.getId()))).build());

            assertThat(gd.interaction.activeInteraction()).isNull();
            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(card));
            assertThat(creature.getCounterCount(CounterType.TIME)).isZero();
            assertThat(creature.getCounterCount(CounterType.STUN)).isEqualTo(1);
        }

        @Test
        @DisplayName("A graveyard cast's any-kind counter cost can't be paid with a counter that can't be removed")
        void graveyardCastCounterCostRejectsUnremovableCounter() {
            onlyTimeCountersRemovable(0);
            Card card = graveyardCardWithAnyKindCounterCost();

            assertThatThrownBy(() -> svc.playFlashbackSpell(gd, player1, CastRequest.forCard(0)
                    .damageAssignments(Map.of())
                    .pay(CostPayment.permanents(CostKey.permission(0), List.of(creature.getId())))
                    .build()))
                    .isInstanceOf(IllegalStateException.class);

            assertThat(creature.getCounterCount(CounterType.STUN)).isEqualTo(1);
            assertThat(gd.playerGraveyards.get(player1Id)).contains(card);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("A graveyard cast's any-kind counter cost removes a removable counter, never the stun counter")
        void graveyardCastCounterCostRemovesOnlyRemovableKind() {
            onlyTimeCountersRemovable(1);
            Card card = graveyardCardWithAnyKindCounterCost();

            svc.playFlashbackSpell(gd, player1, CastRequest.forCard(0).damageAssignments(Map.of())
                    .pay(CostPayment.permanents(CostKey.permission(0), List.of(creature.getId()))).build());

            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(card));
            assertThat(creature.getCounterCount(CounterType.TIME)).isZero();
            assertThat(creature.getCounterCount(CounterType.STUN)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("payFreeCastCostIncreases")
    class PayFreeCastCostIncreases {

        @Test
        @DisplayName("Paying an opponent's tax for a spell cast without paying its mana cost tells that a tax was paid")
        void paidTaxIsNotified() {
            Card card = createInstant("Free Bolt", "{R}");
            addMana(player1Id, ManaColor.COLORLESS, 1);
            when(castingCostService.getCastCostModifier(gd, player1Id, card, 0, Zone.GRAVEYARD)).thenReturn(1);
            when(castingCostService.getOpponentSpellTaxByController(
                    gd, player1Id, card, 0, Zone.GRAVEYARD, false, false)).thenReturn(Map.of(player2Id, 1));

            boolean paid = svc.payFreeCastCostIncreases(gd, player1Id, card, Zone.GRAVEYARD);

            assertThat(paid).isTrue();
            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
            assertThat(rulesEvents(gd)).contains(new ActionEvent.TaxPaid(player1Id, player2Id, 1));
        }

        @Test
        @DisplayName("A spell cast without paying its mana cost with no cost increase pays and notifies nothing")
        void nothingToPayNotifiesNothing() {
            Card card = createInstant("Free Bolt", "{R}");

            boolean paid = svc.payFreeCastCostIncreases(gd, player1Id, card, Zone.GRAVEYARD);

            assertThat(paid).isTrue();
            assertThat(rulesEvents(gd)).noneMatch(ActionEvent.TaxPaid.class::isInstance);
            verify(castingCostService, never()).getOpponentSpellTaxByController(
                    any(), any(), any(), anyInt(), any(), anyBoolean(), anyBoolean());
        }

        @Test
        @DisplayName("A spell cast without paying its mana cost pays its chosen target's tax and tells that it was paid")
        void targetingTaxIsPaidAndNotified() {
            Card card = createInstant("Free Bolt", "{R}");
            UUID targetId = UUID.randomUUID();
            addMana(player1Id, ManaColor.COLORLESS, 2);
            when(castingCostService.getTargetingSpellCostModifier(gd, player1Id, card, null, List.of(targetId)))
                    .thenReturn(2);
            when(castingCostService.getTargetingSubtypeTaxByController(gd, player1Id, null, List.of(targetId), false))
                    .thenReturn(Map.of(player2Id, 2));

            boolean paid = svc.payFreeCastCostIncreases(gd, player1Id, card, Zone.HAND, 0, List.of(targetId));

            assertThat(paid).isTrue();
            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
            assertThat(rulesEvents(gd)).contains(new ActionEvent.TaxPaid(player1Id, player2Id, 2));
        }

        @Test
        @DisplayName("A chosen target's tax the pool can't cover can't be paid, and nothing is paid")
        void targetingTaxBeyondThePoolIsUnpayable() {
            Card card = createInstant("Free Bolt", "{R}");
            UUID targetId = UUID.randomUUID();
            addMana(player1Id, ManaColor.COLORLESS, 1);
            when(castingCostService.getTargetingSpellCostModifier(gd, player1Id, card, null, List.of(targetId)))
                    .thenReturn(2);

            assertThat(svc.canPayFreeCastCostIncreases(gd, player1Id, card, Zone.HAND, 0, List.of(targetId)))
                    .isFalse();
            assertThat(svc.payFreeCastCostIncreases(gd, player1Id, card, Zone.HAND, 0, List.of(targetId))).isFalse();
            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isEqualTo(1);
            assertThat(rulesEvents(gd)).noneMatch(ActionEvent.TaxPaid.class::isInstance);
        }
    }

    @Nested
    @DisplayName("Taxes paid with a hand alternative cost without mana")
    class AlternativeCostWithoutManaTaxes {

        @Test
        @DisplayName("Paying an opponent's tax with an alternative cost that exiles a card tells that a tax was paid")
        void paidTaxIsNotified() {
            Card spell = createSorcery("Alternate Spell", "{5}{W}{W}");
            AlternateHandCast alternate = new AlternateHandCast(List.of(
                    new ExileCardsFromHandCastingCost(new CardColorPredicate(CardColor.WHITE), "white")));
            spell.addCastingOption(alternate);
            offersPrintedAlternativeCost(alternate);
            Card whiteCard = createInstant("White Card", "{W}");
            whiteCard.setColor(CardColor.WHITE);
            whiteCard.setColors(List.of(CardColor.WHITE));
            setHand(player1Id, List.of(spell, whiteCard));
            addMana(player1Id, ManaColor.COLORLESS, 1);
            when(actionAvailabilityService.getPlayableCardIndices(gd, player1Id)).thenReturn(List.of(0));
            when(castingCostService.handAlternativeCostWithoutManaIncrease(
                    eq(gd), eq(player1Id), eq(spell), any(), anyInt(), anyInt())).thenReturn(1);
            when(castingCostService.getOpponentSpellTaxByController(
                    eq(gd), eq(player1Id), eq(spell), anyInt(), eq(Zone.HAND), anyBoolean(), anyBoolean()))
                    .thenReturn(Map.of(player2Id, 1));

            svc.playCard(gd, player1, CastRequest.forCard(0).forceAlternateCost(true)
                    .pay(CostPayment.handCard(CostKey.alternativeCost(0), 1)).build());

            assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
            assertThat(rulesEvents(gd)).contains(new ActionEvent.TaxPaid(player1Id, player2Id, 1));
        }
    }

    /** Has the mocked query service offer {@code alternate} as player 1's cast's printed alternative cost. */
    private void offersPrintedAlternativeCost(AlternateHandCast alternate) {
        when(gameQueryService.handAlternativeCosts(eq(gd), eq(player1Id), any(), any()))
                .thenReturn(List.of(HandAlternativeCost.printed(alternate)));
    }

    /** The rules events the game emitted so far, in order. */
    private static List<RulesEvent> rulesEvents(GameData gameData) {
        return gameData.rulesEvents.pending().stream().flatMap(batch -> batch.events().stream()).toList();
    }

    @Nested
    @DisplayName("Graveyard targets of a cast made while something resolves")
    class ResolutionCastGraveyardTargets {

        private StackEntry plunderEntry() {
            Card plunder = createSorcery("Plunder", "{1}{B}{B}");
            ReturnTargetCardsFromGraveyardToHandEffect returnEffect =
                    new ReturnTargetCardsFromGraveyardToHandEffect(new CardTypePredicate(CardType.CREATURE), 2);
            plunder.addSpellEffect(returnEffect);
            return new StackEntry(StackEntryType.SORCERY_SPELL, plunder, player1Id, plunder.getName(),
                    new ArrayList<>(plunder.getSpellEffects()), 0, (UUID) null, null);
        }

        @Test
        @DisplayName("Asks for the graveyard cards the prepared spell targets and keeps it waiting for the answer")
        void asksAndParksThePreparedSpell() {
            gd.playerGraveyards.get(player1Id).add(createCreature("Bear", "{1}{G}"));
            when(gameQueryService.canGraveyardCardsBeTargeted(gd)).thenReturn(true);
            when(predicateEvaluationService.matchesCardPredicate(any(Card.class), any(), any(), eq(gd), eq(player1Id)))
                    .thenReturn(true);
            StackEntry entry = plunderEntry();

            assertThat(svc.beginResolutionCastGraveyardTargetChoice(gd, entry)).isTrue();

            assertThat(gd.graveyardTargetOperation.freeCastEntry).isSameAs(entry);
            verify(graveyardTargetingService).handleUpToNGraveyardSpellTargeting(eq(gd), eq(player1Id),
                    eq(entry.getCard()), eq(StackEntryType.SORCERY_SPELL),
                    any(ReturnTargetCardsFromGraveyardToHandEffect.class), eq(2), anyList(), eq(0));
        }

        @Test
        @DisplayName("Asks nothing when the prepared spell's graveyard targets are already chosen")
        void asksNothingWhenTargetsAreChosen() {
            StackEntry entry = plunderEntry();
            entry.setTargetCardIds(List.of(UUID.randomUUID()));

            assertThat(svc.beginResolutionCastGraveyardTargetChoice(gd, entry)).isFalse();

            assertThat(gd.graveyardTargetOperation.freeCastEntry).isNull();
            verifyNoInteractions(graveyardTargetingService);
        }

        @Test
        @DisplayName("Asks nothing when no graveyard card can be chosen")
        void asksNothingWithoutCandidates() {
            when(gameQueryService.canGraveyardCardsBeTargeted(gd)).thenReturn(true);
            StackEntry entry = plunderEntry();

            assertThat(svc.beginResolutionCastGraveyardTargetChoice(gd, entry)).isFalse();

            assertThat(gd.graveyardTargetOperation.freeCastEntry).isNull();
            verifyNoInteractions(graveyardTargetingService);
        }
    }

    @Nested
    @DisplayName("Whether a spell could choose the graveyard cards it must target")
    class RequiredGraveyardTargets {

        private Card duet() {
            Card duet = createSorcery("Duet", "{2}{B}");
            duet.addSpellEffect(ReturnTargetCardsFromGraveyardToHandEffect.exactly(
                    new CardTypePredicate(CardType.CREATURE), 2));
            return duet;
        }

        private boolean check(Card card) {
            return svc.hasRequiredGraveyardTargets(gd, player1Id, card, card.getSpellEffects(), 0, null);
        }

        @Test
        @DisplayName("Is false, asking nothing, when fewer cards than it must target can be chosen")
        void tooFewCandidates() {
            gd.playerGraveyards.get(player1Id).add(createCreature("Bear", "{1}{G}"));
            when(gameQueryService.canGraveyardCardsBeTargeted(gd)).thenReturn(true);
            when(predicateEvaluationService.matchesCardPredicate(any(Card.class), any(), any(), eq(gd), eq(player1Id)))
                    .thenReturn(true);

            assertThat(check(duet())).isFalse();

            verifyNoInteractions(graveyardTargetingService);
        }

        @Test
        @DisplayName("Is true, asking nothing, when as many cards as it must target can be chosen")
        void enoughCandidates() {
            gd.playerGraveyards.get(player1Id).add(createCreature("Bear", "{1}{G}"));
            gd.playerGraveyards.get(player1Id).add(createCreature("Wolf", "{1}{G}"));
            when(gameQueryService.canGraveyardCardsBeTargeted(gd)).thenReturn(true);
            when(predicateEvaluationService.matchesCardPredicate(any(Card.class), any(), any(), eq(gd), eq(player1Id)))
                    .thenReturn(true);

            assertThat(check(duet())).isTrue();

            verifyNoInteractions(graveyardTargetingService);
            assertThat(gd.graveyardTargetOperation.card).isNull();
        }

        @Test
        @DisplayName("Is false when no graveyard card can be targeted at all")
        void graveyardCardsCannotBeTargeted() {
            gd.playerGraveyards.get(player1Id).add(createCreature("Bear", "{1}{G}"));
            gd.playerGraveyards.get(player1Id).add(createCreature("Wolf", "{1}{G}"));
            when(gameQueryService.canGraveyardCardsBeTargeted(gd)).thenReturn(false);

            assertThat(check(duet())).isFalse();
        }

        @Test
        @DisplayName("Is true for a spell that targets no graveyard cards")
        void noGraveyardTargets() {
            Card shock = createSorcery("Zap", "{R}");

            assertThat(check(shock)).isTrue();
        }
    }

    @Nested
    @DisplayName("Which unnamed additional costs a cast from outside the hand stops to ask for")
    class AsksForUnnamedSourceCastCost {

        @Test
        @DisplayName("A lone sacrifice is asked for")
        void loneSacrificeIsAsked() {
            assertThat(SpellCastingService.asksForUnnamedSourceCastCost(
                    new com.github.laxika.magicalvibes.cards.v.VillageRites())).isTrue();
        }

        @Test
        @DisplayName("An \"[A] or [B]\" cost is not asked for")
        void costWithTwoWaysIsNotAsked() {
            assertThat(SpellCastingService.asksForUnnamedSourceCastCost(
                    new com.github.laxika.magicalvibes.cards.d.DemandAnswers())).isFalse();
        }

        @Test
        @DisplayName("An exile of several graveyard cards is not asked for")
        void graveyardExileIsNotAsked() {
            assertThat(SpellCastingService.asksForUnnamedSourceCastCost(
                    new com.github.laxika.magicalvibes.cards.a.AbhorrentOculus())).isFalse();
        }

        @Test
        @DisplayName("A spell without additional costs has nothing to ask for")
        void noAdditionalCostIsNotAsked() {
            assertThat(SpellCastingService.asksForUnnamedSourceCastCost(
                    new com.github.laxika.magicalvibes.cards.g.GrizzlyBears())).isFalse();
        }
    }

    /** How many times the mocked {@code SpellEvents} was told a spell became cast, through any of its overloads. */
    private long castAnnouncements() {
        return org.mockito.Mockito.mockingDetails(spellEvents).getInvocations().stream()
                .filter(invocation -> invocation.getMethod().getName().equals("cast"))
                .count();
    }

    @Nested
    @DisplayName("Paying a resolution cast's mana as the cost it named")
    class PayingAnnouncedAlternativeCost {

        @Test
        @DisplayName("A named alternative cost is the cast's announcement only while its payment runs")
        void namedAlternativeCostIsAnnouncedDuringThePaymentOnly() {
            String jodahsCost = HandAlternativeCost.permanentCostId(UUID.randomUUID());
            gd.announcedAlternativeCostId = "outer";

            String seen = svc.payingAnnouncedAlternativeCost(gd, jodahsCost, () -> gd.announcedAlternativeCostId);

            assertThat(seen).isEqualTo(jodahsCost);
            assertThat(gd.announcedAlternativeCostId).isEqualTo("outer");
        }

        @Test
        @DisplayName("Naming the mana cost announces it during the payment, declining a free cast")
        void manaCostNamedIsAnnouncedDuringThePayment() {
            assertThat(svc.payingAnnouncedAlternativeCost(gd, HandAlternativeCost.MANA_COST_ID,
                    gd::castAnnouncesManaCost)).isTrue();
            assertThat(gd.announcedAlternativeCostId).isNull();
        }

        @Test
        @DisplayName("The free cast, or no named cost, leaves the announcement as it is")
        void freeCastOrNothingNamedLeavesTheAnnouncement() {
            assertThat(svc.payingAnnouncedAlternativeCost(gd, HandAlternativeCost.FREE_CAST_ID,
                    () -> gd.announcedAlternativeCostId)).isNull();
            assertThat(svc.payingAnnouncedAlternativeCost(gd, null, () -> gd.announcedAlternativeCostId)).isNull();
        }

        @Test
        @DisplayName("The announcement is restored when the payment fails")
        void announcementRestoredWhenThePaymentFails() {
            String jodahsCost = HandAlternativeCost.permanentCostId(UUID.randomUUID());

            assertThatThrownBy(() -> svc.payingAnnouncedAlternativeCost(gd, jodahsCost, () -> {
                throw new IllegalStateException("Not enough mana");
            })).isInstanceOf(IllegalStateException.class);
            assertThat(gd.announcedAlternativeCostId).isNull();
        }
    }
}
