package com.github.laxika.magicalvibes.service.filter;

import com.github.laxika.magicalvibes.model.DepartureSnapshot;
import com.github.laxika.magicalvibes.model.filter.CardColorCountEqualsAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CombinedPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCharacteristicPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCombatPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHistoryPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerToughnessPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithActivationManaPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithImprintedCardPredicate;
import com.github.laxika.magicalvibes.model.rules.CombatHistory;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.rules.BlockHistory;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.model.rules.ActivationHistory;
import com.github.laxika.magicalvibes.model.filter.CardHasChosenSpellColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasCounterInExilePredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsSuspendedPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasNameChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsCommanderPredicate;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaValueParity;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AddOneOfEachManaTypeProducedByLandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.AddManaOfTypeProducedByTappedPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.AddManaOnEnchantedLandTapEffect;
import com.github.laxika.magicalvibes.model.effect.CraftMaterialCost;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DisturbCast;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.ForetellCast;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ScopedChoices;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.ResolutionResults;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.AssignCombatDamageAsThoughUnblockedEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.CascadeEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.KeywordGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.GrantFlashToCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardControllerDoesNotOwnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardDoesNotShareColorWithSourceControlledCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasCardTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesColorWithControlledPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithCommanderPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithLibraryCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasDisturbPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasCyclingPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSuspendPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasExactlyTwoColorsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasExactlyNColorsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasEmbalmOrEternalizePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasForetellPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasFlashbackPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasUnearthPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasKickerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardDoesNotShareLandTypeWithControlledLandPredicate;
import com.github.laxika.magicalvibes.model.filter.CardDoesNotShareNameWithControlledRoomPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasAdventurePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasAwakenPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasCascadePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasColorManaSymbolPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasHybridManaPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasManaAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasMorphAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasNoAbilitiesPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasNonManaActivatedAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenCardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasAllCardNamesPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenNamePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithCardExiledWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.CardInStartingDeckPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasXInManaCostPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIdSetPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsAuraEnchantCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsColorlessPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsDoubleFacedPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsHistoricPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsTriggeringCardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardOwnedByTriggeringPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardThisWayPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.CardKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostControlledLandsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostPermanentCardsInControllerGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostControlledTappedCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostControlledCountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsControllerHandSizePredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueGreaterThanControllerHandSizePredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsSourceIntensityPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueGreaterThanSourceManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueLessThanSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueLessThanSourceLoyaltyPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueLessThanSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostEventValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsEventValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesColorWithSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueLessThanXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueParityPredicate;
import com.github.laxika.magicalvibes.model.filter.CardGenericManaCostAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValueXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMinManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardNameInControllerGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardFromBattlefieldThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoHandThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSurveilledThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardFromNonBattlefieldThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardFromLibraryThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMilledThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoExileFromGraveyardThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithCardsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPowerAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPowerAtMostXPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPowerAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPowerLessThanSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPowerToughnessTotalAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithImprintedCardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithControlledCreatureOrGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithAPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithSpellCastThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardCouldEnchantPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithLegendaryControlledPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardToughnessAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.CardToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.CardToughnessGreaterThanPowerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardToughnessLessThanSourceToughnessPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasChosenParityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithProducedManaPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByPlayersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerLessThanTargetPredicate;
import com.github.laxika.magicalvibes.model.rules.CounterHistory;
import com.github.laxika.magicalvibes.model.rules.CrewHistory;
import com.github.laxika.magicalvibes.model.rules.EntryHistory;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.model.rules.KeywordActionHistory;
import com.github.laxika.magicalvibes.model.rules.PermanentStatusHistory;
import com.github.laxika.magicalvibes.model.rules.TurnHistory;
import com.github.laxika.magicalvibes.model.trigger.SpellTrigger;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.room.RoomNameSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LandManaTypeSupport;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.ExiledCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.HandCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.OwnedPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.ControllerActivatedArtifactAbilityThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentActivatedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAdjacentToSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBasePowerToughnessPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBaseToughnessEqualsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBasePowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBaseToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttachedToCreatureControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttachedToCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttachedToSourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttachedToSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttackedDuringControllersLastTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttackedOrBlockedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttackedSourceControllerThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttackedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentEnlistedCreatureThisCombatPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttacksPlayerWithMostLifePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttacksWhileSourceControllerHasMostLifePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBlockedBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBlockedBySourceThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBlockedOrWasBlockedBySubtypeThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBlockedOrWasBlockedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBlockedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBlockingSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCastBySourceControllerThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCastForWarpCostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByActivePlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByDefendingPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByPlayerDirectionPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceChosenPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByMonarchPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsRingBearerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledContinuouslySinceBeginningOfTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCouldProduceManaPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerControlsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerControlsPermanentCountAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerDealtCombatDamageBySubtypeThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerGraveyardCountAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerPoisonCountersAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCounterCountAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCrewedBySourceThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCrewedThisTurnBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtCombatDamageToPlayerThisCombatPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtCombatDamageToPlayerThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtCombatDamageToSourceControllerThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtDamageThisTurnBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtDamageToSourceThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtDamageThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtExcessDamageThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtDamageToAnythingThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtDamageToSourceControllerThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesNameWithPermanentThatDealtDamageToSourceControllerLastTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentDealtNoncombatDamageThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentEnteredBattlefieldThisOrLastTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentEnteredBattlefieldThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentStatePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTurnedFaceUpThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentFoughtThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAdventurePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAtLeastAttachedAurasPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAtLeastCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasExhaustAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAttachedPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasChosenSpellColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCumulativeUpkeepPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasExactlyTwoColorsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestManaValueAmongAllArtifactsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestManaValueAmongAllCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestManaValueAmongControllerCreaturesOrPlaneswalkersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestManaValueAmongControllerPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestPowerAmongAllCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestPowerAmongControlledCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestPowerAmongControllerCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasLeastPowerAmongAllCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasLeastPowerAmongControllerCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasLeastToughnessAmongOpponentCreaturesPredicate;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.filter.PermanentHasLowestManaValueAmongAllNonlandPermanentsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasActivatedAbilityWithEffectsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasManaAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasStaticEffectPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCyclingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasMorphAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasNoAbilitiesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasNoNonKeywordAbilitiesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasNonManaActivatedAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasProtectionFromColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSameNameAsSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesNameWithImprintedCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenParityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenNamePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHostedBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTapActivatedAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentInCombatWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsDoubleFacedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingAlonePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingOrBlockingAlonePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingEnchantedPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingMonarchPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttacksPlayerWithMoreLifeThanControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingSameTargetAsSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingOpponentOfSourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingOpponentOrTheirPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingRememberedPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingDefendingPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsGoadedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingSourceControllerOrPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingSourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToAttackingCreatureControlledByOpponentOfSourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToPermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAuraAttachedToSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBattlePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBlockedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBlockingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsChosenPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCreatedBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsColorlessPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCommanderPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBasePowerEqualsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsDamagedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantedBySourceControllerAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEquippedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsFaceDownPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHistoricPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLastKnownHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsKindredPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsModifiedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsMonocoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBestowedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsRenownedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPairedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTappedForSourceAbilitiesThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceOrPairedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPutOntoBattlefieldBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSpecificPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSuspectedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCanBecomeTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHauntedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCanHaveCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTargetCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTransformedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTargetOfTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsUnblockedAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostControlledCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostControllerGraveyardCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostControlledCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostOwnCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostSourceControllerHandSizePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueEqualsSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueEqualsTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueEqualsTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueGreaterThanSourceCardManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueLessThanSourceManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueLessThanXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueParityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValueColorsSpentToCastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostEventValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValueXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMinManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNameInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasNoNamePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentOwnedBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtLeastSourceControllerLifeTotalPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostControlledCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostControlledCreatureCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostControlledCreatureCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostControlledSubtypeCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostSubtypeCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostTriggeringPermanentPowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerEqualsToughnessPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerDifferentFromBasePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerGreaterThanActivePlayerHandSizePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerGreaterThanBasePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerGreaterThanSourceControllerHandSizePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerLessThanControllerGraveyardCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerLessThanSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerLessThanSourceControllerHandSizePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerLessThanXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerToughnessTotalAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerToughnessTotalAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentProtectedByDefendingPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentProtectedByOpponentOfSourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentReceivedPlusOnePlusOneCounterThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCardTypeWithSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCardTypeWithTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByTriggeringPermanentControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCreatureTypeWithTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByTriggeringPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCardTypeWithTargetCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithEquippedCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCreatureTypeWithEnchantedCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCreatureTypeWithEquippedCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesCreatureTypeWithSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesMostCommonColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesNameWithAnotherControlledPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesNameWithAnotherPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesNameWithControlledCreatureOrGraveyardCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesNameWithControlledTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentThatSaddledSourceThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtMostControlledSubtypeCountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtMostXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtMostXWhenMadnessOtherwisePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessGreaterThanPowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessLessThanBasicLandTypesAmongControlledLandsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessLessThanSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.filter.PhyrexianManaPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCardIdPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCardTypeInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCastFromZonePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentEnteredOrCastFromZonePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentReturnedWhenSourceLeftPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentWasCastPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastFromOwnersHandPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastFromZonePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastWithAdventurePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastWithTeamworkPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastWithWarpCostPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastAsPrepareSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByChosenPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByEnchantedPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasAnyTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasXInManaCostPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsCopyPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsLoyaltyAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsFirstSpellOfKindThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsNthSpellCastThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsSingleTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasOneTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCouldTargetAnotherPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryKickedPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControllerPoisonCountersAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsModalSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaSpentLessThanManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryColoredManaSpentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySnowManaOfItsColorSpentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueAtMostAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueAtMostControlledCountPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueAtMostControllerGraveyardCountPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsSourceChosenNumberPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueGreaterThanControllerExperienceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueParityMatchesSourceChosenParityPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValuePowerOrToughnessEqualsSourceChosenNumberPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValuePowerOrToughnessEqualsPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryNotPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryNotTargetedByNamedCreatureAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPowerOrToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntrySharesChosenNameWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsCardExiledWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByWatchedPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsCardEnchantedBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySharesColorOrManaValueWithImprintedCardPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySharesNameWithCardExiledWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasTypeShowingOnSourceTrackerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySourceHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySourceIsCommanderPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySubtypeInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySupertypeInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsAnyPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsOpponentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySourceIsColorlessPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsOnlySingleCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsOnlySinglePermanentOrPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsFromSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsYouOrCreatureYouControlPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsYouPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsYourPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTruePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.CreatureCountSupport;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import com.github.laxika.magicalvibes.service.trigger.WatchedAbilities;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.UUID;
import java.util.regex.Pattern;
import com.github.laxika.magicalvibes.model.effect.GrantedCardAbilityEffect;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.model.rules.ZoneMoveHistory;
import com.github.laxika.magicalvibes.model.text.GameText;

/**
 * The single evaluation point for the predicate and target-filter hierarchies
 * ({@link CardPredicate}, {@link PermanentPredicate}, {@link StackEntryPredicate},
 * {@link TargetFilter}).
 *
 * <p>Each hierarchy is dispatched with a switch that is exhaustive over it, the permanent predicates with one for each
 * of their families, as a single one would be too long for HotSpot to compile. Adding a predicate without an evaluation
 * is a compile error, never a silent {@code false}.
 * Predicates are pure data in the domain; anything that needs engine-computed state (effective
 * power/toughness with static bonuses, changeling-aware subtype checks, animation-aware
 * creature checks) delegates to {@link GameQueryService}.</p>
 *
 * <p>Several evaluations have an explicit {@code gameData == null} fallback that uses only the
 * permanent's intrinsic values â€” these are relied on by callers that match predicates outside
 * a full game context and must be preserved.</p>
 */
@Service
@RequiredArgsConstructor
public class PredicateEvaluationService {

    private static boolean hasPrintedKeyword(Permanent permanent, Keyword keyword) {
        return printedKeywords(permanent).contains(keyword);
    }

    /**
     * The keywords printed on {@code permanent}: its physical card's, whatever it copies, or a token's own. A
     * face-down permanent has none (CR 708.2a).
     */
    public static Set<Keyword> printedKeywords(Permanent permanent) {
        if (permanent.isFaceDown()) {
            return Set.of();
        }
        Card printed = !permanent.getCard().isToken() && permanent.getOriginalCard() != null
                ? permanent.getOriginalCard() : permanent.getCard();
        return printed.getKeywords();
    }

    private boolean receivedPlusOneCountersThisTurn(GameData gameData, Permanent permanent,
            PermanentReceivedPlusOnePlusOneCounterThisTurnPredicate predicate, UUID controllerId) {
        if (gameData == null) return false;
        if (!predicate.byController()) {
            return CounterHistory.plusOneCountersPutOn(gameData.turnHistory(), permanent.getId());
        }
        UUID placingPlayerId = controllerId != null ? controllerId
                : gameQueryService.findPermanentController(gameData, permanent.getId());
        return CounterHistory.putPlusOneCountersOn(gameData.turnHistory(), placingPlayerId, permanent.getId());
    }

    private static final Pattern AWAKEN_ABILITY_PATTERN = Pattern.compile("(?m)^Awaken\\s+\\d+\\s*\\u2014");

    private final GameQueryService gameQueryService;

    @Autowired
    @Lazy
    private LandManaTypeSupport landManaTypeSupport;

    @Autowired
    @Lazy
    private ConditionEvaluationService conditionEvaluationService;

    /** Creature leaf built here rather than taken from an ability, so it never reads the CR 613.6 memo. */
    private static final PermanentIsCreaturePredicate STATIC_CREATURE_LEAF = new PermanentIsCreaturePredicate();

