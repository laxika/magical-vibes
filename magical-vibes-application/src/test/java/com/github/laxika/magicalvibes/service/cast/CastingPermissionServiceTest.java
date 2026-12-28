package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.testutil.PrintedCharacteristics;
import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.effect.CardCantBePlayedFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantedCardAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerRestriction;
import com.github.laxika.magicalvibes.model.effect.PlayerRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashSurchargeCast;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.OracleData;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GraveyardCastPermission;
import com.github.laxika.magicalvibes.model.HarmonizeCast;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromTopOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.CantCastSpellTypeEffect;
import com.github.laxika.magicalvibes.model.effect.CantCastSpellsWithSameNameAsExiledCardEffect;
import com.github.laxika.magicalvibes.model.effect.CastSpellsFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEscapeToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.LimitSpellsPerTurnEffect;
import com.github.laxika.magicalvibes.model.effect.NoncreatureSpellsCantBeCastEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentsCantCastSpellsMatchingPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.PlayLandsFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PlayLandsFromTopOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SpellLimitScope;
import com.github.laxika.magicalvibes.model.effect.SpellsWithChosenNameCantBeCastEffect;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.SourceHasChosenMode;
import com.github.laxika.magicalvibes.model.condition.SourceAttackedThisTurn;
import com.github.laxika.magicalvibes.model.condition.Morbid;
import com.github.laxika.magicalvibes.model.condition.MaxSpeed;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsHistoricPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.effect.SpendAnyManaTypeToCastEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;

