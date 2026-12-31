package com.github.laxika.magicalvibes.service.filter;

import com.github.laxika.magicalvibes.testutil.SpentMana;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCyclingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasMorphAbilityPredicate;
import com.github.laxika.magicalvibes.testutil.DamageHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.model.filter.PermanentIsChosenPermanentPredicate;
import com.github.laxika.magicalvibes.model.LinkedChoice;
import com.github.laxika.magicalvibes.model.LinkedScope;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedControllerSpellCastTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.CascadeEffect;
import com.github.laxika.magicalvibes.model.filter.CardHasCascadePredicate;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithProducedManaPredicate;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.filter.CardThisWayPredicate;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.ResolutionResults;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardDoesNotShareColorWithSourceControlledCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesColorWithSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenCardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasExactlyTwoColorsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasMorphAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSuspendPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenNamePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasAdventurePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasKickerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsDoubleFacedPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueLessThanSourceLoyaltyPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostControlledLandsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostControlledTappedCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostControlledCountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueLessThanSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueLessThanSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueLessThanXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNameInControllerGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardOwnedByTriggeringPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPowerToughnessTotalAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithImprintedCardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithControlledCreatureOrGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardToughnessAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.StackEntryNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasNameChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.OwnedPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.ControllerActivatedArtifactAbilityThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate.Way;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeEvent;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoExileFromGraveyardThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentActivatedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBasePowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBasePowerEqualsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBaseToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttachedToCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttachedToCreatureControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBlockedBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBlockedBySourceThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBlockedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCastFromZonePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentEnteredOrCastFromZonePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCastForWarpCostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBlockingSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByMonarchPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsRingBearerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerControlsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerDealtCombatDamageBySubtypeThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerPoisonCountersAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBattlePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentInCombatWithSourcePredicate;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.model.filter.PermanentOwnedBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtDamageThisTurnBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtDamageToSourceThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtDamageThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtExcessDamageThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentEnteredBattlefieldThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAttachedPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasNonManaActivatedAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTapActivatedAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestManaValueAmongAllCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestManaValueAmongAllArtifactsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestManaValueAmongControllerCreaturesOrPlaneswalkersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestManaValueAmongControllerPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasLowestManaValueAmongAllNonlandPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasManaAbilityPredicate;
import com.github.laxika.magicalvibes.model.ManaValueParity;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenParityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestPowerAmongControllerCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSameNameAsSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenNamePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHistoricPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttacksPlayerWithMoreLifeThanControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingSameTargetAsSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToAttackingCreatureControlledByOpponentOfSourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBlockingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsUnblockedAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostControlledCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostControllerGraveyardCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostSourceControllerHandSizePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsColorlessPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsMonocoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasExactlyTwoColorsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSuspectedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTransformedPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostEventValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostEventValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostSubtypeCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerDifferentFromBasePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerToughnessTotalAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerGreaterThanSourceControllerHandSizePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerLessThanControllerGraveyardCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerLessThanSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerLessThanSourceControllerHandSizePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerToughnessTotalAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCardTypeWithTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCreatureTypeWithTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByTriggeringPermanentControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByTriggeringPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPutOntoBattlefieldBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTargetOfTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesNameWithAnotherControlledPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesNameWithAnotherPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesNameWithControlledCreatureOrGraveyardCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesMostCommonColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessGreaterThanPowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByEnchantedPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaSpentLessThanManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySupertypeInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate;
import com.github.laxika.magicalvibes.service.battlefield.ProtectionRules;
import com.github.laxika.magicalvibes.service.battlefield.CounterReplacements;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.StaticEffectHandlerRegistry;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentFinisher;
import com.github.laxika.magicalvibes.service.battlefield.StaticAbilitiesInForceWiring;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.text.GameText;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.enteredEarlierThisTurn;

/**
 * Unit tests for {@link PredicateEvaluationService} — the single evaluation point for the
 * sealed card/permanent/stack-entry predicate and target-filter hierarchies. Moved from
 * {@code GameQueryServiceTest} when predicate evaluation was extracted out of
 * {@link GameQueryService}.
 */
@ExtendWith(MockitoExtension.class)
class PredicateEvaluationServiceTest {

    @Mock
    private StaticEffectHandlerRegistry staticEffectRegistry;

    private GameQueryService gqs;
    private PredicateEvaluationService evaluator;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        gqs = new GameQueryService(staticEffectRegistry);
        evaluator = new PredicateEvaluationService(gqs);
        ReflectionTestUtils.setField(gqs, "predicateEvaluationService", evaluator);
        LayerSystemService layerSystemService = new LayerSystemService();
        ReflectionTestUtils.setField(layerSystemService, "predicateEvaluationService", evaluator);
        ReflectionTestUtils.setField(layerSystemService, "staticEffectRegistry", staticEffectRegistry);
        ReflectionTestUtils.setField(layerSystemService, "gameQueryService", gqs);
        ReflectionTestUtils.setField(gqs, "layerSystemService", layerSystemService);
        StaticAbilitiesInForceWiring.wire(gqs, layerSystemService, null);
        ReflectionTestUtils.setField(gqs, "counterReplacements", new CounterReplacements(gqs, evaluator));
        ReflectionTestUtils.setField(gqs, "protectionRules",
                new ProtectionRules(gqs, layerSystemService, evaluator));
        SubjectResolutionService subjectResolutionService = new SubjectResolutionService(gqs, evaluator, null);
        ReflectionTestUtils.setField(layerSystemService, "subjectResolutionService", subjectResolutionService);
        ReflectionTestUtils.setField(gqs, "subjectResolutionService", subjectResolutionService);
        ReflectionTestUtils.setField(gqs, "permanentFinisher", new PermanentFinisher(gqs, layerSystemService,
                staticEffectRegistry, null, evaluator, subjectResolutionService));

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

    // ===== Helper methods =====