    /** Changeling leaf, built here for the same reason as {@link #STATIC_CREATURE_LEAF}. */
    /**
     * Whether an Aura or Equipment still attached to a permanent that already left the battlefield
     * grants it {@code keyword} through a plain static grant; orphaned Auras only fall off in a later
     * state-based-action pass, so the attachment is the last-known source of the keyword.
     */
    private static boolean keywordGrantedByAttachment(GameData gameData, Permanent permanent, Keyword keyword) {
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            for (Permanent source : battlefield) {
                if (!source.isAttached() || !permanent.getId().equals(source.getAttachedTo())) continue;
                for (CardEffect effect : source.getCard().getStaticEffects()) {
                    if (effect instanceof GrantKeywordEffect grant
                            && grant.keywords().contains(keyword)
                            && grant.subject() instanceof PermanentSubject.Attached) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static final Set<CardSubtype> BASIC_LAND_SUBTYPES = EnumSet.of(
            CardSubtype.PLAINS, CardSubtype.ISLAND, CardSubtype.SWAMP,
            CardSubtype.MOUNTAIN, CardSubtype.FOREST);

    // --- Card predicate matching ---

    /**
     * Tests whether a card satisfies the given {@link CardPredicate}. Supports composite predicates
     * ({@link CardAllOfPredicate}, {@link CardAnyOfPredicate}, {@link CardNotPredicate}) as well as
     * leaf predicates for type, subtype, keyword, color, aura status, and self-identity.
     *
     * @param card         the card to test
     * @param predicate    the predicate to evaluate, or {@code null} (always matches)
     * @param sourceCardId the ID of the source card, used by {@link CardIsSelfPredicate}
     * @param gameData     the game the card is in, whose perpetual changes and effects the card has; {@code null}
     *                     only for a card outside any game (a catalog card), which is judged by its printed values
     * @return {@code true} if the card matches the predicate
     */
    public boolean matchesCardPredicate(Card card, CardPredicate predicate, UUID sourceCardId, GameData gameData) {
        return matchesCardPredicateInternal(card, predicate, sourceCardId, gameData,
                card == null ? null : card.getOwnerId(), null, null, null, null, null);
    }

    /**
     * Overload that accounts for Arcane Adaptation-style effects: when a {@link GameData} and
     * card owner are provided, {@link CardSubtypePredicate} checks also include subtypes
     * granted by all-zone subtype grants (see {@link GameQueryService#cardHasSubtype}).
     */
    public boolean matchesCardPredicate(Card card, CardPredicate predicate, UUID sourceCardId,
                                        GameData gameData, UUID cardOwnerId) {
        return matchesCardPredicateInternal(card, predicate, sourceCardId, gameData, cardOwnerId, null, null, null, null,
                null);
    }

    /**
     * Card-predicate matching for a resolution-time target re-check that can use the source
     * permanent's exact identity and last-known power if that permanent has left the battlefield.
     */
    public boolean matchesCardPredicate(Card card, CardPredicate predicate, UUID sourceCardId,
                                        GameData gameData, UUID cardOwnerId, UUID sourcePermanentId,
                                        Integer sourcePowerAtTrigger) {
        return matchesCardPredicateInternal(card, predicate, sourceCardId, gameData, cardOwnerId,
                sourcePermanentId, sourcePowerAtTrigger, null, null, null);
    }

    public boolean matchesCardPredicate(Card card, CardPredicate predicate, UUID sourceCardId,
                                        GameData gameData, UUID cardOwnerId, UUID sourcePermanentId,
                                        Integer sourcePowerAtTrigger, Integer xValue) {
        return matchesCardPredicateInternal(card, predicate, sourceCardId, gameData, cardOwnerId,
                sourcePermanentId, sourcePowerAtTrigger, xValue, null, null);
    }

    public boolean matchesCardPredicate(Card card, CardPredicate predicate, UUID sourceCardId,
                                        GameData gameData, UUID cardOwnerId, UUID sourcePermanentId,
                                        Integer sourcePowerAtTrigger, Integer xValue,
                                        Permanent sourcePermanentSnapshot) {
        return matchesCardPredicateInternal(card, predicate, sourceCardId, gameData, cardOwnerId,
                sourcePermanentId, sourcePowerAtTrigger, xValue, sourcePermanentSnapshot, null);
    }

    /**
     * Card-predicate matching for the graveyard target of a triggered ability, with {@code eventValue}, the value of
     * the event the ability triggered on (the trigger record's as the target is chosen, the stack entry's as the
     * ability resolves), which {@link CardManaValueEqualsEventValuePredicate} compares with; {@code null} where
     * there is no event.
     */
    public boolean matchesCardPredicate(Card card, CardPredicate predicate, UUID sourceCardId,
                                        GameData gameData, UUID cardOwnerId, UUID sourcePermanentId,
                                        Integer sourcePowerAtTrigger, Integer xValue,
                                        Permanent sourcePermanentSnapshot, Integer eventValue) {
        return matchesCardPredicate(card, predicate, sourceCardId, gameData, cardOwnerId, sourcePermanentId,
                sourcePowerAtTrigger, xValue, sourcePermanentSnapshot, eventValue, null);
    }

    /**
     * As the overload above, judged for an ability of the source that it gained through {@code gainLink}
     * ({@code null}: one of its own or a spell), so "the chosen color / name / type / card type" is what was chosen
     * for that ability's linked abilities, and nothing for a gained ability whose choice wasn't gained with it
     * (CR 607.5a).
     */
    public boolean matchesCardPredicate(Card card, CardPredicate predicate, UUID sourceCardId,
                                        GameData gameData, UUID cardOwnerId, UUID sourcePermanentId,
                                        Integer sourcePowerAtTrigger, Integer xValue,
                                        Permanent sourcePermanentSnapshot, Integer eventValue, String gainLink) {
        return matchesCardPredicateInternal(card, bindEventValue(predicate, eventValue), sourceCardId, gameData,
                cardOwnerId, sourcePermanentId, sourcePowerAtTrigger, xValue, sourcePermanentSnapshot, gainLink);
    }

    /**
     * Card-predicate matching for an ability of the source that it gained through {@code gainLink} ({@code null}: one
     * of its own), as a spell filter of a cast trigger reads it: "the chosen color / name / type / card type" is what
     * was chosen for that ability's linked abilities, and nothing for a gained ability whose choice wasn't gained with
     * it (CR 607.5a).
     */
    public boolean matchesCardPredicateForAbility(Card card, CardPredicate predicate, UUID sourceCardId,
                                                  GameData gameData, UUID cardOwnerId, Integer xValue,
                                                  String gainLink) {
        return matchesCardPredicateInternal(card, predicate, sourceCardId, gameData, cardOwnerId, null, null, xValue,
                null, gainLink);
    }

    /**
     * Whether the spell {@code cast} matched {@code predicate} as it became cast (CR 601.2i): its card types, subtypes
     * and colors are those the cast recorded ({@link SpellEvent.AsCast}), whatever its card is and wherever it is now,
     * and its mana value includes the X it was cast with (CR 202.3e). "The first artifact spell you cast each turn",
     * "if you've cast another blue spell this turn" and every other count of spells cast this turn are judged so.
     */
    public boolean matchesCast(SpellEvent.Cast cast, CardPredicate predicate, UUID sourceCardId, GameData gameData) {
        if (predicate == null) {
            return true;
        }
        Card spell = cast.spellCard();
        ManaCost manaCost = gameData == null ? null : gameData.manaCostOf(spell);
        int xSymbols = manaCost == null ? 0 : manaCost.getXSymbolCount();
        Integer xValue = xSymbols == 0 || cast.asCast().stackManaValue() == null ? null
                : (cast.asCast().stackManaValue() - gameData.manaValueOf(spell)) / xSymbols;
        return matchesCardPredicateInternal(spell, asCast(predicate, cast.asCast()), sourceCardId, gameData,
                cast.castingPlayerId(), null, null, xValue, null, null);
    }

    /**
     * {@code predicate} with each check of a card type, subtype or color answered from {@code asCast}, what a spell was
     * as it became cast; a characteristic that wasn't recorded is still read from the spell's card.
     */
    private static CardPredicate asCast(CardPredicate predicate, SpellEvent.AsCast asCast) {
        Set<CardType> types = asCast.cardTypes();
        Set<CardSubtype> subtypes = asCast.subtypes();
        Set<CardColor> colors = asCast.colors();
        return switch (predicate) {
            case CardAllOfPredicate all -> new CardAllOfPredicate(all.predicates().stream()
                    .map(part -> asCast(part, asCast)).toList());
            case CardAnyOfPredicate any -> new CardAnyOfPredicate(any.predicates().stream()
                    .map(part -> asCast(part, asCast)).toList());
            case CardNotPredicate not -> new CardNotPredicate(asCast(not.predicate(), asCast));
            case CardTypePredicate p when types != null -> answered(types.contains(p.cardType()));
            case CardIsPermanentPredicate ignored when types != null ->
                    answered(types.stream().anyMatch(CardType::isPermanentType));
            case CardSubtypePredicate p when subtypes != null -> answered(subtypes.contains(p.subtype()));
            case CardIsHistoricPredicate ignored when types != null && subtypes != null ->
                    types.contains(CardType.ARTIFACT) || subtypes.contains(CardSubtype.SAGA)
                            ? answered(true) : new CardSupertypePredicate(CardSupertype.LEGENDARY);
            case CardColorPredicate p when colors != null -> answered(colors.contains(p.color()));
            case CardIsMulticoloredPredicate ignored when colors != null -> answered(colors.size() >= 2);
            case CardIsColorlessPredicate ignored when colors != null -> answered(colors.isEmpty());
            case CardHasExactlyTwoColorsPredicate ignored when colors != null -> answered(colors.size() == 2);
            case CardHasExactlyNColorsPredicate p when colors != null -> answered(colors.size() == p.colorCount());
            default -> predicate;
        };
    }

    private static CardPredicate answered(boolean matches) {
        return matches ? new CardTruePredicate() : new CardNotPredicate(new CardTruePredicate());
    }

    /**
     * {@code filter} with "a card they own" ({@link CardOwnedByTriggeringPlayerPredicate}) judged for a card owned by
     * {@code ownerId}: it matches when {@code triggeringPlayerId}, the player the triggered ability's event was about
     * (the trigger's as the target is chosen, the stack entry's as it resolves), owns the card, and nothing without
     * one. A filter without the predicate is returned as it is.
     */
    public static CardPredicate bindTriggeringPlayerOwner(CardPredicate filter, UUID triggeringPlayerId,
                                                          UUID ownerId) {
        return switch (filter) {
            case null -> null;
            case CardOwnedByTriggeringPlayerPredicate ignored ->
                    triggeringPlayerId != null && triggeringPlayerId.equals(ownerId)
                            ? new CardTruePredicate() : new CardNotPredicate(new CardTruePredicate());
            case CardAllOfPredicate all -> new CardAllOfPredicate(all.predicates().stream()
                    .map(part -> bindTriggeringPlayerOwner(part, triggeringPlayerId, ownerId)).toList());
            case CardAnyOfPredicate any -> new CardAnyOfPredicate(any.predicates().stream()
                    .map(part -> bindTriggeringPlayerOwner(part, triggeringPlayerId, ownerId)).toList());
            case CardNotPredicate not -> new CardNotPredicate(
                    bindTriggeringPlayerOwner(not.predicate(), triggeringPlayerId, ownerId));
            default -> filter;
        };
    }

    /**
     * {@code filter} with "a card [exiled] this way" ({@link CardThisWayPredicate}) judged for the card {@code cardId}:
     * it matches when {@code stepResults}, the step results of the stack entry judging it (a reflexive ability's carry
     * those of the resolution that made it, CR 603.12), hold the card among the cards the predicate's step acted on,
     * as the card it became there and still in that stay (CR 400.7), and nothing without step results. A filter
     * without the predicate is returned as it is.
     */
    public static CardPredicate bindCardsThisWay(CardPredicate filter, GameData gameData,
                                                 ResolutionResults stepResults, UUID cardId) {
        return switch (filter) {
            case null -> null;
            case CardThisWayPredicate thisWay ->
                    stepResults != null && cardIdsThisWay(gameData, stepResults.outcome(thisWay.kind())).contains(cardId)
                            ? new CardTruePredicate() : new CardNotPredicate(new CardTruePredicate());
            case CardAllOfPredicate all -> new CardAllOfPredicate(all.predicates().stream()
                    .map(part -> bindCardsThisWay(part, gameData, stepResults, cardId)).toList());
            case CardAnyOfPredicate any -> new CardAnyOfPredicate(any.predicates().stream()
                    .map(part -> bindCardsThisWay(part, gameData, stepResults, cardId)).toList());
            case CardNotPredicate not -> new CardNotPredicate(
                    bindCardsThisWay(not.predicate(), gameData, stepResults, cardId));
            default -> filter;
        };
    }

    /**
     * The cards a step acted on: for each object it recorded the cards it became in the zone the step put it in, those
     * still in the stay they were bound to ({@link StepOutcome#movedCards()}), else the object itself, a card that kept
     * its id (a card exiled from a graveyard).
     */
    private static Set<UUID> cardIdsThisWay(GameData gameData, StepOutcome outcome) {
        Set<UUID> ids = new HashSet<>();
        for (UUID objectId : outcome.objectIds()) {
            List<MovedCard> moved = outcome.movedCards().stream()
                    .filter(card -> card.objectId().equals(objectId)).toList();
            if (moved.isEmpty()) {
                ids.add(objectId);
            }
            moved.stream().filter(card -> gameData == null || gameData.isInStay(card))
                    .forEach(card -> ids.add(card.cardId()));
        }
        return ids;
    }

    /**
     * {@code filter} with "mana value equal to [the event's value]" ({@link CardManaValueEqualsEventValuePredicate})
     * and "mana value less than or equal to" it ({@link CardManaValueAtMostEventValuePredicate})
     * read from {@code eventValue}; with none it matches no card. A filter without the predicate is returned as it is.
     */
    public static CardPredicate bindEventValue(CardPredicate filter, Integer eventValue) {
        return switch (filter) {
            case null -> null;
            case CardManaValueEqualsEventValuePredicate ignored -> eventValue == null
                    ? new CardNotPredicate(new CardTruePredicate())
                    : new CardAllOfPredicate(List.of(new CardMinManaValuePredicate(eventValue, false),
                            new CardMaxManaValuePredicate(eventValue, false)));
            case CardManaValueAtMostEventValuePredicate ignored -> eventValue == null
                    ? new CardNotPredicate(new CardTruePredicate())
                    : new CardMaxManaValuePredicate(eventValue, false);
            case CardAllOfPredicate all -> new CardAllOfPredicate(all.predicates().stream()
                    .map(part -> bindEventValue(part, eventValue)).toList());
            case CardAnyOfPredicate any -> new CardAnyOfPredicate(any.predicates().stream()
                    .map(part -> bindEventValue(part, eventValue)).toList());
            case CardNotPredicate not -> new CardNotPredicate(bindEventValue(not.predicate(), eventValue));
            default -> filter;
        };
    }

    /**
     * {@code filter} with "a card that shares a color with that spell" ({@link CardSharesColorWithSpellPredicate})
     * fixed to {@code spellColors}, the colors of the spell the cost is paid for: a card of any of them. A colorless
     * spell shares a color with no card (CR 105.2c). A filter without the predicate is returned as it is.
     */
    public static CardPredicate bindSpellColors(CardPredicate filter, Set<CardColor> spellColors) {
        return switch (filter) {
            case null -> null;
            case CardSharesColorWithSpellPredicate ignored -> spellColors.isEmpty()
                    ? new CardNotPredicate(new CardTruePredicate())
                    : new CardAnyOfPredicate(spellColors.stream()
                            .sorted()
                            .<CardPredicate>map(CardColorPredicate::new)
                            .toList());
            case CardAllOfPredicate all -> new CardAllOfPredicate(all.predicates().stream()
                    .map(part -> bindSpellColors(part, spellColors)).toList());
            case CardAnyOfPredicate any -> new CardAnyOfPredicate(any.predicates().stream()
                    .map(part -> bindSpellColors(part, spellColors)).toList());
            case CardNotPredicate not -> new CardNotPredicate(bindSpellColors(not.predicate(), spellColors));
            default -> filter;
        };
    }

    /**
     * {@code filter} with "the chosen name" ({@link CardHasSourceChosenNamePredicate}) fixed to {@code chosenName}, the
     * name its source has now, for an ability that keeps the name it was made with (a delayed ability, CR 603.7a); with
     * none chosen it matches no card. A filter without the predicate is returned as it is.
     */
    public static CardPredicate bindSourceChosenName(CardPredicate filter, String chosenName) {
        return switch (filter) {
            case null -> null;
            case CardHasSourceChosenNamePredicate ignored -> chosenName == null
                    ? new CardNotPredicate(new CardTruePredicate())
                    : new CardNamedPredicate(chosenName);
            case CardAllOfPredicate all -> new CardAllOfPredicate(all.predicates().stream()
                    .map(part -> bindSourceChosenName(part, chosenName)).toList());
            case CardAnyOfPredicate any -> new CardAnyOfPredicate(any.predicates().stream()
                    .map(part -> bindSourceChosenName(part, chosenName)).toList());
            case CardNotPredicate not -> new CardNotPredicate(bindSourceChosenName(not.predicate(), chosenName));
            default -> filter;
        };
    }

    /** The spell or ability resolving, parked for a choice or not; what it chose so far is on it. */
    /**
     * The creature types chosen while {@code entry} resolved: the controller's, or each player's after "each player
     * chooses a creature type". Also the one chosen to pay its additional cost ("choose a creature type and behold two
     * creatures of that type").
     */
    public static List<CardSubtype> typesChosenThisResolution(StackEntry entry) {
        Set<CardSubtype> chosen = new LinkedHashSet<>();
        if (entry.getChosenSubtype() != null) {
            chosen.add(entry.getChosenSubtype());
        }
        chosen.addAll(entry.getChosenSubtypes().values());
        if (entry.getBeholdChosenSubtype() != null) {
            chosen.add(entry.getBeholdChosenSubtype());
        }
        return List.copyOf(chosen);
    }

    private static StackEntry resolving(GameData gameData) {
        if (gameData == null) {
            return null;
        }
        return gameData.resolvingEntry != null ? gameData.resolvingEntry : gameData.pendingEffectResolutionEntry;
    }

    private boolean matchesCardPredicateInternal(Card card, CardPredicate predicate, UUID sourceCardId,
                                                 GameData gameData, UUID cardOwnerId, UUID sourcePermanentId,
                                                 Integer sourcePowerAtTrigger, Integer xValue,
                                                 Permanent sourcePermanentSnapshot, String gainLink) {
        if (predicate == null) return true;

        return switch (predicate) {
            case CardTypePredicate p ->
                    gameQueryService.cardHasType(card, p.cardType(), gameData, cardOwnerId);
            case CardSubtypePredicate p ->
                    gameQueryService.cardHasSubtype(card, p.subtype(), gameData, cardOwnerId);
            case CardHasCounterInExilePredicate p ->
                    gameData != null && gameData.exiledCardHasCounter(card.getId(), p.kind());
            case CardIsSuspendedPredicate ignored -> gameData != null && gameData.isSuspended(card.getId());
            case CardHasChosenSpellColorPredicate ignored ->
                    gameData != null && gameData.chosenSpellColor != null
                            && gameQueryService.getEffectiveCardColors(gameData, card).contains(gameData.chosenSpellColor);
            case CardHasCardTypeChosenThisResolutionPredicate ignored -> {
                StackEntry resolving = resolving(gameData);
                CardType chosen = resolving == null ? null : resolving.getChosenCardType();
                yield chosen != null && gameQueryService.cardHasType(card, chosen, gameData, cardOwnerId);
            }
            case CardHasTypeChosenThisResolutionPredicate ignored -> {
                StackEntry resolving = resolving(gameData);
                List<CardSubtype> chosen = resolving == null ? List.of() : typesChosenThisResolution(resolving);
                // cardHasSubtype counts changeling, and a Conspiracy-style type override over it (CR 613.3).
                yield chosen.stream().anyMatch(type -> gameQueryService.cardHasSubtype(card, type, gameData, cardOwnerId));
            }
            case CardHasSourceChosenSubtypePredicate p ->
                    hasSourceChosenSubtype(gameData, card, cardOwnerId, sourceCardId, sourcePermanentId,
                            sourcePermanentSnapshot, gainLink, p);
            case CardSharesCreatureTypeWithSourcePredicate ignored ->
                    sharesCreatureTypeWithSource(gameData, card, cardOwnerId, sourceCardId, sourcePermanentId,
                            sourcePermanentSnapshot);
            case CardSharesColorWithControlledPermanentPredicate ignored -> {
                if (gameData == null || cardOwnerId == null) {
                    yield false;
                }
                Set<CardColor> cardColors = gameQueryService.getEffectiveCardColors(gameData, card);
                List<Permanent> battlefield = gameData.playerBattlefields.get(cardOwnerId);
                yield battlefield != null && battlefield.stream()
                        .map(permanent -> gameQueryService.getEffectiveColors(gameData, permanent))
                        .anyMatch(permanentColors -> permanentColors.stream()
                                .anyMatch(cardColors::contains));
            }
            case CardHasSourceChosenCardTypePredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent source = findPermanentByOriginalCardId(gameData, sourceCardId);
                CardType chosenType = source == null ? null : source.choicesFor(gainLink).cardType();
                yield chosenType != null
                        && gameQueryService.cardHasType(card, chosenType, gameData, cardOwnerId);
            }
            case CardHasNameChosenThisResolutionPredicate named -> {
                StackEntry resolving = resolving(gameData);
                if (resolving == null) {
                    yield false;
                }
                if (named.chosenByItsOwner()) {
                    UUID ownerId = cardOwnerId != null ? cardOwnerId : card.getOwnerId();
                    yield ownerId != null && resolving.getResolutionResults().outcome(StepKind.NAME).choices().stream()
                            .anyMatch(choice -> ownerId.equals(choice.chooserId()) && card.hasName(choice.option()));
                }
                String chosen = resolving.getChosenCardName();
                yield chosen != null && card.hasName(chosen);
            }
            case CardHasSourceChosenNamePredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent source = sourcePermanentId == null
                        ? null : gameQueryService.findPermanentById(gameData, sourcePermanentId);
                if (source == null) {
                    source = findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                if (source == null) {
                    source = sourcePermanentSnapshot;
                }
                String chosenName = source == null ? null : source.choicesFor(gainLink).name();
                yield chosenName != null && card.hasName(chosenName);
            }
            case CardSharesNameWithCardExiledWithSourcePredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent source = findSource(gameData, sourceCardId, sourcePermanentId);
                yield source != null && gameData.getCardsExiledWith(source.getId(), source.getCard()).stream()
                        .anyMatch(exiled -> CardNames.share(card, exiled));
            }
            case CardHasSourceChosenColorPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent source = findPermanentByOriginalCardId(gameData, sourceCardId);
                Set<CardColor> chosenColors = source == null ? Set.of() : source.choicesFor(gainLink).colors();
                // Any of the colors the source chose ("at least one of the chosen colors"), against the card's colors
                // as effects leave them, as CardColorPredicate reads them.
                yield !chosenColors.isEmpty() && gameQueryService.getEffectiveCardColors(gameData, card).stream()
                        .anyMatch(chosenColors::contains);
            }
            case CardKeywordPredicate p -> hasKeyword(gameData, card, cardOwnerId, p);
            case CardHasAwakenPredicate ignored ->
                    card.getCardText() != null && AWAKEN_ABILITY_PATTERN.matcher(card.getCardText()).find();
            case CardHasCascadePredicate ignored ->
                    card.getTriggerEffects(Triggers.youCastThisSpell()).stream().anyMatch(CascadeEffect.class::isInstance)
                            || gameData != null && cardOwnerId != null
                            && hasDelayedCascadeFor(gameData, card, cardOwnerId);
            case CardIsCommanderPredicate ignored ->
                    gameData != null && gameData.isCommander(card.getId());
            case CardIsSelfPredicate ignored ->
                    sourceCardId != null && card.getId().equals(sourceCardId);
            case CardColorPredicate p ->
                    cardColors(gameData, card).contains(p.color());
            case CardHasColorManaSymbolPredicate p -> {
                ManaCost manaCost = cardManaCost(gameData, card);
                yield manaCost != null && manaCost.countColorSymbols(p.color()) > 0;
            }
            case CardHasHybridManaPredicate ignored -> {
                ManaCost manaCost = cardManaCost(gameData, card);
                yield manaCost != null && manaCost.hasAnyHybridMana();
            }
            case CardDoesNotShareColorWithSourceControlledCreaturePredicate ignored ->
                    sharesNoColorWithSourceControllersCreatures(gameData, card, sourceCardId);
            case CardHasExactlyTwoColorsPredicate ignored ->
                    cardColors(gameData, card).size() == 2;
            case CardIdSetPredicate p -> p.cardIds().contains(card.getId())
                    && (p.graveyardVersions().isEmpty() || (gameData != null
                    && p.graveyardVersions().getOrDefault(card.getId(), -1L)
                    == gameData.graveyardEntryVersion(card.getId())));
            case CardHasExactlyNColorsPredicate p ->
                    cardColors(gameData, card).size() == p.colorCount();
            case CardInStartingDeckPredicate ignored -> gameData != null
                    && gameData.startingDeckCardIds.values().stream().anyMatch(ids -> ids.contains(card.getId()));
            case CardIsMulticoloredPredicate ignored ->
                    cardColors(gameData, card).size() >= 2;
            case CardIsColorlessPredicate ignored ->
                    cardColors(gameData, card).isEmpty();
            case CardIsDoubleFacedPredicate ignored ->
                    card.getBackFaceCard() != null
                            && (card.isModalDoubleFaced()
                            || card.hasType(CardType.BATTLE)
                            || card.getKeywords().contains(Keyword.TRANSFORM)
                            || card.getKeywords().contains(Keyword.DISTURB)
                            || card.getActivatedAbilities(Zone.BATTLEFIELD).stream().flatMap(ability -> ability.getEffects().stream())
                                    .anyMatch(CraftMaterialCost.class::isInstance));
            case PhyrexianManaPredicate ignored ->
                    cardManaCost(gameData, card) != null && cardManaCost(gameData, card).hasPhyrexianMana();
            case CardIsAuraPredicate ignored ->
                    card.isAura();
            case CardIsAuraEnchantCreaturePredicate ignored ->
                    isAuraEnchantingCreature(card);
            case CardHasFlashbackPredicate ignored ->
                    card.getCastingOption(FlashbackCast.class).isPresent()
                            || gameData != null && gameData.hasGrantedCardAbility(card.getId(), GrantedCardAbilityEffect.Ability.FLASHBACK);
            case CardHasUnearthPredicate ignored ->
                    gameData != null && gameQueryService.cardHasUnearthAbility(gameData, cardOwnerId, card);
            case CardHasXInManaCostPredicate ignored ->
                    cardManaCost(gameData, card) != null && cardManaCost(gameData, card).hasX();
            case CardHasAdventurePredicate ignored ->
                    card.getCastingOption(AdventureCast.class).isPresent();
            case CardHasMorphAbilityPredicate ignored ->
                    card.getMorphCost() != null && !card.getKeywords().contains(Keyword.DISGUISE);
            case CardHasDisturbPredicate ignored ->
                    card.getCastingOption(DisturbCast.class).isPresent();
            case CardHasCyclingPredicate ignored ->
                    hasCyclingAbility(card);
            case CardHasSuspendPredicate ignored ->
                    card.getActivatedAbilities(Zone.HAND).stream()
                            .anyMatch(ActivatedAbility::isSuspendsSourceFromHand);
            case CardHasEmbalmOrEternalizePredicate ignored ->
                    card.getActivatedAbilities(Zone.GRAVEYARD).stream()
                            .anyMatch(ActivatedAbility::isEmbalmOrEternalize);
            case CardHasForetellPredicate ignored ->
                    card.getCastingOption(ForetellCast.class).isPresent();
            case CardHasKickerPredicate ignored ->
                    KickerEffect.kicksWhenPaid(card)
                            || card.getCastingCosts().stream()
                            .filter(RepeatableAdditionalManaCost.class::isInstance)
                            .map(RepeatableAdditionalManaCost.class::cast)
                            .anyMatch(RepeatableAdditionalManaCost::multikicker);
            case CardHasManaAbilityPredicate ignored ->
                    hasTriggeredManaAbility(card)
                            || ManaAbilities.withIntrinsic(card).stream()
                            .anyMatch(AbilityActivationService::isManaAbility)
                            || card.getActivatedAbilities(Zone.GRAVEYARD).stream()
                            .anyMatch(AbilityActivationService::isManaAbility);
            case CardHasNonManaActivatedAbilityPredicate ignored ->
                    card.getActivatedAbilities().stream()
                            .anyMatch(ability -> !AbilityActivationService.isManaAbility(ability));
            case CardHasNoAbilitiesPredicate ignored ->
                    card.hasKeyword(Keyword.DEWORDED)
                            || (card.getCardText() == null && card.getKeywords().isEmpty());
            case CardIsPermanentPredicate ignored ->
                    card.getType() != null && card.getType().isPermanentType();
            case CardIsTokenPredicate ignored ->
                    card.isToken();
            case CardIsHistoricPredicate ignored ->
                    gameQueryService.cardHasType(card, CardType.ARTIFACT, gameData, cardOwnerId)
                            || cardSupertypes(gameData, card).contains(CardSupertype.LEGENDARY)
                            || card.getSubtypes().contains(CardSubtype.SAGA);
            case CardSupertypePredicate p ->
                    gameQueryService.cardHasSupertype(card, p.supertype(), gameData, cardOwnerId);
            case CardManaValueGreaterThanControllerHandSizePredicate ignored ->
                    gameData != null && cardOwnerId != null
                            && cardManaValue(gameData, card) > gameData.playerHands
                            .getOrDefault(cardOwnerId, List.of()).size();
            case CardManaValueEqualsControllerHandSizePredicate ignored ->
                    gameData != null && cardOwnerId != null
                            && cardManaValue(gameData, card) == gameData.playerHands
                            .getOrDefault(cardOwnerId, List.of()).size();
            case CardManaValueAtMostPermanentCardsInControllerGraveyardPredicate ignored ->
                    gameData != null && cardOwnerId != null
                            && cardManaValue(gameData, card) <= gameData.playerGraveyards
                            .getOrDefault(cardOwnerId, List.of()).stream()
                            .filter(graveyardCard -> !graveyardCard.isToken()
                                    && graveyardCard.getType().isPermanentType())
                            .count();
            case CardManaValueAtMostControlledLandsPredicate ignored ->
                    gameData != null && cardOwnerId != null
                            && cardManaValue(gameData, card) <= gameData.playerBattlefields
                            .getOrDefault(cardOwnerId, List.of()).stream()
                            .filter(permanent -> gameQueryService.isLand(gameData, permanent))
                            .count();
            case CardManaValueAtMostControlledTappedCreaturesPredicate ignored ->
                    gameData != null && cardOwnerId != null
                            && cardManaValue(gameData, card) <= gameData.playerBattlefields
                            .getOrDefault(cardOwnerId, List.of()).stream()
                            .filter(permanent -> permanent.isTapped()
                                    && gameQueryService.isCreature(gameData, permanent))
                            .count();
            case CardManaValueAtMostControlledCountPredicate p ->
                    manaValueIsAtMostControlledCount(gameData, card, cardOwnerId, p);
            case CardManaValueAtMostSourcePowerPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findSource(gameData, sourceCardId, sourcePermanentId);
                Integer sourcePower = sourcePower(gameData, sourcePermanent, sourcePermanentSnapshot,
                        sourcePowerAtTrigger, sourceCardId);
                yield sourcePower != null && cardManaValue(gameData, card) <= sourcePower;
            }
            case CardManaValueEqualsSourceCountersPredicate p -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findSource(gameData, sourceCardId, sourcePermanentId);
                if (sourcePermanent == null) {
                    sourcePermanent = sourcePermanentSnapshot;
                }
                yield sourcePermanent != null
                        && cardManaValue(gameData, card) == sourcePermanent.getCounterCount(p.counterType());
            }
            case CardManaValueAtMostSourceCountersPredicate p -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findSource(gameData, sourceCardId, sourcePermanentId);
                if (sourcePermanent == null) {
                    // "The number of ingenuity counters on Jhoira" once it left: as it last existed (CR 608.2h).
                    sourcePermanent = sourcePermanentSnapshot;
                }
                yield sourcePermanent != null
                        && cardManaValue(gameData, card) <= sourcePermanent.getCounterCount(p.counterType());
            }
            case CardManaValueEqualsSourceIntensityPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Card sourceCard = gameQueryService.findCardById(gameData, sourceCardId);
                yield sourceCard != null && cardManaValue(gameData, card) == gameData.getCardIntensity(sourceCard);
            }
            case CardManaValueGreaterThanSourceManaValuePredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Integer sourceManaValue = baseManaValueOfCardInAnyZone(gameData, sourceCardId);
                yield sourceManaValue != null && cardManaValue(gameData, card) > sourceManaValue;
            }
            case CardManaValueLessThanSourcePowerPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findSource(gameData, sourceCardId, sourcePermanentId);
                Integer sourcePower = sourcePower(gameData, sourcePermanent, sourcePermanentSnapshot,
                        sourcePowerAtTrigger, sourceCardId);
                yield sourcePower != null && cardManaValue(gameData, card) < sourcePower;
            }
            case CardManaValueLessThanSourceCountersPredicate p -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findSource(gameData, sourceCardId, sourcePermanentId);
                if (sourcePermanent == null) {
                    sourcePermanent = sourcePermanentSnapshot;
                }
                yield sourcePermanent != null
                        && cardManaValue(gameData, card) < sourcePermanent.getCounterCount(p.counterType());
            }
            case CardManaValueLessThanSourceLoyaltyPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                if (sourcePermanent == null) {
                    sourcePermanent = sourcePermanentSnapshot;
                }
                yield sourcePermanent != null
                        && cardManaValue(gameData, card) < sourcePermanent.getCounterCount(CounterType.LOYALTY);
            }
            case CardManaValueParityPredicate p -> {
                ManaCost manaCost = cardManaCost(gameData, card);
                if (xValue == null && manaCost != null && manaCost.hasX()) {
                    // A spell with X can choose either parity, so playability must not reject it
                    // before the player announces X.
                    yield false;
                }
                int manaValue = cardManaValue(gameData, card);
                if (xValue != null && manaCost != null && manaCost.hasX()) {
                    manaValue += xValue * Math.max(1, manaCost.getXSymbolCount());
                }
                yield p.parity().matches(manaValue);
            }
            case CardMaxManaValuePredicate p ->
                    cardManaValue(gameData, card) + (p.includeXValue() && xValue != null
                            && cardManaCost(gameData, card) != null
                            ? xValue * cardManaCost(gameData, card).getXSymbolCount() : 0)
                            <= p.maxManaValue();
            case CardGenericManaCostAtMostPredicate p -> {
                String costText = cardBaseManaCost(gameData, card);
                if (costText == null || costText.isBlank()) {
                    yield false;
                }
                ManaCost cost = cardManaCost(gameData, card);
                yield cost.getColoredCosts().isEmpty()
                        && !cost.hasHybridMana()
                        && !cost.hasPhyrexianMana()
                        && !cost.hasX()
                        && cost.getGenericCost() <= p.maxGenericCost();
            }
            case CardMaxManaValueXPredicate ignored ->
                    xValue == null || cardManaValue(gameData, card) <= xValue;
            case CardManaValueLessThanXPredicate ignored ->
                    xValue != null && cardManaValue(gameData, card) < xValue;
            case CardManaValueEqualsXPredicate ignored ->
                    xValue == null || cardManaValue(gameData, card) == xValue;
            case CardMinManaValuePredicate p ->
                    cardManaValue(gameData, card) + (p.includeXValue() && xValue != null
                            && cardManaCost(gameData, card) != null
                            ? xValue * cardManaCost(gameData, card).getXSymbolCount() : 0)
                            >= p.minManaValue();
            case CardPowerAtLeastPredicate p -> {
                Integer power = gameQueryService.getEffectiveCardPower(gameData, card);
                yield power != null && power >= p.minPower();
            }
            case CardPowerAtMostPredicate p -> {
                Integer power = gameQueryService.getEffectiveCardPower(gameData, card);
                yield power != null && power <= p.maxPower();
            }
            case CardPowerAtMostXPredicate ignored -> {
                Integer power = gameQueryService.getEffectiveCardPower(gameData, card);
                yield xValue != null && power != null && power <= xValue;
            }
            case CardPowerAtMostSourcePowerPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findSource(gameData, sourceCardId, sourcePermanentId);
                Integer sourcePower = sourcePower(gameData, sourcePermanent, sourcePermanentSnapshot,
                        sourcePowerAtTrigger, sourceCardId);
                Integer power = gameQueryService.getEffectiveCardPower(gameData, card);
                yield sourcePower != null && power != null && power <= sourcePower;
            }
            case CardPowerLessThanSourcePowerPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findSource(gameData, sourceCardId, sourcePermanentId);
                Integer sourcePower = sourcePower(gameData, sourcePermanent, sourcePermanentSnapshot,
                        sourcePowerAtTrigger, sourceCardId);
                Integer power = gameQueryService.getEffectiveCardPower(gameData, card);
                yield sourcePower != null && power != null && power < sourcePower;
            }
            case CardPowerToughnessTotalAtMostPredicate p -> {
                Integer power = gameQueryService.getEffectiveCardPower(gameData, card);
                Integer toughness = gameQueryService.getEffectiveCardToughness(gameData, card);
                yield power != null && toughness != null && power + toughness <= p.maxTotal();
            }
            case CardToughnessAtLeastPredicate p -> {
                Integer toughness = gameQueryService.getEffectiveCardToughness(gameData, card);
                yield toughness != null && toughness >= p.minToughness();
            }
            case CardToughnessAtMostPredicate p -> {
                Integer toughness = gameQueryService.getEffectiveCardToughness(gameData, card);
                yield toughness != null && toughness <= p.maxToughness();
            }
            case CardToughnessGreaterThanPowerPredicate ignored -> {
                Permanent onBattlefield = gameData == null || card == null
                        ? null : findPermanentByOriginalCardId(gameData, card.getId());
                if (onBattlefield != null) {
                    yield gameQueryService.getEffectiveToughness(gameData, onBattlefield)
                            > gameQueryService.getEffectivePower(gameData, onBattlefield);
                }
                Integer power = gameQueryService.getEffectiveCardPower(gameData, card);
                Integer toughness = gameQueryService.getEffectiveCardToughness(gameData, card);
                yield power != null && toughness != null && toughness > power;
            }
            case CardSharesCardTypeWithImprintedCardPredicate imprintedTypePredicate ->
                    sharesCardTypeWithImprintedCard(gameData, card, cardOwnerId, sourceCardId, sourcePermanentId,
                            imprintedTypePredicate);
            case CardSharesCreatureTypeWithControlledCreatureOrGraveyardPredicate ignored -> {
                if (gameData == null || cardOwnerId == null) {
                    yield false;
                }
                boolean sharesWithControlledCreature = gameQueryService
                        .cardSharesCreatureTypeWithControlledCreature(gameData, card, cardOwnerId);
                boolean sharesWithGraveyardCreature = gameData.playerGraveyards
                        .getOrDefault(cardOwnerId, List.of()).stream()
                        .filter(graveyardCard -> gameQueryService.cardHasType(
                                graveyardCard, CardType.CREATURE, gameData, graveyardCard.getOwnerId()))
                        .anyMatch(graveyardCard -> sharesCreatureType(
                                gameData, card, card.getOwnerId() != null ? card.getOwnerId() : cardOwnerId,
                                graveyardCard, graveyardCard.getOwnerId() != null
                                        ? graveyardCard.getOwnerId() : cardOwnerId));
                yield sharesWithControlledCreature || sharesWithGraveyardCreature;
            }
            case CardSharesCreatureTypeWithLibraryCreaturePredicate p ->
                    sharesCreatureTypeWithLibraryCreature(gameData, card, cardOwnerId, p);
            case CardSharesCreatureTypeWithCommanderPredicate ignored -> {
                if (gameData == null || cardOwnerId == null
                        || !gameQueryService.cardHasType(card, CardType.CREATURE, gameData, cardOwnerId)) {
                    yield false;
                }
                yield gameData.playerCommanders.getOrDefault(cardOwnerId, List.of()).stream()
                        .filter(commander -> gameQueryService.cardHasType(
                                commander, CardType.CREATURE, gameData,
                                commander.getOwnerId() != null ? commander.getOwnerId() : cardOwnerId))
                        .anyMatch(commander -> {
                            UUID cardOwner = card.getOwnerId() != null ? card.getOwnerId() : cardOwnerId;
                            // A commander on the battlefield is compared by its current creature types, so
                            // type-changing effects on it (Turn to Frog) count.
                            Permanent commanderPermanent = gameData.playerBattlefields.values().stream()
                                    .flatMap(List::stream)
                                    .filter(permanent -> gameData.commanderCardsOf(permanent).stream()
                                            .anyMatch(component -> component.getId().equals(commander.getId())))
                                    .findFirst().orElse(null);
                            if (commanderPermanent != null) {
                                return gameQueryService.shareCreatureType(gameData, commanderPermanent, card, cardOwner);
                            }
                            return sharesCreatureType(gameData, card, cardOwner, commander,
                                    commander.getOwnerId() != null ? commander.getOwnerId() : cardOwnerId);
                        });
            }
            case CardToughnessLessThanSourceToughnessPredicate ignored ->
                    toughnessIsLessThanSources(gameData, card, sourceCardId, sourcePermanentId,
                            sourcePermanentSnapshot);
            case CardHasAllCardNamesPredicate ignored -> card.hasAllCardNames();
            case CardNamedPredicate p ->
                    card.hasName(p.cardName());
            case CardSurveilledThisTurnPredicate ignored ->
                    gameData != null && cardOwnerId != null
                            && card != null
                            && LibraryHistory.surveilledIntoGraveyard(gameData.turnHistory(), cardOwnerId,
                            card.getId());
            case CardPutIntoHandThisTurnPredicate ignored ->
                    gameData != null && cardOwnerId != null && card != null
                            && (ZoneMoveHistory.stayedSinceArrival(gameData.turnHistory(), card.getId(), Zone.HAND,
                            move -> cardOwnerId.equals(move.ownerId()))
                            || ZoneMoveHistory.castSinceArrival(gameData.turnHistory(), card.getId(), Zone.HAND,
                            move -> cardOwnerId.equals(move.ownerId())));
            case CardPutIntoGraveyardFromBattlefieldThisTurnPredicate ignored ->
                    gameData != null && cardOwnerId != null && card != null
                            && com.github.laxika.magicalvibes.model.rules.DepartureHistory.cardIdsPutIntoGraveyardFromBattlefield(gameData.turnHistory())
                            .contains(card.getId());
            case CardMilledThisTurnPredicate ignored ->
                    gameData != null && cardOwnerId != null && card != null
                            && ZoneMoveHistory.stayedSinceArrival(gameData.turnHistory(), card.getId(), Zone.GRAVEYARD,
                            move -> cardOwnerId.equals(move.ownerId()) && move.cause() == ZoneChangeCause.MILL);
            case CardPutIntoGraveyardFromLibraryThisTurnPredicate ignored ->
                    gameData != null && cardOwnerId != null && card != null
                            && ZoneMoveHistory.stayedSinceArrival(gameData.turnHistory(), card.getId(), Zone.GRAVEYARD,
                            move -> cardOwnerId.equals(move.ownerId()) && move.from() == Zone.LIBRARY);
            case CardPutIntoGraveyardThisTurnPredicate ignored ->
                    gameData != null && cardOwnerId != null && card != null
                            && ZoneMoveHistory.stayedSinceArrival(gameData.turnHistory(), card.getId(), Zone.GRAVEYARD,
                            move -> cardOwnerId.equals(move.ownerId()));
            case CardPutIntoExileFromGraveyardThisTurnPredicate ignored ->
                    gameData != null && card != null && gameData.findExiledCard(card.getId()) != null
                            && ZoneMoveHistory.stayedSinceArrival(gameData.turnHistory(), card.getId(), Zone.EXILE,
                            move -> move.from() == Zone.GRAVEYARD);
            case CardPutIntoGraveyardFromNonBattlefieldThisTurnPredicate ignored ->
                    gameData != null && cardOwnerId != null && card != null
                            && ZoneMoveHistory.stayedSinceArrival(gameData.turnHistory(), card.getId(), Zone.GRAVEYARD,
                            move -> cardOwnerId.equals(move.ownerId()) && move.from() != Zone.BATTLEFIELD);
            case CardNameInControllerGraveyardPredicate ignored ->
                    gameData != null && cardOwnerId != null
                            && gameData.playerGraveyards.getOrDefault(cardOwnerId, List.of()).stream()
                            .anyMatch(graveyardCard -> CardNames.share(graveyardCard, card));
            case CardSharesNameWithAPermanentPredicate ignored ->
                    gameData != null && gameData.playerBattlefields.values().stream()
                            .flatMap(java.util.List::stream)
                            .anyMatch(perm -> CardNames.share(gameQueryService.namesOf(gameData, perm), CardNames.of(card)));
            case CardSharesNameWithSpellCastThisTurnPredicate ignored ->
                    gameData != null && gameData.orderedPlayerIds.stream()
                            .flatMap(playerId -> gameData.getSpellsCastThisTurn(playerId).stream())
                            .anyMatch(spell -> CardNames.share(card, spell));
            // Only the graveyard count that has the resolving entry knows the triggering spell (AmountEvaluationService).
            case CardSharesNameWithTriggeringSpellPredicate ignored -> false;
            // Bound to the resolving entry's triggering spell by AmountEvaluationService.bindTriggeringSpellCardTypes.
            case CardSharesCardTypeWithTriggeringSpellPredicate ignored -> false;
            case CardSharesNameWithTriggeringPermanentPredicate ignored -> false;
            case CardIsTriggeringCardPredicate ignored -> false;
            // Bound to the event's player and the card's owner by bindTriggeringPlayerOwner.
            case CardOwnedByTriggeringPlayerPredicate ignored -> false;
            // Bound to the judging entry's step results and the card by bindCardsThisWay.
            case CardThisWayPredicate ignored -> false;
            // Bound to the resolving entry's triggering spell by AmountEvaluationService.bindTriggeringSpellManaValue.
            case CardManaValueEqualsTriggeringSpellPredicate ignored -> false;
            // Bound to the event's value by the matchesCardPredicate overload that is given one (bindEventValue).
            case CardManaValueEqualsEventValuePredicate ignored -> false;
            // Bound to the spell's colors where its alternative cost is offered (bindSpellColors).
            case CardSharesColorWithSpellPredicate ignored -> false;
            case CardManaValueAtMostEventValuePredicate ignored -> false;
            // Bound to its amount by the handler that has the resolving entry (AmountEvaluationService.bindAmounts).
            case CardManaValueAtMostAmountPredicate ignored -> false;
            case CardColorCountEqualsAmountPredicate ignored -> false;
            // Bound to its cards' card types by the handler that has the resolving entry
            // (SubjectResolutionService.bindCardSubjects).
            case CardSharesCardTypeWithCardsPredicate ignored -> false;
            case CardSharesNameWithPermanentsPredicate ignored -> false;
            case CardSharesCardTypeWithPermanentsPredicate ignored -> false;
            case com.github.laxika.magicalvibes.model.filter.CardSharesColorWithPermanentsPredicate ignored -> false;
            case com.github.laxika.magicalvibes.model.filter.CardSharesCreatureTypeWithPermanentsPredicate ignored -> false;
            case com.github.laxika.magicalvibes.model.filter.CardSharesNameWithCardsPredicate ignored -> false;
            case com.github.laxika.magicalvibes.model.filter.CardIsAmongCardsPredicate ignored -> false;
            case com.github.laxika.magicalvibes.model.filter.CardHasGreatestManaValueAmongCardsPredicate ignored -> false;
            // Bound to the matching library cards by the search that has the resolving entry (SearchLibraryEffectHandler).
            case CardCouldEnchantPredicate ignored -> false;
            case CardSharesNameWithLegendaryControlledPermanentPredicate ignored -> {
                if (gameData == null || cardOwnerId == null
                        || !gameData.supertypesOf(card).contains(CardSupertype.LEGENDARY)) {
                    yield false;
                }
                List<Permanent> controlledBattlefield = gameData.playerBattlefields.get(cardOwnerId);
                yield controlledBattlefield != null
                        && controlledBattlefield.stream().anyMatch(permanent ->
                        gameQueryService.hasEffectiveSupertype(gameData, permanent, CardSupertype.LEGENDARY)
                                && CardNames.share(CardNames.of(card), gameQueryService.namesOf(gameData, permanent)));
            }
            case CardNotPredicate p ->
                    !matchesCardPredicateInternal(card, p.predicate(), sourceCardId, gameData, cardOwnerId,
                            sourcePermanentId, sourcePowerAtTrigger, xValue, sourcePermanentSnapshot, gainLink);
            case CardAllOfPredicate p ->
                    p.predicates().stream().allMatch(sub -> matchesCardPredicateInternal(
                            card, sub, sourceCardId, gameData, cardOwnerId,
                            sourcePermanentId, sourcePowerAtTrigger, xValue, sourcePermanentSnapshot, gainLink));
            case CardAnyOfPredicate p ->
                    p.predicates().stream().anyMatch(sub -> matchesCardPredicateInternal(
                            card, sub, sourceCardId, gameData, cardOwnerId,
                            sourcePermanentId, sourcePowerAtTrigger, xValue, sourcePermanentSnapshot, gainLink));
            case CardControllerDoesNotOwnPredicate ignored ->
                    card.getOwnerId() != null && cardOwnerId != null && !card.getOwnerId().equals(cardOwnerId);
            case CardDoesNotShareNameWithControlledRoomPredicate ignored ->
                    cardOwnerId != null && gameData != null
                            && gameData.playerBattlefields.getOrDefault(cardOwnerId, List.of()).stream()
                            .filter(permanent -> gameQueryService.hasEffectiveSubtype(
                                    gameData, permanent, CardSubtype.ROOM))
                            .noneMatch(room -> CardNames.share(RoomNameSupport.allDoorNames(card),
                                    gameQueryService.namesOf(gameData, room)));
            case CardDoesNotShareLandTypeWithControlledLandPredicate ignored -> {
                if (gameData == null || cardOwnerId == null) {
                    yield false;
                }
                Set<CardSubtype> cardLandTypes = gameQueryService.landTypesOf(card);
                yield gameData.playerBattlefields.getOrDefault(cardOwnerId, List.of()).stream()
                        .filter(permanent -> gameQueryService.isLand(gameData, permanent))
                        .map(permanent -> gameQueryService.effectiveLandTypes(gameData, permanent))
                        .noneMatch(landTypes -> landTypes.stream().anyMatch(cardLandTypes::contains));
            }
            case CardTruePredicate ignored ->
                    true;
        };
    }

    /**
     * {@link CardKeywordPredicate}: whether the card has the keyword, printed or granted to it where it is, or the
     * restricted hexproof the predicate describes.
     */
    private boolean hasKeyword(GameData gameData, Card card, UUID cardOwnerId, CardKeywordPredicate predicate) {
        if (predicate.restriction() != null) {
            return card.getStaticEffects().stream()
                    .filter(TargetingRestrictionEffect.class::isInstance)
                    .map(TargetingRestrictionEffect.class::cast)
                    .anyMatch(restriction -> restriction.hexproofLike()
                            && restriction.kind() == predicate.restriction().kind()
                            && restriction.opponentOnly() == predicate.restriction().opponentOnly()
                            && restriction.mode() == predicate.restriction().mode()
                            && restriction.colors().containsAll(predicate.restriction().colors())
                            && restriction.sourceCardTypes().containsAll(predicate.restriction().sourceCardTypes()));
        }
        boolean removed = gameData != null
                && gameData.perpetualCardRemovedKeywords
                .getOrDefault(card.getId(), java.util.Set.of())
                .contains(predicate.keyword());
        boolean granted = gameData != null
                && (gameData.perpetualCardKeywords
                .getOrDefault(card.getId(), java.util.Set.of())
                .contains(predicate.keyword()));
        if (predicate.keyword() == Keyword.CONVOKE && gameData != null
                && gameData.spellWasCastWithConvokeGrant(card.getId())) {
            granted = true;
        }
        if (predicate.keyword() == Keyword.CONVOKE && gameData != null && cardOwnerId != null
                && gameQueryService.hasSpellCastingAbilityGrant(gameData, cardOwnerId, card, Keyword.CONVOKE)) {
            granted = true;
        }
        if (predicate.keyword() == Keyword.MADNESS && gameData != null && cardOwnerId != null
                && gameQueryService.findGrantedMadnessCost(gameData, cardOwnerId, card).isPresent()) {
            granted = true;
        }
        if (predicate.keyword() == Keyword.FLASH && gameData != null && cardOwnerId != null
                && card.getFlashCastCondition() != null && card.getCardText() != null
                && card.getCardText().contains("has flash")) {
            // "This spell has flash as long as ..." is a static ability that grants the keyword;
            // "you may cast this spell as though it had flash" does not.
            granted |= conditionEvaluationService.isMet(gameData, card.getFlashCastCondition(),
                    ConditionContext.forCasting(cardOwnerId));
        }
        if (predicate.keyword() == Keyword.FLASH && gameData != null && cardOwnerId != null) {
            granted |= gameData.playerBattlefields.entrySet().stream()
                    .flatMap(battlefield -> battlefield.getValue().stream()
                            .filter(permanent -> !permanent.isFaceDown()
                                    && !gameQueryService.hasLostPrintedAbilities(gameData, permanent))
                            .flatMap(permanent -> permanent.getCard().getStaticEffects().stream()
                                    .filter(GrantFlashToCardTypeEffect.class::isInstance)
                                    .map(GrantFlashToCardTypeEffect.class::cast)
                                    .filter(grant -> grant.grantsKeyword()
                                            && (grant.appliesToAllPlayers() || battlefield.getKey().equals(cardOwnerId)))
                                    .filter(grant -> grant.filter() == null
                                            || matchesCardPredicate(card, grant.filter(), permanent.getCard().getId(),
                                            gameData, cardOwnerId))))
                    .findAny().isPresent();
        }
        return !removed && (card.getKeywords().contains(predicate.keyword()) || granted);
    }

    /**
     * {@link CardSharesCreatureTypeWithSourcePredicate}: only a creature or kindred card has creature types, and only
     * a source that is a creature is compared with.
     */
    private boolean sharesCreatureTypeWithSource(GameData gameData, Card card, UUID cardOwnerId, UUID sourceCardId,
                                                 UUID sourcePermanentId, Permanent sourcePermanentSnapshot) {
        if (gameData == null || !card.hasType(CardType.KINDRED)
                && !gameQueryService.cardHasType(card, CardType.CREATURE, gameData, cardOwnerId)) {
            return false;
        }
        Permanent source = sourcePermanentSnapshot;
        if (source == null) {
            source = sourcePermanentId != null
                    ? gameQueryService.findPermanentById(gameData, sourcePermanentId)
                    : sourceCardId == null ? null : findPermanentByOriginalCardId(gameData, sourceCardId);
        }
        return source != null && gameQueryService.isCreature(gameData, source)
                && gameQueryService.shareCreatureType(gameData, source, card,
                cardOwnerId != null ? cardOwnerId : card.getOwnerId());
    }

    /**
     * {@link CardHasSourceChosenSubtypePredicate}: the type chosen for the ability asking, also once its source left.
     */
    private boolean hasSourceChosenSubtype(GameData gameData, Card card, UUID cardOwnerId, UUID sourceCardId,
                                           UUID sourcePermanentId, Permanent sourcePermanentSnapshot, String gainLink,
                                           CardHasSourceChosenSubtypePredicate predicate) {
        if (gameData == null || sourceCardId == null) {
            return false;
        }
        Permanent source = findSource(gameData, sourceCardId, sourcePermanentId);
        if (source == null) {
            source = sourcePermanentSnapshot;
        }
        CardSubtype chosenSubtype = source == null ? null : source.choicesFor(gainLink).subtype();
        if (chosenSubtype == null || predicate.creatureOnly()
                && !gameQueryService.cardHasType(card, CardType.CREATURE, gameData, cardOwnerId)) {
            return false;
        }
        return gameQueryService.cardHasSubtype(card, chosenSubtype, gameData, cardOwnerId);
    }

    /**
     * {@link CardDoesNotShareColorWithSourceControlledCreaturePredicate}: compared with every creature the source's
     * controller controls.
     */
    private boolean sharesNoColorWithSourceControllersCreatures(GameData gameData, Card card, UUID sourceCardId) {
        if (gameData == null || sourceCardId == null) {
            return false;
        }
        Permanent source = findPermanentByOriginalCardId(gameData, sourceCardId);
        if (source == null) {
            return false;
        }
        UUID sourceControllerId = gameData.findControllerOf(source);
        if (sourceControllerId == null) {
            return false;
        }
        Set<CardColor> cardColors = gameQueryService.getEffectiveCardColors(gameData, card);
        List<Permanent> battlefield = gameData.playerBattlefields.get(sourceControllerId);
        return battlefield != null && battlefield.stream()
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                .map(permanent -> gameQueryService.getEffectiveColors(gameData, permanent))
                .noneMatch(creatureColors -> creatureColors.stream().anyMatch(cardColors::contains));
    }

    /**
     * {@link CardManaValueAtMostControlledCountPredicate}: the card's mana value against the count of its owner's
     * matching permanents.
     */
    private boolean manaValueIsAtMostControlledCount(GameData gameData, Card card, UUID cardOwnerId,
                                                     CardManaValueAtMostControlledCountPredicate predicate) {
        if (gameData == null || cardOwnerId == null) {
            return false;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(cardOwnerId);
        int matchingCount = 0;
        if (battlefield != null) {
            FilterContext context = new FilterContext(gameData, null, cardOwnerId, null, null);
            for (Permanent permanent : battlefield) {
                if (matchesPermanentPredicate(permanent, predicate.countFilter(), context)) {
                    matchingCount++;
                }
            }
        }
        return cardManaValue(gameData, card) <= matchingCount;
    }

    /**
     * {@link CardSharesCardTypeWithImprintedCardPredicate}: compared with the card imprinted on the source, or with
     * every card still exiled with it when an imprint is required.
     */
    private boolean sharesCardTypeWithImprintedCard(GameData gameData, Card card, UUID cardOwnerId, UUID sourceCardId,
                                                    UUID sourcePermanentId,
                                                    CardSharesCardTypeWithImprintedCardPredicate imprintedTypePredicate) {
        if (gameData == null || sourceCardId == null) {
            return !imprintedTypePredicate.requireImprintedCard();
        }
        if (imprintedTypePredicate.requireImprintedCard()) {
            Permanent source = findSource(gameData, sourceCardId, sourcePermanentId);
            UUID linkedSourceId = sourcePermanentId != null ? sourcePermanentId
                    : source == null ? null : source.getId();
            if (linkedSourceId != null) {
                // Every card still exiled with the permanent by its abilities' copy effect (CR 707.7; one that
                // left the battlefield: every card exiled with it), and the recorded imprint while it is still
                // exiled (the pointer is cleared as a permanent enters, so it never names an older object's).
                List<Card> exiledWith = source != null
                        ? gameData.getCardsExiledWith(linkedSourceId, source.getCard())
                        : gameData.getCardsExiledByPermanent(linkedSourceId);
                Card recorded = imprintedOn(gameData, sourceCardId);
                if (recorded != null && gameData.findExiledCard(recorded.getId()) != null
                        && exiledWith.stream().noneMatch(exiled -> exiled.getId().equals(recorded.getId()))) {
                    exiledWith.add(recorded);
                }
                return exiledWith.stream()
                        .anyMatch(exiled -> java.util.Arrays.stream(CardType.values())
                                .anyMatch(type -> gameQueryService.cardHasType(card, type, gameData, cardOwnerId)
                                        && gameQueryService.cardHasType(exiled, type, gameData,
                                        exiled.getOwnerId())));
            }
        }
        Card imprintedCard = imprintedOn(gameData, sourceCardId);
        if (imprintedCard == null || imprintedTypePredicate.requireImprintedCard()
                && gameData.findExiledCard(imprintedCard.getId()) == null) {
            return !imprintedTypePredicate.requireImprintedCard();
        }
        return java.util.Arrays.stream(CardType.values())
            .anyMatch(type -> gameQueryService.cardHasType(card, type, gameData, cardOwnerId)
                    && gameQueryService.cardHasType(imprintedCard, type, gameData,
                    imprintedCard.getOwnerId()));
    }

    /**
     * {@link CardSharesCreatureTypeWithLibraryCreaturePredicate}: compared with the creature cards in the library, or
     * only with the creature type most of them have.
     */
    private boolean sharesCreatureTypeWithLibraryCreature(GameData gameData, Card card, UUID cardOwnerId,
                                                          CardSharesCreatureTypeWithLibraryCreaturePredicate predicate) {
        if (gameData == null || cardOwnerId == null
                || !gameQueryService.cardHasType(card, CardType.CREATURE, gameData, cardOwnerId)) {
            return false;
        }
        UUID cardOwner = card.getOwnerId() != null ? card.getOwnerId() : cardOwnerId;
        if (predicate.mostPrevalentOnly()) {
            return !java.util.Collections.disjoint(gameQueryService.getCardCreatureTypes(card, gameData, cardOwner),
                    gameQueryService.mostPrevalentCreatureTypesInLibrary(gameData, cardOwnerId));
        }
        return gameData.playerDecks.getOrDefault(cardOwnerId, List.of()).stream()
                .filter(libraryCard -> gameQueryService.cardHasType(
                        libraryCard, CardType.CREATURE, gameData,
                        libraryCard.getOwnerId() != null ? libraryCard.getOwnerId() : cardOwnerId))
                .anyMatch(libraryCard -> sharesCreatureType(
                        gameData, card, cardOwner, libraryCard,
                        libraryCard.getOwnerId() != null ? libraryCard.getOwnerId() : cardOwnerId));
    }

    /**
     * {@link CardToughnessLessThanSourceToughnessPredicate}: against the source's toughness as it is, or as it last
     * existed on the battlefield.
     */
    private boolean toughnessIsLessThanSources(GameData gameData, Card card, UUID sourceCardId, UUID sourcePermanentId,
                                               Permanent sourcePermanentSnapshot) {
        if (gameData == null || sourceCardId == null || card.getToughness() == null) {
            return false;
        }
        Permanent source = findSource(gameData, sourceCardId, sourcePermanentId);
        if (source != null) {
            return card.getToughness() < gameQueryService.getEffectiveToughness(gameData, source);
        }
        // The source left the battlefield: use its last known toughness (CR 113.7a).
        Integer lastKnownToughness = sourcePermanentSnapshot == null ? null
                : sourcePermanentSnapshot.getLastKnownToughness() != null
                ? sourcePermanentSnapshot.getLastKnownToughness()
                : gameQueryService.ownToughness(gameData, sourcePermanentSnapshot);
        return lastKnownToughness != null && card.getToughness() < lastKnownToughness;
    }

    private boolean sharesCreatureType(GameData gameData, Card first, UUID firstOwnerId,
                                       Card second, UUID secondOwnerId) {
        return !java.util.Collections.disjoint(gameQueryService.getCardCreatureTypes(first, gameData, firstOwnerId),
                gameQueryService.getCardCreatureTypes(second, gameData, secondOwnerId));
    }

    // --- Permanent predicate matching ---

    /**
     * Tests whether a permanent satisfies the given {@link PermanentPredicate},
     * using game data for keyword/stat resolution.
     *
     * @see #matchesPermanentPredicate(Permanent, PermanentPredicate, FilterContext)
     */
    public boolean matchesPermanentPredicate(GameData gameData, Permanent permanent, PermanentPredicate predicate) {
        return matchesPermanentPredicate(permanent, predicate, FilterContext.of(gameData));
    }

    /** A departed permanent's own power, for a last-known read that recorded none: see
     *  {@link GameQueryService#ownPower(GameData, Permanent)}. */
    public int ownPower(GameData gameData, Permanent permanent) {
        return gameQueryService.ownPower(gameData, permanent);
    }

    /**
     * Tests whether a permanent satisfies the given {@link PermanentPredicate}. Supports
     * composite predicates (all-of, any-of, not) and leaf predicates for card type, subtype,
     * keyword, color, tapped/attacking/blocking status, token status, power threshold, and
     * source identity. When a {@link FilterContext} is provided, keyword and power checks
     * include static bonuses; otherwise they use only intrinsic values.
     *
     * @param permanent     the permanent to test
     * @param predicate     the predicate to evaluate, or {@code null} (never matches)
     * @param filterContext context providing game data, source card ID, and source controller ID
     * @return {@code true} if the permanent matches the predicate
     */
    public boolean matchesPermanentPredicate(Permanent permanent,
                                             PermanentPredicate predicate,
                                             FilterContext filterContext) {
        if (predicate == null) return false;
        // The family most often asked about comes first, as a switch tries its cases in order.
        return switch (predicate) {
            case PermanentCharacteristicPredicate p -> matchesCharacteristicPredicate(permanent, p, filterContext);
            case CombinedPermanentPredicate p -> matchesCombinedPredicate(permanent, p, filterContext);
            case PermanentRelationPredicate p -> matchesRelationPredicate(permanent, p, filterContext);
            case PermanentStatePredicate p -> matchesStatePredicate(permanent, p, filterContext);
            case PermanentCombatPredicate p -> matchesCombatPredicate(permanent, p, filterContext);
            case PermanentPowerToughnessPredicate p -> matchesPowerToughnessPredicate(permanent, p, filterContext);
            case PermanentManaValuePredicate p -> matchesManaValuePredicate(permanent, p, filterContext);
            case PermanentHistoryPredicate p -> matchesHistoryPredicate(permanent, p, filterContext);
        };
    }

    private boolean matchesCombinedPredicate(Permanent permanent, CombinedPermanentPredicate predicate,
                                             FilterContext filterContext) {
        return switch (predicate) {
            case PermanentAnyOfPredicate anyOfPredicate -> {
                for (PermanentPredicate nested : anyOfPredicate.predicates()) {
                    if (matchesPermanentPredicate(permanent, nested, filterContext)) {
                        yield true;
                    }
                }
                yield false;
            }
            case PermanentAllOfPredicate allOfPredicate -> {
                for (PermanentPredicate nested : allOfPredicate.predicates()) {
                    if (!matchesPermanentPredicate(permanent, nested, filterContext)) {
                        yield false;
                    }
                }
                yield true;
            }
            case PermanentNotPredicate notPredicate ->
                    !matchesPermanentPredicate(permanent, notPredicate.predicate(), filterContext);
            case PermanentTruePredicate ignored ->
                    true;
        };
    }

    private boolean matchesPowerToughnessPredicate(Permanent permanent, PermanentPowerToughnessPredicate predicate,
                                                   FilterContext filterContext) {
        GameData gameData = filterContext != null ? filterContext.gameData() : null;
        UUID sourceCardId = filterContext != null ? filterContext.sourceCardId() : null;
        UUID sourceControllerId = filterContext != null ? filterContext.sourceControllerId() : null;
        return switch (predicate) {
            case PermanentBasePowerAtMostPredicate basePowerAtMostPredicate -> {
                CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
                int basePower;
                if (layered != null) {
                    basePower = layered.getBasePower();
                } else if (gameData == null) {
                    basePower = permanent.getBasePower();
                } else {
                    GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonus(gameData, permanent);
                    basePower = bonus.basePTOverridden()
                            ? bonus.basePowerOverride() : permanent.getBasePower();
                }
                yield basePower <= basePowerAtMostPredicate.maxPower();
            }
            case PermanentBasePowerToughnessPredicate baseStats -> {
                CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
                if (layered != null) {
                    yield layered.getBasePower() == baseStats.power()
                            && layered.getBaseToughness() == baseStats.toughness();
                }
                if (gameData == null) {
                    yield permanent.getBasePower() == baseStats.power()
                            && permanent.getBaseToughness() == baseStats.toughness();
                }
                GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonus(gameData, permanent);
                int basePower = bonus.basePTOverridden()
                        ? bonus.basePowerOverride() : permanent.getBasePower();
                int baseToughness = bonus.basePTOverridden()
                        ? bonus.baseToughnessOverride() : permanent.getBaseToughness();
                yield basePower == baseStats.power() && baseToughness == baseStats.toughness();
            }
            case PermanentBaseToughnessAtMostPredicate baseToughnessAtMostPredicate -> {
                CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
                int baseToughness;
                if (layered != null) {
                    baseToughness = layered.getBaseToughness();
                } else if (gameData == null) {
                    baseToughness = permanent.getBaseToughness();
                } else {
                    GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonus(gameData, permanent);
                    baseToughness = bonus.basePTOverridden()
                            ? bonus.baseToughnessOverride() : permanent.getBaseToughness();
                }
                yield baseToughness <= baseToughnessAtMostPredicate.maxToughness();
            }
            // The null-GameData branches of the P/T leaves are the recursion-safe path taken
            // from inside the layered pass. They no longer read the permanent's printed numbers:
            // powerForStaticFilter answers with the layered value wherever that is reachable
            // without re-entering the assembly (see GameQueryService#powerForStaticFilter).
            case PermanentPowerAtMostPredicate powerAtMostPredicate -> {
                if (gameData == null) {
                    yield gameQueryService.powerForStaticFilter(permanent) <= powerAtMostPredicate.maxPower();
                }
                int power = permanent.getLastKnownPower() != null
                        && gameQueryService.findPermanentById(gameData, permanent.getId()) == null
                        ? permanent.getLastKnownPower() : gameQueryService.getEffectivePower(gameData, permanent);
                yield power <= powerAtMostPredicate.maxPower();
            }
            case PermanentPowerToughnessTotalAtMostPredicate totalPredicate -> {
                int power = gameData == null
                        ? gameQueryService.powerForStaticFilter(permanent)
                        : gameQueryService.getEffectivePower(gameData, permanent);
                int toughness = gameData == null
                        ? gameQueryService.toughnessForStaticFilter(permanent)
                        : gameQueryService.getEffectiveToughness(gameData, permanent);
                yield power + toughness <= totalPredicate.maxTotal();
            }
            case PermanentPowerAtMostXPredicate ignored -> {
                int xVal = filterContext != null && filterContext.xValue() != null ? filterContext.xValue() : 0;
                if (gameData == null) {
                    yield gameQueryService.powerForStaticFilter(permanent) <= xVal;
                }
                yield gameQueryService.getEffectivePower(gameData, permanent) <= xVal;
            }
            case PermanentPowerAtMostTriggeringPermanentPowerPredicate ignored -> {
                if (gameData == null || filterContext == null) {
                    yield false;
                }
                UUID triggeringPermanentId = filterContext.triggeringPermanentId();
                Permanent trackedPermanent = liveTriggeringPermanent(filterContext);
                if (trackedPermanent == null && triggeringPermanentId != null) {
                    trackedPermanent = gameData.turnRecords.departedPermanentSnapshots.values().stream()
                            .filter(snapshot -> snapshot.getId().equals(triggeringPermanentId))
                            .findFirst().orElse(null);
                }
                if (trackedPermanent == null) {
                    trackedPermanent = filterContext.triggeringPermanentSnapshot();
                }
                yield trackedPermanent != null
                        && gameQueryService.getEffectivePower(gameData, permanent)
                        <= gameQueryService.getEffectivePower(gameData, trackedPermanent);
            }
            case PermanentPowerLessThanXPredicate ignored -> {
                int xVal = filterContext != null && filterContext.xValue() != null ? filterContext.xValue() : 0;
                if (gameData == null) {
                    yield gameQueryService.powerForStaticFilter(permanent) < xVal;
                }
                yield gameQueryService.getEffectivePower(gameData, permanent) < xVal;
            }
            case PermanentPowerLessThanControllerGraveyardCountPredicate ignored -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                int graveyardCount = gameData.playerGraveyards
                        .getOrDefault(sourceControllerId, List.of())
                        .size();
                yield gameQueryService.getEffectivePower(gameData, permanent) < graveyardCount;
            }
            case PermanentPowerLessThanSourceControllerHandSizePredicate ignored -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                int handSize = gameData.playerHands
                        .getOrDefault(sourceControllerId, List.of())
                        .size();
                yield gameQueryService.getEffectivePower(gameData, permanent) < handSize;
            }
            case PermanentPowerAtMostControlledCreatureCountPredicate ignored -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                int creatureCount = 0;
                if (controllerBattlefield != null) {
                    for (Permanent p : controllerBattlefield) {
                        if (gameQueryService.isCreature(gameData, p)) {
                            creatureCount += CreatureCountSupport.creatureCount(gameData, p, gameQueryService);
                        }
                    }
                }
                yield gameQueryService.getEffectivePower(gameData, permanent) <= creatureCount;
            }
            case PermanentPowerAtMostControlledCountPredicate countPredicate -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                int matchingCount = 0;
                if (controllerBattlefield != null) {
                    for (Permanent controlledPermanent : controllerBattlefield) {
                        if (matchesPermanentPredicate(controlledPermanent, countPredicate.countFilter(), filterContext)) {
                            matchingCount += CreatureCountSupport.countsCreatures(countPredicate.countFilter())
                                    ? CreatureCountSupport.creatureCount(gameData, controlledPermanent, gameQueryService) : 1;
                        }
                    }
                }
                yield gameQueryService.getEffectivePower(gameData, permanent) <= matchingCount;
            }
            case PermanentPowerAtMostControlledCreatureCountersPredicate countersPredicate -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                int counterCount = 0;
                if (controllerBattlefield != null) {
                    for (Permanent controlledPermanent : controllerBattlefield) {
                        if (gameQueryService.isCreature(gameData, controlledPermanent)) {
                            counterCount += controlledPermanent.getCounterCount(countersPredicate.counterType());
                        }
                    }
                }
                yield gameQueryService.getEffectivePower(gameData, permanent) <= counterCount;
            }
            case PermanentPowerGreaterThanActivePlayerHandSizePredicate ignored -> {
                if (gameData == null || gameData.activePlayerId == null) {
                    yield false;
                }
                List<Card> activePlayerHand = gameData.playerHands.get(gameData.activePlayerId);
                int handSize = activePlayerHand == null ? 0 : activePlayerHand.size();
                yield gameQueryService.getEffectivePower(gameData, permanent) > handSize;
            }
            case PermanentPowerGreaterThanSourceControllerHandSizePredicate ignored -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                int handSize = gameData.playerHands
                        .getOrDefault(sourceControllerId, List.of())
                        .size();
                yield gameQueryService.getEffectivePower(gameData, permanent) > handSize;
            }
            case PermanentPowerGreaterThanBasePowerPredicate ignored -> {
                CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
                if (gameData == null) {
                    yield layered != null
                            ? layered.getEffectivePower() > layered.getBasePower()
                            : gameQueryService.powerForStaticFilter(permanent) > permanent.getBasePower();
                }
                GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonus(gameData, permanent);
                int basePower = bonus.basePTOverridden()
                        ? bonus.basePowerOverride()
                        : permanent.getBasePower();
                yield gameQueryService.getEffectivePower(gameData, permanent) > basePower;
            }
            case PermanentPowerDifferentFromBasePowerPredicate ignored -> {
                if (permanent.getLastKnownPower() != null) {
                    yield permanent.getLastKnownPower() != permanent.getBasePower();
                }
                CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
                if (gameData == null) {
                    yield layered != null
                            ? layered.getEffectivePower() != layered.getBasePower()
                            : gameQueryService.powerForStaticFilter(permanent) != permanent.getBasePower();
                }
                GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonus(gameData, permanent);
                int basePower = bonus.basePTOverridden()
                        ? bonus.basePowerOverride()
                        : permanent.getBasePower();
                yield gameQueryService.getEffectivePower(gameData, permanent) != basePower;
            }
            case PermanentBasePowerEqualsPredicate basePowerEqualsPredicate -> {
                CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
                if (layered != null) {
                    yield layered.getBasePower() == basePowerEqualsPredicate.basePower();
                }
                if (gameData == null) {
                    yield permanent.getBasePower() == basePowerEqualsPredicate.basePower();
                }
                GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonus(gameData, permanent);
                int basePower = bonus.basePTOverridden()
                        ? bonus.basePowerOverride()
                        : permanent.getBasePower();
                yield basePower == basePowerEqualsPredicate.basePower();
            }
            case PermanentBaseToughnessEqualsPredicate baseToughnessEqualsPredicate -> {
                CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
                if (layered != null) {
                    yield layered.getBaseToughness() == baseToughnessEqualsPredicate.baseToughness();
                }
                if (gameData == null) {
                    yield permanent.getBaseToughness() == baseToughnessEqualsPredicate.baseToughness();
                }
                GameQueryService.StaticBonus bonus = gameQueryService.computeStaticBonus(gameData, permanent);
                int baseToughness = bonus.basePTOverridden()
                        ? bonus.baseToughnessOverride() : permanent.getBaseToughness();
                yield baseToughness == baseToughnessEqualsPredicate.baseToughness();
            }
            case PermanentPowerAtMostControlledSubtypeCountPredicate subtypeCountPredicate -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                int subtypeCount = 0;
                if (controllerBattlefield != null) {
                    PermanentHasSubtypePredicate subtypePredicate =
                            new PermanentHasSubtypePredicate(subtypeCountPredicate.subtype());
                    for (Permanent p : controllerBattlefield) {
                        if (matchesPermanentPredicate(gameData, p, subtypePredicate)) {
                            subtypeCount++;
                        }
                    }
                }
                yield gameQueryService.getEffectivePower(gameData, permanent) <= subtypeCount;
            }
            case PermanentPowerAtMostSubtypeCountPredicate subtypeCountPredicate -> {
                if (gameData == null) {
                    yield false;
                }
                PermanentHasSubtypePredicate subtypePredicate =
                        new PermanentHasSubtypePredicate(subtypeCountPredicate.subtype());
                int subtypeCount = 0;
                for (UUID playerId : gameData.orderedPlayerIds) {
                    List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
                    if (battlefield != null) {
                        for (Permanent battlefieldPermanent : battlefield) {
                            if (matchesPermanentPredicate(battlefieldPermanent, subtypePredicate, filterContext)) {
                                subtypeCount++;
                            }
                        }
                    }
                }
                yield gameQueryService.getEffectivePower(gameData, permanent) <= subtypeCount;
            }
            case PermanentToughnessAtMostControlledSubtypeCountPredicate countPredicate -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                int subtypeCount = 0;
                if (controllerBattlefield != null) {
                    PermanentHasSubtypePredicate subtypePredicate =
                            new PermanentHasSubtypePredicate(countPredicate.subtype());
                    for (Permanent controlledPermanent : controllerBattlefield) {
                        if (matchesPermanentPredicate(gameData, controlledPermanent, subtypePredicate)) {
                            subtypeCount++;
                        }
                    }
                }
                yield gameQueryService.getEffectiveToughness(gameData, permanent) <= subtypeCount;
            }
            case PermanentToughnessLessThanBasicLandTypesAmongControlledLandsPredicate ignored -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                Set<CardSubtype> basicLandTypes = EnumSet.noneOf(CardSubtype.class);
                if (controllerBattlefield != null) {
                    for (Permanent controlledPermanent : controllerBattlefield) {
                        if (controlledPermanent.getCard().hasType(CardType.LAND)) {
                            basicLandTypes.addAll(gameQueryService.effectiveBasicLandTypes(
                                    gameData, controlledPermanent));
                        }
                    }
                }
                yield gameQueryService.getEffectiveToughness(gameData, permanent) < basicLandTypes.size();
            }
            case PermanentPowerAtLeastPredicate powerAtLeastPredicate -> {
                if (gameData == null) {
                    yield gameQueryService.powerForStaticFilter(permanent) >= powerAtLeastPredicate.minPower();
                }
                int power = permanent.getLastKnownPower() != null
                        && gameQueryService.findPermanentById(gameData, permanent.getId()) == null
                        ? permanent.getLastKnownPower() : gameQueryService.getEffectivePower(gameData, permanent);
                yield power >= powerAtLeastPredicate.minPower();
            }
            case PermanentPowerToughnessTotalAtLeastPredicate totalAtLeastPredicate -> {
                int total = gameData == null
                        ? gameQueryService.powerForStaticFilter(permanent)
                                + gameQueryService.toughnessForStaticFilter(permanent)
                        : gameQueryService.getEffectivePower(gameData, permanent)
                                + gameQueryService.getEffectiveToughness(gameData, permanent);
                yield total >= totalAtLeastPredicate.minTotal();
            }
            case PermanentPowerAtLeastSourceControllerLifeTotalPredicate ignored -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                yield gameQueryService.getEffectivePower(gameData, permanent)
                        >= gameData.getLife(sourceControllerId);
            }
            case PermanentToughnessAtMostPredicate toughnessAtMostPredicate -> {
                if (gameData == null) {
                    yield gameQueryService.toughnessForStaticFilter(permanent) <= toughnessAtMostPredicate.maxToughness();
                }
                // A permanent that has left the battlefield keeps the toughness it last had there,
                // static bonuses from its controller's permanents included (CR 603.10a).
                if (permanent.getLastKnownToughness() != null
                        && gameQueryService.findPermanentById(gameData, permanent.getId()) == null) {
                    yield permanent.getLastKnownToughness() <= toughnessAtMostPredicate.maxToughness();
                }
                yield gameQueryService.getEffectiveToughness(gameData, permanent) <= toughnessAtMostPredicate.maxToughness();
            }
            case PermanentToughnessAtMostXPredicate ignored -> {
                int xVal = filterContext != null && filterContext.xValue() != null ? filterContext.xValue() : 0;
                if (gameData == null) {
                    yield gameQueryService.toughnessForStaticFilter(permanent) <= xVal;
                }
                yield gameQueryService.getEffectiveToughness(gameData, permanent) <= xVal;
            }
            case PermanentToughnessAtMostXWhenMadnessOtherwisePredicate madnessPredicate -> {
                int maxToughness = filterContext != null && filterContext.madness()
                        ? filterContext.xValue() != null ? filterContext.xValue() : 0
                        : madnessPredicate.normalMaxToughness();
                if (gameData == null) {
                    yield gameQueryService.toughnessForStaticFilter(permanent) <= maxToughness;
                }
                yield gameQueryService.getEffectiveToughness(gameData, permanent) <= maxToughness;
            }
            case PermanentToughnessAtLeastPredicate toughnessAtLeastPredicate -> {
                if (gameData == null) {
                    yield gameQueryService.toughnessForStaticFilter(permanent) >= toughnessAtLeastPredicate.minToughness();
                }
                yield gameQueryService.getEffectiveToughness(gameData, permanent) >= toughnessAtLeastPredicate.minToughness();
            }
            case PermanentPowerEqualsToughnessPredicate ignored -> {
                if (gameData == null) {
                    yield gameQueryService.powerForStaticFilter(permanent)
                            == gameQueryService.toughnessForStaticFilter(permanent);
                }
                yield gameQueryService.getEffectivePower(gameData, permanent)
                        == gameQueryService.getEffectiveToughness(gameData, permanent);
            }
            case PermanentToughnessGreaterThanPowerPredicate ignored -> {
                if (gameData == null) {
                    yield gameQueryService.toughnessForStaticFilter(permanent)
                            > gameQueryService.powerForStaticFilter(permanent);
                }
                yield gameQueryService.getEffectiveToughness(gameData, permanent)
                        > gameQueryService.getEffectivePower(gameData, permanent);
            }
            case PermanentPowerLessThanTargetPredicate ignored -> false;
            // Bound to its amount by its reader (AmountEvaluationService.bindAmounts).
            case com.github.laxika.magicalvibes.model.filter.PermanentStatAmountPredicate ignored -> false;
            case PermanentToughnessLessThanSourcePowerPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                if (sourcePermanent == null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                if (sourcePermanent == null) {
                    yield false;
                }
                int sourcePower = sourcePower(gameData, sourcePermanent);
                int targetToughness = gameQueryService.getEffectiveToughness(gameData, permanent);
                yield targetToughness < sourcePower;
            }
            case PermanentPowerAtMostSourceCountersPredicate countersPredicate -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                // CR 608.2b: the source is sacrificed to pay the ability's cost, so at the
                // resolution-time re-check its last known information supplies the counter count.
                Permanent sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                if (sourcePermanent == null && filterContext != null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                if (sourcePermanent == null) {
                    yield false;
                }
                int counters = sourcePermanent.getCounterCount(countersPredicate.counterType());
                yield gameQueryService.getEffectivePower(gameData, permanent) <= counters;
            }
            case PermanentPowerAtMostSourcePowerPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                // "target creature with power <= this creature's power" (Earthshaker Khenra). When the
                // source is already on the battlefield (e.g. the 4/4 Eternalize token choosing its
                // target at trigger time), use its effective power. Once the source has left the
                // battlefield (e.g. a bounced token), its last known information supplies the power.
                // During cast-time ETB validation the source isn't a permanent yet, so fall back to the
                // source card's base power.
                Permanent sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                boolean sourceIsLive = sourcePermanent != null
                        && (filterContext == null || filterContext.sourcePermanentSnapshot() == null
                        || sourcePermanent.getId().equals(filterContext.sourcePermanentSnapshot().getId()));
                if (!sourceIsLive && filterContext != null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                Integer sourcePower = sourcePermanent != null
                        ? Integer.valueOf(sourcePower(gameData, sourcePermanent))
                        : basePowerOfCardInAnyZone(gameData, sourceCardId);
                if (sourcePower == null) {
                    yield false;
                }
                int targetPower = gameQueryService.getEffectivePower(gameData, permanent);
                yield targetPower <= sourcePower;
            }
            case PermanentPowerLessThanSourcePowerPredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                boolean sourceIsLive = sourcePermanent != null
                        && (filterContext == null || filterContext.sourcePermanentSnapshot() == null
                        || sourcePermanent.getId().equals(filterContext.sourcePermanentSnapshot().getId()));
                if (!sourceIsLive && filterContext != null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                Integer sourcePower = sourcePermanent != null
                        ? Integer.valueOf(sourcePower(gameData, sourcePermanent))
                        : basePowerOfCardInAnyZone(gameData, sourceCardId);
                if (sourcePower == null) {
                    yield false;
                }
                int targetPower = gameQueryService.getEffectivePower(gameData, permanent);
                yield targetPower < sourcePower;
            }
            case PermanentHasGreatestPowerAmongAllCreaturesPredicate ignored ->
                    gameQueryService.hasGreatestPowerAmongAllCreatures(gameData, permanent);
            case PermanentHasGreatestPowerAmongControllerCreaturesPredicate ignored -> {
                if (gameData == null || !gameQueryService.isCreature(gameData, permanent)) {
                    yield false;
                }
                UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
                if (controllerId == null) {
                    controllerId = gameData.controllerAsItLeft(permanent.getId());
                }
                if (controllerId == null && filterContext != null
                        && permanent.getId().equals(filterContext.triggeringPermanentId())) {
                    // A creature that died, as a death trigger's filter sees it: its last-known controller.
                    controllerId = filterContext.triggeringPermanentControllerId();
                }
                if (controllerId == null) {
                    controllerId = sourceControllerId;
                }
                List<Permanent> controllerBattlefield = controllerId == null
                        ? null
                        : gameData.playerBattlefields.get(controllerId);
                if (controllerBattlefield == null) {
                    yield false;
                }
                DepartureSnapshot own = gameData.leavingTogether.get(permanent.getId());
                int ownPower = own != null && own.creature()
                        ? own.power() : gameQueryService.getEffectivePower(gameData, permanent);
                int maxPower = Math.max(ownPower,
                        controllerBattlefield.stream()
                        .filter(p -> gameQueryService.isCreature(gameData, p))
                        .mapToInt(p -> gameQueryService.getEffectivePower(gameData, p))
                        .max().orElse(Integer.MIN_VALUE));
                UUID powerControllerId = controllerId;
                for (DepartureSnapshot leaving : gameData.leavingTogether.values()) {
                    if (leaving.creature() && powerControllerId.equals(leaving.controllerId())) {
                        maxPower = Math.max(maxPower, leaving.power());
                    }
                }
                yield ownPower == maxPower;
            }
            case PermanentHasLeastPowerAmongAllCreaturesPredicate ignored ->
                    gameQueryService.hasLeastPowerAmongAllCreatures(gameData, permanent);
            case PermanentHasLeastPowerAmongControllerCreaturesPredicate ignored -> {
                if (gameData == null || !gameQueryService.isCreature(gameData, permanent)) {
                    yield false;
                }
                UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
                if (controllerId == null) {
                    controllerId = sourceControllerId;
                }
                List<Permanent> controllerBattlefield = controllerId == null
                        ? null
                        : gameData.playerBattlefields.get(controllerId);
                if (controllerBattlefield == null) {
                    yield false;
                }
                int minPower = Math.min(gameQueryService.getEffectivePower(gameData, permanent),
                        controllerBattlefield.stream()
                                .filter(p -> gameQueryService.isCreature(gameData, p))
                                .mapToInt(p -> gameQueryService.getEffectivePower(gameData, p))
                                .min().orElse(0));
                yield gameQueryService.getEffectivePower(gameData, permanent) == minPower;
            }
            case PermanentHasLeastToughnessAmongOpponentCreaturesPredicate least -> {
                if (gameData == null || (sourceControllerId == null && least.scope() != CountScope.ANY_PLAYER)
                        || !gameQueryService.isCreature(gameData, permanent)) {
                    yield false;
                }
                UUID permanentControllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
                java.util.function.Predicate<UUID> inScope = switch (least.scope()) {
                    case CONTROLLER -> playerId -> playerId.equals(sourceControllerId);
                    case ANY_PLAYER -> playerId -> true;
                    default -> playerId -> !playerId.equals(sourceControllerId);
                };
                if (permanentControllerId == null || !inScope.test(permanentControllerId)) {
                    yield false;
                }
                int leastToughness = gameData.playerBattlefields.entrySet().stream()
                        .filter(entry -> inScope.test(entry.getKey()))
                        .flatMap(entry -> entry.getValue().stream())
                        .filter(candidate -> gameQueryService.isCreature(gameData, candidate))
                        .mapToInt(candidate -> gameQueryService.getEffectiveToughness(gameData, candidate))
                        .min()
                        .orElse(Integer.MAX_VALUE);
                yield gameQueryService.getEffectiveToughness(gameData, permanent) == leastToughness;
            }
            case PermanentHasGreatestPowerAmongControlledCreaturesPredicate ignored -> {
                if (gameData == null || sourceControllerId == null) yield false;
                List<Permanent> controllerBf = gameData.playerBattlefields.get(sourceControllerId);
                if (controllerBf == null || !controllerBf.contains(permanent)) yield false;
                if (!gameQueryService.isCreature(gameData, permanent)) yield false;
                int maxPower = controllerBf.stream()
                        .filter(p -> gameQueryService.isCreature(gameData, p))
                        .mapToInt(p -> gameQueryService.getEffectivePower(gameData, p))
                        .max().orElse(0);
                yield gameQueryService.getEffectivePower(gameData, permanent) == maxPower;
            }
        };
    }

    private boolean matchesManaValuePredicate(Permanent permanent, PermanentManaValuePredicate predicate,
                                              FilterContext filterContext) {
        GameData gameData = filterContext != null ? filterContext.gameData() : null;
        UUID sourceCardId = filterContext != null ? filterContext.sourceCardId() : null;
        UUID sourceControllerId = filterContext != null ? filterContext.sourceControllerId() : null;
        return switch (predicate) {
            case PermanentManaValueAtMostControlledCountPredicate countPredicate -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                int matchingCount = 0;
                if (controllerBattlefield != null) {
                    for (Permanent controlledPermanent : controllerBattlefield) {
                        if (matchesPermanentPredicate(controlledPermanent, countPredicate.countFilter(), filterContext)) {
                            matchingCount++;
                        }
                    }
                }
                yield gameQueryService.getPermanentManaValue(gameData, permanent) <= matchingCount;
            }
            case PermanentManaValueAtMostSourceControllerHandSizePredicate ignored -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                List<Card> sourceControllerHand = gameData.playerHands.get(sourceControllerId);
                int handSize = sourceControllerHand == null ? 0 : sourceControllerHand.size();
                yield gameQueryService.getPermanentManaValue(gameData, permanent) <= handSize;
            }
            case PermanentManaValueAtMostControllerGraveyardCountPredicate ignored -> {
                if (gameData == null) {
                    yield false;
                }
                UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
                if (controllerId == null) {
                    yield false;
                }
                List<Card> graveyard = gameData.playerGraveyards.get(controllerId);
                int graveyardSize = graveyard == null
                        ? 0
                        : (int) graveyard.stream().filter(card -> !card.isToken()).count();
                yield gameQueryService.getPermanentManaValue(gameData, permanent) <= graveyardSize;
            }
            case PermanentManaValueAtMostXPredicate ignored -> {
                // Before X is known (target enumeration / static filters) treat every permanent as
                // potentially matching, since X can be any non-negative integer.
                if (filterContext == null || filterContext.xValue() == null) {
                    yield true;
                }
                yield gameQueryService.getPermanentManaValue(gameData, permanent) <= filterContext.xValue();
            }
            case PermanentManaValueEqualsXPredicate ignored -> {
                // When xValue is null (e.g. during valid-target checks before X is chosen),
                // any creature is potentially valid since X can be any non-negative integer.
                if (filterContext == null || filterContext.xValue() == null) {
                    yield true;
                }
                yield gameQueryService.getPermanentManaValue(gameData, permanent) == filterContext.xValue();
            }
            case PermanentManaValueLessThanXPredicate ignored -> {
                if (filterContext == null || filterContext.xValue() == null) {
                    yield true;
                }
                yield gameQueryService.getPermanentManaValue(gameData, permanent) < filterContext.xValue();
            }
            case PermanentMaxManaValueXPredicate ignored -> {
                // Same permissive fallback as the equals-X sibling: with no X chosen yet, every
                // permanent is potentially legal because X can be arbitrarily large.
                if (filterContext == null || filterContext.xValue() == null) {
                    yield true;
                }
                yield gameQueryService.getPermanentManaValue(gameData, permanent) <= filterContext.xValue();
            }
            case PermanentManaValueAtMostEventValuePredicate ignored ->
                    // "That amount" is the event's value; with none given the restriction can't be met.
                    filterContext != null && filterContext.eventValue() != null
                            && gameQueryService.getPermanentManaValue(gameData, permanent)
                            <= filterContext.eventValue();
            case PermanentMaxManaValueColorsSpentToCastPredicate ignored -> {
                // During casting the colored-mana snapshot does not exist yet, so the target is
                // potentially legal. Resolution-time checks use the snapshot taken during payment.
                if (filterContext == null || filterContext.gameData() == null
                        || filterContext.sourceCardId() == null
                        || !filterContext.gameData().spellCastColorsSpent
                        .containsKey(filterContext.sourceCardId())) {
                    yield true;
                }
                yield gameQueryService.getPermanentManaValue(gameData, permanent) <= filterContext.gameData()
                        .getSpellCastColorsSpent(filterContext.sourceCardId()).size();
            }
            case PermanentMaxManaValuePredicate maxManaValuePredicate ->
                    gameQueryService.getPermanentManaValue(gameData, permanent) <= maxManaValuePredicate.maxManaValue();
            case PermanentMinManaValuePredicate minManaValuePredicate ->
                    gameQueryService.getPermanentManaValue(gameData, permanent) >= minManaValuePredicate.minManaValue();
            case PermanentManaValueParityPredicate parityPredicate ->
                    parityPredicate.parity().matches(gameQueryService.getPermanentManaValue(gameData, permanent));
            case PermanentManaValueEqualsSourceCountersPredicate equalsSourceCounters -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = filterContext.sourcePermanentId() == null
                        ? findPermanentByOriginalCardId(gameData, sourceCardId)
                        : gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                if (sourcePermanent == null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                if (sourcePermanent == null) {
                    yield false;
                }
                yield gameQueryService.getPermanentManaValue(gameData, permanent)
                        == sourcePermanent.getCounterCount(equalsSourceCounters.counterType());
            }
            // Bound to the resolving entry's triggering spell by AmountEvaluationService.bindTriggeringSpellManaValue.
            case PermanentManaValueEqualsTriggeringSpellPredicate ignored -> false;
            case PermanentManaValueEqualsTriggeringPermanentPredicate ignored -> {
                UUID triggeringPermanentId = filterContext == null
                        ? null : filterContext.triggeringPermanentId();
                Permanent triggeringPermanent = gameData == null || triggeringPermanentId == null
                        ? null : gameQueryService.findPermanentById(gameData, triggeringPermanentId);
                yield triggeringPermanent != null
                        && gameQueryService.getPermanentManaValue(gameData, permanent)
                        == gameQueryService.getPermanentManaValue(gameData, triggeringPermanent);
            }
            case PermanentManaValueGreaterThanSourceCardManaValuePredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Integer sourceManaValue = baseManaValueOfCardInAnyZone(gameData, sourceCardId);
                yield sourceManaValue != null && gameQueryService.getPermanentManaValue(gameData, permanent) > sourceManaValue;
            }
            case PermanentManaValueLessThanSourceManaValuePredicate lesser -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = lesser.useTriggeringPermanent() && filterContext != null
                        && filterContext.triggeringPermanentId() != null
                        ? gameQueryService.findPermanentById(gameData, filterContext.triggeringPermanentId())
                        : findPermanentByOriginalCardId(gameData, sourceCardId);
                if (sourcePermanent == null && filterContext != null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                yield sourcePermanent != null
                        && gameQueryService.getPermanentManaValue(gameData, permanent) < gameQueryService.getPermanentManaValue(gameData, sourcePermanent);
            }
            case PermanentManaValueAtMostControlledCountersPredicate ignored -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                int controlledCounters = 0;
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                if (controllerBattlefield != null) {
                    for (Permanent controlledPermanent : controllerBattlefield) {
                        controlledCounters += controlledPermanent.getTotalCounterCount();
                    }
                }
                yield gameQueryService.getPermanentManaValue(gameData, permanent) <= controlledCounters;
            }
            case PermanentManaValueAtMostOwnCountersPredicate atMostOwnCounters ->
                    gameQueryService.getPermanentManaValue(gameData, permanent)
                            <= permanent.getCounterCount(atMostOwnCounters.counterType());
            case PermanentManaValueAtMostSourceCountersPredicate atMostSourceCounters -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                if (sourcePermanent == null && filterContext != null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                yield sourcePermanent != null
                        && gameQueryService.getPermanentManaValue(gameData, permanent)
                        <= sourcePermanent.getCounterCount(atMostSourceCounters.counterType());
            }
            case PermanentHasGreatestManaValueAmongAllCreaturesPredicate ignored ->
                    gameQueryService.hasGreatestManaValueAmongAllCreatures(gameData, permanent);
            case PermanentHasGreatestManaValueAmongAllArtifactsPredicate ignored ->
                    gameQueryService.hasGreatestManaValueAmongAllArtifacts(gameData, permanent);
            case PermanentHasGreatestManaValueAmongControllerCreaturesOrPlaneswalkersPredicate ignored ->
                    gameQueryService.hasGreatestManaValueAmongControllerCreaturesOrPlaneswalkers(gameData, permanent);
            case PermanentHasGreatestManaValueAmongControllerPermanentsPredicate greatest ->
                    hasGreatestManaValueAmongControllerPermanents(gameData, permanent, greatest.among());
            case PermanentHasLowestManaValueAmongAllNonlandPermanentsPredicate ignored ->
                    gameQueryService.hasLowestManaValueAmongAllNonlandPermanents(gameData, permanent);
        };
    }

    private boolean matchesRelationPredicate(Permanent permanent, PermanentRelationPredicate predicate,
                                             FilterContext filterContext) {
        GameData gameData = filterContext != null ? filterContext.gameData() : null;
        UUID sourceCardId = filterContext != null ? filterContext.sourceCardId() : null;
        UUID sourceControllerId = filterContext != null ? filterContext.sourceControllerId() : null;
        return switch (predicate) {
            case ControllerActivatedArtifactAbilityThisTurnPredicate ignored ->
                    gameData != null && sourceControllerId != null
                            && ActivationHistory.activatedBy(gameData.turnHistory(), sourceControllerId,
                            ActivationHistory.ofArtifact());
            case PermanentSharesColorWithEquippedCreaturePredicate ignored -> {
                Permanent equipped = equippedCreatureOfSource(gameData, sourceCardId, filterContext);
                if (equipped == null) {
                    yield false;
                }
                Set<CardColor> equippedColors = gameQueryService.getEffectiveColors(gameData, equipped);
                yield !equippedColors.isEmpty() && gameQueryService.getEffectiveColors(gameData, permanent)
                        .stream().anyMatch(equippedColors::contains);
            }
            case PermanentSharesCreatureTypeWithEquippedCreaturePredicate ignored -> {
                Permanent equipped = equippedCreatureOfSource(gameData, sourceCardId, filterContext);
                yield equipped != null && gameQueryService.shareCreatureType(gameData, permanent, equipped);
            }
            case PermanentSharesCreatureTypeWithEnchantedCreaturePredicate ignored -> {
                Permanent enchanted = enchantedCreatureOfSource(gameData, sourceCardId, filterContext);
                yield enchanted != null && gameQueryService.shareCreatureType(gameData, permanent, enchanted);
            }
            case PermanentSharesCreatureTypeWithSourcePermanentPredicate ignored -> {
                Permanent source = filterContext == null ? null : filterContext.sourcePermanentSnapshot();
                if (gameData != null && filterContext != null && filterContext.sourcePermanentId() != null) {
                    // One that left is read as it last existed on the battlefield (CR 608.2h).
                    Permanent live = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                    source = live != null ? live : source;
                }
                if (source == null && gameData != null && sourceCardId != null) {
                    source = findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                yield source != null && gameQueryService.shareCreatureType(gameData, permanent, source);
            }
            case PermanentSharesCardTypeWithSourcePermanentPredicate ignored ->
                    sharesCardTypeWith(permanent, filterContext,
                            filterContext == null ? null : filterContext.sourcePermanentSnapshot());
            case PermanentSharesCardTypeWithTriggeringPermanentPredicate shares ->
                    sharesCardTypeWithTriggeringPermanent(permanent, filterContext, shares.permanentTypesOnly());
            case PermanentControlledByTriggeringPermanentControllerPredicate ignored -> {
                Permanent triggering = liveTriggeringPermanent(filterContext);
                UUID triggeringControllerId = triggering != null ? gameData.findControllerOf(triggering)
                        : filterContext == null ? null : filterContext.triggeringPermanentControllerId();
                yield triggeringControllerId != null
                        && triggeringControllerId.equals(gameData.findControllerOf(permanent));
            }
            case PermanentSharesCreatureTypeWithTriggeringPermanentPredicate ignored -> {
                Permanent triggering = liveTriggeringPermanent(filterContext);
                if (triggering == null && filterContext != null) {
                    triggering = filterContext.triggeringPermanentSnapshot();
                }
                if (triggering != null) {
                    yield gameQueryService.shareCreatureType(gameData, permanent, triggering);
                }
                Card lastKnown = filterContext == null ? null : filterContext.triggeringPermanentLastKnownCard();
                yield lastKnown != null && sharesCreatureTypeWithLastKnownCard(gameData, permanent, lastKnown);
            }
            case PermanentControlledByTriggeringPlayerPredicate ignored -> {
                UUID triggeringPlayerId = filterContext == null ? null : filterContext.triggeringPlayerId();
                yield gameData != null && triggeringPlayerId != null
                        && triggeringPlayerId.equals(gameData.findControllerOf(permanent));
            }
            case PermanentSharesCardTypeWithTargetCardPredicate ignored ->
                    sharesCardTypeWithTargetCard(permanent, filterContext);
            case PermanentSharesMostCommonColorPredicate ignored -> {
                if (gameData == null) {
                    yield false;
                }
                var counts = new java.util.EnumMap<CardColor, Integer>(CardColor.class);
                gameData.forEachPermanent((playerId, candidate) -> {
                    Set<CardColor> colors = gameQueryService.getEffectiveColors(gameData, candidate);
                    for (CardColor color : colors) {
                        counts.merge(color, 1, Integer::sum);
                    }
                });
                Set<CardColor> targetColors = gameQueryService.getEffectiveColors(gameData, permanent);
                yield targetColors.stream()
                        .anyMatch(color -> counts.values().stream()
                                .allMatch(count -> count <= counts.getOrDefault(color, 0)));
            }
            case PermanentProtectedByOpponentOfSourceControllerPredicate ignored ->
                    gameData != null && sourceControllerId != null
                            && gameQueryService.isBattle(gameData, permanent)
                            && permanent.getProtectorPlayerId() != null
                            && !sourceControllerId.equals(permanent.getProtectorPlayerId());
            case PermanentProtectedByDefendingPlayerPredicate ignored ->
                    gameData != null && filterContext != null
                            && gameQueryService.isBattle(gameData, permanent)
                            && permanent.getProtectorPlayerId() != null
                            && filterContext.defendingPlayerId() != null
                            && filterContext.defendingPlayerId().equals(permanent.getProtectorPlayerId());
            case PermanentAdjacentToSourcePredicate ignored ->
                    isAdjacentToSource(permanent, filterContext);
            case PermanentIsSourcePermanentPredicate ignored -> {
                if (filterContext == null) {
                    yield false;
                }
                if (filterContext.sourcePermanentId() != null) {
                    yield filterContext.sourcePermanentId().equals(permanent.getId());
                }
                Permanent sourcePermanent = filterContext.sourcePermanentSnapshot();
                if (sourcePermanent == null && gameData != null && sourceCardId != null) {
                    sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                yield sourcePermanent != null && sourcePermanent.getId().equals(permanent.getId());
            }
            case PermanentIsSourceOrPairedPredicate ignored -> {
                Permanent sourcePermanent = filterContext == null ? null : filterContext.sourcePermanentSnapshot();
                if (filterContext != null && filterContext.sourcePermanentId() != null && gameData != null) {
                    sourcePermanent = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                }
                if (sourcePermanent == null && gameData != null && sourceCardId != null) {
                    sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                yield sourcePermanent != null && (sourcePermanent.getId().equals(permanent.getId())
                        || sourcePermanent.getId().equals(permanent.getPairedWithId()));
            }
            case PermanentIsTriggeringPermanentPredicate ignored -> {
                UUID triggeringPermanentId = filterContext == null
                        ? null : filterContext.triggeringPermanentId();
                yield triggeringPermanentId != null && triggeringPermanentId.equals(permanent.getId());
            }
            case PermanentIsTargetOfTriggeringSpellPredicate ignored -> filterContext != null
                    && filterContext.triggeringSpellTargetIds().contains(permanent.getId());
            case PermanentIsChosenPermanentPredicate chosen -> {
                // The source on the battlefield, else as it last existed there (a leaves-the-battlefield ability's
                // "that creature", the one put onto the battlefield with the departed Aura; CR 607.2c, 608.2h).
                Permanent sourcePermanent = filterContext == null ? null : filterContext.sourcePermanentSnapshot();
                if (gameData != null && filterContext != null && filterContext.sourcePermanentId() != null) {
                    Permanent live = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                    if (live != null) {
                        sourcePermanent = live;
                    }
                }
                if (sourcePermanent == null && gameData != null && sourceCardId != null) {
                    sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                yield sourcePermanent != null
                        && permanent.getId().equals(sourcePermanent.getLinkedChoice(chosen.link(),
                        filterContext == null ? null : filterContext.gainLink()));
            }
            case PermanentIsSourceCardPredicate ignored -> sourceObjectId(filterContext) != null
                    ? permanent.getId().equals(sourceObjectId(filterContext))
                    : sourceCardId != null && (permanent.getOriginalCard().getId().equals(sourceCardId)
                    // A permanent that is a copy of the source's card is identified by its current card.
                    || permanent.getCard().getId().equals(sourceCardId));
            case PermanentIsTargetCardPredicate ignored -> filterContext.targetCardId() != null
                    && permanent.getOriginalCard().getId().equals(filterContext.targetCardId());
            // Bound to the named permanents' creature types by the handler that has the resolving entry
            // (SubjectResolutionService.bindPermanentSubjects).
            case com.github.laxika.magicalvibes.model.filter.PermanentSharesCreatureTypeWithPermanentsPredicate ignored ->
                    false;
            case com.github.laxika.magicalvibes.model.filter.PermanentSharesCardTypeWithPermanentsPredicate ignored ->
                    false;
            case PermanentIsSpecificPermanentPredicate specific ->
                    specific.permanentId() != null && specific.permanentId().equals(permanent.getId());
            case PermanentControlledBySourceControllerPredicate ignored -> {
                if (sourceControllerId == null || gameData == null) {
                    yield false;
                }
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                if (controllerBattlefield != null && controllerBattlefield.contains(permanent)) {
                    yield true;
                }
                if (filterContext.enteringControllerId() != null
                        && sourceControllerId.equals(filterContext.enteringControllerId())) {
                    yield true;
                }
                UUID triggeringPermanentControllerId = filterContext != null
                        && permanent.getId().equals(filterContext.triggeringPermanentId())
                        ? filterContext.triggeringPermanentControllerId()
                        : null;
                yield sourceControllerId.equals(triggeringPermanentControllerId != null
                        ? triggeringPermanentControllerId : lastKnownController(gameData, permanent));
            }
            case PermanentControlledByMonarchPredicate ignored ->
                    gameData != null && gameData.monarchPlayerId != null
                            && gameData.monarchPlayerId.equals(gameData.findControllerOf(permanent));
            case PermanentControlledByPlayerPredicate p ->
                    gameData != null && p.playerId() != null
                            && p.playerId().equals(gameData.findControllerOf(permanent));
            case PermanentControlledByPlayerDirectionPredicate p -> {
                if (gameData == null || sourceControllerId == null || p.direction() == null
                        || gameData.orderedPlayerIds.size() < 2) {
                    yield false;
                }
                int sourceControllerIndex = gameData.orderedPlayerIds.indexOf(sourceControllerId);
                int permanentControllerIndex = gameData.orderedPlayerIds.indexOf(
                        gameData.findControllerOf(permanent));
                yield sourceControllerIndex >= 0 && permanentControllerIndex >= 0
                        && permanentControllerIndex == Math.floorMod(
                        sourceControllerIndex + p.direction().turnOrderOffset(),
                        gameData.orderedPlayerIds.size());
            }
            case PermanentControlledBySourceChosenPlayerPredicate ignored -> {
                UUID chosenPlayerId = sourceChosenPlayerId(filterContext);
                yield gameData != null && chosenPlayerId != null
                        && chosenPlayerId.equals(gameData.findControllerOf(permanent));
            }
            case PermanentControlledByActivePlayerPredicate ignored -> {
                if (gameData == null || gameData.activePlayerId == null) {
                    yield false;
                }
                List<Permanent> activeBattlefield = gameData.playerBattlefields.get(gameData.activePlayerId);
                yield activeBattlefield != null && activeBattlefield.contains(permanent);
            }
            case PermanentControlledByDefendingPlayerPredicate ignored -> {
                if (gameData == null) {
                    yield false;
                }
                UUID controllerId = gameData.findControllerOf(permanent);
                UUID defendingPlayerId = filterContext == null ? null : filterContext.defendingPlayerId();
                yield controllerId != null && (defendingPlayerId != null
                        ? defendingPlayerId.equals(controllerId)
                        : gameData.currentStep == TurnStep.BEGINNING_OF_COMBAT
                        ? !controllerId.equals(gameData.activePlayerId)
                        : (gameQueryService.isDefendingPlayer(gameData, controllerId)
                        || (gameData.currentStep != null && gameData.currentStep.isCombatPhase()
                        && gameData.orderedPlayerIds.size() == 2 && !controllerId.equals(gameData.activePlayerId))));
            }
            case PermanentOwnedBySourceControllerPredicate ignored -> {
                yield ownedBySourceController(permanent, filterContext);
            }
            case PermanentControllerControlsPermanentPredicate controllerControlsPredicate -> {
                if (gameData == null) {
                    yield false;
                }
                UUID targetController = gameData.findControllerOf(permanent);
                List<Permanent> targetBattlefield = targetController == null ? null
                        : gameData.playerBattlefields.get(targetController);
                yield targetBattlefield != null && targetBattlefield.stream()
                        .filter(p -> !controllerControlsPredicate.excludeSelf() || !p.getId().equals(permanent.getId()))
                        .anyMatch(p -> matchesPermanentPredicate(p, controllerControlsPredicate.filter(), filterContext));
            }
            case PermanentControllerControlsPermanentCountAtMostPredicate countPredicate -> {
                if (gameData == null) {
                    yield false;
                }
                UUID targetController = gameData.findControllerOf(permanent);
                List<Permanent> targetBattlefield = targetController == null ? null
                        : gameData.playerBattlefields.get(targetController);
                if (targetBattlefield == null) {
                    yield false;
                }
                long matchingCount = 0;
                for (Permanent controlledPermanent : targetBattlefield) {
                    if (matchesPermanentPredicate(controlledPermanent, countPredicate.countFilter(), filterContext)) {
                        matchingCount += CreatureCountSupport.countsCreatures(countPredicate.countFilter())
                                ? CreatureCountSupport.creatureCount(gameData, controlledPermanent, gameQueryService) : 1;
                        if (matchingCount > countPredicate.maxCount()) {
                            break;
                        }
                    }
                }
                yield matchingCount <= countPredicate.maxCount();
            }
            case PermanentControllerDealtCombatDamageBySubtypeThisTurnPredicate damagePredicate -> {
                if (gameData == null) {
                    yield false;
                }
                UUID targetController = gameData.findControllerOf(permanent);
                if (targetController == null) {
                    yield false;
                }
                long sources = DamageHistory.sources(gameData.turnHistory(), DamageHistory.combat()
                        .and(DamageHistory.toPlayer(targetController))
                        .and(DamageHistory.bySubtype(damagePredicate.subtype()))).size();
                yield sources >= damagePredicate.minimumSources();
            }
            case PermanentControllerPoisonCountersAtLeastPredicate poisonPredicate -> {
                if (gameData == null) {
                    yield false;
                }
                UUID targetController = gameData.findControllerOf(permanent);
                yield targetController != null
                        && gameData.playerPoisonCounters.getOrDefault(targetController, 0)
                        >= poisonPredicate.minimumPoisonCounters();
            }
            case PermanentControllerGraveyardCountAtLeastPredicate graveyardPredicate -> {
                if (gameData == null) {
                    yield false;
                }
                UUID targetController = gameData.findControllerOf(permanent);
                List<Card> graveyard = targetController == null
                        ? null : gameData.playerGraveyards.get(targetController);
                long cardCount = graveyard == null
                        ? 0
                        : graveyard.stream().filter(card -> !card.isToken()).count();
                yield cardCount >= graveyardPredicate.minimumGraveyardCards();
            }
            case PermanentSharesNameWithImprintedCardPredicate ignored ->
                    sharesNameWithImprintedCard(gameData, permanent, sourceCardId, filterContext);
            case PermanentHasSameNameAsSourcePredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                if (sourcePermanent == null && filterContext != null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                if (sourcePermanent == null) {
                    yield false;
                }
                yield CardNames.share(names(permanent, filterContext), names(sourcePermanent, filterContext));
            }
            case PermanentSharesNameWithAnotherPermanentPredicate ignored -> {
                if (gameData == null) {
                    yield false;
                }
                List<String> names = names(permanent, filterContext);
                boolean[] foundOther = {false};
                gameData.forEachBattlefield((playerId, battlefield) -> {
                    if (foundOther[0]) return;
                    for (Permanent other : battlefield) {
                        if (!other.getId().equals(permanent.getId())
                                && CardNames.share(names, names(other, filterContext))) {
                            foundOther[0] = true;
                            return;
                        }
                    }
                });
                yield foundOther[0];
            }
            case PermanentSharesNameWithAnotherControlledPermanentPredicate ignored -> {
                if (gameData == null) {
                    yield false;
                }
                UUID controllerId = gameData.findControllerOf(permanent);
                List<Permanent> controllerBattlefield = controllerId == null
                        ? null
                        : gameData.playerBattlefields.get(controllerId);
                if (controllerBattlefield == null) {
                    yield false;
                }
                List<String> names = names(permanent, filterContext);
                yield controllerBattlefield.stream()
                        .anyMatch(other -> !other.getId().equals(permanent.getId())
                                && CardNames.share(names, names(other, filterContext)));
            }
            case PermanentSharesNameWithControlledCreatureOrGraveyardCreaturePredicate ignored -> {
                if (gameData == null) {
                    yield false;
                }
                UUID controllerId = sourceControllerId != null
                        ? sourceControllerId : gameData.findControllerOf(permanent);
                if (controllerId == null) {
                    yield false;
                }
                List<String> names = names(permanent, filterContext);
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(controllerId);
                boolean sharesWithControlledCreature = controllerBattlefield != null
                        && controllerBattlefield.stream().anyMatch(other ->
                        !other.getId().equals(permanent.getId())
                                && gameQueryService.isCreature(gameData, other)
                                && CardNames.share(names, names(other, filterContext)));
                boolean sharesWithGraveyardCreature = gameData.playerGraveyards
                        .getOrDefault(controllerId, List.of()).stream()
                        .anyMatch(card -> gameQueryService.cardHasType(card, CardType.CREATURE, gameData, controllerId)
                                && CardNames.share(names, CardNames.of(card)));
                yield sharesWithControlledCreature || sharesWithGraveyardCreature;
            }
            case PermanentSharesNameWithControlledTokenPredicate ignored -> {
                if (gameData == null || sourceControllerId == null) {
                    yield false;
                }
                List<String> names = names(permanent, filterContext);
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                yield controllerBattlefield != null && controllerBattlefield.stream()
                        .anyMatch(other -> other.getCard().isToken()
                                && CardNames.share(names, names(other, filterContext)));
            }
            // Bound to its players by the handler that has the resolving entry (SubjectResolutionService.bindChosenValues).
            case PermanentControlledByPlayersPredicate ignored -> false;
            // Fixed to the colors they read as the ability resolves (DamageSourceFilters).
            case PermanentSharesColorWithImprintedCardPredicate ignored -> false;
            case PermanentSharesColorWithActivationManaPredicate ignored -> false;
            case PermanentSharesColorWithProducedManaPredicate ignored -> {
                StackEntry resolving = resolving(gameData);
                Set<CardColor> producedColors = resolving == null ? Set.of()
                        : resolving.getProducedManaColors().stream()
                                .filter(manaColor -> manaColor != ManaColor.COLORLESS)
                                .map(manaColor -> CardColor.valueOf(manaColor.name()))
                                .collect(Collectors.toSet());
                yield !producedColors.isEmpty() && matchesPermanentPredicate(permanent,
                        new PermanentColorInPredicate(producedColors), filterContext);
            }
            case PermanentSharesNameWithPermanentThatDealtDamageToSourceControllerLastTurnPredicate ignored -> {
                if (sourceControllerId == null || gameData == null) {
                    yield false;
                }
                List<String> names = names(permanent, filterContext);
                yield CardNames.share(names, DamageHistory.sourceNames(gameData.pastTurns.lastTurn(),
                        DamageHistory.toPlayer(sourceControllerId).and(DamageHistory.byPermanent())));
            }
        };
    }

    private boolean matchesHistoryPredicate(Permanent permanent, PermanentHistoryPredicate predicate,
                                            FilterContext filterContext) {
        GameData gameData = filterContext != null ? filterContext.gameData() : null;
        UUID sourceCardId = filterContext != null ? filterContext.sourceCardId() : null;
        UUID sourceControllerId = filterContext != null ? filterContext.sourceControllerId() : null;
        return switch (predicate) {
            case PermanentActivatedThisTurnPredicate ignored ->
                    gameData != null && ActivationHistory.activations(gameData.turnHistory())
                            .anyMatch(ActivationHistory.ofPermanent(permanent.getId()));
            case PermanentAttackedDuringControllersLastTurnPredicate ignored ->
                    attackedDuringControllersLastTurn(gameData, permanent);
            case PermanentAttackedThisTurnPredicate ignored ->
                    gameData != null && AttackHistory.creatureAttacked(gameData.turnHistory(), permanent.getId());
            case PermanentEnlistedCreatureThisCombatPredicate ignored ->
                    gameData != null && CombatHistory.enlisted(gameData.turnHistory(), permanent.getId());
            case PermanentAttackedOrBlockedThisTurnPredicate ignored ->
                    gameData != null && (AttackHistory.creatureAttacked(gameData.turnHistory(), permanent.getId())
                            || BlockHistory.blocked(gameData.turnHistory(), permanent.getId()));
            case PermanentBlockedOrWasBlockedThisTurnPredicate ignored ->
                    gameData != null && BlockHistory.blockedOrWasBlocked(gameData.turnHistory(), permanent.getId());
            case PermanentBlockedThisTurnPredicate ignored ->
                    gameData != null && BlockHistory.blocked(gameData.turnHistory(), permanent.getId());
            case PermanentBlockedOrWasBlockedBySubtypeThisTurnPredicate p -> {
                if (gameData == null) {
                    yield false;
                }
                yield BlockHistory.blockedOrWasBlockedBy(gameData.turnHistory(), permanent.getId(),
                        opponent -> opponent.hasSubtype(p.subtype()));
            }
            case PermanentPutOntoBattlefieldBySourcePredicate ignored -> {
                UUID sourceId = filterContext == null ? null : filterContext.sourcePermanentId() != null
                        ? filterContext.sourcePermanentId()
                        : filterContext.sourcePermanentSnapshot() == null
                        ? null : filterContext.sourcePermanentSnapshot().getId();
                yield sourceId != null && sourceId.equals(permanent.getPutOntoBattlefieldWithAbilitySourcePermanentId());
            }
            case PermanentTappedForSourceAbilitiesThisTurnPredicate ignored -> {
                UUID sourceId = sourcePermanentId(filterContext);
                yield gameData != null && sourceId != null
                        && ActivationHistory.permanentsTappedFor(gameData.turnHistory(), sourceId)
                        .contains(permanent.getId());
            }
            case PermanentCreatedBySourcePredicate ignored -> gameData != null && filterContext != null
                    && filterContext.sourcePermanentId() != null
                    && gameData.sourceCreatedTokens.getOrDefault(filterContext.sourcePermanentId(), java.util.Set.of())
                    .contains(permanent.getId());
            case PermanentControlledContinuouslySinceBeginningOfTurnPredicate ignored ->
                    !permanent.isSummoningSick();
            case PermanentEnteredBattlefieldThisTurnPredicate enteredPredicate ->
                    enteredBattlefieldThisTurn(gameData, permanent,
                            enteredPredicate.underSourceControllersControl() ? sourceControllerId : null);
            case PermanentTurnedFaceUpThisTurnPredicate ignored ->
                    gameData != null
                            && PermanentStatusHistory.turnedFaceUp(gameData.turnHistory(), permanent.getId());
            case PermanentCrewedThisTurnBySourcePredicate ignored -> gameData != null && filterContext != null
                    && filterContext.sourcePermanentId() != null
                    && CrewHistory.creaturesThatCrewed(gameData.turnHistory(), permanent.getId())
                    .contains(filterContext.sourcePermanentId());
            case PermanentCrewedBySourceThisTurnPredicate ignored -> {
                UUID vehicleId = sourcePermanentId(filterContext);
                yield gameData != null && vehicleId != null
                        && CrewHistory.creaturesThatCrewed(gameData.turnHistory(), vehicleId).contains(permanent.getId());
            }
            case PermanentEnteredBattlefieldThisOrLastTurnPredicate ignored -> {
                if (gameData == null || !gameData.pastTurns.hasTurnOf(sourceControllerId)) {
                    yield false;
                }
                yield EntryHistory.permanentEntered(gameData.turnHistory(), permanent)
                        || gameData.pastTurns.afterLastTurnOf(sourceControllerId).stream()
                        .anyMatch(turn -> EntryHistory.permanentEntered(turn, permanent));
            }
            case PermanentFoughtThisTurnPredicate ignored ->
                    gameData != null
                            && gameQueryService.isCreature(gameData, permanent)
                            && KeywordActionHistory.fought(gameData.turnHistory(), permanent.getId());
            case PermanentCastFromZonePredicate castFrom -> permanent.wasCastFrom(castFrom.zone());
            case PermanentEnteredOrCastFromZonePredicate cameFrom -> (cameFrom.zone() == Zone.GRAVEYARD
                    ? permanent.getEnteredFromGraveyardOwnerId() != null
                    : permanent.getEnteredFromZone() == cameFrom.zone())
                    || (permanent.isCast() && permanent.wasCastFrom(cameFrom.zone()));
            case PermanentReturnedWhenSourceLeftPredicate returned ->
                    returned.sourcePermanentId().equals(permanent.getReturnedWhenSourceLeftId());
            case PermanentWasCastPredicate ignored -> permanent.isCast();
            case PermanentCastBySourceControllerThisTurnPredicate ignored -> {
                // "Target creature you cast this turn" â€” identity match against the spells the
                // source's controller cast this turn, so tokens and non-cast arrivals never match.
                if (gameData == null || sourceControllerId == null || !permanent.isCast()
                        || !sourceControllerId.equals(permanent.getCastControllerId())) {
                    yield false;
                }
                UUID cardId = permanent.getCard().getId();
                yield gameData.getSpellsCastThisTurn(sourceControllerId).stream()
                        .anyMatch(cast -> cast.getId().equals(cardId));
            }
            case PermanentCastForWarpCostPredicate ignored -> permanent.isCastWithWarp();
            case PermanentBlockedBySourceThisTurnPredicate ignored -> {
                if (gameData == null) {
                    yield false;
                }
                UUID sourcePermanentId = filterContext != null ? filterContext.sourcePermanentId() : null;
                if (sourcePermanentId == null && filterContext != null
                        && filterContext.sourcePermanentSnapshot() != null) {
                    sourcePermanentId = filterContext.sourcePermanentSnapshot().getId();
                }
                if (sourcePermanentId == null && sourceCardId != null) {
                    Permanent sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                    if (sourcePermanent != null) {
                        sourcePermanentId = sourcePermanent.getId();
                    }
                }
                yield sourcePermanentId != null
                        && BlockHistory.wasBlocked(gameData.turnHistory(), permanent.getId())
                        && BlockHistory.combatOpponents(gameData.turnHistory(), permanent.getId())
                                .contains(sourcePermanentId);
            }
            case PermanentThatSaddledSourceThisTurnPredicate ignored -> {
                if (gameData == null) {
                    yield false;
                }
                UUID sourcePermanentId = filterContext != null ? filterContext.sourcePermanentId() : null;
                if (sourcePermanentId == null && filterContext != null
                        && filterContext.sourcePermanentSnapshot() != null) {
                    sourcePermanentId = filterContext.sourcePermanentSnapshot().getId();
                }
                if (sourcePermanentId == null && sourceCardId != null) {
                    Permanent sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                    if (sourcePermanent != null) {
                        sourcePermanentId = sourcePermanent.getId();
                    }
                }
                yield sourcePermanentId != null
                        && CrewHistory.creaturesThatSaddled(gameData.turnHistory(), sourcePermanentId)
                                .contains(permanent.getId());
            }
            case PermanentReceivedPlusOnePlusOneCounterThisTurnPredicate receivedPredicate ->
                    receivedPlusOneCountersThisTurn(gameData, permanent, receivedPredicate,
                            filterContext == null ? null : filterContext.sourceControllerId());
            case PermanentDealtDamageThisTurnPredicate ignored ->
                    gameData != null && DamageHistory.any(gameData.turnHistory(),
                            DamageHistory.toPermanent(permanent.getId()));
            case PermanentDealtDamageThisTurnBySourcePredicate bySource -> gameData != null
                    && DamageHistory.any(gameData.turnHistory(), DamageHistory.toPermanent(permanent.getId())
                    .and(DamageHistory.by(bySource.sourceId())));
            case PermanentDealtDamageToSourceThisTurnPredicate ignored -> {
                Permanent damagedSource = sourceAsItLastExisted(filterContext);
                yield damagedSource != null
                        && gameData != null && DamageHistory.any(gameData.turnHistory(),
                        DamageHistory.toPermanent(damagedSource.getId()).and(DamageHistory.by(permanent.getId())));
            }
            case PermanentDealtExcessDamageThisTurnPredicate ignored ->
                    gameData != null && DamageHistory.any(gameData.turnHistory(),
                            DamageHistory.toPermanent(permanent.getId()).and(DamageHistory.toCreature())
                                    .and(DamageHistory.excess()));
            case PermanentDealtNoncombatDamageThisTurnPredicate ignored ->
                    gameData != null && DamageHistory.any(gameData.turnHistory(),
                            DamageHistory.toPermanent(permanent.getId()).and(DamageHistory.noncombat()));
            case PermanentDealtDamageToAnythingThisTurnPredicate ignored ->
                    gameData != null && DamageHistory.any(gameData.turnHistory(), DamageHistory.by(permanent.getId()));
            case PermanentDealtCombatDamageToPlayerThisCombatPredicate ignored ->
                    gameData != null
                            && !CombatHistory.playersDealtCombatDamageBy(gameData.turnHistory(), permanent.getId()).isEmpty();
            case PermanentDealtCombatDamageToPlayerThisTurnPredicate ignored ->
                    gameData != null && DamageHistory.any(gameData.turnHistory(), DamageHistory.combat()
                            .and(DamageHistory.by(permanent.getId())).and(DamageHistory.toAnyPlayer()));
            case PermanentDealtCombatDamageToSourceControllerThisTurnPredicate ignored -> {
                if (sourceControllerId == null || gameData == null) {
                    yield false;
                }
                yield DamageHistory.any(gameData.turnHistory(), DamageHistory.combat()
                        .and(DamageHistory.by(permanent.getId())).and(DamageHistory.toPlayer(sourceControllerId)));
            }
            case PermanentDealtDamageToSourceControllerThisTurnPredicate ignored -> {
                if (sourceControllerId == null || gameData == null) {
                    yield false;
                }
                yield DamageHistory.any(gameData.turnHistory(), DamageHistory.by(permanent.getId())
                        .and(DamageHistory.toPlayer(sourceControllerId)));
            }
            case PermanentAttackedSourceControllerThisTurnPredicate ignored -> {
                if (sourceControllerId == null || gameData == null) {
                    yield false;
                }
                yield AttackHistory.attackedPlayer(gameData.turnHistory(), permanent.getId(), sourceControllerId);
            }
        };
    }

    private boolean matchesCombatPredicate(Permanent permanent, PermanentCombatPredicate predicate,
                                           FilterContext filterContext) {
        GameData gameData = filterContext != null ? filterContext.gameData() : null;
        UUID sourceCardId = filterContext != null ? filterContext.sourceCardId() : null;
        UUID sourceControllerId = filterContext != null ? filterContext.sourceControllerId() : null;
        return switch (predicate) {
            case PermanentIsAttackingPredicate ignored ->
                    permanent.isAttacking();
            case PermanentIsAttackingAlonePredicate ignored ->
                    isAttackingAlone(gameData, permanent);
            case PermanentIsAttackingOrBlockingAlonePredicate ignored ->
                    isAttackingOrBlockingAlone(gameData, permanent);
            case PermanentIsAttackingEnchantedPlayerPredicate ignored -> {
                UUID enchantedPlayerId = sourceAttachedPlayerId(filterContext);
                yield permanent.isAttacking() && enchantedPlayerId != null
                        && enchantedPlayerId.equals(permanent.getAttackTarget());
            }
            case PermanentIsAttackingRememberedPlayerPredicate ignored -> {
                Permanent source = filterContext == null ? null : filterContext.sourcePermanentSnapshot();
                if (source == null && gameData != null && filterContext != null
                        && filterContext.sourcePermanentId() != null) {
                    source = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                }
                UUID rememberedPlayerId = source == null ? null : sourceChoices(source, filterContext).player();
                yield permanent.isAttacking() && rememberedPlayerId != null
                        && rememberedPlayerId.equals(permanent.getAttackTarget());
            }
            case PermanentIsAttackingDefendingPlayerPredicate ignored ->
                    permanent.isAttacking() && filterContext != null
                            && filterContext.defendingPlayerId() != null
                            && filterContext.defendingPlayerId().equals(permanent.getAttackTarget());
            case PermanentIsAttackingMonarchPredicate ignored ->
                    permanent.isAttacking() && gameData != null
                            && gameData.monarchPlayerId != null
                            && gameData.monarchPlayerId.equals(permanent.getAttackTarget())
                            && gameData.playerIds.contains(permanent.getAttackTarget());
            case PermanentAttacksPlayerWithMostLifePredicate ignored ->
                    attacksPlayerWithMostLife(gameData, permanent);
            case PermanentAttacksWhileSourceControllerHasMostLifePredicate ignored ->
                    attacksWhileSourceControllerHasMostLife(gameData, permanent, sourceControllerId);
            case PermanentAttacksPlayerWithMoreLifeThanControllerPredicate ignored ->
                    attacksPlayerWithMoreLifeThanController(gameData, permanent);
            case PermanentIsAttackingSameTargetAsSourcePredicate ignored ->
                    attacksSameTargetAsSource(gameData, permanent, filterContext);
            case PermanentIsAttackingOpponentOfSourceControllerPredicate ignored ->
                    permanent.isAttacking() && sourceControllerId != null && gameData != null
                            && gameData.playerIds.contains(permanent.getAttackTarget())
                            && !sourceControllerId.equals(permanent.getAttackTarget());
            case PermanentIsAttackingOpponentOrTheirPlaneswalkerPredicate ignored -> {
                if (!permanent.isAttacking() || sourceControllerId == null || gameData == null) {
                    yield false;
                }
                UUID attackTargetId = permanent.getAttackTarget();
                if (attackTargetId == null) {
                    yield false;
                }
                if (gameData.playerIds.contains(attackTargetId)) {
                    yield !sourceControllerId.equals(attackTargetId);
                }
                Permanent attackTarget = gameQueryService.findPermanentById(gameData, attackTargetId);
                UUID attackTargetControllerId = attackTarget == null
                        ? null
                        : gameQueryService.findPermanentController(gameData, attackTarget.getId());
                yield attackTarget != null
                        && gameQueryService.isPlaneswalker(gameData, attackTarget)
                        && attackTargetControllerId != null
                        && !sourceControllerId.equals(attackTargetControllerId);
            }
            case PermanentIsAttackingSourceControllerPredicate ignored ->
                    permanent.isAttacking() && sourceControllerId != null
                            && sourceControllerId.equals(permanent.getAttackTarget());
            case PermanentIsAttackingSourceControllerOrPlaneswalkerPredicate ignored ->
                    isAttackingSourceControllerOrPlaneswalker(gameData, permanent, sourceControllerId);
            case PermanentIsBlockingPredicate ignored ->
                    permanent.isBlocking();
            case PermanentIsBlockedPredicate ignored ->
                    gameData != null && permanent.isAttacking() && isBlocked(gameData, permanent);
            case PermanentIsUnblockedAttackingPredicate ignored ->
                    // "Unblocked" only after blockers are declared (Gatherer: Gossamer Chains).
                    gameData != null
                            && gameData.currentStep != null
                            && !gameData.currentStep.isBeforeBlockersDeclared()
                            && permanent.isAttacking()
                            && !isBlocked(gameData, permanent);
            case PermanentBlockedBySourcePredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                // CR 608.2b: once the source has left the battlefield (e.g. sacrificed to pay the
                // ability's cost), its last known information answers "creature it's blocking".
                Permanent sourcePermanent = combatSource(gameData, sourceCardId, filterContext);
                yield sourcePermanent != null
                        && sourcePermanent.isBlocking()
                        && sourcePermanent.getBlockingTargetIds().contains(permanent.getId());
            }
            case PermanentBlockingSourcePredicate blockingPredicate
                    when blockingPredicate.blocked() instanceof com.github.laxika.magicalvibes.model.effect.PermanentSubject.Triggering -> {
                // "A creature that's blocking it": the permanent the trigger event was about, as it is now or as it
                // last existed (CR 608.2h).
                UUID blockedId = filterContext == null ? null : filterContext.triggeringPermanentId();
                if (blockedId == null && filterContext != null && filterContext.triggeringPermanentSnapshot() != null) {
                    blockedId = filterContext.triggeringPermanentSnapshot().getId();
                }
                yield blockedId != null && permanent.isBlocking() && permanent.getBlockingTargetIds().contains(blockedId);
            }
            case PermanentBlockingSourcePredicate ignored -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                // CR 608.2b: once the source has left the battlefield (e.g. sacrificed to pay the
                // ability's cost), its last known information answers "creature blocking it".
                Permanent sourcePermanent = combatSource(gameData, sourceCardId, filterContext);
                if (sourcePermanent == null) {
                    yield false;
                }
                // On an attached Aura or Equipment the ability speaks about the attached creature
                // ("creatures blocking enchanted/equipped creature"): the attachment is never blocked itself.
                UUID blockedId = sourcePermanent.isAttached()
                        && (sourcePermanent.getCard().isAura()
                        || sourcePermanent.getCard().getSubtypes().contains(CardSubtype.EQUIPMENT))
                        ? sourcePermanent.getAttachedTo()
                        : sourcePermanent.getId();
                yield permanent.isBlocking()
                        && permanent.getBlockingTargetIds().contains(blockedId);
            }
            case PermanentInCombatWithSourcePredicate combatWithSource -> {
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = combatSource(gameData, sourceCardId, filterContext);
                if (sourcePermanent == null) {
                    yield false;
                }
                if (gameQueryService.findPermanentById(gameData, sourcePermanent.getId()) != null) {
                    yield areBlockingOrBlocked(permanent, sourcePermanent);
                }
                if (filterContext.activatedAbilitySource() && !combatWithSource.lastKnownCombatForActivatedAbility()) {
                    yield false;
                }
                // The creatures it was blocking or blocked by as it last existed (CR 608.2h), a target among them only
                // while it's still in combat (CR 506.4, 608.2b).
                yield sourcePermanent.getLastKnownCombatOpponentIds() != null
                        && sourcePermanent.getLastKnownCombatOpponentIds().contains(permanent.getId())
                        && (!filterContext.activatedAbilitySource() || permanent.isAttacking() || permanent.isBlocking());
            }
        };
    }

    private boolean matchesStatePredicate(Permanent permanent, PermanentStatePredicate predicate,
                                          FilterContext filterContext) {
        GameData gameData = filterContext != null ? filterContext.gameData() : null;
        UUID sourceCardId = filterContext != null ? filterContext.sourceCardId() : null;
        UUID sourceControllerId = filterContext != null ? filterContext.sourceControllerId() : null;
        return switch (predicate) {
            case PermanentHasAttachedPermanentPredicate p -> {
                if (gameData == null || p.predicate() == null) {
                    yield false;
                }
                yield gameData.anyPermanentMatches(attached -> attached.isAttached()
                        && permanent.getId().equals(attached.getAttachedTo())
                        && matchesPermanentPredicate(attached, p.predicate(), filterContext));
            }
            case PermanentIsDamagedPredicate ignored -> permanent.getMarkedDamage() > 0;
            case PermanentIsEnchantedPredicate ignored ->
                    gameData != null && gameQueryService.isEnchanted(gameData, permanent);
            case PermanentHasAtLeastAttachedAurasPredicate p ->
                    gameData != null && countAttachedAuras(gameData, permanent) >= p.minimum();
            case PermanentIsEnchantedBySourceControllerAuraPredicate ignored ->
                    hasAuraControlledBySourceControllerAttachedTo(gameData, permanent, sourceControllerId);
            case PermanentIsEquippedPredicate ignored ->
                    gameData != null && gameQueryService.isEquipped(gameData, permanent);
            case PermanentIsGoadedPredicate ignored -> isGoaded(gameData, permanent);
            case PermanentIsModifiedPredicate ignored -> isModified(gameData, permanent, filterContext);
            case PermanentAttachedToCreaturePredicate ignored -> {
                if (gameData == null || !permanent.isAttached()) {
                    yield false;
                }
                Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                yield host != null && gameQueryService.isCreature(gameData, host);
            }
            case PermanentAttachedToCreatureControlledBySourceControllerPredicate ignored -> {
                if (gameData == null || sourceControllerId == null || !permanent.isAttached()) {
                    yield false;
                }
                Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                UUID hostControllerId = host == null ? null : gameData.findControllerOf(host);
                yield host != null && gameQueryService.isCreature(gameData, host)
                        && sourceControllerId.equals(hostControllerId);
            }
            case PermanentIsAuraAttachedToSourcePredicate ignored -> {
                if (gameData == null || sourceCardId == null
                        || !permanent.getCard().isAura() || !permanent.isAttached()) {
                    yield false;
                }
                UUID sourceObjectId = sourceObjectIdForAttachment(gameData, sourceCardId, filterContext);
                yield sourceObjectId != null && permanent.getAttachedTo().equals(sourceObjectId);
            }
            case PermanentIsLastKnownHostOfSourceAuraPredicate ignored -> {
                Permanent sourceSnapshot = filterContext == null ? null : filterContext.sourcePermanentSnapshot();
                if (sourceSnapshot == null) {
                    Permanent sourceAura = gameData == null || sourceCardId == null
                            ? null : findPermanentByOriginalCardId(gameData, sourceCardId);
                    yield sourceAura != null && sourceAura.isAttached()
                            && permanent.getId().equals(sourceAura.getAttachedTo());
                }
                yield permanent.getId().equals(sourceSnapshot.getAttachedTo());
            }
            case PermanentIsHostOfSourceAuraPredicate ignored -> {
                Permanent sourceAura = null;
                if (gameData != null && filterContext != null && filterContext.sourcePermanentId() != null) {
                    sourceAura = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                }
                if (sourceAura == null && gameData != null && sourceCardId != null) {
                    sourceAura = findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                if ((sourceAura == null || !sourceAura.isAttached()) && filterContext != null
                        && filterContext.sourcePermanentSnapshot() != null
                        && (sourceAura == null || filterContext.sourcePermanentSnapshot().isAttached())) {
                    // An ability that already triggered keeps the host it had when it triggered.
                    sourceAura = filterContext.sourcePermanentSnapshot();
                }
                yield sourceAura != null && sourceAura.isAttached()
                        && sourceAura.getAttachedTo().equals(permanent.getId());
            }
            case PermanentAttachedToSourcePermanentPredicate ignored -> {
                Permanent sourcePermanent = null;
                if (gameData != null && filterContext != null && filterContext.sourcePermanentId() != null) {
                    sourcePermanent = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                }
                if (sourcePermanent == null && filterContext != null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                if (sourcePermanent == null && gameData != null && sourceCardId != null) {
                    sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                yield sourcePermanent != null && permanent.isAttached()
                        && sourcePermanent.getId().equals(permanent.getAttachedTo());
            }
            case PermanentHostedBySourcePredicate ignored -> {
                Permanent sourcePermanent = null;
                if (gameData != null && filterContext != null && filterContext.sourcePermanentId() != null) {
                    sourcePermanent = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                }
                if (sourcePermanent == null && filterContext != null) {
                    sourcePermanent = filterContext.sourcePermanentSnapshot();
                }
                if (sourcePermanent == null && gameData != null && sourceCardId != null) {
                    sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                yield sourcePermanent != null
                        && permanent.getHostedByRealmIds().contains(sourcePermanent.getId());
            }
            case PermanentIsAuraAttachedToCreaturePredicate ignored -> {
                if (gameData == null || !permanent.getCard().isAura() || !permanent.isAttached()) {
                    yield false;
                }
                Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                yield host != null && (GameQueryService.isStaticEvaluationActive()
                        ? isCreatureForStaticEvaluation(host)
                        : gameQueryService.isCreature(gameData, host));
            }
            case PermanentIsAuraAttachedToLandPredicate ignored -> {
                if (gameData == null || !permanent.getCard().isAura() || !permanent.isAttached()) {
                    yield false;
                }
                Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                yield host != null && gameQueryService.isLand(gameData, host);
            }
            case PermanentIsAuraAttachedToPermanentPredicate ignored -> gameData != null
                    && permanent.getCard().isAura() && permanent.isAttached()
                    && gameQueryService.findPermanentById(gameData, permanent.getAttachedTo()) != null;
            case PermanentIsAuraAttachedToPermanentControlledBySourceControllerPredicate ignored -> {
                if (gameData == null || sourceControllerId == null
                        || !permanent.getCard().isAura() || !permanent.isAttached()) {
                    yield false;
                }
                Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                yield host != null && sourceControllerId.equals(gameData.findControllerOf(host));
            }
            case PermanentIsAuraAttachedToAttackingCreatureControlledByOpponentOfSourceControllerPredicate ignored -> {
                if (gameData == null || sourceControllerId == null
                        || !permanent.getCard().isAura() || !permanent.isAttached()) {
                    yield false;
                }
                Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                UUID hostControllerId = host == null ? null : gameData.findControllerOf(host);
                yield host != null && gameQueryService.isCreature(gameData, host)
                        && host.isAttacking()
                        && hostControllerId != null
                        && !sourceControllerId.equals(hostControllerId);
            }
            case PermanentIsFaceDownPredicate ignored -> permanent.isFaceDown();
            case PermanentIsTappedPredicate ignored ->
                    permanent.isTapped();
            case PermanentCanBecomeTappedPredicate ignored ->
                    !permanent.isTapped() && (permanent.isAttacking() || !permanent.isTapRestrictedUnlessAttacking());
            case PermanentCanHaveCountersPredicate counters -> gameData == null
                    || !gameQueryService.cantHaveCounters(gameData, permanent) && switch (counters.counterType()) {
                        case PLUS_ONE_PLUS_ONE -> !gameQueryService.cantHavePlusOnePlusOneCounters(gameData, permanent);
                        case MINUS_ONE_MINUS_ONE ->
                                !gameQueryService.cantHaveMinusOneMinusOneCounters(gameData, permanent);
                        default -> true;
                    };
            case PermanentIsBestowedPredicate ignored ->
                    permanent.isBestow();
            case PermanentIsRenownedPredicate ignored ->
                    permanent.isRenowned();
            case PermanentIsSuspectedPredicate ignored ->
                    permanent.isSuspected();
            case PermanentIsHauntedPredicate ignored ->
                    gameData != null && gameData.hauntingCardToPermanentId.containsValue(permanent.getId());
            case PermanentIsTransformedPredicate ignored ->
                    permanent.isTransformed();
            case PermanentIsPairedPredicate ignored -> permanent.getPairedWithId() != null;
            case PermanentIsRingBearerPredicate ignored ->
                    gameData != null && gameQueryService.isRingBearer(gameData, permanent);
            case PermanentAttachedToSourceControllerPredicate ignored ->
                    sourceControllerId != null && permanent.isAttached()
                            && sourceControllerId.equals(permanent.getAttachedTo());
            case PermanentHasCountersPredicate hasCountersPredicate -> {
                if (hasCountersPredicate.counterType() == CounterType.ANY) {
                    boolean any = false;
                    for (CounterType type : CounterType.values()) {
                        if (type == CounterType.ANY || type == CounterType.SILVER) continue;
                        if (permanent.getCounterCount(type) > 0) {
                            any = true;
                            break;
                        }
                    }
                    yield any;
                }
                if (hasCountersPredicate.counterType() == CounterType.CHOSEN) {
                    // "A counter of that kind": the kind chosen earlier in the resolving spell or ability.
                    StackEntry resolving = gameData == null ? null : gameData.resolvingEntry != null
                            ? gameData.resolvingEntry : gameData.pendingEffectResolutionEntry;
                    yield resolving != null && resolving.chosenCounterKind()
                            .map(kind -> permanent.getCounterCount(kind) > 0).orElse(false);
                }
                yield permanent.getCounterCount(hasCountersPredicate.counterType()) > 0
                        && (hasCountersPredicate.expectedLastRemovalVersion() == null
                        || hasCountersPredicate.expectedLastRemovalVersion().equals(permanent.getLastCounterRemovalVersions()
                        .getOrDefault(hasCountersPredicate.counterType(), 0L)));
            }
            case PermanentHasAtLeastCountersPredicate atLeastCountersPredicate ->
                    permanent.getCounterCount(atLeastCountersPredicate.counterType())
                            >= atLeastCountersPredicate.minimum();
            case PermanentCounterCountAtLeastPredicate counterCountPredicate ->
                    permanent.getCounterCount(counterCountPredicate.counterType()) >= counterCountPredicate.threshold();
        };
    }

    private boolean matchesCharacteristicPredicate(Permanent permanent, PermanentCharacteristicPredicate predicate,
                                                   FilterContext filterContext) {
        GameData gameData = filterContext != null ? filterContext.gameData() : null;
        UUID sourceCardId = filterContext != null ? filterContext.sourceCardId() : null;
        UUID sourceControllerId = filterContext != null ? filterContext.sourceControllerId() : null;
        return switch (predicate) {
            // First what cards ask most often, as a switch tries its cases in order.
            case PermanentIsCreaturePredicate ignored -> {
                if (gameData == null) {
                    yield permanent.getCard().hasType(CardType.CREATURE)
                            || permanent.getCounterCount(CounterType.AWAKENING) > 0;
                }
                yield gameQueryService.isCreature(gameData, permanent);
            }
            case PermanentHasSubtypePredicate hasSubtypePredicate -> {
                // While a CR 613 layered pass is active, subtype questions are answered from the
                // layer-4-corrected characteristic state (types decided in layer 4 are visible
                // to layer 5-7 filters and to CDA amount counts).
                CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
                if (layered != null) {
                    yield matchesPermanentPredicate(layered, permanent, hasSubtypePredicate, filterContext);
                }
                if (gameData != null && !GameQueryService.isStaticEvaluationActive()) {
                    yield gameQueryService.hasEffectiveSubtype(gameData, permanent, hasSubtypePredicate.subtype());
                }
                boolean creatureSubtype = gameQueryService.isCreatureSubtype(hasSubtypePredicate.subtype());
                if (gameData != null && BASIC_LAND_SUBTYPES.contains(hasSubtypePredicate.subtype())) {
                    yield gameQueryService.effectiveBasicLandTypes(gameData, permanent)
                            .contains(hasSubtypePredicate.subtype());
                }
                if (gameData != null && !creatureSubtype && !GameQueryService.isStaticEvaluationActive()) {
                    yield gameQueryService.hasEffectiveSubtype(gameData, permanent, hasSubtypePredicate.subtype());
                }
                if (gameData != null && creatureSubtype) {
                    yield gameQueryService.effectiveCreatureSubtypes(gameData, permanent)
                            .contains(hasSubtypePredicate.subtype());
                }
                if (gameData != null) {
                    yield gameQueryService.computeStaticBonus(gameData, permanent).grantedSubtypes()
                            .contains(hasSubtypePredicate.subtype())
                            || permanent.getCard().getSubtypes().contains(hasSubtypePredicate.subtype());
                }
                yield permanent.getCard().getSubtypes().contains(hasSubtypePredicate.subtype())
                        || (creatureSubtype && permanent.hasKeyword(Keyword.CHANGELING));
            }
            case PermanentIsArtifactPredicate ignored -> {
                if (gameData == null) {
                    yield gameQueryService.isArtifact(permanent);
                }
                yield gameQueryService.isArtifact(gameData, permanent);
            }
            case PermanentIsLandPredicate ignored -> {
                if (gameData == null) {
                    yield permanent.getCard().hasType(CardType.LAND);
                }
                yield gameQueryService.isLand(gameData, permanent);
            }
            case PermanentHasKeywordPredicate hasKeywordPredicate -> {
                if (hasKeywordPredicate.printedOnly()) {
                    yield hasPrintedKeyword(permanent, hasKeywordPredicate.keyword());
                }
                if (gameData == null) {
                    yield permanent.hasKeyword(hasKeywordPredicate.keyword());
                }
                Keyword checkedKeyword = hasKeywordPredicate.keyword();
                if (gameQueryService.hasKeyword(gameData, permanent, checkedKeyword)) {
                    yield true;
                }
                // Last-known information of a permanent that already left the battlefield: the layered
                // board no longer knows its keyword counters, so read them off the snapshot itself.
                if (gameQueryService.findPermanentById(gameData, permanent.getId()) != null) {
                    yield false;
                }
                yield (permanent.hasKeyword(checkedKeyword)
                        && !gameQueryService.computeStaticBonus(gameData, permanent).removedKeywords().contains(checkedKeyword))
                        || keywordGrantedByAttachment(gameData, permanent, checkedKeyword);
            }
            case PermanentHasProtectionFromColorPredicate hasProtectionPredicate -> {
                if (gameData == null) {
                    yield hasRecursionSafeProtectionFrom(permanent, hasProtectionPredicate.color());
                }
                yield gameQueryService.hasProtectionFrom(gameData, permanent, hasProtectionPredicate.color());
            }
            case PermanentHasAnySubtypePredicate hasAnySubtypePredicate -> {
                CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
                if (layered != null) {
                    yield matchesPermanentPredicate(layered, permanent, hasAnySubtypePredicate, filterContext);
                }
                if (gameData != null && !GameQueryService.isStaticEvaluationActive()) {
                    // Answer from the layered characteristics so floating "loses all creature types"
                    // style effects (Amoeboid Changeling) are honored, like the single-subtype case.
                    yield hasAnySubtypePredicate.subtypes().stream()
                            .anyMatch(subtype -> gameQueryService.hasEffectiveSubtype(gameData, permanent, subtype));
                }
                Set<CardSubtype> wanted = hasAnySubtypePredicate.subtypes();
                if (gameData == null) {
                    yield !permanent.isFaceDown() && wanted.stream()
                            .anyMatch(subtype -> GameQueryService.permanentHasSubtype(permanent, subtype));
                }
                yield !java.util.Collections.disjoint(gameQueryService.effectiveCreatureSubtypes(gameData, permanent), wanted)
                        || !permanent.isFaceDown() && permanent.getCard().getSubtypes().stream()
                        .anyMatch(subtype -> !gameQueryService.isCreatureSubtype(subtype) && wanted.contains(subtype));
            }
            case PermanentHasAdventurePredicate ignored ->
                    permanent.getCard().getCastingOption(AdventureCast.class).isPresent();
            case PermanentHasNonManaActivatedAbilityPredicate hasNonManaAbilityPredicate ->
                    hasNonManaActivatedAbility(gameData, permanent, hasNonManaAbilityPredicate.levelUpOnly());
            case PermanentHasExhaustAbilityPredicate ignored ->
                    hasExhaustActivatedAbility(gameData, permanent);
            case PermanentHasTapActivatedAbilityPredicate ignored ->
                    hasTapActivatedAbility(gameData, permanent);
            case PermanentHasManaAbilityPredicate ignored ->
                    hasManaAbility(gameData, permanent);
            case PermanentHasStaticEffectPredicate hasStatic ->
                    gameData == null
                            ? permanent.getCard().getStaticEffects().contains(hasStatic.effect())
                            : gameQueryService.getActiveStaticEffects(gameData, permanent).contains(hasStatic.effect())
                            || gameQueryService.computeStaticBonus(gameData, permanent).grantedEffects()
                            .contains(hasStatic.effect());
            case PermanentHasActivatedAbilityWithEffectsPredicate withEffects ->
                    effectiveActivatedAbilities(gameData, permanent).stream()
                            .anyMatch(ability -> ability.getEffects().equals(withEffects.effects()));
            case PermanentCouldProduceManaPredicate couldProduceMana ->
                    gameData != null
                            && landManaTypeSupport.manaTypesCouldProduce(gameData, permanent)
                            .contains(couldProduceMana.manaColor());
            case PermanentHasCyclingPredicate ignored ->
                    !permanent.isFaceDown() && hasCyclingAbility(permanent.getCard())
                            && (gameData == null
                            || !gameQueryService.hasLostPrintedAbilities(gameData, permanent));
            case PermanentHasMorphAbilityPredicate ignored ->
                    !permanent.isFaceDown() && permanent.getCard().getMorphCost() != null
                            && !permanent.getCard().getKeywords().contains(Keyword.DISGUISE)
                            && (gameData == null
                            || !gameQueryService.hasLostPrintedAbilities(gameData, permanent));
            case PermanentHasNoAbilitiesPredicate ignored ->
                    !hasAnyEffectiveAbility(gameData, permanent);
            case PermanentHasNoNonKeywordAbilitiesPredicate ignored ->
                    !hasAnyEffectiveNonKeywordAbility(gameData, permanent);
            case PermanentIsCommanderPredicate commander ->
                    commander.ownedBySourceController()
                            ? gameData != null && gameData.isCommanderOf(sourceControllerId, permanent)
                            : gameData == null ? permanent.isCommander() : gameData.isCommander(permanent);
            // A meld card isn't a double-faced card (CR 712.1), melded or not.
            case PermanentIsDoubleFacedPredicate ignored ->
                    !permanent.getOriginalCard().isMeldCard()
                            && permanent.getOriginalCard().getBackFaceCard() != null
                            && (permanent.getOriginalCard().isModalDoubleFaced()
                            || permanent.getOriginalCard().hasType(CardType.BATTLE)
                            || permanent.getOriginalCard().getKeywords().contains(Keyword.TRANSFORM)
                            || permanent.getOriginalCard().getKeywords().contains(Keyword.DISTURB)
                            || permanent.getOriginalCard().getActivatedAbilities(Zone.BATTLEFIELD).stream()
                                    .flatMap(ability -> ability.getEffects().stream())
                                    .anyMatch(CraftMaterialCost.class::isInstance));
            case PermanentIsHistoricPredicate ignored -> {
                boolean artifact = gameData == null
                        ? gameQueryService.isArtifact(permanent)
                        : gameQueryService.isArtifact(gameData, permanent);
                yield artifact
                        || gameQueryService.hasEffectiveSupertype(gameData, permanent, CardSupertype.LEGENDARY)
                        || hasSagaSubtype(gameData, permanent);
            }
            case com.github.laxika.magicalvibes.model.filter.PermanentChosenColorStrictlyMostCommonPredicate ignored ->
                    gameData != null && com.github.laxika.magicalvibes.model.condition.ChosenColorStrictlyMostCommonAmongOpponentNontokens
                            .isStrictlyMostCommon(gameData, permanent, sourceControllerId,
                                    candidate -> GameQueryService.isStaticEvaluationActive()
                                            ? gameQueryService.colorsForStaticEvaluation(gameData, candidate)
                                            : gameQueryService.getEffectiveColors(gameData, candidate));
            case PermanentIsEnchantmentPredicate ignored -> {
                if (gameData == null) {
                    yield gameQueryService.isEnchantment(permanent);
                }
                yield gameQueryService.isEnchantment(gameData, permanent);
            }
            case PermanentIsPlaneswalkerPredicate ignored -> {
                if (gameData == null) {
                    yield permanent.getCard().hasType(CardType.PLANESWALKER);
                }
                yield gameQueryService.isPlaneswalker(gameData, permanent);
            }
            case PermanentIsBattlePredicate ignored -> {
                if (gameData == null) {
                    yield permanent.getCard().hasType(CardType.BATTLE);
                }
                yield gameQueryService.isBattle(gameData, permanent);
            }
            case PermanentHasCardTypePredicate p -> gameData == null
                    ? permanent.getCard().hasType(p.cardType())
                    : gameQueryService.hasEffectiveCardType(gameData, permanent, p.cardType());
            case PermanentIsKindredPredicate ignored -> {
                if (gameData == null) {
                    yield permanent.getCard().hasType(CardType.KINDRED);
                }
                yield gameQueryService.isKindred(gameData, permanent);
            }
            case PermanentIsTokenPredicate ignored -> {
                // A continuous effect (Intangible Vibes) makes a creature represented by a card a token too.
                if (permanent.getCard().isToken() || permanent.isLastKnownToken()) {
                    yield true;
                }
                CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
                if (layered != null) {
                    yield layered.isTokenized();
                }
                yield gameData != null && !GameQueryService.isStaticEvaluationActive()
                        && gameQueryService.isToken(gameData, permanent);
            }
            case PermanentHasSupertypePredicate hasSupertypePredicate -> {
                // While static abilities are being assembled the in-progress layered state answers; otherwise the
                // one supertype read, which judges a permanent off the layered board too.
                CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
                if (layered != null && (gameData == null || GameQueryService.isStaticEvaluationActive())) {
                    yield layered.hasSupertype(hasSupertypePredicate.supertype());
                }
                yield gameQueryService.hasEffectiveSupertype(gameData, permanent, hasSupertypePredicate.supertype());
            }
            case PermanentColorInPredicate colorInPredicate ->
                    colorsForPredicate(gameData, permanent).stream().anyMatch(colorInPredicate.colors()::contains);
            case PermanentIsMonocoloredPredicate ignored ->
                    // Monocolored = exactly one effective colour (colourless and multicoloured don't match).
                    colorsForPredicate(gameData, permanent).size() == 1;
            case PermanentIsColorlessPredicate ignored ->
                    // Colourless = zero effective colours.
                    colorsForPredicate(gameData, permanent).isEmpty();
            case PermanentIsMulticoloredPredicate ignored ->
                    // Multicolored = two or more effective colours (colourless and monocoloured don't match).
                    colorsForPredicate(gameData, permanent).size() >= 2;
            case PermanentHasExactlyTwoColorsPredicate ignored -> {
                CharacteristicState layeredColors = LayerSystemService.activeStateFor(permanent.getId());
                if (layeredColors != null) {
                    yield layeredColors.getColors().size() == 2;
                }
                if (gameData != null) {
                    yield gameQueryService.getEffectiveColors(gameData, permanent).size() == 2;
                }
                yield Set.copyOf(permanent.getEffectiveColors()).size() == 2;
            }
            case PermanentHasSourceChosenSubtypePredicate ignored -> {
                Permanent sourcePermanent = filterContext == null ? null : filterContext.sourcePermanentSnapshot();
                if (sourcePermanent == null && gameData != null && filterContext != null
                        && filterContext.sourcePermanentId() != null) {
                    sourcePermanent = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                }
                if (sourcePermanent == null && gameData != null && sourceCardId != null) {
                    sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                CardSubtype chosenSubtype = sourcePermanent == null ? null
                        : sourceChoices(sourcePermanent, filterContext).subtype();
                yield chosenSubtype != null
                        && matchesPermanentPredicate(permanent, new PermanentHasSubtypePredicate(chosenSubtype), filterContext);
            }
            case PermanentHasSourceChosenNamePredicate chosenNames -> {
                Permanent sourcePermanent = filterContext == null ? null : filterContext.sourcePermanentSnapshot();
                if (sourcePermanent == null && gameData != null && filterContext != null
                        && filterContext.sourcePermanentId() != null) {
                    sourcePermanent = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                }
                if (sourcePermanent == null && gameData != null && sourceCardId != null) {
                    sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                ScopedChoices choices = sourcePermanent == null ? ScopedChoices.NONE
                        : sourceChoices(sourcePermanent, filterContext);
                yield permanentHasChosenName(permanent, choices.name(), filterContext)
                        || chosenNames.includePreviouslyChosenNames()
                        && choices.namesAtResolution().stream()
                        .anyMatch(previous -> permanentHasChosenName(permanent, previous, filterContext));
            }
            case PermanentHasSourceChosenColorPredicate ignored -> {
                Permanent sourcePermanent = filterContext == null ? null : filterContext.sourcePermanentSnapshot();
                if (sourcePermanent == null && gameData != null && filterContext != null
                        && filterContext.sourcePermanentId() != null) {
                    sourcePermanent = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                }
                if (sourcePermanent == null && gameData != null && sourceCardId != null) {
                    sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                if (sourcePermanent == null) {
                    yield false;
                }
                CardColor chosenColor = sourceChoices(sourcePermanent, filterContext).color();
                yield chosenColor != null
                        && matchesPermanentPredicate(permanent,
                                new PermanentColorInPredicate(Set.of(chosenColor)), filterContext);
            }
            case PermanentHasTypeChosenThisResolutionPredicate ignored -> {
                StackEntry resolving = resolving(gameData);
                yield resolving != null && typesChosenThisResolution(resolving).stream().anyMatch(chosen ->
                        matchesPermanentPredicate(permanent, new PermanentHasSubtypePredicate(chosen), filterContext));
            }
            case PermanentHasSourceChosenParityPredicate parity ->
                    hasSourceChosenParity(permanent, parity, filterContext);
            case PermanentHasChosenParityPredicate chosenParity -> {
                StackEntry resolving = resolving(gameData);
                ManaValueParity parity = resolving == null ? null : resolving.getChosenParity();
                yield parity != null && parity.matches(switch (chosenParity.of()) {
                    case MANA_VALUE -> gameQueryService.getPermanentManaValue(gameData, permanent);
                    case POWER -> gameQueryService.getEffectivePower(gameData, permanent);
                });
            }
            case PermanentHasChosenSpellColorPredicate chosen when chosen.byItsController() -> {
                StackEntry resolving = resolving(gameData);
                CardColor color = resolving == null ? null : resolving.getChosenColors()
                        .get(gameQueryService.findPermanentController(gameData, permanent.getId()));
                yield color != null && matchesPermanentPredicate(permanent,
                        new PermanentColorInPredicate(Set.of(color)), filterContext);
            }
            case PermanentHasChosenSpellColorPredicate ignored ->
                    gameData != null
                            && gameData.chosenSpellColor != null
                            && matchesPermanentPredicate(permanent,
                                    new PermanentColorInPredicate(Set.of(gameData.chosenSpellColor)), filterContext);
            case PermanentNamedPredicate namedPredicate ->
                    CardNames.share(names(permanent, filterContext), List.of(namedPredicate.cardName()));
            case PermanentHasNoNamePredicate ignored -> {
                yield names(permanent, filterContext).isEmpty();
            }
            case PermanentNameInPredicate nameInPredicate -> {
                yield CardNames.share(names(permanent, filterContext), nameInPredicate.cardNames());
            }
            case PermanentHasCumulativeUpkeepPredicate ignored -> gameQueryService.hasCumulativeUpkeep(gameData, permanent);
        };
    }

    private boolean attacksPlayerWithMostLife(GameData gameData, Permanent permanent) {
        if (gameData == null || !permanent.isAttacking()
                || !gameData.playerIds.contains(permanent.getAttackTarget())) {
            return false;
        }
        int attackedPlayerLife = gameData.getLife(permanent.getAttackTarget());
        return gameData.orderedPlayerIds.stream()
                .allMatch(playerId -> attackedPlayerLife >= gameData.getLife(playerId));
    }

    private boolean attacksWhileSourceControllerHasMostLife(GameData gameData, Permanent permanent,
                                                             UUID sourceControllerId) {
        if (gameData == null || sourceControllerId == null || !permanent.isAttacking()) {
            return false;
        }
        int controllerLife = gameData.getLife(sourceControllerId);
        return gameData.orderedPlayerIds.stream()
                .allMatch(playerId -> controllerLife >= gameData.getLife(playerId));
    }

    private boolean attacksPlayerWithMoreLifeThanController(GameData gameData, Permanent permanent) {
        if (gameData == null || !permanent.isAttacking()
                || !gameData.playerIds.contains(permanent.getAttackTarget())) {
            return false;
        }
        UUID controllerId = gameData.findControllerOf(permanent);
        return controllerId != null
                && gameData.getLife(permanent.getAttackTarget()) > gameData.getLife(controllerId);
    }

    private boolean attacksSameTargetAsSource(GameData gameData, Permanent permanent,
                                               FilterContext filterContext) {
        if (gameData == null || filterContext == null || !permanent.isAttacking()
                || permanent.getAttackTarget() == null) {
            return false;
        }
        Permanent source = filterContext.sourcePermanentSnapshot();
        if (source == null && filterContext.sourcePermanentId() != null) {
            source = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
        }
        return source != null && source.getAttackTarget() != null
                && source.getAttackTarget().equals(permanent.getAttackTarget());
    }

    /**
     * Goad is represented by the attack requirement's "attack another player if able" marker.
     * Keep this query aligned with {@link com.github.laxika.magicalvibes.service.combat.attack.AttackLegalityService}
     * so combat-damage triggers recognize both static Auras and resolved temporary goad effects.
     */
    private boolean isGoaded(GameData gameData, Permanent permanent) {
        return gameData != null && permanent != null && gameQueryService.isGoaded(gameData, permanent);
    }

    /** Whether {@code permanent} shares a card type with {@code other}, a snapshot judged by its own types. */
    private boolean sharesCardTypeWith(Permanent permanent, FilterContext filterContext, Permanent other) {
        return sharesCardTypeWith(permanent, filterContext, other, false);
    }

    /**
     * Whether {@code permanent} shares a card type with {@code other}, a snapshot judged by its own types; with
     * {@code permanentTypesOnly} only a shared permanent type counts (CR 110.4).
     */
    private boolean sharesCardTypeWith(Permanent permanent, FilterContext filterContext, Permanent other,
                                       boolean permanentTypesOnly) {
        if (other == null) {
            return false;
        }
        GameData gameData = filterContext.gameData();
        Set<CardType> permanentTypes = gameData == null
                ? cardTypesWithoutGameData(permanent)
                : gameQueryService.getEffectiveCardTypes(gameData, permanent);
        return sharesType(cardTypesWithoutGameData(other), permanentTypes, permanentTypesOnly);
    }

    /**
     * Whether {@code permanent} shares a card type (with {@code permanentTypesOnly}, a permanent type, CR 110.4) with
     * the triggering permanent: the one on the battlefield with its current types, otherwise as it last existed there
     * (CR 608.2h), its departure snapshot or the context's.
     */
    private boolean sharesCardTypeWithTriggeringPermanent(Permanent permanent, FilterContext filterContext,
                                                          boolean permanentTypesOnly) {
        Permanent triggering = liveTriggeringPermanent(filterContext);
        if (triggering == null) {
            Permanent lastKnown = departedTriggeringPermanent(filterContext);
            if (lastKnown == null && filterContext != null) {
                lastKnown = filterContext.triggeringPermanentSnapshot();
            }
            return sharesCardTypeWith(permanent, filterContext, lastKnown, permanentTypesOnly);
        }
        Set<CardType> triggeringTypes = gameQueryService.getEffectiveCardTypes(filterContext.gameData(), triggering);
        return sharesType(triggeringTypes, gameQueryService.getEffectiveCardTypes(filterContext.gameData(), permanent),
                permanentTypesOnly);
    }

    private static boolean sharesType(Set<CardType> types, Set<CardType> otherTypes, boolean permanentTypesOnly) {
        return types.stream()
                .filter(type -> !permanentTypesOnly || type.isPermanentType())
                .anyMatch(otherTypes::contains);
    }

    /** The triggering permanent as it last existed on the battlefield, once it left this turn (CR 608.2h). */
    private Permanent departedTriggeringPermanent(FilterContext filterContext) {
        if (filterContext == null || filterContext.gameData() == null || filterContext.triggeringPermanentId() == null) {
            return null;
        }
        UUID triggeringPermanentId = filterContext.triggeringPermanentId();
        return filterContext.gameData().turnRecords.departedPermanentSnapshots.values().stream()
                .filter(snapshot -> snapshot.getId().equals(triggeringPermanentId))
                .findFirst().orElse(null);
    }

    /** The permanent {@link FilterContext#triggeringPermanentId()} names, while it is on the battlefield. */
    /**
     * Whether {@code permanent} shares a creature type with a permanent read as its last-known card (CR 608.2h): the
     * permanent's creature types as the layers give them now, the card's as they were when it left, which already
     * include the layers' changes (every creature type for a changeling whose types nothing replaced), so no effect
     * is applied to them again.
     */
    private boolean sharesCreatureTypeWithLastKnownCard(GameData gameData, Permanent permanent, Card lastKnown) {
        Set<CardSubtype> permanentTypes = gameQueryService.effectiveCreatureSubtypes(gameData, permanent);
        Set<CardSubtype> lastKnownTypes = lastKnown.getSubtypes().stream()
                .filter(gameQueryService::isCreatureSubtype)
                .collect(java.util.stream.Collectors.toSet());
        return permanentTypes.stream().anyMatch(lastKnownTypes::contains);
    }

    private Permanent liveTriggeringPermanent(FilterContext filterContext) {
        if (filterContext == null || filterContext.gameData() == null || filterContext.triggeringPermanentId() == null) {
            return null;
        }
        return gameQueryService.findPermanentById(filterContext.gameData(), filterContext.triggeringPermanentId());
    }

    private boolean sharesCardTypeWithTargetCard(Permanent permanent, FilterContext filterContext) {
        if (filterContext == null || filterContext.gameData() == null
                || filterContext.targetCardId() == null) {
            return false;
        }
        Card targetCard = gameQueryService.findCardInGraveyardById(
                filterContext.gameData(), filterContext.targetCardId());
        if (targetCard == null) {
            return false;
        }
        Set<CardType> permanentTypes = gameQueryService.getEffectiveCardTypes(
                filterContext.gameData(), permanent);
        return !Collections.disjoint(permanentTypes, gameQueryService.getCardTypes(
                targetCard, filterContext.gameData(), targetCard.getOwnerId()));
    }

    private Set<CardType> cardTypesWithoutGameData(Permanent permanent) {
        Set<CardType> cardTypes = EnumSet.noneOf(CardType.class);
        if (permanent.isFaceDown()) {
            cardTypes.addAll(permanent.getFaceDownCardTypes());
        } else {
            if (permanent.getCard().getType() != null) {
                cardTypes.add(permanent.getCard().getType());
            }
            cardTypes.addAll(permanent.getCard().getAdditionalTypes());
        }
        return cardTypes;
    }

    private boolean isCreatureForStaticEvaluation(Permanent permanent) {
        CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
        if (layered != null) {
            return layered.hasCardType(CardType.CREATURE);
        }
        return permanent.getCard().hasType(CardType.CREATURE)
                || permanent.getCounterCount(CounterType.AWAKENING) > 0;
    }

    /**
     * Recursion-safe variant for callers running inside static-bonus assembly: the static effect
     * handlers and {@link com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService}.
     * The fully layered {@link #matchesPermanentPredicate(Permanent, PermanentPredicate, FilterContext)}
     * would re-enter {@code GameQueryService.computeStaticBonus}, which is what is currently being
     * computed, so every leaf is answered from the in-flight {@link CharacteristicState} while a
     * pass is active and from the permanent's own stored state otherwise.
     *
     * <p>A {@code null} predicate matches â€” this evaluates scope filters, where "no filter" means
     * "every permanent in scope", not the "no predicate, no match" of a target predicate.
     *
     * <p>Only the predicates that have a recursion-safe answer are accepted. The rest throw rather
     * than degrading to the {@code null}-GameData fallback, which for a predicate that genuinely
     * needs the board (controlled-by-source, is-blocked) is a silent {@code false} â€” a wrong answer
     * dressed as a legitimate one.
     *
     * <p>The context supplies the board shape and the source's identity, which some predicates
     * need to answer at all. It is deliberately <em>not</em> passed down to the characteristic
     * leaves: those stay on the recursion-safe path whether or not a {@code GameData} is at hand,
     * because having one is exactly what would let them re-enter the assembly.
     */
    public boolean matchesStaticFilter(Permanent permanent, PermanentPredicate predicate, FilterContext context) {
        if (predicate == null) return true;
        // CR 613.6: when this exact filter instance was already evaluated by the layer-4 pass
        // (effect parts of one printed ability share the filter object), every later-layer part
        // applies to the layer-4-determined set â€” re-evaluating against the finished states
        // would let a self-referencing filter (Bludgeon Brawl's "non-Equipment artifact")
        // negate its own output.
        Boolean layer4Verdict = LayerSystemService.activeL4FilterVerdict(predicate, permanent.getId());
        if (layer4Verdict != null) {
            return layer4Verdict;
        }
        return switch (predicate) {
            case PermanentNotPredicate p -> !matchesStaticFilter(permanent, p.predicate(), context);
            case PermanentIsSourceCardPredicate ignored -> context != null
                    && (sourceObjectId(context) != null
                    ? permanent.getId().equals(sourceObjectId(context))
                    : context.sourceCardId() != null
                    && (permanent.getOriginalCard().getId().equals(context.sourceCardId())
                    || permanent.getCard().getId().equals(context.sourceCardId())));
            case PermanentOwnedBySourceControllerPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID sourceControllerId = context == null ? null : context.sourceControllerId();
                UUID currentControllerId = gameData == null ? null : gameData.findControllerOf(permanent);
                UUID ownerId = gameData == null ? null : gameData.defaultControllerOf(permanent.getId());
                yield sourceControllerId != null && sourceControllerId.equals(ownerId)
                        && currentControllerId != null;
            }
            case PermanentControlledBySourceControllerPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID sourceControllerId = context == null ? null : context.sourceControllerId();
                UUID currentControllerId = gameData == null ? null : gameData.findControllerOf(permanent);
                yield sourceControllerId != null && sourceControllerId.equals(currentControllerId);
            }
            case PermanentControlledBySourceChosenPlayerPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID chosenPlayerId = sourceChosenPlayerId(context);
                yield gameData != null && chosenPlayerId != null
                        && chosenPlayerId.equals(gameData.findControllerOf(permanent));
            }
            case PermanentIsRingBearerPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null && gameQueryService.isRingBearer(gameData, permanent);
            }
            case PermanentControlledByMonarchPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null && gameData.monarchPlayerId != null
                        && gameData.monarchPlayerId.equals(gameData.findControllerOf(permanent));
            }
            case PermanentAllOfPredicate p ->
                    p.predicates().stream().allMatch(nested -> matchesStaticFilter(permanent, nested, context));
            case PermanentAnyOfPredicate p ->
                    p.predicates().stream().anyMatch(nested -> matchesStaticFilter(permanent, nested, context));
            case PermanentAdjacentToSourcePredicate ignored ->
                    isAdjacentToSource(permanent, context);
            case PermanentIsEnchantedPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null && gameQueryService.isEnchanted(gameData, permanent);
            }
            case PermanentHasAtLeastAttachedAurasPredicate p -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null && countAttachedAuras(gameData, permanent) >= p.minimum();
            }
            case PermanentHasAttachedPermanentPredicate p -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null && p.predicate() != null
                        && gameData.anyPermanentMatches(attached -> attached.isAttached()
                        && permanent.getId().equals(attached.getAttachedTo())
                        && matchesStaticFilter(attached, p.predicate(), context));
            }
            case PermanentAttachedToCreatureControlledBySourceControllerPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID sourceControllerId = context == null ? null : context.sourceControllerId();
                if (gameData == null || sourceControllerId == null || !permanent.isAttached()) {
                    yield false;
                }
                Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                UUID hostControllerId = host == null ? null : gameData.findControllerOf(host);
                yield host != null && matchesStaticLeaf(host, new PermanentIsCreaturePredicate())
                        && sourceControllerId.equals(hostControllerId);
            }
            case PermanentIsEnchantedBySourceControllerAuraPredicate ignored ->
                    hasAuraControlledBySourceControllerAttachedTo(
                            context == null ? null : context.gameData(), permanent,
                            context == null ? null : context.sourceControllerId());
            case PermanentIsAuraAttachedToCreaturePredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                if (gameData == null || !permanent.getCard().isAura() || !permanent.isAttached()) {
                    yield false;
                }
                Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                yield host != null && isCreatureForStaticEvaluation(host);
            }
            case PermanentControllerControlsPermanentPredicate p ->
                    controllerControlsMatchingStatic(permanent, p, context);
            case PermanentControllerControlsPermanentCountAtMostPredicate p ->
                    controllerControlsAtMostMatchingStatic(permanent, p, context);
            case PermanentIsCommanderPredicate commander -> {
                GameData gameData = context == null ? null : context.gameData();
                if (commander.ownedBySourceController()) {
                    yield gameData != null && gameData.isCommanderOf(context.sourceControllerId(), permanent);
                }
                yield gameData == null ? permanent.isCommander() : gameData.isCommander(permanent);
            }
            case PermanentSharesNameWithAnotherControlledPermanentPredicate ignored ->
                    sharesNameWithAnotherControlledPermanentStatic(permanent, context);
            case PermanentSharesNameWithControlledCreatureOrGraveyardCreaturePredicate ignored ->
                    sharesNameWithControlledCreatureOrGraveyardCreatureStatic(permanent, context);
            case PermanentHasGreatestManaValueAmongAllCreaturesPredicate ignored ->
                    hasGreatestManaValueAmongAllCreaturesStatic(permanent, context);
            case PermanentHasGreatestManaValueAmongAllArtifactsPredicate ignored ->
                    hasGreatestManaValueAmongAllArtifactsStatic(permanent, context);
            case PermanentHasGreatestManaValueAmongControllerCreaturesOrPlaneswalkersPredicate ignored ->
                    hasGreatestManaValueAmongControllerCreaturesOrPlaneswalkersStatic(permanent, context);
            case PermanentHasGreatestManaValueAmongControllerPermanentsPredicate greatest ->
                    hasGreatestManaValueAmongControllerPermanents(context == null ? null : context.gameData(),
                            permanent, greatest.among());
            case PermanentInCombatWithSourcePredicate ignored -> inCombatWithSourceStatic(permanent, context);
            case PermanentDealtCombatDamageToPlayerThisCombatPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null
                        && !CombatHistory.playersDealtCombatDamageBy(gameData.turnHistory(), permanent.getId()).isEmpty();
            }
            case PermanentDealtCombatDamageToPlayerThisTurnPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null && DamageHistory.any(gameData.turnHistory(), DamageHistory.combat()
                        .and(DamageHistory.by(permanent.getId())).and(DamageHistory.toAnyPlayer()));
            }
            case PermanentFoughtThisTurnPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null
                        && gameQueryService.isCreature(gameData, permanent)
                        && KeywordActionHistory.fought(gameData.turnHistory(), permanent.getId());
            }
            case PermanentDealtCombatDamageToSourceControllerThisTurnPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID sourceControllerId = context == null ? null : context.sourceControllerId();
                yield gameData != null && sourceControllerId != null
                        && DamageHistory.any(gameData.turnHistory(), DamageHistory.combat()
                        .and(DamageHistory.by(permanent.getId())).and(DamageHistory.toPlayer(sourceControllerId)));
            }
            case PermanentSharesNameWithImprintedCardPredicate ignored -> context != null
                    && sharesNameWithImprintedCard(context.gameData(), permanent, context.sourceCardId(), context);
            case PermanentHasSameNameAsSourcePredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID sourceCardId = context == null ? null : context.sourceCardId();
                if (gameData == null || sourceCardId == null) {
                    yield false;
                }
                Permanent sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                if (sourcePermanent == null && context != null) {
                    sourcePermanent = context.sourcePermanentSnapshot();
                }
                if (sourcePermanent == null) {
                    yield false;
                }
                yield CardNames.share(names(permanent, context), names(sourcePermanent, context));
            }
            case PermanentHasSourceChosenSubtypePredicate ignored -> {
                CardSubtype chosen = sourceChosenSubtype(context);
                yield chosen != null
                        && matchesStaticLeaf(permanent, new PermanentHasSubtypePredicate(chosen));
            }
            case PermanentHasSourceChosenNamePredicate chosenNames -> {
                Permanent source = context == null ? null : context.sourcePermanentSnapshot();
                if (source == null && context != null && context.gameData() != null
                        && context.sourcePermanentId() != null) {
                    source = gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
                }
                ScopedChoices choices = source == null ? ScopedChoices.NONE : sourceChoices(source, context);
                yield permanentHasChosenName(permanent, choices.name(), context)
                        || chosenNames.includePreviouslyChosenNames()
                        && choices.namesAtResolution().stream()
                        .anyMatch(previous -> permanentHasChosenName(permanent, previous, context));
            }
            case PermanentHasSourceChosenColorPredicate ignored -> {
                CardColor chosen = sourceChosenColor(context);
                yield chosen != null
                        && matchesStaticLeaf(permanent, new PermanentColorInPredicate(Set.of(chosen)));
            }
            // What a resolution chose is a resolving effect's, never a static ability's.
            case PermanentHasTypeChosenThisResolutionPredicate ignored -> false;
            case PermanentControlledByPlayersPredicate ignored -> false;
            case PermanentHasChosenParityPredicate ignored -> false;
            // Fixed to the colors they read as the ability resolves (DamageSourceFilters).
            case PermanentSharesColorWithImprintedCardPredicate ignored -> false;
            case PermanentSharesColorWithActivationManaPredicate ignored -> false;
            case PermanentSharesColorWithProducedManaPredicate ignored -> false;
            case PermanentHasSourceChosenParityPredicate parity -> hasSourceChosenParity(permanent, parity, context);
            // What each controller chose is a resolving effect's, never a static ability's.
            case PermanentHasChosenSpellColorPredicate chosen when chosen.byItsController() -> false;
            case PermanentHasChosenSpellColorPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null && gameData.chosenSpellColor != null
                        && matchesStaticLeaf(permanent,
                                new PermanentColorInPredicate(Set.of(gameData.chosenSpellColor)));
            }
            case PermanentColorInPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasAnySubtypePredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasCountersPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentReceivedPlusOnePlusOneCounterThisTurnPredicate counterPredicate -> {
                GameData gameData = context == null ? null : context.gameData();
                yield receivedPlusOneCountersThisTurn(gameData, permanent, counterPredicate,
                        context == null ? null : context.sourceControllerId());
            }
            case PermanentEnteredBattlefieldThisTurnPredicate enteredPredicate ->
                    enteredBattlefieldThisTurn(context == null ? null : context.gameData(), permanent,
                            enteredPredicate.underSourceControllersControl() && context != null
                                    ? context.sourceControllerId() : null);
            case PermanentTurnedFaceUpThisTurnPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null
                        && PermanentStatusHistory.turnedFaceUp(gameData.turnHistory(), permanent.getId());
            }
            case PermanentHasAtLeastCountersPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasExhaustAbilityPredicate ignored ->
                    hasExhaustActivatedAbilityForStaticEvaluation(permanent, context);
            case PermanentHasManaAbilityPredicate ignored ->
                    hasManaAbilityForStaticEvaluation(permanent, context);
            case PermanentCounterCountAtLeastPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasKeywordPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasMorphAbilityPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasCyclingPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasNoAbilitiesPredicate ignored ->
                    !hasAnyEffectiveAbilityFromLayeredState(permanent,
                            LayerSystemService.activeStateFor(permanent.getId()), context);
            case PermanentHasNoNonKeywordAbilitiesPredicate ignored ->
                    !hasAnyEffectiveNonKeywordAbilityFromLayeredState(permanent,
                            LayerSystemService.activeStateFor(permanent.getId()), context);
            case PermanentHasSubtypePredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasAdventurePredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentCastForWarpCostPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasSupertypePredicate p -> gameQueryService.hasEffectiveSupertype(
                    context == null ? null : context.gameData(), permanent, p.supertype());
            case PermanentIsArtifactPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsDoubleFacedPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsAttackingPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsAttackingAlonePredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield isAttackingAlone(gameData, permanent);
            }
            case PermanentIsAttackingOrBlockingAlonePredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield isAttackingOrBlockingAlone(gameData, permanent);
            }
            case PermanentIsAttackingEnchantedPlayerPredicate ignored -> {
                UUID enchantedPlayerId = sourceAttachedPlayerId(context);
                yield permanent.isAttacking() && enchantedPlayerId != null
                        && enchantedPlayerId.equals(permanent.getAttackTarget());
            }
            case PermanentIsAttackingRememberedPlayerPredicate ignored -> {
                Permanent source = context == null ? null : context.sourcePermanentSnapshot();
                if (source == null && context != null && context.gameData() != null
                        && context.sourcePermanentId() != null) {
                    source = gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
                }
                UUID rememberedPlayerId = source == null ? null : sourceChoices(source, context).player();
                yield permanent.isAttacking() && rememberedPlayerId != null
                        && rememberedPlayerId.equals(permanent.getAttackTarget());
            }
            case PermanentIsAttackingDefendingPlayerPredicate ignored -> {
                UUID defendingPlayerId = context == null ? null : context.defendingPlayerId();
                yield permanent.isAttacking() && defendingPlayerId != null
                        && defendingPlayerId.equals(permanent.getAttackTarget());
            }
            case PermanentIsAttackingMonarchPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield permanent.isAttacking() && gameData != null
                        && gameData.monarchPlayerId != null
                        && gameData.monarchPlayerId.equals(permanent.getAttackTarget())
                        && gameData.playerIds.contains(permanent.getAttackTarget());
            }
            case PermanentAttackedDuringControllersLastTurnPredicate ignored ->
                    attackedDuringControllersLastTurn(context == null ? null : context.gameData(), permanent);
            case PermanentIsAttackingOpponentOfSourceControllerPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID sourceControllerId = context == null ? null : context.sourceControllerId();
                yield permanent.isAttacking() && sourceControllerId != null && gameData != null
                        && gameData.playerIds.contains(permanent.getAttackTarget())
                        && !sourceControllerId.equals(permanent.getAttackTarget());
            }
            case PermanentIsAttackingOpponentOrTheirPlaneswalkerPredicate ignored -> false;
            case PermanentIsAttackingSourceControllerPredicate ignored -> {
                // Recursion-safe: attack state and attack target are stored on the permanent, so
                // "creatures attacking you" only needs the source controller from the context
                // (Boarded Window, Watchdog).
                UUID sourceControllerId = context == null ? null : context.sourceControllerId();
                yield permanent.isAttacking() && sourceControllerId != null
                        && sourceControllerId.equals(permanent.getAttackTarget());
            }
            case PermanentIsBlockingPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsBlockedPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null && permanent.isAttacking() && isBlocked(gameData, permanent);
            }
            case PermanentIsUnblockedAttackingPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null
                        && gameData.currentStep != null
                        && !gameData.currentStep.isBeforeBlockersDeclared()
                        && permanent.isAttacking()
                        && !isBlocked(gameData, permanent);
            }
            case PermanentIsCreaturePredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsDamagedPredicate ignored -> permanent.getMarkedDamage() > 0;
            case PermanentIsEnchantmentPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasCardTypePredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsEquippedPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                yield gameData != null && gameQueryService.isEquipped(gameData, permanent);
            }
            case PermanentIsGoadedPredicate ignored ->
                    isGoaded(context == null ? null : context.gameData(), permanent);
            case PermanentIsModifiedPredicate ignored ->
                    isModified(context == null ? null : context.gameData(), permanent, context);
            case PermanentIsFaceDownPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsHistoricPredicate ignored -> matchesPermanentPredicate(
                    LayerSystemService.activeStateFor(permanent.getId()), permanent, predicate, context);
            case PermanentIsKindredPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsAuraAttachedToPermanentControlledBySourceControllerPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID sourceControllerId = context == null ? null : context.sourceControllerId();
                if (gameData == null || sourceControllerId == null
                        || !permanent.getCard().isAura() || !permanent.isAttached()) {
                    yield false;
                }
                Permanent host = gameQueryService.findPermanentById(gameData, permanent.getAttachedTo());
                yield host != null && sourceControllerId.equals(gameData.findControllerOf(host));
            }
            case PermanentIsLastKnownHostOfSourceAuraPredicate ignored -> {
                Permanent sourceAura = context == null ? null : context.sourcePermanentSnapshot();
                yield sourceAura != null && permanent.getId().equals(sourceAura.getAttachedTo());
            }
            case PermanentIsHostOfSourceAuraPredicate ignored -> {
                // Recursion-safe: attachment state is stored on the source snapshot, not derived
                // through computeStaticBonus. Used by Vampirism-style "other than enchanted creature".
                Permanent sourceAura = context == null ? null : context.sourcePermanentSnapshot();
                yield sourceAura != null && sourceAura.isAttached()
                        && sourceAura.getAttachedTo().equals(permanent.getId());
            }
            case PermanentAttachedToSourcePermanentPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID sourceCardId = context == null ? null : context.sourceCardId();
                Permanent sourcePermanent = null;
                if (gameData != null && context != null && context.sourcePermanentId() != null) {
                    sourcePermanent = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
                }
                if (sourcePermanent == null && context != null) {
                    sourcePermanent = context.sourcePermanentSnapshot();
                }
                if (sourcePermanent == null && gameData != null && sourceCardId != null) {
                    sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                yield sourcePermanent != null && permanent.isAttached()
                        && sourcePermanent.getId().equals(permanent.getAttachedTo());
            }
            case PermanentHostedBySourcePredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID sourceCardId = context == null ? null : context.sourceCardId();
                Permanent sourcePermanent = null;
                if (gameData != null && context != null && context.sourcePermanentId() != null) {
                    sourcePermanent = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
                }
                if (sourcePermanent == null && context != null) {
                    sourcePermanent = context.sourcePermanentSnapshot();
                }
                if (sourcePermanent == null && gameData != null && sourceCardId != null) {
                    sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                yield sourcePermanent != null
                        && permanent.getHostedByRealmIds().contains(sourcePermanent.getId());
            }
            case PermanentPutOntoBattlefieldBySourcePredicate ignored -> {
                UUID sourceId = context == null ? null : context.sourcePermanentId() != null
                        ? context.sourcePermanentId()
                        : context.sourcePermanentSnapshot() == null ? null : context.sourcePermanentSnapshot().getId();
                yield sourceId != null && sourceId.equals(permanent.getPutOntoBattlefieldWithAbilitySourcePermanentId());
            }
            case PermanentIsSourcePermanentPredicate ignored -> {
                UUID sourcePermanentId = context == null ? null : context.sourcePermanentId();
                if (sourcePermanentId != null) {
                    yield sourcePermanentId.equals(permanent.getId());
                }
                Permanent source = context == null ? null : context.sourcePermanentSnapshot();
                yield source != null && source.getId().equals(permanent.getId());
            }
            case PermanentIsPairedPredicate ignored -> permanent.getPairedWithId() != null;
            case PermanentTappedForSourceAbilitiesThisTurnPredicate ignored -> {
                UUID sourceId = sourcePermanentId(context);
                yield sourceId != null && context.gameData() != null
                        && ActivationHistory.permanentsTappedFor(context.gameData().turnHistory(), sourceId)
                        .contains(permanent.getId());
            }
            case PermanentIsSourceOrPairedPredicate ignored -> {
                Permanent source = context == null ? null : context.sourcePermanentSnapshot();
                if (context != null && context.gameData() != null && context.sourcePermanentId() != null) {
                    source = gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
                }
                yield source != null && (source.getId().equals(permanent.getId())
                        || source.getId().equals(permanent.getPairedWithId()));
            }
            case PermanentIsTriggeringPermanentPredicate ignored -> {
                UUID triggeringPermanentId = context == null ? null : context.triggeringPermanentId();
                yield triggeringPermanentId != null && triggeringPermanentId.equals(permanent.getId());
            }
            case PermanentIsTargetOfTriggeringSpellPredicate ignored -> context != null
                    && context.triggeringSpellTargetIds().contains(permanent.getId());
            case PermanentCreatedBySourcePredicate ignored -> context != null && context.gameData() != null
                    && context.sourcePermanentId() != null
                    && context.gameData().sourceCreatedTokens
                    .getOrDefault(context.sourcePermanentId(), java.util.Set.of()).contains(permanent.getId());
            case PermanentIsChosenPermanentPredicate chosen -> {
                Permanent source = context == null ? null : context.sourcePermanentSnapshot();
                if (context != null && context.gameData() != null && context.sourcePermanentId() != null) {
                    source = gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
                }
                yield source != null && permanent.getId().equals(source.getLinkedChoice(chosen.link(),
                        context == null ? null : context.gainLink()));
            }
            case PermanentSharesColorWithEquippedCreaturePredicate ignored -> {
                // Recursion-safe: both colour sets come from the in-flight layer state (or the
                // permanents' own stored colours), never from computeStaticBonus. Konda's Banner.
                Permanent equipped = equippedCreatureStatic(context);
                if (equipped == null) {
                    yield false;
                }
                Set<CardColor> equippedColors = recursionSafeColors(context == null ? null : context.gameData(), equipped);
                yield !equippedColors.isEmpty()
                        && recursionSafeColors(context == null ? null : context.gameData(), permanent).stream().anyMatch(equippedColors::contains);
            }
            case PermanentSharesCreatureTypeWithEquippedCreaturePredicate ignored -> {
                Permanent equipped = equippedCreatureStatic(context);
                yield equipped != null && sharesCreatureType(permanent, equipped);
            }
            case PermanentSharesCreatureTypeWithEnchantedCreaturePredicate ignored -> {
                Permanent enchanted = enchantedCreatureStatic(context);
                yield enchanted != null && sharesCreatureType(permanent, enchanted);
            }
            case PermanentIsLandPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsColorlessPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsMulticoloredPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsPlaneswalkerPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsBestowedPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsRenownedPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsSuspectedPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsTappedPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentCanBecomeTappedPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsTokenPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsTransformedPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentIsHauntedPredicate ignored -> context != null && context.gameData() != null
                    && context.gameData().hauntingCardToPermanentId.containsValue(permanent.getId());
            case PermanentNamedPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentHasNoNamePredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentNameInPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            // Recursion-safe: asking GameQueryService.hasProtectionFrom would re-enter the
            // static-bonus assembly that is currently running for another permanent.
            case PermanentHasProtectionFromColorPredicate p -> hasRecursionSafeProtectionFrom(permanent, p.color());
            case PermanentPowerAtLeastPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentPowerAtMostPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentBasePowerAtMostPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentBasePowerToughnessPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentBaseToughnessAtMostPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentBasePowerEqualsPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentBaseToughnessEqualsPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentPowerToughnessTotalAtLeastPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentPowerToughnessTotalAtMostPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentMaxManaValuePredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentMinManaValuePredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentManaValueParityPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentManaValueEqualsTriggeringSpellPredicate ignored -> false;
            case PermanentManaValueEqualsTriggeringPermanentPredicate ignored -> {
                GameData gameData = context == null ? null : context.gameData();
                UUID triggeringPermanentId = context == null ? null : context.triggeringPermanentId();
                Permanent triggeringPermanent = gameData == null || triggeringPermanentId == null
                        ? null : gameQueryService.findPermanentById(gameData, triggeringPermanentId);
                yield triggeringPermanent != null
                        && gameQueryService.getPermanentManaValue(gameData, permanent)
                        == gameQueryService.getPermanentManaValue(gameData, triggeringPermanent);
            }
            case PermanentToughnessAtMostPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentToughnessGreaterThanPowerPredicate ignored -> matchesStaticLeaf(permanent, predicate);
            case PermanentTruePredicate ignored -> matchesStaticLeaf(permanent, predicate);
            default -> throw new IllegalArgumentException(
                    "Unsupported static filter predicate: " + predicate.getClass().getSimpleName());
        };
    }

    /**
     * The permanent the source is or was, {@code null} for a source known only by its card. A card that left the
     * battlefield and came back is another object (CR 400.7), so the permanent decides before the card does.
     */
    private static UUID sourceObjectId(FilterContext context) {
        if (context.sourcePermanentId() != null) {
            return context.sourcePermanentId();
        }
        return context.sourcePermanentSnapshot() == null ? null : context.sourcePermanentSnapshot().getId();
    }

    private static boolean enteredBattlefieldThisTurn(GameData gameData, Permanent permanent,
                                                      UUID enteredUnderControlOf) {
        if (gameData == null) {
            return false;
        }
        TurnHistory history = gameData.turnHistory();
        return enteredUnderControlOf == null ? EntryHistory.permanentEntered(history, permanent)
                : EntryHistory.permanentEnteredUnder(history, permanent, enteredUnderControlOf);
    }

    /**
     * One recursion-safe leaf, bypassing the CR 613.6 layer-4 verdict memo that
     * {@link #matchesStaticFilter} consults. Use this for a predicate the evaluator or a caller
     * builds itself rather than one taken from a card's ability: the memo is keyed by filter
     * instance and most leaf predicates are component-less records, so a locally constructed
     * instance compares equal to some unrelated ability's filter and would collect that ability's
     * verdict. Only a filter that really is the ability's own may consult the memo.
     */
    /**
     * Protection from a color without consulting {@code GameQueryService.computeStaticBonus}:
     * the in-flight layer-6 state when a CR 613 pass is running (it already carries the
     * permanent's own printed protection plus any grants applied so far), the printed static
     * ability otherwise.
     */
    private boolean hasRecursionSafeProtectionFrom(Permanent permanent, CardColor color) {
        if (color == null) return false;
        CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
        if (layered != null) {
            return layered.hasProtectionColor(color);
        }
        for (CardEffect effect : permanent.getCard().getStaticEffects()) {
            if (effect instanceof ProtectionGrantingEffect protection
                    && protection.protectionSubject() == null
                    && gameQueryService.protectionColorsForStaticEvaluation(null, protection, permanent, null)
                            .contains(color)) {
                return true;
            }
        }
        return false;
    }

    private boolean ownedBySourceController(Permanent permanent, FilterContext context) {
        if (context == null || context.sourceControllerId() == null || context.gameData() == null) {
            return false;
        }
        Card originalCard = permanent.getOriginalCard();
        GameData gameData = context.gameData();
        if (gameData.stolenCreatures.containsKey(permanent.getId())) {
            return gameData.stolenCreatures.get(permanent.getId()).equals(context.sourceControllerId());
        }
        if (originalCard.getOwnerId() != null) {
            return originalCard.getOwnerId().equals(context.sourceControllerId());
        }
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield != null && battlefield.contains(permanent)) {
                UUID ownerId = gameData.defaultControllerOf(permanent.getId());
                return ownerId.equals(context.sourceControllerId());
            }
        }
        // Death triggers evaluate the last-known permanent after it has left the battlefield.
        return gameData.playerGraveyards.getOrDefault(context.sourceControllerId(), List.of()).stream()
                .anyMatch(card -> card.getId().equals(originalCard.getId()));
    }

    private boolean attackedDuringControllersLastTurn(GameData gameData, Permanent permanent) {
        return gameData != null && AttackHistory.creatureAttacked(gameData.pastTurns.lastTurnOf(
                gameQueryService.findPermanentController(gameData, permanent.getId())), permanent.getId());
    }

    public boolean matchesStaticLeaf(Permanent permanent, PermanentPredicate predicate) {
        return matchesPermanentPredicate(
                LayerSystemService.activeStateFor(permanent.getId()), permanent, predicate, null);
    }

    private boolean isModified(GameData gameData, Permanent permanent, FilterContext filterContext) {
        for (CounterType type : CounterType.values()) {
            if (type != CounterType.ANY && type != CounterType.SILVER
                    && permanent.getCounterCount(type) > 0) {
                return true;
            }
        }
        if (gameData == null) {
            return false;
        }
        return gameQueryService.isModified(gameData, permanent,
                filterContext == null ? null : filterContext.sourceControllerId());
    }

    private boolean isAdjacentToSource(Permanent target, FilterContext context) {
        if (context == null || context.gameData() == null) {
            return false;
        }
        GameData gameData = context.gameData();
        Permanent source = context.sourcePermanentSnapshot();
        if (context.sourcePermanentId() != null) {
            source = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
        }
        if (source == null && context.sourceCardId() != null) {
            source = findPermanentByOriginalCardId(gameData, context.sourceCardId());
        }
        if (source == null) {
            return false;
        }

        UUID sourceControllerId = gameData.findControllerOf(source);
        UUID targetControllerId = gameData.findControllerOf(target);
        if (sourceControllerId == null || !sourceControllerId.equals(targetControllerId)) {
            return false;
        }
        List<Permanent> controlledPermanents = gameData.playerBattlefields.get(sourceControllerId);
        if (controlledPermanents == null) {
            return false;
        }
        List<Permanent> battlefield = controlledPermanents.stream()
                .filter(permanent -> {
                    CharacteristicState state = LayerSystemService.activeStateFor(permanent.getId());
                    return state != null ? state.hasCardType(CardType.CREATURE)
                            : gameQueryService.isCreature(gameData, permanent);
                })
                .toList();
        int sourceIndex = indexOfPermanent(battlefield, source.getId());
        int targetIndex = indexOfPermanent(battlefield, target.getId());
        return sourceIndex >= 0 && targetIndex >= 0
                && Math.abs(sourceIndex - targetIndex) == 1;
    }

    private int indexOfPermanent(List<Permanent> battlefield, UUID permanentId) {
        for (int index = 0; index < battlefield.size(); index++) {
            if (permanentId.equals(battlefield.get(index).getId())) {
                return index;
            }
        }
        return -1;
    }

    private boolean hasAuraControlledBySourceControllerAttachedTo(
            GameData gameData, Permanent permanent, UUID sourceControllerId) {
        if (gameData == null || permanent == null || sourceControllerId == null) {
            return false;
        }
        if (gameData.anyPermanentMatches(aura -> aura.getCard().isAura()
                && aura.isAttached()
                && aura.getAttachedTo().equals(permanent.getId())
                && sourceControllerId.equals(gameData.findControllerOf(aura)))) {
            return true;
        }
        return gameData.leavingTogether.values().stream()
                .filter(leaving -> sourceControllerId.equals(leaving.controllerId()))
                .map(DepartureSnapshot::permanent)
                .filter(aura -> aura.getCard().isAura())
                .filter(Permanent::isAttached)
                .anyMatch(aura -> aura.getAttachedTo().equals(permanent.getId()));
    }

    private int countAttachedAuras(GameData gameData, Permanent permanent) {
        if (gameData == null || permanent == null) {
            return 0;
        }
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) {
                continue;
            }
            for (Permanent attached : battlefield) {
                if (attached.getCard().isAura()
                        && attached.isAttached()
                        && permanent.getId().equals(attached.getAttachedTo())) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Recursion-safe "the target's own controller controls a matching permanent" (Favorable
     * Destiny's "as long as its controller controls another creature"). The inner filter is part
     * of the ability's own predicate, so it goes back through the funnel rather than
     * {@link #matchesStaticLeaf}.
     */
    private boolean controllerControlsMatchingStatic(Permanent target,
                                                     PermanentControllerControlsPermanentPredicate predicate,
                                                     FilterContext context) {
        GameData gameData = context == null ? null : context.gameData();
        if (gameData == null) return false;
        UUID controllerId = gameData.findControllerOf(target);
        List<Permanent> battlefield = controllerId == null ? null : gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return false;
        return battlefield.stream()
                .filter(candidate -> !predicate.excludeSelf() || !candidate.getId().equals(target.getId()))
                .anyMatch(candidate -> matchesStaticFilter(candidate, predicate.filter(), context));
    }

    /** Recursion-safe count of permanents matching a filter on the tested permanent's battlefield. */
    private boolean controllerControlsAtMostMatchingStatic(
            Permanent target, PermanentControllerControlsPermanentCountAtMostPredicate predicate,
            FilterContext context) {
        GameData gameData = context == null ? null : context.gameData();
        if (gameData == null) return false;
        UUID controllerId = gameData.findControllerOf(target);
        List<Permanent> battlefield = controllerId == null ? null : gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return false;
        long matchingCount = battlefield.stream()
                .filter(candidate -> matchesStaticFilter(candidate, predicate.countFilter(), context))
                .limit((long) predicate.maxCount() + 1)
                .count();
        return matchingCount <= predicate.maxCount();
    }

    private boolean sharesNameWithAnotherControlledPermanentStatic(Permanent permanent, FilterContext context) {
        GameData gameData = context == null ? null : context.gameData();
        if (gameData == null) return false;
        UUID controllerId = gameData.findControllerOf(permanent);
        List<Permanent> controllerBattlefield = controllerId == null
                ? null
                : gameData.playerBattlefields.get(controllerId);
        if (controllerBattlefield == null) return false;
        List<String> names = names(permanent, context);
        return controllerBattlefield.stream()
                .anyMatch(other -> !other.getId().equals(permanent.getId())
                        && CardNames.share(names, names(other, context)));
    }

    private boolean sharesNameWithControlledCreatureOrGraveyardCreatureStatic(
            Permanent permanent, FilterContext context) {
        GameData gameData = context == null ? null : context.gameData();
        if (gameData == null) return false;
        UUID sourceControllerId = context == null ? null : context.sourceControllerId();
        UUID controllerId = sourceControllerId != null
                ? sourceControllerId : gameData.findControllerOf(permanent);
        if (controllerId == null) return false;
        List<String> names = names(permanent, context);
        List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(controllerId);
        boolean sharesWithControlledCreature = controllerBattlefield != null
                && controllerBattlefield.stream().anyMatch(other ->
                !other.getId().equals(permanent.getId())
                        && isCreatureForStaticEvaluation(other)
                        && CardNames.share(names, names(other, context)));
        boolean sharesWithGraveyardCreature = gameData.playerGraveyards
                .getOrDefault(controllerId, List.of()).stream()
                .anyMatch(card -> gameQueryService.cardHasType(card, CardType.CREATURE, gameData, controllerId)
                        && CardNames.share(names, CardNames.of(card)));
        return sharesWithControlledCreature || sharesWithGraveyardCreature;
    }

    /**
     * The creature the source Equipment is attached to, on the fully layered path, or {@code null}
     * while the Equipment is unattached or unfindable. The source is located by card id when the
     * board is at hand and falls back to the snapshot the caller carries.
     */
    private Permanent equippedCreatureOfSource(GameData gameData, UUID sourceCardId, FilterContext filterContext) {
        if (gameData == null) return null;
        Permanent equipment = sourceCardId == null ? null : findPermanentByOriginalCardId(gameData, sourceCardId);
        if ((equipment == null || !equipment.isAttached()) && filterContext != null) {
            // An ability that already triggered keeps referring to the creature the Equipment was
            // attached to when it triggered, even if the Equipment has since become unattached.
            Permanent snapshot = filterContext.sourcePermanentSnapshot();
            if (equipment == null || (snapshot != null && snapshot.isAttached())) {
                equipment = snapshot;
            }
        }
        if (equipment == null || !equipment.isAttached()) return null;
        Permanent equipped = gameQueryService.findPermanentById(gameData, equipment.getAttachedTo());
        if (equipped == null && filterContext != null && filterContext.attachedPermanentSnapshot() != null
                && filterContext.attachedPermanentSnapshot().getId().equals(equipment.getAttachedTo())) {
            // The creature left the battlefield after the ability triggered: use its last-known information.
            return filterContext.attachedPermanentSnapshot();
        }
        return equipped;
    }

    /**
     * The object an "attached to this" filter refers to. An ability whose source has changed zones
     * (blinked, died) keeps referring to that source's last known object (CR 113.7a), so a new object
     * of the same card does not match; otherwise the source is found by its card.
     */
    private UUID sourceObjectIdForAttachment(GameData gameData, UUID sourceCardId, FilterContext filterContext) {
        UUID sourcePermanentId = filterContext == null ? null : filterContext.sourcePermanentId();
        if (sourcePermanentId != null && gameQueryService.findPermanentById(gameData, sourcePermanentId) == null) {
            return sourcePermanentId;
        }
        Permanent sourcePermanent = findPermanentByOriginalCardId(gameData, sourceCardId);
        return sourcePermanent == null ? null : sourcePermanent.getId();
    }

    private Permanent enchantedCreatureOfSource(GameData gameData, UUID sourceCardId,
                                                FilterContext filterContext) {
        if (gameData == null) return null;
        Permanent aura = sourceCardId == null ? null : findPermanentByOriginalCardId(gameData, sourceCardId);
        if (aura == null && filterContext != null) {
            aura = filterContext.sourcePermanentSnapshot();
        }
        if (aura == null || !aura.isAttached()) return null;
        return gameQueryService.findPermanentById(gameData, aura.getAttachedTo());
    }

    /**
     * The creature the source Equipment is attached to, on the recursion-safe path: attachment
     * state lives on the snapshot the static pass carries, so no layered query is needed to find
     * the host.
     */
    private Permanent equippedCreatureStatic(FilterContext context) {
        Permanent equipment = context == null ? null : context.sourcePermanentSnapshot();
        GameData gameData = context == null ? null : context.gameData();
        if (equipment == null || gameData == null || !equipment.isAttached()) return null;
        return gameQueryService.findPermanentById(gameData, equipment.getAttachedTo());
    }

    private Permanent enchantedCreatureStatic(FilterContext context) {
        Permanent aura = context == null ? null : context.sourcePermanentSnapshot();
        GameData gameData = context == null ? null : context.gameData();
        if (aura == null || gameData == null || !aura.isAttached()) return null;
        return gameQueryService.findPermanentById(gameData, aura.getAttachedTo());
    }

    /**
     * Resolves a permanent's effective name from the in-flight layered state when available. An
     * entering permanent has no layered state yet, so its intrinsic name is used while its
     * game's pass is being built instead of recursively starting another static-bonus assembly.
     */
    /** Whether {@code permanent} has {@code chosenName}: one of its {@link #names} (CR 709.4a). */
    private boolean permanentHasChosenName(Permanent permanent, String chosenName, FilterContext context) {
        if (chosenName == null) {
            return false;
        }
        return CardNames.share(names(permanent, context), List.of(chosenName));
    }

    /**
     * The names {@code permanent} has now ({@link GameQueryService#namesOf(GameData, Permanent)}), safe while static
     * effects are being evaluated like {@link #effectiveName}, which gives only the one it is shown by.
     */
    public List<String> names(Permanent permanent, FilterContext context) {
        return GameQueryService.namesOf(permanent, effectiveName(permanent, context));
    }

    /**
     * {@code permanent}'s current name, or null when it has none: face down with no effect setting its name
     * (CR 708.2a, 612.8). Safe while static effects are being evaluated, when it reads the layers applied so far.
     */
    public String effectiveName(Permanent permanent, FilterContext context) {
        CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
        if (layered != null) {
            return layered.getName();
        }
        GameData gameData = context == null ? null : context.gameData();
        LayerSystemService.Pass activePass = LayerSystemService.activePass();
        if (gameData != null && activePass != null && activePass.gameData() == gameData) {
            // An entering permanent is not in the layered board yet. Falling back to the
            // fully layered query here would re-enter the same static-bonus assembly.
            return permanent.isFaceDown() ? null : permanent.getCard().getName();
        }
        return gameData == null
                ? permanent.isFaceDown() ? null : permanent.getCard().getName()
                : gameQueryService.getEffectiveName(gameData, permanent);
    }

    private Set<CardColor> recursionSafeColors(GameData gameData, Permanent permanent) {
        CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
        if (layered != null) {
            return layered.getColors();
        }
        return gameData != null ? gameData.colorsOf(permanent) : Set.copyOf(permanent.getEffectiveColors());
    }

    /**
     * Returns whether two permanents share a creature type without re-entering static-bonus
     * assembly while a layered characteristic pass is in progress. A permanent with no creature types
     * shares none, whether or not it has changeling.
     */
    public boolean sharesCreatureType(Permanent a, Permanent b) {
        return !java.util.Collections.disjoint(recursionSafeCreatureSubtypes(a), recursionSafeCreatureSubtypes(b));
    }

    /**
     * Creature subtypes of a permanent without consulting {@code computeStaticBonus}. Mirrors the
     * {@code PermanentHasSubtypePredicate} leaf: the in-flight layer-4 state when a pass is running, the permanent's own stored types
     * otherwise.
     */
    private Set<CardSubtype> recursionSafeCreatureSubtypes(Permanent permanent) {
        CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
        if (layered != null) {
            return layered.getSubtypes().stream()
                    .filter(gameQueryService::isCreatureSubtype)
                    .collect(Collectors.toSet());
        }
        return CardSubtype.creatureTypes().stream()
                .filter(subtype -> GameQueryService.permanentHasSubtype(permanent, subtype))
                .collect(Collectors.toSet());
    }

    /**
     * Recursion-safe "blocking or blocked by the source" (Alms Beast's static lifelink grant).
     * Block assignments live on the permanents themselves, so the answer needs no layered
     * characteristic query; the source comes from the snapshot the static pass carries rather
     * than a battlefield lookup.
     */
    private boolean inCombatWithSourceStatic(Permanent permanent, FilterContext context) {
        Permanent source = context == null ? null : context.sourcePermanentSnapshot();
        if (source == null) return false;
        return areBlockingOrBlocked(permanent, source);
    }

    /** Whether one of the two creatures is blocking the other. */
    private static boolean areBlockingOrBlocked(Permanent first, Permanent second) {
        return first.isBlocking() && first.getBlockingTargetIds().contains(second.getId())
                || second.isBlocking() && second.getBlockingTargetIds().contains(first.getId());
    }

    /**
     * Recursion-safe "greatest mana value among all creatures" (Favor of the Mighty).
     * {@link GameQueryService#hasGreatestManaValueAmongAllCreatures} calls the fully layered
     * {@code isCreature}, which re-enters static-bonus assembly. Mana value is a copiable
     * characteristic unaffected by layer 7, so the printed value is authoritative.
     */
    private boolean hasGreatestManaValueAmongAllCreaturesStatic(Permanent target, FilterContext context) {
        GameData gameData = context == null ? null : context.gameData();
        if (gameData == null || !matchesStaticLeaf(target, STATIC_CREATURE_LEAF)) {
            return false;
        }
        int greatest = -1;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent candidate : battlefield) {
                if (matchesStaticLeaf(candidate, STATIC_CREATURE_LEAF)) {
                    greatest = Math.max(greatest, gameQueryService.getPermanentManaValue(gameData, candidate));
                }
            }
        }
        return gameQueryService.getPermanentManaValue(gameData, target) == greatest;
    }

    private boolean hasGreatestManaValueAmongAllArtifactsStatic(Permanent target, FilterContext context) {
        GameData gameData = context == null ? null : context.gameData();
        if (gameData == null || !matchesStaticLeaf(target, new PermanentIsArtifactPredicate())) {
            return false;
        }
        int greatest = -1;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent candidate : battlefield) {
                if (matchesStaticLeaf(candidate, new PermanentIsArtifactPredicate())) {
                    greatest = Math.max(greatest, gameQueryService.getPermanentManaValue(gameData, candidate));
                }
            }
        }
        return gameQueryService.getPermanentManaValue(gameData, target) == greatest;
    }

    /** Whether {@code permanent} has the greatest mana value among every permanent its controller controls. */
    private boolean hasGreatestManaValueAmongControllerPermanents(GameData gameData, Permanent permanent,
                                                                  PermanentPredicate among) {
        if (gameData == null || permanent == null) {
            return false;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
        List<Permanent> battlefield = controllerId == null ? null : gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) {
            return false;
        }
        int greatest = battlefield.stream()
                .filter(p -> among == null || matchesPermanentPredicate(gameData, p, among))
                .mapToInt(p -> gameQueryService.getPermanentManaValue(gameData, p)).max().orElse(-1);
        return gameQueryService.getPermanentManaValue(gameData, permanent) == greatest;
    }

    private boolean hasGreatestManaValueAmongControllerCreaturesOrPlaneswalkersStatic(
            Permanent target, FilterContext context) {
        GameData gameData = context == null ? null : context.gameData();
        if (gameData == null
                || (!matchesStaticLeaf(target, STATIC_CREATURE_LEAF)
                && !matchesStaticLeaf(target, new PermanentIsPlaneswalkerPredicate()))) {
            return false;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, target.getId());
        if (controllerId == null) {
            return false;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) {
            return false;
        }
        int greatest = -1;
        for (Permanent candidate : battlefield) {
            if (matchesStaticLeaf(candidate, STATIC_CREATURE_LEAF)
                    || matchesStaticLeaf(candidate, new PermanentIsPlaneswalkerPredicate())) {
                greatest = Math.max(greatest, gameQueryService.getPermanentManaValue(gameData, candidate));
            }
        }
        return gameQueryService.getPermanentManaValue(gameData, target) == greatest;
    }

    /** The subtype the ability's source chose as it entered, or {@code null} if it made no choice. */
    private CardSubtype sourceChosenSubtype(FilterContext context) {
        Permanent source = sourcePermanent(context);
        return source == null ? null : sourceChoices(source, context).subtype();
    }

    /**
     * {@link PermanentHasSourceChosenParityPredicate}: whether the permanent's mana value (0 face down, CR 708.2a) has, or
     * lacks, the odd or even its source chose as it entered; neither while the source is gone or chose nothing.
     */
    private boolean hasSourceChosenParity(Permanent permanent, PermanentHasSourceChosenParityPredicate parity,
                                          FilterContext context) {
        Permanent source = sourcePermanent(context);
        ManaValueParity chosen = source == null ? null : sourceChoices(source, context).manaValueParity();
        return chosen != null
                && chosen.matches(gameQueryService.getPermanentManaValue(context.gameData(), permanent)) == parity.chosenQuality();
    }

    /** The source permanent a context names: its snapshot, else the permanent by id, else by its card. */
    private Permanent sourcePermanent(FilterContext context) {
        if (context == null) return null;
        if (context.sourcePermanentSnapshot() != null) return context.sourcePermanentSnapshot();
        if (context.gameData() == null) return null;
        if (context.sourcePermanentId() != null) {
            return gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
        }
        return context.sourceCardId() == null ? null
                : findPermanentByOriginalCardId(context.gameData(), context.sourceCardId());
    }

    private CardColor sourceChosenColor(FilterContext context) {
        Permanent source = sourcePermanent(context);
        return source == null ? null : sourceChoices(source, context).color();
    }

    private UUID sourceAttachedPlayerId(FilterContext context) {
        if (context == null || context.gameData() == null) {
            return null;
        }
        Permanent source = context.sourcePermanentSnapshot();
        if (source == null && context.sourceCardId() != null) {
            source = findPermanentByOriginalCardId(context.gameData(), context.sourceCardId());
        }
        if (source == null || !source.isAttached() || source.getAttachedTo() == null) {
            return null;
        }
        return context.gameData().playerIds.contains(source.getAttachedTo())
                ? source.getAttachedTo() : null;
    }

    private boolean hasNonManaActivatedAbility(GameData gameData, Permanent permanent, boolean levelUpOnly) {
        return effectiveActivatedAbilities(gameData, permanent).stream()
                .anyMatch(ability -> !AbilityActivationService.isManaAbility(ability)
                        && (!levelUpOnly || ability.isLevelUpAbility()));
    }

    private boolean hasExhaustActivatedAbility(GameData gameData, Permanent permanent) {
        return effectiveActivatedAbilities(gameData, permanent).stream()
                .anyMatch(ActivatedAbility::isExhaustAbility);
    }

    private boolean hasExhaustActivatedAbilityForStaticEvaluation(Permanent permanent, FilterContext context) {
        CharacteristicState state = LayerSystemService.activeStateFor(permanent.getId());
        if (state != null) {
            if (state.getGrantedActivatedAbilities().stream().anyMatch(ActivatedAbility::isExhaustAbility)) {
                return true;
            }
            if (state.isLosesAllAbilities() || state.isPrintedAbilitiesRemoved()) {
                return false;
            }
            return permanent.getCard().getActivatedAbilities(Zone.BATTLEFIELD).stream()
                    .filter(ability -> !state.isLosesAllNonManaAbilities()
                            || AbilityActivationService.isManaAbility(ability))
                    .anyMatch(ActivatedAbility::isExhaustAbility);
        }
        if (GameQueryService.isStaticEvaluationActive()) {
            return permanent.getCard().getActivatedAbilities(Zone.BATTLEFIELD).stream()
                    .anyMatch(ActivatedAbility::isExhaustAbility);
        }
        return hasExhaustActivatedAbility(context == null ? null : context.gameData(), permanent);
    }

    private boolean hasManaAbilityForStaticEvaluation(Permanent permanent, FilterContext context) {
        CharacteristicState state = LayerSystemService.activeStateFor(permanent.getId());
        if (state != null) {
            if (state.getGrantedActivatedAbilities().stream()
                    .anyMatch(AbilityActivationService::isManaAbility)) {
                return true;
            }
            if (state.isLosesAllAbilities()) {
                return false;
            }
            if (state.isLosesAllNonManaAbilities()) {
                return hasPrintedManaAbility(permanent.getCard())
                        || hasBasicLandIntrinsicManaAbility(state);
            }
            if (state.isPrintedAbilitiesRemoved()) {
                return hasBasicLandIntrinsicManaAbility(state);
            }
            return hasPrintedManaAbility(permanent.getCard())
                    || hasBasicLandIntrinsicManaAbility(state);
        }
        if (GameQueryService.isStaticEvaluationActive()) {
            return hasPrintedManaAbility(permanent.getCard());
        }
        return hasManaAbility(context == null ? null : context.gameData(), permanent);
    }

    private boolean hasTapActivatedAbility(GameData gameData, Permanent permanent) {
        return effectiveActivatedAbilities(gameData, permanent).stream()
                .anyMatch(ActivatedAbility::isRequiresTap);
    }

    private boolean hasManaAbility(GameData gameData, Permanent permanent) {
        return ((gameData == null || !gameQueryService.hasLostAllAbilities(gameData, permanent))
                && hasTriggeredManaAbility(permanent.getCard()))
                || effectiveActivatedAbilities(gameData, permanent).stream()
                .anyMatch(AbilityActivationService::isManaAbility)
                // A basic land type's mana ability (CR 305.6).
                || (gameData == null ? !ManaAbilities.intrinsic(permanent.getCard()).isEmpty()
                        : !gameQueryService.intrinsicBasicLandManaColors(gameData, permanent).isEmpty());
    }

    private boolean hasAnyEffectiveAbility(GameData gameData, Permanent permanent) {
        CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
        if (layered != null) {
            return hasAnyEffectiveAbilityFromLayeredState(permanent, layered,
                    FilterContext.of(gameData));
        }

        GameQueryService.StaticBonus bonus = gameData == null
                ? null
                : gameQueryService.computeStaticBonus(gameData, permanent);
        if (bonus != null) {
            if (!bonus.keywords().isEmpty()
                    || !bonus.grantedActivatedAbilities().isEmpty()
                    || hasGrantedAbility(bonus.grantedEffects())) {
                return true;
            }
            if (bonus.losesAllAbilities()) {
                return false;
            }
            if (bonus.losesAllNonManaAbilities()) {
                return hasPrintedManaAbility(permanent.getCard());
            }
        }
        if (hasLostAnyCurrentActivatedAbility(gameData, permanent) && !printedAbilitiesSuppressed(permanent)
                && gameData != null) {
            Set<Keyword> perpetuallyRemoved = gameData.perpetualCardRemovedKeywords
                    .getOrDefault(permanent.getCard().getId(), Set.of());
            if (permanent.getCard().getKeywords().stream().anyMatch(k -> !perpetuallyRemoved.contains(k))) {
                return true;
            }
        }
        return hasAnyPrintedAbility(gameData, permanent);
    }

    private boolean hasAnyEffectiveNonKeywordAbility(GameData gameData, Permanent permanent) {
        CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
        if (layered != null) {
            return hasAnyEffectiveNonKeywordAbilityFromLayeredState(permanent, layered,
                    FilterContext.of(gameData));
        }

        GameQueryService.StaticBonus bonus = gameData == null
                ? null
                : gameQueryService.computeStaticBonus(gameData, permanent);
        if (bonus != null) {
            if (!bonus.grantedActivatedAbilities().isEmpty()
                    || hasGrantedNonKeywordAbility(bonus.grantedEffects())) {
                return true;
            }
            if (bonus.losesAllAbilities()) {
                return false;
            }
            if (bonus.losesAllNonManaAbilities()) {
                return hasPrintedManaAbility(permanent.getCard());
            }
        }
        return hasAnyPrintedNonKeywordAbility(permanent);
    }

    private boolean hasAnyEffectiveAbilityFromLayeredState(Permanent permanent,
                                                            CharacteristicState state,
                                                            FilterContext context) {
        if (state == null) {
            // A last-known/off-battlefield permanent has no layered state. During a static
            // evaluation, rebuilding its bonus here would re-enter the filter currently being
            // evaluated. Printed abilities are the recursion-safe fallback.
            if (GameQueryService.isStaticEvaluationActive()) {
                return hasAnyPrintedAbility(context == null ? null : context.gameData(), permanent);
            }
            return hasAnyEffectiveAbility(context == null ? null : context.gameData(), permanent);
        }

        Set<Keyword> effectiveKeywords = new java.util.HashSet<>(state.getKeywords());
        if (state.isPrintedAbilitiesRemoved() || printedAbilitiesSuppressed(permanent)) {
            effectiveKeywords.removeAll(permanent.getCard().getKeywords());
        }
        if (!effectiveKeywords.isEmpty()
                || !state.getGrantedActivatedAbilities().isEmpty()
                || hasGrantedAbility(state.getGrantedStaticEffects())) {
            return true;
        }
        if (state.isLosesAllAbilities()) {
            return false;
        }
        if (state.isLosesAllNonManaAbilities()) {
            return hasPrintedManaAbility(permanent.getCard())
                    || hasBasicLandIntrinsicManaAbility(state);
        }
        if (state.isPrintedAbilitiesRemoved()) {
            return hasBasicLandIntrinsicManaAbility(state);
        }
        return hasAnyPrintedAbility(context == null ? null : context.gameData(), permanent);
    }

    private boolean hasAnyEffectiveNonKeywordAbilityFromLayeredState(Permanent permanent,
                                                                       CharacteristicState state,
                                                                       FilterContext context) {
        if (state == null) {
            if (GameQueryService.isStaticEvaluationActive()) {
                return hasAnyPrintedNonKeywordAbility(permanent);
            }
            return hasAnyEffectiveNonKeywordAbility(context == null ? null : context.gameData(), permanent);
        }

        if (!state.getGrantedActivatedAbilities().isEmpty()
                || hasGrantedNonKeywordAbility(state.getGrantedStaticEffects())) {
            return true;
        }
        if (state.isLosesAllAbilities()) {
            return false;
        }
        if (state.isLosesAllNonManaAbilities()) {
            return hasPrintedManaAbility(permanent.getCard())
                    || hasBasicLandIntrinsicManaAbility(state);
        }
        if (state.isPrintedAbilitiesRemoved()) {
            return hasBasicLandIntrinsicManaAbility(state);
        }
        return hasAnyPrintedNonKeywordAbility(permanent);
    }

    /**
     * The colours the colour predicates read. While static abilities are being assembled (a CR 613 board build or a
     * static bonus), they come from the layered state, since asking for the bonus of the permanent being assembled
     * would recurse. Otherwise they are the permanent's effective colours, conditional static grants included: the
     * layered state alone misses those (a threshold creature that "is black"), and a target re-checked on
     * resolution inside a query scope would keep its old colour.
     */
    private Set<CardColor> colorsForPredicate(GameData gameData, Permanent permanent) {
        CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
        if (layered != null && (gameData == null || GameQueryService.isStaticEvaluationActive())) {
            return layered.getColors();
        }
        if (gameData != null) {
            return gameQueryService.getEffectiveColors(gameData, permanent);
        }
        return Set.copyOf(permanent.getEffectiveColors());
    }

    /**
     * A face-down permanent has no characteristics beyond those listed (CR 708.2), so no abilities,
     * and a Deworded permanent counts as having none, so its printed abilities do not count when
     * checking for "no abilities".
     */
    private static boolean printedAbilitiesSuppressed(Permanent permanent) {
        return permanent.isFaceDown() || permanent.getCard().hasKeyword(Keyword.DEWORDED);
    }

    private static boolean hasAnyPrintedAbility(GameData gameData, Permanent permanent) {
        if (printedAbilitiesSuppressed(permanent)) {
            return false;
        }
        if (!hasLostAnyCurrentActivatedAbility(gameData, permanent)) {
            return hasAnyPrintedAbility(permanent.getCard());
        }
        return hasAnyRemainingPrintedAbilityIgnoringKeywords(gameData, permanent);
    }

    /** Whether an effect made {@code permanent} lose one of the printed activated abilities of the card it shows. */
    private static boolean hasLostAnyCurrentActivatedAbility(GameData gameData, Permanent permanent) {
        return gameData != null && permanent.getCard().getActivatedAbilities(Zone.BATTLEFIELD).stream()
                .anyMatch(ability -> gameData.hasLostActivatedAbility(permanent.getId(), ability));
    }

    /**
     * Once a permanent has lost a printed activated ability, the card's printed text can no longer
     * answer "does it have abilities", so the remaining abilities are counted structurally. Printed
     * keywords are left to the caller, which already evaluates them against the layered state
     * (perpetual removals included).
     */
    private static boolean hasAnyRemainingPrintedAbilityIgnoringKeywords(GameData gameData, Permanent permanent) {
        Card card = permanent.getCard();
        List<ActivatedAbility> printed = card.getActivatedAbilities(Zone.BATTLEFIELD);
        if (printed.stream().anyMatch(ability -> !gameData.hasLostActivatedAbility(permanent.getId(), ability))) {
            return true;
        }
        if (card.getActivatedAbilities().stream().anyMatch(ability -> !ability.functionsIn(Zone.BATTLEFIELD))) {
            return true;
        }
        return !card.getStaticEffects().isEmpty() || !card.getTriggeredAbilities().isEmpty();
    }

    private static boolean hasAnyPrintedNonKeywordAbility(Permanent permanent) {
        return !printedAbilitiesSuppressed(permanent) && hasAnyPrintedNonKeywordAbility(permanent.getCard());
    }

    private static boolean hasAnyPrintedAbility(Card card) {
        if (card.getCardText() != null || !card.getKeywords().isEmpty()
                || !card.getActivatedAbilities().isEmpty()) {
            return true;
        }
        return !card.getStaticEffects().isEmpty() || !card.getTriggeredAbilities().isEmpty();
    }

    private static boolean hasAnyPrintedNonKeywordAbility(Card card) {
        if (hasPrintedNonKeywordText(card)
                || !card.getActivatedAbilities().isEmpty()) {
            return true;
        }
        return !card.getStaticEffects().isEmpty() || !card.getTriggeredAbilities().isEmpty();
    }

    private static boolean hasPrintedNonKeywordText(Card card) {
        String cardText = card.getCardText();
        if (cardText == null || cardText.isBlank()) {
            return false;
        }
        return java.util.Arrays.stream(cardText.split("\\R"))
                .anyMatch(line -> !isKeywordOnlyLine(line, card));
    }

    private static boolean isKeywordOnlyLine(String line, Card card) {
        String[] segments = line.split("[,;]");
        return segments.length > 0
                && java.util.Arrays.stream(segments)
                .map(String::strip)
                .allMatch(segment -> isKeywordSegment(segment, card));
    }

    private static boolean isKeywordSegment(String segment, Card card) {
        String lowerSegment = segment.toLowerCase(java.util.Locale.ROOT);
        if (lowerSegment.startsWith("protection from ")) {
            return true;
        }
        for (Keyword keyword : card.getKeywords()) {
            String keywordName = keyword.name().replace('_', ' ').toLowerCase(java.util.Locale.ROOT);
            if (lowerSegment.equals(keywordName)) {
                return true;
            }
            if (lowerSegment.startsWith(keywordName)) {
                String suffix = lowerSegment.substring(keywordName.length()).stripLeading();
                if (!suffix.isEmpty() && (suffix.startsWith("{")
                        || Character.isDigit(suffix.charAt(0))
                        || suffix.startsWith("—"))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Ruxa's combat-damage replacement is not an ability granted to the creature. */
    private static boolean hasGrantedAbility(List<CardEffect> effects) {
        return effects.stream().anyMatch(effect ->
                !(effect instanceof AssignCombatDamageAsThoughUnblockedEffect));
    }

    private static boolean hasGrantedNonKeywordAbility(List<CardEffect> effects) {
        return effects.stream().anyMatch(effect ->
                !(effect instanceof AssignCombatDamageAsThoughUnblockedEffect)
                        && !(effect instanceof KeywordGrantingEffect)
                        && !(effect instanceof ProtectionGrantingEffect));
    }

    private static boolean hasPrintedManaAbility(Card card) {
        return hasTriggeredManaAbility(card)
                || ManaAbilities.withIntrinsic(card).stream()
                .anyMatch(AbilityActivationService::isManaAbility);
    }

    private static boolean hasBasicLandIntrinsicManaAbility(CharacteristicState state) {
        return state.hasCardType(CardType.LAND)
                && (state.hasSubtype(CardSubtype.PLAINS)
                || state.hasSubtype(CardSubtype.ISLAND)
                || state.hasSubtype(CardSubtype.SWAMP)
                || state.hasSubtype(CardSubtype.MOUNTAIN)
                || state.hasSubtype(CardSubtype.FOREST));
    }

    private List<ActivatedAbility> effectiveActivatedAbilities(GameData gameData, Permanent permanent) {
        List<ActivatedAbility> abilities = new ArrayList<>();
        if (gameData == null) {
            abilities.addAll(permanent.getCard().getActivatedAbilities(Zone.BATTLEFIELD));
        } else {
            GameQueryService.StaticBonus staticBonus = gameQueryService.computeStaticBonus(gameData, permanent);
            if (!staticBonus.losesAllAbilities() && !gameData.losesAllAbilitiesByEffect(permanent)) {
                if (staticBonus.losesAllNonManaAbilities()) {
                    abilities.addAll(permanent.getCard().getActivatedAbilities(Zone.BATTLEFIELD).stream()
                            .filter(AbilityActivationService::isManaAbility)
                            .toList());
                } else {
                    abilities.addAll(permanent.getCard().getActivatedAbilities(Zone.BATTLEFIELD));
                }
            }
            abilities.addAll(staticBonus.grantedActivatedAbilities());
        }
        return abilities;
    }

    /**
     * CR 613 layered-pass variant: answers type/subtype leaf predicates from the given
     * {@link CharacteristicState} (the permanent's characteristics as computed by the layers
     * applied so far) instead of the raw permanent, and delegates every other predicate to
     * {@link #matchesPermanentPredicate(Permanent, PermanentPredicate, FilterContext)}.
     * Composite predicates recurse with the state so nested type leaves stay state-answered.
     */
    public boolean matchesPermanentPredicate(CharacteristicState state,
                                             Permanent permanent,
                                             PermanentPredicate predicate,
                                             FilterContext filterContext) {
        if (predicate == null) return false;
        if (state == null) return matchesPermanentPredicate(permanent, predicate, filterContext);
        GameData gameData = filterContext != null ? filterContext.gameData() : null;

        return switch (predicate) {
            case PermanentHasSubtypePredicate p -> state.hasSubtype(p.subtype());
            case PermanentHasAnySubtypePredicate p -> p.subtypes().stream().anyMatch(state::hasSubtype);
            case PermanentHasAdventurePredicate ignored ->
                    permanent.getCard().getCastingOption(AdventureCast.class).isPresent();
            case PermanentIsCreaturePredicate ignored ->
                    state.hasCardType(CardType.CREATURE) || isOneShotAnimated(permanent);
            case PermanentIsTokenPredicate ignored -> permanent.getCard().isToken() || state.isTokenized();
            case PermanentIsDamagedPredicate ignored -> permanent.getMarkedDamage() > 0;
            case PermanentIsCommanderPredicate commander ->
                    commander.ownedBySourceController()
                            ? gameData != null && gameData.isCommanderOf(filterContext.sourceControllerId(), permanent)
                            : gameData == null ? permanent.isCommander() : gameData.isCommander(permanent);
            case PermanentIsArtifactPredicate ignored ->
                    state.hasCardType(CardType.ARTIFACT);
            case PermanentIsLandPredicate ignored ->
                    state.hasCardType(CardType.LAND);
            case PermanentIsEnchantmentPredicate ignored ->
                    state.hasCardType(CardType.ENCHANTMENT);
            case PermanentIsPlaneswalkerPredicate ignored ->
                    state.hasCardType(CardType.PLANESWALKER);
            case PermanentIsBattlePredicate ignored ->
                    state.hasCardType(CardType.BATTLE);
            case PermanentHasCardTypePredicate p ->
                    state.hasCardType(p.cardType());
            case PermanentIsKindredPredicate ignored ->
                    state.hasCardType(CardType.KINDRED);
            case PermanentHasKeywordPredicate p ->
                    p.printedOnly() ? hasPrintedKeyword(permanent, p.keyword()) : state.hasKeyword(p.keyword());
            case PermanentNamedPredicate p ->
                    CardNames.share(GameQueryService.namesOf(permanent, state.getName()), List.of(p.cardName()));
            case PermanentHasNoNamePredicate ignored ->
                    GameQueryService.namesOf(permanent, state.getName()).isEmpty();
            case PermanentNameInPredicate p ->
                    CardNames.share(GameQueryService.namesOf(permanent, state.getName()), p.cardNames());
            case PermanentHasProtectionFromColorPredicate p ->
                    state.hasProtectionColor(p.color());
            case PermanentHasSupertypePredicate p ->
                    hasSupertype(permanent, gameData, p.supertype());
            case PermanentIsHistoricPredicate ignored ->
                    state.hasCardType(CardType.ARTIFACT)
                            || hasSupertype(permanent, gameData, CardSupertype.LEGENDARY)
                            || state.hasSubtype(CardSubtype.SAGA);
            case PermanentNotPredicate p ->
                    !matchesPermanentPredicate(state, permanent, p.predicate(), filterContext);
            case PermanentAllOfPredicate p -> {
                for (PermanentPredicate nested : p.predicates()) {
                    if (!matchesPermanentPredicate(state, permanent, nested, filterContext)) {
                        yield false;
                    }
                }
                yield true;
            }
            case PermanentAnyOfPredicate p -> {
                for (PermanentPredicate nested : p.predicates()) {
                    if (matchesPermanentPredicate(state, permanent, nested, filterContext)) {
                        yield true;
                    }
                }
                yield false;
            }
            default -> matchesPermanentPredicate(permanent, predicate, filterContext);
        };
    }

    /**
     * The awakening counter, which makes a permanent a creature without any layer-4 effect saying so. Kept
     * alongside the state read because it is recorded on the permanent rather than as a floating effect.
     */
    private static boolean isOneShotAnimated(Permanent permanent) {
        return permanent.getCounterCount(CounterType.AWAKENING) > 0;
    }

    /**
     * Answers supertype predicates through the central effective-characteristic query so
     * persistent changes, the in-flight layered state, and global removals agree.
     */
    private boolean hasSupertype(Permanent permanent, GameData gameData, CardSupertype supertype) {
        return gameQueryService.hasEffectiveSupertype(gameData, permanent, supertype);
    }

    /**
     * Saga is not a creature type, so unlike {@link PermanentHasSubtypePredicate} there is no
     * Changeling or "loses all creature types" interaction to honor here.
     */
    private boolean hasSagaSubtype(GameData gameData, Permanent permanent) {
        CharacteristicState layered = LayerSystemService.activeStateFor(permanent.getId());
        if (layered != null) {
            return layered.hasSubtype(CardSubtype.SAGA);
        }
        if (gameData != null && !GameQueryService.isStaticEvaluationActive()) {
            return gameQueryService.hasEffectiveSubtype(gameData, permanent, CardSubtype.SAGA);
        }
        return permanent.getCard().getSubtypes().contains(CardSubtype.SAGA);
    }

    /** An attacking creature is blocked if any permanent references its id as a blocking target. */
    private boolean isBlocked(GameData gameData, Permanent attacker) {
        if (attacker.isBlockedWithoutBlockers()) {
            return true;
        }
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            for (Permanent blocker : battlefield) {
                if (blocker.isBlocking() && blocker.getBlockingTargetIds().contains(attacker.getId())) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isAttackingAlone(GameData gameData, Permanent permanent) {
        if (gameData == null || !permanent.isAttacking()) {
            return false;
        }
        Set<UUID> attackingPermanentIds = new HashSet<>();
        attackingPermanentIds.add(permanent.getId());
        gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(Permanent::isAttacking)
                .map(Permanent::getId)
                .forEach(attackingPermanentIds::add);
        gameData.leavingTogether.values().stream()
                .map(DepartureSnapshot::permanent)
                .filter(Permanent::isAttacking)
                .map(Permanent::getId)
                .forEach(attackingPermanentIds::add);
        return attackingPermanentIds.size() == 1;
    }

    private boolean isAttackingOrBlockingAlone(GameData gameData, Permanent permanent) {
        if (isAttackingAlone(gameData, permanent)) {
            return true;
        }
        if (gameData == null || !permanent.isBlocking()) {
            return false;
        }

        Set<UUID> blockingPermanentIds = new HashSet<>();
        blockingPermanentIds.add(permanent.getId());
        gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(Permanent::isBlocking)
                .map(Permanent::getId)
                .forEach(blockingPermanentIds::add);
        gameData.leavingTogether.values().stream()
                .map(DepartureSnapshot::permanent)
                .filter(Permanent::isBlocking)
                .map(Permanent::getId)
                .forEach(blockingPermanentIds::add);
        return blockingPermanentIds.size() == 1;
    }

    private boolean isAttackingSourceControllerOrPlaneswalker(GameData gameData, Permanent attacker,
                                                               UUID sourceControllerId) {
        if (gameData == null || sourceControllerId == null || !attacker.isAttacking()) {
            return false;
        }
        UUID attackTargetId = attacker.getAttackTarget();
        if (sourceControllerId.equals(attackTargetId)) {
            return true;
        }
        if (attackTargetId == null || gameData.playerIds.contains(attackTargetId)) {
            return false;
        }
        Permanent attackTarget = gameQueryService.findPermanentById(gameData, attackTargetId);
        return attackTarget != null
                && sourceControllerId.equals(gameData.findControllerOf(attackTarget))
                && gameQueryService.isPlaneswalker(gameData, attackTarget);
    }

    /**
     * The source whose blocks a combat predicate asks about: the permanent {@code filterContext} names, on the
     * battlefield or as it last existed there (CR 608.2h). A source that returned to the battlefield is a new object
     * (CR 400.7), so its card finds it only for a context that names no permanent.
     */
    private Permanent combatSource(GameData gameData, UUID sourceCardId, FilterContext filterContext) {
        UUID sourcePermanentId = filterContext == null ? null : filterContext.sourcePermanentId();
        Permanent snapshot = filterContext == null ? null : filterContext.sourcePermanentSnapshot();
        if (sourcePermanentId == null && snapshot != null) {
            sourcePermanentId = snapshot.getId();
        }
        Permanent source = sourcePermanentId != null
                ? gameQueryService.findPermanentById(gameData, sourcePermanentId)
                : findPermanentByOriginalCardId(gameData, sourceCardId);
        return source != null ? source : snapshot;
    }

    /**
     * The card imprinted on the source {@code sourceCardId} names: recorded under the card it shows, which for a copy
     * isn't its physical card.
     */
    private Card imprintedOn(GameData gameData, UUID sourceCardId) {
        Card recorded = gameData.imprintedCards.get(sourceCardId);
        Permanent source = recorded != null ? null : findPermanentByOriginalCardId(gameData, sourceCardId);
        return source == null ? recorded : gameData.getImprintedCard(source.getCard());
    }

    /** The source permanent by its own id where that is known, else by its card's; null once it left. */
    private Permanent findSource(GameData gameData, UUID sourceCardId, UUID sourcePermanentId) {
        return sourcePermanentId == null
                ? findPermanentByOriginalCardId(gameData, sourceCardId)
                : gameQueryService.findPermanentById(gameData, sourcePermanentId);
    }

    /** The permanent {@code cardId} is the physical card of, or the card a copy or a back face shows. */
    private Permanent findPermanentByOriginalCardId(GameData gameData, UUID cardId) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield != null) {
                for (Permanent p : battlefield) {
                    if (p.getOriginalCard().getId().equals(cardId)
                            || p.getCard().getId().equals(cardId)) {
                        return p;
                    }
                }
            }
        }
        return null;
    }

    private UUID sourceChosenPlayerId(FilterContext context) {
        if (context == null) {
            return null;
        }
        Permanent source = context.sourcePermanentSnapshot();
        if (source == null && context.gameData() != null && context.sourcePermanentId() != null) {
            source = gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
        }
        if (source == null && context.gameData() != null && context.sourceCardId() != null) {
            source = findPermanentByOriginalCardId(context.gameData(), context.sourceCardId());
        }
        return source == null ? null : sourceChoices(source, context).player();
    }

    /**
     * What {@code source} chose for the abilities the filter is judged for: those gained through the context's gain
     * link, or its own (CR 607.5a).
     */
    private static ScopedChoices sourceChoices(Permanent source, FilterContext context) {
        return source.choicesFor(context == null ? null : context.gainLink());
    }

    /**
     * The power of an ability's source that a filter compares with: the live source's, else its last known power
     * (CR 608.2h), else the power recorded as the ability triggered, else the snapshot's own, else, for a source that is
     * not a permanent yet, its card's base power. {@code null} when nothing is known.
     */
    private Integer sourcePower(GameData gameData, Permanent live, Permanent snapshot, Integer powerAtTrigger,
                                UUID sourceCardId) {
        if (live != null) {
            return sourcePower(gameData, live);
        }
        if (snapshot != null && snapshot.getLastKnownPower() != null) {
            return snapshot.getLastKnownPower();
        }
        if (powerAtTrigger != null) {
            return powerAtTrigger;
        }
        return snapshot != null ? Integer.valueOf(gameQueryService.ownPower(gameData, snapshot))
                : basePowerOfCardInAnyZone(gameData, sourceCardId);
    }

    /**
     * The power of {@code source}, an ability's source on the battlefield or its last-known copy, as "this creature's
     * power" reads it: 0 while it isn't a creature, whatever is printed on it (CR 208.3).
     */
    public int sourcePower(GameData gameData, Permanent source) {
        if (source.getLastKnownPower() != null
                && gameQueryService.findPermanentById(gameData, source.getId()) == null) {
            return source.getLastKnownPower();
        }
        return gameQueryService.isCreature(gameData, source)
                ? gameQueryService.getEffectivePower(gameData, source) : 0;
    }

    /**
     * Base (printed) power of a card identified by id, searched across the hand, graveyard, and exile
     * zones. Used by source-relative power filters (e.g. Earthshaker Khenra's ETB) during cast-time
     * target validation, when the source is not yet a battlefield permanent. Returns {@code null} when
     * the card can't be found or has no power (non-creature).
     */
    private Integer basePowerOfCardInAnyZone(GameData gameData, UUID cardId) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            Integer fromHand = basePowerOfCardInList(gameData.playerHands.get(playerId), cardId);
            if (fromHand != null) {
                return fromHand;
            }
            Integer fromGraveyard = basePowerOfCardInList(gameData.playerGraveyards.get(playerId), cardId);
            if (fromGraveyard != null) {
                return fromGraveyard;
            }
            Integer fromExile = basePowerOfCardInList(gameData.getPlayerExiledCards(playerId), cardId);
            if (fromExile != null) {
                return fromExile;
            }
        }
        return null;
    }

    private Integer baseManaValueOfCardInAnyZone(GameData gameData, UUID cardId) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            Integer fromHand = baseManaValueOfCardInList(gameData, gameData.playerHands.get(playerId), cardId);
            if (fromHand != null) {
                return fromHand;
            }
            Integer fromGraveyard = baseManaValueOfCardInList(gameData, gameData.playerGraveyards.get(playerId), cardId);
            if (fromGraveyard != null) {
                return fromGraveyard;
            }
            Integer fromExile = baseManaValueOfCardInList(gameData, gameData.getPlayerExiledCards(playerId), cardId);
            if (fromExile != null) {
                return fromExile;
            }
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield != null) {
                for (Permanent permanent : battlefield) {
                    if (permanent.getOriginalCard() != null
                            && permanent.getOriginalCard().getId().equals(cardId)) {
                        return gameData.manaValueOf(permanent.getOriginalCard());
                    }
                }
            }
        }
        return null;
    }

    private Integer baseManaValueOfCardInList(GameData gameData, List<Card> cards, UUID cardId) {
        if (cards == null) {
            return null;
        }
        for (Card card : cards) {
            if (card.getId().equals(cardId)) {
                return gameData.manaValueOf(card);
            }
        }
        return null;
    }

    private Integer basePowerOfCardInList(List<Card> cards, UUID cardId) {
        if (cards == null) {
            return null;
        }
        for (Card card : cards) {
            if (card.getId().equals(cardId)) {
                return card.getPower();
            }
        }
        return null;
    }

    /** {@link GameQueryService#getEffectiveCardColors}, or the printed colours when no game is given. */
    private Set<CardColor> cardColors(GameData gameData, Card card) {
        return gameData != null ? gameQueryService.getEffectiveCardColors(gameData, card) : Set.copyOf(printedColors(card));
    }

    /** The colours printed on {@code card}: the fallback of a predicate judged with no game. */
    private static List<CardColor> printedColors(Card card) {
        return card.getColors();
    }

    /** {@link GameData#baseManaCostOf(Card)}, or the printed mana cost when no game is given. */
    private static String cardBaseManaCost(GameData gameData, Card card) {
        return gameData != null ? gameData.baseManaCostOf(card) : card.getManaCost();
    }

    /** {@link GameData#manaValueOf(Card)}, or the printed mana value when no game is given. */
    private static int cardManaValue(GameData gameData, Card card) {
        return gameData != null ? gameData.manaValueOf(card) : card.getManaValue();
    }

    /** {@link GameData#combinedManaCostOf(Card)}, or the printed mana cost when no game is given. */
    private static ManaCost cardManaCost(GameData gameData, Card card) {
        return gameData != null ? gameData.combinedManaCostOf(card) : card.getParsedManaCost();
    }

    /** {@link GameData#supertypesOf(Card)}, or the printed supertypes when no game is given. */
    private static Set<CardSupertype> cardSupertypes(GameData gameData, Card card) {
        return gameData != null ? gameData.supertypesOf(card) : card.getSupertypes();
    }

    /** {@link GameData#spellManaValueOf(StackEntry)}, or with no game the spell's printed mana value. */
    private static int spellManaValue(GameData gameData, StackEntry entry) {
        if (gameData != null) {
            return gameData.spellManaValueOf(entry);
        }
        if (entry.isCastFaceDown() || entry.getCard() == null) {
            return 0;
        }
        Card card = (entry.isCastWithAdventure() || entry.isCastWithOmen()) && entry.getCard().getBackFaceCard() != null
                ? entry.getCard().getBackFaceCard() : entry.getCard();
        ManaCost cost = card.getParsedManaCost();
        return card.getManaValue() + entry.getXValue() * (cost == null ? 0 : cost.getXSymbolCount());
    }

    // --- Stack entry predicate matching ---

    /**
     * Evaluates a {@link StackEntryPredicate} against a stack entry, supporting predicates that
     * reference the "enchanted player" â€” the player the evaluating source permanent is attached to.
     *
     * <p>This is the static-effect-context evaluation (e.g. damage multipliers). Targeting-context
     * predicates (single-target, has-target, mana-value, controlled-by, targets-your-permanent,
     * targets-you-or-creature-you-control) are evaluated by
     * {@code TargetLegalityService#matchesStackEntryPredicate} instead and never match here.</p>
     *
     * @param enchantedPlayerId the player the source aura is attached to, or {@code null} when no
     *                          such context applies (e.g. damage-multiplier evaluation)
     */
    public boolean matchesStackEntryPredicate(StackEntry entry, StackEntryPredicate predicate, UUID enchantedPlayerId) {
        return matchesStackEntryPredicate(entry, predicate, enchantedPlayerId, null, null);
    }

    /**
     * Same as {@link #matchesStackEntryPredicate(StackEntry, StackEntryPredicate, UUID)}, but color and
     * card type predicates read the current characteristics of {@code liveSource} (the permanent an
     * ability came from, CR 113.7a) instead of the printed card, so a planeswalker that is now a
     * colorless Forest no longer counts as a red planeswalker.
     *
     * @param liveSource the battlefield permanent the ability came from, or {@code null} to use the card
     */
    public boolean matchesStackEntryPredicate(StackEntry entry, StackEntryPredicate predicate, UUID enchantedPlayerId,
                                              GameData gameData, Permanent liveSource) {
        return matchesStackEntryPredicate(entry, predicate, enchantedPlayerId, gameData, liveSource, null);
    }

    /**
     * Same as {@link #matchesStackEntryPredicate(StackEntry, StackEntryPredicate, UUID, GameData, Permanent)}, with the
     * X of the spell or ability doing the checking, so {@link StackEntryManaValueEqualsXPredicate} can be answered as it
     * resolves ("counter target spell if its mana value is X", Disrupting Shoal).
     *
     * @param xValue the checking spell's or ability's X, or {@code null} when there is none; with no X the
     *               mana-value-equals-X predicate never matches
     */
    public boolean matchesStackEntryPredicate(StackEntry entry, StackEntryPredicate predicate, UUID enchantedPlayerId,
                                              GameData gameData, Permanent liveSource, Integer xValue) {
        if (predicate == null) return false;
        return matchesSeenEntry(CastingPermissionService.spellAsEffectsSeeIt(entry), predicate, enchantedPlayerId,
                gameData, liveSource, xValue);
    }

    /** {@link #matchesStackEntryPredicate} on the entry as effects see it (CR 708.4). */
    private boolean matchesSeenEntry(StackEntry entry, StackEntryPredicate predicate, UUID enchantedPlayerId,
                                     GameData gameData, Permanent liveSource, Integer xValue) {
        if (predicate == null) return false;
        return switch (predicate) {
            case StackEntryControlledByEnchantedPlayerPredicate ignored ->
                    enchantedPlayerId != null && enchantedPlayerId.equals(entry.getControllerId());
            case StackEntryTypeInPredicate typeIn ->
                    typeIn.spellTypes().contains(entry.getEntryType())
                            || gameQueryService.isSpellOfKind(gameData, entry, typeIn.spellTypes());
            case StackEntryColorInPredicate colorIn -> {
                if (liveSource != null) {
                    yield gameQueryService.getEffectiveColors(gameData, liveSource).stream()
                            .anyMatch(colorIn.colors()::contains);
                }
                if (gameData != null) {
                    yield gameQueryService.getEffectiveSpellColors(gameData, entry).stream()
                            .anyMatch(colorIn.colors()::contains);
                }
                List<CardColor> colors = printedColors(entry.getCard());
                if (colors == null) yield false;
                for (CardColor color : colors) {
                    if (colorIn.colors().contains(color)) yield true;
                }
                yield false;
            }
            case StackEntryIsLoyaltyAbilityPredicate ignored -> entry.isLoyaltyAbility();
            case StackEntryIsMulticoloredPredicate ignored -> gameData != null
                    ? gameQueryService.getEffectiveSpellColors(gameData, entry).size() >= 2
                    : printedColors(entry.getCard()) != null && printedColors(entry.getCard()).size() >= 2;
            case StackEntryCardTypeInPredicate cardTypeIn -> liveSource != null
                    ? gameQueryService.getEffectiveCardTypes(gameData, liveSource).stream()
                    .anyMatch(cardTypeIn.cardTypes()::contains)
                    : cardTypeIn.cardTypes().stream().anyMatch(type -> gameQueryService.cardHasType(
                    entry.getCard(), type, gameData, entry.getControllerId()));
            case StackEntrySubtypeInPredicate subtypeIn ->
                    subtypeIn.subtypes().stream().anyMatch(subtype -> entry.getGrantedSubtypesOnEntry().contains(subtype)
                            || gameQueryService.cardHasSubtype(entry.getCard(), subtype, gameData, entry.getControllerId()));
            case StackEntrySupertypeInPredicate supertypeIn ->
                    cardSupertypes(entry.isCastFaceDown() ? null : gameData, entry.getCard()).stream()
                            .anyMatch(supertypeIn.supertypes()::contains);
            case StackEntryAllOfPredicate allOf -> {
                for (StackEntryPredicate nested : allOf.predicates()) {
                    if (!matchesSeenEntry(entry, nested, enchantedPlayerId, gameData, liveSource, xValue)) yield false;
                }
                yield true;
            }
            case StackEntryAnyOfPredicate anyOf -> {
                for (StackEntryPredicate nested : anyOf.predicates()) {
                    if (matchesSeenEntry(entry, nested, enchantedPlayerId, gameData, liveSource, xValue)) yield true;
                }
                yield false;
            }
            case StackEntryNotPredicate not ->
                    !matchesSeenEntry(entry, not.predicate(), enchantedPlayerId, gameData, liveSource, xValue);
            case StackEntryCastFromZonePredicate castFrom -> entry.wasCastFrom(castFrom.sourceZone());
            case StackEntryCastFromOwnersHandPredicate ignored -> entry.getSourceZone() == Zone.HAND;
            case StackEntryCastWithAdventurePredicate ignored -> entry.isCastWithAdventure();
            case StackEntryCardIdPredicate cardId ->
                    entry.getCard() != null && cardId.cardId().equals(entry.getCard().getId());
            case StackEntryCastWithWarpCostPredicate ignored -> entry.isCastWithWarp();
            case StackEntryCastAsPrepareSpellPredicate ignored -> entry.isCastAsPrepareSpell();
            case StackEntryCastWithTeamworkPredicate ignored -> entry.isTeamworkCostPaid();
            case StackEntryIsCopyPredicate copyPredicate -> copyPredicate.castCopy()
                    ? entry.isCopy() && entry.isCastCopy()
                    : entry.isCopy() && !entry.isCastCopy();
            case StackEntryKickedPredicate ignored -> entry.wasKicked();
            case StackEntryControllerPoisonCountersAtLeastPredicate poisoned -> gameData != null
                    && gameData.playerPoisonCounters.getOrDefault(entry.getControllerId(), 0)
                    >= poisoned.minimumPoisonCounters();
            case StackEntryIsModalSpellPredicate ignored -> entry.getModalModeCount() != null;
            case StackEntryTruePredicate ignored -> true;
            case StackEntryIsSingleTargetPredicate ignored -> false;
            case StackEntryHasAnyTargetPredicate ignored -> false;
            case StackEntryHasTargetPredicate ignored -> false;
            case StackEntryHasXInManaCostPredicate ignored ->
                    !entry.isCastFaceDown() && cardManaCost(gameData, entry.getCard()) != null
                            && cardManaCost(gameData, entry.getCard()).hasX();
            case StackEntryIsFirstSpellOfKindThisTurnPredicate ignored -> false;
            case StackEntryIsNthSpellCastThisTurnPredicate ignored -> false;
            case StackEntryManaValuePredicate manaValue ->
                    spellManaValue(gameData, entry) == manaValue.manaValue();
            case StackEntryMaxManaValuePredicate maxManaValue ->
                    spellManaValue(gameData, entry) <= maxManaValue.maxManaValue();
            case StackEntryManaSpentLessThanManaValuePredicate ignored ->
                    entry.getManaSpentToCast() < spellManaValue(gameData, entry);
            case StackEntryManaValueEqualsXPredicate ignored ->
                    xValue != null && spellManaValue(gameData, entry) == xValue;
            // Targeting-only predicates: evaluated by TargetLegalityService, never in this context.
            case StackEntryColoredManaSpentPredicate ignored -> false;
            case StackEntrySnowManaOfItsColorSpentPredicate ignored -> false;
            case StackEntryManaValueEqualsSourceChosenNumberPredicate ignored -> false;
            case StackEntryManaValueEqualsSourceCountersPredicate ignored -> false;
            case StackEntryManaValueGreaterThanControllerExperienceCountersPredicate ignored -> false;
            case StackEntryManaValueEqualsSourcePowerPredicate ignored -> false;
            case StackEntryManaValueAtMostSourcePowerPredicate ignored -> false;
            case StackEntryManaValuePowerOrToughnessEqualsPredicate ignored -> false;
            case StackEntryManaValuePowerOrToughnessEqualsSourceChosenNumberPredicate ignored -> false;
            case StackEntryPowerOrToughnessAtMostPredicate ignored -> false;
            case StackEntryManaValueParityMatchesSourceChosenParityPredicate ignored -> false;
            case StackEntryManaValueAtMostAmountPredicate ignored -> false;
            case StackEntryManaValueAtMostControlledCountPredicate ignored -> false;
            case StackEntryManaValueAtMostControllerGraveyardCountPredicate ignored -> false;
            case StackEntrySharesColorOrManaValueWithImprintedCardPredicate ignored -> false;
            case StackEntryControlledByChosenPlayerPredicate ignored -> false;
            case StackEntryControlledByPredicate ignored -> false;
            case StackEntryNotTargetedByNamedCreatureAbilityPredicate ignored -> false;
            case StackEntryTargetsYourPermanentPredicate ignored -> false;
            case StackEntryTargetsSourcePredicate ignored -> false;
            case StackEntryIsFromSourcePermanentPredicate ignored -> false;
            case StackEntryTargetsYouOrCreatureYouControlPredicate ignored -> false;
            case StackEntryTargetsYouPredicate ignored -> false;
            case StackEntryTargetsAnyPlayerPredicate ignored -> false;
            case StackEntryTargetsOpponentPredicate ignored -> false;
            case StackEntryTargetsOnlySinglePermanentOrPlayerPredicate ignored -> false;
            case StackEntryTargetsOnlySingleCreaturePredicate ignored -> false;
            case StackEntryTargetsPermanentPredicate ignored -> false;
            case StackEntryHasOneTargetPredicate ignored -> false;
            case StackEntryCouldTargetAnotherPermanentPredicate ignored -> false;
            case StackEntrySharesChosenNameWithSourcePredicate ignored -> false;
            case StackEntryIsCardExiledWithSourcePredicate ignored -> false;
            case StackEntryControlledByWatchedPlayerPredicate ignored -> false;
            case StackEntryIsCardEnchantedBySourcePredicate ignored -> false;
            case StackEntryHasTypeShowingOnSourceTrackerPredicate ignored -> false;
            case StackEntrySharesNameWithCardExiledWithSourcePredicate ignored -> false;
            case StackEntrySourceIsColorlessPredicate ignored -> false;
            case StackEntrySourceHasSupertypePredicate ignored -> false;
            case StackEntrySourceIsCommanderPredicate ignored -> false;
        };
    }

    // --- Target filtering & validation ---

    /**
     * Returns {@code true} if the permanent passes all of the given target filters.
     *
     * @see #matchesFilters(Permanent, Set, FilterContext)
     */
    public boolean matchesFilters(GameData gameData, Permanent permanent, Set<TargetFilter> filters) {
        return matchesFilters(permanent, filters, FilterContext.of(gameData));
    }

    /**
     * Returns {@code true} if the permanent passes all of the given target filters,
     * using the provided {@link FilterContext} for source-aware checks (e.g. "controlled
     * by source's controller" or "owned by source's controller").
     */
    public boolean matchesFilters(Permanent permanent,
                                  Set<TargetFilter> filters,
                                  FilterContext filterContext) {
        for (TargetFilter filter : filters) {
            if (!matchesSingleFilter(filter, permanent, filterContext)) return false;
        }
        return true;
    }

    /** Why {@code target} doesn't pass {@code filter} (the filter's own message); empty when it does. */
    public Optional<GameText> checkTargetFilter(TargetFilter filter,
                                                Permanent target,
                                                FilterContext filterContext) {
        if (!matchesSingleFilter(filter, target, filterContext)) {
            return Optional.of(GameText.plain(getFilterErrorMessage(filter)));
        }
        return Optional.empty();
    }

    /**
     * The player who controlled {@code permanent}, a snapshot of a permanent that has left the battlefield, as it last
     * existed there (CR 608.2h), or {@code null} while it is on the battlefield.
     */
    private static UUID lastKnownController(GameData gameData, Permanent permanent) {
        UUID cardId = permanent.getCard().getId();
        Permanent departed = gameData.turnRecords.departedPermanentSnapshots.get(cardId);
        return departed == null || !departed.getId().equals(permanent.getId())
                || gameData.findControllerOf(permanent) != null
                ? null : gameData.turnRecords.departedPermanentControllerIds.get(cardId);
    }

    private boolean matchesSingleFilter(TargetFilter filter, Permanent target, FilterContext filterContext) {
        if (filter == null) return true;
        GameData gameData = filterContext != null ? filterContext.gameData() : null;
        UUID sourceControllerId = filterContext != null ? filterContext.sourceControllerId() : null;

        return switch (filter) {
            case ControlledPermanentPredicateTargetFilter controlledFilter -> {
                if (sourceControllerId == null || gameData == null) yield false;
                List<Permanent> controllerBattlefield = gameData.playerBattlefields.get(sourceControllerId);
                if ((controllerBattlefield == null || !controllerBattlefield.contains(target))
                        && !sourceControllerId.equals(lastKnownController(gameData, target))) yield false;
                yield matchesPermanentPredicate(target, controlledFilter.predicate(), filterContext);
            }
            case OwnedPermanentPredicateTargetFilter ownedFilter -> {
                if (gameData == null || sourceControllerId == null) yield false;
                boolean ownedByController = false;
                for (UUID playerId : gameData.orderedPlayerIds) {
                    List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
                    if (battlefield != null && battlefield.contains(target)) {
                        UUID ownerId = gameData.stolenCreatures.getOrDefault(target.getId(), playerId);
                        ownedByController = ownerId.equals(sourceControllerId);
                        break;
                    }
                }
                if (!ownedByController && lastKnownController(gameData, target) != null) {
                    ownedByController = ownedBySourceController(target, filterContext);
                }
                if (!ownedByController) yield false;
                yield matchesPermanentPredicate(target, ownedFilter.predicate(), filterContext);
            }
            case PermanentPredicateTargetFilter f ->
                    matchesPermanentPredicate(target, f.predicate(), filterContext);
            // Any-target restriction: the permanent side is checked against the permanent predicate.
            case AnyTargetPredicateTargetFilter f ->
                    matchesPermanentPredicate(target, f.permanentPredicate(), filterContext);
            case PlayerPredicateTargetFilter ignored -> false;
            // A graveyard-card group never matches a permanent target.
            case GraveyardCardPredicateTargetFilter ignored -> false;
            // An exiled-card group never matches a permanent target.
            case ExiledCardPredicateTargetFilter ignored -> false;
            // A hand-card group never matches a permanent target.
            case HandCardPredicateTargetFilter ignored -> false;
            // Stack-entry filters never restrict a permanent target.
            case StackEntryPredicateTargetFilter ignored -> true;
        };
    }

    private String getFilterErrorMessage(TargetFilter filter) {
        return switch (filter) {
            case ControlledPermanentPredicateTargetFilter f -> f.errorMessage();
            case OwnedPermanentPredicateTargetFilter f -> f.errorMessage();
            case PermanentPredicateTargetFilter f -> f.errorMessage();
            case AnyTargetPredicateTargetFilter f -> f.errorMessage();
            case PlayerPredicateTargetFilter f -> f.errorMessage();
            case GraveyardCardPredicateTargetFilter ignored -> "Target must be a card in a graveyard";
            case ExiledCardPredicateTargetFilter f -> f.errorMessage();
            case HandCardPredicateTargetFilter f -> f.errorMessage();
            case StackEntryPredicateTargetFilter f -> f.errorMessage();
        };
    }

    /**
     * Returns true if the card is an Aura whose enchant ability restricts it to creatures. An
     * Aura's enchant restriction lives in its spell target filter, so a creature restriction is
     * detected by looking for a creature requirement in that filter's predicate.
     */
    private boolean isAuraEnchantingCreature(Card card) {
        if (!card.isAura() || card.isEnchantPlayer()) return false;
        TargetFilter filter = card.getTargetFilter();
        if (filter == null) return false;
        PermanentPredicate predicate = switch (filter) {
            case ControlledPermanentPredicateTargetFilter f -> f.predicate();
            case OwnedPermanentPredicateTargetFilter f -> f.predicate();
            case PermanentPredicateTargetFilter f -> f.predicate();
            default -> null;
        };
        return requiresCreature(predicate);
    }

    private boolean requiresCreature(PermanentPredicate predicate) {
        if (predicate instanceof PermanentIsCreaturePredicate) return true;
        return false;
    }

    /**
     * Whether {@code permanent} has the same name as the card imprinted on the source while that
     * card is still in exile ("a land with the same name as the exiled card": Extraplanar Lens).
     */
    private boolean sharesNameWithImprintedCard(GameData gameData, Permanent permanent, UUID sourceCardId,
                                                FilterContext filterContext) {
        if (gameData == null || sourceCardId == null) {
            return false;
        }
        Permanent source = findPermanentByOriginalCardId(gameData, sourceCardId);
        Card imprinted = source == null ? null : gameData.getImprintedCard(source.getCard());
        return imprinted != null && gameData.findExiledCard(imprinted.getId()) != null
                && CardNames.share(names(permanent, filterContext), CardNames.of(imprinted));
    }

    /**
     * Triggered mana abilities (CR 605.1b) that fire when a land is tapped for mana, or a land's ability adds mana,
     * and add mana on resolution, such as Caged Sun's extra-mana trigger, alone or as the first step of the
     * ability's sequence (Overabundance, Winter's Night).
     */
    private static boolean hasTriggeredManaAbility(Card card) {
        return java.util.stream.Stream.concat(
                        WatchedAbilities.rawEffects(WatchedAbilities.printed(card, Triggers.playerTapsLandForMana(),
                                Zone.BATTLEFIELD)).stream(),
                        WatchedAbilities.rawEffects(WatchedAbilities.printed(card,
                                Triggers.landAbilityCausesYouToAddMana(), Zone.BATTLEFIELD)).stream())
                .map(effect -> effect instanceof SequenceEffect sequence ? sequence.steps().getFirst() : effect)
                .anyMatch(effect -> effect instanceof AddManaOfTypeProducedByTappedPermanentEffect
                        || effect instanceof AddOneOfEachManaTypeProducedByLandEffect
                        || effect instanceof AddManaOnEnchantedLandTapEffect);
    }

    /**
     * Whether {@code playerId} has a delayed triggered ability that cascades for {@code card} as a spell they cast ("the
     * next noncreature spell you cast this turn has cascade", Dark Apostle): its "whenever you cast" trigger's spell
     * filter matches the card and one of its effects is cascade.
     */
    private boolean hasDelayedCascadeFor(GameData gameData, Card card, UUID playerId) {
        for (TemporaryGlobalTriggeredAbility delayed : List.copyOf(gameData.temporaryGlobalTriggeredAbilities)) {
            if (!playerId.equals(delayed.controllerId())
                    || delayed.ability().effects().stream()
                    .noneMatch(registration -> registration.effect() instanceof CascadeEffect)) {
                continue;
            }
            for (TriggerCondition condition : delayed.ability().conditions()) {
                if (condition.trigger() instanceof SpellTrigger cast
                        && cast.event() == SpellTrigger.SpellEvent.CAST && cast.player() == com.github.laxika.magicalvibes.model.trigger.PlayerRelation.YOU
                        && (cast.filter() == null || cast.filter().spell() == null
                        || matchesCardPredicate(card, cast.filter().spell(), null, gameData, playerId))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The source permanent's id, on the battlefield or as it last existed, or {@code null} when {@code context} has none. */
    private static UUID sourcePermanentId(FilterContext context) {
        if (context == null || context.sourcePermanentId() != null) {
            return context == null ? null : context.sourcePermanentId();
        }
        return context.sourcePermanentSnapshot() == null ? null : context.sourcePermanentSnapshot().getId();
    }

    /**
     * The source permanent a filter is judged against: as a death trigger's dying source last existed (its triggering
     * permanent, CR 603.10a), else as it is on the battlefield, else as it last existed there (CR 608.2h).
     */
    private Permanent sourceAsItLastExisted(FilterContext filterContext) {
        if (filterContext == null) {
            return null;
        }
        Permanent triggering = filterContext.triggeringPermanentSnapshot();
        UUID sourceId = filterContext.sourcePermanentId();
        if (triggering != null && (sourceId == null || sourceId.equals(triggering.getId()))) {
            return triggering;
        }
        Permanent live = sourceId == null || filterContext.gameData() == null
                ? null : gameQueryService.findPermanentById(filterContext.gameData(), sourceId);
        return live != null ? live : filterContext.sourcePermanentSnapshot();
    }

    private static boolean hasCyclingAbility(Card card) {
        return card.getActivatedAbilities(Zone.HAND).stream().anyMatch(ActivatedAbility::isCyclingAbility);
    }
}
