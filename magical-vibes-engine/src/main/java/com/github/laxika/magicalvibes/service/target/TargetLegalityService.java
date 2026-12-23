package com.github.laxika.magicalvibes.service.target;

import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.rules.BlockHistory;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.model.rules.PermanentStatusHistory;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.filter.PlayerAttackedBySourceThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerControlsMostCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerControlsCreaturesSharingCreatureTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerControlsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerHasNoCardsInHandPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerHasCardsInZoneAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerWithoutMaxSpeedPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerCanBeMadeToDiscardPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerCanSearchTheirLibraryPredicate;
import com.github.laxika.magicalvibes.service.library.LibrarySearchRestrictions;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.MayChoicePlayer;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TextReplacement;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.TargetType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CombatDamageResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.effect.TargetColorMode;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.BattlefieldAndGraveyardCardChoosingEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.AggregateManaValueTargetEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GiftEffect;
import com.github.laxika.magicalvibes.model.effect.TargetedGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.service.input.GraveyardChoiceHandlerService;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCreaturesOfChosenTypeFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.TargetCardGroupEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.ExiledCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.HandCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerAttackedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.OpponentPreviouslyDamagedBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerDamagedBySourceThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerDamagedBySourceCombatThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerDealtDamageThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerCastSpellThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerHasPoisonCountersAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerLostLifeThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerTappedLandForManaThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerControlsMoreCreaturesThanControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerControlsMoreLandsThanControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerControlsMostLandsPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerHasFewerCreatureCardsInGraveyardThanControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerHasMoreCardsInHandThanControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerHasMoreLifeThanControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerHasGreatestSpeedPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerHasMostLifePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerLifeExactlyPredicate;
import com.github.laxika.magicalvibes.service.effect.CreatureCountSupport;
import com.github.laxika.magicalvibes.model.filter.PlayerSeatedInDirectionPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerHasMostCardsInHandPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerHasLeastLifePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerOtherThanSourceOwnerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerIsActiveOpponentPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerChosenBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerEnchantedBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerOtherThanTriggeringPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerIdPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCardIdPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCardTypeInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastFromOwnersHandPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastFromZonePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastWithAdventurePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastWithTeamworkPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastWithWarpCostPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastAsPrepareSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByChosenPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByEnchantedPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySharesChosenNameWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsCardExiledWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsCardEnchantedBySourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySharesNameWithCardExiledWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasTypeShowingOnSourceTrackerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySourceHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySourceIsCommanderPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySourceIsColorlessPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySubtypeInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySupertypeInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTruePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasAnyTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasXInManaCostPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsLoyaltyAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsFirstSpellOfKindThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsNthSpellCastThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryKickedPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControllerPoisonCountersAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsModalSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsSingleTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasOneTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCouldTargetAnotherPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaSpentLessThanManaValuePredicate;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaValueParity;
import com.github.laxika.magicalvibes.model.filter.StackEntryColoredManaSpentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySnowManaOfItsColorSpentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsSourceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsSourceChosenNumberPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueGreaterThanControllerExperienceCountersPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValuePowerOrToughnessEqualsPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValuePowerOrToughnessEqualsSourceChosenNumberPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPowerOrToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueParityMatchesSourceChosenParityPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueAtMostAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueAtMostControlledCountPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueAtMostControllerGraveyardCountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySharesColorOrManaValueWithImprintedCardPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryNotPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsCopyPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryNotTargetedByNamedCreatureAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsFromSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsOnlySingleCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsOnlySinglePermanentOrPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsYouOrCreatureYouControlPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsAnyPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsOpponentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsYouPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsYourPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongTargetsEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.OwnedPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.model.rules.LifeHistory;
import com.github.laxika.magicalvibes.model.rules.ZoneMoveHistory;
import com.github.laxika.magicalvibes.service.effect.TargetValidationContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.TargetValidationService;
import com.github.laxika.magicalvibes.service.effect.TextChangeTransformer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

@Service
@RequiredArgsConstructor
public class TargetLegalityService {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final TargetValidationService targetValidationService;
    private final AmountEvaluationService amountEvaluationService;
    private final TargetGroupAssignmentService targetGroupAssignmentService;

    public Optional<String> checkSpellTargetOnStack(GameData gameData, UUID targetId, TargetFilter targetFilter, UUID controllerId) {
        return checkSpellTargetOnStack(gameData, targetId, targetFilter, controllerId, null, null, null);
    }

    /**
     * Same as {@link #checkSpellTargetOnStack(GameData, UUID, TargetFilter, UUID)} but with the source
     * permanent supplied, which source-dependent predicates (e.g. "with the chosen name") require.
     */
    public Optional<String> checkSpellTargetOnStack(GameData gameData, UUID targetId, TargetFilter targetFilter,
                                                    UUID controllerId, Permanent source) {
        return checkSpellTargetOnStack(gameData, targetId, targetFilter, controllerId, source, null, null);
    }

    /**
     * Same as above but with the casting spell's chosen X, which X-relative predicates
     * (e.g. "counter target spell with mana value X" — Spell Blast) require. A {@code null}
     * {@code xValue} means X is not yet known (target enumeration) and such predicates match
     * permissively.
     */
    public Optional<String> checkSpellTargetOnStack(GameData gameData, UUID targetId, TargetFilter targetFilter,
                                                    UUID controllerId, Permanent source, Integer xValue) {
        return checkSpellTargetOnStack(gameData, targetId, targetFilter, controllerId, source, xValue, null);
    }

    public Optional<String> checkSpellTargetOnStack(GameData gameData, UUID targetId, TargetFilter targetFilter,
                                                    UUID controllerId, Permanent source, Integer xValue, Boolean kicked) {
        return checkSpellTargetOnStack(gameData, targetId, targetFilter, controllerId, source, xValue, kicked, null);
    }

    /**
     * Why {@code targetId} isn't a legal stack target of {@code targetFilter} for an ability {@code source} gained
     * through {@code gainLink} ({@code null}: one of its own or a spell), whose "the chosen name / number / player" is
     * what was chosen for that ability's linked abilities (CR 607.5a); empty when it is legal.
     */
    public Optional<String> checkSpellTargetOnStack(GameData gameData, UUID targetId, TargetFilter targetFilter,
                                                    UUID controllerId, Permanent source, Integer xValue, Boolean kicked,
                                                    String gainLink) {
        if (targetId == null) {
            return Optional.of("Must target a spell on the stack");
        }
        if (chosenBeforePayment(gameData, List.of(targetId))) {
            return Optional.empty();
        }

        boolean includeAbilities = filterAdmitsAbilityTarget(targetFilter, kicked);
        StackEntry targetSpell = includeAbilities
                ? findAnyEntryOnStack(gameData, targetId)
                : findSpellOnStack(gameData, targetId);
        if (targetSpell == null) {
            // A filtered stack target that is on the stack but isn't an eligible spell gets the
            // filter's own message; a target that isn't on the stack at all gets the generic one.
            if (!includeAbilities && targetFilter instanceof StackEntryPredicateTargetFilter predicateFilter
                    && gameData.stack.stream().anyMatch(e -> e.isIdentifiedBy(targetId)
                    || e.getCard() != null && targetId.equals(e.getCard().getId()))) {
                return Optional.of(predicateFilter.errorMessage());
            }
            return Optional.of(includeAbilities
                    ? "Target must be a spell or ability on the stack"
                    : "Target must be a spell on the stack");
        }

        if (targetFilter != null && !(targetFilter instanceof StackEntryPredicateTargetFilter)) {
            return Optional.of("Target filter does not allow a spell on the stack");
        }

        if (targetFilter instanceof StackEntryPredicateTargetFilter filter
                && !matchesStackEntryPredicate(gameData, targetSpell, filter.predicateFor(Boolean.TRUE.equals(kicked)),
                controllerId, source, xValue, null, gainLink)) {
            return Optional.of(filter.errorMessage());
        }

        return Optional.empty();
    }

    /**
     * Whether every one of {@code targetIds} (at least one) is a target its spell's caster chose before the cast
     * stopped to ask its mana payment ({@link GameData#castTargetsChosenBeforePayment}): legal when it was chosen, it
     * stays the spell's target even if a mana ability activated during the payment made it illegal (CR 601.2c,
     * 601.2e, 601.2g); the spell is checked again only as it resolves.
     */
    private static boolean chosenBeforePayment(GameData gameData, java.util.Collection<UUID> targetIds) {
        return !targetIds.isEmpty() && !gameData.castTargetsChosenBeforePayment.isEmpty()
                && gameData.castTargetsChosenBeforePayment.containsAll(targetIds);
    }

    public void validateSpellTargetOnStack(GameData gameData, UUID targetId, TargetFilter targetFilter, UUID controllerId) {
        validateSpellTargetOnStack(gameData, targetId, targetFilter, controllerId, null);
    }

    public void validateSpellTargetOnStack(GameData gameData, UUID targetId, TargetFilter targetFilter, UUID controllerId, Permanent source) {
        checkSpellTargetOnStack(gameData, targetId, targetFilter, controllerId, source)
                .ifPresent(reason -> { throw new IllegalStateException(reason); });
    }

    /** {@link #checkSpellTargetOnStack(GameData, UUID, TargetFilter, UUID, Permanent, Integer)}, thrown; a {@code null} X is not yet known. */
    public void validateSpellTargetOnStack(GameData gameData, UUID targetId, TargetFilter targetFilter,
                                           UUID controllerId, Permanent source, Integer xValue) {
        checkSpellTargetOnStack(gameData, targetId, targetFilter, controllerId, source, xValue)
                .ifPresent(reason -> { throw new IllegalStateException(reason); });
    }

    public void validateSpellTargetOnStack(GameData gameData, UUID targetId, TargetFilter targetFilter, UUID controllerId, int xValue) {
        checkSpellTargetOnStack(gameData, targetId, targetFilter, controllerId, null, xValue)
                .ifPresent(reason -> { throw new IllegalStateException(reason); });
    }

    public void validateSpellTargetOnStack(GameData gameData, UUID targetId, TargetFilter targetFilter,
                                           UUID controllerId, int xValue, boolean kicked) {
        checkSpellTargetOnStack(gameData, targetId, targetFilter, controllerId, null, xValue, kicked)
                .ifPresent(reason -> { throw new IllegalStateException(reason); });
    }

    public void validateSpellTargetOnStack(GameData gameData, UUID targetId, TargetFilter targetFilter,
                                           UUID controllerId, int xValue, boolean kicked,
                                           boolean giftPromised) {
        checkSpellTargetOnStack(gameData, targetId, targetFilterForCast(targetFilter, kicked, giftPromised),
                controllerId, null, xValue, false)
                .ifPresent(reason -> { throw new IllegalStateException(reason); });
    }

    /**
     * Validates a spell that targets multiple distinct spells on the stack, each with its own
     * per-position filter (e.g. Choreographed Sparks' "both" mode: one instant/sorcery spell and
     * one creature spell). Targets must be distinct and each must satisfy its position's filter.
     *
     * <p>The chosen count must fall within {@code [card.getMinTargets(), perPositionFilters.size()]}.
     * A modal "both" mode (two required 1..1 groups) has {@code min == max}, so it still demands exactly
     * that many; a non-modal "counter up to N target spells" (Double Negative: one 0..N group) has
     * {@code min == 0}, so 0..N targets are legal.</p>
     */
    public void validateMultiSpellTargetsOnStack(GameData gameData, Card card, List<UUID> targetIds, UUID controllerId) {
        validateMultiSpellTargetsOnStack(gameData, card, targetIds, controllerId, false);
    }

    public void validateMultiSpellTargetsOnStack(GameData gameData, Card card, List<UUID> targetIds,
                                                 UUID controllerId, boolean kicked) {
        validateMultiSpellTargetsOnStack(gameData, card, targetIds, controllerId, kicked, false);
    }

    public void validateMultiSpellTargetsOnStack(GameData gameData, Card card, List<UUID> targetIds,
                                                 UUID controllerId, boolean kicked,
                                                 boolean giftPromised) {
        validateMultiSpellStackTargetCounts(card, targetIds, kicked, giftPromised);
        List<TargetFilter> perPositionFilters = card.getMultiTargetFilters(kicked);
        for (int i = 0; i < targetIds.size(); i++) {
            validateSpellTargetOnStack(gameData, targetIds.get(i), perPositionFilters.get(i), controllerId,
                    0, kicked, giftPromised);
        }
    }

    /** The target count of a spell targeting several spells, and that the targets differ (CR 115.3). */
    private void validateMultiSpellStackTargetCounts(Card card, List<UUID> targetIds, boolean kicked,
                                                     boolean giftPromised) {
        int maxTargets = card.getMultiTargetFilters(kicked).size();
        int minTargets = card.getEffectiveMinTargets(0, kicked, giftPromised);
        if (targetIds == null || targetIds.size() < minTargets || targetIds.size() > maxTargets) {
            throw new IllegalStateException(minTargets == maxTargets
                    ? "Must choose " + maxTargets + " target spells"
                    : "Must choose up to " + maxTargets + " target spells");
        }
        if (!card.isAllowSharedTargets()) {
            for (int i = 0; i < targetIds.size(); i++) {
                for (int j = i + 1; j < targetIds.size(); j++) {
                    if (targetIds.get(i).equals(targetIds.get(j))) {
                        throw new IllegalStateException("Targets must be different spells");
                    }
                }
            }
        }
    }

    /**
     * Validates a variable stack-target group followed by a variable permanent-target group.
     * The flat target list is partitioned before validation because the two groups may each have
     * fewer targets than their declared maximum.
     */
    public void validateVariableMixedSpellAndPermanentTargets(GameData gameData, Card card,
                                                               List<UUID> stackTargetIds,
                                                               List<UUID> permanentTargetIds,
                                                               UUID controllerId, int xValue,
                                                               boolean kicked, boolean giftPromised) {
        if (chosenBeforePayment(gameData, stackTargetIds) && chosenBeforePayment(gameData, permanentTargetIds)) {
            return;
        }
        if (card.getTargetGroups().size() != 2) {
            throw new IllegalArgumentException("Expected exactly two target groups");
        }
        TargetGroup stackGroup = card.getTargetGroups().getFirst();
        int stackMinTargets = giftPromised
                ? stackGroup.getGiftPromisedMinTargets()
                : kicked ? stackGroup.getKickedMinTargets() : stackGroup.getMinTargets();
        if (stackGroup.isXScaled()) {
            stackMinTargets = Math.min(xValue, stackMinTargets);
        }
        int stackMaxTargets = effectiveGroupMaxTargets(
                gameData, card, controllerId, null, stackGroup, xValue, kicked, giftPromised);
        validateMultiTargetCount(stackTargetIds, stackMinTargets, stackMaxTargets);
        for (UUID targetId : stackTargetIds) {
            validateSpellTargetOnStack(gameData, targetId, stackGroup.getFilter(), controllerId,
                    xValue, kicked, giftPromised);
        }

        validateSpellTargetGroup(gameData, card, 1, permanentTargetIds, controllerId, xValue, kicked);
        if (!card.isAllowSharedTargets()) {
            List<UUID> allTargetIds = new ArrayList<>(stackTargetIds);
            allTargetIds.addAll(permanentTargetIds);
            if (new HashSet<>(allTargetIds).size() != allTargetIds.size()) {
                throw new IllegalStateException("All targets must be different");
            }
        }
    }

    /**
     * Validates that the given graveyard card IDs are legal targets for a multi-target graveyard ability.
     * Each card must exist in an opponent's graveyard (not the controller's).
     */
    public void validateMultiTargetGraveyardAbility(GameData gameData, UUID playerId,
                                                     List<CardEffect> effects, List<UUID> targetCardIds) {
        validateMultiTargetGraveyardAbility(gameData, playerId, effects, targetCardIds, null);
    }

    public void validateMultiTargetGraveyardAbility(GameData gameData, UUID playerId,
                                                     List<CardEffect> effects, List<UUID> targetCardIds,
                                                     UUID sourceCardId) {
        validateMultiTargetGraveyardAbility(gameData, playerId, effects, targetCardIds, sourceCardId, null);
    }

    /**
     * As {@link #validateMultiTargetGraveyardAbility(GameData, UUID, List, List, UUID, Integer, String)}, the targets
     * also meeting {@code constraint}.
     */
    public void validateMultiTargetGraveyardAbility(GameData gameData, UUID playerId,
                                                     List<CardEffect> effects, List<UUID> targetCardIds,
                                                     UUID sourceCardId, Integer xValue,
                                                     MultiTargetConstraint constraint, String gainLink) {
        validateMultiTargetGraveyardAbility(gameData, playerId, effects, targetCardIds,
                sourceCardId, xValue, gainLink);
        validateMultiTargetConstraint(gameData, constraint, targetCardIds);
    }

    public void validateMultiTargetGraveyardAbility(GameData gameData, UUID playerId,
                                                     List<CardEffect> effects, List<UUID> targetCardIds,
                                                     UUID sourceCardId, Integer xValue) {
        validateMultiTargetGraveyardAbility(gameData, playerId, effects, targetCardIds, sourceCardId, xValue, null);
    }

    /**
     * Validates the graveyard card targets {@code targetCardIds} of an ability of {@code effects} whose source is
     * {@code sourceCardId}. {@code gainLink} is the ability's ({@code null}: one of the source's own), so a filter's
     * "the chosen type / color / name" is what was chosen for that ability's linked abilities (CR 607.5a).
     */
    public void validateMultiTargetGraveyardAbility(GameData gameData, UUID playerId,
                                                     List<CardEffect> effects, List<UUID> targetCardIds,
                                                     UUID sourceCardId, Integer xValue, String gainLink) {
        if (targetCardIds == null) {
            throw new IllegalStateException("Must select graveyard targets");
        }
        for (UUID targetCardId : targetCardIds) {
            validateGraveyardCardTargetable(gameData, targetCardId, playerId);
        }
        for (CardEffect effect : effects) {
            if (effect instanceof ReturnTargetCardsFromGraveyardToBattlefieldEffect returnEffect
                    && returnEffect.hasTotalManaValueCap()) {
                validateTotalManaValueGraveyardTargets(gameData, playerId, returnEffect, targetCardIds,
                        sourceCardId, xValue, gainLink);
                return;
            }
        }
        // "Up to N target cards in graveyards" named by the ability's steps (Bow of Nylea).
        CardSubject.TargetGraveyardCards targetGraveyardCards = EffectResolution.targetGraveyardCards(effects);
        if (targetCardIds.isEmpty()) {
            boolean zeroTargetsAllowed = targetGraveyardCards != null && targetGraveyardCards.minTargets() == 0
                    || effects.stream().anyMatch(effect ->
                    effect instanceof TargetedGraveyardCardsEffect targetCards && !targetCards.targetPlayer()
                            || effect instanceof ExileCardsFromGraveyardEffect
                            || effect instanceof ExileCardsEffect graveyardEffect
                            && graveyardEffect.allowZeroTargets()
                            || effect instanceof ReturnTargetCardsFromGraveyardToHandEffect returnEffect
                            && returnEffect.minTargets() == 0
                            || effect instanceof ReturnCardFromGraveyardEffect returnEffect
                            && returnEffect.upTo())
                    || effects.stream().anyMatch(effect ->
                    effect instanceof ReturnTargetCardsFromGraveyardToBattlefieldEffect returnEffect
                            && (returnEffect.source() == GraveyardSearchScope.ALL_GRAVEYARDS
                            || returnEffect.dynamicMaxTargets() != null && returnEffect.minTargets() == 0))
                    || xValue != null && xValue == 0 && effects.stream()
                    .anyMatch(effect -> effect instanceof ReturnTargetCardsFromGraveyardToBattlefieldEffect
                            && ((ReturnTargetCardsFromGraveyardToBattlefieldEffect) effect).xScaled());
            if (!zeroTargetsAllowed) {
                throw new IllegalStateException("Must select graveyard targets");
            }
        }
        if (targetGraveyardCards != null) {
            if (targetCardIds.size() < targetGraveyardCards.minTargets()) {
                throw new IllegalStateException("Must target " + targetGraveyardCards.minTargets() + " cards");
            }
            validateTargetedGraveyardCards(gameData, playerId, targetGraveyardCards.maxTargets(),
                    targetGraveyardCards.filter(), targetGraveyardCards.scope(),
                    targetGraveyardCards.singleGraveyard(), targetCardIds, sourceCardId, gainLink);
            return;
        }
        for (CardEffect effect : effects) {
            if (effect instanceof TargetedGraveyardCardsEffect libraryEffect && !libraryEffect.targetPlayer()) {
                validateTargetedGraveyardCards(gameData, playerId, libraryEffect.maxTargets(),
                        libraryEffect.filter(), libraryEffect.source(), libraryEffect.fromOtherGraveyards(),
                        targetCardIds, sourceCardId, gainLink);
                break;
            }
            if (effect instanceof ReturnCardFromGraveyardEffect returnEffect && returnEffect.targetGraveyard()) {
                if (targetCardIds.size() > 1 || targetCardIds.isEmpty() && !returnEffect.upTo()) {
                    throw new IllegalStateException("Must select "
                            + (returnEffect.upTo() ? "up to one" : "one") + " graveyard target");
                }
                for (UUID cardId : targetCardIds) {
                    Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
                    if (card == null) {
                        throw new IllegalStateException("Target card not found in any graveyard");
                    }
                    if (!matchesReturnCardFilter(gameData, returnEffect, card, sourceCardId, gainLink)) {
                        throw new IllegalStateException("Target card must be a "
                                + (returnEffect.filter() == null
                                ? "card of the chosen type"
                                : CardPredicateUtils.describeFilter(returnEffect.filter())));
                    }
                    if (returnEffect.source() == GraveyardSearchScope.CONTROLLERS_GRAVEYARD) {
                        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
                        if (graveyardOwnerId != null && !graveyardOwnerId.equals(playerId)) {
                            throw new IllegalStateException("Target must be in your graveyard");
                        }
                    }
                    UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
                    if (returnEffect.targetPutIntoGraveyardFromAnywhereThisTurn()
                            && (graveyardOwnerId == null
                            || !ZoneMoveHistory.inGraveyardSinceArrival(gameData.turnHistory(), graveyardOwnerId,
                            cardId, move -> true))) {
                        throw new IllegalStateException("Target must be a card put into a graveyard this turn");
                    }
                    if (returnEffect.targetPutIntoGraveyardFromLibraryThisTurn()
                            && (graveyardOwnerId == null
                            || !ZoneMoveHistory.inGraveyardSinceArrival(gameData.turnHistory(), graveyardOwnerId,
                            cardId, ZoneMoveHistory.CardMove::fromLibrary))) {
                        throw new IllegalStateException(
                                "Target must be a card put into a graveyard from a library this turn");
                    }
                    if (returnEffect.targetMilledThisTurn()
                            && (graveyardOwnerId == null
                            || !ZoneMoveHistory.inGraveyardSinceArrival(gameData.turnHistory(), graveyardOwnerId,
                            cardId, ZoneMoveHistory.CardMove::milled))) {
                        throw new IllegalStateException("Target must be a card milled this turn");
                    }
                    if (returnEffect.targetDiscardedOrPutIntoGraveyardFromLibraryThisTurn()
                            && (graveyardOwnerId == null
                            || (!LibraryHistory.discardedAndInGraveyard(gameData.turnHistory(), graveyardOwnerId,
                            cardId)
                            && !ZoneMoveHistory.inGraveyardSinceArrival(gameData.turnHistory(), graveyardOwnerId,
                            cardId, ZoneMoveHistory.CardMove::fromLibrary)))) {
                        throw new IllegalStateException(
                                "Target must have been discarded or put into a graveyard from a library this turn");
                    }
                }
                break;
            }
            if (effect instanceof ExileCardsEffect anyGraveyardEffect
                    && anyGraveyardEffect.scope() == GraveyardExileScope.TARGET_CARDS_ANY_GRAVEYARD) {
                // "Exile up to N target cards from a single graveyard" (Rag Dealer) — any player's
                // graveyard, at most N distinct cards, and all of them in the same graveyard.
                if (anyGraveyardEffect.exactTargetCount()
                        && targetCardIds.size() != anyGraveyardEffect.count()) {
                    throw new IllegalStateException("Must select exactly " + anyGraveyardEffect.count()
                            + " target cards");
                }
                if (targetCardIds.size() > anyGraveyardEffect.count()) {
                    throw new IllegalStateException("Cannot target more than " + anyGraveyardEffect.count() + " cards");
                }
                if (new HashSet<>(targetCardIds).size() != targetCardIds.size()) {
                    throw new IllegalStateException("Cannot target the same card twice");
                }
                UUID sharedGraveyardOwnerId = null;
                for (UUID cardId : targetCardIds) {
                    Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
                    if (card == null) {
                        throw new IllegalStateException("Target card not found in any graveyard");
                    }
                    if (anyGraveyardEffect.filter() != null
                            && !predicateEvaluationService.matchesCardPredicateForAbility(card,
                            anyGraveyardEffect.filter(), sourceCardId, gameData,
                            gameQueryService.findGraveyardOwnerById(gameData, cardId), xValue, gainLink)) {
                        throw new IllegalStateException("Target card must be a "
                                + CardPredicateUtils.describeFilter(anyGraveyardEffect.filter()));
                    }
                    UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
                    if (sharedGraveyardOwnerId == null) {
                        sharedGraveyardOwnerId = graveyardOwnerId;
                    } else if (!sharedGraveyardOwnerId.equals(graveyardOwnerId)) {
                        throw new IllegalStateException("All targets must be in a single graveyard");
                    }
                }
                break;
            }
            if (effect instanceof ExileCardsEffect graveyardEffect
                    && graveyardEffect.scope() == GraveyardExileScope.TARGET_CARDS_OPPONENT_GRAVEYARD) {
                if ((!graveyardEffect.allowZeroTargets() || !targetCardIds.isEmpty())
                        && targetCardIds.size() != graveyardEffect.count()) {
                    throw new IllegalStateException("Must select exactly " + graveyardEffect.count() + " target cards");
                }
                if (new HashSet<>(targetCardIds).size() != targetCardIds.size()) {
                    throw new IllegalStateException("Cannot target the same card twice");
                }
                UUID sharedGraveyardOwnerId = null;
                for (UUID cardId : targetCardIds) {
                    Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
                    if (card == null) {
                        throw new IllegalStateException("Target card not found in any graveyard");
                    }
                    UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
                    if (graveyardOwnerId != null && graveyardOwnerId.equals(playerId)) {
                        throw new IllegalStateException("Target must be in an opponent's graveyard");
                    }
                    if (sharedGraveyardOwnerId == null) {
                        sharedGraveyardOwnerId = graveyardOwnerId;
                    } else if (!sharedGraveyardOwnerId.equals(graveyardOwnerId)) {
                        throw new IllegalStateException("All targets must be in a single opponent's graveyard");
                    }
                }
                break;
            }
            if (effect instanceof ExileCardsEffect graveyardEffect
                    && graveyardEffect.scope() == GraveyardExileScope.TARGET_CARDS_CONTROLLER_GRAVEYARD) {
                if (targetCardIds.size() > graveyardEffect.count()) {
                    throw new IllegalStateException("Cannot target more than " + graveyardEffect.count() + " cards");
                }
                if (graveyardEffect.exactTargetCount() && targetCardIds.size() != graveyardEffect.count()) {
                    throw new IllegalStateException("Must select exactly " + graveyardEffect.count() + " target cards");
                }
                if (new HashSet<>(targetCardIds).size() != targetCardIds.size()) {
                    throw new IllegalStateException("Cannot target the same card twice");
                }
                for (UUID cardId : targetCardIds) {
                    Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
                    if (card == null) {
                        throw new IllegalStateException("Target card not found in any graveyard");
                    }
                    UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
                    if (graveyardOwnerId != null && !graveyardOwnerId.equals(playerId)) {
                        throw new IllegalStateException("Target must be in your graveyard");
                    }
                    if (graveyardEffect.filter() != null
                            && !predicateEvaluationService.matchesCardPredicateForAbility(
                            card, graveyardEffect.filter(), sourceCardId, gameData, graveyardOwnerId,
                            xValue, gainLink)) {
                        throw new IllegalStateException("Target card must be a "
                                + CardPredicateUtils.describeFilter(graveyardEffect.filter()));
                    }
                }
                break;
            }
            if (effect instanceof ExileCardsFromGraveyardEffect exileEffect) {
                // "Exile up to N target cards from graveyards" (e.g. Faerie Macabre) — any graveyard,
                // no more than N distinct targets, each still present in a graveyard.
                if (!exileEffect.xScaled() && targetCardIds.size() > exileEffect.maxTargets()) {
                    throw new IllegalStateException("Cannot target more than " + exileEffect.maxTargets() + " cards");
                }
                if (exileEffect.xScaled() && xValue != null && targetCardIds.size() > xValue) {
                    throw new IllegalStateException("Cannot target more than " + xValue + " cards");
                }
                if (new HashSet<>(targetCardIds).size() != targetCardIds.size()) {
                    throw new IllegalStateException("Cannot target the same card twice");
                }
                UUID sharedGraveyardOwnerId = null;
                for (UUID cardId : targetCardIds) {
                    if (gameQueryService.findCardInGraveyardById(gameData, cardId) == null) {
                        throw new IllegalStateException("Target card not found in any graveyard");
                    }
                    if (exileEffect.singleGraveyard()) {
                        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
                        if (sharedGraveyardOwnerId == null) {
                            sharedGraveyardOwnerId = graveyardOwnerId;
                        } else if (!sharedGraveyardOwnerId.equals(graveyardOwnerId)) {
                            throw new IllegalStateException("All targets must be in a single graveyard");
                        }
                    }
                }
                break;
            }
            if (effect instanceof ReturnTargetCardsFromGraveyardToHandEffect returnCardsEffect) {
                // "Return up to N target [type] cards from your graveyard to your hand" (Soul of
                // Innistrad) — no more than N distinct cards, each in the controller's own graveyard
                // and matching the filter.
                // A dynamic cap (Reap) is computed and enforced at cast time by the multi-graveyard
                // choice itself — there is no fixed number to check against here.
                if (returnCardsEffect.xScaled()) {
                    int effectiveXValue = xValue == null ? 0 : xValue;
                    if (targetCardIds.size() != effectiveXValue) {
                        throw new IllegalStateException("Must target exactly " + effectiveXValue + " cards");
                    }
                } else if (returnCardsEffect.dynamicMaxTargets() == null
                        && targetCardIds.size() > returnCardsEffect.maxTargets()) {
                    throw new IllegalStateException("Cannot target more than "
                            + returnCardsEffect.maxTargets() + " cards");
                }
                if (returnCardsEffect.exactTargets()
                        && targetCardIds.size() != returnCardsEffect.maxTargets()) {
                    throw new IllegalStateException("Must target exactly "
                            + returnCardsEffect.maxTargets() + " cards");
                }
                if (returnCardsEffect.maxOnePerCardType().isEmpty()
                        && new HashSet<>(targetCardIds).size() != targetCardIds.size()) {
                    throw new IllegalStateException("Cannot target the same card twice");
                }
                for (UUID cardId : targetCardIds) {
                    Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
                    if (card == null) {
                        throw new IllegalStateException("Target card not found in any graveyard");
                    }
                    if (returnCardsEffect.filter() != null
                            && !predicateEvaluationService.matchesCardPredicateForAbility(
                            card, returnCardsEffect.filter(), sourceCardId, gameData, card.getOwnerId(), null,
                            gainLink)) {
                        throw new IllegalStateException("Target card must be a "
                                + CardPredicateUtils.describeFilter(returnCardsEffect.filter()));
                    }
                }
                if (!returnCardsEffect.maxOnePerCardType().isEmpty()) {
                    List<Card> targetedCards = targetCardIds.stream()
                            .map(cardId -> gameQueryService.findCardInGraveyardById(gameData, cardId))
                            .filter(java.util.Objects::nonNull)
                            .toList();
                    List<CardType> typeSlots = List.copyOf(returnCardsEffect.maxOnePerCardType());
                    if (!GraveyardChoiceHandlerService.canAssignDistinctCardTypes(
                            targetedCards, typeSlots, new HashSet<>())) {
                        CardType conflict = typeSlots.stream()
                                .filter(cardType -> targetedCards.stream()
                                        .filter(card -> card.hasType(cardType)).count() > 1)
                                .findFirst().orElse(null);
                        throw new IllegalStateException(conflict == null
                                ? "Each targeted card must fill a different card type"
                                : "Cannot target more than one " + conflict.name().toLowerCase() + " card");
                    }
                }
                for (UUID cardId : targetCardIds) {
                    UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
                    if (graveyardOwnerId != null && !graveyardOwnerId.equals(playerId)) {
                        throw new IllegalStateException("Target must be in your graveyard");
                    }
                }
                break;
            }
            if (effect instanceof ReturnTargetCardsFromGraveyardToBattlefieldEffect returnCardsEffect) {
                if (!returnCardsEffect.xScaled()
                        && targetCardIds.size() < returnCardsEffect.minTargets()) {
                    throw new IllegalStateException("Must target at least "
                            + returnCardsEffect.minTargets() + " cards");
                }
                if (returnCardsEffect.dynamicMaxTargets() != null && xValue != null) {
                    int dynamicMaxTargets = amountEvaluationService.evaluate(gameData,
                            returnCardsEffect.dynamicMaxTargets(),
                            new AmountContext(playerId, null, null, xValue, 0));
                    if (targetCardIds.size() > dynamicMaxTargets) {
                        throw new IllegalStateException("Cannot target more than "
                                + dynamicMaxTargets + " cards");
                    }
                } else if (!returnCardsEffect.xScaled() && targetCardIds.size() > returnCardsEffect.maxTargets()) {
                    throw new IllegalStateException("Cannot target more than "
                            + returnCardsEffect.maxTargets() + " cards");
                }
                if (returnCardsEffect.xScaled() && xValue != null) {
                    if (targetCardIds.size() > xValue) {
                        throw new IllegalStateException("Cannot target more than " + xValue + " cards");
                    }
                    long matchingCards = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                            .filter(card -> predicateEvaluationService.matchesCardPredicateForAbility(
                                    card, returnCardsEffect.filter(), sourceCardId, gameData, playerId,
                                    xValue, gainLink))
                            .count();
                    int requiredTargets = Math.min(xValue, (int) matchingCards);
                    if (targetCardIds.size() != requiredTargets) {
                        throw new IllegalStateException("Must target exactly " + requiredTargets + " cards");
                    }
                }
                if (new HashSet<>(targetCardIds).size() != targetCardIds.size()) {
                    throw new IllegalStateException("Cannot target the same card twice");
                }
                for (UUID cardId : targetCardIds) {
                    Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
                    if (card == null) {
                        throw new IllegalStateException("Target card not found in any graveyard");
                    }
                    if (!predicateEvaluationService.matchesCardPredicateForAbility(
                            card, returnCardsEffect.filter(), sourceCardId, gameData, playerId,
                            xValue, gainLink)) {
                        throw new IllegalStateException("Target card must be a creature card");
                    }
                    UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
                    if (returnCardsEffect.source() == GraveyardSearchScope.CONTROLLERS_GRAVEYARD
                            && graveyardOwnerId != null && !graveyardOwnerId.equals(playerId)) {
                        throw new IllegalStateException("Target must be in your graveyard");
                    }
                }
                break;
            }
        }
        validateDeclarativeGraveyardTargets(
                gameData, playerId, effects, targetCardIds, sourceCardId, xValue, gainLink);
    }

    private void validateDeclarativeGraveyardTargets(GameData gameData, UUID playerId,
                                                      List<CardEffect> effects, List<UUID> targetCardIds,
                                                      UUID sourceCardId, Integer xValue, String gainLink) {
        List<CardEffect> declarativeEffects = effects.stream()
                .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD))
                .toList();
        if (declarativeEffects.isEmpty()) {
            return;
        }

        Permanent sourcePermanent = sourceCardId == null ? null : gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(permanent -> sourceCardId.equals(permanent.getCard().getId())
                        || sourceCardId.equals(permanent.getOriginalCard().getId()))
                .findFirst()
                .orElse(null);
        Card sourceCard = sourcePermanent == null ? null : sourcePermanent.getCard();
        if (sourceCard == null && sourceCardId != null) {
            sourceCard = gameQueryService.findCardInGraveyardById(gameData, sourceCardId);
        }
        int effectiveXValue = xValue == null ? 0 : xValue;
        for (UUID targetCardId : targetCardIds) {
            GameText rejection = null;
            boolean legalForAnEffect = false;
            for (CardEffect effect : declarativeEffects) {
                var reason = targetValidationService.checkEffectTargets(
                        List.of(effect),
                        new TargetValidationContext(gameData, targetCardId, Zone.GRAVEYARD,
                                sourceCard, effectiveXValue, playerId, sourcePermanent).withGainLink(gainLink));
                if (reason.isEmpty()) {
                    legalForAnEffect = true;
                    break;
                }
                if (rejection == null) {
                    rejection = reason.get();
                }
            }
            if (!legalForAnEffect) {
                throw new GameActionException(
                        rejection != null ? rejection : GameText.plain("Invalid graveyard target"));
            }
        }
    }

    /**
     * Refuses {@code cardId}, a card in a graveyard, as a target of a spell or ability {@code controllerId} controls
     * while an effect says it can't be one: "Cards in graveyards can't be the targets of spells or abilities"
     * (Ground Seal), or an opponent's protection of the land cards in graveyards. An ID of no card in a graveyard is
     * left to the caller.
     */
    private void validateGraveyardCardTargetable(GameData gameData, UUID cardId, UUID controllerId) {
        if (!gameQueryService.canGraveyardCardsBeTargeted(gameData)) {
            throw new IllegalStateException("Cards in graveyards can't be the targets of spells or abilities");
        }
        if (gameQueryService.isLandCardTargetRestricted(gameData,
                gameQueryService.findCardInGraveyardById(gameData, cardId), controllerId)) {
            throw new IllegalStateException(
                    "Land cards in graveyards can't be the targets of spells or abilities opponents control");
        }
    }

    private void validateTotalManaValueGraveyardTargets(
            GameData gameData, UUID playerId,
            ReturnTargetCardsFromGraveyardToBattlefieldEffect effect,
            List<UUID> targetCardIds, UUID sourceCardId, Integer xValue, String gainLink) {
        if (new HashSet<>(targetCardIds).size() != targetCardIds.size()) {
            throw new IllegalStateException("Cannot target the same card twice");
        }
        if (effect.maxTargets() > 0 && targetCardIds.size() > effect.maxTargets()) {
            throw new IllegalStateException("Too many target cards selected");
        }

        int maxTotalManaValue = effect.dynamicMaxTotalManaValue() == null
                ? effect.maxTotalManaValue()
                : Math.max(0, amountEvaluationService.evaluate(gameData,
                        effect.dynamicMaxTotalManaValue(),
                        new AmountContext(playerId, null, null, xValue == null ? 0 : xValue, 0)));
        int totalManaValue = 0;
        for (UUID cardId : targetCardIds) {
            Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
            if (card == null) {
                throw new IllegalStateException("Target card not found in any graveyard");
            }
            UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
            if (effect.source() == GraveyardSearchScope.CONTROLLERS_GRAVEYARD
                    && (graveyardOwnerId == null || !graveyardOwnerId.equals(playerId))) {
                throw new IllegalStateException("Target must be in your graveyard");
            }
            if (effect.filter() != null && !predicateEvaluationService.matchesCardPredicateForAbility(card,
                    effect.filter(), sourceCardId, gameData, card.getOwnerId(), null, gainLink)) {
                throw new IllegalStateException("Target card must be a "
                        + CardPredicateUtils.describeFilter(effect.filter()));
            }
            totalManaValue += gameData.manaValueOf(card);
            if (totalManaValue > maxTotalManaValue) {
                throw new IllegalStateException("Target cards' total mana value cannot exceed "
                        + maxTotalManaValue);
            }
        }
    }

    private boolean matchesReturnCardFilter(GameData gameData, ReturnCardFromGraveyardEffect effect,
                                             Card card, UUID sourceCardId, String gainLink) {
        if (effect.sourceChosenSubtype()) {
            CardSubtype chosenSubtype = findSourceChosenSubtype(gameData, sourceCardId, gainLink);
            UUID cardOwnerId = card.getOwnerId() != null
                    ? card.getOwnerId()
                    : gameQueryService.findGraveyardOwnerById(gameData, card.getId());
            return chosenSubtype != null
                    && (card.hasKeyword(Keyword.CHANGELING)
                    || gameQueryService.cardHasSubtype(card, chosenSubtype, gameData, cardOwnerId));
        }
        return effect.filter() == null
                || predicateEvaluationService.matchesCardPredicateForAbility(card, effect.filter(), sourceCardId,
                gameData, card.getOwnerId(), null, gainLink);
    }

    /**
     * The type chosen for the linked abilities of the ability of {@code sourceCardId}'s permanent that it gained
     * through {@code gainLink} ({@code null}: one of its own, CR 607.5a); {@code null} when there is none.
     */
    private CardSubtype findSourceChosenSubtype(GameData gameData, UUID sourceCardId, String gainLink) {
        if (sourceCardId == null) {
            return null;
        }
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            for (Permanent permanent : battlefield) {
                if (permanent.getCard().getId().equals(sourceCardId)
                        || permanent.getOriginalCard().getId().equals(sourceCardId)) {
                    return permanent.choicesFor(gainLink).subtype();
                }
            }
        }
        return null;
    }

    /**
     * Validates up to {@code maxTargets} target cards in graveyards of {@code scope} ({@code 0}: any number): distinct
     * cards, each still in a graveyard of that scope and matching {@code filter}, judged for the ability of
     * {@code sourceCardId} gained through {@code gainLink} ({@code null}: one of its own), all in one graveyard where
     * {@code singleGraveyard} says so.
     */
    private void validateTargetedGraveyardCards(GameData gameData, UUID playerId, int maxTargets,
                                                CardPredicate filter, GraveyardSearchScope scope,
                                                boolean singleGraveyard, List<UUID> targetCardIds,
                                                UUID sourceCardId, String gainLink) {
        if (maxTargets != 0 && targetCardIds.size() > maxTargets) {
            throw new IllegalStateException("Cannot target more than " + maxTargets + " cards");
        }
        if (new HashSet<>(targetCardIds).size() != targetCardIds.size()) {
            throw new IllegalStateException("Cannot target the same card twice");
        }

        UUID sharedOwnerId = null;
        for (UUID cardId : targetCardIds) {
            Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
            if (card == null) {
                throw new IllegalStateException("Target card not found in any graveyard");
            }
            if (filter != null && !predicateEvaluationService.matchesCardPredicateForAbility(card, filter, sourceCardId,
                    gameData, card.getOwnerId(), null, gainLink)) {
                throw new IllegalStateException("Target card must be a " + CardPredicateUtils.describeFilter(filter));
            }
            UUID ownerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
            if (scope == GraveyardSearchScope.CONTROLLERS_GRAVEYARD && ownerId != null && !ownerId.equals(playerId)) {
                throw new IllegalStateException("Target must be in your graveyard");
            }
            if (scope == GraveyardSearchScope.OPPONENT_GRAVEYARD && ownerId != null && ownerId.equals(playerId)) {
                throw new IllegalStateException("Target must be in an opponent's graveyard");
            }
            if (!singleGraveyard) {
                continue;
            }
            if (sharedOwnerId == null) {
                sharedOwnerId = ownerId;
            } else if (!sharedOwnerId.equals(ownerId)) {
                throw new IllegalStateException("All targets must be in a single graveyard");
            }
        }
    }

    /** Returns an activated ability's target cap, including any amount evaluated at activation. */
    int getEffectiveMaxTargetsForAbility(GameData gameData, UUID controllerId, ActivatedAbility ability,
                                         Card sourceCard, int xValue) {
        if (ability.getDynamicMaxTargets() == null) {
            return ability.getEffectiveMaxTargets(xValue);
        }
        UUID sourcePermanentId = sourceCard == null
                ? null : findSourcePermanentIdByCardId(gameData, sourceCard.getId());
        Permanent sourcePermanent = sourcePermanentId == null
                ? null : gameQueryService.findPermanentById(gameData, sourcePermanentId);
        int dynamicMaxTargets = amountEvaluationService.evaluate(gameData, ability.getDynamicMaxTargets(),
                new AmountContext(controllerId, sourcePermanent, null, xValue, 0));
        return ability.getEffectiveMaxTargets(xValue, dynamicMaxTargets);
    }

    public void validateMultiTargetAbility(GameData gameData, UUID playerId, ActivatedAbility ability, List<UUID> targetIds, Card sourceCard) {
        validateMultiTargetAbility(gameData, playerId, ability, targetIds, sourceCard, 0);
    }

    /**
     * Validates a multi-target ability's chosen targets. {@code xValue} is the X paid for the
     * ability's {@code {X}} cost and bounds the target count for X-scaled abilities (Runed Arch).
     */
    public void validateMultiTargetAbility(GameData gameData, UUID playerId, ActivatedAbility ability, List<UUID> targetIds, Card sourceCard, int xValue) {
        validateMultiTargetAbility(gameData, playerId, ability, targetIds, sourceCard, xValue, ability.getEffects());
    }

    public void validateMultiTargetAbility(GameData gameData, UUID playerId, ActivatedAbility ability,
                                           List<UUID> targetIds, Card sourceCard, int xValue,
                                           List<CardEffect> abilityEffects) {
        validateMultiTargetCount(targetIds, ability.getEffectiveMinTargets(xValue),
                getEffectiveMaxTargetsForAbility(gameData, playerId, ability, sourceCard, xValue),
                null, ability.isAllowSharedTargets());

        List<TargetFilter> perPositionFilters = ability.getMultiTargetFilters();
        // An unfiltered position is restricted by what the ability's own effects declare, exactly
        // as target enumeration reads it (ValidTargetService.computeValidTargetsForAbility).
        boolean allowsPlayers = ability.getTargetFilter() == null
                && EffectResolution.allowsPlayerTargets(abilityEffects);
        PermanentPredicate declaredRestriction = ability.getTargetFilter() == null
                ? EffectResolution.declaredPermanentRestriction(abilityEffects).orElse(null)
                : null;
        // "Up to one target X and up to one target Y": each target is checked against the distinct
        // slot it fills, which need not be its list position.
        boolean allSlotsOptional = hasAllOptionalTargetSlots(ability, xValue);
        List<Integer> optionalSlots = allSlotsOptional
                ? targetGroupAssignmentService.assignOptionalSlots(gameData, perPositionFilters, targetIds,
                        abilityFilterContext(gameData, ability, sourceCard.getId(), playerId)).orElse(null)
                : null;
        for (int i = 0; i < targetIds.size(); i++) {
            UUID targetId = targetIds.get(i);
            TargetFilter positionFilter = getPositionFilter(perPositionFilters,
                    optionalSlots != null ? optionalSlots.get(i) : i);
            if (positionFilter == null) {
                positionFilter = ability.getTargetFilter();
            }

            // "Any target" position (Chandra, the Firebrand −6): players are legal alongside
            // creatures and planeswalkers, and no other permanent type is.
            if (positionFilter == null && allowsPlayers && gameData.playerIds.contains(targetId)) {
                String peaceTalks = peaceTalksUntargetableReason(gameData);
                if (peaceTalks != null) {
                    throw new IllegalStateException(peaceTalks);
                }
                validatePlayerTargetable(gameData, targetId, playerId, sourceCard);
                continue;
            }

            // Player-targeting position
            if (positionFilter instanceof PlayerPredicateTargetFilter playerFilter) {
                if (!gameData.playerIds.contains(targetId)) {
                    throw new IllegalStateException("Invalid player target");
                }
                String peaceTalks = peaceTalksUntargetableReason(gameData);
                if (peaceTalks != null) {
                    throw new IllegalStateException(peaceTalks);
                }
                // Preacher: the player index only selects whose creature is chosen; the player is
                // not a target, so shroud/hexproof/protection don't apply to it.
                boolean opponentIsChooserOnly = i == 0 && ability.isControllerChoosesOpponentForTarget()
                        && ability.getOpponentChosenTargetIndex() == 1;
                if (!opponentIsChooserOnly) {
                    validatePlayerTargetable(gameData, targetId, playerId, sourceCard);
                }
                validatePlayerPredicate(gameData, playerId, targetId, playerFilter.predicate(), playerFilter.errorMessage(),
                        findSourcePermanentIdByCardId(gameData, sourceCard.getId()), ability.getGainLink());
                continue;
            }

            // "Target player or planeswalker" position (Chandra, Pyromaster +1): the player side is
            // checked against the filter's player predicate, the permanent side falls through below.
            if (positionFilter instanceof AnyTargetPredicateTargetFilter anyFilter
                    && gameData.playerIds.contains(targetId)) {
                String peaceTalks = peaceTalksUntargetableReason(gameData);
                if (peaceTalks != null) {
                    throw new IllegalStateException(peaceTalks);
                }
                validatePlayerTargetable(gameData, targetId, playerId, sourceCard);
                validatePlayerPredicate(gameData, playerId, targetId, anyFilter.playerPredicate(), anyFilter.errorMessage(),
                        findSourcePermanentIdByCardId(gameData, sourceCard.getId()), ability.getGainLink());
                continue;
            }

            if (positionFilter instanceof GraveyardCardPredicateTargetFilter graveyardFilter) {
                validateGraveyardCardTarget(gameData, sourceCard, graveyardFilter, targetId, playerId, xValue,
                        ability.getGainLink());
                continue;
            }

            if (positionFilter instanceof ExiledCardPredicateTargetFilter exiledFilter) {
                validateExiledCardTarget(gameData, sourceCard, abilityEffects, exiledFilter,
                        targetId, playerId, xValue, ability.getGainLink());
                continue;
            }

            // Permanent-targeting position
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target == null) {
                throw new IllegalStateException("Invalid target");
            }

            String peaceTalks = peaceTalksUntargetableReason(gameData);
            if (peaceTalks != null) {
                throw new IllegalStateException(peaceTalks);
            }
            validatePermanentTargetable(gameData, target, playerId);
            if (positionFilter == null && declaredRestriction != null
                    && !predicateEvaluationService.matchesPermanentPredicate(target, declaredRestriction,
                            abilityFilterContext(gameData, ability, sourceCard.getId(), playerId))) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, target),
                        " is not a legal target"));
            }
            validateHexproofFromColor(gameData, target, sourceCard, playerId);

            // Can't be targeted by non-color sources (e.g. Gaea's Revenge)
            if (gameQueryService.cantBeTargetedByNonColorSources(gameData, target, sourceCard, playerId)) {
                throw new GameActionException(nonColorSourceRestrictionMessage(gameData, target));
            }

            if (gameQueryService.cantBeTargetedByWallOnlySources(gameData, target)
                    && sourceCanTargetOnlyWalls(sourceCard, abilityEffects, ability.getTargetFilter(), perPositionFilters)) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, target),
                        " can't be targeted by spells or abilities that can target only Walls"));
            }

            // Per-position filter
            if (positionFilter != null) {
                var targetFilterContext = abilityFilterContext(gameData, ability, sourceCard.getId(), playerId);
                try {
                    predicateEvaluationService.validateTargetFilter(positionFilter, target, targetFilterContext);
                } catch (IllegalStateException wrongPosition) {
                    // "Up to one target X and up to one target Y": when every slot is optional, an
                    // omitted earlier slot shifts a later-slot target into an earlier list position.
                    if (!skippedOptionalSlotAccepts(ability, xValue, perPositionFilters, i, target,
                            targetFilterContext)) {
                        throw wrongPosition;
                    }
                }
            }
        }

        if (allSlotsOptional && optionalSlots == null && targetIds.size() <= perPositionFilters.size()) {
            throw new IllegalStateException("Targets cannot fill the declared target slots");
        }
        validateTargetCardGroupConstraints(gameData, abilityEffects, targetIds);
        validateMultiTargetConstraint(gameData, ability.getMultiTargetConstraint(), targetIds);
        validateFlagbearerTargetChoiceForMultiAbility(gameData, playerId, ability, abilityEffects,
                targetIds, sourceCard, xValue);
    }

    /** Whether the spell declares several target groups and each is an optional group of battlefield permanents. */
    public boolean hasAllOptionalPermanentTargetGroups(Card card) {
        List<TargetGroup> groups = card.getTargetGroups();
        return groups.size() > 1 && groups.stream().allMatch(group -> group.getMinTargets() == 0
                && group.getMaxTargets() >= 1
                && TargetGroupAssignmentService.isPermanentGroupFilter(group.getFilter()));
    }

    /** Whether the chosen permanents can each be placed in an optional target group of the spell they fit. */
    public boolean fitsOptionalPermanentTargetGroups(GameData gameData, Card card, UUID controllerId,
                                                     List<UUID> targetIds) {
        return targetGroupAssignmentService.assignOptionalPermanentGroups(gameData, card, controllerId, targetIds)
                .isPresent();
    }

    /** Whether every per-position target slot of the ability is optional ("up to one target X and up to one target Y"). */
    public boolean hasAllOptionalTargetSlots(ActivatedAbility ability, int xValue) {
        return ability.getMultiTargetFilters().size() >= 2 && ability.getEffectiveMinTargets(xValue) == 0;
    }

    /**
     * Whether the chosen targets of an ability with all-optional target slots can each fill a distinct
     * slot whose filter they match, so a target picker can offer exactly the permanents that still fit.
     */
    public boolean fitsOptionalTargetSlots(GameData gameData, ActivatedAbility ability, Card sourceCard,
                                           UUID controllerId, List<UUID> targetIds) {
        return targetGroupAssignmentService.assignOptionalSlots(gameData, ability.getMultiTargetFilters(),
                targetIds, abilityFilterContext(gameData, ability, sourceCard.getId(), controllerId)).isPresent();
    }

    private boolean skippedOptionalSlotAccepts(ActivatedAbility ability, int xValue, List<TargetFilter> filters,
                                               int position, Permanent target, FilterContext context) {
        if (ability.getEffectiveMinTargets(xValue) != 0 || filters.size() < 2) {
            return false;
        }
        for (int later = position + 1; later < filters.size(); later++) {
            try {
                predicateEvaluationService.validateTargetFilter(filters.get(later), target, context);
                return true;
            } catch (IllegalStateException wrongSlot) {
                // try the next later slot
            }
        }
        return false;
    }

    private void validateTargetCardGroupConstraints(GameData gameData, List<CardEffect> effects,
                                                    List<UUID> targetIds) {
        for (CardEffect effect : effects) {
            if (!(effect instanceof TargetCardGroupEffect groupedEffect)
                    || !groupedEffect.targetGroupsMustShareGraveyard()) {
                continue;
            }
            UUID sharedGraveyardOwnerId = null;
            for (int group : groupedEffect.targetGroups()) {
                if (group < 0 || group >= targetIds.size()) {
                    throw new IllegalStateException("Must select all targets for the effect");
                }
                UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, targetIds.get(group));
                if (graveyardOwnerId == null) {
                    throw new IllegalStateException("Target card not found in any graveyard");
                }
                if (sharedGraveyardOwnerId == null) {
                    sharedGraveyardOwnerId = graveyardOwnerId;
                } else if (!sharedGraveyardOwnerId.equals(graveyardOwnerId)) {
                    throw new IllegalStateException("Those cards must be in the same graveyard");
                }
            }
        }
    }

    public void validateActivatedAbilityTargeting(GameData gameData,
                                                  UUID playerId,
                                                  ActivatedAbility ability,
                                                  List<CardEffect> abilityEffects,
                                                  UUID targetId,
                                                  Zone targetZone,
                                                  Card sourceCard,
                                                  int xValue) {
        validateActivatedAbilityTargeting(gameData, playerId, ability, abilityEffects, targetId, targetZone,
                sourceCard, xValue, hasCostDerivedManaValueTarget(abilityEffects));
    }

    /**
     * Validates a reflexive or may ability's target whose trigger event was about {@code triggeringPlayerId} ("target
     * creature that player controls"), which the ability's target restrictions read as the filter context's
     * triggering player.
     */
    public void validateActivatedAbilityTargeting(GameData gameData,
                                                  UUID playerId,
                                                  ActivatedAbility ability,
                                                  List<CardEffect> abilityEffects,
                                                  UUID targetId,
                                                  Zone targetZone,
                                                  Card sourceCard,
                                                  int xValue,
                                                  UUID triggeringPlayerId) {
        validateActivatedAbilityTargeting(gameData, playerId, ability, abilityEffects, targetId, targetZone,
                sourceCard, xValue, hasCostDerivedManaValueTarget(abilityEffects), triggeringPlayerId);
    }

    public void validateActivatedAbilityTargetingAfterCostSelection(GameData gameData,
                                                                     UUID playerId,
                                                                     ActivatedAbility ability,
                                                                     List<CardEffect> abilityEffects,
                                                                     UUID targetId,
                                                                     Zone targetZone,
                                                                     Card sourceCard,
                                                                     int xValue) {
        validateActivatedAbilityTargeting(gameData, playerId, ability, abilityEffects, targetId, targetZone,
                sourceCard, xValue, false);
    }

    private void validateActivatedAbilityTargeting(GameData gameData,
                                                   UUID playerId,
                                                   ActivatedAbility ability,
                                                   List<CardEffect> abilityEffects,
                                                   UUID targetId,
                                                   Zone targetZone,
                                                   Card sourceCard,
                                                   int xValue,
                                                   boolean deferCostDerivedXValueChecks) {
        validateActivatedAbilityTargeting(gameData, playerId, ability, abilityEffects, targetId, targetZone,
                sourceCard, xValue, deferCostDerivedXValueChecks, null);
    }

    private void validateActivatedAbilityTargeting(GameData gameData,
                                                   UUID playerId,
                                                   ActivatedAbility ability,
                                                   List<CardEffect> abilityEffects,
                                                   UUID targetId,
                                                   Zone targetZone,
                                                   Card sourceCard,
                                                   int xValue,
                                                   boolean deferCostDerivedXValueChecks,
                                                   UUID triggeringPlayerId) {
        // "Up to N" abilities (minTargets=0) allow choosing zero targets (CR 601.2c via 602.2b and 603.3d)
        if (ability.getMinTargets() == 0 && targetId == null) {
            return;
        }
        boolean targetsSomething = abilityEffects.stream()
                .anyMatch(effect -> effect.targetSpec().declaredTarget() != null
                        && !(effect instanceof ReturnCardFromGraveyardEffect returnEffect
                        && returnEffect.upTo())
                        && !(effect instanceof ExileCardsEffect exileEffect
                        && exileEffect.allowZeroTargets()))
                && !EffectResolution.needsDamageDistribution(abilityEffects);
        if (targetId == null && targetsSomething) {
            boolean playerOnly = abilityEffects.stream()
                    .filter(effect -> effect.targetSpec().declaredTarget() != null)
                    .allMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PLAYER)
                            && !effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT));
            throw new IllegalStateException(playerOnly
                    ? "Ability requires a target player"
                    : "Ability requires a target");
        }

        if (ability.getTargetFilter() != null && targetId != null) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target != null) {
                predicateEvaluationService.validateTargetFilter(
                        ability.getTargetFilter(),
                        target,
                        abilityFilterContext(gameData, ability, sourceCard.getId(), playerId).withXValue(xValue)
                                .withTriggeringPlayerId(triggeringPlayerId));
            } else if (gameData.playerIds.contains(targetId)
                    && ability.getTargetFilter() instanceof PlayerPredicateTargetFilter playerFilter) {
                validatePlayerPredicate(gameData, playerId, targetId, playerFilter.predicate(), playerFilter.errorMessage(),
                        findSourcePermanentIdByCardId(gameData, sourceCard.getId()), ability.getGainLink());
            } else if (gameData.playerIds.contains(targetId)
                    && ability.getTargetFilter() instanceof AnyTargetPredicateTargetFilter anyFilter) {
                validatePlayerPredicate(gameData, playerId, targetId, anyFilter.playerPredicate(), anyFilter.errorMessage(),
                        findSourcePermanentIdByCardId(gameData, sourceCard.getId()), ability.getGainLink());
            }
        } else if (!ability.getMultiTargetFilters().isEmpty()) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target != null) {
                predicateEvaluationService.validateTargetFilter(ability.getMultiTargetFilters().getFirst(),
                        target,
                        abilityFilterContext(gameData, ability, sourceCard.getId(), playerId).withXValue(xValue)
                                .withTriggeringPlayerId(triggeringPlayerId));
            }
        }

        // Prefer the ability's printed target restriction when both it and an individual effect
        // reject the same target. The effect check still runs for all remaining restrictions.
        targetValidationService.validateEffectTargets(abilityEffects,
                new TargetValidationContext(gameData, targetId, targetZone, sourceCard, xValue,
                        playerId, null, deferCostDerivedXValueChecks,
                        findSourcePermanentIdByCardId(gameData, sourceCard.getId()), null)
                        .withTriggeringPlayerId(triggeringPlayerId)
                        .withGainLink(ability.getGainLink()));

        if (targetId != null && gameData.playerIds.contains(targetId)) {
            validatePlayerTargetable(gameData, targetId, playerId, sourceCard);
        } else {
            validateTargetable(gameData, targetId, playerId);
        }

        Permanent protectedTarget = gameQueryService.findPermanentById(gameData, targetId);
        if (protectedTarget != null) {
            for (CardColor color : effectiveSourceColors(gameData, sourceCard)) {
                if (gameQueryService.hasProtectionFrom(gameData, protectedTarget, color)) {
                    throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, protectedTarget),
                            " has protection from " + color.name().toLowerCase()));
                }
            }
            if (gameQueryService.hasProtectionFromSource(gameData, protectedTarget, sourceCard, playerId)) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, protectedTarget),
                        " has protection from this source"));
            }
        }

        if (targetId != null && (gameQueryService.findPermanentById(gameData, targetId) != null
                || gameData.playerIds.contains(targetId))) {
            String peaceTalks = peaceTalksUntargetableReason(gameData);
            if (peaceTalks != null) {
                throw new IllegalStateException(peaceTalks);
            }
        }

        // Can't be the target of opponents' abilities (e.g. Shanna, Sisay's Legacy)
        if (targetId != null) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target != null && gameQueryService.cantBeTargetOfOpponentAbilities(gameData, target)) {
                UUID targetController = gameQueryService.findPermanentController(gameData, target.getId());
                if (targetController != null && !targetController.equals(playerId)) {
                    throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, target),
                            " can't be the target of abilities opponents control"));
                }
            }
            Optional<CardType> restrictedSourceType = target == null ? Optional.empty()
                    : gameQueryService.abilityCardTypeRestriction(gameData, target, sourceCard, null, playerId);
            if (restrictedSourceType.isPresent()) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, target),
                        " can't be the target of abilities from "
                        + restrictedSourceType.get().name().toLowerCase(Locale.ROOT) + " sources"));
            }
        }

        // Hexproof from color (blocks opponent's abilities of the specified color)
        if (targetId != null) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target != null) {
                validateHexproofFromColor(gameData, target, sourceCard, playerId);
            }
        }

        // Can't be targeted by non-color sources (e.g. Gaea's Revenge)
        if (targetId != null) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target != null && gameQueryService.cantBeTargetedByNonColorSources(
                    gameData, target, sourceCard, playerId)) {
                throw new GameActionException(nonColorSourceRestrictionMessage(gameData, target));
            }
            if (target != null && gameQueryService.cantBeTargetedByWallOnlySources(gameData, target)
                    && sourceCanTargetOnlyWalls(sourceCard, abilityEffects, ability.getTargetFilter())) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, target),
                        " can't be targeted by spells or abilities that can target only Walls"));
            }
        }

        if (violatesFlagbearerTargetChoiceForAbility(gameData, playerId, ability, abilityEffects,
                targetId, sourceCard, xValue)) {
            throw new IllegalStateException("Must target a Flagbearer if able");
        }

    }

    private boolean hasCostDerivedManaValueTarget(List<CardEffect> effects) {
        boolean tracksSacrificedManaValue = effects.stream().anyMatch(effect ->
                effect instanceof SacrificePermanentCost permanentCost && permanentCost.trackSacrificedManaValue());
        return tracksSacrificedManaValue && effects.stream().anyMatch(effect ->
                effect instanceof ReturnCardFromGraveyardEffect returnEffect
                        && (returnEffect.requiresManaValueEqualsX() || returnEffect.requiresManaValueAtMostX()));
    }

    public void validateSpellTargeting(GameData gameData, Card card, UUID targetId, Zone targetZone, UUID controllerId) {
        checkSpellTargeting(gameData, card, targetId, targetZone, controllerId, EffectResolution.needsTarget(card))
                .ifPresent(reason -> { throw new GameActionException(reason); });
    }

    public void validateSpellTargeting(GameData gameData, Card card, UUID targetId, Zone targetZone, UUID controllerId, boolean needsTarget) {
        checkSpellTargeting(gameData, card, targetId, targetZone, controllerId, needsTarget, 0)
                .ifPresent(reason -> { throw new GameActionException(reason); });
    }

    public void validateSpellTargeting(GameData gameData, Card card, UUID targetId, Zone targetZone, UUID controllerId, boolean needsTarget, int xValue) {
        checkSpellTargeting(gameData, card, targetId, targetZone, controllerId, needsTarget, xValue)
                .ifPresent(reason -> { throw new GameActionException(reason); });
    }

    public void validateSpellTargeting(GameData gameData, Card card, List<CardEffect> spellEffects,
                                       UUID targetId, Zone targetZone, UUID controllerId,
                                       boolean needsTarget, int xValue) {
        checkSpellTargeting(gameData, card, spellEffects, targetId, targetZone, controllerId, needsTarget, xValue)
                .ifPresent(reason -> { throw new GameActionException(reason); });
    }

    public void validateSpellTargeting(GameData gameData, Card card, List<CardEffect> spellEffects,
                                       UUID targetId, Zone targetZone, UUID controllerId,
                                       boolean needsTarget, int xValue, boolean kicked) {
        checkSpellTargeting(gameData, card, spellEffects, targetId, targetZone, controllerId,
                needsTarget, xValue, kicked)
                .ifPresent(reason -> { throw new GameActionException(reason); });
    }

    public void validateSpellTargeting(GameData gameData, Card card, List<CardEffect> spellEffects,
                                       UUID targetId, Zone targetZone, UUID controllerId,
                                       boolean needsTarget, int xValue, boolean kicked,
                                       boolean giftPromised) {
        checkSpellTargeting(gameData, card, spellEffects, targetId, targetZone, controllerId,
                needsTarget, xValue, kicked, false, giftPromised, false)
                .ifPresent(reason -> { throw new GameActionException(reason); });
    }

    public void validateSpellTargeting(GameData gameData, Card card, List<CardEffect> spellEffects,
                                       UUID targetId, Zone targetZone, UUID controllerId,
                                       boolean needsTarget, int xValue, boolean kicked,
                                       boolean giftPromised, boolean teamworkCostPaid) {
        checkSpellTargeting(gameData, card, spellEffects, targetId, targetZone, controllerId,
                needsTarget, xValue, kicked, false, giftPromised, teamworkCostPaid)
                .ifPresent(reason -> { throw new GameActionException(reason); });
    }

    public void validateSpellTargeting(GameData gameData, Card card, UUID targetId, Zone targetZone,
                                       UUID controllerId, boolean needsTarget, int xValue, boolean kicked) {
        checkSpellTargeting(gameData, card, targetId, targetZone, controllerId, needsTarget, xValue, kicked)
                .ifPresent(reason -> { throw new GameActionException(reason); });
    }

    public void validateSpellTargeting(GameData gameData, Card card, UUID targetId, Zone targetZone,
                                       UUID controllerId, boolean needsTarget, int xValue, boolean kicked,
                                       boolean giftPromised) {
        checkSpellTargeting(gameData, card, card.getCastingCostsAndSpellEffects(), targetId, targetZone,
                controllerId, needsTarget, xValue, kicked, false, giftPromised, false)
                .ifPresent(reason -> { throw new GameActionException(reason); });
    }

    public void validateSpellTargeting(GameData gameData, Card card, UUID targetId, Zone targetZone,
                                       UUID controllerId, boolean needsTarget, int xValue, boolean kicked,
                                       boolean giftPromised, boolean teamworkCostPaid) {
        checkSpellTargeting(gameData, card, card.getCastingCostsAndSpellEffects(), targetId, targetZone,
                controllerId, needsTarget, xValue, kicked, false, giftPromised, teamworkCostPaid)
                .ifPresent(reason -> { throw new GameActionException(reason); });
    }

    public Optional<GameText> checkSpellTargeting(GameData gameData, Card card, UUID targetId, Zone targetZone,
                                                UUID controllerId, boolean needsTarget, int xValue,
                                                boolean kicked, boolean castForMadnessCost) {
        return checkSpellTargeting(gameData, card, card.getCastingCostsAndSpellEffects(), targetId, targetZone,
                controllerId, needsTarget, xValue, kicked, castForMadnessCost);
    }

    public Optional<GameText> checkSpellTargeting(GameData gameData, Card card, UUID targetId, Zone targetZone, UUID controllerId) {
        return checkSpellTargeting(gameData, card, targetId, targetZone, controllerId, EffectResolution.needsTarget(card), 0);
    }

    private Optional<GameText> checkSpellTargeting(GameData gameData, Card card, UUID targetId, Zone targetZone, UUID controllerId, boolean needsTarget) {
        return checkSpellTargeting(gameData, card, targetId, targetZone, controllerId, needsTarget, 0);
    }

    private Optional<GameText> checkSpellTargeting(GameData gameData, Card card, UUID targetId, Zone targetZone, UUID controllerId, boolean needsTarget, int xValue) {
        return checkSpellTargeting(gameData, card, card.getCastingCostsAndSpellEffects(), targetId, targetZone,
                controllerId, needsTarget, xValue);
    }

    private Optional<GameText> checkSpellTargeting(GameData gameData, Card card, List<CardEffect> spellEffects,
                                                 UUID targetId, Zone targetZone, UUID controllerId,
                                                 boolean needsTarget, int xValue) {
        return checkSpellTargeting(gameData, card, spellEffects, targetId, targetZone, controllerId,
                needsTarget, xValue, false, false, false, false);
    }

    private Optional<GameText> checkSpellTargeting(GameData gameData, Card card, UUID targetId, Zone targetZone,
                                                 UUID controllerId, boolean needsTarget, int xValue, boolean kicked) {
        return checkSpellTargeting(gameData, card, card.getCastingCostsAndSpellEffects(), targetId, targetZone,
                controllerId, needsTarget, xValue, kicked, false);
    }

    private Optional<GameText> checkSpellTargeting(GameData gameData, Card card, List<CardEffect> spellEffects,
                                                 UUID targetId, Zone targetZone, UUID controllerId,
                                                 boolean needsTarget, int xValue, boolean kicked) {
        return checkSpellTargeting(gameData, card, spellEffects, targetId, targetZone, controllerId,
                needsTarget, xValue, kicked, false, false, false);
    }

    private Optional<GameText> checkSpellTargeting(GameData gameData, Card card, List<CardEffect> spellEffects,
                                                 UUID targetId, Zone targetZone, UUID controllerId,
                                                 boolean needsTarget, int xValue, boolean kicked,
                                                 boolean castForMadnessCost) {
        return checkSpellTargeting(gameData, card, spellEffects, targetId, targetZone, controllerId,
                needsTarget, xValue, kicked, castForMadnessCost, false, false);
    }

    private Optional<GameText> checkSpellTargeting(GameData gameData, Card card, List<CardEffect> spellEffects,
                                                 UUID targetId, Zone targetZone, UUID controllerId,
                                                 boolean needsTarget, int xValue, boolean kicked,
                                                 boolean castForMadnessCost, boolean giftPromised,
                                                 boolean teamworkCostPaid) {
        TargetFilter effectiveTargetFilter = targetFilterForCast(
                card.getTargetFilter(kicked), kicked, giftPromised, teamworkCostPaid);
        effectiveTargetFilter = TextChangeTransformer.transformTargetFilter(
                effectiveTargetFilter, TextChangeTransformer.globalColorWordReplacements(gameData));
        return checkSpellTargeting(gameData, card, spellEffects, targetId, targetZone, controllerId, needsTarget,
                xValue, kicked, castForMadnessCost, effectiveTargetFilter);
    }

    /** As above, with the restriction the spell puts on this target ({@code null}: none but its effects'). */
    private Optional<GameText> checkSpellTargeting(GameData gameData, Card card, List<CardEffect> spellEffects,
                                                 UUID targetId, Zone targetZone, UUID controllerId,
                                                 boolean needsTarget, int xValue, boolean kicked,
                                                 boolean castForMadnessCost, TargetFilter effectiveTargetFilter) {
        if (targetId != null && chosenBeforePayment(gameData, List.of(targetId))) {
            return Optional.empty();
        }
        if (effectiveTargetFilter instanceof StackEntryPredicateTargetFilter) {
            return checkSpellTargetOnStack(gameData, targetId, effectiveTargetFilter,
                    controllerId, null, xValue, kicked).map(GameText::plain);
        }
        if (targetZone == Zone.STACK
                || (spellEffects.stream().anyMatch(EffectResolution::targetsSpellOnStack)
                || card.getOwnEntryEffects().stream()
                        .anyMatch(EffectResolution::targetsSpellOnStack))
                && isSpellOnStack(gameData, targetId)) {
            TargetFilter stackTargetFilter = effectiveTargetFilter instanceof StackEntryPredicateTargetFilter
                    ? effectiveTargetFilter
                    : null;
            return checkSpellTargetOnStack(gameData, targetId, stackTargetFilter,
                    controllerId, null, xValue, kicked).map(GameText::plain);
        }

        Card handTarget = gameData.playerHands.getOrDefault(controllerId, List.of()).stream()
                .filter(candidate -> candidate.getId().equals(targetId))
                .findFirst().orElse(null);
        if (effectiveTargetFilter instanceof HandCardPredicateTargetFilter handFilter) {
            if (handTarget == null) {
                return Optional.of(GameText.plain(handFilter.errorMessage()));
            }
            if (!predicateEvaluationService.matchesCardPredicate(
                    handTarget, handFilter.predicate(), card.getId(), gameData, controllerId)) {
                return Optional.of(GameText.plain(handFilter.errorMessage()));
            }
            Set<TargetType> allowedTargets = EffectResolution.computeAllowedTargets(
                    spellEffects, card.getOwnEntryEffects(),
                    card.isAuraThatRequiresAttachment(), card.isEnchantPlayer());
            if (needsTarget && !allowedTargets.contains(TargetType.HAND)) {
                return Optional.of(GameText.plain("This spell cannot target cards in hand"));
            }
            Optional<GameText> effectReason = targetValidationService.checkEffectTargets(spellEffects,
                    new TargetValidationContext(gameData, targetId, Zone.HAND, card, xValue, controllerId, null));
            return effectReason;
        }
        if (handTarget != null) {
            return Optional.of(GameText.plain("This spell cannot target cards in hand"));
        }

        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null && !gameData.playerIds.contains(targetId)) {
            return Optional.of(GameText.plain("Invalid target"));
        }

        if (target != null && effectiveTargetFilter instanceof PlayerPredicateTargetFilter playerFilter) {
            return Optional.of(GameText.plain(card.getCastTimeTargetFilter() != null
                    ? playerFilter.errorMessage()
                    : "This spell can only target players"));
        }
        if (target == null && gameData.playerIds.contains(targetId)
                && effectiveTargetFilter != null
                && !targetFilterAllowsPlayer(effectiveTargetFilter)) {
            return Optional.of(GameText.plain("This spell cannot target players"));
        }
        if (needsTarget) {
            // Skip target-type validation for modal spells: their modes have already been
            // unwrapped by SpellCastingService and the mode-specific effects/filters handle
            // validation downstream.  computeAllowedTargets(card) uses the raw (unresolved)
            // ChooseOneEffect which doesn't expose inner target types.
            boolean isModal = spellEffects.stream()
                    .anyMatch(ChooseOneEffect::isCastersModal);
            if (!isModal) {
                Set<TargetType> allowedTargets = EffectResolution.computeAllowedTargets(
                        spellEffects, card.getOwnEntryEffects(),
                        card.isAuraThatRequiresAttachment(), card.isEnchantPlayer());

                if (target != null && !allowedTargets.contains(TargetType.PERMANENT)
                        && !targetFilterAllowsPermanent(effectiveTargetFilter)) {
                    return Optional.of(GameText.plain("This spell can only target players"));
                }
                if (target == null && gameData.playerIds.contains(targetId)
                        && !allowedTargets.contains(TargetType.PLAYER)
                        && !targetFilterAllowsPlayer(effectiveTargetFilter)) {
                    return Optional.of(GameText.plain("This spell cannot target players"));
                }
            }
        }

        boolean declaresPermanentTarget = needsTarget
                || effectiveTargetFilter != null
                || !card.getTargetGroups().isEmpty();
        if (target != null && declaresPermanentTarget) {
            Optional<GameText> structuralReason = checkSpellPermanentTargetableReason(
                    gameData, target, card, controllerId, spellEffects, effectiveTargetFilter);
            if (structuralReason.isPresent()) return structuralReason;
        }

        if (target == null && needsTarget && gameData.playerIds.contains(targetId)) {
            String peaceTalks = peaceTalksUntargetableReason(gameData);
            if (peaceTalks != null) return Optional.of(GameText.plain(peaceTalks));
            String playerReason = checkPlayerUntargetableReason(gameData, targetId, controllerId, card);
            if (playerReason != null) return Optional.of(GameText.plain(playerReason));
        }

        if (target == null
                && effectiveTargetFilter instanceof PlayerPredicateTargetFilter playerFilter
                && !matchesPlayerPredicate(gameData, controllerId, targetId, playerFilter.predicate())) {
            return Optional.of(GameText.plain(playerFilter.errorMessage()));
        }

        if (target == null
                && effectiveTargetFilter instanceof AnyTargetPredicateTargetFilter anyFilter
                && !matchesPlayerPredicate(gameData, controllerId, targetId, anyFilter.playerPredicate())) {
            return Optional.of(GameText.plain(anyFilter.errorMessage()));
        }

        if (effectiveTargetFilter != null && target != null) {
            Optional<String> filterReason = predicateEvaluationService.checkTargetFilter(effectiveTargetFilter,
                    target,
                    filterContext(gameData, card.getId(), controllerId).withXValue(xValue)
                            .withMadness(castForMadnessCost));
            if (filterReason.isPresent()) return filterReason.map(GameText::plain);
        }

        Optional<GameText> effectReason = targetValidationService.checkEffectTargets(spellEffects,
                new TargetValidationContext(gameData, targetId, targetZone, card, xValue, controllerId, null));
        if (effectReason.isPresent()) return effectReason;

        return Optional.empty();
    }

    static boolean targetFilterAllowsPlayer(TargetFilter targetFilter) {
        return targetFilter instanceof AnyTargetPredicateTargetFilter
                || targetFilter instanceof PlayerPredicateTargetFilter;
    }

    static boolean targetFilterAllowsPermanent(TargetFilter targetFilter) {
        return targetFilter instanceof AnyTargetPredicateTargetFilter
                || targetFilter instanceof ControlledPermanentPredicateTargetFilter
                || targetFilter instanceof OwnedPermanentPredicateTargetFilter
                || targetFilter instanceof PermanentPredicateTargetFilter;
    }

    private static boolean targetFilterAllowsHand(TargetFilter targetFilter) {
        return targetFilter instanceof HandCardPredicateTargetFilter;
    }

    public void validateFlagbearerTargetChoiceForSpellCast(GameData gameData, Card card,
                                                            List<CardEffect> spellEffects,
                                                            UUID targetId, List<UUID> targetIds,
                                                            UUID controllerId, int xValue,
                                                            boolean kicked) {
        if (!gameQueryService.hasFlagbearerTargetRequirementFromOpponent(gameData, controllerId)) {
            return;
        }
        if (containsFlagbearer(gameData, targetId, targetIds)) {
            return;
        }
        if (targetId == null && targetIds.isEmpty()) {
            return;
        }

        if (targetId != null && targetIds.isEmpty()) {
            TargetFilter targetFilter = targetFilterForKickedCast(card.getTargetFilter(kicked), kicked);
            if (hasLegalFlagbearerSpellTarget(gameData, card, spellEffects, controllerId, xValue, targetFilter)) {
                throw new IllegalStateException("Must target a Flagbearer if able");
            }
            return;
        }

        int firstGroupIndex = targetId == null || card.getTargetGroups().isEmpty() ? 0 : 1;
        if (targetId != null) {
            TargetFilter targetFilter = card.getTargetGroups().isEmpty()
                    ? card.getTargetFilter(kicked) : card.getTargetGroups().getFirst().getFilter(kicked);
            if (hasLegalFlagbearerSpellTarget(gameData, card, spellEffects, controllerId, xValue,
                    targetFilterForKickedCast(targetFilter, kicked))) {
                throw new IllegalStateException("Must target a Flagbearer if able");
            }
        }
        validateFlagbearerTargetChoiceForMultiSpell(gameData, card, spellEffects, targetIds,
                controllerId, xValue, kicked, firstGroupIndex);
    }

    /**
     * Applies the Flagbearer requirement to a spell whose targets are chosen as divided amounts
     * (keys of {@code assignments}) rather than through the ordinary target lists.
     */
    public void validateFlagbearerTargetChoiceForDividedAssignments(GameData gameData, Card card,
                                                                     List<CardEffect> spellEffects,
                                                                     java.util.Collection<UUID> assignedTargetIds,
                                                                     UUID controllerId) {
        if (!gameQueryService.hasFlagbearerTargetRequirementFromOpponent(gameData, controllerId)
                || containsFlagbearer(gameData, null, List.copyOf(assignedTargetIds))) {
            return;
        }
        if (hasLegalFlagbearerSpellTarget(gameData, card, spellEffects, controllerId, 0, null)) {
            throw new IllegalStateException("Must target a Flagbearer if able");
        }
    }

    private boolean containsFlagbearer(GameData gameData, UUID targetId, List<UUID> targetIds) {
        return java.util.stream.Stream.concat(
                        targetId == null ? java.util.stream.Stream.empty() : java.util.stream.Stream.of(targetId),
                        targetIds.stream())
                .anyMatch(id -> {
                    Permanent permanent = gameQueryService.findPermanentById(gameData, id);
                    return permanent != null
                            ? gameQueryService.isFlagbearer(gameData, permanent)
                            : gameQueryService.isFlagbearer(gameData, id);
                });
    }

    private boolean hasLegalFlagbearerSpellTarget(GameData gameData, Card card,
                                                   List<CardEffect> spellEffects, UUID controllerId,
                                                   int xValue, TargetFilter targetFilter) {
        boolean legalPermanentTarget = gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(permanent -> gameQueryService.isFlagbearer(gameData, permanent))
                .anyMatch(permanent -> isLegalFlagbearerSpellTarget(
                        gameData, card, spellEffects, permanent, controllerId, xValue, targetFilter));
        if (legalPermanentTarget) {
            return true;
        }
        return gameData.playerIds.stream()
                .filter(playerId -> gameQueryService.isFlagbearer(gameData, playerId))
                .anyMatch(playerId -> isLegalFlagbearerPlayerSpellTarget(
                        gameData, card, spellEffects, playerId, controllerId, xValue, targetFilter));
    }

    private boolean isLegalFlagbearerPlayerSpellTarget(GameData gameData, Card card,
                                                        List<CardEffect> spellEffects, UUID candidate,
                                                        UUID controllerId, int xValue,
                                                        TargetFilter targetFilter) {
        if (!EffectResolution.computeAllowedTargets(
                spellEffects, card.getOwnEntryEffects(),
                card.isAuraThatRequiresAttachment(), card.isEnchantPlayer()).contains(TargetType.PLAYER)) {
            return false;
        }
        if (peaceTalksUntargetableReason(gameData) != null
                || checkPlayerUntargetableReason(gameData, candidate, controllerId, card) != null) {
            return false;
        }
        if (targetFilter instanceof PlayerPredicateTargetFilter playerFilter
                && !matchesPlayerPredicate(gameData, controllerId, candidate, playerFilter.predicate())) {
            return false;
        }
        if (targetFilter instanceof AnyTargetPredicateTargetFilter anyFilter
                && !matchesPlayerPredicate(gameData, controllerId, candidate, anyFilter.playerPredicate())) {
            return false;
        }
        if (targetFilter != null && !targetFilterAllowsPlayer(targetFilter)) {
            return false;
        }
        return targetValidationService.checkEffectTargets(spellEffects,
                new TargetValidationContext(gameData, candidate, Zone.BATTLEFIELD,
                        card, xValue, controllerId, null)).isEmpty();
    }

    private boolean isLegalFlagbearerSpellTarget(GameData gameData, Card card,
                                                  List<CardEffect> spellEffects, Permanent candidate,
                                                  UUID controllerId, int xValue, TargetFilter targetFilter) {
        if (!EffectResolution.computeAllowedTargets(
                spellEffects, card.getOwnEntryEffects(),
                card.isAuraThatRequiresAttachment(), card.isEnchantPlayer()).contains(TargetType.PERMANENT)) {
            return false;
        }
        if (checkSpellPermanentTargetableReason(
                gameData, candidate, card, controllerId, spellEffects, targetFilter).isPresent()) {
            return false;
        }
        if (targetFilter != null && (targetFilter instanceof PlayerPredicateTargetFilter
                || targetFilter instanceof GraveyardCardPredicateTargetFilter
                || targetFilter instanceof StackEntryPredicateTargetFilter)) {
            return false;
        }
        if (targetFilter != null
                && predicateEvaluationService.checkTargetFilter(
                        targetFilter, candidate,
                        filterContext(gameData, card.getId(), controllerId).withXValue(xValue)).isPresent()) {
            return false;
        }
        if (targetFilter == null) {
            PermanentPredicate declaredRestriction = EffectResolution
                    .declaredPermanentRestriction(spellEffects).orElse(null);
            if (declaredRestriction != null
                    && !predicateEvaluationService.matchesPermanentPredicate(
                            candidate, declaredRestriction, filterContext(gameData, card.getId(), controllerId))) {
                return false;
            }
        }
        return targetValidationService.checkEffectTargets(spellEffects,
                new TargetValidationContext(gameData, candidate.getId(), Zone.BATTLEFIELD,
                        card, xValue, controllerId, null)).isEmpty();
    }

    private void validateFlagbearerTargetChoiceForMultiSpell(GameData gameData, Card card,
                                                              List<CardEffect> spellEffects,
                                                              List<UUID> targetIds, UUID controllerId,
                                                              int xValue, boolean kicked,
                                                              int firstGroupIndex) {
        if (!gameQueryService.hasFlagbearerTargetRequirementFromOpponent(gameData, controllerId)
                || targetIds.stream().map(id -> gameQueryService.findPermanentById(gameData, id))
                .anyMatch(permanent -> permanent != null && gameQueryService.isFlagbearer(gameData, permanent))) {
            return;
        }
        List<TargetFilter> selectedPositionFilters = card.getTargetGroups().stream()
                .filter(group -> group.getIndex() >= firstGroupIndex)
                .flatMap(group -> java.util.stream.IntStream.range(0, group.getMaxTargets())
                        .mapToObj(ignored -> group.getFilter(kicked)))
                .limit(targetIds.size())
                .toList();
        boolean legalFlagbearer = gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(permanent -> gameQueryService.isFlagbearer(gameData, permanent))
                .anyMatch(permanent -> selectedPositionFilters.stream().anyMatch(positionFilter ->
                        isLegalFlagbearerSpellTarget(gameData, card, spellEffects, permanent,
                                controllerId, xValue,
                                positionFilter != null
                                        ? targetFilterForKickedCast(positionFilter, kicked)
                                        : targetFilterForKickedCast(card.getTargetFilter(kicked), kicked))));
        if (!legalFlagbearer) {
            legalFlagbearer = gameData.playerIds.stream()
                    .filter(playerId -> gameQueryService.isFlagbearer(gameData, playerId))
                    .anyMatch(playerId -> selectedPositionFilters.stream().anyMatch(positionFilter ->
                            isLegalFlagbearerPlayerSpellTarget(gameData, card, spellEffects, playerId,
                                    controllerId, xValue,
                                    positionFilter != null
                                            ? targetFilterForKickedCast(positionFilter, kicked)
                                            : targetFilterForKickedCast(card.getTargetFilter(kicked), kicked))));
        }
        if (legalFlagbearer) {
            throw new IllegalStateException("Must target a Flagbearer if able");
        }
    }

    private boolean violatesFlagbearerTargetChoiceForAbility(GameData gameData, UUID playerId,
                                                              ActivatedAbility ability,
                                                              List<CardEffect> abilityEffects,
                                                              UUID targetId, Card sourceCard, int xValue) {
        if (targetId == null || !gameQueryService.hasFlagbearerTargetRequirementFromOpponent(gameData, playerId)) {
            return false;
        }
        if (isFlagbearerTarget(gameData, targetId)) {
            return false;
        }
        boolean legalPermanentTarget = gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(permanent -> gameQueryService.isFlagbearer(gameData, permanent))
                .anyMatch(permanent -> isLegalFlagbearerAbilityTarget(
                        gameData, playerId, ability, abilityEffects, permanent, sourceCard, xValue,
                        ability.getTargetFilter()));
        if (legalPermanentTarget) {
            return true;
        }
        return gameData.playerIds.stream()
                .filter(candidate -> gameQueryService.isFlagbearer(gameData, candidate))
                .anyMatch(candidate -> isLegalFlagbearerPlayerAbilityTarget(
                        gameData, playerId, ability, abilityEffects, candidate, sourceCard, xValue,
                        ability.getTargetFilter()));
    }

    private boolean isFlagbearerTarget(GameData gameData, UUID targetId) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, targetId);
        return permanent != null
                ? gameQueryService.isFlagbearer(gameData, permanent)
                : gameQueryService.isFlagbearer(gameData, targetId);
    }

    private boolean isLegalFlagbearerPlayerAbilityTarget(GameData gameData, UUID playerId,
                                                          ActivatedAbility ability,
                                                          List<CardEffect> abilityEffects,
                                                          UUID candidate, Card sourceCard, int xValue,
                                                          TargetFilter targetFilter) {
        if (abilityEffects.stream().noneMatch(effect ->
                effect.targetSpec().admits(TargetPredicate.Kind.PLAYER))) {
            return false;
        }
        if (peaceTalksUntargetableReason(gameData) != null
                || checkPlayerUntargetableReason(gameData, candidate, playerId) != null) {
            return false;
        }
        if (targetFilter instanceof PlayerPredicateTargetFilter playerFilter
                && !matchesPlayerPredicate(gameData, playerId, candidate, playerFilter.predicate(),
                findSourcePermanentIdByCardId(gameData, sourceCard.getId()), null, ability.getGainLink())) {
            return false;
        }
        if (targetFilter instanceof AnyTargetPredicateTargetFilter anyFilter
                && !matchesPlayerPredicate(gameData, playerId, candidate, anyFilter.playerPredicate(),
                findSourcePermanentIdByCardId(gameData, sourceCard.getId()), null, ability.getGainLink())) {
            return false;
        }
        if (targetFilter != null && !targetFilterAllowsPlayer(targetFilter)) {
            return false;
        }
        return targetValidationService.checkEffectTargets(abilityEffects,
                new TargetValidationContext(gameData, candidate, Zone.BATTLEFIELD,
                        sourceCard, xValue, playerId, null, false,
                        findSourcePermanentIdByCardId(gameData, sourceCard.getId()), null)
                        .withGainLink(ability.getGainLink())).isEmpty();
    }

    private boolean isLegalFlagbearerAbilityTarget(GameData gameData, UUID playerId,
                                                    ActivatedAbility ability,
                                                    List<CardEffect> abilityEffects,
                                                    Permanent candidate, Card sourceCard, int xValue,
                                                    TargetFilter targetFilter) {
        if (abilityEffects.stream().noneMatch(effect ->
                effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT))) {
            return false;
        }
        if (peaceTalksUntargetableReason(gameData) != null || untargetableReason(gameData, candidate, playerId) != null) {
            return false;
        }
        UUID candidateController = gameQueryService.findPermanentController(gameData, candidate.getId());
        if (gameQueryService.cantBeTargetOfOpponentAbilities(gameData, candidate)
                && candidateController != null && !candidateController.equals(playerId)) {
            return false;
        }
        if (gameQueryService.cantBeTargetedByAbilityFromCardType(
                gameData, candidate, sourceCard, null, playerId)) {
            return false;
        }
        if (hexproofFromColorReason(gameData, candidate, sourceCard, playerId) != null
                || gameQueryService.cantBeTargetedByNonColorSources(gameData, candidate, sourceCard)
                || gameQueryService.cantBeTargetedByWallOnlySources(gameData, candidate)
                && sourceCanTargetOnlyWalls(sourceCard, abilityEffects, ability.getTargetFilter())) {
            return false;
        }
        if (targetFilter instanceof PlayerPredicateTargetFilter
                || targetFilter instanceof GraveyardCardPredicateTargetFilter
                || targetFilter instanceof StackEntryPredicateTargetFilter) {
            return false;
        }
        if (targetFilter != null
                && predicateEvaluationService.checkTargetFilter(
                        targetFilter, candidate,
                        abilityFilterContext(gameData, ability, sourceCard.getId(), playerId).withXValue(xValue))
                .isPresent()) {
            return false;
        }
        if (targetFilter == null) {
            PermanentPredicate declaredRestriction = EffectResolution
                    .declaredPermanentRestriction(abilityEffects).orElse(null);
            if (declaredRestriction != null
                    && !predicateEvaluationService.matchesPermanentPredicate(
                            candidate, declaredRestriction,
                            abilityFilterContext(gameData, ability, sourceCard.getId(), playerId))) {
                return false;
            }
        }
        return targetValidationService.checkEffectTargets(abilityEffects,
                new TargetValidationContext(gameData, candidate.getId(), Zone.BATTLEFIELD,
                        sourceCard, xValue, playerId, null, false,
                        findSourcePermanentIdByCardId(gameData, sourceCard.getId()), null)
                        .withGainLink(ability.getGainLink())).isEmpty();
    }

    private void validateFlagbearerTargetChoiceForMultiAbility(GameData gameData, UUID playerId,
                                                               ActivatedAbility ability,
                                                               List<CardEffect> abilityEffects,
                                                               List<UUID> targetIds, Card sourceCard,
                                                               int xValue) {
        if (!gameQueryService.hasFlagbearerTargetRequirementFromOpponent(gameData, playerId)
                || targetIds.stream().anyMatch(id -> isFlagbearerTarget(gameData, id))) {
            return;
        }
        int positionCount = targetIds.size();
        boolean legalFlagbearer = gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(permanent -> gameQueryService.isFlagbearer(gameData, permanent))
                .anyMatch(permanent -> java.util.stream.IntStream.range(0, positionCount)
                        .mapToObj(index -> index < ability.getMultiTargetFilters().size()
                                ? ability.getMultiTargetFilters().get(index) : ability.getTargetFilter())
                        .anyMatch(positionFilter -> isLegalFlagbearerAbilityTarget(
                                gameData, playerId, ability, abilityEffects, permanent, sourceCard, xValue,
                                positionFilter)));
        if (!legalFlagbearer) {
            legalFlagbearer = gameData.playerIds.stream()
                    .filter(candidate -> gameQueryService.isFlagbearer(gameData, candidate))
                    .anyMatch(candidate -> java.util.stream.IntStream.range(0, positionCount)
                            .mapToObj(index -> index < ability.getMultiTargetFilters().size()
                                    ? ability.getMultiTargetFilters().get(index) : ability.getTargetFilter())
                            .anyMatch(positionFilter -> isLegalFlagbearerPlayerAbilityTarget(
                                    gameData, playerId, ability, abilityEffects, candidate, sourceCard,
                                    xValue, positionFilter)));
        }
        if (legalFlagbearer) {
            throw new IllegalStateException("Must target a Flagbearer if able");
        }
    }

    public List<UUID> computeValidOpponentChosenTargetPlayers(GameData gameData, Card card,
                                                               UUID controllerId, int xValue, boolean kicked) {
        if (gameQueryService.isPeaceTalksActive(gameData)) {
            return List.of();
        }
        List<UUID> validPlayers = new ArrayList<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (controllerId.equals(playerId)) {
                continue;
            }
            if (!computeValidOpponentChosenTargetPermanents(gameData, card, controllerId, playerId,
                    xValue, kicked).isEmpty()) {
                validPlayers.add(playerId);
            }
        }
        return validPlayers;
    }

    public List<UUID> computeValidOpponentChosenTargetPermanents(GameData gameData, Card card,
                                                                  UUID controllerId,
                                                                  UUID chosenOpponentId, int xValue,
                                                                  boolean kicked) {
        if (chosenOpponentId == null || controllerId.equals(chosenOpponentId)
                || !gameData.playerIds.contains(chosenOpponentId)
                || gameQueryService.isPeaceTalksActive(gameData)) {
            return List.of();
        }
        List<UUID> validTargets = new ArrayList<>();
        for (Permanent permanent : gameData.playerBattlefields.getOrDefault(chosenOpponentId, List.of())) {
            if (gameQueryService.isCreature(gameData, permanent)
                    && checkSpellTargeting(gameData, card, permanent.getId(), null, controllerId,
                    EffectResolution.needsTarget(card), xValue, kicked, false).isEmpty()) {
                validTargets.add(permanent.getId());
            }
        }
        return validTargets;
    }

    /**
     * Returns the opponents who may choose the target for one marked spell target group. The chosen
     * opponent picks from every battlefield, so any opponent qualifies while the group has a legal
     * permanent anywhere.
     */
    public List<UUID> computeValidOpponentChosenTargetGroupPlayers(GameData gameData, Card card,
                                                                    UUID controllerId, int groupIndex,
                                                                    int xValue, boolean kicked) {
        if (gameQueryService.isPeaceTalksActive(gameData)) {
            return List.of();
        }
        List<UUID> opponentIds = gameData.orderedPlayerIds.stream()
                .filter(playerId -> !controllerId.equals(playerId))
                .toList();
        if (opponentIds.isEmpty() || computeValidOpponentChosenTargetGroupPermanents(
                gameData, card, controllerId, opponentIds.getFirst(), groupIndex, xValue, kicked).isEmpty()) {
            return List.of();
        }
        return opponentIds;
    }

    /**
     * Returns the permanents the chosen opponent may target for one marked spell target group. The
     * opponent chooses from every battlefield, its own and other players' alike; the group's filter
     * decides which of them are legal.
     */
    public List<UUID> computeValidOpponentChosenTargetGroupPermanents(GameData gameData, Card card,
                                                                        UUID controllerId,
                                                                        UUID chosenOpponentId, int groupIndex,
                                                                        int xValue, boolean kicked) {
        if (chosenOpponentId == null || controllerId.equals(chosenOpponentId)
                || !gameData.playerIds.contains(chosenOpponentId)
                || gameQueryService.isPeaceTalksActive(gameData)) {
            return List.of();
        }
        List<UUID> validTargets = new ArrayList<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            for (Permanent permanent : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
                try {
                    validateSpellTargetGroup(gameData, card, groupIndex, List.of(permanent.getId()),
                            controllerId, xValue, kicked);
                    validTargets.add(permanent.getId());
                } catch (IllegalArgumentException | IllegalStateException ignored) {
                    // The permanent simply does not satisfy this target group's filter.
                }
            }
        }
        return validTargets;
    }

    /**
     * Validates a battlefield target against an explicit target filter, such as the filter a modal
     * option declares for its own target. Non-permanent targets are left to the effect validation.
     */
    public void validatePermanentTargetFilter(GameData gameData, TargetFilter filter, Card sourceCard,
                                              UUID targetId, UUID controllerId) {
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (filter == null || target == null) {
            return;
        }
        predicateEvaluationService.validateTargetFilter(filter, target,
                filterContext(gameData, sourceCard.getId(), controllerId));
    }

    public void validateEffectTargetInZone(GameData gameData, Card card, UUID targetId, Zone targetZone) {
        targetValidationService.validateEffectTargets(card.getCastingCostsAndSpellEffects(),
                new TargetValidationContext(gameData, targetId, targetZone, card));
    }

    public void validateEffectTargetInZone(GameData gameData, Card card, UUID targetId, Zone targetZone,
                                           UUID sourceControllerId) {
        targetValidationService.validateEffectTargets(card.getCastingCostsAndSpellEffects(),
                new TargetValidationContext(gameData, targetId, targetZone, card, 0, sourceControllerId, null));
    }

    public void validateEffectTargetInZone(GameData gameData, Card card, UUID targetId, Zone targetZone, int xValue) {
        targetValidationService.validateEffectTargets(card.getCastingCostsAndSpellEffects(),
                new TargetValidationContext(gameData, targetId, targetZone, card, xValue));
    }

    public void validateEffectTargetInZone(GameData gameData, Card card, UUID targetId, Zone targetZone,
                                           int xValue, UUID sourceControllerId) {
        targetValidationService.validateEffectTargets(card.getCastingCostsAndSpellEffects(),
                new TargetValidationContext(gameData, targetId, targetZone, card, xValue,
                        sourceControllerId, null));
    }

    /**
     * Validates a graveyard/exile target against an explicit effect list rather than the card's raw
     * SPELL slot. Used by modal spells, whose raw SPELL slot holds only the {@code ChooseOneEffect};
     * the chosen mode's unwrapped effects (and their target filters) must be validated instead.
     */
    public void validateEffectTargetInZone(GameData gameData, Card card, List<CardEffect> effects,
                                           UUID targetId, Zone targetZone) {
        targetValidationService.validateEffectTargets(effects,
                new TargetValidationContext(gameData, targetId, targetZone, card));
    }

    public void validateEffectTargetInZone(GameData gameData, Card card, List<CardEffect> effects,
                                           UUID targetId, Zone targetZone, int xValue) {
        targetValidationService.validateEffectTargets(effects,
                new TargetValidationContext(gameData, targetId, targetZone, card, xValue));
    }

    public void validateEffectTargetInZone(GameData gameData, Card card, List<CardEffect> effects,
                                           UUID targetId, Zone targetZone, int xValue,
                                           UUID sourceControllerId) {
        targetValidationService.validateEffectTargets(effects,
                new TargetValidationContext(gameData, targetId, targetZone, card, xValue,
                        sourceControllerId, null));
    }

    /**
     * Validates only the graveyard-targeting effects of a spell, ignoring permanent-targeting effects.
     * Used for spells with mixed graveyard + permanent targets (e.g. Yawgmoth's Vile Offering)
     * where each target type is validated separately.
     */
    public void validateGraveyardEffectTargetOnly(GameData gameData, Card card, UUID targetId) {
        validateGraveyardEffectTargetOnly(gameData, card, card.getCastingCostsAndSpellEffects(), targetId, 0);
    }

    /**
     * Mixed graveyard + permanent validation against an explicit effect list (modal unwrap) and
     * the announced X (Profane Command's MV ≤ X reanimate mode).
     */
    public void validateGraveyardEffectTargetOnly(GameData gameData, Card card, List<CardEffect> effects,
                                                  UUID targetId, int xValue) {
        validateGraveyardEffectTargetOnly(gameData, card, effects, targetId, xValue, null);
    }

    public void validateGraveyardEffectTargetOnly(GameData gameData, Card card, List<CardEffect> effects,
                                                  UUID targetId, int xValue, UUID sourceControllerId) {
        List<CardEffect> graveyardEffects = effects.stream()
                .filter(e -> e.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD))
                // Unwrap conditional reanimation (e.g. Torrent of Souls' "if {B} was spent") so the
                // inner effect's card-type filter is enforced when the graveyard target is chosen.
                .map(e -> e instanceof ConditionalEffect conditional ? conditional.wrapped() : e)
                .toList();
        targetValidationService.validateEffectTargets(graveyardEffects,
                new TargetValidationContext(gameData, targetId, Zone.GRAVEYARD, card, xValue,
                        sourceControllerId, null));
    }

    public void validateMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds, UUID controllerId) {
        validateMultiSpellTargets(gameData, card, targetIds, controllerId, 0, false);
    }

    public void validateMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds, UUID controllerId, int xValue) {
        validateMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, false);
    }

    public void validateMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                          UUID controllerId, int xValue, boolean kicked) {
        validateMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked, 0,
                card.getCastingCostsAndSpellEffects());
    }

    public void validateMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                          UUID controllerId, int xValue, boolean kicked,
                                          List<CardEffect> selectedEffects) {
        validateMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked, 0,
                selectedEffects, null, false);
    }

    public void validateMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                          UUID controllerId, int xValue, boolean kicked,
                                          boolean giftPromised, List<CardEffect> selectedEffects) {
        validateMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked, 0,
                selectedEffects, null, giftPromised);
    }

    /**
     * Validates multi-target spell targets when some groups have a separately recorded target
     * count, such as a divided-damage assignment map followed by ordinary target IDs.
     */
    public void validateMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                          UUID controllerId, int xValue, boolean kicked,
                                          List<CardEffect> selectedEffects,
                                          List<Integer> targetGroupSizes) {
        validateMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked, 0,
                selectedEffects, targetGroupSizes, false);
    }

    public void validateMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                          UUID controllerId, int xValue, boolean kicked,
                                          boolean giftPromised, List<CardEffect> selectedEffects,
                                          List<Integer> targetGroupSizes) {
        validateMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked, 0,
                selectedEffects, targetGroupSizes, giftPromised);
    }

    /**
     * Validates the targets chosen for one spell target group when the number of targets in an
     * earlier group is supplied separately, such as a divided-damage assignment map.
     */
    public void validateSpellTargetGroup(GameData gameData, Card card, int groupIndex,
                                         List<UUID> targetIds, UUID controllerId,
                                         int xValue, boolean kicked) {
        if (chosenBeforePayment(gameData, targetIds)) {
            return;
        }
        TargetGroup group = card.getTargetGroups().stream()
                .filter(candidate -> candidate.getIndex() == groupIndex)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown spell target group"));
        int minTargets = kicked ? group.getKickedMinTargets() : group.getMinTargets();
        minTargets = xScaledMinTargets(group, minTargets, xValue);
        int maxTargets = effectiveGroupMaxTargets(gameData, card, controllerId, null, group, xValue, kicked);
        validateMultiTargetCount(targetIds, minTargets, maxTargets);

        int positionOffset = card.getTargetGroups().stream()
                .filter(candidate -> candidate.getIndex() < groupIndex)
                .mapToInt(candidate -> effectiveGroupMaxTargets(
                        gameData, card, controllerId, null, candidate, xValue, kicked))
                .sum();
        PermanentPredicate declaredRestriction = EffectResolution
                .declaredPermanentRestriction(card.getCastingCostsAndSpellEffects()).orElse(null);
        // Read-only per-target layered queries: one query scope for the group.
        gameQueryService.withQueryScope(gameData, () -> {
            for (int i = 0; i < targetIds.size(); i++) {
                validateMultiSpellTargetPosition(gameData, card, targetIds.get(i), controllerId,
                        positionOffset + i, groupIndex, group.getFilter(kicked), declaredRestriction, kicked);
            }
            return null;
        });
    }

    /** How many targets one target group of a spell being cast takes: between {@code min} and {@code max}. */
    public record TargetGroupBounds(int groupIndex, int min, int max) {
    }

    /**
     * The number of targets each of {@code card}'s target groups takes as it is cast with {@code xValue} and
     * {@code kicked} (CR 601.2c), in group order: a group bound to X takes at most X, a kicker's group its kicked
     * count, a gift group its count without the gift.
     */
    public List<TargetGroupBounds> spellTargetGroupBounds(GameData gameData, Card card, UUID controllerId,
                                                          int xValue, boolean kicked) {
        return card.getTargetGroups().stream()
                .map(group -> {
                    int min = xScaledMinTargets(group, kicked ? group.getKickedMinTargets() : group.getMinTargets(),
                            xValue);
                    int max = effectiveGroupMaxTargets(gameData, card, controllerId, null, group, xValue, kicked);
                    return new TargetGroupBounds(group.getIndex(), Math.min(min, max), max);
                })
                .toList();
    }

    /**
     * Whether {@code targetIds}, the first targets chosen for {@code card} as it is cast, can stand as they are: each
     * legal at its position, laid out over the groups by {@code targetGroupSizes} (indexed by group; the last group
     * still being chosen, the groups after it empty), different where they must be (CR 601.2c, 115.3), and meeting
     * the pairwise constraints between them. Counts aren't judged: more targets may follow.
     */
    public boolean allowsTargetsChosenSoFar(GameData gameData, Card card, List<UUID> targetIds,
                                            List<Integer> targetGroupSizes, UUID controllerId, int xValue,
                                            boolean kicked, List<CardEffect> selectedEffects) {
        List<TargetGroup> targetGroups = spellTargetGroups(card, 0, selectedEffects, false);
        List<Integer> sizes = new ArrayList<>(targetGroupSizes);
        while (sizes.size() < card.getTargetGroups().size()) {
            sizes.add(0);
        }
        return passes(gameData, () -> {
            SpellTargetLayout layout = spellTargetLayout(card, targetGroups, targetIds.size(), controllerId, xValue,
                    kicked, 0, selectedEffects, sizes, false);
            if (layout.perPositionGroups().size() != targetIds.size()) {
                throw new IllegalStateException("Target group sizes do not match the target list");
            }
            for (int i = 0; i < targetIds.size(); i++) {
                validateSpellTargetLayoutPosition(gameData, card, layout, i, targetIds.get(i));
            }
            validateMultiTargetCount(targetIds, 0, Integer.MAX_VALUE, targetGroups, card.isAllowSharedTargets(),
                    false, sizes);
            if (constraintPairs(card.getMultiTargetConstraint()) != ConstraintPairs.NONE) {
                validateMultiTargetConstraint(gameData, card.getMultiTargetConstraint(), targetIds);
            }
        });
    }

    /** Validates the permanent target groups that follow a separately stored primary target. */
    public void validateMixedSpellAndPermanentTargets(GameData gameData, Card card, List<UUID> targetIds,
                                                       UUID controllerId, int xValue) {
        validateMixedSpellAndPermanentTargets(
                gameData, card, targetIds, controllerId, xValue, card.getCastingCostsAndSpellEffects());
    }

    public void validateMixedSpellAndPermanentTargets(GameData gameData, Card card, List<UUID> targetIds,
                                                       UUID controllerId, int xValue,
                                                       List<CardEffect> selectedEffects) {
        validateMixedSpellAndPermanentTargets(
                gameData, card, targetIds, controllerId, xValue, false, selectedEffects);
    }

    public void validateMixedSpellAndPermanentTargets(GameData gameData, Card card, List<UUID> targetIds,
                                                       UUID controllerId, int xValue, boolean giftPromised,
                                                       List<CardEffect> selectedEffects) {
        int firstPermanentGroupIndex = selectedEffects.stream()
                .filter(effect -> card.getEffectTargetIndex(effect) == 0)
                .anyMatch(EffectResolution::targetsSpellOnStack) ? 1 : 0;
        validateMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, false,
                firstPermanentGroupIndex,
                selectedEffects, null, giftPromised, true);
    }

    public void validateSpellTargetGroupsAfterPrimary(GameData gameData, Card card,
                                                       List<UUID> targetIds, UUID controllerId,
                                                       int xValue, boolean kicked) {
        validateMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked, 1);
    }

    private void validateMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                           UUID controllerId, int xValue, boolean kicked, int firstGroupIndex) {
        validateMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked,
                firstGroupIndex, card.getCastingCostsAndSpellEffects());
    }

    private void validateMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                           UUID controllerId, int xValue, boolean kicked, int firstGroupIndex,
                                           List<CardEffect> selectedEffects) {
        validateMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked,
                firstGroupIndex, selectedEffects, null, false);
    }

    private void validateMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                           UUID controllerId, int xValue, boolean kicked, int firstGroupIndex,
                                           List<CardEffect> selectedEffects, boolean giftPromised) {
        validateMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked,
                firstGroupIndex, selectedEffects, null, giftPromised);
    }

    private void validateMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                           UUID controllerId, int xValue, boolean kicked, int firstGroupIndex,
                                           List<CardEffect> selectedEffects,
                                           List<Integer> targetGroupSizes, boolean giftPromised) {
        validateMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked,
                firstGroupIndex, selectedEffects, targetGroupSizes, giftPromised, false);
    }

    /**
     * Every target's legality checks (protection, hexproof, "can't be the target of") are layered queries, so the
     * validation, which changes nothing, shares one query scope instead of re-fingerprinting the board per query.
     */
    private void validateMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                           UUID controllerId, int xValue, boolean kicked, int firstGroupIndex,
                                           List<CardEffect> selectedEffects,
                                           List<Integer> targetGroupSizes, boolean giftPromised,
                                           boolean skipStackTargetGroups) {
        if (chosenBeforePayment(gameData, targetIds)) {
            return;
        }
        gameQueryService.withQueryScope(gameData, () -> {
            validateMultiSpellTargetsInScope(gameData, card, targetIds, controllerId, xValue, kicked,
                    firstGroupIndex, selectedEffects, targetGroupSizes, giftPromised, skipStackTargetGroups);
            return null;
        });
    }

    private void validateMultiSpellTargetsInScope(GameData gameData, Card card, List<UUID> targetIds,
                                                  UUID controllerId, int xValue, boolean kicked,
                                                  int firstGroupIndex, List<CardEffect> selectedEffects,
                                                  List<Integer> targetGroupSizes, boolean giftPromised,
                                                  boolean skipStackTargetGroups) {
        List<TargetGroup> targetGroups = spellTargetGroups(card, firstGroupIndex, selectedEffects,
                skipStackTargetGroups);
        validateSpellTargetGroupCounts(gameData, card, targetGroups, targetIds, controllerId, xValue, kicked,
                targetGroupSizes, giftPromised);
        SpellTargetLayout layout = spellTargetLayout(card, targetGroups, targetIds.size(), controllerId, xValue,
                kicked, firstGroupIndex, selectedEffects, targetGroupSizes, giftPromised);
        for (int i = 0; i < targetIds.size(); i++) {
            validateSpellTargetLayoutPosition(gameData, card, layout, i, targetIds.get(i));
        }
        validateSpellTargetLayoutConstraints(gameData, card, layout, targetIds, true);
    }

    /**
     * The legality of a spell's or ability's targets, each and together, split for choosing new targets for it (CR
     * 115.7d, 707.10c):
     * an unchanged target stays even if it has become illegal, so each changed position is judged on its own
     * ({@link #isLegalNewTarget}) and the list only by the constraints between positions
     * ({@link MultiSpellTargetLegality#allowsChanged}). Positions are {@link StackEntry#targetSlots}. A
     * {@link MultiTargetConstraint} that holds pair by pair is judged per pair, so a change is held only to the pairs it
     * takes part in; the rest is judged on the whole list. A target stored apart from the lists belongs to another
     * instance of the word "target", so no constraint ties it to the others (CR 115.3).
     */
    public MultiSpellTargetLegality newTargetLegality(GameData gameData, StackEntry entry) {
        List<StackEntry.TargetSlot> slots = entry.targetSlots();
        int listStart = !slots.isEmpty() && slots.getFirst().store() == StackEntry.TargetStore.PRIMARY ? 1 : 0;
        MultiTargetConstraint constraint = entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                ? entry.getMultiTargetConstraint() : multiTargetConstraintForResolution(entry);
        ConstraintPairs pairs = constraintPairs(constraint);
        return new MultiSpellTargetLegality(
                (position, targetId) -> isLegalNewTarget(gameData, entry, position, targetId),
                targetIds -> passes(gameData, () -> validateNewTargetsTogether(gameData, entry, slots, targetIds,
                        listStart, pairs == ConstraintPairs.NONE ? constraint : null)),
                (first, firstTarget, second, secondTarget) -> pairs == ConstraintPairs.NONE || first < listStart
                        || (pairs == ConstraintPairs.WITH_FIRST_TARGET && first != listStart)
                        || passes(gameData, () -> validateMultiTargetConstraint(
                                gameData, constraint, List.of(firstTarget, secondTarget))),
                distinctTargetScopes(gameData, entry, slots, constraint));
    }

    /**
     * The constraints on {@code targetIds}, the entry's targets with some changed, that are judged on the whole list:
     * the card's constraints between its target groups, {@code constraint} when it isn't pairwise, and those the
     * effects put on the graveyard cards they target.
     */
    private void validateNewTargetsTogether(GameData gameData, StackEntry entry, List<StackEntry.TargetSlot> slots,
                                            List<UUID> targetIds, int listStart, MultiTargetConstraint constraint) {
        List<UUID> flatTargetIds = new ArrayList<>();
        List<UUID> graveyardCardIds = new ArrayList<>();
        for (int i = 0; i < targetIds.size(); i++) {
            if (slots.get(i).store() == StackEntry.TargetStore.FLAT) {
                flatTargetIds.add(targetIds.get(i));
            }
            if (gameQueryService.findCardInGraveyardById(gameData, targetIds.get(i)) != null) {
                graveyardCardIds.add(targetIds.get(i));
            }
        }
        Card card = entry.getTargetingCard();
        int firstFlatGroup = entry.isPrimaryTargetStoredSeparately() ? 1 : 0;
        if (card != null && !flatTargetIds.isEmpty() && !entry.isTargetIdsFromAssignments()
                && targetsByCardGroups(entry)) {
            List<TargetGroup> groups = spellTargetGroups(card, firstFlatGroup, entry.getEffectsToResolve(), false)
                    .stream().filter(group -> entry.isTargetGroupActive(group.getIndex())).toList();
            SpellTargetLayout layout = spellTargetLayout(card, groups, flatTargetIds.size(), entry.getControllerId(),
                    entry.getXValue(), entry.isKicked(), firstFlatGroup, entry.getEffectsToResolve(),
                    entry.getTargetGroupSizes().size() < card.getTargetGroups().size()
                            ? null : entry.getTargetGroupSizes(), entry.isGiftPromised());
            if (layout.perPositionGroups().size() == flatTargetIds.size()) {
                validateSpellTargetLayoutConstraints(gameData, card, layout, flatTargetIds, false);
            }
        }
        if (constraint != MultiTargetConstraint.AT_MOST_ONE_PER_COLOR) {
            validateMultiTargetConstraint(gameData, constraint, targetIds.subList(listStart, targetIds.size()));
        }
        if (isAbility(entry)) {
            validateTargetCardGroupConstraints(gameData, entry.getEffectsToResolve(), targetIds);
        }
        validateNewGraveyardTargetsTogether(gameData, entry, targetIds, graveyardCardIds);
    }

    private static boolean isAbility(StackEntry entry) {
        return entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                || entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY;
    }

    /**
     * Whether the entry's targets are those of its card's target groups: a spell's are, and a triggered ability's when
     * the card binds one of its effects to a group. An activated ability declares its own targets.
     */
    private static boolean targetsByCardGroups(StackEntry entry) {
        if (!isAbility(entry)) {
            return true;
        }
        Card card = entry.getTargetingCard();
        return entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY && card != null
                && entry.getEffectsToResolve().stream().anyMatch(effect -> card.getEffectTargetIndex(effect) >= 0);
    }

    private void validateNewGraveyardTargetsTogether(GameData gameData, StackEntry entry, List<UUID> targetIds,
                                                     List<UUID> graveyardCardIds) {
        if (graveyardCardIds.isEmpty()) {
            return;
        }
        CardSubject.TargetGraveyardCards targets = EffectResolution.targetGraveyardCards(entry.getEffectsToResolve());
        if (targets != null && targets.maxTotalPower() != null
                && totalGraveyardCardPower(gameData, graveyardCardIds) > targets.maxTotalPower()) {
            throw new IllegalStateException("Target cards' total power cannot exceed " + targets.maxTotalPower());
        }
        boolean singleGraveyard = targets != null && targets.singleGraveyard();
        for (CardEffect effect : entry.getEffectsToResolve()) {
            if (effect instanceof ReturnTargetCardsFromGraveyardToBattlefieldEffect returnTargets) {
                singleGraveyard |= returnTargets.singleGraveyard();
                if (returnTargets.hasTotalManaValueCap() && graveyardCardIds.stream()
                        .map(id -> gameQueryService.findCardInGraveyardById(gameData, id))
                        .mapToInt(gameData::manaValueOf).sum() > returnTargets.maxTotalManaValue()) {
                    throw new IllegalStateException("The total mana value of the targets cannot exceed "
                            + returnTargets.maxTotalManaValue());
                }
            }
            // "Target player shuffles up to three target cards from their graveyard": the cards are that player's.
            if (effect instanceof TargetedGraveyardCardsEffect fromPlayer && fromPlayer.targetPlayer()
                    && graveyardCardIds.stream().anyMatch(id -> !targetIds.contains(
                    gameQueryService.findGraveyardOwnerById(gameData, id)))) {
                throw new IllegalStateException("Target cards must be in the target player's graveyard");
            }
        }
        if (singleGraveyard) {
            validateMultiTargetConstraint(gameData, MultiTargetConstraint.SINGLE_GRAVEYARD, graveyardCardIds);
        }
    }

    /**
     * Whether {@code candidateId} is a legal new target for the spell or ability {@code entry} at {@code position} of its
     * targets ({@link StackEntry#targetSlots}), apart from its other targets (CR 115.7, 707.10c). It is judged from the
     * stack entry, not the card: by the effects of the chosen modes, that target's own restriction, and the X, kicker,
     * gift and other choices the spell was cast with. A spell that has no target yet is judged as having one to choose.
     * A card that left its zone and came back is judged as the new object it is (CR 400.7).
     */
    public boolean isLegalNewTarget(GameData gameData, StackEntry entry, int position, UUID candidateId) {
        if (candidateId == null || entry.isIdentifiedBy(candidateId)) {
            return false;
        }
        if (isReturnedToItsZone(gameData, entry, candidateId)) {
            StackEntry judged = new StackEntry(entry);
            judged.forgetCardStays(candidateId);
            return isLegalNewTarget(gameData, judged, position, candidateId);
        }
        List<StackEntry.TargetSlot> slots = entry.targetSlots();
        StackEntry.TargetSlot slot = position < slots.size() ? slots.get(position)
                : new StackEntry.TargetSlot(StackEntry.TargetStore.PRIMARY, 0);
        return gameQueryService.withQueryScope(gameData, () -> {
            try {
                if (isAbility(entry) && (slots.size() <= 1 || dividedDamage(entry) != null)) {
                    return isLegalNewTargetOfAbility(gameData, entry, candidateId);
                }
                return switch (slot.store()) {
                    case PRIMARY -> isAbility(entry)
                            ? isLegalNewPrimaryTargetOfAbility(gameData, entry, candidateId)
                            : isLegalNewPrimaryTarget(gameData, entry, slots.size(), candidateId);
                    case FLAT -> isLegalNewFlatTarget(gameData, entry, slot.index(), candidateId);
                    case CARD -> isLegalNewCardTarget(gameData, entry, slot.index(), candidateId);
                };
            } catch (IllegalStateException illegal) {
                return false;
            }
        });
    }

    /**
     * Whether {@code candidateId} is a legal new target for an ability with one target, or for any of the targets it
     * divides damage among, as if the ability were activated with it.
     */
    private boolean isLegalNewTargetOfAbility(GameData gameData, StackEntry entry, UUID candidateId) {
        DealDividedDamageEffect divided = dividedDamage(entry);
        List<CardEffect> effects = divided == null ? List.copyOf(entry.getEffectsToResolve())
                : List.of(new DealDividedDamageEffect(divided.totalDamage(), divided.orderedAmounts(), divided.mode(),
                        divided.targetRestriction(), divided.maxTargets(), divided.canTargetPlayers(),
                        divided.damagedCreaturesCantBlock(), false, divided.tapDamagedCreatures(),
                        divided.damagedPlayersCantCastNoncreatureSpells(), divided.canTargetPlaneswalkers()));
        TargetFilter filter = entry.getTargetFilter() == null && entry.getTargetFilters().size() == 1
                ? entry.getTargetFilters().getFirst() : entry.getTargetFilter();
        validateActivatedAbilityTargeting(gameData, entry.getControllerId(),
                new ActivatedAbility(false, null, effects, "new target", filter), effects, candidateId,
                entry.getTargetZone(), entry.getCard(), entry.getXValue());
        return true;
    }

    private static DealDividedDamageEffect dividedDamage(StackEntry entry) {
        if (entry.getDamageAssignments().isEmpty()) {
            return null;
        }
        return entry.getEffectsToResolve().stream()
                .filter(DealDividedDamageEffect.class::isInstance).map(DealDividedDamageEffect.class::cast)
                .findFirst().orElse(null);
    }

    /**
     * Whether {@code candidateId} is legal for the target an ability stores apart from its other targets. Beside target
     * cards in graveyards that target is the permanent or player, though the entry's target zone names the graveyard.
     */
    private boolean isLegalNewPrimaryTargetOfAbility(GameData gameData, StackEntry entry, UUID candidateId) {
        Zone zone = entry.getTargetZone();
        boolean onBattlefield = zone == null || zone == Zone.BATTLEFIELD || zone == Zone.GRAVEYARD
                && !entry.getTargetCardIds().isEmpty() && !entry.getTargetCardIds().contains(entry.getTargetId());
        if (!onBattlefield) {
            return isLegalNewPrimaryTarget(gameData, entry, entry.targetSlots().size(), candidateId);
        }
        TargetFilter filter = primaryTargetFilter(gameData, entry);
        return isBattlefieldTargetLegalOnResolution(gameData, entry, candidateId, filter)
                && battlefieldTargetFits(gameData, entry, candidateId, filter,
                        filter == null ? entry.getEffectsToResolve() : List.of());
    }

    private boolean isLegalNewPrimaryTarget(GameData gameData, StackEntry entry, int targetCount, UUID candidateId) {
        List<CardEffect> effects = primaryTargetEffects(gameData, entry, targetCount);
        TargetFilter filter = primaryTargetFilter(gameData, entry);
        if (targetsStack(gameData, entry, effects)) {
            return checkSpellTargetOnStack(gameData, candidateId,
                    targetFilterForCast(stackTargetFilter(entry, filter), entry.isKicked(), entry.isGiftPromised(),
                            entry.isTeamworkCostPaid()),
                    entry.getControllerId(), entry.getSourcePermanentSnapshot(), entry.getXValue(), false,
                    entry.getGainLink()).isEmpty();
        }
        if (entry.getTargetZone() == Zone.GRAVEYARD) {
            return isTargetableGraveyardCard(gameData, entry, candidateId, effects)
                    && (effects.stream().anyMatch(effect ->
                            effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD))
                    ? isPrimaryTargetLegalOnResolution(gameData, entry, candidateId)
                    : isTargetCardLegal(gameData, entry, candidateId, -1, effects));
        }
        if (entry.getTargetZone() == Zone.EXILE || entry.getTargetZone() == Zone.HAND) {
            return isPrimaryTargetLegalOnResolution(gameData, entry, candidateId);
        }
        if (violatesOpponentChosenTargetControl(gameData, entry, candidateId)) {
            return false;
        }
        Card card = entry.getTargetingCard();
        if (filter == null && card.isAura()) {
            filter = card.getTargetFilter(entry.isKicked());
        }
        return checkSpellTargeting(gameData, card, effects, candidateId, entry.getTargetZone(),
                entry.getControllerId(), true, entry.getXValue(), entry.isKicked(), entry.isMadness(),
                targetFilterForCast(filter, entry.isKicked(), entry.isGiftPromised(), entry.isTeamworkCostPaid()))
                .isEmpty();
    }

    /** Whether the entry's first target is, or is to be, a spell or ability on the stack. */
    private boolean targetsStack(GameData gameData, StackEntry entry, List<CardEffect> effects) {
        return entry.getTargetZone() == Zone.STACK
                || entry.getTargetZone() == null && EffectResolution.needsSpellTarget(effects)
                && (entry.getTargetId() == null || findAnyEntryOnStack(gameData, entry.getTargetId()) != null);
    }

    /** The restriction on a target that is a spell: {@code filter}, else that of the group whose effects target one. */
    private TargetFilter stackTargetFilter(StackEntry entry, TargetFilter filter) {
        if (filter instanceof StackEntryPredicateTargetFilter) {
            return filter;
        }
        Card card = entry.getTargetingCard();
        return card.getTargetGroups().stream()
                .filter(group -> entry.getEffectsToResolve().stream()
                        .anyMatch(effect -> card.isEffectBoundToTargetGroup(effect, group.getIndex())))
                .map(group -> group.getFilter(entry.isKicked()))
                .filter(StackEntryPredicateTargetFilter.class::isInstance)
                .findFirst().orElse(null);
    }

    /**
     * The effects that name the target stored apart from the entry's {@code targetCount} targets: those of its own
     * group, or those that no other target's group or division holds. A permanent spell with no effect of its own is
     * judged by its card's (an Aura's enchant target).
     */
    private List<CardEffect> primaryTargetEffects(GameData gameData, StackEntry entry, int targetCount) {
        Card card = entry.getTargetingCard();
        List<CardEffect> effects = entry.getEffectsToResolve();
        if (targetCount > 1 && entry.isTargetIdsFromAssignments()) {
            effects = effects.stream().filter(effect -> !EffectResolution.distributesAmountsAmongTargets(effect)).toList();
        } else if (targetCount > 1 && !card.getTargetGroups().isEmpty()) {
            List<CardEffect> ownGroup = effects.stream()
                    .filter(effect -> card.isEffectBoundToTargetGroup(effect, 0)).toList();
            if (entry.isPrimaryTargetStoredSeparately() && !ownGroup.isEmpty()) {
                return ownGroup;
            }
            Set<Integer> otherGroups = new HashSet<>();
            for (int i = 0; i < entry.getDeclaredTargetIds().size(); i++) {
                otherGroups.add(targetGroupForDeclaredPosition(gameData, entry, i));
            }
            effects = effects.stream().filter(effect -> card.getEffectTargetIndex(effect) < 0
                    || !otherGroups.contains(card.getEffectTargetIndex(effect))).toList();
        }
        return effects.stream().allMatch(effect -> effect.targetSpec().equals(TargetSpec.NONE))
                ? card.getCastingCostsAndSpellEffects() : effects;
    }

    private boolean isLegalNewFlatTarget(GameData gameData, StackEntry entry, int index, UUID candidateId) {
        List<UUID> targetIds = entry.getDeclaredTargetIds();
        TargetFilter filter = targetFilterForCast(
                targetFiltersForDeclaredPositions(gameData, entry, targetIds.size()).get(index),
                entry.isKicked(), entry.isGiftPromised(), entry.isTeamworkCostPaid());
        List<CardEffect> effects = flatTargetEffects(gameData, entry, index);

        if (findAnyEntryOnStack(gameData, candidateId) != null) {
            boolean targetsSpells = declaredTargetPositionTargetsSpell(gameData, entry, index)
                    || entry.getTargetZone() == Zone.STACK && entry.getTargetId() == null
                    && entry.getTargetingCard().getTargetGroups().isEmpty();
            return targetsSpells && checkSpellTargetOnStack(gameData, candidateId,
                    filter instanceof StackEntryPredicateTargetFilter ? filter : null, entry.getControllerId(),
                    entry.getSourcePermanentSnapshot(), entry.getXValue(), false, entry.getGainLink()).isEmpty();
        }
        if (gameQueryService.findCardInGraveyardById(gameData, candidateId) != null) {
            if (!isTargetableGraveyardCard(gameData, entry, candidateId, effects)) {
                return false;
            }
            if (filter instanceof GraveyardCardPredicateTargetFilter graveyardFilter) {
                validateGraveyardCardTarget(gameData, entry.getCard(), graveyardFilter, candidateId,
                        entry.getControllerId(), entry.getXValue(), entry.getGainLink());
                return true;
            }
            return filter == null && (entry.getTargetCardIds().contains(targetIds.get(index))
                    || effects.stream().anyMatch(effect ->
                    effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD)))
                    && isTargetCardLegal(gameData, entry, candidateId, -1, effects);
        }
        if (exileTargetExists(gameData, entry, candidateId)) {
            if (filter instanceof ExiledCardPredicateTargetFilter exiledFilter) {
                validateExiledCardTarget(gameData, entry.getCard(), effects, exiledFilter, candidateId,
                        entry.getControllerId(), entry.getXValue(), entry.getGainLink());
                return true;
            }
            List<CardEffect> exiledTargetEffects = exiledCardTargetEffectsForDeclaredPosition(gameData, entry, index);
            return filter == null && !exiledTargetEffects.isEmpty()
                    && isExiledCardLegalOnResolution(gameData, entry, candidateId, exiledTargetEffects);
        }
        return isBattlefieldTargetLegalOnResolution(gameData, entry, candidateId, filter)
                && assignmentTargetMatchesRestriction(gameData, entry, candidateId)
                && battlefieldTargetFits(gameData, entry, candidateId, filter,
                        // The filter an ability gives this target restricts it alone; its effects name all the targets.
                        isAbility(entry) && filter != null && !entry.getTargetFilters().isEmpty() ? List.of() : effects);
    }

    /** The effects that name the flat target at {@code index}: the division's, or its group's, else all of them. */
    private List<CardEffect> flatTargetEffects(GameData gameData, StackEntry entry, int index) {
        List<CardEffect> effects = entry.getEffectsToResolve();
        List<CardEffect> bound;
        if (entry.isTargetIdsFromAssignments()) {
            bound = effects.stream().filter(EffectResolution::distributesAmountsAmongTargets).toList();
        } else {
            int group = targetGroupForDeclaredPosition(gameData, entry, index);
            bound = group < 0 ? List.of() : effects.stream()
                    .filter(effect -> entry.getTargetingCard().isEffectBoundToTargetGroup(effect, group)).toList();
        }
        return bound.isEmpty() ? effects : bound;
    }

    /**
     * Whether a permanent or player is a kind of target {@code filter} and {@code effects} name, and one those effects
     * accept. A target no effect names is described by the filter alone.
     */
    private boolean battlefieldTargetFits(GameData gameData, StackEntry entry, UUID candidateId, TargetFilter filter,
                                          List<CardEffect> effects) {
        boolean player = gameData.playerIds.contains(candidateId);
        boolean filterAllows = player ? targetFilterAllowsPlayer(filter) : targetFilterAllowsPermanent(filter);
        if (filter != null && !filterAllows) {
            return false;
        }
        TargetPredicate.Kind kind = player ? TargetPredicate.Kind.PLAYER : TargetPredicate.Kind.PERMANENT;
        List<CardEffect> naming = effects.stream().filter(effect -> effect.targetSpec().admits(kind)).toList();
        if (naming.isEmpty()) {
            return filterAllows;
        }
        return targetValidationService.checkEffectTargets(naming,
                new TargetValidationContext(gameData, candidateId, null, castFaceCard(entry), entry.getXValue(),
                        entry.getControllerId(), null)).isEmpty();
    }

    /** Whether {@code cardId} is a card in a graveyard the entry's controller may target, for {@code effects}. */
    private boolean isTargetableGraveyardCard(GameData gameData, StackEntry entry, UUID cardId,
                                              List<CardEffect> effects) {
        Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
        return card != null && gameQueryService.canGraveyardCardsBeTargeted(gameData)
                && !gameQueryService.isLandCardTargetRestricted(gameData, card, entry.getControllerId())
                && matchesUndeclaredGraveyardTarget(gameData, entry, card, effects);
    }

    private boolean isLegalNewCardTarget(GameData gameData, StackEntry entry, int index, UUID candidateId) {
        UUID current = entry.getTargetCardIds().get(index);
        List<CardEffect> naming = entry.getEffectsToResolve().stream()
                .filter(effect -> entry.getTargetCardIdsForEffect(effect).contains(current)).toList();
        List<CardEffect> effects = naming.isEmpty() ? entry.getEffectsToResolve() : naming;
        if (!isTargetableGraveyardCard(gameData, entry, candidateId, effects)) {
            return false;
        }
        GraveyardCardPredicateTargetFilter groupFilter = graveyardGroupFilter(entry, index);
        if (groupFilter != null) {
            validateGraveyardCardTarget(gameData, entry.getCard(), groupFilter, candidateId, entry.getControllerId(),
                    entry.getXValue(), entry.getGainLink());
        }
        return isTargetCardLegal(gameData, entry, candidateId, index, effects);
    }

    /** The restriction of the graveyard target group that holds the card at {@code index} of the target cards. */
    private GraveyardCardPredicateTargetFilter graveyardGroupFilter(StackEntry entry, int index) {
        Card card = entry.getTargetingCard();
        int offset = 0;
        for (TargetGroup group : card.getTargetGroups()) {
            if (group.getFilter(entry.isKicked()) instanceof GraveyardCardPredicateTargetFilter filter
                    && entry.isTargetGroupActive(group.getIndex())) {
                int size = entry.isKicked() ? group.getKickedMaxTargets() : group.getMaxTargets();
                if (index - offset < size) {
                    return filter;
                }
                offset += size;
            }
        }
        return null;
    }

    /** Which pairs of targets a {@link MultiTargetConstraint} is judged on, when it holds pair by pair. */
    private enum ConstraintPairs {
        /** Judged on the whole list: no constraint, or one that counts or matches the targets as a set. */
        NONE,
        /** Every two targets must meet it. */
        EVERY_PAIR,
        /** Each later target must meet it with the first target. */
        WITH_FIRST_TARGET
    }

    /**
     * How {@code constraint}'s {@link #validateMultiTargetConstraint} check splits into pairs: it holds for a list
     * exactly when it holds for every pair (or every pair with the first target). Type quotas a dual-typed permanent
     * can fill either way, and the "for each opponent" coverage judged beside it, are not pairwise.
     */
    private static ConstraintPairs constraintPairs(MultiTargetConstraint constraint) {
        if (constraint == null) {
            return ConstraintPairs.NONE;
        }
        return switch (constraint) {
            case DISTINCT_TARGETS, SINGLE_GRAVEYARD, DIFFERENT_NAMES, DIFFERENT_MANA_VALUES, SHARE_TOUGHNESS,
                 SHARE_CREATURE_TYPES, SHARE_NO_CREATURE_TYPES, SHARE_ARTIFACT_CREATURE_OR_LAND_TYPE,
                 SHARE_ARTIFACT_OR_CREATURE_TYPE, SHARE_PERMANENT_TYPE, SHARE_CARD_TYPE, AT_MOST_ONE_PER_CONTROLLER,
                 ONE_PER_CONTROLLER_IF_ABLE, ONE_PER_OPPONENT, ONE_PER_OPPONENT_IF_ABLE,
                 AT_MOST_ONE_INSTANT_AND_ONE_SORCERY -> ConstraintPairs.EVERY_PAIR;
            case CONTROLLED_BY_FIRST_TARGET, CONTROLLED_BY_PLAYER_DAMAGED_BY_FIRST_TARGET_THIS_COMBAT,
                 ATTACHED_TO_FIRST_TARGET, BLOCKED_BY_FIRST_TARGET, SAME_CREATURE_OR_LAND_TYPE_AS_FIRST_AURA_HOST ->
                    ConstraintPairs.WITH_FIRST_TARGET;
            default -> ConstraintPairs.NONE;
        };
    }

    private boolean passes(GameData gameData, Runnable validation) {
        return gameQueryService.withQueryScope(gameData, () -> {
            try {
                validation.run();
                return true;
            } catch (IllegalStateException illegal) {
                return false;
            }
        });
    }

    /**
     * Which of the entry's targets must be different, as {@link #validateMultiTargetCount} enforces it as the targets are
     * chosen (CR 115.3): one scope for every position, one per target group (or per shared distinct scope) when the card
     * allows shared targets across groups, or none at all. The parts of a division are one instance of "target". An
     * activated ability says itself whether its targets can be shared.
     */
    private int[] distinctTargetScopes(GameData gameData, StackEntry entry, List<StackEntry.TargetSlot> slots,
                                       MultiTargetConstraint constraint) {
        Card card = entry.getTargetingCard();
        int[] scopes = new int[slots.size()];
        if (isAbility(entry) && !targetsByCardGroups(entry)) {
            boolean shared = entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                    ? entry.isSharedTargetsAllowed() : card != null && card.isAllowSharedTargets();
            if (shared && dividedDamage(entry) == null && constraint != MultiTargetConstraint.DISTINCT_TARGETS) {
                java.util.Arrays.fill(scopes, MultiSpellTargetLegality.NO_DISTINCT_SCOPE);
            }
            return scopes;
        }
        boolean sharedWithinGroup = constraint
                == MultiTargetConstraint.AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_AND_ONE_PLANESWALKER
                || constraint
                == MultiTargetConstraint.AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_ONE_PLANESWALKER_AND_ONE_LAND;
        boolean oneScope = constraint == MultiTargetConstraint.DISTINCT_TARGETS || !card.isAllowSharedTargets()
                || entry.isTargetIdsFromAssignments()
                || (!sharedWithinGroup && card.getTargetGroups().size() <= 1);
        for (int i = 0; i < scopes.length; i++) {
            StackEntry.TargetSlot slot = slots.get(i);
            if (slot.store() == StackEntry.TargetStore.PRIMARY || (!oneScope && sharedWithinGroup)) {
                scopes[i] = MultiSpellTargetLegality.NO_DISTINCT_SCOPE;
            } else if (!oneScope && slot.store() == StackEntry.TargetStore.FLAT) {
                int groupIndex = targetGroupForDeclaredPosition(gameData, entry, slot.index());
                TargetGroup group = groupIndex < 0 ? null : card.getTargetGroups().get(groupIndex);
                scopes[i] = group != null && group.getDistinctScope() >= 0
                        ? 2 * group.getDistinctScope() + 2 : 2 * groupIndex + 3;
            }
        }
        return scopes;
    }

    /**
     * How a target-group spell's flat target list maps onto its target groups: the groups it covers, each
     * position's group and filter, and the casting context every position and constraint check reads.
     */
    private record SpellTargetLayout(UUID controllerId, int xValue, boolean kicked, boolean giftPromised,
                                     List<CardEffect> selectedEffects, List<Integer> targetGroupSizes,
                                     List<TargetGroup> targetGroups, List<TargetFilter> perPositionFilters,
                                     List<TargetGroup> perPositionGroups, int positionOffset) {
    }

    private List<TargetGroup> spellTargetGroups(Card card, int firstGroupIndex, List<CardEffect> selectedEffects,
                                                boolean skipStackTargetGroups) {
        return card.getTargetGroups().stream()
                .filter(group -> group.getIndex() >= firstGroupIndex)
                .filter(group -> !skipStackTargetGroups || selectedEffects.stream()
                        .filter(effect -> card.getEffectTargetIndex(effect) == group.getIndex())
                        .noneMatch(effect -> EffectResolution.targetsSpellOnStack(effect)
                                && !effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT)))
                .toList();
    }

    private SpellTargetLayout spellTargetLayout(Card card, List<TargetGroup> targetGroups, int targetCount,
                                                UUID controllerId, int xValue, boolean kicked, int firstGroupIndex,
                                                List<CardEffect> selectedEffects, List<Integer> targetGroupSizes,
                                                boolean giftPromised) {
        List<TargetFilter> perPositionFilters = targetGroups.stream()
                .flatMap(group -> java.util.stream.IntStream.range(0,
                                targetPositionCount(group, targetGroupSizes))
                        .mapToObj(ignored -> group.getFilter(kicked)))
                .limit(targetCount)
                .toList();
        List<TargetGroup> perPositionGroups = targetGroups.stream()
                .flatMap(group -> java.util.stream.IntStream.range(0,
                                targetPositionCount(group, targetGroupSizes))
                        .mapToObj(ignored -> group))
                .limit(targetCount)
                .toList();
        int positionOffset = card.getTargetGroups().stream()
                .filter(group -> group.getIndex() < firstGroupIndex)
                .mapToInt(TargetGroup::getMaxTargets)
                .sum();
        return new SpellTargetLayout(controllerId, xValue, kicked, giftPromised, selectedEffects, targetGroupSizes,
                targetGroups, perPositionFilters, perPositionGroups, positionOffset);
    }

    /** The target count of each group and of the whole list, and which targets must differ (CR 115.3). */
    private void validateSpellTargetGroupCounts(GameData gameData, Card card, List<TargetGroup> targetGroups,
                                                List<UUID> targetIds, UUID controllerId, int xValue,
                                                boolean kicked, List<Integer> targetGroupSizes,
                                                boolean giftPromised) {
        int minTargets = targetGroups.stream()
                .mapToInt(group -> {
                    int min = giftPromised
                            ? group.getGiftPromisedMinTargets()
                            : kicked ? group.getKickedMinTargets() : group.getMinTargets();
                    return xScaledMinTargets(group, min, xValue);
                })
                .sum();
        int maxTargets = (int) Math.min(Integer.MAX_VALUE, targetGroups.stream()
                .mapToLong(group -> effectiveGroupMaxTargets(
                        gameData, card, controllerId, null, group, xValue, kicked, giftPromised))
                .sum());
        maxTargets = applyGiftTargetLimit(card, maxTargets, giftPromised);
        if (targetGroupSizes != null && !targetGroupSizes.isEmpty()) {
            int expectedTargetCount = 0;
            for (TargetGroup group : targetGroups) {
                int groupTargetCount = targetCountForGroup(group, targetGroupSizes);
                int groupMinTargets = giftPromised
                        ? group.getGiftPromisedMinTargets()
                        : kicked ? group.getKickedMinTargets() : group.getMinTargets();
                groupMinTargets = xScaledMinTargets(group, groupMinTargets, xValue);
                int groupMaxTargets = effectiveGroupMaxTargets(
                        gameData, card, controllerId, null, group, xValue, kicked, giftPromised);
                if (groupTargetCount < groupMinTargets || groupTargetCount > groupMaxTargets) {
                    throw new IllegalStateException("Must target between " + groupMinTargets
                            + " and " + groupMaxTargets + " targets in each target group");
                }
                expectedTargetCount += groupTargetCount;
            }
            if (targetIds == null || targetIds.size() != expectedTargetCount) {
                throw new IllegalStateException("Target group sizes do not match the target list");
            }
        }
        validateMultiTargetCount(targetIds, minTargets, maxTargets, targetGroups, card.isAllowSharedTargets(),
                card.getMultiTargetConstraint()
                        == MultiTargetConstraint.AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_AND_ONE_PLANESWALKER
                        || card.getMultiTargetConstraint()
                        == MultiTargetConstraint.AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_ONE_PLANESWALKER_AND_ONE_LAND,
                targetGroupSizes);
    }

    /** Whether {@code targetId} is legal at {@code position} on its own, apart from the other targets. */
    private void validateSpellTargetLayoutPosition(GameData gameData, Card card, SpellTargetLayout layout,
                                                   int position, UUID targetId) {
        UUID controllerId = layout.controllerId();
        int xValue = layout.xValue();
        boolean kicked = layout.kicked();
        boolean giftPromised = layout.giftPromised();
        List<CardEffect> selectedEffects = layout.selectedEffects();
        List<Integer> targetGroupSizes = layout.targetGroupSizes();
        if (card.getMultiTargetConstraint() == MultiTargetConstraint.AT_MOST_ONE_PER_COLOR) {
            validateGraveyardCardTarget(gameData, card, new GraveyardCardPredicateTargetFilter(null,
                            com.github.laxika.magicalvibes.model.GraveyardSearchScope.CONTROLLERS_GRAVEYARD),
                    targetId, controllerId, xValue);
            return;
        }
        TargetGroup targetGroup = layout.perPositionGroups().get(position);
        List<CardEffect> groupEffects = selectedEffects.stream()
                .filter(effect -> card.getEffectTargetIndex(effect) == targetGroup.getIndex())
                .toList();
        // The restriction an unfiltered position inherits from the spell's own effects, read the
        // same way target enumeration reads it (ValidTargetService.isValidPermanentTarget).
        List<CardEffect> restrictionEffects = groupEffects.isEmpty() ? selectedEffects : groupEffects;
        PermanentPredicate declaredRestriction = EffectResolution
                .declaredPermanentRestriction(restrictionEffects).orElse(null);
        boolean groupRequiresPermanent = restrictionEffects.stream()
                .anyMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT)
                        && !effect.targetSpec().admits(TargetPredicate.Kind.PLAYER));
        // Player-targeting position
        if (gameData.playerIds.contains(targetId)) {
            boolean playerTargetAllowed = targetGroupSizes != null && !targetGroupSizes.isEmpty()
                    ? targetGroupAllowsPlayerTargets(targetGroup, groupEffects, kicked)
                    : card.doesPositionAllowPlayerTargets(layout.positionOffset() + position, kicked);
            if (!playerTargetAllowed) {
                throw new IllegalStateException("This spell cannot target players");
            }
            String peaceTalks = peaceTalksUntargetableReason(gameData);
            if (peaceTalks != null) {
                throw new IllegalStateException(peaceTalks);
            }
            TargetFilter playerSlotFilter = getPositionFilter(layout.perPositionFilters(), position);
            if (playerSlotFilter instanceof AnyTargetPredicateTargetFilter anyFilter) {
                validatePlayerTargetable(gameData, targetId, controllerId, card);
                validatePlayerPredicate(gameData, controllerId, targetId, anyFilter.playerPredicate(),
                        anyFilter.errorMessage());
                return;
            }
            if (playerSlotFilter instanceof PlayerPredicateTargetFilter playerFilter) {
                validatePlayerTargetable(gameData, targetId, controllerId, card);
                validatePlayerPredicate(gameData, controllerId, targetId, playerFilter.predicate(),
                        playerFilter.errorMessage());
                return;
            }
            if (EffectResolution.needsTarget(card)) {
                validatePlayerTargetable(gameData, targetId, controllerId, card);
            }
            return;
        }

        // Graveyard-targeting position (the group declares which graveyards and which cards)
        TargetFilter slotFilter = getPositionFilter(layout.perPositionFilters(), position);
        if (slotFilter instanceof GraveyardCardPredicateTargetFilter graveyardFilter) {
            validateGraveyardCardTarget(gameData, card, graveyardFilter, targetId, controllerId, xValue);
            return;
        }

        // Permanent-targeting position
        if (isSpellOnStack(gameData, targetId)) {
            validateSpellTargetOnStack(gameData, targetId, slotFilter, controllerId);
            return;
        }
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) {
            throw new IllegalStateException("Invalid target");
        }

        // Apply per-position target filter if available; otherwise fall back to the card-level
        // targetFilter, then to what the spell's own effects declare — "any target" (CR 115.4)
        // makes a planeswalker legal here, which the creature-only default below rejected even
        // though enumeration offered it. That default now applies only to a slot no effect
        // restricts.
        TargetFilter positionFilter = slotFilter;
        if (positionFilter != null) {
            predicateEvaluationService.validateTargetFilter(
                    targetFilterForCast(positionFilter, kicked, giftPromised), target,
                    filterContext(gameData, card.getId(), controllerId).withXValue(xValue));
        } else if (card.getTargetFilter(kicked) != null && !inheritsFirstGroupFilter(card, targetGroup, kicked)) {
            predicateEvaluationService.validateTargetFilter(
                    targetFilterForCast(card.getTargetFilter(kicked), kicked, giftPromised), target,
                    filterContext(gameData, card.getId(), controllerId).withXValue(xValue));
        } else if (declaredRestriction != null) {
            if (!predicateEvaluationService.matchesPermanentPredicate(target, declaredRestriction,
                    filterContext(gameData, card.getId(), controllerId))) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, target),
                        " is not a legal target"));
            }
        } else if (!groupRequiresPermanent && !gameQueryService.isCreature(gameData, target)) {
            throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, target), " is not a creature"));
        }

        if (EffectResolution.needsTarget(selectedEffects, List.of(),
                card.isAuraThatRequiresAttachment(), card.isEnchantPlayer())) {
            checkSpellPermanentTargetableReason(gameData, target, card, controllerId,
                    card.getCastingCostsAndSpellEffects(), positionFilter)
                    .ifPresent(reason -> { throw new GameActionException(reason); });
        }
    }

    /**
     * The constraints between a target-group spell's positions, past counting and distinctness. Without
     * {@code includeMultiTargetConstraint} the card's {@link MultiTargetConstraint} check is left to the caller, which
     * judges it pair by pair; the coverage of a "for each opponent" constraint is still checked here.
     */
    private void validateSpellTargetLayoutConstraints(GameData gameData, Card card, SpellTargetLayout layout,
                                                      List<UUID> targetIds, boolean includeMultiTargetConstraint) {
        UUID controllerId = layout.controllerId();
        if (card.getMultiTargetConstraint() == MultiTargetConstraint.AT_MOST_ONE_PER_COLOR) {
            if (targetGroupAssignmentService.assignDistinctColors(gameData, targetIds).isEmpty()) {
                throw new IllegalStateException("Must choose at most one card for each color");
            }
            return;
        }
        validateAggregateManaValueTargetGroups(gameData, card, targetIds, layout.perPositionGroups(),
                controllerId, layout.xValue());

        validateGraveyardChoicePowerLimit(gameData, card, targetIds, layout.selectedEffects(),
                layout.targetGroups());
        if (includeMultiTargetConstraint) {
            validateMultiTargetConstraint(gameData, card.getMultiTargetConstraint(), targetIds);
        }
        MultiTargetConstraint perControllerConstraint = card.getMultiTargetConstraint();
        if (perControllerConstraint == MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE
                || perControllerConstraint == MultiTargetConstraint.ONE_PER_OPPONENT
                || perControllerConstraint == MultiTargetConstraint.ONE_PER_OPPONENT_IF_ABLE) {
            Set<UUID> targetedControllers = targetIds.stream()
                    .map(id -> gameQueryService.findPermanentController(gameData, id))
                    .collect(java.util.stream.Collectors.toSet());
            boolean includesController = perControllerConstraint == MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE;
            boolean mustTargetEvenIfUnable = perControllerConstraint == MultiTargetConstraint.ONE_PER_OPPONENT;
            for (UUID playerId : gameData.playerIds) {
                if ((!includesController && playerId.equals(controllerId)) || targetedControllers.contains(playerId)) continue;
                boolean hasLegalTarget = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                        .anyMatch(permanent -> checkSpellTargeting(
                                gameData, card, permanent.getId(), null, controllerId).isEmpty());
                if (hasLegalTarget || mustTargetEvenIfUnable) {
                    throw new IllegalStateException(includesController
                            ? "Must target a permanent controlled by each player if able"
                            : "Must target a permanent controlled by each opponent if able");
                }
            }
        }
    }

    private void validateGraveyardChoicePowerLimit(GameData gameData, Card card, List<UUID> targetIds,
                                                   List<CardEffect> selectedEffects,
                                                   List<TargetGroup> targetGroups) {
        if (targetGroups.size() != 1
                || !(targetGroups.getFirst().getFilter() instanceof GraveyardCardPredicateTargetFilter)) {
            return;
        }
        validateGraveyardChoicePowerLimit(gameData, card, targetIds, selectedEffects);
    }

    /**
     * Whether the spell can choose as many of the target cards in graveyards its steps name
     * ({@link CardSubject.TargetGraveyardCards}) as they require at least ("two target creature cards in your graveyard":
     * two), from one graveyard where they say so; a spell that can't choose them can't be cast (CR 601.2c). True when its
     * steps name none or none at least.
     */
    public boolean hasRequiredGraveyardCardTargets(GameData gameData, Card card, List<CardEffect> spellEffects,
                                                   UUID controllerId) {
        CardSubject.TargetGraveyardCards targets = EffectResolution.targetGraveyardCards(spellEffects);
        if (targets == null || targets.minTargets() == 0) {
            return true;
        }
        if (!gameQueryService.canGraveyardCardsBeTargeted(gameData)) {
            return false;
        }
        int total = 0;
        for (UUID ownerId : targets.scope().graveyardOwners(gameData.orderedPlayerIds, controllerId)) {
            int inThisGraveyard = (int) gameData.playerGraveyards.getOrDefault(ownerId, List.of()).stream()
                    .filter(candidate -> !gameQueryService.isLandCardTargetRestricted(gameData, candidate, controllerId))
                    .filter(candidate -> targets.filter() == null || predicateEvaluationService.matchesCardPredicate(
                            candidate, targets.filter(), card.getId(), gameData, ownerId))
                    .count();
            total = targets.singleGraveyard() ? Math.max(total, inThisGraveyard) : total + inThisGraveyard;
        }
        return total >= targets.minTargets();
    }

    /**
     * "Any number of target creature cards with total power 10 or less" ({@link CardSubject.TargetGraveyardCards} with a
     * total power cap): refuses targets whose powers, as the cards are in the graveyard, add up to more than the cap.
     */
    public void validateGraveyardChoicePowerLimit(GameData gameData, Card card, List<UUID> targetIds,
                                                  List<CardEffect> selectedEffects) {
        List<CardEffect> effects = new ArrayList<>(card.getCastingCostsAndSpellEffects());
        if (selectedEffects != null) {
            selectedEffects.stream()
                    .filter(effect -> !effects.contains(effect))
                    .forEach(effects::add);
        }
        CardSubject.TargetGraveyardCards targets = EffectResolution.targetGraveyardCards(effects);
        if (targets == null || targets.maxTotalPower() == null) {
            return;
        }
        if (totalGraveyardCardPower(gameData, targetIds) > targets.maxTotalPower()) {
            throw new IllegalStateException("Target cards' total power cannot exceed " + targets.maxTotalPower());
        }
    }

    /** The powers of the cards {@code cardIds} names that are in a graveyard, as they are there, added up. */
    private int totalGraveyardCardPower(GameData gameData, List<UUID> cardIds) {
        return cardIds.stream()
                .map(cardId -> gameQueryService.findCardInGraveyardById(gameData, cardId))
                .filter(Objects::nonNull)
                .mapToInt(targetCard -> {
                    Integer power = gameQueryService.getEffectiveCardPower(gameData, targetCard);
                    return power == null ? 0 : power;
                })
                .sum();
    }

    private void validateMultiSpellTargetPosition(GameData gameData, Card card, UUID targetId,
                                                   UUID controllerId, int positionIndex,
                                                   int groupIndex, TargetFilter positionFilter,
                                                   PermanentPredicate declaredRestriction,
                                                   boolean kicked) {
        if (gameData.playerIds.contains(targetId)) {
            if (!card.doesPositionAllowPlayerTargets(positionIndex, kicked)) {
                throw new IllegalStateException("This spell cannot target players");
            }
            if (positionFilter instanceof AnyTargetPredicateTargetFilter anyFilter) {
                validatePlayerTargetable(gameData, targetId, controllerId, card);
                validatePlayerPredicate(gameData, controllerId, targetId, anyFilter.playerPredicate(),
                        anyFilter.errorMessage());
                return;
            }
            if (positionFilter instanceof PlayerPredicateTargetFilter playerFilter) {
                validatePlayerTargetable(gameData, targetId, controllerId, card);
                validatePlayerPredicate(gameData, controllerId, targetId, playerFilter.predicate(),
                        playerFilter.errorMessage());
                return;
            }
            if (EffectResolution.needsTarget(card)) {
                validatePlayerTargetable(gameData, targetId, controllerId, card);
            }
            return;
        }

        if (positionFilter instanceof GraveyardCardPredicateTargetFilter graveyardFilter) {
            validateGraveyardCardTarget(gameData, card, graveyardFilter, targetId, controllerId);
            return;
        }
        if (isSpellOnStack(gameData, targetId)) {
            validateSpellTargetOnStack(gameData, targetId, positionFilter, controllerId);
            return;
        }
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) {
            throw new IllegalStateException("Invalid target");
        }

        if (positionFilter != null) {
            predicateEvaluationService.validateTargetFilter(targetFilterForKickedCast(positionFilter, kicked), target,
                    filterContext(gameData, card.getId(), controllerId));
        } else if (card.getTargetFilter(kicked) != null) {
            predicateEvaluationService.validateTargetFilter(targetFilterForKickedCast(card.getTargetFilter(kicked), kicked), target,
                    filterContext(gameData, card.getId(), controllerId));
        } else if (declaredRestriction != null) {
            if (!predicateEvaluationService.matchesPermanentPredicate(target, declaredRestriction,
                    filterContext(gameData, card.getId(), controllerId))) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, target),
                        " is not a legal target"));
            }
        } else if (!gameQueryService.isCreature(gameData, target)
                && !targetGroupAllowsPlaneswalkers(card, groupIndex)) {
            throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, target), " is not a creature"));
        }

        if (EffectResolution.needsTarget(card)) {
            checkSpellPermanentTargetableReason(gameData, target, card, controllerId,
                    card.getCastingCostsAndSpellEffects(), positionFilter)
                    .ifPresent(reason -> { throw new GameActionException(reason); });
        }
    }

    private boolean targetGroupAllowsPlaneswalkers(Card card, int groupIndex) {
        return card.getCastingCostsAndSpellEffects().stream()
                .filter(effect -> card.getEffectTargetIndex(effect) == groupIndex)
                .anyMatch(effect -> effect.targetSpec().declares(TargetPredicates.anyTarget())
                        || effect.targetSpec().declares(TargetPredicates.creatureOrPlaneswalker())
                        || effect.targetSpec().declares(TargetPredicates.playerOrPlaneswalker()));
    }

    /**
     * Returns the effective target cap after applying X-scaled and dynamic target-group limits.
     * A source permanent is supplied for deferred triggered-ability target selection; a null
     * source models cast-time targeting.
     */
    public int getEffectiveMaxTargets(GameData gameData, Card card, UUID controllerId, int xValue) {
        return getEffectiveMaxTargets(gameData, card, controllerId, null, xValue, false);
    }

    public int getEffectiveMaxTargets(GameData gameData, Card card, UUID controllerId,
                                      int xValue, boolean kicked) {
        return getEffectiveMaxTargets(gameData, card, controllerId, null, xValue, kicked);
    }

    public int getEffectiveMaxTargets(GameData gameData, Card card, UUID controllerId,
                                      int xValue, boolean kicked, boolean giftPromised) {
        return getEffectiveMaxTargets(
                gameData, card, controllerId, null, xValue, kicked, giftPromised);
    }

    public int getEffectiveMaxTargets(GameData gameData, Card card, UUID controllerId,
                                      Permanent sourcePermanent) {
        return getEffectiveMaxTargets(gameData, card, controllerId, sourcePermanent, 0, false);
    }

    public int getEffectiveMaxTargetsForGroup(GameData gameData, Card card, UUID controllerId,
                                              Permanent sourcePermanent, TargetGroup group) {
        return getEffectiveMaxTargetsForGroup(
                gameData, card, controllerId, sourcePermanent, group, false);
    }

    public int getEffectiveMaxTargetsForGroup(GameData gameData, Card card, UUID controllerId,
                                              Permanent sourcePermanent, TargetGroup group,
                                              boolean giftPromised) {
        return getEffectiveMaxTargetsForGroup(
                gameData, card, controllerId, sourcePermanent, group, false, giftPromised);
    }

    public int getEffectiveMaxTargetsForGroup(GameData gameData, Card card, UUID controllerId,
                                              Permanent sourcePermanent, TargetGroup group,
                                              boolean kicked, boolean giftPromised) {
        return effectiveGroupMaxTargets(
                gameData, card, controllerId, sourcePermanent, group, 0, kicked, giftPromised);
    }

    public int getEffectiveMaxTargetsForGroup(GameData gameData, Card card, UUID controllerId,
                                              Permanent sourcePermanent, TargetGroup group,
                                              int xValue) {
        return effectiveGroupMaxTargets(gameData, card, controllerId, sourcePermanent, group, xValue);
    }

    private int getEffectiveMaxTargets(GameData gameData, Card card, UUID controllerId,
                                       Permanent sourcePermanent, int xValue, boolean kicked) {
        return getEffectiveMaxTargets(gameData, card, controllerId, sourcePermanent, xValue, kicked, false);
    }

    private int getEffectiveMaxTargets(GameData gameData, Card card, UUID controllerId,
                                       Permanent sourcePermanent, int xValue, boolean kicked,
                                       boolean giftPromised) {
        int maxTargets = card.getTargetGroups().stream()
                .mapToInt(group -> effectiveGroupMaxTargets(
                        gameData, card, controllerId, sourcePermanent, group, xValue, kicked, giftPromised))
                .sum();
        return applyGiftTargetLimit(card, maxTargets, giftPromised);
    }

    private int effectiveGroupMaxTargets(GameData gameData, Card card, UUID controllerId, Permanent sourcePermanent,
                                         TargetGroup group, int xValue) {
        return effectiveGroupMaxTargets(gameData, card, controllerId, sourcePermanent, group, xValue, false);
    }

    /**
     * The minimum target count of a group whose size scales with X. An exactly-X group
     * ({@code targetExactlyX}, minimum equal to maximum) needs exactly X targets even when X exceeds its
     * sanity ceiling; an up-to-X group needs at most its declared minimum.
     */
    private int xScaledMinTargets(TargetGroup group, int declaredMin, int xValue) {
        if (!group.isXScaled()) {
            return declaredMin;
        }
        return group.isExactlyXScaled() ? xValue : Math.min(xValue, declaredMin);
    }

    private int effectiveGroupMaxTargets(GameData gameData, Card card, UUID controllerId, Permanent sourcePermanent,
                                         TargetGroup group, int xValue, boolean kicked) {
        return effectiveGroupMaxTargets(
                gameData, card, controllerId, sourcePermanent, group, xValue, kicked, false);
    }

    private int effectiveGroupMaxTargets(GameData gameData, Card card, UUID controllerId, Permanent sourcePermanent,
                                         TargetGroup group, int xValue, boolean kicked,
                                         boolean giftPromised) {
        int declaredMax = kicked ? group.getKickedMaxTargets() : group.getMaxTargets();
        int max = group.isXScaled() ? Math.min(xValue, declaredMax) : declaredMax;
        if (!giftPromised) {
            int giftMax = card.getStaticEffects().stream()
                    .filter(GiftEffect.class::isInstance)
                    .map(GiftEffect.class::cast)
                    .mapToInt(GiftEffect::maxTargetsWithoutGift)
                    .min()
                    .orElse(Integer.MAX_VALUE);
            max = Math.min(max, giftMax);
        }
        if (group.getDynamicMaxTargets() == null) {
            return max;
        }
        int dynamicMax = amountEvaluationService.evaluate(gameData, group.getDynamicMaxTargets(),
                new AmountContext(controllerId, sourcePermanent, null, xValue, 0));
        return Math.min(max, Math.max(0, dynamicMax));
    }

    private int applyGiftTargetLimit(Card card, int maxTargets, boolean giftPromised) {
        if (giftPromised) {
            return maxTargets;
        }
        int giftMax = card.getStaticEffects().stream()
                .filter(GiftEffect.class::isInstance)
                .map(GiftEffect.class::cast)
                .mapToInt(GiftEffect::maxTargetsWithoutGift)
                .min()
                .orElse(Integer.MAX_VALUE);
        return Math.min(maxTargets, giftMax);
    }

    /**
     * Validates one target of a graveyard target group: the card must still be in a graveyard the
     * group's scope allows and match the group's card filter.
     */
    /** Checks restrictions carried by the effects bound to one triggered graveyard target group. */
    public Optional<GameText> checkTriggeredGraveyardTarget(GameData gameData, Card sourceCard,
                                                         List<CardEffect> effects, UUID targetId,
                                                         UUID controllerId, UUID sourcePermanentId,
                                                         int xValue) {
        Permanent source = sourcePermanentId == null ? null
                : gameQueryService.findPermanentById(gameData, sourcePermanentId);
        return targetValidationService.checkEffectTargets(effects,
                new TargetValidationContext(gameData, targetId, Zone.GRAVEYARD,
                        sourceCard, xValue, controllerId, source, sourcePermanentId, null));
    }

    private void validateGraveyardCardTarget(GameData gameData, Card card,
                                             GraveyardCardPredicateTargetFilter filter,
                                             UUID targetId, UUID controllerId) {
        validateGraveyardCardTarget(gameData, card, filter, targetId, controllerId, null);
    }

    private void validateGraveyardCardTarget(GameData gameData, Card card,
                                             GraveyardCardPredicateTargetFilter filter,
                                             UUID targetId, UUID controllerId, Integer xValue) {
        validateGraveyardCardTarget(gameData, card, filter, targetId, controllerId, xValue, null);
    }

    /** As above, for an ability the source gained through {@code gainLink} ({@code null}: its own or a spell). */
    private void validateGraveyardCardTarget(GameData gameData, Card card,
                                             GraveyardCardPredicateTargetFilter filter,
                                             UUID targetId, UUID controllerId, Integer xValue, String gainLink) {
        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, targetId);
        UUID graveyardOwnerId = graveyardCard == null
                ? null
                : gameQueryService.findGraveyardOwnerById(gameData, targetId);
        if (graveyardOwnerId == null) {
            throw new IllegalStateException("Target card not found in any graveyard");
        }
        validateGraveyardCardTargetable(gameData, targetId, controllerId);
        switch (filter.scope()) {
            case CONTROLLERS_GRAVEYARD -> {
                if (!graveyardOwnerId.equals(controllerId)) {
                    throw new IllegalStateException("Target must be in your graveyard");
                }
            }
            case OPPONENT_GRAVEYARD -> {
                if (graveyardOwnerId.equals(controllerId)) {
                    throw new IllegalStateException("Target must be in an opponent's graveyard");
                }
            }
            case ALL_GRAVEYARDS -> { }
        }
        if (filter.minimumPoisonCounters() != null
                && !graveyardOwnerId.equals(controllerId)
                && gameData.playerPoisonCounters.getOrDefault(graveyardOwnerId, 0)
                < filter.minimumPoisonCounters()) {
            throw new IllegalStateException("Target opponent must have at least "
                    + filter.minimumPoisonCounters() + " poison counters");
        }
        if (filter.predicate() != null
                && !predicateEvaluationService.matchesCardPredicate(graveyardCard, filter.predicate(), card.getId(),
                gameData, graveyardOwnerId, null, null, xValue, null, null, gainLink)) {
            throw new IllegalStateException("Target must be a "
                    + CardPredicateUtils.describeFilter(filter.predicate()));
        }
    }

    private void validateExiledCardTarget(GameData gameData, Card sourceCard,
                                          List<CardEffect> abilityEffects,
                                          ExiledCardPredicateTargetFilter filter,
                                          UUID targetId, UUID controllerId, int xValue, String gainLink) {
        ExiledCardEntry exiled = gameData.findExiledCard(targetId);
        if (exiled == null || exiled.faceDown()) {
            throw new IllegalStateException("Target card not found face up in exile");
        }
        UUID sourcePermanentId = findSourcePermanentIdByCardId(gameData, sourceCard.getId());
        Permanent sourcePermanent = sourcePermanentId == null
                ? null : gameQueryService.findPermanentById(gameData, sourcePermanentId);
        if (filter.predicate() != null
                && !predicateEvaluationService.matchesCardPredicate(
                exiled.card(), filter.predicate(), sourceCard.getId(), gameData,
                exiled.ownerId(), sourcePermanentId, null, xValue, null, null, gainLink)) {
            throw new IllegalStateException(filter.errorMessage());
        }

        List<CardEffect> exiledEffects = abilityEffects.stream()
                .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.EXILED_CARD))
                .toList();
        if (exiledEffects.isEmpty()
                || targetValidationService.checkEffectTargets(exiledEffects,
                new TargetValidationContext(gameData, targetId, Zone.EXILE, sourceCard, xValue,
                        controllerId, sourcePermanent, sourcePermanentId, null).withGainLink(gainLink)).isPresent()) {
            throw new IllegalStateException(filter.errorMessage());
        }
    }

    /**
     * Enforces a spell's cross-target restriction on the whole chosen set beyond the per-position
     * filters.
     */
    private void validateMultiTargetConstraint(GameData gameData, MultiTargetConstraint constraint, List<UUID> targetIds) {
        if (constraint == null) {
            return;
        }
        if (constraint == MultiTargetConstraint.DISTINCT_TARGETS) {
            if (new HashSet<>(targetIds).size() != targetIds.size()) {
                throw new IllegalStateException("Each target must be different");
            }
            return;
        }
        if (constraint == MultiTargetConstraint.SINGLE_GRAVEYARD) {
            Set<UUID> graveyardOwners = new HashSet<>();
            for (UUID targetId : targetIds) {
                if (gameQueryService.findCardInGraveyardById(gameData, targetId) != null) {
                    graveyardOwners.add(gameQueryService.findGraveyardOwnerById(gameData, targetId));
                }
            }
            if (graveyardOwners.size() > 1) {
                throw new IllegalStateException("All targets must be in a single graveyard");
            }
            return;
        }
        if (constraint == MultiTargetConstraint.DIFFERENT_NAMES) {
            Set<String> names = new HashSet<>();
            for (UUID targetId : targetIds) {
                Card card = gameQueryService.findCardInGraveyardById(gameData, targetId);
                String name = card != null
                        ? card.getName()
                        : java.util.Optional.ofNullable(gameQueryService.findPermanentById(gameData, targetId))
                        .map(Permanent::getCard)
                        .map(Card::getName)
                        .orElse(null);
                if (name != null && !names.add(name)) {
                    throw new IllegalStateException("Chosen targets must have different names");
                }
            }
            return;
        }
        if (constraint == MultiTargetConstraint.CONTROLLED_BY_FIRST_TARGET) {
            validateControlledByFirstTarget(gameData, targetIds);
            return;
        }
        if (constraint == MultiTargetConstraint.CONTROLLED_BY_PLAYER_DAMAGED_BY_FIRST_TARGET_THIS_COMBAT) {
            validateControlledByPlayerDamagedByFirstTargetThisCombat(gameData, targetIds);
            return;
        }
        if (constraint == MultiTargetConstraint.ATTACHED_TO_FIRST_TARGET) {
            validateAttachedToFirstTarget(gameData, targetIds);
            return;
        }
        if (constraint == MultiTargetConstraint.BLOCKED_BY_FIRST_TARGET) {
            validateBlockedByFirstTarget(gameData, targetIds);
            return;
        }
        if (constraint == MultiTargetConstraint.AT_MOST_TWO_CREATURES_AND_TWO_LANDS) {
            validateAtMostTwoCreaturesAndTwoLands(gameData, targetIds);
            return;
        }
        if (constraint == MultiTargetConstraint.AT_MOST_TWO_CREATURES_AND_TWO_PLAYERS) {
            validateAtMostTwoCreaturesAndTwoPlayers(gameData, targetIds);
            return;
        }
        if (constraint == MultiTargetConstraint.AT_MOST_ONE_ARTIFACT_ONE_CREATURE_AND_ONE_LAND) {
            validateAtMostOneArtifactOneCreatureAndOneLand(gameData, targetIds);
            return;
        }
        if (constraint == MultiTargetConstraint.AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_AND_ONE_PLANESWALKER) {
            validateAtMostOneArtifactCreatureEnchantmentAndPlaneswalker(gameData, targetIds);
            return;
        }
        if (constraint == MultiTargetConstraint.AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_ONE_PLANESWALKER_AND_ONE_LAND) {
            validateAtMostOneArtifactCreatureEnchantmentPlaneswalkerAndLand(gameData, targetIds);
            return;
        }
        if (constraint == MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER
                || constraint == MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE
                || constraint == MultiTargetConstraint.ONE_PER_OPPONENT
                || constraint == MultiTargetConstraint.ONE_PER_OPPONENT_IF_ABLE) {
            validateAtMostOnePerController(gameData, targetIds);
            return;
        }
        if (constraint == MultiTargetConstraint.AT_MOST_ONE_INSTANT_AND_ONE_SORCERY) {
            validateAtMostOneInstantAndOneSorcery(gameData, targetIds);
            return;
        }
        if (constraint == MultiTargetConstraint.AT_MOST_ONE_CREATURE_AND_ONE_LAND) {
            validateAtMostOneCreatureAndOneLand(gameData, targetIds);
            return;
        }
        if (constraint == MultiTargetConstraint.DIFFERENT_MANA_VALUES) {
            validateDifferentManaValues(gameData, targetIds);
            return;
        }
        if (constraint == MultiTargetConstraint.SAME_CREATURE_OR_LAND_TYPE_AS_FIRST_AURA_HOST) {
            validateSameCreatureOrLandTypeAsFirstAuraHost(gameData, targetIds);
            return;
        }
        if (constraint == MultiTargetConstraint.SHARE_TOUGHNESS) {
            validateEqualToughness(gameData, targetIds);
            return;
        }
        List<Permanent> targets = targetIds.stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(java.util.Objects::nonNull)
                .toList();
        for (int i = 0; i < targets.size(); i++) {
            for (int j = i + 1; j < targets.size(); j++) {
                Permanent a = targets.get(i);
                Permanent b = targets.get(j);
                switch (constraint) {
                    case SHARE_CREATURE_TYPES -> {
                        if (!gameQueryService.shareCreatureType(gameData, a, b)) {
                            throw new IllegalStateException("Chosen creatures must share a creature type");
                        }
                    }
                    case SHARE_NO_CREATURE_TYPES -> {
                        if (gameQueryService.shareCreatureType(gameData, a, b)) {
                            throw new IllegalStateException("Chosen creatures must share no creature types");
                        }
                    }
                    case SHARE_TOUGHNESS -> {
                        if (!gameQueryService.haveEqualToughness(gameData, a, b)) {
                            throw new IllegalStateException("Chosen creatures must have equal toughness");
                        }
                    }
                    case SHARE_ARTIFACT_CREATURE_OR_LAND_TYPE -> {
                        if (!gameQueryService.sharesArtifactCreatureOrLandType(gameData, a, b)) {
                            throw new IllegalStateException(
                                    "Chosen permanents must share an artifact, creature, or land type");
                        }
                    }
                    case SHARE_ARTIFACT_OR_CREATURE_TYPE -> {
                        if (!gameQueryService.sharesArtifactOrCreatureType(gameData, a, b)) {
                            throw new IllegalStateException(
                                    "Chosen permanents must share an artifact or creature type");
                        }
                    }
                    case SHARE_PERMANENT_TYPE -> {
                        if (!gameQueryService.sharesPermanentType(gameData, a, b)) {
                            throw new IllegalStateException("Chosen permanents must share a card type that is a permanent type");
                        }
                    }
                    case SHARE_CARD_TYPE -> {
                        if (!gameQueryService.sharesCardType(gameData, a, b)) {
                            throw new IllegalStateException("Chosen permanents must share a card type");
                        }
                    }
                    case CONTROLLED_BY_FIRST_TARGET,
                         CONTROLLED_BY_PLAYER_DAMAGED_BY_FIRST_TARGET_THIS_COMBAT,
                         ATTACHED_TO_FIRST_TARGET, BLOCKED_BY_FIRST_TARGET,
                         AT_MOST_TWO_CREATURES_AND_TWO_LANDS,
                         AT_MOST_TWO_CREATURES_AND_TWO_PLAYERS,
                         AT_MOST_ONE_ARTIFACT_ONE_CREATURE_AND_ONE_LAND,
                         AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_AND_ONE_PLANESWALKER,
                         AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_ONE_PLANESWALKER_AND_ONE_LAND,
                         AT_MOST_ONE_PER_CONTROLLER, ONE_PER_CONTROLLER_IF_ABLE, ONE_PER_OPPONENT, ONE_PER_OPPONENT_IF_ABLE,
                         ONE_PER_PLAYER, AT_MOST_ONE_INSTANT_AND_ONE_SORCERY, AT_MOST_ONE_CREATURE_AND_ONE_LAND,
                         DIFFERENT_MANA_VALUES, SAME_CREATURE_OR_LAND_TYPE_AS_FIRST_AURA_HOST, SINGLE_GRAVEYARD -> {
                        // Handled by early returns above.
                    }
                }
            }
        }
    }

    private void validateAggregateManaValueTargetGroups(GameData gameData, Card card,
                                                        List<UUID> targetIds,
                                                        List<TargetGroup> perPositionGroups,
                                                        UUID controllerId, int xValue) {
        for (int groupIndex = 0; groupIndex < card.getTargetGroups().size(); groupIndex++) {
            TargetGroup group = card.getTargetGroups().get(groupIndex);
            List<AggregateManaValueTargetEffect> aggregateEffects = card
                    .getEffectsBoundToTargetGroup(group.getIndex()).stream()
                    .filter(AggregateManaValueTargetEffect.class::isInstance)
                    .map(AggregateManaValueTargetEffect.class::cast)
                    .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT))
                    .toList();
            if (aggregateEffects.isEmpty()) {
                continue;
            }

            int limit = aggregateEffects.stream()
                    .mapToInt(effect -> aggregateManaValueLimit(gameData, effect, controllerId, xValue, card))
                    .min()
                    .orElse(-1);
            if (limit < 0) {
                continue;
            }

            int totalManaValue = 0;
            for (int i = 0; i < targetIds.size(); i++) {
                if (perPositionGroups.get(i).getIndex() != group.getIndex()) {
                    continue;
                }
                Permanent target = gameQueryService.findPermanentById(gameData, targetIds.get(i));
                if (target != null) {
                    totalManaValue += gameQueryService.getPermanentManaValue(gameData, target);
                }
            }
            if (totalManaValue > limit) {
                throw new IllegalStateException("The total mana value of the targets cannot exceed " + limit);
            }
        }
    }

    private int aggregateManaValueLimit(GameData gameData, AggregateManaValueTargetEffect effect,
                                        UUID controllerId, int xValue, Card sourceCard) {
        if (effect.dynamicMaxTotalManaValue() == null) {
            return effect.maxTotalManaValue();
        }
        return amountEvaluationService.evaluate(gameData, effect.dynamicMaxTotalManaValue(),
                AmountContext.forCasting(controllerId, xValue, sourceCard));
    }

    private void validateEqualToughness(GameData gameData, List<UUID> targetIds) {
        List<Permanent> targets = targetIds.stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .toList();
        if (targets.stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalStateException("Chosen creatures must have equal toughness");
        }
        if (targets.size() < 2) {
            return;
        }
        int toughness = gameQueryService.getEffectiveToughness(gameData, targets.getFirst());
        if (targets.stream().skip(1)
                .anyMatch(target -> gameQueryService.getEffectiveToughness(gameData, target) != toughness)) {
            throw new IllegalStateException("Chosen creatures must have equal toughness");
        }
    }

    private void validateAtMostOneInstantAndOneSorcery(GameData gameData, List<UUID> targetIds) {
        if (!fitsAtMostOneInstantAndOneSorcery(gameData, targetIds)) {
            throw new IllegalStateException("Must target at most one instant card and at most one sorcery card");
        }
    }

    /**
     * Whether the chosen graveyard cards fill at most one instant slot and one sorcery slot: a card that is both (a
     * split instant and sorcery card, CR 709.4) fills whichever slot is free, and one chosen twice fills both (Finale
     * of Promise's ruling).
     */
    public boolean fitsAtMostOneInstantAndOneSorcery(GameData gameData, List<UUID> targetIds) {
        int pureInstants = 0;
        int pureSorceries = 0;
        int duals = 0;
        for (UUID id : targetIds) {
            Card card = gameQueryService.findCardInGraveyardById(gameData, id);
            if (card == null) {
                continue;
            }
            boolean instant = card.hasType(CardType.INSTANT);
            boolean sorcery = card.hasType(CardType.SORCERY);
            if (instant && sorcery) {
                duals++;
            } else if (instant) {
                pureInstants++;
            } else if (sorcery) {
                pureSorceries++;
            } else {
                return false;
            }
        }
        if (pureInstants > 1 || pureSorceries > 1) {
            return false;
        }
        return duals <= (1 - pureInstants) + (1 - pureSorceries);
    }

    private void validateDifferentManaValues(GameData gameData, List<UUID> targetIds) {
        Set<Integer> manaValues = new HashSet<>();
        for (UUID targetId : targetIds) {
            Card card = gameQueryService.findCardInGraveyardById(gameData, targetId);
            if (card != null && !manaValues.add(gameData.manaValueOf(card))) {
                throw new IllegalStateException("Chosen cards must have different mana values");
            }
        }
    }

    private void validateAtMostOneCreatureAndOneLand(GameData gameData, List<UUID> targetIds) {
        if (!fitsAtMostOneCreatureAndOneLand(gameData, targetIds)) {
            throw new IllegalStateException("Must target at most one creature and at most one land");
        }
    }

    public boolean fitsAtMostOneCreatureAndOneLand(GameData gameData, List<UUID> targetIds) {
        int pureCreatures = 0;
        int pureLands = 0;
        int duals = 0;
        for (UUID id : targetIds) {
            Card card = gameQueryService.findCardInGraveyardById(gameData, id);
            if (card == null) {
                continue;
            }
            boolean creature = card.hasType(CardType.CREATURE);
            boolean land = card.hasType(CardType.LAND);
            if (creature && land) {
                duals++;
            } else if (creature) {
                pureCreatures++;
            } else if (land) {
                pureLands++;
            } else {
                return false;
            }
        }
        if (pureCreatures > 1 || pureLands > 1) {
            return false;
        }
        return duals <= (1 - pureCreatures) + (1 - pureLands);
    }

    private void validateSameCreatureOrLandTypeAsFirstAuraHost(GameData gameData, List<UUID> targetIds) {
        if (targetIds.size() < 2) {
            throw new IllegalStateException("Two targets are required");
        }
        Permanent aura = gameQueryService.findPermanentById(gameData, targetIds.getFirst());
        Permanent destination = gameQueryService.findPermanentById(gameData, targetIds.get(1));
        if (aura == null || destination == null || !aura.isAttached()) {
            throw new IllegalStateException("The Aura must still be attached to a permanent");
        }
        Permanent host = gameQueryService.findPermanentById(gameData, aura.getAttachedTo());
        if (host == null) {
            throw new IllegalStateException("The Aura's attached permanent no longer exists");
        }
        if (destination.getId().equals(host.getId())) {
            throw new IllegalStateException("The destination must be another permanent");
        }
        boolean sameCreatureType = gameQueryService.isCreature(gameData, host)
                && gameQueryService.isCreature(gameData, destination);
        boolean sameLandType = gameQueryService.isLand(gameData, host)
                && gameQueryService.isLand(gameData, destination);
        if (!sameCreatureType && !sameLandType) {
            throw new IllegalStateException("The destination must be another permanent of the Aura's host type");
        }
    }

    private void validateAtMostOnePerController(GameData gameData, List<UUID> targetIds) {
        Set<UUID> controllers = new HashSet<>();
        for (UUID targetId : targetIds) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, targetId);
            if (controllerId == null) {
                controllerId = gameQueryService.findGraveyardOwnerById(gameData, targetId);
            }
            if (controllerId != null && !controllers.add(controllerId)) {
                throw new IllegalStateException("May target at most one permanent per controller");
            }
        }
    }

    /**
     * "Up to two target creatures and up to two target lands" — each permanent consumes one target
     * slot; dual-typed permanents may be assigned to either quota.
     */
    private void validateAtMostTwoCreaturesAndTwoLands(GameData gameData, List<UUID> targetIds) {
        if (!fitsAtMostTwoCreaturesAndTwoLands(gameData, targetIds)) {
            throw new IllegalStateException(
                    "Must target at most two creatures and at most two lands");
        }
    }

    public boolean fitsAtMostTwoCreaturesAndTwoLands(GameData gameData, List<UUID> targetIds) {
        int pureCreatures = 0;
        int pureLands = 0;
        int duals = 0;
        Map<UUID, Integer> occurrences = new HashMap<>();
        for (UUID id : targetIds) {
            occurrences.merge(id, 1, Integer::sum);
        }
        for (Map.Entry<UUID, Integer> entry : occurrences.entrySet()) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, entry.getKey());
            if (permanent == null) {
                continue;
            }
            boolean creature = gameQueryService.isCreature(gameData, permanent);
            boolean land = gameQueryService.isLand(gameData, permanent);
            if (!creature && !land) {
                return false;
            }
            int chosenCount = entry.getValue();
            if (chosenCount > 2 || (chosenCount == 2 && !(creature && land))) {
                return false;
            }
            if (chosenCount == 2) {
                pureCreatures++;
                pureLands++;
            } else if (creature && land) {
                duals++;
            } else if (creature) {
                pureCreatures++;
            } else {
                pureLands++;
            }
        }
        if (pureCreatures > 2 || pureLands > 2) {
            return false;
        }
        return duals <= (2 - pureCreatures) + (2 - pureLands);
    }

    private void validateAtMostTwoCreaturesAndTwoPlayers(GameData gameData, List<UUID> targetIds) {
        if (!fitsAtMostTwoCreaturesAndTwoPlayers(gameData, targetIds)) {
            throw new IllegalStateException(
                    "Must target at most two creatures and at most two players");
        }
    }

    public boolean fitsAtMostTwoCreaturesAndTwoPlayers(GameData gameData, List<UUID> targetIds) {
        if (targetIds == null || targetIds.size() > 4) {
            return false;
        }

        int creatureCount = 0;
        int playerCount = 0;
        for (UUID targetId : targetIds) {
            if (gameData.playerIds.contains(targetId)) {
                playerCount++;
                continue;
            }
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target == null || !gameQueryService.isCreature(gameData, target)) {
                return false;
            }
            creatureCount++;
        }
        return creatureCount <= 2 && playerCount <= 2;
    }

    private void validateAtMostOneArtifactOneCreatureAndOneLand(GameData gameData, List<UUID> targetIds) {
        if (!fitsAtMostOneArtifactOneCreatureAndOneLand(gameData, targetIds)) {
            throw new IllegalStateException(
                    "Must target at most one artifact, at most one creature, and at most one land");
        }
    }

    public boolean fitsAtMostOneArtifactOneCreatureAndOneLand(GameData gameData, List<UUID> targetIds) {
        if (targetIds == null || targetIds.size() > 3) {
            return false;
        }
        List<Permanent> targets = new ArrayList<>(targetIds.size());
        for (UUID targetId : targetIds) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target == null) {
                return false;
            }
            targets.add(target);
        }
        return canAssignArtifactCreatureAndLandTargets(gameData, targets, 0, 0);
    }

    private boolean canAssignArtifactCreatureAndLandTargets(GameData gameData, List<Permanent> targets,
                                                            int targetIndex, int usedCategories) {
        if (targetIndex == targets.size()) {
            return true;
        }
        Permanent target = targets.get(targetIndex);
        boolean[] matches = {
                gameQueryService.isArtifact(gameData, target),
                gameQueryService.isCreature(gameData, target),
                gameQueryService.isLand(gameData, target)
        };
        for (int category = 0; category < matches.length; category++) {
            int categoryBit = 1 << category;
            if (matches[category] && (usedCategories & categoryBit) == 0
                    && canAssignArtifactCreatureAndLandTargets(
                    gameData, targets, targetIndex + 1, usedCategories | categoryBit)) {
                return true;
            }
        }
        return false;
    }

    private void validateAtMostOneArtifactCreatureEnchantmentAndPlaneswalker(
            GameData gameData, List<UUID> targetIds) {
        if (!fitsAtMostOneArtifactCreatureEnchantmentAndPlaneswalker(gameData, targetIds)) {
            throw new IllegalStateException(
                    "Must target at most one artifact, at most one creature, at most one enchantment, "
                            + "and at most one planeswalker");
        }
    }

    public boolean fitsAtMostOneArtifactCreatureEnchantmentAndPlaneswalker(
            GameData gameData, List<UUID> targetIds) {
        if (targetIds == null || targetIds.size() > 4) {
            return false;
        }
        List<Permanent> targets = new ArrayList<>(targetIds.size());
        for (UUID targetId : targetIds) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target == null) {
                return false;
            }
            targets.add(target);
        }
        return canAssignArtifactCreatureEnchantmentAndPlaneswalkerTargets(gameData, targets, 0, 0);
    }

    private boolean canAssignArtifactCreatureEnchantmentAndPlaneswalkerTargets(
            GameData gameData, List<Permanent> targets, int targetIndex, int usedCategories) {
        if (targetIndex == targets.size()) {
            return true;
        }
        Permanent target = targets.get(targetIndex);
        boolean[] matches = {
                gameQueryService.isArtifact(gameData, target),
                gameQueryService.isCreature(gameData, target),
                gameQueryService.isEnchantment(gameData, target),
                gameQueryService.isPlaneswalker(gameData, target)
        };
        for (int category = 0; category < matches.length; category++) {
            int categoryBit = 1 << category;
            if (matches[category] && (usedCategories & categoryBit) == 0
                    && canAssignArtifactCreatureEnchantmentAndPlaneswalkerTargets(
                    gameData, targets, targetIndex + 1, usedCategories | categoryBit)) {
                return true;
            }
        }
        return false;
    }

    private void validateAtMostOneArtifactCreatureEnchantmentPlaneswalkerAndLand(
            GameData gameData, List<UUID> targetIds) {
        if (!fitsAtMostOneArtifactCreatureEnchantmentPlaneswalkerAndLand(gameData, targetIds)) {
            throw new IllegalStateException(
                    "Must target at most one artifact, at most one creature, at most one enchantment, "
                            + "at most one planeswalker, and at most one land");
        }
    }

    public boolean fitsAtMostOneArtifactCreatureEnchantmentPlaneswalkerAndLand(
            GameData gameData, List<UUID> targetIds) {
        if (targetIds == null || targetIds.size() > 5) {
            return false;
        }
        List<Permanent> targets = new ArrayList<>(targetIds.size());
        for (UUID targetId : targetIds) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target == null) {
                return false;
            }
            targets.add(target);
        }
        return canAssignArtifactCreatureEnchantmentPlaneswalkerAndLandTargets(
                gameData, targets, 0, 0);
    }

    private boolean canAssignArtifactCreatureEnchantmentPlaneswalkerAndLandTargets(
            GameData gameData, List<Permanent> targets, int targetIndex, int usedCategories) {
        if (targetIndex == targets.size()) {
            return true;
        }
        Permanent target = targets.get(targetIndex);
        boolean[] matches = {
                gameQueryService.isArtifact(gameData, target),
                gameQueryService.isCreature(gameData, target),
                gameQueryService.isEnchantment(gameData, target),
                gameQueryService.isPlaneswalker(gameData, target),
                gameQueryService.isLand(gameData, target)
        };
        for (int category = 0; category < matches.length; category++) {
            int categoryBit = 1 << category;
            if (matches[category] && (usedCategories & categoryBit) == 0
                    && canAssignArtifactCreatureEnchantmentPlaneswalkerAndLandTargets(
                    gameData, targets, targetIndex + 1, usedCategories | categoryBit)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Every target after the first must be a permanent controlled by the first target — the first
     * target itself when it is a player, otherwise the controller of that permanent
     * (Chandra, Pyromaster +1).
     */
    private void validateControlledByFirstTarget(GameData gameData, List<UUID> targetIds) {
        if (targetIds.size() < 2) {
            return;
        }
        UUID firstTargetId = targetIds.getFirst();
        UUID requiredControllerId = gameData.playerIds.contains(firstTargetId)
                ? firstTargetId
                : gameQueryService.findPermanentController(gameData, firstTargetId);
        for (int i = 1; i < targetIds.size(); i++) {
            UUID controllerOfTarget = gameQueryService.findPermanentController(gameData, targetIds.get(i));
            if (controllerOfTarget == null) {
                controllerOfTarget = gameQueryService.findGraveyardOwnerById(gameData, targetIds.get(i));
            }
            if (!java.util.Objects.equals(requiredControllerId, controllerOfTarget)) {
                throw new IllegalStateException(
                        "Target must be controlled by the player or planeswalker's controller you targeted");
            }
        }
    }

    private void validateControlledByPlayerDamagedByFirstTargetThisCombat(
            GameData gameData, List<UUID> targetIds) {
        if (targetIds.size() < 2) {
            return;
        }
        Set<UUID> damagedPlayerIds = gameData.combatDamageToPlayersThisCombat
                .getOrDefault(targetIds.getFirst(), Set.of());
        for (int i = 1; i < targetIds.size(); i++) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, targetIds.get(i));
            if (!damagedPlayerIds.contains(controllerId)) {
                throw new IllegalStateException(
                        "Target must be controlled by a player dealt combat damage by the first target this combat");
            }
        }
    }

    private UUID controllerForMultiTargetConstraint(GameData gameData, UUID targetId) {
        if (gameData.playerIds.contains(targetId)) {
            return targetId;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, targetId);
        return controllerId != null ? controllerId : gameQueryService.findGraveyardOwnerById(gameData, targetId);
    }

    /**
     * The card-level multi-target constraint of a Saga is written for its single-group chapter; a
     * chapter with several target groups (each group picks its own targets) is not bound by it.
     */
    private boolean sagaChapterIgnoresCardTargetConstraint(StackEntry entry) {
        Card card = entry.getCard();
        List<CardEffect> effects = entry.getEffectsToResolve();
        if (card == null || effects == null || effects.isEmpty()) {
            return false;
        }
        for (int chapter = 1; chapter <= card.getSagaFinalChapter(); chapter++) {
            if (card.getTriggerEffects(Triggers.chapter(chapter)).equals(effects)) {
                return card.getSagaChapterTargetGroups(chapter).size() > 1;
            }
        }
        return false;
    }

    private MultiTargetConstraint multiTargetConstraintForResolution(StackEntry entry) {
        if (entry.getMultiTargetConstraint() != null) {
            return entry.getMultiTargetConstraint();
        }
        return entry.getCard() == null ? null : entry.getCard().getMultiTargetConstraint();
    }

    /**
     * Whether the targets still legal on resolution all have the same toughness. Equal toughness is transitive, so
     * each is compared with the first.
     */
    private boolean legalTargetsShareToughness(GameData gameData, List<UUID> targetIds, boolean[] targetLegal) {
        int legalCount = 0;
        for (int i = 0; i < targetIds.size(); i++) {
            if (targetLegal[i]) {
                legalCount++;
            }
        }
        if (legalCount < 2) {
            return true;
        }
        Integer toughness = null;
        for (int i = 0; i < targetIds.size(); i++) {
            if (!targetLegal[i]) {
                continue;
            }
            Permanent target = gameQueryService.findPermanentById(gameData, targetIds.get(i));
            if (target == null) {
                return false;
            }
            int targetToughness = gameQueryService.getEffectiveToughness(gameData, target);
            if (toughness == null) {
                toughness = targetToughness;
            } else if (targetToughness != toughness) {
                return false;
            }
        }
        return true;
    }

    private void validateAttachedToFirstTarget(GameData gameData, List<UUID> targetIds) {
        if (targetIds.size() < 2) {
            return;
        }
        Permanent firstTarget = gameQueryService.findPermanentById(gameData, targetIds.getFirst());
        for (int i = 1; i < targetIds.size(); i++) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetIds.get(i));
            if (firstTarget == null || target == null
                    || !firstTarget.getId().equals(target.getAttachedTo())) {
                throw new IllegalStateException("Target must be attached to the first target");
            }
        }
    }

    private void validateBlockedByFirstTarget(GameData gameData, List<UUID> targetIds) {
        if (targetIds.size() < 2) {
            return;
        }
        Set<UUID> blockedIds = BlockHistory.attackersBlockedBy(gameData.turnHistory(), targetIds.getFirst());
        for (int i = 1; i < targetIds.size(); i++) {
            if (!blockedIds.contains(targetIds.get(i))) {
                throw new IllegalStateException(
                        "Target must have been blocked by the first target this turn");
            }
        }
    }

    /**
     * Rechecks the entry's targets as it resolves. Each target's legality checks are layered queries, so the
     * recheck shares one query scope; what it writes (the entry's illegal-target marks, a dropped primary target)
     * is read by neither the layered board nor the static-bonus assembly.
     */
    public boolean isTargetIllegalOnResolution(GameData gameData, StackEntry entry) {
        return gameQueryService.withQueryScope(gameData, () -> isTargetIllegalOnResolutionInScope(gameData, entry));
    }

    private boolean isTargetIllegalOnResolutionInScope(GameData gameData, StackEntry entry) {
        if (entry.isNonTargeting()) {
            return false;
        }
        dropReturnedTargetCards(gameData, entry);

        // A multi-target restriction between chosen permanents must still hold when the spell resolves
        // (CR 608.2b). Rivals' Duel: no shared creature type. Run Away Together: different controllers.
        // Only targets still on the battlefield are compared here.
        if (entry.getCard() != null) {
            MultiTargetConstraint constraint = sagaChapterIgnoresCardTargetConstraint(entry)
                    ? null : entry.getCard().getMultiTargetConstraint();
            if (constraint == MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER) {
                // A target that already left the battlefield is compared by the controller it had as
                // it left (last known information), so it can still make its partner illegal.
                List<UUID> controllers = new java.util.ArrayList<>();
                for (UUID id : entry.getDeclaredTargetIds()) {
                    Permanent present = gameQueryService.findPermanentById(gameData, id);
                    UUID controllerId = present != null
                            ? gameQueryService.findPermanentController(gameData, id)
                            : entry.getRemovedPermanentControllers().get(id);
                    if (controllerId != null) {
                        controllers.add(controllerId);
                    }
                }
                if (controllers.size() != new java.util.HashSet<>(controllers).size()) {
                    return true;
                }
            } else if (constraint == MultiTargetConstraint.SHARE_NO_CREATURE_TYPES) {
                List<Permanent> present = entry.getDeclaredTargetIds().stream()
                        .map(id -> gameQueryService.findPermanentById(gameData, id))
                        .filter(java.util.Objects::nonNull)
                        .toList();
                for (int i = 0; i < present.size(); i++) {
                    for (int j = i + 1; j < present.size(); j++) {
                        if (gameQueryService.shareCreatureType(gameData, present.get(i), present.get(j))) {
                            return true;
                        }
                    }
                }
            }
        }

        if (entry.getTargetId() == null && entry.getTargetIds().isEmpty()
                && !entry.getTargetCardIds().isEmpty()) {
            List<UUID> legalCardIds = entry.getTargetCardIds().stream()
                    .filter(id -> isTargetCardLegalOnResolution(gameData, entry, id))
                    .toList();
            // "With total power 10 or less" is a relation between the targets: once the powers of those still legal
            // add up to more, every one of them is illegal (Nethroi's and Reunion of the House's rulings).
            CardSubject.TargetGraveyardCards targets = EffectResolution.targetGraveyardCards(
                    entry.getEffectsToResolve());
            return legalCardIds.isEmpty() || targets != null && targets.maxTotalPower() != null
                    && totalGraveyardCardPower(gameData, legalCardIds) > targets.maxTotalPower();
        }

        // CR 608.2b requires every target occurrence to be checked again. Keep illegal flat-list
        // positions masked on the entry so a spell with at least one legal target can resolve
        // without its handlers affecting the illegal targets or shifting later target groups.
        List<UUID> declaredTargetIds = entry.getDeclaredTargetIds();
        if (!declaredTargetIds.isEmpty()) {
            List<TargetFilter> targetFilters = targetFiltersForDeclaredPositions(
                    gameData, entry, declaredTargetIds.size());
            boolean[] targetLegal = new boolean[declaredTargetIds.size()];
            UUID primaryTargetId = entry.getTargetId();
            boolean hasPrimaryTarget = primaryTargetId != null;
            boolean primaryTargetLegal = hasPrimaryTarget
                    && isPrimaryTargetLegalOnResolution(gameData, entry, primaryTargetId);
            if (hasPrimaryTarget && !primaryTargetLegal) {
                entry.setTargetId(null);
            }

            boolean secondaryTargetsAreOnStack = entry.getTargetZone() == Zone.STACK && !hasPrimaryTarget;
            boolean anySecondaryTargetLegal = false;
            for (int i = 0; i < declaredTargetIds.size(); i++) {
                UUID targetId = declaredTargetIds.get(i);
                TargetFilter targetFilter = targetFilters.get(i);
                List<CardEffect> exiledTargetEffects = exiledCardTargetEffectsForDeclaredPosition(
                        gameData, entry, i);
                boolean legal;
                if (isReturnedToItsZone(gameData, entry, targetId)) {
                    legal = false;
                } else if (targetFilter instanceof ExiledCardPredicateTargetFilter exiledFilter) {
                    ExiledCardEntry exiled = gameData.findExiledCard(targetId);
                    legal = exiled != null && !exiled.faceDown()
                            && (exiledFilter.predicate() == null
                            || predicateEvaluationService.matchesCardPredicate(
                            exiled.card(), exiledFilter.predicate(), entry.getCard().getId(), gameData,
                            exiled.ownerId(), entry.getSourcePermanentId(),
                            entry.getTriggeringPermanentPowerAtTrigger(), entry.getXValue(), null, null,
                            entry.getGainLink()))
                            && !exiledTargetEffects.isEmpty()
                            && isExiledCardLegalOnResolution(gameData, entry, targetId, exiledTargetEffects);
                } else if (!exiledTargetEffects.isEmpty()
                        && exileTargetExists(gameData, entry, targetId)) {
                    legal = isExiledCardLegalOnResolution(gameData, entry, targetId, exiledTargetEffects);
                } else if (!exiledTargetEffects.isEmpty()
                        && exiledTargetEffects.stream().noneMatch(effect ->
                        effect.targetSpec().admits(TargetPredicate.Kind.PLAYER)
                                || effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT)
                                || effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD)
                                || effect.targetSpec().admits(TargetPredicate.Kind.SPELL))) {
                    legal = false;
                } else if (targetFilter instanceof GraveyardCardPredicateTargetFilter graveyardFilter) {
                    // A graveyard target group's positions live in a graveyard, not on the battlefield
                    // (Spelltwine). It stays legal as long as the card is still in a graveyard and can be targeted.
                    Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, targetId);
                    UUID graveyardOwnerId = graveyardCard == null
                            ? null : gameQueryService.findGraveyardOwnerById(gameData, targetId);
                    legal = graveyardCard != null && gameQueryService.canGraveyardCardsBeTargeted(gameData)
                            && !gameQueryService.isLandCardTargetRestricted(
                            gameData, graveyardCard, entry.getControllerId()) && switch (graveyardFilter.scope()) {
                        case CONTROLLERS_GRAVEYARD -> entry.getControllerId().equals(graveyardOwnerId);
                        case OPPONENT_GRAVEYARD -> !entry.getControllerId().equals(graveyardOwnerId);
                        case ALL_GRAVEYARDS -> true;
                    };
                    if (legal && graveyardFilter.predicate() != null) {
                        if (graveyardFilter.predicate() instanceof CardColorPredicate colorPredicate) {
                            legal = gameQueryService.getEffectiveCardColors(gameData, graveyardCard)
                                    .contains(colorPredicate.color());
                        } else {
                            legal = predicateEvaluationService.matchesCardPredicate(
                                    graveyardCard, graveyardFilter.predicate(), entry.getCard().getId(), gameData,
                                    graveyardCard.getOwnerId(), null, null, null, null, null, entry.getGainLink());
                        }
                    }
                } else if (targetFilter == null && entry.getTargetCardIds().contains(targetId)) {
                    // Modal graveyard effects can store the same target in both lists without
                    // declaring a target group. Recheck it as a card, not a battlefield target.
                    legal = isTargetCardLegalOnResolution(gameData, entry, targetId);
                } else if ((secondaryTargetsAreOnStack
                        || declaredTargetPositionTargetsSpell(gameData, entry, i))
                        && (isSpellOnStack(gameData, targetId)
                        || filterAdmitsAbilityTarget(
                                targetFilterForCast(targetFilter, entry.isKicked(), entry.isGiftPromised(),
                                        entry.isTeamworkCostPaid()),
                                false))) {
                    TargetFilter effectiveTargetFilter = targetFilterForCast(
                            targetFilter, entry.isKicked(), entry.isGiftPromised(), entry.isTeamworkCostPaid());
                    if (effectiveTargetFilter instanceof PermanentPredicateTargetFilter
                            || effectiveTargetFilter instanceof ControlledPermanentPredicateTargetFilter
                            || effectiveTargetFilter instanceof OwnedPermanentPredicateTargetFilter) {
                        effectiveTargetFilter = null;
                    }
                    legal = checkSpellTargetOnStack(gameData, targetId, effectiveTargetFilter,
                            entry.getControllerId(), entry.getSourcePermanentSnapshot(), entry.getXValue(), false,
                            entry.getGainLink())
                            .isEmpty();
                } else {
                    legal = isBattlefieldTargetLegalOnResolution(gameData, entry, targetId, targetFilter)
                            && assignmentTargetMatchesRestriction(gameData, entry, targetId);
                }
                if (legal) {
                    targetLegal[i] = true;
                } else {
                    entry.markTargetIllegal(i);
                }
            }

            for (int i = 0; i < declaredTargetIds.size(); i++) {
                UUID controllerAtCast = entry.getTargetControllersAtCast().get(declaredTargetIds.get(i));
                if (targetLegal[i] && controllerAtCast != null && !controllerAtCast.equals(
                        gameQueryService.findPermanentController(gameData, declaredTargetIds.get(i)))) {
                    targetLegal[i] = false;
                    entry.markTargetIllegal(i);
                }
            }

            MultiTargetConstraint multiTargetConstraint = multiTargetConstraintForResolution(entry);
            if (multiTargetConstraint == MultiTargetConstraint.ATTACHED_TO_FIRST_TARGET) {
                Permanent firstTarget = declaredTargetIds.isEmpty()
                        ? null
                        : gameQueryService.findPermanentById(gameData, declaredTargetIds.getFirst());
                for (int i = 1; i < declaredTargetIds.size(); i++) {
                    Permanent target = gameQueryService.findPermanentById(gameData, declaredTargetIds.get(i));
                    if (targetLegal[i] && (!targetLegal[0] || firstTarget == null
                            || !firstTarget.getId().equals(target.getAttachedTo()))) {
                        targetLegal[i] = false;
                        entry.markTargetIllegal(i);
                    }
                }
            }
            if (multiTargetConstraint == MultiTargetConstraint.BLOCKED_BY_FIRST_TARGET) {
                UUID firstTargetId = declaredTargetIds.isEmpty() ? null : declaredTargetIds.getFirst();
                Set<UUID> blockedIds = firstTargetId == null
                        ? Set.of()
                        : BlockHistory.attackersBlockedBy(gameData.turnHistory(), firstTargetId);
                for (int i = 1; i < declaredTargetIds.size(); i++) {
                    if (targetLegal[i] && (!targetLegal[0] || !blockedIds.contains(declaredTargetIds.get(i)))) {
                        targetLegal[i] = false;
                        entry.markTargetIllegal(i);
                    }
                }
            }
            if (multiTargetConstraint == MultiTargetConstraint.SHARE_TOUGHNESS) {
                if (!legalTargetsShareToughness(gameData, declaredTargetIds, targetLegal)) {
                    for (int i = 0; i < targetLegal.length; i++) {
                        if (targetLegal[i]) {
                            targetLegal[i] = false;
                            entry.markTargetIllegal(i);
                        }
                    }
                }
            }
            if (multiTargetConstraint == MultiTargetConstraint.SHARE_CREATURE_TYPES) {
                // "Share a creature type" is a relation between the targets: when the ones still
                // around no longer share one, none of them satisfies it and all are illegal. A target
                // that has left still counts with the creature types it had when it left, so a
                // surviving target must share one of them (Secret Tunnel ruling, TLA).
                boolean sharesType = true;
                for (int i = 0; i < declaredTargetIds.size() && sharesType; i++) {
                    for (int j = i + 1; j < declaredTargetIds.size() && sharesType; j++) {
                        Permanent a = gameQueryService.findPermanentById(gameData, declaredTargetIds.get(i));
                        Permanent b = gameQueryService.findPermanentById(gameData, declaredTargetIds.get(j));
                        boolean aParticipates = targetLegal[i] || a == null;
                        boolean bParticipates = targetLegal[j] || b == null;
                        if (!aParticipates || !bParticipates || (!targetLegal[i] && !targetLegal[j])) {
                            continue;
                        }
                        if (a != null && b != null) {
                            sharesType = gameQueryService.shareCreatureType(gameData, a, b);
                        } else if (a != null) {
                            Card departed = entry.lastKnownPermanentCard(declaredTargetIds.get(j));
                            sharesType = departed == null || gameQueryService.shareCreatureType(gameData, a, departed);
                        } else if (b != null) {
                            Card departed = entry.lastKnownPermanentCard(declaredTargetIds.get(i));
                            sharesType = departed == null || gameQueryService.shareCreatureType(gameData, b, departed);
                        }
                    }
                }
                if (!sharesType) {
                    for (int i = 0; i < targetLegal.length; i++) {
                        if (targetLegal[i]) {
                            targetLegal[i] = false;
                            entry.markTargetIllegal(i);
                        }
                    }
                }
            }
            if (multiTargetConstraint == MultiTargetConstraint.CONTROLLED_BY_FIRST_TARGET
                    && targetLegal.length > 0) {
                if (gameData.playerIds.contains(declaredTargetIds.getFirst())) {
                    // A targeted player anchors "that player": only a permanent that has since
                    // changed controllers becomes illegal, the player stays a legal target.
                    UUID requiredControllerId = declaredTargetIds.getFirst();
                    for (int i = 0; i < declaredTargetIds.size(); i++) {
                        UUID targetControllerId = controllerForMultiTargetConstraint(gameData, declaredTargetIds.get(i));
                        if (targetLegal[i] && !java.util.Objects.equals(requiredControllerId, targetControllerId)) {
                            targetLegal[i] = false;
                            entry.markTargetIllegal(i);
                        }
                    }
                } else if (targetFilters.getFirst() instanceof AnyTargetPredicateTargetFilter
                        && gameQueryService.findPermanentById(gameData, declaredTargetIds.getFirst()) != null) {
                    // A first target declared as "target player or planeswalker" anchors "that player or that
                    // planeswalker's controller": a targeted planeswalker's controller is the one the later targets
                    // must match, so only a later target whose controller differs becomes illegal and the
                    // planeswalker is still dealt its damage (Searing Blaze's ruling: "if either target is illegal by
                    // the time Searing Blaze resolves, it still deals damage to the other target"). Once the
                    // planeswalker has left, the targets still legal only have to share a controller, below.
                    UUID requiredControllerId = gameQueryService.findPermanentController(
                            gameData, declaredTargetIds.getFirst());
                    for (int i = 1; i < declaredTargetIds.size(); i++) {
                        UUID targetControllerId = controllerForMultiTargetConstraint(gameData, declaredTargetIds.get(i));
                        if (targetLegal[i] && !java.util.Objects.equals(requiredControllerId, targetControllerId)) {
                            targetLegal[i] = false;
                            entry.markTargetIllegal(i);
                        }
                    }
                } else {
                    // "Target creatures controlled by the same player" is a relation between the
                    // targets: when the ones still around no longer share a controller, none of them
                    // satisfies it and all are illegal (Cannibalize, Barrin's Spite).
                    Set<UUID> legalTargetControllers = new HashSet<>();
                    for (int i = 0; i < declaredTargetIds.size(); i++) {
                        if (targetLegal[i]) {
                            legalTargetControllers.add(
                                    controllerForMultiTargetConstraint(gameData, declaredTargetIds.get(i)));
                        }
                    }
                    if (legalTargetControllers.size() > 1) {
                        for (int i = 0; i < declaredTargetIds.size(); i++) {
                            if (targetLegal[i]) {
                                targetLegal[i] = false;
                                entry.markTargetIllegal(i);
                            }
                        }
                    }
                }
            }
            if (multiTargetConstraint
                    == MultiTargetConstraint.CONTROLLED_BY_PLAYER_DAMAGED_BY_FIRST_TARGET_THIS_COMBAT
                    && targetLegal.length > 0) {
                Set<UUID> damagedPlayerIds = gameData.combatDamageToPlayersThisCombat
                        .getOrDefault(declaredTargetIds.getFirst(), Set.of());
                for (int i = 1; i < declaredTargetIds.size(); i++) {
                    UUID controllerId = gameQueryService.findPermanentController(gameData, declaredTargetIds.get(i));
                    if (targetLegal[i] && (!targetLegal[0] || !damagedPlayerIds.contains(controllerId))) {
                        targetLegal[i] = false;
                        entry.markTargetIllegal(i);
                    }
                }
            }
            for (boolean legal : targetLegal) {
                anySecondaryTargetLegal |= legal;
            }

            boolean anyGraveyardCardTargetLegal = entry.getTargetCardIds().stream()
                    .filter(id -> !declaredTargetIds.contains(id))
                    .anyMatch(id -> isTargetCardLegalOnResolution(gameData, entry, id));
            return !primaryTargetLegal && !anySecondaryTargetLegal && !anyGraveyardCardTargetLegal;
        }

        // Multi-spell targeting: spell targets multiple distinct spells on the stack (e.g.
        // Choreographed Sparks' "both" mode). Per MTG CR 608.2b: fizzles only when ALL of the
        // targeted spells have left the stack; each still-legal target is handled per-effect.
        if (entry.getTargetId() == null && entry.getTargetZone() == Zone.STACK
                && !entry.getTargetIds().isEmpty()) {
            boolean anyStillOnStack = entry.getTargetIds().stream()
                    .anyMatch(id -> gameData.stack.stream().anyMatch(se -> se.isIdentifiedBy(id)));
            return !anyStillOnStack;
        }

        // Multi-zone targeting: spell targets both a spell on the stack and permanent(s)
        // (e.g. Lost in the Mist). Per MTG CR 608.2b: fizzles only when ALL targets become illegal.
        if (entry.getTargetId() != null && entry.getTargetZone() == Zone.STACK
                && !entry.getTargetIds().isEmpty()) {
            boolean spellTargetLegal = gameData.stack.stream()
                    .anyMatch(se -> se.isIdentifiedBy(entry.getTargetId()));
            boolean anyPermanentTargetLegal = entry.getTargetIds().stream()
                    .anyMatch(id -> gameQueryService.findPermanentById(gameData, id) != null
                            || gameData.playerIds.contains(id));
            return !spellTargetLegal && !anyPermanentTargetLegal;
        }

        boolean targetFizzled = false;
        if (entry.getTargetId() != null) {
            if (entry.getTargetZone() == Zone.EXILE) {
                targetFizzled = !exileTargetExists(gameData, entry, entry.getTargetId());
                if (!targetFizzled) {
                    List<CardEffect> exileTargetEffects = entry.getEffectsToResolve().stream()
                            .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.EXILED_CARD))
                            .toList();
                    targetFizzled = targetValidationService.checkEffectTargets(
                            exileTargetEffects,
                            new TargetValidationContext(gameData, entry.getTargetId(), Zone.EXILE,
                                    entry.getCard(), entry.getXValue(), entry.getControllerId(),
                                    entry.getSourcePermanentSnapshot(), entry.getSourcePermanentId(),
                                    entry.getTriggeringPermanentPowerAtTrigger())
                                    .withTriggeringPlayerId(entry.getTriggeringPlayerId())
                                    .withStepResults(entry.getResolutionResults()).withGainLink(entry.getGainLink()),
                            entry.isTeamworkCostPaid()).isPresent();
                }
            } else if (entry.getTargetZone() == Zone.GRAVEYARD) {
                targetFizzled = gameQueryService.findCardInGraveyardById(gameData, entry.getTargetId()) == null
                        || isReturnedToItsZone(gameData, entry, entry.getTargetId());
                if (!targetFizzled) {
                    List<CardEffect> graveyardTargetEffects = entry.getEffectsToResolve().stream()
                            .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD))
                            .toList();
                    targetFizzled = targetValidationService.checkEffectTargets(
                            graveyardTargetEffects,
                            new TargetValidationContext(gameData, entry.getTargetId(), Zone.GRAVEYARD,
                                    entry.getCard(), entry.getXValue(), entry.getControllerId(),
                                    entry.getSourcePermanentSnapshot(), entry.getSourcePermanentId(),
                                    entry.getTriggeringPermanentPowerAtTrigger(), defendingPlayerId(gameData, entry))
                                    .withEventValue(eventValueOf(entry))
                                    .withGainLink(entry.getGainLink()), entry.isTeamworkCostPaid()).isPresent();
                }
            } else if (entry.getTargetZone() == Zone.HAND) {
                targetFizzled = !isHandTargetLegalOnResolution(gameData, entry, entry.getTargetId());
            } else if (entry.getTargetZone() == Zone.STACK) {
                targetFizzled = !isPrimaryTargetLegalOnResolution(gameData, entry, entry.getTargetId());
            } else {
                Permanent targetPerm = gameQueryService.findPermanentById(gameData, entry.getTargetId());
                if (targetPerm == null && !gameData.playerIds.contains(entry.getTargetId())) {
                    targetFizzled = true;
                } else if (targetPerm == null && gameData.playerIds.contains(entry.getTargetId())) {
                    // Player target: check hexproof/shroud at resolution time
                    if (isBlockedByPeaceTalksForEntry(gameData, entry)) {
                        targetFizzled = true;
                    } else {
                    String playerReason = checkPlayerUntargetableReason(
                            gameData, entry.getTargetId(), entry.getControllerId(), entry.getCard(),
                            entryProtectionSource(gameData, entry));
                    if (playerReason != null) {
                        targetFizzled = true;
                    }
                    if (!targetFizzled) {
                        targetFizzled = !isBattlefieldTargetLegalOnResolution(gameData, entry,
                                entry.getTargetId(), primaryTargetFilter(gameData, entry));
                    }
                    }
                } else if (targetPerm != null) {
                    targetFizzled = untargetableReason(gameData, targetPerm, entry.getControllerId()) != null
                            || violatesOpponentChosenTargetControl(gameData, entry, entry.getTargetId());
                    if (!targetFizzled && isBlockedByPeaceTalksForEntry(gameData, entry)) {
                        targetFizzled = true;
                    }
                    if (!targetFizzled
                            && (entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY || entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY)) {
                        targetFizzled = isBlockedByAbilityTargetingRestriction(
                                gameData, targetPerm, entry.getControllerId(), entry.getCard(),
                                entry.getSourcePermanentId());
                    }
                    if (!targetFizzled) {
                        targetFizzled = isSpellProtected(gameData, targetPerm, entry);
                    }
                    if (!targetFizzled
                            && (entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                            || entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY)) {
                        targetFizzled = isProtectedFromSource(gameData, targetPerm, entry);
                    }
                    if (!targetFizzled) {
                        targetFizzled = isHexproofFromColorBlocked(gameData, targetPerm, entry);
                    }
                    if (!targetFizzled) {
                        targetFizzled = isNonColorSourceRestricted(gameData, targetPerm, entry);
                    }
                    if (!targetFizzled) {
                        // A triggered ability falls back to the card-level target filter only when one
                        // of its effects is actually bound to that declared target group. Otherwise the
                        // filter belongs to a different ability of the same card (e.g. Soulstinger's
                        // ETB "target creature you control") and must not fizzle this trigger, whose
                        // own effect targets any creature. Cast spells / activated abilities are
                        // unaffected — their effects are always bound to their target group.
                        TargetFilter effectiveTargetFilter = primaryTargetFilter(gameData, entry);
                        effectiveTargetFilter = targetFilterForCast(
                                effectiveTargetFilter, entry.isKicked(), entry.isGiftPromised(),
                                entry.isTeamworkCostPaid());
                        if (effectiveTargetFilter != null) {
                            try {
                                predicateEvaluationService.validateTargetFilter(effectiveTargetFilter, targetPerm,
                                filterContext(gameData,
                                                entry.getCard() != null ? entry.getCard().getId() : null,
                                                entry.getControllerId(), defendingPlayerId(gameData, entry))
                                                .withXValue(entry.getXValue())
                                                .withEventValue(eventValueOf(entry))
                                                .withSourcePermanentSnapshot(entry.getSourcePermanentSnapshot())
                                                .withTriggeringPermanentId(entry.getTriggeringPermanentId())
                                                .withTriggeringPlayerId(entry.getTriggeringPlayerId())
                                                .withActivatedAbilitySource(
                                                        entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY)
                                                .withMadness(entry.isMadness())
                                                .withGainLink(entry.getGainLink()));
                            } catch (IllegalStateException e) {
                                targetFizzled = true;
                            }
                        }
                        if (!targetFizzled && entry.getTargetCardIds().isEmpty()
                                && targetValidationService.checkEffectTargets(
                                entry.getEffectsToResolve(),
                                new TargetValidationContext(gameData, entry.getTargetId(), entry.getTargetZone(),
                                        castFaceCard(entry), entry.getXValue(), entry.getControllerId(),
                                        entry.getSourcePermanentSnapshot(), false, entry.getSourcePermanentId(),
                                        entry.getTriggeringPermanentPowerAtTrigger(), defendingPlayerId(gameData, entry),
                                        entry.getTriggeringPermanentId())
                                        .withTriggeringPlayerId(entry.getTriggeringPlayerId())
                                        .withEventValue(eventValueOf(entry)).withGainLink(entry.getGainLink()),
                                        entry.isTeamworkCostPaid()).isPresent()) {
                            targetFizzled = true;
                        }
                    }
                }
            }
        }

        // Multi-target spell with both targetId and targetIds (e.g., kicked spells with additional targets).
        // Per MTG CR 608.2b: fizzle only when ALL targets become illegal.
        if (targetFizzled && entry.getTargetId() != null && !entry.getTargetIds().isEmpty()) {
            boolean anySecondaryTargetLegal = entry.getTargetIds().stream()
                    .anyMatch(id -> gameQueryService.findPermanentById(gameData, id) != null
                            || gameData.playerIds.contains(id));
            if (anySecondaryTargetLegal) {
                targetFizzled = false;
            }
        }

        // Battlefield primary target alongside graveyard-card targets (Spurnmage Advocate): CR 608.2b only
        // fizzles the ability when every target is illegal, so an illegal primary is just masked off.
        if (targetFizzled && entry.getTargetId() != null && entry.getTargetZone() == null
                && !entry.getTargetCardIds().isEmpty()
                && entry.getTargetCardIds().stream().anyMatch(id -> isTargetCardLegalOnResolution(gameData, entry, id))) {
            entry.setTargetId(null);
            targetFizzled = false;
        }

        if (!targetFizzled) {
            boolean allSecondaryGone = allTargetsGone(entry.getTargetIds(),
                    id -> gameQueryService.findPermanentById(gameData, id) != null || gameData.playerIds.contains(id));
            // If targetId is still valid, don't fizzle just because targetIds are gone
            if (allSecondaryGone && entry.getTargetId() != null) {
                Permanent primaryTarget = gameQueryService.findPermanentById(gameData, entry.getTargetId());
                boolean primaryStillLegal = primaryTarget != null || gameData.playerIds.contains(entry.getTargetId());
                // Also check graveyard for graveyard-zone primary targets (e.g. Yawgmoth's Vile Offering)
                if (!primaryStillLegal && entry.getTargetZone() == Zone.GRAVEYARD) {
                    primaryStillLegal = gameQueryService.findCardInGraveyardById(gameData, entry.getTargetId()) != null;
                }
                targetFizzled = !primaryStillLegal;
            } else if (entry.getTargetCardIds().isEmpty()) {
                targetFizzled = allSecondaryGone;
            }
        }

        if (!targetFizzled && entry.getTargetId() == null && entry.getTargetIds().isEmpty()) {
            targetFizzled = allTargetsGone(entry.getTargetCardIds(),
                    id -> isTargetCardLegalOnResolution(gameData, entry, id));
        }

        return targetFizzled;
    }

    private boolean isExiledCardLegalOnResolution(GameData gameData, StackEntry entry, UUID targetId,
                                                   List<CardEffect> exiledTargetEffects) {
        return targetValidationService.checkEffectTargets(
                exiledTargetEffects,
                new TargetValidationContext(gameData, targetId, Zone.EXILE,
                        entry.getCard(), entry.getXValue(), entry.getControllerId(),
                        entry.getSourcePermanentSnapshot(), entry.getSourcePermanentId(),
                        entry.getTriggeringPermanentPowerAtTrigger())
                        .withTriggeringPlayerId(entry.getTriggeringPlayerId())
                        .withStepResults(entry.getResolutionResults()).withGainLink(entry.getGainLink()))
                .isEmpty();
    }

    /**
     * Whether {@code targetId} is a card in a graveyard or in exile that isn't the object {@code entry} targeted there:
     * it left that zone and came back, or was put there since, a new object (CR 400.7) and an illegal target
     * (CR 608.2b).
     */
    public boolean isReturnedToItsZone(GameData gameData, StackEntry entry, UUID targetId) {
        if (gameQueryService.findCardInGraveyardById(gameData, targetId) != null) {
            return !entry.isTargetCardSameGraveyardObject(targetId, gameData.graveyardEntryVersion(targetId));
        }
        return gameData.findExiledCard(targetId) != null
                && !entry.isSameExiledObject(targetId, gameData.exileEntryVersions.getOrDefault(targetId, 0L));
    }

    /**
     * Drops each target card of {@code entry} that isn't the object it targeted any more ({@link #isReturnedToItsZone}):
     * a spell or ability with another legal target still resolves, and none of its effects may find that card.
     */
    private void dropReturnedTargetCards(GameData gameData, StackEntry entry) {
        for (UUID cardId : List.copyOf(entry.getTargetCardIds())) {
            if (isReturnedToItsZone(gameData, entry, cardId)) {
                entry.dropTargetCard(cardId);
            }
        }
    }

    private boolean exileTargetExists(GameData gameData, StackEntry entry, UUID targetId) {
        if (isReturnedToItsZone(gameData, entry, targetId)) {
            return false;
        }
        if (gameQueryService.findCardInExileById(gameData, targetId) != null) {
            return true;
        }
        return gameData.antedCardIds.contains(targetId) && gameData.findExiledCard(targetId) != null
                && entry.getEffectsToResolve().stream().anyMatch(
                com.github.laxika.magicalvibes.model.effect.ExchangeTargetAnteCardWithTopOfLibraryEffect.class::isInstance);
    }

    private List<CardEffect> exiledCardTargetEffectsForDeclaredPosition(GameData gameData, StackEntry entry,
                                                                         int targetPosition) {
        Card targetingCard = entry.getTargetingCard();
        if (targetingCard != null && !targetingCard.getTargetGroups().isEmpty()) {
            int groupIndex = targetGroupForDeclaredPosition(gameData, entry, targetPosition);
            if (groupIndex >= 0) {
                List<CardEffect> groupEffects = entry.getEffectsToResolve().stream()
                        .filter(effect -> targetingCard.isEffectBoundToTargetGroup(effect, groupIndex))
                        .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.EXILED_CARD))
                        .toList();
                if (targetingCard.bindsEffectToTargetGroup(groupIndex)) {
                    return groupEffects;
                }
            }
        }
        return entry.getEffectsToResolve().stream()
                .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.EXILED_CARD))
                .toList();
    }

    private int targetGroupForDeclaredPosition(GameData gameData, StackEntry entry, int targetPosition) {
        Card card = entry.getTargetingCard();
        if (card == null) {
            return -1;
        }

        int firstFlatGroup = entry.isPrimaryTargetStoredSeparately() ? 1 : 0;
        int remaining = entry.getDeclaredTargetIds().size();
        int consumed = 0;
        for (TargetGroup group : card.getTargetGroups()) {
            if (group.getIndex() < firstFlatGroup || !entry.isTargetGroupActive(group.getIndex())) {
                continue;
            }
            int declaredSize = group.getIndex() < entry.getTargetGroupSizes().size()
                    ? entry.getTargetGroupSizes().get(group.getIndex())
                    : effectiveGroupMaxTargets(gameData, entry.getCard(), entry.getControllerId(),
                            entry.getSourcePermanentSnapshot(), group, entry.getXValue(), entry.isKicked());
            int size = Math.min(Math.max(declaredSize, 0), remaining);
            if (targetPosition < consumed + size) {
                return group.getIndex();
            }
            consumed += size;
            remaining -= size;
            if (remaining == 0) {
                break;
            }
        }
        return -1;
    }

    /**
     * The value of the event {@code entry} triggered on, which a target restricted by it ("mana value equal to the
     * damage dealt") is judged against as the ability resolves; {@code null} for a spell or an activated ability.
     */
    private static Integer eventValueOf(StackEntry entry) {
        return entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY ? entry.getEventValue() : null;
    }

    private boolean isTargetCardLegalOnResolution(GameData gameData, StackEntry entry, UUID cardId) {
        return isTargetCardLegal(gameData, entry, cardId, entry.getTargetCardIds().indexOf(cardId),
                entry.getEffectsToResolve());
    }

    /**
     * Whether the graveyard card {@code cardId} is legal at {@code position} of the entry's target cards ({@code -1}: no
     * particular one) for {@code effects}, those of the entry's that name it.
     */
    private boolean isTargetCardLegal(GameData gameData, StackEntry entry, UUID cardId, int position,
                                      List<CardEffect> effects) {
        Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
        if (card != null) {
            if (!gameQueryService.canGraveyardCardsBeTargeted(gameData)
                    || gameQueryService.isLandCardTargetRestricted(gameData, card, entry.getControllerId())) {
                return false;
            }
            if (position >= 0) {
                // A positional graveyard target group (Pulsemage Advocate's first three targets) is legal while its
                // own card is still in a graveyard, regardless of what the other groups' effects want. The scope was
                // enforced when the target was chosen; a card in a graveyard can't change owner.
                for (CardEffect candidate : effects) {
                    if (candidate instanceof ReturnTargetCardsFromGraveyardToHandEffect returnTargets
                            && position < returnTargets.targetGroups().size()) {
                        return returnTargets.filter() == null || predicateEvaluationService.matchesCardPredicate(
                                card, returnTargets.filter(), entry.getCard().getId(), gameData);
                    }
                }
            }
            List<ReturnTargetCreaturesOfChosenTypeFromGraveyardToHandEffect> chosenTypeEffects =
                    effects.stream()
                            .filter(ReturnTargetCreaturesOfChosenTypeFromGraveyardToHandEffect.class::isInstance)
                            .map(ReturnTargetCreaturesOfChosenTypeFromGraveyardToHandEffect.class::cast)
                            .toList();
            if (!chosenTypeEffects.isEmpty()) {
                CardSubtype chosenCreatureType = entry.getChosenSubtype();
                UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
                return chosenCreatureType != null
                        && entry.getControllerId().equals(graveyardOwnerId)
                        && chosenTypeEffects.stream().anyMatch(effect -> predicateEvaluationService.matchesCardPredicate(
                        card, effect.filter(chosenCreatureType), entry.getCard().getId(), gameData, graveyardOwnerId));
            }

            // "Target card with the same name as that spell" (Harness the Storm) is checked against the entry's
            // triggering spell, the live spell or as it last existed on the stack (CR 608.2h).
            List<CardEffect> declarativeGraveyardEffects = effects.stream()
                    .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD))
                    .map(effect -> effect instanceof CastCardEffect cast
                            && cast.cards() instanceof CardSubject.TargetCard target && target.filter() != null
                            ? CastCardEffect.of(Subjects.targetCard(AmountEvaluationService.bindTriggeringSpellName(
                                    gameData, target.filter(), entry), target.scope()))
                            : effect)
                    .toList();
            if (!declarativeGraveyardEffects.isEmpty()) {
                return declarativeGraveyardEffects.stream().anyMatch(effect ->
                        targetValidationService.checkEffectTargets(
                                List.of(effect),
                                new TargetValidationContext(gameData, cardId, Zone.GRAVEYARD,
                                        entry.getCard(), entry.getXValue(), entry.getControllerId(),
                                        entry.getSourcePermanentSnapshot(), entry.getSourcePermanentId(),
                                        entry.getTriggeringPermanentPowerAtTrigger())
                                        .withEventValue(eventValueOf(entry))
                                        .withGainLink(entry.getGainLink()), entry.isTeamworkCostPaid())
                                .isEmpty());
            }

            // "Target cards in graveyards" named by the spell's steps: still in a graveyard of the subject's scope and
            // still matching its filter.
            CardSubject.TargetGraveyardCards targets = EffectResolution.targetGraveyardCards(
                    effects);
            if (targets == null) {
                return true;
            }
            UUID ownerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
            return ownerId != null
                    && targets.scope().graveyardOwners(gameData.orderedPlayerIds, entry.getControllerId()).contains(ownerId)
                    && (targets.filter() == null || predicateEvaluationService.matchesCardPredicate(card,
                    targets.filter(), entry.getCard().getId(), gameData, ownerId, null, null, entry.getXValue(),
                    entry.getSourcePermanentSnapshot(), null, entry.getGainLink()));
        }

        Permanent permanent = findPermanentByCardId(gameData, cardId);
        if (permanent == null) {
            return false;
        }

        return effects.stream()
                .filter(BattlefieldAndGraveyardCardChoosingEffect.class::isInstance)
                .map(BattlefieldAndGraveyardCardChoosingEffect.class::cast)
                .anyMatch(effect -> isMixedZoneBattlefieldTargetLegal(gameData, entry, permanent, effect));
    }

    /**
     * Whether {@code card} fits those of {@code effects} that choose their target cards without declaring them in their
     * target spec: cards of the target player's graveyard, or of the controller's returned to their hand.
     */
    private boolean matchesUndeclaredGraveyardTarget(GameData gameData, StackEntry entry, Card card,
                                                     List<CardEffect> effects) {
        UUID ownerId = gameQueryService.findGraveyardOwnerById(gameData, card.getId());
        for (CardEffect effect : effects) {
            if (effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD)) {
                continue;
            }
            CardPredicate filter;
            if (effect instanceof TargetedGraveyardCardsEffect targets) {
                filter = targets.filter();
            } else if (effect instanceof ReturnTargetCardsFromGraveyardToHandEffect returnTargets) {
                if (!returnTargets.returnToOwnersHand() && !entry.getControllerId().equals(ownerId)) {
                    return false;
                }
                filter = returnTargets.filter();
            } else {
                continue;
            }
            if (filter != null && !predicateEvaluationService.matchesCardPredicate(card, filter,
                    entry.getCard().getId(), gameData, ownerId, null, null, entry.getXValue(),
                    entry.getSourcePermanentSnapshot(), null, entry.getGainLink())) {
                return false;
            }
        }
        return true;
    }

    private boolean isMixedZoneBattlefieldTargetLegal(GameData gameData, StackEntry entry,
                                                       Permanent permanent,
                                                       BattlefieldAndGraveyardCardChoosingEffect effect) {
        if (effect.mixedZoneExcludesSourcePermanent()
                && permanent.getId().equals(entry.getSourcePermanentId())) {
            return false;
        }
        PermanentPredicate predicate = effect.mixedZoneBattlefieldPredicate();
        if (predicate == null) {
            if (!gameQueryService.isCreature(gameData, permanent)) {
                return false;
            }
        } else if (!predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, predicate)) {
            return false;
        }
        return isBattlefieldTargetLegalOnResolution(gameData, entry, permanent.getId(), null);
    }

    private Permanent findPermanentByCardId(GameData gameData, UUID cardId) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) {
                continue;
            }
            for (Permanent permanent : battlefield) {
                if (permanent.getCard().getId().equals(cardId)) {
                    return permanent;
                }
            }
        }
        return null;
    }

    public boolean isPrimaryTargetLegalOnResolution(GameData gameData, StackEntry entry, UUID targetId) {
        if (entry.getTargetZone() == Zone.EXILE) {
            if (!exileTargetExists(gameData, entry, targetId)) {
                return false;
            }
            List<CardEffect> exileTargetEffects = entry.getEffectsToResolve().stream()
                    .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.EXILED_CARD))
                    .toList();
            return targetValidationService.checkEffectTargets(
                    exileTargetEffects,
                    new TargetValidationContext(gameData, targetId, Zone.EXILE,
                            entry.getCard(), entry.getXValue(), entry.getControllerId(),
                            entry.getSourcePermanentSnapshot(), entry.getSourcePermanentId(),
                            entry.getTriggeringPermanentPowerAtTrigger())
                            .withTriggeringPlayerId(entry.getTriggeringPlayerId())
                            .withStepResults(entry.getResolutionResults()).withGainLink(entry.getGainLink()),
                    entry.isTeamworkCostPaid()).isEmpty();
        }
        if (entry.getTargetZone() == Zone.GRAVEYARD) {
            if (gameQueryService.findCardInGraveyardById(gameData, targetId) == null
                    || isReturnedToItsZone(gameData, entry, targetId)) {
                return false;
            }
            List<CardEffect> graveyardTargetEffects = entry.getEffectsToResolve().stream()
                    .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD))
                    .toList();
            return targetValidationService.checkEffectTargets(
                    graveyardTargetEffects,
                    new TargetValidationContext(gameData, targetId, Zone.GRAVEYARD,
                            entry.getCard(), entry.getXValue(), entry.getControllerId(),
                            entry.getSourcePermanentSnapshot(), entry.getSourcePermanentId(),
                            entry.getTriggeringPermanentPowerAtTrigger())
                            .withEventValue(eventValueOf(entry))
                            .withGainLink(entry.getGainLink()), entry.isTeamworkCostPaid()).isEmpty();
        }
        if (entry.getTargetZone() == Zone.HAND) {
            return isHandTargetLegalOnResolution(gameData, entry, targetId);
        }
        if (entry.getTargetZone() == Zone.STACK) {
            StackEntry target = findAnyEntryOnStack(gameData, targetId);
            if (target == null) {
                return false;
            }
            TargetFilter primaryFilter = primaryTargetFilter(gameData, entry);
            TargetFilter effectiveTargetFilter = primaryFilter instanceof StackEntryPredicateTargetFilter
                    ? targetFilterForCast(primaryFilter, entry.isKicked(), entry.isGiftPromised(), entry.isTeamworkCostPaid())
                    : null;
            // The target was already selected legally. Generated triggers can refer to an
            // ability without carrying the spell-only filters used during target selection.
            if (!(effectiveTargetFilter instanceof StackEntryPredicateTargetFilter filter)) {
                return true;
            }
            if (filter.predicate() instanceof StackEntrySharesNameWithCardExiledWithSourcePredicate
                    && entry.getExiledCostCardSnapshot() != null) {
                // Paying the cost removed this card from exile; use the card actually paid.
                return entry.getExiledCostCardSnapshot().getName().equals(
                        CastingPermissionService.spellAsEffectsSeeIt(target).getCard().getName());
            }
            return matchesStackEntryPredicate(gameData, target, filter.predicate(), entry.getControllerId(),
                    entry.getSourcePermanentSnapshot(), entry.getXValue(), null, entry.getGainLink());
        }
        return isBattlefieldTargetLegalOnResolution(gameData, entry, targetId, primaryTargetFilter(gameData, entry));
    }

    private boolean isHandTargetLegalOnResolution(GameData gameData, StackEntry entry, UUID targetId) {
        Card target = gameData.playerHands.getOrDefault(entry.getControllerId(), List.of()).stream()
                .filter(card -> card.getId().equals(targetId))
                .findFirst().orElse(null);
        if (target == null) {
            return false;
        }
        TargetFilter filter = primaryTargetFilter(gameData, entry);
        if (filter instanceof HandCardPredicateTargetFilter handFilter) {
            return predicateEvaluationService.matchesCardPredicate(
                    target, handFilter.predicate(), entry.getCard().getId(), gameData, entry.getControllerId(),
                    null, null, null, null, null, entry.getGainLink());
        }
        return true;
    }

    /**
     * Rechecks the permanent restriction of a counter distribution ("target creatures you control")
     * for a target that was announced through the amount assignments, which carry no target filter.
     */
    private boolean assignmentTargetMatchesRestriction(GameData gameData, StackEntry entry, UUID targetId) {
        if (!entry.isTargetIdsFromAssignments()) {
            return true;
        }
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) {
            return true;
        }
        FilterContext context = FilterContext.of(gameData).withSourceControllerId(entry.getControllerId())
                .withGainLink(entry.getGainLink());
        for (CardEffect effect : entry.getEffectsToResolve()) {
            if (effect instanceof DistributeCountersAmongTargetsEffect distribution
                    && distribution.targetRestriction() != null
                    && !predicateEvaluationService.matchesPermanentPredicate(
                    target, distribution.targetRestriction(), context)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Whether the target no longer belongs to the opponent chosen as the spell was cast. Evangelize
     * has that opponent pick the creature, so the target must still be under that opponent's control.
     */
    private boolean violatesOpponentChosenTargetControl(GameData gameData, StackEntry entry, UUID targetId) {
        return entry.getOpponentChosenTargetPlayerId() != null
                && entry.getEffectsToResolve().stream()
                .filter(GainControlOfTargetEffect.class::isInstance)
                .map(GainControlOfTargetEffect.class::cast)
                .anyMatch(GainControlOfTargetEffect::opponentChoosesTarget)
                && !entry.getOpponentChosenTargetPlayerId().equals(
                gameQueryService.findPermanentController(gameData, targetId));
    }

    /**
     * The text changes a resolving entry's target restriction is read through (CR 612.1): those
     * made to the spell itself while it was on the stack (Glamerdye), then any global color-word
     * change. Abilities on the stack are independent of their source (CR 113.7a), so only spells carry their own; an
     * activated ability's restriction already reads as its text did when it was activated (CR 602.2a).
     */
    private List<TextReplacement> resolutionTextReplacements(GameData gameData, StackEntry entry) {
        List<TextReplacement> global = TextChangeTransformer.globalColorWordReplacements(gameData);
        if (entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY) {
            return List.of();
        }
        if (entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY || entry.getCard() == null) {
            return global;
        }
        List<TextReplacement> own = gameData.spellTextReplacements.get(entry.getCard().getId());
        if (own == null || own.isEmpty()) {
            return global;
        }
        return TextChangeTransformer.inOrder(own, global);
    }

    private boolean isBattlefieldTargetLegalOnResolution(GameData gameData, StackEntry entry, UUID targetId,
                                                          TargetFilter targetFilter) {
        targetFilter = targetFilterForCast(targetFilter, entry.isKicked(), entry.isGiftPromised(),
                entry.isTeamworkCostPaid());
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) {
            if (!gameData.playerIds.contains(targetId)) {
                return false;
            }
            if (isBlockedByPeaceTalksForEntry(gameData, entry)) {
                return false;
            }
            if (checkPlayerUntargetableReason(gameData, targetId, entry.getControllerId(), entry.getCard(),
                    entryProtectionSource(gameData, entry)) != null) {
                return false;
            }
            if (targetFilter instanceof PlayerPredicateTargetFilter playerFilter) {
                return matchesPlayerPredicateAtResolution(gameData, targetPredicateController(entry), targetId, playerFilter.predicate(),
                        entry.getSourcePermanentId(), entry.getTriggeringPlayerId(), entry.getGainLink());
            }
            if (targetFilter instanceof AnyTargetPredicateTargetFilter anyFilter) {
                return matchesPlayerPredicateAtResolution(gameData, targetPredicateController(entry), targetId, anyFilter.playerPredicate(),
                        entry.getSourcePermanentId(), entry.getTriggeringPlayerId(), entry.getGainLink());
            }
            return true;
        }

        if (violatesOpponentChosenTargetControl(gameData, entry, targetId)) {
            return false;
        }

        if (untargetableReason(gameData, target, entry.getControllerId()) != null) {
            return false;
        }
        if (isBlockedByPeaceTalksForEntry(gameData, entry)) {
            return false;
        }
        if ((entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                || entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY)
                && isBlockedByAbilityTargetingRestriction(
                gameData, target, entry.getControllerId(), entry.getCard(), entry.getSourcePermanentId())) {
            return false;
        }
        if (isProtectedFromSource(gameData, target, entry) || isSpellProtected(gameData, target, entry)
                || isHexproofFromColorBlocked(gameData, target, entry)
                || isNonColorSourceRestricted(gameData, target, entry)) {
            return false;
        }
        if (entry.getCard() != null
                && gameQueryService.cantBeTargetedByWallOnlySources(gameData, target)
                && sourceCanTargetOnlyWalls(entry.getCard(), entry.getEffectsToResolve(), targetFilter)) {
            return false;
        }
        if (targetFilter != null) {
            try {
                predicateEvaluationService.validateTargetFilter(targetFilter, target,
                        filterContext(gameData, entry.getCard() != null ? entry.getCard().getId() : null,
                                entry.getControllerId(), defendingPlayerId(gameData, entry)).withXValue(entry.getXValue())
                                .withEventValue(eventValueOf(entry))
                                .withSourcePermanentSnapshot(entry.getSourcePermanentSnapshot())
                                .withActivatedAbilitySource(entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY)
                                .withMadness(entry.isMadness())
                                .withTriggeringPermanentId(entry.getTriggeringPermanentId())
                                .withTriggeringPermanentSnapshot(entry.getTriggeringPermanentSnapshot())
                                .withTriggeringPlayerId(entry.getTriggeringPlayerId())
                                .withGainLink(entry.getGainLink()));
            } catch (IllegalStateException e) {
                return false;
            }
        }
        if (entry.getTargetIds().isEmpty() && entry.getTargetCardIds().isEmpty()
                && targetValidationService.checkEffectTargets(entry.getEffectsToResolve(),
                new TargetValidationContext(gameData, targetId, entry.getTargetZone(), entry.getCard(), entry.getXValue(),
                        entry.getControllerId(), entry.getSourcePermanentSnapshot(), false, entry.getSourcePermanentId(),
                        entry.getTriggeringPermanentPowerAtTrigger(), defendingPlayerId(gameData, entry),
                        entry.getTriggeringPermanentId()).withTriggeringPlayerId(entry.getTriggeringPlayerId())
                        .withEventValue(eventValueOf(entry)).withGainLink(entry.getGainLink()),
                        entry.isTeamworkCostPaid())
                .isPresent()) {
            return false;
        }
        return true;
    }

    private TargetFilter targetFilterForKickedCast(TargetFilter targetFilter, boolean kicked) {
        return targetFilterForCast(targetFilter, kicked, false, false);
    }

    private TargetFilter targetFilterForCast(TargetFilter targetFilter, boolean kicked,
                                             boolean giftPromised) {
        return targetFilterForCast(targetFilter, kicked, giftPromised, false);
    }

    private TargetFilter targetFilterForCast(TargetFilter targetFilter, boolean kicked,
                                             boolean giftPromised, boolean teamworkCostPaid) {
        if (targetFilter instanceof PermanentPredicateTargetFilter filter) {
            return new PermanentPredicateTargetFilter(
                    filter.predicateFor(kicked, giftPromised, teamworkCostPaid),
                    filter.errorMessageFor(giftPromised, teamworkCostPaid));
        }
        if (targetFilter instanceof StackEntryPredicateTargetFilter filter) {
            return new StackEntryPredicateTargetFilter(
                    filter.predicateFor(kicked, giftPromised), filter.errorMessageFor(giftPromised));
        }
        return targetFilter;
    }

    private boolean isProtectedFromSource(GameData gameData, Permanent target, StackEntry entry) {
        Card sourceCard = castFaceCard(entry);
        if (sourceCard == null) {
            return false;
        }
        return gameQueryService.hasProtectionFromSource(gameData, target, sourceCard, entry.getControllerId());
    }

    /**
     * The card whose characteristics the spell has on the stack. A spell cast as its Adventure or Omen
     * face has only that face's characteristics (CR 720.3b for an Omen, CR 715.4 for an Adventure), so colors and subtypes for
     * protection and hexproof checks come from the back face rather than the physical front card.
     */
    private Card castFaceCard(StackEntry entry) {
        Card card = entry.getCard();
        if (card != null && (entry.isCastWithOmen() || entry.isCastWithAdventure())) {
            Card printedCard = entry.getPhysicalCard() != null ? entry.getPhysicalCard() : card;
            if (printedCard.getBackFaceCard() != null) {
                return printedCard.getBackFaceCard();
            }
        }
        return card;
    }

    private UUID targetPredicateController(StackEntry entry) {
        // Only abilities that ask the active player to choose (the Oaths, for example)
        // evaluate "opponent" relative to that player. A block trigger still uses its controller.
        if (entry.getActivePlayerId() != null && entry.getCard() != null) {
            for (CardEffect effect : entry.getCard().getTriggerEffects(Triggers.upkeep(ActivePlayer.ANY))) {
                if (effect instanceof MayEffect may
                        && may.choicePlayer() == MayChoicePlayer.ACTIVE_PLAYER
                        && (entry.getEffectsToResolve().contains(may)
                        || entry.getEffectsToResolve().contains(may.wrapped()))) {
                    return entry.getActivePlayerId();
                }
            }
        }
        return entry.getControllerId();
    }

    /** The restriction on the entry's primary target, as its text reads now ({@link #resolutionTextReplacements}). */
    private TargetFilter primaryTargetFilter(GameData gameData, StackEntry entry) {
        return TextChangeTransformer.transformTargetFilter(
                declaredPrimaryTargetFilter(entry), resolutionTextReplacements(gameData, entry));
    }

    private TargetFilter declaredPrimaryTargetFilter(StackEntry entry) {
        if (entry.getTargetFilter() != null) {
            return entry.getTargetFilter();
        }
        if (entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY) {
            return null;
        }
        Card targetingCard = entry.getTargetingCard();
        if (targetingCard == null) {
            return null;
        }
        if (entry.isPrimaryTargetStoredSeparately() && !targetingCard.getTargetGroups().isEmpty()) {
            return targetingCard.getTargetGroups().getFirst().getFilter(entry.isKicked());
        }
        if (entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY) {
            for (CardEffect effect : entry.getEffectsToResolve()) {
                int groupIndex = targetingCard.getEffectTargetIndex(effect);
                if (groupIndex >= 0 && groupIndex < targetingCard.getTargetGroups().size()) {
                    return targetingCard.getTargetGroups().get(groupIndex).getFilter(entry.isKicked());
                }
            }
            return null;
        }
        return targetingCard.getSubtypes().contains(CardSubtype.AURA)
                ? targetingCard.getDeclaredTargetFilter(entry.isKicked())
                : targetingCard.getTargetFilter(entry.isKicked());
    }

    /** The restriction on each declared target, as the entry's text reads now ({@link #resolutionTextReplacements}). */
    private List<TargetFilter> targetFiltersForDeclaredPositions(GameData gameData, StackEntry entry,
                                                                  int targetCount) {
        List<TargetFilter> filters = declaredTargetFilters(gameData, entry, targetCount);
        List<TextReplacement> replacements = resolutionTextReplacements(gameData, entry);
        filters.replaceAll(filter -> TextChangeTransformer.transformTargetFilter(filter, replacements));
        return filters;
    }

    private List<TargetFilter> declaredTargetFilters(GameData gameData, StackEntry entry, int targetCount) {
        List<TargetFilter> filters = new ArrayList<>(targetCount);
        if (!entry.getTargetFilters().isEmpty()) {
            for (int i = 0; i < targetCount; i++) {
                filters.add(i < entry.getTargetFilters().size() ? entry.getTargetFilters().get(i) : null);
            }
            return filters;
        }
        if (entry.getTargetFilter() != null) {
            for (int i = 0; i < targetCount; i++) {
                filters.add(entry.getTargetFilter());
            }
            return filters;
        }

        // An amount-assignment entry derives its flat target list from the assignment keys, not from
        // the card's declared target groups. When a separate primary target rides alongside the
        // assignments, those groups describe that primary target (Fiery Justice's "target opponent
        // gains 5 life"), so they must not be applied to the assignment positions. Without a primary
        // target, the assignment positions are the card's own target group (Fire at Will), and their
        // filter still decides whether each target is legal on resolution.
        if (entry.isTargetIdsFromAssignments() && entry.getTargetId() != null) {
            for (int i = 0; i < targetCount; i++) {
                filters.add(null);
            }
            return filters;
        }

        // An activated ability whose assignment targets are not bound to any card-level target group
        // (Captain America's Throw beside the card's own Equipment target) must not inherit the
        // card's group filters.
        Card abilityCard = entry.getTargetingCard();
        if (entry.isTargetIdsFromAssignments()
                && entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                && abilityCard != null
                && entry.getEffectsToResolve().stream().noneMatch(e -> abilityCard.getEffectTargetIndex(e) >= 0)) {
            for (int i = 0; i < targetCount; i++) {
                filters.add(null);
            }
            return filters;
        }

        Card card = entry.getTargetingCard();
        if (card != null) {
            int firstFlatGroup = entry.isPrimaryTargetStoredSeparately() ? 1 : 0;
            int remaining = targetCount;
            for (TargetGroup group : card.getTargetGroups()) {
                if (group.getIndex() < firstFlatGroup || !entry.isTargetGroupActive(group.getIndex())) {
                    continue;
                }
                int declaredSize = group.getIndex() < entry.getTargetGroupSizes().size()
                        ? entry.getTargetGroupSizes().get(group.getIndex())
                        : effectiveGroupMaxTargets(gameData, entry.getCard(), entry.getControllerId(),
                                entry.getSourcePermanentSnapshot(), group, entry.getXValue(), entry.isKicked());
                int size = Math.min(Math.max(declaredSize, 0), remaining);
                for (int i = 0; i < size; i++) {
                    filters.add(group.getFilter(entry.isKicked()));
                }
                remaining -= size;
                if (remaining == 0) {
                    break;
                }
            }
        }

        TargetFilter fallback = card != null ? card.getTargetFilter(entry.isKicked()) : null;
        while (filters.size() < targetCount) {
            filters.add(fallback);
        }
        return filters;
    }

    private boolean declaredTargetPositionTargetsSpell(GameData gameData, StackEntry entry,
                                                        int targetPosition) {
        Card card = entry.getTargetingCard();
        if (card == null || entry.isTargetIdsFromAssignments()) {
            return false;
        }
        int firstFlatGroup = entry.isPrimaryTargetStoredSeparately() ? 1 : 0;
        int consumed = 0;
        for (TargetGroup group : card.getTargetGroups()) {
            if (group.getIndex() < firstFlatGroup || !entry.isTargetGroupActive(group.getIndex())) {
                continue;
            }
            int declaredSize = group.getIndex() < entry.getTargetGroupSizes().size()
                    ? entry.getTargetGroupSizes().get(group.getIndex())
                    : effectiveGroupMaxTargets(gameData, entry.getCard(), entry.getControllerId(),
                            entry.getSourcePermanentSnapshot(), group, entry.getXValue(), entry.isKicked());
            if (targetPosition < consumed + Math.max(declaredSize, 0)) {
                if (group.getFilter(entry.isKicked()) instanceof StackEntryPredicateTargetFilter) {
                    return true;
                }
                return entry.getEffectsToResolve().stream()
                        .filter(effect -> card.getEffectTargetIndex(effect) == group.getIndex())
                        .anyMatch(effect -> effect.targetSpec().admits(TargetPredicate.Kind.SPELL));
            }
            consumed += Math.max(declaredSize, 0);
        }
        return false;
    }

    /**
     * Checks if the target permanent is protected from the resolving spell's color
     * (e.g. via Autumn's Veil or a static TargetingRestrictionEffect blocking that spell color).
     * Only applies when the entry is a spell (not a triggered/activated ability).
     */
    private boolean isSpellProtected(GameData gameData, Permanent targetPerm, StackEntry entry) {
        if (entry.getCard() == null) return false;
        StackEntryType entryType = entry.getEntryType();
        if (entryType == StackEntryType.TRIGGERED_ABILITY || entryType == StackEntryType.ACTIVATED_ABILITY) {
            return false;
        }
        if (gameQueryService.hasProtectionFromSourceSubtypes(gameData, targetPerm, castFaceCard(entry))) {
            return true;
        }
        Set<CardColor> spellColors = effectiveSpellColors(gameData, entry);
        return spellColors.stream().anyMatch(color ->
                gameQueryService.hasProtectionFrom(gameData, targetPerm, color)
                        || gameQueryService.cantBeTargetedBySpellColor(gameData, targetPerm, color,
                        entry.getControllerId()))
                || (entry.getCard().hasType(CardType.INSTANT)
                && gameQueryService.hasHexproofFromCardType(gameData, targetPerm, CardType.INSTANT,
                entry.getControllerId()))
                || gameQueryService.cantBeTargetedByAnySpell(gameData, targetPerm)
                || (entry.getCard().isAura() && gameQueryService.cantBeTargetedByAuraSpells(gameData, targetPerm));
    }

    private Set<CardColor> effectiveSpellColors(GameData gameData, StackEntry entry) {
        return effectiveSourceColors(gameData, entry);
    }

    Set<CardColor> effectiveSourceColors(GameData gameData, Card sourceCard) {
        if (sourceCard == null) {
            return Set.of();
        }
        UUID sourcePermanentId = findSourcePermanentIdByCardId(gameData, sourceCard.getId());
        if (sourcePermanentId != null) {
            Permanent sourcePermanent = gameQueryService.findPermanentById(gameData, sourcePermanentId);
            if (sourcePermanent != null) {
                return Set.copyOf(gameQueryService.getEffectiveColors(gameData, sourcePermanent));
            }
        }
        return gameQueryService.getEffectiveCardColors(gameData, sourceCard);
    }

    private Set<CardColor> effectiveSourceColors(GameData gameData, StackEntry entry) {
        if (entry.getSourcePermanentId() != null) {
            Permanent sourcePermanent = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
            if (sourcePermanent != null) {
                return Set.copyOf(gameQueryService.getEffectiveColors(gameData, sourcePermanent));
            }
        }
        return gameQueryService.getEffectiveCardColors(gameData, castFaceCard(entry));
    }

    private boolean isNonColorSourceRestricted(GameData gameData, Permanent targetPerm, StackEntry entry) {
        if (entry.getCard() == null) return false;
        return gameQueryService.cantBeTargetedByNonColorSources(
                gameData, targetPerm, grantedAbilitySourceCard(gameData, entry), entry.getControllerId());
    }

    /**
     * The card whose characteristics the entry's source has. An ability an Aura or Equipment grants to
     * its creature has that creature as its source (CR 113.7), not the attached permanent that
     * carries the ability's definition.
     */
    private Card grantedAbilitySourceCard(GameData gameData, StackEntry entry) {
        if (entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY && entry.getSourcePermanentId() != null) {
            Permanent source = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
            if (source != null && !source.getCard().getId().equals(entry.getCard().getId())) {
                Permanent carrier = gameQueryService.findPermanentByCardId(gameData, entry.getCard().getId());
                if (carrier != null && carrier.isAttached() && carrier.getAttachedTo().equals(source.getId())) {
                    return source.getCard();
                }
            }
        }
        return entry.getCard();
    }

    private GameText nonColorSourceRestrictionMessage(GameData gameData, Permanent target) {
        for (CardEffect effect : target.getCard().getStaticEffects()) {
            if (effect instanceof TargetingRestrictionEffect r && r.mode() == TargetColorMode.ALLOWED_COLORS_ONLY) {
                String colorName = r.colors().stream()
                        .map(c -> c.name().toLowerCase())
                        .reduce((a, b) -> a + "/" + b)
                        .orElse("");
                return GameText.of(FaceDownVisibility.ref(gameData, target), " can't be the target of non-"
                        + colorName + " spells or abilities");
            }
        }
        return GameText.of(FaceDownVisibility.ref(gameData, target), " can't be targeted by this source");
    }

    /**
     * Whether effects such as Detection Tower let {@code sourcePlayerId} target the opponent's permanent as
     * though it didn't have hexproof. "Hexproof from [quality]" is a hexproof ability, so it is lifted too
     * (CR 702.11d, 702.11e).
     */
    public boolean opponentHexproofLifted(GameData gameData, Permanent target, UUID sourcePlayerId) {
        return gameQueryService.ignoresOpponentPermanentHexproof(gameData, sourcePlayerId)
                || (gameQueryService.isCreature(gameData, target)
                && gameQueryService.ignoresOpponentCreatureHexproof(gameData, sourcePlayerId));
    }

    private boolean isHexproofFromColorBlocked(GameData gameData, Permanent targetPerm, StackEntry entry) {
        if (entry.getCard() == null) return false;
        Set<CardColor> sourceColors = effectiveSourceColors(gameData, entry);
        if (gameQueryService.hasHexproofFromColorCount(gameData, targetPerm, sourceColors.size())
                && !(gameQueryService.isCreature(gameData, targetPerm)
                && gameQueryService.ignoresOpponentCreatureHexproof(gameData, entry.getControllerId()))) {
            UUID targetController = gameQueryService.findPermanentController(gameData, targetPerm.getId());
            if (targetController != null && !targetController.equals(entry.getControllerId())) {
                return true;
            }
        }
        for (CardColor sourceColor : sourceColors) {
            if (gameQueryService.cantBeTargetedByColorSources(gameData, targetPerm, sourceColor)) return true;
            if (!gameQueryService.hasHexproofFromColor(gameData, targetPerm, sourceColor)) continue;
            if (opponentHexproofLifted(gameData, targetPerm, entry.getControllerId())) continue;
            UUID targetController = gameQueryService.findPermanentController(gameData, targetPerm.getId());
            if (targetController != null && !targetController.equals(entry.getControllerId())) return true;
        }
        return false;
    }

    private static String colorCountWord(int sourceColorCount) {
        return sourceColorCount == 1 ? "monocolored" : "multicolored";
    }

    private void validateHexproofFromColor(GameData gameData, Permanent target, Card sourceCard, UUID sourcePlayerId) {
        if (sourceCard == null) return;
        int sourceColorCount = effectiveSourceColors(gameData, sourceCard).size();
        if (gameQueryService.hasHexproofFromColorCount(gameData, target, sourceColorCount)
                && !(gameQueryService.isCreature(gameData, target)
                && gameQueryService.ignoresOpponentCreatureHexproof(gameData, sourcePlayerId))) {
            UUID targetController = gameQueryService.findPermanentController(gameData, target.getId());
            if (targetController != null && !targetController.equals(sourcePlayerId)) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, target),
                        " has hexproof from " + colorCountWord(sourceColorCount)));
            }
        }
        for (CardColor sourceColor : effectiveSourceColors(gameData, sourceCard)) {
            if (gameQueryService.cantBeTargetedByColorSources(gameData, target, sourceColor)) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, target),
                        " can't be the target of " + sourceColor.name().toLowerCase()
                        + " spells or abilities from " + sourceColor.name().toLowerCase() + " sources"));
            }
            if (gameQueryService.hasHexproofFromColor(gameData, target, sourceColor)
                    && !opponentHexproofLifted(gameData, target, sourcePlayerId)) {
                UUID targetController = gameQueryService.findPermanentController(gameData, target.getId());
                if (targetController != null && !targetController.equals(sourcePlayerId)) {
                    throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, target),
                            " has hexproof from " + sourceColor.name().toLowerCase()));
                }
            }
        }
    }

    private GameText hexproofFromColorReason(GameData gameData, Permanent target, Card sourceCard, UUID sourcePlayerId) {
        if (sourceCard == null) return null;
        int sourceColorCount = effectiveSourceColors(gameData, sourceCard).size();
        if (gameQueryService.hasHexproofFromColorCount(gameData, target, sourceColorCount)
                && !(gameQueryService.isCreature(gameData, target)
                && gameQueryService.ignoresOpponentCreatureHexproof(gameData, sourcePlayerId))) {
            UUID targetController = gameQueryService.findPermanentController(gameData, target.getId());
            if (targetController != null && !targetController.equals(sourcePlayerId)) {
                return GameText.of(FaceDownVisibility.ref(gameData, target),
                        " has hexproof from " + colorCountWord(sourceColorCount));
            }
        }
        for (CardColor sourceColor : effectiveSourceColors(gameData, sourceCard)) {
            if (gameQueryService.cantBeTargetedByColorSources(gameData, target, sourceColor)) {
                return GameText.of(FaceDownVisibility.ref(gameData, target), " can't be the target of "
                        + sourceColor.name().toLowerCase() + " spells or abilities from "
                        + sourceColor.name().toLowerCase() + " sources");
            }
            if (gameQueryService.hasHexproofFromColor(gameData, target, sourceColor)
                    && !opponentHexproofLifted(gameData, target, sourcePlayerId)) {
                UUID targetController = gameQueryService.findPermanentController(gameData, target.getId());
                if (targetController != null && !targetController.equals(sourcePlayerId)) {
                    return GameText.of(FaceDownVisibility.ref(gameData, target),
                            " has hexproof from " + sourceColor.name().toLowerCase());
                }
            }
        }
        return null;
    }

    private boolean isBlockedByAbilityTargetingRestriction(GameData gameData, Permanent target,
                                                           UUID sourcePlayerId, Card sourceCard,
                                                           UUID sourcePermanentId) {
        if (gameQueryService.cantBeTargetOfOpponentAbilities(gameData, target)) {
            UUID targetController = gameQueryService.findPermanentController(gameData, target.getId());
            if (targetController != null && !targetController.equals(sourcePlayerId)) return true;
        }
        return gameQueryService.cantBeTargetedByAbilityFromCardType(
                gameData, target, sourceCard, sourcePermanentId, sourcePlayerId);
    }

    private GameText untargetableReason(GameData gameData, Permanent target, UUID sourcePlayerId) {
        if (gameQueryService.isLandTargetRestricted(gameData, target, sourcePlayerId)) {
            return GameText.of(FaceDownVisibility.ref(gameData, target),
                    " can't be the target of spells or abilities opponents control");
        }
        if (gameQueryService.hasKeyword(gameData, target, Keyword.SHROUD)
                && !gameData.mayTargetIgnoringShroud(target.getId(), sourcePlayerId)) {
            return GameText.of(FaceDownVisibility.ref(gameData, target), " has shroud and can't be targeted");
        }
        if (gameQueryService.cantBeChosen(gameData, target)) {
            // Targets are chosen (CR 601.2c).
            return GameText.of(FaceDownVisibility.ref(gameData, target), " can't be chosen");
        }
        UUID targetController = gameQueryService.findPermanentController(gameData, target.getId());
        if (gameQueryService.cantBeTargetedByOpponentSpellsOrAbilities(gameData, target, sourcePlayerId)) {
            return GameText.of(FaceDownVisibility.ref(gameData, target),
                    (gameQueryService.cantBeTargetedBySpellsOrAbilities(gameData, target)
                    ? " has hexproof and can't be targeted"
                    : " can't be targeted by this player's spells or abilities"));
        }
        if (gameQueryService.cantBeAffectedByOwnEffects(gameData, target, sourcePlayerId)) {
            return GameText.of(FaceDownVisibility.ref(gameData, target),
                    " can't be targeted by its controller's spells or abilities");
        }
        // Glaring Spotlight: opponents' hexproof creatures are targetable as though they had none.
        boolean hexproofLifted = gameQueryService.ignoresOpponentPermanentHexproof(gameData, sourcePlayerId)
                || (gameQueryService.isCreature(gameData, target)
                && gameQueryService.ignoresOpponentCreatureHexproof(gameData, sourcePlayerId));
        if (targetController != null && !targetController.equals(sourcePlayerId)) {
            if (!hexproofLifted && gameQueryService.hasKeyword(gameData, target, Keyword.HEXPROOF)) {
                return GameText.of(FaceDownVisibility.ref(gameData, target), " has hexproof and can't be targeted");
            }
        }
        return null;
    }

    private void validatePermanentTargetable(GameData gameData, Permanent target, UUID sourcePlayerId) {
        GameText reason = untargetableReason(gameData, target, sourcePlayerId);
        if (reason != null) {
            throw new GameActionException(reason);
        }
    }

    private String checkPlayerUntargetableReason(GameData gameData, UUID targetPlayerId, UUID sourcePlayerId) {
        return checkPlayerUntargetableReason(gameData, targetPlayerId, sourcePlayerId, null);
    }

    /** Why a triggered ability can't target this player (shroud, hexproof, protection), or {@code null} if it can. */
    public String playerUntargetableReason(GameData gameData, UUID targetPlayerId,
                                           UUID sourcePlayerId, Card sourceCard) {
        return checkPlayerUntargetableReason(gameData, targetPlayerId, sourcePlayerId, sourceCard);
    }

    /** Whether a triggered ability should omit this player from its offered targets. */
    public boolean isPlayerUntargetable(GameData gameData, UUID targetPlayerId,
                                         UUID sourcePlayerId, Card sourceCard) {
        return checkPlayerUntargetableReason(gameData, targetPlayerId, sourcePlayerId, sourceCard) != null;
    }

    private String checkPlayerUntargetableReason(GameData gameData, UUID targetPlayerId, UUID sourcePlayerId,
                                                 Card sourceCard) {
        return checkPlayerUntargetableReason(gameData, targetPlayerId, sourcePlayerId, sourceCard,
                cardProtectionSource(gameData, sourceCard, sourcePlayerId));
    }

    /**
     * Why a spell or ability can't target this player, or {@code null} if it can: shroud, protection from a quality of
     * {@code protectionSource} (CR 702.16b; {@link GameQueryService#playerProtectionFrom}), hexproof.
     */
    private String checkPlayerUntargetableReason(GameData gameData, UUID targetPlayerId, UUID sourcePlayerId,
                                                 Card sourceCard, GameQueryService.ProtectionSource protectionSource) {
        if (gameQueryService.playerHasShroud(gameData, targetPlayerId)) {
            return gameData.playerIdToName.get(targetPlayerId) + " has shroud and can't be targeted";
        }
        String protection = gameQueryService.playerProtectionFrom(gameData, targetPlayerId, protectionSource);
        if (protection != null) {
            return gameData.playerIdToName.get(targetPlayerId) + " has protection from " + protection
                    + " and can't be targeted";
        }
        if (sourcePlayerId != null && !sourcePlayerId.equals(targetPlayerId)
                && gameQueryService.playerHasHexproof(gameData, targetPlayerId)
                && !gameQueryService.ignoresOpponentPlayerHexproof(gameData, sourcePlayerId)) {
            return gameData.playerIdToName.get(targetPlayerId) + " has hexproof and can't be targeted";
        }
        if (sourcePlayerId != null && !sourcePlayerId.equals(targetPlayerId)) {
            // Each of a multicolored source's colors counts: a red and black source is a black source.
            for (CardColor color : effectiveSourceColors(gameData, sourceCard)) {
                if (gameQueryService.playerHasHexproofFromColor(gameData, targetPlayerId, color)) {
                    return gameData.playerIdToName.get(targetPlayerId) + " has hexproof from "
                            + color.name().toLowerCase();
                }
            }
        }
        return null;
    }

    /**
     * A spell or an ability's source card as player protection judges it at targeting: the card's permanent while it is
     * on the battlefield, its colors as {@link #effectiveSourceColors(GameData, Card)} gives them, and the spell's or
     * ability's controller.
     */
    private GameQueryService.ProtectionSource cardProtectionSource(GameData gameData, Card sourceCard,
                                                                   UUID sourcePlayerId) {
        if (sourceCard == null) {
            return new GameQueryService.ProtectionSource(null, null, sourcePlayerId, Set.of());
        }
        UUID sourcePermanentId = findSourcePermanentIdByCardId(gameData, sourceCard.getId());
        Permanent sourcePermanent = sourcePermanentId == null
                ? null : gameQueryService.findPermanentById(gameData, sourcePermanentId);
        return new GameQueryService.ProtectionSource(sourceCard, sourcePermanent, sourcePlayerId,
                effectiveSourceColors(gameData, sourceCard));
    }

    /**
     * A resolving entry as player protection judges it: its card, its source permanent while that is on the
     * battlefield, its controller, and the colors {@link #effectiveSpellColors} gives it.
     */
    private GameQueryService.ProtectionSource entryProtectionSource(GameData gameData, StackEntry entry) {
        Permanent sourcePermanent = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        return new GameQueryService.ProtectionSource(entry.getCard(), sourcePermanent, entry.getControllerId(),
                effectiveSpellColors(gameData, entry));
    }

    private void validatePlayerTargetable(GameData gameData, UUID targetPlayerId, UUID sourcePlayerId) {
        String reason = checkPlayerUntargetableReason(gameData, targetPlayerId, sourcePlayerId);
        if (reason != null) {
            throw new IllegalStateException(reason);
        }
    }

    private void validatePlayerTargetable(GameData gameData, UUID targetPlayerId, UUID sourcePlayerId,
                                          Card sourceCard) {
        String reason = checkPlayerUntargetableReason(gameData, targetPlayerId, sourcePlayerId, sourceCard);
        if (reason != null) {
            throw new IllegalStateException(reason);
        }
    }

    /**
     * Rejects a permanent that {@code sourceCard}'s controller cannot target because of hexproof,
     * shroud or protection (used for targets announced outside the ordinary target fields, such as
     * counter-distribution assignments).
     */
    public void validatePermanentTargetableBySpell(GameData gameData, Card sourceCard, UUID targetId,
                                                   UUID controllerId) {
        validateTargetable(gameData, targetId, controllerId);
        Permanent protectedTarget = gameQueryService.findPermanentById(gameData, targetId);
        if (protectedTarget == null) {
            return;
        }
        for (CardColor color : effectiveSourceColors(gameData, sourceCard)) {
            if (gameQueryService.hasProtectionFrom(gameData, protectedTarget, color)) {
                throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, protectedTarget),
                        " has protection from " + color.name().toLowerCase()));
            }
        }
        if (gameQueryService.hasProtectionFromSource(gameData, protectedTarget, sourceCard, controllerId)) {
            throw new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, protectedTarget),
                    " has protection from this source"));
        }
    }

    private void validateTargetable(GameData gameData, UUID targetId, UUID sourcePlayerId) {
        if (targetId == null) {
            return;
        }
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target != null) {
            validatePermanentTargetable(gameData, target, sourcePlayerId);
        } else if (gameData.playerIds.contains(targetId)) {
            validatePlayerTargetable(gameData, targetId, sourcePlayerId);
        }
    }

    /**
     * The single per-permanent structural targeting core for a spell, shared by all three
     * spell-target validation paths: UI/AI enumeration ({@link ValidTargetService}), the
     * multi-target cast path ({@link #validateMultiSpellTargets}) and the single-target cast path
     * ({@link #checkSpellTargeting}). Checks protection (color/type/subtype), can't-be-targeted
     * (spell color / any spell / non-color sources), shroud, hexproof, granted hexproof, and
     * hexproof-from-color, returning the reason a permanent can't legally be targeted or empty if
     * it is structurally legal. It deliberately does NOT apply the card's {@code TargetFilter} or
     * the per-effect {@code @ValidatesTarget} validators — those are layered on by each entry point
     * (filters via list/position bookkeeping; validators as the shared type-narrowing mechanism).
     */
    public Optional<GameText> checkSpellPermanentTargetableReason(GameData gameData, Permanent target, Card card, UUID controllerId) {
        return checkSpellPermanentTargetableReason(gameData, target, card, controllerId,
                card.getCastingCostsAndSpellEffects(), card.getTargetFilter());
    }

    public Optional<GameText> checkSpellPermanentTargetableReason(GameData gameData, Permanent target, Card card,
                                                                UUID controllerId, List<CardEffect> sourceEffects,
                                                                TargetFilter targetFilter) {
        String peaceTalks = peaceTalksUntargetableReason(gameData);
        if (peaceTalks != null) {
            return Optional.of(GameText.plain(peaceTalks));
        }
        GameText protectionReason = checkSpellProtection(gameData, target, card, controllerId, true);
        if (protectionReason != null) {
            return Optional.of(protectionReason);
        }
        GameText untargetable = untargetableReason(gameData, target, controllerId);
        if (untargetable != null) {
            return Optional.of(untargetable);
        }
        if (card != null && gameQueryService.cantBeTargetedByWallOnlySources(gameData, target)
                && sourceCanTargetOnlyWalls(card, sourceEffects, targetFilter)) {
            return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, target),
                    " can't be targeted by spells or abilities that can target only Walls"));
        }
        return Optional.empty();
    }

    public boolean sourceCanTargetOnlyWalls(Card sourceCard, List<CardEffect> sourceEffects,
                                            TargetFilter targetFilter) {
        return sourceCanTargetOnlyWalls(sourceCard, sourceEffects, targetFilter, List.of());
    }

    public boolean sourceCanTargetOnlyWalls(Card sourceCard, List<CardEffect> sourceEffects,
                                            TargetFilter targetFilter, List<TargetFilter> targetFilters) {
        ChooseOneEffect modal = sourceEffects == null ? null : sourceEffects.stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst().orElse(null);
        if (modal == null && sourceCard != null) {
            modal = sourceCard.getSpellEffects().stream()
                    .filter(ChooseOneEffect::isCastersModal)
                    .map(ChooseOneEffect.class::cast)
                    .findFirst().orElse(null);
        }
        if (modal != null) {
            return modal.options().stream().allMatch(this::modeCanTargetOnlyWalls);
        }

        List<TargetFilter> allTargetFilters = targetFilters != null && !targetFilters.isEmpty()
                ? targetFilters
                : sourceCard == null ? List.of() : sourceCard.getMultiTargetFilters();
        if (!allTargetFilters.isEmpty()) {
            return allTargetFilters.stream().allMatch(this::targetFilterCanTargetOnlyWalls);
        }
        if (targetFilter != null) {
            return targetFilterCanTargetOnlyWalls(targetFilter);
        }
        if (sourceEffects == null || EffectResolution.allowsPlayerTargets(sourceEffects)) {
            return false;
        }
        return EffectResolution.declaredPermanentRestriction(sourceEffects)
                .map(this::permanentPredicateAllowsOnlyWalls)
                .orElse(false);
    }

    private boolean modeCanTargetOnlyWalls(ChooseOneEffect.ChooseOneOption mode) {
        if (mode.targetFilters() != null && !mode.targetFilters().isEmpty()) {
            return mode.targetFilters().stream().allMatch(this::targetFilterCanTargetOnlyWalls);
        }
        if (mode.targetFilter() != null) {
            return targetFilterCanTargetOnlyWalls(mode.targetFilter());
        }
        if (EffectResolution.allowsPlayerTargets(mode.effects())) {
            return false;
        }
        return EffectResolution.declaredPermanentRestriction(mode.effects())
                .map(this::permanentPredicateAllowsOnlyWalls)
                .orElse(false);
    }

    private boolean targetFilterCanTargetOnlyWalls(TargetFilter targetFilter) {
        if (targetFilter instanceof PermanentPredicateTargetFilter filter) {
            return permanentPredicateAllowsOnlyWalls(filter.predicate());
        }
        if (targetFilter instanceof ControlledPermanentPredicateTargetFilter filter) {
            return permanentPredicateAllowsOnlyWalls(filter.predicate());
        }
        return false;
    }

    private boolean permanentPredicateAllowsOnlyWalls(PermanentPredicate predicate) {
        if (predicate instanceof PermanentHasSubtypePredicate subtype) {
            return subtype.subtype() == CardSubtype.WALL;
        }
        if (predicate instanceof PermanentHasAnySubtypePredicate subtypes) {
            return subtypes.subtypes().size() == 1 && subtypes.subtypes().contains(CardSubtype.WALL);
        }
        if (predicate instanceof PermanentAllOfPredicate allOf) {
            return !allOf.predicates().isEmpty()
                    && allOf.predicates().stream().anyMatch(this::permanentPredicateAllowsOnlyWalls);
        }
        if (predicate instanceof PermanentAnyOfPredicate anyOf) {
            return !anyOf.predicates().isEmpty()
                    && anyOf.predicates().stream().allMatch(this::permanentPredicateAllowsOnlyWalls);
        }
        return false;
    }

    /**
     * Permanent-target structural check for triggered abilities — same as
     * {@link #checkSpellPermanentTargetableReason} but ignores Peace Talks, which only blocks
     * spells and activated abilities.
     */
    public Optional<GameText> checkTriggeredPermanentTargetableReason(GameData gameData, Permanent target, Card card, UUID controllerId) {
        GameText protectionReason = checkSpellProtection(gameData, target, card, controllerId, false);
        if (protectionReason != null) {
            return Optional.of(protectionReason);
        }
        GameText untargetable = untargetableReason(gameData, target, controllerId);
        if (untargetable != null) {
            return Optional.of(untargetable);
        }
        return Optional.empty();
    }

    private String peaceTalksUntargetableReason(GameData gameData) {
        if (gameQueryService.isPeaceTalksActive(gameData)) {
            return "Players and permanents can't be the targets of spells or activated abilities";
        }
        return null;
    }

    /** Peace Talks only blocks spells and activated abilities — not triggered abilities. */
    private boolean isBlockedByPeaceTalksForEntry(GameData gameData, StackEntry entry) {
        if (!gameQueryService.isPeaceTalksActive(gameData)) {
            return false;
        }
        StackEntryType type = entry.getEntryType();
        return type != StackEntryType.TRIGGERED_ABILITY;
    }

    private GameText checkSpellProtection(GameData gameData, Permanent target, Card card, UUID sourcePlayerId,
                                        boolean sourceIsSpell) {
        if (card.hasType(CardType.INSTANT)
                && gameQueryService.hasHexproofFromCardType(gameData, target, CardType.INSTANT, sourcePlayerId)) {
            return GameText.of(FaceDownVisibility.ref(gameData, target), " has hexproof from instants");
        }
        if (gameQueryService.hasProtectionFromOpponents(gameData, target, sourcePlayerId)) {
            return GameText.of(FaceDownVisibility.ref(gameData, target),
                    " has protection from the source's controller");
        }
        Set<CardColor> effectiveColors = gameQueryService.getEffectiveCardColors(gameData, card);
        if (!effectiveColors.isEmpty()
                && ((sourceIsSpell && gameQueryService.hasProtectionFromColoredSpells(gameData, target))
                || gameQueryService.hasProtectionFromColoredSpellSource(gameData, target, card))) {
            return GameText.of(FaceDownVisibility.ref(gameData, target), " has protection from colored spells");
        }
        for (CardColor color : effectiveColors) {
            if (gameQueryService.hasProtectionFrom(gameData, target, color)) {
                return GameText.of(FaceDownVisibility.ref(gameData, target),
                        " has protection from " + color.name().toLowerCase());
            }
        }
        if (gameQueryService.hasProtectionFromSourceCardTypes(gameData, target, card)) {
            return GameText.of(FaceDownVisibility.ref(gameData, target),
                    " has protection from " + card.getType().getDisplayName().toLowerCase() + "s");
        }
        if (gameQueryService.hasProtectionFromSourceSubtypes(gameData, target, card)) {
            return GameText.of(FaceDownVisibility.ref(gameData, target), " has protection from source's subtype");
        }
        if (gameQueryService.hasProtectionFromSource(gameData, target, card, sourcePlayerId)) {
            return GameText.of(FaceDownVisibility.ref(gameData, target), " has protection from this source");
        }
        if (sourcePlayerId != null) {
            GameText hexReason = hexproofFromColorReason(gameData, target, card, sourcePlayerId);
            if (hexReason != null) return hexReason;
        }
        for (CardColor color : effectiveColors) {
            if (gameQueryService.cantBeTargetedBySourceColor(gameData, target, color, sourcePlayerId, sourceIsSpell)) {
                return GameText.of(FaceDownVisibility.ref(gameData, target), " can't be the target of "
                        + color.name().toLowerCase() + " spells");
            }
        }
        if (gameQueryService.cantBeTargetedByAnySpell(gameData, target)) {
            return GameText.of(FaceDownVisibility.ref(gameData, target), " can't be the target of spells");
        }
        if (gameQueryService.cantBeTargetedByNonColorSources(gameData, target, card, sourcePlayerId)) {
            return nonColorSourceRestrictionMessage(gameData, target);
        }
        if (card.isAura() && gameQueryService.cantBeTargetedByAuraSpells(gameData, target)) {
            return GameText.of(FaceDownVisibility.ref(gameData, target), " can't be enchanted by other Auras");
        }
        return null;
    }

    private void validateMultiTargetCount(List<UUID> targetIds, int min, int max) {
        validateMultiTargetCount(targetIds, min, max, null, false);
    }

    /**
     * Validates target count and uniqueness.
     * <p>
     * By default, all targets must be globally unique across all groups — this matches the
     * common MTG pattern where separate "target" words imply distinct objects. Cards whose
     * oracle text does NOT use "another" and whose target filters can overlap must set
     * {@code allowSharedTargets = true} to opt in to the CR 601.2c rule that allows the same
     * permanent across different target groups (within-group uniqueness is still enforced).
     */
    private void validateMultiTargetCount(List<UUID> targetIds, int min, int max,
                                          List<TargetGroup> spellTargets, boolean allowSharedTargets) {
        validateMultiTargetCount(targetIds, min, max, spellTargets, allowSharedTargets, false);
    }

    private void validateMultiTargetCount(List<UUID> targetIds, int min, int max,
                                          List<TargetGroup> spellTargets, boolean allowSharedTargets,
                                          boolean allowSharedTargetsWithinGroup) {
        validateMultiTargetCount(targetIds, min, max, spellTargets, allowSharedTargets,
                allowSharedTargetsWithinGroup, null);
    }

    private void validateMultiTargetCount(List<UUID> targetIds, int min, int max,
                                          List<TargetGroup> spellTargets, boolean allowSharedTargets,
                                          boolean allowSharedTargetsWithinGroup,
                                          List<Integer> targetGroupSizes) {
        if (targetIds == null || targetIds.size() < min || targetIds.size() > max) {
            if (min == max) {
                throw new IllegalStateException("Must choose " + min + " targets. Must target between "
                        + min + " and " + max + " targets");
            }
            throw new IllegalStateException("Must target between " + min + " and " + max + " targets");
        }
        if (allowSharedTargets && spellTargets == null) {
            return;
        }
        if (allowSharedTargets && allowSharedTargetsWithinGroup) {
            return;
        }
        if (allowSharedTargets && spellTargets != null && spellTargets.size() > 1) {
            // Shared targets are legal across groups; enforce uniqueness within each target group.
            int consumed = 0;
            java.util.Map<Integer, Set<UUID>> targetsByScope = new java.util.HashMap<>();
            for (TargetGroup group : spellTargets) {
                int groupSize = targetGroupSizes != null && group.getIndex() < targetGroupSizes.size()
                        ? targetGroupSizes.get(group.getIndex())
                        : Math.min(group.getMaxTargets(), targetIds.size() - consumed);
                if (groupSize < 0 || consumed + groupSize > targetIds.size()) {
                    throw new IllegalStateException("Target group sizes do not match the target list");
                }
                List<UUID> groupTargets = targetIds.subList(consumed, consumed + groupSize);
                if (new HashSet<>(groupTargets).size() != groupTargets.size()) {
                    throw new IllegalStateException("All targets must be different");
                }
                if (group.getDistinctScope() >= 0) {
                    Set<UUID> scopeTargets = targetsByScope.computeIfAbsent(group.getDistinctScope(),
                            ignored -> new HashSet<>());
                    for (UUID groupTarget : groupTargets) {
                        if (!scopeTargets.add(groupTarget)) {
                            throw new IllegalStateException("All targets must be different");
                        }
                    }
                }
                consumed += groupSize;
            }
        } else {
            // Default: global uniqueness across all targets
            if (new HashSet<>(targetIds).size() != targetIds.size()) {
                throw new IllegalStateException("All targets must be different");
            }
        }
    }

    private int targetCountForGroup(TargetGroup group, List<Integer> targetGroupSizes) {
        if (group.getIndex() >= targetGroupSizes.size()) {
            throw new IllegalStateException("Target group sizes do not match the card's target groups");
        }
        int groupTargetCount = targetGroupSizes.get(group.getIndex());
        if (groupTargetCount < 0) {
            throw new IllegalStateException("Target group size cannot be negative");
        }
        return groupTargetCount;
    }

    private int targetPositionCount(TargetGroup group, List<Integer> targetGroupSizes) {
        return targetGroupSizes == null || targetGroupSizes.isEmpty()
                ? Math.max(group.getMaxTargets(), group.getKickedMaxTargets())
                : targetCountForGroup(group, targetGroupSizes);
    }

    private boolean targetGroupAllowsPlayerTargets(TargetGroup group, List<CardEffect> groupEffects,
                                                   boolean kicked) {
        TargetFilter filter = group.getFilter(kicked);
        if (filter != null) {
            return filter instanceof AnyTargetPredicateTargetFilter
                    || filter instanceof PlayerPredicateTargetFilter;
        }
        return groupEffects.stream().anyMatch(effect ->
                effect.targetSpec().admits(TargetPredicate.Kind.PLAYER));
    }

    private void validatePlayerPredicate(GameData gameData, UUID controllerId, UUID targetPlayerId, PlayerPredicate predicate, String errorMessage) {
        validatePlayerPredicate(gameData, controllerId, targetPlayerId, predicate, errorMessage, null);
    }

    private void validatePlayerPredicate(GameData gameData, UUID controllerId, UUID targetPlayerId,
                                         PlayerPredicate predicate, String errorMessage, UUID sourcePermanentId) {
        validatePlayerPredicate(gameData, controllerId, targetPlayerId, predicate, errorMessage, sourcePermanentId,
                null);
    }

    /** As above, judged for an ability the source gained through {@code gainLink} (CR 607.5a). */
    private void validatePlayerPredicate(GameData gameData, UUID controllerId, UUID targetPlayerId,
                                         PlayerPredicate predicate, String errorMessage, UUID sourcePermanentId,
                                         String gainLink) {
        if (!matchesPlayerPredicate(gameData, controllerId, targetPlayerId, predicate, sourcePermanentId, null,
                gainLink)) {
            throw new IllegalStateException(errorMessage);
        }
    }

    private FilterContext filterContext(GameData gameData, UUID sourceCardId, UUID controllerId) {
        return FilterContext.of(gameData)
                .withSourceCardId(sourceCardId)
                .withSourceControllerId(controllerId);
    }

    /**
     * The filter context of {@code ability}'s target restrictions, which read the choices made for the abilities
     * linked to it: under its gain link when the source gained it, so a gained ability whose linked "choose" ability
     * wasn't gained with it reads no choice (CR 607.5a).
     */
    private FilterContext abilityFilterContext(GameData gameData, ActivatedAbility ability, UUID sourceCardId,
                                               UUID controllerId) {
        return filterContext(gameData, sourceCardId, controllerId).withGainLink(ability.getGainLink());
    }

    private FilterContext filterContext(GameData gameData, UUID sourceCardId, UUID controllerId,
                                        UUID defendingPlayerId) {
        return filterContext(gameData, sourceCardId, controllerId)
                .withDefendingPlayerId(defendingPlayerId);
    }

    /** The defending player the entry recorded as it triggered, else the one its attacked target names. */
    private UUID defendingPlayerId(GameData gameData, StackEntry entry) {
        return entry.getDefendingPlayerId() != null ? entry.getDefendingPlayerId()
                : gameQueryService.defendingPlayerOfAttackTarget(gameData, entry.getAttackedTargetId());
    }

    /**
     * True when the card-level target filter is merely the first target group's declared filter and
     * {@code group} is a later, unfiltered group, which that filter does not describe.
     */
    private static boolean inheritsFirstGroupFilter(Card card, TargetGroup group, boolean kicked) {
        return !card.getTargetGroups().isEmpty() && card.getTargetGroups().getFirst() != group
                && card.getTargetFilter(kicked) == card.getDeclaredTargetFilter(kicked);
    }

    private TargetFilter getPositionFilter(List<TargetFilter> filters, int index) {
        return index < filters.size() ? filters.get(index) : null;
    }

    private boolean allTargetsGone(List<UUID> ids, Predicate<UUID> existsCheck) {
        return ids != null && !ids.isEmpty() && ids.stream().noneMatch(existsCheck);
    }

    /**
     * True when {@code targetId} is the card id of a (non-ability) spell currently on the stack.
     * Used to route a "spell or permanent" single target (e.g. Glamerdye) to the correct zone.
     */
    public boolean isSpellOnStack(GameData gameData, UUID targetId) {
        return targetId != null && findSpellOnStack(gameData, targetId) != null;
    }

    /** Returns whether the ID identifies any spell or ability currently on the stack. */
    public boolean isStackEntryOnStack(GameData gameData, UUID targetId) {
        return targetId != null && findAnyEntryOnStack(gameData, targetId) != null;
    }

    private StackEntry findSpellOnStack(GameData gameData, UUID targetId) {
        StackEntry entry = findAnyEntryOnStack(gameData, targetId);
        return entry != null && entry.getEntryType() != StackEntryType.TRIGGERED_ABILITY
                && entry.getEntryType() != StackEntryType.ACTIVATED_ABILITY ? entry : null;
    }

    /** The stack object a player's target names: matched by its stack id alone, so a face-down spell's card id names none (CR 708.5). */
    StackEntry findAnyEntryOnStack(GameData gameData, UUID targetId) {
        StackEntry entry = gameQueryService.findStackEntryByCardId(gameData, targetId);
        return entry != null && entry.getTargetableId().equals(targetId) ? entry : null;
    }

    /**
     * Whether {@code targetFilter} can legally match an activated or triggered ability on the stack
     * (not just a spell), which decides whether the candidate lookup includes ability entries
     * ({@link #findAnyEntryOnStack}) or only spells ({@link #findSpellOnStack}). True when the filter
     * explicitly admits abilities: a {@link StackEntryHasTargetPredicate} (an ability that targets,
     * e.g. Siren Stormtamer) or a {@link StackEntryTypeInPredicate} naming an ability type ("counter
     * target activated or triggered ability", Nimble Obstructionist).
     */
    private boolean filterAdmitsAbilityTarget(TargetFilter targetFilter, Boolean kicked) {
        if (!(targetFilter instanceof StackEntryPredicateTargetFilter filter)) {
            return false;
        }
        return predicateAdmitsAbilityTarget(filter.predicateFor(Boolean.TRUE.equals(kicked)));
    }

    private boolean predicateAdmitsAbilityTarget(StackEntryPredicate predicate) {
        if (predicate instanceof StackEntryHasTargetPredicate
                || predicate instanceof StackEntryHasAnyTargetPredicate
                || predicate instanceof StackEntryIsSingleTargetPredicate) {
            return true;
        }
        if (predicate instanceof StackEntryTargetsPermanentPredicate) {
            return true;
        }
        if (predicate instanceof StackEntryTypeInPredicate typeIn) {
            return typeIn.spellTypes().stream().anyMatch(StackEntryType::isAbility);
        }
        if (predicate instanceof StackEntryAllOfPredicate allOf) {
            return allOf.predicates().stream().anyMatch(this::predicateAdmitsAbilityTarget);
        }
        if (predicate instanceof StackEntryAnyOfPredicate anyOf) {
            return anyOf.predicates().stream().anyMatch(this::predicateAdmitsAbilityTarget);
        }
        if (predicate instanceof StackEntryNotPredicate not) {
            return predicateAdmitsAbilityTarget(not.predicate());
        }
        return false;
    }

    public boolean matchesStackEntryPredicate(GameData gameData, StackEntry stackEntry, StackEntryPredicate predicate, UUID controllerId) {
        return matchesStackEntryPredicate(gameData, stackEntry, predicate, controllerId, null);
    }

    public boolean matchesStackEntryPredicate(GameData gameData, StackEntry stackEntry, StackEntryPredicate predicate,
                                              UUID controllerId, Permanent source) {
        return matchesStackEntryPredicate(gameData, stackEntry, predicate, controllerId, source, null, null);
    }

    public boolean matchesStackEntryPredicate(GameData gameData, StackEntry stackEntry, StackEntryPredicate predicate,
                                              UUID controllerId, Permanent source, Integer xValue) {
        return matchesStackEntryPredicate(gameData, stackEntry, predicate, controllerId, source, xValue, null);
    }

    /**
     * Power of a spell on the stack. A base power set while it is on the stack ("it ... has base power and toughness
     * 1/1", Wickerwing Effigy's cast trigger) applies in sublayer 7b, after a characteristic-defining power (7a,
     * CR 613.4a, 613.4b). A characteristic-defining power ("power is equal to the number of creatures you control",
     * CR 604.3) is evaluated from the game state, since the card has no permanent to take it from; otherwise the
     * printed power is used.
     */
    /** The supertypes of the stack entry's card of its own; a spell cast face down keeps only its face-down characteristics. */
    private static Set<CardSupertype> ownSupertypes(GameData gameData, StackEntry stackEntry) {
        return stackEntry.isCastFaceDown() ? stackEntry.getCard().getSupertypes()
                : gameData.supertypesOf(stackEntry.getCard());
    }

    private Integer stackPower(GameData gameData, StackEntry stackEntry) {
        if (stackEntry.getBasePowerOverrideOnEntry() != null) {
            return stackEntry.getBasePowerOverrideOnEntry();
        }
        SetPowerToughnessToAmountEffect cda = stackCharacteristicDefiningEffect(stackEntry);
        if (cda == null) {
            return stackEntry.getCard().getPower();
        }
        return amountEvaluationService.evaluate(gameData, cda.power(), AmountContext.forStackEntry(stackEntry, null));
    }

    /** Toughness of a spell on the stack, computed like {@link #stackPower}. */
    private Integer stackToughness(GameData gameData, StackEntry stackEntry) {
        if (stackEntry.getBaseToughnessOverrideOnEntry() != null) {
            return stackEntry.getBaseToughnessOverrideOnEntry();
        }
        SetPowerToughnessToAmountEffect cda = stackCharacteristicDefiningEffect(stackEntry);
        if (cda == null) {
            return stackEntry.getCard().getToughness();
        }
        return amountEvaluationService.evaluate(gameData, cda.toughness(), AmountContext.forStackEntry(stackEntry, null));
    }

    private SetPowerToughnessToAmountEffect stackCharacteristicDefiningEffect(StackEntry stackEntry) {
        return stackEntry.getCard().getStaticEffects().stream()
                .filter(SetPowerToughnessToAmountEffect.class::isInstance)
                .map(SetPowerToughnessToAmountEffect.class::cast)
                .findFirst()
                .orElse(null);
    }

    /** As the gain-aware overload below, judged for an ability of the source's own. */
    public boolean matchesStackEntryPredicate(GameData gameData, StackEntry stackEntry, StackEntryPredicate predicate,
                                              UUID controllerId, Permanent source, Integer xValue,
                                              Integer sourcePowerAtLastKnown) {
        return matchesStackEntryPredicate(gameData, stackEntry, predicate, controllerId, source, xValue,
                sourcePowerAtLastKnown, null);
    }

    /**
     * Whether {@code stackEntry} matches {@code predicate}, judged for an ability of {@code source} that it gained
     * through {@code gainLink} ({@code null}: one of its own), so "the chosen name / number / parity / player" is what
     * was chosen for that ability's linked abilities, and nothing for a gained ability whose choice wasn't gained with
     * it (CR 607.5a). A spell cast face down is judged by its face-down characteristics alone (CR 708.4).
     */
    public boolean matchesStackEntryPredicate(GameData gameData, StackEntry stackEntry, StackEntryPredicate predicate,
                                              UUID controllerId, Permanent source, Integer xValue,
                                              Integer sourcePowerAtLastKnown, String gainLink) {
        return matchesSeenEntry(gameData, CastingPermissionService.spellAsEffectsSeeIt(stackEntry), predicate,
                controllerId, source, xValue, sourcePowerAtLastKnown, gainLink);
    }

    private boolean matchesSeenEntry(GameData gameData, StackEntry stackEntry, StackEntryPredicate predicate,
                                     UUID controllerId, Permanent source, Integer xValue,
                                     Integer sourcePowerAtLastKnown, String gainLink) {
        if (predicate instanceof StackEntryTruePredicate) {
            return true;
        }
        if (predicate instanceof StackEntrySharesChosenNameWithSourcePredicate) {
            return source != null && stackEntry.getCard() != null
                    && stackEntry.getCard().hasName(source.choicesFor(gainLink).name());
        }
        if (predicate instanceof StackEntryControlledByEnchantedPlayerPredicate) {
            return source != null && source.getAttachedTo() != null
                    && source.getAttachedTo().equals(stackEntry.getControllerId());
        }
        if (predicate instanceof StackEntrySharesNameWithCardExiledWithSourcePredicate) {
            return source != null
                    && gameData.getCardsExiledWith(source.getId(), source.getCard()).stream()
                    .anyMatch(card -> card.getName().equals(stackEntry.getCard().getName()));
        }
        if (predicate instanceof StackEntryIsCardExiledWithSourcePredicate) {
            return source != null
                    && gameData.getCardsExiledWith(source.getId(), source.getCard()).stream()
                    .anyMatch(card -> card.getId().equals(stackEntry.getCard().getId()));
        }
        if (predicate instanceof StackEntryHasTypeShowingOnSourceTrackerPredicate showing) {
            if (source == null || stackEntry.getCard() == null) {
                return false;
            }
            // A tracker list kept for another object (the permanent was a copy of a different Bucket List) is empty.
            Set<CardType> covered = source.getCard().getId().equals(source.getTrackedSpellCardTypesSourceCardId())
                    ? source.getTrackedSpellCardTypes() : Set.of();
            return showing.trackedTypes().stream()
                    .anyMatch(type -> !covered.contains(type) && stackEntry.getCard().hasType(type));
        }
        if (predicate instanceof StackEntryIsCardEnchantedBySourcePredicate) {
            return source != null && source.getAttachedTo() != null && stackEntry.getCard() != null
                    && source.getAttachedTo().equals(stackEntry.getCard().getId());
        }
        if (predicate instanceof StackEntryTypeInPredicate typeInPredicate) {
            // Combat damage put on the stack is not an ability, so it never matches an ability type.
            if (stackEntry.getEffectsToResolve().stream().anyMatch(CombatDamageResolutionEffect.class::isInstance)) {
                return false;
            }
            if (typeInPredicate.spellTypes().contains(stackEntry.getEntryType())) {
                return true;
            }
            // A spell whose card gained a card type from a static grant (Encroaching Mycosynth) has that
            // type while on the stack, so "artifact spell" targeting matches it. A spell is entered on the
            // stack with one spell type, so an artifact creature spell also matches "creature spell".
            if (stackEntry.getCard() == null
                    || stackEntry.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                    || stackEntry.getEntryType() == StackEntryType.TRIGGERED_ABILITY) {
                return false;
            }
            return typeInPredicate.spellTypes().contains(StackEntryType.ARTIFACT_SPELL)
                    && gameQueryService.cardHasType(stackEntry.getCard(), CardType.ARTIFACT, gameData,
                    stackEntry.getControllerId())
                    || typeInPredicate.spellTypes().contains(StackEntryType.CREATURE_SPELL)
                    && gameQueryService.cardHasType(stackEntry.getCard(), CardType.CREATURE, gameData,
                    stackEntry.getControllerId());
        }
        if (predicate instanceof StackEntryColorInPredicate colorInPredicate) {
            return gameQueryService.getEffectiveSpellColors(gameData, stackEntry).stream()
                    .anyMatch(colorInPredicate.colors()::contains);
        }
        if (predicate instanceof StackEntrySourceIsColorlessPredicate) {
            if (stackEntry.getSourcePlanarObject() != null) {
                return true;
            }
            if (stackEntry.getSourcePermanentId() != null) {
                Permanent sourcePermanent = gameQueryService.findPermanentById(
                        gameData, stackEntry.getSourcePermanentId());
                if (sourcePermanent != null) {
                    return gameQueryService.getEffectiveColors(gameData, sourcePermanent).isEmpty();
                }
                if (stackEntry.getSourcePermanentSnapshot() != null) {
                    return gameQueryService.getEffectiveColors(
                            gameData, stackEntry.getSourcePermanentSnapshot()).isEmpty();
                }
            }
            return stackEntry.getCard() != null
                    && gameQueryService.getEffectiveSpellColors(gameData, stackEntry).isEmpty();
        }
        if (predicate instanceof StackEntrySourceHasSupertypePredicate sourceSupertype) {
            Permanent sourcePermanent = sourcePermanentForStackEntry(gameData, stackEntry);
            if (sourcePermanent != null) {
                return gameQueryService.hasEffectiveSupertype(gameData, sourcePermanent, sourceSupertype.supertype());
            }
            return stackEntry.getCard() != null
                    && ownSupertypes(gameData, stackEntry).contains(sourceSupertype.supertype());
        }
        if (predicate instanceof StackEntrySourceIsCommanderPredicate) {
            Permanent sourcePermanent = sourcePermanentForStackEntry(gameData, stackEntry);
            if (sourcePermanent == null && stackEntry.getSourcePermanentId() == null) {
                return stackEntry.getCard() != null && gameData.isCommander(stackEntry.getCard().getId());
            }
            return sourcePermanent != null && gameData.isCommander(sourcePermanent);
        }
        if (predicate instanceof StackEntryIsLoyaltyAbilityPredicate) {
            return stackEntry.isLoyaltyAbility();
        }
        if (predicate instanceof StackEntryIsMulticoloredPredicate) {
            return gameQueryService.getEffectiveSpellColors(gameData, stackEntry).size() >= 2;
        }
        if (predicate instanceof StackEntryCardTypeInPredicate cardTypeInPredicate) {
            if (stackEntry.getSourcePermanentId() != null) {
                Permanent abilitySource = gameQueryService.findPermanentById(
                        gameData, stackEntry.getSourcePermanentId());
                if (abilitySource == null) {
                    abilitySource = stackEntry.getSourcePermanentSnapshot();
                }
                if (abilitySource != null) {
                    return gameQueryService.getEffectiveCardTypes(gameData, abilitySource).stream()
                            .anyMatch(cardTypeInPredicate.cardTypes()::contains);
                }
            }
            return cardTypeInPredicate.cardTypes().stream().anyMatch(stackEntry.getCard()::hasType);
        }
        if (predicate instanceof StackEntrySubtypeInPredicate subtypeInPredicate) {
            // A subtype the spell gained on the stack (Wickerwing Effigy's "it becomes a black Bird") counts too.
            Card stackCard = stackEntry.getCard();
            return subtypeInPredicate.subtypes().stream()
                    .anyMatch(subtype -> stackEntry.getGrantedSubtypesOnEntry().contains(subtype)
                            || gameQueryService.cardHasSubtype(stackCard, subtype, gameData, stackCard.getOwnerId()));
        }
        if (predicate instanceof StackEntrySupertypeInPredicate supertypeInPredicate) {
            return ownSupertypes(gameData, stackEntry).stream()
                    .anyMatch(supertypeInPredicate.supertypes()::contains);
        }
        if (predicate instanceof StackEntryIsSingleTargetPredicate) {
            return stackEntry.isSingleTarget();
        }
        if (predicate instanceof StackEntryHasAnyTargetPredicate) {
            return stackEntry.hasAnyTarget();
        }
        if (predicate instanceof StackEntryHasTargetPredicate) {
            // Matches any spell or ability — per rules (e.g. Spellskite), activation is legal
            // even if the targeted spell/ability has no targets; resolution handles that case.
            return true;
        }
        if (predicate instanceof StackEntryHasXInManaCostPredicate) {
            return !stackEntry.isCastFaceDown() && gameData.manaCostOf(stackEntry.getCard()) != null
                    && gameData.manaCostOf(stackEntry.getCard()).hasX();
        }
        if (predicate instanceof StackEntryIsFirstSpellOfKindThisTurnPredicate firstOfKind) {
            UUID casterId = stackEntry.getControllerId();
            UUID sourceCardId = source == null ? null : source.getOriginalCard().getId();
            if (stackEntry.isUncastCopy() || casterId == null) {
                return false;
            }
            List<Card> spellsCastThisTurn = gameData.getSpellsCastThisTurn(casterId);
            return firstOfKind.kinds().stream().anyMatch(kind -> predicateEvaluationService.matchesCardPredicate(
                            stackEntry.getCard(), kind, sourceCardId, gameData, casterId)
                    && spellsCastThisTurn.stream().filter(spell -> predicateEvaluationService.matchesCardPredicate(
                            spell, kind, sourceCardId, gameData, casterId)).count() == 1);
        }
        if (predicate instanceof StackEntryIsNthSpellCastThisTurnPredicate nthSpell) {
            return gameData.getSpellCastOrdinalThisTurn(stackEntry.getTargetableId()) == nthSpell.spellNumber();
        }
        if (predicate instanceof StackEntryManaValuePredicate manaValuePredicate) {
            return gameData.spellManaValueOf(stackEntry) == manaValuePredicate.manaValue();
        }
        if (predicate instanceof StackEntryMaxManaValuePredicate maxManaValuePredicate) {
            int manaValue = gameData.spellManaValueOf(stackEntry);
            return manaValue <= maxManaValuePredicate.maxManaValue();
        }
        if (predicate instanceof StackEntryColoredManaSpentPredicate) {
            return !gameData.getSpellCastColorsSpent(stackEntry.getCard().getId()).isEmpty();
        }
        if (predicate instanceof StackEntrySnowManaOfItsColorSpentPredicate) {
            UUID spellCardId = stackEntry.getCard().getId();
            return gameQueryService.getEffectiveSpellColors(gameData, stackEntry).stream()
                    .map(color -> ManaColor.valueOf(color.name()))
                    .anyMatch(color -> gameData.getSpellCastSnowManaSpentByColor(spellCardId, color) > 0);
        }
        if (predicate instanceof StackEntryManaSpentLessThanManaValuePredicate) {
            int manaValue = gameData.spellManaValueOf(stackEntry);
            return stackEntry.getManaSpentToCast() < manaValue;
        }
        if (predicate instanceof StackEntryManaValueEqualsXPredicate) {
            // When X is unknown (target enumeration before X is chosen), match permissively —
            // any spell is potentially a legal target since X can be any non-negative integer.
            // A face-down spell has no mana cost, so its mana value is 0 (CR 708.2).
            int manaValue = gameData.spellManaValueOf(stackEntry);
            return xValue == null || manaValue == xValue;
        }
        if (predicate instanceof StackEntryManaValueEqualsSourceCountersPredicate equalsCounters) {
            if (source == null) {
                return false;
            }
            int manaValue = gameData.spellManaValueOf(stackEntry);
            return manaValue == source.getCounterCount(equalsCounters.counterType());
        }
        if (predicate instanceof StackEntryManaValueEqualsSourceChosenNumberPredicate) {
            if (source == null) {
                return false;
            }
            Integer chosenNumber = source.choicesFor(gainLink).number();
            return chosenNumber != null && gameData.spellManaValueOf(stackEntry) == chosenNumber;
        }
        if (predicate instanceof StackEntryManaValueGreaterThanControllerExperienceCountersPredicate) {
            if (controllerId == null) {
                return false;
            }
            int manaValue = gameData.spellManaValueOf(stackEntry);
            int experienceCounters = gameData.playerExperienceCounters.getOrDefault(controllerId, 0);
            return manaValue > experienceCounters;
        }
        if (predicate instanceof StackEntryManaValueEqualsSourcePowerPredicate) {
            if (source == null) {
                return false;
            }
            int manaValue = gameData.spellManaValueOf(stackEntry);
            return manaValue == predicateEvaluationService.sourcePower(gameData, source);
        }
        if (predicate instanceof StackEntryManaValueAtMostSourcePowerPredicate) {
            if (source == null) {
                return false;
            }
            int manaValue = gameData.spellManaValueOf(stackEntry);
            int sourcePower = sourcePowerAtLastKnown != null
                    ? sourcePowerAtLastKnown : predicateEvaluationService.sourcePower(gameData, source);
            return manaValue <= sourcePower;
        }
        if (predicate instanceof StackEntryManaValuePowerOrToughnessEqualsPredicate fixedNumber) {
            int manaValue = gameData.spellManaValueOf(stackEntry);
            Integer power = stackPower(gameData, stackEntry);
            Integer toughness = stackToughness(gameData, stackEntry);
            return manaValue == fixedNumber.number()
                    || power != null && power == fixedNumber.number()
                    || toughness != null && toughness == fixedNumber.number();
        }
        if (predicate instanceof StackEntryPowerOrToughnessAtMostPredicate atMost) {
            Integer power = stackPower(gameData, stackEntry);
            Integer toughness = stackToughness(gameData, stackEntry);
            return power != null && power <= atMost.maxValue()
                    || toughness != null && toughness <= atMost.maxValue();
        }
        if (predicate instanceof StackEntryManaValuePowerOrToughnessEqualsSourceChosenNumberPredicate) {
            if (source == null) {
                return false;
            }
            Integer chosenNumber = source.choicesFor(gainLink).number();
            if (chosenNumber == null) {
                return false;
            }
            int manaValue = gameData.spellManaValueOf(stackEntry);
            Integer power = gameQueryService.getEffectiveCardPower(gameData, stackEntry.getCard());
            Integer toughness = gameQueryService.getEffectiveCardToughness(gameData, stackEntry.getCard());
            return manaValue == chosenNumber
                    || power != null && power.equals(chosenNumber)
                    || toughness != null && toughness.equals(chosenNumber);
        }
        if (predicate instanceof StackEntryManaValueParityMatchesSourceChosenParityPredicate) {
            ManaValueParity parity = source == null ? null : source.choicesFor(gainLink).manaValueParity();
            return parity != null && parity.matches(gameData.spellManaValueOf(stackEntry));
        }
        if (predicate instanceof StackEntryManaValueAtMostAmountPredicate atMostAmount) {
            int amount = amountEvaluationService.evaluate(gameData, atMostAmount.amount(),
                    AmountContext.forEstimation(controllerId));
            return gameData.spellManaValueOf(stackEntry) <= amount;
        }
        if (predicate instanceof StackEntryManaValueAtMostControlledCountPredicate atMostPredicate) {
            int count = countControlledMatching(gameData, controllerId, atMostPredicate.countFilter());
            return gameData.spellManaValueOf(stackEntry) <= count;
        }
        if (predicate instanceof StackEntryManaValueAtMostControllerGraveyardCountPredicate) {
            UUID targetControllerId = stackEntry.getControllerId();
            if (targetControllerId == null) {
                return false;
            }
            int count = countCardsInGraveyard(gameData, targetControllerId);
            return gameData.spellManaValueOf(stackEntry) <= count;
        }
        if (predicate instanceof StackEntrySharesColorOrManaValueWithImprintedCardPredicate) {
            if (source == null) {
                return false;
            }
            Card imprintedCard = gameData.getImprintedCard(source.getCard());
            if (imprintedCard == null || gameData.findExiledCard(imprintedCard.getId()) == null) {
                return false;
            }
            boolean sharesColor = gameQueryService.getEffectiveCardColors(gameData, imprintedCard).stream()
                    .anyMatch(gameQueryService.getEffectiveSpellColors(gameData, stackEntry)::contains);
            int spellManaValue = gameData.spellManaValueOf(stackEntry);
            return sharesColor || spellManaValue == gameData.manaValueOf(imprintedCard);
        }
        if (predicate instanceof StackEntryControlledByChosenPlayerPredicate) {
            UUID chosenPlayerId = source == null ? null : source.choicesFor(gainLink).player();
            return chosenPlayerId != null && chosenPlayerId.equals(stackEntry.getControllerId());
        }
        if (predicate instanceof StackEntryControlledByPredicate) {
            return stackEntry.getControllerId().equals(controllerId);
        }
        if (predicate instanceof StackEntryNotTargetedByNamedCreatureAbilityPredicate notTargeted) {
            if (source == null || stackEntry.getCard() == null) {
                return false;
            }
            UUID candidateCardId = stackEntry.getTargetableId();
            for (StackEntry ability : gameData.stack) {
                if ((ability.getEntryType() != StackEntryType.ACTIVATED_ABILITY
                        && ability.getEntryType() != StackEntryType.TRIGGERED_ABILITY)
                        || ability.getCard() == null
                        || !ability.getCard().hasType(CardType.CREATURE)
                        || !notTargeted.creatureName().equals(ability.getCard().getName())
                        || source.getId().equals(ability.getSourcePermanentId())) {
                    continue;
                }
                if (candidateCardId.equals(ability.getTargetId())
                        || ability.getDeclaredTargetIds().contains(candidateCardId)) {
                    return false;
                }
            }
            return true;
        }
        if (predicate instanceof StackEntryCastFromZonePredicate castFrom) {
            return stackEntry.wasCastFrom(castFrom.sourceZone());
        }
        if (predicate instanceof StackEntryCastFromOwnersHandPredicate) {
            return stackEntry.getSourceZone() == Zone.HAND;
        }
        if (predicate instanceof StackEntryCastWithAdventurePredicate) {
            return stackEntry.isCastWithAdventure();
        }
        if (predicate instanceof StackEntryCardIdPredicate cardId) {
            return stackEntry.getCard() != null && cardId.cardId().equals(stackEntry.getCard().getId());
        }
        if (predicate instanceof StackEntryCastWithWarpCostPredicate) {
            return stackEntry.isCastWithWarp();
        }
        if (predicate instanceof StackEntryCastAsPrepareSpellPredicate) {
            return stackEntry.isCastAsPrepareSpell();
        }
        if (predicate instanceof StackEntryCastWithTeamworkPredicate) {
            return stackEntry.isTeamworkCostPaid();
        }
        if (predicate instanceof StackEntryIsCopyPredicate copyPredicate) {
            return copyPredicate.castCopy()
                    ? stackEntry.isCopy() && stackEntry.isCastCopy()
                    : stackEntry.isCopy() && !stackEntry.isCastCopy();
        }
        if (predicate instanceof StackEntryKickedPredicate) {
            return stackEntry.wasKicked();
        }
        if (predicate instanceof StackEntryControllerPoisonCountersAtLeastPredicate poisoned) {
            return gameData.playerPoisonCounters.getOrDefault(stackEntry.getControllerId(), 0)
                    >= poisoned.minimumPoisonCounters();
        }
        if (predicate instanceof StackEntryIsModalSpellPredicate) {
            return stackEntry.getModalModeCount() != null;
        }
        if (predicate instanceof StackEntryTargetsYourPermanentPredicate) {
            return targetsAPermanentControlledBy(gameData, stackEntry, controllerId);
        }
        if (predicate instanceof StackEntryTargetsYouOrCreatureYouControlPredicate) {
            return targetsPlayerOrCreatureControlledBy(gameData, stackEntry, controllerId);
        }
        if (predicate instanceof StackEntryTargetsYouPredicate) {
            return targetsPlayer(stackEntry, controllerId);
        }
        if (predicate instanceof StackEntryTargetsAnyPlayerPredicate) {
            return targetsAnyPlayer(gameData, stackEntry);
        }
        if (predicate instanceof StackEntryTargetsOpponentPredicate) {
            return targetsOpponentOf(gameData, stackEntry, controllerId);
        }
        if (predicate instanceof StackEntryTargetsSourcePredicate) {
            return source != null && targetsPermanent(stackEntry, source.getId());
        }
        if (predicate instanceof StackEntryIsFromSourcePermanentPredicate) {
            return source != null && source.getId().equals(stackEntry.getSourcePermanentId());
        }
        if (predicate instanceof StackEntryTargetsPermanentPredicate targetsPermanent) {
            return targetsAnyMatchingPermanent(gameData, stackEntry, targetsPermanent.filter(), controllerId, source,
                    gainLink);
        }
        if (predicate instanceof StackEntryTargetsOnlySingleCreaturePredicate) {
            return targetsOnlySingleCreature(gameData, stackEntry);
        }
        if (predicate instanceof StackEntryTargetsOnlySinglePermanentOrPlayerPredicate) {
            return targetsOnlySinglePermanentOrPlayer(gameData, stackEntry);
        }
        if (predicate instanceof StackEntryHasOneTargetPredicate) {
            return hasOneTarget(stackEntry);
        }
        if (predicate instanceof StackEntryCouldTargetAnotherPermanentPredicate) {
            // Judged by the spell-cast trigger collector, which enumerates the spell's legal targets.
            return false;
        }
        if (predicate instanceof StackEntryAnyOfPredicate anyOfPredicate) {
            for (StackEntryPredicate nested : anyOfPredicate.predicates()) {
                if (matchesSeenEntry(gameData, stackEntry, nested, controllerId, source, xValue,
                        sourcePowerAtLastKnown, gainLink)) {
                    return true;
                }
            }
            return false;
        }
        if (predicate instanceof StackEntryAllOfPredicate allOfPredicate) {
            for (StackEntryPredicate nested : allOfPredicate.predicates()) {
                if (!matchesSeenEntry(gameData, stackEntry, nested, controllerId, source, xValue,
                        sourcePowerAtLastKnown, gainLink)) {
                    return false;
                }
            }
            return true;
        }
        if (predicate instanceof StackEntryNotPredicate notPredicate) {
            return !matchesSeenEntry(gameData, stackEntry, notPredicate.predicate(), controllerId, source,
                    xValue, sourcePowerAtLastKnown, gainLink);
        }
        return false;
    }

    private Permanent sourcePermanentForStackEntry(GameData gameData, StackEntry stackEntry) {
        if (stackEntry.getSourcePermanentId() != null) {
            Permanent sourcePermanent = gameQueryService.findPermanentById(
                    gameData, stackEntry.getSourcePermanentId());
            if (sourcePermanent != null) {
                return sourcePermanent;
            }
        }
        return stackEntry.getSourcePermanentSnapshot();
    }

    private int countControlledMatching(GameData gameData, UUID controllerId, PermanentPredicate filter) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return 0;
        FilterContext ctx = FilterContext.of(gameData).withSourceControllerId(controllerId);
        int count = 0;
        for (Permanent p : battlefield) {
            if (predicateEvaluationService.matchesPermanentPredicate(p, filter, ctx)) {
                count++;
            }
        }
        return count;
    }

    private int countCardsInGraveyard(GameData gameData, UUID playerId) {
        return (int) gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .filter(card -> !card.isToken())
                .count();
    }

    private boolean targetsAPermanentControlledBy(GameData gameData, StackEntry stackEntry, UUID controllerId) {
        // Check single target
        if (stackEntry.getTargetId() != null) {
            UUID targetController = gameQueryService.findPermanentController(gameData, stackEntry.getTargetId());
            if (controllerId.equals(targetController)) {
                return true;
            }
        }
        // Check multiple targets
        if (stackEntry.getTargetIds() != null) {
            for (UUID targetId : stackEntry.getTargetIds()) {
                UUID targetController = gameQueryService.findPermanentController(gameData, targetId);
                if (controllerId.equals(targetController)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Whether {@code stackEntry} targets a permanent matching {@code filter}, judged from {@code controllerId} and the
     * ability's {@code source} ("other permanents you control": not the source itself).
     */
    private boolean targetsAnyMatchingPermanent(GameData gameData, StackEntry stackEntry,
                                                 PermanentPredicate filter, UUID controllerId, Permanent source,
                                                 String gainLink) {
        FilterContext ctx = FilterContext.of(gameData).withSourceControllerId(controllerId).withGainLink(gainLink);
        if (source != null) {
            ctx = ctx.withSourcePermanentId(source.getId()).withSourceCardId(source.getOriginalCard().getId());
        }
        if (stackEntry.getTargetId() != null && matchesTarget(gameData, stackEntry.getTargetId(), filter, ctx)) {
            return true;
        }
        if (stackEntry.getTargetIds() != null) {
            for (UUID targetId : stackEntry.getTargetIds()) {
                if (matchesTarget(gameData, targetId, filter, ctx)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean targetsOnlySingleCreature(GameData gameData, StackEntry stackEntry) {
        List<UUID> targetIds = new ArrayList<>();
        if (stackEntry.getTargetId() != null) {
            targetIds.add(stackEntry.getTargetId());
        }
        targetIds.addAll(stackEntry.getDeclaredTargetIds());
        if (targetIds.isEmpty() || targetIds.stream().distinct().count() != 1) {
            return false;
        }
        Permanent target = gameQueryService.findPermanentById(gameData, targetIds.getFirst());
        return target != null && gameQueryService.isCreature(gameData, target);
    }

    /**
     * Whether {@code stackEntry} has a single target: one target, chosen once (a permanent, a player, a spell or a card
     * outside the battlefield).
     */
    private boolean hasOneTarget(StackEntry stackEntry) {
        if (stackEntry.isNonTargeting()) {
            return false;
        }
        if (stackEntry.getTargetId() != null) {
            return stackEntry.getDeclaredTargetIds().isEmpty() && stackEntry.getTargetCardIds().size() <= 1
                    && (stackEntry.getTargetCardIds().isEmpty()
                    || stackEntry.getTargetCardIds().getFirst().equals(stackEntry.getTargetId()));
        }
        return stackEntry.getDeclaredTargetIds().size() + stackEntry.getTargetCardIds().size() == 1;
    }

    private boolean targetsOnlySinglePermanentOrPlayer(GameData gameData, StackEntry stackEntry) {
        if (!stackEntry.getTargetCardIds().isEmpty()) {
            return false;
        }

        List<UUID> targetIds = new ArrayList<>();
        if (stackEntry.getTargetId() != null) {
            targetIds.add(stackEntry.getTargetId());
        }
        targetIds.addAll(stackEntry.getDeclaredTargetIds());
        if (targetIds.isEmpty() || targetIds.stream().distinct().count() != 1) {
            return false;
        }

        UUID targetId = targetIds.getFirst();
        return gameData.playerIds.contains(targetId)
                || gameQueryService.findPermanentById(gameData, targetId) != null;
    }

    private boolean matchesTarget(GameData gameData, UUID targetId, PermanentPredicate filter, FilterContext ctx) {
        Permanent perm = gameQueryService.findPermanentById(gameData, targetId);
        return perm != null && predicateEvaluationService.matchesPermanentPredicate(perm, filter, ctx);
    }

    private boolean targetsPlayerOrCreatureControlledBy(GameData gameData, StackEntry stackEntry, UUID controllerId) {
        // Check single target
        if (stackEntry.getTargetId() != null) {
            if (targetsPlayerOrCreature(gameData, stackEntry.getTargetId(), controllerId)) {
                return true;
            }
        }
        // Check multiple targets
        if (stackEntry.getTargetIds() != null) {
            for (UUID targetId : stackEntry.getTargetIds()) {
                if (targetsPlayerOrCreature(gameData, targetId, controllerId)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean targetsPlayer(StackEntry stackEntry, UUID controllerId) {
        if (controllerId.equals(stackEntry.getTargetId())) {
            return true;
        }
        if (stackEntry.getTargetIds() != null) {
            for (UUID targetId : stackEntry.getTargetIds()) {
                if (controllerId.equals(targetId)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean targetsOpponentOf(GameData gameData, StackEntry stackEntry, UUID controllerId) {
        if (isOpponentOf(gameData, stackEntry.getTargetId(), controllerId)) {
            return true;
        }
        if (stackEntry.getTargetIds() != null) {
            for (UUID targetId : stackEntry.getTargetIds()) {
                if (isOpponentOf(gameData, targetId, controllerId)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isOpponentOf(GameData gameData, UUID targetId, UUID controllerId) {
        return targetId != null && !targetId.equals(controllerId) && gameData.orderedPlayerIds.contains(targetId);
    }

    private boolean targetsAnyPlayer(GameData gameData, StackEntry stackEntry) {
        if (stackEntry.getTargetId() != null
                && gameData.orderedPlayerIds.contains(stackEntry.getTargetId())) {
            return true;
        }
        if (stackEntry.getTargetIds() != null) {
            for (UUID targetId : stackEntry.getTargetIds()) {
                if (gameData.orderedPlayerIds.contains(targetId)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean targetsPermanent(StackEntry stackEntry, UUID permanentId) {
        if (permanentId.equals(stackEntry.getTargetId())) {
            return true;
        }
        if (stackEntry.getTargetIds() != null) {
            for (UUID targetId : stackEntry.getTargetIds()) {
                if (permanentId.equals(targetId)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean targetsPlayerOrCreature(GameData gameData, UUID targetId, UUID controllerId) {
        // "targets you" — the target is the player themselves
        if (targetId.equals(controllerId)) {
            return true;
        }
        // "targets a creature you control"
        UUID targetController = gameQueryService.findPermanentController(gameData, targetId);
        if (controllerId.equals(targetController)) {
            Permanent perm = gameQueryService.findPermanentById(gameData, targetId);
            if (perm != null && gameQueryService.isCreature(gameData, perm)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Validates a player target that rides alongside a divided-damage cast, where the divided
     * branch owns the cast and the regular single-target validation path never runs (Fiery
     * Justice's "Target opponent gains 5 life" next to its 5 divided damage). Checks that the
     * target is a player matching the card's {@link PlayerPredicateTargetFilter} and that it is
     * targetable (shroud / hexproof).
     */
    public void validateSpellPlayerTarget(GameData gameData, UUID targetPlayerId, UUID controllerId,
                                          PlayerPredicateTargetFilter filter) {
        validateSpellPlayerTarget(gameData, targetPlayerId, controllerId, null, filter);
    }

    public void validateSpellPlayerTarget(GameData gameData, UUID targetPlayerId, UUID controllerId,
                                          Card sourceCard, PlayerPredicateTargetFilter filter) {
        if (targetPlayerId == null || !gameData.playerIds.contains(targetPlayerId)
                || !matchesPlayerPredicate(gameData, controllerId, targetPlayerId, filter.predicate())) {
            throw new IllegalStateException(filter.errorMessage());
        }
        validatePlayerTargetable(gameData, targetPlayerId, controllerId, sourceCard);
    }

    /**
     * Whether {@code targetPlayerId} satisfies {@code predicate} relative to {@code controllerId}.
     * This service owns player-predicate evaluation on the targeting path; other targeting code
     * (including {@code TargetPredicateEvaluationService}) delegates here rather than re-deriving
     * the relation. A {@code null} controller matches no relation, which is what a source with no
     * known controller should do.
     */
    /**
     * How many creatures matching {@code filter} {@code playerId} controls, judged for the effect's source, a permanent
     * that counts as several creatures counting that many times (the count "the most Wizards" compares).
     */
    private int matchingCreatureCount(GameData gameData, UUID playerId, PermanentPredicate filter, UUID controllerId,
                                      UUID sourcePermanentId) {
        FilterContext context = FilterContext.of(gameData).withSourceControllerId(controllerId)
                .withSourcePermanentId(sourcePermanentId);
        int count = 0;
        for (Permanent permanent : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
            if (predicateEvaluationService.matchesPermanentPredicate(permanent, filter, context)) {
                count += CreatureCountSupport.countsCreatures(filter)
                        ? CreatureCountSupport.creatureCount(gameData, permanent, gameQueryService) : 1;
            }
        }
        return count;
    }

    public boolean matchesPlayerPredicate(GameData gameData, UUID controllerId, UUID targetPlayerId, PlayerPredicate predicate) {
        return matchesPlayerPredicate(gameData, controllerId, targetPlayerId, predicate, null);
    }

    /**
     * Source-aware overload. {@code sourcePermanentId} is the permanent the spell or ability came
     * from, needed by source-relative predicates such as
     * {@link PlayerDamagedBySourceThisTurnPredicate}; a {@code null} source matches no player for
     * those, so a targeting path that cannot supply one rejects rather than over-allows.
     */
    public boolean matchesPlayerPredicate(GameData gameData, UUID controllerId, UUID targetPlayerId,
                                          PlayerPredicate predicate, UUID sourcePermanentId) {
        return matchesPlayerPredicate(gameData, controllerId, targetPlayerId, predicate, sourcePermanentId, null);
    }

    /**
     * Event-aware overload. {@code triggeringPlayerId} is the player the triggered ability's event was about (the target
     * choice's, or the stack entry's as it resolves), which {@link PlayerOtherThanTriggeringPlayerPredicate} reads; a
     * {@code null} one matches no player for it.
     */
    public boolean matchesPlayerPredicate(GameData gameData, UUID controllerId, UUID targetPlayerId,
                                          PlayerPredicate predicate, UUID sourcePermanentId,
                                          UUID triggeringPlayerId) {
        return matchesPlayerPredicate(gameData, controllerId, targetPlayerId, predicate, sourcePermanentId,
                triggeringPlayerId, null);
    }

    /**
     * Gain-aware overload: judged for an ability the source gained through {@code gainLink} ({@code null}: one of its
     * own), so "the chosen player" is the one chosen for that ability's linked abilities, and none for a gained ability
     * whose choice wasn't gained with it (CR 607.5a).
     */
    public boolean matchesPlayerPredicate(GameData gameData, UUID controllerId, UUID targetPlayerId,
                                          PlayerPredicate predicate, UUID sourcePermanentId,
                                          UUID triggeringPlayerId, String gainLink) {
        return switch (predicate) {
            case PlayerIdPredicate player -> player.playerId() != null
                    && player.playerId().equals(targetPlayerId);
            case PlayerOtherThanTriggeringPlayerPredicate ignored -> triggeringPlayerId != null
                    && targetPlayerId != null
                    && !triggeringPlayerId.equals(targetPlayerId);
            case PlayerChosenBySourcePredicate ignored -> {
                if (sourcePermanentId == null || targetPlayerId == null) {
                    yield false;
                }
                Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
                if (source == null) {
                    source = gameData.departedPermanentSnapshots.values().stream()
                            .filter(snapshot -> snapshot.getId().equals(sourcePermanentId))
                            .findFirst().orElse(null);
                }
                yield source != null && source.choicesFor(gainLink).players().contains(targetPlayerId);
            }
            case PlayerEnchantedBySourcePredicate ignored -> {
                if (sourcePermanentId == null || targetPlayerId == null) {
                    yield false;
                }
                Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
                yield source != null && targetPlayerId.equals(source.getAttachedTo());
            }
            case PlayerOtherThanSourceOwnerPredicate ignored -> {
                if (sourcePermanentId == null || targetPlayerId == null) {
                    yield false;
                }
                Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
                UUID ownerId = source == null || source.getOriginalCard() == null
                        ? null : source.getOriginalCard().getOwnerId();
                yield ownerId != null && !ownerId.equals(targetPlayerId);
            }
            case PlayerRelationPredicate relationPredicate -> switch (relationPredicate.relation()) {
                case ANY -> true;
                case SELF -> controllerId != null && controllerId.equals(targetPlayerId);
                case OPPONENT -> controllerId != null && !controllerId.equals(targetPlayerId);
            };
            case PlayerIsActiveOpponentPredicate ignored ->
                    controllerId != null && targetPlayerId != null
                            && !controllerId.equals(targetPlayerId)
                            && targetPlayerId.equals(gameData.activePlayerId);
            case PlayerAttackedThisTurnPredicate ignored ->
                    AttackHistory.attacked(gameData.turnHistory(), targetPlayerId);
            case PlayerDealtDamageThisTurnPredicate ignored ->
                    DamageHistory.any(gameData.turnHistory(), DamageHistory.toPlayer(targetPlayerId));
            case PlayerCastSpellThisTurnPredicate cast ->
                    targetPlayerId != null
                            && gameData.getSpellsCastThisTurn(targetPlayerId).stream()
                            .anyMatch(card -> predicateEvaluationService.matchesCardPredicate(
                                    card, cast.spellFilter(), null, gameData));
            case PlayerTappedLandForManaThisTurnPredicate ignored ->
                    PermanentStatusHistory.tappedLandForMana(gameData.turnHistory(), targetPlayerId);
            case PlayerLostLifeThisTurnPredicate lostLife ->
                    LifeHistory.lifeLost(gameData.turnHistory(), targetPlayerId) >= lostLife.minimum();
            case PlayerHasPoisonCountersAtLeastPredicate poison ->
                    gameData.playerPoisonCounters.getOrDefault(targetPlayerId, 0) >= poison.minimum();
            case OpponentPreviouslyDamagedBySourcePredicate ignored ->
                    controllerId != null && !controllerId.equals(targetPlayerId)
                            && sourcePermanentId != null
                            && gameData.damageRecipientsBySource
                            .getOrDefault(sourcePermanentId, Set.of()).contains(targetPlayerId);
            case PlayerDamagedBySourceThisTurnPredicate ignored ->
                    wasDamagedBySourceThisTurn(gameData, sourcePermanentId, targetPlayerId);
            case PlayerDamagedBySourceCombatThisTurnPredicate ignored ->
                    wasDamagedBySourceCombatThisTurn(gameData, sourcePermanentId, targetPlayerId);
            case PlayerControlsMoreCreaturesThanControllerPredicate ignored ->
                    controllerId != null
                            && !controllerId.equals(targetPlayerId)
                            && gameQueryService.controlsMoreCreaturesThan(gameData, targetPlayerId, controllerId);
            case PlayerControlsMoreLandsThanControllerPredicate ignored ->
                    controllerId != null
                            && !controllerId.equals(targetPlayerId)
                            && gameQueryService.controlsMoreLandsThan(gameData, targetPlayerId, controllerId);
            case PlayerCanBeMadeToDiscardPredicate ignored -> targetPlayerId != null
                    && gameQueryService.canEffectCauseDiscard(gameData, targetPlayerId, controllerId);
            case PlayerCanSearchTheirLibraryPredicate ignored -> targetPlayerId != null
                    && LibrarySearchRestrictions.find(gameData, gameQueryService, targetPlayerId, targetPlayerId,
                            controllerId) == null;
            case PlayerWithoutMaxSpeedPredicate ignored -> targetPlayerId != null
                    && gameData.playerSpeeds.getOrDefault(targetPlayerId, 0) < 4;
            case PlayerHasNoCardsInHandPredicate ignored ->
                    targetPlayerId != null
                            && gameData.playerHands.getOrDefault(targetPlayerId, List.of()).isEmpty();
            case PlayerHasCardsInZoneAtLeastPredicate cards -> targetPlayerId != null
                    && (switch (cards.zone()) {
                        case LIBRARY -> gameData.playerDecks.getOrDefault(targetPlayerId, List.of());
                        case GRAVEYARD -> gameData.playerGraveyards.getOrDefault(targetPlayerId, List.of());
                        default -> gameData.playerHands.getOrDefault(targetPlayerId, List.of());
                    }).size() >= cards.minimum();
            case PlayerControlsMostCreaturesPredicate most -> most.creatureFilter() == null
                    ? gameQueryService.controlsMostCreaturesOrTied(gameData, targetPlayerId)
                    : targetPlayerId != null && gameData.orderedPlayerIds.stream()
                    .filter(candidateId -> !candidateId.equals(targetPlayerId))
                    .noneMatch(candidateId -> exceeds(
                            matchingCreatureCount(gameData, candidateId, most.creatureFilter(), controllerId,
                                    sourcePermanentId),
                            matchingCreatureCount(gameData, targetPlayerId, most.creatureFilter(), controllerId,
                                    sourcePermanentId), most.strict()));
            case PlayerHasMostCardsInHandPredicate most -> targetPlayerId != null
                    && gameData.orderedPlayerIds.stream()
                    .filter(candidateId -> !candidateId.equals(targetPlayerId))
                    .noneMatch(candidateId -> exceeds(
                            gameData.playerHands.getOrDefault(candidateId, List.of()).size(),
                            gameData.playerHands.getOrDefault(targetPlayerId, List.of()).size(), most.strict()));
            case PlayerHasLeastLifePredicate ignored -> targetPlayerId != null
                    && gameData.orderedPlayerIds.stream()
                    .noneMatch(candidateId -> gameData.getLife(candidateId) < gameData.getLife(targetPlayerId));
            case PlayerSeatedInDirectionPredicate seated -> {
                int controllerIndex = controllerId == null ? -1 : gameData.orderedPlayerIds.indexOf(controllerId);
                yield controllerIndex >= 0 && targetPlayerId != null && targetPlayerId.equals(
                        gameData.orderedPlayerIds.get(Math.floorMod(
                                controllerIndex + seated.direction().turnOrderOffset(),
                                gameData.orderedPlayerIds.size())));
            }
            case PlayerControlsCreaturesSharingCreatureTypePredicate sharing ->
                    gameQueryService.controlsCreaturesSharingCreatureType(gameData, targetPlayerId, sharing.minimum());
            case PlayerControlsPermanentPredicate controls -> {
                if (targetPlayerId == null) {
                    yield false;
                }
                long count = gameData.playerBattlefields.getOrDefault(targetPlayerId, List.of()).stream()
                        .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                                permanent, controls.filter(), FilterContext.of(gameData)
                                        .withSourceControllerId(controllerId)
                                        .withSourcePermanentId(sourcePermanentId)
                                        .withGainLink(gainLink)))
                        .count();
                yield count >= controls.min() && count <= controls.max();
            }
            case PlayerAttackedBySourceThisTurnPredicate ignored ->
                    AttackHistory.attackedPlayer(gameData.turnHistory(), sourcePermanentId, targetPlayerId);
            case PlayerControlsMostLandsPredicate most ->
                    targetPlayerId != null
                            && gameData.orderedPlayerIds.stream()
                            .filter(candidateId -> !candidateId.equals(targetPlayerId))
                            .noneMatch(candidateId -> most.strict()
                                    ? !gameQueryService.controlsMoreLandsThan(gameData, targetPlayerId, candidateId)
                                    : gameQueryService.controlsMoreLandsThan(gameData, candidateId, targetPlayerId));
            case PlayerHasFewerCreatureCardsInGraveyardThanControllerPredicate graveyardPredicate ->
                    controllerId != null
                            && targetPlayerId != null
                            && !controllerId.equals(targetPlayerId)
                            && countCreatureCardsInGraveyard(gameData, controllerId)
                            >= countCreatureCardsInGraveyard(gameData, targetPlayerId)
                            + graveyardPredicate.minimumDifference();
            case PlayerHasGreatestSpeedPredicate greatest ->
                    targetPlayerId != null
                            && gameData.orderedPlayerIds.stream()
                            .filter(candidateId -> !candidateId.equals(targetPlayerId))
                            .noneMatch(candidateId -> exceeds(gameData.playerSpeeds.getOrDefault(candidateId, 0),
                                    gameData.playerSpeeds.getOrDefault(targetPlayerId, 0), greatest.strict()));
            case PlayerHasMostLifePredicate most ->
                    targetPlayerId != null
                            && gameData.orderedPlayerIds.stream()
                            .filter(candidateId -> !candidateId.equals(targetPlayerId))
                            .noneMatch(candidateId -> exceeds(
                                    gameData.getLife(candidateId), gameData.getLife(targetPlayerId), most.strict()));
            case PlayerLifeExactlyPredicate lifeExactly ->
                    targetPlayerId != null && gameData.getLife(targetPlayerId) == amountEvaluationService.evaluate(
                            gameData, lifeExactly.life(), AmountContext.forEstimation(controllerId));
            case PlayerHasMoreLifeThanControllerPredicate ignored ->
                    controllerId != null
                            && !controllerId.equals(targetPlayerId)
                            && gameData.getLife(targetPlayerId) > gameData.getLife(controllerId);
            case PlayerHasMoreCardsInHandThanControllerPredicate handPredicate ->
                    controllerId != null
                            && targetPlayerId != null
                            && !controllerId.equals(targetPlayerId)
                            && gameData.playerHands.getOrDefault(targetPlayerId, List.of()).size()
                            >= gameData.playerHands.getOrDefault(controllerId, List.of()).size()
                            + handPredicate.minimumDifference();
        };
    }

    /**
     * Whether another player's {@code other} keeps the judged player's {@code judged} from being the most: more than it,
     * or, {@code strictly}, as much as it too ("more than each other player": a tie isn't more).
     */
    private static boolean exceeds(int other, int judged, boolean strictly) {
        return strictly ? other >= judged : other > judged;
    }

    private boolean matchesPlayerPredicateAtResolution(GameData gameData, UUID controllerId,
                                                        UUID targetPlayerId, PlayerPredicate predicate,
                                                        UUID sourcePermanentId, UUID triggeringPlayerId,
                                                        String gainLink) {
        if (predicate instanceof PlayerHasMoreLifeThanControllerPredicate lifePredicate) {
            return controllerId != null && targetPlayerId != null && !controllerId.equals(targetPlayerId)
                    && (!lifePredicate.recheckAtResolution()
                    || gameData.getLife(targetPlayerId) > gameData.getLife(controllerId));
        }
        if (predicate instanceof PlayerHasMoreCardsInHandThanControllerPredicate handPredicate) {
            if (controllerId == null || controllerId.equals(targetPlayerId)) {
                return false;
            }
            return !handPredicate.recheckAtResolution()
                    || gameData.playerHands.getOrDefault(targetPlayerId, List.of()).size()
                    >= gameData.playerHands.getOrDefault(controllerId, List.of()).size()
                    + handPredicate.minimumDifference();
        }
        if (predicate instanceof PlayerControlsMoreCreaturesThanControllerPredicate creaturePredicate) {
            if (controllerId == null || controllerId.equals(targetPlayerId)) {
                return false;
            }
            return !creaturePredicate.recheckAtResolution()
                    || gameQueryService.controlsMoreCreaturesThan(gameData, targetPlayerId, controllerId);
        }
        if (predicate instanceof PlayerHasFewerCreatureCardsInGraveyardThanControllerPredicate graveyardPredicate) {
            if (controllerId == null || controllerId.equals(targetPlayerId)) {
                return false;
            }
            return !graveyardPredicate.recheckAtResolution()
                    || countCreatureCardsInGraveyard(gameData, controllerId)
                    >= countCreatureCardsInGraveyard(gameData, targetPlayerId)
                    + graveyardPredicate.minimumDifference();
        }
        return matchesPlayerPredicate(gameData, controllerId, targetPlayerId, predicate, sourcePermanentId,
                triggeringPlayerId, gainLink);
    }

    private int countCreatureCardsInGraveyard(GameData gameData, UUID playerId) {
        return (int) gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .filter(card -> card.hasType(com.github.laxika.magicalvibes.model.CardType.CREATURE))
                .count();
    }

    private boolean wasDamagedBySourceThisTurn(GameData gameData, UUID sourcePermanentId, UUID targetPlayerId) {
        if (sourcePermanentId == null) {
            return false;
        }
        return DamageHistory.any(gameData.turnHistory(), DamageHistory.by(sourcePermanentId)
                .and(DamageHistory.toPlayer(targetPlayerId)));
    }

    private boolean wasDamagedBySourceCombatThisTurn(GameData gameData, UUID sourcePermanentId,
                                                     UUID targetPlayerId) {
        if (sourcePermanentId == null) {
            return false;
        }
        return DamageHistory.any(gameData.turnHistory(), DamageHistory.combat().and(DamageHistory.by(sourcePermanentId))
                .and(DamageHistory.toPlayer(targetPlayerId)));
    }

    /**
     * The battlefield permanent whose original card is {@code sourceCardId}, or {@code null} when
     * the source is not (or no longer) on the battlefield. Source-relative player predicates key
     * the per-turn damage records by permanent id, not card id.
     */
    UUID findSourcePermanentIdByCardId(GameData gameData, UUID sourceCardId) {
        if (sourceCardId == null) {
            return null;
        }
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) {
                continue;
            }
            for (Permanent permanent : battlefield) {
                if (permanent.getOriginalCard().getId().equals(sourceCardId)
                        || permanent.getCard().getId().equals(sourceCardId)) {
                    return permanent.getId();
                }
            }
        }
        return null;
    }
}