    private static Card createCreature(String name, int power, int toughness, CardColor color) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}");
        card.setColor(color);
        card.setColors(color == null ? List.of() : List.of(color));
        card.setPower(power);
        card.setToughness(toughness);
        return card;
    }

    private static Card createCreatureWithSubtypes(String name, int power, int toughness, CardColor color, List<CardSubtype> subtypes) {
        Card card = createCreature(name, power, toughness, color);
        card.setSubtypes(subtypes);
        return card;
    }

    private static Card createArtifact(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{1}");
        return card;
    }

    private static Card createPlaneswalker(String name, String manaCost) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.PLANESWALKER);
        card.setManaCost(manaCost);
        card.setLoyalty(3);
        return card;
    }

    private static Card createBattle(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.BATTLE);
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

    private static Card createAura(String name, CardEffect staticEffect) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ENCHANTMENT);
        card.setSubtypes(List.of(CardSubtype.AURA));
        card.addStaticEffect(staticEffect);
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

    // ===== matchesCardPredicate =====

    @Test
    void fixedPlayerControllerPredicateRechecksControl() {
        Permanent permanent = addPermanent(player2Id, new Card());
        var predicate = new com.github.laxika.magicalvibes.model.filter.PermanentControlledByPlayerPredicate(player2Id);
        assertThat(evaluator.matchesPermanentPredicate(gd, permanent, predicate)).isTrue();

        gd.playerBattlefields.get(player2Id).remove(permanent);
        gd.playerBattlefields.get(player1Id).add(permanent);

        assertThat(evaluator.matchesPermanentPredicate(gd, permanent, predicate)).isFalse();
    }

    @Test
    @DisplayName("A spell is recognized as having {X} in its mana cost")
    void spellCastPredicateRecognizesXInManaCost() {
        Card card = new Card();
        card.setManaCost("{X}{G}");
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card,
                UUID.randomUUID(), "X spell", List.of());
        var predicate = new com.github.laxika.magicalvibes.model.filter.StackEntryHasXInManaCostPredicate();
        assertThat(evaluator.matchesStackEntryPredicate(gd, entry, predicate, player1Id)).isTrue();
        Card fixedCost = new Card();
        fixedCost.setManaCost("{2}{G}");
        StackEntry fixedEntry = new StackEntry(StackEntryType.SORCERY_SPELL, fixedCost,
                UUID.randomUUID(), "Fixed spell", List.of());
        assertThat(evaluator.matchesStackEntryPredicate(gd, fixedEntry, predicate, player1Id)).isFalse();
    }

    @Test
    @DisplayName("Can-have-counters matches a creature that counters can be put on, not one that can't have them")
    void canHaveCountersRejectsAPermanentThatCantHaveCounters() {
        Permanent plain = addPermanent(player1Id, createCreature("Plain Creature", 2, 2, CardColor.GREEN));
        Card keeperCard = createCreature("Counterless Creature", 4, 4, CardColor.GREEN);
        keeperCard.addStaticEffect(new com.github.laxika.magicalvibes.model.effect.CantHaveCountersEffect());
        Permanent keeper = addPermanent(player1Id, keeperCard);
        var predicate = new com.github.laxika.magicalvibes.model.filter.PermanentCanHaveCountersPredicate(
                com.github.laxika.magicalvibes.model.CounterType.MINUS_ONE_MINUS_ONE);

        assertThat(evaluator.matchesPermanentPredicate(gd, plain, predicate)).isTrue();
        assertThat(evaluator.matchesPermanentPredicate(gd, keeper, predicate)).isFalse();
    }

    @Test
    void powerDifferentFromBaseMatchesBothPositiveAndNegativeModifiers() {
        Permanent permanent = addPermanent(player1Id,
                createCreature("Test Creature", 2, 2, CardColor.GREEN));
        PermanentPowerDifferentFromBasePowerPredicate predicate =
                new PermanentPowerDifferentFromBasePowerPredicate();

        assertThat(evaluator.matchesPermanentPredicate(gd, permanent, predicate)).isFalse();

        PermanentGrants.setPowerBoost(gd, permanent, 1);
        assertThat(evaluator.matchesPermanentPredicate(gd, permanent, predicate)).isTrue();

        PermanentGrants.setPowerBoost(gd, permanent, -1);
        assertThat(evaluator.matchesPermanentPredicate(gd, permanent, predicate)).isTrue();

        PermanentGrants.setPowerBoost(gd, permanent, 0);
        assertThat(evaluator.matchesPermanentPredicate(gd, permanent, predicate)).isFalse();
    }

    @Nested
    @DisplayName("matchesCardPredicate")
    class MatchesCardPredicate {

        @Test
        @DisplayName("A card in exile matches when it was put there from a graveyard this turn")
        void matchesCardPutIntoExileFromGraveyardThisTurn() {
            Card fromGraveyard = createCreature("Bear", 2, 2, CardColor.GREEN);
            Card fromElsewhere = createCreature("Elk", 3, 3, CardColor.GREEN);
            gd.rulesEvents.track(fromGraveyard, player1Id, Zone.GRAVEYARD);
            gd.addToExile(player1Id, fromGraveyard);
            gd.addToExile(player1Id, fromElsewhere);
            var predicate = new CardPutIntoExileFromGraveyardThisTurnPredicate();

            assertThat(evaluator.matchesCardPredicate(fromGraveyard, predicate, null, gd, player1Id)).isTrue();
            assertThat(evaluator.matchesCardPredicate(fromElsewhere, predicate, null, gd, player1Id)).isFalse();
            assertThat(evaluator.matchesCardPredicate(fromGraveyard, predicate, null, null, player1Id)).isFalse();
        }

        @Test
        @DisplayName("A card that left exile no longer matches as put into exile from a graveyard this turn")
        void cardThatLeftExileDoesNotMatchPutIntoExileFromGraveyardThisTurn() {
            Card card = createCreature("Bear", 2, 2, CardColor.GREEN);
            gd.rulesEvents.track(card, player1Id, Zone.GRAVEYARD);
            gd.addToExile(player1Id, card);
            gd.removeFromExile(card.getId());
            gd.playerHands.get(player1Id).add(card);

            assertThat(evaluator.matchesCardPredicate(card, new CardPutIntoExileFromGraveyardThisTurnPredicate(),
                    null, gd, player1Id)).isFalse();
        }

        @Test
        void matchesCardsWithAdventureCastingOption() {
            Card adventure = new Card();
            adventure.addCastingOption(new AdventureCast("{1}{G}"));
            Card ordinary = new Card();

            assertThat(evaluator.matchesCardPredicate(adventure, new CardHasAdventurePredicate(), null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(ordinary, new CardHasAdventurePredicate(), null, null)).isFalse();
        }

        @Test
        @DisplayName("A spell has cascade when its caster has a delayed ability giving a matching spell cascade")
        void matchesCascadeFromADelayedAbility() {
            Card noncreature = new Card();
            noncreature.setType(CardType.SORCERY);
            Card creature = createCreature("Bear", 2, 2, CardColor.GREEN);
            gd.addDelayedAbility(TemporaryGlobalTriggeredAbility.nextThisTurn(player1Id,
                    new Card(), RegisterDelayedControllerSpellCastTriggerEffect.nextThisTurn(
                            new CardNotPredicate(new CardTypePredicate(CardType.CREATURE)),
                            List.of(new CascadeEffect())).delayedAbility(), null));

            assertThat(evaluator.matchesCardPredicate(noncreature, new CardHasCascadePredicate(), null, gd, player1Id))
                    .isTrue();
            assertThat(evaluator.matchesCardPredicate(creature, new CardHasCascadePredicate(), null, gd, player1Id))
                    .isFalse();
            assertThat(evaluator.matchesCardPredicate(noncreature, new CardHasCascadePredicate(), null, gd, player2Id))
                    .isFalse();
        }

        @Test
        void matchesCardsWithKickerEffect() {
            Card kickerCard = new Card();
            kickerCard.addStaticEffect(new KickerEffect("{1}{G}"));
            Card multikickerCard = new Card();
            multikickerCard.addCastingCost(RepeatableAdditionalManaCost.multikicker(List.of("{1}{G}")));
            Card bargainCard = new Card();
            bargainCard.addStaticEffect(KickerEffect.bargain());
            Card ordinary = new Card();

            assertThat(evaluator.matchesCardPredicate(bargainCard, new CardHasKickerPredicate(), null, null)).isFalse();
            assertThat(evaluator.matchesCardPredicate(kickerCard, new CardHasKickerPredicate(), null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(multikickerCard, new CardHasKickerPredicate(), null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(ordinary, new CardHasKickerPredicate(), null, null)).isFalse();
        }

        @Test
        @DisplayName("Has suspend matches a card with a suspend-from-hand ability only")
        void matchesCardsWithSuspend() {
            Card suspendCard = new Card();
            suspendCard.addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(false, "{R}", List.of(),
                    "Suspend 4—{R}", ActivationTimingRestriction.SORCERY_SPEED).withSuspendsSourceFromHand(4));
            Card ordinary = new Card();

            assertThat(evaluator.matchesCardPredicate(suspendCard, new CardHasSuspendPredicate(), null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(ordinary, new CardHasSuspendPredicate(), null, null)).isFalse();
        }

        @Test
        void matchesCardsWithMorphAbility() {
            Card morph = createCreature("Morph Creature", 2, 2, CardColor.BLUE);
            morph.addMorph("{2}{U}");
            Card ordinary = createCreature("Ordinary Creature", 2, 2, CardColor.GREEN);

            assertThat(evaluator.matchesCardPredicate(morph, new CardHasMorphAbilityPredicate(), null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(ordinary, new CardHasMorphAbilityPredicate(), null, null)).isFalse();
        }

        @Test
        @DisplayName("A face-up permanent with morph has a morph ability, one with disguise doesn't")
        void disguiseIsNoMorphAbility() {
            Card morph = createCreature("Morph Creature", 2, 2, CardColor.BLUE);
            morph.addMorph("{2}{U}");
            Card disguise = createCreature("Disguise Creature", 2, 2, CardColor.BLUE);
            disguise.addMorph("{2}{U}");
            disguise.setKeywords(Set.of(Keyword.DISGUISE));

            assertThat(evaluator.matchesPermanentPredicate(gd, addPermanent(player1Id, morph),
                    new PermanentHasMorphAbilityPredicate())).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, addPermanent(player1Id, disguise),
                    new PermanentHasMorphAbilityPredicate())).isFalse();
        }

        @Test
        @DisplayName("A face-up permanent with a cycling ability has cycling, a face-down or ordinary one doesn't")
        void permanentHasCycling() {
            Card cycler = createCreature("Cycling Creature", 2, 2, CardColor.BLUE);
            cycler.addCycling("{2}");
            Card ordinary = createCreature("Ordinary Creature", 2, 2, CardColor.BLUE);
            Permanent faceDown = addPermanent(player1Id, cycler);
            faceDown.setFaceDownAsDisguised();

            assertThat(evaluator.matchesPermanentPredicate(gd, addPermanent(player1Id, cycler),
                    new PermanentHasCyclingPredicate())).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, addPermanent(player1Id, ordinary),
                    new PermanentHasCyclingPredicate())).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gd, faceDown, new PermanentHasCyclingPredicate())).isFalse();
        }

        @Test
        @DisplayName("null predicate returns true")
        void nullPredicateReturnsTrue() {
            Card card = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));

            assertThat(evaluator.matchesCardPredicate(card, null, null, null)).isTrue();
        }

        @Test
        @DisplayName("CardManaValueLessThanSourceLoyaltyPredicate uses the source permanent's loyalty")
        void cardManaValueLessThanSourceLoyaltyPredicateMatches() {
            Card sourceCard = new Card();
            Permanent source = addPermanent(player1Id, sourceCard);
            source.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.LOYALTY, 3);

            Card eligible = createCreature("Eligible", 2, 2, CardColor.GREEN);
            eligible.setManaCost("{2}");
            Card tooExpensive = createCreature("Too Expensive", 2, 2, CardColor.GREEN);
            tooExpensive.setManaCost("{3}");
            CardManaValueLessThanSourceLoyaltyPredicate predicate =
                    new CardManaValueLessThanSourceLoyaltyPredicate();

            assertThat(evaluator.matchesCardPredicate(eligible, predicate, sourceCard.getId(), gd, player1Id))
                    .isTrue();
            assertThat(evaluator.matchesCardPredicate(tooExpensive, predicate, sourceCard.getId(), gd, player1Id))
                    .isFalse();
        }

        @Test
        @DisplayName("CardManaValueAtMostControlledLandsPredicate counts the perspective player's lands")
        void cardManaValueAtMostControlledLandsPredicateMatches() {
            addPermanent(player1Id, createLand("Forest"));
            Card oneMana = createCreature("One Mana", 1, 1, CardColor.GREEN);
            Card twoMana = createCreature("Two Mana", 2, 2, CardColor.GREEN);
            oneMana.setManaCost("{1}");
            twoMana.setManaCost("{2}");
            CardManaValueAtMostControlledLandsPredicate predicate =
                    new CardManaValueAtMostControlledLandsPredicate();

            assertThat(evaluator.matchesCardPredicate(oneMana, predicate, null, gd, player1Id)).isTrue();
            assertThat(evaluator.matchesCardPredicate(twoMana, predicate, null, gd, player1Id)).isFalse();

            addPermanent(player1Id, createLand("Swamp"));
            assertThat(evaluator.matchesCardPredicate(twoMana, predicate, null, gd, player1Id)).isTrue();
        }

        @Test
        @DisplayName("CardManaValueAtMostControlledTappedCreaturesPredicate counts tapped creatures")
        void cardManaValueAtMostControlledTappedCreaturesPredicateMatches() {
            addPermanent(player1Id, createCreature("Tapped One", 2, 2, CardColor.GREEN)).tap();
            addPermanent(player1Id, createCreature("Tapped Two", 2, 2, CardColor.GREEN)).tap();
            addPermanent(player1Id, createCreature("Untapped", 2, 2, CardColor.GREEN));

            Card twoMana = createCreature("Two Mana", 2, 2, CardColor.GREEN);
            twoMana.setManaCost("{2}");
            Card threeMana = createCreature("Three Mana", 3, 3, CardColor.GREEN);
            threeMana.setManaCost("{3}");
            CardManaValueAtMostControlledTappedCreaturesPredicate predicate =
                    new CardManaValueAtMostControlledTappedCreaturesPredicate();

            assertThat(evaluator.matchesCardPredicate(twoMana, predicate, null, gd, player1Id)).isTrue();
            assertThat(evaluator.matchesCardPredicate(threeMana, predicate, null, gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("CardManaValueAtMostControlledCountPredicate counts matching permanents")
        void cardManaValueAtMostControlledCountPredicateMatches() {
            addPermanent(player1Id, createCreatureWithSubtypes(
                    "Spirit One", 1, 1, CardColor.WHITE, List.of(CardSubtype.SPIRIT)));
            addPermanent(player1Id, createCreatureWithSubtypes(
                    "Spirit Two", 1, 1, CardColor.WHITE, List.of(CardSubtype.SPIRIT)));
            addPermanent(player1Id, createCreature("Bear", 2, 2, CardColor.GREEN));

            Card twoMana = createCreature("Two Mana", 2, 2, CardColor.BLUE);
            twoMana.setManaCost("{2}");
            Card threeMana = createCreature("Three Mana", 3, 3, CardColor.BLUE);
            threeMana.setManaCost("{3}");
            CardManaValueAtMostControlledCountPredicate predicate =
                    new CardManaValueAtMostControlledCountPredicate(
                            new PermanentHasSubtypePredicate(CardSubtype.SPIRIT));

            assertThat(evaluator.matchesCardPredicate(twoMana, predicate, null, gd, player1Id)).isTrue();
            assertThat(evaluator.matchesCardPredicate(threeMana, predicate, null, gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("CardManaValueLessThanSourcePowerPredicate is strict")
        void cardManaValueLessThanSourcePowerPredicateIsStrict() {
            Card sourceCard = createCreature("Narset", 3, 4, CardColor.WHITE);
            addPermanent(player1Id, sourceCard);

            Card belowPower = createCreature("Below Power", 2, 2, CardColor.BLUE);
            belowPower.setManaCost("{2}");
            Card equalToPower = createCreature("Equal to Power", 3, 3, CardColor.BLUE);
            equalToPower.setManaCost("{3}");
            CardManaValueLessThanSourcePowerPredicate predicate =
                    new CardManaValueLessThanSourcePowerPredicate();

            assertThat(evaluator.matchesCardPredicate(belowPower, predicate, sourceCard.getId(), gd, player1Id))
                    .isTrue();
            assertThat(evaluator.matchesCardPredicate(equalToPower, predicate, sourceCard.getId(), gd, player1Id))
                    .isFalse();
        }

        @Test
        @DisplayName("A source that isn't a creature has power 0 for card and permanent power filters")
        void noncreatureSourceHasPowerZero() {
            Card sourceCard = createCreature("Former creature", 3, 3, CardColor.WHITE);
            sourceCard.setType(CardType.ENCHANTMENT);
            addPermanent(player1Id, sourceCard);
            Card oneMana = createCreature("One mana", 1, 1, CardColor.BLUE);
            oneMana.setManaCost("{1}");
            Permanent target = addPermanent(player2Id, createCreature("Target", 1, 1, CardColor.BLUE));
            FilterContext ctx = FilterContext.of(gd).withSourceCardId(sourceCard.getId());

            assertThat(evaluator.matchesCardPredicate(
                    oneMana, new CardManaValueLessThanSourcePowerPredicate(), sourceCard.getId(), gd, player1Id)).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(
                    target, new PermanentPowerAtMostSourcePowerPredicate(), ctx)).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(
                    target, new PermanentPowerLessThanSourcePowerPredicate(), ctx)).isFalse();
        }

        @Test
        @DisplayName("A source that left is read by its last known power, not the power it had as the ability triggered")
        void departedSourceIsReadByItsLastKnownPower() {
            Permanent snapshot = new Permanent(createCreature("Departed", 2, 2, CardColor.WHITE));
            snapshot.setLastKnownPower(4);
            Card threeMana = createCreature("Three mana", 1, 1, CardColor.BLUE);
            threeMana.setManaCost("{3}");

            assertThat(evaluator.matchesCardPredicate(threeMana, new CardManaValueLessThanSourcePowerPredicate(),
                    snapshot.getCard().getId(), gd, player1Id, snapshot.getId(), 2, null, snapshot)).isTrue();
        }

        @Test
        @DisplayName("CardManaValueLessThanSourceCountersPredicate is strict")
        void cardManaValueLessThanSourceCountersPredicateIsStrict() {
            Card sourceCard = createCreature("Underdark Beholder", 6, 6, CardColor.BLACK);
            Permanent source = addPermanent(player1Id, sourceCard);
            source.setCounterCount(CounterType.EYEBALL, 3);

            Card belowCounters = createCreature("Below Counters", 2, 2, CardColor.BLUE);
            belowCounters.setManaCost("{2}");
            Card equalToCounters = createCreature("Equal to Counters", 3, 3, CardColor.BLUE);
            equalToCounters.setManaCost("{3}");
            CardManaValueLessThanSourceCountersPredicate predicate =
                    new CardManaValueLessThanSourceCountersPredicate(CounterType.EYEBALL);

            assertThat(evaluator.matchesCardPredicate(
                    belowCounters, predicate, sourceCard.getId(), gd, player1Id)).isTrue();
            assertThat(evaluator.matchesCardPredicate(
                    equalToCounters, predicate, sourceCard.getId(), gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("CardHasSourceChosenNamePredicate reads the source permanent's chosen name, else its snapshot")
        void cardHasSourceChosenNamePredicateReadsTheSourcePermanent() {
            Card trapCard = createCreature("Booby Trap", 0, 0, CardColor.WHITE);
            Permanent trap = addPermanent(player1Id, trapCard);
            trap.setChosenName("Grizzly Bears");
            Card bears = createCreature("Grizzly Bears", 2, 2, CardColor.GREEN);
            Card elves = createCreature("Llanowar Elves", 1, 1, CardColor.GREEN);
            CardHasSourceChosenNamePredicate predicate = new CardHasSourceChosenNamePredicate();

            assertThat(evaluator.matchesCardPredicate(bears, predicate, trapCard.getId(), gd, player2Id,
                    trap.getId(), null, null, trap)).isTrue();
            assertThat(evaluator.matchesCardPredicate(elves, predicate, trapCard.getId(), gd, player2Id,
                    trap.getId(), null, null, trap)).isFalse();
            gd.playerBattlefields.get(player1Id).remove(trap);
            assertThat(evaluator.matchesCardPredicate(bears, predicate, trapCard.getId(), gd, player2Id,
                    trap.getId(), null, null, trap)).isTrue();
            assertThat(evaluator.matchesCardPredicate(bears, predicate, trapCard.getId(), gd, player2Id)).isFalse();
        }

        @Test
        @DisplayName("bindSourceChosenName fixes the chosen name inside a filter, and matches nothing with none chosen")
        void bindSourceChosenNameFixesTheName() {
            Card bears = createCreature("Grizzly Bears", 2, 2, CardColor.GREEN);
            Card elves = createCreature("Llanowar Elves", 1, 1, CardColor.GREEN);
            CardPredicate filter = new CardAllOfPredicate(List.of(new CardTypePredicate(CardType.CREATURE),
                    new CardHasSourceChosenNamePredicate()));

            CardPredicate bound = PredicateEvaluationService.bindSourceChosenName(filter, "Grizzly Bears");
            assertThat(evaluator.matchesCardPredicate(bears, bound, null, gd)).isTrue();
            assertThat(evaluator.matchesCardPredicate(elves, bound, null, gd)).isFalse();

            CardPredicate unnamed = PredicateEvaluationService.bindSourceChosenName(filter, null);
            assertThat(evaluator.matchesCardPredicate(bears, unnamed, null, gd)).isFalse();
            assertThat(PredicateEvaluationService.bindSourceChosenName(new CardTypePredicate(CardType.CREATURE),
                    null)).isEqualTo(new CardTypePredicate(CardType.CREATURE));
        }

        @Test
        @DisplayName("bindSpellColors fixes \"shares a color with that spell\" to the spell's colors, and a colorless spell's to none")
        void bindSpellColorsFixesTheSpellsColors() {
            Card bears = createCreature("Grizzly Bears", 2, 2, CardColor.GREEN);
            Card shock = createCreature("Red Card", 1, 1, CardColor.RED);
            CardPredicate filter = new CardSharesColorWithSpellPredicate();

            assertThat(evaluator.matchesCardPredicate(bears, filter, null, gd)).isFalse();
            CardPredicate bound = PredicateEvaluationService.bindSpellColors(filter,
                    Set.of(CardColor.GREEN, CardColor.WHITE));
            assertThat(evaluator.matchesCardPredicate(bears, bound, null, gd)).isTrue();
            assertThat(evaluator.matchesCardPredicate(shock, bound, null, gd)).isFalse();

            CardPredicate colorless = PredicateEvaluationService.bindSpellColors(filter, Set.of());
            assertThat(evaluator.matchesCardPredicate(bears, colorless, null, gd)).isFalse();
            assertThat(PredicateEvaluationService.bindSpellColors(new CardTypePredicate(CardType.CREATURE), Set.of()))
                    .isEqualTo(new CardTypePredicate(CardType.CREATURE));
        }

        @Test
        @DisplayName("CardManaValueAtMostSourceCountersPredicate includes equal mana value")
        void cardManaValueAtMostSourceCountersPredicateIncludesEqualValue() {
            Card sourceCard = createCreature("Arcade Gannon", 2, 3, CardColor.WHITE);
            Permanent source = addPermanent(player1Id, sourceCard);
            source.setCounterCount(CounterType.QUEST, 1);

            Card zeroMana = createCreature("Zero Mana", 0, 0, CardColor.BLUE);
            zeroMana.setManaCost("{0}");
            Card oneMana = createCreature("One Mana", 1, 1, CardColor.BLUE);
            oneMana.setManaCost("{1}");
            Card twoMana = createCreature("Two Mana", 2, 2, CardColor.BLUE);
            twoMana.setManaCost("{2}");
            CardManaValueAtMostSourceCountersPredicate predicate =
                    new CardManaValueAtMostSourceCountersPredicate(CounterType.QUEST);

            assertThat(evaluator.matchesCardPredicate(
                    zeroMana, predicate, sourceCard.getId(), gd, player1Id)).isTrue();
            assertThat(evaluator.matchesCardPredicate(
                    oneMana, predicate, sourceCard.getId(), gd, player1Id)).isTrue();
            assertThat(evaluator.matchesCardPredicate(
                    twoMana, predicate, sourceCard.getId(), gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("CardManaValueLessThanXPredicate is strict")
        void cardManaValueLessThanXPredicateIsStrict() {
            Card belowX = createCreature("Below X", 2, 2, CardColor.BLUE);
            belowX.setManaCost("{2}");
            Card equalToX = createCreature("Equal to X", 3, 3, CardColor.BLUE);
            equalToX.setManaCost("{3}");
            CardManaValueLessThanXPredicate predicate = new CardManaValueLessThanXPredicate();

            assertThat(evaluator.matchesCardPredicate(belowX, predicate, null, gd, player1Id,
                    null, null, 3)).isTrue();
            assertThat(evaluator.matchesCardPredicate(equalToX, predicate, null, gd, player1Id,
                    null, null, 3)).isFalse();
            assertThat(evaluator.matchesCardPredicate(belowX, predicate, null, gd, player1Id,
                    null, null, null)).isFalse();
        }

        @Test
        @DisplayName("CardManaValueEqualsXPredicate matches exactly")
        void cardManaValueEqualsXPredicateMatchesExactly() {
            Card oneMana = createCreature("One Mana", 1, 1, CardColor.BLUE);
            oneMana.setManaCost("{1}");
            Card twoMana = createCreature("Two Mana", 2, 2, CardColor.BLUE);
            twoMana.setManaCost("{2}");
            CardManaValueEqualsXPredicate predicate = new CardManaValueEqualsXPredicate();

            assertThat(evaluator.matchesCardPredicate(oneMana, predicate, null, gd, player1Id,
                    null, null, 2)).isFalse();
            assertThat(evaluator.matchesCardPredicate(twoMana, predicate, null, gd, player1Id,
                    null, null, 2)).isTrue();
            assertThat(evaluator.matchesCardPredicate(oneMana, predicate, null, gd, player1Id,
                    null, null, null)).isTrue();
        }

        @Test
        @DisplayName("CardTruePredicate always returns true")
        void cardTruePredicateAlwaysMatches() {
            Card card = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));

            assertThat(evaluator.matchesCardPredicate(card, new CardTruePredicate(), null, null)).isTrue();
        }

        @Test
        @DisplayName("CardTypePredicate matches primary type")
        void cardTypePredicateMatchesPrimaryType() {
            Card card = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));

            assertThat(evaluator.matchesCardPredicate(card, new CardTypePredicate(CardType.CREATURE), null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(card, new CardTypePredicate(CardType.ARTIFACT), null, null)).isFalse();
        }

        @Test
        @DisplayName("CardTypePredicate matches additional type")
        void cardTypePredicateMatchesAdditionalType() {
            Card card = createArtifactCreature("Myr Sire", 1, 1, List.of(CardSubtype.PHYREXIAN, CardSubtype.MYR));

            assertThat(evaluator.matchesCardPredicate(card, new CardTypePredicate(CardType.ARTIFACT), null, null)).isTrue();
        }

        @Test
        @DisplayName("CardSharesCardTypeWithImprintedCardPredicate matches broadly before a cost is paid")
        void cardTypeSharingPredicateMatchesBeforeCostImprintsCard() {
            Card source = new Card();
            Card target = createCreature("Bear", 2, 2, CardColor.GREEN);

            assertThat(evaluator.matchesCardPredicate(target,
                    new CardSharesCardTypeWithImprintedCardPredicate(), source.getId(), gd, player1Id)).isTrue();
        }

        @Test
        @DisplayName("CardSharesCardTypeWithImprintedCardPredicate compares types after a cost is paid")
        void cardTypeSharingPredicateUsesImprintedCardWhenPresent() {
            Card source = new Card();
            Card imprinted = createCreature("Elf", 1, 1, CardColor.GREEN);
            Card creature = createCreature("Bear", 2, 2, CardColor.GREEN);
            Card instant = new Card();
            instant.setType(CardType.INSTANT);
            gd.imprintedCards.put(source.getId(), imprinted);

            var predicate = new CardSharesCardTypeWithImprintedCardPredicate();
            assertThat(evaluator.matchesCardPredicate(creature, predicate, source.getId(), gd, player1Id)).isTrue();
            assertThat(evaluator.matchesCardPredicate(instant, predicate, source.getId(), gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("CardSharesCreatureTypeWithControlledCreatureOrGraveyardPredicate checks both zones")
        void creatureTypeSharingPredicateChecksBattlefieldAndGraveyard() {
            addPermanent(player1Id, createCreatureWithSubtypes(
                    "Bear", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            gd.playerGraveyards.get(player1Id).add(createCreatureWithSubtypes(
                    "Elf", 1, 1, CardColor.GREEN, List.of(CardSubtype.ELF)));

            CardSharesCreatureTypeWithControlledCreatureOrGraveyardPredicate predicate =
                    new CardSharesCreatureTypeWithControlledCreatureOrGraveyardPredicate();

            assertThat(evaluator.matchesCardPredicate(
                    createCreatureWithSubtypes("Another Bear", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)),
                    predicate, null, gd, player1Id)).isTrue();
            assertThat(evaluator.matchesCardPredicate(
                    createCreatureWithSubtypes("Another Elf", 1, 1, CardColor.GREEN, List.of(CardSubtype.ELF)),
                    predicate, null, gd, player1Id)).isTrue();
            assertThat(evaluator.matchesCardPredicate(
                    createCreatureWithSubtypes("Bird", 1, 1, CardColor.BLUE, List.of(CardSubtype.BIRD)),
                    predicate, null, gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("CardPowerToughnessTotalAtMostPredicate matches cards at or below the total")
        void cardPowerToughnessTotalAtMostPredicateMatches() {
            Card eligible = createCreature("Grizzly Bears", 2, 3, CardColor.GREEN);
            Card tooLarge = createCreature("Air Elemental", 4, 4, CardColor.BLUE);
            Card withoutPowerToughness = createLand("Forest");

            CardPowerToughnessTotalAtMostPredicate predicate = new CardPowerToughnessTotalAtMostPredicate(5);

            assertThat(evaluator.matchesCardPredicate(eligible, predicate, null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(tooLarge, predicate, null, null)).isFalse();
            assertThat(evaluator.matchesCardPredicate(withoutPowerToughness, predicate, null, null)).isFalse();
        }

        @Test
        @DisplayName("CardToughnessAtLeastPredicate matches cards at or above the toughness")
        void cardToughnessAtLeastPredicateMatches() {
            Card eligible = createCreature("Wall of Frost", 0, 7, CardColor.BLUE);
            Card tooSmall = createCreature("Grizzly Bears", 2, 2, CardColor.GREEN);
            Card withoutToughness = createLand("Forest");

            CardToughnessAtLeastPredicate predicate = new CardToughnessAtLeastPredicate(6);

            assertThat(evaluator.matchesCardPredicate(eligible, predicate, null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(tooSmall, predicate, null, null)).isFalse();
            assertThat(evaluator.matchesCardPredicate(withoutToughness, predicate, null, null)).isFalse();
        }

        @Test
        @DisplayName("How a card was put into a graveyard this turn tells milled from put there from a library, and discarded")
        void cardPutIntoGraveyardMatchesTheWayItWasPutThere() {
            Card milled = putIntoGraveyard("Milled", Zone.LIBRARY, ZoneChangeCause.MILL);
            Card surveilled = putIntoGraveyard("Surveilled", Zone.LIBRARY, ZoneChangeCause.SURVEIL);
            Card discarded = putIntoGraveyard("Discarded", Zone.HAND, ZoneChangeCause.DISCARD);
            Card died = putIntoGraveyard("Died", Zone.BATTLEFIELD, ZoneChangeCause.DESTROY);
            Card longThere = createCreature("Long There", 1, 1, CardColor.GREEN);
            List<Card> all = List.of(milled, surveilled, discarded, died, longThere);

            assertThat(putThere(all, Way.FROM_ANYWHERE)).containsExactly(milled, surveilled, discarded, died);
            assertThat(putThere(all, Way.FROM_LIBRARY)).containsExactly(milled, surveilled);
            assertThat(putThere(all, Way.MILLED)).containsExactly(milled);
            assertThat(putThere(all, Way.DISCARDED)).containsExactly(discarded);
            assertThat(putThere(all, Way.FROM_BATTLEFIELD)).containsExactly(died);
            assertThat(putThere(all, Way.FROM_ELSEWHERE_THAN_BATTLEFIELD))
                    .containsExactly(milled, surveilled, discarded);
        }

        private Card putIntoGraveyard(String name, Zone from, ZoneChangeCause cause) {
            Card card = createCreature(name, 1, 1, CardColor.GREEN);
            gd.recordEarlierThisTurn(new ZoneChangeEvent(card, player1Id, from, Zone.GRAVEYARD, cause, null, null));
            return card;
        }

        private List<Card> putThere(List<Card> cards, Way way) {
            return cards.stream().filter(card -> evaluator.matchesCardPredicate(card,
                    CardPutIntoGraveyardPredicate.thisTurn(way), null, gd, player1Id)).toList();
        }

        @Test
        @DisplayName("CardSubtypePredicate matches subtype")
        void cardSubtypePredicateMatches() {
            Card card = createCreature("Elf", 1, 1, CardColor.GREEN);
            card.setSubtypes(List.of(CardSubtype.ELF));

            assertThat(evaluator.matchesCardPredicate(card, new CardSubtypePredicate(CardSubtype.ELF), null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(card, new CardSubtypePredicate(CardSubtype.GOBLIN), null, null)).isFalse();
        }

        @Test
        @DisplayName("CardHasSourceChosenSubtypePredicate uses the source permanent's choice")
        void cardHasSourceChosenSubtypePredicateMatchesSourceChoice() {
            Card sourceCard = createArtifact("Belbe's Portal");
            Permanent source = addPermanent(player1Id, sourceCard);
            source.setChosenSubtype(CardSubtype.BEAR);

            Card bear = createCreatureWithSubtypes("Bear", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));
            Card elf = createCreatureWithSubtypes("Elf", 1, 1, CardColor.GREEN, List.of(CardSubtype.ELF));
            Card changeling = createChangelingCreature("Changeling");
            Card nonCreatureElf = createArtifact("Kindred Spell");
            nonCreatureElf.setSubtypes(List.of(CardSubtype.BEAR));
            CardHasSourceChosenSubtypePredicate predicate = new CardHasSourceChosenSubtypePredicate();

            assertThat(evaluator.matchesCardPredicate(bear, predicate, sourceCard.getId(), gd, player1Id)).isTrue();
            assertThat(evaluator.matchesCardPredicate(elf, predicate, sourceCard.getId(), gd, player1Id)).isFalse();
            assertThat(evaluator.matchesCardPredicate(changeling, predicate, sourceCard.getId(), gd, player1Id)).isTrue();
            assertThat(evaluator.matchesCardPredicate(nonCreatureElf, new CardHasSourceChosenSubtypePredicate(false),
                    sourceCard.getId(), gd, player1Id)).isTrue();
            assertThat(evaluator.matchesCardPredicate(nonCreatureElf, predicate, sourceCard.getId(), gd, player1Id))
                    .isFalse();
        }

        @Test
        @DisplayName("CardSharesCreatureTypeWithSourcePredicate uses the source's effective type")
        void cardSharesCreatureTypeWithSourcePredicateMatchesEffectiveSourceType() {
            Card sourceCard = createCreatureWithSubtypes(
                    "Mistform Warchief", 1, 3, CardColor.BLUE, List.of(CardSubtype.ILLUSION));
            Permanent source = addPermanent(player1Id, sourceCard);
            Card illusion = createCreatureWithSubtypes(
                    "Illusion", 2, 1, CardColor.BLUE, List.of(CardSubtype.ILLUSION));
            Card giant = createCreatureWithSubtypes(
                    "Giant", 3, 3, CardColor.RED, List.of(CardSubtype.GIANT));
            Card artifact = createArtifact("Illusion Artifact");
            artifact.setSubtypes(List.of(CardSubtype.ILLUSION));
            CardSharesCreatureTypeWithSourcePredicate predicate = new CardSharesCreatureTypeWithSourcePredicate();

            assertThat(evaluator.matchesCardPredicate(illusion, predicate, sourceCard.getId(), gd, player1Id))
                    .isTrue();
            assertThat(evaluator.matchesCardPredicate(giant, predicate, sourceCard.getId(), gd, player1Id))
                    .isFalse();
            assertThat(evaluator.matchesCardPredicate(artifact, predicate, sourceCard.getId(), gd, player1Id))
                    .isFalse();

            gd.addFloatingEffect(com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect.onPermanent(
                    "test", null, null, new com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect(
                            CardSubtype.GIANT, com.github.laxika.magicalvibes.model.effect.Subjects.target(), true),
                    source.getId(), com.github.laxika.magicalvibes.model.effect.Duration.UNTIL_END_OF_TURN));

            assertThat(evaluator.matchesCardPredicate(illusion, predicate, sourceCard.getId(), gd, player1Id))
                    .isFalse();
            assertThat(evaluator.matchesCardPredicate(giant, predicate, sourceCard.getId(), gd, player1Id))
                    .isTrue();
        }

        @Test
        @DisplayName("CardHasTypeChosenThisResolutionPredicate matches any type a player chose")
        void cardHasTypeChosenThisResolutionReadsEachPlayersAnswer() {
            StackEntry resolving = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), player1Id, "Source",
                    List.of());
            resolving.getChosenSubtypes().put(player1Id, CardSubtype.ELF);
            resolving.getChosenSubtypes().put(player2Id, CardSubtype.GOBLIN);
            gd.pendingEffectResolutionEntry = resolving;
            Card goblin = createCreatureWithSubtypes("Goblin", 1, 1, CardColor.RED, List.of(CardSubtype.GOBLIN));
            Card bear = createCreatureWithSubtypes("Bear", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));

            assertThat(evaluator.matchesCardPredicate(goblin, new CardHasTypeChosenThisResolutionPredicate(), null,
                    gd, player1Id)).isTrue();
            assertThat(evaluator.matchesCardPredicate(bear, new CardHasTypeChosenThisResolutionPredicate(), null,
                    gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("CardHasSourceChosenCardTypePredicate uses the source permanent's choice")
        void cardHasSourceChosenCardTypePredicateMatchesSourceChoice() {
            Card sourceCard = createArtifact("Arachne");
            Permanent source = addPermanent(player1Id, sourceCard);
            source.setChosenCardType(CardType.INSTANT);

            Card instant = new Card();
            instant.setType(CardType.INSTANT);
            Card sorcery = new Card();
            sorcery.setType(CardType.SORCERY);
            CardHasSourceChosenCardTypePredicate predicate = new CardHasSourceChosenCardTypePredicate();

            assertThat(evaluator.matchesCardPredicate(instant, predicate, sourceCard.getId(), gd, player1Id))
                    .isTrue();
            assertThat(evaluator.matchesCardPredicate(sorcery, predicate, sourceCard.getId(), gd, player1Id))
                    .isFalse();
        }

        @Test
        @DisplayName("CardHasSourceChosenColorPredicate matches every color of a multicolored card")
        void cardHasSourceChosenColorPredicateMatchesSourceChoice() {
            Card sourceCard = createArtifact("Jeweled Torque");
            Permanent source = addPermanent(player1Id, sourceCard);
            source.setChosenColor(CardColor.GREEN);

            Card green = createCreature("Green Creature", 2, 2, CardColor.GREEN);
            Card multicolored = createCreature("Green White Creature", 2, 2, CardColor.GREEN);
            multicolored.setColors(List.of(CardColor.GREEN, CardColor.WHITE));
            Card red = createCreature("Red Creature", 2, 2, CardColor.RED);
            CardHasSourceChosenColorPredicate predicate = new CardHasSourceChosenColorPredicate();

            assertThat(evaluator.matchesCardPredicate(green, predicate, sourceCard.getId(), gd, player1Id)).isTrue();
            assertThat(evaluator.matchesCardPredicate(multicolored, predicate, sourceCard.getId(), gd, player1Id))
                    .isTrue();
            assertThat(evaluator.matchesCardPredicate(red, predicate, sourceCard.getId(), gd, player1Id)).isFalse();
        }

        @Test
        @DisplayName("CardHasSourceChosenColorPredicate of a gained ability reads only the color chosen for it")
        void cardHasSourceChosenColorPredicateOfGainedAbilityReadsItsChoice() {
            Card sourceCard = createArtifact("Jeweled Torque");
            Permanent source = addPermanent(player1Id, sourceCard);
            source.setChosenColor(CardColor.GREEN);
            String gainLink = LinkedScope.gainLink(UUID.randomUUID());
            source.updateChoices(gainLink, choices -> choices.withColor(CardColor.RED));

            Card green = createCreature("Green Creature", 2, 2, CardColor.GREEN);
            Card red = createCreature("Red Creature", 2, 2, CardColor.RED);
            CardHasSourceChosenColorPredicate predicate = new CardHasSourceChosenColorPredicate();

            assertThat(evaluator.matchesCardPredicateForAbility(green, predicate, sourceCard.getId(), gd, player1Id,
                    null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicateForAbility(green, predicate, sourceCard.getId(), gd, player1Id,
                    null, gainLink)).isFalse();
            assertThat(evaluator.matchesCardPredicateForAbility(red, predicate, sourceCard.getId(), gd, player1Id,
                    null, gainLink)).isTrue();
            assertThat(evaluator.matchesCardPredicateForAbility(green, predicate, sourceCard.getId(), gd, player1Id,
                    null, LinkedScope.gainLink(UUID.randomUUID()))).isFalse();
        }

        @Test
        @DisplayName("CardNameInControllerGraveyardPredicate matches a name in the perspective player's graveyard")
        void cardNameInControllerGraveyardPredicateMatches() {
            Card matchingCard = createCreature("Shock", 0, 0, CardColor.RED);
            gd.playerGraveyards.get(player1Id).add(matchingCard);

            CardNameInControllerGraveyardPredicate predicate = new CardNameInControllerGraveyardPredicate();

            assertThat(evaluator.matchesCardPredicate(createCreature("Shock", 0, 0, CardColor.RED),
                    predicate, null, gd, player1Id)).isTrue();
            assertThat(evaluator.matchesCardPredicate(createCreature("Lightning Bolt", 0, 0, CardColor.RED),
                    predicate, null, gd, player1Id)).isFalse();
            assertThat(evaluator.matchesCardPredicate(createCreature("Shock", 0, 0, CardColor.RED),
                    predicate, null, gd, player2Id)).isFalse();
        }

        @Test
        @DisplayName("CardKeywordPredicate matches keyword")
        void cardKeywordPredicateMatches() {
            Card card = createMirranCrusader();

            assertThat(evaluator.matchesCardPredicate(card, new CardKeywordPredicate(Keyword.DOUBLE_STRIKE), null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(card, new CardKeywordPredicate(Keyword.FLYING), null, null)).isFalse();
        }

        @Test
        @DisplayName("CardIsSelfPredicate matches source card")
        void cardIsSelfPredicateMatches() {
            Card card = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));

            assertThat(evaluator.matchesCardPredicate(card, new CardIsSelfPredicate(), card.getId(), null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(card, new CardIsSelfPredicate(), UUID.randomUUID(), null)).isFalse();
            assertThat(evaluator.matchesCardPredicate(card, new CardIsSelfPredicate(), null, null)).isFalse();
        }

        @Test
        @DisplayName("CardColorPredicate matches card color")
        void cardColorPredicateMatches() {
            Card card = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));

            assertThat(evaluator.matchesCardPredicate(card, new CardColorPredicate(CardColor.GREEN), null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(card, new CardColorPredicate(CardColor.RED), null, null)).isFalse();
        }

        @Test
        @DisplayName("CardColorPredicate matches every colour of a multicoloured card")
        void cardColorPredicateMatchesMulticolour() {
            Card card = createCreatureWithSubtypes("Golgari Spy", 2, 2, CardColor.BLACK, List.of());
            card.setColors(List.of(CardColor.BLACK, CardColor.GREEN));

            // A Black-Green card is both black and green (order-independent), not red.
            assertThat(evaluator.matchesCardPredicate(card, new CardColorPredicate(CardColor.BLACK), null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(card, new CardColorPredicate(CardColor.GREEN), null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(card, new CardColorPredicate(CardColor.RED), null, null)).isFalse();
        }

        @Test
        @DisplayName("CardIsMulticoloredPredicate matches only two-or-more-colour cards")
        void cardIsMulticoloredPredicateMatches() {
            Card multicolored = createCreatureWithSubtypes("Golgari Spy", 2, 2, CardColor.BLACK, List.of());
            multicolored.setColors(List.of(CardColor.BLACK, CardColor.GREEN));
            Card monocolored = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));
            Card colorless = createCreatureWithSubtypes("Ornithopter", 0, 2, CardColor.GREEN, List.of());
            colorless.setColors(List.of());

            assertThat(evaluator.matchesCardPredicate(multicolored, new CardIsMulticoloredPredicate(), null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(monocolored, new CardIsMulticoloredPredicate(), null, null)).isFalse();
            assertThat(evaluator.matchesCardPredicate(colorless, new CardIsMulticoloredPredicate(), null, null)).isFalse();
        }

        @Test
        @DisplayName("CardHasExactlyTwoColorsPredicate excludes cards with fewer or more colors")
        void cardHasExactlyTwoColorsPredicateMatchesOnlyExactlyTwoColors() {
            Card exactlyTwo = createCreatureWithSubtypes("Gold Creature", 2, 2, CardColor.BLACK, List.of());
            exactlyTwo.setColors(List.of(CardColor.BLACK, CardColor.GREEN));
            Card threeColors = createCreatureWithSubtypes("Bant Creature", 2, 2, CardColor.WHITE, List.of());
            threeColors.setColors(List.of(CardColor.WHITE, CardColor.BLUE, CardColor.GREEN));
            Card oneColor = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of());

            assertThat(evaluator.matchesCardPredicate(exactlyTwo,
                    new CardHasExactlyTwoColorsPredicate(), null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(threeColors,
                    new CardHasExactlyTwoColorsPredicate(), null, null)).isFalse();
            assertThat(evaluator.matchesCardPredicate(oneColor,
                    new CardHasExactlyTwoColorsPredicate(), null, null)).isFalse();
        }

        @Test
        @DisplayName("CardIsDoubleFacedPredicate excludes cards with modeled non-DFC faces")
        void cardIsDoubleFacedPredicateMatchesPhysicalDoubleFacedCards() {
            Card transforming = createCreature("Transforming Creature", 2, 2, CardColor.GREEN);
            transforming.setBackFaceCard(new Card());
            transforming.setKeywords(EnumSet.of(Keyword.TRANSFORM));

            Card battle = createBattle("Battle");
            battle.setBackFaceCard(new Card());

            Card split = new Card();
            split.setBackFaceCard(new Card());
            split.setKeywords(EnumSet.of(Keyword.AFTERMATH));

            Card meld = createCreature("Meld Card", 2, 2, CardColor.WHITE);
            meld.setBackFaceCard(new Card());
            meld.setKeywords(EnumSet.of(Keyword.MELD));

            assertThat(evaluator.matchesCardPredicate(transforming,
                    new CardIsDoubleFacedPredicate(), null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(battle,
                    new CardIsDoubleFacedPredicate(), null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(split,
                    new CardIsDoubleFacedPredicate(), null, null)).isFalse();
            assertThat(evaluator.matchesCardPredicate(meld,
                    new CardIsDoubleFacedPredicate(), null, null)).isFalse();
        }

        @Test
        @DisplayName("CardIsAuraPredicate matches aura cards")
        void cardIsAuraPredicateMatches() {
            Card aura = createAura("Heart of Light", PreventDamageEffect.dealtBy(new PermanentIsHostOfSourceAuraPredicate()));
            Card nonAura = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));

            assertThat(evaluator.matchesCardPredicate(aura, new CardIsAuraPredicate(), null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(nonAura, new CardIsAuraPredicate(), null, null)).isFalse();
        }

        @Test
        @DisplayName("CardAllOf(LAND, BASIC) matches only basic lands")
        void cardAllOfBasicLandMatches() {
            Card basicLand = createLand("Forest");
            basicLand.setSupertypes(Set.of(CardSupertype.BASIC));
            Card nonBasicLand = createLand("Wasteland");
            Card nonLand = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));

            CardAllOfPredicate basicLandFilter = new CardAllOfPredicate(List.of(
                    new CardSupertypePredicate(CardSupertype.BASIC),
                    new CardTypePredicate(CardType.LAND)));

            assertThat(evaluator.matchesCardPredicate(basicLand, basicLandFilter, null, null)).isTrue();
            assertThat(evaluator.matchesCardPredicate(nonBasicLand, basicLandFilter, null, null)).isFalse();
            assertThat(evaluator.matchesCardPredicate(nonLand, basicLandFilter, null, null)).isFalse();
        }

        @Test
        @DisplayName("CardNotPredicate negates")
        void cardNotPredicateNegates() {
            Card card = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));

            assertThat(evaluator.matchesCardPredicate(card, new CardNotPredicate(new CardTypePredicate(CardType.CREATURE)), null, null)).isFalse();
            assertThat(evaluator.matchesCardPredicate(card, new CardNotPredicate(new CardTypePredicate(CardType.ARTIFACT)), null, null)).isTrue();
        }

        @Test
        @DisplayName("CardAllOfPredicate requires all sub-predicates")
        void cardAllOfPredicateRequiresAll() {
            Card card = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));

            assertThat(evaluator.matchesCardPredicate(card, new CardAllOfPredicate(List.of(
                    new CardTypePredicate(CardType.CREATURE),
                    new CardColorPredicate(CardColor.GREEN)
            )), null, null)).isTrue();

            assertThat(evaluator.matchesCardPredicate(card, new CardAllOfPredicate(List.of(
                    new CardTypePredicate(CardType.CREATURE),
                    new CardColorPredicate(CardColor.RED)
            )), null, null)).isFalse();
        }

        @Test
        @DisplayName("CardAnyOfPredicate requires any sub-predicate")
        void cardAnyOfPredicateRequiresAny() {
            Card card = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));

            assertThat(evaluator.matchesCardPredicate(card, new CardAnyOfPredicate(List.of(
                    new CardTypePredicate(CardType.ARTIFACT),
                    new CardColorPredicate(CardColor.GREEN)
            )), null, null)).isTrue();

            assertThat(evaluator.matchesCardPredicate(card, new CardAnyOfPredicate(List.of(
                    new CardTypePredicate(CardType.ARTIFACT),
                    new CardColorPredicate(CardColor.RED)
            )), null, null)).isFalse();
        }

        @Test
        @DisplayName("CardDoesNotShareColorWithSourceControlledCreaturePredicate compares source controller creatures")
        void cardDoesNotShareColorWithSourceControlledCreaturePredicateMatches() {
            Card sourceCard = createEnchantment("Source");
            addPermanent(player1Id, sourceCard);
            addPermanent(player1Id, createCreature("Green Creature", 2, 2, CardColor.GREEN));
            Card whiteCard = createCreature("White Creature", 1, 1, CardColor.WHITE);
            Card greenCard = createCreature("Green Spell", 1, 1, CardColor.GREEN);

            CardPredicate predicate = new CardDoesNotShareColorWithSourceControlledCreaturePredicate();

            assertThat(evaluator.matchesCardPredicate(whiteCard, predicate, sourceCard.getId(), gd, player2Id))
                    .isTrue();
            assertThat(evaluator.matchesCardPredicate(greenCard, predicate, sourceCard.getId(), gd, player2Id))
                    .isFalse();
        }
    }

    // ===== matchesPermanentPredicate =====

    @Nested
    @DisplayName("matchesPermanentPredicate")
    class MatchesPermanentPredicate {

        @Test
        @DisplayName("Cast-from-hand predicates match only a permanent whose spell was cast from its caster's own hand")
        void castFromHandPredicatesExcludeAnotherPlayersHand() {
            Permanent fromOwnHand = addPermanent(player1Id, createCreature("Own Hand", 2, 2, CardColor.GREEN));
            Permanent fromOtherHand = addPermanent(player1Id, createCreature("Other Hand", 2, 2, CardColor.GREEN));
            for (Permanent permanent : List.of(fromOwnHand, fromOtherHand)) {
                permanent.setCast(true);
                permanent.setCastFromZone(Zone.HAND);
            }
            fromOtherHand.setCastFromAnotherPlayersHand(true);
            PermanentCastFromZonePredicate castFrom = new PermanentCastFromZonePredicate(Zone.HAND);
            PermanentEnteredOrCastFromZonePredicate cameFrom = new PermanentEnteredOrCastFromZonePredicate(Zone.HAND);

            assertThat(evaluator.matchesPermanentPredicate(gd, fromOwnHand, castFrom)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, fromOtherHand, castFrom)).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gd, fromOwnHand, cameFrom)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, fromOtherHand, cameFrom)).isFalse();
        }

        @Test
        @DisplayName("PermanentControlledByMonarchPredicate follows the permanent's current controller")
        void controlledByMonarchPredicateMatchesCurrentMonarch() {
            Permanent permanent = addPermanent(player2Id,
                    createCreature("Monarch's Creature", 2, 2, CardColor.GREEN));
            Permanent otherPermanent = addPermanent(player1Id,
                    createCreature("Other Creature", 2, 2, CardColor.GREEN));
            PermanentControlledByMonarchPredicate predicate = new PermanentControlledByMonarchPredicate();

            gd.monarchPlayerId = player2Id;
            assertThat(evaluator.matchesPermanentPredicate(gd, permanent, predicate)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, otherPermanent, predicate)).isFalse();

            gd.monarchPlayerId = player1Id;
            assertThat(evaluator.matchesPermanentPredicate(gd, permanent, predicate)).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gd, otherPermanent, predicate)).isTrue();
        }

        @Test
        @DisplayName("PermanentIsRingBearerPredicate matches only the creature its controller chose as Ring-bearer")
        void ringBearerPredicateMatchesItsControllersRingBearer() {
            Permanent bearer = addPermanent(player1Id, createCreature("Bearer", 2, 2, CardColor.GREEN));
            Permanent other = addPermanent(player1Id, createCreature("Other", 2, 2, CardColor.GREEN));
            Permanent opponents = addPermanent(player2Id, createCreature("Opponent's", 2, 2, CardColor.GREEN));
            PermanentIsRingBearerPredicate predicate = new PermanentIsRingBearerPredicate();

            assertThat(evaluator.matchesPermanentPredicate(gd, bearer, predicate)).isFalse();

            gd.temptByRing(player1Id);
            gd.setRingBearer(player1Id, bearer.getId());
            assertThat(evaluator.matchesPermanentPredicate(gd, bearer, predicate)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, other, predicate)).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gd, opponents, predicate)).isFalse();
        }

        @Test
        @DisplayName("PermanentSharesCardTypeWithTriggeringPermanentPredicate compares with the triggering permanent's last-known types")
        void sharesCardTypeWithTriggeringPermanentPredicateComparesWithTheTriggeringPermanent() {
            Permanent creature = addPermanent(player2Id, createCreature("Creature", 2, 2, CardColor.GREEN));
            Permanent enchantment = addPermanent(player2Id, createEnchantment("Enchantment"));
            Permanent departedArtifactCreature = new Permanent(
                    createArtifactCreature("Departed", 1, 1, List.of()));
            var predicate = new PermanentSharesCardTypeWithTriggeringPermanentPredicate();
            FilterContext context = FilterContext.of(gd).withTriggeringPermanentSnapshot(departedArtifactCreature);

            assertThat(evaluator.matchesPermanentPredicate(creature, predicate, context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(enchantment, predicate, context)).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(creature, predicate, FilterContext.of(gd))).isFalse();
        }

        @Test
        @DisplayName("PermanentSharesCardTypeWithTriggeringPermanentPredicate compares with the triggering permanent on the battlefield first")
        void sharesCardTypeWithTriggeringPermanentPredicatePrefersThePermanentOnTheBattlefield() {
            Permanent creature = addPermanent(player2Id, createCreature("Creature", 2, 2, CardColor.GREEN));
            Permanent artifact = addPermanent(player2Id, createArtifact("Artifact"));
            Permanent enteredArtifact = addPermanent(player1Id, createArtifact("Entered"));
            Permanent staleCreatureSnapshot = new Permanent(createCreature("Stale", 1, 1, CardColor.GREEN));
            var predicate = new PermanentSharesCardTypeWithTriggeringPermanentPredicate();
            FilterContext context = FilterContext.of(gd)
                    .withTriggeringPermanentId(enteredArtifact.getId())
                    .withTriggeringPermanentSnapshot(staleCreatureSnapshot);

            assertThat(evaluator.matchesPermanentPredicate(artifact, predicate, context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(creature, predicate, context)).isFalse();
        }

        @Test
        @DisplayName("PermanentSharesCardTypeWithTriggeringPermanentPredicate reads a triggering permanent that left from its departure snapshot")
        void sharesCardTypeWithTriggeringPermanentPredicateReadsTheDepartureSnapshot() {
            Permanent creature = addPermanent(player2Id, createCreature("Creature", 2, 2, CardColor.GREEN));
            Permanent enchantment = addPermanent(player2Id, createEnchantment("Enchantment"));
            Permanent departedCreature = new Permanent(createCreature("Departed", 1, 1, CardColor.GREEN));
            gd.turnRecords.departedPermanentSnapshots.put(departedCreature.getCard().getId(), departedCreature);
            var predicate = new PermanentSharesCardTypeWithTriggeringPermanentPredicate();
            FilterContext context = FilterContext.of(gd).withTriggeringPermanentId(departedCreature.getId());

            assertThat(evaluator.matchesPermanentPredicate(creature, predicate, context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(enchantment, predicate, context)).isFalse();
        }

        @Test
        @DisplayName("PermanentSharesCardTypeWithTriggeringPermanentPredicate.permanentType() doesn't count a shared kindred type")
        void sharesPermanentTypeWithTriggeringPermanentIgnoresKindred() {
            Card kindredArtifactCard = createArtifact("Kindred Artifact");
            kindredArtifactCard.setAdditionalTypes(Set.of(CardType.KINDRED));
            Permanent kindredArtifact = addPermanent(player2Id, kindredArtifactCard);
            Card kindredEnchantmentCard = createEnchantment("Kindred Enchantment");
            kindredEnchantmentCard.setAdditionalTypes(Set.of(CardType.KINDRED));
            Permanent departedKindredEnchantment = new Permanent(kindredEnchantmentCard);
            FilterContext context = FilterContext.of(gd).withTriggeringPermanentSnapshot(departedKindredEnchantment);

            assertThat(evaluator.matchesPermanentPredicate(kindredArtifact,
                    new PermanentSharesCardTypeWithTriggeringPermanentPredicate(), context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(kindredArtifact,
                    PermanentSharesCardTypeWithTriggeringPermanentPredicate.permanentType(), context)).isFalse();
        }

        @Test
        @DisplayName("PermanentControlledByTriggeringPermanentControllerPredicate follows the triggering permanent's controller")
        void controlledByTriggeringPermanentControllerPredicateFollowsItsController() {
            Permanent entered = addPermanent(player2Id, createCreature("Entered", 2, 2, CardColor.GREEN));
            Permanent sameController = addPermanent(player2Id, createArtifact("Same Controller"));
            Permanent otherController = addPermanent(player1Id, createArtifact("Other Controller"));
            var predicate = new PermanentControlledByTriggeringPermanentControllerPredicate();
            FilterContext context = FilterContext.of(gd)
                    .withSourceControllerId(player1Id)
                    .withTriggeringPermanentId(entered.getId());

            assertThat(evaluator.matchesPermanentPredicate(sameController, predicate, context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(otherController, predicate, context)).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(sameController, predicate,
                    FilterContext.of(gd).withTriggeringPermanentId(UUID.randomUUID()))).isFalse();
        }

        @Test
        @DisplayName("PermanentControlledByTriggeringPlayerPredicate matches the triggering player's permanents only")
        void controlledByTriggeringPlayerPredicateMatchesThatPlayersPermanents() {
            Permanent damagedPlayers = addPermanent(player2Id, createArtifact("Damaged Player's"));
            Permanent controllers = addPermanent(player1Id, createArtifact("Controller's"));
            var predicate = new PermanentControlledByTriggeringPlayerPredicate();
            FilterContext context = FilterContext.of(gd)
                    .withSourceControllerId(player1Id)
                    .withTriggeringPlayerId(player2Id);

            assertThat(evaluator.matchesPermanentPredicate(damagedPlayers, predicate, context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(controllers, predicate, context)).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(damagedPlayers, predicate,
                    FilterContext.of(gd).withSourceControllerId(player1Id))).isFalse();
        }

        @Test
        @DisplayName("PermanentPutOntoBattlefieldBySourcePredicate matches what the source's ability put onto the battlefield")
        void putOntoBattlefieldBySourcePredicateMatchesWhatTheSourcePut() {
            Permanent source = addPermanent(player1Id, createArtifact("Source"));
            Permanent putBySource = addPermanent(player1Id, createArtifact("Put By Source"));
            putBySource.setPutOntoBattlefieldWithAbilitySourcePermanentId(source.getId());
            Permanent cast = addPermanent(player1Id, createArtifact("Cast"));
            var predicate = new PermanentPutOntoBattlefieldBySourcePredicate();
            FilterContext context = FilterContext.of(gd).withSourcePermanentId(source.getId());

            assertThat(evaluator.matchesPermanentPredicate(putBySource, predicate, context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(cast, predicate, context)).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(putBySource, predicate,
                    FilterContext.of(gd).withSourcePermanentId(cast.getId()))).isFalse();
        }

        @Test
        @DisplayName("PermanentIsTargetOfTriggeringSpellPredicate matches what the triggering spell targets")
        void targetOfTriggeringSpellPredicateMatchesTheSpellsTargets() {
            Permanent targeted = addPermanent(player2Id, createArtifact("Targeted"));
            Permanent other = addPermanent(player2Id, createArtifact("Other"));
            var predicate = new PermanentIsTargetOfTriggeringSpellPredicate();
            FilterContext context = FilterContext.of(gd).withTriggeringSpellTargetIds(List.of(targeted.getId()));

            assertThat(evaluator.matchesPermanentPredicate(targeted, predicate, context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(other, predicate, context)).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(targeted, predicate, FilterContext.of(gd))).isFalse();
        }

        @Test
        @DisplayName("PermanentIsCreaturePredicate matches creature")
        void creaturePredicateMatches() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsCreaturePredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentIsCreaturePredicate rejects non-creature")
        void creaturePredicateRejectsNonCreature() {
            Permanent perm = addPermanent(player1Id, createLand("Forest"));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsCreaturePredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentCastForWarpCostPredicate matches only warp-cast permanents")
        void castForWarpCostPredicateMatchesOnlyWarpCasts() {
            Permanent warped = addPermanent(player1Id, createCreature("Warped Creature", 2, 2, CardColor.RED));
            Permanent normallyCast = addPermanent(player1Id, createCreature("Normal Creature", 2, 2, CardColor.RED));
            warped.setCastWithWarp(true);

            PermanentCastForWarpCostPredicate predicate = new PermanentCastForWarpCostPredicate();
            assertThat(evaluator.matchesPermanentPredicate(gd, warped, predicate)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, normallyCast, predicate)).isFalse();
        }

        @Test
        @DisplayName("Name predicates reject face-down permanents with no name")
        void namePredicatesRejectFaceDownPermanents() {
            Permanent faceDownWirefly = addPermanent(player1Id,
                    createCreature("Wirefly", 2, 2, null));
            faceDownWirefly.setFaceDown(2, 2, Set.of(CardType.CREATURE));
            Permanent faceUpWirefly = addPermanent(player1Id,
                    createCreature("Wirefly", 2, 2, null));

            PermanentNamedPredicate namedWirefly = new PermanentNamedPredicate("Wirefly");
            assertThat(evaluator.matchesPermanentPredicate(gd, faceDownWirefly, namedWirefly)).isFalse();
            CharacteristicState faceDownState = new CharacteristicState(
                    faceDownWirefly.getCard(), faceDownWirefly);
            assertThat(evaluator.matchesPermanentPredicate(
                    faceDownState, faceDownWirefly, namedWirefly, FilterContext.of(gd))).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gd, faceUpWirefly, namedWirefly)).isTrue();
        }

        @Test
        @DisplayName("Two face-down permanents without names do not share a name")
        void namelessPermanentsDoNotShareAName() {
            Permanent first = addPermanent(player1Id,
                    createCreature("Wirefly", 2, 2, null));
            first.setFaceDown(2, 2, Set.of(CardType.CREATURE));
            Permanent second = addPermanent(player1Id,
                    createCreature("Wirefly", 2, 2, null));
            second.setFaceDown(2, 2, Set.of(CardType.CREATURE));

            FilterContext sourceContext = FilterContext.of(gd)
                    .withSourceCardId(first.getCard().getId());
            assertThat(evaluator.matchesPermanentPredicate(
                    second, new PermanentHasSameNameAsSourcePredicate(), sourceContext)).isFalse();
             assertThat(evaluator.matchesPermanentPredicate(gd, first,
                     new PermanentSharesNameWithAnotherPermanentPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentIsSuspectedPredicate matches only suspected permanents")
        void suspectedPredicateMatchesOnlySuspectedPermanents() {
            Permanent suspected = addPermanent(player1Id,
                    createCreatureWithSubtypes("Skeleton", 2, 1, CardColor.BLACK,
                            List.of(CardSubtype.SKELETON)));
            Permanent unsuspected = addPermanent(player1Id,
                    createCreatureWithSubtypes("Skeleton", 2, 1, CardColor.BLACK,
                            List.of(CardSubtype.SKELETON)));
            suspected.setSuspected(true);

            assertThat(evaluator.matchesPermanentPredicate(gd, suspected,
                    new PermanentIsSuspectedPredicate())).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, unsuspected,
                    new PermanentIsSuspectedPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentAttachedToCreaturePredicate matches an attached permanent")
        void attachedToCreaturePredicateMatchesAttachedPermanent() {
            Permanent creature = addPermanent(player1Id,
                    createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            Permanent attachment = addPermanent(player1Id, createArtifact("Dagger of the Worthy"));
            attachment.setAttachedTo(creature.getId());

            assertThat(evaluator.matchesPermanentPredicate(gd, attachment,
                    new PermanentAttachedToCreaturePredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentAttachedToCreaturePredicate rejects unattached permanents and non-creature hosts")
        void attachedToCreaturePredicateRejectsInvalidAttachments() {
            Permanent land = addPermanent(player1Id, createLand("Forest"));
            Permanent unattached = addPermanent(player1Id, createArtifact("Dagger of the Worthy"));
            Permanent attachedToLand = addPermanent(player1Id, createArtifact("Mox Emerald"));
            attachedToLand.setAttachedTo(land.getId());

            assertThat(evaluator.matchesPermanentPredicate(gd, unattached,
                    new PermanentAttachedToCreaturePredicate())).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gd, attachedToLand,
                    new PermanentAttachedToCreaturePredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentIsLandPredicate matches land")
        void landPredicateMatches() {
            Permanent perm = addPermanent(player1Id, createLand("Forest"));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsLandPredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentIsLandPredicate rejects non-land")
        void landPredicateRejectsNonLand() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsLandPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentHasCardTypePredicate matches a card of its card type judged as a permanent")
        void hasCardTypePredicateMatchesItsType() {
            Card instant = new Card();
            instant.setName("Shock");
            instant.setType(CardType.INSTANT);

            assertThat(evaluator.matchesPermanentPredicate(gd, new Permanent(instant),
                    new PermanentHasCardTypePredicate(CardType.INSTANT))).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, new Permanent(instant),
                    new PermanentHasCardTypePredicate(CardType.SORCERY))).isFalse();
        }

        @Test
        @DisplayName("PermanentHasCardTypePredicate rejects a permanent without its card type")
        void hasCardTypePredicateRejectsOtherTypes() {
            Permanent land = addPermanent(player1Id, createLand("Forest"));

            assertThat(evaluator.matchesPermanentPredicate(gd, land,
                    new PermanentHasCardTypePredicate(CardType.INSTANT))).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gd, land,
                    new PermanentHasCardTypePredicate(CardType.LAND))).isTrue();
        }

        @Test
        @DisplayName("PermanentControllerPoisonCountersAtLeastPredicate checks the target's current controller")
        void controllerPoisonCountersPredicateMatchesCurrentController() {
            Permanent target = addPermanent(player2Id, createCreature("Target", 2, 2, CardColor.GREEN));
            gd.playerPoisonCounters.put(player2Id, 3);

            PermanentControllerPoisonCountersAtLeastPredicate predicate =
                    new PermanentControllerPoisonCountersAtLeastPredicate(3);

            assertThat(evaluator.matchesPermanentPredicate(gd, target, predicate)).isTrue();

            gd.playerPoisonCounters.put(player2Id, 2);
            assertThat(evaluator.matchesPermanentPredicate(gd, target, predicate)).isFalse();
        }

        @Test
        @DisplayName("PermanentControllerDealtCombatDamageBySubtypeThisTurnPredicate counts the different creatures of the subtype")
        void controllerDealtCombatDamageBySubtypeCountsDifferentSources() {
            Permanent target = addPermanent(player2Id, createCreature("Target", 2, 2, CardColor.GREEN));
            DamageHistoryFixtures.combatDamageToOpponentBy(gd, player1Id, CardSubtype.PIRATE);
            DamageHistoryFixtures.combatDamageToOpponentBy(gd, player1Id, CardSubtype.PIRATE);
            DamageHistoryFixtures.combatDamageToOpponentBy(gd, player1Id, CardSubtype.BEAR);
            PermanentControllerDealtCombatDamageBySubtypeThisTurnPredicate predicate =
                    new PermanentControllerDealtCombatDamageBySubtypeThisTurnPredicate(CardSubtype.PIRATE, 3);

            assertThat(evaluator.matchesPermanentPredicate(gd, target, predicate)).isFalse();

            DamageHistoryFixtures.changelingCombatDamageToOpponent(gd, player1Id);
            assertThat(evaluator.matchesPermanentPredicate(gd, target, predicate)).isTrue();

            Permanent ownPermanent = addPermanent(player1Id, createCreature("Own", 2, 2, CardColor.GREEN));
            assertThat(evaluator.matchesPermanentPredicate(gd, ownPermanent, predicate)).isFalse();
        }

        @Test
        @DisplayName("PermanentManaValueAtMostControlledCountPredicate counts matching permanents on the source controller's battlefield")
        void manaValueAtMostControlledCountMatches() {
            Card plainsOne = createLand("Plains");
            plainsOne.setSubtypes(List.of(CardSubtype.PLAINS));
            addPermanent(player1Id, plainsOne);
            Card plainsTwo = createLand("Snow-Covered Plains");
            plainsTwo.setSubtypes(List.of(CardSubtype.PLAINS));
            addPermanent(player1Id, plainsTwo);

            Card eligibleCard = createCreature("Grizzly Bears", 2, 2, CardColor.GREEN);
            eligibleCard.setManaCost("{2}");
            Permanent eligible = addPermanent(player2Id, eligibleCard);
            Card ineligibleCard = createCreature("Hill Giant", 3, 3, CardColor.RED);
            ineligibleCard.setManaCost("{3}");
            Permanent ineligible = addPermanent(player2Id, ineligibleCard);

            PermanentManaValueAtMostControlledCountPredicate predicate =
                    new PermanentManaValueAtMostControlledCountPredicate(
                            new PermanentHasSubtypePredicate(CardSubtype.PLAINS));
            FilterContext context = FilterContext.of(gd).withSourceControllerId(player1Id);

            assertThat(evaluator.matchesPermanentPredicate(eligible, predicate, context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(ineligible, predicate, context)).isFalse();
        }

        @Test
        @DisplayName("PermanentManaValueAtMostSourceControllerHandSizePredicate uses the source controller's hand")
        void manaValueAtMostSourceControllerHandSizeMatches() {
            gd.playerHands.get(player1Id).add(createArtifact("Hand Card One"));
            gd.playerHands.get(player1Id).add(createArtifact("Hand Card Two"));

            Card eligibleCard = createArtifact("Eligible Artifact");
            eligibleCard.setManaCost("{2}");
            Permanent eligible = addPermanent(player2Id, eligibleCard);
            Card ineligibleCard = createArtifact("Ineligible Artifact");
            ineligibleCard.setManaCost("{3}");
            Permanent ineligible = addPermanent(player2Id, ineligibleCard);

            PermanentManaValueAtMostSourceControllerHandSizePredicate predicate =
                    new PermanentManaValueAtMostSourceControllerHandSizePredicate();
            FilterContext context = FilterContext.of(gd).withSourceControllerId(player1Id);

            assertThat(evaluator.matchesPermanentPredicate(eligible, predicate, context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(ineligible, predicate, context)).isFalse();
        }

        @Test
        @DisplayName("PermanentManaValueAtMostControllerGraveyardCountPredicate uses the target's controller's graveyard")
        void manaValueAtMostControllerGraveyardCountMatches() {
            gd.playerGraveyards.get(player2Id).add(createArtifact("Graveyard Card One"));
            gd.playerGraveyards.get(player2Id).add(createArtifact("Graveyard Card Two"));

            Card eligibleCard = createArtifact("Eligible Artifact");
            eligibleCard.setManaCost("{2}");
            Permanent eligible = addPermanent(player2Id, eligibleCard);
            Card ineligibleCard = createArtifact("Ineligible Artifact");
            ineligibleCard.setManaCost("{3}");
            Permanent ineligible = addPermanent(player2Id, ineligibleCard);

            PermanentManaValueAtMostControllerGraveyardCountPredicate predicate =
                    new PermanentManaValueAtMostControllerGraveyardCountPredicate();
            FilterContext context = FilterContext.of(gd).withSourceControllerId(player1Id);

            assertThat(evaluator.matchesPermanentPredicate(eligible, predicate, context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(ineligible, predicate, context)).isFalse();
        }

        @Test
        @DisplayName("Lowest mana value nonland predicate ignores lands and allows ties")
        void lowestManaValueNonlandPredicateIgnoresLandsAndAllowsTies() {
            Card lowCard = createArtifact("Low Artifact");
            lowCard.setManaCost("{0}");
            Permanent low = addPermanent(player1Id, lowCard);
            Card tiedCard = createArtifact("Tied Artifact");
            tiedCard.setManaCost("{0}");
            Permanent tied = addPermanent(player2Id, tiedCard);
            Card highCard = createArtifact("High Artifact");
            highCard.setManaCost("{3}");
            Permanent high = addPermanent(player2Id, highCard);
            Permanent land = addPermanent(player1Id, createLand("Forest"));

            PermanentHasLowestManaValueAmongAllNonlandPermanentsPredicate predicate =
                    new PermanentHasLowestManaValueAmongAllNonlandPermanentsPredicate();
            assertThat(evaluator.matchesPermanentPredicate(gd, low, predicate)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, tied, predicate)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, high, predicate)).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gd, land, predicate)).isFalse();
        }

        @Test
        @DisplayName("PermanentHasNonManaActivatedAbilityPredicate matches a land with a non-mana ability")
        void nonManaActivatedAbilityPredicateMatches() {
            Card utilityLand = createLand("Utility Land");
            utilityLand.addActivatedAbility(new ActivatedAbility(false, null,
                    List.of(new DrawCardEffect()), "Draw a card."));
            Permanent perm = addPermanent(player1Id, utilityLand);

            assertThat(evaluator.matchesPermanentPredicate(
                    gd, perm, new PermanentHasNonManaActivatedAbilityPredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentHasNonManaActivatedAbilityPredicate rejects a land with only mana abilities")
        void nonManaActivatedAbilityPredicateRejectsManaOnlyLand() {
            Card manaLand = createLand("Mana Land");
            manaLand.addActivatedAbility(ManaAbilities.tapFor(ManaColor.GREEN));
            Permanent perm = addPermanent(player1Id, manaLand);

            assertThat(evaluator.matchesPermanentPredicate(
                    gd, perm, new PermanentHasNonManaActivatedAbilityPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentHasTapActivatedAbilityPredicate matches only abilities with a tap cost")
        void tapActivatedAbilityPredicateMatchesOnlyTapAbilities() {
            Card tapCard = createCreature("Tap Creature", 1, 1, CardColor.GREEN);
            tapCard.addActivatedAbility(new ActivatedAbility(true, null,
                    List.of(new DrawCardEffect()), "{T}: Draw a card."));
            Permanent tapPermanent = addPermanent(player1Id, tapCard);

            Card noTapCard = createCreature("No Tap Creature", 1, 1, CardColor.GREEN);
            noTapCard.addActivatedAbility(new ActivatedAbility(false, "{1}",
                    List.of(new DrawCardEffect()), "{1}: Draw a card."));
            Permanent noTapPermanent = addPermanent(player1Id, noTapCard);

            PermanentHasTapActivatedAbilityPredicate predicate = new PermanentHasTapActivatedAbilityPredicate();
            assertThat(evaluator.matchesPermanentPredicate(gd, tapPermanent, predicate)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, noTapPermanent, predicate)).isFalse();
        }

        @Test
        @DisplayName("Level-up ability predicate matches level-up abilities only")
        void levelUpAbilityPredicateMatchesLevelUpAbilitiesOnly() {
            Card levelUpCreature = createCreature("Leveler", 1, 1, CardColor.BLUE);
            levelUpCreature.addActivatedAbility(new ActivatedAbility(false, "{2}",
                    List.of(PutCountersEffect.onSelf(CounterType.LEVEL)),
                    "Level up {2} ({2}: Put a level counter on this.)"));
            Permanent levelUpPermanent = addPermanent(player1Id, levelUpCreature);

            Card ordinaryCreature = createCreature("Ordinary Creature", 1, 1, CardColor.BLUE);
            ordinaryCreature.addActivatedAbility(new ActivatedAbility(false, "{1}",
                    List.of(new DrawCardEffect()), "Draw a card."));
            Permanent ordinaryPermanent = addPermanent(player1Id, ordinaryCreature);

            assertThat(evaluator.matchesPermanentPredicate(gd, levelUpPermanent,
                    PermanentHasNonManaActivatedAbilityPredicate.levelUp())).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, ordinaryPermanent,
                    PermanentHasNonManaActivatedAbilityPredicate.levelUp())).isFalse();
        }

        @Test
        @DisplayName("PermanentIsArtifactPredicate matches artifact")
        void artifactPredicateMatches() {
            Permanent perm = addPermanent(player1Id, createArtifact("Angel's Feather"));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsArtifactPredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentIsArtifactPredicate rejects non-artifact")
        void artifactPredicateRejectsNonArtifact() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsArtifactPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentIsMonocoloredPredicate matches a single-colored permanent")
        void monocoloredPredicateMatchesMonocolored() {
            Permanent perm = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsMonocoloredPredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentIsMonocoloredPredicate rejects a colorless permanent")
        void monocoloredPredicateRejectsColorless() {
            Permanent perm = addPermanent(player1Id, createCreature("Ornithopter", 0, 2, null));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsMonocoloredPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentIsMonocoloredPredicate rejects a multicolored permanent")
        void monocoloredPredicateRejectsMulticolored() {
            Card gold = createCreature("Gold Hybrid", 2, 2, CardColor.BLACK);
            gold.setColors(List.of(CardColor.BLACK, CardColor.RED));
            Permanent perm = addPermanent(player1Id, gold);

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsMonocoloredPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentIsColorlessPredicate matches a colorless permanent")
        void colorlessPredicateMatchesColorless() {
            Permanent perm = addPermanent(player1Id, createCreature("Ornithopter", 0, 2, null));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsColorlessPredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentIsColorlessPredicate rejects a colored permanent")
        void colorlessPredicateRejectsColored() {
            Permanent perm = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsColorlessPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentIsColorlessPredicate works in static filter evaluation")
        void colorlessPredicateMatchesInStaticFilterEvaluation() {
            Permanent colorless = addPermanent(player1Id, createCreature("Ornithopter", 0, 2, null));
            Permanent colored = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));

            assertThat(evaluator.matchesStaticFilter(colorless, new PermanentIsColorlessPredicate(),
                    FilterContext.of(gd))).isTrue();
            assertThat(evaluator.matchesStaticFilter(colored, new PermanentIsColorlessPredicate(),
                    FilterContext.of(gd))).isFalse();
        }

        @Test
        @DisplayName("PermanentIsMulticoloredPredicate matches a two-or-more-colored permanent")
        void multicoloredPredicateMatchesMulticolored() {
            Card gold = createCreature("Gold Hybrid", 2, 2, CardColor.BLACK);
            gold.setColors(List.of(CardColor.BLACK, CardColor.RED));
            Permanent perm = addPermanent(player1Id, gold);

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsMulticoloredPredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentIsMulticoloredPredicate rejects a monocolored permanent")
        void multicoloredPredicateRejectsMonocolored() {
            Permanent perm = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsMulticoloredPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentIsMulticoloredPredicate rejects a colorless permanent")
        void multicoloredPredicateRejectsColorless() {
            Permanent perm = addPermanent(player1Id, createCreature("Ornithopter", 0, 2, null));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsMulticoloredPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentHasExactlyTwoColorsPredicate excludes a three-colored permanent")
        void permanentHasExactlyTwoColorsPredicateMatchesOnlyExactlyTwoColors() {
            Card exactlyTwo = createCreature("Gold Creature", 2, 2, CardColor.BLACK);
            exactlyTwo.setColors(List.of(CardColor.BLACK, CardColor.GREEN));
            Card threeColors = createCreature("Bant Creature", 2, 2, CardColor.WHITE);
            threeColors.setColors(List.of(CardColor.WHITE, CardColor.BLUE, CardColor.GREEN));

            assertThat(evaluator.matchesPermanentPredicate(gd, addPermanent(player1Id, exactlyTwo),
                    new PermanentHasExactlyTwoColorsPredicate())).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, addPermanent(player1Id, threeColors),
                    new PermanentHasExactlyTwoColorsPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentIsEnchantmentPredicate matches enchantment")
        void enchantmentPredicateMatches() {
            Permanent perm = addPermanent(player1Id, createEnchantmentWithStaticEffect("Furnace of Rath", new DoubleDamageEffect()));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsEnchantmentPredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentIsEnchantmentPredicate rejects non-enchantment")
        void enchantmentPredicateRejectsNonEnchantment() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsEnchantmentPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentIsTappedPredicate matches tapped permanent")
        void tappedPredicateMatches() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            perm.tap();

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsTappedPredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentIsTappedPredicate rejects untapped permanent")
        void tappedPredicateRejectsUntapped() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsTappedPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentActivatedThisTurnPredicate matches an activated permanent")
        void activatedThisTurnPredicateMatches() {
            Permanent perm = addPermanent(player1Id, createCreature("Activated Permanent", 2, 2, CardColor.GREEN));
            CombatHistoryFixtures.activated(gd, player1Id, perm,
                    new ActivatedAbility(true, null, List.of(), "{T}: Do nothing."));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentActivatedThisTurnPredicate())).isTrue();
        }

        @Test
        @DisplayName("ControllerActivatedArtifactAbilityThisTurnPredicate matches once the source controller activated an artifact ability")
        void controllerActivatedArtifactAbilityMatches() {
            Permanent perm = addPermanent(player1Id, createCreature("Discounted Permanent", 2, 2, CardColor.GREEN));
            CombatHistoryFixtures.activated(gd, player1Id,
                    new ActivatedAbility(true, null, List.of(), "{T}: Do nothing."), true);

            assertThat(evaluator.matchesPermanentPredicate(perm,
                    new ControllerActivatedArtifactAbilityThisTurnPredicate(),
                    FilterContext.of(gd).withSourceControllerId(player1Id))).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(perm,
                    new ControllerActivatedArtifactAbilityThisTurnPredicate(),
                    FilterContext.of(gd).withSourceControllerId(player2Id))).isFalse();
        }

        @Test
        @DisplayName("PermanentActivatedThisTurnPredicate rejects a permanent without an activation")
        void activatedThisTurnPredicateRejectsUnactivated() {
            Permanent perm = addPermanent(player1Id, createCreature("Unactivated Permanent", 2, 2, CardColor.GREEN));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentActivatedThisTurnPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentIsTokenPredicate matches token")
        void tokenPredicateMatches() {
            Card tokenCard = createCreature("Soldier Token", 1, 1, CardColor.WHITE);
            tokenCard.setToken(true);
            Permanent perm = addPermanent(player1Id, tokenCard);

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsTokenPredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentIsTokenPredicate rejects non-token")
        void tokenPredicateRejectsNonToken() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsTokenPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentIsTokenPredicate matches a departed permanent that an effect made a token")
        void tokenPredicateMatchesLastKnownToken() {
            Permanent departed = new Permanent(createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            departed.setLastKnownToken(true);

            assertThat(evaluator.matchesPermanentPredicate(gd, departed, new PermanentIsTokenPredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentIsTransformedPredicate matches a transformed permanent")
        void transformedPredicateMatches() {
            Permanent perm = addPermanent(player1Id, createCreature("Transformed Creature", 2, 2, CardColor.GREEN));
            perm.setTransformed(true);

            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentIsTransformedPredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentIsTransformedPredicate rejects an untransformed permanent")
        void transformedPredicateRejectsUntransformed() {
            Permanent perm = addPermanent(player1Id, createCreature("Front Face", 2, 2, CardColor.GREEN));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentIsTransformedPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentIsAttackingPredicate matches attacking creature")
        void attackingPredicateMatches() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            perm.setAttacking(true);

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsAttackingPredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentIsAttackingPredicate rejects non-attacking")
        void attackingPredicateRejectsNonAttacking() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsAttackingPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentAttacksPlayerWithMoreLifeThanControllerPredicate compares direct player life")
        void attacksPlayerWithMoreLifeThanControllerMatches() {
            Permanent perm = addPermanent(player1Id, createCreature("Attacker", 2, 2, CardColor.GREEN));
            perm.setAttacking(true);
            perm.setAttackTarget(player2Id);
            gd.playerLifeTotals.put(player1Id, 10);
            gd.playerLifeTotals.put(player2Id, 20);

            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentAttacksPlayerWithMoreLifeThanControllerPredicate())).isTrue();

            gd.playerLifeTotals.put(player2Id, 10);
            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentAttacksPlayerWithMoreLifeThanControllerPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentIsAttackingSameTargetAsSourcePredicate matches the source attack target")
        void attackingSameTargetAsSourceMatches() {
            Permanent source = addPermanent(player1Id, createCreature("Source", 2, 2, CardColor.GREEN));
            source.setAttacking(true);
            source.setAttackTarget(player2Id);
            Permanent attacker = addPermanent(player1Id, createCreature("Attacker", 2, 2, CardColor.GREEN));
            attacker.setAttacking(true);
            attacker.setAttackTarget(player2Id);

            FilterContext context = FilterContext.of(gd).withSourcePermanentId(source.getId());
            assertThat(evaluator.matchesPermanentPredicate(attacker,
                    new PermanentIsAttackingSameTargetAsSourcePredicate(), context)).isTrue();

            Permanent sourceSnapshot = new Permanent(source);
            source.setAttacking(false);
            source.setAttackTarget(null);
            context = context.withSourcePermanentSnapshot(sourceSnapshot);
            assertThat(evaluator.matchesPermanentPredicate(attacker,
                    new PermanentIsAttackingSameTargetAsSourcePredicate(), context)).isTrue();

            attacker.setAttackTarget(player1Id);
            assertThat(evaluator.matchesPermanentPredicate(attacker,
                    new PermanentIsAttackingSameTargetAsSourcePredicate(), context)).isFalse();
        }

        @Test
        @DisplayName("PermanentIsUnblockedAttackingPredicate matches after blockers are declared")
        void unblockedAttackingMatchesAfterBlockers() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            perm.setAttacking(true);
            gd.currentStep = TurnStep.DECLARE_BLOCKERS;

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsUnblockedAttackingPredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentIsUnblockedAttackingPredicate rejects before blockers are declared")
        void unblockedAttackingRejectsBeforeBlockers() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            perm.setAttacking(true);
            gd.currentStep = TurnStep.DECLARE_ATTACKERS;

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsUnblockedAttackingPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentIsBlockingPredicate matches blocking creature")
        void blockingPredicateMatches() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            perm.setBlocking(true);

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsBlockingPredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentIsBlockingPredicate rejects non-blocking")
        void blockingPredicateRejectsNonBlocking() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsBlockingPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentHasSubtypePredicate matches subtype")
        void subtypePredicateMatches() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentHasSubtypePredicate(CardSubtype.BEAR))).isTrue();
        }

        @Test
        @DisplayName("PermanentHasSubtypePredicate rejects non-matching subtype")
        void subtypePredicateRejectsNonMatching() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentHasSubtypePredicate(CardSubtype.ELF))).isFalse();
        }

        @Test
        @DisplayName("PermanentHasSubtypePredicate matches changeling for creature subtypes")
        void subtypePredicateMatchesChangeling() {
            Permanent perm = addPermanent(player1Id, createChangelingCreature("Changeling Wayfinder"));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentHasSubtypePredicate(CardSubtype.ELF))).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentHasSubtypePredicate(CardSubtype.GOBLIN))).isTrue();
        }

        @Test
        @DisplayName("PermanentHasSubtypePredicate changeling does not match non-creature subtypes")
        void changelingDoesNotMatchNonCreatureSubtypes() {
            Permanent perm = addPermanent(player1Id, createChangelingCreature("Changeling Wayfinder"));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT))).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentHasSubtypePredicate(CardSubtype.AURA))).isFalse();
        }

        @Test
        @DisplayName("PermanentHasAnySubtypePredicate matches any matching subtype")
        void hasAnySubtypePredicateMatches() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentHasAnySubtypePredicate(EnumSet.of(CardSubtype.BEAR, CardSubtype.ELF)))).isTrue();
        }

        @Test
        @DisplayName("PermanentHasAnySubtypePredicate rejects when no subtypes match")
        void hasAnySubtypePredicateRejectsNonMatching() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentHasAnySubtypePredicate(EnumSet.of(CardSubtype.ELF, CardSubtype.GOBLIN)))).isFalse();
        }

        @Test
        @DisplayName("PermanentHasKeywordPredicate matches keyword")
        void keywordPredicateMatches() {
            Permanent perm = addPermanent(player1Id, createMirranCrusader());

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentHasKeywordPredicate(Keyword.DOUBLE_STRIKE))).isTrue();
        }

        @Test
        @DisplayName("PermanentHasKeywordPredicate rejects non-matching keyword")
        void keywordPredicateRejectsNonMatching() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentHasKeywordPredicate(Keyword.FLYING))).isFalse();
        }

        @Test
        @DisplayName("PermanentPowerAtMostPredicate matches when power is at or below threshold")
        void powerAtMostPredicateMatches() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR))); // power 2

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentPowerAtMostPredicate(2))).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentPowerAtMostPredicate(3))).isTrue();
        }

        @Test
        @DisplayName("PermanentPowerAtMostPredicate rejects when power exceeds threshold")
        void powerAtMostPredicateRejectsAboveThreshold() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR))); // power 2

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentPowerAtMostPredicate(1))).isFalse();
        }

        @Test
        @DisplayName("PermanentPowerToughnessTotalAtMostPredicate uses effective power and toughness")
        void powerToughnessTotalAtMostPredicateUsesEffectiveStats() {
            Permanent perm = addPermanent(player1Id, createCreature("Test Creature", 3, 2, CardColor.GREEN));
            PermanentGrants.setPowerBoost(gd, perm, 1);

            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentPowerToughnessTotalAtMostPredicate(5))).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentPowerToughnessTotalAtMostPredicate(6))).isTrue();
        }

        @Test
        @DisplayName("Power and toughness total predicates use effective characteristics")
        void powerToughnessTotalPredicatesUseEffectiveCharacteristics() {
            Permanent perm = addPermanent(player1Id,
                    createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentPowerToughnessTotalAtMostPredicate(4))).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentPowerToughnessTotalAtLeastPredicate(4))).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentPowerToughnessTotalAtMostPredicate(3))).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentPowerToughnessTotalAtLeastPredicate(5))).isFalse();
        }

        @Test
        @DisplayName("PermanentPowerAtMostSubtypeCountPredicate counts matching permanents on every battlefield")
        void powerAtMostSubtypeCountUsesEveryBattlefield() {
            Permanent target = addPermanent(player1Id,
                    createCreatureWithSubtypes("Attacker", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            addPermanent(player2Id,
                    createCreatureWithSubtypes("Soldier One", 1, 1, CardColor.WHITE, List.of(CardSubtype.SOLDIER)));
            addPermanent(player2Id,
                    createCreatureWithSubtypes("Soldier Two", 1, 1, CardColor.WHITE, List.of(CardSubtype.SOLDIER)));

            FilterContext context = FilterContext.of(gd).withSourceControllerId(player1Id);
            PermanentPowerAtMostSubtypeCountPredicate predicate =
                    new PermanentPowerAtMostSubtypeCountPredicate(CardSubtype.SOLDIER);

            assertThat(evaluator.matchesPermanentPredicate(target, predicate, context)).isTrue();
        }

        @Test
        @DisplayName("PermanentToughnessGreaterThanPowerPredicate matches only strict toughness superiority")
        void toughnessGreaterThanPowerPredicateMatchesStrictly() {
            Permanent greaterToughness = addPermanent(player1Id,
                    createCreature("Giant Spider", 2, 4, CardColor.GREEN));
            Permanent equalPowerToughness = addPermanent(player1Id,
                    createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            Permanent greaterPower = addPermanent(player1Id,
                    createCreature("Goblin Piker", 2, 1, CardColor.RED));

            PermanentToughnessGreaterThanPowerPredicate predicate =
                    new PermanentToughnessGreaterThanPowerPredicate();
            assertThat(evaluator.matchesPermanentPredicate(gd, greaterToughness, predicate)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, equalPowerToughness, predicate)).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gd, greaterPower, predicate)).isFalse();
        }

        @Test
        @DisplayName("PermanentBasePowerEqualsPredicate ignores counters and matches the current base power")
        void basePowerEqualsPredicateIgnoresPowerModifiers() {
            Permanent zeroBasePower = addPermanent(player1Id,
                    createCreature("Zero Base Power", 0, 2, CardColor.GREEN));
            zeroBasePower.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
            Permanent nonzeroBasePower = addPermanent(player1Id,
                    createCreature("Nonzero Base Power", 2, 2, CardColor.GREEN));
            nonzeroBasePower.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 2);

            PermanentBasePowerEqualsPredicate predicate = new PermanentBasePowerEqualsPredicate(0);
            assertThat(evaluator.matchesPermanentPredicate(gd, zeroBasePower, predicate)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, nonzeroBasePower, predicate)).isFalse();
        }

        @Test
        @DisplayName("Base power and toughness at-most predicates ignore counters")
        void basePowerAndToughnessAtMostPredicatesIgnoreCounters() {
            Permanent lowPower = addPermanent(player1Id,
                    createCreature("Low Base Power", 0, 2, CardColor.GREEN));
            lowPower.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
            Permanent lowToughness = addPermanent(player1Id,
                    createCreature("Low Base Toughness", 2, 1, CardColor.GREEN));
            lowToughness.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
            Permanent highBase = addPermanent(player1Id,
                    createCreature("High Base", 2, 2, CardColor.GREEN));
            highBase.setCounterCount(CounterType.MINUS_ONE_MINUS_ONE, 2);

            assertThat(evaluator.matchesPermanentPredicate(gd, lowPower,
                    new PermanentBasePowerAtMostPredicate(1))).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, lowToughness,
                    new PermanentBaseToughnessAtMostPredicate(1))).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, highBase,
                    new PermanentBasePowerAtMostPredicate(1))).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gd, highBase,
                    new PermanentBaseToughnessAtMostPredicate(1))).isFalse();
        }

        @Test
        @DisplayName("greatest power among controller's creatures is evaluated per permanent controller")
        void greatestPowerAmongControllerCreatures() {
            Permanent p1Small = addPermanent(player1Id,
                    createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            Permanent p1Big = addPermanent(player1Id,
                    createCreature("Hill Giant", 3, 3, CardColor.RED));
            Permanent p2Creature = addPermanent(player2Id,
                    createCreature("Craw Wurm", 4, 4, CardColor.GREEN));
            PermanentHasGreatestPowerAmongControllerCreaturesPredicate predicate =
                    new PermanentHasGreatestPowerAmongControllerCreaturesPredicate();

            assertThat(evaluator.matchesPermanentPredicate(gd, p1Small, predicate)).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gd, p1Big, predicate)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, p2Creature, predicate)).isTrue();
        }

        @Test
        @DisplayName("greatest power predicate includes a creature that has left the battlefield")
        void greatestPowerIncludesRemovedCreature() {
            Permanent dyingCreature = new Permanent(createCreature("Hill Giant", 3, 3, CardColor.RED));
            addPermanent(player2Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            PermanentHasGreatestPowerAmongControllerCreaturesPredicate predicate =
                    new PermanentHasGreatestPowerAmongControllerCreaturesPredicate();
            FilterContext context = FilterContext.of(gd).withSourceControllerId(player2Id);

            assertThat(evaluator.matchesPermanentPredicate(dyingCreature, predicate, context)).isTrue();
        }

        @Test
        @DisplayName("PermanentPowerAtMostSourcePowerPredicate matches when target power is at or below source power")
        void powerAtMostSourcePowerMatches() {
            Card source = createCreatureWithSubtypes("Hill Giant", 3, 3, CardColor.RED, List.of(CardSubtype.GIANT)); // power 3
            addPermanent(player1Id, source);
            Permanent target = addPermanent(player2Id, createCreatureWithSubtypes("Hill Giant", 3, 3, CardColor.RED, List.of(CardSubtype.GIANT))); // power 3
            FilterContext ctx = FilterContext.of(gd).withSourceCardId(source.getId());

            assertThat(evaluator.matchesPermanentPredicate(target, new PermanentPowerAtMostSourcePowerPredicate(), ctx)).isTrue();
        }

        @Test
        @DisplayName("PermanentPowerAtMostSourcePowerPredicate rejects when target power exceeds source power")
        void powerAtMostSourcePowerRejectsAbove() {
            Card source = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)); // power 2
            addPermanent(player1Id, source);
            Permanent target = addPermanent(player2Id, createCreatureWithSubtypes("Hill Giant", 3, 3, CardColor.RED, List.of(CardSubtype.GIANT))); // power 3
            FilterContext ctx = FilterContext.of(gd).withSourceCardId(source.getId());

            assertThat(evaluator.matchesPermanentPredicate(target, new PermanentPowerAtMostSourcePowerPredicate(), ctx)).isFalse();
        }

        @Test
        @DisplayName("PermanentPowerLessThanSourcePowerPredicate matches only strictly below source power")
        void powerLessThanSourcePower() {
            Card source = createCreatureWithSubtypes("Hill Giant", 3, 3, CardColor.RED, List.of(CardSubtype.GIANT)); // power 3
            addPermanent(player1Id, source);
            Permanent weaker = addPermanent(player2Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR))); // power 2
            Permanent equal = addPermanent(player2Id, createCreatureWithSubtypes("Hill Giant", 3, 3, CardColor.RED, List.of(CardSubtype.GIANT))); // power 3
            FilterContext ctx = FilterContext.of(gd).withSourceCardId(source.getId());

            assertThat(evaluator.matchesPermanentPredicate(weaker, new PermanentPowerLessThanSourcePowerPredicate(), ctx)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(equal, new PermanentPowerLessThanSourcePowerPredicate(), ctx)).isFalse();
        }

        @Test
        @DisplayName("PermanentPowerLessThanControllerGraveyardCountPredicate uses the source controller's graveyard and is strict")
        void powerLessThanControllerGraveyardCount() {
            Permanent target = addPermanent(player2Id,
                    createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            gd.playerGraveyards.get(player1Id).addAll(List.of(new Card(), new Card(), new Card()));
            gd.playerGraveyards.get(player2Id).addAll(List.of(new Card(), new Card(), new Card(), new Card()));
            FilterContext ctx = FilterContext.of(gd).withSourceControllerId(player1Id);
            PermanentPowerLessThanControllerGraveyardCountPredicate predicate =
                    new PermanentPowerLessThanControllerGraveyardCountPredicate();

            assertThat(evaluator.matchesPermanentPredicate(target, predicate, ctx)).isTrue();

            gd.playerGraveyards.get(player1Id).remove(2);
            assertThat(evaluator.matchesPermanentPredicate(target, predicate, ctx)).isFalse();
        }

        @Test
        @DisplayName("Power hand-size predicates use the source controller's hand and strict comparisons")
        void powerComparedToSourceControllerHandSize() {
            Permanent lower = addPermanent(player2Id,
                    createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            Permanent equal = addPermanent(player2Id,
                    createCreatureWithSubtypes("Hill Giant", 3, 3, CardColor.RED, List.of(CardSubtype.GIANT)));
            Permanent higher = addPermanent(player2Id,
                    createCreatureWithSubtypes("Air Elemental", 4, 4, CardColor.BLUE, List.of(CardSubtype.ELEMENTAL)));
            gd.playerHands.get(player1Id).addAll(List.of(new Card(), new Card(), new Card()));
            gd.playerHands.get(player2Id).addAll(List.of(new Card(), new Card(), new Card(), new Card()));
            FilterContext ctx = FilterContext.of(gd).withSourceControllerId(player1Id);

            assertThat(evaluator.matchesPermanentPredicate(higher,
                    new PermanentPowerGreaterThanSourceControllerHandSizePredicate(), ctx)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(equal,
                    new PermanentPowerGreaterThanSourceControllerHandSizePredicate(), ctx)).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(lower,
                    new PermanentPowerLessThanSourceControllerHandSizePredicate(), ctx)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(equal,
                    new PermanentPowerLessThanSourceControllerHandSizePredicate(), ctx)).isFalse();
        }

        @Test
        @DisplayName("PermanentColorInPredicate matches color")
        void colorInPredicateMatches() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentColorInPredicate(EnumSet.of(CardColor.GREEN)))).isTrue();
        }

        @Test
        @DisplayName("PermanentColorInPredicate rejects non-matching color")
        void colorInPredicateRejectsNonMatching() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentColorInPredicate(EnumSet.of(CardColor.RED)))).isFalse();
        }

        @Test
        @DisplayName("PermanentColorInPredicate matches overridden color")
        void colorInPredicateMatchesOverriddenColor() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            gd.addFloatingEffect(com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect.onPermanent(
                    "Test", null, player1Id,
                    new com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect(
                            EnumSet.of(CardColor.BLUE)),
                    perm.getId(), com.github.laxika.magicalvibes.model.effect.Duration.UNTIL_END_OF_TURN));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentColorInPredicate(EnumSet.of(CardColor.BLUE)))).isTrue();
            // Original color should not match when overridden
            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentColorInPredicate(EnumSet.of(CardColor.GREEN)))).isFalse();
        }

        @Test
        @DisplayName("PermanentSharesMostCommonColorPredicate matches a tied color")
        void sharesMostCommonColorMatchesTiedColor() {
            Permanent target = addPermanent(player1Id,
                    createCreature("White Creature", 1, 1, CardColor.WHITE));
            addPermanent(player2Id, createCreature("Blue Creature", 1, 1, CardColor.BLUE));

            assertThat(evaluator.matchesPermanentPredicate(gd, target,
                    new PermanentSharesMostCommonColorPredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentSharesMostCommonColorPredicate counts every color of a multicolored permanent")
        void sharesMostCommonColorCountsMulticoloredPermanents() {
            Permanent target = addPermanent(player1Id,
                    createCreature("White Creature", 1, 1, CardColor.WHITE));
            Card blueRed = createCreature("Blue Red Creature", 1, 1, CardColor.BLUE);
            blueRed.setColors(List.of(CardColor.BLUE, CardColor.RED));
            addPermanent(player2Id, blueRed);
            Card secondBlueRed = createCreature("Second Blue Red Creature", 1, 1, CardColor.BLUE);
            secondBlueRed.setColors(List.of(CardColor.BLUE, CardColor.RED));
            addPermanent(player2Id, secondBlueRed);

            assertThat(evaluator.matchesPermanentPredicate(gd, target,
                    new PermanentSharesMostCommonColorPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentSharesMostCommonColorPredicate rejects a less common color")
        void sharesMostCommonColorRejectsLessCommonColor() {
            Permanent target = addPermanent(player1Id,
                    createCreature("White Creature", 1, 1, CardColor.WHITE));
            addPermanent(player2Id, createCreature("Blue Creature 1", 1, 1, CardColor.BLUE));
            addPermanent(player2Id, createCreature("Blue Creature 2", 1, 1, CardColor.BLUE));

            assertThat(evaluator.matchesPermanentPredicate(gd, target,
                    new PermanentSharesMostCommonColorPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentDealtDamageThisTurnPredicate matches permanent dealt damage this turn")
        void dealtDamageThisTurnPredicateMatches() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            DamageHistoryFixtures.damageToPermanent(gd, perm.getId());

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentDealtDamageThisTurnPredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentDealtDamageThisTurnPredicate rejects permanent not dealt damage this turn")
        void dealtDamageThisTurnPredicateRejects() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentDealtDamageThisTurnPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentDealtDamageThisTurnBySourcePredicate matches only damage from the named source")
        void dealtDamageThisTurnBySourcePredicateMatchesTheNamedSource() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            UUID spellCardId = UUID.randomUUID();
            UUID otherSourceId = UUID.randomUUID();
            DamageHistoryFixtures.damageToPermanentBy(gd, otherSourceId, perm.getId(), 2);

            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentDealtDamageThisTurnBySourcePredicate(spellCardId))).isFalse();

            DamageHistoryFixtures.damageToPermanentBy(gd, spellCardId, perm.getId(), 1);

            assertThat(evaluator.matchesPermanentPredicate(gd, perm,
                    new PermanentDealtDamageThisTurnBySourcePredicate(spellCardId))).isTrue();
        }

        @Test
        @DisplayName("PermanentDealtDamageToSourceThisTurnPredicate matches only a permanent that dealt damage to the source")
        void dealtDamageToSourceThisTurnPredicateMatchesTheSourcesDamagers() {
            Permanent source = addPermanent(player1Id, createCreature("Brine Hag", 2, 2, CardColor.BLUE));
            Permanent damager = addPermanent(player2Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            Permanent bystander = addPermanent(player2Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            DamageHistoryFixtures.damageToPermanentBy(gd, damager.getId(), source.getId(), 1);
            FilterContext context = FilterContext.of(gd).withSourcePermanentId(source.getId());

            assertThat(evaluator.matchesPermanentPredicate(damager,
                    new PermanentDealtDamageToSourceThisTurnPredicate(), context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(bystander,
                    new PermanentDealtDamageToSourceThisTurnPredicate(), context)).isFalse();
        }

        @Test
        @DisplayName("PermanentDealtDamageToSourceThisTurnPredicate judges a source that died as it last existed")
        void dealtDamageToSourceThisTurnPredicateReadsTheDyingSource() {
            Permanent departedSource = new Permanent(createCreature("Brine Hag", 2, 2, CardColor.BLUE));
            Permanent damager = addPermanent(player2Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            DamageHistoryFixtures.damageToPermanentBy(gd, damager.getId(), departedSource.getId(), 1);
            FilterContext context = FilterContext.of(gd).withSourcePermanentId(departedSource.getId())
                    .withTriggeringPermanentSnapshot(departedSource);

            assertThat(evaluator.matchesPermanentPredicate(damager,
                    new PermanentDealtDamageToSourceThisTurnPredicate(), context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(damager,
                    new PermanentDealtDamageToSourceThisTurnPredicate(), FilterContext.of(gd))).isFalse();
        }

        @Test
        @DisplayName("PermanentDealtExcessDamageThisTurnPredicate matches only a permanent dealt excess damage this turn")
        void dealtExcessDamageThisTurnPredicateMatchesOnlyExcessDamage() {
            Permanent excess = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            Permanent damaged = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            DamageHistoryFixtures.excessDamageToCreature(gd, excess.getId());
            DamageHistoryFixtures.damageToPermanent(gd, damaged.getId());

            assertThat(evaluator.matchesPermanentPredicate(gd, excess, new PermanentDealtExcessDamageThisTurnPredicate())).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, damaged, new PermanentDealtExcessDamageThisTurnPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentDealtDamageThisTurnPredicate returns false when gameData is null")
        void dealtDamageThisTurnPredicateReturnsFalseWithNullGameData() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            DamageHistoryFixtures.damageToPermanent(gd, perm.getId());

            assertThat(evaluator.matchesPermanentPredicate(perm, new PermanentDealtDamageThisTurnPredicate(), null)).isFalse();
        }

        @Test
        @DisplayName("PermanentTruePredicate always returns true")
        void truePredicateAlwaysTrue() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentTruePredicate())).isTrue();
        }

        @Test
        @DisplayName("PermanentNotPredicate negates")
        void notPredicateNegates() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentNotPredicate(new PermanentIsCreaturePredicate()))).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentNotPredicate(new PermanentIsArtifactPredicate()))).isTrue();
        }

        @Test
        @DisplayName("PermanentAllOfPredicate requires all")
        void allOfPredicateRequiresAll() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentAllOfPredicate(List.of(
                    new PermanentIsCreaturePredicate(),
                    new PermanentHasSubtypePredicate(CardSubtype.BEAR)
            )))).isTrue();

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentAllOfPredicate(List.of(
                    new PermanentIsCreaturePredicate(),
                    new PermanentIsArtifactPredicate()
            )))).isFalse();
        }

        @Test
        @DisplayName("PermanentAnyOfPredicate requires any")
        void anyOfPredicateRequiresAny() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentAnyOfPredicate(List.of(
                    new PermanentIsArtifactPredicate(),
                    new PermanentIsCreaturePredicate()
            )))).isTrue();

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentAnyOfPredicate(List.of(
                    new PermanentIsArtifactPredicate(),
                    new PermanentIsLandPredicate()
            )))).isFalse();
        }

        @Test
        @DisplayName("PermanentIsSourceCardPredicate matches source card")
        void sourceCardPredicateMatches() {
            Card card = createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR));
            Permanent perm = addPermanent(player1Id, card);
            FilterContext ctx = FilterContext.of(gd).withSourceCardId(card.getId());

            assertThat(evaluator.matchesPermanentPredicate(perm, new PermanentIsSourceCardPredicate(), ctx)).isTrue();
        }

        @Test
        @DisplayName("PermanentIsSourceCardPredicate rejects the source's card once it is another permanent (CR 400.7)")
        void sourceCardAsAnotherPermanentIsRejected() {
            Card card = new Card();
            Permanent returned = new Permanent(card);
            FilterContext left = FilterContext.empty().withSourceCardId(card.getId())
                    .withSourcePermanentSnapshot(new Permanent(card));

            assertThat(evaluator.matchesPermanentPredicate(returned, new PermanentIsSourceCardPredicate(), left))
                    .isFalse();
            assertThat(evaluator.matchesStaticFilter(returned, new PermanentIsSourceCardPredicate(), left)).isFalse();
        }

        @Test
        @DisplayName("PermanentIsSourceCardPredicate rejects different card")
        void sourceCardPredicateRejectsDifferent() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            FilterContext ctx = FilterContext.of(gd).withSourceCardId(UUID.randomUUID());

            assertThat(evaluator.matchesPermanentPredicate(perm, new PermanentIsSourceCardPredicate(), ctx)).isFalse();
        }

        @Test
        @DisplayName("PermanentHasSourceChosenSubtypePredicate matches a permanent with the source's chosen subtype")
        void sourceChosenSubtypeMatches() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            Card sourceCard = createCreature("Shimmer Source", 1, 1, CardColor.BLUE);
            Permanent source = addPermanent(player1Id, sourceCard);
            source.setChosenSubtype(CardSubtype.BEAR);
            FilterContext ctx = FilterContext.of(gd).withSourceCardId(sourceCard.getId());

            assertThat(evaluator.matchesPermanentPredicate(perm, new PermanentHasSourceChosenSubtypePredicate(), ctx)).isTrue();
        }

        @Test
        @DisplayName("PermanentHasSourceChosenSubtypePredicate rejects a different subtype and an unchosen source")
        void sourceChosenSubtypeRejects() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            Card sourceCard = createCreature("Shimmer Source", 1, 1, CardColor.BLUE);
            Permanent source = addPermanent(player1Id, sourceCard);
            FilterContext ctx = FilterContext.of(gd).withSourceCardId(sourceCard.getId());

            assertThat(evaluator.matchesPermanentPredicate(perm, new PermanentHasSourceChosenSubtypePredicate(), ctx)).isFalse();

            source.setChosenSubtype(CardSubtype.GOBLIN);
            assertThat(evaluator.matchesPermanentPredicate(perm, new PermanentHasSourceChosenSubtypePredicate(), ctx)).isFalse();
        }

        @Test
        @DisplayName("PermanentHasSourceChosenColorPredicate matches a permanent with the source's chosen color")
        void sourceChosenColorMatches() {
            Permanent perm = addPermanent(player1Id, createCreature("Red Creature", 2, 2, CardColor.RED));
            Card sourceCard = createCreature("Teferi's Moat", 0, 0, CardColor.WHITE);
            Permanent source = addPermanent(player1Id, sourceCard);
            source.setChosenColor(CardColor.RED);
            FilterContext ctx = FilterContext.of(gd).withSourceCardId(sourceCard.getId());

            assertThat(evaluator.matchesPermanentPredicate(perm,
                    new PermanentHasSourceChosenColorPredicate(), ctx)).isTrue();

            assertThat(evaluator.matchesPermanentPredicate(perm,
                    new PermanentHasSourceChosenColorPredicate(),
                    FilterContext.empty().withSourcePermanentSnapshot(source))).isTrue();
        }

        @Test
        @DisplayName("PermanentHasSourceChosenColorPredicate rejects another color and an unchosen source")
        void sourceChosenColorRejects() {
            Permanent perm = addPermanent(player1Id, createCreature("Red Creature", 2, 2, CardColor.RED));
            Card sourceCard = createCreature("Teferi's Moat", 0, 0, CardColor.WHITE);
            Permanent source = addPermanent(player1Id, sourceCard);
            FilterContext ctx = FilterContext.of(gd).withSourceCardId(sourceCard.getId());

            assertThat(evaluator.matchesPermanentPredicate(perm,
                    new PermanentHasSourceChosenColorPredicate(), ctx)).isFalse();

            source.setChosenColor(CardColor.BLUE);
            assertThat(evaluator.matchesPermanentPredicate(perm,
                    new PermanentHasSourceChosenColorPredicate(), ctx)).isFalse();
        }

        @Test
        @DisplayName("PermanentHasSourceChosenParityPredicate judges the mana value against the source's chosen parity")
        void sourceChosenParityMatchesEitherWay() {
            Permanent perm = addPermanent(player1Id, createCreature("Red Creature", 2, 2, CardColor.RED));
            int manaValue = perm.getCard().getManaValue();
            Card sourceCard = createCreature("Ashling's Prerogative", 0, 0, CardColor.RED);
            Permanent source = addPermanent(player1Id, sourceCard);
            source.updateOwnChoices(choices -> choices.withManaValueParity(ManaValueParity.of(manaValue)));
            FilterContext ctx = FilterContext.of(gd).withSourceCardId(sourceCard.getId());

            assertThat(evaluator.matchesPermanentPredicate(perm,
                    new PermanentHasSourceChosenParityPredicate(true), ctx)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(perm,
                    new PermanentHasSourceChosenParityPredicate(false), ctx)).isFalse();

            source.updateOwnChoices(choices -> choices.withManaValueParity(ManaValueParity.of(manaValue + 1)));
            assertThat(evaluator.matchesPermanentPredicate(perm,
                    new PermanentHasSourceChosenParityPredicate(true),
                    FilterContext.empty().withSourcePermanentSnapshot(source))).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(perm,
                    new PermanentHasSourceChosenParityPredicate(false),
                    FilterContext.empty().withSourcePermanentSnapshot(source))).isTrue();
        }

        @Test
        @DisplayName("PermanentIsChosenPermanentPredicate reads a source that left the battlefield as it last existed")
        void chosenPermanentReadsDepartedSourceSnapshot() {
            Permanent returned = addPermanent(player1Id, createCreature("Returned", 2, 2, CardColor.BLACK));
            Permanent other = addPermanent(player1Id, createCreature("Other", 2, 2, CardColor.BLACK));
            Permanent departedAura = new Permanent(createArtifact("Animate Dead"));
            departedAura.setLinkedChoice(LinkedChoice.PUT_ONTO_BATTLEFIELD, returned.getId());
            FilterContext ctx = FilterContext.of(gd).withSourcePermanentId(departedAura.getId())
                    .withSourcePermanentSnapshot(departedAura);
            PermanentIsChosenPermanentPredicate putOntoBattlefield =
                    new PermanentIsChosenPermanentPredicate(LinkedChoice.PUT_ONTO_BATTLEFIELD);

            assertThat(evaluator.matchesPermanentPredicate(returned, putOntoBattlefield, ctx)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(other, putOntoBattlefield, ctx)).isFalse();
        }

        @Test
        @DisplayName("PermanentIsChosenPermanentPredicate of a gained ability reads only the choice made under its gain")
        void chosenPermanentOfGainedAbilityReadsItsGainOnly() {
            Permanent ownChoice = addPermanent(player1Id, createCreature("Own Choice", 2, 2, CardColor.BLACK));
            Permanent gainedChoice = addPermanent(player1Id, createCreature("Gained Choice", 2, 2, CardColor.BLACK));
            Permanent source = addPermanent(player1Id, createArtifact("Borrower"));
            String gainLink = LinkedScope.gainLink(UUID.randomUUID());
            source.setLinkedChoice(LinkedChoice.CHOSEN_PERMANENT, ownChoice.getId());
            source.setLinkedChoice(LinkedChoice.CHOSEN_PERMANENT, gainedChoice.getId(), gainLink);
            FilterContext own = FilterContext.of(gd).withSourcePermanentId(source.getId());
            PermanentIsChosenPermanentPredicate chosen = new PermanentIsChosenPermanentPredicate();

            assertThat(evaluator.matchesPermanentPredicate(ownChoice, chosen, own)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gainedChoice, chosen, own)).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gainedChoice, chosen, own.withGainLink(gainLink))).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(ownChoice, chosen, own.withGainLink(gainLink))).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gainedChoice, chosen,
                    own.withGainLink(LinkedScope.gainLink(UUID.randomUUID())))).isFalse();
        }

        @Test
        @DisplayName("PermanentHasSourceChosenParityPredicate matches nothing either way while the source chose nothing")
        void sourceChosenParityUnchosenMatchesNothing() {
            Permanent perm = addPermanent(player1Id, createCreature("Red Creature", 2, 2, CardColor.RED));
            Card sourceCard = createCreature("Ashling's Prerogative", 0, 0, CardColor.RED);
            addPermanent(player1Id, sourceCard);
            FilterContext ctx = FilterContext.of(gd).withSourceCardId(sourceCard.getId());

            assertThat(evaluator.matchesPermanentPredicate(perm,
                    new PermanentHasSourceChosenParityPredicate(true), ctx)).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(perm,
                    new PermanentHasSourceChosenParityPredicate(false), ctx)).isFalse();
        }

        @Test
        @DisplayName("PermanentControlledBySourceControllerPredicate matches controlled permanent")
        void controlledBySourceControllerMatches() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            FilterContext ctx = FilterContext.of(gd).withSourceControllerId(player1Id);

            assertThat(evaluator.matchesPermanentPredicate(perm, new PermanentControlledBySourceControllerPredicate(), ctx)).isTrue();
        }

        @Test
        @DisplayName("PermanentControlledBySourceControllerPredicate rejects opponent's permanent")
        void controlledBySourceControllerRejectsOpponent() {
            Permanent perm = addPermanent(player2Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            FilterContext ctx = FilterContext.of(gd).withSourceControllerId(player1Id);

            assertThat(evaluator.matchesPermanentPredicate(perm, new PermanentControlledBySourceControllerPredicate(), ctx)).isFalse();
        }

        @Test
        @DisplayName("Aura attached to an attacking opponent creature matches")
        void auraAttachedToAttackingOpponentCreatureMatches() {
            Permanent attacker = addPermanent(player2Id, createCreature("Attacker", 2, 2, CardColor.GREEN));
            attacker.setAttacking(true);
            attacker.setAttackTarget(player1Id);

            Card auraCard = new Card();
            auraCard.setName("Aura");
            auraCard.setType(CardType.ENCHANTMENT);
            auraCard.setSubtypes(List.of(CardSubtype.AURA));
            Permanent aura = addPermanent(player2Id, auraCard);
            aura.setAttachedTo(attacker.getId());

            FilterContext ctx = FilterContext.of(gd).withSourceControllerId(player1Id);
            PermanentIsAuraAttachedToAttackingCreatureControlledByOpponentOfSourceControllerPredicate predicate =
                    new PermanentIsAuraAttachedToAttackingCreatureControlledByOpponentOfSourceControllerPredicate();

            assertThat(evaluator.matchesPermanentPredicate(aura, predicate, ctx)).isTrue();

            attacker.setAttacking(false);
            assertThat(evaluator.matchesPermanentPredicate(aura, predicate, ctx)).isFalse();
        }

        @Test
        @DisplayName("PermanentIsAuraAttachedToPermanentPredicate matches an Aura on a permanent, not one on a player or unattached")
        void auraAttachedToPermanentMatchesOnlyAPermanentHost() {
            Permanent host = addPermanent(player2Id, createCreature("Host", 2, 2, CardColor.GREEN));
            Card auraCard = new Card();
            auraCard.setName("Aura");
            auraCard.setType(CardType.ENCHANTMENT);
            auraCard.setSubtypes(List.of(CardSubtype.AURA));
            Permanent aura = addPermanent(player1Id, auraCard);
            FilterContext ctx = FilterContext.of(gd).withSourceControllerId(player1Id);
            PermanentIsAuraAttachedToPermanentPredicate predicate = new PermanentIsAuraAttachedToPermanentPredicate();

            assertThat(evaluator.matchesPermanentPredicate(aura, predicate, ctx)).isFalse();

            aura.setAttachedTo(host.getId());
            assertThat(evaluator.matchesPermanentPredicate(aura, predicate, ctx)).isTrue();

            aura.setAttachedTo(player2Id);
            assertThat(evaluator.matchesPermanentPredicate(aura, predicate, ctx)).isFalse();
        }

        @Test
        @DisplayName("PermanentOwnedBySourceControllerPredicate matches a permanent the source controller owns")
        void ownedBySourceControllerMatches() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            FilterContext ctx = FilterContext.of(gd).withSourceControllerId(player1Id);

            assertThat(evaluator.matchesPermanentPredicate(perm, new PermanentOwnedBySourceControllerPredicate(), ctx)).isTrue();
        }

        @Test
        @DisplayName("PermanentOwnedBySourceControllerPredicate rejects a permanent owned by another player")
        void ownedBySourceControllerRejectsOpponent() {
            Permanent perm = addPermanent(player2Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            FilterContext ctx = FilterContext.of(gd).withSourceControllerId(player1Id);

            assertThat(evaluator.matchesPermanentPredicate(perm, new PermanentOwnedBySourceControllerPredicate(), ctx)).isFalse();
        }

        @Test
        @DisplayName("PermanentOwnedBySourceControllerPredicate matches a permanent the source controller owns but does not control")
        void ownedBySourceControllerMatchesStolenFromController() {
            Permanent perm = addPermanent(player2Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            gd.stolenCreatures.put(perm.getId(), player1Id);
            FilterContext ctx = FilterContext.of(gd).withSourceControllerId(player1Id);

            assertThat(evaluator.matchesPermanentPredicate(perm, new PermanentOwnedBySourceControllerPredicate(), ctx)).isTrue();
        }

        @Test
        @DisplayName("PermanentControllerControlsPermanentPredicate matches when the target's controller controls a matching permanent")
        void controllerControlsPermanentMatches() {
            Permanent bear = addPermanent(player2Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            Card island = createLand("Island");
            island.setSubtypes(List.of(CardSubtype.ISLAND));
            addPermanent(player2Id, island);

            assertThat(evaluator.matchesPermanentPredicate(bear,
                    new PermanentControllerControlsPermanentPredicate(new PermanentHasSubtypePredicate(CardSubtype.ISLAND)),
                    FilterContext.of(gd))).isTrue();
        }

        @Test
        @DisplayName("PermanentControllerControlsPermanentPredicate rejects when only another player controls the matching permanent")
        void controllerControlsPermanentRejects() {
            Permanent bear = addPermanent(player2Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            // The Island belongs to player1, but the target creature is controlled by player2.
            Card island = createLand("Island");
            island.setSubtypes(List.of(CardSubtype.ISLAND));
            addPermanent(player1Id, island);

            assertThat(evaluator.matchesPermanentPredicate(bear,
                    new PermanentControllerControlsPermanentPredicate(new PermanentHasSubtypePredicate(CardSubtype.ISLAND)),
                    FilterContext.of(gd))).isFalse();
        }

        @Test
        @DisplayName("PermanentIsPlaneswalkerPredicate rejects non-planeswalker")
        void planeswalkerPredicateRejectsNonPlaneswalker() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, perm, new PermanentIsPlaneswalkerPredicate())).isFalse();
        }

        @Test
        @DisplayName("PermanentIsBattlePredicate accepts a battle and rejects a creature")
        void battlePredicateMatchesOnlyBattles() {
            Permanent battle = addPermanent(player1Id, createBattle("Invasion of Somewhere"));
            Permanent bear = addPermanent(player1Id,
                    createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesPermanentPredicate(gd, battle, new PermanentIsBattlePredicate())).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, bear, new PermanentIsBattlePredicate())).isFalse();
        }

        /**
         * Without its own arm in the layered overload the predicate falls through to the default,
         * which re-asks the non-layered path and so ignores the layer-4 types computed so far.
         */
        @Test
        @DisplayName("PermanentIsBattlePredicate is answered from the layered state during the CR 613 pass")
        void battlePredicateReadsTheLayeredState() {
            Permanent bear = addPermanent(player1Id,
                    createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            CharacteristicState state = new CharacteristicState(bear.getCard(), bear);
            state.overrideCardTypes(List.of(CardType.BATTLE));

            assertThat(evaluator.matchesPermanentPredicate(
                    state, bear, new PermanentIsBattlePredicate(), FilterContext.of(gd))).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(
                    state, bear, new PermanentIsCreaturePredicate(), FilterContext.of(gd))).isFalse();
        }
    }

    // ===== matchesFilters =====

    @Nested
    @DisplayName("matchesFilters")
    class MatchesFilters {

        @Test
        @DisplayName("PermanentPredicateTargetFilter passes when predicate matches")
        void permanentFilterPasses() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesFilters(gd, perm, Set.of(
                    new PermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(), "Must be creature")
            ))).isTrue();
        }

        @Test
        @DisplayName("PermanentPredicateTargetFilter fails when predicate doesn't match")
        void permanentFilterFails() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesFilters(gd, perm, Set.of(
                    new PermanentPredicateTargetFilter(new PermanentIsArtifactPredicate(), "Must be artifact")
            ))).isFalse();
        }

        @Test
        @DisplayName("ControlledPermanentPredicateTargetFilter passes for controlled permanent")
        void controlledFilterPasses() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            FilterContext ctx = FilterContext.of(gd).withSourceControllerId(player1Id);

            assertThat(evaluator.matchesFilters(perm, Set.of(
                    new ControlledPermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(), "Must be controlled creature")
            ), ctx)).isTrue();
        }

        @Test
        @DisplayName("ControlledPermanentPredicateTargetFilter uses who last controlled a permanent that left the battlefield")
        void controlledFilterUsesLastControllerOfDepartedPermanent() {
            Permanent creature = addPermanent(player1Id, createCreatureWithSubtypes("Bear", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            gd.playerBattlefields.get(player1Id).remove(creature);
            gd.turnRecords.departedPermanentSnapshots.put(creature.getCard().getId(), creature);
            gd.turnRecords.departedPermanentControllerIds.put(creature.getCard().getId(), player1Id);
            var filter = new ControlledPermanentPredicateTargetFilter(
                    new PermanentTruePredicate(), "Must be a permanent you control");

            assertThat(evaluator.matchesFilters(creature, Set.of(filter),
                    FilterContext.of(gd).withSourceControllerId(player1Id))).isTrue();
            assertThat(evaluator.matchesFilters(creature, Set.of(filter),
                    FilterContext.of(gd).withSourceControllerId(player2Id))).isFalse();
        }

        @Test
        @DisplayName("ControlledPermanentPredicateTargetFilter fails for opponent's permanent")
        void controlledFilterFailsForOpponent() {
            Permanent perm = addPermanent(player2Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            FilterContext ctx = FilterContext.of(gd).withSourceControllerId(player1Id);

            assertThat(evaluator.matchesFilters(perm, Set.of(
                    new ControlledPermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(), "Must be controlled creature")
            ), ctx)).isFalse();
        }

        @Test
        @DisplayName("multiple filters must all match")
        void multipleFiltersMustAllMatch() {
            Permanent perm = addPermanent(player1Id, createArtifactCreature("Myr Sire", 1, 1, List.of(CardSubtype.PHYREXIAN, CardSubtype.MYR)));

            assertThat(evaluator.matchesFilters(gd, perm, Set.of(
                    new PermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(), "Must be creature"),
                    new PermanentPredicateTargetFilter(new PermanentIsArtifactPredicate(), "Must be artifact")
            ))).isTrue();
        }
    }

    // ===== validateTargetFilter =====

    @Nested
    @DisplayName("validateTargetFilter")
    class ValidateTargetFilter {

        @Test
        @DisplayName("PermanentPredicateTargetFilter passes when matches")
        void permanentFilterPasses() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.checkTargetFilter(
                    new PermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(), "Must be creature"),
                    perm, FilterContext.of(gd))).isEmpty();
        }

        @Test
        @DisplayName("PermanentPredicateTargetFilter throws when doesn't match")
        void permanentFilterThrows() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.checkTargetFilter(
                    new PermanentPredicateTargetFilter(new PermanentIsArtifactPredicate(), "Must be artifact"),
                    perm, FilterContext.of(gd)).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Must be artifact"));
        }

        @Test
        @DisplayName("ControlledPermanentPredicateTargetFilter passes for controlled permanent")
        void controlledFilterPasses() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            FilterContext ctx = FilterContext.of(gd).withSourceControllerId(player1Id);

            assertThat(evaluator.checkTargetFilter(
                    new ControlledPermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(), "Must be controlled creature"),
                    perm, ctx)).isEmpty();
        }

        @Test
        @DisplayName("ControlledPermanentPredicateTargetFilter throws when not controlled")
        void controlledFilterThrowsWhenNotControlled() {
            Permanent perm = addPermanent(player2Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            FilterContext ctx = FilterContext.of(gd).withSourceControllerId(player1Id);

            assertThat(evaluator.checkTargetFilter(
                    new ControlledPermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(), "Must be controlled creature"),
                    perm, ctx).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Must be controlled creature"));
        }

        @Test
        @DisplayName("OwnedPermanentPredicateTargetFilter passes for owned permanent")
        void ownedFilterPasses() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            FilterContext ctx = FilterContext.of(gd).withSourceControllerId(player1Id);

            assertThat(evaluator.checkTargetFilter(
                    new OwnedPermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(), "Must be owned creature"),
                    perm, ctx)).isEmpty();
        }

        @Test
        @DisplayName("OwnedPermanentPredicateTargetFilter throws when not owned")
        void ownedFilterThrowsWhenNotOwned() {
            Permanent perm = addPermanent(player2Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            FilterContext ctx = FilterContext.of(gd).withSourceControllerId(player1Id);

            assertThat(evaluator.checkTargetFilter(
                    new OwnedPermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(), "Must be owned creature"),
                    perm, ctx).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Must be owned creature"));
        }

        @Test
        @DisplayName("ControlledPermanentPredicateTargetFilter throws when gameData is null")
        void controlledFilterThrowsWithNullGameData() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes("Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.checkTargetFilter(
                    new ControlledPermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(), "Error"),
                    perm, FilterContext.empty())).isPresent();
        }
    }

    @Nested
    @DisplayName("matchesStackEntryPredicate — enchanted-player filter")
    class MatchesStackEntryPredicateEnchantedPlayer {

        @Test
        @DisplayName("matches a stack entry with the requested supertype")
        void matchesSupertype() {
            Card legendaryInstant = new Card();
            legendaryInstant.setName("Legendary Instant");
            legendaryInstant.setType(CardType.INSTANT);
            legendaryInstant.setSupertypes(Set.of(CardSupertype.LEGENDARY));
            StackEntry legendaryEntry = new StackEntry(
                    StackEntryType.INSTANT_SPELL, legendaryInstant, player1Id,
                    "Legendary Instant", new ArrayList<>());

            Card ordinaryInstant = new Card();
            ordinaryInstant.setName("Ordinary Instant");
            ordinaryInstant.setType(CardType.INSTANT);
            StackEntry ordinaryEntry = new StackEntry(
                    StackEntryType.INSTANT_SPELL, ordinaryInstant, player1Id,
                    "Ordinary Instant", new ArrayList<>());

            StackEntrySupertypeInPredicate predicate = new StackEntrySupertypeInPredicate(
                    Set.of(CardSupertype.LEGENDARY));
            assertThat(evaluator.matchesStackEntryPredicate(gd, legendaryEntry, predicate, player1Id)).isTrue();
            assertThat(evaluator.matchesStackEntryPredicate(gd, ordinaryEntry, predicate, player1Id)).isFalse();
        }

        @Test
        @DisplayName("matches a stack entry by maximum mana value")
        void matchesMaximumManaValue() {
            Card cheapInstant = new Card();
            cheapInstant.setName("Cheap Instant");
            cheapInstant.setType(CardType.INSTANT);
            cheapInstant.setManaCost("{1}{U}");
            StackEntry cheapEntry = new StackEntry(
                    StackEntryType.INSTANT_SPELL, cheapInstant, player1Id,
                    "Cheap Instant", new ArrayList<>());

            Card expensiveInstant = new Card();
            expensiveInstant.setName("Expensive Instant");
            expensiveInstant.setType(CardType.INSTANT);
            expensiveInstant.setManaCost("{4}{U}");
            StackEntry expensiveEntry = new StackEntry(
                    StackEntryType.INSTANT_SPELL, expensiveInstant, player1Id,
                    "Expensive Instant", new ArrayList<>());

            StackEntryMaxManaValuePredicate predicate = new StackEntryMaxManaValuePredicate(3);
            assertThat(evaluator.matchesStackEntryPredicate(gd, cheapEntry, predicate, player1Id)).isTrue();
            assertThat(evaluator.matchesStackEntryPredicate(gd, expensiveEntry, predicate, player1Id)).isFalse();
        }

        @Test
        @DisplayName("matches a stack entry when mana spent is less than mana value")
        void matchesManaSpentLessThanManaValue() {
            Card card = new Card();
            card.setName("Instant");
            card.setType(CardType.INSTANT);
            card.setManaCost("{2}{U}");
            StackEntry entry = new StackEntry(
                    StackEntryType.INSTANT_SPELL, card, player1Id,
                    "Instant", new ArrayList<>());

            entry.setManaSpentOnCast(SpentMana.of(ManaColor.COLORLESS, 2));
            assertThat(evaluator.matchesStackEntryPredicate(gd, entry, new StackEntryManaSpentLessThanManaValuePredicate(),
                    player1Id)).isTrue();

            entry.setManaSpentOnCast(SpentMana.of(ManaColor.COLORLESS, 3));
            assertThat(evaluator.matchesStackEntryPredicate(gd, entry, new StackEntryManaSpentLessThanManaValuePredicate(),
                    player1Id)).isFalse();
        }

        @Test
        @DisplayName("matches a stack entry whose mana value equals the given X")
        void matchesManaValueEqualsGivenX() {
            Card card = new Card();
            card.setName("Instant");
            card.setType(CardType.INSTANT);
            card.setManaCost("{2}{U}");
            StackEntry entry = new StackEntry(
                    StackEntryType.INSTANT_SPELL, card, player1Id,
                    "Instant", new ArrayList<>());
            StackEntryManaValueEqualsXPredicate predicate = new StackEntryManaValueEqualsXPredicate();

            assertThat(evaluator.matchesStackEntryPredicate(gd, entry, predicate, player1Id, null, 3, null)).isTrue();
            assertThat(evaluator.matchesStackEntryPredicate(gd, entry, predicate, player1Id, null, 2, null)).isFalse();
        }

        @Test
        @DisplayName("any mana value equals X while X is not chosen yet")
        void manaValueEqualsAnUnknownX() {
            Card card = new Card();
            card.setName("Free Instant");
            card.setType(CardType.INSTANT);
            card.setManaCost("{0}");
            StackEntry entry = new StackEntry(
                    StackEntryType.INSTANT_SPELL, card, player1Id,
                    "Free Instant", new ArrayList<>());
            StackEntryManaValueEqualsXPredicate predicate = new StackEntryManaValueEqualsXPredicate();

            assertThat(evaluator.matchesStackEntryPredicate(gd, entry, predicate, player1Id)).isTrue();
            assertThat(evaluator.matchesStackEntryPredicate(gd, entry, predicate, player1Id, null, 1, null)).isFalse();
        }

        @Test
        @DisplayName("passes the given X to mana value equals X nested in a combinator")
        void passesXToNestedManaValueEqualsX() {
            StackEntryAllOfPredicate filter = new StackEntryAllOfPredicate(List.of(
                    new StackEntryTypeInPredicate(Set.of(StackEntryType.INSTANT_SPELL)),
                    new StackEntryNotPredicate(new StackEntryManaValueEqualsXPredicate())));
            Card card = new Card();
            card.setName("Instant");
            card.setType(CardType.INSTANT);
            card.setManaCost("{1}{U}");
            StackEntry entry = new StackEntry(
                    StackEntryType.INSTANT_SPELL, card, player1Id,
                    "Instant", new ArrayList<>());

            assertThat(evaluator.matchesStackEntryPredicate(gd, entry, filter, player1Id, null, 2, null)).isFalse();
            assertThat(evaluator.matchesStackEntryPredicate(gd, entry, filter, player1Id, null, 1, null)).isTrue();
        }

        private Permanent attachedTo(UUID playerId) {
            Permanent curse = new Permanent(new Card());
            curse.setAttachedTo(playerId);
            return curse;
        }

        private StackEntry instantControlledBy(UUID controllerId) {
            Card bolt = new Card();
            bolt.setName("Lightning Bolt");
            bolt.setType(CardType.INSTANT);
            return new StackEntry(StackEntryType.INSTANT_SPELL, bolt, controllerId, "Lightning Bolt", new ArrayList<>());
        }

        @Test
        @DisplayName("matches when the entry is controlled by the enchanted player")
        void matchesWhenControlledByEnchantedPlayer() {
            StackEntry entry = instantControlledBy(player2Id);

            boolean result = evaluator.matchesStackEntryPredicate(gd, entry, new StackEntryControlledByEnchantedPlayerPredicate(),
                    player1Id, attachedTo(player2Id));

            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("does not match when the entry is controlled by another player")
        void doesNotMatchWhenControlledByAnotherPlayer() {
            StackEntry entry = instantControlledBy(player1Id);

            boolean result = evaluator.matchesStackEntryPredicate(gd, entry, new StackEntryControlledByEnchantedPlayerPredicate(),
                    player1Id, attachedTo(player2Id));

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("does not match when there is no enchanted-player context")
        void doesNotMatchWithoutEnchantedPlayerContext() {
            StackEntry entry = instantControlledBy(player2Id);

            boolean result = evaluator.matchesStackEntryPredicate(gd, entry, new StackEntryControlledByEnchantedPlayerPredicate(),
                    player1Id,
                    new Permanent(new Card()));

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("AllOf combines instant/sorcery type with the enchanted-player filter")
        void allOfTypeAndEnchantedPlayer() {
            StackEntryAllOfPredicate filter = new StackEntryAllOfPredicate(List.of(
                    new StackEntryTypeInPredicate(Set.of(StackEntryType.INSTANT_SPELL, StackEntryType.SORCERY_SPELL)),
                    new StackEntryControlledByEnchantedPlayerPredicate()));

            // Instant cast by the enchanted player → matches.
            assertThat(evaluator.matchesStackEntryPredicate(gd, instantControlledBy(player2Id), filter,
                    player1Id, attachedTo(player2Id))).isTrue();
            // Instant cast by someone else → fails the enchanted-player clause.
            assertThat(evaluator.matchesStackEntryPredicate(gd, instantControlledBy(player1Id), filter,
                    player1Id, attachedTo(player2Id))).isFalse();

            // Creature cast by the enchanted player → fails the type clause.
            Card bears = new Card();
            bears.setName("Grizzly Bears");
            bears.setType(CardType.CREATURE);
            StackEntry creature = new StackEntry(
                    StackEntryType.CREATURE_SPELL, bears, player2Id, "Grizzly Bears", new ArrayList<>());
            assertThat(evaluator.matchesStackEntryPredicate(gd, creature, filter,
                    player1Id, attachedTo(player2Id))).isFalse();
        }
    }

    /**
     * The recursion-safe funnel the static effect handlers reach through
     * {@code StaticEffectSupport.matchesStaticFilter}. No CR 613 pass is active here, so every
     * leaf takes its outside-a-pass branch — the state-answered branches are covered end to end
     * by {@code SevenLayerTest} and the card tests. The context carries a {@code GameData}, as it
     * does from every handler, which is also what proves the leaves ignore it.
     */
    @Nested
    @DisplayName("matchesStaticFilter")
    class MatchesStaticFilter {

        private FilterContext ctx() {
            return FilterContext.of(gd);
        }

        @Test
        @DisplayName("a null filter matches, because an absent scope filter means every permanent")
        void nullFilterMatches() {
            Permanent perm = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));

            assertThat(evaluator.matchesStaticFilter(perm, null, ctx())).isTrue();
        }

        @Test
        @DisplayName("a maximum mana value filter matches only permanents at or below its threshold")
        void maximumManaValueFilterMatches() {
            Card cheapCard = createCreature("Cheap Creature", 2, 2, CardColor.GREEN);
            cheapCard.setManaCost("{3}");
            Card expensiveCard = createCreature("Expensive Creature", 4, 4, CardColor.GREEN);
            expensiveCard.setManaCost("{4}");
            Permanent cheap = addPermanent(player1Id, cheapCard);
            Permanent expensive = addPermanent(player1Id, expensiveCard);

            PermanentMaxManaValuePredicate predicate = new PermanentMaxManaValuePredicate(3);

            assertThat(evaluator.matchesStaticFilter(cheap, predicate, ctx())).isTrue();
            assertThat(evaluator.matchesStaticFilter(expensive, predicate, ctx())).isFalse();
        }

        @Test
        @DisplayName("\"mana value less than or equal to that amount\" matches against the context's event value and nothing without one")
        void manaValueAtMostEventValueMatches() {
            Card cheapCard = createCreature("Cheap Creature", 2, 2, CardColor.GREEN);
            cheapCard.setManaCost("{3}");
            Card expensiveCard = createCreature("Expensive Creature", 4, 4, CardColor.GREEN);
            expensiveCard.setManaCost("{4}");
            Permanent cheap = addPermanent(player1Id, cheapCard);
            Permanent expensive = addPermanent(player1Id, expensiveCard);

            var predicate = new PermanentManaValueAtMostEventValuePredicate();

            assertThat(evaluator.matchesPermanentPredicate(cheap, predicate, ctx().withEventValue(3))).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(expensive, predicate, ctx().withEventValue(3))).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(cheap, predicate, ctx().withXValue(5)))
                    .as("an X is not the event's value").isFalse();
        }

        @Test
        @DisplayName("a card's \"equal or lesser mana value\" than the event's value matches only when the value is given")
        void cardManaValueAtMostEventValueMatches() {
            Card cheapCard = createCreature("Cheap Creature", 2, 2, CardColor.GREEN);
            cheapCard.setManaCost("{3}");
            Card expensiveCard = createCreature("Expensive Creature", 4, 4, CardColor.GREEN);
            expensiveCard.setManaCost("{4}");
            var predicate = new CardManaValueAtMostEventValuePredicate();

            assertThat(evaluator.matchesCardPredicate(cheapCard, predicate, null, gd, player1Id, null, null, null,
                    null, 3)).isTrue();
            assertThat(evaluator.matchesCardPredicate(expensiveCard, predicate, null, gd, player1Id, null, null, null,
                    null, 3)).isFalse();
            assertThat(evaluator.matchesCardPredicate(cheapCard, predicate, null, gd, player1Id, null, null, 5,
                    null, null)).as("an X is not the event's value").isFalse();
            assertThat(evaluator.matchesCardPredicate(cheapCard, predicate, null, null)).isFalse();
        }

        @Test
        @DisplayName("a mana ability predicate matches permanents with printed mana abilities")
        void manaAbilityPredicateMatches() {
            Card manaLand = createLand("Mana Land");
            manaLand.addActivatedAbility(ManaAbilities.tapFor(ManaColor.GREEN));
            Permanent manaPermanent = addPermanent(player1Id, manaLand);
            Permanent nonManaPermanent = addPermanent(player1Id, createLand("Utility Land"));

            var predicate = new PermanentHasManaAbilityPredicate();

            assertThat(evaluator.matchesStaticFilter(manaPermanent, predicate, ctx())).isTrue();
            assertThat(evaluator.matchesStaticFilter(nonManaPermanent, predicate, ctx())).isFalse();
        }

        @Test
        @DisplayName("composites propagate the recursion-safe evaluation to their operands")
        void compositesPropagate() {
            Permanent perm = addPermanent(player1Id, createCreatureWithSubtypes(
                    "Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));

            assertThat(evaluator.matchesStaticFilter(perm, new PermanentNotPredicate(new PermanentIsArtifactPredicate()), ctx())).isTrue();
            assertThat(evaluator.matchesStaticFilter(perm, new PermanentAllOfPredicate(List.of(
                    new PermanentIsCreaturePredicate(),
                    new PermanentHasSubtypePredicate(CardSubtype.BEAR))), ctx())).isTrue();
            assertThat(evaluator.matchesStaticFilter(perm, new PermanentAllOfPredicate(List.of(
                    new PermanentIsCreaturePredicate(),
                    new PermanentIsArtifactPredicate())), ctx())).isFalse();
            assertThat(evaluator.matchesStaticFilter(perm, new PermanentAnyOfPredicate(List.of(
                    new PermanentIsArtifactPredicate(),
                    new PermanentIsCreaturePredicate())), ctx())).isTrue();
            assertThat(evaluator.matchesStaticFilter(perm, new PermanentAnyOfPredicate(List.of(
                    new PermanentIsArtifactPredicate(),
                    new PermanentIsLandPredicate())), ctx())).isFalse();
        }

        @Test
        @DisplayName("attachment-to-source-controller predicate works in static filters")
        void attachedToCreatureControlledBySourceControllerWorksInStaticFilter() {
            Permanent creature = addPermanent(player1Id,
                    createCreature("Controlled Creature", 2, 2, CardColor.GREEN));
            Permanent attachment = addPermanent(player2Id, createArtifact("Groom's Finery"));
            attachment.setAttachedTo(creature.getId());

            FilterContext sourceContext = ctx().withSourceControllerId(player1Id);
            PermanentAttachedToCreatureControlledBySourceControllerPredicate predicate =
                    new PermanentAttachedToCreatureControlledBySourceControllerPredicate();

            assertThat(evaluator.matchesStaticFilter(attachment, predicate, sourceContext)).isTrue();

            Permanent opponentCreature = addPermanent(player2Id,
                    createCreature("Opponent Creature", 2, 2, CardColor.GREEN));
            attachment.setAttachedTo(opponentCreature.getId());
            assertThat(evaluator.matchesStaticFilter(attachment, predicate, sourceContext)).isFalse();
        }

        @Test
        @DisplayName("ownership predicates account for stolen permanents in static filters")
        void ownershipPredicateAccountsForStolenPermanents() {
            Permanent owned = addPermanent(player1Id, createCreature("Owned Creature", 2, 2, CardColor.GREEN));
            Permanent stolen = addPermanent(player1Id, createCreature("Stolen Creature", 2, 2, CardColor.GREEN));
            gd.stolenCreatures.put(stolen.getId(), player2Id);
            FilterContext sourceContext = ctx().withSourceControllerId(player1Id);

            PermanentOwnedBySourceControllerPredicate ownedPredicate =
                    new PermanentOwnedBySourceControllerPredicate();
            assertThat(evaluator.matchesStaticFilter(owned, ownedPredicate, sourceContext)).isTrue();
            assertThat(evaluator.matchesStaticFilter(stolen, ownedPredicate, sourceContext)).isFalse();
            assertThat(evaluator.matchesStaticFilter(stolen,
                    new PermanentNotPredicate(ownedPredicate), sourceContext)).isTrue();
        }

        @Test
        @DisplayName("controller predicate accounts for current permanent control")
        void controllerPredicateAccountsForCurrentControl() {
            Permanent controlled = addPermanent(player1Id,
                    createCreature("Controlled Creature", 2, 2, CardColor.GREEN));
            Permanent opponentControlled = addPermanent(player2Id,
                    createCreature("Opponent Controlled Creature", 2, 2, CardColor.GREEN));
            FilterContext sourceContext = ctx().withSourceControllerId(player1Id);

            PermanentControlledBySourceControllerPredicate controllerPredicate =
                    new PermanentControlledBySourceControllerPredicate();
            assertThat(evaluator.matchesStaticFilter(controlled, controllerPredicate, sourceContext)).isTrue();
            assertThat(evaluator.matchesStaticFilter(opponentControlled, controllerPredicate, sourceContext)).isFalse();
        }

        @Test
        @DisplayName("the source-permanent predicate uses the source snapshot or explicit source ID")
        void sourcePermanentUsesContextIdentity() {
            Permanent source = addPermanent(player1Id, createEnchantment("Sterling Grove"));
            Permanent other = addPermanent(player1Id, createEnchantment("Glorious Anthem"));
            PermanentIsSourcePermanentPredicate predicate = new PermanentIsSourcePermanentPredicate();

            FilterContext snapshotContext = ctx().withSourcePermanentSnapshot(source);
            assertThat(evaluator.matchesStaticFilter(source, predicate, snapshotContext)).isTrue();
            assertThat(evaluator.matchesStaticFilter(other, predicate, snapshotContext)).isFalse();

            FilterContext idContext = ctx().withSourcePermanentId(source.getId());
            assertThat(evaluator.matchesStaticFilter(source, predicate, idContext)).isTrue();
            assertThat(evaluator.matchesStaticFilter(other, predicate, idContext)).isFalse();
        }

        @Test
        @DisplayName("same-name predicate compares the target with the source")
        void sameNamePredicateUsesSourceName() {
            Permanent source = addPermanent(player1Id, createCreature("Marvin", 2, 2, CardColor.GREEN));
            Permanent sameName = addPermanent(player1Id, createCreature("Marvin", 2, 2, CardColor.GREEN));
            Permanent differentName = addPermanent(player1Id, createCreature("Other Creature", 2, 2, CardColor.GREEN));
            FilterContext sourceContext = ctx().withSourceCardId(source.getCard().getId());

            PermanentHasSameNameAsSourcePredicate predicate = new PermanentHasSameNameAsSourcePredicate();
            assertThat(evaluator.matchesStaticFilter(sameName, predicate, sourceContext)).isTrue();
            assertThat(evaluator.matchesStaticFilter(differentName, predicate, sourceContext)).isFalse();
        }

        @Test
        @DisplayName("a copy is found as the source both by its physical card's id and by the id of the card it shows")
        void copySourceIsFoundByEitherCardId() {
            Permanent copy = addPermanent(player1Id, createCreature("Clone", 0, 0, CardColor.BLUE));
            copy.setCard(createCreature("Marvin", 2, 2, CardColor.GREEN));
            copy.setChosenName("Marvin");
            Permanent marvin = addPermanent(player1Id, createCreature("Marvin", 2, 2, CardColor.GREEN));

            for (UUID cardId : List.of(copy.getOriginalCard().getId(), copy.getCard().getId())) {
                FilterContext context = ctx().withSourceCardId(cardId);
                assertThat(evaluator.matchesStaticFilter(marvin, new PermanentHasSameNameAsSourcePredicate(), context))
                        .isTrue();
                assertThat(evaluator.matchesPermanentPredicate(marvin, new PermanentHasSourceChosenNamePredicate(),
                        context)).isTrue();
            }
        }

        @Test
        @DisplayName("a predicate with no recursion-safe answer throws instead of silently not matching")
        void unsupportedPredicateThrows() {
            Permanent perm = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));

            assertThatThrownBy(() -> evaluator.matchesStaticFilter(perm, new PermanentIsMonocoloredPredicate(), ctx()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("PermanentIsMonocoloredPredicate");
        }

        @Test
        @DisplayName("a persistently granted supertype counts, and a persistent removal blocks the printed one")
        void supertypeHonorsPersistentGrantsAndRemovals() {
            Card printedSnow = createLand("Snow-Covered Forest");
            printedSnow.setSupertypes(Set.of(CardSupertype.SNOW));
            Permanent removed = addPermanent(player1Id, printedSnow);
            PermanentGrants.supertype(gd, removed, CardSupertype.SNOW, false);

            Permanent granted = addPermanent(player1Id, createLand("Forest"));
            PermanentGrants.supertype(gd, granted, CardSupertype.SNOW, true);

            PermanentHasSupertypePredicate snow = new PermanentHasSupertypePredicate(CardSupertype.SNOW);
            assertThat(evaluator.matchesStaticFilter(removed, snow, ctx())).isFalse();
            assertThat(evaluator.matchesStaticFilter(granted, snow, ctx())).isTrue();
        }

        @Test
        @DisplayName("historic reads the effective legendary supertype and granted Saga, not only the printed line")
        void historicReadsGrantedLegendaryAndSaga() {
            Permanent artifact = addPermanent(player1Id, createArtifact("Angel's Feather"));
            Permanent plain = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            Permanent madeLegendary = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            PermanentGrants.supertype(gd, madeLegendary, CardSupertype.LEGENDARY, true);
            Permanent madeSaga = addPermanent(player1Id, createEnchantment("Chapter"));
            PermanentGrants.subtype(gd, madeSaga, CardSubtype.SAGA);

            PermanentIsHistoricPredicate historic = new PermanentIsHistoricPredicate();
            assertThat(evaluator.matchesStaticFilter(artifact, historic, ctx())).isTrue();
            assertThat(evaluator.matchesStaticFilter(plain, historic, ctx())).isFalse();
            assertThat(evaluator.matchesStaticFilter(madeLegendary, historic, ctx())).isTrue();
            assertThat(evaluator.matchesStaticFilter(madeSaga, historic, ctx())).isTrue();
        }

        @Test
        @DisplayName("is-enchanted reads the board from the context")
        void isEnchantedReadsTheBoard() {
            Permanent bare = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            Permanent enchanted = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            Permanent aura = addPermanent(player1Id,
                    createAura("Heart of Light", PreventDamageEffect.dealtBy(new PermanentIsHostOfSourceAuraPredicate())));
            aura.setAttachedTo(enchanted.getId());

            PermanentIsEnchantedPredicate isEnchanted = new PermanentIsEnchantedPredicate();
            assertThat(evaluator.matchesStaticFilter(enchanted, isEnchanted, ctx())).isTrue();
            assertThat(evaluator.matchesStaticFilter(bare, isEnchanted, ctx())).isFalse();
        }

        @Test
        @DisplayName("host-of-source-aura matches the attachment host from the source snapshot")
        void hostOfSourceAuraReadsAttachmentFromSnapshot() {
            Permanent host = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            Permanent other = addPermanent(player1Id, createCreature("Runeclaw Bear", 2, 2, CardColor.GREEN));
            Permanent aura = addPermanent(player1Id,
                    createAura("Heart of Light", PreventDamageEffect.dealtBy(new PermanentIsHostOfSourceAuraPredicate())));
            aura.setAttachedTo(host.getId());

            FilterContext withAura = ctx().withSourcePermanentSnapshot(aura);
            PermanentIsHostOfSourceAuraPredicate isHost = new PermanentIsHostOfSourceAuraPredicate();
            assertThat(evaluator.matchesStaticFilter(host, isHost, withAura)).isTrue();
            assertThat(evaluator.matchesStaticFilter(other, isHost, withAura)).isFalse();
            assertThat(evaluator.matchesStaticFilter(host,
                    new PermanentNotPredicate(isHost), withAura)).isFalse();
            assertThat(evaluator.matchesStaticFilter(other,
                    new PermanentNotPredicate(isHost), withAura)).isTrue();

            FilterContext withLiveAura = ctx().withSourcePermanentId(aura.getId());
            assertThat(evaluator.matchesPermanentPredicate(host, isHost, withLiveAura)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(other, isHost, withLiveAura)).isFalse();
        }

        @Test
        @DisplayName("controller-controls looks at the target's own controller, not the source's")
        void controllerControlsUsesTheTargetsController() {
            Permanent lonely = addPermanent(player2Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            Permanent accompanied = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            addPermanent(player1Id, createCreature("Runeclaw Bear", 2, 2, CardColor.GREEN));

            PermanentControllerControlsPermanentPredicate another =
                    new PermanentControllerControlsPermanentPredicate(new PermanentIsCreaturePredicate(), true);
            assertThat(evaluator.matchesStaticFilter(accompanied, another, ctx())).isTrue();
            assertThat(evaluator.matchesStaticFilter(lonely, another, ctx())).isFalse();
        }

        @Test
        @DisplayName("greatest mana value compares printed mana values across both battlefields")
        void greatestManaValueSpansBothBattlefields() {
            Permanent small = addPermanent(player1Id, createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            Card wurm = createCreature("Craw Wurm", 6, 4, CardColor.GREEN);
            wurm.setManaCost("{4}{G}{G}");
            Permanent big = addPermanent(player2Id, wurm);

            PermanentHasGreatestManaValueAmongAllCreaturesPredicate greatest =
                    new PermanentHasGreatestManaValueAmongAllCreaturesPredicate();
            assertThat(evaluator.matchesStaticFilter(big, greatest, ctx())).isTrue();
            assertThat(evaluator.matchesStaticFilter(small, greatest, ctx())).isFalse();
        }

        @Test
        @DisplayName("greatest mana value compares a controller's creatures and planeswalkers as one group")
        void greatestManaValueCombinesControllerCreaturesAndPlaneswalkers() {
            Permanent smallCreature = addPermanent(player2Id,
                    createCreature("Small Creature", 2, 2, CardColor.GREEN));
            Permanent planeswalker = addPermanent(player2Id,
                    createPlaneswalker("Planeswalker", "{4}"));
            addPermanent(player1Id, createCreature("Unrelated Large Creature", 6, 6, CardColor.RED));

            PermanentHasGreatestManaValueAmongControllerCreaturesOrPlaneswalkersPredicate greatest =
                    new PermanentHasGreatestManaValueAmongControllerCreaturesOrPlaneswalkersPredicate();
            assertThat(evaluator.matchesPermanentPredicate(gd, planeswalker, greatest)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, smallCreature, greatest)).isFalse();
            assertThat(evaluator.matchesStaticFilter(planeswalker, greatest, ctx())).isTrue();
            assertThat(evaluator.matchesStaticFilter(smallCreature, greatest, ctx())).isFalse();
        }

        @Test
        @DisplayName("greatest mana value among a controller's permanents compares only those the among filter matches")
        void greatestManaValueAmongControllerPermanentsOfAFilter() {
            Card bearCard = createCreature("Grizzly Bears", 2, 2, CardColor.GREEN);
            bearCard.setManaCost("{1}{G}");
            Permanent bear = addPermanent(player2Id, bearCard);
            Permanent token = addPermanent(player2Id, createCreature("Squirrel", 1, 1, CardColor.GREEN));
            Card relicCard = createArtifact("Big Relic");
            relicCard.setManaCost("{5}");
            Permanent relic = addPermanent(player2Id, relicCard);

            PermanentHasGreatestManaValueAmongControllerPermanentsPredicate amongAll =
                    new PermanentHasGreatestManaValueAmongControllerPermanentsPredicate();
            PermanentHasGreatestManaValueAmongControllerPermanentsPredicate amongCreatures =
                    new PermanentHasGreatestManaValueAmongControllerPermanentsPredicate(
                            new PermanentIsCreaturePredicate());
            assertThat(evaluator.matchesPermanentPredicate(gd, relic, amongAll)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, bear, amongAll)).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gd, bear, amongCreatures)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, token, amongCreatures)).isFalse();
        }

        @Test
        @DisplayName("greatest artifact mana value compares artifacts across both battlefields")
        void greatestArtifactManaValueSpansBothBattlefields() {
            Card smallCard = createArtifact("Small Artifact");
            smallCard.setManaCost("{1}");
            Permanent small = addPermanent(player1Id, smallCard);
            Card bigCard = createArtifact("Big Artifact");
            bigCard.setManaCost("{3}");
            Permanent big = addPermanent(player2Id, bigCard);

            PermanentHasGreatestManaValueAmongAllArtifactsPredicate greatest =
                    new PermanentHasGreatestManaValueAmongAllArtifactsPredicate();
            assertThat(evaluator.matchesPermanentPredicate(gd, big, greatest)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(gd, small, greatest)).isFalse();
            assertThat(evaluator.matchesStaticFilter(big, greatest, ctx())).isTrue();
            assertThat(evaluator.matchesStaticFilter(small, greatest, ctx())).isFalse();
        }

        @Test
        @DisplayName("source-chosen subtype resolves the source through the context")
        void sourceChosenSubtypeResolvesFromContext() {
            Permanent bear = addPermanent(player1Id, createCreatureWithSubtypes(
                    "Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            Card sourceCard = createCreature("Shimmer Source", 1, 1, CardColor.BLUE);
            Permanent source = addPermanent(player1Id, sourceCard);
            FilterContext ctx = FilterContext.of(gd).withSourceCardId(sourceCard.getId());

            PermanentHasSourceChosenSubtypePredicate chosen = new PermanentHasSourceChosenSubtypePredicate();
            assertThat(evaluator.matchesStaticFilter(bear, chosen, ctx)).isFalse();

            source.setChosenSubtype(CardSubtype.BEAR);
            assertThat(evaluator.matchesStaticFilter(bear, chosen, ctx)).isTrue();

            source.setChosenSubtype(CardSubtype.GOBLIN);
            assertThat(evaluator.matchesStaticFilter(bear, chosen, ctx)).isFalse();
        }

        @Test
        @DisplayName("source-chosen subtype resolves the source by permanent ID")
        void sourceChosenSubtypeResolvesFromPermanentId() {
            Permanent bear = addPermanent(player1Id, createCreatureWithSubtypes(
                    "Grizzly Bears", 2, 2, CardColor.GREEN, List.of(CardSubtype.BEAR)));
            Card sourceCard = createCreature("Shimmer Source", 1, 1, CardColor.BLUE);
            Permanent source = addPermanent(player1Id, sourceCard);
            source.setChosenSubtype(CardSubtype.BEAR);
            FilterContext ctx = FilterContext.of(gd).withSourcePermanentId(source.getId());

            assertThat(evaluator.matchesStaticFilter(bear,
                    new PermanentHasSourceChosenSubtypePredicate(), ctx)).isTrue();
        }
    }

    @Nested
    @DisplayName("PermanentBlockedBySourcePredicate")
    class BlockedBySource {

        private Permanent attacker;
        private Permanent blocker;

        @BeforeEach
        void setUpCombat() {
            attacker = new Permanent(createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            gd.playerBattlefields.get(player1Id).add(attacker);
            attacker.setAttacking(true);

            blocker = new Permanent(createCreature("Wall", 0, 3, CardColor.GREEN));
            gd.playerBattlefields.get(player2Id).add(blocker);
            blocker.setBlocking(true);
            blocker.getBlockingTargetIds().add(attacker.getId());
        }

        @Test
        @DisplayName("Matches the creature the source is blocking")
        void matchesBlockedCreature() {
            FilterContext context = FilterContext.of(gd)
                    .withSourceCardId(blocker.getOriginalCard().getId())
                    .withSourceControllerId(player2Id);

            assertThat(evaluator.matchesPermanentPredicate(attacker, new PermanentBlockedBySourcePredicate(), context))
                    .isTrue();
        }

        @Test
        @DisplayName("Uses the source's last known information once it has left the battlefield (CR 608.2b)")
        void usesLastKnownInformationForSacrificedSource() {
            gd.playerBattlefields.get(player2Id).remove(blocker);

            FilterContext context = FilterContext.of(gd)
                    .withSourceCardId(blocker.getOriginalCard().getId())
                    .withSourceControllerId(player2Id)
                    .withSourcePermanentSnapshot(blocker);

            assertThat(evaluator.matchesPermanentPredicate(attacker, new PermanentBlockedBySourcePredicate(), context))
                    .isTrue();
        }

        @Test
        @DisplayName("Does not match without the source on the battlefield and no snapshot")
        void noMatchWithoutSourceOrSnapshot() {
            gd.playerBattlefields.get(player2Id).remove(blocker);

            FilterContext context = FilterContext.of(gd)
                    .withSourceCardId(blocker.getOriginalCard().getId())
                    .withSourceControllerId(player2Id);

            assertThat(evaluator.matchesPermanentPredicate(attacker, new PermanentBlockedBySourcePredicate(), context))
                    .isFalse();
        }
    }

    @Nested
    @DisplayName("PermanentBlockingSourcePredicate")
    class BlockingSource {

        private Permanent attacker;
        private Permanent blocker;

        @BeforeEach
        void setUpCombat() {
            attacker = new Permanent(createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
            gd.playerBattlefields.get(player1Id).add(attacker);
            attacker.setAttacking(true);

            blocker = new Permanent(createCreature("Wall", 0, 3, CardColor.GREEN));
            gd.playerBattlefields.get(player2Id).add(blocker);
            blocker.setBlocking(true);
            blocker.getBlockingTargetIds().add(attacker.getId());
        }

        @Test
        @DisplayName("Matches a creature blocking the source")
        void matchesBlockerOfSource() {
            FilterContext context = FilterContext.of(gd)
                    .withSourceCardId(attacker.getOriginalCard().getId())
                    .withSourceControllerId(player1Id);

            assertThat(evaluator.matchesPermanentPredicate(blocker, new PermanentBlockingSourcePredicate(), context))
                    .isTrue();
        }

        @Test
        @DisplayName("Does not match the creature the source is blocking (opposite direction)")
        void doesNotMatchBlockedCreature() {
            FilterContext context = FilterContext.of(gd)
                    .withSourceCardId(blocker.getOriginalCard().getId())
                    .withSourceControllerId(player2Id);

            assertThat(evaluator.matchesPermanentPredicate(attacker, new PermanentBlockingSourcePredicate(), context))
                    .isFalse();
        }

        @Test
        @DisplayName("Does not match a creature blocking something else")
        void doesNotMatchBlockerOfAnotherCreature() {
            Permanent otherAttacker = new Permanent(createCreature("Hill Giant", 3, 3, CardColor.RED));
            gd.playerBattlefields.get(player1Id).add(otherAttacker);
            otherAttacker.setAttacking(true);

            FilterContext context = FilterContext.of(gd)
                    .withSourceCardId(otherAttacker.getOriginalCard().getId())
                    .withSourceControllerId(player1Id);

            assertThat(evaluator.matchesPermanentPredicate(blocker, new PermanentBlockingSourcePredicate(), context))
                    .isFalse();
        }

        @Test
        @DisplayName("Of the triggering permanent, matches a creature blocking it whatever the source is")
        void triggeringPermanentMatchesItsBlocker() {
            Permanent watcher = new Permanent(createCreature("Hill Giant", 3, 3, CardColor.RED));
            gd.playerBattlefields.get(player1Id).add(watcher);
            FilterContext context = FilterContext.of(gd)
                    .withSourceCardId(watcher.getOriginalCard().getId())
                    .withSourceControllerId(player1Id)
                    .withTriggeringPermanentId(attacker.getId());

            assertThat(evaluator.matchesPermanentPredicate(blocker,
                    PermanentBlockingSourcePredicate.ofTriggeringPermanent(), context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(blocker, new PermanentBlockingSourcePredicate(), context))
                    .isFalse();
        }

        @Test
        @DisplayName("Of the triggering permanent, reads its last-known information once it has left")
        void triggeringPermanentSnapshotMatchesItsBlocker() {
            Permanent departed = new Permanent(attacker);
            gd.playerBattlefields.get(player1Id).remove(attacker);
            FilterContext context = FilterContext.of(gd)
                    .withSourceControllerId(player1Id)
                    .withTriggeringPermanentSnapshot(departed);

            assertThat(evaluator.matchesPermanentPredicate(blocker,
                    PermanentBlockingSourcePredicate.ofTriggeringPermanent(), context)).isTrue();
        }
    }

    @Nested
    @DisplayName("PermanentSharesCreatureTypeWithTriggeringPermanentPredicate")
    class SharesCreatureTypeWithTriggeringPermanent {

        private final PermanentSharesCreatureTypeWithTriggeringPermanentPredicate predicate =
                new PermanentSharesCreatureTypeWithTriggeringPermanentPredicate();

        private Permanent goblin;
        private Permanent elf;

        @BeforeEach
        void setUpCreatures() {
            goblin = addPermanent(player1Id, createCreatureWithSubtypes("Goblin", 1, 1, CardColor.RED,
                    List.of(CardSubtype.GOBLIN)));
            elf = addPermanent(player1Id, createCreatureWithSubtypes("Elf", 1, 1, CardColor.GREEN,
                    List.of(CardSubtype.ELF)));
        }

        private Card lastKnownCard(List<CardSubtype> subtypes, boolean changeling) {
            Card card = createCreatureWithSubtypes("Departed", 1, 1, CardColor.RED, subtypes);
            if (changeling) {
                card.setKeywords(EnumSet.of(Keyword.CHANGELING));
            }
            return card;
        }

        @Test
        @DisplayName("Matches a creature sharing a type with the triggering permanent on the battlefield")
        void matchesAgainstLiveTriggeringPermanent() {
            Permanent triggering = addPermanent(player2Id, createCreatureWithSubtypes("Goblin Warrior", 1, 1,
                    CardColor.RED, List.of(CardSubtype.GOBLIN, CardSubtype.WARRIOR)));
            FilterContext context = FilterContext.of(gd).withTriggeringPermanentId(triggering.getId());

            assertThat(evaluator.matchesPermanentPredicate(goblin, predicate, context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(elf, predicate, context)).isFalse();
        }

        @Test
        @DisplayName("Reads the triggering permanent's last-known card once it has left and no snapshot was recorded")
        void matchesAgainstLastKnownCard() {
            FilterContext context = FilterContext.of(gd)
                    .withTriggeringPermanentId(UUID.randomUUID())
                    .withTriggeringPermanentLastKnownCard(lastKnownCard(List.of(CardSubtype.ELF), false));

            assertThat(evaluator.matchesPermanentPredicate(elf, predicate, context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(goblin, predicate, context)).isFalse();
        }

        @Test
        @DisplayName("Reads the triggering snapshot before the last-known card")
        void snapshotBeforeLastKnownCard() {
            Permanent snapshot = new Permanent(createCreatureWithSubtypes("Goblin", 1, 1, CardColor.RED,
                    List.of(CardSubtype.GOBLIN)));
            FilterContext context = FilterContext.of(gd)
                    .withTriggeringPermanentId(snapshot.getId())
                    .withTriggeringPermanentSnapshot(snapshot)
                    .withTriggeringPermanentLastKnownCard(lastKnownCard(List.of(CardSubtype.ELF), false));

            assertThat(evaluator.matchesPermanentPredicate(goblin, predicate, context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(elf, predicate, context)).isFalse();
        }

        @Test
        @DisplayName("A last-known Changeling shares a type with every creature that has one")
        void lastKnownChangelingSharesEveryType() {
            Permanent typeless = addPermanent(player1Id, createCreature("Typeless", 1, 1, CardColor.RED));
            FilterContext context = FilterContext.of(gd)
                    .withTriggeringPermanentId(UUID.randomUUID())
                    .withTriggeringPermanentLastKnownCard(lastKnownCard(List.copyOf(CardSubtype.creatureTypes()), true));

            assertThat(evaluator.matchesPermanentPredicate(goblin, predicate, context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(elf, predicate, context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(typeless, predicate, context)).isFalse();
        }

        @Test
        @DisplayName("A last-known Changeling that had only one creature type shares just that one")
        void lastKnownChangelingWithReplacedTypes() {
            FilterContext context = FilterContext.of(gd)
                    .withTriggeringPermanentId(UUID.randomUUID())
                    .withTriggeringPermanentLastKnownCard(lastKnownCard(List.of(CardSubtype.ELF), true));

            assertThat(evaluator.matchesPermanentPredicate(elf, predicate, context)).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(goblin, predicate, context)).isFalse();
        }

        @Test
        @DisplayName("Matches nothing with no triggering permanent")
        void nothingWithoutTriggeringPermanent() {
            assertThat(evaluator.matchesPermanentPredicate(goblin, predicate, FilterContext.of(gd))).isFalse();
        }
    }

    @Nested
    @DisplayName("PermanentInCombatWithSourcePredicate")
    class InCombatWithSource {

        @Test
        @DisplayName("Matches a creature blocking a source that has left the battlefield")
        void matchesAgainstSourceSnapshot() {
            Permanent attacker = addPermanent(player1Id, createCreature("Attacker", 0, 1, CardColor.WHITE));
            attacker.setAttacking(true);
            Permanent blocker = addPermanent(player2Id, createCreature("Blocker", 2, 2, CardColor.GREEN));
            blocker.setBlocking(true);
            blocker.getBlockingTargetIds().add(attacker.getId());

            Permanent sourceSnapshot = new Permanent(attacker);
            sourceSnapshot.setLastKnownCombatOpponentIds(Set.of(blocker.getId()));
            blocker.setBlocking(false);
            blocker.getBlockingTargetIds().clear();
            gd.playerBattlefields.get(player1Id).remove(attacker);

            FilterContext context = FilterContext.of(gd)
                    .withSourceCardId(attacker.getOriginalCard().getId())
                    .withSourcePermanentSnapshot(sourceSnapshot);

            assertThat(evaluator.matchesPermanentPredicate(
                    blocker, new PermanentInCombatWithSourcePredicate(), context)).isTrue();
        }
    }

    @Nested
    @DisplayName("PermanentBlockedBySourceThisTurnPredicate")
    class BlockedBySourceThisTurn {

        @Test
        @DisplayName("Matches an attacker blocked by the source after combat state is cleared")
        void matchesAttackerBlockedBySourceAfterCombat() {
            Permanent attacker = addPermanent(player1Id, createCreature("Attacker", 2, 2, CardColor.GREEN));
            Permanent blocker = addPermanent(player2Id, createCreature("Wall", 0, 7, CardColor.WHITE));

            CombatHistoryFixtures.blocked(gd, blocker, player2Id, attacker, player1Id);

            FilterContext context = FilterContext.of(gd)
                    .withSourceCardId(blocker.getOriginalCard().getId())
                    .withSourcePermanentId(blocker.getId());

            assertThat(evaluator.matchesPermanentPredicate(
                    attacker, new PermanentBlockedBySourceThisTurnPredicate(), context)).isTrue();
        }

        @Test
        @DisplayName("Does not match a creature that only blocked the source")
        void doesNotMatchCreatureBlockingSource() {
            Permanent attacker = addPermanent(player1Id, createCreature("Attacker", 2, 2, CardColor.GREEN));
            Permanent blocker = addPermanent(player2Id, createCreature("Wall", 0, 7, CardColor.WHITE));

            // The candidate blocked the source; it was never blocked.
            CombatHistoryFixtures.blocked(gd, attacker, player1Id, blocker, player2Id);

            FilterContext context = FilterContext.of(gd)
                    .withSourceCardId(blocker.getOriginalCard().getId())
                    .withSourcePermanentId(blocker.getId());

            assertThat(evaluator.matchesPermanentPredicate(
                    attacker, new PermanentBlockedBySourceThisTurnPredicate(), context)).isFalse();
        }
    }

    @Nested
    @DisplayName("PermanentBlockedThisTurnPredicate")
    class BlockedThisTurn {

        @Test
        @DisplayName("Matches a blocker after combat state is cleared")
        void matchesBlockerAfterCombat() {
            Permanent attacker = addPermanent(player1Id, createCreature("Attacker", 2, 2, CardColor.GREEN));
            Permanent blocker = addPermanent(player2Id, createCreature("Blocker", 2, 2, CardColor.WHITE));

            CombatHistoryFixtures.blocked(gd, blocker, player2Id, attacker, player1Id);

            assertThat(evaluator.matchesPermanentPredicate(
                    gd, blocker, new PermanentBlockedThisTurnPredicate())).isTrue();
            assertThat(evaluator.matchesPermanentPredicate(
                    gd, attacker, new PermanentBlockedThisTurnPredicate())).isFalse();
        }

        @Test
        @DisplayName("Rejects a creature that was blocked but did not block")
        void rejectsCreatureThatWasBlocked() {
            Permanent attacker = addPermanent(player1Id, createCreature("Attacker", 2, 2, CardColor.GREEN));
            Permanent blocker = addPermanent(player2Id, createCreature("Blocker", 2, 2, CardColor.WHITE));

            CombatHistoryFixtures.blocked(gd, blocker, player2Id, attacker, player1Id);

            assertThat(evaluator.matchesPermanentPredicate(
                    gd, attacker, new PermanentBlockedThisTurnPredicate())).isFalse();
        }
    }

    @Nested
    @DisplayName("PermanentSharesNameWithAnotherControlledPermanentPredicate")
    class SharesNameWithAnotherControlledPermanent {

        @Test
        void matchesAnotherPermanentWithTheSameControllerAndName() {
            Permanent target = addPermanent(player1Id, createEnchantment("Shared Name"));
            addPermanent(player1Id, createEnchantment("Shared Name"));

            FilterContext context = FilterContext.of(gd);

            assertThat(evaluator.matchesPermanentPredicate(
                    target, new PermanentSharesNameWithAnotherControlledPermanentPredicate(), context))
                    .isTrue();
            assertThat(evaluator.matchesStaticFilter(
                    target, new PermanentSharesNameWithAnotherControlledPermanentPredicate(), context))
                    .isTrue();
        }

        @Test
        void ignoresAnotherPermanentWithTheSameNameControlledByAnOpponent() {
            Permanent target = addPermanent(player1Id, createEnchantment("Shared Name"));
            addPermanent(player2Id, createEnchantment("Shared Name"));

            FilterContext context = FilterContext.of(gd);

            assertThat(evaluator.matchesPermanentPredicate(
                    target, new PermanentSharesNameWithAnotherControlledPermanentPredicate(), context))
                    .isFalse();
            assertThat(evaluator.matchesStaticFilter(
                    target, new PermanentSharesNameWithAnotherControlledPermanentPredicate(), context))
                    .isFalse();
        }
    }

    @Nested
    @DisplayName("PermanentSharesNameWithControlledCreatureOrGraveyardCreaturePredicate")
    class SharesNameWithControlledCreatureOrGraveyardCreature {

        @Test
        void matchesAnotherControlledCreature() {
            Permanent target = addPermanent(player1Id,
                    createCreature("Shared Name", 2, 2, CardColor.GREEN));
            addPermanent(player1Id,
                    createCreature("Shared Name", 2, 2, CardColor.GREEN));

            var predicate = new PermanentSharesNameWithControlledCreatureOrGraveyardCreaturePredicate();
            FilterContext context = FilterContext.of(gd).withSourceControllerId(player1Id);

            assertThat(evaluator.matchesPermanentPredicate(target, predicate, context)).isTrue();
            assertThat(evaluator.matchesStaticFilter(target, predicate, context)).isTrue();
        }

        @Test
        void matchesCreatureCardInSourceControllersGraveyard() {
            Permanent target = addPermanent(player1Id,
                    createCreature("Shared Name", 2, 2, CardColor.GREEN));
            gd.playerGraveyards.get(player1Id).add(
                    createCreature("Shared Name", 2, 2, CardColor.GREEN));

            var predicate = new PermanentSharesNameWithControlledCreatureOrGraveyardCreaturePredicate();
            FilterContext context = FilterContext.of(gd).withSourceControllerId(player1Id);

            assertThat(evaluator.matchesPermanentPredicate(target, predicate, context)).isTrue();
            assertThat(evaluator.matchesStaticFilter(target, predicate, context)).isTrue();
        }

        @Test
        void ignoresNoncreaturesAndOpponentsZones() {
            Permanent target = addPermanent(player1Id,
                    createCreature("Shared Name", 2, 2, CardColor.GREEN));
            addPermanent(player1Id, createEnchantment("Shared Name"));
            gd.playerBattlefields.get(player2Id).add(
                    new Permanent(createCreature("Shared Name", 2, 2, CardColor.GREEN)));
            gd.playerGraveyards.get(player1Id).add(createEnchantment("Shared Name"));
            gd.playerGraveyards.get(player2Id).add(
                    createCreature("Shared Name", 2, 2, CardColor.GREEN));

            var predicate = new PermanentSharesNameWithControlledCreatureOrGraveyardCreaturePredicate();
            FilterContext context = FilterContext.of(gd).withSourceControllerId(player1Id);

            assertThat(evaluator.matchesPermanentPredicate(target, predicate, context)).isFalse();
            assertThat(evaluator.matchesStaticFilter(target, predicate, context)).isFalse();
        }
    }

    @Test
    void enteredBattlefieldThisTurnPredicateWorksInStaticFilterEvaluation() {
        Permanent entered = addPermanent(player1Id, createCreature("Entered", 2, 2, CardColor.GREEN));
        Permanent older = addPermanent(player1Id, createCreature("Older", 2, 2, CardColor.GREEN));
        enteredEarlierThisTurn(gd, player1Id, new ArrayList<>(List.of(entered.getCard())));
        PermanentEnteredBattlefieldThisTurnPredicate predicate = new PermanentEnteredBattlefieldThisTurnPredicate();

        assertThat(evaluator.matchesPermanentPredicate(gd, entered, predicate)).isTrue();
        assertThat(evaluator.matchesStaticFilter(entered, predicate, FilterContext.of(gd))).isTrue();
        assertThat(evaluator.matchesStaticFilter(older, predicate, FilterContext.of(gd))).isFalse();
    }

    @Test
    void staticEquipmentTypeCountRetainsAttachmentContext() {
        Permanent equipped = new Permanent(createCreatureWithSubtypes("Equipped", 2, 2,
                CardColor.GREEN, List.of(CardSubtype.BEAR)));
        Permanent matching = new Permanent(createCreatureWithSubtypes("Matching", 2, 2,
                CardColor.GREEN, List.of(CardSubtype.BEAR)));
        Permanent other = new Permanent(createCreatureWithSubtypes("Other", 1, 1,
                CardColor.GREEN, List.of(CardSubtype.ELF)));
        Permanent equipment = new Permanent(createArtifact("Equipment"));
        equipment.setAttachedTo(equipped.getId());
        gd.playerBattlefields.get(player1Id).addAll(List.of(equipped, matching, other, equipment));
        var filter = new com.github.laxika.magicalvibes.model.filter.PermanentSharesCreatureTypeWithEquippedCreaturePredicate();
        FilterContext context = FilterContext.of(gd)
                .withSourcePermanentSnapshot(equipment).withSourceControllerId(player1Id);

        assertThat(evaluator.matchesStaticFilter(matching, filter, context)).isTrue();
        assertThat(evaluator.matchesStaticFilter(other, filter, context)).isFalse();
    }

    @Test
    void attachedPermanentPredicateMatchesLegendaryEquipment() {
        Permanent creature = addPermanent(player1Id,
                createCreature("Equipped Creature", 2, 2, CardColor.GREEN));
        Card equipmentCard = createArtifact("Legendary Equipment");
        equipmentCard.setSubtypes(List.of(CardSubtype.EQUIPMENT));
        equipmentCard.setSupertypes(Set.of(CardSupertype.LEGENDARY));
        Permanent equipment = addPermanent(player1Id, equipmentCard);
        equipment.setAttachedTo(creature.getId());

        PermanentHasAttachedPermanentPredicate predicate = new PermanentHasAttachedPermanentPredicate(
                new PermanentAllOfPredicate(List.of(
                        new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT),
                        new PermanentHasSupertypePredicate(CardSupertype.LEGENDARY))));

        assertThat(evaluator.matchesPermanentPredicate(gd, creature, predicate)).isTrue();
        assertThat(evaluator.matchesStaticFilter(creature, predicate, FilterContext.of(gd))).isTrue();

        Card nonLegendaryEquipment = equipmentCard.createRuntimeCopy();
        nonLegendaryEquipment.setSupertypes(Set.of());
        equipment.setCard(nonLegendaryEquipment);
        assertThat(evaluator.matchesPermanentPredicate(gd, creature, predicate)).isFalse();
    }

    @Test
    @DisplayName("A card shares a name with a spell any player cast this turn, and with none before one is cast")
    void cardSharesNameWithSpellCastThisTurn() {
        Card inHand = createCreature("Grizzly Bears", 2, 2, CardColor.GREEN);
        Card cast = createCreature("Grizzly Bears", 2, 2, CardColor.GREEN);
        Card other = createCreature("Hill Giant", 3, 3, CardColor.RED);
        var predicate = new com.github.laxika.magicalvibes.model.filter.CardSharesNameWithSpellCastThisTurnPredicate();

        assertThat(evaluator.matchesCardPredicate(inHand, predicate, null, gd, player1Id)).isFalse();
        castEarlierThisTurn(gd, player2Id, cast);

        assertThat(evaluator.matchesCardPredicate(inHand, predicate, null, gd, player1Id)).isTrue();
        assertThat(evaluator.matchesCardPredicate(other, predicate, null, gd, player1Id)).isFalse();
    }

    @Nested
    @DisplayName("PermanentHasCountersPredicate of the chosen kind")
    class HasCountersOfTheChosenKind {

        private final PermanentHasCountersPredicate chosenKind = new PermanentHasCountersPredicate(CounterType.CHOSEN);

        private Permanent withShield() {
            Permanent permanent = new Permanent(createCreature("Bears", 2, 2, CardColor.GREEN));
            permanent.setCounterCount(CounterType.SHIELD, 1);
            return permanent;
        }

        private void resolvingWithChosenKind(String option) {
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), player1Id, "Source",
                    List.of());
            entry.recordStep(StepKind.CHOOSE_OPTION, StepOutcome.ofOptionChoices(
                    List.of(StepOutcome.Choice.ofOption(player1Id, option))));
            gd.resolvingEntry = entry;
        }

        @Test
        @DisplayName("Matches a permanent with a counter of the kind the resolving entry chose")
        void matchesAPermanentWithTheChosenKind() {
            resolvingWithChosenKind("shield counters");

            assertThat(evaluator.matchesPermanentPredicate(gd, withShield(), chosenKind)).isTrue();
        }

        @Test
        @DisplayName("Doesn't match when another kind was chosen")
        void doesNotMatchAnotherKind() {
            resolvingWithChosenKind("+1/+1 counters");

            assertThat(evaluator.matchesPermanentPredicate(gd, withShield(), chosenKind)).isFalse();
        }

        @Test
        @DisplayName("Doesn't match when nothing is resolving")
        void doesNotMatchWithoutAResolvingEntry() {
            assertThat(evaluator.matchesPermanentPredicate(gd, withShield(), chosenKind)).isFalse();
        }
    }

    @Nested
    @DisplayName("CardHasNameChosenThisResolutionPredicate")
    class HasNameChosenThisResolution {

        private final Card bears = createCreature("Grizzly Bears", 2, 2, CardColor.GREEN);

        private void resolvingAfterNames(StepOutcome.Choice... names) {
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), player1Id, "Source",
                    List.of());
            entry.setChosenCardName(names[names.length - 1].option());
            entry.recordStep(StepKind.NAME, StepOutcome.ofOptionChoices(List.of(names)));
            gd.resolvingEntry = entry;
        }

        @Test
        @DisplayName("Matches a card with the name chosen most recently in the resolution")
        void matchesTheChosenName() {
            resolvingAfterNames(StepOutcome.Choice.ofOption(player1Id, "Grizzly Bears"));

            assertThat(evaluator.matchesCardPredicate(bears, new CardHasNameChosenThisResolutionPredicate(), null,
                    gd, player2Id)).isTrue();
        }

        @Test
        @DisplayName("By its owner, matches a card with the name its owner chose")
        void byItsOwnerMatchesTheOwnersName() {
            resolvingAfterNames(StepOutcome.Choice.ofOption(player1Id, "Grizzly Bears"),
                    StepOutcome.Choice.ofOption(player2Id, "Forest"));

            assertThat(evaluator.matchesCardPredicate(bears, CardHasNameChosenThisResolutionPredicate.byItsOwner(),
                    null, gd, player1Id)).isTrue();
        }

        @Test
        @DisplayName("By its owner, doesn't match a card with only another player's name")
        void byItsOwnerIgnoresAnotherPlayersName() {
            resolvingAfterNames(StepOutcome.Choice.ofOption(player1Id, "Grizzly Bears"),
                    StepOutcome.Choice.ofOption(player2Id, "Forest"));

            assertThat(evaluator.matchesCardPredicate(bears, CardHasNameChosenThisResolutionPredicate.byItsOwner(),
                    null, gd, player2Id)).isFalse();
        }

        @Test
        @DisplayName("Doesn't match when nothing is resolving")
        void doesNotMatchWithoutAResolvingEntry() {
            assertThat(evaluator.matchesCardPredicate(bears, CardHasNameChosenThisResolutionPredicate.byItsOwner(),
                    null, gd, player1Id)).isFalse();
            assertThat(evaluator.matchesCardPredicate(bears, new CardHasNameChosenThisResolutionPredicate(), null,
                    gd, player1Id)).isFalse();
        }
    }

    @Nested
    @DisplayName("PermanentSharesColorWithProducedManaPredicate")
    class SharesColorWithProducedMana {

        private final PermanentSharesColorWithProducedManaPredicate predicate =
                new PermanentSharesColorWithProducedManaPredicate();

        private Permanent greenBears() {
            return new Permanent(createCreature("Grizzly Bears", 2, 2, CardColor.GREEN));
        }

        private void resolvingAfterManaOf(ManaColor... colors) {
            StackEntry entry = StackEntry.carrier(new Card(), player1Id, "Source", List.of());
            entry.setProducedManaColors(Set.of(colors));
            gd.resolvingEntry = entry;
        }

        @Test
        @DisplayName("Matches a creature of one of the colors the triggering tap produced")
        void matchesOneOfTheProducedColors() {
            resolvingAfterManaOf(ManaColor.RED, ManaColor.GREEN);

            assertThat(evaluator.matchesPermanentPredicate(gd, greenBears(), predicate)).isTrue();
        }

        @Test
        @DisplayName("Doesn't match a creature of none of the produced colors")
        void doesNotMatchAnotherColor() {
            resolvingAfterManaOf(ManaColor.RED);

            assertThat(evaluator.matchesPermanentPredicate(gd, greenBears(), predicate)).isFalse();
        }

        @Test
        @DisplayName("Colorless mana shares no color, not even with a colorless creature")
        void colorlessManaSharesNoColor() {
            resolvingAfterManaOf(ManaColor.COLORLESS);

            assertThat(evaluator.matchesPermanentPredicate(gd,
                    new Permanent(createCreature("Ornithopter", 0, 2, null)), predicate)).isFalse();
            assertThat(evaluator.matchesPermanentPredicate(gd, greenBears(), predicate)).isFalse();
        }

        @Test
        @DisplayName("Doesn't match when nothing is resolving")
        void doesNotMatchWithoutAResolvingEntry() {
            assertThat(evaluator.matchesPermanentPredicate(gd, greenBears(), predicate)).isFalse();
        }
    }

    @Nested
    @DisplayName("CardOwnedByTriggeringPlayerPredicate")
    class OwnedByTriggeringPlayer {

        private final Card bears = createCreature("Grizzly Bears", 2, 2, CardColor.GREEN);

        @Test
        @DisplayName("Matches a card the event's player owns once bound")
        void matchesACardTheTriggeringPlayerOwns() {
            CardPredicate bound = PredicateEvaluationService.bindTriggeringPlayerOwner(
                    new CardOwnedByTriggeringPlayerPredicate(), player2Id, player2Id);

            assertThat(evaluator.matchesCardPredicate(bears, bound, null, gd)).isTrue();
        }

        @Test
        @DisplayName("Doesn't match a card another player owns")
        void doesNotMatchAnotherOwnersCard() {
            CardPredicate bound = PredicateEvaluationService.bindTriggeringPlayerOwner(
                    new CardOwnedByTriggeringPlayerPredicate(), player2Id, player1Id);

            assertThat(evaluator.matchesCardPredicate(bears, bound, null, gd)).isFalse();
        }

        @Test
        @DisplayName("Matches nothing without a triggering player, bound or not")
        void matchesNothingWithoutATriggeringPlayer() {
            CardPredicate predicate = new CardOwnedByTriggeringPlayerPredicate();

            assertThat(evaluator.matchesCardPredicate(bears,
                    PredicateEvaluationService.bindTriggeringPlayerOwner(predicate, null, player1Id), null, gd))
                    .isFalse();
            assertThat(evaluator.matchesCardPredicate(bears, predicate, null, gd)).isFalse();
        }

        @Test
        @DisplayName("Binds the predicate inside a combined filter")
        void bindsInsideACombinedFilter() {
            CardPredicate filter = new CardAllOfPredicate(List.of(
                    new CardColorPredicate(CardColor.GREEN),
                    new CardNotPredicate(new CardOwnedByTriggeringPlayerPredicate())));

            assertThat(evaluator.matchesCardPredicate(bears,
                    PredicateEvaluationService.bindTriggeringPlayerOwner(filter, player2Id, player1Id), null, gd))
                    .isTrue();
            assertThat(evaluator.matchesCardPredicate(bears,
                    PredicateEvaluationService.bindTriggeringPlayerOwner(filter, player2Id, player2Id), null, gd))
                    .isFalse();
        }
    }

    @Nested
    @DisplayName("CardThisWayPredicate")
    class ThisWay {

        private final Card bears = createCreature("Grizzly Bears", 2, 2, CardColor.GREEN);

        private ResolutionResults exiled(StepOutcome outcome) {
            return ResolutionResults.EMPTY.withOutcome(StepKind.EXILE, outcome);
        }

        @Test
        @DisplayName("Matches a card the step acted on once bound")
        void matchesACardTheStepActedOn() {
            CardPredicate bound = PredicateEvaluationService.bindCardsThisWay(new CardThisWayPredicate(StepKind.EXILE),
                    gd, exiled(StepOutcome.ofObjects(List.of(bears.getId()), List.of(player2Id))), bears.getId());

            assertThat(evaluator.matchesCardPredicate(bears, bound, null, gd)).isTrue();
        }

        @Test
        @DisplayName("Doesn't match a card the step didn't act on, or one only another step acted on")
        void doesNotMatchAnotherCard() {
            ResolutionResults results = exiled(StepOutcome.ofObjects(List.of(UUID.randomUUID()), List.of()))
                    .withOutcome(StepKind.DISCARD, StepOutcome.ofObjects(List.of(bears.getId()), List.of()));

            assertThat(evaluator.matchesCardPredicate(bears, PredicateEvaluationService.bindCardsThisWay(
                    new CardThisWayPredicate(StepKind.EXILE), gd, results, bears.getId()), null, gd)).isFalse();
        }

        @Test
        @DisplayName("Matches the card a moved object became while it stays where the step put it")
        void matchesTheMovedCardInItsStay() {
            UUID objectId = UUID.randomUUID();
            ResolutionResults inStay = exiled(StepOutcome.ofObjects(List.of(objectId), List.of(),
                    List.of(new MovedCard(objectId, bears.getId(), Zone.EXILE, player2Id, 0))));
            ResolutionResults leftSince = exiled(StepOutcome.ofObjects(List.of(objectId), List.of(),
                    List.of(new MovedCard(objectId, bears.getId(), Zone.EXILE, player2Id, 5))));
            CardPredicate predicate = new CardThisWayPredicate(StepKind.EXILE);

            assertThat(evaluator.matchesCardPredicate(bears,
                    PredicateEvaluationService.bindCardsThisWay(predicate, gd, inStay, bears.getId()), null, gd))
                    .isTrue();
            assertThat(evaluator.matchesCardPredicate(bears,
                    PredicateEvaluationService.bindCardsThisWay(predicate, gd, leftSince, bears.getId()), null, gd))
                    .isFalse();
        }

        @Test
        @DisplayName("Matches nothing without step results, bound or not")
        void matchesNothingWithoutStepResults() {
            CardPredicate predicate = new CardThisWayPredicate(StepKind.EXILE);

            assertThat(evaluator.matchesCardPredicate(bears,
                    PredicateEvaluationService.bindCardsThisWay(predicate, gd, null, bears.getId()), null, gd))
                    .isFalse();
            assertThat(evaluator.matchesCardPredicate(bears, predicate, null, gd)).isFalse();
        }

        @Test
        @DisplayName("Binds the predicate inside a combined filter")
        void bindsInsideACombinedFilter() {
            CardPredicate filter = new CardAllOfPredicate(List.of(
                    new CardTypePredicate(CardType.CREATURE), new CardThisWayPredicate(StepKind.EXILE)));
            ResolutionResults results = exiled(StepOutcome.ofObjects(List.of(bears.getId()), List.of()));

            assertThat(evaluator.matchesCardPredicate(bears,
                    PredicateEvaluationService.bindCardsThisWay(filter, gd, results, bears.getId()), null, gd))
                    .isTrue();
            assertThat(evaluator.matchesCardPredicate(bears, PredicateEvaluationService.bindCardsThisWay(filter, gd,
                    ResolutionResults.EMPTY, bears.getId()), null, gd)).isFalse();
        }
    }

    @Test
    @DisplayName("An earlier cast is judged by the types, subtypes and colors recorded as it was cast")
    void matchesCastReadsWhatWasRecorded() {
        Card spell = new Card();
        spell.setType(CardType.CREATURE);
        spell.setColor(CardColor.GREEN);
        SpellEvent.Cast cast = new SpellEvent.Cast(spell, player1Id, Zone.HAND, null, false, false, 0, 0, 0, 0, null,
                false, new SpellEvent.AsCast(Set.of(CardColor.BLUE), 1, 1,
                Set.of(CardType.CREATURE, CardType.ARTIFACT), Set.of(CardSubtype.ELF), false, false,
                SpentMana.of(ManaColor.BLUE, 1), false, false));

        assertThat(evaluator.matchesCast(cast, null, null, gd)).isTrue();
        assertThat(evaluator.matchesCast(cast, new CardTypePredicate(CardType.ARTIFACT), null, gd)).isTrue();
        assertThat(evaluator.matchesCast(cast, new CardNotPredicate(new CardTypePredicate(CardType.ARTIFACT)), null,
                gd)).isFalse();
        assertThat(evaluator.matchesCast(cast, new CardSubtypePredicate(CardSubtype.ELF), null, gd)).isTrue();
        assertThat(evaluator.matchesCast(cast, new CardColorPredicate(CardColor.BLUE), null, gd)).isTrue();
        assertThat(evaluator.matchesCast(cast, new CardColorPredicate(CardColor.GREEN), null, gd)).isFalse();
    }

    @Test
    @DisplayName("An earlier cast with nothing recorded is judged by its card")
    void matchesCastFallsBackToTheCard() {
        Card spell = new Card();
        spell.setType(CardType.CREATURE);
        SpellEvent.Cast cast = new SpellEvent.Cast(spell, player1Id, Zone.HAND, null);

        assertThat(evaluator.matchesCast(cast, new CardTypePredicate(CardType.CREATURE), null, gd)).isTrue();
        assertThat(evaluator.matchesCast(cast, new CardTypePredicate(CardType.ARTIFACT), null, gd)).isFalse();
    }

    @Test
    @DisplayName("A permanent's own creature types leave out its other subtypes, and changeling gives it every one")
    void recursionSafeCreatureSubtypesReadsThePermanentsOwnTypes() {
        Permanent dryadLand = new Permanent(createCreatureWithSubtypes("Dryad Land", 1, 1, CardColor.GREEN,
                List.of(CardSubtype.FOREST, CardSubtype.DRYAD)));
        Permanent changeling = new Permanent(createChangelingCreature("Changeling"));

        assertThat(evaluator.recursionSafeCreatureSubtypes(dryadLand)).containsExactly(CardSubtype.DRYAD);
        assertThat(evaluator.recursionSafeCreatureSubtypes(changeling))
                .containsExactlyInAnyOrderElementsOf(CardSubtype.creatureTypes());
    }

    @Test
    @DisplayName("A departed permanent's creature types are the ones it last had, not its card's")
    void recursionSafeCreatureSubtypesReadsLastKnownTypes() {
        Permanent departed = new Permanent(createChangelingCreature("Changeling"));
        departed.setLastKnownSubtypes(Set.of(CardSubtype.FOREST, CardSubtype.GOBLIN));

        assertThat(evaluator.recursionSafeCreatureSubtypes(departed)).containsExactly(CardSubtype.GOBLIN);
    }
}
