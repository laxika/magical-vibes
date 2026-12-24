package com.github.laxika.magicalvibes.service.target;

import com.github.laxika.magicalvibes.testutil.PrintedCharacteristics;
import com.github.laxika.magicalvibes.testutil.DamageHistoryFixtures;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.effect.GrantAdventureToCreatureCardsInHandEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsWithSameNameEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyCreatureBlockingThisEffect;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardWithConditionalBonusEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;
import com.github.laxika.magicalvibes.model.effect.GrantAbilityToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.TargetLibraryAction;
import com.github.laxika.magicalvibes.model.effect.PutCardFromOpponentGraveyardOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PlayerDamagedBySourceThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.TargetValidationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;

@ExtendWith(MockitoExtension.class)
class ValidTargetServiceTest {

    @Test
    void optionalTriggeredAbilityCannotTargetShroud() {
        Card source = new Card();
        Permanent target = new Permanent(new Card());
        when(gameQueryService.hasKeyword(gameData, target, Keyword.SHROUD)).thenReturn(true);

        assertThat(validTargetService.isValidTriggeredAbilityPermanentTarget(gameData, source,
                List.of(DealDamageEffect.toTargetCreature(1)), null, target, player1Id)).isFalse();
    }

    @Test
    void optionalTriggeredAbilityCannotTargetAnOpponentsHexproofPermanent() {
        Card source = new Card();
        Permanent target = new Permanent(new Card());
        when(gameQueryService.hasKeyword(gameData, target, Keyword.SHROUD)).thenReturn(false);
        when(gameQueryService.hasKeyword(gameData, target, Keyword.HEXPROOF)).thenReturn(true);
        when(gameQueryService.findPermanentController(gameData, target.getId())).thenReturn(player2Id);

        assertThat(validTargetService.isValidTriggeredAbilityPermanentTarget(gameData, source,
                List.of(DealDamageEffect.toTargetCreature(1)), null, target, player1Id)).isFalse();
    }

    @Mock private GameQueryService gameQueryService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private TargetValidationService targetValidationService;
    @Mock private AmountEvaluationService amountEvaluationService;

    private ValidTargetService validTargetService;

    private GameData gameData;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        PrintedCharacteristics.stubCardTypes(gameQueryService);
        lenient().when(gameQueryService.computeStaticBonus(any(), any()))
                .thenReturn(GameQueryService.StaticBonus.NONE);
        PrintedCharacteristics.stubCasts(predicateEvaluationService, gameQueryService);
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();

