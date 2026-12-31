package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.effect.BecomeCreatureOutsideBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.TriggeredAbilitiesCantCauseSacrificeOrExileCreatureTokensEffect;
import com.github.laxika.magicalvibes.model.effect.OwnEffectsCantAffectSourceEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardCardsCantBeTargetedEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.PlayersCantGainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CantGetCountersEffect;
import com.github.laxika.magicalvibes.model.PlayerCounterType;
import com.github.laxika.magicalvibes.model.effect.DoubleDamageFromCreaturesEffect;
import com.github.laxika.magicalvibes.service.effect.replacement.damage.DamageModifiers;
import com.github.laxika.magicalvibes.testutil.DamageEffects;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;

import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.GrantedAlternateCast;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.BestowCast;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSpecificPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.effect.CantBeEnchantedByOtherAurasEffect;
import com.github.laxika.magicalvibes.model.effect.CantBecomeSuspectedEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeSacrificedEffect;
import com.github.laxika.magicalvibes.model.effect.AttachedPermanentRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeChosenEffect;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterCause;
import com.github.laxika.magicalvibes.model.effect.AlternativeCostForSpellsEffect;
import com.github.laxika.magicalvibes.model.filter.CardSharesColorWithSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaValueParity;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilitiesOfChosenNameCantBeActivatedEffect;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilitiesOfMatchingPermanentsCantBeActivatedEffect;
import com.github.laxika.magicalvibes.model.effect.MatchingPermanentsCantActivateTapAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.CantHaveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.AssignCombatDamageWithToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.AddOnePlusOneCountersEffect;
import com.github.laxika.magicalvibes.model.effect.DoublePlusOnePlusOneCountersEffect;
import com.github.laxika.magicalvibes.model.effect.DoublePlusOnePlusOneCountersOnAllCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.MultiplyDamageFromSourcesEffect;
import com.github.laxika.magicalvibes.model.effect.CountersCantBePlacedEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerCantGetPoisonCountersEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.effect.DamageSourcesOfColorsAreColorlessEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.effect.AdditionalControllerDamageEffect;
import com.github.laxika.magicalvibes.model.effect.AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.DoubleControllerDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleControllerDamageToOpponentsAndTheirPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.EnchantedCreatureCantAttackOrBlockEffect;
import com.github.laxika.magicalvibes.model.effect.EnchantedPermanentConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.EnchantedPermanentBecomesTypeEffect;
import com.github.laxika.magicalvibes.model.effect.NonbasicLandsBecomeTypeEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerRestriction;
import com.github.laxika.magicalvibes.model.effect.PlayersCantCastSpellsFromZonesEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentsCantCastOrActivateDuringYourTurnEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleDamageToOpponentsAndTheirPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ManaReflectionEffect;
import com.github.laxika.magicalvibes.model.effect.ReplaceDamageAboveThresholdEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.SpendManaAsAnyColorEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.LosesAllAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.AnimateNoncreatureArtifactsEffect;
import com.github.laxika.magicalvibes.model.effect.CantLoseGameEffect;
import com.github.laxika.magicalvibes.model.effect.CantWinGameEffect;
import com.github.laxika.magicalvibes.model.effect.ControllerSpellsCantBeCounteredEffect;
import com.github.laxika.magicalvibes.model.effect.PlayersCantLoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.DamageCantBePreventedEffect;
import com.github.laxika.magicalvibes.model.filter.CardPowerAtLeastPredicate;
import com.github.laxika.magicalvibes.model.effect.GrantControllerKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.LifeTotalCantChangeEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerHasProtectionEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromPlayersEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromEverythingEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromManaValueEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromPermanentsMatchingEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessGreaterThanPowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerControlsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate;
import com.github.laxika.magicalvibes.model.filter.CardKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.effect.CantBeCounteredEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DamageDoesNotCauseLifeLossEffect;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.service.cast.CastGrants;
import com.github.laxika.magicalvibes.service.battlefield.TriggerCounts;
import com.github.laxika.magicalvibes.service.battlefield.ProtectionRules;
import com.github.laxika.magicalvibes.service.battlefield.CounterReplacements;
import com.github.laxika.magicalvibes.service.combat.CombatTaxes;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import com.github.laxika.magicalvibes.service.effect.StaticEffectHandlerRegistry;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.DamageLifeFloorEffect;
import com.github.laxika.magicalvibes.model.effect.LifeFloorCondition;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.ReplaceLandManaWithColorEffect;
import com.github.laxika.magicalvibes.service.effect.staticfx.StaticEffectConditionResolver;

@ExtendWith(MockitoExtension.class)
class GameQueryServiceTest {
    @Test
    void faceDownPermanentsHaveZeroManaValueForLowestManaValueComparison() {
        Card printedExpensive = createCreature("Face down", 6, 6, CardColor.GREEN);
        printedExpensive.setManaCost("{6}");
        Permanent faceDown = addPermanent(player1Id, printedExpensive);
        faceDown.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        Card printedCheap = createCreature("Face up", 1, 1, CardColor.GREEN);
        printedCheap.setManaCost("{1}");
        Permanent faceUp = addPermanent(player2Id, printedCheap);

        assertThat(gqs.hasLowestManaValueAmongAllNonlandPermanents(gd, faceDown)).isTrue();
        assertThat(gqs.hasLowestManaValueAmongAllNonlandPermanents(gd, faceUp)).isFalse();
    }

    @Test
    void landCountUsesCurrentPermanentTypes() {
        Permanent creature = addPermanent(player1Id, createCreature("Changed land", 2, 2, CardColor.GREEN));
        GameQueryService query = org.mockito.Mockito.spy(gqs);
        org.mockito.Mockito.doReturn(true).when(query).isLand(gd, creature);

        assertThat(query.controlsMoreLandsThan(gd, player1Id, player2Id)).isTrue();

        org.mockito.Mockito.doReturn(false).when(query).isLand(gd, creature);
        assertThat(query.controlsMoreLandsThan(gd, player1Id, player2Id)).isFalse();
    }

    @Test
    void faceDownCreatureLosesItsPrintedUnblockability() {
        Card card = createCreatureWithStaticEffect("Unblockable", 2, 2, CardColor.BLUE, new CantBeBlockedEffect());
        Permanent creature = new Permanent(card);
        gd.playerBattlefields.get(player1Id).add(creature);
        assertThat(gqs.hasCantBeBlocked(gd, creature)).isTrue();
        creature.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        assertThat(gqs.hasCantBeBlocked(gd, creature)).isFalse();
    }

    @Test
    void permanentAbilityDamageUsesLifelinkIncludingLastKnownSource() {
        Permanent source = addPermanent(player1Id,
                createCreatureWithKeywords("Lifelink creature", 3, 3, CardColor.WHITE, Set.of(Keyword.LIFELINK)));
        StackEntry entry = TestStackDoor.triggered(source.getCard(), player1Id,
                "Damage ability", List.of(), player2Id, source.getId());

        assertThat(gqs.shouldControllerSpellHaveLifelink(gd, entry)).isTrue();

        entry.setSourcePermanentSnapshot(new Permanent(source));
        gd.playerBattlefields.get(player1Id).remove(source);
        assertThat(gqs.shouldControllerSpellHaveLifelink(gd, entry)).isTrue();
    }

    @Test
    @DisplayName("Conditional extra land plays count only while their condition holds, and only for their controller")
    void conditionalExtraLandPlaysRequireTheirConditionAndApplyOnlyToTheirController() {
        var landPlayPermissionService = new com.github.laxika.magicalvibes.service.effect.LandPlayPermissionService();
        ReflectionTestUtils.setField(landPlayPermissionService, "gameQueryService", gqs);
        ReflectionTestUtils.setField(gqs, "landPlayPermissionService", landPlayPermissionService);
        var condition = new com.github.laxika.magicalvibes.model.condition.ControllerTurn();
        Card card = new Card();
        card.addStaticEffect(new ConditionalEffect(condition,
                new com.github.laxika.magicalvibes.model.effect.PlaysAdditionalLandEachTurnEffect(1)));
        gd.playerBattlefields.get(player1Id).add(new Permanent(card));

        when(conditionEvaluationService.isMet(eq(gd), eq(condition), any())).thenReturn(false);
        assertThat(gqs.getMaxLandsThisTurn(gd, player1Id)).isEqualTo(1);
        when(conditionEvaluationService.isMet(eq(gd), eq(condition), any())).thenReturn(true);
        assertThat(gqs.getMaxLandsThisTurn(gd, player1Id)).isEqualTo(2);
        assertThat(gqs.getMaxLandsThisTurn(gd, player2Id)).isEqualTo(1);
        gd.playerBattlefields.get(player1Id).clear();
        assertThat(gqs.getMaxLandsThisTurn(gd, player1Id)).isEqualTo(1);
    }

    @Test
    void urzaLandTypesAreNotCreatureTypes() {
        for (CardSubtype subtype : List.of(CardSubtype.URZAS, CardSubtype.ULAMOGS, CardSubtype.MINE,
                CardSubtype.POWER_PLANT, CardSubtype.TOWER)) {
            assertThat(subtype.isCreatureType()).isFalse();
        }
    }

    @Mock
    private StaticEffectHandlerRegistry staticEffectRegistry;

    @Mock
    private ConditionEvaluationService conditionEvaluationService;

    @InjectMocks
    private GameQueryService gqs;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private CountingLayerSystemService layerSystemService;

    @BeforeEach
    void setUp() {
        PredicateEvaluationService evaluator = new PredicateEvaluationService(gqs);
        ReflectionTestUtils.setField(gqs, "predicateEvaluationService", evaluator);
        layerSystemService = new CountingLayerSystemService();
        ReflectionTestUtils.setField(layerSystemService, "predicateEvaluationService", evaluator);
        ReflectionTestUtils.setField(layerSystemService, "staticEffectRegistry", staticEffectRegistry);
        ReflectionTestUtils.setField(layerSystemService, "gameQueryService", gqs);
        ReflectionTestUtils.setField(gqs, "layerSystemService", layerSystemService);
        StaticAbilitiesInForceWiring.wire(gqs, layerSystemService, conditionEvaluationService);
        SubjectResolutionService subjectResolutionService = new SubjectResolutionService(gqs, evaluator, null);
        ReflectionTestUtils.setField(layerSystemService, "subjectResolutionService", subjectResolutionService);
        ReflectionTestUtils.setField(gqs, "subjectResolutionService", subjectResolutionService);
        ReflectionTestUtils.setField(gqs, "conditionEvaluationService", conditionEvaluationService);
        ReflectionTestUtils.setField(gqs, "staticEffectConditionResolver",
                new StaticEffectConditionResolver(
                        conditionEvaluationService));
        AmountEvaluationService amountEvaluationService = new AmountEvaluationService(evaluator, gqs);
        ReflectionTestUtils.setField(gqs, "amountEvaluationService", amountEvaluationService);
        ReflectionTestUtils.setField(gqs, "castGrants", new CastGrants(gqs, evaluator, amountEvaluationService));
        ReflectionTestUtils.setField(gqs, "permanentFinisher", new PermanentFinisher(gqs, layerSystemService,
                staticEffectRegistry, amountEvaluationService, evaluator, subjectResolutionService));
        ReflectionTestUtils.setField(gqs, "triggerCounts",
                new TriggerCounts(gqs, conditionEvaluationService, evaluator));
        ReflectionTestUtils.setField(gqs, "protectionRules",
                new ProtectionRules(gqs, layerSystemService, evaluator));
        ReflectionTestUtils.setField(gqs, "counterReplacements",
                new CounterReplacements(gqs, evaluator));
        ReflectionTestUtils.setField(gqs, "damageModifiers",
                new DamageModifiers(gqs, null, amountEvaluationService, evaluator));
        ReflectionTestUtils.setField(gqs, "combatTaxes",
                new CombatTaxes(gqs, conditionEvaluationService, amountEvaluationService, evaluator));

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
    }

    @Test
    void matchesCardPredicatesThroughSharedEvaluator() {
        Card creature = new Card();
        creature.setType(CardType.CREATURE);

        assertThat(gqs.matchesCardPredicate(
                creature, new CardTypePredicate(CardType.CREATURE), UUID.randomUUID(), gd)).isTrue();
        assertThat(gqs.matchesCardPredicate(
                creature, new CardTypePredicate(CardType.LAND), UUID.randomUUID(), gd)).isFalse();
    }

