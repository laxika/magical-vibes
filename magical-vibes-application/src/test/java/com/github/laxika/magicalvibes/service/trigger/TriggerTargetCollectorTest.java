package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.condition.DidntAttack;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentUntilSourceLeavesEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByTriggeringPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSpecificPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.FightTargetsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.TargetabilityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class TriggerTargetCollectorTest {

    @Mock
    private GameQueryService gameQueryService;

    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    @Mock
    private TargetLegalityService targetLegalityService;

    @Mock
    private TargetabilityService targetabilityService;

    private TriggerTargetCollector collector;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private Card sourceCard;

    @BeforeEach
    void setUp() {
        collector = new TriggerTargetCollector(gameQueryService, predicateEvaluationService, targetLegalityService,
                targetabilityService);

        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerBattlefields.put(player1Id, new ArrayList<>());
        gd.playerBattlefields.put(player2Id, new ArrayList<>());
        gd.status = GameStatus.RUNNING;

        sourceCard = new Card();
        sourceCard.setName("Test Source");

        // Non-strict stub: most tests don't have permanents, but the helper still calls isCreature
        // on each when canTargetPermanents is true.
        lenient().when(gameQueryService.isCreature(any(), any())).thenReturn(true);
        lenient().when(gameQueryService.getPermanentManaValue(any(), any())).thenCallRealMethod();
        // The any-target narrowing evaluates the declared TargetPredicate's permanent restriction
        // instead of re-implementing it, which is a real predicate evaluation — a mocked one would
        // silently reject every candidate. Delegate that one call to a genuine evaluator over the
        // same mocked GameQueryService; TargetFilter checking stays mocked, as the tests rely on.
        PredicateEvaluationService realPredicates = new PredicateEvaluationService(gameQueryService);
        lenient().when(predicateEvaluationService.matchesPermanentPredicate(
                        any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class)))
                .thenAnswer(invocation -> realPredicates.matchesPermanentPredicate(
                        invocation.<Permanent>getArgument(0),
                        invocation.<PermanentPredicate>getArgument(1),
                        invocation.<FilterContext>getArgument(2)));
        // The player restriction a target declares is judged by the legality service: its player relation, as the
        // real service judges it.
        lenient().when(targetLegalityService.matchesPlayerPredicate(any(), any(), any(),
                        any(com.github.laxika.magicalvibes.model.filter.PlayerPredicate.class), any(), any(), any()))
                .thenAnswer(invocation -> {
                    UUID controllerId = invocation.getArgument(1);
                    UUID playerId = invocation.getArgument(2);
                    if (invocation.getArgument(3)
                            instanceof com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate relation) {
                        return switch (relation.relation()) {
                            case SELF -> playerId.equals(controllerId);
                            case OPPONENT -> !playerId.equals(controllerId);
                            case ANY -> true;
                        };
                    }
                    return true;
                });
    }

    @Test
    @DisplayName("A permanent the ability can't target isn't offered")
    void excludesPermanentsProtectedFromTheTriggeredAbility() {
        Permanent protectedPermanent = new Permanent(new Card());
        Permanent legalPermanent = new Permanent(new Card());
        gd.playerBattlefields.get(player2Id).addAll(List.of(protectedPermanent, legalPermanent));
        org.mockito.Mockito.when(targetabilityService.reason(any(), org.mockito.ArgumentMatchers.eq(protectedPermanent), any()))
                .thenReturn(java.util.Optional.of(GameText.plain("Shroud")));

        var result = collector.collect(gd, List.of(new DestroyTargetPermanentEffect()), null,
                player1Id, sourceCard, TriggerTargetCollector.Options.ATTACK);

        assertThat(result.validTargets()).containsExactly(legalPermanent.getId());
    }

    @Test
    @DisplayName("A mode with one filter per target needs a legal target for each filter (CR 603.3c, 700.2b)")
    void modeWithSeveralFiltersNeedsATargetForEach() {
        var yours = new PermanentPredicateTargetFilter(new PermanentControlledBySourceControllerPredicate(), "Yours");
        var notYours = new PermanentPredicateTargetFilter(
                new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate()), "Not yours");
        var fight = new ChooseOneEffect.ChooseOneOption("Fight",
                List.of(FightTargetsEffect.boundTargetGroupAndNext()), List.of(yours, notYours));
        Permanent own = new Permanent(new Card());
        gd.playerBattlefields.get(player1Id).add(own);
        lenient().when(gameQueryService.findPermanentController(eq(gd), any())).thenAnswer(invocation ->
                own.getId().equals(invocation.getArgument(1)) ? player1Id : player2Id);

        assertThat(collector.hasLegalModeTargets(gd, fight, player1Id, sourceCard)).isFalse();

        gd.playerBattlefields.get(player2Id).add(new Permanent(new Card()));
        assertThat(collector.hasLegalModeTargets(gd, fight, player1Id, sourceCard)).isTrue();
    }

    @Test
    @DisplayName("Player-only effect with no target filter yields every player")
    void playerOnlyNoFilterYieldsAllPlayers() {
        List<CardEffect> effects = List.of(new MillEffect(1, Subjects.targetPlayer()));

        TriggerTargetCollector.Result result = collector.collect(
                gd, effects, null, player1Id, sourceCard, TriggerTargetCollector.Options.DEATH);

        assertThat(result.canTargetPlayers()).isTrue();
        assertThat(result.canTargetPermanents()).isFalse();
        assertThat(result.opponentOnly()).isFalse();
        assertThat(result.validTargets()).containsExactly(player1Id, player2Id);
    }

    @Test
    @DisplayName("PlayerRelationPredicate.OPPONENT excludes the controller from valid targets")
    void opponentOnlyExcludesController() {
        TargetFilter filter = new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT), "Must be an opponent");
        List<CardEffect> effects = List.of(new MillEffect(1, Subjects.targetPlayer()));

        TriggerTargetCollector.Result result = collector.collect(
                gd, effects, filter, player1Id, sourceCard, TriggerTargetCollector.Options.DEATH);

        assertThat(result.opponentOnly()).isTrue();
        assertThat(result.validTargets()).containsExactly(player2Id);
    }

    @Test
    @DisplayName("Opponent-only filter is honoured consistently for ATTACK and END_STEP options")
    void opponentOnlyHonouredForEveryOptionPreset() {
        TargetFilter filter = new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT), "Must be an opponent");
        List<CardEffect> effects = List.of(new MillEffect(1, Subjects.targetPlayer()));

        assertThat(collector.collect(gd, effects, filter, player1Id, sourceCard,
                TriggerTargetCollector.Options.ATTACK).validTargets())
                .containsExactly(player2Id);
        assertThat(collector.collect(gd, effects, filter, player1Id, sourceCard,
                TriggerTargetCollector.Options.END_STEP).validTargets())
                .containsExactly(player2Id);
    }

    @Test
    @DisplayName("ConditionalEffect delegates canTarget* to the wrapped effect in every mode")
    void conditionalEffectDelegatesTargeting() {
        // The generic ConditionalEffect delegates canTargetPlayer to its wrapped effect,
        // so target visibility no longer depends on the unwrapConditional option.
        List<CardEffect> effects = List.of(new ConditionalEffect(new DidntAttack(), new MillEffect(1, Subjects.targetPlayer())));

        TriggerTargetCollector.Result withUnwrap = collector.collect(
                gd, effects, null, player1Id, sourceCard, TriggerTargetCollector.Options.END_STEP);
        assertThat(withUnwrap.canTargetPlayers()).isTrue();
        assertThat(withUnwrap.validTargets()).containsExactly(player1Id, player2Id);

        TriggerTargetCollector.Result withoutUnwrap = collector.collect(
                gd, effects, null, player1Id, sourceCard, TriggerTargetCollector.Options.DEATH);
        assertThat(withoutUnwrap.canTargetPlayers()).isTrue();
        assertThat(withoutUnwrap.validTargets()).containsExactly(player1Id, player2Id);
    }

    @Test
    @DisplayName("\"That player controls\" narrows the targets to the triggering player's permanents")
    void triggeringPlayerNarrowsThatPlayerControlsTargets() {
        Permanent controllers = new Permanent(new Card());
        Permanent damagedPlayers = new Permanent(new Card());
        gd.playerBattlefields.get(player1Id).add(controllers);
        gd.playerBattlefields.get(player2Id).add(damagedPlayers);
        List<CardEffect> effects = List.of(new DestroyTargetPermanentEffect(
                new PermanentControlledByTriggeringPlayerPredicate()));

        TriggerTargetCollector.Result withPlayer = collector.collect(gd, effects, null, player1Id, sourceCard,
                TriggerTargetCollector.Options.ATTACK, null, player2Id, null, null, player2Id);
        TriggerTargetCollector.Result withoutPlayer = collector.collect(gd, effects, null, player1Id, sourceCard,
                TriggerTargetCollector.Options.ATTACK, null, player2Id, null, null);

        assertThat(withPlayer.validTargets()).containsExactly(damagedPlayers.getId());
        assertThat(withoutPlayer.validTargets()).isEmpty();
    }

    @Test
    @DisplayName("MayEffect applies the wrapped effect's permanent target restriction")
    void mayEffectAppliesWrappedPermanentTargetRestriction() {
        Permanent ownCreature = new Permanent(new Card());
        Permanent opponentCreature = new Permanent(new Card());
        gd.playerBattlefields.get(player1Id).add(ownCreature);
        gd.playerBattlefields.get(player2Id).add(opponentCreature);

        List<CardEffect> effects = List.of(new MayEffect(
                new ExileTargetPermanentUntilSourceLeavesEffect(false,
                        new PermanentIsSpecificPermanentPredicate(opponentCreature.getId())),
                "Exile target permanent?"));

        TriggerTargetCollector.Result result = collector.collect(
                gd, effects, null, player1Id, sourceCard, TriggerTargetCollector.Options.ATTACK);

        assertThat(result.validTargets()).containsExactly(opponentCreature.getId());
    }

    @Test
    @DisplayName("An \"unless you pay\" effect applies a targeted else effect when the paid branch is empty")
    void mayPayManaEffectAppliesElseEffectTargetRestriction() {
        Permanent ownCreature = new Permanent(new Card());
        Permanent opponentCreature = new Permanent(new Card());
        gd.playerBattlefields.get(player1Id).add(ownCreature);
        gd.playerBattlefields.get(player2Id).add(opponentCreature);

        List<CardEffect> effects = List.of(UnlessPaysEffect.unlessYouPay(
                "{U}", new DestroyTargetPermanentEffect(
                        new PermanentIsSpecificPermanentPredicate(opponentCreature.getId()))));

        TriggerTargetCollector.Result result = collector.collect(
                gd, effects, null, player1Id, sourceCard, TriggerTargetCollector.Options.ATTACK);

        assertThat(result.validTargets()).containsExactly(opponentCreature.getId());
    }

    @Test
    @DisplayName("DEATH option skips non-creature permanents")
    void deathCreaturesOnly() {
        Permanent creature = new Permanent(new Card());
        Permanent noncreature = new Permanent(new Card());
        gd.playerBattlefields.get(player2Id).add(creature);
        gd.playerBattlefields.get(player2Id).add(noncreature);
        lenient().when(gameQueryService.isCreature(gd, creature)).thenReturn(true);
        lenient().when(gameQueryService.isCreature(gd, noncreature)).thenReturn(false);

        // DealDamageEffect can target players AND permanents.
        List<CardEffect> effects = List.of(DealDamageEffect.toAnyTarget(1));

        TriggerTargetCollector.Result result = collector.collect(
                gd, effects, null, player1Id, sourceCard, TriggerTargetCollector.Options.DEATH);

        assertThat(result.canTargetPermanents()).isTrue();
        assertThat(result.validTargets()).contains(creature.getId());
        assertThat(result.validTargets()).doesNotContain(noncreature.getId());
    }

    @Test
    @DisplayName("DEATH option with an explicit permanent filter allows non-creature targets")
    void deathExplicitPermanentFilterAllowsNonCreatures() {
        Permanent noncreature = new Permanent(new Card());
        gd.playerBattlefields.get(player2Id).add(noncreature);
        lenient().when(gameQueryService.isCreature(gd, noncreature)).thenReturn(false);
        lenient().when(predicateEvaluationService.matchesPermanentPredicate(
                        any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class)))
                .thenReturn(true);

        // Fire Snake's "destroy target land": the filter's predicate governs, not creaturesOnly.
        TargetFilter filter = new PermanentPredicateTargetFilter(
                new PermanentTruePredicate(), "Target can be any permanent");
        List<CardEffect> effects = List.of(DealDamageEffect.toAnyTarget(1));

        TriggerTargetCollector.Result result = collector.collect(
                gd, effects, filter, player1Id, sourceCard, TriggerTargetCollector.Options.DEATH);

        assertThat(result.validTargets()).contains(noncreature.getId());
    }

    @Test
    @DisplayName("DEATH option with a controlled land filter allows non-creature targets")
    void deathControlledLandFilterAllowsNonCreatures() {
        Permanent noncreature = new Permanent(new Card());
        gd.playerBattlefields.get(player1Id).add(noncreature);
        lenient().when(gameQueryService.isCreature(gd, noncreature)).thenReturn(false);
        lenient().when(predicateEvaluationService.matchesPermanentPredicate(
                        any(Permanent.class), any(PermanentPredicate.class), any(FilterContext.class)))
                .thenReturn(true);

        lenient().when(predicateEvaluationService.matchesFilters(
                eq(noncreature), anySet(), any(FilterContext.class))).thenReturn(true);
        TargetFilter filter = TargetFilters.landYouControl();
        List<CardEffect> effects = List.of(DealDamageEffect.toAnyTarget(1));

        TriggerTargetCollector.Result result = collector.collect(
                gd, effects, filter, player1Id, sourceCard, TriggerTargetCollector.Options.DEATH);

        assertThat(result.validTargets()).contains(noncreature.getId());
    }

    @Test
    @DisplayName("ATTACK any-target excludes lands (creature / planeswalker / player only)")
    void attackAnyTargetExcludesLands() {
        Permanent creature = new Permanent(new Card());
        Permanent land = new Permanent(new Card());
        gd.playerBattlefields.get(player2Id).add(creature);
        gd.playerBattlefields.get(player2Id).add(land);
        lenient().when(gameQueryService.isCreature(gd, creature)).thenReturn(true);
        lenient().when(gameQueryService.isCreature(gd, land)).thenReturn(false);

        List<CardEffect> effects = List.of(DealDamageEffect.toAnyTarget(1));

        TriggerTargetCollector.Result result = collector.collect(
                gd, effects, null, player1Id, sourceCard, TriggerTargetCollector.Options.ATTACK);

        assertThat(result.canTargetPlayers()).isTrue();
        assertThat(result.canTargetPermanents()).isTrue();
        assertThat(result.validTargets())
                .contains(player1Id, player2Id, creature.getId())
                .doesNotContain(land.getId());
    }

    /**
     * The narrowing comes from evaluating {@code TargetPredicates.anyTarget()} rather than a
     * hand-rolled type check, so it admits whatever CR 115.4 admits and stays layer-aware: a
     * permanent that is a planeswalker only after layer 4 is offered, and one that stopped being a
     * creature is not.
     */
    @Test
    @DisplayName("ATTACK any-target offers a layer-4 planeswalker that is not a creature")
    void attackAnyTargetOffersLayeredPlaneswalker() {
        Permanent planeswalker = new Permanent(new Card());
        gd.playerBattlefields.get(player2Id).add(planeswalker);
        lenient().when(gameQueryService.isCreature(gd, planeswalker)).thenReturn(false);
        lenient().when(gameQueryService.isPlaneswalker(gd, planeswalker)).thenReturn(true);

        List<CardEffect> effects = List.of(DealDamageEffect.toAnyTarget(1));

        TriggerTargetCollector.Result result = collector.collect(
                gd, effects, null, player1Id, sourceCard, TriggerTargetCollector.Options.ATTACK);

        assertThat(result.validTargets()).contains(planeswalker.getId());
    }

    @Test
    @DisplayName("UPKEEP option honors creature-you-control filters")
    void upkeepControlledPermanentFilter() {
        Permanent ownCreature = new Permanent(new Card());
        Permanent opponentCreature = new Permanent(new Card());
        gd.playerBattlefields.get(player1Id).add(ownCreature);
        gd.playerBattlefields.get(player2Id).add(opponentCreature);
        lenient().when(predicateEvaluationService.matchesFilters(
                        eq(ownCreature), anySet(), any(FilterContext.class)))
                .thenReturn(true);
        lenient().when(predicateEvaluationService.matchesFilters(
                        eq(opponentCreature), anySet(), any(FilterContext.class)))
                .thenReturn(false);

        List<CardEffect> effects = List.of(new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE));

        TriggerTargetCollector.Result result = collector.collect(
                gd, effects, TargetFilters.creatureYouControl(), player1Id, sourceCard,
                TriggerTargetCollector.Options.UPKEEP);

        assertThat(result.validTargets()).contains(ownCreature.getId()).doesNotContain(opponentCreature.getId());
    }

    @Test
    void castXRestrictsEnterTriggerTargets() {
        Card cheapCard = new Card();
        cheapCard.setName("Cheap creature");
        cheapCard.setManaCost("{2}");
        Card expensiveCard = new Card();
        expensiveCard.setName("Expensive creature");
        expensiveCard.setManaCost("{4}");
        Permanent cheap = new Permanent(cheapCard);
        Permanent expensive = new Permanent(expensiveCard);
        gd.playerBattlefields.get(player2Id).addAll(List.of(cheap, expensive));
        TargetFilter filter = new PermanentPredicateTargetFilter(
                new com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValueXPredicate(),
                "Mana value must not exceed X");
        var result = collector.collect(gd, List.of(new DestroyTargetPermanentEffect()), filter,
                player1Id, sourceCard, TriggerTargetCollector.Options.ATTACK, null, null, 3);

        assertThat(result.validTargets()).containsExactly(cheap.getId());
    }

    @Test
    @DisplayName("A spell-target mode is legal only while a spell its stack filter admits is on the stack")
    void spellTargetModeNeedsAMatchingSpell() {
        var notYours = new com.github.laxika.magicalvibes.model.filter.StackEntryNotPredicate(
                new com.github.laxika.magicalvibes.model.filter.StackEntryControlledByPredicate());
        var mode = new com.github.laxika.magicalvibes.model.effect.ChooseOneEffect.ChooseOneOption(
                "Return target spell you don't control to its owner's hand",
                new com.github.laxika.magicalvibes.model.effect.ReturnTargetSpellToHandEffect(),
                new com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter(notYours, "Not yours"));
        var ownSpell = new com.github.laxika.magicalvibes.model.StackEntry(
                com.github.laxika.magicalvibes.model.StackEntryType.INSTANT_SPELL, new Card(), player1Id, "Own", List.of());
        var opponentAbility = new com.github.laxika.magicalvibes.model.StackEntry(
                com.github.laxika.magicalvibes.model.StackEntryType.ACTIVATED_ABILITY, new Card(), player2Id,
                "Ability", List.of());
        gd.stack.add(ownSpell);
        gd.stack.add(opponentAbility);
        lenient().when(targetLegalityService.matchesStackEntryPredicate(gd, ownSpell, notYours, player1Id))
                .thenReturn(false);
        lenient().when(targetLegalityService.matchesStackEntryPredicate(gd, opponentAbility, notYours, player1Id))
                .thenReturn(true);

        assertThat(collector.hasLegalSpellTarget(gd, mode, player1Id)).isFalse();
        assertThat(collector.hasLegalModeTargets(gd, mode, player1Id, sourceCard)).isFalse();

        var opponentSpell = new com.github.laxika.magicalvibes.model.StackEntry(
                com.github.laxika.magicalvibes.model.StackEntryType.CREATURE_SPELL, new Card(), player2Id,
                "Opponent's", List.of());
        gd.stack.add(opponentSpell);
        org.mockito.Mockito.when(targetLegalityService.matchesStackEntryPredicate(gd, opponentSpell, notYours, player1Id))
                .thenReturn(true);

        assertThat(collector.hasLegalSpellTarget(gd, mode, player1Id)).isTrue();
    }

    @Test
    @DisplayName("A mode that targets no spell needs no spell on the stack")
    void modeWithoutSpellTargetNeedsNoSpell() {
        var mode = new com.github.laxika.magicalvibes.model.effect.ChooseOneEffect.ChooseOneOption(
                "Gain", new com.github.laxika.magicalvibes.model.effect.GainLifeEffect(1));

        assertThat(collector.hasLegalSpellTarget(gd, mode, player1Id)).isTrue();
    }

    @Test
    @DisplayName("A mode's graveyard target exists only among the cards in graveyards that can be targeted")
    void graveyardModeTargetMustBeTargetable() {
        Card card = new Card();
        GraveyardCardPredicateTargetFilter filter =
                new GraveyardCardPredicateTargetFilter(null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD);
        gd.playerGraveyards.put(player1Id, new ArrayList<>(List.of(card)));
        lenient().when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(GameData.class),
                any(UUID.class))).thenReturn(true);

        when(gameQueryService.targetableGraveyardCards(gd, player1Id, player1Id)).thenReturn(List.of(card));
        assertThat(collector.hasLegalGraveyardTarget(gd, filter, player1Id, sourceCard)).isTrue();

        when(gameQueryService.targetableGraveyardCards(gd, player1Id, player1Id)).thenReturn(List.of());
        assertThat(collector.hasLegalGraveyardTarget(gd, filter, player1Id, sourceCard)).isFalse();
    }
}