        gameData = new GameData(UUID.randomUUID(), "test-game", player1Id, "Player1");
        gameData.playerIds.add(player1Id);
        gameData.playerIds.add(player2Id);
        gameData.orderedPlayerIds.add(player1Id);
        gameData.orderedPlayerIds.add(player2Id);
        gameData.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gameData.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));

        // Use a REAL TargetLegalityService over the mocked GameQueryService/PredicateEvaluationService so the
        // shared structural spell-target core (protection/hexproof/shroud) is exercised through the same mocks
        // this test already stubs. The per-effect @ValidatesTarget validators are mocked to a no-op so the
        // structural + "any target" enumeration behaviour under test is isolated from validator coverage.
        TargetLegalityService targetLegalityService = new TargetLegalityService(
                gameQueryService, predicateEvaluationService, targetValidationService,
                amountEvaluationService, new TargetGroupAssignmentService(gameQueryService, predicateEvaluationService),
                new TargetabilityService(gameQueryService));
        // The "any target" narrowing evaluates TargetPredicates.anyTarget() for real, so it gets a
        // real PredicateEvaluationService over the same mocked GameQueryService the rest of the
        // structural core uses — the mocked one would reject every candidate.
        validTargetService = new ValidTargetService(
                gameQueryService, predicateEvaluationService, targetLegalityService, targetValidationService,
                new TargetPredicateEvaluationService(
                        new PredicateEvaluationService(gameQueryService), targetLegalityService));
        lenient().when(targetValidationService.checkEffectTargets(any(), any())).thenReturn(Optional.empty());
        lenient().when(gameQueryService.withQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
        // Enumeration evaluates the restriction a spell's effects declare ("target creature", "any
        // target") for real, so the mocked GameQueryService has to answer isCreature honestly for the
        // cards these tests build. Individual tests still override it to model animation or a
        // type-changing effect.
        lenient().when(gameQueryService.isCreature(eq(gameData), any(Permanent.class)))
                .thenAnswer(invocation ->
                        invocation.<Permanent>getArgument(1).getCard().hasType(CardType.CREATURE));
        lenient().when(gameQueryService.getEffectiveCardColors(eq(gameData), any(Card.class)))
                .thenAnswer(invocation -> effectiveColors(invocation.getArgument(1)));
        // Ground Seal gate — default open so graveyard enumeration tests are not emptied by the mock.
        lenient().when(gameQueryService.canGraveyardCardsBeTargeted(any())).thenReturn(true);
        lenient().when(predicateEvaluationService.matchesCardPredicate(
                        any(Card.class), any(CardPredicate.class), nullable(UUID.class), eq(gameData),
                        any(UUID.class), nullable(UUID.class), nullable(Integer.class), nullable(Integer.class)))
                .thenAnswer(invocation -> new PredicateEvaluationService(gameQueryService)
                        .matchesCardPredicate(
                                invocation.getArgument(0), invocation.getArgument(1), invocation.getArgument(2),
                                invocation.getArgument(3), invocation.getArgument(4), invocation.getArgument(5),
                                invocation.getArgument(6), invocation.getArgument(7)));
        lenient().when(predicateEvaluationService.matchesCardPredicate(
                        any(Card.class), any(CardPredicate.class), nullable(UUID.class), eq(gameData),
                        any(UUID.class), nullable(UUID.class), nullable(Integer.class), nullable(Integer.class),
                        nullable(Permanent.class), nullable(Integer.class), nullable(String.class)))
                .thenAnswer(invocation -> new PredicateEvaluationService(gameQueryService)
                        .matchesCardPredicate(
                                invocation.getArgument(0), invocation.getArgument(1), invocation.getArgument(2),
                                invocation.getArgument(3), invocation.getArgument(4), invocation.getArgument(5),
                                invocation.getArgument(6), invocation.getArgument(7), invocation.getArgument(8),
                                invocation.getArgument(9), invocation.<String>getArgument(10)));
        lenient().when(predicateEvaluationService.matchesCardPredicateForAbility(
                        any(Card.class), any(CardPredicate.class), nullable(UUID.class), eq(gameData),
                        nullable(UUID.class), nullable(Integer.class), nullable(String.class)))
                .thenAnswer(invocation -> new PredicateEvaluationService(gameQueryService)
                        .matchesCardPredicateForAbility(
                                invocation.getArgument(0), invocation.getArgument(1), invocation.getArgument(2),
                                invocation.getArgument(3), invocation.getArgument(4), invocation.getArgument(5),
                                invocation.<String>getArgument(6)));
        lenient().when(gameQueryService.isArtifact(eq(gameData), any(Permanent.class)))
                .thenAnswer(invocation -> invocation.<Permanent>getArgument(1).getCard().hasType(CardType.ARTIFACT));
        lenient().when(gameQueryService.isLand(eq(gameData), any(Permanent.class)))
                .thenAnswer(invocation -> invocation.<Permanent>getArgument(1).getCard().hasType(CardType.LAND));
        lenient().when(gameQueryService.cardHasType(any(Card.class), any(CardType.class), eq(gameData), nullable(UUID.class)))
                .thenAnswer(invocation -> invocation.<Card>getArgument(0).hasType(invocation.getArgument(1)));
        lenient().when(gameQueryService.cardHasSupertype(
                        any(Card.class), any(CardSupertype.class), eq(gameData), nullable(UUID.class)))
                .thenAnswer(invocation -> invocation.<Card>getArgument(0).getSupertypes()
                        .contains(invocation.<CardSupertype>getArgument(1)));
    }

    private static Set<CardColor> effectiveColors(Card card) {
        Set<CardColor> colors = new HashSet<>(card.getColors());
        if (card.getColor() != null) {
            colors.add(card.getColor());
        }
        return colors;
    }

    // ===== Helpers =====

    private Card createCard() {
        Card card = new Card();
        card.setName("Test Card");
        card.setType(CardType.INSTANT);
        return card;
    }

    private Card createCreatureCard() {
        Card card = new Card();
        card.setName("Test Creature");
        card.setType(CardType.CREATURE);
        card.setPower(2);
        card.setToughness(2);
        return card;
    }

    private Permanent addPermanentToBattlefield(UUID playerId, Card card) {
        Permanent perm = new Permanent(card);
        gameData.playerBattlefields.get(playerId).add(perm);
        return perm;
    }

    // =====================================================================
    // canPermanentBeTargetedBySpell
    // =====================================================================

    @Nested
    @DisplayName("canPermanentBeTargetedBySpell")
    class CanPermanentBeTargetedBySpell {

        @Test
        @DisplayName("returns true when no protection/hexproof/shroud applies")
        void returnsTrue_whenNothingBlocksTargeting() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            Card creatureCard = createCreatureCard();
            Permanent perm = new Permanent(creatureCard);

            boolean result = validTargetService.canPermanentBeTargetedBySpell(gameData, perm, spell, player1Id);

            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("returns false when permanent has protection from spell color")
        void returnsFalse_whenProtectionFromColor() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            Card creatureCard = createCreatureCard();
            Permanent perm = new Permanent(creatureCard);

            when(gameQueryService.hasProtectionFrom(gameData, perm, CardColor.RED)).thenReturn(true);

            boolean result = validTargetService.canPermanentBeTargetedBySpell(gameData, perm, spell, player1Id);

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("returns false when permanent has protection from source card type")
        void returnsFalse_whenProtectionFromCardType() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            Card creatureCard = createCreatureCard();
            Permanent perm = new Permanent(creatureCard);

            when(gameQueryService.hasProtectionFromSourceCardTypes(gameData, perm, spell)).thenReturn(true);

            boolean result = validTargetService.canPermanentBeTargetedBySpell(gameData, perm, spell, player1Id);

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("returns false when permanent has protection from source subtypes")
        void returnsFalse_whenProtectionFromSubtypes() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            Card creatureCard = createCreatureCard();
            Permanent perm = new Permanent(creatureCard);

            when(gameQueryService.hasProtectionFromSourceSubtypes(gameData, perm, spell)).thenReturn(true);

            boolean result = validTargetService.canPermanentBeTargetedBySpell(gameData, perm, spell, player1Id);

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("returns false when permanent has shroud")
        void returnsFalse_whenShroud() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            Card creatureCard = createCreatureCard();
            Permanent perm = new Permanent(creatureCard);

            when(gameQueryService.hasKeyword(gameData, perm, Keyword.SHROUD)).thenReturn(true);

            boolean result = validTargetService.canPermanentBeTargetedBySpell(gameData, perm, spell, player1Id);

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("returns false when opponent's permanent has hexproof")
        void returnsFalse_whenOpponentHexproof() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            Card creatureCard = createCreatureCard();
            Permanent perm = new Permanent(creatureCard);

            when(gameQueryService.hasKeyword(gameData, perm, Keyword.SHROUD)).thenReturn(false);
            when(gameQueryService.hasKeyword(gameData, perm, Keyword.HEXPROOF)).thenReturn(true);
            when(gameQueryService.findPermanentController(gameData, perm.getId())).thenReturn(player2Id);

            boolean result = validTargetService.canPermanentBeTargetedBySpell(gameData, perm, spell, player1Id);

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("returns true when own permanent has hexproof")
        void returnsTrue_whenOwnHexproof() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            Card creatureCard = createCreatureCard();
            Permanent perm = new Permanent(creatureCard);

            when(gameQueryService.hasKeyword(gameData, perm, Keyword.SHROUD)).thenReturn(false);
            // Shared untargetable core checks controller before the hexproof keyword, so for an own
            // permanent the keyword is never consulted; keep the stub lenient.
            lenient().when(gameQueryService.hasKeyword(gameData, perm, Keyword.HEXPROOF)).thenReturn(true);
            when(gameQueryService.findPermanentController(gameData, perm.getId())).thenReturn(player1Id);

            boolean result = validTargetService.canPermanentBeTargetedBySpell(gameData, perm, spell, player1Id);

            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("returns false when opponent's permanent has granted hexproof")
        void returnsFalse_whenOpponentHasGrantedHexproof() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            Card creatureCard = createCreatureCard();
            Permanent perm = new Permanent(creatureCard);

            when(gameQueryService.cantBeTargetedByOpponentSpellsOrAbilities(
                    gameData, perm, player1Id)).thenReturn(true);
            when(gameQueryService.findPermanentController(gameData, perm.getId())).thenReturn(player2Id);

            boolean result = validTargetService.canPermanentBeTargetedBySpell(gameData, perm, spell, player1Id);

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("returns true when own permanent has granted hexproof")
        void returnsTrue_whenOwnGrantedHexproof() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            Card creatureCard = createCreatureCard();
            Permanent perm = new Permanent(creatureCard);

            // The query accounts for ownership: granted hexproof permits the controller's targets.
            when(gameQueryService.cantBeTargetedByOpponentSpellsOrAbilities(
                    gameData, perm, player1Id)).thenReturn(false);
            when(gameQueryService.findPermanentController(gameData, perm.getId())).thenReturn(player1Id);

            boolean result = validTargetService.canPermanentBeTargetedBySpell(gameData, perm, spell, player1Id);

            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("returns false when permanent can't be targeted by spell color")
        void returnsFalse_whenCantBeTargetedBySpellColor() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            Card creatureCard = createCreatureCard();
            Permanent perm = new Permanent(creatureCard);

            when(gameQueryService.cantBeTargetedBySourceColor(gameData, perm, CardColor.RED, player1Id, true)).thenReturn(true);

            boolean result = validTargetService.canPermanentBeTargetedBySpell(gameData, perm, spell, player1Id);

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("returns false when permanent can't be targeted by non-color sources")
        void returnsFalse_whenCantBeTargetedByNonColorSources() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            Card creatureCard = createCreatureCard();
            Permanent perm = new Permanent(creatureCard);

            when(gameQueryService.cantBeTargetedByNonColorSources(gameData, perm, spell, player1Id)).thenReturn(true);

            boolean result = validTargetService.canPermanentBeTargetedBySpell(gameData, perm, spell, player1Id);

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("returns false when target filter rejects the permanent")
        void returnsFalse_whenTargetFilterRejects() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            PlayerPredicateTargetFilter filter = new PlayerPredicateTargetFilter(
                    new PlayerRelationPredicate(PlayerRelation.OPPONENT), "target opponent");
            spell.setCastTimeTargetFilter(filter);
            Card creatureCard = createCreatureCard();
            Permanent perm = new Permanent(creatureCard);

            doThrow(new IllegalStateException("invalid target"))
                    .when(predicateEvaluationService).validateTargetFilter(eq(filter), eq(perm), any(FilterContext.class));

            boolean result = validTargetService.canPermanentBeTargetedBySpell(gameData, perm, spell, player1Id);

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("returns true when target filter accepts the permanent")
        void returnsTrue_whenTargetFilterAccepts() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            PlayerPredicateTargetFilter filter = new PlayerPredicateTargetFilter(
                    new PlayerRelationPredicate(PlayerRelation.OPPONENT), "target opponent");
            spell.setCastTimeTargetFilter(filter);
            Card creatureCard = createCreatureCard();
            Permanent perm = new Permanent(creatureCard);

            // validateTargetFilter does nothing (no throw) → accepted

            boolean result = validTargetService.canPermanentBeTargetedBySpell(gameData, perm, spell, player1Id);

            assertThat(result).isTrue();
        }
    }

    // =====================================================================
    // computeValidTargetsForSpell
    // =====================================================================

    @Nested
    @DisplayName("computeValidTargetsForSpell")
    class ComputeValidTargetsForSpell {

        @Test
        @DisplayName("returns creatures as valid permanent targets for 'any target' spell")
        void returnsCreatures_forAnyTargetSpell() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.toAnyTarget(3));

            Card creatureCard = createCreatureCard();
            Permanent creature = addPermanentToBattlefield(player2Id, creatureCard);

            when(gameQueryService.isCreature(eq(gameData), any(Permanent.class))).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            assertThat(response.validPermanentIds()).contains(creature.getId());
            assertThat(response.validPlayerIds()).containsExactlyInAnyOrder(player1Id, player2Id);
            assertThat(response.prompt()).isEqualTo("Select a target for Test Card");
        }

        @Test
        @DisplayName("excludes non-creature permanents from 'any target' spell targeting")
        void excludesNonCreatures_forAnyTargetSpell() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.toAnyTarget(3));

            Card enchantmentCard = new Card();
            enchantmentCard.setName("Test Enchantment");
            enchantmentCard.setType(CardType.ENCHANTMENT);
            Permanent enchantment = addPermanentToBattlefield(player2Id, enchantmentCard);

            when(gameQueryService.isCreature(eq(gameData), any(Permanent.class))).thenReturn(false);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            assertThat(response.validPermanentIds()).doesNotContain(enchantment.getId());
        }

        @Test
        @DisplayName("returns only permanents for permanent-only targeting spell")
        void returnsOnlyPermanents_forPermanentOnlySpell() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.toTargetCreature(3));

            Card creatureCard = createCreatureCard();
            Permanent creature = addPermanentToBattlefield(player2Id, creatureCard);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            assertThat(response.validPermanentIds()).contains(creature.getId());
            assertThat(response.validPlayerIds()).isEmpty();
        }

        @Test
        @DisplayName("permanent target filter excludes players admitted by an any-target effect")
        void permanentFilterOverridesEffectPlayerCapability() {
            Card spell = createCard();
            spell.target(new PermanentPredicateTargetFilter(
                            new PermanentIsCreaturePredicate(), "Target must be a creature"))
                    .addSpellEffect(DealDamageEffect.toAnyTarget(3));
            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, List.of());

            assertThat(response.validPermanentIds()).containsExactly(creature.getId());
            assertThat(response.validPlayerIds()).isEmpty();
        }

        @Test
        @DisplayName("an effectless spell offers every permanent its declared permanent target allows")
        void effectlessSpellOffersPermanentsFromItsDeclaredTarget() {
            Card spell = createCard();
            spell.target(new PermanentPredicateTargetFilter(
                    new PermanentTruePredicate(), "Target must be a permanent"));
            Permanent ownPermanent = addPermanentToBattlefield(player1Id, createCreatureCard());
            Permanent opponentPermanent = addPermanentToBattlefield(player2Id, createCreatureCard());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, List.of());

            assertThat(response.validPermanentIds())
                    .containsExactlyInAnyOrder(ownPermanent.getId(), opponentPermanent.getId());
            assertThat(response.validPlayerIds()).isEmpty();
        }

        @Test
        @DisplayName("an effectless spell with a declared player target offers players only")
        void effectlessSpellOffersPlayersFromItsDeclaredTarget() {
            Card spell = createCard();
            spell.target(new PlayerPredicateTargetFilter(
                    new PlayerRelationPredicate(PlayerRelation.ANY), "Target must be a player"));
            addPermanentToBattlefield(player2Id, createCreatureCard());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, List.of());

            assertThat(response.validPermanentIds()).isEmpty();
            assertThat(response.validPlayerIds()).containsExactlyInAnyOrder(player1Id, player2Id);
        }

        @Test
        @DisplayName("a spell whose steps only read its declared player target offers the players that target allows")
        void spellReadingItsDeclaredPlayerTargetOffersPlayers() {
            Card spell = createCard();
            spell.target(new PlayerPredicateTargetFilter(
                            new PlayerRelationPredicate(PlayerRelation.OPPONENT), "Target must be an opponent"))
                    .addSpellEffect(new UntapPermanentsEffect(Subjects.controlledBy(
                            Subjects.targetPlayerDeclaredElsewhere(), new PermanentTruePredicate())));
            addPermanentToBattlefield(player2Id, createCreatureCard());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, List.of());

            assertThat(response.validPermanentIds()).isEmpty();
            assertThat(response.validPlayerIds()).containsExactly(player2Id);
        }

        @Test
        @DisplayName("explicit permanent target group excludes players allowed by a bound effect")
        void explicitPermanentGroupOverridesBoundEffectPlayerCapability() {
            Card spell = createCard();
            spell.target(new PermanentPredicateTargetFilter(
                            new PermanentIsCreaturePredicate(), "Targets must be creatures"), 0, 3)
                    .addSpellEffect(DealDamageEffect.toEachTarget(new Fixed(1)));
            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, List.of());

            assertThat(response.validPermanentIds()).containsExactly(creature.getId());
            assertThat(response.validPlayerIds()).isEmpty();
        }

        @Test
        @DisplayName("a chosen mode's target group declared without a filter offers the players its effect can target")
        void unfilteredModeTargetGroupOffersPlayers() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Fire",
                            List.<CardEffect>of(DealDividedDamageEffect.chosenAmongAnyTargets(2)),
                            null, null, 1, 2, false, null),
                    new ChooseOneEffect.ChooseOneOption("Ice", List.of(new DrawCardEffect(1))))));
            // Fire's "one or two targets", as the cast of that mode declares them.
            spell.target(1, 2);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, List.of(), 0);

            assertThat(response.validPlayerIds()).containsExactlyInAnyOrder(player1Id, player2Id);
        }

        @Test
        @DisplayName("returns only players for player-only targeting spell")
        void returnsOnlyPlayers_forPlayerOnlySpell() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.to(Subjects.targetPlayer(), 3));

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            assertThat(response.validPermanentIds()).isEmpty();
            assertThat(response.validPlayerIds()).containsExactlyInAnyOrder(player1Id, player2Id);
        }

        @Test
        @DisplayName("excludes already-selected targets")
        void excludesAlreadySelectedTargets() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.toAnyTarget(3));

            Card creatureCard = createCreatureCard();
            Permanent creature = addPermanentToBattlefield(player2Id, creatureCard);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, List.of(creature.getId()));

            assertThat(response.validPermanentIds()).doesNotContain(creature.getId());
        }

        @Test
        @DisplayName("excludes already-selected player targets")
        void excludesAlreadySelectedPlayerTargets() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.to(Subjects.targetPlayer(), 3));

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, List.of(player1Id));

            assertThat(response.validPlayerIds()).containsExactly(player2Id);
        }

        @Test
        @DisplayName("filters player with shroud")
        void filtersPlayer_withShroud() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.to(Subjects.targetPlayer(), 3));

            when(gameQueryService.playerHasShroud(gameData, player1Id)).thenReturn(false);
            when(gameQueryService.playerHasShroud(gameData, player2Id)).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            assertThat(response.validPlayerIds()).containsExactly(player1Id);
        }

        @Test
        @DisplayName("filters opponent player with hexproof")
        void filtersOpponentPlayer_withHexproof() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.to(Subjects.targetPlayer(), 3));

            when(gameQueryService.playerHasHexproof(gameData, player2Id)).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            assertThat(response.validPlayerIds()).containsExactly(player1Id);
        }

        @Test
        @DisplayName("allows targeting self even when opponent has hexproof — self hexproof check is skipped")
        void allowsSelfTarget_whenOpponentHasHexproof() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.to(Subjects.targetPlayer(), 3));

            when(gameQueryService.playerHasHexproof(gameData, player2Id)).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            // Player1 (caster) can always target themselves; player2 blocked by hexproof
            assertThat(response.validPlayerIds()).containsExactly(player1Id);
        }

        @Test
        @DisplayName("restricts player targeting with OPPONENT relation filter")
        void restrictsToOpponent_withPlayerRelationFilter() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.to(Subjects.targetPlayer(), 3));
            spell.setCastTimeTargetFilter(new PlayerPredicateTargetFilter(
                    new PlayerRelationPredicate(PlayerRelation.OPPONENT), "target opponent"));

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            assertThat(response.validPlayerIds()).containsExactly(player2Id);
        }

        @Test
        @DisplayName("restricts player targeting with SELF relation filter")
        void restrictsToSelf_withPlayerRelationFilter() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.to(Subjects.targetPlayer(), 3));
            spell.setCastTimeTargetFilter(new PlayerPredicateTargetFilter(
                    new PlayerRelationPredicate(PlayerRelation.SELF), "target self"));

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            assertThat(response.validPlayerIds()).containsExactly(player1Id);
        }

        @Test
        @DisplayName("sets prompt for multi-target spells")
        void setsMultiTargetPrompt() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            // Create a multi-target spell via the target builder API
            spell.target(null, 1, 2).addSpellEffect(DealDamageEffect.toAnyTarget(1));
            spell.target(null, 1, 2).addSpellEffect(DealDamageEffect.toAnyTarget(1));

            when(gameQueryService.isCreature(eq(gameData), any(Permanent.class))).thenReturn(true);

            Card creatureCard = createCreatureCard();
            addPermanentToBattlefield(player2Id, creatureCard);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            assertThat(response.prompt()).isEqualTo("Select targets for Test Card");
        }

        @Test
        @DisplayName("excludes permanents with shroud from spell targeting")
        void excludesShroudPermanents() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.toTargetCreature(3));

            Card creatureCard = createCreatureCard();
            Permanent creature = addPermanentToBattlefield(player2Id, creatureCard);

            when(gameQueryService.hasKeyword(gameData, creature, Keyword.SHROUD)).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            assertThat(response.validPermanentIds()).doesNotContain(creature.getId());
        }

        @Test
        @DisplayName("sets minTargets and maxTargets correctly")
        void setsMinMaxTargets() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.target(null, 1, 1).addSpellEffect(DealDamageEffect.toTargetCreature(3));

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            assertThat(response.minTargets()).isEqualTo(1);
            assertThat(response.maxTargets()).isEqualTo(1);
        }

        @Test
        @DisplayName("returns empty response when no valid targets exist and no allowed target types")
        void returnsEmpty_whenNoAllowedTargets() {
            Card spell = createCard();
            // No effects added → no allowed targets

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            assertThat(response.validPermanentIds()).isEmpty();
            assertThat(response.validPlayerIds()).isEmpty();
        }
    }

    // =====================================================================
    // computeValidTargetsForSpell – modal spells
    // =====================================================================

    @Nested
    @DisplayName("computeValidTargetsForSpell - modal spells")
    class ModalSpellTargets {

        private final TargetFilter mode0Filter = new PermanentPredicateTargetFilter(
                new PermanentIsCreaturePredicate(), "Target must be a creature");
        private final TargetFilter mode1Filter = new PermanentPredicateTargetFilter(
                new PermanentIsEnchantmentPredicate(), "Target must be an enchantment");

        private Card createModalSpell() {
            Card spell = createCard();
            spell.setColor(CardColor.GREEN);
            spell.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Destroy target creature",
                            new DestroyTargetPermanentEffect(), mode0Filter),
                    new ChooseOneEffect.ChooseOneOption("Destroy target enchantment",
                            new DestroyTargetPermanentEffect(), mode1Filter)
            )));
            return spell;
        }

        private Permanent addEnchantmentToBattlefield(UUID playerId) {
            Card enchantmentCard = new Card();
            enchantmentCard.setName("Test Enchantment");
            enchantmentCard.setType(CardType.ENCHANTMENT);
            return addPermanentToBattlefield(playerId, enchantmentCard);
        }

        @Test
        @DisplayName("reports no targets when no mode has been selected yet")
        void reportsNoTargets_withoutModeSelection() {
            Card spell = createModalSpell();
            addPermanentToBattlefield(player2Id, createCreatureCard());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            assertThat(response.validPermanentIds()).isEmpty();
            assertThat(response.validPlayerIds()).isEmpty();
        }

        @Test
        @DisplayName("applies mode 0's target filter when mode 0 is selected")
        void appliesChosenModeFilter_mode0() {
            Card spell = createModalSpell();
            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());
            Permanent enchantment = addEnchantmentToBattlefield(player2Id);

            lenient().doThrow(new IllegalStateException("not a creature"))
                    .when(predicateEvaluationService).validateTargetFilter(eq(mode0Filter), eq(enchantment), any(FilterContext.class));

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, List.of(), 0);

            assertThat(response.validPermanentIds()).containsExactly(creature.getId());
        }

        @Test
        void appliesSinglePositionalModeFilter() {
            Card spell = createCard();
            spell.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Destroy a creature",
                            List.of(new DestroyTargetPermanentEffect()), List.of(mode0Filter)))));
            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());
            Permanent enchantment = addEnchantmentToBattlefield(player2Id);
            lenient().doThrow(new IllegalStateException("not a creature"))
                    .when(predicateEvaluationService).validateTargetFilter(
                            eq(mode0Filter), eq(enchantment), any(FilterContext.class));

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, List.of(), 0);

            assertThat(response.validPermanentIds()).containsExactly(creature.getId());
            assertThat(response.minTargets()).isEqualTo(1);
            assertThat(response.maxTargets()).isEqualTo(1);
        }

        @Test
        @DisplayName("applies mode 1's target filter when mode 1 is selected")
        void appliesChosenModeFilter_mode1() {
            Card spell = createModalSpell();
            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());
            Permanent enchantment = addEnchantmentToBattlefield(player2Id);

            lenient().doThrow(new IllegalStateException("not an enchantment"))
                    .when(predicateEvaluationService).validateTargetFilter(eq(mode1Filter), eq(creature), any(FilterContext.class));

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, List.of(), 1);

            assertThat(response.validPermanentIds()).containsExactly(enchantment.getId());
        }

        @Test
        @DisplayName("restricts player targets with the chosen mode's player filter")
        void appliesModePlayerFilter() {
            Card spell = createCard();
            spell.setColor(CardColor.BLACK);
            TargetFilter opponentFilter = new PlayerPredicateTargetFilter(
                    new PlayerRelationPredicate(PlayerRelation.OPPONENT), "target opponent");
            spell.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Deal 3 damage to target opponent",
                            DealDamageEffect.to(Subjects.targetPlayer(), 3), opponentFilter),
                    new ChooseOneEffect.ChooseOneOption("Each player is dealt 3 damage",
                            DealDamageEffect.to(Subjects.eachPlayer(), 3))
            )));

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, List.of(), 0);

            assertThat(response.validPlayerIds()).containsExactly(player2Id);
        }

        @Test
        @DisplayName("resolves choose-two selections from the encoded negative bitmask")
        void resolvesChooseTwoBitmask() {
            Card spell = createCard();
            spell.setColor(CardColor.WHITE);
            spell.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Deal 3 damage to target creature",
                            DealDamageEffect.toTargetCreature(3)),
                    new ChooseOneEffect.ChooseOneOption("Each player is dealt 3 damage",
                            DealDamageEffect.to(Subjects.eachPlayer(), 3)),
                    new ChooseOneEffect.ChooseOneOption("Deal 3 damage to target player",
                            DealDamageEffect.to(Subjects.targetPlayer(), 3))
            ), 2));
            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());

            int encoded = ChooseOneEffect.encodeModeSelection(2, 0, 1);
            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, List.of(), encoded);

            assertThat(response.validPermanentIds()).contains(creature.getId());
            assertThat(response.validPlayerIds()).isEmpty();
        }

        @Test
        @DisplayName("no-target modes report no targets once selected")
        void noTargetMode_reportsNoTargets() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Each player is dealt 3 damage",
                            DealDamageEffect.to(Subjects.eachPlayer(), 3)),
                    new ChooseOneEffect.ChooseOneOption("Deal 3 damage to target creature",
                            DealDamageEffect.toTargetCreature(3))
            )));
            addPermanentToBattlefield(player2Id, createCreatureCard());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, List.of(), 0);

            assertThat(response.validPermanentIds()).isEmpty();
            assertThat(response.validPlayerIds()).isEmpty();
        }

        private Card createXTargetModalSpell(ChooseOneEffect.ChooseOneOption xTargetMode) {
            Card spell = createCard();
            spell.addSpellEffect(new ChooseOneEffect(List.of(xTargetMode,
                    new ChooseOneEffect.ChooseOneOption("Each player is dealt 3 damage",
                            DealDamageEffect.to(Subjects.eachPlayer(), 3)))));
            return spell;
        }

        @Test
        @DisplayName("An \"exactly X targets\" mode takes as many targets as the X announced beside the mode")
        void exactlyXTargetsModeFollowsTheAnnouncedX() {
            Card spell = createXTargetModalSpell(ChooseOneEffect.ChooseOneOption.exactlyXTargets(
                    "Destroy X target creatures", DestroyTargetPermanentEffect.eachTarget(), mode0Filter, 1000));
            addPermanentToBattlefield(player2Id, createCreatureCard());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, List.of(), 0, false, 3);

            assertThat(response.minTargets()).isEqualTo(3);
            assertThat(response.maxTargets()).isEqualTo(3);
        }

        @Test
        @DisplayName("An \"X targets\" mode takes no targets when no X is announced, not its mode index")
        void xTargetsModeTakesNoTargetsWithoutAnAnnouncedX() {
            Card spell = createCard();
            spell.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Each player is dealt 3 damage",
                            DealDamageEffect.to(Subjects.eachPlayer(), 3)),
                    ChooseOneEffect.ChooseOneOption.exactlyXTargets("Destroy X target creatures",
                            DestroyTargetPermanentEffect.eachTarget(), mode0Filter, 1000))));

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, List.of(), 1, false, null);

            assertThat(response.minTargets()).isZero();
            assertThat(response.maxTargets()).isZero();
        }

        @Test
        @DisplayName("An \"up to X targets\" mode chosen with another is offered its targets without counting past X")
        void upToXTargetsModeAmongSeveralIsCappedByTheAnnouncedX() {
            Card spell = createCard();
            spell.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Destroy target creature",
                            new DestroyTargetPermanentEffect(), mode0Filter),
                    ChooseOneEffect.ChooseOneOption.upToXTargets("Up to X target creatures gain fear",
                            new DestroyTargetPermanentEffect(), mode0Filter, Integer.MAX_VALUE),
                    new ChooseOneEffect.ChooseOneOption("Each player is dealt 3 damage",
                            DealDamageEffect.to(Subjects.eachPlayer(), 3))
            ), 2));
            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, List.of(), ChooseOneEffect.encodeModeSelection(2, 0, 1), false, 2);

            assertThat(response.validPermanentIds()).containsExactly(creature.getId());
        }
    }

    // =====================================================================
    // computeValidTargetsForAbility
    // =====================================================================

    @Nested
    @DisplayName("computeValidTargetsForAbility")
    class ComputeValidTargetsForAbility {

        @Test
        @DisplayName("returns valid permanent targets for ability that targets permanents")
        void returnsPermanentTargets_forPermanentTargetingAbility() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toTargetCreature(2)), "Deal 2 damage to target creature");

            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).contains(creature.getId());
            assertThat(response.validPlayerIds()).isEmpty();
            assertThat(response.minTargets()).isEqualTo(1);
            assertThat(response.maxTargets()).isEqualTo(1);
        }

        @Test
        @DisplayName("judges a target restriction with X by the X given")
        void judgesXRestrictionByTheGivenX() {
            Card sourceCard = createCreatureCard();
            ActivatedAbility ability = new ActivatedAbility(true, "{X}",
                    List.of(DealDamageEffect.toTargetCreature(2)), "Deal 2 damage to target creature with power X or less",
                    new PermanentPredicateTargetFilter(new PermanentPowerAtMostXPredicate(),
                            "Target must be a creature with power X or less"));
            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());
            lenient().doThrow(new IllegalStateException("power too high")).when(predicateEvaluationService)
                    .validateTargetFilter(any(), eq(creature), argThat(context -> context == null
                            || !Integer.valueOf(2).equals(context.xValue())));

            assertThat(validTargetService.computeValidTargetsForAbility(gameData, sourceCard, ability, player1Id, 0,
                    List.of(), 2).allTargetIds()).containsExactly(creature.getId());
            assertThat(validTargetService.computeValidTargetsForAbility(gameData, sourceCard, ability, player1Id, 0,
                    List.of(), 0).allTargetIds()).isEmpty();
        }

        @Test
        @DisplayName("returns valid player targets for ability that targets players")
        void returnsPlayerTargets_forPlayerTargetingAbility() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.to(Subjects.targetPlayer(), 2)), "Deal 2 damage to target player");

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).isEmpty();
            assertThat(response.validPlayerIds()).containsExactlyInAnyOrder(player1Id, player2Id);
        }

        @Test
        @DisplayName("returns player targets when only the ability filter declares targeting")
        void returnsPlayerTargets_forFilterOnlyTargetingAbility() {
            Card sourceCard = createCreatureCard();
            ActivatedAbility ability = new ActivatedAbility(true, null,
                    List.of(new LookAtTopCardsOfTargetLibraryEffect(1, TargetLibraryAction.LOOK_ONLY)),
                    "Look at the top card of target player's library",
                    new PlayerPredicateTargetFilter(
                            new PlayerRelationPredicate(PlayerRelation.ANY), "Target must be a player"));

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).isEmpty();
            assertThat(response.validPlayerIds()).containsExactlyInAnyOrder(player1Id, player2Id);
        }

        @Test
        @DisplayName("'dealt damage by this creature this turn' offers only the players that source damaged")
        void offersOnlySourceDamagedPlayers() {
            Card sourceCard = createCreatureCard();
            Permanent source = addPermanentToBattlefield(player1Id, sourceCard);
            DamageHistoryFixtures.damageBySourceToPlayer(gameData, source.getId(), player2Id, true);
            ActivatedAbility ability = damagedPlayerLifeLossAbility();

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPlayerIds()).containsExactly(player2Id);
        }

        @Test
        @DisplayName("'dealt damage by this creature this turn' offers nobody when that source damaged nobody")
        void offersNobodyWhenSourceDamagedNobody() {
            Card sourceCard = createCreatureCard();
            Permanent source = addPermanentToBattlefield(player1Id, sourceCard);
            Permanent other = addPermanentToBattlefield(player1Id, createCreatureCard());
            // Another permanent's damage must not qualify its victim for this source's ability.
            DamageHistoryFixtures.damageBySourceToPlayer(gameData, other.getId(), player2Id, true);
            assertThat(source.getId()).isNotEqualTo(other.getId());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, damagedPlayerLifeLossAbility(), player1Id, 0);

            assertThat(response.validPlayerIds()).isEmpty();
        }

        private ActivatedAbility damagedPlayerLifeLossAbility() {
            return new ActivatedAbility(false, "{B}",
                    List.of(new LoseLifeEffect(1, Subjects.targetPlayer())),
                    "Target player dealt damage by this creature this turn loses 1 life",
                    new PlayerPredicateTargetFilter(new PlayerDamagedBySourceThisTurnPredicate(),
                            "Target player must have been dealt damage by this creature this turn"));
        }

        @Test
        @DisplayName("returns both permanent and player targets for 'any target' ability")
        void returnsBothTargets_forAnyTargetAbility() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toAnyTarget(2)), "Deal 2 damage to any target");

            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).contains(creature.getId());
            assertThat(response.validPlayerIds()).containsExactlyInAnyOrder(player1Id, player2Id);
        }

        @Test
        @DisplayName("filterless 'each of up to N targets' group offers players plus creatures only")
        void filterlessGroupAbility_offersAnyTargets() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(false, null,
                    List.of(DealDamageEffect.toEachTarget(new Fixed(6))),
                    "Deal 6 damage to each of up to six targets",
                    null, -6, null, null, List.of(), 0, 6);

            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());
            Card landCard = new Card();
            landCard.setName("Test Land");
            landCard.setType(CardType.LAND);
            Permanent land = addPermanentToBattlefield(player2Id, landCard);
            when(gameQueryService.isCreature(gameData, creature)).thenReturn(true);
            when(gameQueryService.isCreature(gameData, land)).thenReturn(false);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).containsExactly(creature.getId());
            assertThat(response.validPlayerIds()).containsExactlyInAnyOrder(player1Id, player2Id);
            assertThat(response.minTargets()).isZero();
            assertThat(response.maxTargets()).isEqualTo(6);
        }

        @Test
        @DisplayName("excludes shroud permanents from ability targeting")
        void excludesShroudPermanents() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toTargetCreature(2)), "Deal 2 damage to target creature");

            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());

            when(gameQueryService.hasKeyword(gameData, creature, Keyword.SHROUD)).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).doesNotContain(creature.getId());
        }

        @Test
        @DisplayName("excludes opponent's hexproof permanent from ability targeting")
        void excludesOpponentHexproofPermanent() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toTargetCreature(2)), "Deal 2 damage to target creature");

            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());

            when(gameQueryService.hasKeyword(gameData, creature, Keyword.SHROUD)).thenReturn(false);
            when(gameQueryService.hasKeyword(gameData, creature, Keyword.HEXPROOF)).thenReturn(true);
            when(gameQueryService.findPermanentController(gameData, creature.getId())).thenReturn(player2Id);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).doesNotContain(creature.getId());
        }

        @Test
        @DisplayName("allows targeting own hexproof permanent with ability")
        void allowsOwnHexproofPermanent() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toTargetCreature(2)), "Deal 2 damage to target creature");

            Permanent ownCreature = addPermanentToBattlefield(player1Id, createCreatureCard());

            when(gameQueryService.hasKeyword(gameData, ownCreature, Keyword.SHROUD)).thenReturn(false);
            when(gameQueryService.hasKeyword(gameData, ownCreature, Keyword.HEXPROOF)).thenReturn(true);
            when(gameQueryService.findPermanentController(gameData, ownCreature.getId())).thenReturn(player1Id);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).contains(ownCreature.getId());
        }

        @Test
        @DisplayName("excludes opponent's permanent with granted hexproof")
        void excludesGrantedHexproofPermanent() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toTargetCreature(2)), "Deal 2 damage to target creature");

            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());

            when(gameQueryService.cantBeTargetedByOpponentSpellsOrAbilities(
                    gameData, creature, player1Id)).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).doesNotContain(creature.getId());
        }

        @Test
        @DisplayName("excludes permanent with protection from source color for damage abilities")
        void excludesProtectionFromColor_forDamageAbility() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toTargetCreature(2)), "Deal 2 damage to target creature");

            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());

            when(gameQueryService.hasProtectionFrom(gameData, creature, CardColor.RED)).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).doesNotContain(creature.getId());
        }

        @Test
        @DisplayName("excludes permanent with protection from source card types for damage abilities")
        void excludesProtectionFromCardType_forDamageAbility() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toTargetCreature(2)), "Deal 2 damage to target creature");

            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());

            when(gameQueryService.hasProtectionFromSourceCardTypes(gameData, creature, sourceCard)).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).doesNotContain(creature.getId());
        }

        @Test
        @DisplayName("excludes permanent with protection from source subtypes for damage abilities")
        void excludesProtectionFromSubtypes_forDamageAbility() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toTargetCreature(2)), "Deal 2 damage to target creature");

            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());

            when(gameQueryService.hasProtectionFromSourceSubtypes(gameData, creature, sourceCard)).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).doesNotContain(creature.getId());
        }

        @Test
        @DisplayName("excludes permanent with protection from source color for a benign ability too (CR 702.16b)")
        void excludesProtectionFromColor_forBenignAbility() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.WHITE);
            ActivatedAbility ability = new ActivatedAbility(true, "{W}",
                    List.of(BoostEffect.target(1, 1)), "Target creature gets +1/+1 until end of turn");

            Permanent creature = addPermanentToBattlefield(player1Id, createCreatureCard());

            when(gameQueryService.hasProtectionFrom(gameData, creature, CardColor.WHITE)).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).doesNotContain(creature.getId());
        }

        @Test
        @DisplayName("excludes permanent with protection from source card types for a benign ability too (CR 702.16b)")
        void excludesProtectionFromCardType_forBenignAbility() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.WHITE);
            ActivatedAbility ability = new ActivatedAbility(true, "{W}",
                    List.of(BoostEffect.target(1, 1)), "Target creature gets +1/+1 until end of turn");

            Permanent creature = addPermanentToBattlefield(player1Id, createCreatureCard());

            when(gameQueryService.hasProtectionFromSourceCardTypes(gameData, creature, sourceCard)).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).doesNotContain(creature.getId());
        }

        @Test
        @DisplayName("excludes permanent that can't be targeted by non-color sources")
        void excludesCantBeTargetedByNonColor() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toTargetCreature(2)), "Deal 2 damage to target creature");

            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());

            when(gameQueryService.cantBeTargetedByNonColorSources(gameData, creature, sourceCard, player1Id)).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).doesNotContain(creature.getId());
        }

        @Test
        @DisplayName("filters player targets with shroud for ability")
        void filtersPlayerWithShroud() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toAnyTarget(2)), "Deal 2 damage to any target");

            when(gameQueryService.playerHasShroud(gameData, player1Id)).thenReturn(false);
            when(gameQueryService.playerHasShroud(gameData, player2Id)).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPlayerIds()).containsExactly(player1Id);
        }

        @Test
        @DisplayName("filters opponent player with hexproof for ability")
        void filtersOpponentPlayerWithHexproof() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toAnyTarget(2)), "Deal 2 damage to any target");

            when(gameQueryService.playerHasHexproof(gameData, player2Id)).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPlayerIds()).containsExactly(player1Id);
        }

        @Test
        @DisplayName("restricts ability player target with OPPONENT filter")
        void restrictsAbilityPlayerTarget_opponentFilter() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toAnyTarget(2)), "Deal 2 damage to any target",
                    new PlayerPredicateTargetFilter(new PlayerRelationPredicate(PlayerRelation.OPPONENT), "target opponent"));

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPlayerIds()).containsExactly(player2Id);
        }

        @Test
        @DisplayName("restricts ability player target with SELF filter")
        void restrictsAbilityPlayerTarget_selfFilter() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toAnyTarget(2)), "Deal 2 damage to any target",
                    new PlayerPredicateTargetFilter(new PlayerRelationPredicate(PlayerRelation.SELF), "target self"));

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPlayerIds()).containsExactly(player1Id);
        }

        @Test
        @DisplayName("sets correct prompt for single-target ability")
        void setsSingleTargetPrompt() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toTargetCreature(2)), "Deal 2 damage to target creature");

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.prompt()).isEqualTo("Select a target for Test Creature ability");
        }

        @Test
        @DisplayName("overload without alreadySelectedIds delegates correctly")
        void overloadWithoutAlreadySelected() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toTargetCreature(2)), "Deal 2 damage to target creature");

            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).contains(creature.getId());
        }

        @Test
        @DisplayName("ability with target filter rejects non-matching permanents")
        void abilityTargetFilter_rejectsNonMatching() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            PlayerPredicateTargetFilter filter = new PlayerPredicateTargetFilter(
                    new PlayerRelationPredicate(PlayerRelation.OPPONENT), "target opponent's creature");
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toTargetCreature(2)), "Deal 2 damage", filter);

            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).doesNotContain(creature.getId());
        }
    }

    // =====================================================================
    // computeValidTargetsForAbility – blocking creature special case
    // =====================================================================

    @Nested
    @DisplayName("computeValidTargetsForAbility - DestroyCreatureBlockingThisEffect")
    class AbilityBlockingThis {

        @Test
        @DisplayName("only targets creatures blocking this permanent")
        void onlyTargetsBlockingCreatures() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(new DestroyCreatureBlockingThisEffect()), "Destroy target creature blocking this");

            Card blockerCard = createCreatureCard();
            Permanent blocker = addPermanentToBattlefield(player2Id, blockerCard);
            blocker.setBlocking(true);
            blocker.addBlockingTargetId(addPermanentToBattlefield(player1Id, sourceCard).getId());

            when(gameQueryService.isCreature(eq(gameData), any(Permanent.class))).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).contains(blocker.getId());
        }

        @Test
        @DisplayName("excludes non-blocking creatures")
        void excludesNonBlockingCreatures() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(new DestroyCreatureBlockingThisEffect()), "Destroy target creature blocking this");

            Card nonBlockerCard = createCreatureCard();
            Permanent nonBlocker = addPermanentToBattlefield(player2Id, nonBlockerCard);
            nonBlocker.setBlocking(false);
            addPermanentToBattlefield(player1Id, sourceCard);

            when(gameQueryService.isCreature(eq(gameData), any(Permanent.class))).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).doesNotContain(nonBlocker.getId());
        }

        @Test
        @DisplayName("excludes creatures blocking a different permanent")
        void excludesBlockerOfDifferentPermanent() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(new DestroyCreatureBlockingThisEffect()), "Destroy target creature blocking this");

            Card blockerCard = createCreatureCard();
            Permanent blocker = addPermanentToBattlefield(player2Id, blockerCard);
            blocker.setBlocking(true);
            addPermanentToBattlefield(player1Id, sourceCard);
            blocker.addBlockingTargetId(addPermanentToBattlefield(player1Id, createCreatureCard()).getId());

            when(gameQueryService.isCreature(eq(gameData), any(Permanent.class))).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0); // source at index 0

            assertThat(response.validPermanentIds()).doesNotContain(blocker.getId());
        }

        @Test
        @DisplayName("excludes non-creature permanents even if blocking")
        void excludesNonCreatureBlockers() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(new DestroyCreatureBlockingThisEffect()), "Destroy target creature blocking this");

            Card enchantmentCard = new Card();
            enchantmentCard.setName("Test Enchantment");
            enchantmentCard.setType(CardType.ENCHANTMENT);
            Permanent enchantment = addPermanentToBattlefield(player2Id, enchantmentCard);
            enchantment.setBlocking(true);
            enchantment.addBlockingTargetId(addPermanentToBattlefield(player1Id, sourceCard).getId());

            when(gameQueryService.isCreature(eq(gameData), any(Permanent.class))).thenReturn(false);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0);

            assertThat(response.validPermanentIds()).doesNotContain(enchantment.getId());
        }
    }

    // =====================================================================
    // computeValidTargetsForAbility – multi-target abilities
    // =====================================================================

    @Nested
    @DisplayName("computeValidTargetsForAbility - multi-target")
    class AbilityMultiTarget {

        @Test
        @DisplayName("multi-target ability with PlayerPredicateTargetFilter position targets players")
        void multiTarget_playerPosition() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            PlayerPredicateTargetFilter playerFilter = new PlayerPredicateTargetFilter(
                    new PlayerRelationPredicate(PlayerRelation.OPPONENT), "target opponent");
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toAnyTarget(2)),
                    "Deal 2 damage", List.of(playerFilter), 1, 2);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0, List.of());

            // The position-specific opponent filter excludes the ability controller.
            assertThat(response.validPlayerIds()).containsExactly(player2Id);
            assertThat(response.validPermanentIds()).isEmpty();
            assertThat(response.prompt()).isEqualTo("Select targets for Test Creature ability");
        }

        @Test
        @DisplayName("multi-target ability excludes already-selected targets")
        void multiTarget_excludesAlreadySelected() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            PlayerPredicateTargetFilter playerFilter = new PlayerPredicateTargetFilter(
                    new PlayerRelationPredicate(PlayerRelation.ANY), "target player");
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toAnyTarget(2)),
                    "Deal 2 damage", List.of(playerFilter, playerFilter), 2, 2);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0, List.of(player1Id));

            // Position 1 (index 1) is player filter, player1Id already selected
            assertThat(response.validPlayerIds()).containsExactly(player2Id);
        }

        @Test
        @DisplayName("multi-target ability with non-player position filter targets permanents")
        void multiTarget_permanentPosition() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            // Non-PlayerPredicateTargetFilter → targets permanents
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toTargetCreature(2)),
                    "Deal 2 damage", List.of(), 1, 2);

            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0, List.of());

            assertThat(response.validPermanentIds()).contains(creature.getId());
        }

        @Test
        @DisplayName("multi-target ability sets min and max targets from ability")
        void multiTarget_setsMinMaxFromAbility() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            PlayerPredicateTargetFilter playerFilter = new PlayerPredicateTargetFilter(
                    new PlayerRelationPredicate(PlayerRelation.ANY), "target player");
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toAnyTarget(2)),
                    "Deal 2 damage", List.of(playerFilter), 2, 3);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0, List.of());

            assertThat(response.minTargets()).isEqualTo(2);
            assertThat(response.maxTargets()).isEqualTo(3);
        }

        @Test
        @DisplayName("multi-target ability keeps candidates that fit independent artifact, creature, and land slots")
        void multiTarget_filtersArtifactCreatureAndLandAssignments() {
            Card sourceCard = createCreatureCard();
            Card artifactCard = createCard();
            artifactCard.setType(CardType.ARTIFACT);
            Permanent artifact = addPermanentToBattlefield(player2Id, artifactCard);
            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());
            Card landCard = createCard();
            landCard.setType(CardType.LAND);
            Permanent land = addPermanentToBattlefield(player2Id, landCard);
            ActivatedAbility ability = new ActivatedAbility(true, "{1}",
                    List.of(new DestroyTargetPermanentEffect()),
                    "Destroy up to three targets", List.of(), 0, 3)
                    .withMultiTargetConstraint(
                            com.github.laxika.magicalvibes.model.MultiTargetConstraint
                                    .AT_MOST_ONE_ARTIFACT_ONE_CREATURE_AND_ONE_LAND);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0,
                    List.of(land.getId(), creature.getId()));

            assertThat(response.validPermanentIds()).containsExactly(artifact.getId());
        }

        @Test
        @DisplayName("multi-target ability keeps only creatures sharing a type with the first target")
        void multiTarget_filtersToSharedCreatureType() {
            Card sourceCard = createCreatureCard();
            ActivatedAbility ability = new ActivatedAbility(true, "{4}",
                    List.of(DealDamageEffect.toTargetCreature(2)),
                    "Deal 2 damage to two creatures", List.of(), 2, 2)
                    .withMultiTargetConstraint(
                            com.github.laxika.magicalvibes.model.MultiTargetConstraint.SHARE_CREATURE_TYPES);

            Permanent first = addPermanentToBattlefield(player1Id, createCreatureCard());
            Permanent shared = addPermanentToBattlefield(player1Id, createCreatureCard());
            Permanent different = addPermanentToBattlefield(player1Id, createCreatureCard());
            when(gameQueryService.findPermanentById(gameData, first.getId())).thenReturn(first);
            when(gameQueryService.findPermanentById(gameData, shared.getId())).thenReturn(shared);
            when(gameQueryService.findPermanentById(gameData, different.getId())).thenReturn(different);
            when(gameQueryService.shareCreatureType(gameData, first, shared)).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0, List.of(first.getId()));

            assertThat(response.validPermanentIds()).contains(shared.getId()).doesNotContain(different.getId());
        }

        @Test
        @DisplayName("X-scaled ability caps its max targets at the announced X")
        void xScaledTargets_boundedByAnnouncedX() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{X}",
                    List.of(DealDamageEffect.toTargetCreature(2)),
                    "X target creatures", null, null, null, null, List.of(), 0, 100)
                    .withXScaledTargets();

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0, List.of(), 2);

            assertThat(response.minTargets()).isZero();
            assertThat(response.maxTargets()).isEqualTo(2);
        }

        @Test
        @DisplayName("X-scaled ability allows no targets when no X was announced")
        void xScaledTargets_defaultsToZeroWithoutX() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{X}",
                    List.of(DealDamageEffect.toTargetCreature(2)),
                    "X target creatures", null, null, null, null, List.of(), 0, 100)
                    .withXScaledTargets();

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0, List.of());

            assertThat(response.maxTargets()).isZero();
        }

        @Test
        void exactXTargetsReportsAnnouncedCountAboveOneHundred() {
            Card sourceCard = createCreatureCard();
            ActivatedAbility ability = new ActivatedAbility(true, "{X}",
                    List.of(DealDamageEffect.toTargetCreature(2)),
                    "X target creatures").withExactXTargets();

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0, List.of(), 101);

            assertThat(response.minTargets()).isEqualTo(101);
            assertThat(response.maxTargets()).isEqualTo(101);
        }

        @Test
        @DisplayName("source-counter-scaled ability uses the source counter count as its target limit")
        void sourceCounterScaledTargets_boundedBySourceCounters() {
            Card sourceCard = createCreatureCard();
            Permanent source = addPermanentToBattlefield(player1Id, sourceCard);
            source.setCounterCount(CounterType.VERSE, 2);
            when(gameQueryService.findPermanentById(gameData, source.getId())).thenReturn(source);

            ActivatedAbility ability = new ActivatedAbility(true, "{W}",
                    List.of(DealDamageEffect.toTargetCreature(2)),
                    "Up to verse counters target creatures", null, null, null, null,
                    List.of(), 0, 100)
                    .withSourceCounterScaledTargets(CounterType.VERSE);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0, List.of());

            assertThat(response.minTargets()).isZero();
            assertThat(response.maxTargets()).isEqualTo(2);
        }
    }

    // =====================================================================
    // hasValidTargetsForSpell
    // =====================================================================

    @Nested
    @DisplayName("hasValidTargetsForSpell")
    class HasValidTargetsForSpell {

        @Test
        @DisplayName("returns true when a valid permanent target exists")
        void returnsTrue_whenValidPermanentExists() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.toTargetCreature(3));

            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());

            boolean result = validTargetService.hasValidTargetsForSpell(gameData, spell, player1Id);

            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("returns false when no valid permanent targets and no player targeting")
        void returnsFalse_whenNoPermanentTargets() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.toTargetCreature(3));

            // No permanents on any battlefield

            boolean result = validTargetService.hasValidTargetsForSpell(gameData, spell, player1Id);

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("returns true when valid player targets exist")
        void returnsTrue_whenValidPlayerTargetExists() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.to(Subjects.targetPlayer(), 3));

            boolean result = validTargetService.hasValidTargetsForSpell(gameData, spell, player1Id);

            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("returns false when all permanents have shroud and no player targeting")
        void returnsFalse_whenAllShrouded() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.toTargetCreature(3));

            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());

            when(gameQueryService.hasKeyword(gameData, creature, Keyword.SHROUD)).thenReturn(true);

            boolean result = validTargetService.hasValidTargetsForSpell(gameData, spell, player1Id);

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("returns true for spell that targets graveyard")
        void returnsTrue_forGraveyardTargetingSpell() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            gameData.playerGraveyards.put(player1Id, new ArrayList<>());
            gameData.playerGraveyards.put(player2Id, new ArrayList<>(List.of(createCreatureCard())));
            CardEffect graveyardEffect = new CardEffect() {
                @Override
                public TargetSpec targetSpec() { return TargetSpec.benign(TargetPredicates.graveyardCard(GraveyardSearchScope.OPPONENT_GRAVEYARD)); }
            };
            spell.addSpellEffect(graveyardEffect);

            boolean result = validTargetService.hasValidTargetsForSpell(gameData, spell, player1Id);

            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("returns true for spell that targets exile")
        void returnsTrue_forExileTargetingSpell() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            Card exiledCard = createCard();
            gameData.exiledCards.add(new ExiledCardEntry(exiledCard, player2Id, null));
            CardEffect exileEffect = new CardEffect() {
                @Override
                public TargetSpec targetSpec() { return TargetSpec.benign(TargetPredicates.exileCard()); }
            };
            spell.addSpellEffect(exileEffect);

            boolean result = validTargetService.hasValidTargetsForSpell(gameData, spell, player1Id);

            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("returns false when player targets exist but all have shroud")
        void returnsFalse_whenAllPlayersShrouded() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.to(Subjects.targetPlayer(), 3));

            when(gameQueryService.playerHasShroud(gameData, player1Id)).thenReturn(true);
            when(gameQueryService.playerHasShroud(gameData, player2Id)).thenReturn(true);

            boolean result = validTargetService.hasValidTargetsForSpell(gameData, spell, player1Id);

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("returns true for 'any target' spell when permanents are shrouded but players are valid")
        void returnsTrue_anyTarget_whenPlayersValid() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.toAnyTarget(3));

            Permanent creature = addPermanentToBattlefield(player2Id, createCreatureCard());
            when(gameQueryService.hasKeyword(gameData, creature, Keyword.SHROUD)).thenReturn(true);

            boolean result = validTargetService.hasValidTargetsForSpell(gameData, spell, player1Id);

            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("returns false for spell with no effects (no target types)")
        void returnsFalse_whenNoEffects() {
            Card spell = createCard();

            boolean result = validTargetService.hasValidTargetsForSpell(gameData, spell, player1Id);

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("returns true when 'any target' with valid creature on own battlefield")
        void returnsTrue_anyTarget_ownCreature() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.toAnyTarget(3));

            addPermanentToBattlefield(player1Id, createCreatureCard());

            when(gameQueryService.isCreature(eq(gameData), any(Permanent.class))).thenReturn(true);

            boolean result = validTargetService.hasValidTargetsForSpell(gameData, spell, player1Id);

            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("returns true for multi-target spell that also allows player targets")
        void returnsTrue_multiTarget_withPlayerTargets() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.target(null, 1, 2).addSpellEffect(DealDamageEffect.toAnyTarget(1));
            spell.target(null, 1, 2).addSpellEffect(DealDamageEffect.toAnyTarget(1));

            boolean result = validTargetService.hasValidTargetsForSpell(gameData, spell, player1Id);

            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("returns false for multi-target with only player effects and all players shrouded")
        void returnsFalse_multiTarget_allPlayersShrouded() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.target(null, 1, 2).addSpellEffect(DealDamageEffect.toAnyTarget(1));
            spell.target(null, 1, 2).addSpellEffect(DealDamageEffect.toAnyTarget(1));

            when(gameQueryService.playerHasShroud(gameData, player1Id)).thenReturn(true);
            when(gameQueryService.playerHasShroud(gameData, player2Id)).thenReturn(true);

            boolean result = validTargetService.hasValidTargetsForSpell(gameData, spell, player1Id);

            // Still might return true if there are valid permanent targets
            // With no permanents and all players shrouded, should be false
            assertThat(result).isFalse();
        }
    }

    // =====================================================================
    // Edge cases
    // =====================================================================

    @Nested
    @DisplayName("Edge cases")
    class EdgeCases {

        @Test
        @DisplayName("spell with null alreadySelectedIds works correctly")
        void nullAlreadySelectedIds() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.toTargetCreature(3));

            addPermanentToBattlefield(player2Id, createCreatureCard());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            assertThat(response.validPermanentIds()).hasSize(1);
        }

        @Test
        @DisplayName("ability with null alreadySelectedIds works correctly")
        void abilityNullAlreadySelectedIds() {
            Card sourceCard = createCreatureCard();
            sourceCard.setColor(CardColor.RED);
            ActivatedAbility ability = new ActivatedAbility(true, "{R}",
                    List.of(DealDamageEffect.toTargetCreature(2)), "Deal 2 damage");

            addPermanentToBattlefield(player2Id, createCreatureCard());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, player1Id, 0, null);

            assertThat(response.validPermanentIds()).hasSize(1);
        }

        @Test
        @DisplayName("planeswalker is valid target for 'any target' spell")
        void planeswalkerIsValidAnyTarget() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.toAnyTarget(3));

            Card planeswalkerCard = new Card();
            planeswalkerCard.setName("Test Planeswalker");
            planeswalkerCard.setType(CardType.PLANESWALKER);
            Permanent planeswalker = addPermanentToBattlefield(player2Id, planeswalkerCard);

            // isCreature returns false for planeswalker, but isPlaneswalker should allow it
            when(gameQueryService.isCreature(eq(gameData), any(Permanent.class))).thenReturn(false);
            when(gameQueryService.isPlaneswalker(eq(gameData), any(Permanent.class))).thenReturn(true);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            assertThat(response.validPermanentIds()).contains(planeswalker.getId());
        }

        @Test
        @DisplayName("hexproof with null controller from findPermanentController does not crash")
        void hexproof_nullControllerDoesNotCrash() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            Card creatureCard = createCreatureCard();
            Permanent perm = new Permanent(creatureCard);

            when(gameQueryService.hasKeyword(gameData, perm, Keyword.SHROUD)).thenReturn(false);
            // Shared untargetable core checks controller before the hexproof keyword, so for a
            // null controller the keyword is never consulted; keep the stub lenient.
            lenient().when(gameQueryService.hasKeyword(gameData, perm, Keyword.HEXPROOF)).thenReturn(true);
            when(gameQueryService.findPermanentController(gameData, perm.getId())).thenReturn(null);

            boolean result = validTargetService.canPermanentBeTargetedBySpell(gameData, perm, spell, player1Id);

            // null controller → hexproof check skipped → true
            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("granted hexproof with null controller does not crash")
        void grantedHexproof_nullControllerDoesNotCrash() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            Card creatureCard = createCreatureCard();
            Permanent perm = new Permanent(creatureCard);

            // Granted hexproof does not restrict targeting without a known opposing controller.
            when(gameQueryService.cantBeTargetedByOpponentSpellsOrAbilities(
                    gameData, perm, player1Id)).thenReturn(false);
            when(gameQueryService.findPermanentController(gameData, perm.getId())).thenReturn(null);

            boolean result = validTargetService.canPermanentBeTargetedBySpell(gameData, perm, spell, player1Id);

            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("spell with no color doesn't cause NPE in protection check")
        void spellWithNullColor() {
            Card spell = createCard();
            // color is null by default
            Card creatureCard = createCreatureCard();
            Permanent perm = new Permanent(creatureCard);

            boolean result = validTargetService.canPermanentBeTargetedBySpell(gameData, perm, spell, player1Id);

            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("multiple permanents on battlefield are all evaluated")
        void multiplePermanentsEvaluated() {
            Card spell = createCard();
            spell.setColor(CardColor.RED);
            spell.addSpellEffect(DealDamageEffect.toTargetCreature(3));

            Permanent creature1 = addPermanentToBattlefield(player1Id, createCreatureCard());
            Permanent creature2 = addPermanentToBattlefield(player2Id, createCreatureCard());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            assertThat(response.validPermanentIds()).containsExactlyInAnyOrder(creature1.getId(), creature2.getId());
        }
    }

    // =====================================================================
    // computeValidGraveyardTargets: type filtering
    // =====================================================================

    @Nested
    @DisplayName("computeValidGraveyardTargets type filtering")
    class GraveyardTypeFiltering {

        private Card gyCreature;
        private Card gyInstant;
        private Card gySorcery;
        private Card gyArtifact;
        private Card gyEnchantment;
        private Card gyBasicLand;

        @BeforeEach
        void setUpGraveyard() {
            gyCreature = makeGraveyardCard("GY Creature", CardType.CREATURE);
            gyInstant = makeGraveyardCard("GY Instant", CardType.INSTANT);
            gySorcery = makeGraveyardCard("GY Sorcery", CardType.SORCERY);
            gyArtifact = makeGraveyardCard("GY Artifact", CardType.ARTIFACT);
            gyEnchantment = makeGraveyardCard("GY Enchantment", CardType.ENCHANTMENT);
            gyBasicLand = makeGraveyardCard("GY Basic Land", CardType.LAND);
            gyBasicLand.setSupertypes(Set.of(CardSupertype.BASIC));

            List<Card> opponentGraveyard = new ArrayList<>(List.of(
                    gyCreature, gyInstant, gySorcery, gyArtifact, gyEnchantment, gyBasicLand));
            gameData.playerGraveyards.put(player2Id, opponentGraveyard);
            gameData.playerGraveyards.put(player1Id, new ArrayList<>());
            lenient().when(gameQueryService.findGraveyardOwnerById(eq(gameData), any(UUID.class)))
                    .thenReturn(player2Id);

            // Stub matchesCardPredicate for the filtered graveyard-exile tests
            lenient().when(predicateEvaluationService.matchesCardPredicate(any(Card.class), any(CardPredicate.class), any(), any()))
                    .thenAnswer(inv -> matchesCardType(inv.getArgument(0), inv.getArgument(1)));
            lenient().when(predicateEvaluationService.matchesCardPredicate(
                            any(Card.class), any(CardPredicate.class), any(), eq(gameData), any(UUID.class)))
                    .thenAnswer(inv -> matchesCardType(inv.getArgument(0), inv.getArgument(1)));
        }

        private static boolean matchesCardType(Card c, CardPredicate p) {
            if (p instanceof CardTypePredicate tp) return c.hasType(tp.cardType());
            if (p instanceof CardAnyOfPredicate anyOf) {
                return anyOf.predicates().stream()
                        .anyMatch(sub -> sub instanceof CardTypePredicate tp && c.hasType(tp.cardType()));
            }
            return true;
        }

        private Card makeGraveyardCard(String name, CardType type) {
            Card card = new Card();
            card.setName(name);
            card.setType(type);
            return card;
        }

        private Set<UUID> allGraveyardIds() {
            return Set.of(gyCreature.getId(), gyInstant.getId(), gySorcery.getId(),
                    gyArtifact.getId(), gyEnchantment.getId(), gyBasicLand.getId());
        }

        static Stream<Arguments> graveyardEffectFilterCases() {
            return Stream.of(
                    Arguments.of(
                            "A return of a creature card from an opponent's graveyard filters to creatures only",
                            ReturnCardFromGraveyardEffect.builder()
                                    .destination(GraveyardChoiceDestination.BATTLEFIELD)
                                    .filter(new CardTypePredicate(CardType.CREATURE))
                                    .source(GraveyardSearchScope.OPPONENT_GRAVEYARD)
                                    .targetGraveyard(true)
                                    .build(),
                            Set.of("GY Creature")
                    ),
                    Arguments.of(
                            "Casting a target instant or sorcery card filters to instants and sorceries",
                            CastCardEffect.of(Subjects.targetCard(CardPredicateUtils.instantOrSorcery(), GraveyardSearchScope.OPPONENT_GRAVEYARD)),
                            Set.of("GY Instant", "GY Sorcery")
                    ),
                    Arguments.of(
                            "ExileGraveyardCards(CREATURE) filters to creatures only",
                            new ExileCardsEffect(1, GraveyardExileScope.TARGET_CARDS_ANY_GRAVEYARD,
                                    new CardTypePredicate(CardType.CREATURE)),
                            Set.of("GY Creature")
                    ),
                    Arguments.of(
                            "ExileGraveyardCards(null) allows all card types",
                            new ExileCardsEffect(1, GraveyardExileScope.TARGET_CARDS_ANY_GRAVEYARD),
                            Set.of("GY Creature", "GY Instant", "GY Sorcery", "GY Artifact", "GY Enchantment", "GY Basic Land")
                    ),
                    Arguments.of(
                            "GrantAbilityToGraveyardCards over a target card reaches no opponent's graveyard (controller-scoped)",
                            GrantAbilityToGraveyardCardsEffect.flashback(Subjects.targetCard(
                                    CardPredicateUtils.instantOrSorcery(), GraveyardSearchScope.CONTROLLERS_GRAVEYARD)),
                            Set.of()
                    ),
                    Arguments.of(
                            "An imprinting ExileGraveyardCards(ARTIFACT) filters to artifacts only",
                            ExileCardsEffect.exactTargetedFromAnyGraveyard(
                                    1, new CardTypePredicate(CardType.ARTIFACT), true).imprintingOnSource(),
                            Set.of("GY Artifact")
                    ),
                    Arguments.of(
                            "An imprinting ExileGraveyardCards reaches no opponent's graveyard when controller-scoped",
                            ExileCardsEffect.oneTargetFromControllerGraveyardWithSource(
                                    new CardTypePredicate(CardType.ARTIFACT)).imprintingOnSource(),
                            Set.of()
                    ),
                    Arguments.of(
                            "PutCardFromOpponentGraveyard filters to artifacts and creatures",
                            new PutCardFromOpponentGraveyardOntoBattlefieldEffect(),
                            Set.of("GY Creature", "GY Artifact")
                    ),
                    Arguments.of(
                            "ExileCardsWithSameName of a target card excludes basic lands",
                            ExileCardsWithSameNameEffect.anyNumber(Subjects.targetCard(
                                    new CardNotPredicate(CardPredicateUtils.basicLand()), GraveyardSearchScope.ALL_GRAVEYARDS)),
                            Set.of("GY Creature", "GY Instant", "GY Sorcery", "GY Artifact", "GY Enchantment")
                    ),
                    Arguments.of(
                            "ExileGraveyardCardWithConditionalBonus allows all card types",
                            new ExileGraveyardCardWithConditionalBonusEffect(3, 1, 1),
                            Set.of("GY Creature", "GY Instant", "GY Sorcery", "GY Artifact", "GY Enchantment", "GY Basic Land")
                    )
            );
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("graveyardEffectFilterCases")
        @DisplayName("spell graveyard targets filtered by effect type")
        void spellGraveyardTargets_filteredByEffectType(String description, CardEffect effect, Set<String> expectedNames) {
            Card spell = createCard();
            spell.addSpellEffect(effect);

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            // Map result IDs back to names for assertion clarity
            Set<String> resultNames = response.validGraveyardCardIds().stream()
                    .map(id -> gameData.playerGraveyards.values().stream()
                            .flatMap(List::stream)
                            .filter(c -> c.getId().equals(id))
                            .findFirst().map(Card::getName).orElse("unknown"))
                    .collect(Collectors.toSet());
            assertThat(resultNames).isEqualTo(expectedNames);
        }

        @Test
        @DisplayName("a controller-scoped effect enumerates the controller's own graveyard, not an opponent's")
        void spellGraveyardTargets_controllerScopedReachesOwnGraveyard() {
            Card ownInstant = makeGraveyardCard("Own Instant", CardType.INSTANT);
            gameData.playerGraveyards.get(player1Id).add(ownInstant);

            Card spell = createCard();
            spell.addSpellEffect(GrantAbilityToGraveyardCardsEffect.flashback(Subjects.targetCard(
                    CardPredicateUtils.instantOrSorcery(), GraveyardSearchScope.CONTROLLERS_GRAVEYARD)));

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            assertThat(response.validGraveyardCardIds()).containsExactly(ownInstant.getId());
        }

        @Test
        @DisplayName("an ability's ReturnCardFromGraveyard target enumeration honours the effect's card filter")
        void abilityGraveyardTargets_filteredByReturnEffectFilter() {
            Card source = createCard();
            ActivatedAbility ability = new ActivatedAbility(false, "{1}",
                    List.of(ReturnCardFromGraveyardEffect.builder()
                            .destination(GraveyardChoiceDestination.HAND)
                            .source(GraveyardSearchScope.ALL_GRAVEYARDS)
                            .filter(new CardTypePredicate(CardType.CREATURE))
                            .targetGraveyard(true)
                            .build()),
                    "{1}: Return target creature card from a graveyard to your hand.");

            ValidTargetsResponse response = validTargetService.computeValidTargetsForAbility(
                    gameData, source, ability, player1Id, 0);

            assertThat(response.validGraveyardCardIds()).containsExactly(gyCreature.getId());
        }

        @Test
        @DisplayName("filter-based enumeration returns matching cards while graveyards can be targeted")
        void graveyardTargetsForFilter_returnsMatches() {
            List<UUID> validIds = validTargetService.computeValidGraveyardTargetsForFilter(
                    gameData, createCard(),
                    new GraveyardCardPredicateTargetFilter(new CardTypePredicate(CardType.CREATURE),
                            GraveyardSearchScope.ALL_GRAVEYARDS),
                    player1Id, Set.of());

            assertThat(validIds).containsExactly(gyCreature.getId());
        }

        @Test
        @DisplayName("filter-based enumeration is empty when graveyard cards can't be targeted (Ground Seal)")
        void graveyardTargetsForFilter_emptyWhenGraveyardsUntargetable() {
            when(gameQueryService.canGraveyardCardsBeTargeted(gameData)).thenReturn(false);

            List<UUID> validIds = validTargetService.computeValidGraveyardTargetsForFilter(
                    gameData, createCard(),
                    new GraveyardCardPredicateTargetFilter(null, GraveyardSearchScope.ALL_GRAVEYARDS),
                    player1Id, Set.of());

            assertThat(validIds).isEmpty();
        }

        @Test
        @DisplayName("spell graveyard targets empty when no cards match filter")
        void spellGraveyardTargets_emptyWhenNoMatch() {
            // Only non-creature cards in graveyard
            gameData.playerGraveyards.put(player2Id, new ArrayList<>(List.of(gyInstant, gyBasicLand)));

            Card spell = createCard();
            spell.addSpellEffect(ReturnCardFromGraveyardEffect.builder()
                    .destination(GraveyardChoiceDestination.BATTLEFIELD)
                    .filter(new CardTypePredicate(CardType.CREATURE))
                    .source(GraveyardSearchScope.OPPONENT_GRAVEYARD)
                    .targetGraveyard(true)
                    .build());

            ValidTargetsResponse response = validTargetService.computeValidTargetsForSpell(
                    gameData, spell, player1Id, null);

            assertThat(response.validGraveyardCardIds()).isEmpty();
        }
    }

    @Nested
    @DisplayName("adventureCastFace")
    class AdventureCastFace {

        @Test
        @DisplayName("Is a card's own Adventure under the card's identity")
        void isTheCardsOwnAdventure() {
            Card adventurer = adventurer();

            Card face = validTargetService.adventureCastFace(gameData, player1Id, adventurer);

            assertThat(face.getName()).isEqualTo("Stomp");
            assertThat(face.getId()).isEqualTo(adventurer.getId());
        }

        @Test
        @DisplayName("Is the Adventure a static effect grants a creature card in its caster's hand")
        void isTheGrantedAdventureOfAHandCard() {
            Card creature = grantedOnlyCreature();
            gameData.playerHands.put(player1Id, new ArrayList<>(List.of(creature)));

            Card face = validTargetService.adventureCastFace(gameData, player1Id, creature);

            assertThat(face.getName()).isEqualTo("Fetch Herbs");
            assertThat(face.getId()).isEqualTo(creature.getId());
        }

        @Test
        @DisplayName("Is none for a creature card outside its caster's hand, which isn't granted an Adventure")
        void isNoneOutsideTheHand() {
            Card creature = grantedOnlyCreature();
            gameData.playerHands.put(player1Id, new ArrayList<>());

            assertThat(validTargetService.adventureCastFace(gameData, player1Id, creature)).isNull();
        }

        private Card grantedOnlyCreature() {
            Card granter = new Card();
            granter.setType(CardType.CREATURE);
            granter.addStaticEffect(new GrantAdventureToCreatureCardsInHandEffect());
            Permanent source = new Permanent(granter);
            gameData.playerBattlefields.get(player1Id).add(source);
            lenient().when(gameQueryService.hasActiveStaticEffect(gameData, source,
                    GrantAdventureToCreatureCardsInHandEffect.class)).thenReturn(true);
            Card creature = new Card();
            creature.setName("Grizzly Bears");
            creature.setType(CardType.CREATURE);
            return creature;
        }

        private Card adventurer() {
            Card adventurer = new Card();
            adventurer.setName("Bonecrusher Giant");
            adventurer.setType(CardType.CREATURE);
            Card stomp = new Card();
            stomp.setName("Stomp");
            stomp.setType(CardType.INSTANT);
            adventurer.setBackFaceCard(stomp);
            adventurer.addCastingOption(new AdventureCast("{1}{R}"));
            return adventurer;
        }
    }
}