    @Test
    void landManaReplacementEndsWhenItsSourceLosesAbilities() {
        Card card = new Card();
        card.addStaticEffect(new ReplaceLandManaWithColorEffect(ManaColor.BLACK));
        Permanent source = new Permanent(card);
        gd.playerBattlefields.get(player1Id).add(source);
        Card landCard = new Card();
        landCard.setType(CardType.LAND);
        Permanent land = new Permanent(landCard);
        gd.playerBattlefields.get(player2Id).add(land);

        assertThat(gqs.fixedLandManaColor(gd, land)).isEqualTo(ManaColor.BLACK);
        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, source);
        assertThat(gqs.fixedLandManaColor(gd, land)).isNull();
    }

    @Test
    void creatureDependentDamageFloorDoesNotRaiseLife() {
        Card card = new Card();
        card.setType(CardType.CREATURE);
        card.addStaticEffect(new DamageLifeFloorEffect(1, LifeFloorCondition.CONTROLS_A_CREATURE));
        gd.playerBattlefields.get(player1Id).add(new Permanent(card));

        assertThat(gqs.damageLifeFloor(gd, player1Id, 1)).isEqualTo(1);
        assertThat(gqs.damageLifeFloor(gd, player1Id, 0)).isZero();
    }

    @Test
    @DisplayName("Player-scoped land mana replacement follows the land's current controller")
    void playerScopedLandManaReplacementFollowsCurrentController() {
        Card firstLandCard = new Card();
        firstLandCard.setType(CardType.LAND);
        Permanent firstPlayersLand = new Permanent(firstLandCard);
        gd.playerBattlefields.get(player1Id).add(firstPlayersLand);

        Card secondLandCard = new Card();
        secondLandCard.setType(CardType.LAND);
        Permanent secondPlayersLand = new Permanent(secondLandCard);
        gd.playerBattlefields.get(player2Id).add(secondPlayersLand);
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1Id,
                new ReplaceLandManaWithColorEffect(ManaColor.BLUE).youControl().whenYouTap()
                        .lasting(Duration.UNTIL_END_OF_TURN), null, Duration.UNTIL_END_OF_TURN));

        assertThat(gqs.fixedLandManaColor(gd, firstPlayersLand)).isEqualTo(ManaColor.BLUE);
        assertThat(gqs.fixedLandManaColor(gd, secondPlayersLand)).isNull();

        gd.playerBattlefields.get(player1Id).remove(firstPlayersLand);
        gd.playerBattlefields.get(player2Id).add(firstPlayersLand);

        assertThat(gqs.fixedLandManaColor(gd, firstPlayersLand)).isNull();
    }

    private static final class CountingLayerSystemService extends LayerSystemService {
        private int beginPassCount;

        @Override
        public Pass beginPass(GameData gameData) {
            beginPassCount++;
            return super.beginPass(gameData);
        }

        private int beginPassCount() {
            return beginPassCount;
        }

        private void resetBeginPassCount() {
            beginPassCount = 0;
        }
    }

    // ===== Helper methods =====

    private static Card createCreature(String name, int power, int toughness, CardColor color) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}");
        card.setColor(color);
        card.setPower(power);
        card.setToughness(toughness);
        return card;
    }

    private static Card createCreatureWithSubtypes(String name, int power, int toughness, CardColor color, List<CardSubtype> subtypes) {
        Card card = createCreature(name, power, toughness, color);
        card.setSubtypes(subtypes);
        return card;
    }

    private static Card createCreatureWithKeywords(String name, int power, int toughness, CardColor color, Set<Keyword> keywords) {
        Card card = createCreature(name, power, toughness, color);
        card.setKeywords(keywords);
        return card;
    }

    private static Card createArtifact(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{1}");
        return card;
    }

    private static Card createArtifactCreature(String name, int power, int toughness, List<CardSubtype> subtypes) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setAdditionalTypes(EnumSet.of(CardType.ARTIFACT));
        card.setManaCost("{1}");
        card.setPower(power);
        card.setToughness(toughness);
        card.setSubtypes(subtypes);
        return card;
    }

    private static Card createLand(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.LAND);
        return card;
    }

    private static Card createEnchantment(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ENCHANTMENT);
        return card;
    }

    private static Card createPlaneswalker(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.PLANESWALKER);
        return card;
    }

    private static Card createAura(String name, CardEffect... staticEffects) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ENCHANTMENT);
        card.setSubtypes(List.of(CardSubtype.AURA));
        for (CardEffect staticEffect : staticEffects) {
            card.addStaticEffect(staticEffect);
        }
        return card;
    }

    private static Card createCreatureWithStaticEffect(String name, int power, int toughness, CardColor color, CardEffect effect) {
        Card card = createCreature(name, power, toughness, color);
        card.addStaticEffect(effect);
        return card;
    }

    private static Card createEnchantmentWithStaticEffect(String name, CardEffect effect) {
        Card card = createEnchantment(name);
        card.addStaticEffect(effect);
        return card;
    }

    private static Card createMirranCrusader() {
        Card card = createCreature("Mirran Crusader", 2, 2, CardColor.WHITE);
        card.setKeywords(EnumSet.of(Keyword.DOUBLE_STRIKE));
        card.addStaticEffect(new ProtectionFromColorsEffect(EnumSet.of(CardColor.BLACK, CardColor.GREEN)));
        return card;
    }

    private static Card createChangelingCreature(String name) {
        Card card = createCreature(name, 2, 2, CardColor.GREEN);
        card.setSubtypes(List.of(CardSubtype.SHAPESHIFTER));
        card.setKeywords(EnumSet.of(Keyword.CHANGELING));
        return card;
    }

    private Permanent addPermanent(UUID playerId, Card card) {
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        gd.playerBattlefields.get(playerId).add(perm);
        return perm;
    }

    /**
     * Creates a "lord" permanent on the given player's battlefield whose static effect
     * is handled by the provided handler. Its carrier is an effect of layers 6 and 7c, so
     * that both the pass and the assembly run the handler; what it does is up to the handler alone.
     */
    private Permanent addLordWithHandler(UUID playerId,
                                         com.github.laxika.magicalvibes.service.effect.StaticEffectHandler handler) {
        CardEffect carrierEffect = new StaticBoostEffect(0, 0, Set.of(Keyword.FLYING), Subjects.otherPermanents());
        Card lordCard = createCreature("Test Lord", 1, 1, null);
        lordCard.addStaticEffect(carrierEffect);
        when(staticEffectRegistry.getHandler(carrierEffect)).thenReturn(handler);
        return addPermanent(playerId, lordCard);
    }

    /** Puts a face-up scheme into the player's command zone whose static effect is handled by the given handler. */
    private Card addSchemeWithHandler(UUID playerId,
                                      com.github.laxika.magicalvibes.service.effect.StaticEffectHandler handler) {
        CardEffect carrierEffect = new StaticBoostEffect(0, 0, Set.of(Keyword.FLYING), Subjects.otherPermanents());
        Card scheme = new Card();
        scheme.setName("Test Scheme");
        scheme.setType(CardType.SCHEME);
        scheme.addStaticEffect(carrierEffect);
        lenient().when(staticEffectRegistry.getHandler(carrierEffect)).thenReturn(handler);
        gd.playerCommandZones.put(playerId, new ArrayList<>(List.of(scheme)));
        return scheme;
    }

    // ===== findPermanentById =====

    @Nested
    @DisplayName("findPermanentById")
    class FindPermanentById {

        @Test
        @DisplayName("finds permanent on player1's battlefield")
        void findOnPlayer1Battlefield() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.findPermanentById(gd, perm.getId())).isSameAs(perm);
        }

        @Test
        @DisplayName("finds permanent on player2's battlefield")
        void findOnPlayer2Battlefield() {
            Permanent perm = addPermanent(player2Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.findPermanentById(gd, perm.getId())).isSameAs(perm);
        }

        @Test
        @DisplayName("returns null for null id")
        void returnsNullForNullId() {
            assertThat(gqs.findPermanentById(gd, null)).isNull();
        }

        @Test
        @DisplayName("returns null when permanent not found")
        void returnsNullWhenNotFound() {
            assertThat(gqs.findPermanentById(gd, UUID.randomUUID())).isNull();
        }
    }

    @Nested
    @DisplayName("findTriggeringPermanentController")
    class FindTriggeringPermanentController {

        private StackEntry triggerEntry() {
            Card card = createCreature("Belltower Sphinx", 2, 5, CardColor.BLUE);
            return TestStackDoor.triggered(card, player1Id, "trigger", List.of());
        }

        @Test
        @DisplayName("is the triggering permanent's current controller while it is on the battlefield")
        void currentControllerOnTheBattlefield() {
            Permanent source = addPermanent(player2Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            StackEntry entry = triggerEntry();
            entry.setTriggeringPermanentId(source.getId());
            entry.setTriggeringPermanentControllerId(player1Id);

            assertThat(gqs.findTriggeringPermanentController(gd, entry)).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("is the controller the entry recorded as it removed the permanent")
        void controllerRecordedAsTheEntryRemovedIt() {
            StackEntry entry = triggerEntry();
            UUID departedId = UUID.randomUUID();
            entry.setTriggeringPermanentId(departedId);
            entry.setTriggeringPermanentControllerId(player1Id);
            entry.rememberRemovedPermanentController(departedId, player2Id);

            assertThat(gqs.findTriggeringPermanentController(gd, entry)).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("is the controller recorded as the ability triggered once the permanent has left")
        void controllerRecordedAsItTriggeredOnceItLeft() {
            StackEntry entry = triggerEntry();
            entry.setTriggeringPermanentId(UUID.randomUUID());
            entry.setTriggeringPermanentControllerId(player2Id);

            assertThat(gqs.findTriggeringPermanentController(gd, entry)).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("is the recorded controller of a source that was never a permanent")
        void recordedControllerWithoutATriggeringPermanent() {
            StackEntry entry = triggerEntry();
            entry.setTriggeringPermanentControllerId(player2Id);

            assertThat(gqs.findTriggeringPermanentController(gd, entry)).isEqualTo(player2Id);
        }
    }

    @Nested
    @DisplayName("findTriggeringPermanentOwner")
    class FindTriggeringPermanentOwner {

        private StackEntry triggerEntry() {
            Card card = createCreature("Belltower Sphinx", 2, 5, CardColor.BLUE);
            return TestStackDoor.triggered(card, player1Id, "trigger", List.of());
        }

        @Test
        @DisplayName("is the owner of the triggering permanent's card, not its controller, while it is on the battlefield")
        void ownerOfThePermanentOnTheBattlefield() {
            Card bears = createCreature("Grizzly Bears", 2, 2, CardColor.GREEN);
            bears.setOwnerId(player2Id);
            Permanent permanent = addPermanent(player1Id, bears);
            StackEntry entry = triggerEntry();
            entry.setTriggeringPermanentId(permanent.getId());

            assertThat(gqs.findTriggeringPermanentOwner(gd, entry)).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("is the owner of the card the entry recorded once the permanent has left")
        void ownerOfTheLastKnownCardOnceItLeft() {
            Card bears = createCreature("Grizzly Bears", 2, 2, CardColor.GREEN);
            bears.setOwnerId(player2Id);
            StackEntry entry = triggerEntry();
            UUID departedId = UUID.randomUUID();
            entry.setTriggeringPermanentId(departedId);
            entry.rememberLastKnownPermanentCard(departedId, bears);

            assertThat(gqs.findTriggeringPermanentOwner(gd, entry)).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("is null when the entry records no triggering permanent")
        void nullWithoutATriggeringPermanent() {
            assertThat(gqs.findTriggeringPermanentOwner(gd, triggerEntry())).isNull();
        }
    }

    // ===== findPermanentController =====

    @Nested
    @DisplayName("findPermanentController")
    class FindPermanentController {

        @Test
        @DisplayName("returns player1 for permanent on player1's battlefield")
        void returnsPlayer1() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.findPermanentController(gd, perm.getId())).isEqualTo(player1Id);
        }

        @Test
        @DisplayName("returns player2 for permanent on player2's battlefield")
        void returnsPlayer2() {
            Permanent perm = addPermanent(player2Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.findPermanentController(gd, perm.getId())).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("returns null for null id")
        void returnsNullForNullId() {
            assertThat(gqs.findPermanentController(gd, null)).isNull();
        }

        @Test
        @DisplayName("returns null when permanent not found")
        void returnsNullWhenNotFound() {
            assertThat(gqs.findPermanentController(gd, UUID.randomUUID())).isNull();
        }

        @Test
        @DisplayName("inside a query scope, follows a permanent that moved to another battlefield after the index was built")
        void scopedLookupFollowsMovedPermanent() {
            Permanent bears = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            Permanent other = addPermanent(player2Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            UUID controllerAfterMove = gqs.withQueryScope(gd, () -> {
                // Enough questions for the pass to answer from its index rather than by searching.
                for (int i = 0; i < 32; i++) {
                    assertThat(gqs.findPermanentController(gd, bears.getId())).isEqualTo(player1Id);
                    assertThat(gqs.findPermanentController(gd, other.getId())).isEqualTo(player2Id);
                }
                gd.playerBattlefields.get(player1Id).remove(bears);
                gd.playerBattlefields.get(player2Id).add(0, bears);
                return gqs.findPermanentController(gd, bears.getId());
            });

            assertThat(controllerAfterMove).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("inside a query scope, finds a permanent that entered after the index was built")
        void scopedLookupFindsEnteredPermanent() {
            Permanent first = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            UUID enteredController = gqs.withQueryScope(gd, () -> {
                // Enough questions for the pass to answer from its index rather than by searching.
                for (int i = 0; i < 32; i++) {
                    gqs.findPermanentController(gd, first.getId());
                }
                Permanent entered = addPermanent(player2Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
                return gqs.findPermanentController(gd, entered.getId());
            });

            assertThat(enteredController).isEqualTo(player2Id);
        }
    }

    @Nested
    @DisplayName("staticAbilitiesInForce")
    class StaticAbilitiesInForceLists {

        @Test
        @DisplayName("lists each matching effect with the permanent that has it and its controller, in turn order")
        void listsMatchingEffectsWithSourceAndController() {
            Permanent first = addPermanent(player1Id, createEnchantmentWithStaticEffect(
                    "Solemnity", new PlayerCantGetPoisonCountersEffect()));
            addPermanent(player1Id, createEnchantmentWithStaticEffect(
                    "Platinum Emperion", new DamageDoesNotCauseLifeLossEffect()));
            Permanent second = addPermanent(player2Id, createEnchantmentWithStaticEffect(
                    "Solemnity", new PlayerCantGetPoisonCountersEffect()));

            assertThat(gqs.staticAbilitiesInForce().all(gd, PlayerCantGetPoisonCountersEffect.class))
                    .extracting(StaticAbilitiesInForce.InForce::permanent, StaticAbilitiesInForce.InForce::controllerId)
                    .containsExactly(tuple(first, player1Id), tuple(second, player2Id));
            assertThat(gqs.staticAbilitiesInForce().controlledBy(gd, player2Id, PlayerCantGetPoisonCountersEffect.class))
                    .extracting(StaticAbilitiesInForce.InForce::permanent)
                    .containsExactly(second);
        }

        @Test
        @DisplayName("leaves out a conditional effect whose condition doesn't hold")
        void leavesOutUnmetConditionalEffect() {
            ControllerTurn condition = new ControllerTurn();
            addPermanent(player1Id, createEnchantmentWithStaticEffect(
                    "Conditional Ward", new ConditionalEffect(condition, new PlayerCantGetPoisonCountersEffect())));
            when(conditionEvaluationService.isMet(eq(gd), eq(condition), any())).thenReturn(false);

            assertThat(gqs.staticAbilitiesInForce().all(gd, PlayerCantGetPoisonCountersEffect.class)).isEmpty();
        }

        @Test
        @DisplayName("inside a query scope, a permanent's static abilities are judged once")
        void scopedScansJudgeEachPermanentOnce() {
            ControllerTurn condition = new ControllerTurn();
            addPermanent(player1Id, createEnchantmentWithStaticEffect(
                    "Conditional Ward", new ConditionalEffect(condition, new PlayerCantGetPoisonCountersEffect())));
            lenient().when(conditionEvaluationService.isMet(eq(gd), eq(condition), any())).thenReturn(true);

            gqs.withQueryScope(gd, () -> {
                assertThat(gqs.staticAbilitiesInForce().all(gd, PlayerCantGetPoisonCountersEffect.class)).hasSize(1);
                clearInvocations(conditionEvaluationService);
                assertThat(gqs.staticAbilitiesInForce().all(gd, PlayerCantGetPoisonCountersEffect.class)).hasSize(1);
                verify(conditionEvaluationService, never()).isMet(eq(gd), eq(condition), any());
                return null;
            });
        }

        @Test
        @DisplayName("outside a query scope, each scan judges the static abilities again")
        void unscopedScansJudgeAgain() {
            ControllerTurn condition = new ControllerTurn();
            addPermanent(player1Id, createEnchantmentWithStaticEffect(
                    "Conditional Ward", new ConditionalEffect(condition, new PlayerCantGetPoisonCountersEffect())));
            when(conditionEvaluationService.isMet(eq(gd), eq(condition), any())).thenReturn(true);

            assertThat(gqs.staticAbilitiesInForce().all(gd, PlayerCantGetPoisonCountersEffect.class)).hasSize(1);
            when(conditionEvaluationService.isMet(eq(gd), eq(condition), any())).thenReturn(false);
            assertThat(gqs.staticAbilitiesInForce().all(gd, PlayerCantGetPoisonCountersEffect.class)).isEmpty();
        }
    }

    @Nested
    @DisplayName("defendingPlayerOfAttackTarget")
    class DefendingPlayerOfAttackTarget {

        @Test
        @DisplayName("is the attacked player")
        void attackedPlayer() {
            assertThat(gqs.defendingPlayerOfAttackTarget(gd, player2Id)).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("is an attacked battle's protector rather than its controller")
        void attackedBattleProtector() {
            Card siege = new Card();
            siege.setName("Invasion of Zendikar");
            siege.setType(CardType.BATTLE);
            Permanent battle = addPermanent(player1Id, siege);
            battle.setProtectorPlayerId(player2Id);

            assertThat(gqs.defendingPlayerOfAttackTarget(gd, battle.getId())).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("is an attacked planeswalker's controller")
        void attackedPlaneswalkerController() {
            Card walker = new Card();
            walker.setName("Ajani Goldmane");
            walker.setType(CardType.PLANESWALKER);
            Permanent planeswalker = addPermanent(player2Id, walker);

            assertThat(gqs.defendingPlayerOfAttackTarget(gd, planeswalker.getId())).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("is null without an attack target")
        void noAttackTarget() {
            assertThat(gqs.defendingPlayerOfAttackTarget(gd, null)).isNull();
        }
    }

    @Nested
    @DisplayName("defendingPlayerOf an attack ability")
    class DefendingPlayerOfAbility {

        private StackEntry abilityAttacking(UUID attackedId) {
            StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, new Card(), player1Id, "ability",
                    List.of());
            entry.setAttackedTargetId(attackedId);
            return entry;
        }

        @Test
        @DisplayName("is the one recorded as it triggered, though the attacked planeswalker changed control since")
        void recordedAsItTriggered() {
            Card walker = new Card();
            walker.setType(CardType.PLANESWALKER);
            StackEntry entry = abilityAttacking(addPermanent(player1Id, walker).getId());
            entry.setDefendingPlayerId(player2Id);

            assertThat(gqs.defendingPlayerOf(gd, entry)).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("is the one its attack target names when none was recorded")
        void namedByTheAttackTarget() {
            assertThat(gqs.defendingPlayerOf(gd, abilityAttacking(player2Id))).isEqualTo(player2Id);
        }
    }

    // ===== findCardInGraveyardById =====

    @Nested
    @DisplayName("findCardInGraveyardById")
    class FindCardInGraveyardById {

        @Test
        @DisplayName("finds card in player1's graveyard")
        void findInPlayer1Graveyard() {
            Card card = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));
            gd.playerGraveyards.get(player1Id).add(card);

            assertThat(gqs.findCardInGraveyardById(gd, card.getId())).isSameAs(card);
        }

        @Test
        @DisplayName("finds card in player2's graveyard")
        void findInPlayer2Graveyard() {
            Card card = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));
            gd.playerGraveyards.get(player2Id).add(card);

            assertThat(gqs.findCardInGraveyardById(gd, card.getId())).isSameAs(card);
        }

        @Test
        @DisplayName("returns null for null id")
        void returnsNullForNullId() {
            assertThat(gqs.findCardInGraveyardById(gd, null)).isNull();
        }

        @Test
        @DisplayName("returns null when card not found")
        void returnsNullWhenNotFound() {
            assertThat(gqs.findCardInGraveyardById(gd, UUID.randomUUID())).isNull();
        }
    }

    @Test
    @DisplayName("Every card in a graveyard can be targeted unless cards in graveyards can't be targeted")
    void targetableGraveyardCardsRespectTheRestriction() {
        Card card = createCreature("Bear", 2, 2, CardColor.GREEN);
        gd.playerGraveyards.get(player1Id).add(card);
        assertThat(gqs.targetableGraveyardCards(gd, player1Id, player2Id)).containsExactly(card);

        Card seal = new Card();
        seal.setName("Seal");
        seal.setType(CardType.ENCHANTMENT);
        seal.addStaticEffect(new GraveyardCardsCantBeTargetedEffect());
        gd.playerBattlefields.get(player2Id).add(new Permanent(seal));

        assertThat(gqs.targetableGraveyardCards(gd, player1Id, player1Id)).isEmpty();
    }

    // ===== findGraveyardOwnerById =====

    @Nested
    @DisplayName("findGraveyardOwnerById")
    class FindGraveyardOwnerById {

        @Test
        @DisplayName("returns player1 for card in player1's graveyard")
        void returnsPlayer1() {
            Card card = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));
            gd.playerGraveyards.get(player1Id).add(card);

            assertThat(gqs.findGraveyardOwnerById(gd, card.getId())).isEqualTo(player1Id);
        }

        @Test
        @DisplayName("returns player2 for card in player2's graveyard")
        void returnsPlayer2() {
            Card card = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));
            gd.playerGraveyards.get(player2Id).add(card);

            assertThat(gqs.findGraveyardOwnerById(gd, card.getId())).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("returns null for null id")
        void returnsNullForNullId() {
            assertThat(gqs.findGraveyardOwnerById(gd, null)).isNull();
        }

        @Test
        @DisplayName("returns null when card not found")
        void returnsNullWhenNotFound() {
            assertThat(gqs.findGraveyardOwnerById(gd, UUID.randomUUID())).isNull();
        }
    }

    // ===== getOpponentId =====

    @Nested
    @DisplayName("getOpponentId")
    class GetOpponentId {

        @Test
        @DisplayName("returns player2 when given player1")
        void returnsPlayer2ForPlayer1() {
            assertThat(gqs.getOpponentId(gd, player1Id)).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("returns player1 when given player2")
        void returnsPlayer1ForPlayer2() {
            assertThat(gqs.getOpponentId(gd, player2Id)).isEqualTo(player1Id);
        }
    }

    // ===== getPriorityPlayerId =====

    @Nested
    @DisplayName("getPriorityPlayerId")
    class GetPriorityPlayerId {

        @Test
        @DisplayName("returns active player when neither has passed")
        void returnsActivePlayer() {
            gd.activePlayerId = player1Id;
            gd.priorityPassedBy.clear();

            assertThat(gqs.getPriorityPlayerId(gd)).isEqualTo(player1Id);
        }

        @Test
        @DisplayName("returns non-active player when active has passed")
        void returnsNonActiveWhenActivePassed() {
            gd.activePlayerId = player1Id;
            gd.priorityPassedBy.clear();
            gd.priorityPassedBy.add(player1Id);

            assertThat(gqs.getPriorityPlayerId(gd)).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("returns null when both have passed")
        void returnsNullWhenBothPassed() {
            gd.activePlayerId = player1Id;
            gd.priorityPassedBy.clear();
            gd.priorityPassedBy.add(player1Id);
            gd.priorityPassedBy.add(player2Id);

            assertThat(gqs.getPriorityPlayerId(gd)).isNull();
        }

        @Test
        @DisplayName("returns null when activePlayerId is null")
        void returnsNullWhenNoActivePlayer() {
            gd.activePlayerId = null;

            assertThat(gqs.getPriorityPlayerId(gd)).isNull();
        }

        @Test
        @DisplayName("returns the non-active priority holder when no one has passed")
        void returnsNonActiveHolder() {
            gd.activePlayerId = player1Id;
            gd.priorityPassedBy.clear();
            gd.priorityHolderId = player2Id;

            assertThat(gqs.getPriorityPlayerId(gd)).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("passes from the non-active holder to the active player")
        void returnsActivePlayerWhenNonActiveHolderPassed() {
            gd.activePlayerId = player1Id;
            gd.priorityPassedBy.clear();
            gd.priorityHolderId = player2Id;
            gd.priorityPassedBy.add(player2Id);

            assertThat(gqs.getPriorityPlayerId(gd)).isEqualTo(player1Id);
        }

        @Test
        @DisplayName("resetting priority hands it back to the active player")
        void resetReturnsPriorityToActivePlayer() {
            gd.activePlayerId = player1Id;
            gd.priorityHolderId = player2Id;
            gd.priorityPassedBy.add(player1Id);

            gd.resetPriorityToActivePlayer();

            assertThat(gqs.getPriorityPlayerId(gd)).isEqualTo(player1Id);
        }
    }

    // ===== canPlayerLifeChange =====

    @Nested
    @DisplayName("canPlayerLifeChange")
    class CanPlayerLifeChange {

        @Test
        @DisplayName("returns true by default")
        void returnsTrueByDefault() {
            assertThat(gqs.canPlayerLifeChange(gd, player1Id)).isTrue();
        }

        @Test
        @DisplayName("returns false when PlatinumEmperion is on battlefield")
        void returnsFalseWithPlatinumEmperion() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Platinum Emperion", 8, 8, null, new LifeTotalCantChangeEffect()));

            assertThat(gqs.canPlayerLifeChange(gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("only affects the controller, not the opponent")
        void onlyAffectsController() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Platinum Emperion", 8, 8, null, new LifeTotalCantChangeEffect()));

            assertThat(gqs.canPlayerLifeChange(gd, player2Id)).isTrue();
        }
    }

    // ===== canPlayerLoseGame =====

    @Nested
    @DisplayName("canPlayerLoseGame")
    class CanPlayerLoseGame {

        @Test
        @DisplayName("returns true by default")
        void returnsTrueByDefault() {
            assertThat(gqs.canPlayerLoseGame(gd, player1Id)).isTrue();
        }

        @Test
        @DisplayName("returns false when PlatinumAngel is on battlefield")
        void returnsFalseWithPlatinumAngel() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Platinum Angel", 4, 4, null, new CantLoseGameEffect()));

            assertThat(gqs.canPlayerLoseGame(gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("only affects the controller, not the opponent")
        void onlyAffectsController() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Platinum Angel", 4, 4, null, new CantLoseGameEffect()));

            assertThat(gqs.canPlayerLoseGame(gd, player2Id)).isTrue();
        }

        @Test
        @DisplayName("returns false for an opponent when that opponent controls CantWinGameEffect")
        void returnsFalseForOpponentOfCantWinEffectController() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Abyssal Persecutor", 6, 6, CardColor.BLACK,
                    new CantWinGameEffect()));

            assertThat(gqs.canPlayerLoseGame(gd, player2Id)).isFalse();
            assertThat(gqs.canPlayerLoseGame(gd, player1Id)).isTrue();
        }
    }

    // ===== isCreature =====

    @Nested
    @DisplayName("isCreature")
    class IsCreature {

        @Test
        @DisplayName("returns true for a creature")
        void returnsTrueForCreature() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.isCreature(gd, perm)).isTrue();
        }

        @Test
        @DisplayName("returns false for a non-creature")
        void returnsFalseForNonCreature() {
            Permanent perm = addPermanent(player1Id, createLand("Forest"));

            assertThat(gqs.isCreature(gd, perm)).isFalse();
        }

        @Test
        @DisplayName("returns true for animated permanent")
        void returnsTrueForAnimated() {
            Permanent perm = addPermanent(player1Id, createLand("Forest"));
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                    new GrantCardTypeEffect(CardType.CREATURE, Subjects.target()), perm.getId(),
                    Duration.UNTIL_END_OF_TURN));

            assertThat(gqs.isCreature(gd, perm)).isTrue();
        }

        @Test
        @DisplayName("returns true for artifact with animate artifact effect on battlefield")
        void returnsTrueForArtifactWithAnimateEffect() {
            addPermanent(player1Id, createEnchantmentWithStaticEffect("March of the Machines", new AnimateNoncreatureArtifactsEffect()));
            Permanent artifact = addPermanent(player1Id, createArtifact("Angel's Feather"));

            assertThat(gqs.isCreature(gd, artifact)).isTrue();
        }

        @Test
        @DisplayName("returns true for artifact creature")
        void returnsTrueForArtifactCreature() {
            Permanent perm = addPermanent(player1Id, createArtifactCreature("Myr Sire", 1, 1, List.of(CardSubtype.PHYREXIAN, CardSubtype.MYR)));

            assertThat(gqs.isCreature(gd, perm)).isTrue();
        }
    }

    // ===== isArtifact =====

    @Nested
    @DisplayName("isArtifact")
    class IsArtifact {

        @Test
        @DisplayName("returns true for artifact card type")
        void returnsTrueForArtifact() {
            Permanent perm = addPermanent(player1Id, createArtifact("Angel's Feather"));

            assertThat(gqs.isArtifact(perm)).isTrue();
        }

        @Test
        @DisplayName("returns false for non-artifact")
        void returnsFalseForNonArtifact() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.isArtifact(perm)).isFalse();
        }

        @Test
        @DisplayName("returns true for artifact creature (additional type)")
        void returnsTrueForArtifactCreature() {
            Permanent perm = addPermanent(player1Id, createArtifactCreature("Myr Sire", 1, 1, List.of(CardSubtype.PHYREXIAN, CardSubtype.MYR)));

            assertThat(gqs.isArtifact(perm)).isTrue();
        }

        @Test
        @DisplayName("returns true for permanent with granted artifact type")
        void returnsTrueForGrantedType() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            PermanentGrants.cardType(gd, perm, CardType.ARTIFACT);

            assertThat(gqs.isArtifact(gd, perm)).isTrue();
        }
    }

    // ===== isArtifact (with GameData) =====

    @Nested
    @DisplayName("isArtifact (with GameData)")
    class IsArtifactWithGameData {

        @Test
        @DisplayName("returns true when artifact type granted by static effect from another permanent")
        void returnsTrueWhenArtifactTypeGrantedByStaticEffect() {
            Card lord = createCreatureWithSubtypes("Lord", 2, 2, CardColor.BLUE, List.of());
            lord.addStaticEffect(new GrantCardTypeEffect(CardType.ARTIFACT, Subjects.otherPermanents()));
            addPermanent(player1Id, lord);
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.isArtifact(gd, perm)).isTrue();
        }

        @Test
        @DisplayName("returns false when no artifact type granted by static effect")
        void returnsFalseWithoutStaticGrant() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.isArtifact(gd, perm)).isFalse();
        }
    }

    // ===== isMetalcraftMet =====

    @Nested
    @DisplayName("isMetalcraftMet")
    class IsMetalcraftMet {

        @Test
        @DisplayName("returns false with no artifacts")
        void returnsFalseWithNoArtifacts() {
            assertThat(gqs.isMetalcraftMet(gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("returns false with 2 artifacts")
        void returnsFalseWithTwoArtifacts() {
            addPermanent(player1Id, createArtifact("Artifact A"));
            addPermanent(player1Id, createArtifact("Artifact B"));

            assertThat(gqs.isMetalcraftMet(gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("returns true with exactly 3 artifacts")
        void returnsTrueWithThreeArtifacts() {
            addPermanent(player1Id, createArtifact("Artifact A"));
            addPermanent(player1Id, createArtifact("Artifact B"));
            addPermanent(player1Id, createArtifact("Artifact C"));

            assertThat(gqs.isMetalcraftMet(gd, player1Id)).isTrue();
        }

        @Test
        @DisplayName("returns true with more than 3 artifacts")
        void returnsTrueWithMoreThanThree() {
            addPermanent(player1Id, createArtifact("Artifact A"));
            addPermanent(player1Id, createArtifact("Artifact B"));
            addPermanent(player1Id, createArtifact("Artifact C"));
            addPermanent(player1Id, createArtifact("Artifact D"));

            assertThat(gqs.isMetalcraftMet(gd, player1Id)).isTrue();
        }

        @Test
        @DisplayName("does not count opponent's artifacts")
        void doesNotCountOpponentArtifacts() {
            addPermanent(player2Id, createArtifact("Artifact A"));
            addPermanent(player2Id, createArtifact("Artifact B"));
            addPermanent(player2Id, createArtifact("Artifact C"));

            assertThat(gqs.isMetalcraftMet(gd, player1Id)).isFalse();
        }
    }

    @Nested
    @DisplayName("controlsMoreCreaturesThan")
    class ControlsMoreCreaturesThan {

        @Test
        @DisplayName("returns true only for the player with more creatures")
        void returnsTrueForPlayerWithMoreCreatures() {
            addPermanent(player1Id, createCreature("Creature A", 2, 2, CardColor.GREEN));
            addPermanent(player2Id, createCreature("Creature B", 2, 2, CardColor.GREEN));
            addPermanent(player2Id, createCreature("Creature C", 2, 2, CardColor.GREEN));

            assertThat(gqs.controlsMoreCreaturesThan(gd, player2Id, player1Id)).isTrue();
            assertThat(gqs.controlsMoreCreaturesThan(gd, player1Id, player2Id)).isFalse();
        }

        @Test
        @DisplayName("does not count noncreature permanents or ties")
        void doesNotCountNoncreaturesOrTies() {
            addPermanent(player1Id, createCreature("Creature A", 2, 2, CardColor.GREEN));
            addPermanent(player2Id, createCreature("Creature B", 2, 2, CardColor.GREEN));
            addPermanent(player2Id, createArtifact("Artifact"));

            assertThat(gqs.controlsMoreCreaturesThan(gd, player2Id, player1Id)).isFalse();
        }
    }

    // ===== hasKeyword =====

    @Nested
    @DisplayName("hasKeyword")
    class HasKeyword {

        @Test
        @DisplayName("returns true for innate keyword")
        void returnsTrueForInnateKeyword() {
            Permanent perm = addPermanent(player1Id, createMirranCrusader());

            assertThat(gqs.hasKeyword(gd, perm, Keyword.DOUBLE_STRIKE)).isTrue();
        }

        @Test
        @DisplayName("returns false when keyword not present")
        void returnsFalseWhenAbsent() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.hasKeyword(gd, perm, Keyword.FLYING)).isFalse();
        }

        @Test
        @DisplayName("returns true for granted keyword")
        void returnsTrueForGrantedKeyword() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            PermanentGrants.keywordUntilEndOfTurn(gd, perm, Keyword.FLYING);

            assertThat(gqs.hasKeyword(gd, perm, Keyword.FLYING)).isTrue();
        }

        @Test
        @DisplayName("returns true when keyword granted by static effect from another permanent")
        void returnsTrueForKeywordGrantedByStaticEffect() {
            addLordWithHandler(player1Id, (ctx, eff, acc) -> acc.addKeyword(Keyword.FLYING));
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.hasKeyword(gd, perm, Keyword.FLYING)).isTrue();
        }

        @Test
        @DisplayName("returns true when keyword granted by a face-up scheme in the command zone")
        void returnsTrueForKeywordGrantedByFaceUpScheme() {
            addSchemeWithHandler(player1Id, (ctx, eff, acc) -> acc.addKeyword(Keyword.FLYING));
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.hasKeyword(gd, perm, Keyword.FLYING)).isTrue();
        }

        @Test
        @DisplayName("returns false when the granting scheme is face down in the command zone")
        void returnsFalseForKeywordGrantedByFaceDownScheme() {
            Card scheme = addSchemeWithHandler(player1Id, (ctx, eff, acc) -> acc.addKeyword(Keyword.FLYING));
            gd.faceDownCommandZoneCards.add(scheme.getId());
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.hasKeyword(gd, perm, Keyword.FLYING)).isFalse();
        }

        @Test
        @DisplayName("returns false when innate keyword is removed by static effect")
        void returnsFalseWhenKeywordRemovedByStaticEffect() {
            addLordWithHandler(player1Id, (ctx, eff, acc) -> acc.removeKeyword(Keyword.DOUBLE_STRIKE));
            Permanent perm = addPermanent(player1Id, createMirranCrusader());

            assertThat(gqs.hasKeyword(gd, perm, Keyword.DOUBLE_STRIKE)).isFalse();
        }
    }

    // ===== hasKeyword (pre-computed bonus overload) =====

    @Nested
    @DisplayName("hasKeyword with pre-computed StaticBonus")
    class HasKeywordWithBonus {

        @Test
        @DisplayName("matches the GameData overload for innate keywords (NONE bonus)")
        void matchesForInnateKeyword() {
            Permanent perm = addPermanent(player1Id, createMirranCrusader());
            GameQueryService.StaticBonus bonus = gqs.computeStaticBonus(gd, perm);

            assertThat(gqs.hasKeyword(perm, bonus, Keyword.DOUBLE_STRIKE)).isTrue();
            assertThat(gqs.hasKeyword(perm, bonus, Keyword.FLYING)).isFalse();
        }

        @Test
        @DisplayName("matches the GameData overload for statically granted keywords")
        void matchesForGrantedKeyword() {
            addLordWithHandler(player1Id, (ctx, eff, acc) -> acc.addKeyword(Keyword.FLYING));
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            GameQueryService.StaticBonus bonus = gqs.computeStaticBonus(gd, perm);

            assertThat(gqs.hasKeyword(perm, bonus, Keyword.FLYING)).isTrue();
        }

        @Test
        @DisplayName("matches the GameData overload for removed keywords")
        void matchesForRemovedKeyword() {
            addLordWithHandler(player1Id, (ctx, eff, acc) -> acc.removeKeyword(Keyword.DOUBLE_STRIKE));
            Permanent perm = addPermanent(player1Id, createMirranCrusader());
            GameQueryService.StaticBonus bonus = gqs.computeStaticBonus(gd, perm);

            assertThat(gqs.hasKeyword(perm, bonus, Keyword.DOUBLE_STRIKE)).isFalse();
        }
    }

    @Test
    @DisplayName("A bonus without a set base power and toughness overrides neither")
    void bonusWithoutSetBasePowerAndToughnessOverridesNeither() {
        addLordWithHandler(player1Id, (ctx, eff, acc) -> acc.addKeyword(Keyword.FLYING));
        Permanent perm = addPermanent(player1Id, createCreature("Creature", 2, 2, CardColor.GREEN));

        GameQueryService.StaticBonus bonus = gqs.computeStaticBonus(gd, perm);

        assertThat(bonus.basePTOverridden()).isFalse();
        assertThat(bonus.basePowerOverride()).isZero();
        assertThat(bonus.baseToughnessOverride()).isZero();
    }

    @Test
    @DisplayName("retains granted effects on a noncreature permanent")
    void retainsGrantedEffectsOnNoncreaturePermanent() {
        CardEffect carrierEffect = new StaticBoostEffect(0, 0, Set.of(Keyword.FLYING), Subjects.otherPermanents());
        CardEffect grantedEffect = new CantBeCounteredEffect();
        Card enchantment = new Card();
        enchantment.setName("Test Enchantment");
        enchantment.setType(CardType.ENCHANTMENT);
        enchantment.addStaticEffect(carrierEffect);
        when(staticEffectRegistry.getSelfHandler(carrierEffect))
                .thenReturn((context, effect, accumulator) -> accumulator.addGrantedEffect(grantedEffect));
        Permanent permanent = addPermanent(player1Id, enchantment);

        assertThat(gqs.computeStaticBonus(gd, permanent).grantedEffects())
                .containsExactly(grantedEffect);
    }

    @Test
    @DisplayName("retains self P/T modifiers on a noncreature permanent")
    void retainsSelfPtModifiersOnNoncreaturePermanent() {
        CardEffect boost = BoostEffect.self(-2, -2);
        Card vehicle = createArtifact("Test Vehicle");
        vehicle.setPower(3);
        vehicle.setToughness(3);
        vehicle.addStaticEffect(boost);
        when(staticEffectRegistry.getSelfHandler(boost))
                .thenReturn((context, effect, accumulator) -> {
                    accumulator.addPower(-2);
                    accumulator.addToughness(-2);
                });
        Permanent permanent = addPermanent(player1Id, vehicle);

        GameQueryService.StaticBonus bonus = gqs.computeStaticBonus(gd, permanent);

        assertThat(bonus.power()).isEqualTo(-2);
        assertThat(bonus.toughness()).isEqualTo(-2);
    }

    // ===== withQueryScope =====

    @Nested
    @DisplayName("withQueryScope")
    class WithQueryScope {

        @Test
        @DisplayName("queries inside the scope return the same results as outside")
        void sameResultsInsideScope() {
            addLordWithHandler(player1Id, (ctx, eff, acc) -> {
                acc.addPower(2);
                acc.addKeyword(Keyword.FLYING);
            });
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            int powerOutside = gqs.getEffectivePower(gd, perm);
            boolean flyingOutside = gqs.hasKeyword(gd, perm, Keyword.FLYING);

            int[] powerInside = new int[1];
            boolean[] flyingInside = new boolean[1];
            String result = gqs.withQueryScope(gd, () -> {
                // Repeated queries exercise the pass-level bonus memo
                powerInside[0] = gqs.getEffectivePower(gd, perm);
                flyingInside[0] = gqs.hasKeyword(gd, perm, Keyword.FLYING);
                gqs.getEffectiveToughness(gd, perm);
                return "done";
            });

            assertThat(result).isEqualTo("done");
            assertThat(powerInside[0]).isEqualTo(powerOutside).isEqualTo(4);
            assertThat(flyingInside[0]).isEqualTo(flyingOutside).isTrue();
        }

        @Test
        @DisplayName("one scope replaces one layered pass per query with one pass for the batch")
        void batchesLayeredPasses() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes(
                    "Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            layerSystemService.resetBeginPassCount();
            runLayeredQueryBatch(perm);
            int unscopedPasses = layerSystemService.beginPassCount();

            layerSystemService.resetBeginPassCount();
            gqs.withQueryScope(gd, () -> {
                runLayeredQueryBatch(perm);
                return null;
            });
            int scopedPasses = layerSystemService.beginPassCount();

            assertThat(unscopedPasses).isEqualTo(4);
            assertThat(scopedPasses).isEqualTo(1);
        }

        private void runLayeredQueryBatch(Permanent perm) {
            gqs.getEffectivePower(gd, perm);
            gqs.getEffectiveToughness(gd, perm);
            gqs.hasKeyword(gd, perm, Keyword.FLYING);
            gqs.isCreature(gd, perm);
        }

        @Test
        @DisplayName("nested scopes reuse the active pass")
        void nestedScopesReuseActivePass() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            int power = gqs.withQueryScope(gd,
                    () -> gqs.withQueryScope(gd, () -> gqs.getEffectivePower(gd, perm)));

            assertThat(power).isEqualTo(2);
        }

        @Test
        @DisplayName("queries after the scope see state changes made after it ends")
        void queriesAfterScopeSeeFreshState() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            gqs.withQueryScope(gd, () -> gqs.getEffectivePower(gd, perm));
            PermanentGrants.setPowerBoost(gd, perm, 3);

            assertThat(gqs.getEffectivePower(gd, perm)).isEqualTo(5);
        }
    }

    // ===== cantHaveCounters =====

    @Nested
    @DisplayName("cantHaveCounters")
    class CantHaveCounters {

        @Test
        @DisplayName("returns false by default")
        void returnsFalseByDefault() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.counterReplacements().cantHaveCounters(gd, perm)).isFalse();
        }

        @Test
        @DisplayName("returns true for permanent with CantHaveCountersEffect")
        void returnsTrueWithEffect() {
            Permanent perm = addPermanent(player1Id, createCreatureWithStaticEffect("Melira's Keepers", 2, 2, CardColor.GREEN, new CantHaveCountersEffect()));

            assertThat(gqs.counterReplacements().cantHaveCounters(gd, perm)).isTrue();
        }

        @Test
        @DisplayName("returns true when CantHaveCountersEffect granted by static effect from another permanent")
        void returnsTrueWhenGrantedByStaticEffect() {
            addLordWithHandler(player1Id,
                    (ctx, eff, acc) -> acc.addGrantedEffect(new CantHaveCountersEffect()));
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.counterReplacements().cantHaveCounters(gd, perm)).isTrue();
        }

        @Test
        @DisplayName("Solemnity blocks a creature — the lock is global (any battlefield)")
        void solemnityBlocksCreature() {
            addPermanent(player2Id, createEnchantmentWithStaticEffect("Solemnity", new CountersCantBePlacedEffect()));
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.counterReplacements().cantHaveCounters(gd, perm)).isTrue();
        }

        @Test
        @DisplayName("Solemnity blocks an artifact")
        void solemnityBlocksArtifact() {
            addPermanent(player1Id, createEnchantmentWithStaticEffect("Solemnity", new CountersCantBePlacedEffect()));
            Permanent perm = addPermanent(player1Id, createArtifact("Angel's Feather"));

            assertThat(gqs.counterReplacements().cantHaveCounters(gd, perm)).isTrue();
        }

        @Test
        @DisplayName("Solemnity does not block a planeswalker (loyalty still allowed)")
        void solemnityDoesNotBlockPlaneswalker() {
            addPermanent(player1Id, createEnchantmentWithStaticEffect("Solemnity", new CountersCantBePlacedEffect()));
            Permanent perm = addPermanent(player1Id, createPlaneswalker("Some Planeswalker"));

            assertThat(gqs.counterReplacements().cantHaveCounters(gd, perm)).isFalse();
        }
    }

    @Nested
    @DisplayName("cantBeChosenToSacrifice")
    class CantBeChosenToSacrifice {

        @Test
        @DisplayName("a creature without restrictions can be chosen to sacrifice")
        void plainCreatureCanBeChosen() {
            Permanent perm = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));

            assertThat(gqs.cantBeChosenToSacrifice(gd, perm)).isFalse();
        }

        @Test
        @DisplayName("a permanent that can't be chosen can't be chosen to sacrifice")
        void cantBeChosenPermanentIsExcluded() {
            Permanent perm = addPermanent(player1Id, createCreatureWithStaticEffect(
                    "Glimpse, the Unthinkable", 4, 5, CardColor.BLUE, new CantBeChosenEffect()));

            assertThat(gqs.cantBeChosenToSacrifice(gd, perm)).isTrue();
            assertThat(gqs.cantBeChosenToSacrifice(gd, perm, new PermanentIsCreaturePredicate())).isTrue();
        }

        @Test
        @DisplayName("a sacrifice naming one specific permanent involves no choice")
        void specificPermanentFilterIgnoresCantBeChosen() {
            Permanent perm = addPermanent(player1Id, createCreatureWithStaticEffect(
                    "Glimpse, the Unthinkable", 4, 5, CardColor.BLUE, new CantBeChosenEffect()));

            assertThat(gqs.cantBeChosenToSacrifice(gd, perm,
                    new PermanentIsSpecificPermanentPredicate(perm.getId()))).isFalse();
            assertThat(gqs.cantBeChosenToSacrifice(gd, perm, new PermanentAllOfPredicate(List.of(
                    new PermanentIsCreaturePredicate(), new PermanentIsSourcePermanentPredicate())))).isFalse();
        }

        @Test
        @DisplayName("a face-down permanent has no can't-be-chosen ability")
        void faceDownPermanentCanBeChosen() {
            Permanent perm = addPermanent(player1Id, createCreatureWithStaticEffect(
                    "Glimpse, the Unthinkable", 4, 5, CardColor.BLUE, new CantBeChosenEffect()));
            perm.setFaceDown(2, 2, Set.of(CardType.CREATURE));

            assertThat(gqs.cantBeChosenToSacrifice(gd, perm)).isFalse();
        }

        @Test
        @DisplayName("a permanent protected from its controller's effects is excluded while one resolves or waits")
        void protectedFromOwnResolvingEffect() {
            Permanent perm = addPermanent(player1Id, createEnchantmentWithStaticEffect(
                    "A Good Thing", new OwnEffectsCantAffectSourceEffect()));
            assertThat(gqs.cantBeChosenToSacrifice(gd, perm)).isFalse();

            gd.currentlyResolvingControllerId = player1Id;
            assertThat(gqs.cantBeChosenToSacrifice(gd, perm)).isTrue();
            assertThat(gqs.cantBeChosenToSacrifice(gd, perm,
                    new PermanentIsSpecificPermanentPredicate(perm.getId()))).isTrue();

            gd.currentlyResolvingControllerId = player2Id;
            assertThat(gqs.cantBeChosenToSacrifice(gd, perm)).isFalse();

            gd.currentlyResolvingControllerId = null;
            gd.pendingEffectResolutionEntry = new StackEntry(StackEntryType.INSTANT_SPELL,
                    createCreature("Source", 1, 1, CardColor.WHITE), player1Id, "Source", List.of());
            assertThat(gqs.cantBeChosenToSacrifice(gd, perm)).isTrue();
            assertThat(gd.payWithPermanents(() -> gqs.cantBeChosenToSacrifice(gd, perm))).isFalse();
            assertThat(gd.movingPermanentsAsCost).isFalse();
        }

        @Test
        @DisplayName("a creature token protected from its controller's triggered abilities is excluded while one resolves")
        void tokenProtectedFromOwnTriggeredAbility() {
            addPermanent(player1Id, createCreatureWithStaticEffect("The Master, Multiplied", 4, 3, CardColor.BLACK,
                    new TriggeredAbilitiesCantCauseSacrificeOrExileCreatureTokensEffect()));
            Card tokenCard = createCreature("Harpy", 1, 1, CardColor.BLACK);
            tokenCard.setToken(true);
            Permanent token = addPermanent(player1Id, tokenCard);
            assertThat(gqs.cantBeChosenToSacrifice(gd, token)).isFalse();

            gd.currentlyResolvingTriggeredAbilityControllerId = player1Id;
            assertThat(gqs.cantBeChosenToSacrifice(gd, token)).isTrue();
            assertThat(gd.payWithPermanents(() -> gqs.triggeredAbilityCanMoveCreatureToken(gd, token))).isTrue();

            gd.currentlyResolvingTriggeredAbilityControllerId = player2Id;
            assertThat(gqs.cantBeChosenToSacrifice(gd, token)).isFalse();
        }
    }

    @Nested
    @DisplayName("canChooseToSacrificeForCosts")
    class CanChooseToSacrificeForCosts {

        @Test
        @DisplayName("a creature without restrictions can be chosen to pay a sacrifice cost")
        void plainCreatureCanBeChosen() {
            Permanent perm = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));

            assertThat(gqs.canChooseToSacrificeForCosts(gd, perm)).isTrue();
            assertThat(gqs.canChooseToSacrificeForCosts(gd, perm, new PermanentIsCreaturePredicate())).isTrue();
        }

        @Test
        @DisplayName("a permanent that can't be chosen can't pay a sacrifice cost that involves a choice")
        void cantBeChosenPermanentIsExcluded() {
            Permanent perm = addPermanent(player1Id, createCreatureWithStaticEffect(
                    "Glimpse, the Unthinkable", 4, 5, CardColor.BLUE, new CantBeChosenEffect()));

            assertThat(gqs.canSacrificePermanentForCosts(gd, perm)).isTrue();
            assertThat(gqs.canChooseToSacrificeForCosts(gd, perm)).isFalse();
            assertThat(gqs.canChooseToSacrificeForCosts(gd, perm, new PermanentIsCreaturePredicate())).isFalse();
        }

        @Test
        @DisplayName("a sacrifice cost naming one specific permanent involves no choice")
        void specificPermanentFilterIgnoresCantBeChosen() {
            Permanent perm = addPermanent(player1Id, createCreatureWithStaticEffect(
                    "Glimpse, the Unthinkable", 4, 5, CardColor.BLUE, new CantBeChosenEffect()));

            assertThat(gqs.canChooseToSacrificeForCosts(gd, perm, new PermanentAllOfPredicate(List.of(
                    new PermanentIsCreaturePredicate(), new PermanentIsSourcePermanentPredicate())))).isTrue();
        }
    }

    // ===== canPlayerGetPoisonCounters =====

    @Nested
    @DisplayName("canPlayerGetPoisonCounters")
    class CanPlayerGetPoisonCounters {

        @Test
        @DisplayName("returns true by default")
        void returnsTrueByDefault() {
            assertThat(gqs.counterReplacements().canPlayerGetPoisonCounters(gd, player1Id)).isTrue();
        }

        @Test
        @DisplayName("returns false only for the controller of a PlayerCantGetPoisonCountersEffect permanent")
        void returnsFalseWithCantGetPoisonEffect() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Melira", 2, 2, CardColor.GREEN, new PlayerCantGetPoisonCountersEffect()));

            assertThat(gqs.counterReplacements().canPlayerGetPoisonCounters(gd, player1Id)).isFalse();
            assertThat(gqs.counterReplacements().canPlayerGetPoisonCounters(gd, player2Id)).isTrue();
        }

        @Test
        @DisplayName("Solemnity: no player can get poison counters (global lock)")
        void solemnityBlocksAllPlayers() {
            addPermanent(player1Id, createEnchantmentWithStaticEffect("Solemnity", new CountersCantBePlacedEffect()));

            assertThat(gqs.counterReplacements().canPlayerGetPoisonCounters(gd, player1Id)).isFalse();
            assertThat(gqs.counterReplacements().canPlayerGetPoisonCounters(gd, player2Id)).isFalse();
        }
    }

    // ===== cantHaveMinusOneMinusOneCounters =====

    @Nested
    @DisplayName("cantHaveMinusOneMinusOneCounters")
    class CantHaveMinusOneMinusOneCountersTest {

        @Test
        @DisplayName("returns false by default")
        void returnsFalseByDefault() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.counterReplacements().cantHaveMinusOneMinusOneCounters(gd, perm)).isFalse();
        }

        @Test
        @DisplayName("returns true when granted by static effect from another permanent")
        void returnsTrueWhenGrantedByStaticEffect() {
            addLordWithHandler(player1Id,
                    (ctx, eff, acc) -> acc.addGrantedEffect(
                            CantHaveCountersEffect.ofKind(CounterType.MINUS_ONE_MINUS_ONE)));
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.counterReplacements().cantHaveMinusOneMinusOneCounters(gd, perm)).isTrue();
        }
    }

    @Nested
    @DisplayName("Replacements of +1/+1 counters put on a creature")
    class PlusOnePlusOneCounterReplacementsTest {

        /** How many +1/+1 counters a creature {@code playerId} controls gets when they put {@code count} on it. */
        private int countersPutOnACreatureOf(UUID playerId, int count) {
            Permanent creature = addPermanent(playerId, createCreature("Creature", 2, 2, CardColor.GREEN));
            return gqs.counterReplacements().replaceCounters(gd, creature, CounterType.PLUS_ONE_PLUS_ONE, count, playerId);
        }

        @Test
        @DisplayName("returns count unchanged with no markers")
        void unchangedWithoutMarkers() {
            assertThat(countersPutOnACreatureOf(player1Id, 3)).isEqualTo(3);
        }

        @Test
        @DisplayName("doubles once per marker the controller controls")
        void doublesPerMarker() {
            Card corpsejack = createCreature("Corpsejack Menace", 4, 4, CardColor.GREEN);
            corpsejack.addStaticEffect(new DoublePlusOnePlusOneCountersEffect());
            addPermanent(player1Id, corpsejack);

            assertThat(countersPutOnACreatureOf(player1Id, 1)).isEqualTo(2);
            assertThat(countersPutOnACreatureOf(player1Id, 3)).isEqualTo(6);
        }

        @Test
        @DisplayName("global marker doubles +1/+1 counters on an opponent's creature")
        void globalMarkerDoublesCountersOnOpponentCreature() {
            Card primalVigor = createEnchantment("Primal Vigor");
            primalVigor.addStaticEffect(new DoublePlusOnePlusOneCountersOnAllCreaturesEffect());
            addPermanent(player1Id, primalVigor);
            Permanent bears = addPermanent(player2Id,
                    createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));

            assertThat(gqs.counterReplacements().replaceCounters(gd, bears, CounterType.PLUS_ONE_PLUS_ONE, 1, player2Id)).isEqualTo(2);
        }

        @Test
        @DisplayName("adds one per Hardened Scales marker")
        void addsOnePerMarker() {
            Card scales = createCreature("Hardened Scales", 0, 0, CardColor.GREEN);
            scales.addStaticEffect(new AddOnePlusOneCountersEffect());
            addPermanent(player1Id, scales);

            assertThat(countersPutOnACreatureOf(player1Id, 1)).isEqualTo(2);
            assertThat(countersPutOnACreatureOf(player1Id, 3)).isEqualTo(4);
        }

        @Test
        @DisplayName("includes temporary static replacement effects")
        void includesTemporaryStaticReplacementEffects() {
            Permanent scales = addPermanent(player1Id, createCreature("Hardened Scales", 0, 0, CardColor.GREEN));
            PermanentGrants.abilityUntilEndOfTurn(gd, scales, StaticAbility.of(new AddOnePlusOneCountersEffect()));
            Permanent entering = new Permanent(createCreature("Creature", 2, 2, CardColor.GREEN));

            assertThat(gqs.counterReplacements().replaceCounters(gd, entering, player1Id, CounterType.PLUS_ONE_PLUS_ONE, 1)).isEqualTo(2);
        }

        @Test
        @DisplayName("two markers multiply by four")
        void twoMarkersMultiplyByFour() {
            Card a = createCreature("Corpsejack Menace", 4, 4, CardColor.GREEN);
            a.addStaticEffect(new DoublePlusOnePlusOneCountersEffect());
            addPermanent(player1Id, a);
            Card b = createCreature("Corpsejack Menace", 4, 4, CardColor.GREEN);
            b.addStaticEffect(new DoublePlusOnePlusOneCountersEffect());
            addPermanent(player1Id, b);

            assertThat(countersPutOnACreatureOf(player1Id, 2)).isEqualTo(8);
        }

        @Test
        @DisplayName("a doubling of the counters put on creatures skips a noncreature")
        void skipsNonCreatures() {
            Card corpsejack = createCreature("Corpsejack Menace", 4, 4, CardColor.GREEN);
            corpsejack.addStaticEffect(new DoublePlusOnePlusOneCountersEffect());
            addPermanent(player1Id, corpsejack);
            Permanent artifact = addPermanent(player1Id, createArtifact("Sol Ring"));

            assertThat(gqs.counterReplacements().replaceCounters(gd, artifact, CounterType.PLUS_ONE_PLUS_ONE, 1, player1Id)).isEqualTo(1);
        }

        @Test
        @DisplayName("global replacement doubles +1/+1 counters on an opponent's creature only")
        void globalReplacementTargetsAllCreatures() {
            addPermanent(player1Id, createEnchantmentWithStaticEffect(
                    "Primal Vigor", new DoublePlusOnePlusOneCountersOnAllCreaturesEffect()));
            Permanent creature = addPermanent(player2Id, createCreature("Creature", 2, 2, CardColor.GREEN));
            Permanent artifact = addPermanent(player2Id, createArtifact("Artifact"));

            assertThat(gqs.counterReplacements().replaceCounters(gd, creature, CounterType.PLUS_ONE_PLUS_ONE, 1, player1Id)).isEqualTo(2);
            assertThat(gqs.counterReplacements().replaceCounters(gd, creature, CounterType.CHARGE, 1, player1Id)).isEqualTo(1);
            assertThat(gqs.counterReplacements().replaceCounters(gd, artifact, CounterType.PLUS_ONE_PLUS_ONE, 1, player1Id)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Winding Constrictor counter replacements")
    class WindingConstrictorCounterReplacementsTest {

        @Test
        @DisplayName("adds one counter on artifacts and creatures but not enchantments")
        void addsCounterOnlyOnArtifactsOrCreatures() {
            Card marker = createCreature("Winding Constrictor", 2, 3, CardColor.BLACK);
            marker.addStaticEffect(AddOnePlusOneCountersEffect.plusOne(CounterType.ANY,
                    AddOnePlusOneCountersEffect.youControl(new PermanentAnyOfPredicate(List.of(
                            new PermanentIsArtifactPredicate(), new PermanentIsCreaturePredicate())))));
            addPermanent(player1Id, marker);
            Permanent creature = addPermanent(player1Id, createCreature("Creature", 2, 2, CardColor.GREEN));
            Permanent artifact = addPermanent(player1Id, createArtifact("Artifact"));
            Permanent enchantment = addPermanent(player1Id, createEnchantment("Enchantment"));

            assertThat(gqs.counterReplacements().replaceCounters(gd, creature, CounterType.PLUS_ONE_PLUS_ONE, 1, player1Id)).isEqualTo(2);
            assertThat(gqs.counterReplacements().replaceCounters(gd, artifact, CounterType.CHARGE, 1, player1Id)).isEqualTo(2);
            assertThat(gqs.counterReplacements().replaceCounters(gd, enchantment, CounterType.CHARGE, 1, player1Id)).isEqualTo(1);
        }

        @Test
        @DisplayName("a modular-only replacement adds one counter only to a modular triggered ability's placement")
        void modularOnlyReplacementNeedsAModularPlacement() {
            Card marker = createCreature("Zabaz", 0, 0, CardColor.RED);
            marker.addStaticEffect(new AddOnePlusOneCountersEffect().byModularAbility());
            addPermanent(player1Id, marker);
            Permanent creature = addPermanent(player1Id, createCreature("Creature", 2, 2, CardColor.GREEN));

            assertThat(gqs.counterReplacements().replaceCounters(gd, creature, CounterType.PLUS_ONE_PLUS_ONE, 1, player1Id,
                    CounterCause.MODULAR_ABILITY))
                    .isEqualTo(2);
            assertThat(gqs.counterReplacements().replaceCounters(gd, creature, CounterType.PLUS_ONE_PLUS_ONE, 1, player1Id,
                    CounterCause.EFFECT))
                    .isEqualTo(1);
            assertThat(gqs.counterReplacements().replaceCounters(gd, creature, CounterType.PLUS_ONE_PLUS_ONE, 1, player1Id)).isEqualTo(1);
        }

        @ParameterizedTest(name = "{0}")
        @EnumSource(CounterCause.class)
        @DisplayName("an \"if an effect would put\" replacement ignores costs, combat damage and turn-based actions")
        void effectOnlyReplacementNeedsAnEffect(CounterCause cause) {
            Card marker = createEnchantment("Doubling Season");
            marker.addStaticEffect(AddOnePlusOneCountersEffect.twice(CounterType.ANY,
                    AddOnePlusOneCountersEffect.youControl()).byAnEffect());
            addPermanent(player1Id, marker);
            Permanent creature = addPermanent(player1Id, createCreature("Creature", 2, 2, CardColor.GREEN));
            boolean effect = cause == CounterCause.EFFECT || cause == CounterCause.MODULAR_ABILITY;

            assertThat(gqs.counterReplacements().replaceCounters(gd, creature, CounterType.PLUS_ONE_PLUS_ONE, 1, player1Id, cause))
                    .isEqualTo(effect ? 2 : 1);
        }

        @Test
        @DisplayName("adds one player counter only to the controller's event")
        void addsPoisonCounterForController() {
            Card marker = createCreature("Winding Constrictor", 2, 3, CardColor.BLACK);
            marker.addStaticEffect(AddOnePlusOneCountersEffect.plusOneForYou());
            addPermanent(player1Id, marker);

            assertThat(gqs.counterReplacements().replacePoisonCounters(gd, player1Id, 1, null)).isEqualTo(2);
            assertThat(gqs.counterReplacements().replacePoisonCounters(gd, player2Id, 1, null)).isEqualTo(1);
            assertThat(gqs.counterReplacements().replacePlayerCounters(gd, player1Id, PlayerCounterType.ENERGY, 1, player1Id)).isEqualTo(2);
            assertThat(gqs.counterReplacements().replacePlayerCounters(gd, player2Id, PlayerCounterType.ENERGY, 1, player2Id)).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("Player counters put by a named player")
    class PlayerCountersPutByANamedPlayer {

        @Test
        @DisplayName("An \"if you would put\" replacement applies to every kind only when its controller puts them")
        void ifYouWouldPutAppliesOnlyToItsControllersPlacements() {
            Card marker = createCreature("Vorinclex", 6, 6, CardColor.GREEN);
            marker.addStaticEffect(AddOnePlusOneCountersEffect.twice(CounterType.ANY,
                    AddOnePlusOneCountersEffect.anyPermanent()).alsoOnPlayers().placedByYou());
            addPermanent(player1Id, marker);

            for (PlayerCounterType kind : PlayerCounterType.values()) {
                assertThat(gqs.counterReplacements().replacePlayerCounters(gd, player2Id, kind, 1, player1Id)).as(kind.name()).isEqualTo(2);
                assertThat(gqs.counterReplacements().replacePlayerCounters(gd, player1Id, kind, 1, player2Id)).as(kind.name()).isEqualTo(1);
            }
        }

        @Test
        @DisplayName("Lists the replacements of a player's counters to order, the energy ones only for energy")
        void listsEachReplacementToOrder() {
            Card refinery = createCreature("Aether Refinery", 0, 1, CardColor.BLACK);
            refinery.addStaticEffect(new com.github.laxika.magicalvibes.model.effect.DoubleEnergyCountersEffect());
            addPermanent(player1Id, refinery);
            Card constrictor = createCreature("Winding Constrictor", 2, 3, CardColor.BLACK);
            constrictor.addStaticEffect(AddOnePlusOneCountersEffect.plusOneForYou());
            addPermanent(player1Id, constrictor);

            var energy = gqs.counterReplacements().playerCounterReplacementsFor(gd, player1Id, PlayerCounterType.ENERGY, player1Id);
            assertThat(energy).hasSize(2);
            assertThat(gqs.counterReplacements().counterReplacementOrderMatters(gd, null, 1, energy)).isTrue();
            assertThat(gqs.counterReplacements().applyCounterReplacement(gd, null, 3, energy.getFirst())).isEqualTo(6);
            assertThat(gqs.counterReplacements().playerCounterReplacementsFor(gd, player1Id, PlayerCounterType.POISON, player1Id)).hasSize(1);
            assertThat(gqs.counterReplacements().playerCounterReplacementsFor(gd, player2Id, PlayerCounterType.ENERGY, player2Id)).isEmpty();
        }

        @Test
        @DisplayName("A player who can't get counters gets none of any kind")
        void playerWhoCantGetCountersGetsNone() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Suncleanser", null, player1Id,
                    CantGetCountersEffect.onPlayers(Subjects.targetPlayer(), Duration.PERMANENT), player2Id,
                    Duration.PERMANENT));

            for (PlayerCounterType kind : PlayerCounterType.values()) {
                assertThat(gqs.counterReplacements().replacePlayerCounters(gd, player2Id, kind, 3, player1Id)).as(kind.name()).isZero();
                assertThat(gqs.counterReplacements().replacePlayerCounters(gd, player1Id, kind, 3, player2Id)).as(kind.name()).isEqualTo(3);
            }
        }
    }

    // ===== hasCantBeBlocked =====

    @Nested
    @DisplayName("hasCantBeBlocked")
    class HasCantBeBlocked {

        @Test
        @DisplayName("returns false by default")
        void returnsFalseByDefault() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.hasCantBeBlocked(gd, perm)).isFalse();
        }

        @Test
        @DisplayName("returns true when permanent cantBeBlocked flag is set")
        void returnsTrueWhenFlagSet() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                    new CantBeBlockedEffect(), perm.getId(), Duration.UNTIL_END_OF_TURN));

            assertThat(gqs.hasCantBeBlocked(gd, perm)).isTrue();
        }

        @Test
        @DisplayName("returns true when card has CantBeBlockedEffect")
        void returnsTrueWithStaticEffect() {
            Permanent perm = addPermanent(player1Id, createCreatureWithStaticEffect("Phantom Warrior", 2, 2, CardColor.BLUE, new CantBeBlockedEffect()));

            assertThat(gqs.hasCantBeBlocked(gd, perm)).isTrue();
        }

        @Test
        @DisplayName("returns true when attached equipment has CantBeBlockedEffect")
        void returnsTrueWithAttachedEquipment() {
            Permanent creature = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            Card equipCard = createArtifact("Unblockable Cloak");
            equipCard.addStaticEffect(new CantBeBlockedEffect());
            Permanent equipment = addPermanent(player1Id, equipCard);
            equipment.setAttachedTo(creature.getId());

            assertThat(gqs.hasCantBeBlocked(gd, creature)).isTrue();
        }

        @Test
        @DisplayName("returns true when CantBeBlockedEffect granted by static effect from another permanent")
        void returnsTrueWhenGrantedByStaticEffect() {
            addLordWithHandler(player1Id,
                    (ctx, eff, acc) -> acc.addGrantedEffect(new CantBeBlockedEffect()));
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.hasCantBeBlocked(gd, perm)).isTrue();
        }
    }

    // ===== getEffectivePower / getEffectiveToughness =====

    @Nested
    @DisplayName("getEffectivePower and getEffectiveToughness")
    class EffectivePowerToughness {

        @Test
        @DisplayName("returns base power for vanilla creature")
        void basePower() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.getEffectivePower(gd, perm)).isEqualTo(2);
        }

        @Test
        @DisplayName("returns base toughness for vanilla creature")
        void baseToughness() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.getEffectiveToughness(gd, perm)).isEqualTo(2);
        }

        @Test
        @DisplayName("includes power modifier")
        void includesPowerModifier() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            PermanentGrants.setPowerBoost(gd, perm, 3);

            assertThat(gqs.getEffectivePower(gd, perm)).isEqualTo(5);
        }

        @Test
        @DisplayName("includes toughness modifier")
        void includesToughnessModifier() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            PermanentGrants.setToughnessBoost(gd, perm, 2);

            assertThat(gqs.getEffectiveToughness(gd, perm)).isEqualTo(4);
        }

        @Test
        @DisplayName("includes +1/+1 counters")
        void includesPlusCounters() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            perm.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

            assertThat(gqs.getEffectivePower(gd, perm)).isEqualTo(4);
            assertThat(gqs.getEffectiveToughness(gd, perm)).isEqualTo(4);
        }

        @Test
        @DisplayName("includes -1/-1 counters")
        void includesMinusCounters() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            perm.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 1);

            assertThat(gqs.getEffectivePower(gd, perm)).isEqualTo(1);
            assertThat(gqs.getEffectiveToughness(gd, perm)).isEqualTo(1);
        }

        @Test
        @DisplayName("includes power from static bonus of another permanent")
        void includesStaticBonusPower() {
            addLordWithHandler(player1Id, (ctx, eff, acc) -> acc.addPower(2));
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.getEffectivePower(gd, perm)).isEqualTo(4);
        }

        @Test
        @DisplayName("includes toughness from static bonus of another permanent")
        void includesStaticBonusToughness() {
            addLordWithHandler(player1Id, (ctx, eff, acc) -> acc.addToughness(1));
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.getEffectiveToughness(gd, perm)).isEqualTo(3);
        }
    }

    // ===== getEffectiveCombatDamage =====

    @Nested
    @DisplayName("getEffectiveCombatDamage")
    class GetEffectiveCombatDamage {

        @Test
        @DisplayName("returns power normally")
        void returnsPowerNormally() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.getEffectiveCombatDamage(gd, perm)).isEqualTo(2);
        }

        @Test
        @DisplayName("clamps to 0 when power is negative (CR 510.1a)")
        void clampsNegativePowerToZero() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            perm.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 5);

            assertThat(gqs.getEffectivePower(gd, perm)).isEqualTo(-3);
            assertThat(gqs.getEffectiveCombatDamage(gd, perm)).isEqualTo(0);
        }

        @Test
        @DisplayName("assigns the absolute value of a negative power with a power-as-though-positive effect")
        void assignsAbsolutePowerWithAsThoughPositiveEffect() {
            Permanent perm = addPermanent(player1Id, createCreatureWithStaticEffect("Anomaly", 1, 4, CardColor.BLACK,
                    new com.github.laxika.magicalvibes.model.effect.AssignCombatDamageAsThoughPowerPositiveEffect()));
            perm.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 4);

            assertThat(gqs.getEffectivePower(gd, perm)).isEqualTo(-3);
            assertThat(gqs.getEffectiveCombatDamage(gd, perm)).isEqualTo(3);
            assertThat(gqs.getPowerBasedDamage(gd, perm)).isEqualTo(0);
        }

        @Test
        @DisplayName("honors a toughness-assignment effect granted by a floating static effect")
        void honorsGrantedToughnessAssignmentEffect() {
            Permanent perm = addPermanent(player1Id,
                    createCreature("Wimpy Dinosaur", 1, 5, CardColor.GREEN));
            gd.addFloatingEffect(new FloatingContinuousEffect(
                    UUID.randomUUID(), "Test Grant", null, player1Id,
                    new GrantEffectEffect(new AssignCombatDamageWithToughnessEffect(
                            Subjects.source(), new PermanentToughnessGreaterThanPowerPredicate()),
                            Subjects.target()),
                    perm.getId(), null, null, Duration.UNTIL_END_OF_TURN, 0));

            assertThat(gqs.getEffectiveCombatDamage(gd, perm)).isEqualTo(5);
        }
    }

    // ===== getPowerBasedDamage =====

    @Nested
    @DisplayName("getPowerBasedDamage")
    class GetPowerBasedDamage {

        @Test
        @DisplayName("returns power normally")
        void returnsPowerNormally() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.getPowerBasedDamage(gd, perm)).isEqualTo(2);
        }

        @Test
        @DisplayName("clamps to 0 when power is negative")
        void clampsNegativePowerToZero() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            perm.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 5);

            assertThat(gqs.getEffectivePower(gd, perm)).isEqualTo(-3);
            assertThat(gqs.getPowerBasedDamage(gd, perm)).isEqualTo(0);
        }

        @Test
        @DisplayName("returns 0 for a 0-power creature")
        void returnsZeroForZeroPower() {
            Permanent perm = addPermanent(player1Id, createCreature("Zero Power", 0, 1, CardColor.RED));

            assertThat(gqs.getPowerBasedDamage(gd, perm)).isEqualTo(0);
        }

        @Test
        @DisplayName("ignores Belligerent-Brontodon-style toughness-assign effect (combat-only)")
        void ignoresToughnessAssignEffect() {
            Permanent attacker = addPermanent(player1Id, createCreature("Wimpy Dinosaur", 1, 5, CardColor.GREEN));
            // Belligerent Brontodon-style: other own creatures assign combat damage equal to toughness
            addPermanent(player1Id, createCreatureWithStaticEffect("Belligerent Brontodon", 4, 4, CardColor.GREEN,
                    new com.github.laxika.magicalvibes.model.effect.AssignCombatDamageWithToughnessEffect(Subjects.otherCreaturesYouControl())));

            // Combat damage uses toughness (5), but non-combat power-based damage still uses power (1).
            assertThat(gqs.getEffectiveCombatDamage(gd, attacker)).isEqualTo(5);
            assertThat(gqs.getPowerBasedDamage(gd, attacker)).isEqualTo(1);
        }
    }

    // ===== hasProtectionFrom =====

    @Nested
    @DisplayName("hasProtectionFrom")
    class HasProtectionFrom {

        @Test
        @DisplayName("returns false for null source color")
        void returnsFalseForNullColor() {
            Permanent perm = addPermanent(player1Id, createMirranCrusader());

            assertThat(gqs.protectionRules().hasProtectionFrom(gd, perm, null)).isFalse();
        }

        @Test
        @DisplayName("returns false when no protection from that color")
        void returnsFalseWhenNoProtection() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.protectionRules().hasProtectionFrom(gd, perm, CardColor.BLACK)).isFalse();
        }

        @Test
        @DisplayName("returns true from ProtectionFromColorsEffect")
        void returnsTrueWithProtectionEffect() {
            Permanent perm = addPermanent(player1Id, createMirranCrusader());

            assertThat(gqs.protectionRules().hasProtectionFrom(gd, perm, CardColor.BLACK)).isTrue();
            assertThat(gqs.protectionRules().hasProtectionFrom(gd, perm, CardColor.GREEN)).isTrue();
        }

        @Test
        @DisplayName("returns false for non-protected color")
        void returnsFalseForNonProtectedColor() {
            Permanent perm = addPermanent(player1Id, createMirranCrusader());

            assertThat(gqs.protectionRules().hasProtectionFrom(gd, perm, CardColor.RED)).isFalse();
            assertThat(gqs.protectionRules().hasProtectionFrom(gd, perm, CardColor.WHITE)).isFalse();
            assertThat(gqs.protectionRules().hasProtectionFrom(gd, perm, CardColor.BLUE)).isFalse();
        }

        @Test
        @DisplayName("chosen color alone does not grant protection")
        void chosenColorAloneDoesNotGrantProtection() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            perm.setChosenColor(CardColor.RED);

            assertThat(gqs.protectionRules().hasProtectionFrom(gd, perm, CardColor.RED)).isFalse();
        }

        @Test
        @DisplayName("returns false for chosen color that doesn't match")
        void returnsFalseFromNonMatchingChosenColor() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            perm.setChosenColor(CardColor.RED);

            assertThat(gqs.protectionRules().hasProtectionFrom(gd, perm, CardColor.BLUE)).isFalse();
        }

        @Test
        @DisplayName("returns true when protection color granted by static effect from another permanent")
        void returnsTrueForProtectionGrantedByStaticEffect() {
            addLordWithHandler(player1Id,
                    (ctx, eff, acc) -> acc.addProtectionColors(EnumSet.of(CardColor.RED)));
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.protectionRules().hasProtectionFrom(gd, perm, CardColor.RED)).isTrue();
            assertThat(gqs.protectionRules().hasProtectionFrom(gd, perm, CardColor.BLUE)).isFalse();
        }

        @Test
        @DisplayName("equipment with EQUIPPED_CREATURE scope does not give itself protection")
        void equipmentWithEquippedCreatureScopeDoesNotProtectItself() {
            Card swordCard = createArtifact("Sword of War and Peace");
            swordCard.addStaticEffect(new ProtectionFromColorsEffect(EnumSet.of(CardColor.RED, CardColor.WHITE), Subjects.attachedCreature()));
            Permanent sword = addPermanent(player1Id, swordCard);

            assertThat(gqs.protectionRules().hasProtectionFrom(gd, sword, CardColor.RED)).isFalse();
            assertThat(gqs.protectionRules().hasProtectionFrom(gd, sword, CardColor.WHITE)).isFalse();
        }

        @Test
        @DisplayName("equipment with EQUIPPED_CREATURE scope grants protection to attached creature")
        void equipmentWithEquippedCreatureScopeProtectsAttachedCreature() {
            ProtectionFromColorsEffect protEffect =
                    new ProtectionFromColorsEffect(EnumSet.of(CardColor.RED, CardColor.WHITE), Subjects.attachedCreature());
            Card swordCard = createArtifact("Sword of War and Peace");
            swordCard.addStaticEffect(protEffect);
            // Stub the static handler to mimic real static effect handler behavior
            when(staticEffectRegistry.getHandler(protEffect)).thenReturn((ctx, eff, acc) -> {
                var prot = (ProtectionFromColorsEffect) eff;
                if (ctx.source().isAttached()
                        && ctx.source().getAttachedTo().equals(ctx.target().getId())) {
                    acc.addProtectionColors(prot.colors());
                }
            });
            Permanent sword = addPermanent(player1Id, swordCard);

            Permanent creature = addPermanent(player1Id,
                    createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            sword.setAttachedTo(creature.getId());

            assertThat(gqs.protectionRules().hasProtectionFrom(gd, creature, CardColor.RED)).isTrue();
            assertThat(gqs.protectionRules().hasProtectionFrom(gd, creature, CardColor.WHITE)).isTrue();
            assertThat(gqs.protectionRules().hasProtectionFrom(gd, creature, CardColor.BLUE)).isFalse();
        }
    }

    // ===== hasProtectionFromSourceCardTypes =====

    @Nested
    @DisplayName("hasProtectionFromSourceCardTypes")
    class HasProtectionFromSourceCardTypes {

        @Test
        @DisplayName("returns false when no card type protection")
        void returnsFalseWhenNoProtection() {
            Permanent target = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            Permanent source = addPermanent(player2Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.protectionRules().hasProtectionFromSourceCardTypes(gd, target, source)).isFalse();
        }

        @Test
        @DisplayName("returns true when source has protected card type")
        void returnsTrueWhenSourceMatchesProtection() {
            Permanent target = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            PermanentGrants.protectionFromCardTypeUntilEndOfTurn(gd, target, CardType.ARTIFACT);
            Permanent source = addPermanent(player2Id, createArtifact("Angel's Feather"));

            assertThat(gqs.protectionRules().hasProtectionFromSourceCardTypes(gd, target, source)).isTrue();
        }

        @Test
        @DisplayName("returns false when source does not match protected type")
        void returnsFalseWhenSourceDoesNotMatch() {
            Permanent target = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            PermanentGrants.protectionFromCardTypeUntilEndOfTurn(gd, target, CardType.ENCHANTMENT);
            Permanent source = addPermanent(player2Id, createArtifact("Angel's Feather"));

            assertThat(gqs.protectionRules().hasProtectionFromSourceCardTypes(gd, target, source)).isFalse();
        }

        @Test
        @DisplayName("returns true against any source when the target has protection from everything")
        void returnsTrueFromProtectionFromEverything() {
            Card targetCard = createCreature("Progenitus", 10, 10, CardColor.GREEN);
            targetCard.addStaticEffect(new ProtectionFromEverythingEffect());
            Permanent target = addPermanent(player1Id, targetCard);
            Permanent source = addPermanent(player2Id, createCreature("Red Goblin", 1, 1, CardColor.RED));

            assertThat(gqs.protectionRules().hasProtectionFromSourceCardTypes(gd, target, source)).isTrue();
        }
    }

    // ===== hasProtectionFromSource =====

    @Nested
    @DisplayName("hasProtectionFromSource")
    class HasProtectionFromSource {

        @Test
        @DisplayName("returns false when no protection")
        void returnsFalseWhenNoProtection() {
            Permanent target = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            Permanent source = addPermanent(player2Id,
                    createCreature("Red Goblin", 1, 1, CardColor.RED));

            assertThat(gqs.protectionRules().hasProtectionFromSource(gd, target, source)).isFalse();
        }

        @Test
        @DisplayName("returns true when color protection matches")
        void returnsTrueFromColorProtection() {
            Permanent target = addPermanent(player1Id, createMirranCrusader());
            Permanent source = addPermanent(player2Id,
                    createCreature("Black Knight", 2, 2, CardColor.BLACK));

            assertThat(gqs.protectionRules().hasProtectionFromSource(gd, target, source)).isTrue();
        }

        @Test
        @DisplayName("returns true when card type protection matches")
        void returnsTrueFromCardTypeProtection() {
            Permanent target = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            PermanentGrants.protectionFromCardTypeUntilEndOfTurn(gd, target, CardType.ARTIFACT);
            Permanent source = addPermanent(player2Id, createArtifact("Angel's Feather"));

            assertThat(gqs.protectionRules().hasProtectionFromSource(gd, target, source)).isTrue();
        }

        @Test
        @DisplayName("counts an X announced ahead of the cast in the source's mana value and puts back an earlier one")
        void countsXAnnouncedAheadOfCast() {
            Card targetCard = createCreature("Protected", 1, 1, CardColor.WHITE);
            targetCard.addStaticEffect(new ProtectionFromManaValueEffect(3));
            Permanent target = addPermanent(player1Id, targetCard);
            Card spell = createCreature("X Spell", 1, 1, CardColor.GREEN);
            spell.setManaCost("{X}{G}");

            assertThat(gqs.protectionRules().hasProtectionFromSource(gd, target, spell, player2Id)).isFalse();
            GameQueryService.withSpellCastX(spell.getId(), 2, () -> {
                assertThat(gqs.protectionRules().hasProtectionFromSource(gd, target, spell, player2Id)).isTrue();
                boolean nested = GameQueryService.withSpellCastX(spell.getId(), 1,
                        () -> gqs.protectionRules().hasProtectionFromSource(gd, target, spell, player2Id));
                assertThat(nested).isFalse();
                assertThat(gqs.protectionRules().hasProtectionFromSource(gd, target, spell, player2Id)).isTrue();
                return null;
            });
            assertThat(gqs.protectionRules().hasProtectionFromSource(gd, target, spell, player2Id)).isFalse();
        }

        @Test
        @DisplayName("returns true when source mana value matches chosen parity")
        void returnsTrueFromMatchingManaValueParity() {
            Card targetCard = createCreatureWithStaticEffect("Lavabrink Venturer", 3, 3, CardColor.WHITE,
                    ProtectionFromManaValueEffect.chosenParity());
            Permanent target = addPermanent(player1Id, targetCard);
            target.updateOwnChoices(choices -> choices.withManaValueParity(ManaValueParity.EVEN));

            Card evenSourceCard = createCreature("Even Source", 2, 2, CardColor.GREEN);
            evenSourceCard.setManaCost("{1}{G}");
            Card oddSourceCard = createCreature("Odd Source", 3, 3, CardColor.GREEN);
            oddSourceCard.setManaCost("{2}{G}");

            assertThat(gqs.protectionRules().hasProtectionFromSource(gd, target, addPermanent(player2Id, evenSourceCard))).isTrue();
            assertThat(gqs.protectionRules().hasProtectionFromSource(gd, target, addPermanent(player2Id, oddSourceCard))).isFalse();
        }
    }

    @Nested
    @DisplayName("Protection from permanents matching a quality")
    class ProtectionFromPermanentsMatching {

        private final PermanentPredicate nonSpiritCreatures = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.SPIRIT))));

        private Permanent protectedFrom(PermanentPredicate quality) {
            return addPermanent(player1Id, createCreatureWithStaticEffect("Harbinger", 2, 1, CardColor.GREEN,
                    new ProtectionFromPermanentsMatchingEffect(quality)));
        }

        @Test
        @DisplayName("Covers a non-Spirit creature on the battlefield, not a Spirit or a changeling")
        void judgesPermanentSourcesByTheirTypes() {
            Permanent target = protectedFrom(nonSpiritCreatures);

            assertThat(gqs.protectionRules().hasProtectionFromSource(gd, target, addPermanent(player2Id,
                    createCreatureWithSubtypes("Ogre", 2, 2, CardColor.RED, List.of(CardSubtype.OGRE))))).isTrue();
            assertThat(gqs.protectionRules().hasProtectionFromSource(gd, target, addPermanent(player2Id,
                    createCreatureWithSubtypes("Kami", 1, 1, CardColor.GREEN, List.of(CardSubtype.SPIRIT))))).isFalse();
            assertThat(gqs.protectionRules().hasProtectionFromSource(gd, target,
                    addPermanent(player2Id, createChangelingCreature("Changeling")))).isFalse();
            assertThat(gqs.protectionRules().hasProtectionFromSource(gd, target, addPermanent(player2Id, createArtifact("Relic"))))
                    .isFalse();
        }

        @Test
        @DisplayName("Covers a non-Spirit creature card off the battlefield, not a Spirit, a changeling or a noncreature card")
        void judgesSourcesOffTheBattlefieldByTheirTypes() {
            Permanent target = protectedFrom(nonSpiritCreatures);
            Card ogre = createCreatureWithSubtypes("Ogre", 2, 2, CardColor.RED, List.of(CardSubtype.OGRE));
            Card kami = createCreatureWithSubtypes("Kami", 1, 1, CardColor.GREEN, List.of(CardSubtype.SPIRIT));
            Card changeling = createChangelingCreature("Changeling");
            Card relic = createArtifact("Relic");

            assertThat(gqs.protectionRules().hasProtectionFromSourceCardTypes(gd, target, ogre)).isTrue();
            assertThat(gqs.protectionRules().hasProtectionFromSource(gd, target, ogre, null)).isTrue();
            assertThat(gqs.protectionRules().hasProtectionFromDamageSource(gd, target, ogre, null)).isTrue();
            assertThat(gqs.protectionRules().hasProtectionFromSourceCardTypes(gd, target, kami)).isFalse();
            assertThat(gqs.protectionRules().hasProtectionFromSourceCardTypes(gd, target, changeling)).isFalse();
            assertThat(gqs.protectionRules().hasProtectionFromDamageSource(gd, target, changeling, null)).isFalse();
            assertThat(gqs.protectionRules().hasProtectionFromSourceCardTypes(gd, target, relic)).isFalse();
        }

        @Test
        @DisplayName("Covers a legendary creature card off the battlefield under protection from legendary creatures")
        void judgesSupertypeQualitiesOffTheBattlefield() {
            Permanent target = protectedFrom(new PermanentAllOfPredicate(List.of(
                    new PermanentIsCreaturePredicate(), new PermanentHasSupertypePredicate(CardSupertype.LEGENDARY))));
            Card legend = createCreature("Legend", 2, 2, CardColor.BLACK);
            legend.setSupertypes(Set.of(CardSupertype.LEGENDARY));

            assertThat(gqs.protectionRules().hasProtectionFromSourceCardTypes(gd, target, legend)).isTrue();
            assertThat(gqs.protectionRules().hasProtectionFromSourceCardTypes(gd, target, createCreature("Grunt", 2, 2, CardColor.BLACK)))
                    .isFalse();
        }

        @Test
        @DisplayName("Judges a source card on the battlefield as its permanent, and a quality other than types on permanents only")
        void judgesOtherQualitiesOnPermanentsOnly() {
            Permanent target = protectedFrom(new PermanentAllOfPredicate(List.of(
                    new PermanentIsCreaturePredicate(), new PermanentIsTappedPredicate())));
            Permanent tapped = addPermanent(player2Id, createCreature("Tapped", 2, 2, CardColor.RED));
            tapped.tap();

            assertThat(gqs.protectionRules().hasProtectionFromSourceCardTypes(gd, target, tapped.getCard())).isTrue();
            assertThat(gqs.protectionRules().hasProtectionFromSourceCardTypes(gd, target, createCreature("Spell", 2, 2, CardColor.RED)))
                    .isFalse();
        }
    }

    // ===== playerHasShroud =====

    @Nested
    @DisplayName("playerHasShroud")
    class PlayerHasShroud {

        @Test
        @DisplayName("returns false by default")
        void returnsFalseByDefault() {
            assertThat(gqs.playerHasShroud(gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("returns true when TrueBeliever is on battlefield")
        void returnsTrueWithTrueBeliever() {
            addPermanent(player1Id, createCreatureWithStaticEffect("True Believer", 2, 2, CardColor.WHITE, new GrantControllerKeywordEffect(Keyword.SHROUD)));

            assertThat(gqs.playerHasShroud(gd, player1Id)).isTrue();
        }

        @Test
        @DisplayName("does not affect opponent")
        void doesNotAffectOpponent() {
            addPermanent(player1Id, createCreatureWithStaticEffect("True Believer", 2, 2, CardColor.WHITE, new GrantControllerKeywordEffect(Keyword.SHROUD)));

            assertThat(gqs.playerHasShroud(gd, player2Id)).isFalse();
        }
    }

    @Nested
    @DisplayName("playerHasHexproof")
    class PlayerHasHexproof {

        @Test
        @DisplayName("honors an active conditional controller keyword grant")
        void honorsActiveConditionalGrant() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Gruul Spellbreaker", 3, 3, CardColor.RED,
                    new ConditionalEffect(new ControllerTurn(), new GrantControllerKeywordEffect(Keyword.HEXPROOF))));
            when(conditionEvaluationService.isMet(any(), any(), any())).thenReturn(true);

            assertThat(gqs.playerHasHexproof(gd, player1Id)).isTrue();
        }

        @Test
        @DisplayName("ignores an inactive conditional controller keyword grant")
        void ignoresInactiveConditionalGrant() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Gruul Spellbreaker", 3, 3, CardColor.RED,
                    new ConditionalEffect(new ControllerTurn(), new GrantControllerKeywordEffect(Keyword.HEXPROOF))));
            when(conditionEvaluationService.isMet(any(), any(), any())).thenReturn(false);

            assertThat(gqs.playerHasHexproof(gd, player1Id)).isFalse();
        }
    }

    // ===== isUncounterable =====

    @Nested
    @DisplayName("isUncounterable")
    class IsUncounterable {

        @Test
        @DisplayName("returns false for non-creature")
        void returnsFalseForNonCreature() {
            Card sorcery = new Card();
            sorcery.setName("Lightning Bolt");
            sorcery.setType(CardType.INSTANT);

            assertThat(gqs.isUncounterable(gd, sorcery)).isFalse();
        }

        @Test
        @DisplayName("returns false for creature without effect on battlefield")
        void returnsFalseWithoutEffect() {
            Card creature = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));

            assertThat(gqs.isUncounterable(gd, creature)).isFalse();
        }

        @Test
        @DisplayName("returns true for any spell controlled by a player with controller-wide protection")
        void returnsTrueForControllerSpellProtection() {
            addPermanent(player1Id, createCreatureWithStaticEffect(
                    "Hexing Squelcher", 2, 2, CardColor.RED, new ControllerSpellsCantBeCounteredEffect()));
            Card instant = new Card();
            instant.setName("Shock");
            instant.setType(CardType.INSTANT);
            gd.stack.add(new StackEntry(StackEntryType.INSTANT_SPELL, instant, player1Id,
                    "Shock", new ArrayList<>()));

            assertThat(gqs.isUncounterable(gd, instant)).isTrue();
        }

        @Test
        @DisplayName("controller-wide protection does not protect an opponent's spell")
        void controllerSpellProtectionDoesNotAffectOpponent() {
            addPermanent(player1Id, createCreatureWithStaticEffect(
                    "Hexing Squelcher", 2, 2, CardColor.RED, new ControllerSpellsCantBeCounteredEffect()));
            Card instant = new Card();
            instant.setName("Shock");
            instant.setType(CardType.INSTANT);
            gd.stack.add(new StackEntry(StackEntryType.INSTANT_SPELL, instant, player2Id,
                    "Shock", new ArrayList<>()));

            assertThat(gqs.isUncounterable(gd, instant)).isFalse();
        }

        @Test
        @DisplayName("keyword-restricted controller protection matches only spells with that keyword")
        void keywordRestrictedControllerProtection() {
            addPermanent(player1Id, createCreatureWithStaticEffect(
                    "Cunning Nightbonder", 2, 2, CardColor.BLUE,
                    new ControllerSpellsCantBeCounteredEffect(new CardKeywordPredicate(Keyword.FLASH))));
            Card flashSpell = createCreature("Flash creature", 2, 2, CardColor.GREEN);
            flashSpell.setKeywords(EnumSet.of(Keyword.FLASH));
            gd.stack.add(new StackEntry(StackEntryType.CREATURE_SPELL, flashSpell, player1Id,
                    "Flash creature", new ArrayList<>()));
            Card ordinarySpell = new Card();
            ordinarySpell.setName("Ordinary spell");
            ordinarySpell.setType(CardType.INSTANT);
            gd.stack.add(new StackEntry(StackEntryType.INSTANT_SPELL, ordinarySpell,
                    player1Id, "Ordinary spell", new ArrayList<>()));

            assertThat(gqs.isUncounterable(gd, flashSpell)).isTrue();
            assertThat(gqs.isUncounterable(gd, ordinarySpell)).isFalse();
        }

        @Test
        @DisplayName("threshold controller protection applies at the mana-value boundary")
        void thresholdControllerProtectionAppliesAtBoundary() {
            addPermanent(player1Id, createCreatureWithStaticEffect(
                    "Thryx", 4, 5, CardColor.BLUE, new ControllerSpellsCantBeCounteredEffect(5)));
            Card highSpell = spellOnStack("High spell", "{4}{U}", player1Id, 0);
            Card lowSpell = spellOnStack("Low spell", "{3}{U}", player1Id, 0);

            assertThat(gqs.isUncounterable(gd, highSpell)).isTrue();
            assertThat(gqs.isUncounterable(gd, lowSpell)).isFalse();
        }

        @Test
        @DisplayName("threshold controller protection includes an announced X value")
        void thresholdControllerProtectionIncludesAnnouncedX() {
            addPermanent(player1Id, createCreatureWithStaticEffect(
                    "Thryx", 4, 5, CardColor.BLUE, new ControllerSpellsCantBeCounteredEffect(5)));
            Card xSpell = spellOnStack("X spell", "{X}{U}", player1Id, 4);

            assertThat(gqs.isUncounterable(gd, xSpell)).isTrue();
        }

        @Test
        @DisplayName("threshold controller protection does not affect an opponent's spell")
        void thresholdControllerProtectionDoesNotAffectOpponent() {
            addPermanent(player1Id, createCreatureWithStaticEffect(
                    "Thryx", 4, 5, CardColor.BLUE, new ControllerSpellsCantBeCounteredEffect(5)));
            Card opponentSpell = spellOnStack("Opponent spell", "{4}{U}", player2Id, 0);

            assertThat(gqs.isUncounterable(gd, opponentSpell)).isFalse();
        }

        @Test
        @DisplayName("type-restricted controller protection matches only the listed card types")
        void typeRestrictedControllerProtection() {
            addPermanent(player1Id, createCreatureWithStaticEffect(
                    "Destiny Spinner", 2, 3, CardColor.GREEN,
                    new ControllerSpellsCantBeCounteredEffect(Set.of(CardType.CREATURE, CardType.ENCHANTMENT))));
            Card creature = creatureOnStack("Creature spell", 2, player1Id);
            Card enchantment = new Card();
            enchantment.setName("Enchantment spell");
            enchantment.setType(CardType.ENCHANTMENT);
            gd.stack.add(new StackEntry(StackEntryType.ENCHANTMENT_SPELL, enchantment,
                    player1Id, "Enchantment spell", new ArrayList<>()));
            Card instant = new Card();
            instant.setName("Instant spell");
            instant.setType(CardType.INSTANT);
            gd.stack.add(new StackEntry(StackEntryType.INSTANT_SPELL, instant,
                    player1Id, "Instant spell", new ArrayList<>()));

            assertThat(gqs.isUncounterable(gd, creature)).isTrue();
            assertThat(gqs.isUncounterable(gd, enchantment)).isTrue();
            assertThat(gqs.isUncounterable(gd, instant)).isFalse();
        }

        @Test
        @DisplayName("global predicate-restricted protection applies to matching spells from any controller")
        void globalPredicateRestrictedProtection() {
            addPermanent(player1Id, createCreatureWithStaticEffect(
                    "Root Sliver", 2, 2, CardColor.GREEN,
                    new ControllerSpellsCantBeCounteredEffect(Subjects.eachPlayer(), Set.of(),
                            new CardSubtypePredicate(CardSubtype.SLIVER))));
            Card sliver = createCreatureWithSubtypes("Metallic Sliver", 1, 1, null,
                    List.of(CardSubtype.SLIVER));
            Card nonSliver = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN,
                    List.of(CardSubtype.BEAR));
            gd.stack.add(new StackEntry(StackEntryType.CREATURE_SPELL, sliver, player2Id,
                    "Metallic Sliver", new ArrayList<>()));
            gd.stack.add(new StackEntry(StackEntryType.CREATURE_SPELL, nonSliver, player2Id,
                    "Grizzly Bears", new ArrayList<>()));

            assertThat(gqs.isUncounterable(gd, sliver)).isTrue();
            assertThat(gqs.isUncounterable(gd, nonSliver)).isFalse();
        }

        @Test
        @DisplayName("returns true while a permanent says creature spells can't be countered")
        void returnsTrueWithEffect() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Gaea's Herald", 1, 1, CardColor.GREEN, new ControllerSpellsCantBeCounteredEffect(Subjects.eachPlayer(), Set.of(CardType.CREATURE), null)));
            Card creature = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));

            assertThat(gqs.isUncounterable(gd, creature)).isTrue();
        }

        @Test
        @DisplayName("turn-scoped controller protection applies only to that player's creature spells")
        void controllerCreatureSpellProtectionThisTurn() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1Id,
                new ControllerSpellsCantBeCounteredEffect(new CardTypePredicate(CardType.CREATURE), true),
                player1Id, Duration.UNTIL_END_OF_TURN));
            Card creature = creatureOnStack("Grizzly Bears", 2, player1Id);
            Card opposingCreature = creatureOnStack("Hill Giant", 3, player2Id);
            Card instant = new Card();
            instant.setName("Shock");
            instant.setType(CardType.INSTANT);
            gd.stack.add(new StackEntry(StackEntryType.INSTANT_SPELL, instant, player1Id,
                    "Shock", new ArrayList<>()));

            assertThat(gqs.isUncounterable(gd, creature)).isTrue();
            assertThat(gqs.isUncounterable(gd, opposingCreature)).isFalse();
            assertThat(gqs.isUncounterable(gd, instant)).isFalse();
        }

        @Test
        @DisplayName("turn-scoped protection for spells you cast protects a copy of a creature card that was cast but not a copy of a spell")
        void controllerCastSpellProtectionSkipsCopies() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1Id,
                new ControllerSpellsCantBeCounteredEffect(new CardTypePredicate(CardType.CREATURE), true),
                player1Id, Duration.UNTIL_END_OF_TURN));
            Card copied = creatureOnStack("Grizzly Bears", 2, player1Id);
            gd.stack.getLast().setCopy(true);

            assertThat(gqs.isUncounterable(gd, copied)).isFalse();
            // A copy of a card that was cast is a spell cast like any other (CR 707.12).
            gd.stack.getLast().setCastCopy(true);
            assertThat(gqs.isUncounterable(gd, copied)).isTrue();
        }

        @Test
        @DisplayName("turn-scoped protection for spells you control protects every spell of that player, copies too")
        void controllerSpellProtectionThisTurn() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1Id,
                new ControllerSpellsCantBeCounteredEffect(), player1Id, Duration.UNTIL_END_OF_TURN));
            Card creature = creatureOnStack("Grizzly Bears", 2, player1Id);
            gd.stack.getLast().setCopy(true);
            Card sorcery = spellOnStack("Divination", "{2}{U}", player1Id, 0);
            Card opposingSorcery = spellOnStack("Divination", "{2}{U}", player2Id, 0);

            assertThat(gqs.isUncounterable(gd, creature)).isTrue();
            assertThat(gqs.isUncounterable(gd, sorcery)).isTrue();
            assertThat(gqs.isUncounterable(gd, opposingSorcery)).isFalse();
        }

        @Test
        @DisplayName("works even if effect is on opponent's battlefield")
        void worksWithOpponentEffect() {
            addPermanent(player2Id, createCreatureWithStaticEffect("Gaea's Herald", 1, 1, CardColor.GREEN, new ControllerSpellsCantBeCounteredEffect(Subjects.eachPlayer(), Set.of(CardType.CREATURE), null)));
            Card creature = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));

            assertThat(gqs.isUncounterable(gd, creature)).isTrue();
        }

        @Test
        @DisplayName("conditional 'can't be countered' applies while its condition holds (Banefire X>=5)")
        void conditionalCantBeCounteredWhenMet() {
            Card banefire = spellWithConditionalCantBeCountered();
            when(conditionEvaluationService.isMet(any(), any(), any())).thenReturn(true);

            assertThat(gqs.isUncounterable(gd, banefire)).isTrue();
        }

        @Test
        @DisplayName("conditional 'can't be countered' does not apply while its condition is unmet (Banefire X<5)")
        void conditionalCantBeCounteredWhenUnmet() {
            Card banefire = spellWithConditionalCantBeCountered();
            when(conditionEvaluationService.isMet(any(), any(), any())).thenReturn(false);

            assertThat(gqs.isUncounterable(gd, banefire)).isFalse();
        }

        private Card spellWithConditionalCantBeCountered() {
            Card banefire = new Card();
            banefire.setName("Banefire");
            banefire.setType(CardType.SORCERY);
            banefire.addStaticEffect(new CantBeCounteredEffect(Conditions.xAtLeast(5)));
            gd.stack.add(new StackEntry(StackEntryType.SORCERY_SPELL, banefire, player1Id,
                    "Banefire", new ArrayList<>()));
            return banefire;
        }

        @Test
        @DisplayName("controller's power-5-or-greater creature spell is protected (Spellbreaker Behemoth, boundary)")
        void controllerHighPowerCreatureSpellProtected() {
            addPermanent(player1Id, createCreatureWithStaticEffect(
                    "Spellbreaker Behemoth", 5, 5, CardColor.RED,
                    new ControllerSpellsCantBeCounteredEffect(false, null, Set.of(CardType.CREATURE),
                            new CardPowerAtLeastPredicate(5))));
            Card creature = creatureOnStack("Big Beast", 5, player1Id);

            assertThat(gqs.isUncounterable(gd, creature)).isTrue();
        }

        @Test
        @DisplayName("controller's below-threshold creature spell is not protected")
        void controllerLowPowerCreatureSpellNotProtected() {
            addPermanent(player1Id, createCreatureWithStaticEffect(
                    "Spellbreaker Behemoth", 5, 5, CardColor.RED,
                    new ControllerSpellsCantBeCounteredEffect(false, null, Set.of(CardType.CREATURE),
                            new CardPowerAtLeastPredicate(5))));
            Card creature = creatureOnStack("Small Beast", 4, player1Id);

            assertThat(gqs.isUncounterable(gd, creature)).isFalse();
        }

        @Test
        @DisplayName("a face-down permanent has no can't-be-countered ability (CR 708.2)")
        void faceDownBehemothDoesNotProtect() {
            Permanent behemoth = addPermanent(player1Id, createCreatureWithStaticEffect(
                    "Spellbreaker Behemoth", 5, 5, CardColor.RED,
                    new ControllerSpellsCantBeCounteredEffect(false, null, Set.of(CardType.CREATURE),
                            new CardPowerAtLeastPredicate(5))));
            behemoth.setFaceDown(2, 2, Set.of(CardType.CREATURE));
            Card creature = creatureOnStack("Big Beast", 6, player1Id);

            assertThat(gqs.isUncounterable(gd, creature)).isFalse();
        }

        @Test
        @DisplayName("high-power creature spell is not protected by an opponent's Behemoth")
        void opponentBehemothDoesNotProtect() {
            addPermanent(player2Id, createCreatureWithStaticEffect(
                    "Spellbreaker Behemoth", 5, 5, CardColor.RED,
                    new ControllerSpellsCantBeCounteredEffect(false, null, Set.of(CardType.CREATURE),
                            new CardPowerAtLeastPredicate(5))));
            Card creature = creatureOnStack("Big Beast", 8, player1Id);

            assertThat(gqs.isUncounterable(gd, creature)).isFalse();
        }

        private Card creatureOnStack(String name, int power, UUID controllerId) {
            Card creature = createCreature(name, power, power, CardColor.GREEN);
            gd.stack.add(new StackEntry(StackEntryType.CREATURE_SPELL, creature, controllerId,
                    name, new ArrayList<>()));
            return creature;
        }

        private Card spellOnStack(String name, String manaCost, UUID controllerId, int xValue) {
            Card spell = new Card();
            spell.setName(name);
            spell.setType(CardType.SORCERY);
            spell.setManaCost(manaCost);
            gd.stack.add(new StackEntry(StackEntryType.SORCERY_SPELL, spell, controllerId,
                    name, new ArrayList<>(), xValue));
            return spell;
        }
    }

    // ===== animate-artifact statics (observed through isCreature) =====

    @Nested
    @DisplayName("March of the Machines animates noncreature artifacts")
    class AnimateNoncreatureArtifacts {

        @Test
        @DisplayName("a bare artifact is not a creature by default")
        void artifactIsNotACreatureByDefault() {
            Permanent artifact = addPermanent(player1Id, createArtifact("Angel's Feather"));

            assertThat(gqs.isCreature(gd, artifact)).isFalse();
        }

        @Test
        @DisplayName("a bare artifact becomes a creature with March of the Machines on battlefield")
        void artifactBecomesCreatureWithMarchOfTheMachines() {
            Permanent artifact = addPermanent(player1Id, createArtifact("Angel's Feather"));
            addPermanent(player1Id, createEnchantmentWithStaticEffect("March of the Machines", new AnimateNoncreatureArtifactsEffect()));

            assertThat(gqs.isCreature(gd, artifact)).isTrue();
        }
    }

    @Nested
    @DisplayName("Multipliers of the damage a source deals")
    class DealingSourceMultipliers {

        @Test
        @DisplayName("applies a tracked source permanent's damage doubling")
        void appliesSourcePermanentDamageDoubling() {
            Permanent source = addPermanent(player1Id,
                    createCreatureWithSubtypes("Source", 2, 2, CardColor.RED, List.of(CardSubtype.BEAR)));
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Test", null, player1Id,
                    MultiplyDamageFromSourcesEffect.doubling(Subjects.target()), source.getId(),
                    Duration.UNTIL_END_OF_TURN));
            StackEntry entry = TestStackDoor.triggered(source.getCard(),
                    player1Id,
                    "Source ability",
                    new ArrayList<>(),
                    null,
                    source.getId());

            assertThat(DamageEffects.product(gqs.damageModifiers().getDealingSourceDamageMultipliers(gd, entry, null, player2Id)))
                    .isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("applyDamageReplacementEffects")
    class DamageReplacementEffects {

        @Test
        @DisplayName("replaces damage at the threshold and leaves smaller damage unchanged")
        void replacesDamageAtThreshold() {
            addPermanent(player1Id, createEnchantmentWithStaticEffect(
                    "Divine Presence", new ReplaceDamageAboveThresholdEffect(4, 3)));

            assertThat(gqs.damageModifiers().applyDamageReplacementEffects(gd, 4)).isEqualTo(3);
            assertThat(gqs.damageModifiers().applyDamageReplacementEffects(gd, 3)).isEqualTo(3);
        }
    }

    @Nested
    @DisplayName("getDamageToRecipientMultiplier")
    class DamageToRecipientMultiplier {

        @Test
        @DisplayName("returns 1 by default")
        void returnsOneByDefault() {
            assertThat(DamageEffects.product(gqs.damageModifiers().getDamageToRecipientMultipliers(gd, player2Id, null, null, false))).isEqualTo(1);
        }

        @Test
        @DisplayName("returns 2 for the opponent of a Gisela controller")
        void returnsTwoForOpponentOfGiselaController() {
            addGisela(player1Id);

            assertThat(DamageEffects.product(gqs.damageModifiers().getDamageToRecipientMultipliers(gd, player2Id, null, null, false))).isEqualTo(2);
        }

        @Test
        @DisplayName("returns 1 for Gisela's own controller")
        void returnsOneForOwnController() {
            addGisela(player1Id);

            assertThat(DamageEffects.product(gqs.damageModifiers().getDamageToRecipientMultipliers(gd, player1Id, null, null, false))).isEqualTo(1);
        }

        @Test
        @DisplayName("two Giselas on opposing sides quadruple nothing — each only affects its opponents")
        void opposingGiselasEachAffectTheirOpponents() {
            addGisela(player1Id);
            addGisela(player2Id);

            assertThat(DamageEffects.product(gqs.damageModifiers().getDamageToRecipientMultipliers(gd, player1Id, null, null, false))).isEqualTo(2);
            assertThat(DamageEffects.product(gqs.damageModifiers().getDamageToRecipientMultipliers(gd, player2Id, null, null, false))).isEqualTo(2);
        }

        @Test
        @DisplayName("two Giselas under the same controller stack multiplicatively")
        void sameControllerGiselasStack() {
            addGisela(player1Id);
            addGisela(player1Id);

            assertThat(DamageEffects.product(gqs.damageModifiers().getDamageToRecipientMultipliers(gd, player2Id, null, null, false))).isEqualTo(4);
        }

        @Test
        @DisplayName("lists two Giselas as two multipliers, each its own replacement effect")
        void sameControllerGiselasAreListedApart() {
            addGisela(player1Id);
            addGisela(player1Id);

            List<DamageModifiers.DamageMultiplier> multipliers =
                    gqs.damageModifiers().getDamageToRecipientMultipliers(gd, player2Id, null, null, false);

            assertThat(multipliers).hasSize(2).allSatisfy(multiplier -> assertThat(multiplier.factor()).isEqualTo(2));
            assertThat(multipliers.stream().map(DamageModifiers.DamageMultiplier::instance).distinct()).hasSize(2);
            assertThat(DamageEffects.product(multipliers)).isEqualTo(4);
        }

        @Test
        @DisplayName("lists two delayed damage doublings apart")
        void delayedDamageDoublingsAreListedApart() {
            addDamageDoubling(player2Id, player1Id);
            addDamageDoubling(player2Id, player1Id);

            List<DamageModifiers.DamageMultiplier> multipliers =
                    gqs.damageModifiers().getDamageToRecipientMultipliers(gd, player2Id, null, null, false);

            assertThat(multipliers.stream().map(DamageModifiers.DamageMultiplier::instance).distinct()).hasSize(2);
        }

        @Test
        @DisplayName("source-and-recipient multiplier requires both matching controllers")
        void sourceAndRecipientMultiplierRequiresBothMatchingControllers() {
            addPermanent(player1Id, createEnchantmentWithStaticEffect(
                    "Twinflame Tyrant", new DoubleControllerDamageToOpponentsAndTheirPermanentsEffect()));

            assertThat(DamageEffects.product(gqs.damageModifiers().getDamageToRecipientMultipliers(gd, player2Id, player1Id, null, false))).isEqualTo(2);
            assertThat(DamageEffects.product(gqs.damageModifiers().getDamageToRecipientMultipliers(gd, player1Id, player1Id, null, false))).isEqualTo(1);
            assertThat(DamageEffects.product(gqs.damageModifiers().getDamageToRecipientMultipliers(gd, player2Id, player2Id, null, false))).isEqualTo(1);
        }

        @Test
        @DisplayName("includes delayed damage doubling for the damaged player")
        void includesDelayedDamageDoublingForDamagedPlayer() {
            addDamageDoubling(player2Id, player1Id);

            assertThat(DamageEffects.product(gqs.damageModifiers().getDamageToRecipientMultipliers(gd, player2Id, null, null, false))).isEqualTo(2);
            assertThat(DamageEffects.product(gqs.damageModifiers().getDamageToRecipientMultipliers(gd, player1Id, null, null, false))).isEqualTo(1);
        }

        @Test
        @DisplayName("stacks multiple delayed damage doublings")
        void stacksMultipleDelayedDamageDoublings() {
            addDamageDoubling(player2Id, player1Id);
            addDamageDoubling(player2Id, player1Id);

            assertThat(DamageEffects.product(gqs.damageModifiers().getDamageToRecipientMultipliers(gd, player2Id, null, null, false))).isEqualTo(4);
        }

        private void addDamageDoubling(UUID damagedPlayerId, UUID controllerId) {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, controllerId,
                    new DoubleDamageToOpponentsAndTheirPermanentsEffect(Subjects.you()), damagedPlayerId,
                    Duration.UNTIL_YOUR_NEXT_TURN));
        }

        private void addGisela(UUID controllerId) {
            addPermanent(controllerId, createEnchantmentWithStaticEffect(
                    "Gisela, Blade of Goldnight", new DoubleDamageToOpponentsAndTheirPermanentsEffect()));
        }
    }

    @Nested
    @DisplayName("getAdditionalDamageBonuses")
    class AdditionalDamageBonuses {

        private static final AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect TORBRAN =
                new AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect(2)
                        .fromSources(new PermanentColorInPredicate(Set.of(CardColor.RED)));

        private StackEntry spell(Card card, UUID controllerId) {
            return new StackEntry(StackEntryType.INSTANT_SPELL, card, controllerId, card.getName(), new ArrayList<>());
        }

        private int bonusFromSpell(Card card, UUID controllerId, UUID recipientPlayerId) {
            return gqs.damageModifiers().getAdditionalDamageBonuses(gd, gqs.damageModifiers().additionalDamageEvent(spell(card, controllerId), null, card,
                            controllerId, true, false, recipientPlayerId, null)).stream()
                    .mapToInt(DamageModifiers.DamageBonus::amount).sum();
        }

        private int combatBonus(Permanent source, UUID controllerId, UUID recipientPlayerId) {
            return gqs.damageModifiers().getAdditionalDamageBonuses(gd, gqs.damageModifiers().additionalDamageEvent(null, source, source.getCard(),
                            controllerId, true, true, recipientPlayerId, null)).stream()
                    .mapToInt(DamageModifiers.DamageBonus::amount).sum();
        }

        @Test
        @DisplayName("Adds the bonus for an opponent and not for the controller")
        void returnsBonusOnlyForOpponents() {
            addPermanent(player1Id, createEnchantmentWithStaticEffect(
                    "Far Fortune", new AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect(1)));
            Card shock = createCreature("Shock", 0, 0, CardColor.RED);

            assertThat(bonusFromSpell(shock, player1Id, player2Id)).isEqualTo(1);
            assertThat(bonusFromSpell(shock, player1Id, player1Id)).isZero();
            assertThat(bonusFromSpell(shock, player2Id, player1Id)).isZero();
        }

        @Test
        @DisplayName("Evaluates a dynamic bonus from the carrying permanent's counters")
        void evaluatesDynamicBonusFromSourceCounters() {
            Permanent fatedFirepower = addPermanent(player1Id, createEnchantmentWithStaticEffect(
                    "Fated Firepower", new AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect(
                            new CountersOnSource(CounterType.FIRE))));
            fatedFirepower.setCounterCount(CounterType.FIRE, 3);

            assertThat(bonusFromSpell(createCreature("Shock", 0, 0, CardColor.RED), player1Id, player2Id))
                    .isEqualTo(3);
        }

        @Test
        @DisplayName("Lists each bonus effect separately, keyed by its permanent")
        void listsEachBonusEffectSeparately() {
            Permanent first = addPermanent(player1Id, createEnchantmentWithStaticEffect(
                    "Far Fortune", new AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect(1)));
            Permanent second = addPermanent(player1Id, createEnchantmentWithStaticEffect(
                    "Far Fortune", new AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect(1)));
            Card shock = createCreature("Shock", 0, 0, CardColor.RED);

            assertThat(gqs.damageModifiers().getAdditionalDamageBonuses(gd, gqs.damageModifiers().additionalDamageEvent(spell(shock, player1Id), null,
                    shock, player1Id, true, false, player2Id, null)))
                    .satisfiesExactly(
                            bonus -> assertThat(bonus.instance()).startsWith(first.getId().toString()),
                            bonus -> assertThat(bonus.instance()).startsWith(second.getId().toString()))
                    .extracting(DamageModifiers.DamageBonus::amount).containsExactly(1, 1);
        }

        @Test
        @DisplayName("A source filter adds only for a matching source")
        void appliesOnlyToMatchingColorSources() {
            addPermanent(player1Id, createEnchantmentWithStaticEffect("Torbran", TORBRAN));

            assertThat(bonusFromSpell(createCreature("Red Source", 1, 1, CardColor.RED), player1Id, player2Id))
                    .isEqualTo(2);
            assertThat(bonusFromSpell(createCreature("Green Source", 1, 1, CardColor.GREEN), player1Id, player2Id))
                    .isZero();
        }

        @Test
        @DisplayName("A red source made colourless for damage by Ghostly Flame gets no red-source bonus")
        void colourlessDamageSourceGetsNoColourBonus() {
            addPermanent(player1Id, createEnchantmentWithStaticEffect("Torbran", TORBRAN));
            addPermanent(player2Id, createEnchantmentWithStaticEffect("Ghostly Flame",
                    new DamageSourcesOfColorsAreColorlessEffect(Set.of(CardColor.BLACK, CardColor.RED))));
            Permanent redCreature = addPermanent(player1Id, createCreature("Red Goblin", 2, 1, CardColor.RED));

            assertThat(combatBonus(redCreature, player1Id, player2Id)).isZero();
        }

        @Test
        @DisplayName("A face-down permanent's bonus doesn't apply")
        void faceDownCarrierAddsNothing() {
            Permanent torbran = addPermanent(player1Id, createCreatureWithStaticEffect("Torbran", 2, 4,
                    CardColor.RED, TORBRAN));
            torbran.setFaceDown(2, 2, Set.of(CardType.CREATURE));
            Permanent redCreature = addPermanent(player1Id, createCreature("Red Goblin", 2, 1, CardColor.RED));

            assertThat(combatBonus(redCreature, player1Id, player2Id)).isZero();
        }

        @Test
        @DisplayName("Another source excludes the carrying permanent, and two copies boost each other")
        void anotherSourceExcludesItself() {
            AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect hellion =
                    new AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect(1).anotherSource()
                            .fromSources(new PermanentColorInPredicate(Set.of(CardColor.RED)))
                            .toAnyPermanentOrPlayer();
            Permanent first = addPermanent(player1Id, createCreatureWithStaticEffect("Embermaw Hellion", 4, 5,
                    CardColor.RED, hellion));

            assertThat(combatBonus(first, player1Id, player2Id)).isZero();

            addPermanent(player1Id, createCreatureWithStaticEffect("Embermaw Hellion", 4, 5, CardColor.RED, hellion));

            assertThat(combatBonus(first, player1Id, player2Id)).isEqualTo(1);
            assertThat(combatBonus(first, player1Id, player1Id)).isEqualTo(1);
        }

        @Test
        @DisplayName("A spell bonus adds to any player's spell but not to an activated ability or combat damage")
        void spellBonusOnlyForSpells() {
            addPermanent(player1Id, createEnchantmentWithStaticEffect("Sulfuric Vapors",
                    new AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect(1).fromAnyonesSources()
                            .fromSpells().fromSources(new PermanentColorInPredicate(Set.of(CardColor.RED)))
                            .toAnyPermanentOrPlayer()));
            Card redCard = createCreature("Prodigal Pyromancer", 1, 1, CardColor.RED);
            StackEntry ability = new StackEntry(StackEntryType.ACTIVATED_ABILITY, redCard, player2Id,
                    "Prodigal Pyromancer's ability", new ArrayList<>());

            assertThat(bonusFromSpell(redCard, player2Id, player2Id)).isEqualTo(1);
            assertThat(gqs.damageModifiers().getAdditionalDamageBonuses(gd, gqs.damageModifiers().additionalDamageEvent(ability, null, redCard,
                    player2Id, true, false, player1Id, null))).isEmpty();
            assertThat(combatBonus(addPermanent(player2Id, redCard), player2Id, player1Id)).isZero();
        }

        private void floatBonus(String sourceName, UUID playerId,
                                AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect bonus) {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer(sourceName, null, playerId, bonus, playerId,
                    Duration.UNTIL_END_OF_TURN));
        }

        @Test
        @DisplayName("A floated colour bonus adds to its player's matching sources, to anyone and in combat too")
        void floatedColorBonus() {
            floatBonus("The Flame of Keld", player1Id, TORBRAN.toAnyPermanentOrPlayer());
            Card red = createCreature("Red Goblin", 2, 1, CardColor.RED);
            Card redAndGreen = createCreature("Gruul Goblin", 2, 1, CardColor.RED);
            redAndGreen.setColors(List.of(CardColor.RED, CardColor.GREEN));

            assertThat(bonusFromSpell(red, player1Id, player2Id)).isEqualTo(2);
            assertThat(bonusFromSpell(red, player1Id, player1Id)).isEqualTo(2);
            assertThat(bonusFromSpell(redAndGreen, player1Id, player2Id)).isEqualTo(2);
            assertThat(bonusFromSpell(createCreature("Bears", 2, 2, CardColor.GREEN), player1Id, player2Id)).isZero();
            assertThat(bonusFromSpell(red, player2Id, player1Id)).isZero();
            assertThat(combatBonus(addPermanent(player1Id, red), player1Id, player2Id)).isEqualTo(2);
        }

        @Test
        @DisplayName("Each floated noncombat bonus is listed on its own, and none adds to combat damage")
        void listsEachFloatedNoncombatBonus() {
            floatBonus("Taii Wakeen, Perfect Shot", player1Id,
                    new AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect(new Fixed(1), true)
                            .toAnyPermanentOrPlayer());
            floatBonus("Taii Wakeen, Perfect Shot", player1Id,
                    new AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect(new Fixed(2), true)
                            .toAnyPermanentOrPlayer());
            Card shock = createCreature("Shock", 0, 0, CardColor.RED);

            assertThat(gqs.damageModifiers().getAdditionalDamageBonuses(gd, gqs.damageModifiers().additionalDamageEvent(spell(shock, player1Id), null,
                    shock, player1Id, true, false, player2Id, null)))
                    .extracting(DamageModifiers.DamageBonus::amount).containsExactly(1, 2);
            assertThat(combatBonus(addPermanent(player1Id, shock), player1Id, player2Id)).isZero();
        }

        @Test
        @DisplayName("A players-only bonus adds to damage to any player from anyone's source, not to permanents")
        void playersOnlyBonus() {
            addPermanent(player2Id, createCreatureWithStaticEffect("Tok-Tok, Volcano Born", 2, 2, CardColor.RED,
                    new AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect(1).fromAnyonesSources()
                            .fromSources(new PermanentColorInPredicate(Set.of(CardColor.RED)))
                            .to(Subjects.eachPlayer(), null)));
            Permanent redCreature = addPermanent(player1Id, createCreature("Red Goblin", 2, 1, CardColor.RED));
            Permanent bears = addPermanent(player2Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));

            assertThat(combatBonus(redCreature, player1Id, player2Id)).isEqualTo(1);
            assertThat(combatBonus(redCreature, player1Id, player1Id)).isEqualTo(1);
            assertThat(gqs.damageModifiers().getAdditionalDamageBonuses(gd, gqs.damageModifiers().additionalDamageEvent(null, redCreature,
                    redCreature.getCard(), player1Id, true, true, player2Id, bears))).isEmpty();
        }
    }

    @Nested
    @DisplayName("getEnchantedPlayerDamageMultiplier")
    class EnchantedPlayerDamageMultiplier {

        @Test
        @DisplayName("returns 1 by default")
        void returnsOneByDefault() {
            assertThat(DamageEffects.product(gqs.damageModifiers().getEnchantedPlayerDamageMultipliers(gd, player2Id))).isEqualTo(1);
        }

        @Test
        @DisplayName("returns 2 with one Curse of Bloodletting enchanting the player")
        void returnsTwoWithOneCurse() {
            addCurseEnchanting(player1Id, player2Id);

            assertThat(DamageEffects.product(gqs.damageModifiers().getEnchantedPlayerDamageMultipliers(gd, player2Id))).isEqualTo(2);
        }

        @Test
        @DisplayName("returns 4 with two Curses enchanting the player")
        void returnsFourWithTwoCurses() {
            addCurseEnchanting(player1Id, player2Id);
            addCurseEnchanting(player1Id, player2Id);

            assertThat(DamageEffects.product(gqs.damageModifiers().getEnchantedPlayerDamageMultipliers(gd, player2Id))).isEqualTo(4);
        }

        @Test
        @DisplayName("does not apply to a player the curse does not enchant")
        void doesNotApplyToOtherPlayer() {
            addCurseEnchanting(player1Id, player2Id);

            assertThat(DamageEffects.product(gqs.damageModifiers().getEnchantedPlayerDamageMultipliers(gd, player1Id))).isEqualTo(1);
        }

        private void addCurseEnchanting(UUID controllerId, UUID enchantedPlayerId) {
            Permanent curse = addPermanent(controllerId,
                    createEnchantmentWithStaticEffect("Curse of Bloodletting", DoubleDamageToOpponentsAndTheirPermanentsEffect.toPlayersOnly(Subjects.enchantedPlayer())));
            curse.setAttachedTo(enchantedPlayerId);
        }
    }

    @Nested
    @DisplayName("Multipliers of the damage a player's sources deal")
    class ControllerDamageMultiplier {

        /** What multiplies the combat damage a creature {@code playerId} controls deals to {@code recipientId}. */
        private int combatMultiplier(UUID playerId, UUID recipientId) {
            Permanent attacker = addPermanent(playerId, createCreature("Attacker", 2, 2, CardColor.GREEN));
            return DamageEffects.product(gqs.damageModifiers().getCombatSourceDamageMultipliers(gd, attacker, null, recipientId));
        }

        /** What multiplies the noncombat damage {@code entry} deals to the opponent of player 1. */
        private int multiplierFor(StackEntry entry) {
            return DamageEffects.product(gqs.damageModifiers().getDealingSourceDamageMultipliers(gd, entry, null, player2Id));
        }

        @Test
        @DisplayName("returns 1 by default for combat damage")
        void returnsOneByDefaultCombat() {
            assertThat(combatMultiplier(player1Id, player2Id)).isEqualTo(1);
        }

        @Test
        @DisplayName("returns 1 for a source nobody controls")
        void returnsOneForUncontrolledSource() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Angrath's Marauders", 4, 4, CardColor.RED,
                    new DoubleControllerDamageEffect(null, true)));
            Permanent gone = new Permanent(createCreature("Attacker", 2, 2, CardColor.GREEN));

            assertThat(DamageEffects.product(gqs.damageModifiers().getCombatSourceDamageMultipliers(gd, gone, null, player2Id)))
                    .isEqualTo(1);
        }

        @Test
        @DisplayName("returns 2 for combat when appliesToCombatDamage is true")
        void returnsTwoForCombatWithAllSourcesEffect() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Angrath's Marauders", 4, 4, CardColor.RED,
                    new DoubleControllerDamageEffect(null, true)));

            assertThat(combatMultiplier(player1Id, player2Id)).isEqualTo(2);
        }

        @Test
        @DisplayName("lists each controller multiplier of a combat source apart")
        void listsControllerMultipliersApartForCombat() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Angrath's Marauders", 4, 4, CardColor.RED,
                    new DoubleControllerDamageEffect(null, true)));
            addPermanent(player1Id, createCreatureWithStaticEffect("Angrath's Marauders", 4, 4, CardColor.RED,
                    new DoubleControllerDamageEffect(null, true)));
            Permanent attacker = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));

            List<DamageModifiers.DamageMultiplier> multipliers =
                    gqs.damageModifiers().getCombatSourceDamageMultipliers(gd, attacker, null, player2Id);

            assertThat(multipliers).hasSize(2);
            assertThat(DamageEffects.product(gqs.damageModifiers().getCombatSourceDamageMultipliers(gd, attacker, null, player2Id))).isEqualTo(4);
        }

        @Test
        @DisplayName("returns 2 for a conditional controller damage multiplier when its condition is met")
        void returnsTwoForConditionalControllerDamageMultiplier() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Anthem of Rakdos", 0, 0, CardColor.RED,
                    new ConditionalEffect(Conditions.noCardsInHand(), new DoubleControllerDamageEffect(null, true))));
            when(conditionEvaluationService.isMet(eq(gd), any(AmountComparison.class), any(ConditionContext.class)))
                    .thenReturn(true);

            assertThat(combatMultiplier(player1Id, player2Id)).isEqualTo(2);
        }

        @Test
        @DisplayName("does not apply a conditional controller damage multiplier when its condition is not met")
        void doesNotApplyConditionalControllerDamageMultiplierWhenConditionIsNotMet() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Anthem of Rakdos", 0, 0, CardColor.RED,
                    new ConditionalEffect(Conditions.noCardsInHand(), new DoubleControllerDamageEffect(null, true))));
            when(conditionEvaluationService.isMet(eq(gd), any(AmountComparison.class), any(ConditionContext.class)))
                    .thenReturn(false);

            assertThat(combatMultiplier(player1Id, player2Id)).isEqualTo(1);
        }

        @Test
        @DisplayName("returns 1 for combat when appliesToCombatDamage is false")
        void returnsOneForCombatWithSpellOnlyEffect() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Fire Servant", 4, 3, CardColor.RED,
                    new DoubleControllerDamageEffect(
                            new StackEntryTypeInPredicate(Set.of(StackEntryType.INSTANT_SPELL, StackEntryType.SORCERY_SPELL)),
                            false)));

            assertThat(combatMultiplier(player1Id, player2Id)).isEqualTo(1);
        }

        @Test
        @DisplayName("returns 2 for matching stack entry when filter matches")
        void returnsTwoForMatchingStackEntry() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Fire Servant", 4, 3, CardColor.RED,
                    new DoubleControllerDamageEffect(
                            new StackEntryAllOfPredicate(List.of(
                                    new StackEntryTypeInPredicate(Set.of(StackEntryType.INSTANT_SPELL, StackEntryType.SORCERY_SPELL)),
                                    new StackEntryColorInPredicate(Set.of(CardColor.RED))
                            )),
                            false)));

            Card redSpell = new Card();
            redSpell.setName("Shock");
            redSpell.setColors(List.of(CardColor.RED));
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, redSpell, player1Id, "Shock",
                    new ArrayList<>());

            assertThat(multiplierFor(entry)).isEqualTo(2);
        }

        @Test
        @DisplayName("returns 1 for non-matching stack entry color")
        void returnsOneForNonMatchingColor() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Fire Servant", 4, 3, CardColor.RED,
                    new DoubleControllerDamageEffect(
                            new StackEntryColorInPredicate(Set.of(CardColor.RED)),
                            false)));

            Card greenSpell = new Card();
            greenSpell.setName("Giant Growth");
            greenSpell.setColors(List.of(CardColor.GREEN));
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, greenSpell, player1Id, "Giant Growth",
                    new ArrayList<>());

            assertThat(multiplierFor(entry)).isEqualTo(1);
        }

        @Test
        @DisplayName("does not affect opponent")
        void doesNotAffectOpponent() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Angrath's Marauders", 4, 4, CardColor.RED,
                    new DoubleControllerDamageEffect(null, true)));

            assertThat(combatMultiplier(player2Id, player1Id)).isEqualTo(1);
        }

        @Test
        @DisplayName("returns 4 with two DoubleControllerDamageEffect permanents")
        void returnsFourWithTwoEffects() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Angrath's Marauders", 4, 4, CardColor.RED,
                    new DoubleControllerDamageEffect(null, true)));
            addPermanent(player1Id, createCreatureWithStaticEffect("Angrath's Marauders", 4, 4, CardColor.RED,
                    new DoubleControllerDamageEffect(null, true)));

            assertThat(combatMultiplier(player1Id, player2Id)).isEqualTo(4);
        }

        @Test
        @DisplayName("null filter matches any stack entry")
        void nullFilterMatchesAnyStackEntry() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Angrath's Marauders", 4, 4, CardColor.RED,
                    new DoubleControllerDamageEffect(null, true)));

            Card greenSpell = new Card();
            greenSpell.setName("Giant Growth");
            greenSpell.setColors(List.of(CardColor.GREEN));
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, greenSpell, player1Id, "Giant Growth",
                    new ArrayList<>());

            assertThat(multiplierFor(entry)).isEqualTo(2);
        }

        @Test
        @DisplayName("returns 2 from a turn-scoped controller doubling for combat and noncombat")
        void returnsTwoFromTurnScopedDoubling() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1Id,
                    new DoubleControllerDamageEffect(null, true), player1Id, Duration.UNTIL_END_OF_TURN));

            assertThat(combatMultiplier(player1Id, player2Id)).isEqualTo(2);

            Card redSpell = new Card();
            redSpell.setName("Shock");
            redSpell.setColors(List.of(CardColor.RED));
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, redSpell, player1Id, "Shock",
                    new ArrayList<>());
            assertThat(multiplierFor(entry)).isEqualTo(2);
            StackEntry opponentsEntry = new StackEntry(StackEntryType.INSTANT_SPELL, redSpell, player2Id, "Shock",
                    new ArrayList<>());
            assertThat(DamageEffects.product(
                    gqs.damageModifiers().getDealingSourceDamageMultipliers(gd, opponentsEntry, null, player1Id))).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("source combat damage multipliers")
    class SourceCombatDamageMultiplier {

        @Test
        @DisplayName("limits self combat doubling to player damage")
        void limitsSelfCombatDoublingToPlayerDamage() {
            Permanent source = addPermanent(player1Id,
                    createCreatureWithStaticEffect("Charging Tuskodon", 4, 4, CardColor.RED,
                            new DoubleDamageFromCreaturesEffect(Subjects.source()).onlyDoubling(
                                    DoubleDamageFromCreaturesEffect.DamageScope.COMBAT_TO_PLAYERS)));
            Permanent creatureTarget = addPermanent(player2Id, createCreature("Creature", 5, 5, CardColor.GREEN));

            assertThat(DamageEffects.product(gqs.damageModifiers().getCombatSourceDamageMultipliers(gd, source, null, player2Id))).isEqualTo(2);
            assertThat(DamageEffects.product(gqs.damageModifiers().getCombatSourceDamageMultipliers(gd, source, creatureTarget, null))).isEqualTo(1);
            StackEntry ability = TestStackDoor.triggered(source.getCard(), player1Id, "Its ability",
                    new ArrayList<>(), null, source.getId());
            assertThat(DamageEffects.product(gqs.damageModifiers().getDealingSourceDamageMultipliers(gd, ability, null, player2Id)))
                    .isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("floating multipliers of the damage sources deal")
    class FloatingSourceDamageMultipliers {

        private void floatOnEveryPlayer(UUID controllerId, MultiplyDamageFromSourcesEffect effect) {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, controllerId, effect, null,
                    effect.duration()));
        }

        private void floatOnPermanent(UUID controllerId, MultiplyDamageFromSourcesEffect effect, Permanent permanent) {
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Test", null, controllerId, effect,
                    permanent.getId(), effect.duration()));
        }

        @Test
        @DisplayName("A rule over every creature doubles combat damage any creature deals to a creature only")
        void ruleOverCreaturesDoublesCombatDamageToCreatures() {
            floatOnEveryPlayer(player1Id, MultiplyDamageFromSourcesEffect.doubling(Subjects.allCreatures())
                    .combatDamageOnly().onlyTo(null, Subjects.allCreatures()));
            Permanent opponentsCreature = addPermanent(player2Id, createCreature("Bears", 2, 2, CardColor.GREEN));
            Permanent yourCreature = addPermanent(player1Id, createCreature("Spider", 2, 4, CardColor.GREEN));
            Permanent planeswalker = addPermanent(player1Id, createPlaneswalker("Walker"));

            assertThat(DamageEffects.product(gqs.damageModifiers().getCombatSourceDamageMultipliers(gd, opponentsCreature, yourCreature, null))).isEqualTo(2);
            assertThat(DamageEffects.product(gqs.damageModifiers().getCombatSourceDamageMultipliers(gd, yourCreature, opponentsCreature, null))).isEqualTo(2);
            assertThat(DamageEffects.product(gqs.damageModifiers().getCombatSourceDamageMultipliers(gd, opponentsCreature, null, player1Id))).isEqualTo(1);
            assertThat(DamageEffects.product(gqs.damageModifiers().getCombatSourceDamageMultipliers(gd, opponentsCreature, planeswalker, null))).isEqualTo(1);
        }

        @Test
        @DisplayName("A rule over every creature judges its sources as the damage is dealt, not as it began")
        void ruleOverCreaturesSkipsANoncreatureSource() {
            floatOnEveryPlayer(player1Id, MultiplyDamageFromSourcesEffect.doubling(Subjects.allCreatures())
                    .combatDamageOnly().onlyTo(null, Subjects.allCreatures()));
            Permanent artifact = addPermanent(player2Id, createArtifact("Relic"));
            Permanent creature = addPermanent(player1Id, createCreature("Bears", 2, 2, CardColor.GREEN));

            assertThat(DamageEffects.product(gqs.damageModifiers().getCombatSourceDamageMultipliers(gd, artifact, creature, null))).isEqualTo(1);
        }

        @Test
        @DisplayName("A combat-only multiplier does not multiply noncombat damage")
        void combatOnlyMultiplierSkipsNoncombatDamage() {
            Permanent source = addPermanent(player1Id, createCreature("Source", 2, 2, CardColor.RED));
            floatOnPermanent(player1Id, MultiplyDamageFromSourcesEffect.multiplying(Subjects.target(), 3)
                    .combatDamageOnly(), source);
            StackEntry entry = TestStackDoor.triggered(source.getCard(), player1Id, "Source ability",
                    new ArrayList<>(), null, source.getId());

            assertThat(DamageEffects.product(gqs.damageModifiers().getCombatSourceDamageMultipliers(gd, source, null, player2Id))).isEqualTo(3);
            assertThat(DamageEffects.product(gqs.damageModifiers().getDealingSourceDamageMultipliers(gd, entry, null, player2Id)))
                    .isEqualTo(1);
        }

        @Test
        @DisplayName("\"One of your opponents\" is judged from the multiplier's controller, not the source's")
        void opponentsAreTheMultiplierControllers() {
            Permanent opponentsCreature = addPermanent(player2Id, createCreature("Bears", 2, 2, CardColor.GREEN));
            floatOnPermanent(player1Id, MultiplyDamageFromSourcesEffect.multiplying(Subjects.target(), 3)
                    .combatDamageOnly().onlyTo(Subjects.eachOpponent(), null).untilYourNextTurn(), opponentsCreature);

            assertThat(DamageEffects.product(gqs.damageModifiers().getCombatSourceDamageMultipliers(gd, opponentsCreature, null, player1Id))).isEqualTo(1);
            assertThat(DamageEffects.product(gqs.damageModifiers().getCombatSourceDamageMultipliers(gd, opponentsCreature, null, player2Id))).isEqualTo(3);
        }

        @Test
        @DisplayName("A multiplier only to players leaves noncombat damage to a permanent alone")
        void playerOnlyMultiplierSkipsNoncombatDamageToPermanents() {
            Permanent source = addPermanent(player1Id, createCreature("Source", 2, 2, CardColor.RED));
            Permanent creature = addPermanent(player2Id, createCreature("Bears", 2, 2, CardColor.GREEN));
            floatOnPermanent(player1Id, MultiplyDamageFromSourcesEffect.doubling(Subjects.target())
                    .onlyTo(Subjects.eachPlayer(), null), source);
            StackEntry entry = TestStackDoor.triggered(source.getCard(), player1Id, "Source ability",
                    new ArrayList<>(), null, source.getId());

            assertThat(DamageEffects.product(gqs.damageModifiers().getDealingSourceDamageMultipliers(gd, entry, null, player2Id)))
                    .isEqualTo(2);
            assertThat(DamageEffects.product(gqs.damageModifiers().getDealingSourceDamageMultipliers(gd, entry, creature, player2Id)))
                    .isEqualTo(1);
            assertThat(DamageEffects.product(gqs.damageModifiers().getExplicitSourceDamageMultipliers(gd, entry, source, creature,
                    player2Id))).isEqualTo(1);
            assertThat(DamageEffects.product(gqs.damageModifiers().getExplicitSourceDamageMultipliers(gd, entry, source, null,
                    player2Id))).isEqualTo(2);
        }

        @Test
        @DisplayName("Each floating multiplier is its own replacement effect")
        void eachFloatIsItsOwnMultiplier() {
            Permanent source = addPermanent(player1Id, createCreature("Source", 2, 2, CardColor.RED));
            floatOnPermanent(player1Id, MultiplyDamageFromSourcesEffect.doubling(Subjects.target()), source);
            floatOnPermanent(player2Id, MultiplyDamageFromSourcesEffect.doubling(Subjects.target()), source);

            List<DamageModifiers.DamageMultiplier> multipliers =
                    gqs.damageModifiers().getCombatSourceDamageMultipliers(gd, source, null, player2Id);

            assertThat(multipliers).extracting(DamageModifiers.DamageMultiplier::factor).containsExactly(2, 2);
        }
    }

    @Nested
    @DisplayName("getControllerDamageBonus")
    class ControllerDamageBonus {

        @Test
        @DisplayName("returns 0 by default")
        void returnsZeroByDefault() {
            Card redSpell = new Card();
            redSpell.setName("Shock");
            redSpell.setColors(List.of(CardColor.RED));
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, redSpell, player1Id, "Shock",
                    new ArrayList<>());

            assertThat(DamageEffects.total(gqs.damageModifiers().getDealingSourceDamageBonuses(gd, entry))).isZero();
        }

        @Test
        @DisplayName("returns amount when filter matches")
        void returnsAmountWhenFilterMatches() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Gauntlet", 0, 0, CardColor.RED,
                    new AdditionalControllerDamageEffect(2,
                            new StackEntryAllOfPredicate(List.of(
                                    new StackEntryTypeInPredicate(Set.of(StackEntryType.INSTANT_SPELL, StackEntryType.SORCERY_SPELL)),
                                    new StackEntryColorInPredicate(Set.of(CardColor.RED))
                            )))));

            Card redSpell = new Card();
            redSpell.setName("Shock");
            redSpell.setColors(List.of(CardColor.RED));
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, redSpell, player1Id, "Shock",
                    new ArrayList<>());

            assertThat(DamageEffects.total(gqs.damageModifiers().getDealingSourceDamageBonuses(gd, entry))).isEqualTo(2);
        }

        @Test
        @DisplayName("returns 0 when filter does not match")
        void returnsZeroWhenFilterDoesNotMatch() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Gauntlet", 0, 0, CardColor.RED,
                    new AdditionalControllerDamageEffect(2,
                            new StackEntryColorInPredicate(Set.of(CardColor.RED)))));

            Card greenSpell = new Card();
            greenSpell.setName("Giant Growth");
            greenSpell.setColors(List.of(CardColor.GREEN));
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, greenSpell, player1Id, "Giant Growth",
                    new ArrayList<>());

            assertThat(DamageEffects.total(gqs.damageModifiers().getDealingSourceDamageBonuses(gd, entry))).isZero();
        }

        @Test
        @DisplayName("does not affect opponent")
        void doesNotAffectOpponent() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Gauntlet", 0, 0, CardColor.RED,
                    new AdditionalControllerDamageEffect(2, null)));

            Card redSpell = new Card();
            redSpell.setName("Shock");
            redSpell.setColors(List.of(CardColor.RED));
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, redSpell, player2Id, "Shock",
                    new ArrayList<>());

            assertThat(DamageEffects.total(gqs.damageModifiers().getDealingSourceDamageBonuses(gd, entry))).isZero();
        }

        @Test
        @DisplayName("two effects stack additively")
        void twoEffectsStackAdditively() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Gauntlet", 0, 0, CardColor.RED,
                    new AdditionalControllerDamageEffect(2, null)));
            addPermanent(player1Id, createCreatureWithStaticEffect("Gauntlet", 0, 0, CardColor.RED,
                    new AdditionalControllerDamageEffect(2, null)));

            Card redSpell = new Card();
            redSpell.setName("Shock");
            redSpell.setColors(List.of(CardColor.RED));
            StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, redSpell, player1Id, "Shock",
                    new ArrayList<>());

            assertThat(DamageEffects.total(gqs.damageModifiers().getDealingSourceDamageBonuses(gd, entry))).isEqualTo(4);
        }

        @Test
        @DisplayName("another-source effects exclude their carrying permanent")
        void excludesCarryingPermanentWhenAnotherSourceOnly() {
            Permanent torWauki = addPermanent(player1Id, createCreatureWithStaticEffect(
                    "Tor Wauki", 3, 3, CardColor.RED,
                    new AdditionalControllerDamageEffect(1, null, true)));
            Card ability = new Card();
            ability.setName("Tor Wauki's ability");
            StackEntry entry = TestStackDoor.triggered(ability, player1Id,
                    "Tor Wauki's ability", new ArrayList<>(), null, torWauki.getId());

            assertThat(DamageEffects.total(gqs.damageModifiers().getDealingSourceDamageBonuses(gd, entry))).isZero();
        }

        @Test
        @DisplayName("another-source effects still apply to a different source")
        void appliesToDifferentSourceWhenAnotherSourceOnly() {
            addPermanent(player1Id, createCreatureWithStaticEffect(
                    "Tor Wauki", 3, 3, CardColor.RED,
                    new AdditionalControllerDamageEffect(1, null, true)));
            Card ability = new Card();
            ability.setName("Shock's ability");
            StackEntry entry = TestStackDoor.triggered(ability, player1Id,
                    "Shock's ability", new ArrayList<>(), null, UUID.randomUUID());

            assertThat(DamageEffects.total(gqs.damageModifiers().getDealingSourceDamageBonuses(gd, entry))).isEqualTo(1);
        }
    }

    @Nested
    @DisplayName("isEnchanted")
    class IsEnchanted {

        @Test
        @DisplayName("returns false when no aura attached")
        void returnsFalseWhenNoAura() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.isEnchanted(gd, perm)).isFalse();
        }

        @Test
        @DisplayName("returns true when aura is attached")
        void returnsTrueWithAura() {
            Permanent creature = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            Permanent aura = addPermanent(player1Id, createAura("Heart of Light", PreventDamageEffect.dealtBy(new PermanentIsHostOfSourceAuraPredicate())));
            aura.setAttachedTo(creature.getId());

            assertThat(gqs.isEnchanted(gd, creature)).isTrue();
        }

        @Test
        @DisplayName("returns false when non-aura attachment (equipment)")
        void returnsFalseWithEquipment() {
            Permanent creature = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            Permanent equipment = addPermanent(player1Id, createArtifact("Some Equipment"));
            equipment.setAttachedTo(creature.getId());

            assertThat(gqs.isEnchanted(gd, creature)).isFalse();
        }
    }

    @Nested
    @DisplayName("resolved \"can't be sacrificed\" rules")
    class ResolvedSacrificeRules {

        @Test
        @DisplayName("bind whoever controls the permanent, even after it loses all abilities")
        void bindEverybody() {
            Permanent creature = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            gd.addEffectOnPermanent("Rule", null, player2Id, new CantBeSacrificedEffect(), creature.getId(),
                    Duration.UNTIL_END_OF_TURN);
            gd.addEffectOnPermanent("Loss", null, player2Id, new LosesAllAbilitiesEffect(Subjects.target()),
                    creature.getId(), Duration.UNTIL_END_OF_TURN);

            assertThat(gqs.cantBeSacrificed(gd, creature)).isTrue();
            assertThat(gqs.floatingRestrictionAttributions(gd, creature)).hasSize(1);
        }

        @Test
        @DisplayName("\"you can't sacrifice it\" binds only the effect's controller, so the permanent's view doesn't show it")
        void youBindsTheEffectsController() {
            Permanent own = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            Permanent other = addPermanent(player2Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            for (Permanent creature : List.of(own, other)) {
                gd.addEffectOnPermanent("Rule", null, player1Id, new CantBeSacrificedEffect(Subjects.you()),
                        creature.getId(), Duration.UNTIL_END_OF_TURN);
            }

            assertThat(gqs.cantBeSacrificed(gd, own)).isTrue();
            assertThat(gqs.cantBeSacrificed(gd, other)).isFalse();
            assertThat(gqs.floatingRestrictionAttributions(gd, own)).isEmpty();
        }
    }

    @Nested
    @DisplayName("attached permanent restrictions")
    class AttachedPermanentRestrictions {

        @Test
        @DisplayName("restrict the permanent the Aura is attached to, not the Aura itself")
        void restrictTheAttachedPermanentOnly() {
            Permanent creature = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            Permanent aura = addPermanent(player1Id, createAura("Restricting Aura",
                    new AttachedPermanentRestrictionEffect(new CantBeSacrificedEffect()),
                    new AttachedPermanentRestrictionEffect(new CantBecomeSuspectedEffect()),
                    new AttachedPermanentRestrictionEffect(TargetingRestrictionEffect.spells())));
            aura.setAttachedTo(creature.getId());

            assertThat(gqs.cantBeSacrificed(gd, creature)).isTrue();
            assertThat(gqs.cantBecomeSuspected(gd, creature)).isTrue();
            assertThat(gqs.hasAttachedPermanentRestriction(gd, creature,
                    TargetingRestrictionEffect.class::isInstance)).isTrue();
            assertThat(gqs.cantBeSacrificed(gd, aura)).isFalse();
            assertThat(gqs.cantBecomeSuspected(gd, aura)).isFalse();
            assertThat(gqs.hasAttachedPermanentRestriction(gd, aura,
                    TargetingRestrictionEffect.class::isInstance)).isFalse();
        }

        @Test
        @DisplayName("an unattached Aura restricts nothing")
        void unattachedAuraRestrictsNothing() {
            Permanent creature = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            addPermanent(player1Id, createAura("Restricting Aura",
                    new AttachedPermanentRestrictionEffect(new CantBeSacrificedEffect())));

            assertThat(gqs.cantBeSacrificed(gd, creature)).isFalse();
        }

        @Test
        @DisplayName("can't be enchanted by other Auras doesn't stop the imposing Aura itself")
        void otherAurasRestrictionExemptsTheImposingAura() {
            Permanent creature = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            Permanent aura = addPermanent(player1Id, createAura("Anti-Magic Aura",
                    new AttachedPermanentRestrictionEffect(new CantBeEnchantedByOtherAurasEffect())));
            aura.setAttachedTo(creature.getId());
            Card otherAura = createAura("Holy Strength");

            assertThat(gqs.cantBeEnchantedByAura(gd, creature, aura.getCard().getId())).isFalse();
            assertThat(gqs.cantBeEnchantedByAura(gd, creature, otherAura.getId())).isTrue();
            assertThat(gqs.cantBeEnchantedByOtherAuras(gd, creature)).isTrue();
            assertThat(gqs.cantBeEnchantedByOtherAurasRemovingExisting(gd, creature, aura.getCard().getId())).isFalse();
            assertThat(gqs.cantBeEnchantedByOtherAurasRemovingExisting(gd, creature, otherAura.getId())).isTrue();
        }
    }

    // ===== hasAuraWithEffect =====

    @Nested
    @DisplayName("hasAuraWithEffect")
    class HasAuraWithEffect {

        @Test
        @DisplayName("returns true when aura with matching effect is attached")
        void returnsTrueWithMatchingEffect() {
            Permanent creature = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            Permanent aura = addPermanent(player1Id, createAura("Heart of Light", PreventDamageEffect.dealtBy(new PermanentIsHostOfSourceAuraPredicate())));
            aura.setAttachedTo(creature.getId());

            assertThat(gqs.hasAuraWithEffect(gd, creature, PreventDamageEffect.class)).isTrue();
        }

        @Test
        @DisplayName("returns false when no attachment")
        void returnsFalseWhenNoAttachment() {
            Permanent creature = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(gqs.hasAuraWithEffect(gd, creature, PreventDamageEffect.class)).isFalse();
        }

        @Test
        @DisplayName("returns false when attached permanent has different effect")
        void returnsFalseWithDifferentEffect() {
            Permanent creature = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            Permanent aura = addPermanent(player1Id, createAura("Heart of Light", PreventDamageEffect.dealtBy(new PermanentIsHostOfSourceAuraPredicate())));
            aura.setAttachedTo(creature.getId());

            assertThat(gqs.hasAuraWithEffect(gd, creature, CantBeBlockedEffect.class)).isFalse();
        }

        @Test
        @DisplayName("unwraps EnchantedPermanentConditionalEffect when predicate matches")
        void unwrapsEnchantedPermanentConditionalWhenPredicateMatches() {
            Permanent creature = addPermanent(player1Id, createCreatureWithSubtypes("Honor Guard", 1, 1, CardColor.WHITE, List.of(CardSubtype.HUMAN)));
            Permanent aura = addPermanent(player1Id, createAura("Bonds of Faith",
                    new EnchantedPermanentConditionalEffect(
                            new PermanentHasSubtypePredicate(CardSubtype.HUMAN),
                            PreventDamageEffect.dealtBy(new PermanentIsHostOfSourceAuraPredicate()),
                            new EnchantedCreatureCantAttackOrBlockEffect())));
            aura.setAttachedTo(creature.getId());

            assertThat(gqs.hasAuraWithEffect(gd, creature, PreventDamageEffect.class)).isTrue();
            assertThat(gqs.hasAuraWithEffect(gd, creature, EnchantedCreatureCantAttackOrBlockEffect.class)).isFalse();
        }

        @Test
        @DisplayName("unwraps EnchantedPermanentConditionalEffect when predicate does not match")
        void unwrapsEnchantedPermanentConditionalWhenPredicateDoesNotMatch() {
            Permanent creature = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            Permanent aura = addPermanent(player1Id, createAura("Bonds of Faith",
                    new EnchantedPermanentConditionalEffect(
                            new PermanentHasSubtypePredicate(CardSubtype.HUMAN),
                            PreventDamageEffect.dealtBy(new PermanentIsHostOfSourceAuraPredicate()),
                            new EnchantedCreatureCantAttackOrBlockEffect())));
            aura.setAttachedTo(creature.getId());

            assertThat(gqs.hasAuraWithEffect(gd, creature, PreventDamageEffect.class)).isFalse();
            assertThat(gqs.hasAuraWithEffect(gd, creature, EnchantedCreatureCantAttackOrBlockEffect.class)).isTrue();
        }

        @Test
        @DisplayName("predicate overload distinguishes the halves of a parameterized effect")
        void predicateOverloadInspectsEffectComponents() {
            Permanent creature = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            Permanent aura = addPermanent(player1Id, createAura("Forced Worship",
                    new EnchantedCreatureCantAttackOrBlockEffect(true, false)));
            aura.setAttachedTo(creature.getId());

            assertThat(gqs.hasAuraWithEffect(gd, creature,
                    e -> e instanceof EnchantedCreatureCantAttackOrBlockEffect r && r.preventsAttacking())).isTrue();
            assertThat(gqs.hasAuraWithEffect(gd, creature,
                    e -> e instanceof EnchantedCreatureCantAttackOrBlockEffect r && r.preventsBlocking())).isFalse();
            // the class-keyed overload still matches either half
            assertThat(gqs.hasAuraWithEffect(gd, creature, EnchantedCreatureCantAttackOrBlockEffect.class)).isTrue();
        }

        @Test
        @DisplayName("predicate overload still unwraps EnchantedPermanentConditionalEffect")
        void predicateOverloadUnwrapsConditional() {
            Permanent creature = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            Permanent aura = addPermanent(player1Id, createAura("Bonds of Faith",
                    new EnchantedPermanentConditionalEffect(
                            new PermanentHasSubtypePredicate(CardSubtype.HUMAN),
                            PreventDamageEffect.dealtBy(new PermanentIsHostOfSourceAuraPredicate()),
                            new EnchantedCreatureCantAttackOrBlockEffect())));
            aura.setAttachedTo(creature.getId());

            assertThat(gqs.hasAuraWithEffect(gd, creature,
                    e -> e instanceof EnchantedCreatureCantAttackOrBlockEffect r && r.preventsBlocking())).isTrue();
        }

        @Test
        @DisplayName("passes Aura source context to controller-relative conditional predicates")
        void conditionalPredicateUsesAuraController() {
            var controllerFilter = new PermanentControllerControlsPermanentPredicate(
                    new PermanentIsSourcePermanentPredicate());

            Permanent controlledCreature = addPermanent(player1Id,
                    createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            Permanent controlledAura = addPermanent(player1Id, createAura("Mishra's Domination",
                    new EnchantedPermanentConditionalEffect(
                            controllerFilter,
                            new StaticBoostEffect(2, 2, Subjects.attachedCreature()),
                            new CantBlockEffect())));
            controlledAura.setAttachedTo(controlledCreature.getId());

            assertThat(gqs.hasAuraWithEffect(gd, controlledCreature, StaticBoostEffect.class)).isTrue();
            assertThat(gqs.hasAuraWithEffect(gd, controlledCreature, CantBlockEffect.class)).isFalse();

            Permanent opponentCreature = addPermanent(player2Id,
                    createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            Permanent opponentAura = addPermanent(player1Id, createAura("Mishra's Domination",
                    new EnchantedPermanentConditionalEffect(
                            controllerFilter,
                            new StaticBoostEffect(2, 2, Subjects.attachedCreature()),
                            new CantBlockEffect())));
            opponentAura.setAttachedTo(opponentCreature.getId());

            assertThat(gqs.hasAuraWithEffect(gd, opponentCreature, StaticBoostEffect.class)).isFalse();
            assertThat(gqs.hasAuraWithEffect(gd, opponentCreature, CantBlockEffect.class)).isTrue();
        }

        @Test
        @DisplayName("unwraps ConditionalEffect when its condition is met")
        void predicateOverloadUnwrapsGenericConditionalEffect() {
            Permanent creature = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            Permanent aura = addPermanent(player1Id, createAura("Kirtar's Desire",
                    new ConditionalEffect(Conditions.cardsInGraveyardAtLeast(7),
                            new EnchantedCreatureCantAttackOrBlockEffect(false, true))));
            aura.setAttachedTo(creature.getId());
            when(conditionEvaluationService.isMet(any(), any(), any())).thenReturn(true);

            assertThat(gqs.hasAuraWithEffect(gd, creature,
                    e -> e instanceof EnchantedCreatureCantAttackOrBlockEffect r && r.preventsBlocking())).isTrue();
        }
    }

    // ===== sourceHasKeyword =====

    @Nested
    @DisplayName("sourceHasKeyword")
    class SourceHasKeyword {

        @Test
        @DisplayName("uses explicit source when provided")
        void usesExplicitSource() {
            Permanent explicitSource = addPermanent(player1Id, createMirranCrusader());
            StackEntry entry = TestStackDoor.triggered(createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)), player1Id,
                    "Test", List.of());

            assertThat(gqs.sourceHasKeyword(gd, entry, explicitSource, Keyword.DOUBLE_STRIKE)).isTrue();
        }

        @Test
        @DisplayName("falls back to entry source when no explicit source")
        void fallsBackToEntrySource() {
            Permanent source = addPermanent(player1Id, createMirranCrusader());
            StackEntry entry = TestStackDoor.triggered(createMirranCrusader(), player1Id,
                    "Test", List.of(), null, source.getId());

            assertThat(gqs.sourceHasKeyword(gd, entry, null, Keyword.DOUBLE_STRIKE)).isTrue();
        }

        @Test
        @DisplayName("returns false when entry source permanent lacks keyword")
        void returnsFalseWhenEntrySourceLacksKeyword() {
            Permanent source = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            StackEntry entry = TestStackDoor.triggered(createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)), player1Id,
                    "Test", List.of(), null, source.getId());

            assertThat(gqs.sourceHasKeyword(gd, entry, null, Keyword.FLYING)).isFalse();
        }

        @Test
        @DisplayName("a source that left has the damage keyword of its counter only if it had it as it left")
        void departedSourceAnswersFromTheKeywordsItHadAsItLeft() {
            Permanent source = new Permanent(createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            source.setCounterCount(CounterType.LIFELINK, 1);
            StackEntry entry = TestStackDoor.triggered(source.getCard(), player1Id, "Test", List.of());

            source.setLastKnownKeywords(Set.of());
            assertThat(gqs.hasKeyword(gd, source, Keyword.LIFELINK)).isFalse();
            assertThat(gqs.sourceHasKeyword(gd, entry, source, Keyword.LIFELINK)).isFalse();

            source.setLastKnownKeywords(Set.of(Keyword.LIFELINK));
            assertThat(gqs.hasKeyword(gd, source, Keyword.LIFELINK)).isTrue();
            assertThat(gqs.sourceHasKeyword(gd, entry, source, Keyword.LIFELINK)).isTrue();
        }

        @Test
        @DisplayName("returns false when no source permanent")
        void returnsFalseWhenNoSource() {
            StackEntry entry = TestStackDoor.triggered(createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)), player1Id,
                    "Test", List.of());

            assertThat(gqs.sourceHasKeyword(gd, entry, null, Keyword.FLYING)).isFalse();
        }
    }

    // ===== countControlledSubtypePermanents =====

    @Nested
    @DisplayName("countControlledSubtypePermanents")
    class CountControlledSubtypePermanents {

        @Test
        @DisplayName("returns 0 for empty battlefield")
        void returnsZeroForEmptyBattlefield() {
            assertThat(gqs.countControlledSubtypePermanents(gd, player1Id, CardSubtype.ELF)).isEqualTo(0);
        }

        @Test
        @DisplayName("counts permanents with matching subtype")
        void countsMatchingSubtype() {
            Card elf1 = createCreature("Elf 1", 1, 1, CardColor.GREEN);
            elf1.setSubtypes(List.of(CardSubtype.ELF));
            Card elf2 = createCreature("Elf 2", 2, 2, CardColor.GREEN);
            elf2.setSubtypes(List.of(CardSubtype.ELF));
            Card nonElf = createCreature("Bear", 2, 2, CardColor.GREEN);
            nonElf.setSubtypes(List.of(CardSubtype.BEAR));

            addPermanent(player1Id, elf1);
            addPermanent(player1Id, elf2);
            addPermanent(player1Id, nonElf);

            assertThat(gqs.countControlledSubtypePermanents(gd, player1Id, CardSubtype.ELF)).isEqualTo(2);
        }

        @Test
        @DisplayName("does not count opponent's permanents")
        void doesNotCountOpponent() {
            Card elf = createCreature("Elf", 1, 1, CardColor.GREEN);
            elf.setSubtypes(List.of(CardSubtype.ELF));
            addPermanent(player2Id, elf);

            assertThat(gqs.countControlledSubtypePermanents(gd, player1Id, CardSubtype.ELF)).isEqualTo(0);
        }
    }

    @Nested
    @DisplayName("canActivateManaAbility")
    class CanActivateManaAbility {

        @Test
        @DisplayName("returns true when no locks are on the battlefield")
        void returnsTrue_whenNoLocks() {
            Card artifactCard = createArtifact("Leaden Myr");
            artifactCard.setAdditionalTypes(EnumSet.of(CardType.CREATURE));
            Permanent myr = addPermanent(player1Id, artifactCard);

            assertThat(gqs.canActivateManaAbility(gd, myr)).isTrue();
        }

        @Test
        @DisplayName("returns false when Stony Silence locks artifact mana abilities")
        void returnsFalse_whenStonySilenceLocks() {
            // Stony Silence on opponent's battlefield
            Card stonySilence = createEnchantmentWithStaticEffect("Stony Silence",
                    new ActivatedAbilitiesOfMatchingPermanentsCantBeActivatedEffect(new PermanentIsArtifactPredicate()));
            addPermanent(player2Id, stonySilence);

            // Artifact creature on player1's battlefield
            Card myrCard = createArtifactCreature("Leaden Myr", 1, 1, List.of(CardSubtype.MYR));
            Permanent myr = addPermanent(player1Id, myrCard);

            assertThat(gqs.canActivateManaAbility(gd, myr)).isFalse();
        }

        @Test
        @DisplayName("returns true for non-artifact when Stony Silence is present")
        void returnsTrue_forNonArtifactUnderStonySilence() {
            Card stonySilence = createEnchantmentWithStaticEffect("Stony Silence",
                    new ActivatedAbilitiesOfMatchingPermanentsCantBeActivatedEffect(new PermanentIsArtifactPredicate()));
            addPermanent(player2Id, stonySilence);

            Card landCard = createLand("Forest");
            Permanent forest = addPermanent(player1Id, landCard);

            assertThat(gqs.canActivateManaAbility(gd, forest)).isTrue();
        }

        @Test
        @DisplayName("returns false when chosen-name lock blocks mana abilities")
        void returnsFalse_whenChosenNameLockBlocksMana() {
            // Phyrexian Revoker names "Leaden Myr" and blocks mana abilities
            Card revoker = createCreatureWithStaticEffect("Phyrexian Revoker", 2, 1, null,
                    new ActivatedAbilitiesOfChosenNameCantBeActivatedEffect(true));
            Permanent revokerPerm = addPermanent(player2Id, revoker);
            revokerPerm.setChosenName("Leaden Myr");

            Card myrCard = createArtifactCreature("Leaden Myr", 1, 1, List.of(CardSubtype.MYR));
            Permanent myr = addPermanent(player1Id, myrCard);

            assertThat(gqs.canActivateManaAbility(gd, myr)).isFalse();
        }

        @Test
        @DisplayName("returns true when chosen-name lock does not block mana abilities")
        void returnsTrue_whenChosenNameLockDoesNotBlockMana() {
            // Pithing Needle names "Leaden Myr" but does NOT block mana abilities
            Card needle = createEnchantmentWithStaticEffect("Pithing Needle",
                    new ActivatedAbilitiesOfChosenNameCantBeActivatedEffect(false));
            Permanent needlePerm = addPermanent(player2Id, needle);
            needlePerm.setChosenName("Leaden Myr");

            Card myrCard = createArtifactCreature("Leaden Myr", 1, 1, List.of(CardSubtype.MYR));
            Permanent myr = addPermanent(player1Id, myrCard);

            assertThat(gqs.canActivateManaAbility(gd, myr)).isTrue();
        }

        @Test
        @DisplayName("returns true when chosen-name lock names a different card")
        void returnsTrue_whenChosenNameDoesNotMatch() {
            Card revoker = createCreatureWithStaticEffect("Phyrexian Revoker", 2, 1, null,
                    new ActivatedAbilitiesOfChosenNameCantBeActivatedEffect(true));
            Permanent revokerPerm = addPermanent(player2Id, revoker);
            revokerPerm.setChosenName("Sol Ring");

            Card myrCard = createArtifactCreature("Leaden Myr", 1, 1, List.of(CardSubtype.MYR));
            Permanent myr = addPermanent(player1Id, myrCard);

            assertThat(gqs.canActivateManaAbility(gd, myr)).isTrue();
        }

        @Test
        @DisplayName("returns false when own Stony Silence locks own artifacts")
        void returnsFalse_whenOwnStonySilenceLocks() {
            // Stony Silence on same player's battlefield still locks
            Card stonySilence = createEnchantmentWithStaticEffect("Stony Silence",
                    new ActivatedAbilitiesOfMatchingPermanentsCantBeActivatedEffect(new PermanentIsArtifactPredicate()));
            addPermanent(player1Id, stonySilence);

            Card myrCard = createArtifactCreature("Leaden Myr", 1, 1, List.of(CardSubtype.MYR));
            Permanent myr = addPermanent(player1Id, myrCard);

            assertThat(gqs.canActivateManaAbility(gd, myr)).isFalse();
        }

        @Test
        @DisplayName("returns false when the permanent loses all abilities until end of turn")
        void returnsFalse_whenLosesAllAbilitiesUntilEndOfTurn() {
            Card myrCard = createArtifactCreature("Alloy Myr", 2, 2, List.of(CardSubtype.MYR));
            Permanent myr = addPermanent(player1Id, myrCard);
            PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, myr);

            assertThat(gqs.canActivateManaAbility(gd, myr)).isFalse();
        }

        @Test
        @DisplayName("returns true when the permanent has not lost its abilities")
        void returnsTrue_whenLosesAllAbilitiesNotSet() {
            Card myrCard = createArtifactCreature("Alloy Myr", 2, 2, List.of(CardSubtype.MYR));
            Permanent myr = addPermanent(player1Id, myrCard);

            assertThat(gqs.canActivateManaAbility(gd, myr)).isTrue();
        }

        @Test
        @DisplayName("returns false when static LosesAllAbilitiesEffect applies via aura")
        void returnsFalse_whenStaticLosesAllAbilitiesFromAura() {
            Card myrCard = createArtifactCreature("Alloy Myr", 2, 2, List.of(CardSubtype.MYR));
            Permanent myr = addPermanent(player1Id, myrCard);

            // Deep Freeze-style aura that removes all abilities
            LosesAllAbilitiesEffect loseAll = new LosesAllAbilitiesEffect(Subjects.attachedCreature());
            Card auraCard = createAura("Deep Freeze", loseAll);
            // Stub the static handler to mimic real LosesAllAbilitiesEffectHandler behavior:
            // the enchanted creature loses all abilities (resolved via the CR 613 layered pass).
            when(staticEffectRegistry.getHandler(loseAll)).thenReturn((ctx, eff, acc) -> {
                if (ctx.source().isAttached()
                        && ctx.source().getAttachedTo().equals(ctx.target().getId())) {
                    acc.setLosesAllAbilities(true);
                }
            });
            Permanent aura = addPermanent(player1Id, auraCard);
            aura.setAttachedTo(myr.getId());

            assertThat(gqs.canActivateManaAbility(gd, myr)).isFalse();
        }

        @Test
        @DisplayName("returns false when an Aura prevents activating tap abilities")
        void returnsFalse_whenAuraLocksTapAbilities() {
            Card myrCard = createArtifactCreature("Plague Myr", 1, 1, List.of(CardSubtype.MYR));
            Permanent myr = addPermanent(player1Id, myrCard);

            Card auraCard = createAura("Serra Bestiary",
                    new MatchingPermanentsCantActivateTapAbilitiesEffect(Subjects.attachedCreature()));
            Permanent aura = addPermanent(player2Id, auraCard);
            aura.setAttachedTo(myr.getId());

            assertThat(gqs.canActivateManaAbility(gd, myr)).isFalse();
        }

        @Test
        @DisplayName("inside one query scope, Stony Silence locks each artifact and no land, whichever is judged first")
        void scopedStonySilenceLocksOnlyArtifacts() {
            addPermanent(player2Id, createEnchantmentWithStaticEffect("Stony Silence",
                    new ActivatedAbilitiesOfMatchingPermanentsCantBeActivatedEffect(new PermanentIsArtifactPredicate())));
            Permanent forest = addPermanent(player1Id, createLand("Forest"));
            Permanent myr = addPermanent(player1Id, createArtifactCreature("Leaden Myr", 1, 1, List.of(CardSubtype.MYR)));
            Permanent otherMyr = addPermanent(player2Id, createArtifactCreature("Silver Myr", 1, 1, List.of(CardSubtype.MYR)));

            List<Boolean> answers = gqs.withQueryScope(gd, () -> List.of(
                    gqs.canActivateManaAbility(gd, forest),
                    gqs.canActivateManaAbility(gd, myr),
                    gqs.canActivateManaAbility(gd, otherMyr),
                    gqs.canActivateManaAbility(gd, forest)));

            assertThat(answers).containsExactly(true, false, false, true);
        }

        @Test
        @DisplayName("inside one query scope, a chosen-name lock blocks only the named permanent")
        void scopedChosenNameLockBlocksOnlyTheNamedPermanent() {
            Permanent revoker = addPermanent(player2Id, createCreatureWithStaticEffect("Phyrexian Revoker", 2, 1, null,
                    new ActivatedAbilitiesOfChosenNameCantBeActivatedEffect(true)));
            revoker.setChosenName("Leaden Myr");
            Permanent silverMyr = addPermanent(player1Id, createArtifactCreature("Silver Myr", 1, 1, List.of(CardSubtype.MYR)));
            Permanent leadenMyr = addPermanent(player1Id, createArtifactCreature("Leaden Myr", 1, 1, List.of(CardSubtype.MYR)));

            List<Boolean> answers = gqs.withQueryScope(gd, () -> List.of(
                    gqs.canActivateManaAbility(gd, silverMyr),
                    gqs.canActivateManaAbility(gd, leadenMyr)));

            assertThat(answers).containsExactly(true, false);
        }

        @Test
        @DisplayName("a conditional lock locks while its condition holds and not otherwise")
        void conditionalLockFollowsItsCondition() {
            ControllerTurn condition = new ControllerTurn();
            addPermanent(player2Id, createEnchantmentWithStaticEffect("Conditional Silence", new ConditionalEffect(
                    condition,
                    new ActivatedAbilitiesOfMatchingPermanentsCantBeActivatedEffect(new PermanentIsArtifactPredicate()))));
            Permanent myr = addPermanent(player1Id, createArtifactCreature("Leaden Myr", 1, 1, List.of(CardSubtype.MYR)));

            when(conditionEvaluationService.isMet(eq(gd), eq(condition), any())).thenReturn(false);
            assertThat(gqs.withQueryScope(gd, () -> gqs.canActivateManaAbility(gd, myr))).isTrue();

            when(conditionEvaluationService.isMet(eq(gd), eq(condition), any())).thenReturn(true);
            assertThat(gqs.withQueryScope(gd, () -> gqs.canActivateManaAbility(gd, myr))).isFalse();
        }

        @Test
        @DisplayName("a lock that enters between two query scopes locks in the second")
        void lockEnteringBetweenScopesLocksInTheNextScope() {
            Permanent myr = addPermanent(player1Id, createArtifactCreature("Leaden Myr", 1, 1, List.of(CardSubtype.MYR)));
            assertThat(gqs.withQueryScope(gd, () -> gqs.canActivateManaAbility(gd, myr))).isTrue();

            addPermanent(player2Id, createEnchantmentWithStaticEffect("Stony Silence",
                    new ActivatedAbilitiesOfMatchingPermanentsCantBeActivatedEffect(new PermanentIsArtifactPredicate())));

            assertThat(gqs.withQueryScope(gd, () -> gqs.canActivateManaAbility(gd, myr))).isFalse();
        }

        @Test
        @DisplayName("inside one query scope, a board-wide tap-ability lock blocks only matching permanents")
        void scopedTapAbilityLockBlocksOnlyMatchingPermanents() {
            addPermanent(player2Id, createEnchantmentWithStaticEffect("Tap Lock",
                    new MatchingPermanentsCantActivateTapAbilitiesEffect(new PermanentIsArtifactPredicate())));
            Permanent forest = addPermanent(player1Id, createLand("Forest"));
            Permanent myr = addPermanent(player1Id, createArtifactCreature("Leaden Myr", 1, 1, List.of(CardSubtype.MYR)));

            List<Boolean> answers = gqs.withQueryScope(gd, () -> List.of(
                    gqs.isLockedFromActivatingTapAbilities(gd, forest),
                    gqs.isLockedFromActivatingTapAbilities(gd, myr),
                    gqs.canActivateManaAbility(gd, forest),
                    gqs.canActivateManaAbility(gd, myr)));

            assertThat(answers).containsExactly(false, true, true, false);
        }

        @Test
        @DisplayName("a face-down permanent's board-wide tap-ability lock locks nothing")
        void faceDownTapAbilityLockLocksNothing() {
            Permanent lock = addPermanent(player2Id, createCreatureWithStaticEffect("Tap Lock", 2, 2, null,
                    new MatchingPermanentsCantActivateTapAbilitiesEffect(new PermanentIsArtifactPredicate())));
            Permanent myr = addPermanent(player1Id, createArtifactCreature("Leaden Myr", 1, 1, List.of(CardSubtype.MYR)));
            assertThat(gqs.isLockedFromActivatingTapAbilities(gd, myr)).isTrue();

            lock.setFaceDown(2, 2, Set.of(CardType.CREATURE));

            assertThat(gqs.isLockedFromActivatingTapAbilities(gd, myr)).isFalse();
        }
    }

    @Nested
    @DisplayName("getOverriddenLandManaColors")
    class GetOverriddenLandManaColors {

        @Test
        @DisplayName("returns nothing when land has no aura attached")
        void returnsNothing_noAura() {
            Permanent land = addPermanent(player1Id, createLand("Plains"));

            assertThat(gqs.getOverriddenLandManaColors(gd, land)).isEmpty();
        }

        @Test
        @DisplayName("returns BLACK when Evil Presence (Swamp type) is attached")
        void returnsBlack_evilPresenceAttached() {
            Permanent land = addPermanent(player1Id, createLand("Plains"));

            Card evilPresence = createAura("Evil Presence",
                    new EnchantedPermanentBecomesTypeEffect(CardSubtype.SWAMP));
            Permanent aura = addPermanent(player1Id, evilPresence);
            aura.setAttachedTo(land.getId());

            assertThat(gqs.getOverriddenLandManaColors(gd, land)).containsExactly(ManaColor.BLACK);
        }

        @Test
        @DisplayName("returns correct color for each basic land subtype override")
        void returnsCorrectColor_forEachBasicSubtype() {
            Permanent land = addPermanent(player1Id, createLand("Forest"));

            Card aura = createAura("Type Changer",
                    new EnchantedPermanentBecomesTypeEffect(CardSubtype.ISLAND));
            Permanent auraPerm = addPermanent(player1Id, aura);
            auraPerm.setAttachedTo(land.getId());
            assertThat(gqs.getOverriddenLandManaColors(gd, land)).containsExactly(ManaColor.BLUE);

            // Replace with Mountain
            aura = createAura("Type Changer 2",
                    new EnchantedPermanentBecomesTypeEffect(CardSubtype.MOUNTAIN));
            Permanent auraPerm2 = addPermanent(player1Id, aura);
            auraPerm.setAttachedTo(null); // detach old
            auraPerm2.setAttachedTo(land.getId());
            assertThat(gqs.getOverriddenLandManaColors(gd, land)).containsExactly(ManaColor.RED);
        }

        @Test
        @DisplayName("returns the chosen subtype's color for an Aura granting the chosen land type")
        void returnsChosenColor_convincingMirage() {
            Permanent land = addPermanent(player1Id, createLand("Mountain"));

            Card mirage = createAura("Convincing Mirage",
                    GrantSubtypeEffect.chosenSubtype(Subjects.attached(), true, null));
            Permanent auraPerm = addPermanent(player1Id, mirage);
            auraPerm.setAttachedTo(land.getId());
            auraPerm.setChosenSubtype(CardSubtype.PLAINS);

            assertThat(gqs.getOverriddenLandManaColors(gd, land)).containsExactly(ManaColor.WHITE);
        }

        @Test
        @DisplayName("returns nothing for an Aura granting the chosen land type with no subtype chosen")
        void returnsNothing_chosenTypeButNoSubtypeChosen() {
            Permanent land = addPermanent(player1Id, createLand("Mountain"));

            Card mirage = createAura("Convincing Mirage",
                    GrantSubtypeEffect.chosenSubtype(Subjects.attached(), true, null));
            Permanent auraPerm = addPermanent(player1Id, mirage);
            auraPerm.setAttachedTo(land.getId());
            // chosenSubtype not set

            assertThat(gqs.getOverriddenLandManaColors(gd, land)).isEmpty();
        }

        @Test
        @DisplayName("detects aura on opponent's battlefield attached to player's land")
        void detectsOpponentAura_attachedToPlayersLand() {
            Permanent land = addPermanent(player1Id, createLand("Forest"));

            Card evilPresence = createAura("Evil Presence",
                    new EnchantedPermanentBecomesTypeEffect(CardSubtype.SWAMP));
            Permanent aura = addPermanent(player2Id, evilPresence);
            aura.setAttachedTo(land.getId());

            assertThat(gqs.getOverriddenLandManaColors(gd, land)).containsExactly(ManaColor.BLACK);
        }

        @Test
        @DisplayName("returns nothing when aura is attached to a different permanent")
        void returnsNothing_auraAttachedToDifferentPermanent() {
            Permanent land = addPermanent(player1Id, createLand("Plains"));
            Permanent otherLand = addPermanent(player1Id, createLand("Forest"));

            Card evilPresence = createAura("Evil Presence",
                    new EnchantedPermanentBecomesTypeEffect(CardSubtype.SWAMP));
            Permanent aura = addPermanent(player1Id, evilPresence);
            aura.setAttachedTo(otherLand.getId());

            assertThat(gqs.getOverriddenLandManaColors(gd, land)).isEmpty();
            assertThat(gqs.getOverriddenLandManaColors(gd, otherLand)).containsExactly(ManaColor.BLACK);
        }

        @Test
        @DisplayName("of two land-type-setting auras, the later timestamp wins (CR 613.7)")
        void laterLandTypeSetterWins() {
            Permanent land = addPermanent(player1Id, createLand("Forest"));

            Permanent first = addPermanent(player1Id, createAura("Sea's Claim",
                    new EnchantedPermanentBecomesTypeEffect(CardSubtype.ISLAND)));
            first.setAttachedTo(land.getId());
            Permanent second = addPermanent(player1Id, createAura("Evil Presence",
                    new EnchantedPermanentBecomesTypeEffect(CardSubtype.SWAMP)));
            second.setAttachedTo(land.getId());

            assertThat(gqs.getOverriddenLandManaColors(gd, land)).containsExactly(ManaColor.BLACK);
        }

        @Test
        @DisplayName("a later-entering Blood Moon effect beats an earlier land-type aura (CR 613.7)")
        void bloodMoonAfterAuraWins() {
            Permanent land = addPermanent(player1Id, createLand("Nonbasic Land"));
            Permanent aura = addPermanent(player1Id, createAura("Sea's Claim",
                    new EnchantedPermanentBecomesTypeEffect(CardSubtype.ISLAND)));
            aura.setAttachedTo(land.getId());

            Card bloodMoon = createEnchantment("Blood Moon");
            bloodMoon.addStaticEffect(new NonbasicLandsBecomeTypeEffect(CardSubtype.MOUNTAIN));
            addPermanent(player2Id, bloodMoon);

            assertThat(gqs.getOverriddenLandManaColors(gd, land)).containsExactly(ManaColor.RED);
        }
    }

    @Nested
    @DisplayName("playerHasProtectionFromColor")
    class PlayerHasProtectionFromColor {

        @Test
        @DisplayName("Returns true only for a color the player is protected from")
        void returnsTrueForProtectedColor() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1Id,
                new ProtectionFromColorsEffect(Set.of(CardColor.RED)), player1Id,
                Duration.UNTIL_END_OF_TURN));

            assertThat(gqs.protectionRules().playerHasProtectionFromColor(gd, player1Id, CardColor.RED)).isTrue();
            assertThat(gqs.protectionRules().playerHasProtectionFromColor(gd, player1Id, CardColor.BLUE)).isFalse();
        }

        @Test
        @DisplayName("Returns false for a player with no protection and for a null color")
        void returnsFalseWhenNoProtection() {
            assertThat(gqs.protectionRules().playerHasProtectionFromColor(gd, player2Id, CardColor.RED)).isFalse();
            assertThat(gqs.protectionRules().playerHasProtectionFromColor(gd, player1Id, null)).isFalse();
        }
    }

    @Nested
    @DisplayName("playerProtectionFrom")
    class PlayerProtectionFrom {

        private Card ownedBy(UUID ownerId) {
            Card card = createCreature("Graveyard Card", 2, 2, CardColor.GREEN);
            card.setOwnerId(ownerId);
            return card;
        }

        private ProtectionRules.ProtectionSource uncontrolled(Card card) {
            return new ProtectionRules.ProtectionSource(card, null, null, Set.of(CardColor.GREEN));
        }

        @Test
        @DisplayName("Protection from a player covers a card that player owns and no player controls")
        void protectionFromPlayerCoversOwnedUncontrolledCard() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1Id,
                    new ProtectionFromPlayersEffect(Set.of(player2Id), false), player1Id, Duration.UNTIL_END_OF_TURN));

            assertThat(gqs.protectionRules().playerProtectionFrom(gd, player1Id, uncontrolled(ownedBy(player2Id))))
                    .isEqualTo("the source's owner");
            assertThat(gqs.protectionRules().playerProtectionFrom(gd, player1Id, uncontrolled(ownedBy(player1Id)))).isNull();
        }

        @Test
        @DisplayName("Protection from a player doesn't cover a card that player owns while another player controls it")
        void protectionFromPlayerIgnoresOwnedCardAnotherPlayerControls() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1Id,
                    new ProtectionFromPlayersEffect(Set.of(player2Id), false), player1Id, Duration.UNTIL_END_OF_TURN));

            assertThat(gqs.protectionRules().playerProtectionFrom(gd, player1Id, new ProtectionRules.ProtectionSource(
                    ownedBy(player2Id), null, player1Id, Set.of()))).isNull();
        }

        @Test
        @DisplayName("Protection from each opponent covers a card an opponent owns and no player controls")
        void eachOpponentCoversOpponentOwnedUncontrolledCard() {
            addPermanent(player1Id, createEnchantmentWithStaticEffect("Virtue",
                    new PlayerHasProtectionEffect(PlayerHasProtectionEffect.Quality.EACH_OPPONENT)));

            assertThat(gqs.protectionRules().playerProtectionFrom(gd, player1Id, uncontrolled(ownedBy(player2Id)))).isNotNull();
            assertThat(gqs.protectionRules().playerProtectionFrom(gd, player1Id, uncontrolled(ownedBy(player1Id)))).isNull();
            assertThat(gqs.protectionRules().playerProtectionFrom(gd, player2Id, uncontrolled(ownedBy(player1Id)))).isNull();
        }

        @Test
        @DisplayName("Protection from each opponent floated on a player protects that player")
        void floatedEachOpponentProtectsThePlayer() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1Id,
                    new PlayerHasProtectionEffect(PlayerHasProtectionEffect.Quality.EACH_OPPONENT), player1Id,
                    Duration.UNTIL_END_OF_TURN));

            assertThat(gqs.protectionRules().playerProtectionFrom(gd, player1Id, new ProtectionRules.ProtectionSource(
                    ownedBy(player2Id), null, player2Id, Set.of()))).isEqualTo("the source's controller");
            assertThat(gqs.protectionRules().playerProtectionFrom(gd, player2Id, new ProtectionRules.ProtectionSource(
                    ownedBy(player1Id), null, player1Id, Set.of()))).isNull();
        }

        @Test
        @DisplayName("A face-down permanent gives its controller no protection")
        void faceDownPermanentGivesNoProtection() {
            Permanent virtue = addPermanent(player1Id, createCreatureWithStaticEffect("Virtue", 8, 8, CardColor.WHITE,
                    new PlayerHasProtectionEffect(PlayerHasProtectionEffect.Quality.EACH_OPPONENT)));
            virtue.setFaceDown(2, 2, Set.of(CardType.CREATURE));

            assertThat(gqs.protectionRules().playerProtectionFrom(gd, player1Id, new ProtectionRules.ProtectionSource(
                    ownedBy(player2Id), null, player2Id, Set.of()))).isNull();
        }

        @Test
        @DisplayName("Protection from a color covers a source with that color among others")
        void colorProtectionCoversMulticoloredSource() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1Id,
                    new ProtectionFromColorsEffect(Set.of(CardColor.RED)), player1Id,
                    Duration.UNTIL_END_OF_TURN));

            assertThat(gqs.protectionRules().playerProtectionFrom(gd, player1Id, new ProtectionRules.ProtectionSource(
                    ownedBy(player2Id), null, player2Id, Set.of(CardColor.GREEN, CardColor.RED)))).isEqualTo("red");
        }
    }

    @Nested
    @DisplayName("canPlayerGainLife")
    class CanPlayerGainLife {

        @Test
        @DisplayName("opponent-only life-gain prohibition leaves its controller unaffected")
        void opponentOnlyProhibition() {
            addPermanent(player1Id, createEnchantmentWithStaticEffect(
                    "Erebos", new PlayersCantGainLifeEffect(Subjects.eachOpponent())));

            assertThat(gqs.canPlayerGainLife(gd, player1Id)).isTrue();
            assertThat(gqs.canPlayerGainLife(gd, player2Id)).isFalse();
        }
    }

    @Nested
    @DisplayName("manaProductionMultiplier")
    class ManaProductionMultiplier {

        @Test
        @DisplayName("returns one when no mana replacement effect is present")
        void returnsOneWithoutReplacementEffect() {
            assertThat(gqs.manaProductionMultiplier(gd, player1Id, null)).isEqualTo(1);
        }

        @Test
        @DisplayName("ignores a mana replacement effect controlled by an opponent")
        void ignoresOpponentsReplacementEffect() {
            addPermanent(player2Id, createEnchantmentWithStaticEffect("Mana Reflection",
                    new ManaReflectionEffect()));

            assertThat(gqs.manaProductionMultiplier(gd, player1Id, null)).isEqualTo(1);
        }

        @Test
        @DisplayName("combines configured multipliers multiplicatively")
        void combinesMultiplicatively() {
            addPermanent(player1Id, createEnchantmentWithStaticEffect("Nyxbloom Ancient",
                    new ManaReflectionEffect(3)));
            addPermanent(player1Id, createEnchantmentWithStaticEffect("Mana Reflection",
                    new ManaReflectionEffect()));

            assertThat(gqs.manaProductionMultiplier(gd, player1Id, null)).isEqualTo(6);
        }
    }

    @Nested
    @DisplayName("getEffectiveColors")
    class GetEffectiveColors {

        @Test
        @DisplayName("Returns every intrinsic color of a multicolored permanent")
        void returnsAllIntrinsicColorsForMulticolor() {
            Card card = createCreature("Thistledown Liege", 1, 3, CardColor.WHITE);
            card.setColors(List.of(CardColor.WHITE, CardColor.BLUE));
            Permanent perm = addPermanent(player1Id, card);

            assertThat(gqs.getEffectiveColors(gd, perm))
                    .containsExactlyInAnyOrder(CardColor.WHITE, CardColor.BLUE);
        }

        @Test
        @DisplayName("Falls back to the single color when the intrinsic list is empty")
        void fallsBackToSingleColor() {
            Permanent perm = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));

            assertThat(gqs.getEffectiveColors(gd, perm)).containsExactly(CardColor.GREEN);
        }
    }

    @Nested
    @DisplayName("getEffectiveCardColors")
    class GetEffectiveCardColors {

        @Test
        @DisplayName("A battlefield card read while static abilities are evaluated has its permanent's layered colors")
        void battlefieldCardReadDuringStaticEvaluationHasLayeredColors() {
            GrantColorEffect colorless = GrantColorEffect.colorless(Subjects.allPermanents(),
                    Subjects.allCardsOutsideTheBattlefield());
            Card lattice = createArtifact("Test Lattice");
            lattice.addStaticEffect(colorless);
            lenient().when(staticEffectRegistry.getHandler(colorless))
                    .thenReturn((context, effect, accumulator) -> accumulator.setColorOverriding(true));
            addPermanent(player1Id, lattice);
            CardEffect probe = BoostEffect.self(0, 0);
            Card creature = createCreature("Probe", 2, 2, CardColor.GREEN);
            creature.addStaticEffect(probe);
            List<Set<CardColor>> colorsSeen = new ArrayList<>();
            lenient().when(staticEffectRegistry.getSelfHandler(probe)).thenReturn((context, effect, accumulator) ->
                    colorsSeen.add(gqs.getEffectiveCardColors(gd, creature)));
            Permanent permanent = addPermanent(player1Id, creature);

            gqs.computeStaticBonus(gd, permanent);

            assertThat(colorsSeen).isNotEmpty().allSatisfy(colors -> assertThat(colors).isEmpty());
        }
    }

    @Nested
    @DisplayName("getEffectiveCardTypes")
    class GetEffectiveCardTypes {

        @Test
        @DisplayName("includes intrinsic and additional card types")
        void includesIntrinsicAndAdditionalCardTypes() {
            Card card = createCreature("Artifact Creature", 2, 2, CardColor.GREEN);
            card.setAdditionalTypes(EnumSet.of(CardType.ARTIFACT));
            Permanent perm = addPermanent(player1Id, card);

            assertThat(gqs.getEffectiveCardTypes(gd, perm))
                    .containsExactlyInAnyOrder(CardType.CREATURE, CardType.ARTIFACT);
        }
    }

    @Nested
    @DisplayName("canCastSpellFromZone")
    class CanCastSpellFromZone {

        @Test
        @DisplayName("blocks noncreature spells only in the listed zones")
        void blocksNoncreatureSpellsOnlyInListedZones() {
            addPermanent(player1Id, createEnchantmentWithStaticEffect("Soulless Jailer",
                    new PlayersCantCastSpellsFromZonesEffect(Subjects.eachPlayer(),
                            PlayerRestriction.castingNoncreatureSpells().from(Zone.GRAVEYARD, Zone.EXILE))));

            Card instant = new Card();
            instant.setName("Test Instant");
            instant.setType(CardType.INSTANT);
            Card creature = createCreature("Test Creature", 2, 2, CardColor.GREEN);

            assertThat(gqs.canCastSpellFromZone(gd, instant, Zone.GRAVEYARD, player2Id)).isFalse();
            assertThat(gqs.canCastSpellFromZone(gd, instant, Zone.EXILE, player2Id)).isFalse();
            assertThat(gqs.canCastSpellFromZone(gd, instant, Zone.HAND, player2Id)).isTrue();
            assertThat(gqs.canCastSpellFromZone(gd, creature, Zone.GRAVEYARD, player2Id)).isTrue();
        }

        @Test
        @DisplayName("a restriction on the player's own graveyard doesn't cover another player's graveyard")
        void ownGraveyardRestrictionSkipsOtherGraveyards() {
            addPermanent(player1Id, createEnchantmentWithStaticEffect("Shaman's Trance",
                    new PlayersCantCastSpellsFromZonesEffect(Subjects.eachPlayer(),
                            PlayerRestriction.playingCardsFrom(Zone.GRAVEYARD).ofTheirOwn())));
            Card own = new Card();
            own.setName("Own Instant");
            own.setType(CardType.INSTANT);
            Card other = new Card();
            other.setName("Other Instant");
            other.setType(CardType.INSTANT);
            gd.playerGraveyards.put(player2Id, new ArrayList<>(List.of(own)));
            gd.playerGraveyards.put(player1Id, new ArrayList<>(List.of(other)));

            assertThat(gqs.canCastSpellFromZone(gd, own, Zone.GRAVEYARD, player2Id)).isFalse();
            assertThat(gqs.canCastSpellFromZone(gd, other, Zone.GRAVEYARD, player2Id)).isTrue();
        }

        @Test
        @DisplayName("a card a cast took out of a graveyard is judged by the graveyard owner the caller names")
        void namedZoneOwnerJudgesACardTakenOut() {
            addPermanent(player1Id, createEnchantmentWithStaticEffect("Shaman's Trance",
                    new PlayersCantCastSpellsFromZonesEffect(Subjects.eachPlayer(),
                            PlayerRestriction.playingCardsFrom(Zone.GRAVEYARD).ofTheirOwn())));
            Card takenOut = new Card();
            takenOut.setName("Taken Out Instant");
            takenOut.setType(CardType.INSTANT);

            assertThat(gqs.canCastSpellFromZone(gd, takenOut, Zone.GRAVEYARD, player2Id, player1Id)).isTrue();
            assertThat(gqs.canCastSpellFromZone(gd, takenOut, Zone.GRAVEYARD, player2Id, player2Id)).isFalse();
        }
    }

    @Nested
    @DisplayName("checkNonManaAbilityLock")
    class NonManaAbilityLockRefusal {

        @Test
        @DisplayName("a lock on the enchanted player refuses that player's non-loyalty abilities only")
        void enchantedPlayerLockExceptsLoyaltyAbilities() {
            Permanent curse = addPermanent(player1Id, createEnchantmentWithStaticEffect("Test Curse",
                    OpponentsCantCastOrActivateDuringYourTurnEffect.activating(Subjects.enchantedPlayer(),
                            PlayerRestriction.activatingNonManaNonLoyaltyAbilities())));
            curse.setAttachedTo(player2Id);

            assertThat(gqs.checkNonManaAbilityLock(gd, player2Id, false))
                    .contains(GameText.plain("You can't activate abilities that aren't mana abilities or loyalty abilities"));
            assertThat(gqs.checkNonManaAbilityLock(gd, player2Id, true)).isEmpty();
            assertThat(gqs.checkNonManaAbilityLock(gd, player1Id, false)).isEmpty();
        }

        @Test
        @DisplayName("a lock on the enchanted player follows the Aura to the player it enchants now")
        void enchantedPlayerLockFollowsTheAura() {
            Permanent curse = addPermanent(player1Id, createEnchantmentWithStaticEffect("Test Curse",
                    OpponentsCantCastOrActivateDuringYourTurnEffect.activating(Subjects.enchantedPlayer(),
                            PlayerRestriction.activatingNonManaNonLoyaltyAbilities())));
            curse.setAttachedTo(player2Id);

            curse.setAttachedTo(player1Id);

            assertThat(gqs.checkNonManaAbilityLock(gd, player2Id, false)).isEmpty();
            assertThat(gqs.checkNonManaAbilityLock(gd, player1Id, false)).isPresent();
        }

        @Test
        @DisplayName("a lock on abilities that aren't mana abilities refuses loyalty abilities too")
        void nonManaLockRefusesLoyaltyAbilities() {
            addPermanent(player1Id, createEnchantmentWithStaticEffect("Test Lock",
                    OpponentsCantCastOrActivateDuringYourTurnEffect.activating(Subjects.eachPlayer(),
                            PlayerRestriction.activatingNonManaAbilities())));

            assertThat(gqs.checkNonManaAbilityLock(gd, player2Id, true))
                    .contains(GameText.plain("You can't activate abilities that aren't mana abilities"));
        }
    }

    @Nested
    @DisplayName("isCardBlockedFromEnteringFromZone")
    class IsCardBlockedFromEnteringFromZone {

        @Test
        @DisplayName("a floated 'cards can't enter from exile' bars every card from exile only")
        void floatedRestrictionBarsEveryCardFromExileOnly() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Bad Wolf Bay", null, player1Id,
                    new com.github.laxika.magicalvibes.model.effect.CardsCantEnterBattlefieldFromZonesEffect(
                            null, Set.of(Zone.EXILE)), player1Id, Duration.UNTIL_END_OF_TURN));
            Card land = new Card();
            land.setName("Test Land");
            land.setType(CardType.LAND);

            assertThat(gqs.isCardBlockedFromEnteringFromZone(gd, land, Zone.EXILE)).isTrue();
            assertThat(gqs.isCardBlockedFromEnteringFromZone(gd, land, Zone.GRAVEYARD)).isFalse();
        }

        @Test
        @DisplayName("a card put face down is judged by the types it would have, a noncreature one by the card too")
        void faceDownCardIsJudgedByItsFaceDownTypes() {
            Card land = new Card();
            land.setName("Test Land");
            land.setType(CardType.LAND);
            Card creature = new Card();
            creature.setName("Test Creature");
            creature.setType(CardType.CREATURE);
            bar(CardType.LAND, Zone.HAND);
            bar(CardType.CREATURE, Zone.GRAVEYARD);

            assertThat(gqs.isManifestBlockedFromZone(gd, land, Zone.HAND)).isFalse();
            assertThat(gqs.isFaceDownEntryBlockedFromZone(gd, creature, Zone.HAND, Set.of(CardType.LAND))).isTrue();
            assertThat(gqs.isManifestBlockedFromZone(gd, land, Zone.GRAVEYARD)).isTrue();
            assertThat(gqs.isFaceDownEntryBlockedFromZone(gd, creature, Zone.GRAVEYARD, Set.of(CardType.LAND))).isTrue();
            assertThat(gqs.isFaceDownEntryBlockedFromZone(gd, land, Zone.GRAVEYARD, Set.of(CardType.LAND))).isFalse();
        }

        private void bar(CardType type, Zone from) {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test Bar", null, player1Id,
                    new com.github.laxika.magicalvibes.model.effect.CardsCantEnterBattlefieldFromZonesEffect(
                            new CardTypePredicate(type), Set.of(from)), player1Id, Duration.UNTIL_END_OF_TURN));
        }
    }

    @Nested
    @DisplayName("Spend mana as though it were mana of any color")
    class SpendManaAsAnyColorPermissions {

        @Test
        @DisplayName("A floated white-mana permission covers white mana only, for the player it is on")
        void floatedWhiteManaPermission() {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("False Dawn", null, player1Id,
                    SpendManaAsAnyColorEffect.whiteMana(), player1Id, Duration.UNTIL_END_OF_TURN));

            assertThat(gqs.canSpendWhiteManaAsAnyColorWithoutRestriction(gd, player1Id)).isTrue();
            assertThat(gqs.canSpendManaAsAnyColor(gd, player1Id)).isFalse();
            assertThat(gqs.canSpendWhiteManaAsAnyColorWithoutRestriction(gd, player2Id)).isFalse();
        }

        @Test
        @DisplayName("A printed all-mana permission is not a white-mana permission")
        void printedAllManaPermission() {
            Card orrery = new Card();
            orrery.addStaticEffect(new SpendManaAsAnyColorEffect(false));
            addPermanent(player1Id, orrery);

            assertThat(gqs.canSpendManaAsAnyColor(gd, player1Id)).isTrue();
            assertThat(gqs.canSpendManaAsAnyColor(gd, player2Id)).isFalse();
            assertThat(gqs.canSpendWhiteManaAsAnyColorWithoutRestriction(gd, player1Id)).isFalse();
        }
    }

    @Nested
    @DisplayName("handAlternativeCosts")
    class HandAlternativeCosts {

        @Test
        @DisplayName("Lists the printed alternative cost, then the perpetual ones in grant order, each under its own id")
        void listsPrintedThenPerpetualInGrantOrder() {
            Card card = createCreature("Alternative", 2, 2, CardColor.RED);
            AlternateHandCast printed = new AlternateHandCast("{5}");
            card.addCastingOption(printed);
            GrantedAlternateCast red = new GrantedAlternateCast(
                    new AlternateHandCast("{R}"), false);
            GrantedAlternateCast blitz = new GrantedAlternateCast(AlternateHandCast.blitz("{1}{R}"), false);
            gd.grantPerpetualAlternateCast(card.getId(), red);
            gd.grantPerpetualAlternateCast(card.getId(), blitz);

            assertThat(gqs.castGrants().handAlternativeCosts(gd, player1Id, card, null)).containsExactly(
                    HandAlternativeCost.printed(printed),
                    HandAlternativeCost.perpetual(0, red),
                    HandAlternativeCost.perpetual(1, blitz));
            assertThat(gqs.castGrants().handAlternativeCosts(gd, player1Id, card, null))
                    .extracting(HandAlternativeCost::id)
                    .containsExactly("printed", "perpetual-0", "perpetual-1");
        }

        @Test
        @DisplayName("Lists an opponent's symmetric discard last, its card judged against the spell's colors")
        void listsSymmetricDiscardJudgedAgainstSpellColors() {
            Card halls = new Card();
            halls.addStaticEffect(AlternativeCostForSpellsEffect.discardCard(
                    new CardSharesColorWithSpellPredicate(), "a card that shares a color", true));
            addPermanent(player2Id, halls);
            Card spell = createCreature("Red Spell", 2, 2, CardColor.RED);

            assertThat(gqs.castGrants().handAlternativeCosts(gd, player1Id, spell, null)).containsExactly(
                    HandAlternativeCost.granted(HandAlternativeCost.Source.GRANTED_DISCARD,
                            new AlternateHandCast(List.of(new DiscardCardTypeCost(
                                    new CardAnyOfPredicate(List.of(new CardColorPredicate(CardColor.RED))),
                                    "a card that shares a color")))));
        }

        @Test
        @DisplayName("Doesn't list a discard that must share a color for a colorless spell")
        void colorlessSpellHasNoSharedColorDiscard() {
            Card halls = new Card();
            halls.addStaticEffect(AlternativeCostForSpellsEffect.discardCard(
                    new CardSharesColorWithSpellPredicate(), "a card that shares a color", true));
            addPermanent(player1Id, halls);
            Card spell = new Card();
            spell.setType(CardType.ARTIFACT);

            assertThat(gqs.castGrants().handAlternativeCosts(gd, player1Id, spell, null)).isEmpty();
        }

        @Test
        @DisplayName("Doesn't list an opponent's discard that only its controller may make")
        void opponentsOwnDiscardIsNotListed() {
            Card source = new Card();
            source.addStaticEffect(AlternativeCostForSpellsEffect.discardCard(null, "a card", false));
            addPermanent(player2Id, source);
            Card spell = createCreature("Red Spell", 2, 2, CardColor.RED);

            assertThat(gqs.castGrants().handAlternativeCosts(gd, player1Id, spell, null)).isEmpty();
            assertThat(gqs.castGrants().handAlternativeCosts(gd, player2Id, spell, null))
                    .extracting(HandAlternativeCost::id)
                    .containsExactly("granted-discard");
        }

        @Test
        @DisplayName("Lists the web-slinging its caster's permanent gives a matching spell, after the card's own cost")
        void listsGrantedWebSlingingAfterOwnCost() {
            Card spiderMan = new Card();
            spiderMan.addStaticEffect(AlternativeCostForSpellsEffect.webSlinging(
                    "{G}{W}{U}", new CardColorPredicate(CardColor.RED)));
            addPermanent(player1Id, spiderMan);
            Card spell = createCreature("Red Spell", 2, 2, CardColor.RED);
            AlternateHandCast printed = new AlternateHandCast("{R}{G}");
            spell.addCastingOption(printed);

            assertThat(gqs.castGrants().handAlternativeCosts(gd, player1Id, spell, null)).containsExactly(
                    HandAlternativeCost.printed(printed),
                    HandAlternativeCost.granted(HandAlternativeCost.Source.GRANTED_WEB_SLINGING,
                            new AlternateHandCast("{G}{W}{U}", List.of(
                                    ReturnPermanentToHandCost.youControl(new PermanentAllOfPredicate(List.of(
                                            new PermanentIsCreaturePredicate(),
                                            new PermanentIsTappedPredicate())), "tapped creature you control")))));
        }

        @Test
        @DisplayName("Doesn't list an opponent's web-slinging grant, nor one for a spell its filter rejects")
        void opponentsOrUnmatchedWebSlingingIsNotListed() {
            Card spiderMan = new Card();
            spiderMan.addStaticEffect(AlternativeCostForSpellsEffect.webSlinging(
                    "{G}{W}{U}", new CardColorPredicate(CardColor.RED)));
            addPermanent(player2Id, spiderMan);

            assertThat(gqs.castGrants().handAlternativeCosts(gd, player1Id, createCreature("Red Spell", 2, 2, CardColor.RED),
                    null)).isEmpty();
            assertThat(gqs.castGrants().handAlternativeCosts(gd, player2Id, createCreature("Green Spell", 2, 2, CardColor.GREEN),
                    null)).isEmpty();
        }

        @Test
        @DisplayName("A cast paying its mana cost from a graveyard may pay a permanent's cost instead, not the card's own")
        void manaPaymentAlternativeCostsListOnlyThePermanentsCosts() {
            Card jodah = new Card();
            jodah.addStaticEffect(new AlternativeCostForSpellsEffect("{W}{U}{B}{R}{G}", null));
            Permanent jodahPermanent = addPermanent(player1Id, jodah);
            Card spell = createCreature("Spell", 2, 2, CardColor.RED);
            spell.addCastingOption(new AlternateHandCast("{5}"));

            assertThat(gqs.castGrants().manaPaymentAlternativeCosts(gd, player1Id, spell, Zone.GRAVEYARD)).containsExactly(
                    HandAlternativeCost.byPermanent(jodahPermanent.getId(),
                            new AlternateHandCast("{W}{U}{B}{R}{G}"), null, false));
            assertThat(gqs.castGrants().manaPaymentAlternativeCosts(gd, player2Id, spell, Zone.GRAVEYARD)).isEmpty();
        }

        @Test
        @DisplayName("Lists each permanent's nonzero mana cost under that permanent's id, and not a free one")
        void listsEachPermanentsNonzeroManaCostUnderItsId() {
            Card jodah = new Card();
            jodah.addStaticEffect(new AlternativeCostForSpellsEffect("{W}{U}{B}{R}{G}", null));
            Permanent jodahPermanent = addPermanent(player1Id, jodah);
            Card kentaro = new Card();
            kentaro.addStaticEffect(AlternativeCostForSpellsEffect.genericEqualToManaValue(null));
            Permanent kentaroPermanent = addPermanent(player1Id, kentaro);
            Card rooftopStorm = new Card();
            rooftopStorm.addStaticEffect(new AlternativeCostForSpellsEffect("{0}", null));
            addPermanent(player1Id, rooftopStorm);
            Card spell = createCreature("Spell", 2, 2, CardColor.RED);

            assertThat(gqs.castGrants().handAlternativeCosts(gd, player1Id, spell, null)).containsExactly(
                    HandAlternativeCost.byPermanent(jodahPermanent.getId(),
                            new AlternateHandCast("{W}{U}{B}{R}{G}"), null, false),
                    HandAlternativeCost.byPermanent(kentaroPermanent.getId(),
                            new AlternateHandCast("{1}"), null, false));
            assertThat(gqs.castGrants().handAlternativeCosts(gd, player1Id, spell, null))
                    .extracting(HandAlternativeCost::id)
                    .containsExactly("permanent-" + jodahPermanent.getId(), "permanent-" + kentaroPermanent.getId());
            assertThat(gqs.castGrants().handAlternativeCosts(gd, player2Id, spell, null)).isEmpty();
        }

        @Test
        @DisplayName("Lists a permanent's life equal to the spell's mana value only on its controller's turn")
        void listsPermanentsLifeCostOnlyOnControllersTurn() {
            Card demon = new Card();
            demon.addStaticEffect(AlternativeCostForSpellsEffect.payLifeEqualToManaValueOnceDuringControllerTurn(null));
            Permanent demonPermanent = addPermanent(player1Id, demon);
            Card spell = createCreature("Spell", 2, 2, CardColor.RED);

            gd.activePlayerId = player1Id;
            assertThat(gqs.castGrants().handAlternativeCosts(gd, player1Id, spell, null)).singleElement().satisfies(cost -> {
                assertThat(cost.id()).isEqualTo("permanent-" + demonPermanent.getId());
                assertThat(cost.cast().costs()).contains(new PayLifeCost(1));
                assertThat(cost.label()).isEqualTo("Pay life");
            });
            gd.activePlayerId = player2Id;
            assertThat(gqs.castGrants().handAlternativeCosts(gd, player1Id, spell, null)).isEmpty();
        }

        @Test
        @DisplayName("Lists a permanent's energy cost with the energy it pays")
        void listsPermanentsEnergyCost() {
            Card nissa = new Card();
            nissa.addStaticEffect(AlternativeCostForSpellsEffect.payEnergy(8, null));
            addPermanent(player1Id, nissa);

            assertThat(gqs.castGrants().handAlternativeCosts(gd, player1Id, createCreature("Spell", 2, 2, CardColor.RED), null))
                    .singleElement().satisfies(cost -> {
                        assertThat(cost.energyPayment()).isEqualTo(8);
                        assertThat(cost.label()).isEqualTo("Pay energy");
                    });
        }

        @Test
        @DisplayName("Lists the card's bestow cost and a permanent's collect evidence, each under its kind's id")
        void listsBestowAndCollectEvidence() {
            Card unraveler = new Card();
            unraveler.addStaticEffect(AlternativeCostForSpellsEffect.collectEvidence(10, null));
            addPermanent(player1Id, unraveler);
            Card spell = createCreature("Spell", 2, 2, CardColor.RED);
            spell.addCastingOption(new BestowCast("{3}{G}"));

            assertThat(gqs.castGrants().handAlternativeCosts(gd, player1Id, spell, null)).containsExactly(
                    HandAlternativeCost.bestow("{3}{G}"),
                    HandAlternativeCost.granted(HandAlternativeCost.Source.GRANTED_COLLECT_EVIDENCE,
                            new AlternateHandCast(List.of()), new CollectEvidenceCost(10)));
            assertThat(gqs.castGrants().handAlternativeCosts(gd, player1Id, spell, null))
                    .extracting(HandAlternativeCost::id)
                    .containsExactly("bestow", "granted-collect-evidence");
        }

        @Test
        @DisplayName("A card with no alternative cost lists none")
        void cardWithoutAlternativeCostListsNone() {
            assertThat(gqs.castGrants().handAlternativeCosts(gd, player1Id, createCreature("Plain", 2, 2, CardColor.RED), null))
                    .isEmpty();
        }
    }

    @Nested
    @DisplayName("canPayLifeForCosts with an amount")
    class CanPayLifeAmount {

        @Test
        @DisplayName("Life can be paid up to the player's life total")
        void paysUpToTheLifeTotal() {
            gd.playerLifeTotals.put(player1Id, 3);

            assertThat(gqs.canPayLifeForCosts(gd, player1Id, 3)).isTrue();
            assertThat(gqs.canPayLifeForCosts(gd, player1Id, 4)).isFalse();
        }

        @Test
        @DisplayName("A player whose life total can't change can pay 0 life and no more")
        void zeroLifeIsAlwaysPayable() {
            addPermanent(player1Id, createCreatureWithStaticEffect("Platinum Emperion", 8, 8, null,
                    new LifeTotalCantChangeEffect()));

            assertThat(gqs.canPayLifeForCosts(gd, player1Id, 0)).isTrue();
            assertThat(gqs.canPayLifeForCosts(gd, player1Id, 1)).isFalse();
        }
    }

    @Test
    @DisplayName("A planeswalker card that is a creature outside the battlefield has both card types in a graveyard")
    void cardTypesOutsideTheBattlefield() {
        Card grist = graveyardPlaneswalkerCreature();
        Card planeswalker = graveyardCard(CardType.PLANESWALKER);

        assertThat(gqs.getCardTypes(grist, gd, player1Id))
                .containsExactlyInAnyOrder(CardType.PLANESWALKER, CardType.CREATURE);
        assertThat(gqs.cardHasType(grist, CardType.CREATURE, gd)).isTrue();
        assertThat(gqs.canAssignDistinctCardTypes(gd, List.of(grist, planeswalker),
                List.of(CardType.CREATURE, CardType.PLANESWALKER))).isTrue();
        assertThat(gqs.canAssignDistinctCardTypes(gd, List.of(planeswalker, graveyardCard(CardType.PLANESWALKER)),
                List.of(CardType.CREATURE, CardType.PLANESWALKER))).isFalse();
    }

    @Test
    @DisplayName("Card types among cards leave tokens out")
    void cardTypesAmongLeavesTokensOut() {
        Card token = graveyardCard(CardType.ENCHANTMENT);
        token.setToken(true);

        assertThat(gqs.cardTypesAmong(List.of(token, graveyardPlaneswalkerCreature()), gd, player1Id))
                .containsExactlyInAnyOrder(CardType.PLANESWALKER, CardType.CREATURE);
        assertThat(gqs.cardTypesAmong(null, gd, player1Id)).isEmpty();
    }

    private Card graveyardCard(CardType type) {
        Card card = new Card();
        card.setName(type.name());
        card.setType(type);
        gd.playerGraveyards.computeIfAbsent(player1Id, id -> new ArrayList<>()).add(card);
        return card;
    }

    private Card graveyardPlaneswalkerCreature() {
        Card card = graveyardCard(CardType.PLANESWALKER);
        card.addStaticEffect(new BecomeCreatureOutsideBattlefieldEffect(1, 1, List.of(CardSubtype.INSECT)));
        return card;
    }

    @Nested
    @DisplayName("rules a resolution floated on a player")
    class RulesFloatedOnAPlayer {

        @Test
        @DisplayName("'can't gain life' names its players from the player it is on")
        void cantGainLifeNamesPlayersFromItsHolder() {
            floatOn(player1Id, new PlayersCantGainLifeEffect(Subjects.eachOpponent()));

            assertThat(gqs.canPlayerGainLife(gd, player1Id)).isTrue();
            assertThat(gqs.canPlayerGainLife(gd, player2Id)).isFalse();
        }

        @Test
        @DisplayName("'you can't gain life' restricts only the player it is on")
        void youCantGainLife() {
            floatOn(player2Id, new PlayersCantGainLifeEffect(Subjects.you()));

            assertThat(gqs.canPlayerGainLife(gd, player1Id)).isTrue();
            assertThat(gqs.canPlayerGainLife(gd, player2Id)).isFalse();
        }

        @Test
        @DisplayName("'players can't lose life' stops every player from losing and paying life")
        void playersCantLoseLife() {
            floatOn(player1Id, new PlayersCantLoseLifeEffect());

            assertThat(gqs.canPlayerLoseLife(gd, player1Id)).isFalse();
            assertThat(gqs.canPlayerLoseLife(gd, player2Id)).isFalse();
            assertThat(gqs.canPayLifeForCosts(gd)).isFalse();
        }

        @Test
        @DisplayName("'you can't lose life' stops only the player it is on")
        void youCantLoseLife() {
            floatOn(player1Id, new PlayersCantLoseLifeEffect(Subjects.you()));

            assertThat(gqs.canPayLifeForCosts(gd, player1Id)).isFalse();
            assertThat(gqs.canPlayerLoseLife(gd, player2Id)).isTrue();
            assertThat(gqs.canPayLifeForCosts(gd, player2Id)).isTrue();
        }

        @Test
        @DisplayName("a keyword is the player's it is on, and only that keyword")
        void playerKeywords() {
            floatOn(player1Id, new GrantControllerKeywordEffect(Keyword.SHROUD));
            floatOn(player2Id, new GrantControllerKeywordEffect(Keyword.HEXPROOF));
            floatOn(player2Id, new GrantControllerKeywordEffect(Keyword.FLYING));

            assertThat(gqs.playerHasShroud(gd, player1Id)).isTrue();
            assertThat(gqs.playerHasHexproof(gd, player1Id)).isFalse();
            assertThat(gqs.playerHasFlying(gd, player1Id)).isFalse();
            assertThat(gqs.playerHasShroud(gd, player2Id)).isFalse();
            assertThat(gqs.playerHasHexproof(gd, player2Id)).isTrue();
            assertThat(gqs.playerHasFlying(gd, player2Id)).isTrue();
        }

        @Test
        @DisplayName("protection from everything covers the player's own sources too, and nobody else")
        void protectionFromEverything() {
            floatOn(player1Id, new PlayerHasProtectionEffect(PlayerHasProtectionEffect.Quality.EVERYTHING));
            Permanent own = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            var source = new ProtectionRules.ProtectionSource(own.getCard(), own, player1Id, Set.of());

            assertThat(gqs.protectionRules().playerProtectionFrom(gd, player1Id, source)).isEqualTo("everything");
            assertThat(gqs.protectionRules().playerProtectionFrom(gd, player2Id, source)).isNull();
        }

        @Test
        @DisplayName("'damage can't be prevented' covers all damage, its combat form only combat damage")
        void unpreventableDamage() {
            floatOn(player1Id, DamageCantBePreventedEffect.combatDamage());

            assertThat(gqs.isDamagePreventable(gd, true)).isFalse();
            assertThat(gqs.isDamagePreventable(gd, false)).isTrue();

            floatOn(player1Id, new DamageCantBePreventedEffect());

            assertThat(gqs.isDamagePreventable(gd, false)).isFalse();
        }

        private void floatOn(UUID playerId, CardEffect rule) {
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, playerId, rule, playerId,
                    Duration.UNTIL_END_OF_TURN));
        }
    }
}
