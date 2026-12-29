package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.service.spell.FreeCastChecks;
import com.github.laxika.magicalvibes.testutil.PrintedCharacteristics;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.OracleData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ForetellCast;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.CardDiscardedThisTurn;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.DiscardXCardsCost;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ForetellCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.IncreaseSpellCostEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.ModifyCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.PlayLandsFromTopOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceCastCostForMatchingSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.ModifyOwnCastCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.effect.GrantAdventureToCreatureCardsInHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.model.PermanentView;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.networking.service.GameLogViewFactory;
import com.github.laxika.magicalvibes.networking.service.PermanentViewFactory;
import com.github.laxika.magicalvibes.networking.service.StackEntryViewFactory;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastCandidate;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.CostModificationTestRegistry;
import com.github.laxika.magicalvibes.service.effect.GrantedAbilityViewFactory;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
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
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import static org.mockito.Mockito.mock;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GameActionAvailabilityServiceTest {

    private static final GameQueryService.StaticBonus NO_BONUS = new GameQueryService.StaticBonus(
            0, 0, Set.of(), Set.of(), false, List.of(), List.of(), Set.of(), List.of(), Set.of(), Set.of(),
            false, false, false, false, Set.of(), false, 0, 0, false, false);

    @Mock private CardViewFactory cardViewFactory;
    @Mock private PermanentViewFactory permanentViewFactory;
    @Mock private StackEntryViewFactory stackEntryViewFactory;
    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogViewFactory gameLogViewFactory;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private ValidTargetService validTargetService;
    @Mock private TargetLegalityService targetLegalityService;
    @Mock private com.github.laxika.magicalvibes.service.ability.AbilityActivationService abilityActivationService;
    @Mock private com.github.laxika.magicalvibes.service.ability.ActivationLegality activationLegality;
    @Mock private com.github.laxika.magicalvibes.service.ability.ActivationSources activationSources;
    @Mock private com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService conditionEvaluationService;
    @Mock private SecretMissionService secretMissionService;

    private GameActionAvailabilityService svc;
    private GameViewProjectionFactory projectionFactory;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        PrintedCharacteristics.stubCardTypes(gameQueryService);
        PrintedCharacteristics.stubCasts(predicateEvaluationService, gameQueryService);
        lenient().when(gameQueryService.withQueryScope(any(GameData.class), any()))
                .thenAnswer(invocation -> ((java.util.function.Supplier<?>)
                        invocation.getArgument(1)).get());
        lenient().when(gameQueryService.withHand(any(GameData.class), any(), any(), any()))
                .thenAnswer(invocation -> ((java.util.function.Supplier<?>)
                        invocation.getArgument(3)).get());
        lenient().when(gameQueryService.computeStaticBonus(any(), any())).thenReturn(NO_BONUS);
        lenient().when(gameQueryService.asTextChanged(any(), any(), org.mockito.ArgumentMatchers.<List<com.github.laxika.magicalvibes.model.effect.CardEffect>>any()))
                .thenAnswer(invocation -> invocation.getArgument(2));
        com.github.laxika.magicalvibes.service.cast.ActiveStaticEffectStubs.stub(
                gameQueryService, predicateEvaluationService);

        // Real casting services (with the real handler registry) over the mocked collaborators,
        // so the playable-index computation exercises the same cost/permission code paths as production.
        com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry costHandlerRegistry =
                com.github.laxika.magicalvibes.testutil.TestCostHandlers.registry(null, null, null,
                        predicateEvaluationService, gameQueryService);
        com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService additionalSpellCostService =
                new com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService(
                        gameQueryService, predicateEvaluationService, costHandlerRegistry);
        CastingCostService castingCostService = new CastingCostService(
                CostModificationTestRegistry.build(gameQueryService, predicateEvaluationService),
                gameQueryService, predicateEvaluationService, conditionEvaluationService,
                additionalSpellCostService,
                new com.github.laxika.magicalvibes.service.effect.AmountEvaluationService(
                        predicateEvaluationService, gameQueryService),
                new com.github.laxika.magicalvibes.service.target.TargetPredicateEvaluationService(
                        predicateEvaluationService, targetLegalityService),
                new com.github.laxika.magicalvibes.service.cast.ManaSpendRules(
                        gameQueryService, predicateEvaluationService,
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.cast.CastingPermissionService.class)),
                org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.cast.CastingPermissionService.class),
                new com.github.laxika.magicalvibes.service.cost.OptionCosts(costHandlerRegistry, null));
        CastingPermissionService castingPermissionService =
                new CastingPermissionService(gameQueryService, predicateEvaluationService, conditionEvaluationService);
        svc = new GameActionAvailabilityService(
                gameQueryService, validTargetService, castingCostService,
                castingPermissionService,
                new com.github.laxika.magicalvibes.service.cast.PotentialManaService(
                        gameQueryService, abilityActivationService),
                predicateEvaluationService, costHandlerRegistry);
        // Every player may activate every ability unless a test says otherwise (the mocked legality refuses none).
        org.springframework.test.util.ReflectionTestUtils.setField(svc, "activationLegality", activationLegality);
        org.springframework.test.util.ReflectionTestUtils.setField(svc, "activationSources", activationSources);
        projectionFactory = new GameViewProjectionFactory(
                cardViewFactory, gameLogViewFactory, permanentViewFactory,
                stackEntryViewFactory, gameQueryService,
                castingCostService, castingPermissionService,
                new GrantedAbilityViewFactory(), svc, secretMissionService);

        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerManaPools.put(player1Id, new ManaPool());
        gd.playerGraveyards.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerLifeTotals.put(player1Id, 20);
        gd.playerLifeTotals.put(player2Id, 20);
        gd.status = GameStatus.RUNNING;
        gd.activePlayerId = player1Id;
        gd.currentStep = TurnStep.PRECOMBAT_MAIN;
    }

    @Nested
    @DisplayName("layer query scopes")
    class LayerQueryScopes {

        @Test
        @DisplayName("Playable-card hand scan runs in one shared query scope")
        void playableCardScanUsesSharedQueryScope() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            // A scope opened within another one joins it.
            AtomicInteger open = new AtomicInteger();
            AtomicInteger outermost = new AtomicInteger();
            doAnswer(invocation -> {
                if (open.getAndIncrement() == 0) {
                    outermost.incrementAndGet();
                }
                try {
                    return invocation.<Supplier<?>>getArgument(1).get();
                } finally {
                    open.decrementAndGet();
                }
            }).when(gameQueryService).withQueryScope(same(gd), any());

            assertThat(svc.getPlayableCardIndices(gd, player1Id)).isEmpty();

            assertThat(outermost).hasValue(1);
        }

        @Test
        @DisplayName("Complete game-state projection runs in one shared query scope")
        void gameStateProjectionUsesSharedQueryScope() {
            assertThat(projectionFactory.createGameStateMessages(gd, List.of(), List.of())).isEmpty();

            verify(gameQueryService).withQueryScope(same(gd), any());
        }
    }

    @Nested
    @DisplayName("barred ability indices")
    class BarredAbilityIndices {

        @Test
        @DisplayName("Each recipient's game state carries the abilities they may not activate")
        void gameStateCarriesRecipientsBarredAbilities() {
            UUID ransomId = UUID.randomUUID();
            when(activationLegality.getBarredAbilityIndices(gd, player1Id))
                    .thenReturn(java.util.Map.of(ransomId, List.of(0)));

            var messages = projectionFactory.createGameStateMessages(gd, List.of(), List.of(player1Id));

            assertThat(messages.get(player1Id).barredAbilityIndices())
                    .containsExactly(java.util.Map.entry(ransomId, List.of(0)));
        }
    }

    @Nested
    @DisplayName("legalHandCasts")
    class LegalHandCasts {

        private Card creature(String name, String manaCost) {
            Card card = new Card();
            card.setName(name);
            card.setType(CardType.CREATURE);
            card.setManaCost(manaCost);
            return card;
        }

        @Test
        @DisplayName("Lists one cast of each hand card its caster's mana can pay, by its place in the hand")
        void listsTheAffordableHandCards() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            Card affordable = creature("Affordable", "{G}");
            gd.playerHands.get(player1Id).add(creature("Unaffordable", "{5}{G}"));
            gd.playerHands.get(player1Id).add(affordable);
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.GREEN);

            assertThat(svc.legalHandCasts(gd, player1Id, player1Id, gd.playerManaPools.get(player1Id)))
                    .singleElement().satisfies(option -> {
                        assertThat(option.cardId()).isEqualTo(affordable.getId());
                        assertThat(option.index()).isEqualTo(1);
                        assertThat(option.zoneOwnerId()).isEqualTo(player1Id);
                        assertThat(option.landPlay()).isFalse();
                    });
        }

        @Test
        @DisplayName("Lists nothing for a player who doesn't hold priority")
        void emptyWithoutPriority() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player2Id);
            gd.playerHands.get(player1Id).add(creature("Affordable", "{G}"));
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.GREEN);

            assertThat(svc.legalHandCasts(gd, player1Id, player1Id, gd.playerManaPools.get(player1Id))).isEmpty();
        }
    }

    @Nested
    @DisplayName("isCardPlayable — pure single-card query")
    class IsCardPlayableTests {

        private Card simpleCreature(String name, String manaCost) {
            Card card = new Card();
            card.setName(name);
            card.setType(CardType.CREATURE);
            card.setManaCost(manaCost);
            return card;
        }

        private Card legendaryInstant() {
            Card card = new Card();
            card.setName("Legendary Test Instant");
            card.setType(CardType.INSTANT);
            card.setSupertypes(Set.of(com.github.laxika.magicalvibes.model.CardSupertype.LEGENDARY));
            card.setManaCost("{U}");
            return card;
        }

        private ManaPool oneBlue() {
            ManaPool pool = new ManaPool();
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.BLUE);
            return pool;
        }

        @Test
        @DisplayName("A legendary instant isn't playable while its caster controls no legendary creature or planeswalker")
        void legendaryInstantNeedsLegendaryPermanent() {
            assertThat(svc.isCardPlayable(gd, player1Id, legendaryInstant(), oneBlue(), 0)).isFalse();
        }

        @Test
        @DisplayName("A legendary instant is playable while its caster controls a legendary creature")
        void legendaryInstantPlayableWithLegendaryCreature() {
            Card arvad = simpleCreature("Arvad the Cursed", "{3}{W}{B}");
            Permanent legendary = new Permanent(arvad);
            gd.playerBattlefields.get(player1Id).add(legendary);
            when(gameQueryService.hasEffectiveSupertype(gd, legendary,
                    com.github.laxika.magicalvibes.model.CardSupertype.LEGENDARY)).thenReturn(true);
            when(gameQueryService.isCreature(gd, legendary)).thenReturn(true);

            assertThat(svc.isCardPlayable(gd, player1Id, legendaryInstant(), oneBlue(), 0)).isTrue();
        }

        @Test
        @DisplayName("Checks affordability against the provided pool, not the player's actual pool")
        void usesProvidedPool() {
            Card creature = simpleCreature("Centaur Courser", "{2}{G}");
            // Player's actual pool is empty

            ManaPool hypothetical = new ManaPool();
            hypothetical.add(com.github.laxika.magicalvibes.model.ManaColor.GREEN);
            hypothetical.add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS, 2);

            assertThat(svc.isCardPlayable(gd, player1Id, creature, hypothetical, 0)).isTrue();
            assertThat(svc.isCardPlayable(gd, player1Id, creature,
                    gd.playerManaPools.get(player1Id), 0)).isFalse();
            // The query never spends from the provided pool
            assertThat(hypothetical.getTotal()).isEqualTo(3);
        }

        @Test
        @DisplayName("additionalGenericCost is added on top of the mana cost (targeting tax)")
        void additionalGenericCostApplies() {
            Card creature = simpleCreature("Centaur Courser", "{2}{G}");

            ManaPool exactPool = new ManaPool();
            exactPool.add(com.github.laxika.magicalvibes.model.ManaColor.GREEN);
            exactPool.add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS, 2);

            assertThat(svc.isCardPlayable(gd, player1Id, creature, exactPool, 0)).isTrue();
            assertThat(svc.isCardPlayable(gd, player1Id, creature, exactPool, 1)).isFalse();
        }

        @Test
        @DisplayName("Includes a target-dependent surcharge when the legal target is a creature")
        void targetBasedCostIncreaseApplies() {
            Card spell = new Card();
            spell.setName("Vanish into Eternity");
            spell.setType(CardType.INSTANT);
            spell.setManaCost("{2}{W}");
            var creaturePredicate = new PermanentIsCreaturePredicate();
            spell.addStaticEffect(ModifyOwnCastCostForTargetingEffect.moreIfTargeting(
                    TargetPredicates.permanents(creaturePredicate), 3));
            spell.target(TargetFilters.nonlandPermanent())
                    .addSpellEffect(new ExileTargetPermanentEffect());

            Card creatureCard = new Card();
            creatureCard.setName("Creature");
            creatureCard.setType(CardType.CREATURE);
            Permanent creature = new Permanent(creatureCard);
            gd.playerBattlefields.get(player2Id).add(creature);
            when(validTargetService.computeValidTargetsForSpell(gd, spell, player1Id, List.of()))
                    .thenReturn(new ValidTargetsResponse(List.of(creature.getId()), List.of(), 1, 1,
                            "Target must be a nonland permanent"));
            when(validTargetService.hasValidTargetsForSpell(gd, spell, player1Id, null)).thenReturn(true);
            when(gameQueryService.findPermanentById(gd, creature.getId())).thenReturn(creature);
            when(predicateEvaluationService.matchesPermanentPredicate(
                    eq(creature), eq(creaturePredicate), any(FilterContext.class))).thenReturn(true);

            ManaPool pool = new ManaPool();
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.WHITE);
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS, 2);
            assertThat(svc.isCardPlayable(gd, player1Id, spell, pool, 0)).isFalse();

            pool.add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS, 3);
            assertThat(svc.isCardPlayable(gd, player1Id, spell, pool, 0)).isTrue();
        }

        @Test
        @DisplayName("A battlefield targeting reduction makes the spell playable only when a legal target qualifies")
        void targetingReductionNeedsQualifyingLegalTarget() {
            Card ouphe = new Card();
            ouphe.addStaticEffect(ModifyCostForTargetingEffect.spellsTargeting(
                    TargetPredicates.permanents(new PermanentIsSourcePermanentPredicate()), -2, CostModificationScope.ALL));
            Permanent source = new Permanent(ouphe);
            gd.playerBattlefields.get(player2Id).add(source);
            Permanent other = new Permanent(new Card());
            gd.playerBattlefields.get(player2Id).add(other);
            lenient().when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);
            lenient().when(gameQueryService.findPermanentById(gd, other.getId())).thenReturn(other);
            lenient().when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class),
                            eq(new PermanentIsSourcePermanentPredicate()), any(FilterContext.class)))
                    .thenAnswer(inv -> ((Permanent) inv.getArgument(0)).getId().equals(
                            ((FilterContext) inv.getArgument(2)).sourcePermanentId()));

            lenient().when(predicateEvaluationService.matchesCardPredicate(
                    any(), any(CardTruePredicate.class), any(), any(), any())).thenReturn(true);
            Card spell = new Card();
            spell.setName("Shock");
            spell.setType(CardType.INSTANT);
            spell.setManaCost("{2}{R}");
            spell.target(TargetFilters.nonlandPermanent()).addSpellEffect(new ExileTargetPermanentEffect());
            when(validTargetService.hasValidTargetsForSpell(gd, spell, player1Id, null)).thenReturn(true);
            ManaPool pool = new ManaPool();
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.RED);

            when(validTargetService.computeValidTargetsForSpell(gd, spell, player1Id, List.of()))
                    .thenReturn(new ValidTargetsResponse(List.of(other.getId()), List.of(), 1, 1, "target"));
            assertThat(svc.isCardPlayable(gd, player1Id, spell, pool, 0)).isFalse();

            when(validTargetService.computeValidTargetsForSpell(gd, spell, player1Id, List.of()))
                    .thenReturn(new ValidTargetsResponse(List.of(other.getId(), source.getId()), List.of(), 1, 1,
                            "target"));
            assertThat(svc.isCardPlayable(gd, player1Id, spell, pool, 0)).isTrue();
        }

        @Test
        @DisplayName("An own targeting reduction makes the spell playable only when a legal target qualifies")
        void ownTargetingReductionNeedsQualifyingLegalTarget() {
            var tapped = new com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate();
            Card spell = new Card();
            spell.setName("Ajani's Response");
            spell.setType(CardType.INSTANT);
            spell.setManaCost("{4}{W}");
            spell.addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                    TargetPredicates.permanents(tapped), 3));
            spell.target(TargetFilters.creature()).addSpellEffect(new ExileTargetPermanentEffect());
            Permanent untappedCreature = new Permanent(new Card());
            Permanent tappedCreature = new Permanent(new Card());
            gd.playerBattlefields.get(player2Id).add(untappedCreature);
            gd.playerBattlefields.get(player2Id).add(tappedCreature);
            lenient().when(gameQueryService.findPermanentById(gd, untappedCreature.getId())).thenReturn(untappedCreature);
            lenient().when(gameQueryService.findPermanentById(gd, tappedCreature.getId())).thenReturn(tappedCreature);
            lenient().when(predicateEvaluationService.matchesPermanentPredicate(
                    eq(tappedCreature), eq(tapped), any(FilterContext.class))).thenReturn(true);
            when(validTargetService.hasValidTargetsForSpell(gd, spell, player1Id, null)).thenReturn(true);
            ManaPool pool = new ManaPool();
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.WHITE);
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS);

            when(validTargetService.computeValidTargetsForSpell(gd, spell, player1Id, List.of()))
                    .thenReturn(new ValidTargetsResponse(List.of(untappedCreature.getId()), List.of(), 1, 1, "target"));
            assertThat(svc.isCardPlayable(gd, player1Id, spell, pool, 0)).isFalse();

            when(validTargetService.computeValidTargetsForSpell(gd, spell, player1Id, List.of()))
                    .thenReturn(new ValidTargetsResponse(List.of(untappedCreature.getId(), tappedCreature.getId()),
                            List.of(), 1, 1, "target"));
            assertThat(svc.isCardPlayable(gd, player1Id, spell, pool, 0)).isTrue();
        }

        @Test
        @DisplayName("An own targeting reduction counts a legal graveyard card target")
        void ownTargetingReductionCountsGraveyardTarget() {
            var creatureCard = new com.github.laxika.magicalvibes.model.filter.CardTypePredicate(CardType.CREATURE);
            Card spell = new Card();
            spell.setName("No One Left Behind");
            spell.setType(CardType.SORCERY);
            spell.setManaCost("{4}{B}");
            spell.addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                    TargetPredicates.graveyardCards(creatureCard,
                            com.github.laxika.magicalvibes.model.GraveyardSearchScope.ALL_GRAVEYARDS), 3));
            Card buried = new Card();
            lenient().when(gameQueryService.findCardInGraveyardById(gd, buried.getId())).thenReturn(buried);
            lenient().when(gameQueryService.findGraveyardOwnerById(gd, buried.getId())).thenReturn(player1Id);
            lenient().when(predicateEvaluationService.matchesCardPredicate(buried, creatureCard, spell.getId(), gd))
                    .thenReturn(true);
            lenient().when(validTargetService.hasValidTargetsForSpell(gd, spell, player1Id, null)).thenReturn(true);
            when(validTargetService.computeValidTargetsForSpell(gd, spell, player1Id, List.of()))
                    .thenReturn(new ValidTargetsResponse(List.of(), List.of(), List.of(buried.getId()), 1, 1,
                            "target"));
            gd.currentStep = TurnStep.PRECOMBAT_MAIN;
            ManaPool pool = new ManaPool();
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.BLACK);
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS);

            assertThat(svc.isCardPlayable(gd, player1Id, spell, pool, 0)).isTrue();
        }

        @Test
        @DisplayName("An own colored targeting reduction counts a spell on the stack (Brush Off)")
        void ownColoredTargetingReductionCountsStackSpell() {
            var instant = new com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate(
                    Set.of(com.github.laxika.magicalvibes.model.StackEntryType.INSTANT_SPELL));
            Card spell = new Card();
            spell.setName("Brush Off");
            spell.setType(CardType.INSTANT);
            spell.setManaCost("{2}{U}{U}");
            spell.addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                    TargetPredicates.spells(instant), 1).alsoLessColored("{U}"));
            Card bolt = new Card();
            var boltEntry = new com.github.laxika.magicalvibes.model.StackEntry(
                    com.github.laxika.magicalvibes.model.StackEntryType.INSTANT_SPELL,
                    bolt, player2Id, "Bolt", List.of(), 0, null, null);
            lenient().when(gameQueryService.findStackEntryByCardId(gd, bolt.getId())).thenReturn(boltEntry);
            lenient().when(predicateEvaluationService.matchesStackEntryPredicate(
                    gd, boltEntry, instant, player1Id, null, null, null)).thenReturn(true);
            lenient().when(validTargetService.hasValidTargetsForSpell(gd, spell, player1Id, null)).thenReturn(true);
            ManaPool pool = new ManaPool();
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.BLUE);
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS);

            when(validTargetService.computeValidTargetsForSpell(gd, spell, player1Id, List.of()))
                    .thenReturn(new ValidTargetsResponse(List.of(), List.of(), 1, 1, "target"));
            assertThat(svc.isCardPlayable(gd, player1Id, spell, pool, 0)).isFalse();

            gd.stack.add(boltEntry);
            when(validTargetService.computeValidTargetsForSpell(gd, spell, player1Id, List.of()))
                    .thenReturn(new ValidTargetsResponse(List.of(bolt.getId()), List.of(), 1, 1, "target"));
            assertThat(svc.isCardPlayable(gd, player1Id, spell, pool, 0)).isTrue();
        }

        @Test
        @DisplayName("An own targeting reduction may come from a later target group the listing does not name")
        void ownTargetingReductionFromLaterTargetGroup() {
            var blue = new PermanentColorInPredicate(Set.of(CardColor.BLUE));
            Card spell = new Card();
            spell.setName("Hunter's Mark");
            spell.setType(CardType.INSTANT);
            spell.setManaCost("{3}{G}");
            spell.addStaticEffect(ModifyOwnCastCostForTargetingEffect.lessIfTargeting(
                    TargetPredicates.permanents(blue), 3));
            spell.target(TargetFilters.creatureYouControl());
            spell.target(TargetFilters.creature()).addSpellEffect(new ExileTargetPermanentEffect());
            Permanent yours = new Permanent(new Card());
            gd.playerBattlefields.get(player1Id).add(yours);
            lenient().when(gameQueryService.findPermanentById(gd, yours.getId())).thenReturn(yours);
            lenient().when(validTargetService.hasValidTargetsForSpell(gd, spell, player1Id, null)).thenReturn(true);
            when(validTargetService.computeValidTargetsForSpell(gd, spell, player1Id, List.of()))
                    .thenReturn(new ValidTargetsResponse(List.of(yours.getId()), List.of(), 2, 2, "target"));
            ManaPool pool = new ManaPool();
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.GREEN);

            assertThat(svc.isCardPlayable(gd, player1Id, spell, pool, 0)).isFalse();

            Permanent blueCreature = new Permanent(new Card());
            gd.playerBattlefields.get(player2Id).add(blueCreature);
            lenient().when(gameQueryService.findPermanentById(gd, blueCreature.getId())).thenReturn(blueCreature);
            lenient().when(predicateEvaluationService.matchesPermanentPredicate(
                    eq(blueCreature), eq(blue), any(FilterContext.class))).thenReturn(true);
            assertThat(svc.isCardPlayable(gd, player1Id, spell, pool, 0)).isTrue();
        }

        @Test
        @DisplayName("Does not apply priority gating — callers evaluate hypothetical states")
        void noPriorityGating() {
            // getPriorityPlayerId is never stubbed: the single-card query must not consult it
            Card creature = simpleCreature("Centaur Courser", "{2}{G}");

            ManaPool pool = new ManaPool();
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.GREEN);
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS, 2);

            assertThat(svc.isCardPlayable(gd, player1Id, creature, pool, 0)).isTrue();
        }

        @Test
        @DisplayName("Exact-X target group is playable at X=0 without a legal target")
        void exactXTargetGroupIsPlayableAtZero() {
            Card card = new Card();
            card.setName("Exact X spell");
            card.setType(CardType.INSTANT);
            card.setManaCost("{X}{U}{B}");
            card.targetExactlyX(new PermanentPredicateTargetFilter(
                    new PermanentTruePredicate(), "Target must be a permanent"), 100)
                    .addSpellEffect(new TapPermanentsEffect(Subjects.target()));

            ManaPool pool = new ManaPool();
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.BLUE);
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.BLACK);

            assertThat(svc.isCardPlayable(gd, player1Id, card, pool, 0)).isTrue();
        }

        @Test
        @DisplayName("Exact-X target group with discard-X cost is playable at X=0 without a legal target")
        void exactXTargetGroupWithDiscardCostIsPlayableAtZero() {
            Card card = new Card();
            card.setName("Discard X exact spell");
            card.setType(CardType.INSTANT);
            card.setManaCost("{W}{W}");
            card.addCastingCost(new DiscardXCardsCost());
            card.targetExactlyX(new PermanentPredicateTargetFilter(
                    new PermanentTruePredicate(), "Target must be a permanent"), 100)
                    .addSpellEffect(new ExileTargetPermanentEffect());

            ManaPool pool = new ManaPool();
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.WHITE, 2);

            assertThat(svc.isCardPlayable(gd, player1Id, card, pool, 0)).isTrue();
        }

        @Test
        @DisplayName("Agrees with getPlayableCardIndices membership for every hand card")
        void agreesWithPlayableList() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);

            gd.playerHands.get(player1Id).add(simpleCreature("Affordable", "{G}"));
            gd.playerHands.get(player1Id).add(simpleCreature("Unaffordable", "{5}{G}"));
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.GREEN);

            List<Integer> playable = svc.getPlayableCardIndices(gd, player1Id, 0);

            for (int i = 0; i < gd.playerHands.get(player1Id).size(); i++) {
                assertThat(svc.isCardPlayable(gd, player1Id, gd.playerHands.get(player1Id).get(i),
                        gd.playerManaPools.get(player1Id), 0))
                        .as("card %d agrees with playable list", i)
                        .isEqualTo(playable.contains(i));
            }
            assertThat(playable).containsExactly(0);
        }

        @Test
        @DisplayName("A spell whose discard additional cost has no other card to discard isn't playable, as in the list")
        void discardCostWithoutAnotherCardAgreesWithList() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            Card card = simpleCreature("Discarding Creature", "{G}");
            card.addCastingCost(new com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost(null, "card"));
            gd.playerHands.get(player1Id).add(card);
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.GREEN);

            assertThat(svc.getPlayableCardIndices(gd, player1Id, 0)).isEmpty();
            assertThat(svc.isCardPlayable(gd, player1Id, card, gd.playerManaPools.get(player1Id), 0)).isFalse();
        }

        @Test
        @DisplayName("A card with its own Adventure is playable through the second Adventure a permanent grants it, as in the list")
        void secondGrantedAdventureAgreesWithList() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            Card granter = new Card();
            granter.setName("Starting Town NPC");
            granter.setType(CardType.CREATURE);
            granter.addStaticEffect(new GrantAdventureToCreatureCardsInHandEffect());
            gd.playerBattlefields.get(player1Id).add(new Permanent(granter));
            Card ownAdventure = new Card();
            ownAdventure.setName("Fertile Footsteps");
            ownAdventure.setType(CardType.SORCERY);
            ownAdventure.setManaCost("{2}{G}");
            Card creature = simpleCreature("Beanstalk Giant", "{6}{G}");
            creature.setBackFaceCard(ownAdventure);
            creature.addCastingOption(new AdventureCast("{2}{G}"));
            gd.playerHands.get(player1Id).add(creature);
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.GREEN);
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS);

            assertThat(svc.getPlayableCardIndices(gd, player1Id, 0)).containsExactly(0);
            assertThat(svc.isCardPlayable(gd, player1Id, creature, gd.playerManaPools.get(player1Id), 0)).isTrue();
        }

        @Test
        @DisplayName("Cost previews do not invalidate an active hand iterator")
        void costPreviewPreservesHandIterator() {
            Card first = simpleCreature("First", "{G}");
            Card second = simpleCreature("Second", "{G}");
            List<Card> hand = gd.playerHands.get(player1Id);
            hand.add(first);
            hand.add(second);

            ManaPool pool = new ManaPool();
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.GREEN);

            for (Card card : hand) {
                assertThat(svc.isCardPlayable(gd, player1Id, card, pool, 0)).isTrue();
            }

            assertThat(gd.playerHands.get(player1Id)).isSameAs(hand).containsExactly(first, second);
        }

        @Test
        @DisplayName("Calls a modal double-faced card's front face castable only when that face can be paid for")
        void frontFaceCastableIgnoresBackFace() {
            Card front = new Card();
            front.setName("Front Face");
            front.setType(CardType.CREATURE);
            front.setManaCost("{2}{G}");
            Card back = new Card();
            back.setName("Back Face");
            back.setType(CardType.CREATURE);
            back.setManaCost("{G}");
            front.setBackFaceCard(back);
            front.setModalDoubleFaced(true);
            gd.playerHands.get(player1Id).add(front);
            ManaPool pool = new ManaPool();
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.GREEN);

            CastCandidate inHand = new CastCandidate(player1Id, front, Zone.HAND);
            assertThat(svc.isCardPlayable(gd, player1Id, front, pool, 0)).isTrue();
            assertThat(svc.isCastableAsItself(gd, inHand, pool, 0)).isFalse();

            pool.add(com.github.laxika.magicalvibes.model.ManaColor.GREEN, 2);

            assertThat(svc.isCastableAsItself(gd, inHand, pool, 0)).isTrue();
            assertThat(svc.isCastableAsItself(gd, inHand, pool, 1)).isFalse();
        }

        @Test
        @DisplayName("Judges a modal double-faced card's back face under the card's identity")
        void judgesTheBackFaceUnderTheCardsIdentity() {
            Card front = simpleCreature("Front Face", "{5}{W}");
            Card back = new Card();
            back.setName("Back Face");
            back.setType(CardType.SORCERY);
            back.setManaCost("{6}{B}");
            front.setBackFaceCard(back);
            front.setModalDoubleFaced(true);
            com.github.laxika.magicalvibes.model.GrantedAlternateCast redCost =
                    new com.github.laxika.magicalvibes.model.GrantedAlternateCast(
                            new com.github.laxika.magicalvibes.model.AlternateHandCast("{R}"), false);
            lenient().when(gameQueryService.handAlternativeCosts(eq(gd), eq(player1Id),
                    argThat(card -> card != null && card.getName().equals("Back Face")
                            && card.getId().equals(front.getId())), isNull(), eq(Zone.HAND)))
                    .thenReturn(List.of(com.github.laxika.magicalvibes.model.HandAlternativeCost.perpetual(0, redCost)));

            ManaPool pool = new ManaPool();
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.RED);

            assertThat(svc.isCardPlayable(gd, player1Id, front, pool, 0)).isTrue();
        }
    }

    @Nested
    @DisplayName("getPlayableCardIndices — uses casting services for cost modifiers")
    class GetPlayableCardIndicesTests {

        @Test
        @DisplayName("Creature with cost reduction becomes playable")
        void creatureWithCostReductionIsPlayable() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);

            // Heartless Summoning: creatures cost {2} less
            Card reducer = new Card();
            reducer.setName("Heartless Summoning");
            reducer.setType(CardType.ENCHANTMENT);
            reducer.addStaticEffect(new ReduceCastCostForMatchingSpellsEffect(new CardTypePredicate(CardType.CREATURE),
                            new Fixed(2), CostModificationScope.SELF));
            evaluateCardTypePredicates();
            gd.playerBattlefields.get(player1Id).add(new Permanent(reducer));

            // Player has {G} and a {2}{G} creature — with -2 reduction, effective cost is {G} only
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.GREEN);

            Card creature = new Card();
            creature.setName("Centaur Courser");
            creature.setType(CardType.CREATURE);
            creature.setManaCost("{2}{G}");
            gd.playerHands.get(player1Id).add(creature);

            List<Integer> playable = svc.getPlayableCardIndices(gd, player1Id, 0);

            assertThat(playable).contains(0);
        }

        @Test
        @DisplayName("A card with its own Adventure is playable when only the Adventure a permanent grants it is affordable")
        void cardIsPlayableThroughGrantedSecondAdventure() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            Card granter = new Card();
            granter.setName("Starting Town NPC");
            granter.setType(CardType.CREATURE);
            granter.addStaticEffect(new GrantAdventureToCreatureCardsInHandEffect());
            gd.playerBattlefields.get(player1Id).add(new Permanent(granter));

            Card ownAdventure = new Card();
            ownAdventure.setName("Fertile Footsteps");
            ownAdventure.setType(CardType.SORCERY);
            ownAdventure.setManaCost("{2}{G}");
            Card creature = new Card();
            creature.setName("Beanstalk Giant");
            creature.setType(CardType.CREATURE);
            creature.setManaCost("{6}{G}");
            creature.setBackFaceCard(ownAdventure);
            creature.addCastingOption(new AdventureCast("{2}{G}"));
            gd.playerHands.get(player1Id).add(creature);
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.GREEN);
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS);

            assertThat(svc.getPlayableCardIndices(gd, player1Id, 0)).containsExactly(0);
        }

        @Test
        @DisplayName("Foretell reduction makes the action available on an opponent's turn")
        void foretellReductionMakesActionAvailableOnOpponentsTurn() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            gd.activePlayerId = player2Id;

            Card reducer = new Card();
            reducer.setName("Cosmos Charger");
            reducer.setType(CardType.CREATURE);
            reducer.addStaticEffect(new ForetellCostReductionEffect(1, true));
            gd.playerBattlefields.get(player1Id).add(new Permanent(reducer));

            Card foretellCard = new Card();
            foretellCard.setName("Foretell Card");
            foretellCard.setType(CardType.INSTANT);
            foretellCard.addCastingOption(new ForetellCast("{1}{U}"));
            gd.playerHands.get(player1Id).add(foretellCard);
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS);

            assertThat(svc.getPlayableForetellIndices(gd, player1Id)).containsExactly(0);
        }

        @Test
        @DisplayName("A plot card is plottable with its plot cost in the pool, in its owner's main phase only")
        void plottableForItsPlotCostInTheMainPhase() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            Card plotCard = new Card();
            plotCard.setName("Plot Card");
            plotCard.setType(CardType.CREATURE);
            plotCard.setKeywords(Set.of(Keyword.PLOT));
            plotCard.addCastingOption(new AlternateHandCast("{1}"));
            gd.playerHands.get(player1Id).add(plotCard);

            assertThat(svc.getPlottableCardIndices(gd, player1Id)).isEmpty();

            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS);
            assertThat(svc.getPlottableCardIndices(gd, player1Id)).containsExactly(0);

            gd.currentStep = TurnStep.UPKEEP;
            assertThat(svc.getPlottableCardIndices(gd, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("Over-reduction floors at colored pips: playable with only the colored mana, not with an empty pool")
        void overReductionFloorsAtColoredPips() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);

            // Reducer discounts creatures by {5} — more than this creature's {2} generic portion.
            Card reducer = new Card();
            reducer.setName("Big Reducer");
            reducer.setType(CardType.ENCHANTMENT);
            reducer.addStaticEffect(new ReduceCastCostForMatchingSpellsEffect(new CardTypePredicate(CardType.CREATURE),
                            new Fixed(5), CostModificationScope.SELF));
            evaluateCardTypePredicates();
            gd.playerBattlefields.get(player1Id).add(new Permanent(reducer));

            Card creature = new Card();
            creature.setName("Centaur Courser");
            creature.setType(CardType.CREATURE);
            creature.setManaCost("{2}{G}");
            gd.playerHands.get(player1Id).add(creature);

            // Empty pool: the over-reduction must NOT pay the {G} pip — unplayable.
            assertThat(svc.getPlayableCardIndices(gd, player1Id, 0)).doesNotContain(0);

            // A single {G}: colored pip satisfied, generic floored to 0 — playable.
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.GREEN);
            assertThat(svc.getPlayableCardIndices(gd, player1Id, 0)).contains(0);
        }

        @Test
        @DisplayName("Spell taxed by opponent permanent becomes unplayable without enough mana")
        void spellTaxedByOpponentBecomesUnplayable() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);

            // Opponent has Thalia: instants/sorceries cost {1} more
            Card thalia = new Card();
            thalia.setName("Thalia");
            thalia.setType(CardType.CREATURE);
            thalia.addStaticEffect(new IncreaseSpellCostEffect(new CardAnyOfPredicate(List.of(
                            new CardTypePredicate(CardType.INSTANT),
                            new CardTypePredicate(CardType.SORCERY))), 1, CostModificationScope.OPPONENT));
            evaluateCardTypePredicates();
            gd.playerBattlefields.get(player2Id).add(new Permanent(thalia));

            // Player has exactly {R} — Lightning Bolt costs {R} + {1} tax = can't afford
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.RED);

            Card bolt = new Card();
            bolt.setName("Lightning Bolt");
            bolt.setType(CardType.INSTANT);
            bolt.setManaCost("{R}");
            gd.playerHands.get(player1Id).add(bolt);

            List<Integer> playable = svc.getPlayableCardIndices(gd, player1Id, 0);

            assertThat(playable).doesNotContain(0);
        }

        @Test
        @DisplayName("Land is playable during main phase regardless of cost modifiers")
        void landPlayableDuringMainPhase() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(gameQueryService.getMaxLandsThisTurn(gd, player1Id)).thenReturn(1);

            Card land = new Card();
            land.setName("Forest");
            land.setType(CardType.LAND);
            gd.playerHands.get(player1Id).add(land);

            List<Integer> playable = svc.getPlayableCardIndices(gd, player1Id, 0);

            assertThat(playable).contains(0);
        }
    }

    @Nested
    @DisplayName("legalCasts — every way to cast from a hand or the command zone")
    class LegalCastsTests {

        private Card creature(String name, String manaCost) {
            Card card = new Card();
            card.setName(name);
            card.setType(CardType.CREATURE);
            card.setManaCost(manaCost);
            return card;
        }

        @Test
        @DisplayName("Lists each castable face of a modal double-faced card, and a land as a land play")
        void listsEachFaceAndLandPlays() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(gameQueryService.getMaxLandsThisTurn(gd, player1Id)).thenReturn(1);
            Card front = creature("Front Face", "{G}");
            Card back = new Card();
            back.setName("Back Face");
            back.setType(CardType.SORCERY);
            back.setManaCost("{G}");
            front.setBackFaceCard(back);
            front.setModalDoubleFaced(true);
            Card land = new Card();
            land.setName("Forest");
            land.setType(CardType.LAND);
            gd.playerHands.get(player1Id).add(front);
            gd.playerHands.get(player1Id).add(land);
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.GREEN);

            assertThat(svc.castLegality().legalCasts(gd, player1Id, gd.playerManaPools.get(player1Id)))
                    .containsExactlyInAnyOrder(
                            new com.github.laxika.magicalvibes.service.cast.CastOption(Zone.HAND, player1Id,
                                    front.getId(), 0, com.github.laxika.magicalvibes.service.cast.CastOption.Face.FRONT,
                                    com.github.laxika.magicalvibes.service.cast.CastOption.Route.ZONE_CAST, false),
                            new com.github.laxika.magicalvibes.service.cast.CastOption(Zone.HAND, player1Id,
                                    front.getId(), 0, com.github.laxika.magicalvibes.service.cast.CastOption.Face.BACK,
                                    com.github.laxika.magicalvibes.service.cast.CastOption.Route.ZONE_CAST, false),
                            new com.github.laxika.magicalvibes.service.cast.CastOption(Zone.HAND, player1Id,
                                    land.getId(), 1, com.github.laxika.magicalvibes.service.cast.CastOption.Face.FRONT,
                                    com.github.laxika.magicalvibes.service.cast.CastOption.Route.ZONE_CAST, true));
        }

        @Test
        @DisplayName("Lists nothing for a player who doesn't hold priority")
        void listsNothingWithoutPriority() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player2Id);
            gd.playerHands.get(player1Id).add(creature("Bears", "{G}"));
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.GREEN);

            assertThat(svc.castLegality().legalCasts(gd, player1Id, gd.playerManaPools.get(player1Id))).isEmpty();
        }

        @Test
        @DisplayName("Lists the cards of the hand Sen Triplets lets its controller play from, without naming it as a cast in progress")
        void listsAnotherPlayersHandUnderSenTriplets() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Sen Triplets", null, player1Id,
                    new com.github.laxika.magicalvibes.model.effect.SenTripletsUpkeepEffect(), player2Id,
                    Duration.UNTIL_END_OF_TURN));
            gd.playerHands.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
            Card opponentsCard = creature("Opponent's Bears", "{G}");
            gd.playerHands.get(player2Id).add(creature("Opponent's Giant", "{5}{G}"));
            gd.playerHands.get(player2Id).add(opponentsCard);
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.GREEN);

            assertThat(svc.getPlayableIndicesFromHandOf(gd, player1Id, player2Id)).containsExactly(1);
            assertThat(svc.castLegality().legalCasts(gd, player1Id, gd.playerManaPools.get(player1Id)))
                    .extracting(com.github.laxika.magicalvibes.service.cast.CastOption::cardId,
                            com.github.laxika.magicalvibes.service.cast.CastOption::zoneOwnerId)
                    .containsExactly(org.assertj.core.groups.Tuple.tuple(opponentsCard.getId(), player2Id));
            assertThat(gd.foreignHandPlayPlayerId).isNull();
            assertThat(gd.foreignHandOwnerId).isNull();
        }

        @Test
        @DisplayName("Prices a commander with its commander tax and leaves no commander cast named afterwards")
        void pricesCommanderWithTax() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            Card commander = creature("Commander", "{G}");
            gd.playerCommanders.put(player1Id, List.of(commander));
            gd.playerCommandZones.put(player1Id, new ArrayList<>(List.of(commander)));
            lenient().when(gameQueryService.canCastSpellFromZone(gd, commander, Zone.COMMAND, player1Id))
                    .thenReturn(true);
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.GREEN);

            assertThat(svc.getPlayableCommanders(gd, player1Id)).containsExactly(commander);
            assertThat(svc.isCastableAsItself(gd, new CastCandidate(player1Id, commander, Zone.COMMAND),
                    gd.playerManaPools.get(player1Id), 0)).isTrue();

            gd.commanderTaxByCardId.put(commander.getId(), 2);

            assertThat(svc.getPlayableCommanders(gd, player1Id)).isEmpty();
            assertThat(svc.isCastableAsItself(gd, new CastCandidate(player1Id, commander, Zone.COMMAND),
                    gd.playerManaPools.get(player1Id), 0)).isFalse();
            assertThat(gd.commandCastPlayerId).isNull();
            assertThat(gd.commandCastCardId).isNull();
        }
    }

    @Nested
    @DisplayName("revealed library top cards")
    class RevealedLibraryTopCards {

        private void topCard() {
            Card top = new Card();
            top.setName("Forest");
            top.setType(CardType.LAND);
            gd.playerDecks.get(player1Id).add(top);
            when(cardViewFactory.create(top)).thenReturn(org.mockito.Mockito.mock(CardView.class));
        }

        @Test
        @DisplayName("A permanent letting its controller play lands from the top of their library shows them that card, and not the opponent")
        void landPlayPermissionShowsTopCardToController() {
            Card augur = new Card();
            augur.setName("Augur of Autumn");
            augur.setType(CardType.CREATURE);
            augur.addStaticEffect(new com.github.laxika.magicalvibes.model.effect.PlayLandsFromTopOfLibraryEffect(null));
            gd.playerBattlefields.get(player1Id).add(new Permanent(augur));
            topCard();

            assertThat(projectionFactory.getRevealedLibraryTopCards(gd, player1Id).getFirst()).hasSize(1);
            assertThat(projectionFactory.getRevealedLibraryTopCards(gd, player2Id).getFirst()).isEmpty();
        }

        @Test
        @DisplayName("A permission to play lands from the top of the library shows the card even with no permanents")
        void landPlayPermissionWithoutPermanentsShowsTopCard() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1Id,
                new PlayLandsFromTopOfLibraryEffect(), player1Id, Duration.UNTIL_END_OF_TURN));
            topCard();

            assertThat(projectionFactory.getRevealedLibraryTopCards(gd, player1Id).getFirst()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("getPlayableFlashbackIndices — graveyard spells")
    class GetPlayableFlashbackIndicesTests {

        @Test
        @DisplayName("A split card is playable from the graveyard when only its second half is affordable")
        void splitCardPlayableWhenOnlySecondHalfIsAffordable() {
            Card split = splitCardInGraveyardWithPlayGrant();
            gd.playerManaPools.get(player1Id).add(ManaColor.BLUE, 2);

            assertThat(svc.getPlayableFlashbackIndices(gd, player1Id)).containsExactly(0);
            assertThat(gd.playerGraveyards.get(player1Id)).containsExactly(split);
        }

        @Test
        @DisplayName("A split card is not playable from the graveyard when neither half is affordable")
        void splitCardNotPlayableWhenNeitherHalfIsAffordable() {
            splitCardInGraveyardWithPlayGrant();
            gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 2);

            assertThat(svc.getPlayableFlashbackIndices(gd, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("Lists a graveyard card once for each permission it may be cast through whose cost is affordable")
        void listsEachAffordablePermissionAsItsOwnRoute() {
            Card bolt = flashbackInstantInGraveyardWithPlayGrant();
            gd.playerManaPools.get(player1Id).add(ManaColor.RED, 2);

            assertThat(svc.castLegality().legalCasts(gd, player1Id, Zone.GRAVEYARD, player1Id,
                    gd.playerManaPools.get(player1Id), 0))
                    .containsExactlyInAnyOrder(graveyardOption(bolt, "flashback"),
                            graveyardOption(bolt, "play-permission"));
        }

        @Test
        @DisplayName("Lists only the permission whose cost the pool pays")
        void listsOnlyTheAffordableRoute() {
            Card bolt = flashbackInstantInGraveyardWithPlayGrant();
            gd.playerManaPools.get(player1Id).add(ManaColor.RED);

            assertThat(svc.castLegality().legalCasts(gd, player1Id, Zone.GRAVEYARD, player1Id,
                    gd.playerManaPools.get(player1Id), 0))
                    .containsExactly(graveyardOption(bolt, "flashback"));
            assertThat(svc.getPlayableFlashbackIndices(gd, player1Id)).containsExactly(0);
        }

        @Test
        @DisplayName("Lists no graveyard spell when spells can't be cast from graveyards")
        void listsNothingWhenGraveyardCastsAreBarred() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            Card bolt = new Card();
            bolt.setName("Graveyard Bolt");
            bolt.setType(CardType.INSTANT);
            bolt.setManaCost("{1}{R}");
            bolt.addCastingOption(new com.github.laxika.magicalvibes.model.FlashbackCast("{R}"));
            gd.playerGraveyards.get(player1Id).add(bolt);
            gd.playerManaPools.get(player1Id).add(ManaColor.RED, 2);

            assertThat(svc.getPlayableFlashbackIndices(gd, player1Id)).isEmpty();
        }

        private com.github.laxika.magicalvibes.service.cast.CastOption graveyardOption(Card card, String permissionId) {
            return new com.github.laxika.magicalvibes.service.cast.CastOption(Zone.GRAVEYARD, player1Id, card.getId(),
                    0, com.github.laxika.magicalvibes.service.cast.CastOption.Face.FRONT,
                    new com.github.laxika.magicalvibes.service.cast.CastOption.Route.GraveyardPermission(permissionId),
                    false);
        }

        /** A "{1}{R}" instant with flashback {R} in player 1's graveyard, which they may also play from there. */
        private Card flashbackInstantInGraveyardWithPlayGrant() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(gameQueryService.canPlayerCastSpellsFromZone(gd, player1Id, Zone.GRAVEYARD)).thenReturn(true);
            when(gameQueryService.canCastSpellFromZone(eq(gd), any(), eq(Zone.GRAVEYARD), eq(player1Id)))
                    .thenReturn(true);
            Card bolt = new Card();
            bolt.setName("Graveyard Bolt");
            bolt.setType(CardType.INSTANT);
            bolt.setManaCost("{1}{R}");
            bolt.addCastingOption(new com.github.laxika.magicalvibes.model.FlashbackCast("{R}"));
            gd.playerGraveyards.get(player1Id).add(bolt);
            gd.addFloatingEffect(FloatingContinuousEffect.onCard("Test", null, player1Id,
                    new GameData.GraveyardCardPlayGrant(player1Id, false), bolt.getId(), Zone.GRAVEYARD,
                    Duration.UNTIL_END_OF_TURN));
            return bolt;
        }

        /** A "{1}{R} // {1}{U}" instant split card in player 1's graveyard, which they may play from there. */
        private Card splitCardInGraveyardWithPlayGrant() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(gameQueryService.canPlayerCastSpellsFromZone(gd, player1Id, Zone.GRAVEYARD)).thenReturn(true);
            when(gameQueryService.canCastSpellFromZone(eq(gd), any(), eq(Zone.GRAVEYARD), eq(player1Id)))
                    .thenReturn(true);
            FreeCastChecks freeCastChecks = mock(FreeCastChecks.class);
            lenient().when(freeCastChecks.hasLegalModes(any(), any(), any(), any(), anyBoolean(), any(), any()))
                    .thenReturn(true);
            org.springframework.test.util.ReflectionTestUtils.setField(svc.castLegality(), "freeCastChecks",
                    freeCastChecks);
            Card split = new Card();
            split.setName("Red Half // Blue Half");
            split.setType(CardType.INSTANT);
            split.setManaCost("{1}{R}");
            split.setSplitHalves(List.of(instantHalf("Red Half", "{1}{R}", CardColor.RED),
                    instantHalf("Blue Half", "{1}{U}", CardColor.BLUE)));
            split.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Red Half", List.of()).withManaCost("{1}{R}"),
                    new ChooseOneEffect.ChooseOneOption("Blue Half", List.of()).withManaCost("{1}{U}"))));
            gd.playerGraveyards.get(player1Id).add(split);
            gd.addFloatingEffect(FloatingContinuousEffect.onCard("Test", null, player1Id,
                    new GameData.GraveyardCardPlayGrant(player1Id, false), split.getId(), Zone.GRAVEYARD,
                    Duration.UNTIL_END_OF_TURN));
            return split;
        }

        private static OracleData instantHalf(String name, String manaCost, CardColor color) {
            return new OracleData(name, CardType.INSTANT, Set.of(), manaCost, color, List.of(color), List.of(color),
                    Set.of(), List.of(), null, null, null, Set.of(), null, null, null);
        }
    }

    @Nested
    @DisplayName("getPlayableGraveyardLandIndices")
    class GetPlayableGraveyardLandIndicesTests {

        @Test
        @DisplayName("Recognizes a Mayhem land after it was discarded this turn")
        void recognizesMayhemLand() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(gameQueryService.getMaxLandsThisTurn(gd, player1Id)).thenReturn(1);
            when(conditionEvaluationService.isMet(eq(gd), any(), any())).thenReturn(true);

            Card land = new Card();
            land.setName("Mayhem Land");
            land.setType(CardType.LAND);
            land.addCastingOption(new GraveyardCast(new CardDiscardedThisTurn()));
            gd.playerGraveyards.get(player1Id).add(land);

            assertThat(svc.getPlayableGraveyardLandIndices(gd, player1Id)).containsExactly(0);
        }
    }

    @Nested
    @DisplayName("getPotentialPayableAbilityIndices — abilities payable after tapping mana sources")
    class GetPotentialPayableAbilityIndicesTests {

        /** A land with one basic land type, which taps for that type's mana (CR 305.6). */
        private Permanent manaLand(com.github.laxika.magicalvibes.model.ManaColor color) {
            Card card = new Card();
            card.setName(color + " land");
            card.setType(CardType.LAND);
            Permanent land = new Permanent(card);
            lenient().when(gameQueryService.intrinsicBasicLandManaColors(same(gd), same(land)))
                    .thenReturn(Set.of(color));
            return land;
        }

        private Permanent abilitySource(String name, com.github.laxika.magicalvibes.model.ActivatedAbility ability) {
            Card card = new Card();
            card.setName(name);
            card.setType(CardType.CREATURE);
            card.addActivatedAbility(ability);
            return new Permanent(card);
        }

        @Test
        @DisplayName("Ability is listed when untapped sources can produce its colors")
        void abilityPayableWhenSourceColorsMatch() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(gameQueryService.canActivateManaAbility(same(gd), any())).thenReturn(true);

            Permanent source = abilitySource("Twinblade Paladin",
                    new com.github.laxika.magicalvibes.model.ActivatedAbility(
                            false, "{W}{W}", List.of(), "gain double strike"));
            gd.playerBattlefields.get(player1Id).add(source);
            gd.playerBattlefields.get(player1Id).add(manaLand(com.github.laxika.magicalvibes.model.ManaColor.WHITE));
            gd.playerBattlefields.get(player1Id).add(manaLand(com.github.laxika.magicalvibes.model.ManaColor.WHITE));

            assertThat(svc.getPotentialPayableAbilityIndices(gd, player1Id))
                    .containsExactly(java.util.Map.entry(source.getId(), List.of(0)));
        }

        @Test
        @DisplayName("Ability is not listed when the source colors can't meet the cost")
        void abilityNotPayableWhenColorsCantMeet() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(gameQueryService.canActivateManaAbility(same(gd), any())).thenReturn(true);

            Permanent source = abilitySource("Twinblade Paladin",
                    new com.github.laxika.magicalvibes.model.ActivatedAbility(
                            false, "{W}{W}", List.of(), "gain double strike"));
            gd.playerBattlefields.get(player1Id).add(source);
            gd.playerBattlefields.get(player1Id).add(manaLand(com.github.laxika.magicalvibes.model.ManaColor.GREEN));
            gd.playerBattlefields.get(player1Id).add(manaLand(com.github.laxika.magicalvibes.model.ManaColor.GREEN));

            assertThat(svc.getPotentialPayableAbilityIndices(gd, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("Ability is listed when the player may spend white mana as though it were red (CR 609.4b)")
        void abilityPayableUnderPlayerSpendingPermission() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(gameQueryService.canActivateManaAbility(same(gd), any())).thenReturn(true);
            when(gameQueryService.canSpendWhiteManaAsRed(gd, player1Id)).thenReturn(true);

            Permanent source = abilitySource("Firebreather",
                    new com.github.laxika.magicalvibes.model.ActivatedAbility(
                            false, "{R}", List.of(), "gets +1/+0"));
            gd.playerBattlefields.get(player1Id).add(source);
            gd.playerBattlefields.get(player1Id).add(manaLand(com.github.laxika.magicalvibes.model.ManaColor.WHITE));

            assertThat(svc.getPotentialPayableAbilityIndices(gd, player1Id))
                    .containsExactly(java.util.Map.entry(source.getId(), List.of(0)));
        }

        @Test
        @DisplayName("Ability is listed when its source lets blue mana pay its costs as any color (CR 609.4b)")
        void abilityPayableUnderSourceSpendingPermission() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(gameQueryService.canActivateManaAbility(same(gd), any())).thenReturn(true);

            Permanent source = abilitySource("Quicksilver Elemental",
                    new com.github.laxika.magicalvibes.model.ActivatedAbility(
                            false, "{R}", List.of(), "gets +1/+0"));
            when(gameQueryService.canSpendBlueManaAsAnyColorForActivatedAbilities(gd, source)).thenReturn(true);
            gd.playerBattlefields.get(player1Id).add(source);
            gd.playerBattlefields.get(player1Id).add(manaLand(com.github.laxika.magicalvibes.model.ManaColor.BLUE));

            assertThat(svc.getPotentialPayableAbilityIndices(gd, player1Id))
                    .containsExactly(java.util.Map.entry(source.getId(), List.of(0)));
        }

        @Test
        @DisplayName("A {T}-cost ability can't count its own source's mana toward the cost")
        void tapCostAbilityExcludesOwnSourceMana() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(gameQueryService.canActivateManaAbility(same(gd), any())).thenReturn(true);

            // A Rishadan Port-style land: "{T}: Add {C}" plus "{1}, {T}: tap target land".
            Card port = new Card();
            port.setName("Rishadan Port");
            port.setType(CardType.LAND);
            port.addActivatedAbility(ManaAbilities.tapFor(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS));
            port.addActivatedAbility(new com.github.laxika.magicalvibes.model.ActivatedAbility(
                    true, "{1}", List.of(), "tap target land"));
            Permanent portPerm = new Permanent(port);
            gd.playerBattlefields.get(player1Id).add(portPerm);

            // Alone, the Port's own mana can't pay its own {T} ability
            assertThat(svc.getPotentialPayableAbilityIndices(gd, player1Id)).isEmpty();

            // A second mana source makes the ability payable
            gd.playerBattlefields.get(player1Id).add(manaLand(com.github.laxika.magicalvibes.model.ManaColor.GREEN));
            assertThat(svc.getPotentialPayableAbilityIndices(gd, player1Id))
                    .containsExactly(java.util.Map.entry(portPerm.getId(), List.of(1)));
        }

        /** A Mind Stone-style artifact: "{T}: Add {C}" and "{1}, {T}: draw a card". */
        private Permanent manaRock() {
            Card rock = new Card();
            rock.setName("Mind Stone");
            rock.setType(CardType.ARTIFACT);
            rock.addActivatedAbility(ManaAbilities.tapFor(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS));
            rock.addActivatedAbility(new com.github.laxika.magicalvibes.model.ActivatedAbility(
                    true, "{1}", List.of(), "draw a card"));
            Permanent permanent = new Permanent(rock);
            lenient().when(abilityActivationService.getEffectiveActivatedAbilities(same(gd), same(permanent)))
                    .thenReturn(rock.getActivatedAbilities(com.github.laxika.magicalvibes.model.Zone.BATTLEFIELD));
            return permanent;
        }

        @Test
        @DisplayName("A source whose mana abilities can be activated still can't pay its own {T} ability")
        void tapCostAbilityExcludesOwnSourceManaItCouldTapFor() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(gameQueryService.canActivateManaAbility(same(gd), any())).thenReturn(true);
            when(abilityActivationService.canActivateAbility(same(gd), eq(player1Id), any(), eq(0), any()))
                    .thenReturn(true);
            gd.playerBattlefields.get(player1Id).add(manaRock());

            assertThat(svc.getPotentialPayableAbilityIndices(gd, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("Each mana source is judged once across the pools built without each {T} ability's source")
        void manaSourcesJudgedOnceAcrossPoolsWithoutEachSource() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(gameQueryService.canActivateManaAbility(same(gd), any())).thenReturn(true);
            when(abilityActivationService.canActivateAbility(same(gd), eq(player1Id), any(), eq(0), any()))
                    .thenReturn(true);
            Permanent first = manaRock();
            Permanent second = manaRock();
            gd.playerBattlefields.get(player1Id).add(first);
            gd.playerBattlefields.get(player1Id).add(second);

            assertThat(svc.getPotentialPayableAbilityIndices(gd, player1Id)).containsOnly(
                    java.util.Map.entry(first.getId(), List.of(1)),
                    java.util.Map.entry(second.getId(), List.of(1)));
            for (Permanent source : List.of(first, second)) {
                verify(gameQueryService, times(1)).canActivateManaAbility(gd, source);
                verify(abilityActivationService, times(1))
                        .canActivateAbility(same(gd), eq(player1Id), same(source), eq(0), any());
            }
        }

        @Test
        @DisplayName("An ability gated behind counters the source lacks is omitted")
        void counterGatedAbilityOmittedUntilSourceHasCounters() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(gameQueryService.canActivateManaAbility(same(gd), any())).thenReturn(true);

            // Oracle's Vault: "{4}, {T}: exile the top card…" then "{T}: … only with three brick counters".
            Permanent source = abilitySource("Oracle's Vault",
                    new com.github.laxika.magicalvibes.model.ActivatedAbility(
                            true, "{2}", List.of(), "exile the top card of your library")
                            .withRequiredSourceCounters(
                                    com.github.laxika.magicalvibes.model.CounterType.BRICK, 3));
            gd.playerBattlefields.get(player1Id).add(source);
            gd.playerBattlefields.get(player1Id).add(manaLand(com.github.laxika.magicalvibes.model.ManaColor.GREEN));
            gd.playerBattlefields.get(player1Id).add(manaLand(com.github.laxika.magicalvibes.model.ManaColor.GREEN));

            assertThat(svc.getPotentialPayableAbilityIndices(gd, player1Id)).isEmpty();

            source.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.BRICK, 3);
            assertThat(svc.getPotentialPayableAbilityIndices(gd, player1Id))
                    .containsExactly(java.util.Map.entry(source.getId(), List.of(0)));
        }

        @Test
        @DisplayName("A special action counts Powerstone mana but not mana spendable only on abilities")
        void specialActionUsesSpecialActionMana() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);

            Permanent source = abilitySource("Transmogrifying Licid",
                    new com.github.laxika.magicalvibes.model.ActivatedAbility(false, "{1}",
                            List.of(new com.github.laxika.magicalvibes.model.effect.LicidEndEffect()),
                            "{1}: End this effect."));
            gd.playerBattlefields.get(player1Id).add(source);
            ManaPool pool = gd.playerManaPools.get(player1Id);
            new ManaRestriction.Abilities().applyTo(pool, com.github.laxika.magicalvibes.model.ManaColor.COLORLESS, 1);
            new ManaRestriction.ArtifactSpellsOrAbilities().applyTo(pool, com.github.laxika.magicalvibes.model.ManaColor.GREEN, 1);

            assertThat(svc.getPotentialPayableAbilityIndices(gd, player1Id)).isEmpty();

            new ManaRestriction.Powerstone().applyTo(pool, ManaColor.COLORLESS, 1);
            assertThat(svc.getPotentialPayableAbilityIndices(gd, player1Id))
                    .containsExactly(java.util.Map.entry(source.getId(), List.of(0)));
        }

        @Test
        @DisplayName("Abilities without a mana cost are omitted")
        void abilitiesWithoutManaCostOmitted() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(gameQueryService.canActivateManaAbility(same(gd), any())).thenReturn(true);

            Permanent source = abilitySource("Pendelhaven",
                    new com.github.laxika.magicalvibes.model.ActivatedAbility(
                            true, null, List.of(), "pump a 1/1"));
            gd.playerBattlefields.get(player1Id).add(source);
            gd.playerBattlefields.get(player1Id).add(manaLand(com.github.laxika.magicalvibes.model.ManaColor.GREEN));

            assertThat(svc.getPotentialPayableAbilityIndices(gd, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("Floating mana already in the pool counts toward payability")
        void floatingPoolCountsTowardPayable() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);
            when(gameQueryService.canActivateManaAbility(same(gd), any())).thenReturn(true);

            Permanent source = abilitySource("Steel Overseer",
                    new com.github.laxika.magicalvibes.model.ActivatedAbility(
                            false, "{2}", List.of(), "grow artifacts"));
            gd.playerBattlefields.get(player1Id).add(source);
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS, 2);

            assertThat(svc.getPotentialPayableAbilityIndices(gd, player1Id))
                    .containsExactly(java.util.Map.entry(source.getId(), List.of(0)));
        }

        @Test
        @DisplayName("Another player's permanent lists only the abilities any player may activate")
        void otherPlayersPermanentListsOnlyAnyPlayerAbilities() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);

            Card card = new Card();
            card.setName("Glittering Lion");
            card.setType(CardType.CREATURE);
            card.addActivatedAbility(new com.github.laxika.magicalvibes.model.ActivatedAbility(
                    false, "{3}", List.of(), "{3}: Phase out. Any player may activate this ability.")
                    .withActivatableByAnyPlayer());
            card.addActivatedAbility(new com.github.laxika.magicalvibes.model.ActivatedAbility(
                    false, "{1}", List.of(), "{1}: controller-only ability"));
            Permanent lion = new Permanent(card);
            gd.playerBattlefields.get(player2Id).add(lion);
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS, 3);

            assertThat(svc.getPotentialPayableAbilityIndices(gd, player1Id))
                    .containsExactly(java.util.Map.entry(lion.getId(), List.of(0)));
        }

        @Test
        @DisplayName("An ability the player may not activate because of who may activate it is not listed")
        void abilityBarredByItsActivatorRestrictionNotListed() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player1Id);

            Permanent ransom = abilitySource("Soul Ransom",
                    new com.github.laxika.magicalvibes.model.ActivatedAbility(
                            false, "{1}", List.of(), "{1}: Only your opponents may activate this ability.")
                            .withActivatableByAnyPlayer().withActivatableOnlyByOpponents());
            gd.playerBattlefields.get(player1Id).add(ransom);
            gd.playerManaPools.get(player1Id).add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS, 1);
            when(activationLegality.checkAllowed(same(gd), eq(player1Id), any(), any()))
                    .thenReturn(java.util.Optional.of(com.github.laxika.magicalvibes.model.text.GameText.plain(
                            "Only your opponents may activate this ability")));

            assertThat(svc.getPotentialPayableAbilityIndices(gd, player1Id)).isEmpty();
        }

        @Test
        @DisplayName("Empty for a player who does not hold priority")
        void emptyWithoutPriority() {
            when(gameQueryService.getPriorityPlayerId(gd)).thenReturn(player2Id);

            Permanent source = abilitySource("Twinblade Paladin",
                    new com.github.laxika.magicalvibes.model.ActivatedAbility(
                            false, "{W}{W}", List.of(), "gain double strike"));
            gd.playerBattlefields.get(player1Id).add(source);

            assertThat(svc.getPotentialPayableAbilityIndices(gd, player1Id)).isEmpty();
        }
    }

    @Nested
    @DisplayName("getBattlefields — cards exiled with a permanent, shown tucked under it")
    class ExiledWithDisplayTests {

        private Permanent sourcePermanent;

        @BeforeEach
        void addSourcePermanent() {
            Card source = artifact("Mimic Vat");
            sourcePermanent = new Permanent(source);
            gd.playerBattlefields.get(player1Id).add(sourcePermanent);
        }

        private Card artifact(String name) {
            Card card = new Card();
            card.setName(name);
            card.setType(CardType.ARTIFACT);
            return card;
        }

        @Test
        @DisplayName("imprinted card still in exile is listed under its permanent")
        void imprintedCardListedWhileInExile() {
            Card imprinted = artifact("Gravecrawler");
            gd.addToExile(player1Id, imprinted);
            gd.setImprintedCard(sourcePermanent.getCard(), imprinted);

            assertThat(gd.getExiledWithPermanentEntries(sourcePermanent.getId(), sourcePermanent.getCard().getId()))
                    .extracting(com.github.laxika.magicalvibes.model.ExiledCardEntry::card)
                    .containsExactly(imprinted);
        }

        @Test
        @DisplayName("imprint map entry whose card left exile is not listed")
        void imprintedCardNoLongerInExileNotListed() {
            Card imprinted = artifact("Gravecrawler");
            gd.setImprintedCard(sourcePermanent.getCard(), imprinted);
            // Card was never added to exile (e.g. already played from exile)

            assertThat(gd.getExiledWithPermanentEntries(sourcePermanent.getId(), sourcePermanent.getCard().getId()))
                    .isEmpty();
        }

        @Test
        @DisplayName("card recorded both as imprint and source-tracked exile (O-Ring style) appears once")
        void imprintAlsoSourceTrackedListedOnce() {
            Card exiled = artifact("Bound Permanent");
            gd.addToExile(player1Id, exiled, sourcePermanent.getId());
            gd.setImprintedCard(sourcePermanent.getCard(), exiled);

            assertThat(gd.getExiledWithPermanentEntries(sourcePermanent.getId(), sourcePermanent.getCard().getId()))
                    .extracting(com.github.laxika.magicalvibes.model.ExiledCardEntry::card)
                    .containsExactly(exiled);
        }

        @Test
        @DisplayName("face-down entries keep their flag (hideaway imprint and source-tracked exiles)")
        void faceDownEntriesKeepTheirFlag() {
            // Hideaway-style: imprinted face down, exile entry has no source id
            Card hideawayCard = artifact("Hidden Prize");
            gd.addToExile(player1Id, hideawayCard, null, true);
            gd.setImprintedCard(sourcePermanent.getCard(), hideawayCard);
            // Grimoire Thief-style: source-tracked face-down exile
            Card stolenCard = artifact("Stolen Secret");
            gd.addToExile(player2Id, stolenCard, sourcePermanent.getId(), true);

            assertThat(gd.getExiledWithPermanentEntries(sourcePermanent.getId(), sourcePermanent.getCard().getId()))
                    .allMatch(com.github.laxika.magicalvibes.model.ExiledCardEntry::faceDown)
                    .extracting(com.github.laxika.magicalvibes.model.ExiledCardEntry::card)
                    .containsExactly(hideawayCard, stolenCard);
        }

        private CardView cardViewNamed(String name) {
            return CardView.builder()
                    .id(UUID.randomUUID())
                    .name(name)
                    .additionalTypes(Set.of())
                    .supertypes(Set.of())
                    .subtypes(List.of())
                    .keywords(Set.of())
                    .colors(List.of())
                    .activatedAbilities(List.of())
                    .graveyardActivatedAbilities(List.of())
                    .handActivatedAbilities(List.of())
                    .build();
        }

        private PermanentView permanentView(UUID permId, int faceDownCount) {
            return new PermanentView(permId, null, false, false, false, List.of(), false, 0, 0, Set.of(),
                    List.of(), Set.of(), 0, 0, null, null, null, 0, false, java.util.Map.of(), null, 0, false,
                    false, List.of(), List.of(), faceDownCount, List.of(), null);
        }

        @Test
        @DisplayName("face-down exiled cards are collected as a reveal for the permanent's controller")
        void faceDownCardsCollectedForController() {
            Card hidden = artifact("Hidden Prize");
            gd.addToExile(player1Id, hidden, sourcePermanent.getId(), true);
            CardView hiddenView = cardViewNamed("Hidden Prize");
            when(cardViewFactory.create(hidden)).thenReturn(hiddenView);

            var reveals = projectionFactory.collectFaceDownReveals(gd);

            assertThat(reveals).containsOnlyKeys(sourcePermanent.getId());
            assertThat(reveals.get(sourcePermanent.getId()).viewerId()).isEqualTo(player1Id);
            assertThat(reveals.get(sourcePermanent.getId()).cards()).containsExactly(hiddenView);
        }

        @Test
        @DisplayName("face-up exiles produce no reveal entry")
        void faceUpExilesProduceNoReveal() {
            gd.addToExile(player1Id, artifact("Shown Card"), sourcePermanent.getId());

            assertThat(projectionFactory.collectFaceDownReveals(gd)).isEmpty();
        }

        @Test
        @DisplayName("the controller's view gets the face-down cards; the opponent keeps only the count")
        void faceDownCardsRevealedOnlyToController() {
            PermanentView shared = permanentView(sourcePermanent.getId(), 1);
            List<List<PermanentView>> battlefields = List.of(List.of(shared), List.of());
            CardView hiddenView = cardViewNamed("Hidden Prize");
            var reveals = java.util.Map.of(sourcePermanent.getId(),
                    new GameViewProjectionFactory.FaceDownReveal(player1Id, List.of(hiddenView)));

            PermanentView controllerView =
                    projectionFactory.applyFaceDownReveals(battlefields, reveals, player1Id)
                    .getFirst().getFirst();
            assertThat(controllerView.faceDownExiledCards()).containsExactly(hiddenView);
            assertThat(controllerView.faceDownExiledCount()).isZero();

            PermanentView opponentView =
                    projectionFactory.applyFaceDownReveals(battlefields, reveals, player2Id)
                    .getFirst().getFirst();
            assertThat(opponentView).isSameAs(shared);
            assertThat(opponentView.faceDownExiledCards()).isEmpty();
            assertThat(opponentView.faceDownExiledCount()).isEqualTo(1);
        }

        @Test
        @DisplayName("battlefield views receive face-up cards and the face-down count separately")
        void battlefieldViewSplitsFaceUpAndFaceDown() {
            Card faceUpCard = artifact("Welded Artifact");
            gd.addToExile(player1Id, faceUpCard, sourcePermanent.getId());
            Card hiddenCard = artifact("Hidden Card");
            gd.addToExile(player1Id, hiddenCard, sourcePermanent.getId(), true);

            GameQueryService.StaticBonus noBonus = new GameQueryService.StaticBonus(
                    0, 0, Set.of(), Set.of(), false, List.of(), List.of(), Set.of(), List.of(), Set.of(),
                    Set.of(), false, false, false, false, Set.of(), false, 0, 0, false, false);
            when(gameQueryService.explainStaticBonus(gd, sourcePermanent))
                    .thenReturn(new GameQueryService.ExplainedBonus(noBonus, List.of(), List.of()));
            when(permanentViewFactory.create(same(sourcePermanent), anyInt(), anyInt(), any(), anyBoolean(),
                    anyList(), any(), anyList(), any(), anyBoolean(), anyBoolean(), anyBoolean(), anyBoolean(), any(),
                    anyBoolean(), anyBoolean(), any(), anyList(), anyList(), eq(1), any(), any(), anyInt(), any(), any()))
                    .thenReturn(permanentView(sourcePermanent.getId(), 1));

            CardView faceUpView = org.mockito.Mockito.mock(CardView.class);
            when(cardViewFactory.create(faceUpCard)).thenReturn(faceUpView);

            projectionFactory.getBoard(gd).battlefields();

            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<CardView>> faceUpCaptor = ArgumentCaptor.forClass(List.class);
            verify(permanentViewFactory).create(same(sourcePermanent), anyInt(), anyInt(), any(), anyBoolean(),
                    anyList(), any(), anyList(), any(), anyBoolean(), anyBoolean(), anyBoolean(), anyBoolean(), any(),
                    anyBoolean(), anyBoolean(), any(), anyList(), faceUpCaptor.capture(), eq(1), any(), any(), anyInt(), any(),
                    any());
            assertThat(faceUpCaptor.getValue()).containsExactly(faceUpView);
        }
    }

    /**
     * Stubs the mocked predicate service to really evaluate the card-type predicates these tests
     * build, so the cost-modifier scope is exercised rather than an always-true mock.
     */
    private void evaluateCardTypePredicates() {
        lenient().when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any()))
                .thenAnswer(inv -> matchesCardType(inv.getArgument(0), inv.getArgument(1)));
        lenient().when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any(), any()))
                .thenAnswer(inv -> matchesCardType(inv.getArgument(0), inv.getArgument(1)));
        lenient().when(predicateEvaluationService.matchesCardPredicate(
                        any(), any(), any(), any(), any(), any(), any(), any()))
                .thenAnswer(inv -> matchesCardType(inv.getArgument(0), inv.getArgument(1)));
    }

    private static boolean matchesCardType(Card card, CardPredicate predicate) {
        return switch (predicate) {
            case CardTypePredicate p -> card.hasType(p.cardType());
            case CardAnyOfPredicate p -> p.predicates().stream().anyMatch(inner -> matchesCardType(card, inner));
            case null, default -> false;
        };
    }

}