@ExtendWith(MockitoExtension.class)
class CastingPermissionServiceTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService conditionEvaluationService;

    private CastingPermissionService svc;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @Test
    @DisplayName("A graveyard permission leaves the mana cost to be paid unless it is itself an alternative cost")
    void graveyardPermissionPaysManaCostUnlessAlternative() {
        Card card = new Card();
        card.setType(CardType.SORCERY);

        assertThat(List.of(GraveyardCastPermission.Kind.RETRACE, GraveyardCastPermission.Kind.JUMP_START,
                GraveyardCastPermission.Kind.PLAY_PERMISSION, GraveyardCastPermission.Kind.PERMANENT_CAST))
                .allMatch(kind -> svc.graveyardPermissionPaysManaCost(gd, player1Id, card,
                        new GraveyardCastPermission(kind, null)));
        assertThat(List.of(GraveyardCastPermission.Kind.FLASHBACK, GraveyardCastPermission.Kind.STATIC_FLASHBACK,
                GraveyardCastPermission.Kind.DISTURB, GraveyardCastPermission.Kind.HARMONIZE))
                .noneMatch(kind -> svc.graveyardPermissionPaysManaCost(gd, player1Id, card,
                        new GraveyardCastPermission(kind, "{1}")));
    }

    @BeforeEach
    void setUp() {
        lenient().when(gameQueryService.withQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
        PrintedCharacteristics.stubCardTypes(gameQueryService);
        PrintedCharacteristics.stubCasts(predicateEvaluationService, gameQueryService);
        org.mockito.Mockito.lenient().when(gameQueryService.asTextChanged(org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.<List<CardEffect>>any()))
                .thenAnswer(invocation -> invocation.getArgument(2));
        svc = new CastingPermissionService(gameQueryService, predicateEvaluationService, conditionEvaluationService);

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
        gd.playerLifeTotals.put(player1Id, 20);
        gd.playerLifeTotals.put(player2Id, 20);
        gd.status = GameStatus.RUNNING;
        gd.activePlayerId = player1Id;
        gd.currentStep = TurnStep.PRECOMBAT_MAIN;
    }

    @Test
    @DisplayName("filtered top-library land permission only allows matching lands")
    void filteredTopLibraryLandPermission() {
        Card source = new Card();
        CardIsHistoricPredicate filter = new CardIsHistoricPredicate();
        source.addStaticEffect(new PlayLandsFromTopOfLibraryEffect(filter));
        gd.playerBattlefields.get(player1Id).add(new Permanent(source));

        Card historicLand = new Card();
        historicLand.setType(CardType.LAND);
        gd.playerDecks.put(player1Id, new ArrayList<>(List.of(historicLand)));
        when(predicateEvaluationService.matchesCardPredicate(
                eq(historicLand), eq(filter), any(UUID.class), eq(gd), eq(player1Id))).thenReturn(true);

        assertThat(svc.hasLibraryTopLandPlayPermission(gd, player1Id, historicLand)).isTrue();

        Card ordinaryLand = new Card();
        ordinaryLand.setType(CardType.LAND);
        gd.playerDecks.put(player1Id, new ArrayList<>(List.of(ordinaryLand)));
        when(predicateEvaluationService.matchesCardPredicate(
                eq(ordinaryLand), eq(filter), any(UUID.class), eq(gd), eq(player1Id))).thenReturn(false);

        assertThat(svc.hasLibraryTopLandPlayPermission(gd, player1Id, ordinaryLand)).isFalse();
    }

    @Test
    @DisplayName("conditional graveyard-land permission applies only when its condition is met")
    void conditionalGraveyardLandPermission() {
        Card siege = new Card();
        SourceHasChosenMode sultai = new SourceHasChosenMode("Sultai");
        siege.addStaticEffect(new ConditionalEffect(sultai, new PlayLandsFromGraveyardEffect()));
        gd.playerBattlefields.get(player1Id).add(new Permanent(siege));
        Card land = new Card();
        land.setType(CardType.LAND);
        when(gameQueryService.findGraveyardOwnerById(gd, land.getId())).thenReturn(player1Id);

        when(conditionEvaluationService.isMet(eq(gd), eq(sultai), any())).thenReturn(false);
        assertThat(svc.canPlayLandFromGraveyard(gd, player1Id, land)).isFalse();

        when(conditionEvaluationService.isMet(eq(gd), eq(sultai), any())).thenReturn(true);
        assertThat(svc.canPlayLandFromGraveyard(gd, player1Id, land)).isTrue();
    }

    @Test
    void graveyardLandPermissionIsDisabledWhenSourceLosesAbilities() {
        Card source = new Card();
        source.addStaticEffect(new PlayLandsFromGraveyardEffect());
        Permanent permanent = new Permanent(source);
        gd.playerBattlefields.get(player1Id).add(permanent);
        Card land = new Card();
        land.setType(CardType.LAND);
        when(gameQueryService.findGraveyardOwnerById(gd, land.getId())).thenReturn(player1Id);

        assertThat(svc.canPlayLandFromGraveyard(gd, player1Id, land)).isTrue();
        when(gameQueryService.hasLostAllAbilities(gd, permanent)).thenReturn(true);

        assertThat(svc.canPlayLandFromGraveyard(gd, player1Id, land)).isFalse();
        assertThat(svc.findGraveyardLandPermission(gd, player1Id, null)).isEmpty();
    }

    @Test
    @DisplayName("filtered graveyard-land permission only allows matching lands")
    void filteredGraveyardLandPermission() {
        Card source = new Card();
        CardSubtypePredicate filter = new CardSubtypePredicate(CardSubtype.FOREST);
        source.addStaticEffect(new PlayLandsFromGraveyardEffect(filter));
        gd.playerBattlefields.get(player1Id).add(new Permanent(source));

        Card forest = new Card();
        forest.setType(CardType.LAND);
        forest.setSubtypes(List.of(CardSubtype.FOREST));
        when(predicateEvaluationService.matchesCardPredicate(
                eq(forest), eq(filter), eq(source.getId()), eq(gd), eq(player1Id))).thenReturn(true);

        Card island = new Card();
        island.setType(CardType.LAND);
        island.setSubtypes(List.of(CardSubtype.ISLAND));
        when(gameQueryService.findGraveyardOwnerById(gd, forest.getId())).thenReturn(player1Id);
        when(predicateEvaluationService.matchesCardPredicate(
                eq(island), eq(filter), eq(source.getId()), eq(gd), eq(player1Id))).thenReturn(false);

        assertThat(svc.canPlayLandFromGraveyard(gd, player1Id, forest)).isTrue();
        assertThat(svc.canPlayLandFromGraveyard(gd, player1Id, island)).isFalse();
    }

    @Test
    @DisplayName("conditional graveyard-spell permission applies only when its condition is met")
    void conditionalGraveyardSpellPermission() {
        Card source = new Card();
        ControllerTurn controllerTurn = new ControllerTurn();
        source.addStaticEffect(new ConditionalEffect(controllerTurn,
                        new CastSpellsFromGraveyardEffect(new CardTruePredicate())));
        gd.playerBattlefields.get(player1Id).add(new Permanent(source));

        Card spell = new Card();
        spell.setType(CardType.INSTANT);
        when(gameQueryService.findGraveyardOwnerById(gd, spell.getId())).thenReturn(player1Id);
        when(predicateEvaluationService.matchesCardPredicate(spell, new CardTruePredicate(), source.getId(), gd, player1Id))
                .thenReturn(true);
        when(conditionEvaluationService.isMet(eq(gd), eq(controllerTurn), any())).thenReturn(false);
        assertThat(svc.canCastViaFilteredGraveyardPermission(gd, player1Id, spell)).isFalse();

        when(conditionEvaluationService.isMet(eq(gd), eq(controllerTurn), any())).thenReturn(true);
        assertThat(svc.canCastViaFilteredGraveyardPermission(gd, player1Id, spell)).isTrue();
    }

    @Test
    void temporaryPlayerScopedGraveyardSpellPermissionApplies() {
        Card spell = new Card();
        spell.setType(CardType.CREATURE);
        CardPredicate filter = new CardTypePredicate(CardType.CREATURE);
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1Id,
                new GrantEscapeToGraveyardCardsEffect(filter, "{3}{B}", 4), player1Id,
                Duration.UNTIL_END_OF_TURN));
        when(gameQueryService.findGraveyardOwnerById(gd, spell.getId())).thenReturn(player1Id);
        when(predicateEvaluationService.matchesCardPredicate(spell, filter, null, gd, player1Id)).thenReturn(true);

        var permission = svc.findFilteredGraveyardPermission(gd, player1Id, spell).orElseThrow();
        assertThat(permission.sourcePermanentId()).isNull();
        assertThat(permission.permission().alternateManaCost()).isEqualTo("{3}{B}");
        assertThat(permission.permission().additionalGraveyardExileCount()).isEqualTo(4);
    }

    @Test
    void planarControllerGetsFilteredGraveyardSpellPermission() {
        Card plane = new Card();
        CardPredicate filter = new CardTypePredicate(CardType.CREATURE);
        plane.addStaticEffect(new GrantEscapeToGraveyardCardsEffect(filter));
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1Id;
        PlanarObject planar = new PlanarObject(plane, gd.nextTimestamp());
        gd.planechase.faceUp.add(planar);

        Card spell = new Card();
        spell.setType(CardType.CREATURE);
        when(gameQueryService.findGraveyardOwnerById(gd, spell.getId())).thenReturn(player1Id);
        when(predicateEvaluationService.matchesCardPredicate(spell, filter, null, gd, player1Id))
                .thenReturn(true);

        var permission = svc.findFilteredGraveyardPermission(gd, player1Id, spell).orElseThrow();

        assertThat(permission.sourcePermanentId()).isEqualTo(planar.getId());
        assertThat(permission.permission().additionalGraveyardExileCount()).isEqualTo(3);

        when(gameQueryService.findGraveyardOwnerById(gd, spell.getId())).thenReturn(player2Id);
        assertThat(svc.findFilteredGraveyardPermission(gd, player1Id, spell)).isEmpty();
    }

    @Test
    @DisplayName("controller-turn graveyard-spell permission does not apply on another player's turn")
    void controllerTurnGraveyardSpellPermission() {
        Card source = new Card();
        source.addStaticEffect(new CastSpellsFromGraveyardEffect(new CardTruePredicate(), List.of(), true));
        gd.playerBattlefields.get(player1Id).add(new Permanent(source));

        Card spell = new Card();
        spell.setType(CardType.INSTANT);
        when(gameQueryService.findGraveyardOwnerById(gd, spell.getId())).thenReturn(player1Id);
        when(predicateEvaluationService.matchesCardPredicate(spell, new CardTruePredicate(), source.getId(), gd, player1Id))
                .thenReturn(true);

        gd.activePlayerId = player2Id;
        assertThat(svc.canCastViaFilteredGraveyardPermission(gd, player1Id, spell)).isFalse();

        gd.activePlayerId = player1Id;
        assertThat(svc.canCastViaFilteredGraveyardPermission(gd, player1Id, spell)).isTrue();
    }

    @Test
    @DisplayName("conditional top-library permissions apply only when their condition is met")
    void conditionalTopLibraryPermissions() {
        Card whale = new Card();
        SourceAttackedThisTurn attacked = new SourceAttackedThisTurn();
        whale.addStaticEffect(new ConditionalEffect(attacked, new PlayLandsFromTopOfLibraryEffect()));
        whale.addStaticEffect(new ConditionalEffect(attacked,
                        new AllowCastFromTopOfLibraryEffect(Set.of(CardType.CREATURE))));
        gd.playerBattlefields.get(player1Id).add(new Permanent(whale));

        Card creature = new Card();
        creature.setType(CardType.CREATURE);
        when(conditionEvaluationService.isMet(eq(gd), eq(attacked), any())).thenReturn(false);
        assertThat(svc.canPlayLandsFromTopOfLibrary(gd, player1Id)).isFalse();
        assertThat(svc.getCastableTypesFromTopOfLibrary(gd, player1Id)).isEmpty();
        assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, creature)).isFalse();

        when(conditionEvaluationService.isMet(eq(gd), eq(attacked), any())).thenReturn(true);
        assertThat(svc.canPlayLandsFromTopOfLibrary(gd, player1Id)).isTrue();
        assertThat(svc.getCastableTypesFromTopOfLibrary(gd, player1Id))
                .containsExactly(CardType.CREATURE);
        assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, creature)).isTrue();
    }

    @Test
    @DisplayName("conditional direct exile-play permission follows the controlled subtype")
    void conditionalExilePlayPermission() {
        Card exiled = new Card();
        gd.addToExile(player2Id, exiled);
        ControlsPermanent controlsKavu = new ControlsPermanent(
                new PermanentHasSubtypePredicate(CardSubtype.KAVU));
        gd.grantExilePlayPermission(exiled.getId(), new ExilePlayPermissionEffect(player1Id).withCondition(controlsKavu),
                null, player1Id, Duration.PERMANENT);

        when(conditionEvaluationService.isMet(eq(gd), eq(controlsKavu), any())).thenReturn(false);
        assertThat(svc.hasExilePlayPermission(gd, player1Id, exiled.getId())).isFalse();

        when(conditionEvaluationService.isMet(eq(gd), eq(controlsKavu), any())).thenReturn(true);
        assertThat(svc.hasExilePlayPermission(gd, player1Id, exiled.getId())).isTrue();
    }

    @Nested
    @DisplayName("graveyardCastPermissions — granted flashback")
    class GrantedFlashbackPermissions {

        private Card grantedFlashback(GrantedCardAbilityEffect... grants) {
            Card card = new Card();
            card.setType(CardType.INSTANT);
            card.setManaCost("{1}{R}");
            for (GrantedCardAbilityEffect grant : grants) {
                gd.addCardEffect(new StackEntry(com.github.laxika.magicalvibes.model.StackEntryType.SORCERY_SPELL,
                                new Card(), player1Id, "Grant", List.of(), 0),
                        grant, card.getId(), Zone.GRAVEYARD, Duration.UNTIL_END_OF_TURN);
            }
            return card;
        }

        private String onlyCost(Card card) {
            List<GraveyardCastPermission> permissions = svc.graveyardCastPermissions(gd, player1Id, card);
            assertThat(permissions).hasSize(1);
            String cost = permissions.getFirst().manaCost();
            assertThat(svc.grantedFlashbackManaCost(gd, permissions.getFirst().id(), card)).isEqualTo(cost);
            return cost;
        }

        @Test
        @DisplayName("A grant at the card's mana cost costs its mana cost")
        void grantAtManaCostCostsManaCost() {
            Card card = grantedFlashback(GrantedCardAbilityEffect.of(GrantedCardAbilityEffect.Ability.FLASHBACK));

            assertThat(onlyCost(card)).isEqualTo("{1}{R}");
        }

        @Test
        @DisplayName("A grant that fixes the cost costs that cost")
        void grantWithFixedCostCostsIt() {
            Card card = grantedFlashback(new GrantedCardAbilityEffect(GrantedCardAbilityEffect.Ability.FLASHBACK,
                    "{2}{R}{G}", false, false));

            assertThat(onlyCost(card)).isEqualTo("{2}{R}{G}");
        }

        @Test
        @DisplayName("Flashback {0} costs {0}")
        void freeGrantCostsZero() {
            Card card = grantedFlashback(new GrantedCardAbilityEffect(GrantedCardAbilityEffect.Ability.FLASHBACK,
                    null, true, false));

            assertThat(onlyCost(card)).isEqualTo("{0}");
        }

        @Test
        @DisplayName("Flashbacks with different costs are separate permissions, two with the same cost are one")
        void eachDifferentCostIsAPermission() {
            GrantedCardAbilityEffect atManaCost =
                    GrantedCardAbilityEffect.of(GrantedCardAbilityEffect.Ability.FLASHBACK);
            Card card = grantedFlashback(atManaCost, atManaCost, new GrantedCardAbilityEffect(
                    GrantedCardAbilityEffect.Ability.FLASHBACK, null, true, false));

            assertThat(svc.graveyardCastPermissions(gd, player1Id, card))
                    .extracting(GraveyardCastPermission::id, GraveyardCastPermission::manaCost)
                    .containsExactlyInAnyOrder(
                            org.assertj.core.groups.Tuple.tuple("granted-flashback:mana-cost", "{1}{R}"),
                            org.assertj.core.groups.Tuple.tuple("granted-flashback:{0}", "{0}"));
        }

        @Test
        @DisplayName("Flashback at the mana cost costs the mana cost of the characteristics the spell is cast with")
        void manaCostFlashbackReadsTheSpellCast() {
            Card half = new Card();
            half.setManaCost("{1}{U}");

            assertThat(svc.grantedFlashbackManaCost(gd, "static-flashback:mana-cost", half)).isEqualTo("{1}{U}");
            assertThat(svc.grantedFlashbackManaCost(gd, "granted-flashback:{2}{R}{G}", half)).isEqualTo("{2}{R}{G}");
        }
    }

    @Nested
    @DisplayName("graveyardCastPermissions — harmonize")
    class GraveyardHarmonizePermissions {

        private Card sorcery(boolean printedHarmonize, boolean grantedHarmonize) {
            Card card = new Card();
            card.setType(CardType.SORCERY);
            card.setManaCost("{X}{G}{G}");
            if (printedHarmonize) {
                card.addCastingOption(new HarmonizeCast("{X}{G}{G}{G}{G}"));
            }
            if (grantedHarmonize) {
                gd.addCardEffect(new StackEntry(com.github.laxika.magicalvibes.model.StackEntryType.SORCERY_SPELL,
                                new Card(), player1Id, "Grant", List.of(), 0),
                        GrantedCardAbilityEffect.of(GrantedCardAbilityEffect.Ability.HARMONIZE), card.getId(),
                        Zone.GRAVEYARD, Duration.UNTIL_END_OF_TURN);
            }
            return card;
        }

        @Test
        @DisplayName("A printed harmonize is listed for its own cost")
        void listsPrintedHarmonize() {
            assertThat(svc.graveyardCastPermissions(gd, player1Id, sorcery(true, false))).containsExactly(
                    new GraveyardCastPermission(GraveyardCastPermission.Kind.HARMONIZE, "{X}{G}{G}{G}{G}"));
        }

        @Test
        @DisplayName("A granted harmonize is listed for the card's mana cost")
        void listsGrantedHarmonize() {
            assertThat(svc.graveyardCastPermissions(gd, player1Id, sorcery(false, true))).containsExactly(
                    new GraveyardCastPermission(GraveyardCastPermission.Kind.GRANTED_HARMONIZE, "{X}{G}{G}"));
        }

        @Test
        @DisplayName("A granted harmonize beside a printed one is a second permission to name")
        void listsBothHarmonizes() {
            assertThat(svc.graveyardCastPermissions(gd, player1Id, sorcery(true, true))).containsExactly(
                    new GraveyardCastPermission(GraveyardCastPermission.Kind.HARMONIZE, "{X}{G}{G}{G}{G}"),
                    new GraveyardCastPermission(GraveyardCastPermission.Kind.GRANTED_HARMONIZE, "{X}{G}{G}"));
        }
    }

    @Nested
    @DisplayName("canCastFromTopOfLibrary")
    class CastFromTopOfLibrary {

        @Test
        @DisplayName("allows matching artifact and colorless spells")
        void allowsMatchingArtifactAndColorlessSpells() {
            Card forge = new Card();
            forge.addStaticEffect(new AllowCastFromTopOfLibraryEffect(Set.of(CardType.ARTIFACT), true));
            gd.playerBattlefields.get(player1Id).add(new Permanent(forge));

            Card coloredArtifact = new Card();
            coloredArtifact.setType(CardType.ARTIFACT);
            coloredArtifact.setColors(List.of(CardColor.RED));
            Card colorlessInstant = new Card();
            colorlessInstant.setType(CardType.INSTANT);

            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, coloredArtifact)).isTrue();
            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, colorlessInstant)).isTrue();
        }

        @Test
        @DisplayName("does not treat colored or land cards as colorless spells")
        void rejectsColoredAndLandCardsAsColorlessSpells() {
            Card forge = new Card();
            forge.addStaticEffect(new AllowCastFromTopOfLibraryEffect(Set.of(CardType.ARTIFACT), true));
            gd.playerBattlefields.get(player1Id).add(new Permanent(forge));

            Card coloredInstant = new Card();
            coloredInstant.setType(CardType.INSTANT);
            coloredInstant.setColors(List.of(CardColor.BLUE));
            Card colorlessLand = new Card();
            colorlessLand.setType(CardType.LAND);

            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, coloredInstant)).isFalse();
            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, colorlessLand)).isFalse();
        }

        @Test
        @DisplayName("judges a modal double-faced card's back face by that face's own characteristics")
        void judgesModalDoubleFacedBackFaceByItsOwnCharacteristics() {
            Card permission = new Card();
            permission.addStaticEffect(new AllowCastFromTopOfLibraryEffect(Set.of(CardType.INSTANT)));
            gd.playerBattlefields.get(player1Id).add(new Permanent(permission));

            Card instantBack = new Card();
            instantBack.setType(CardType.INSTANT);
            Card modalDoubleFaced = new Card();
            modalDoubleFaced.setType(CardType.CREATURE);
            modalDoubleFaced.setBackFaceCard(instantBack);
            modalDoubleFaced.setModalDoubleFaced(true);
            Card plainCreature = new Card();
            plainCreature.setType(CardType.CREATURE);

            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, modalDoubleFaced)).isFalse();
            assertThat(svc.canCastFromTopOfLibraryAsOtherFace(gd, player1Id, modalDoubleFaced)).isTrue();
            assertThat(svc.canCastFromTopOfLibraryAsOtherFace(gd, player1Id, plainCreature)).isFalse();
        }

        @Test
        @DisplayName("allows cards matching a predicate filter")
        void allowsPredicateMatchingCard() {
            Card snoop = new Card();
            snoop.addStaticEffect(new AllowCastFromTopOfLibraryEffect(new CardSubtypePredicate(CardSubtype.GOBLIN)));
            gd.playerBattlefields.get(player1Id).add(new Permanent(snoop));

            Card goblin = new Card();
            goblin.setType(CardType.CREATURE);
            when(predicateEvaluationService.matchesCardPredicate(
                    eq(goblin), any(CardPredicate.class), any(UUID.class), eq(gd), eq(player1Id), any(), any(), any()))
                    .thenReturn(true);

            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, goblin)).isTrue();
        }

        @Test
        @DisplayName("lists one top-library permission for each source, and none an unlimited one makes pointless")
        void listsOnePermissionPerSource() {
            Permanent first = libraryTopSource(true);
            Permanent second = libraryTopSource(true);
            Card creature = new Card();
            creature.setType(CardType.CREATURE);

            assertThat(svc.topLibraryCastPermissionChoices(gd, player1Id, creature))
                    .extracting(CastingPermissionService.TopLibraryCastPermission::id)
                    .containsExactly(first.getId().toString(), second.getId().toString());

            Permanent unlimited = libraryTopSource(false);

            assertThat(svc.topLibraryCastPermissions(gd, player1Id, creature, null)).hasSize(3);
            assertThat(svc.topLibraryCastPermissionChoices(gd, player1Id, creature))
                    .extracting(CastingPermissionService.TopLibraryCastPermission::permanentId)
                    .containsExactly(unlimited.getId());
            assertThat(svc.defaultTopLibraryCastPermissionId(gd, player1Id, creature, false, null))
                    .isEqualTo(unlimited.getId().toString());
        }

        @Test
        @DisplayName("a cast in progress reads only the top-library permission it uses")
        void castInProgressUsesOnlyItsPermission() {
            Permanent used = libraryTopSource(true);
            Permanent other = libraryTopSource(true);
            Card creature = new Card();
            creature.setType(CardType.CREATURE);
            gd.castSource = new CastSource.LibraryTop(player1Id, other.getId().toString());
            gd.castSourcePlayerId = player1Id;

            assertThat(svc.findTopLibraryCastPermission(gd, player1Id, creature, null).permanentId())
                    .isEqualTo(other.getId());
            svc.markTopLibraryCastPermissionUsed(gd, svc.findTopLibraryCastPermission(gd, player1Id, creature, null));

            assertThat(gd.turnRecords.libraryCastPermissionsUsed)
                    .contains(other.getId()).doesNotContain(used.getId());
        }

        private Permanent libraryTopSource(boolean oncePerTurn) {
            Card card = new Card();
            card.addStaticEffect(new AllowCastFromTopOfLibraryEffect(Set.of(CardType.CREATURE), false, null,
                    oncePerTurn));
            Permanent source = new Permanent(card);
            gd.playerBattlefields.get(player1Id).add(source);
            return source;
        }

        @Test
        @DisplayName("once-each-turn top-library permission is consumed per source")
        void consumesOnceEachTurnPermissionPerSource() {
            Card illuminator = new Card();
            illuminator.addStaticEffect(new AllowCastFromTopOfLibraryEffect(Set.of(CardType.CREATURE), false, null, true));
            Permanent source = new Permanent(illuminator);
            gd.playerBattlefields.get(player1Id).add(source);

            Card creature = new Card();
            creature.setType(CardType.CREATURE);

            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, creature)).isTrue();
            assertThat(svc.findTopLibraryCastPermission(gd, player1Id, creature, null).permanentId())
                    .isEqualTo(source.getId());
            svc.markTopLibraryCastPermissionUsed(gd, svc.findTopLibraryCastPermission(gd, player1Id, creature, null));
            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, creature)).isFalse();
            assertThat(svc.findTopLibraryCastPermission(gd, player1Id, creature, null)).isNull();
        }

        @Test
        @DisplayName("consumes a once-each-turn filtered library permission after use")
        void consumesOnceEachTurnFilteredPermission() {
            Card assemble = new Card();
            CardSubtypePredicate filter = new CardSubtypePredicate(CardSubtype.GOBLIN);
            assemble.addStaticEffect(new AllowCastFromTopOfLibraryEffect(filter, true));
            Permanent source = new Permanent(assemble);
            gd.playerBattlefields.get(player1Id).add(source);

            Card goblin = new Card();
            goblin.setType(CardType.CREATURE);
            when(predicateEvaluationService.matchesCardPredicate(
                    eq(goblin), eq(filter), any(UUID.class), eq(gd), eq(player1Id), any(), any(), any()))
                    .thenReturn(true);

            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, goblin)).isTrue();

            svc.markTopLibraryCastPermissionUsed(gd, svc.findTopLibraryCastPermission(gd, player1Id, goblin, null));

            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, goblin)).isFalse();
            assertThat(gd.turnRecords.libraryCastPermissionsUsed).contains(source.getId());
        }

        @Test
        @DisplayName("turn-scoped top-library permission allows spells and lands")
        void allowsSpellsAndLandsFromTopOfLibrary() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1Id,
                AllowCastFromTopOfLibraryEffect.anySpell(), player1Id, Duration.UNTIL_END_OF_TURN));
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1Id,
                new PlayLandsFromTopOfLibraryEffect(), player1Id, Duration.UNTIL_END_OF_TURN));

            Card instant = new Card();
            instant.setType(CardType.INSTANT);
            Card land = new Card();
            land.setType(CardType.LAND);

            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, instant)).isTrue();
            assertThat(svc.canPlayLandsFromTopOfLibrary(gd, player1Id)).isTrue();
            assertThat(svc.canCastFromTopOfLibrary(gd, player2Id, instant)).isFalse();
            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, land)).isFalse();
        }

        @Test
        @DisplayName("conditional top-library permission applies only when its condition is met")
        void conditionalTopLibraryPermission() {
            Card augur = new Card();
            SourceHasChosenMode coven = new SourceHasChosenMode("Coven");
            augur.addStaticEffect(new ConditionalEffect(
                    coven, new AllowCastFromTopOfLibraryEffect(Set.of(CardType.CREATURE))));
            gd.playerBattlefields.get(player1Id).add(new Permanent(augur));

            Card creature = new Card();
            creature.setType(CardType.CREATURE);

            when(conditionEvaluationService.isMet(eq(gd), eq(coven), any())).thenReturn(false);
            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, creature)).isFalse();

            when(conditionEvaluationService.isMet(eq(gd), eq(coven), any())).thenReturn(true);
            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, creature)).isTrue();
        }

        @Test
        @DisplayName("allows nonland spells through the mana-value life alternative")
        void allowsManaValueLifeAlternative() {
            Card citadel = new Card();
            citadel.addStaticEffect(AllowCastFromTopOfLibraryEffect.anySpell().payingLifeEqualToManaValue());
            gd.playerBattlefields.get(player1Id).add(new Permanent(citadel));

            Card spell = new Card();
            spell.setType(CardType.CREATURE);
            Card land = new Card();
            land.setType(CardType.LAND);

            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, spell)).isTrue();
            assertThat(svc.canCastFromTopOfLibraryByPayingLifeEqualToManaValue(gd, player1Id, spell)).isTrue();
            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, land)).isFalse();
        }

        @Test
        @DisplayName("tracks a once-each-turn top-library permission per source permanent")
        void tracksOnceEachTurnPermissionPerSource() {
            Card sourceCard = new Card();
            sourceCard.addStaticEffect(AllowCastFromTopOfLibraryEffect.onceEachTurn(Set.of(CardType.INSTANT)));
            Permanent source = new Permanent(sourceCard);
            gd.playerBattlefields.get(player1Id).add(source);

            Card instant = new Card();
            instant.setType(CardType.INSTANT);

            assertThat(svc.canCastFromTopOfLibraryNormally(gd, player1Id, instant)).isTrue();
            svc.markTopLibraryCastPermissionUsed(gd, svc.findTopLibraryCastPermission(gd, player1Id, instant, null));
            assertThat(svc.canCastFromTopOfLibraryNormally(gd, player1Id, instant)).isFalse();

            gd.turnRecords.libraryCastPermissionsUsed.clear();
            assertThat(svc.canCastFromTopOfLibraryNormally(gd, player1Id, instant)).isTrue();
        }
    }

    @Nested
    @DisplayName("Cards exiled with a face-up plane")
    class CardsExiledWithPlane {

        private PlanarObject plane;

        @BeforeEach
        void putPlaneFaceUp() {
            Card planeCard = new Card();
            planeCard.addStaticEffect(new AllowCastFromCardsExiledWithSourceEffect(false, null, false, true, 0));
            gd.planechase = new PlanechaseState();
            gd.planechase.controllerId = player1Id;
            plane = new PlanarObject(planeCard, gd.nextTimestamp());
            gd.planechase.faceUp.add(plane);
        }

        @Test
        @DisplayName("The planar controller may play a card exiled with the plane during their turn")
        void planarControllerMayPlayLinkedCard() {
            Card exiled = new Card();
            gd.addToExile(player2Id, exiled, plane.getId());

            assertThat(svc.hasCastFromExiledWithSourcePermission(gd, player1Id, exiled.getId(), exiled)).isTrue();
            assertThat(svc.getCastableExiledCardIds(gd, player1Id)).contains(exiled.getId());
            assertThat(svc.hasCastFromExiledWithSourcePermission(gd, player2Id, exiled.getId(), exiled)).isFalse();
        }

        @Test
        @DisplayName("No card exiled with the plane may be played outside its controller's turn")
        void noPermissionOnAnotherPlayersTurn() {
            Card exiled = new Card();
            gd.addToExile(player2Id, exiled, plane.getId());
            gd.activePlayerId = player2Id;

            assertThat(svc.hasCastFromExiledWithSourcePermission(gd, player1Id, exiled.getId(), exiled)).isFalse();
        }

        @Test
        @DisplayName("A card exiled with another object or with a plane no longer face up gets no permission")
        void unlinkedOrDepartedPlaneCardsGetNoPermission() {
            Card unlinked = new Card();
            gd.addToExile(player2Id, unlinked);
            Card linked = new Card();
            gd.addToExile(player2Id, linked, plane.getId());
            gd.planechase.faceUp.clear();

            assertThat(svc.hasCastFromExiledWithSourcePermission(gd, player1Id, unlinked.getId(), unlinked)).isFalse();
            assertThat(svc.hasCastFromExiledWithSourcePermission(gd, player1Id, linked.getId(), linked)).isFalse();
        }
    }

    @Test
    @DisplayName("stash counters grant turn-limited any-mana exile casting without source tracking")
    void stashCountersGrantExileCastingPermission() {
        Card tinybones = new Card();
        tinybones.addStaticEffect(AllowCastFromCardsExiledWithSourceEffect.forStashCounters(true));
        gd.playerBattlefields.get(player1Id).add(new Permanent(tinybones));

        Card stashed = new Card();
        gd.addToExile(player2Id, stashed);
        gd.addExiledCardCounters(stashed.getId(), CounterType.STASH, 1);

        assertThat(svc.hasCastFromExiledWithSourcePermission(gd, player1Id, stashed.getId(), stashed)).isTrue();
        assertThat(svc.anyManaSpending(gd, player1Id, stashed.getId(), null).isAny()).isTrue();
        assertThat(svc.hasCastFromExiledWithSourcePermission(gd, player2Id, stashed.getId(), stashed)).isFalse();
    }

    @Test
    @DisplayName("consumes all cards from one temporary normal-cost exile grant")
    void consumesTemporaryNormalCostExileGrant() {
        UUID sourcePermanentId = UUID.randomUUID();
        UUID grantId = UUID.randomUUID();
        Card first = new Card();
        Card second = new Card();
        gd.addToExile(player1Id, first, sourcePermanentId);
        gd.addToExile(player1Id, second, sourcePermanentId);
        gd.grantExileCastPermission(new GameData.ExileCastPermission(
                grantId, sourcePermanentId, player1Id, first.getId(), false));
        gd.grantExileCastPermission(new GameData.ExileCastPermission(
                grantId, sourcePermanentId, player1Id, second.getId(), false));

        assertThat(svc.consumeTemporaryCastFromExiledWithSource(gd, player1Id, first.getId(), first)).isTrue();
        assertThat(svc.hasCastFromExiledWithSourcePermission(gd, player1Id, second.getId(), second)).isFalse();
    }

    @Test
    @DisplayName("collection counters grant one controller-only any-mana exile cast each turn")
    void collectionCountersGrantExileCastingPermission() {
        Card evelyn = new Card();
        evelyn.addStaticEffect(AllowCastFromCardsExiledWithSourceEffect.forCollectionCounters(true));
        gd.playerBattlefields.get(player1Id).add(new Permanent(evelyn));

        Card collected = new Card();
        gd.addToExileWithCollectionCounter(player2Id, collected, player1Id);

        assertThat(svc.hasCastFromExiledWithSourcePermission(gd, player1Id, collected.getId(), collected)).isTrue();
        assertThat(svc.anyManaSpending(gd, player1Id, collected.getId(), null).isAny()).isTrue();
        assertThat(svc.hasCastFromExiledWithSourcePermission(gd, player2Id, collected.getId(), collected)).isFalse();
        assertThat(svc.consumeCollectionCounterPermission(gd, player1Id, collected.getId(), collected)).isTrue();
        assertThat(svc.hasCastFromExiledWithSourcePermission(gd, player1Id, collected.getId(), collected)).isFalse();
    }

    @Nested
    @DisplayName("isSpellCastingAllowed — legendary instant and sorcery restriction (CR 205.4e)")
    class LegendarySorceryRestriction {

        @Test
        @DisplayName("Rejects legendary sorcery when player controls no legendary creature or planeswalker")
        void rejectsLegendarySorceryWithoutLegendaryPermanent() {
            Card legendarySorcery = new Card();
            legendarySorcery.setName("Urza's Ruinous Blast");
            legendarySorcery.setType(CardType.SORCERY);
            legendarySorcery.setSupertypes(Set.of(CardSupertype.LEGENDARY));
            legendarySorcery.setManaCost("{4}{W}");

            // Only a non-legendary creature on battlefield
            Card bears = new Card();
            bears.setName("Grizzly Bears");
            bears.setType(CardType.CREATURE);
            Permanent bearsPerm = new Permanent(bears);
            gd.playerBattlefields.get(player1Id).add(bearsPerm);

            assertThat(svc.isSpellCastingAllowed(gd, player1Id, legendarySorcery)).isFalse();
        }

        @Test
        @DisplayName("Allows legendary sorcery when player controls a legendary creature")
        void allowsLegendarySorceryWithLegendaryCreature() {
            Card legendarySorcery = new Card();
            legendarySorcery.setName("Urza's Ruinous Blast");
            legendarySorcery.setType(CardType.SORCERY);
            legendarySorcery.setSupertypes(Set.of(CardSupertype.LEGENDARY));
            legendarySorcery.setManaCost("{4}{W}");

            Card legendaryCreature = new Card();
            legendaryCreature.setName("Arvad the Cursed");
            legendaryCreature.setType(CardType.CREATURE);
            legendaryCreature.setSupertypes(Set.of(CardSupertype.LEGENDARY));
            Permanent legendaryPerm = new Permanent(legendaryCreature);
            gd.playerBattlefields.get(player1Id).add(legendaryPerm);

            when(gameQueryService.hasEffectiveSupertype(gd, legendaryPerm, CardSupertype.LEGENDARY)).thenReturn(true);
            when(gameQueryService.isCreature(any(), any())).thenReturn(true);

            assertThat(svc.isSpellCastingAllowed(gd, player1Id, legendarySorcery)).isTrue();
        }

        @Test
        @DisplayName("Allows non-legendary sorcery regardless of battlefield state")
        void allowsNonLegendarySorcery() {
            Card normalSorcery = new Card();
            normalSorcery.setName("Divination");
            normalSorcery.setType(CardType.SORCERY);
            normalSorcery.setManaCost("{2}{U}");

            // Empty battlefield — no legendary permanents
            assertThat(svc.isSpellCastingAllowed(gd, player1Id, normalSorcery)).isTrue();
        }

        @Test
        @DisplayName("Allows legendary non-sorcery (e.g. legendary creature) regardless of battlefield state")
        void allowsLegendaryNonSorcery() {
            Card legendaryCreature = new Card();
            legendaryCreature.setName("Arvad the Cursed");
            legendaryCreature.setType(CardType.CREATURE);
            legendaryCreature.setSupertypes(Set.of(CardSupertype.LEGENDARY));
            legendaryCreature.setManaCost("{3}{W}{B}");

            // Empty battlefield
            assertThat(svc.isSpellCastingAllowed(gd, player1Id, legendaryCreature)).isTrue();
        }

        @Test
        @DisplayName("Rejects legendary sorcery with empty battlefield")
        void rejectsLegendarySorceryWithEmptyBattlefield() {
            Card legendarySorcery = new Card();
            legendarySorcery.setName("Kamahl's Druidic Vow");
            legendarySorcery.setType(CardType.SORCERY);
            legendarySorcery.setSupertypes(Set.of(CardSupertype.LEGENDARY));
            legendarySorcery.setManaCost("{X}{G}{G}");

            assertThat(svc.isSpellCastingAllowed(gd, player1Id, legendarySorcery)).isFalse();
        }

        @Test
        @DisplayName("Rejects a legendary instant when its caster controls no legendary creature or planeswalker")
        void rejectsLegendaryInstantWithoutLegendaryPermanent() {
            Card legendaryInstant = legendaryInstant();

            assertThat(svc.isSpellCastingAllowed(gd, player1Id, legendaryInstant)).isFalse();
            assertThat(svc.checkSpellProhibitions(gd, player1Id, legendaryInstant).orElseThrow().renderPublic())
                    .isEqualTo("Card is not playable: a legendary instant or sorcery needs a legendary creature or "
                            + "planeswalker");
        }

        @Test
        @DisplayName("Allows a legendary instant when its caster controls a legendary creature")
        void allowsLegendaryInstantWithLegendaryCreature() {
            Card legendaryCreature = new Card();
            legendaryCreature.setName("Arvad the Cursed");
            legendaryCreature.setType(CardType.CREATURE);
            legendaryCreature.setSupertypes(Set.of(CardSupertype.LEGENDARY));
            Permanent legendaryPerm = new Permanent(legendaryCreature);
            gd.playerBattlefields.get(player1Id).add(legendaryPerm);
            when(gameQueryService.hasEffectiveSupertype(gd, legendaryPerm, CardSupertype.LEGENDARY)).thenReturn(true);
            when(gameQueryService.isCreature(any(), any())).thenReturn(true);

            assertThat(svc.checkSpellProhibitions(gd, player1Id, legendaryInstant())).isEmpty();
        }

        private Card legendaryInstant() {
            Card legendaryInstant = new Card();
            legendaryInstant.setName("Legendary Test Instant");
            legendaryInstant.setType(CardType.INSTANT);
            legendaryInstant.setSupertypes(Set.of(CardSupertype.LEGENDARY));
            legendaryInstant.setManaCost("{1}{U}");
            return legendaryInstant;
        }
    }

    @Nested
    @DisplayName("checkSpellProhibitions — the reason a spell can't be cast")
    class SpellProhibitionReasons {

        @Test
        @DisplayName("Finds no prohibition when nothing stops the spell")
        void noProhibition() {
            Card bolt = new Card();
            bolt.setName("Lightning Bolt");
            bolt.setType(CardType.INSTANT);
            bolt.setManaCost("{R}");

            assertThat(svc.checkSpellProhibitions(gd, player1Id, bolt)).isEmpty();
        }

        @Test
        @DisplayName("Names the spell limit its caster has reached")
        void namesSpellLimit() {
            Card ruleOfLaw = new Card();
            ruleOfLaw.addStaticEffect(new LimitSpellsPerTurnEffect(1, SpellLimitScope.EACH_PLAYER));
            gd.playerBattlefields.get(player2Id).add(new Permanent(ruleOfLaw));
            Card spell = new Card();
            spell.setName("Test instant");
            spell.setType(CardType.INSTANT);
            castEarlierThisTurn(gd, player1Id, spell);

            assertThat(svc.checkSpellProhibitions(gd, player1Id, spell).orElseThrow().renderPublic())
                    .isEqualTo("Card is not playable: you can't cast more spells this turn");
        }
    }

    @Nested
    @DisplayName("isSpellCastingAllowed — restrictions and limits")
    class RestrictionsAndLimits {

        @Test
        void removedSpellLimitAbilityAllowsAnotherSpell() {
            Card ruleOfLaw = new Card();
            ruleOfLaw.addStaticEffect(new LimitSpellsPerTurnEffect(1, SpellLimitScope.EACH_PLAYER));
            Permanent source = new Permanent(ruleOfLaw);
            gd.playerBattlefields.get(player2Id).add(source);
            Card spell = new Card();
            spell.setName("Test instant");
            spell.setType(CardType.INSTANT);
            castEarlierThisTurn(gd, player1Id, spell);

            assertThat(svc.isSpellLimitReached(gd, player1Id, spell)).isTrue();
            when(gameQueryService.hasLostAllAbilities(gd, source)).thenReturn(true);
            assertThat(svc.isSpellLimitReached(gd, player1Id, spell)).isFalse();
        }

        @Test
        @DisplayName("A face-down spell-limit source has no abilities and limits nothing")
        void faceDownSpellLimitSourceLimitsNothing() {
            Card ruleOfLaw = new Card();
            ruleOfLaw.addStaticEffect(new LimitSpellsPerTurnEffect(1, SpellLimitScope.EACH_PLAYER));
            Permanent source = new Permanent(ruleOfLaw);
            source.setFaceDown(2, 2, Set.of(CardType.CREATURE));
            gd.playerBattlefields.get(player2Id).add(source);
            Card spell = new Card();
            spell.setName("Test instant");
            spell.setType(CardType.INSTANT);
            castEarlierThisTurn(gd, player1Id, spell);

            assertThat(svc.isSpellLimitReached(gd, player1Id, spell)).isFalse();
        }

        @Test
        @DisplayName("Rejects spell when per-turn spell limit is reached")
        void rejectsWhenSpellLimitReached() {
            Card ruleOfLaw = new Card();
            ruleOfLaw.setName("Rule of Law");
            ruleOfLaw.setType(CardType.ENCHANTMENT);
            ruleOfLaw.addStaticEffect(new LimitSpellsPerTurnEffect(1, SpellLimitScope.EACH_PLAYER));
            gd.playerBattlefields.get(player2Id).add(new Permanent(ruleOfLaw));

            Card dummy = new Card();
            dummy.setName("Dummy");
            dummy.setType(CardType.INSTANT);
            castEarlierThisTurn(gd, player1Id, dummy);

            Card bolt = new Card();
            bolt.setName("Lightning Bolt");
            bolt.setType(CardType.INSTANT);
            bolt.setManaCost("{R}");

            assertThat(svc.isSpellCastingAllowed(gd, player1Id, bolt)).isFalse();
        }

        @Test
        @DisplayName("Rejects spell when a resolution-time spell cap is reached")
        void rejectsWhenResolutionTimeSpellCapReached() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1Id,
                new LimitSpellsPerTurnEffect(1, SpellLimitScope.CONTROLLER), player1Id, Duration.UNTIL_END_OF_TURN));

            Card dummy = new Card();
            dummy.setName("Dummy");
            dummy.setType(CardType.INSTANT);
            castEarlierThisTurn(gd, player1Id, dummy);

            Card bolt = new Card();
            bolt.setName("Lightning Bolt");
            bolt.setType(CardType.INSTANT);
            bolt.setManaCost("{R}");

            assertThat(svc.isSpellCastingAllowed(gd, player1Id, bolt)).isFalse();
        }

        @Test
        @DisplayName("A floated spell limit holds only its own player, and only for the spells it counts")
        void floatedSpellLimitIsJudgedFromItsPlayer() {
            Card earlier = new Card();
            earlier.setName("Dummy");
            earlier.setType(CardType.INSTANT);
            castEarlierThisTurn(gd, player1Id, earlier);
            castEarlierThisTurn(gd, player2Id, earlier);
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1Id,
                    new LimitSpellsPerTurnEffect(2, SpellLimitScope.CONTROLLER), player1Id,
                    Duration.UNTIL_END_OF_TURN));

            assertThat(svc.isSpellLimitReached(gd, player1Id, earlier)).isFalse();

            castEarlierThisTurn(gd, player1Id, earlier);
            castEarlierThisTurn(gd, player2Id, earlier);

            assertThat(svc.isSpellLimitReached(gd, player1Id, earlier)).isTrue();
            assertThat(svc.isSpellLimitReached(gd, player2Id, earlier)).isFalse();
        }

        @Test
        @DisplayName("A floated chosen name stops its player's opponents, or everybody and the land play too")
        void floatedChosenName() {
            Card bolt = new Card();
            bolt.setName("Lightning Bolt");
            bolt.setType(CardType.INSTANT);
            Card forest = new Card();
            forest.setName("Forest");
            forest.setType(CardType.LAND);
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Comply", null, player1Id,
                    new SpellsWithChosenNameCantBeCastEffect(true).about("Lightning Bolt"), player1Id,
                    Duration.UNTIL_YOUR_NEXT_TURN));

            assertThat(svc.isSpellCastingAllowed(gd, player1Id, bolt)).isTrue();
            assertThat(svc.isSpellCastingAllowed(gd, player2Id, bolt)).isFalse();
            assertThat(svc.isLandPlayForbiddenByChosenName(gd, forest)).isFalse();

            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Conjurer's Ban", null, player1Id,
                    SpellsWithChosenNameCantBeCastEffect.spellsAndLands().about("Forest"), player1Id,
                    Duration.UNTIL_YOUR_NEXT_TURN));

            assertThat(svc.isLandPlayForbiddenByChosenName(gd, forest)).isTrue();
        }

        @Test
        @DisplayName("Rejects spell of a restricted type")
        void rejectsRestrictedSpellType() {
            Card restrictor = new Card();
            restrictor.setName("Restrictor");
            restrictor.setType(CardType.ENCHANTMENT);
            restrictor.addStaticEffect(new CantCastSpellTypeEffect(Set.of(CardType.CREATURE)));
            gd.playerBattlefields.get(player1Id).add(new Permanent(restrictor));

            Card creature = new Card();
            creature.setName("Grizzly Bears");
            creature.setType(CardType.CREATURE);
            creature.setManaCost("{1}{G}");

            assertThat(svc.isSpellCastingAllowed(gd, player1Id, creature)).isFalse();
        }

        @Test
        @DisplayName("Controller-only restriction on an opponent's permanent does not restrict this player")
        void controllerOnlyRestrictionIsNotSymmetric() {
            Card restrictor = new Card();
            restrictor.setName("Steel Golem");
            restrictor.setType(CardType.ARTIFACT);
            restrictor.addStaticEffect(new CantCastSpellTypeEffect(Set.of(CardType.CREATURE)));
            gd.playerBattlefields.get(player2Id).add(new Permanent(restrictor));

            Card creature = new Card();
            creature.setName("Grizzly Bears");
            creature.setType(CardType.CREATURE);
            creature.setManaCost("{1}{G}");

            assertThat(svc.isSpellCastingAllowed(gd, player1Id, creature)).isTrue();
        }

        @Test
        @DisplayName("Symmetric restriction on an opponent's permanent restricts this player too")
        void symmetricRestrictionAppliesToAllPlayers() {
            Card restrictor = new Card();
            restrictor.setName("Aether Storm");
            restrictor.setType(CardType.ENCHANTMENT);
            restrictor.addStaticEffect(new CantCastSpellTypeEffect(Set.of(CardType.CREATURE), true));
            gd.playerBattlefields.get(player2Id).add(new Permanent(restrictor));

            Card creature = new Card();
            creature.setName("Grizzly Bears");
            creature.setType(CardType.CREATURE);
            creature.setManaCost("{1}{G}");

            assertThat(svc.isSpellCastingAllowed(gd, player1Id, creature)).isFalse();
        }

        @Test
        @DisplayName("Controller-only noncreature restriction does not affect an opponent")
        void controllerOnlyNoncreatureRestriction() {
            Card nullhide = new Card();
            nullhide.addStaticEffect(new NoncreatureSpellsCantBeCastEffect(0, false, false));
            gd.playerBattlefields.get(player1Id).add(new Permanent(nullhide));

            Card shock = new Card();
            shock.setType(CardType.INSTANT);
            shock.setManaCost("{R}");

            assertThat(svc.isSpellCastingAllowed(gd, player1Id, shock)).isFalse();
            assertThat(svc.isSpellCastingAllowed(gd, player2Id, shock)).isTrue();
        }

        @Test
        @DisplayName("Rejects an opponent's spell of a permanent's chosen color")
        void rejectsOpponentSpellOfChosenColor() {
            Card iona = new Card();
            iona.setName("Iona, Shield of Emeria");
            iona.setType(CardType.CREATURE);
            iona.addStaticEffect(new OpponentsCantCastSpellsMatchingPredicateEffect(new CardHasSourceChosenColorPredicate()));
            Permanent ionaPerm = new Permanent(iona);
            ionaPerm.setChosenColor(CardColor.RED);
            gd.playerBattlefields.get(player1Id).add(ionaPerm);

            Card bolt = new Card();
            bolt.setName("Lightning Bolt");
            bolt.setType(CardType.INSTANT);
            bolt.setColors(List.of(CardColor.RED));
            bolt.setManaCost("{R}");
            when(predicateEvaluationService.matchesCardPredicate(
                    eq(bolt), any(CardHasSourceChosenColorPredicate.class), any(UUID.class), eq(gd), eq(player2Id),
                    org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.isNull(),
                    org.mockito.ArgumentMatchers.isNull()))
                    .thenReturn(true);

            assertThat(svc.isSpellCastingAllowed(gd, player2Id, bolt)).isFalse();
        }

        @Test
        @DisplayName("Allows an opponent's spell of another color")
        void allowsOpponentSpellOfAnotherColor() {
            Card iona = new Card();
            iona.setName("Iona, Shield of Emeria");
            iona.setType(CardType.CREATURE);
            iona.addStaticEffect(new OpponentsCantCastSpellsMatchingPredicateEffect(new CardHasSourceChosenColorPredicate()));
            Permanent ionaPerm = new Permanent(iona);
            ionaPerm.setChosenColor(CardColor.RED);
            gd.playerBattlefields.get(player1Id).add(ionaPerm);

            Card snag = new Card();
            snag.setName("Vapor Snag");
            snag.setType(CardType.INSTANT);
            snag.setColors(List.of(CardColor.BLUE));
            snag.setManaCost("{U}");

            assertThat(svc.isSpellCastingAllowed(gd, player2Id, snag)).isTrue();
        }

        @Test
        @DisplayName("Does not restrict the source controller")
        void doesNotRestrictSourceController() {
            Card iona = new Card();
            iona.setName("Iona, Shield of Emeria");
            iona.setType(CardType.CREATURE);
            iona.addStaticEffect(new OpponentsCantCastSpellsMatchingPredicateEffect(new CardHasSourceChosenColorPredicate()));
            Permanent ionaPerm = new Permanent(iona);
            ionaPerm.setChosenColor(CardColor.RED);
            gd.playerBattlefields.get(player1Id).add(ionaPerm);

            Card bolt = new Card();
            bolt.setName("Lightning Bolt");
            bolt.setType(CardType.INSTANT);
            bolt.setColors(List.of(CardColor.RED));
            bolt.setManaCost("{R}");

            assertThat(svc.isSpellCastingAllowed(gd, player1Id, bolt)).isTrue();
        }

        @Test
        @DisplayName("Rejects an opponent's spell matching a permanent's predicate")
        void rejectsOpponentSpellMatchingPredicate() {
            Card llawan = new Card();
            llawan.addStaticEffect(new OpponentsCantCastSpellsMatchingPredicateEffect(new CardTypePredicate(CardType.CREATURE)));
            gd.playerBattlefields.get(player1Id).add(new Permanent(llawan));

            Card creature = new Card();
            creature.setType(CardType.CREATURE);
            when(predicateEvaluationService.matchesCardPredicate(
                    eq(creature), any(CardPredicate.class), any(UUID.class), eq(gd), eq(player2Id),
                    org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.isNull(),
                    org.mockito.ArgumentMatchers.isNull()))
                    .thenReturn(true);

            assertThat(svc.isSpellCastingAllowed(gd, player2Id, creature)).isFalse();
        }

        @Test
        @DisplayName("Does not apply a matching-predicate restriction to its controller")
        void matchingPredicateRestrictionDoesNotAffectSourceController() {
            Card llawan = new Card();
            llawan.addStaticEffect(new OpponentsCantCastSpellsMatchingPredicateEffect(new CardTypePredicate(CardType.CREATURE)));
            gd.playerBattlefields.get(player1Id).add(new Permanent(llawan));

            Card creature = new Card();
            creature.setType(CardType.CREATURE);

            assertThat(svc.isSpellCastingAllowed(gd, player1Id, creature)).isTrue();
        }

        @Test
        @DisplayName("Rejects spell with a forbidden chosen name")
        void rejectsForbiddenCardName() {
            Card namer = new Card();
            namer.setName("Meddling Mage");
            namer.setType(CardType.CREATURE);
            namer.addStaticEffect(new SpellsWithChosenNameCantBeCastEffect());
            Permanent namerPerm = new Permanent(namer);
            namerPerm.setChosenName("Lightning Bolt");
            gd.playerBattlefields.get(player2Id).add(namerPerm);

            Card bolt = new Card();
            bolt.setName("Lightning Bolt");
            bolt.setType(CardType.INSTANT);
            bolt.setManaCost("{R}");

            assertThat(svc.isSpellCastingAllowed(gd, player1Id, bolt)).isFalse();
        }

        @Test
        @DisplayName("Restricts opponents from casting a name tracked as exiled with the source")
        void rejectsOpponentSpellNamedLikeTrackedExile() {
            Card godsend = new Card();
            godsend.setName("Godsend");
            godsend.addStaticEffect(new CantCastSpellsWithSameNameAsExiledCardEffect(true));
            Permanent godsendPermanent = new Permanent(godsend);
            gd.playerBattlefields.get(player1Id).add(godsendPermanent);

            Card exiled = new Card();
            exiled.setName("Lightning Bolt");
            gd.addToExile(player1Id, exiled, godsendPermanent.getId());

            assertThat(svc.getForbiddenCardNames(gd, player2Id)).contains("Lightning Bolt");
            assertThat(svc.getForbiddenCardNames(gd, player1Id)).doesNotContain("Lightning Bolt");
        }

        @Test
        @DisplayName("Rejects spell when player is silenced this turn")
        void rejectsWhenSilenced() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player2Id,
                PlayerRestrictionEffect.thisTurn(Subjects.eachOpponent(), PlayerRestriction.castingSpells()),
                player1Id, Duration.UNTIL_END_OF_TURN));
            when(gameQueryService.isPlayerRestricted(eq(gd), any(UUID.class), any())).thenAnswer(invocation ->
                    gd.restrictionsOnPlayer(invocation.getArgument(1)).stream()
                            .anyMatch(invocation.<java.util.function.Predicate<PlayerRestriction>>getArgument(2)));

            Card bolt = new Card();
            bolt.setName("Lightning Bolt");
            bolt.setType(CardType.INSTANT);
            bolt.setManaCost("{R}");

            assertThat(svc.isSpellCastingAllowed(gd, player1Id, bolt)).isFalse();
        }
    }

    @Nested
    @DisplayName("canCastWithCastCondition — card-level cast gate")
    class CastConditionGate {

        @Test
        @DisplayName("Card with no cast condition always passes without evaluating anything")
        void noConditionPasses() {
            Card card = new Card();
            card.setName("Grizzly Bears");

            assertThat(svc.canCastWithCastCondition(gd, player1Id, card)).isTrue();
            verify(conditionEvaluationService, never()).isMet(any(), any(), any());
        }

        @Test
        @DisplayName("Delegates to ConditionEvaluationService when a cast condition is present")
        void delegatesWhenConditionPresent() {
            Card card = new Card();
            card.setName("Talara's Battalion");
            card.setCastCondition(new Morbid());

            when(conditionEvaluationService.isMet(eq(gd), eq(card.getCastCondition()), any()))
                    .thenReturn(false);
            assertThat(svc.canCastWithCastCondition(gd, player1Id, card)).isFalse();

            when(conditionEvaluationService.isMet(eq(gd), eq(card.getCastCondition()), any()))
                    .thenReturn(true);
            assertThat(svc.canCastWithCastCondition(gd, player1Id, card)).isTrue();
        }
    }

    @Nested
    @DisplayName("findFilteredGraveyardPermission — an emblem's graveyard-cast permission")
    class EmblemGraveyardCastPermissions {

        private final CardPredicate filter = new CardTypePredicate(CardType.INSTANT);
        private final Card emblemSource = new Card();
        private final Card spell = new Card();

        @BeforeEach
        void setUpSpell() {
            spell.setType(CardType.INSTANT);
            spell.setManaCost("{1}{R}");
        }

        private void giveEmblem(UUID controllerId) {
            gd.emblems.add(new Emblem(controllerId,
                    List.of(new CastSpellsFromGraveyardEffect(filter).exilingSpellsCastThisWay()), emblemSource));
        }

        @Test
        @DisplayName("Lets the emblem's controller cast a matching card from their graveyard, with no source id")
        void appliesToControllersGraveyardCard() {
            giveEmblem(player1Id);
            when(gameQueryService.findGraveyardOwnerById(gd, spell.getId())).thenReturn(player1Id);
            when(predicateEvaluationService.matchesCardPredicate(spell, filter, emblemSource.getId(), gd, player1Id))
                    .thenReturn(true);

            var permission = svc.findFilteredGraveyardPermission(gd, player1Id, spell).orElseThrow();

            assertThat(permission.sourcePermanentId()).isNull();
            assertThat(permission.permission().exileAfterResolution()).isTrue();
        }

        @Test
        @DisplayName("Doesn't let a player cast through another player's emblem")
        void doesNotApplyToAnotherPlayersEmblem() {
            giveEmblem(player2Id);

            assertThat(svc.findFilteredGraveyardPermission(gd, player1Id, spell)).isEmpty();
        }

        @Test
        @DisplayName("Doesn't reach a card in another player's graveyard")
        void doesNotReachAnotherPlayersGraveyard() {
            giveEmblem(player1Id);
            when(gameQueryService.findGraveyardOwnerById(gd, spell.getId())).thenReturn(player2Id);
            when(predicateEvaluationService.matchesCardPredicate(spell, filter, emblemSource.getId(), gd, player2Id))
                    .thenReturn(true);

            assertThat(svc.findFilteredGraveyardPermission(gd, player1Id, spell)).isEmpty();
        }

        @Test
        @DisplayName("Is listed as a graveyard cast permission for the mana cost while graveyard cards have no abilities")
        void isListedWhileGraveyardCardsHaveLostAllAbilities() {
            giveEmblem(player1Id);
            when(gameQueryService.graveyardCardsHaveLostAllAbilities(gd)).thenReturn(true);
            when(gameQueryService.findGraveyardOwnerById(gd, spell.getId())).thenReturn(player1Id);
            when(predicateEvaluationService.matchesCardPredicate(spell, filter, emblemSource.getId(), gd, player1Id))
                    .thenReturn(true);

            assertThat(svc.graveyardCastPermissions(gd, player1Id, spell)).containsExactly(
                    new GraveyardCastPermission(GraveyardCastPermission.Kind.FILTERED_PERMISSION, "{1}{R}",
                            "emblem-0", emblemSource.getName()));
        }

        @Test
        @DisplayName("Each permanent with a limited permission is one of its own, unlimited equal ones are one")
        void separateSourcesAreSeparatePermissions() {
            when(gameQueryService.findGraveyardOwnerById(gd, spell.getId())).thenReturn(player1Id);
            when(predicateEvaluationService.matchesCardPredicate(eq(spell), eq(filter), any(), eq(gd), eq(player1Id)))
                    .thenReturn(true);
            giveEmblem(player1Id);
            giveEmblem(player1Id);
            gd.activePlayerId = player1Id;
            gd.planechase = new PlanechaseState();
            gd.planechase.controllerId = player1Id;
            for (int i = 0; i < 2; i++) {
                Card plane = new Card();
                plane.addStaticEffect(new com.github.laxika.magicalvibes.model.effect
                        .CastSpellFromGraveyardOncePerYourTurnEffect(filter));
                gd.planechase.faceUp.add(new PlanarObject(plane, gd.nextTimestamp()));
            }

            List<GraveyardCastPermission> permissions = svc.graveyardCastPermissions(gd, player1Id, spell);

            assertThat(permissions).extracting(GraveyardCastPermission::id).containsExactly(
                    "filtered-permission:" + gd.planechase.faceUp.get(0).getId(),
                    "filtered-permission:" + gd.planechase.faceUp.get(1).getId(),
                    "filtered-permission:emblem-0");
            assertThat(svc.filteredGraveyardPermission(gd, player1Id, spell, permissions.get(1)).orElseThrow()
                    .sourcePermanentId()).isEqualTo(gd.planechase.faceUp.get(1).getId());
        }
    }

    @Nested
    @DisplayName("isGraveyardCastAvailable — graveyard-only condition")
    class GraveyardCastAvailability {

        @Test
        @DisplayName("Rejects a graveyard cast while its availability condition is unmet")
        void rejectsWhenAvailabilityConditionIsUnmet() {
            GraveyardCast graveyardCast = new GraveyardCast(new MaxSpeed());
            when(conditionEvaluationService.isMet(eq(gd), eq(new MaxSpeed()), any())).thenReturn(false);

            assertThat(svc.isGraveyardCastAvailable(gd, player1Id, null, graveyardCast)).isFalse();
        }

        @Test
        @DisplayName("Allows a graveyard cast when its availability condition is met")
        void allowsWhenAvailabilityConditionIsMet() {
            GraveyardCast graveyardCast = new GraveyardCast(new MaxSpeed());
            when(conditionEvaluationService.isMet(eq(gd), eq(new MaxSpeed()), any())).thenReturn(true);

            assertThat(svc.isGraveyardCastAvailable(gd, player1Id, null, graveyardCast)).isTrue();
        }
    }

    @Nested
    @DisplayName("flashTimingRequiresAlternateCast — flash belongs to the alternate cost")
    class FlashAlternateCastGate {

        private Card flashAlternateCastCreature() {
            Card card = new Card();
            card.setName("Qasali Ambusher");
            card.setType(CardType.CREATURE);
            card.setManaCost("{1}{G}{W}");
            card.addCastingOption(new AlternateHandCast(List.of(), null, true));
            return card;
        }

        @Test
        @DisplayName("Normal-cost cast outside sorcery timing is rejected")
        void rejectsNormalCostAtInstantSpeed() {
            gd.activePlayerId = player2Id;

            assertThat(svc.flashTimingRequiresAlternateCast(gd, player1Id, flashAlternateCastCreature())).isTrue();
        }

        @Test
        @DisplayName("Normal-cost cast during your main phase is unaffected")
        void allowsNormalCostAtSorceryTiming() {
            assertThat(svc.flashTimingRequiresAlternateCast(gd, player1Id, flashAlternateCastCreature())).isFalse();
        }

        @Test
        @DisplayName("A card that already has flash needs no alternate cast")
        void cardWithFlashIsUnaffected() {
            gd.activePlayerId = player2Id;
            Card card = flashAlternateCastCreature();
            card.setKeywords(Set.of(Keyword.FLASH));

            assertThat(svc.flashTimingRequiresAlternateCast(gd, player1Id, card)).isFalse();
        }

        @Test
        @DisplayName("A card without a flash-granting alternate cast is unaffected")
        void cardWithoutFlashAlternateCastIsUnaffected() {
            gd.activePlayerId = player2Id;
            Card card = new Card();
            card.setName("Grizzly Bears");
            card.setType(CardType.CREATURE);
            card.setManaCost("{1}{G}");

            assertThat(svc.flashTimingRequiresAlternateCast(gd, player1Id, card)).isFalse();
        }
    }

    @Nested
    @DisplayName("flashSurcharge — \"as though it had flash if you pay {N} more\"")
    class FlashSurcharge {

        private Card surchargeSorcery() {
            Card card = new Card();
            card.setName("Rout");
            card.setType(CardType.SORCERY);
            card.setManaCost("{3}{W}{W}");
            card.addCastingOption(new FlashSurchargeCast(2));
            return card;
        }

        @Test
        @DisplayName("Is the surcharge when a sorcery couldn't be cast now")
        void chargesOutsideSorceryTiming() {
            gd.activePlayerId = player2Id;

            assertThat(svc.flashSurcharge(gd, player1Id, surchargeSorcery())).isEqualTo(2);
        }

        @Test
        @DisplayName("Is nothing when a sorcery could be cast now")
        void freeAtSorceryTiming() {
            assertThat(svc.flashSurcharge(gd, player1Id, surchargeSorcery())).isZero();
        }

        @Test
        @DisplayName("Is nothing when the card has flash anyway")
        void freeWhenTheCardHasFlash() {
            gd.activePlayerId = player2Id;
            Card card = surchargeSorcery();
            card.setKeywords(Set.of(Keyword.FLASH));

            assertThat(svc.flashSurcharge(gd, player1Id, card)).isZero();
        }

        @Test
        @DisplayName("Lets the card be cast any time its caster could cast an instant")
        void opensInstantTiming() {
            gd.activePlayerId = player2Id;

            assertThat(svc.canCastWithTiming(gd, player1Id, surchargeSorcery(), false, true, true)).isTrue();
        }
    }

    @Nested
    @DisplayName("hasGraveyardPlayPermission — turn-scoped filtered grants")
    class GraveyardCastFilterPermissions {

        private Card zombieCard() {
            Card card = new Card();
            card.setName("Walking Corpse");
            card.setType(CardType.CREATURE);
            card.setManaCost("{1}{B}");
            return card;
        }

        private void grantGraveyardCastFilter(GameData.GraveyardCastFilterPermission permission) {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, permission.playerId(), permission,
                    permission.playerId(), Duration.UNTIL_END_OF_TURN));
        }

        @Test
        @DisplayName("A matching filter grant permits the cast")
        void filterGrantPermitsCast() {
            Card card = zombieCard();
            CardPredicate filter = new CardSubtypePredicate(CardSubtype.ZOMBIE);
            grantGraveyardCastFilter(
                    new GameData.GraveyardCastFilterPermission(player1Id, filter));
            when(predicateEvaluationService.matchesCardPredicate(card, filter, null, gd)).thenReturn(true);

            assertThat(svc.hasGraveyardPlayPermission(gd, card, player1Id)).isTrue();
        }

        @Test
        @DisplayName("A non-matching card is not covered by the grant")
        void nonMatchingCardIsRejected() {
            Card card = zombieCard();
            CardPredicate filter = new CardSubtypePredicate(CardSubtype.ZOMBIE);
            grantGraveyardCastFilter(
                    new GameData.GraveyardCastFilterPermission(player1Id, filter));
            when(predicateEvaluationService.matchesCardPredicate(card, filter, null, gd)).thenReturn(false);

            assertThat(svc.hasGraveyardPlayPermission(gd, card, player1Id)).isFalse();
        }

        @Test
        @DisplayName("Another player's grant does not apply")
        void grantIsPerPlayer() {
            Card card = zombieCard();
            grantGraveyardCastFilter(new GameData.GraveyardCastFilterPermission(
                    player2Id, new CardSubtypePredicate(CardSubtype.ZOMBIE)));

            assertThat(svc.hasGraveyardPlayPermission(gd, card, player1Id)).isFalse();
        }

        @Test
        @DisplayName("A land is not a spell, so a filter grant never covers it")
        void landsAreNotCoveredByFilterGrants() {
            Card land = new Card();
            land.setName("Swamp");
            land.setType(CardType.LAND);
            grantGraveyardCastFilter(new GameData.GraveyardCastFilterPermission(
                    player1Id, new CardSubtypePredicate(CardSubtype.ZOMBIE)));

            assertThat(svc.hasGraveyardPlayPermission(gd, land, player1Id)).isFalse();
        }

        @Test
        @DisplayName("A per-card grant still permits the cast without any filter grant")
        void perCardGrantStillWorks() {
            Card card = zombieCard();
            gd.addFloatingEffect(FloatingContinuousEffect.onCard("Test", null, player1Id,
                    new GameData.GraveyardCardPlayGrant(player1Id, false), card.getId(), Zone.GRAVEYARD, Duration.UNTIL_END_OF_TURN));

            assertThat(svc.hasGraveyardPlayPermission(gd, card, player1Id)).isTrue();
        }

        @Test
        @DisplayName("A damaged-player grant is limited to that player's graveyard and allows any mana")
        void damagedPlayerGrantUsesItsRememberedGraveyard() {
            Card card = zombieCard();
            CardPredicate filter = new CardSubtypePredicate(CardSubtype.ZOMBIE);
            grantGraveyardCastFilter(
                    new GameData.GraveyardCastFilterPermission(player1Id, filter, true, player2Id, true));
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(player2Id);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(predicateEvaluationService.matchesCardPredicate(card, filter, null, gd)).thenReturn(true);

            assertThat(svc.hasGraveyardPlayPermission(gd, card, player1Id)).isTrue();
            assertThat(svc.anyManaSpending(gd, player1Id, card.getId(), null).isAny()).isTrue();
        }

        @Test
        @DisplayName("A damaged-player grant rejects a card from another graveyard")
        void damagedPlayerGrantRejectsAnotherGraveyard() {
            Card card = zombieCard();
            CardPredicate filter = new CardSubtypePredicate(CardSubtype.ZOMBIE);
            grantGraveyardCastFilter(
                    new GameData.GraveyardCastFilterPermission(player1Id, filter, true, player2Id, true));
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(player1Id);

            assertThat(svc.hasGraveyardPlayPermission(gd, card, player1Id)).isFalse();
        }
    }

    @Nested
    @DisplayName("isGraveyardCastAvailable — cast-time condition")
    class GraveyardCastCondition {

        @Test
        @DisplayName("Rejects a graveyard cast when its condition is not met")
        void rejectsWhenConditionIsNotMet() {
            Condition condition = Conditions.gainedLifeThisTurn();
            when(conditionEvaluationService.isMet(eq(gd), eq(condition), any())).thenReturn(false);

            assertThat(svc.isGraveyardCastAvailable(gd, player1Id, null, new GraveyardCast(condition))).isFalse();
        }

        @Test
        @DisplayName("Allows a graveyard cast when its condition is met")
        void allowsWhenConditionIsMet() {
            Condition condition = Conditions.gainedLifeThisTurn();
            when(conditionEvaluationService.isMet(eq(gd), eq(condition), any())).thenReturn(true);

            assertThat(svc.isGraveyardCastAvailable(gd, player1Id, null, new GraveyardCast(condition))).isTrue();
        }
    }

    @Test
    @DisplayName("A bar on a double-faced card in hand bars its back face too, and no other card")
    void barredHandCardBarsItsBackFace() {
        Card front = new Card();
        Card back = new Card();
        front.setBackFaceCard(back);
        Card other = new Card();
        gd.playerHands.put(player1Id, new ArrayList<>(List.of(front, other)));
        gd.addFloatingEffect(FloatingContinuousEffect.onCard("Test", null, player1Id,
                new CardCantBePlayedFromHandEffect(), front.getId(), Zone.HAND, Duration.UNTIL_YOUR_NEXT_TURN));

        assertThat(svc.isCardPlayRestrictedInHand(gd, player1Id, front)).isTrue();
        assertThat(svc.isCardPlayRestrictedInHand(gd, player1Id, back)).isTrue();
        assertThat(svc.isCardPlayRestrictedInHand(gd, player1Id, other)).isFalse();
    }

    @Test
    @DisplayName("A hand-wide restriction covers both land plays and spell casts")
    void handWideRestrictionCoversLandsAndSpells() {
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1Id,
                new PlayerRestrictionEffect(Subjects.eachPlayer(), PlayerRestriction.playingCardsFrom(Zone.HAND),
                        Duration.UNTIL_YOUR_NEXT_TURN), null, Duration.UNTIL_YOUR_NEXT_TURN));
        when(gameQueryService.isPlayerRestricted(eq(gd), any(UUID.class), any())).thenAnswer(invocation ->
                gd.restrictionsOnPlayer(invocation.getArgument(1)).stream()
                        .anyMatch(invocation.<java.util.function.Predicate<PlayerRestriction>>getArgument(2)));

        assertThat(svc.isLandPlayFromHandRestricted(gd, player1Id, true)).isTrue();
        assertThat(svc.isSpellCastingFromHandRestricted(gd, player2Id, true)).isTrue();
    }

    @Nested
    @DisplayName("Battlefield permissions to spend mana of any type or as though any color")
    class BattlefieldSpendPermissions {

        private Card creatureSpell() {
            Card card = new Card();
            card.setType(CardType.CREATURE);
            return card;
        }

        private void addPermission(SpendAnyManaTypeToCastEffect permission) {
            Card source = new Card();
            source.addStaticEffect(permission);
            Permanent permanent = new Permanent(source);
            gd.playerBattlefields.get(player1Id).add(permanent);
            when(gameQueryService.getActiveStaticEffects(gd, permanent, player1Id)).thenReturn(List.of(permission));
        }

        @Test
        @DisplayName("An any-type permission is any type, not only any color")
        void anyTypePermission() {
            Card spell = creatureSpell();
            CardPredicate filter = new CardTypePredicate(CardType.CREATURE);
            addPermission(new SpendAnyManaTypeToCastEffect(filter, false));
            when(predicateEvaluationService.matchesCardPredicate(eq(spell), eq(filter), any(), eq(gd), eq(player1Id)))
                    .thenReturn(true);

            assertThat(svc.canSpendAnyManaTypeFromBattlefield(gd, player1Id, spell)).isTrue();
            assertThat(svc.canSpendManaAsAnyColorToCastFromBattlefield(gd, player1Id, spell)).isFalse();
        }

        @Test
        @DisplayName("An as-though-any-color permission is not an any-type permission")
        void anyColorPermission() {
            Card spell = creatureSpell();
            CardPredicate filter = new CardTypePredicate(CardType.CREATURE);
            addPermission(SpendAnyManaTypeToCastEffect.asThoughAnyColor(filter));
            when(predicateEvaluationService.matchesCardPredicate(eq(spell), eq(filter), any(), eq(gd), eq(player1Id)))
                    .thenReturn(true);

            assertThat(svc.canSpendManaAsAnyColorToCastFromBattlefield(gd, player1Id, spell)).isTrue();
            assertThat(svc.canSpendAnyManaTypeFromBattlefield(gd, player1Id, spell)).isFalse();
        }

        @Test
        @DisplayName("A permission covers only the spells its filter matches")
        void filterLimitsThePermission() {
            Card spell = creatureSpell();
            CardPredicate filter = new CardTypePredicate(CardType.PLANESWALKER);
            addPermission(SpendAnyManaTypeToCastEffect.asThoughAnyColor(filter));
            when(predicateEvaluationService.matchesCardPredicate(eq(spell), eq(filter), any(), eq(gd), eq(player1Id)))
                    .thenReturn(false);

            assertThat(svc.canSpendManaAsAnyColorToCastFromBattlefield(gd, player1Id, spell)).isFalse();
        }
    }

    @Nested
    @DisplayName("hasSufficientCountersAmongControlledCreatures")
    class HasSufficientCountersAmongControlledCreatures {

        @Test
        @DisplayName("Sums the removable counters of the creatures the player controls")
        void sumsRemovableCountersOfControlledCreatures() {
            Permanent first = new Permanent(new Card());
            Permanent second = new Permanent(new Card());
            gd.playerBattlefields.get(player1Id).addAll(List.of(first, second));
            when(gameQueryService.isCreature(gd, first)).thenReturn(true);
            when(gameQueryService.isCreature(gd, second)).thenReturn(true);
            when(gameQueryService.removableCounterTotal(gd, first)).thenReturn(1);
            when(gameQueryService.removableCounterTotal(gd, second)).thenReturn(2);

            assertThat(svc.hasSufficientCountersAmongControlledCreatures(gd, player1Id, 3)).isTrue();
            assertThat(svc.hasSufficientCountersAmongControlledCreatures(gd, player1Id, 4)).isFalse();
        }

        @Test
        @DisplayName("Doesn't count counters that can't be removed, such as a locked stun counter")
        void ignoresCountersThatCantBeRemoved() {
            Permanent stunned = new Permanent(new Card());
            stunned.setCounterCount(CounterType.STUN, 2);
            gd.playerBattlefields.get(player1Id).add(stunned);
            when(gameQueryService.isCreature(gd, stunned)).thenReturn(true);
            when(gameQueryService.removableCounterTotal(gd, stunned)).thenReturn(0);

            assertThat(svc.hasSufficientCountersAmongControlledCreatures(gd, player1Id, 1)).isFalse();
        }

        @Test
        @DisplayName("Doesn't count the counters of a noncreature permanent")
        void ignoresNoncreaturePermanents() {
            Permanent artifact = new Permanent(new Card());
            artifact.setCounterCount(CounterType.CHARGE, 3);
            gd.playerBattlefields.get(player1Id).add(artifact);
            when(gameQueryService.isCreature(gd, artifact)).thenReturn(false);

            assertThat(svc.hasSufficientCountersAmongControlledCreatures(gd, player1Id, 1)).isFalse();
            verify(gameQueryService, never()).removableCounterTotal(gd, artifact);
        }

        @Test
        @DisplayName("A cost of no counters is always payable")
        void zeroRequiredIsAlwaysPayable() {
            assertThat(svc.hasSufficientCountersAmongControlledCreatures(gd, player1Id, 0)).isTrue();
        }
    }

    @Nested
    @DisplayName("canPlayLandDuringResolution: a land played as a spell or ability resolves")
    class LandPlayDuringResolution {

        private Card land() {
            Card land = new Card();
            land.setType(CardType.LAND);
            return land;
        }

        @Test
        @DisplayName("Allowed on the player's turn with a land play left, even outside a main phase with a nonempty stack")
        void allowedOnOwnTurnWithALandPlayLeft() {
            when(gameQueryService.getMaxLandsThisTurn(gd, player1Id)).thenReturn(1);
            gd.currentStep = TurnStep.UPKEEP;
            gd.stack.add(new StackEntry(new Card(), player1Id));

            assertThat(svc.canPlayLandDuringResolution(gd, player1Id, land())).isTrue();
        }

        @Test
        @DisplayName("Not allowed on another player's turn")
        void notAllowedOnAnotherPlayersTurn() {
            gd.activePlayerId = player2Id;

            assertThat(svc.canPlayLandDuringResolution(gd, player1Id, land())).isFalse();
        }

        @Test
        @DisplayName("Not allowed once the player's land plays for the turn are used")
        void notAllowedWithNoLandPlayLeft() {
            when(gameQueryService.getMaxLandsThisTurn(gd, player1Id)).thenReturn(1);
            gd.payLandDrop(player1Id);

            assertThat(svc.canPlayLandDuringResolution(gd, player1Id, land())).isFalse();
        }

        @Test
        @DisplayName("A nonland card is never played as a land")
        void nonlandCardIsNotALandPlay() {
            Card spell = new Card();
            spell.setType(CardType.SORCERY);

            assertThat(svc.canPlayLandDuringResolution(gd, player1Id, spell)).isFalse();
        }
    }

    @Nested
    @DisplayName("canCastDuringResolution from a zone: a face cast while a spell or ability resolves")
    class CastDuringResolutionFromZone {

        private Card sorcery() {
            Card sorcery = new Card();
            sorcery.setType(CardType.SORCERY);
            return sorcery;
        }

        @Test
        @DisplayName("Allowed when nothing prohibits the cast from that zone")
        void allowedWithoutProhibition() {
            Card spell = sorcery();
            when(gameQueryService.canCastSpellFromZone(gd, spell, Zone.EXILE, player1Id)).thenReturn(true);

            assertThat(svc.canCastDuringResolution(gd, player1Id, spell, Zone.EXILE)).isTrue();
        }

        @Test
        @DisplayName("Refused when a zone restriction stops casting from that zone")
        void refusedByZoneRestriction() {
            Card spell = sorcery();
            when(gameQueryService.canCastSpellFromZone(gd, spell, Zone.EXILE, player1Id)).thenReturn(false);

            assertThat(svc.canCastDuringResolution(gd, player1Id, spell, Zone.EXILE)).isFalse();
        }

        @Test
        @DisplayName("A card cast only from a graveyard is refused from exile, without asking the zone restrictions")
        void graveyardOnlyCardRefusedFromExile() {
            Card spell = sorcery();
            spell.addCastingOption(GraveyardCast.castOnlyFromGraveyard());

            assertThat(svc.canCastDuringResolution(gd, player1Id, spell, Zone.EXILE)).isFalse();
            verify(gameQueryService, never()).canCastSpellFromZone(gd, spell, Zone.EXILE, player1Id);
        }

        @Test
        @DisplayName("A card cast only from a graveyard is allowed from a graveyard")
        void graveyardOnlyCardAllowedFromGraveyard() {
            Card spell = sorcery();
            spell.addCastingOption(GraveyardCast.castOnlyFromGraveyard());
            when(gameQueryService.canCastSpellFromZone(gd, spell, Zone.GRAVEYARD, player1Id)).thenReturn(true);

            assertThat(svc.canCastDuringResolution(gd, player1Id, spell, Zone.GRAVEYARD)).isTrue();
        }

        @Test
        @DisplayName("Refused when the player can't cast spells at all")
        void refusedWhenThePlayerCantCastSpells() {
            Card spell = sorcery();
            when(gameQueryService.canCastSpellFromZone(gd, spell, Zone.EXILE, player1Id)).thenReturn(true);
            when(gameQueryService.isPlayerRestricted(eq(gd), eq(player1Id), any())).thenReturn(true);

            assertThat(svc.canCastDuringResolution(gd, player1Id, spell, Zone.EXILE)).isFalse();
        }
    }

    @Nested
    @DisplayName("Exile permissions and Adventures")
    class ExilePermissionsAndAdventures {

        private Card adventurerLand() {
            Card adventure = new Card();
            adventure.setType(CardType.INSTANT);
            Card land = new Card();
            land.setType(CardType.LAND);
            land.setBackFaceCard(adventure);
            land.addCastingOption(new AdventureCast("{2}{R}"));
            return land;
        }

        @Test
        @DisplayName("A cast permission reaches a nonland card and a land card with an Adventure, not a plain land")
        void castPermissionReachesNonlandAndAdventurerLand() {
            Card spell = new Card();
            spell.setType(CardType.SORCERY);
            Card land = new Card();
            land.setType(CardType.LAND);

            assertThat(CastingPermissionService.castPermissionReaches(spell)).isTrue();
            assertThat(CastingPermissionService.castPermissionReaches(land)).isFalse();
            assertThat(CastingPermissionService.castPermissionReaches(adventurerLand())).isTrue();
        }

        @Test
        @DisplayName("A cast permission reaches a land card with morph only when the card's costs may be paid")
        void castPermissionReachesMorphLandForItsCosts() {
            Card land = new Card();
            land.setType(CardType.LAND);
            land.addMorph("{2}");

            assertThat(CastingPermissionService.castPermissionReaches(land, true)).isTrue();
            assertThat(CastingPermissionService.castPermissionReaches(land, false)).isFalse();
        }

        @Test
        @DisplayName("A cast permission on a land card casts only nonland spells, keeping its own filter")
        void castOnlySpellFilterExcludesTheLand() {
            Card spell = new Card();
            spell.setType(CardType.SORCERY);
            CardPredicate filter = new CardTypePredicate(CardType.INSTANT);
            CardPredicate nonland = new CardNotPredicate(new CardTypePredicate(CardType.LAND));

            assertThat(CastingPermissionService.castOnlySpellFilter(spell, filter)).isEqualTo(filter);
            assertThat(CastingPermissionService.castOnlySpellFilter(spell, null)).isNull();
            assertThat(CastingPermissionService.castOnlySpellFilter(adventurerLand(), null)).isEqualTo(nonland);
            assertThat(CastingPermissionService.castOnlySpellFilter(adventurerLand(), filter))
                    .isEqualTo(new CardAllOfPredicate(List.of(filter, nonland)));
        }

        @Test
        @DisplayName("An Adventure's own exile permission plays the card but never casts it as its Adventure")
        void notAsAdventurePermissionRefusesTheAdventure() {
            Card card = adventurerLand();
            gd.addToExile(player1Id, card);
            gd.grantExilePlayPermission(card.getId(),
                    new ExilePlayPermissionEffect(player1Id).withNotAsAdventure(true), null, player1Id,
                    Duration.PERMANENT);
            Card adventure = CastingPermissionService.adventureSpellCharacteristics(card);

            assertThat(svc.exilePlayPermissionAdmits(gd, player1Id, card.getId(), card, false)).isTrue();
            assertThat(svc.exilePlayPermissionAdmits(gd, player1Id, card.getId(), adventure, true)).isFalse();
        }

        @Test
        @DisplayName("Foretelling a land is no permission to play it from exile, its own play permission is")
        void foretoldLandIsNotPlayableFromExileByForetelling() {
            Card land = new Card();
            land.setType(CardType.LAND);
            gd.addToExile(player1Id, land);
            gd.foretoldCardIds.add(land.getId());
            gd.turnNumber++;

            assertThat(svc.exileLandPlayPermitted(gd, player1Id, land)).isFalse();

            gd.grantExilePlayPermission(land.getId(), player1Id, Duration.PERMANENT);

            assertThat(svc.exileLandPlayPermitted(gd, player1Id, land)).isTrue();
        }

        @Test
        @DisplayName("A temporary source permission that says only \"cast\" plays no land, one that says \"play\" does (CR 305.1)")
        void castOnlyTemporaryPermissionPlaysNoLand() {
            Card land = new Card();
            land.setType(CardType.LAND);
            UUID sourcePermanentId = UUID.randomUUID();
            gd.addToExile(player1Id, land, sourcePermanentId);
            gd.grantExileCastPermission(new GameData.ExileCastPermission(UUID.randomUUID(), sourcePermanentId,
                    player1Id, land.getId(), true, false, false, true));

            assertThat(svc.exileLandPlayPermitted(gd, player1Id, land)).isFalse();

            gd.grantExileCastPermission(new GameData.ExileCastPermission(UUID.randomUUID(), sourcePermanentId,
                    player1Id, land.getId(), true));

            assertThat(svc.exileLandPlayPermitted(gd, player1Id, land)).isTrue();
        }

        @Test
        @DisplayName("Collection counters let a land be played unless their permission says only \"cast\"")
        void castOnlyCollectionPermissionPlaysNoLand() {
            Card land = new Card();
            land.setType(CardType.LAND);
            gd.addToExileWithCollectionCounter(player2Id, land, player1Id);
            Card castOnly = new Card();
            castOnly.addStaticEffect(AllowCastFromCardsExiledWithSourceEffect.forCollectionCounters(true)
                    .mayOnlyCast());
            gd.playerBattlefields.get(player1Id).add(new Permanent(castOnly));

            assertThat(svc.exileLandPlayPermitted(gd, player1Id, land)).isFalse();

            Card evelyn = new Card();
            evelyn.addStaticEffect(AllowCastFromCardsExiledWithSourceEffect.forCollectionCounters(true));
            gd.playerBattlefields.get(player1Id).add(new Permanent(evelyn));

            assertThat(svc.exileLandPlayPermitted(gd, player1Id, land)).isTrue();
        }

        @Test
        @DisplayName("A plotted card is cast free by its owner in their main phase on a later turn, never as a land (CR 702.170d)")
        void plotIsAFreeCastOfItsOwner() {
            Card spell = new Card();
            spell.setType(CardType.CREATURE);
            Card land = new Card();
            land.setType(CardType.LAND);
            gd.addToExile(player1Id, spell);
            gd.plottedCardIds.add(spell.getId());
            UUID cardId = spell.getId();
            gd.activePlayerId = player1Id;
            gd.currentStep = TurnStep.PRECOMBAT_MAIN;

            assertThat(svc.plotCastAvailable(gd, player1Id, cardId, spell)).isFalse();

            gd.turnNumber++;
            assertThat(svc.plotCastAvailable(gd, player1Id, cardId, spell)).isTrue();
            assertThat(svc.exileCastIsFree(gd, player1Id, cardId, spell)).isTrue();
            assertThat(svc.plotCastAvailable(gd, player1Id, cardId, land)).isFalse();
            assertThat(svc.plotCastAvailable(gd, player2Id, cardId, spell)).isFalse();

            gd.currentStep = TurnStep.END_STEP;
            assertThat(svc.plotCastAvailable(gd, player1Id, cardId, spell)).isFalse();
        }

        @Test
        @DisplayName("A cast-only permission reaches a land card through its Adventure, one for creature spells doesn't")
        void permissionReachesACardThroughAnyOfItsFaces() {
            Card land = new Card();
            land.setType(CardType.LAND);

            assertThat(CastingPermissionService.permissionReaches(predicateEvaluationService, gd, land, true, null))
                    .isFalse();
            assertThat(CastingPermissionService.permissionReaches(predicateEvaluationService, gd, land, false, null))
                    .isTrue();
            assertThat(CastingPermissionService.permissionReaches(predicateEvaluationService, gd, adventurerLand(),
                    true, null)).isTrue();
        }

        @Test
        @DisplayName("Casting only from a modal double-faced card with a land back face adds the nonland filter")
        void castOnlyFilterKeepsALandBackFaceFromBeingPlayed() {
            Card back = new Card();
            back.setType(CardType.LAND);
            Card front = new Card();
            front.setType(CardType.CREATURE);
            front.setModalDoubleFaced(true);
            front.setBackFaceCard(back);

            assertThat(CastingPermissionService.castOnlySpellFilter(front, null))
                    .isEqualTo(new CardNotPredicate(new CardTypePredicate(CardType.LAND)));
        }

        @Test
        @DisplayName("A permission to cast only without paying the mana cost lets no other cost be paid (CR 118.9a)")
        void freeOnlyPermissionPaysNoCost() {
            Card card = new Card();
            card.setType(CardType.CREATURE);
            gd.addToExile(player1Id, card, UUID.randomUUID());
            UUID cardId = card.getId();
            gd.grantExilePlayPermission(cardId, player1Id, Duration.PERMANENT);
            assertThat(svc.exileCastPaysItsCosts(gd, player1Id, cardId, card, false)).isTrue();

            gd.setExilePlayWithoutPayingManaCost(cardId, true);
            assertThat(svc.exileCastPaysItsCosts(gd, player1Id, cardId, card, false)).isFalse();

            gd.updateExilePlayPermission(cardId, granted -> granted.withFreeCastOptional(true));
            assertThat(svc.exileCastPaysItsCosts(gd, player1Id, cardId, card, false)).isTrue();
        }

        @Test
        @DisplayName("A temporary free cast lets no other cost be paid, a temporary cast for its costs does (CR 118.9a)")
        void temporaryFreeCastPaysNoCost() {
            Card card = new Card();
            card.setType(CardType.CREATURE);
            UUID sourcePermanentId = UUID.randomUUID();
            gd.addToExile(player1Id, card, sourcePermanentId);
            gd.grantExileCastPermission(new GameData.ExileCastPermission(UUID.randomUUID(), sourcePermanentId,
                    player1Id, card.getId(), true));
            assertThat(svc.exileCastPaysItsCosts(gd, player1Id, card.getId(), card, false)).isFalse();

            gd.grantExileCastPermission(new GameData.ExileCastPermission(UUID.randomUUID(), sourcePermanentId,
                    player1Id, card.getId(), false));
            assertThat(svc.exileCastPaysItsCosts(gd, player1Id, card.getId(), card, false)).isTrue();
        }

        @Test
        @DisplayName("A permission's spell filter judges the face cast")
        void spellFilterJudgesTheFaceCast() {
            Card card = adventurerLand();
            gd.addToExile(player1Id, card);
            CardPredicate nonland = new CardNotPredicate(new CardTypePredicate(CardType.LAND));
            gd.grantExilePlayPermission(card.getId(),
                    new ExilePlayPermissionEffect(player1Id).withSpellFilter(nonland), null, player1Id,
                    Duration.PERMANENT);
            Card adventure = CastingPermissionService.adventureSpellCharacteristics(card);
            when(predicateEvaluationService.matchesCardPredicate(card, nonland, null, gd, player1Id))
                    .thenReturn(false);
            when(predicateEvaluationService.matchesCardPredicate(adventure, nonland, null, gd, player1Id))
                    .thenReturn(true);

            assertThat(svc.exilePlayPermissionAdmits(gd, player1Id, card.getId(), card, false)).isFalse();
            assertThat(svc.exilePlayPermissionAdmits(gd, player1Id, card.getId(), adventure, true)).isTrue();
            assertThat(svc.exilePlayPermissionAdmits(gd, player2Id, card.getId(), adventure, true)).isFalse();
        }

        @Test
        @DisplayName("A permission's spell filter admits a split card when it admits either half alone")
        void spellFilterAdmitsASplitCardByEitherHalf() {
            Card split = splitCard();
            gd.addToExile(player1Id, split);
            CardPredicate sorcery = new CardTypePredicate(CardType.SORCERY);
            gd.grantExilePlayPermission(split.getId(),
                    new ExilePlayPermissionEffect(player1Id).withSpellFilter(sorcery), null, player1Id,
                    Duration.PERMANENT);
            when(predicateEvaluationService.matchesCardPredicate(any(Card.class), eq(sorcery), eq(null), eq(gd),
                    eq(player1Id))).thenAnswer(call -> ((Card) call.getArgument(0)).hasType(CardType.SORCERY));

            assertThat(svc.exilePlayPermissionAdmitsSomeSpell(gd, player1Id, split.getId(), split)).isTrue();
        }

        @Test
        @DisplayName("A permission's spell filter refuses a split card when it admits neither half alone")
        void spellFilterRefusesASplitCardWhenNoHalfFits() {
            Card split = splitCard();
            gd.addToExile(player1Id, split);
            CardPredicate named = new CardNamedPredicate("Instant Half // Sorcery Half");
            gd.grantExilePlayPermission(split.getId(),
                    new ExilePlayPermissionEffect(player1Id).withSpellFilter(named), null, player1Id,
                    Duration.PERMANENT);
            when(predicateEvaluationService.matchesCardPredicate(any(Card.class), eq(named), eq(null), eq(gd),
                    eq(player1Id))).thenAnswer(call -> ((Card) call.getArgument(0)).getName()
                    .equals("Instant Half // Sorcery Half"));

            assertThat(svc.exilePlayPermissionAdmitsSomeSpell(gd, player1Id, split.getId(), split)).isFalse();
        }

        @Test
        @DisplayName("An exiled card whose mana of any type may be spent, whichever permission casts it, is listed so")
        void perCardAnyManaGrantIsListed() {
            Card granted = new Card();
            granted.setType(CardType.SORCERY);
            Card plain = new Card();
            plain.setType(CardType.SORCERY);
            gd.addToExile(player1Id, granted);
            gd.addToExile(player1Id, plain);
            gd.grantExileAnyManaType(granted.getId(), player1Id, Duration.PERMANENT);

            assertThat(svc.anyManaSpending(gd, player1Id, granted.getId(), granted)).isEqualTo(AnyManaSpending.ANY_TYPE);
            assertThat(svc.anyManaSpending(gd, player1Id, plain.getId(), plain)).isEqualTo(AnyManaSpending.NONE);
        }

        /** A split card whose halves are an instant and a sorcery, combined as it is in exile (CR 709.4). */
        private Card splitCard() {
            Card split = new Card();
            split.setName("Instant Half // Sorcery Half");
            split.setType(CardType.INSTANT);
            split.setAdditionalTypes(Set.of(CardType.SORCERY));
            split.setSplitHalves(List.of(half("Instant Half", CardType.INSTANT),
                    half("Sorcery Half", CardType.SORCERY)));
            return split;
        }

        private static OracleData half(String name, CardType type) {
            return new OracleData(name, type, Set.of(), "{1}", null, List.of(), List.of(), Set.of(), List.of(), null,
                    null, null, Set.of(), null, null, null);
        }
    }

    @Nested
    @DisplayName("A card's other castable face")
    class OtherFaceSpellCharacteristics {

        private Card modalDoubleFaced(CardType backFaceType) {
            Card back = new Card();
            back.setName("Back");
            back.setType(backFaceType);
            Card front = new Card();
            front.setName("Front");
            front.setType(CardType.CREATURE);
            front.setBackFaceCard(back);
            front.setModalDoubleFaced(true);
            return front;
        }

        @Test
        @DisplayName("A modal double-faced card's nonland back face is its other face, under the card's identity")
        void modalNonlandBackFaceIsTheOtherFace() {
            Card card = modalDoubleFaced(CardType.ARTIFACT);

            Card face = CastingPermissionService.otherFaceSpellCharacteristics(card);

            assertThat(face.getName()).isEqualTo("Back");
            assertThat(face.getId()).isEqualTo(card.getId());
            assertThat(CastingPermissionService.modalBackFaceSpellCharacteristics(card).getName()).isEqualTo("Back");
        }

        @Test
        @DisplayName("A modal double-faced card's land back face, a transforming back face and a plain card have none")
        void landBackFaceTransformingBackFaceAndPlainCardHaveNone() {
            Card transforming = modalDoubleFaced(CardType.CREATURE);
            transforming.setModalDoubleFaced(false);
            Card plain = new Card();
            plain.setType(CardType.CREATURE);

            assertThat(CastingPermissionService.otherFaceSpellCharacteristics(modalDoubleFaced(CardType.LAND)))
                    .isNull();
            assertThat(CastingPermissionService.otherFaceSpellCharacteristics(transforming)).isNull();
            assertThat(CastingPermissionService.otherFaceSpellCharacteristics(plain)).isNull();
        }

        @Test
        @DisplayName("An adventurer card's Adventure is its other face")
        void adventureIsTheOtherFace() {
            Card adventure = new Card();
            adventure.setName("Adventure");
            adventure.setType(CardType.INSTANT);
            Card card = new Card();
            card.setType(CardType.CREATURE);
            card.setBackFaceCard(adventure);
            card.addCastingOption(new AdventureCast("{R}"));

            assertThat(CastingPermissionService.otherFaceSpellCharacteristics(card).getName()).isEqualTo("Adventure");
            assertThat(CastingPermissionService.modalBackFaceSpellCharacteristics(card)).isNull();
        }

        @Test
        @DisplayName("Only a modal double-faced card's land back face is played as a land, under the card's identity")
        void onlyModalLandBackFaceIsPlayedAsALand() {
            Card card = modalDoubleFaced(CardType.LAND);
            Card transforming = modalDoubleFaced(CardType.LAND);
            transforming.setModalDoubleFaced(false);

            Card land = CastingPermissionService.modalBackLandCharacteristics(card);

            assertThat(land.getName()).isEqualTo("Back");
            assertThat(land.getId()).isEqualTo(card.getId());
            assertThat(CastingPermissionService.modalBackLandCharacteristics(modalDoubleFaced(CardType.ARTIFACT)))
                    .isNull();
            assertThat(CastingPermissionService.modalBackLandCharacteristics(transforming)).isNull();
        }
    }

    @Nested
    @DisplayName("Library-top permissions over other players' libraries")
    class LibraryTopOwners {

        private Card topOf(UUID libraryOwnerId, CardType type) {
            Card card = new Card();
            card.setType(type);
            gd.playerDecks.put(libraryOwnerId, new ArrayList<>(List.of(card)));
            return card;
        }

        private void floatOnPlayer1(com.github.laxika.magicalvibes.model.effect.CardEffect permission) {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1Id, permission, player1Id,
                    Duration.UNTIL_END_OF_TURN));
        }

        @Test
        @DisplayName("A permission over your own library doesn't reach the top card of another player's library")
        void ownLibraryPermissionDoesNotReachAnotherLibrary() {
            Card source = new Card();
            source.addStaticEffect(AllowCastFromTopOfLibraryEffect.anySpell());
            gd.playerBattlefields.get(player1Id).add(new Permanent(source));
            Card own = topOf(player1Id, CardType.INSTANT);
            Card theirs = topOf(player2Id, CardType.INSTANT);

            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, own)).isTrue();
            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, theirs)).isFalse();
            assertThat(svc.findLibraryTopOwners(gd, player1Id)).containsExactly(player1Id);
        }

        @Test
        @DisplayName("A permission over one player's library opens only that library, lands and spells alike")
        void namedLibraryOnly() {
            floatOnPlayer1(AllowCastFromTopOfLibraryEffect.anySpell().fromLibrariesOf(Subjects.player(player2Id)));
            floatOnPlayer1(new PlayLandsFromTopOfLibraryEffect().fromLibrariesOf(Subjects.player(player2Id)));
            Card own = topOf(player1Id, CardType.INSTANT);
            Card theirLand = topOf(player2Id, CardType.LAND);
            when(predicateEvaluationService.matchesCardPredicate(theirLand, null, null, gd, player1Id))
                    .thenReturn(true);

            assertThat(svc.hasLibraryTopLandPlayPermission(gd, player1Id, theirLand)).isTrue();
            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, own)).isFalse();
            assertThat(svc.canPlayLandsFromTopOfLibrary(gd, player1Id)).isFalse();
            assertThat(svc.mayPlayFromLibraryOf(gd, player1Id, player2Id)).isTrue();
            assertThat(svc.mayPlayFromLibraryOf(gd, player1Id, player1Id)).isFalse();
            assertThat(svc.findLibraryTopOwners(gd, player1Id)).containsExactly(player2Id, player1Id);

            Card theirSpell = topOf(player2Id, CardType.SORCERY);

            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, theirSpell)).isTrue();
            assertThat(svc.canCastFromTopOfLibrary(gd, player2Id, theirSpell)).isFalse();
        }

        @Test
        @DisplayName("A face-up plane's permission over every library is the planar controller's alone")
        void planePermissionIsThePlanarControllers() {
            Card planeCard = new Card();
            planeCard.addStaticEffect(AllowCastFromTopOfLibraryEffect.anySpell().fromLibrariesOf(Subjects.eachPlayer()));
            planeCard.addStaticEffect(new PlayLandsFromTopOfLibraryEffect().fromLibrariesOf(Subjects.eachPlayer()));
            gd.planechase = new PlanechaseState();
            gd.planechase.controllerId = player1Id;
            gd.planechase.faceUp.add(new PlanarObject(planeCard, gd.nextTimestamp()));
            Card own = topOf(player1Id, CardType.CREATURE);
            Card theirs = topOf(player2Id, CardType.CREATURE);

            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, own)).isTrue();
            assertThat(svc.canCastFromTopOfLibrary(gd, player1Id, theirs)).isTrue();
            assertThat(svc.canPlayLandsFromTopOfLibrary(gd, player1Id)).isTrue();
            assertThat(svc.findLibraryTopOwners(gd, player1Id)).containsExactly(player1Id, player2Id);
            assertThat(svc.canCastFromTopOfLibrary(gd, player2Id, own)).isFalse();
            assertThat(svc.canCastFromTopOfLibrary(gd, player2Id, theirs)).isFalse();
            assertThat(svc.findLibraryTopOwners(gd, player2Id)).containsExactly(player2Id);
        }

        @Test
        @DisplayName("Mana as though any color is spent only on a spell the permission lets the player cast")
        void anyColorSpendingOnlyThisWay() {
            floatOnPlayer1(AllowCastFromTopOfLibraryEffect.anySpell().fromLibrariesOf(Subjects.player(player2Id))
                    .withManaAsThoughAnyColor());
            Card source = new Card();
            source.addStaticEffect(AllowCastFromTopOfLibraryEffect.anySpell());
            gd.playerBattlefields.get(player1Id).add(new Permanent(source));
            Card own = topOf(player1Id, CardType.CREATURE);
            Card theirs = topOf(player2Id, CardType.CREATURE);
            Card inHand = new Card();
            inHand.setType(CardType.CREATURE);

            assertThat(svc.spendsManaAsThoughAnyColorFromLibraryTop(gd, player1Id, theirs)).isTrue();
            assertThat(svc.spendsManaAsThoughAnyColorFromLibraryTop(gd, player1Id, own)).isFalse();
            assertThat(svc.spendsManaAsThoughAnyColorFromLibraryTop(gd, player1Id, inHand)).isFalse();
            assertThat(svc.spendsManaAsThoughAnyColorFromLibraryTop(gd, player2Id, theirs)).isFalse();
        }
    }
}
