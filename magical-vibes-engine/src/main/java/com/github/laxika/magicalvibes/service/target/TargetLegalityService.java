package com.github.laxika.magicalvibes.service.target;

import com.github.laxika.magicalvibes.model.rules.CombatHistory;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.rules.BlockHistory;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.model.rules.PermanentStatusHistory;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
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
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.IndependentlyTargetedGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.GameData;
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
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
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
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.OwnedPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.rules.DepartureHistory;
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
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.ToIntBiFunction;
import java.util.stream.LongStream;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class TargetLegalityService {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final TargetValidationService targetValidationService;
    private final AmountEvaluationService amountEvaluationService;
    private final TargetGroupAssignmentService targetGroupAssignmentService;
    private final TargetabilityService targetabilityService;

    public Optional<GameText> checkSpellTargetOnStack(GameData gameData, UUID targetId, TargetFilter targetFilter, UUID controllerId) {
        return checkSpellTargetOnStack(gameData, targetId, targetFilter, controllerId, null, null, null);
    }

    /**
     * Same as {@link #checkSpellTargetOnStack(GameData, UUID, TargetFilter, UUID)} but with the source
     * permanent supplied, which source-dependent predicates (e.g. "with the chosen name") require.
     */
    public Optional<GameText> checkSpellTargetOnStack(GameData gameData, UUID targetId, TargetFilter targetFilter,
                                                    UUID controllerId, Permanent source) {
        return checkSpellTargetOnStack(gameData, targetId, targetFilter, controllerId, source, null, null);
    }

    /**
     * Same as above but with the casting spell's chosen X, which X-relative predicates
     * (e.g. "counter target spell with mana value X" — Spell Blast) require. A {@code null}
     * {@code xValue} means X is not yet known (target enumeration) and such predicates match
     * permissively.
     */
    public Optional<GameText> checkSpellTargetOnStack(GameData gameData, UUID targetId, TargetFilter targetFilter,
                                                    UUID controllerId, Permanent source, Integer xValue) {
        return checkSpellTargetOnStack(gameData, targetId, targetFilter, controllerId, source, xValue, null);
    }

    public Optional<GameText> checkSpellTargetOnStack(GameData gameData, UUID targetId, TargetFilter targetFilter,
                                                    UUID controllerId, Permanent source, Integer xValue, Boolean kicked) {
        return checkSpellTargetOnStack(gameData, targetId, targetFilter, controllerId, source, xValue, kicked, null);
    }

    /**
     * Why {@code targetId} isn't a legal stack target of {@code targetFilter} for an ability {@code source} gained
     * through {@code gainLink} ({@code null}: one of its own or a spell), whose "the chosen name / number / player" is
     * what was chosen for that ability's linked abilities (CR 607.5a); empty when it is legal.
     */
    public Optional<GameText> checkSpellTargetOnStack(GameData gameData, UUID targetId, TargetFilter targetFilter,
                                                    UUID controllerId, Permanent source, Integer xValue, Boolean kicked,
                                                    String gainLink) {
        if (targetId == null) {
            return Optional.of(GameText.plain("Must target a spell on the stack"));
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
                return Optional.of(GameText.plain(predicateFilter.errorMessage()));
            }
            return Optional.of(GameText.plain(includeAbilities
                    ? "Target must be a spell or ability on the stack"
                    : "Target must be a spell on the stack"));
        }

        if (targetFilter != null && !(targetFilter instanceof StackEntryPredicateTargetFilter)) {
            return Optional.of(GameText.plain("Target filter does not allow a spell on the stack"));
        }

        if (targetFilter instanceof StackEntryPredicateTargetFilter filter
                && !matchesStackEntryPredicate(gameData, targetSpell, filter.predicateFor(Boolean.TRUE.equals(kicked)),
                controllerId, source, xValue, null, gainLink)) {
            return Optional.of(GameText.plain(filter.errorMessage()));
        }

        return Optional.empty();
    }

    /**
     * The restriction on a target that is a spell or ability on the stack: {@code filter}, else the one spell
     * restriction {@code effects} declare in their own target spec ("target spell or permanent that's red or green",
     * Aether Gust); {@code null} when they declare none, or several that belong to different targets.
     */
    public static TargetFilter stackTargetFilter(TargetFilter filter, List<CardEffect> effects) {
        if (filter != null || effects == null) {
            return filter;
        }
        List<StackEntryPredicate> declared = effects.stream()
                .map(effect -> effect.targetSpec().declaredTarget())
                .filter(java.util.Objects::nonNull)
                .flatMap(target -> target.leaf(TargetPredicate.Kind.SPELL).stream())
                .map(leaf -> ((TargetPredicate.Spells) leaf).inner())
                .filter(predicate -> !(predicate instanceof StackEntryTruePredicate))
                .distinct().toList();
        return declared.size() == 1
                ? new StackEntryPredicateTargetFilter(declared.getFirst(), "Target spell doesn't match the restriction")
                : null;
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

    public Optional<GameText> checkSpellTargetOnStack(GameData gameData, UUID targetId, TargetFilter targetFilter,
                                           UUID controllerId, int xValue, boolean kicked,
                                           boolean giftPromised) {
        return checkSpellTargetOnStack(gameData, targetId, targetFilterForCast(targetFilter, kicked, giftPromised),
                controllerId, null, xValue, false);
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
    public Optional<GameText> checkMultiSpellTargetsOnStack(GameData gameData, Card card, List<UUID> targetIds, UUID controllerId) {
        return checkMultiSpellTargetsOnStack(gameData, card, targetIds, controllerId, false);
    }

    public Optional<GameText> checkMultiSpellTargetsOnStack(GameData gameData, Card card, List<UUID> targetIds,
                                                            UUID controllerId, boolean kicked) {
        return checkMultiSpellTargetsOnStack(gameData, card, targetIds, controllerId, kicked, false);
    }

    public Optional<GameText> checkMultiSpellTargetsOnStack(GameData gameData, Card card, List<UUID> targetIds,
                                                            UUID controllerId, boolean kicked,
                                                            boolean giftPromised) {
        Optional<GameText> refusal = checkMultiSpellStackTargetCounts(card, targetIds, kicked, giftPromised);
        if (refusal.isPresent()) {
            return refusal;
        }
        List<TargetFilter> perPositionFilters = card.getMultiTargetFilters(kicked);
        for (int i = 0; i < targetIds.size(); i++) {
            refusal = checkSpellTargetOnStack(gameData, targetIds.get(i), perPositionFilters.get(i), controllerId,
                    0, kicked, giftPromised);
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        return Optional.empty();
    }

    /** The target count of a spell targeting several spells, and that the targets differ (CR 115.3). */
    private Optional<GameText> checkMultiSpellStackTargetCounts(Card card, List<UUID> targetIds, boolean kicked,
                                                                boolean giftPromised) {
        int maxTargets = card.getMultiTargetFilters(kicked).size();
        int minTargets = card.getEffectiveMinTargets(0, kicked, giftPromised);
        if (targetIds == null || targetIds.size() < minTargets || targetIds.size() > maxTargets) {
            return Optional.of(GameText.plain(minTargets == maxTargets
                    ? "Must choose " + maxTargets + " target spells"
                    : "Must choose up to " + maxTargets + " target spells"));
        }
        if (!card.isAllowSharedTargets()) {
            for (int i = 0; i < targetIds.size(); i++) {
                for (int j = i + 1; j < targetIds.size(); j++) {
                    if (targetIds.get(i).equals(targetIds.get(j))) {
                        return Optional.of(GameText.plain("Targets must be different spells"));
                    }
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Validates a variable stack-target group followed by a variable permanent-target group.
     * The flat target list is partitioned before validation because the two groups may each have
     * fewer targets than their declared maximum.
     */
    public Optional<GameText> checkVariableMixedSpellAndPermanentTargets(GameData gameData, Card card,
                                                                          List<UUID> stackTargetIds,
                                                                          List<UUID> permanentTargetIds,
                                                                          UUID controllerId, int xValue,
                                                                          boolean kicked, boolean giftPromised) {
        if (chosenBeforePayment(gameData, stackTargetIds) && chosenBeforePayment(gameData, permanentTargetIds)) {
            return Optional.empty();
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
        Optional<GameText> refusal = checkMultiTargetCount(stackTargetIds, stackMinTargets, stackMaxTargets);
        if (refusal.isPresent()) {
            return refusal;
        }
        for (UUID targetId : stackTargetIds) {
            refusal = checkSpellTargetOnStack(gameData, targetId, stackGroup.getFilter(), controllerId,
                    xValue, kicked, giftPromised);
            if (refusal.isPresent()) {
                return refusal;
            }
        }

        refusal = checkSpellTargetGroup(gameData, card, 1, permanentTargetIds, controllerId, xValue, kicked);
        if (refusal.isPresent()) {
            return refusal;
        }
        if (!card.isAllowSharedTargets()) {
            List<UUID> allTargetIds = new ArrayList<>(stackTargetIds);
            allTargetIds.addAll(permanentTargetIds);
            if (new HashSet<>(allTargetIds).size() != allTargetIds.size()) {
                return Optional.of(GameText.plain("All targets must be different"));
            }
        }
        return Optional.empty();
    }

    /**
     * Validates that the given graveyard card IDs are legal targets for a multi-target graveyard ability.
     * Each card must exist in an opponent's graveyard (not the controller's).
     */
    public Optional<GameText> checkMultiTargetGraveyardAbility(GameData gameData, UUID playerId,
                                                                List<CardEffect> effects, List<UUID> targetCardIds) {
        return checkMultiTargetGraveyardAbility(gameData, playerId, effects, targetCardIds, null);
    }

    public Optional<GameText> checkMultiTargetGraveyardAbility(GameData gameData, UUID playerId,
                                                                List<CardEffect> effects, List<UUID> targetCardIds,
                                                                UUID sourceCardId) {
        return checkMultiTargetGraveyardAbility(gameData, playerId, effects, targetCardIds, sourceCardId, null);
    }

    /**
     * As {@link #checkMultiTargetGraveyardAbility(GameData, UUID, List, List, UUID, Integer, String)}, the targets
     * also meeting {@code constraint}.
     */
    public Optional<GameText> checkMultiTargetGraveyardAbility(GameData gameData, UUID playerId,
                                                                List<CardEffect> effects, List<UUID> targetCardIds,
                                                                UUID sourceCardId, Integer xValue,
                                                                MultiTargetConstraint constraint, String gainLink) {
        Optional<GameText> refusal = checkMultiTargetGraveyardAbility(gameData, playerId, effects, targetCardIds,
                sourceCardId, xValue, gainLink);
        if (refusal.isPresent()) {
            return refusal;
        }
        return checkMultiTargetConstraint(gameData, constraint, targetCardIds);
    }

    public Optional<GameText> checkMultiTargetGraveyardAbility(GameData gameData, UUID playerId,
                                                                List<CardEffect> effects, List<UUID> targetCardIds,
                                                                UUID sourceCardId, Integer xValue) {
        return checkMultiTargetGraveyardAbility(gameData, playerId, effects, targetCardIds, sourceCardId, xValue, null);
    }

    /**
     * Validates the graveyard card targets {@code targetCardIds} of an ability of {@code effects} whose source is
     * {@code sourceCardId}. {@code gainLink} is the ability's ({@code null}: one of the source's own), so a filter's
     * "the chosen type / color / name" is what was chosen for that ability's linked abilities (CR 607.5a).
     */
    public Optional<GameText> checkMultiTargetGraveyardAbility(GameData gameData, UUID playerId,
                                                                List<CardEffect> effects, List<UUID> targetCardIds,
                                                                UUID sourceCardId, Integer xValue, String gainLink) {
        if (targetCardIds == null) {
            return Optional.of(GameText.plain("Must select graveyard targets"));
        }
        for (UUID targetCardId : targetCardIds) {
            Optional<GameText> refusal = checkGraveyardCardTargetable(gameData, targetCardId, playerId);
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        for (CardEffect effect : effects) {
            if (effect instanceof ReturnTargetCardsFromGraveyardToBattlefieldEffect returnEffect
                    && returnEffect.hasTotalManaValueCap()) {
                return checkTotalManaValueGraveyardTargets(gameData, playerId, returnEffect, targetCardIds,
                        sourceCardId, xValue, gainLink);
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
                return Optional.of(GameText.plain("Must select graveyard targets"));
            }
        }
        if (targetGraveyardCards != null) {
            if (targetCardIds.size() < targetGraveyardCards.minTargets()) {
                return Optional.of(GameText.plain("Must target " + targetGraveyardCards.minTargets() + " cards"));
            }
            return checkTargetedGraveyardCards(gameData, playerId, targetGraveyardCards.maxTargets(),
                    targetGraveyardCards.filter(), targetGraveyardCards.scope(),
                    targetGraveyardCards.singleGraveyard(), targetCardIds, sourceCardId, gainLink);
        }
        for (CardEffect effect : effects) {
            if (effect instanceof TargetedGraveyardCardsEffect libraryEffect && !libraryEffect.targetPlayer()) {
                Optional<GameText> refusal = checkTargetedGraveyardCards(gameData, playerId, libraryEffect.maxTargets(),
                        libraryEffect.filter(), libraryEffect.source(), libraryEffect.fromOtherGraveyards(),
                        targetCardIds, sourceCardId, gainLink);
                if (refusal.isPresent()) {
                    return refusal;
                }
                break;
            }
            if (effect instanceof ReturnCardFromGraveyardEffect returnEffect && returnEffect.targetGraveyard()) {
                if (targetCardIds.size() > 1 || targetCardIds.isEmpty() && !returnEffect.upTo()) {
                    return Optional.of(GameText.plain("Must select "
                            + (returnEffect.upTo() ? "up to one" : "one") + " graveyard target"));
                }
                for (UUID cardId : targetCardIds) {
                    Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
                    if (card == null) {
                        return Optional.of(GameText.plain("Target card not found in any graveyard"));
                    }
                    if (!matchesReturnCardFilter(gameData, returnEffect, card, sourceCardId, gainLink)) {
                        return Optional.of(GameText.plain("Target card must be a "
                                + (returnEffect.filter() == null
                                ? "card of the chosen type"
                                : CardPredicateUtils.describeFilter(returnEffect.filter()))));
                    }
                    if (returnEffect.source() == GraveyardSearchScope.CONTROLLERS_GRAVEYARD) {
                        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
                        if (graveyardOwnerId != null && !graveyardOwnerId.equals(playerId)) {
                            return Optional.of(GameText.plain("Target must be in your graveyard"));
                        }
                    }
                    UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
                    if (returnEffect.targetPutIntoGraveyardFromAnywhereThisTurn()
                            && (graveyardOwnerId == null
                            || !ZoneMoveHistory.inGraveyardSinceArrival(gameData.turnHistory(), graveyardOwnerId,
                            cardId, move -> true))) {
                        return Optional.of(GameText.plain("Target must be a card put into a graveyard this turn"));
                    }
                    if (returnEffect.targetPutIntoGraveyardFromLibraryThisTurn()
                            && (graveyardOwnerId == null
                            || !ZoneMoveHistory.inGraveyardSinceArrival(gameData.turnHistory(), graveyardOwnerId,
                            cardId, ZoneMoveHistory.CardMove::fromLibrary))) {
                        return Optional.of(GameText.plain(
                                "Target must be a card put into a graveyard from a library this turn"));
                    }
                    if (returnEffect.targetMilledThisTurn()
                            && (graveyardOwnerId == null
                            || !ZoneMoveHistory.inGraveyardSinceArrival(gameData.turnHistory(), graveyardOwnerId,
                            cardId, ZoneMoveHistory.CardMove::milled))) {
                        return Optional.of(GameText.plain("Target must be a card milled this turn"));
                    }
                    if (returnEffect.targetDiscardedOrPutIntoGraveyardFromLibraryThisTurn()
                            && (graveyardOwnerId == null
                            || (!LibraryHistory.discardedAndInGraveyard(gameData.turnHistory(), graveyardOwnerId,
                            cardId)
                            && !ZoneMoveHistory.inGraveyardSinceArrival(gameData.turnHistory(), graveyardOwnerId,
                            cardId, ZoneMoveHistory.CardMove::fromLibrary)))) {
                        return Optional.of(GameText.plain(
                                "Target must have been discarded or put into a graveyard from a library this turn"));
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
                    return Optional.of(GameText.plain("Must select exactly " + anyGraveyardEffect.count()
                            + " target cards"));
                }
                if (targetCardIds.size() > anyGraveyardEffect.count()) {
                    return Optional.of(GameText.plain("Cannot target more than " + anyGraveyardEffect.count() + " cards"));
                }
                if (new HashSet<>(targetCardIds).size() != targetCardIds.size()) {
                    return Optional.of(GameText.plain("Cannot target the same card twice"));
                }
                UUID sharedGraveyardOwnerId = null;
                for (UUID cardId : targetCardIds) {
                    Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
                    if (card == null) {
                        return Optional.of(GameText.plain("Target card not found in any graveyard"));
                    }
                    if (anyGraveyardEffect.filter() != null
                            && !predicateEvaluationService.matchesCardPredicateForAbility(card,
                            anyGraveyardEffect.filter(), sourceCardId, gameData,
                            gameQueryService.findGraveyardOwnerById(gameData, cardId), xValue, gainLink)) {
                        return Optional.of(GameText.plain("Target card must be a "
                                + CardPredicateUtils.describeFilter(anyGraveyardEffect.filter())));
                    }
                    UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
                    if (sharedGraveyardOwnerId == null) {
                        sharedGraveyardOwnerId = graveyardOwnerId;
                    } else if (!sharedGraveyardOwnerId.equals(graveyardOwnerId)) {
                        return Optional.of(GameText.plain("All targets must be in a single graveyard"));
                    }
                }
                break;
            }
            if (effect instanceof ExileCardsEffect graveyardEffect
                    && graveyardEffect.scope() == GraveyardExileScope.TARGET_CARDS_OPPONENT_GRAVEYARD) {
                if ((!graveyardEffect.allowZeroTargets() || !targetCardIds.isEmpty())
                        && targetCardIds.size() != graveyardEffect.count()) {
                    return Optional.of(GameText.plain("Must select exactly " + graveyardEffect.count() + " target cards"));
                }
                if (new HashSet<>(targetCardIds).size() != targetCardIds.size()) {
                    return Optional.of(GameText.plain("Cannot target the same card twice"));
                }
                UUID sharedGraveyardOwnerId = null;
                for (UUID cardId : targetCardIds) {
                    Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
                    if (card == null) {
                        return Optional.of(GameText.plain("Target card not found in any graveyard"));
                    }
                    UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
                    if (graveyardOwnerId != null && graveyardOwnerId.equals(playerId)) {
                        return Optional.of(GameText.plain("Target must be in an opponent's graveyard"));
                    }
                    if (sharedGraveyardOwnerId == null) {
                        sharedGraveyardOwnerId = graveyardOwnerId;
                    } else if (!sharedGraveyardOwnerId.equals(graveyardOwnerId)) {
                        return Optional.of(GameText.plain("All targets must be in a single opponent's graveyard"));
                    }
                }
                break;
            }
            if (effect instanceof ExileCardsEffect graveyardEffect
                    && graveyardEffect.scope() == GraveyardExileScope.TARGET_CARDS_CONTROLLER_GRAVEYARD) {
                if (targetCardIds.size() > graveyardEffect.count()) {
                    return Optional.of(GameText.plain("Cannot target more than " + graveyardEffect.count() + " cards"));
                }
                if (graveyardEffect.exactTargetCount() && targetCardIds.size() != graveyardEffect.count()) {
                    return Optional.of(GameText.plain("Must select exactly " + graveyardEffect.count() + " target cards"));
                }
                if (new HashSet<>(targetCardIds).size() != targetCardIds.size()) {
                    return Optional.of(GameText.plain("Cannot target the same card twice"));
                }
                for (UUID cardId : targetCardIds) {
                    Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
                    if (card == null) {
                        return Optional.of(GameText.plain("Target card not found in any graveyard"));
                    }
                    UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
                    if (graveyardOwnerId != null && !graveyardOwnerId.equals(playerId)) {
                        return Optional.of(GameText.plain("Target must be in your graveyard"));
                    }
                    if (graveyardEffect.filter() != null
                            && !predicateEvaluationService.matchesCardPredicateForAbility(
                            card, graveyardEffect.filter(), sourceCardId, gameData, graveyardOwnerId,
                            xValue, gainLink)) {
                        return Optional.of(GameText.plain("Target card must be a "
                                + CardPredicateUtils.describeFilter(graveyardEffect.filter())));
                    }
                }
                break;
            }
            if (effect instanceof ExileCardsFromGraveyardEffect exileEffect) {
                // "Exile up to N target cards from graveyards" (e.g. Faerie Macabre) — any graveyard,
                // no more than N distinct targets, each still present in a graveyard.
                if (!exileEffect.xScaled() && targetCardIds.size() > exileEffect.maxTargets()) {
                    return Optional.of(GameText.plain("Cannot target more than " + exileEffect.maxTargets() + " cards"));
                }
                if (exileEffect.xScaled() && xValue != null && targetCardIds.size() > xValue) {
                    return Optional.of(GameText.plain("Cannot target more than " + xValue + " cards"));
                }
                if (new HashSet<>(targetCardIds).size() != targetCardIds.size()) {
                    return Optional.of(GameText.plain("Cannot target the same card twice"));
                }
                UUID sharedGraveyardOwnerId = null;
                for (UUID cardId : targetCardIds) {
                    if (gameQueryService.findCardInGraveyardById(gameData, cardId) == null) {
                        return Optional.of(GameText.plain("Target card not found in any graveyard"));
                    }
                    if (exileEffect.singleGraveyard()) {
                        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
                        if (sharedGraveyardOwnerId == null) {
                            sharedGraveyardOwnerId = graveyardOwnerId;
                        } else if (!sharedGraveyardOwnerId.equals(graveyardOwnerId)) {
                            return Optional.of(GameText.plain("All targets must be in a single graveyard"));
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
                        return Optional.of(GameText.plain("Must target exactly " + effectiveXValue + " cards"));
                    }
                } else if (returnCardsEffect.dynamicMaxTargets() == null
                        && targetCardIds.size() > returnCardsEffect.maxTargets()) {
                    return Optional.of(GameText.plain("Cannot target more than "
                            + returnCardsEffect.maxTargets() + " cards"));
                }
                if (returnCardsEffect.exactTargets()
                        && targetCardIds.size() != returnCardsEffect.maxTargets()) {
                    return Optional.of(GameText.plain("Must target exactly "
                            + returnCardsEffect.maxTargets() + " cards"));
                }
                if (returnCardsEffect.maxOnePerCardType().isEmpty()
                        && new HashSet<>(targetCardIds).size() != targetCardIds.size()) {
                    return Optional.of(GameText.plain("Cannot target the same card twice"));
                }
                for (UUID cardId : targetCardIds) {
                    Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
                    if (card == null) {
                        return Optional.of(GameText.plain("Target card not found in any graveyard"));
                    }
                    if (returnCardsEffect.filter() != null
                            && !predicateEvaluationService.matchesCardPredicateForAbility(
                            card, returnCardsEffect.filter(), sourceCardId, gameData, card.getOwnerId(), null,
                            gainLink)) {
                        return Optional.of(GameText.plain("Target card must be a "
                                + CardPredicateUtils.describeFilter(returnCardsEffect.filter())));
                    }
                }
                if (!returnCardsEffect.maxOnePerCardType().isEmpty()) {
                    List<Card> targetedCards = targetCardIds.stream()
                            .map(cardId -> gameQueryService.findCardInGraveyardById(gameData, cardId))
                            .filter(java.util.Objects::nonNull)
                            .toList();
                    if (!gameQueryService.canAssignDistinctCardTypes(gameData, targetedCards,
                            returnCardsEffect.maxOnePerCardType())) {
                        CardType conflict = returnCardsEffect.maxOnePerCardType().stream()
                                .filter(cardType -> targetedCards.stream()
                                        .filter(card -> gameQueryService.cardHasType(card, cardType, gameData)).count() > 1)
                                .findFirst().orElse(null);
                        return Optional.of(GameText.plain(conflict == null
                                ? "Each targeted card must fill a different card type"
                                : "Cannot target more than one " + conflict.name().toLowerCase() + " card"));
                    }
                }
                for (UUID cardId : targetCardIds) {
                    UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
                    if (graveyardOwnerId != null && !graveyardOwnerId.equals(playerId)) {
                        return Optional.of(GameText.plain("Target must be in your graveyard"));
                    }
                }
                break;
            }
            if (effect instanceof ReturnTargetCardsFromGraveyardToBattlefieldEffect returnCardsEffect) {
                if (!returnCardsEffect.xScaled()
                        && targetCardIds.size() < returnCardsEffect.minTargets()) {
                    return Optional.of(GameText.plain("Must target at least "
                            + returnCardsEffect.minTargets() + " cards"));
                }
                if (returnCardsEffect.dynamicMaxTargets() != null && xValue != null) {
                    int dynamicMaxTargets = amountEvaluationService.evaluate(gameData,
                            returnCardsEffect.dynamicMaxTargets(),
                            new AmountContext(playerId, null, null, xValue, 0));
                    if (targetCardIds.size() > dynamicMaxTargets) {
                        return Optional.of(GameText.plain("Cannot target more than "
                                + dynamicMaxTargets + " cards"));
                    }
                } else if (!returnCardsEffect.xScaled() && targetCardIds.size() > returnCardsEffect.maxTargets()) {
                    return Optional.of(GameText.plain("Cannot target more than "
                            + returnCardsEffect.maxTargets() + " cards"));
                }
                if (returnCardsEffect.xScaled() && xValue != null) {
                    if (targetCardIds.size() > xValue) {
                        return Optional.of(GameText.plain("Cannot target more than " + xValue + " cards"));
                    }
                    long matchingCards = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                            .filter(card -> predicateEvaluationService.matchesCardPredicateForAbility(
                                    card, returnCardsEffect.filter(), sourceCardId, gameData, playerId,
                                    xValue, gainLink))
                            .count();
                    int requiredTargets = Math.min(xValue, (int) matchingCards);
                    if (targetCardIds.size() != requiredTargets) {
                        return Optional.of(GameText.plain("Must target exactly " + requiredTargets + " cards"));
                    }
                }
                if (new HashSet<>(targetCardIds).size() != targetCardIds.size()) {
                    return Optional.of(GameText.plain("Cannot target the same card twice"));
                }
                for (UUID cardId : targetCardIds) {
                    Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
                    if (card == null) {
                        return Optional.of(GameText.plain("Target card not found in any graveyard"));
                    }
                    if (!predicateEvaluationService.matchesCardPredicateForAbility(
                            card, returnCardsEffect.filter(), sourceCardId, gameData, playerId,
                            xValue, gainLink)) {
                        return Optional.of(GameText.plain("Target card must be a creature card"));
                    }
                    UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
                    if (returnCardsEffect.source() == GraveyardSearchScope.CONTROLLERS_GRAVEYARD
                            && graveyardOwnerId != null && !graveyardOwnerId.equals(playerId)) {
                        return Optional.of(GameText.plain("Target must be in your graveyard"));
                    }
                }
                break;
            }
        }
        return checkDeclarativeGraveyardTargets(
                gameData, playerId, effects, targetCardIds, sourceCardId, xValue, gainLink);
    }

    private Optional<GameText> checkDeclarativeGraveyardTargets(GameData gameData, UUID playerId,
                                                                 List<CardEffect> effects, List<UUID> targetCardIds,
                                                                 UUID sourceCardId, Integer xValue, String gainLink) {
        List<CardEffect> declarativeEffects = effects.stream()
                .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD))
                .toList();
        if (declarativeEffects.isEmpty()) {
            return Optional.empty();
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
                return Optional.of(
                        rejection != null ? rejection : GameText.plain("Invalid graveyard target"));
            }
        }
        return Optional.empty();
    }

    /**
     * Refuses {@code cardId}, a card in a graveyard, as a target of a spell or ability {@code controllerId} controls
     * while an effect says it can't be one: "Cards in graveyards can't be the targets of spells or abilities"
     * (Ground Seal), or an opponent's protection of the land cards in graveyards. An ID of no card in a graveyard is
     * left to the caller.
     */
    private Optional<GameText> checkGraveyardCardTargetable(GameData gameData, UUID cardId, UUID controllerId) {
        if (!gameQueryService.canGraveyardCardsBeTargeted(gameData)) {
            return Optional.of(GameText.plain("Cards in graveyards can't be the targets of spells or abilities"));
        }
        if (gameQueryService.isLandCardTargetRestricted(gameData,
                gameQueryService.findCardInGraveyardById(gameData, cardId), controllerId)) {
            return Optional.of(GameText.plain(
                    "Land cards in graveyards can't be the targets of spells or abilities opponents control"));
        }
        return Optional.empty();
    }

    private Optional<GameText> checkTotalManaValueGraveyardTargets(
            GameData gameData, UUID playerId,
            ReturnTargetCardsFromGraveyardToBattlefieldEffect effect,
            List<UUID> targetCardIds, UUID sourceCardId, Integer xValue, String gainLink) {
        if (new HashSet<>(targetCardIds).size() != targetCardIds.size()) {
            return Optional.of(GameText.plain("Cannot target the same card twice"));
        }
        if (effect.maxTargets() > 0 && targetCardIds.size() > effect.maxTargets()) {
            return Optional.of(GameText.plain("Too many target cards selected"));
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
                return Optional.of(GameText.plain("Target card not found in any graveyard"));
            }
            UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
            if (effect.source() == GraveyardSearchScope.CONTROLLERS_GRAVEYARD
                    && (graveyardOwnerId == null || !graveyardOwnerId.equals(playerId))) {
                return Optional.of(GameText.plain("Target must be in your graveyard"));
            }
            if (effect.filter() != null && !predicateEvaluationService.matchesCardPredicateForAbility(card,
                    effect.filter(), sourceCardId, gameData, card.getOwnerId(), null, gainLink)) {
                return Optional.of(GameText.plain("Target card must be a "
                        + CardPredicateUtils.describeFilter(effect.filter())));
            }
            totalManaValue += gameData.manaValueOf(card);
            if (totalManaValue > maxTotalManaValue) {
                return Optional.of(GameText.plain("Target cards' total mana value cannot exceed "
                        + maxTotalManaValue));
            }
        }
        return Optional.empty();
    }

    private boolean matchesReturnCardFilter(GameData gameData, ReturnCardFromGraveyardEffect effect,
                                             Card card, UUID sourceCardId, String gainLink) {
        if (effect.sourceChosenSubtype()) {
            CardSubtype chosenSubtype = findSourceChosenSubtype(gameData, sourceCardId, gainLink);
            UUID cardOwnerId = card.getOwnerId() != null
                    ? card.getOwnerId()
                    : gameQueryService.findGraveyardOwnerById(gameData, card.getId());
            return chosenSubtype != null
                    && gameQueryService.cardHasSubtype(card, chosenSubtype, gameData, cardOwnerId);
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
    private Optional<GameText> checkTargetedGraveyardCards(GameData gameData, UUID playerId, int maxTargets,
                                                           CardPredicate filter, GraveyardSearchScope scope,
                                                           boolean singleGraveyard, List<UUID> targetCardIds,
                                                           UUID sourceCardId, String gainLink) {
        if (maxTargets != 0 && targetCardIds.size() > maxTargets) {
            return Optional.of(GameText.plain("Cannot target more than " + maxTargets + " cards"));
        }
        if (new HashSet<>(targetCardIds).size() != targetCardIds.size()) {
            return Optional.of(GameText.plain("Cannot target the same card twice"));
        }

        UUID sharedOwnerId = null;
        for (UUID cardId : targetCardIds) {
            Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
            if (card == null) {
                return Optional.of(GameText.plain("Target card not found in any graveyard"));
            }
            if (filter != null && !predicateEvaluationService.matchesCardPredicateForAbility(card, filter, sourceCardId,
                    gameData, card.getOwnerId(), null, gainLink)) {
                return Optional.of(GameText.plain("Target card must be a " + CardPredicateUtils.describeFilter(filter)));
            }
            UUID ownerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
            if (scope == GraveyardSearchScope.CONTROLLERS_GRAVEYARD && ownerId != null && !ownerId.equals(playerId)) {
                return Optional.of(GameText.plain("Target must be in your graveyard"));
            }
            if (scope == GraveyardSearchScope.OPPONENT_GRAVEYARD && ownerId != null && ownerId.equals(playerId)) {
                return Optional.of(GameText.plain("Target must be in an opponent's graveyard"));
            }
            if (!singleGraveyard) {
                continue;
            }
            if (sharedOwnerId == null) {
                sharedOwnerId = ownerId;
            } else if (!sharedOwnerId.equals(ownerId)) {
                return Optional.of(GameText.plain("All targets must be in a single graveyard"));
            }
        }
        return Optional.empty();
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

    public Optional<GameText> checkMultiTargetAbility(GameData gameData, UUID playerId, ActivatedAbility ability, List<UUID> targetIds, Card sourceCard) {
        return checkMultiTargetAbility(gameData, playerId, ability, targetIds, sourceCard, 0);
    }

    /**
     * Validates a multi-target ability's chosen targets. {@code xValue} is the X paid for the
     * ability's {@code {X}} cost and bounds the target count for X-scaled abilities (Runed Arch).
     */
    public Optional<GameText> checkMultiTargetAbility(GameData gameData, UUID playerId, ActivatedAbility ability, List<UUID> targetIds, Card sourceCard, int xValue) {
        return checkMultiTargetAbility(gameData, playerId, ability, targetIds, sourceCard, xValue, ability.getEffects());
    }

    public Optional<GameText> checkMultiTargetAbility(GameData gameData, UUID playerId, ActivatedAbility ability,
                                                      List<UUID> targetIds, Card sourceCard, int xValue,
                                                      List<CardEffect> abilityEffects) {
        Optional<GameText> refusal = checkMultiTargetCount(targetIds, ability.getEffectiveMinTargets(xValue),
                getEffectiveMaxTargetsForAbility(gameData, playerId, ability, sourceCard, xValue),
                null, ability.isAllowSharedTargets());
        if (refusal.isPresent()) {
            return refusal;
        }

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
        TargetSource source = targetabilityService.activatedAbility(gameData, sourceCard, playerId, ability, abilityEffects);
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
                refusal = targetabilityService.playerReason(gameData, targetId, source);
                if (refusal.isPresent()) {
                    return refusal;
                }
                continue;
            }

            // Player-targeting position
            if (positionFilter instanceof PlayerPredicateTargetFilter playerFilter) {
                if (!gameData.playerIds.contains(targetId)) {
                    return Optional.of(GameText.plain("Invalid player target"));
                }
                // Preacher: the player index only selects whose creature is chosen; the player is
                // not a target, so shroud/hexproof/protection don't apply to it.
                boolean opponentIsChooserOnly = i == 0 && ability.isControllerChoosesOpponentForTarget()
                        && ability.getOpponentChosenTargetIndex() == 1;
                if (!opponentIsChooserOnly) {
                    refusal = targetabilityService.playerReason(gameData, targetId, source);
                    if (refusal.isPresent()) {
                        return refusal;
                    }
                }
                refusal =
                        checkPlayerPredicate(gameData, playerId, targetId, playerFilter.predicate(), playerFilter.errorMessage(),
                        findSourcePermanentIdByCardId(gameData, sourceCard.getId()), ability.getGainLink());
                if (refusal.isPresent()) {
                    return refusal;
                }
                continue;
            }

            // "Target player or planeswalker" position (Chandra, Pyromaster +1): the player side is
            // checked against the filter's player predicate, the permanent side falls through below.
            if (positionFilter instanceof AnyTargetPredicateTargetFilter anyFilter
                    && gameData.playerIds.contains(targetId)) {
                refusal = targetabilityService.playerReason(gameData, targetId, source);
                if (refusal.isPresent()) {
                    return refusal;
                }
                refusal =
                        checkPlayerPredicate(gameData, playerId, targetId, anyFilter.playerPredicate(), anyFilter.errorMessage(),
                        findSourcePermanentIdByCardId(gameData, sourceCard.getId()), ability.getGainLink());
                if (refusal.isPresent()) {
                    return refusal;
                }
                continue;
            }

            if (positionFilter instanceof GraveyardCardPredicateTargetFilter graveyardFilter) {
                refusal = checkGraveyardCardTarget(gameData, sourceCard, graveyardFilter, targetId, playerId, xValue,
                        ability.getGainLink());
                if (refusal.isPresent()) {
                    return refusal;
                }
                continue;
            }

            if (positionFilter instanceof ExiledCardPredicateTargetFilter exiledFilter) {
                refusal = checkExiledCardTarget(gameData, sourceCard, abilityEffects, exiledFilter,
                        targetId, playerId, xValue, ability.getGainLink());
                if (refusal.isPresent()) {
                    return refusal;
                }
                continue;
            }

            // Permanent-targeting position
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target == null) {
                return Optional.of(GameText.plain("Invalid target"));
            }

            refusal = targetabilityService.reason(gameData, target, source);
            if (refusal.isPresent()) {
                return refusal;
            }
            if (positionFilter == null && declaredRestriction != null
                    && !predicateEvaluationService.matchesPermanentPredicate(target, declaredRestriction,
                            abilityFilterContext(gameData, ability, sourceCard.getId(), playerId))) {
                return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, target),
                        " is not a legal target"));
            }
            // Per-position filter
            if (positionFilter != null) {
                var targetFilterContext = abilityFilterContext(gameData, ability, sourceCard.getId(), playerId);
                Optional<GameText> wrongPosition = predicateEvaluationService.checkTargetFilter(positionFilter, target,
                        targetFilterContext);
                // "Up to one target X and up to one target Y": when every slot is optional, an
                // omitted earlier slot shifts a later-slot target into an earlier list position.
                if (wrongPosition.isPresent() && !skippedOptionalSlotAccepts(ability, xValue, perPositionFilters, i,
                        target, targetFilterContext)) {
                    return wrongPosition;
                }
            }
        }

        if (allSlotsOptional && optionalSlots == null && targetIds.size() <= perPositionFilters.size()) {
            return Optional.of(GameText.plain("Targets cannot fill the declared target slots"));
        }
        refusal = checkTargetCardGroupConstraints(gameData, abilityEffects, targetIds);
        if (refusal.isPresent()) {
            return refusal;
        }
        refusal = checkMultiTargetConstraint(gameData, ability.getMultiTargetConstraint(), targetIds);
        if (refusal.isPresent()) {
            return refusal;
        }
        return checkFlagbearerTargetChoiceForMultiAbility(gameData, source, ability, targetIds, sourceCard, xValue);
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
            if (predicateEvaluationService.checkTargetFilter(filters.get(later), target, context).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private Optional<GameText> checkTargetCardGroupConstraints(GameData gameData, List<CardEffect> effects,
                                                               List<UUID> targetIds) {
        for (CardEffect effect : effects) {
            if (!(effect instanceof TargetCardGroupEffect groupedEffect)
                    || !groupedEffect.targetGroupsMustShareGraveyard()) {
                continue;
            }
            UUID sharedGraveyardOwnerId = null;
            for (int group : groupedEffect.targetGroups()) {
                if (group < 0 || group >= targetIds.size()) {
                    return Optional.of(GameText.plain("Must select all targets for the effect"));
                }
                UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, targetIds.get(group));
                if (graveyardOwnerId == null) {
                    return Optional.of(GameText.plain("Target card not found in any graveyard"));
                }
                if (sharedGraveyardOwnerId == null) {
                    sharedGraveyardOwnerId = graveyardOwnerId;
                } else if (!sharedGraveyardOwnerId.equals(graveyardOwnerId)) {
                    return Optional.of(GameText.plain("Those cards must be in the same graveyard"));
                }
            }
        }
        return Optional.empty();
    }

    public Optional<GameText> checkActivatedAbilityTargeting(GameData gameData,
                                                             UUID playerId,
                                                             ActivatedAbility ability,
                                                             List<CardEffect> abilityEffects,
                                                             UUID targetId,
                                                             Zone targetZone,
                                                             Card sourceCard,
                                                             int xValue) {
        return checkAbilityTargeting(gameData, targetabilityService.activatedAbility(gameData, sourceCard, playerId, ability, abilityEffects),
                ability, targetId, targetZone, sourceCard, xValue, hasCostDerivedManaValueTarget(abilityEffects));
    }

    public Optional<GameText> checkActivatedAbilityTargetingAfterCostSelection(GameData gameData,
                                                                                UUID playerId,
                                                                                ActivatedAbility ability,
                                                                                List<CardEffect> abilityEffects,
                                                                                UUID targetId,
                                                                                Zone targetZone,
                                                                                Card sourceCard,
                                                                                int xValue) {
        return checkAbilityTargeting(gameData, targetabilityService.activatedAbility(gameData, sourceCard, playerId, ability, abilityEffects),
                ability, targetId, targetZone, sourceCard, xValue, false);
    }

    /** Validates the one target of {@code source}, an ability that {@code ability} declares the targets of. */
    private Optional<GameText> checkAbilityTargeting(GameData gameData,
                                                     TargetSource source,
                                                     ActivatedAbility ability,
                                                     UUID targetId,
                                                     Zone targetZone,
                                                     Card sourceCard,
                                                     int xValue,
                                                     boolean deferCostDerivedXValueChecks) {
        UUID playerId = source.controllerId();
        List<CardEffect> abilityEffects = source.effects();
        // "Up to N" abilities (minTargets=0) allow choosing zero targets (CR 601.2c via 602.2b and 603.3d)
        if (ability.getMinTargets() == 0 && targetId == null) {
            return Optional.empty();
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
            return Optional.of(GameText.plain(playerOnly
                    ? "Ability requires a target player"
                    : "Ability requires a target"));
        }

        if (ability.getTargetFilter() != null && targetId != null) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target != null) {
                Optional<GameText> refusal = predicateEvaluationService.checkTargetFilter(
                        ability.getTargetFilter(),
                        target,
                        abilityFilterContext(gameData, ability, sourceCard.getId(), playerId).withXValue(xValue));
                if (refusal.isPresent()) {
                    return refusal;
                }
            } else if (gameData.playerIds.contains(targetId)
                    && ability.getTargetFilter() instanceof PlayerPredicateTargetFilter playerFilter) {
                Optional<GameText> refusal =
                        checkPlayerPredicate(gameData, playerId, targetId, playerFilter.predicate(), playerFilter.errorMessage(),
                        findSourcePermanentIdByCardId(gameData, sourceCard.getId()), ability.getGainLink());
                if (refusal.isPresent()) {
                    return refusal;
                }
            } else if (gameData.playerIds.contains(targetId)
                    && ability.getTargetFilter() instanceof AnyTargetPredicateTargetFilter anyFilter) {
                Optional<GameText> refusal =
                        checkPlayerPredicate(gameData, playerId, targetId, anyFilter.playerPredicate(), anyFilter.errorMessage(),
                        findSourcePermanentIdByCardId(gameData, sourceCard.getId()), ability.getGainLink());
                if (refusal.isPresent()) {
                    return refusal;
                }
            }
        } else if (!ability.getMultiTargetFilters().isEmpty()) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target != null) {
                Optional<GameText> refusal =
                        predicateEvaluationService.checkTargetFilter(ability.getMultiTargetFilters().getFirst(),
                        target,
                        abilityFilterContext(gameData, ability, sourceCard.getId(), playerId).withXValue(xValue));
                if (refusal.isPresent()) {
                    return refusal;
                }
            }
        }

        // Prefer the ability's printed target restriction when both it and an individual effect
        // reject the same target. The effect check still runs for all remaining restrictions.
        Optional<GameText> refusal = targetValidationService.checkEffectTargets(abilityEffects,
                new TargetValidationContext(gameData, targetId, targetZone, sourceCard, xValue,
                        playerId, null, deferCostDerivedXValueChecks,
                        findSourcePermanentIdByCardId(gameData, sourceCard.getId()), null)
                        .withGainLink(ability.getGainLink()));
        if (refusal.isPresent()) {
            return refusal;
        }

        if (targetId != null && gameData.playerIds.contains(targetId)) {
            refusal = targetabilityService.playerReason(gameData, targetId, source);
            if (refusal.isPresent()) {
                return refusal;
            }
        } else if (targetId != null) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target != null) {
                refusal = targetabilityService.reason(gameData, target, source);
                if (refusal.isPresent()) {
                    return refusal;
                }
            }
        }

        if (violatesFlagbearerTargetChoiceForAbility(gameData, source, ability, targetId, sourceCard, xValue)) {
            return Optional.of(GameText.plain("Must target a Flagbearer if able"));
        }
        return Optional.empty();
    }

    private boolean hasCostDerivedManaValueTarget(List<CardEffect> effects) {
        boolean tracksSacrificedManaValue = effects.stream().anyMatch(effect ->
                effect instanceof SacrificePermanentCost permanentCost && permanentCost.trackSacrificedManaValue());
        return tracksSacrificedManaValue && effects.stream().anyMatch(effect ->
                effect instanceof ReturnCardFromGraveyardEffect returnEffect
                        && (returnEffect.requiresManaValueEqualsX() || returnEffect.requiresManaValueAtMostX()));
    }

    /** Why {@code targetId} is no legal target of {@code card}, cast by {@code controllerId}; empty when it is legal. */
    public Optional<GameText> checkSpellTargeting(GameData gameData, Card card, UUID targetId, Zone targetZone,
                                                  UUID controllerId) {
        return checkSpellTargeting(gameData, card, targetId, targetZone, controllerId, EffectResolution.needsTarget(card), 0);
    }

    public Optional<GameText> checkSpellTargeting(GameData gameData, Card card, UUID targetId, Zone targetZone,
                                                  UUID controllerId, boolean needsTarget, int xValue) {
        return checkSpellTargeting(gameData, card, targetId, targetZone, controllerId, needsTarget, xValue, false);
    }

    public Optional<GameText> checkSpellTargeting(GameData gameData, Card card, UUID targetId, Zone targetZone,
                                                  UUID controllerId, boolean needsTarget, int xValue, boolean kicked) {
        return checkSpellTargeting(gameData, card, card.getCastingCostsAndSpellEffects(), targetId, targetZone,
                controllerId, needsTarget, xValue, kicked, false, false);
    }

    /** As above, for a spell whose targeting effects are {@code spellEffects} (the chosen modes'). */
    public Optional<GameText> checkSpellTargeting(GameData gameData, Card card, List<CardEffect> spellEffects,
                                                  UUID targetId, Zone targetZone, UUID controllerId,
                                                  boolean needsTarget, int xValue) {
        return checkSpellTargeting(gameData, card, spellEffects, targetId, targetZone, controllerId,
                needsTarget, xValue, false, false, false);
    }

    public Optional<GameText> checkSpellTargeting(GameData gameData, Card card, List<CardEffect> spellEffects,
                                                  UUID targetId, Zone targetZone, UUID controllerId,
                                                  boolean needsTarget, int xValue, boolean kicked,
                                                  boolean giftPromised, boolean teamworkCostPaid) {
        TargetFilter effectiveTargetFilter = targetFilterForCast(
                card.getTargetFilter(kicked), kicked, giftPromised, teamworkCostPaid);
        effectiveTargetFilter = TextChangeTransformer.transformTargetFilter(
                effectiveTargetFilter, TextChangeTransformer.globalColorWordReplacements(gameData));
        return checkSpellTargeting(gameData, card, spellEffects, targetId, targetZone, controllerId, needsTarget,
                xValue, kicked, false, effectiveTargetFilter);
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
                    controllerId, null, xValue, kicked);
        }
        if (targetZone == Zone.STACK
                || (spellEffects.stream().anyMatch(EffectResolution::targetsSpellOnStack)
                || card.getOwnEntryEffects().stream()
                        .anyMatch(EffectResolution::targetsSpellOnStack))
                && isSpellOnStack(gameData, targetId)) {
            TargetFilter stackTargetFilter = effectiveTargetFilter instanceof StackEntryPredicateTargetFilter
                    ? effectiveTargetFilter
                    : stackTargetFilter((TargetFilter) null, spellEffects);
            return checkSpellTargetOnStack(gameData, targetId, stackTargetFilter,
                    controllerId, null, xValue, kicked);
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
                    spellEffects, card.getOwnEntryEffectsSureToTrigger(),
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
                        spellEffects, card.getOwnEntryEffectsSureToTrigger(),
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

        TargetSource source = targetabilityService.spell(gameData, card, controllerId, spellEffects,
                effectiveTargetFilter);
        boolean declaresPermanentTarget = needsTarget
                || effectiveTargetFilter != null
                || !card.getTargetGroups().isEmpty();
        if (target != null && declaresPermanentTarget) {
            Optional<GameText> untargetable = targetabilityService.reason(gameData, target, source);
            if (untargetable.isPresent()) return untargetable;
        }

        if (target == null && needsTarget && gameData.playerIds.contains(targetId)) {
            Optional<GameText> untargetable = targetabilityService.playerReason(gameData, targetId, source);
            if (untargetable.isPresent()) return untargetable;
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
            Optional<GameText> filterReason = predicateEvaluationService.checkTargetFilter(effectiveTargetFilter,
                    target,
                    filterContext(gameData, card.getId(), controllerId).withXValue(xValue)
                            .withMadness(castForMadnessCost));
            if (filterReason.isPresent()) return filterReason;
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

    public Optional<GameText> checkFlagbearerTargetChoiceForSpellCast(GameData gameData, Card card,
                                                                       List<CardEffect> spellEffects,
                                                                       UUID targetId, List<UUID> targetIds,
                                                                       UUID controllerId, int xValue,
                                                                       boolean kicked) {
        if (!gameQueryService.hasFlagbearerTargetRequirementFromOpponent(gameData, controllerId)) {
            return Optional.empty();
        }
        if (containsFlagbearer(gameData, targetId, targetIds)) {
            return Optional.empty();
        }
        if (targetId == null && targetIds.isEmpty()) {
            return Optional.empty();
        }

        if (targetId != null && targetIds.isEmpty()) {
            TargetFilter targetFilter = targetFilterForKickedCast(card.getTargetFilter(kicked), kicked);
            if (hasLegalFlagbearerSpellTarget(gameData, card, spellEffects, controllerId, xValue, targetFilter)) {
                return Optional.of(GameText.plain("Must target a Flagbearer if able"));
            }
            return Optional.empty();
        }

        int firstGroupIndex = targetId == null || card.getTargetGroups().isEmpty() ? 0 : 1;
        if (targetId != null) {
            TargetFilter targetFilter = card.getTargetGroups().isEmpty()
                    ? card.getTargetFilter(kicked) : card.getTargetGroups().getFirst().getFilter(kicked);
            if (hasLegalFlagbearerSpellTarget(gameData, card, spellEffects, controllerId, xValue,
                    targetFilterForKickedCast(targetFilter, kicked))) {
                return Optional.of(GameText.plain("Must target a Flagbearer if able"));
            }
        }
        return checkFlagbearerTargetChoiceForMultiSpell(gameData, card, spellEffects, targetIds,
                controllerId, xValue, kicked, firstGroupIndex);
    }

    /**
     * Applies the Flagbearer requirement to a spell whose targets are chosen as divided amounts
     * (keys of {@code assignments}) rather than through the ordinary target lists.
     */
    public Optional<GameText> checkFlagbearerTargetChoiceForDividedAssignments(GameData gameData, Card card,
                                                                                List<CardEffect> spellEffects,
                                                                                java.util.Collection<UUID> assignedTargetIds,
                                                                                UUID controllerId) {
        if (!gameQueryService.hasFlagbearerTargetRequirementFromOpponent(gameData, controllerId)
                || containsFlagbearer(gameData, null, List.copyOf(assignedTargetIds))) {
            return Optional.empty();
        }
        if (hasLegalFlagbearerSpellTarget(gameData, card, spellEffects, controllerId, 0, null)) {
            return Optional.of(GameText.plain("Must target a Flagbearer if able"));
        }
        return Optional.empty();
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
        TargetSource source = targetabilityService.spell(gameData, card, controllerId, spellEffects, targetFilter);
        boolean legalPermanentTarget = gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(permanent -> gameQueryService.isFlagbearer(gameData, permanent))
                .anyMatch(permanent -> isLegalFlagbearerSpellTarget(
                        gameData, source, permanent, xValue, targetFilter));
        if (legalPermanentTarget) {
            return true;
        }
        return gameData.playerIds.stream()
                .filter(playerId -> gameQueryService.isFlagbearer(gameData, playerId))
                .anyMatch(playerId -> isLegalFlagbearerPlayerSpellTarget(
                        gameData, source, playerId, xValue, targetFilter));
    }

    private boolean isLegalFlagbearerPlayerSpellTarget(GameData gameData, TargetSource source, UUID candidate,
                                                        int xValue, TargetFilter targetFilter) {
        Card card = source.card();
        List<CardEffect> spellEffects = source.effects();
        UUID controllerId = source.controllerId();
        if (!EffectResolution.computeAllowedTargets(
                spellEffects, card.getOwnEntryEffectsSureToTrigger(),
                card.isAuraThatRequiresAttachment(), card.isEnchantPlayer()).contains(TargetType.PLAYER)) {
            return false;
        }
        if (targetabilityService.playerReason(gameData, candidate, source).isPresent()) {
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

    private boolean isLegalFlagbearerSpellTarget(GameData gameData, TargetSource source, Permanent candidate,
                                                  int xValue, TargetFilter targetFilter) {
        Card card = source.card();
        List<CardEffect> spellEffects = source.effects();
        UUID controllerId = source.controllerId();
        if (!EffectResolution.computeAllowedTargets(
                spellEffects, card.getOwnEntryEffectsSureToTrigger(),
                card.isAuraThatRequiresAttachment(), card.isEnchantPlayer()).contains(TargetType.PERMANENT)) {
            return false;
        }
        if (targetabilityService.reason(gameData, candidate, source).isPresent()) {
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

    private Optional<GameText> checkFlagbearerTargetChoiceForMultiSpell(GameData gameData, Card card,
                                                                         List<CardEffect> spellEffects,
                                                                         List<UUID> targetIds, UUID controllerId,
                                                                         int xValue, boolean kicked,
                                                                         int firstGroupIndex) {
        if (!gameQueryService.hasFlagbearerTargetRequirementFromOpponent(gameData, controllerId)
                || targetIds.stream().map(id -> gameQueryService.findPermanentById(gameData, id))
                .anyMatch(permanent -> permanent != null && gameQueryService.isFlagbearer(gameData, permanent))) {
            return Optional.empty();
        }
        List<TargetFilter> selectedPositionFilters = card.getTargetGroups().stream()
                .filter(group -> group.getIndex() >= firstGroupIndex)
                .flatMap(group -> java.util.stream.IntStream.range(0, group.getMaxTargets())
                        .mapToObj(ignored -> group.getFilter(kicked)))
                .limit(targetIds.size())
                .toList();
        TargetSource source = targetabilityService.spell(gameData, card, controllerId, spellEffects,
                card.getTargetFilter(kicked));
        boolean legalFlagbearer = gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(permanent -> gameQueryService.isFlagbearer(gameData, permanent))
                .anyMatch(permanent -> selectedPositionFilters.stream().anyMatch(positionFilter ->
                        isLegalFlagbearerSpellTarget(gameData, source, permanent, xValue,
                                positionFilter != null
                                        ? targetFilterForKickedCast(positionFilter, kicked)
                                        : targetFilterForKickedCast(card.getTargetFilter(kicked), kicked))));
        if (!legalFlagbearer) {
            legalFlagbearer = gameData.playerIds.stream()
                    .filter(playerId -> gameQueryService.isFlagbearer(gameData, playerId))
                    .anyMatch(playerId -> selectedPositionFilters.stream().anyMatch(positionFilter ->
                            isLegalFlagbearerPlayerSpellTarget(gameData, source, playerId, xValue,
                                    positionFilter != null
                                            ? targetFilterForKickedCast(positionFilter, kicked)
                                            : targetFilterForKickedCast(card.getTargetFilter(kicked), kicked))));
        }
        if (legalFlagbearer) {
            return Optional.of(GameText.plain("Must target a Flagbearer if able"));
        }
        return Optional.empty();
    }

    private boolean violatesFlagbearerTargetChoiceForAbility(GameData gameData, TargetSource source,
                                                              ActivatedAbility ability,
                                                              UUID targetId, Card sourceCard, int xValue) {
        if (targetId == null || !gameQueryService.hasFlagbearerTargetRequirementFromOpponent(gameData,
                source.controllerId())) {
            return false;
        }
        if (isFlagbearerTarget(gameData, targetId)) {
            return false;
        }
        boolean legalPermanentTarget = gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(permanent -> gameQueryService.isFlagbearer(gameData, permanent))
                .anyMatch(permanent -> isLegalFlagbearerAbilityTarget(
                        gameData, source, ability, permanent, sourceCard, xValue, ability.getTargetFilter()));
        if (legalPermanentTarget) {
            return true;
        }
        return gameData.playerIds.stream()
                .filter(candidate -> gameQueryService.isFlagbearer(gameData, candidate))
                .anyMatch(candidate -> isLegalFlagbearerPlayerAbilityTarget(
                        gameData, source, ability, candidate, sourceCard, xValue, ability.getTargetFilter()));
    }

    private boolean isFlagbearerTarget(GameData gameData, UUID targetId) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, targetId);
        return permanent != null
                ? gameQueryService.isFlagbearer(gameData, permanent)
                : gameQueryService.isFlagbearer(gameData, targetId);
    }

    private boolean isLegalFlagbearerPlayerAbilityTarget(GameData gameData, TargetSource source,
                                                          ActivatedAbility ability,
                                                          UUID candidate, Card sourceCard, int xValue,
                                                          TargetFilter targetFilter) {
        UUID playerId = source.controllerId();
        List<CardEffect> abilityEffects = source.effects();
        if (abilityEffects.stream().noneMatch(effect ->
                effect.targetSpec().admits(TargetPredicate.Kind.PLAYER))) {
            return false;
        }
        if (targetabilityService.playerReason(gameData, candidate, source).isPresent()) {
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

    private boolean isLegalFlagbearerAbilityTarget(GameData gameData, TargetSource source,
                                                    ActivatedAbility ability,
                                                    Permanent candidate, Card sourceCard, int xValue,
                                                    TargetFilter targetFilter) {
        UUID playerId = source.controllerId();
        List<CardEffect> abilityEffects = source.effects();
        if (abilityEffects.stream().noneMatch(effect ->
                effect.targetSpec().admits(TargetPredicate.Kind.PERMANENT))) {
            return false;
        }
        if (targetabilityService.reason(gameData, candidate, source).isPresent()) {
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

    private Optional<GameText> checkFlagbearerTargetChoiceForMultiAbility(GameData gameData, TargetSource source,
                                                                          ActivatedAbility ability,
                                                                          List<UUID> targetIds, Card sourceCard,
                                                                          int xValue) {
        if (!gameQueryService.hasFlagbearerTargetRequirementFromOpponent(gameData, source.controllerId())
                || targetIds.stream().anyMatch(id -> isFlagbearerTarget(gameData, id))) {
            return Optional.empty();
        }
        int positionCount = targetIds.size();
        boolean legalFlagbearer = gameData.playerBattlefields.values().stream()
                .flatMap(List::stream)
                .filter(permanent -> gameQueryService.isFlagbearer(gameData, permanent))
                .anyMatch(permanent -> java.util.stream.IntStream.range(0, positionCount)
                        .mapToObj(index -> index < ability.getMultiTargetFilters().size()
                                ? ability.getMultiTargetFilters().get(index) : ability.getTargetFilter())
                        .anyMatch(positionFilter -> isLegalFlagbearerAbilityTarget(
                                gameData, source, ability, permanent, sourceCard, xValue, positionFilter)));
        if (!legalFlagbearer) {
            legalFlagbearer = gameData.playerIds.stream()
                    .filter(candidate -> gameQueryService.isFlagbearer(gameData, candidate))
                    .anyMatch(candidate -> java.util.stream.IntStream.range(0, positionCount)
                            .mapToObj(index -> index < ability.getMultiTargetFilters().size()
                                    ? ability.getMultiTargetFilters().get(index) : ability.getTargetFilter())
                            .anyMatch(positionFilter -> isLegalFlagbearerPlayerAbilityTarget(
                                    gameData, source, ability, candidate, sourceCard, xValue,
                                    positionFilter)));
        }
        if (legalFlagbearer) {
            return Optional.of(GameText.plain("Must target a Flagbearer if able"));
        }
        return Optional.empty();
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
                    EffectResolution.needsTarget(card), xValue, kicked).isEmpty()) {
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
                if (checkSpellTargetGroup(gameData, card, groupIndex, List.of(permanent.getId()),
                        controllerId, xValue, kicked).isEmpty()) {
                    validTargets.add(permanent.getId());
                }
            }
        }
        return validTargets;
    }

    /**
     * Validates a battlefield target against an explicit target filter, such as the filter a modal
     * option declares for its own target. Non-permanent targets are left to the effect validation.
     */
    public Optional<GameText> checkPermanentTargetFilter(GameData gameData, TargetFilter filter, Card sourceCard,
                                                         UUID targetId, UUID controllerId) {
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (filter == null || target == null) {
            return Optional.empty();
        }
        return predicateEvaluationService.checkTargetFilter(filter, target,
                filterContext(gameData, sourceCard.getId(), controllerId));
    }

    public Optional<GameText> checkEffectTargetInZone(GameData gameData, Card card, UUID targetId, Zone targetZone) {
        return targetValidationService.checkEffectTargets(card.getCastingCostsAndSpellEffects(),
                new TargetValidationContext(gameData, targetId, targetZone, card));
    }

    public Optional<GameText> checkEffectTargetInZone(GameData gameData, Card card, UUID targetId, Zone targetZone,
                                                      UUID sourceControllerId) {
        return targetValidationService.checkEffectTargets(card.getCastingCostsAndSpellEffects(),
                new TargetValidationContext(gameData, targetId, targetZone, card, 0, sourceControllerId, null));
    }

    public Optional<GameText> checkEffectTargetInZone(GameData gameData, Card card, UUID targetId, Zone targetZone, int xValue) {
        return targetValidationService.checkEffectTargets(card.getCastingCostsAndSpellEffects(),
                new TargetValidationContext(gameData, targetId, targetZone, card, xValue));
    }

    public Optional<GameText> checkEffectTargetInZone(GameData gameData, Card card, UUID targetId, Zone targetZone,
                                                      int xValue, UUID sourceControllerId) {
        return targetValidationService.checkEffectTargets(card.getCastingCostsAndSpellEffects(),
                new TargetValidationContext(gameData, targetId, targetZone, card, xValue,
                        sourceControllerId, null));
    }

    /**
     * Validates a graveyard/exile target against an explicit effect list rather than the card's raw
     * SPELL slot. Used by modal spells, whose raw SPELL slot holds only the {@code ChooseOneEffect};
     * the chosen mode's unwrapped effects (and their target filters) must be validated instead.
     */
    public Optional<GameText> checkEffectTargetInZone(GameData gameData, Card card, List<CardEffect> effects,
                                                      UUID targetId, Zone targetZone) {
        return targetValidationService.checkEffectTargets(effects,
                new TargetValidationContext(gameData, targetId, targetZone, card));
    }

    public Optional<GameText> checkEffectTargetInZone(GameData gameData, Card card, List<CardEffect> effects,
                                                      UUID targetId, Zone targetZone, int xValue) {
        return targetValidationService.checkEffectTargets(effects,
                new TargetValidationContext(gameData, targetId, targetZone, card, xValue));
    }

    public Optional<GameText> checkEffectTargetInZone(GameData gameData, Card card, List<CardEffect> effects,
                                                      UUID targetId, Zone targetZone, int xValue,
                                                      UUID sourceControllerId) {
        return targetValidationService.checkEffectTargets(effects,
                new TargetValidationContext(gameData, targetId, targetZone, card, xValue,
                        sourceControllerId, null));
    }

    /**
     * Validates only the graveyard-targeting effects of a spell, ignoring permanent-targeting effects.
     * Used for spells with mixed graveyard + permanent targets (e.g. Yawgmoth's Vile Offering)
     * where each target type is validated separately.
     */
    public Optional<GameText> checkGraveyardEffectTargetOnly(GameData gameData, Card card, UUID targetId) {
        return checkGraveyardEffectTargetOnly(gameData, card, card.getCastingCostsAndSpellEffects(), targetId, 0);
    }

    /**
     * Mixed graveyard + permanent validation against an explicit effect list (modal unwrap) and
     * the announced X (Profane Command's MV ≤ X reanimate mode).
     */
    public Optional<GameText> checkGraveyardEffectTargetOnly(GameData gameData, Card card, List<CardEffect> effects,
                                                             UUID targetId, int xValue) {
        return checkGraveyardEffectTargetOnly(gameData, card, effects, targetId, xValue, null);
    }

    public Optional<GameText> checkGraveyardEffectTargetOnly(GameData gameData, Card card, List<CardEffect> effects,
                                                             UUID targetId, int xValue, UUID sourceControllerId) {
        List<CardEffect> graveyardEffects = effects.stream()
                .filter(e -> e.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD))
                // Unwrap conditional reanimation (e.g. Torrent of Souls' "if {B} was spent") so the
                // inner effect's card-type filter is enforced when the graveyard target is chosen.
                .map(e -> e instanceof ConditionalEffect conditional ? conditional.wrapped() : e)
                .toList();
        return targetValidationService.checkEffectTargets(graveyardEffects,
                new TargetValidationContext(gameData, targetId, Zone.GRAVEYARD, card, xValue,
                        sourceControllerId, null));
    }

    public Optional<GameText> checkMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds, UUID controllerId) {
        return checkMultiSpellTargets(gameData, card, targetIds, controllerId, 0, false);
    }

    public Optional<GameText> checkMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds, UUID controllerId, int xValue) {
        return checkMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, false);
    }

    public Optional<GameText> checkMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                                     UUID controllerId, int xValue, boolean kicked) {
        return checkMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked, 0,
                card.getCastingCostsAndSpellEffects());
    }

    public Optional<GameText> checkMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                                     UUID controllerId, int xValue, boolean kicked,
                                                     List<CardEffect> selectedEffects) {
        return checkMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked, 0,
                selectedEffects, null, false);
    }

    public Optional<GameText> checkMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                                     UUID controllerId, int xValue, boolean kicked,
                                                     boolean giftPromised, List<CardEffect> selectedEffects) {
        return checkMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked, 0,
                selectedEffects, null, giftPromised);
    }

    /**
     * Validates multi-target spell targets when some groups have a separately recorded target
     * count, such as a divided-damage assignment map followed by ordinary target IDs.
     */
    public Optional<GameText> checkMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                                     UUID controllerId, int xValue, boolean kicked,
                                                     List<CardEffect> selectedEffects,
                                                     List<Integer> targetGroupSizes) {
        return checkMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked, 0,
                selectedEffects, targetGroupSizes, false);
    }

    public Optional<GameText> checkMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                                     UUID controllerId, int xValue, boolean kicked,
                                                     boolean giftPromised, List<CardEffect> selectedEffects,
                                                     List<Integer> targetGroupSizes) {
        return checkMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked, 0,
                selectedEffects, targetGroupSizes, giftPromised);
    }

    /**
     * Validates the targets chosen for one spell target group when the number of targets in an
     * earlier group is supplied separately, such as a divided-damage assignment map.
     */
    public Optional<GameText> checkSpellTargetGroup(GameData gameData, Card card, int groupIndex,
                                                    List<UUID> targetIds, UUID controllerId,
                                                    int xValue, boolean kicked) {
        if (chosenBeforePayment(gameData, targetIds)) {
            return Optional.empty();
        }
        TargetGroup group = card.getTargetGroups().stream()
                .filter(candidate -> candidate.getIndex() == groupIndex)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown spell target group"));
        int minTargets = kicked ? group.getKickedMinTargets() : group.getMinTargets();
        minTargets = xScaledMinTargets(group, minTargets, xValue);
        int maxTargets = effectiveGroupMaxTargets(gameData, card, controllerId, null, group, xValue, kicked);
        Optional<GameText> refusal = checkMultiTargetCount(targetIds, minTargets, maxTargets);
        if (refusal.isPresent()) {
            return refusal;
        }

        int positionOffset = card.getTargetGroups().stream()
                .filter(candidate -> candidate.getIndex() < groupIndex)
                .mapToInt(candidate -> effectiveGroupMaxTargets(
                        gameData, card, controllerId, null, candidate, xValue, kicked))
                .sum();
        PermanentPredicate declaredRestriction = EffectResolution
                .declaredPermanentRestriction(card.getCastingCostsAndSpellEffects()).orElse(null);
        // Read-only per-target layered queries: one query scope for the group.
        return gameQueryService.withQueryScope(gameData, () -> {
            TargetSource source = targetabilityService.spell(gameData, card, controllerId);
            for (int i = 0; i < targetIds.size(); i++) {
                Optional<GameText> illegalTarget = checkMultiSpellTargetPosition(gameData, source, targetIds.get(i),
                        positionOffset + i, groupIndex, group.getFilter(kicked), declaredRestriction, kicked);
                if (illegalTarget.isPresent()) {
                    return illegalTarget;
                }
            }
            return Optional.empty();
        });
    }

    /** How many targets one target group of a spell being cast takes: between {@code min} and {@code max}. */
    public record TargetGroupBounds(int groupIndex, int min, int max) {
    }

    /**
     * The number of targets each of {@code card}'s target groups takes as it is cast with {@code xValue} and
     * {@code kicked} (CR 601.2c), in group order: a group bound to X takes at most X, a kicker's group its kicked
     * count, a gift group its count without the gift, and a group another ability chooses as it is put on the stack
     * ({@link Card#isTargetGroupOfAnotherAbility}) none.
     */
    public List<TargetGroupBounds> spellTargetGroupBounds(GameData gameData, Card card, UUID controllerId,
                                                          int xValue, boolean kicked) {
        return card.getTargetGroups().stream()
                .map(group -> {
                    if (card.isTargetGroupOfAnotherAbility(group.getIndex())) {
                        return new TargetGroupBounds(group.getIndex(), 0, 0);
                    }
                    int min = xScaledMinTargets(group, kicked ? group.getKickedMinTargets() : group.getMinTargets(),
                            xValue);
                    int max = group.getGiftPromisedMinTargets() > group.getMinTargets() ? min
                            : effectiveGroupMaxTargets(gameData, card, controllerId, null, group, xValue, kicked);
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
        SpellTargetLayout layout = spellTargetLayout(card, targetGroups, targetIds.size(), controllerId, xValue,
                kicked, 0, selectedEffects, sizes, false);
        if (layout.perPositionGroups().size() != targetIds.size()) {
            return false;
        }
        return gameQueryService.withQueryScope(gameData, () -> {
            TargetSource source = targetabilityService.spell(gameData, card, controllerId);
            for (int i = 0; i < targetIds.size(); i++) {
                if (checkSpellTargetLayoutPosition(gameData, source, layout, i, targetIds.get(i)).isPresent()) {
                    return false;
                }
            }
            return checkMultiTargetCount(targetIds, 0, Integer.MAX_VALUE, targetGroups, card.isAllowSharedTargets(),
                    false, sizes).isEmpty()
                    && (constraintPairs(card.getMultiTargetConstraint()) == ConstraintPairs.NONE
                    || checkMultiTargetConstraint(gameData, card.getMultiTargetConstraint(), targetIds).isEmpty());
        });
    }

    /** Validates the permanent target groups that follow a separately stored primary target. */
    public Optional<GameText> checkMixedSpellAndPermanentTargets(GameData gameData, Card card, List<UUID> targetIds,
                                                                  UUID controllerId, int xValue) {
        return checkMixedSpellAndPermanentTargets(
                gameData, card, targetIds, controllerId, xValue, card.getCastingCostsAndSpellEffects());
    }

    public Optional<GameText> checkMixedSpellAndPermanentTargets(GameData gameData, Card card, List<UUID> targetIds,
                                                                  UUID controllerId, int xValue,
                                                                  List<CardEffect> selectedEffects) {
        return checkMixedSpellAndPermanentTargets(
                gameData, card, targetIds, controllerId, xValue, false, selectedEffects);
    }

    public Optional<GameText> checkMixedSpellAndPermanentTargets(GameData gameData, Card card, List<UUID> targetIds,
                                                                  UUID controllerId, int xValue, boolean giftPromised,
                                                                  List<CardEffect> selectedEffects) {
        int firstPermanentGroupIndex = selectedEffects.stream()
                .filter(effect -> card.getEffectTargetIndex(effect) == 0)
                .anyMatch(EffectResolution::targetsSpellOnStack) ? 1 : 0;
        return checkMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, false,
                firstPermanentGroupIndex,
                selectedEffects, null, giftPromised, true);
    }

    public Optional<GameText> checkSpellTargetGroupsAfterPrimary(GameData gameData, Card card,
                                                                  List<UUID> targetIds, UUID controllerId,
                                                                  int xValue, boolean kicked) {
        return checkMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked, 1);
    }

    private Optional<GameText> checkMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                                      UUID controllerId, int xValue, boolean kicked, int firstGroupIndex) {
        return checkMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked,
                firstGroupIndex, card.getCastingCostsAndSpellEffects());
    }

    private Optional<GameText> checkMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                                      UUID controllerId, int xValue, boolean kicked, int firstGroupIndex,
                                                      List<CardEffect> selectedEffects) {
        return checkMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked,
                firstGroupIndex, selectedEffects, null, false);
    }

    private Optional<GameText> checkMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                                      UUID controllerId, int xValue, boolean kicked, int firstGroupIndex,
                                                      List<CardEffect> selectedEffects, boolean giftPromised) {
        return checkMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked,
                firstGroupIndex, selectedEffects, null, giftPromised);
    }

    private Optional<GameText> checkMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                                      UUID controllerId, int xValue, boolean kicked, int firstGroupIndex,
                                                      List<CardEffect> selectedEffects,
                                                      List<Integer> targetGroupSizes, boolean giftPromised) {
        return checkMultiSpellTargets(gameData, card, targetIds, controllerId, xValue, kicked,
                firstGroupIndex, selectedEffects, targetGroupSizes, giftPromised, false);
    }

    /**
     * Every target's legality checks (protection, hexproof, "can't be the target of") are layered queries, so the
     * validation, which changes nothing, shares one query scope instead of re-fingerprinting the board per query.
     */
    private Optional<GameText> checkMultiSpellTargets(GameData gameData, Card card, List<UUID> targetIds,
                                                      UUID controllerId, int xValue, boolean kicked, int firstGroupIndex,
                                                      List<CardEffect> selectedEffects,
                                                      List<Integer> targetGroupSizes, boolean giftPromised,
                                                      boolean skipStackTargetGroups) {
        if (chosenBeforePayment(gameData, targetIds)) {
            return Optional.empty();
        }
        return gameQueryService.withQueryScope(gameData, () -> checkMultiSpellTargetsInScope(gameData, card, targetIds,
                controllerId, xValue, kicked, firstGroupIndex, selectedEffects, targetGroupSizes, giftPromised,
                skipStackTargetGroups));
    }

    private Optional<GameText> checkMultiSpellTargetsInScope(GameData gameData, Card card, List<UUID> targetIds,
                                                             UUID controllerId, int xValue, boolean kicked,
                                                             int firstGroupIndex, List<CardEffect> selectedEffects,
                                                             List<Integer> targetGroupSizes, boolean giftPromised,
                                                             boolean skipStackTargetGroups) {
        List<TargetGroup> targetGroups = spellTargetGroups(card, firstGroupIndex, selectedEffects,
                skipStackTargetGroups).stream()
                .filter(group -> !card.isTargetGroupOfAnotherAbility(group.getIndex()))
                .toList();
        Optional<GameText> refusal =
                checkSpellTargetGroupCounts(gameData, card, targetGroups, targetIds, controllerId, xValue, kicked,
                targetGroupSizes, giftPromised);
        if (refusal.isPresent()) {
            return refusal;
        }
        SpellTargetLayout layout = spellTargetLayout(card, targetGroups, targetIds.size(), controllerId, xValue,
                kicked, firstGroupIndex, selectedEffects, targetGroupSizes, giftPromised);
        TargetSource source = targetabilityService.spell(gameData, card, controllerId);
        for (int i = 0; i < targetIds.size(); i++) {
            refusal = checkSpellTargetLayoutPosition(gameData, source, layout, i, targetIds.get(i));
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        return checkSpellTargetLayoutConstraints(gameData, card, layout, targetIds, true);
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
        MultiTargetConstraint constraint = entry.targetConstraint();
        ConstraintPairs pairs = constraintPairs(constraint);
        return new MultiSpellTargetLegality(
                (position, targetId) -> isLegalNewTarget(gameData, entry, position, targetId),
                targetIds -> gameQueryService.withQueryScope(gameData, () -> checkNewTargetsTogether(gameData, entry,
                        slots, targetIds, listStart, pairs == ConstraintPairs.NONE ? constraint : null).isEmpty()),
                (first, firstTarget, second, secondTarget) -> pairs == ConstraintPairs.NONE || first < listStart
                        || (pairs == ConstraintPairs.WITH_FIRST_TARGET && first != listStart)
                        || gameQueryService.withQueryScope(gameData, () -> checkMultiTargetConstraint(
                                gameData, constraint, List.of(firstTarget, secondTarget)).isEmpty()),
                distinctTargetScopes(gameData, entry, slots, constraint));
    }

    /**
     * The constraints on {@code targetIds}, the entry's targets with some changed, that are judged on the whole list:
     * the card's constraints between its target groups, {@code constraint} when it isn't pairwise, and those the
     * effects put on the graveyard cards they target.
     */
    private Optional<GameText> checkNewTargetsTogether(GameData gameData, StackEntry entry, List<StackEntry.TargetSlot> slots,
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
                Optional<GameText> refusal = checkSpellTargetLayoutConstraints(gameData, card, layout, flatTargetIds, false);
                if (refusal.isPresent()) {
                    return refusal;
                }
            }
        }
        if (constraint != MultiTargetConstraint.AT_MOST_ONE_PER_COLOR) {
            Optional<GameText> refusal =
                    checkMultiTargetConstraint(gameData, constraint, targetIds.subList(listStart, targetIds.size()));
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        if (isAbility(entry)) {
            Optional<GameText> refusal = checkTargetCardGroupConstraints(gameData, entry.getEffectsToResolve(), targetIds);
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        return checkNewGraveyardTargetsTogether(gameData, entry, targetIds, graveyardCardIds);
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

    private Optional<GameText> checkNewGraveyardTargetsTogether(GameData gameData, StackEntry entry, List<UUID> targetIds,
                                                                List<UUID> graveyardCardIds) {
        if (graveyardCardIds.isEmpty()) {
            return Optional.empty();
        }
        CardSubject.TargetGraveyardCards targets = EffectResolution.targetGraveyardCards(entry.getEffectsToResolve());
        if (targets != null && targets.maxTotalPower() != null
                && totalGraveyardCardPower(gameData, graveyardCardIds) > targets.maxTotalPower()) {
            return Optional.of(GameText.plain("Target cards' total power cannot exceed " + targets.maxTotalPower()));
        }
        boolean singleGraveyard = targets != null && targets.singleGraveyard();
        for (CardEffect effect : entry.getEffectsToResolve()) {
            if (effect instanceof ReturnTargetCardsFromGraveyardToBattlefieldEffect returnTargets) {
                singleGraveyard |= returnTargets.singleGraveyard();
                if (returnTargets.hasTotalManaValueCap() && graveyardCardIds.stream()
                        .map(id -> gameQueryService.findCardInGraveyardById(gameData, id))
                        .mapToInt(gameData::manaValueOf).sum() > returnTargets.maxTotalManaValue()) {
                    return Optional.of(GameText.plain("The total mana value of the targets cannot exceed "
                            + returnTargets.maxTotalManaValue()));
                }
            }
            // "Target player shuffles up to three target cards from their graveyard": the cards are that player's.
            if (effect instanceof TargetedGraveyardCardsEffect fromPlayer && fromPlayer.targetPlayer()
                    && graveyardCardIds.stream().anyMatch(id -> !targetIds.contains(
                    gameQueryService.findGraveyardOwnerById(gameData, id)))) {
                return Optional.of(GameText.plain("Target cards must be in the target player's graveyard"));
            }
        }
        if (singleGraveyard) {
            return checkMultiTargetConstraint(gameData, MultiTargetConstraint.SINGLE_GRAVEYARD, graveyardCardIds);
        }
        return Optional.empty();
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
        UUID tiedPlayerId = position < slots.size()
                ? entry.getTargetControllersAtCast().get(entry.targetAt(slot)) : null;
        if (tiedPlayerId != null
                && !tiedPlayerId.equals(gameQueryService.findPermanentController(gameData, candidateId))) {
            return false;
        }
        return gameQueryService.withQueryScope(gameData, () -> {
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
        return checkAbilityTargeting(gameData, targetabilityService.of(gameData, entry, filter).withEffects(effects),
                new ActivatedAbility(false, null, effects, "new target", filter), candidateId,
                entry.getTargetZone(), entry.getCard(), entry.getXValue(), hasCostDerivedManaValueTarget(effects)).isEmpty();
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
                    targetFilterForCast(stackTargetFilter(stackTargetFilter(entry, filter), effects), entry.isKicked(), entry.isGiftPromised(),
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
                    filter instanceof StackEntryPredicateTargetFilter ? filter
                            : stackTargetFilter((TargetFilter) null, effects), entry.getControllerId(),
                    entry.getSourcePermanentSnapshot(), entry.getXValue(), false, entry.getGainLink()).isEmpty();
        }
        if (gameQueryService.findCardInGraveyardById(gameData, candidateId) != null) {
            if (!isTargetableGraveyardCard(gameData, entry, candidateId, effects)) {
                return false;
            }
            if (filter instanceof GraveyardCardPredicateTargetFilter graveyardFilter) {
                return checkGraveyardCardTarget(gameData, entry.getCard(), graveyardFilter, candidateId,
                        entry.getControllerId(), entry.getXValue(), entry.getGainLink()).isEmpty();
            }
            return filter == null && (entry.getTargetCardIds().contains(targetIds.get(index))
                    || effects.stream().anyMatch(effect ->
                    effect.targetSpec().admits(TargetPredicate.Kind.GRAVEYARD_CARD)))
                    && isTargetCardLegal(gameData, entry, candidateId, -1, effects);
        }
        if (exileTargetExists(gameData, entry, candidateId)) {
            if (filter instanceof ExiledCardPredicateTargetFilter exiledFilter) {
                return checkExiledCardTarget(gameData, entry.getCard(), effects, exiledFilter, candidateId,
                        entry.getControllerId(), entry.getXValue(), entry.getGainLink()).isEmpty();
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
                new TargetValidationContext(gameData, candidateId, null, TargetabilityService.castFace(entry), entry.getXValue(),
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
        if (groupFilter != null && checkGraveyardCardTarget(gameData, entry.getCard(), groupFilter, candidateId, entry.getControllerId(),
                    entry.getXValue(), entry.getGainLink()).isPresent()) {
            return false;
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
     * How {@code constraint}'s {@link #checkMultiTargetConstraint} check splits into pairs: it holds for a list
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
                 DIFFERENT_CONTROLLERS,
                 ONE_PER_CONTROLLER_IF_ABLE, ONE_PER_OPPONENT, ONE_PER_OPPONENT_IF_ABLE,
                 AT_MOST_ONE_INSTANT_AND_ONE_SORCERY -> ConstraintPairs.EVERY_PAIR;
            case CONTROLLED_BY_FIRST_TARGET, CONTROLLED_BY_PLAYER_DAMAGED_BY_FIRST_TARGET_THIS_COMBAT,
                 ATTACHED_TO_FIRST_TARGET, BLOCKED_BY_FIRST_TARGET, SAME_CREATURE_OR_LAND_TYPE_AS_FIRST_AURA_HOST,
                 MANA_VALUE_AT_MOST_FIRST_TARGET, POWER_AT_MOST_FIRST_TARGET -> ConstraintPairs.WITH_FIRST_TARGET;
            default -> ConstraintPairs.NONE;
        };
    }

    /**
     * Which of the entry's targets must be different, as {@link #checkMultiTargetCount} enforces it as the targets are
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
    private Optional<GameText> checkSpellTargetGroupCounts(GameData gameData, Card card, List<TargetGroup> targetGroups,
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
                    return Optional.of(GameText.plain("Must target between " + groupMinTargets
                            + " and " + groupMaxTargets + " targets in each target group"));
                }
                expectedTargetCount += groupTargetCount;
            }
            if (targetIds == null || targetIds.size() != expectedTargetCount) {
                return Optional.of(GameText.plain("Target group sizes do not match the target list"));
            }
        }
        return checkMultiTargetCount(targetIds, minTargets, maxTargets, targetGroups, card.isAllowSharedTargets(),
                card.getMultiTargetConstraint()
                        == MultiTargetConstraint.AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_AND_ONE_PLANESWALKER
                        || card.getMultiTargetConstraint()
                        == MultiTargetConstraint.AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_ONE_PLANESWALKER_AND_ONE_LAND,
                targetGroupSizes);
    }

    /** Whether {@code targetId} is legal at {@code position} on its own, apart from the other targets. */
    private Optional<GameText> checkSpellTargetLayoutPosition(GameData gameData, TargetSource source, SpellTargetLayout layout,
                                                              int position, UUID targetId) {
        Card card = source.card();
        UUID controllerId = layout.controllerId();
        int xValue = layout.xValue();
        boolean kicked = layout.kicked();
        boolean giftPromised = layout.giftPromised();
        List<CardEffect> selectedEffects = layout.selectedEffects();
        List<Integer> targetGroupSizes = layout.targetGroupSizes();
        // Targets not yet laid out over the color groups may stand for any color they are; the constraint check
        // judges whether they can all be assigned one. Laid out, each must be the color of its own group.
        if (card.getMultiTargetConstraint() == MultiTargetConstraint.AT_MOST_ONE_PER_COLOR
                && (targetGroupSizes == null || targetGroupSizes.isEmpty())) {
            return checkGraveyardCardTarget(gameData, card, new GraveyardCardPredicateTargetFilter(null,
                            com.github.laxika.magicalvibes.model.GraveyardSearchScope.CONTROLLERS_GRAVEYARD),
                    targetId, controllerId, xValue);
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
                return Optional.of(GameText.plain("This spell cannot target players"));
            }
            TargetFilter playerSlotFilter = getPositionFilter(layout.perPositionFilters(), position);
            if (playerSlotFilter instanceof AnyTargetPredicateTargetFilter anyFilter) {
                Optional<GameText> refusal = targetabilityService.playerReason(gameData, targetId, source);
                if (refusal.isPresent()) {
                    return refusal;
                }
                return checkPlayerPredicate(gameData, controllerId, targetId, anyFilter.playerPredicate(),
                        anyFilter.errorMessage());
            }
            if (playerSlotFilter instanceof PlayerPredicateTargetFilter playerFilter) {
                Optional<GameText> refusal = targetabilityService.playerReason(gameData, targetId, source);
                if (refusal.isPresent()) {
                    return refusal;
                }
                return checkPlayerPredicate(gameData, controllerId, targetId, playerFilter.predicate(),
                        playerFilter.errorMessage());
            }
            if (EffectResolution.needsTarget(card)) {
                return targetabilityService.playerReason(gameData, targetId, source);
            }
            return Optional.empty();
        }

        // Graveyard-targeting position (the group declares which graveyards and which cards)
        TargetFilter slotFilter = getPositionFilter(layout.perPositionFilters(), position);
        if (slotFilter instanceof GraveyardCardPredicateTargetFilter graveyardFilter) {
            return checkGraveyardCardTarget(gameData, card, graveyardFilter, targetId, controllerId, xValue);
        }

        // Permanent-targeting position
        if (isSpellOnStack(gameData, targetId)) {
            return checkSpellTargetOnStack(gameData, targetId, slotFilter, controllerId);
        }
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) {
            return Optional.of(GameText.plain("Invalid target"));
        }

        // Apply per-position target filter if available; otherwise fall back to the card-level
        // targetFilter, then to what the spell's own effects declare — "any target" (CR 115.4)
        // makes a planeswalker legal here, which the creature-only default below rejected even
        // though enumeration offered it. That default now applies only to a slot no effect
        // restricts.
        TargetFilter positionFilter = slotFilter;
        if (positionFilter != null) {
            Optional<GameText> refusal = predicateEvaluationService.checkTargetFilter(
                    targetFilterForCast(positionFilter, kicked, giftPromised), target,
                    filterContext(gameData, card.getId(), controllerId).withXValue(xValue));
            if (refusal.isPresent()) {
                return refusal;
            }
        } else if (card.getTargetFilter(kicked) != null && !inheritsFirstGroupFilter(card, targetGroup, kicked)) {
            Optional<GameText> refusal = predicateEvaluationService.checkTargetFilter(
                    targetFilterForCast(card.getTargetFilter(kicked), kicked, giftPromised), target,
                    filterContext(gameData, card.getId(), controllerId).withXValue(xValue));
            if (refusal.isPresent()) {
                return refusal;
            }
        } else if (declaredRestriction != null) {
            if (!predicateEvaluationService.matchesPermanentPredicate(target, declaredRestriction,
                    filterContext(gameData, card.getId(), controllerId))) {
                return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, target),
                        " is not a legal target"));
            }
        } else if (!groupRequiresPermanent && !gameQueryService.isCreature(gameData, target)) {
            return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, target), " is not a creature"));
        }

        if (EffectResolution.needsTarget(selectedEffects, List.of(),
                card.isAuraThatRequiresAttachment(), card.isEnchantPlayer())) {
            return targetabilityService.reason(gameData, target, source);
        }
        return Optional.empty();
    }

    /**
     * The constraints between a target-group spell's positions, past counting and distinctness. Without
     * {@code includeMultiTargetConstraint} the card's {@link MultiTargetConstraint} check is left to the caller, which
     * judges it pair by pair; the coverage of a "for each opponent" constraint is still checked here.
     */
    private Optional<GameText> checkSpellTargetLayoutConstraints(GameData gameData, Card card, SpellTargetLayout layout,
                                                                 List<UUID> targetIds, boolean includeMultiTargetConstraint) {
        UUID controllerId = layout.controllerId();
        if (card.getMultiTargetConstraint() == MultiTargetConstraint.AT_MOST_ONE_PER_COLOR) {
            if (targetGroupAssignmentService.assignDistinctColors(gameData, targetIds).isEmpty()) {
                return Optional.of(GameText.plain("Must choose at most one card for each color"));
            }
            return Optional.empty();
        }
        Optional<GameText> refusal =
                checkAggregateManaValueTargetGroups(gameData, card, targetIds, layout.perPositionGroups(),
                controllerId, layout.xValue());
        if (refusal.isPresent()) {
            return refusal;
        }

        refusal = checkGraveyardChoicePowerLimit(gameData, card, targetIds, layout.selectedEffects(),
                layout.targetGroups());
        if (refusal.isPresent()) {
            return refusal;
        }
        if (includeMultiTargetConstraint) {
            refusal = checkMultiTargetConstraint(gameData, card.getMultiTargetConstraint(), targetIds);
            if (refusal.isPresent()) {
                return refusal;
            }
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
                    return Optional.of(GameText.plain(includesController
                            ? "Must target a permanent controlled by each player if able"
                            : "Must target a permanent controlled by each opponent if able"));
                }
            }
        }
        return Optional.empty();
    }

    private Optional<GameText> checkGraveyardChoicePowerLimit(GameData gameData, Card card, List<UUID> targetIds,
                                                              List<CardEffect> selectedEffects,
                                                              List<TargetGroup> targetGroups) {
        if (targetGroups.size() != 1
                || !(targetGroups.getFirst().getFilter() instanceof GraveyardCardPredicateTargetFilter)) {
            return Optional.empty();
        }
        return checkGraveyardChoicePowerLimit(gameData, card, targetIds, selectedEffects);
    }

    /**
     * Whether the spell can choose as many of the target cards in graveyards its steps name
     * ({@link CardSubject.TargetGraveyardCards}) as they require at least ("two target creature cards in your graveyard":
     * two), from one graveyard where they say so, those its "return target cards from your graveyard to your hand"
     * requires ({@link #checkGraveyardReturnTargets}), those its "return target cards from a graveyard to the
     * battlefield" requires ({@link ReturnTargetCardsFromGraveyardToBattlefieldEffect#minTargets()}), and one for each
     * independent group that must have a target ({@link IndependentlyTargetedGraveyardCardsEffect}), a kicked spell's
     * own groups aside; a spell that can't choose them can't be cast (CR 601.2c). True when it requires none.
     */
    public boolean hasRequiredGraveyardCardTargets(GameData gameData, Card card, List<CardEffect> spellEffects,
                                                   UUID controllerId) {
        if (spellEffects.stream().filter(ReturnTargetCardsFromGraveyardToHandEffect.class::isInstance)
                .map(ReturnTargetCardsFromGraveyardToHandEffect.class::cast).findFirst()
                .flatMap(returned -> checkGraveyardReturnTargets(gameData, controllerId, card, returned, false, false))
                .isPresent()) {
            return false;
        }
        if (EffectResolution.expandConditionalTargetingEffects(spellEffects).stream()
                .filter(IndependentlyTargetedGraveyardCardsEffect.class::isInstance)
                .map(IndependentlyTargetedGraveyardCardsEffect.class::cast)
                .anyMatch(independent -> !hasRequiredIndependentTargets(gameData, card, independent, controllerId))) {
            return false;
        }
        if (spellEffects.stream().filter(ReturnTargetCardsFromGraveyardToBattlefieldEffect.class::isInstance)
                .map(ReturnTargetCardsFromGraveyardToBattlefieldEffect.class::cast)
                .anyMatch(returned -> !hasRequiredReturnTargets(gameData, card, returned, controllerId))) {
            return false;
        }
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

    private boolean hasRequiredReturnTargets(GameData gameData, Card card,
                                             ReturnTargetCardsFromGraveyardToBattlefieldEffect effect,
                                             UUID controllerId) {
        if (effect.minTargets() == 0) {
            return true;
        }
        Set<UUID> diedThisTurn = effect.fromBattlefieldThisTurn()
                ? DepartureHistory.cardIdsPutIntoGraveyardFromBattlefield(gameData.turnHistory()) : null;
        LongStream inEach = effect.source().graveyardOwners(gameData.orderedPlayerIds, controllerId).stream()
                .mapToLong(ownerId -> targetCardsIn(gameData, ownerId, controllerId)
                        .filter(candidate -> diedThisTurn == null || diedThisTurn.contains(candidate.getId()))
                        .filter(candidate -> effect.filter() == null || predicateEvaluationService
                                .matchesCardPredicate(candidate, effect.filter(), card.getId(), gameData, ownerId))
                        .count());
        return (effect.singleGraveyard() ? inEach.max().orElse(0) : inEach.sum()) >= effect.minTargets();
    }

    private boolean hasRequiredIndependentTargets(GameData gameData, Card card,
                                                  IndependentlyTargetedGraveyardCardsEffect effect,
                                                  UUID controllerId) {
        for (int group = 0; group < effect.targetFilters().size(); group++) {
            if (effect.minimumTargetCounts().get(group) == 0 || effect.targetGroupsOnlyWhenKicked().get(group)) {
                continue;
            }
            CardPredicate filter = effect.targetFilters().get(group);
            if (effect.targetScopes().get(group).graveyardOwners(gameData.orderedPlayerIds, controllerId).stream()
                    .flatMap(ownerId -> targetCardsIn(gameData, ownerId, controllerId))
                    .noneMatch(candidate -> predicateEvaluationService.matchesCardPredicate(
                            candidate, filter, card.getId(), gameData))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Why {@code card} can't choose the target cards {@code effect} returns from its controller's graveyard
     * (CR 601.2c): too few match, none of a card type it needs one of, or no two that share a creature type where it
     * wants a pair. Its target group's minimum is the one of a kicked spell or a promised gift where it was.
     */
    public Optional<GameText> checkGraveyardReturnTargets(GameData gameData, UUID controllerId, Card card,
                                                          ReturnTargetCardsFromGraveyardToHandEffect effect,
                                                          boolean kicked, boolean giftPromised) {
        int requiredTargets = effect.minTargets();
        int targetGroupIndex = card.getEffectTargetIndex(effect);
        if (targetGroupIndex >= 0 && targetGroupIndex < card.getTargetGroups().size()) {
            TargetGroup targetGroup = card.getTargetGroups().get(targetGroupIndex);
            if (targetGroup.getFilter() instanceof GraveyardCardPredicateTargetFilter) {
                int groupMinTargets = giftPromised
                        ? targetGroup.getGiftPromisedMinTargets()
                        : kicked ? targetGroup.getKickedMinTargets() : targetGroup.getMinTargets();
                requiredTargets = Math.max(requiredTargets, groupMinTargets);
            }
        }
        if (requiredTargets <= 0 && !effect.requireSharedCreatureType()) {
            return Optional.empty();
        }
        List<Card> matching = targetCardsIn(gameData, controllerId, controllerId)
                .filter(candidate -> predicateEvaluationService.matchesCardPredicate(candidate, effect.filter(), null,
                        gameData))
                .toList();
        if (matching.size() < requiredTargets) {
            return Optional.of(GameText.plain("The spell requires " + requiredTargets
                    + " matching cards in your graveyard"));
        }
        for (CardType requiredType : effect.requiredCardTypes()) {
            if (matching.stream().noneMatch(candidate ->
                    gameQueryService.cardHasType(candidate, requiredType, gameData, controllerId))) {
                return Optional.of(GameText.plain("The spell requires a " + requiredType.name().toLowerCase()
                        + " card in your graveyard"));
            }
        }
        return !effect.requireSharedCreatureType() || matching.stream().anyMatch(first -> matching.stream()
                .anyMatch(second -> !first.getId().equals(second.getId())
                        && gameQueryService.shareCreatureType(gameData, first, second))) ? Optional.empty()
                : Optional.of(GameText.plain("The spell requires two creature cards that share a creature type"));
    }

    /**
     * The greatest X for which enough cards lie in graveyards to choose the X target cards one of {@code spellEffects}
     * takes from there, as many different mana values where the card wants its targets to differ in them (CR 601.2c),
     * from the graveyard of {@code targetPlayerId} where they are a target player's, or of whichever player has the
     * most while it is {@code null}; empty when no effect takes X of them.
     */
    public OptionalInt greatestXOfTargetGraveyardCards(GameData gameData, Card card, List<CardEffect> spellEffects,
                                                       UUID controllerId, UUID targetPlayerId) {
        OptionalInt greatest = OptionalInt.empty();
        CardSubject.TargetGraveyardCards ofPlayer = EffectResolution.targetGraveyardCards(spellEffects);
        if (ofPlayer != null && ofPlayer.ofTargetPlayer()) {
            greatest = OptionalInt.of((int) gameData.orderedPlayerIds.stream()
                    .filter(ownerId -> targetPlayerId == null || ownerId.equals(targetPlayerId))
                    .mapToLong(ownerId -> targetCardsIn(gameData, ownerId, controllerId)
                            .filter(candidate -> ofPlayer.filter() == null || predicateEvaluationService
                                    .matchesCardPredicate(candidate, ofPlayer.filter(), card.getId(), gameData, ownerId))
                            .count())
                    .max().orElse(0));
        }
        for (CardEffect effect : spellEffects) {
            long most = switch (effect) {
                case ExileCardsFromGraveyardEffect exile
                        when exile.xScaled() && exile.exactTargets() -> {
                    LongStream inEach = (exile.singleGraveyard() ? GraveyardSearchScope.ALL_GRAVEYARDS
                            : exile.exactSpellGraveyardScope())
                            .graveyardOwners(gameData.orderedPlayerIds, controllerId).stream()
                            .mapToLong(ownerId -> targetCardsIn(gameData, ownerId, controllerId)
                                    .filter(candidate -> exile.filter() == null
                                            || predicateEvaluationService.matchesCardPredicate(candidate,
                                            exile.filter(), card.getId(), gameData, ownerId))
                                    .count());
                    yield (exile.singleGraveyard() ? inEach.max().orElse(0) : inEach.sum())
                            / Math.max(1, exile.maxTargetsForX(1));
                }
                case ReturnTargetCardsFromGraveyardToBattlefieldEffect returned when returned.xScaled() -> {
                    Set<UUID> diedThisTurn = returned.fromBattlefieldThisTurn()
                            ? DepartureHistory.cardIdsPutIntoGraveyardFromBattlefield(gameData.turnHistory()) : null;
                    yield targetCardsIn(gameData, controllerId, controllerId)
                            .filter(candidate -> diedThisTurn == null || diedThisTurn.contains(candidate.getId()))
                            .filter(candidate -> predicateEvaluationService.matchesCardPredicate(candidate,
                                    returned.filter(), card.getId(), gameData, controllerId))
                            .count();
                }
                case ReturnTargetCardsFromGraveyardToHandEffect returned when returned.xScaled() -> {
                    List<Card> matching = targetCardsIn(gameData, controllerId, controllerId)
                            .filter(candidate -> predicateEvaluationService.matchesCardPredicate(candidate,
                                    returned.filter(), card.getId(), gameData))
                            .toList();
                    yield card.getMultiTargetConstraint() == MultiTargetConstraint.DIFFERENT_MANA_VALUES
                            ? matching.stream().map(gameData::manaValueOf).distinct().count() : matching.size();
                }
                default -> -1;
            };
            if (most >= 0) {
                greatest = OptionalInt.of((int) Math.min(most, greatest.orElse(Integer.MAX_VALUE)));
            }
        }
        return greatest;
    }

    private Stream<Card> targetCardsIn(GameData gameData, UUID graveyardOwnerId, UUID controllerId) {
        return gameQueryService.targetableGraveyardCards(gameData, graveyardOwnerId, controllerId).stream();
    }

    /**
     * "Any number of target creature cards with total power 10 or less" ({@link CardSubject.TargetGraveyardCards} with a
     * total power cap): refuses targets whose powers, as the cards are in the graveyard, add up to more than the cap.
     */
    public Optional<GameText> checkGraveyardChoicePowerLimit(GameData gameData, Card card, List<UUID> targetIds,
                                                             List<CardEffect> selectedEffects) {
        List<CardEffect> effects = new ArrayList<>(card.getCastingCostsAndSpellEffects());
        if (selectedEffects != null) {
            selectedEffects.stream()
                    .filter(effect -> !effects.contains(effect))
                    .forEach(effects::add);
        }
        CardSubject.TargetGraveyardCards targets = EffectResolution.targetGraveyardCards(effects);
        if (targets == null || targets.maxTotalPower() == null) {
            return Optional.empty();
        }
        if (totalGraveyardCardPower(gameData, targetIds) > targets.maxTotalPower()) {
            return Optional.of(GameText.plain("Target cards' total power cannot exceed " + targets.maxTotalPower()));
        }
        return Optional.empty();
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

    private Optional<GameText> checkMultiSpellTargetPosition(GameData gameData, TargetSource source, UUID targetId,
                                                              int positionIndex,
                                                              int groupIndex, TargetFilter positionFilter,
                                                              PermanentPredicate declaredRestriction,
                                                              boolean kicked) {
        Card card = source.card();
        UUID controllerId = source.controllerId();
        if (gameData.playerIds.contains(targetId)) {
            if (!card.doesPositionAllowPlayerTargets(positionIndex, kicked)) {
                return Optional.of(GameText.plain("This spell cannot target players"));
            }
            if (positionFilter instanceof AnyTargetPredicateTargetFilter anyFilter) {
                Optional<GameText> refusal = targetabilityService.playerReason(gameData, targetId, source);
                if (refusal.isPresent()) {
                    return refusal;
                }
                return checkPlayerPredicate(gameData, controllerId, targetId, anyFilter.playerPredicate(),
                        anyFilter.errorMessage());
            }
            if (positionFilter instanceof PlayerPredicateTargetFilter playerFilter) {
                Optional<GameText> refusal = targetabilityService.playerReason(gameData, targetId, source);
                if (refusal.isPresent()) {
                    return refusal;
                }
                return checkPlayerPredicate(gameData, controllerId, targetId, playerFilter.predicate(),
                        playerFilter.errorMessage());
            }
            if (EffectResolution.needsTarget(card)) {
                return targetabilityService.playerReason(gameData, targetId, source);
            }
            return Optional.empty();
        }

        if (positionFilter instanceof GraveyardCardPredicateTargetFilter graveyardFilter) {
            return checkGraveyardCardTarget(gameData, card, graveyardFilter, targetId, controllerId);
        }
        if (isSpellOnStack(gameData, targetId)) {
            return checkSpellTargetOnStack(gameData, targetId, positionFilter, controllerId);
        }
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) {
            return Optional.of(GameText.plain("Invalid target"));
        }

        if (positionFilter != null) {
            Optional<GameText> refusal =
                    predicateEvaluationService.checkTargetFilter(targetFilterForKickedCast(positionFilter, kicked), target,
                    filterContext(gameData, card.getId(), controllerId));
            if (refusal.isPresent()) {
                return refusal;
            }
        } else if (card.getTargetFilter(kicked) != null) {
            Optional<GameText> refusal =
                    predicateEvaluationService.checkTargetFilter(targetFilterForKickedCast(card.getTargetFilter(kicked), kicked), target,
                    filterContext(gameData, card.getId(), controllerId));
            if (refusal.isPresent()) {
                return refusal;
            }
        } else if (declaredRestriction != null) {
            if (!predicateEvaluationService.matchesPermanentPredicate(target, declaredRestriction,
                    filterContext(gameData, card.getId(), controllerId))) {
                return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, target),
                        " is not a legal target"));
            }
        } else if (!gameQueryService.isCreature(gameData, target)
                && !targetGroupAllowsPlaneswalkers(card, groupIndex)) {
            return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, target), " is not a creature"));
        }

        if (EffectResolution.needsTarget(card)) {
            return targetabilityService.reason(gameData, target, source);
        }
        return Optional.empty();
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
    private Optional<GameText> checkGraveyardCardTarget(GameData gameData, Card card,
                                                        GraveyardCardPredicateTargetFilter filter,
                                                        UUID targetId, UUID controllerId) {
        return checkGraveyardCardTarget(gameData, card, filter, targetId, controllerId, null);
    }

    private Optional<GameText> checkGraveyardCardTarget(GameData gameData, Card card,
                                                        GraveyardCardPredicateTargetFilter filter,
                                                        UUID targetId, UUID controllerId, Integer xValue) {
        return checkGraveyardCardTarget(gameData, card, filter, targetId, controllerId, xValue, null);
    }

    /** As above, for an ability the source gained through {@code gainLink} ({@code null}: its own or a spell). */
    private Optional<GameText> checkGraveyardCardTarget(GameData gameData, Card card,
                                                        GraveyardCardPredicateTargetFilter filter,
                                                        UUID targetId, UUID controllerId, Integer xValue, String gainLink) {
        Card graveyardCard = gameQueryService.findCardInGraveyardById(gameData, targetId);
        UUID graveyardOwnerId = graveyardCard == null
                ? null
                : gameQueryService.findGraveyardOwnerById(gameData, targetId);
        if (graveyardOwnerId == null) {
            return Optional.of(GameText.plain("Target card not found in any graveyard"));
        }
        Optional<GameText> refusal = checkGraveyardCardTargetable(gameData, targetId, controllerId);
        if (refusal.isPresent()) {
            return refusal;
        }
        switch (filter.scope()) {
            case CONTROLLERS_GRAVEYARD -> {
                if (!graveyardOwnerId.equals(controllerId)) {
                    return Optional.of(GameText.plain("Target must be in your graveyard"));
                }
            }
            case OPPONENT_GRAVEYARD -> {
                if (graveyardOwnerId.equals(controllerId)) {
                    return Optional.of(GameText.plain("Target must be in an opponent's graveyard"));
                }
            }
            case ALL_GRAVEYARDS -> { }
        }
        if (filter.minimumPoisonCounters() != null
                && !graveyardOwnerId.equals(controllerId)
                && gameData.playerPoisonCounters.getOrDefault(graveyardOwnerId, 0)
                < filter.minimumPoisonCounters()) {
            return Optional.of(GameText.plain("Target opponent must have at least "
                    + filter.minimumPoisonCounters() + " poison counters"));
        }
        if (filter.predicate() != null
                && !predicateEvaluationService.matchesCardPredicate(graveyardCard, filter.predicate(), card.getId(),
                gameData, graveyardOwnerId, null, null, xValue, null, null, gainLink)) {
            return Optional.of(GameText.plain("Target must be a "
                    + CardPredicateUtils.describeFilter(filter.predicate())));
        }
        return Optional.empty();
    }

    private Optional<GameText> checkExiledCardTarget(GameData gameData, Card sourceCard,
                                                     List<CardEffect> abilityEffects,
                                                     ExiledCardPredicateTargetFilter filter,
                                                     UUID targetId, UUID controllerId, int xValue, String gainLink) {
        ExiledCardEntry exiled = gameData.findExiledCard(targetId);
        if (exiled == null || exiled.faceDown()) {
            return Optional.of(GameText.plain("Target card not found face up in exile"));
        }
        UUID sourcePermanentId = findSourcePermanentIdByCardId(gameData, sourceCard.getId());
        Permanent sourcePermanent = sourcePermanentId == null
                ? null : gameQueryService.findPermanentById(gameData, sourcePermanentId);
        if (filter.predicate() != null
                && !predicateEvaluationService.matchesCardPredicate(
                exiled.card(), filter.predicate(), sourceCard.getId(), gameData,
                exiled.ownerId(), sourcePermanentId, null, xValue, null, null, gainLink)) {
            return Optional.of(GameText.plain(filter.errorMessage()));
        }

        List<CardEffect> exiledEffects = abilityEffects.stream()
                .filter(effect -> effect.targetSpec().admits(TargetPredicate.Kind.EXILED_CARD))
                .toList();
        if (exiledEffects.isEmpty()
                || targetValidationService.checkEffectTargets(exiledEffects,
                new TargetValidationContext(gameData, targetId, Zone.EXILE, sourceCard, xValue,
                        controllerId, sourcePermanent, sourcePermanentId, null).withGainLink(gainLink)).isPresent()) {
            return Optional.of(GameText.plain(filter.errorMessage()));
        }
        return Optional.empty();
    }

    private static Optional<GameText> refuseUnless(boolean legal, String reason) {
        return legal ? Optional.empty() : Optional.of(GameText.plain(reason));
    }

    /**
     * Enforces a spell's cross-target restriction on the whole chosen set beyond the per-position
     * filters.
     */
    public Optional<GameText> checkMultiTargetConstraint(GameData gameData, MultiTargetConstraint constraint, List<UUID> targetIds) {
        if (constraint == null) {
            return Optional.empty();
        }
        if (constraint == MultiTargetConstraint.DISTINCT_TARGETS) {
            if (new HashSet<>(targetIds).size() != targetIds.size()) {
                return Optional.of(GameText.plain("Each target must be different"));
            }
            return Optional.empty();
        }
        if (constraint == MultiTargetConstraint.SINGLE_GRAVEYARD) {
            Set<UUID> graveyardOwners = new HashSet<>();
            for (UUID targetId : targetIds) {
                if (gameQueryService.findCardInGraveyardById(gameData, targetId) != null) {
                    graveyardOwners.add(gameQueryService.findGraveyardOwnerById(gameData, targetId));
                }
            }
            if (graveyardOwners.size() > 1) {
                return Optional.of(GameText.plain("All targets must be in a single graveyard"));
            }
            return Optional.empty();
        }
        if (constraint == MultiTargetConstraint.DIFFERENT_NAMES) {
            List<List<String>> names = new ArrayList<>();
            for (UUID targetId : targetIds) {
                Card card = gameQueryService.findCardInGraveyardById(gameData, targetId);
                Permanent permanent = card != null ? null : gameQueryService.findPermanentById(gameData, targetId);
                if (card != null || permanent != null) {
                    names.add(card != null ? CardNames.of(card) : gameQueryService.namesOf(gameData, permanent));
                }
            }
            // A single target has no other to differ from; of several, each needs a name (CR 201.2b).
            if (names.size() > 1 && !CardNames.allDifferent(names)) {
                return Optional.of(GameText.plain("Chosen targets must have different names"));
            }
            return Optional.empty();
        }
        if (constraint == MultiTargetConstraint.CONTROLLED_BY_FIRST_TARGET) {
            return checkControlledByFirstTarget(gameData, targetIds);
        }
        if (constraint == MultiTargetConstraint.CONTROLLED_BY_PLAYER_DAMAGED_BY_FIRST_TARGET_THIS_COMBAT) {
            return checkControlledByPlayerDamagedByFirstTargetThisCombat(gameData, targetIds);
        }
        if (constraint == MultiTargetConstraint.ATTACHED_TO_FIRST_TARGET) {
            return checkAttachedToFirstTarget(gameData, targetIds);
        }
        if (constraint == MultiTargetConstraint.BLOCKED_BY_FIRST_TARGET) {
            return checkBlockedByFirstTarget(gameData, targetIds);
        }
        if (constraint == MultiTargetConstraint.MANA_VALUE_AT_MOST_FIRST_TARGET) {
            return checkAtMostFirstTarget(gameData, targetIds, gameQueryService::getPermanentManaValue,
                    "Target must have mana value less than or equal to the first target's");
        }
        if (constraint == MultiTargetConstraint.POWER_AT_MOST_FIRST_TARGET) {
            return checkAtMostFirstTarget(gameData, targetIds, gameQueryService::getEffectivePower,
                    "Target must have power less than or equal to the first target's");
        }
        if (constraint == MultiTargetConstraint.AT_MOST_TWO_CREATURES_AND_TWO_LANDS) {
            return refuseUnless(fitsAtMostTwoCreaturesAndTwoLands(gameData, targetIds),
                    "Must target at most two creatures and at most two lands");
        }
        if (constraint == MultiTargetConstraint.AT_MOST_TWO_CREATURES_AND_TWO_PLAYERS) {
            return refuseUnless(fitsAtMostTwoCreaturesAndTwoPlayers(gameData, targetIds),
                    "Must target at most two creatures and at most two players");
        }
        if (constraint == MultiTargetConstraint.AT_MOST_ONE_ARTIFACT_ONE_CREATURE_AND_ONE_LAND) {
            return refuseUnless(fitsAtMostOneArtifactOneCreatureAndOneLand(gameData, targetIds),
                    "Must target at most one artifact, at most one creature, and at most one land");
        }
        if (constraint == MultiTargetConstraint.AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_AND_ONE_PLANESWALKER) {
            return refuseUnless(fitsAtMostOneArtifactCreatureEnchantmentAndPlaneswalker(gameData, targetIds),
                    "Must target at most one artifact, at most one creature, at most one enchantment, "
                            + "and at most one planeswalker");
        }
        if (constraint == MultiTargetConstraint.AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_ONE_PLANESWALKER_AND_ONE_LAND) {
            return refuseUnless(fitsAtMostOneArtifactCreatureEnchantmentPlaneswalkerAndLand(gameData, targetIds),
                    "Must target at most one artifact, at most one creature, at most one enchantment, "
                            + "at most one planeswalker, and at most one land");
        }
        if (constraint == MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER
                || constraint == MultiTargetConstraint.DIFFERENT_CONTROLLERS
                || constraint == MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE
                || constraint == MultiTargetConstraint.ONE_PER_OPPONENT
                || constraint == MultiTargetConstraint.ONE_PER_OPPONENT_IF_ABLE
                || constraint == MultiTargetConstraint.ONE_PER_PLAYER) {
            return checkAtMostOnePerController(gameData, targetIds);
        }
        if (constraint == MultiTargetConstraint.AT_MOST_ONE_INSTANT_AND_ONE_SORCERY) {
            return refuseUnless(fitsAtMostOneInstantAndOneSorcery(gameData, targetIds),
                    "Must target at most one instant card and at most one sorcery card");
        }
        if (constraint == MultiTargetConstraint.AT_MOST_ONE_CREATURE_AND_ONE_LAND) {
            return refuseUnless(fitsAtMostOneCreatureAndOneLand(gameData, targetIds),
                    "Must target at most one creature and at most one land");
        }
        if (constraint == MultiTargetConstraint.DIFFERENT_MANA_VALUES) {
            return checkDifferentManaValues(gameData, targetIds);
        }
        if (constraint == MultiTargetConstraint.SAME_CREATURE_OR_LAND_TYPE_AS_FIRST_AURA_HOST) {
            return checkSameCreatureOrLandTypeAsFirstAuraHost(gameData, targetIds);
        }
        if (constraint == MultiTargetConstraint.SHARE_TOUGHNESS) {
            return checkEqualToughness(gameData, targetIds);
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
                            return Optional.of(GameText.plain("Chosen creatures must share a creature type"));
                        }
                    }
                    case SHARE_NO_CREATURE_TYPES -> {
                        if (gameQueryService.shareCreatureType(gameData, a, b)) {
                            return Optional.of(GameText.plain("Chosen creatures must share no creature types"));
                        }
                    }
                    case SHARE_TOUGHNESS -> {
                        if (!gameQueryService.haveEqualToughness(gameData, a, b)) {
                            return Optional.of(GameText.plain("Chosen creatures must have equal toughness"));
                        }
                    }
                    case SHARE_ARTIFACT_CREATURE_OR_LAND_TYPE -> {
                        if (!gameQueryService.sharesArtifactCreatureOrLandType(gameData, a, b)) {
                            return Optional.of(GameText.plain(
                                    "Chosen permanents must share an artifact, creature, or land type"));
                        }
                    }
                    case SHARE_ARTIFACT_OR_CREATURE_TYPE -> {
                        if (!gameQueryService.sharesArtifactOrCreatureType(gameData, a, b)) {
                            return Optional.of(GameText.plain(
                                    "Chosen permanents must share an artifact or creature type"));
                        }
                    }
                    case SHARE_PERMANENT_TYPE -> {
                        if (!gameQueryService.sharesPermanentType(gameData, a, b)) {
                            return Optional.of(GameText.plain("Chosen permanents must share a card type that is a permanent type"));
                        }
                    }
                    case SHARE_CARD_TYPE -> {
                        if (!gameQueryService.sharesCardType(gameData, a, b)) {
                            return Optional.of(GameText.plain("Chosen permanents must share a card type"));
                        }
                    }
                    case CONTROLLED_BY_FIRST_TARGET,
                         CONTROLLED_BY_PLAYER_DAMAGED_BY_FIRST_TARGET_THIS_COMBAT,
                         ATTACHED_TO_FIRST_TARGET, BLOCKED_BY_FIRST_TARGET,
                         MANA_VALUE_AT_MOST_FIRST_TARGET, POWER_AT_MOST_FIRST_TARGET,
                         AT_MOST_TWO_CREATURES_AND_TWO_LANDS,
                         AT_MOST_TWO_CREATURES_AND_TWO_PLAYERS,
                         AT_MOST_ONE_ARTIFACT_ONE_CREATURE_AND_ONE_LAND,
                         AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_AND_ONE_PLANESWALKER,
                         AT_MOST_ONE_ARTIFACT_ONE_CREATURE_ONE_ENCHANTMENT_ONE_PLANESWALKER_AND_ONE_LAND,
                         AT_MOST_ONE_PER_CONTROLLER, DIFFERENT_CONTROLLERS, ONE_PER_CONTROLLER_IF_ABLE, ONE_PER_OPPONENT, ONE_PER_OPPONENT_IF_ABLE,
                         ONE_PER_PLAYER, AT_MOST_ONE_INSTANT_AND_ONE_SORCERY, AT_MOST_ONE_CREATURE_AND_ONE_LAND,
                         DIFFERENT_MANA_VALUES, SAME_CREATURE_OR_LAND_TYPE_AS_FIRST_AURA_HOST, SINGLE_GRAVEYARD -> {
                        // Handled by early returns above.
                    }
                }
            }
        }
        return Optional.empty();
    }

    private Optional<GameText> checkAggregateManaValueTargetGroups(GameData gameData, Card card,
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
                return Optional.of(GameText.plain("The total mana value of the targets cannot exceed " + limit));
            }
        }
        return Optional.empty();
    }

    private int aggregateManaValueLimit(GameData gameData, AggregateManaValueTargetEffect effect,
                                        UUID controllerId, int xValue, Card sourceCard) {
        if (effect.dynamicMaxTotalManaValue() == null) {
            return effect.maxTotalManaValue();
        }
        return amountEvaluationService.evaluate(gameData, effect.dynamicMaxTotalManaValue(),
                AmountContext.forCasting(controllerId, xValue, sourceCard));
    }

    private Optional<GameText> checkEqualToughness(GameData gameData, List<UUID> targetIds) {
        List<Permanent> targets = targetIds.stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .toList();
        if (targets.stream().anyMatch(java.util.Objects::isNull)) {
            return Optional.of(GameText.plain("Chosen creatures must have equal toughness"));
        }
        if (targets.size() < 2) {
            return Optional.empty();
        }
        int toughness = gameQueryService.getEffectiveToughness(gameData, targets.getFirst());
        if (targets.stream().skip(1)
                .anyMatch(target -> gameQueryService.getEffectiveToughness(gameData, target) != toughness)) {
            return Optional.of(GameText.plain("Chosen creatures must have equal toughness"));
        }
        return Optional.empty();
    }

    /**
     * Whether the chosen graveyard cards fill at most one instant slot and one sorcery slot: a card that is both (a
     * split instant and sorcery card, CR 709.4) fills whichever slot is free, and one chosen twice fills both (Finale
     * of Promise's ruling).
     */
    private boolean fitsAtMostOneInstantAndOneSorcery(GameData gameData, List<UUID> targetIds) {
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

    private Optional<GameText> checkDifferentManaValues(GameData gameData, List<UUID> targetIds) {
        Set<Integer> manaValues = new HashSet<>();
        for (UUID targetId : targetIds) {
            Card card = gameQueryService.findCardInGraveyardById(gameData, targetId);
            if (card != null && !manaValues.add(gameData.manaValueOf(card))) {
                return Optional.of(GameText.plain("Chosen cards must have different mana values"));
            }
        }
        return Optional.empty();
    }

    private boolean fitsAtMostOneCreatureAndOneLand(GameData gameData, List<UUID> targetIds) {
        int pureCreatures = 0;
        int pureLands = 0;
        int duals = 0;
        for (UUID id : targetIds) {
            Card card = gameQueryService.findCardInGraveyardById(gameData, id);
            if (card == null) {
                continue;
            }
            boolean creature = gameQueryService.cardHasType(card, CardType.CREATURE, gameData);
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

    private Optional<GameText> checkSameCreatureOrLandTypeAsFirstAuraHost(GameData gameData, List<UUID> targetIds) {
        if (targetIds.size() < 2) {
            return Optional.of(GameText.plain("Two targets are required"));
        }
        Permanent aura = gameQueryService.findPermanentById(gameData, targetIds.getFirst());
        Permanent destination = gameQueryService.findPermanentById(gameData, targetIds.get(1));
        if (aura == null || destination == null || !aura.isAttached()) {
            return Optional.of(GameText.plain("The Aura must still be attached to a permanent"));
        }
        Permanent host = gameQueryService.findPermanentById(gameData, aura.getAttachedTo());
        if (host == null) {
            return Optional.of(GameText.plain("The Aura's attached permanent no longer exists"));
        }
        if (destination.getId().equals(host.getId())) {
            return Optional.of(GameText.plain("The destination must be another permanent"));
        }
        boolean sameCreatureType = gameQueryService.isCreature(gameData, host)
                && gameQueryService.isCreature(gameData, destination);
        boolean sameLandType = gameQueryService.isLand(gameData, host)
                && gameQueryService.isLand(gameData, destination);
        if (!sameCreatureType && !sameLandType) {
            return Optional.of(GameText.plain("The destination must be another permanent of the Aura's host type"));
        }
        return Optional.empty();
    }

    private Optional<GameText> checkAtMostOnePerController(GameData gameData, List<UUID> targetIds) {
        Set<UUID> controllers = new HashSet<>();
        for (UUID targetId : targetIds) {
            UUID controllerId = controllerOfTarget(gameData, targetId);
            if (controllerId != null && !controllers.add(controllerId)) {
                return Optional.of(GameText.plain("May target at most one permanent per controller"));
            }
        }
        return Optional.empty();
    }

    /**
     * "Up to two target creatures and up to two target lands" — each permanent consumes one target
     * slot; dual-typed permanents may be assigned to either quota.
     */
    private boolean fitsAtMostTwoCreaturesAndTwoLands(GameData gameData, List<UUID> targetIds) {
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

    private boolean fitsAtMostTwoCreaturesAndTwoPlayers(GameData gameData, List<UUID> targetIds) {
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

    private boolean fitsAtMostOneArtifactOneCreatureAndOneLand(GameData gameData, List<UUID> targetIds) {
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

    private boolean fitsAtMostOneArtifactCreatureEnchantmentAndPlaneswalker(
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

    private boolean fitsAtMostOneArtifactCreatureEnchantmentPlaneswalkerAndLand(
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
    private Optional<GameText> checkControlledByFirstTarget(GameData gameData, List<UUID> targetIds) {
        if (targetIds.size() < 2) {
            return Optional.empty();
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
                return Optional.of(GameText.plain(
                        "Target must be controlled by the player or planeswalker's controller you targeted"));
            }
        }
        return Optional.empty();
    }

    /** Refuses a permanent among {@code targetIds} whose {@code value} is greater than the first one's. */
    private Optional<GameText> checkAtMostFirstTarget(GameData gameData, List<UUID> targetIds,
                                                      ToIntBiFunction<GameData, Permanent> value, String refusal) {
        Permanent first = targetIds.size() < 2 ? null
                : gameQueryService.findPermanentById(gameData, targetIds.getFirst());
        if (first == null) {
            return refuseUnless(targetIds.size() < 2, refusal);
        }
        int limit = value.applyAsInt(gameData, first);
        return refuseUnless(targetIds.stream().skip(1).map(id -> gameQueryService.findPermanentById(gameData, id))
                .allMatch(target -> target != null && value.applyAsInt(gameData, target) <= limit), refusal);
    }

    private Optional<GameText> checkControlledByPlayerDamagedByFirstTargetThisCombat(
            GameData gameData, List<UUID> targetIds) {
        if (targetIds.size() < 2) {
            return Optional.empty();
        }
        Set<UUID> damagedPlayerIds = CombatHistory.playersDealtCombatDamageBy(
                gameData.turnHistory(), targetIds.getFirst());
        for (int i = 1; i < targetIds.size(); i++) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, targetIds.get(i));
            if (!damagedPlayerIds.contains(controllerId)) {
                return Optional.of(GameText.plain(
                        "Target must be controlled by a player dealt combat damage by the first target this combat"));
            }
        }
        return Optional.empty();
    }

    /** The player {@code targetId} is, who controls it, or in whose graveyard it is; {@code null} for none. */
    public UUID controllerOfTarget(GameData gameData, UUID targetId) {
        if (gameData.playerIds.contains(targetId)) {
            return targetId;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, targetId);
        return controllerId != null ? controllerId : gameQueryService.findGraveyardOwnerById(gameData, targetId);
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

    private Optional<GameText> checkAttachedToFirstTarget(GameData gameData, List<UUID> targetIds) {
        if (targetIds.size() < 2) {
            return Optional.empty();
        }
        Permanent firstTarget = gameQueryService.findPermanentById(gameData, targetIds.getFirst());
        for (int i = 1; i < targetIds.size(); i++) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetIds.get(i));
            if (firstTarget == null || target == null
                    || !firstTarget.getId().equals(target.getAttachedTo())) {
                return Optional.of(GameText.plain("Target must be attached to the first target"));
            }
        }
        return Optional.empty();
    }

    private Optional<GameText> checkBlockedByFirstTarget(GameData gameData, List<UUID> targetIds) {
        if (targetIds.size() < 2) {
            return Optional.empty();
        }
        Set<UUID> blockedIds = BlockHistory.attackersBlockedBy(gameData.turnHistory(), targetIds.getFirst());
        for (int i = 1; i < targetIds.size(); i++) {
            if (!blockedIds.contains(targetIds.get(i))) {
                return Optional.of(GameText.plain(
                        "Target must have been blocked by the first target this turn"));
            }
        }
        return Optional.empty();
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
            MultiTargetConstraint constraint = entry.targetConstraint();
            if (constraint == MultiTargetConstraint.DIFFERENT_CONTROLLERS) {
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
                            exiled.card(), exiledFilter.predicate(), entry.getSourceObjectCardId(), gameData,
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
                                    graveyardCard, graveyardFilter.predicate(), entry.getSourceObjectCardId(), gameData,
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
                    effectiveTargetFilter = stackTargetFilter(effectiveTargetFilter,
                            flatTargetEffects(gameData, entry, i));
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

            MultiTargetConstraint multiTargetConstraint = entry.targetConstraint();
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
                        UUID targetControllerId = controllerOfTarget(gameData, declaredTargetIds.get(i));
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
                        UUID targetControllerId = controllerOfTarget(gameData, declaredTargetIds.get(i));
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
                                    controllerOfTarget(gameData, declaredTargetIds.get(i)));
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
                Set<UUID> damagedPlayerIds = CombatHistory.playersDealtCombatDamageBy(
                        gameData.turnHistory(), declaredTargetIds.getFirst());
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

        boolean targetFizzled = entry.getTargetId() != null
                && !isPrimaryTargetLegalOnResolution(gameData, entry, entry.getTargetId());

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

    /** Whether {@code effects} of {@code entry}, a parked triggered ability, may target the graveyard card {@code cardId}. */
    public boolean isTargetCardLegal(GameData gameData, StackEntry entry, UUID cardId, List<CardEffect> effects) {
        return isTargetCardLegal(gameData, entry, cardId, -1, effects);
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
                                card, returnTargets.filter(), entry.getSourceObjectCardId(), gameData);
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
                        card, effect.filter(chosenCreatureType), entry.getSourceObjectCardId(), gameData, graveyardOwnerId));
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
                    targets.filter(), entry.getSourceObjectCardId(), gameData, ownerId, null, null, entry.getXValue(),
                    entry.getSourcePermanentSnapshot(), null, entry.getGainLink()));
        }

        return false;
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
                    entry.getSourceObjectCardId(), gameData, ownerId, null, null, entry.getXValue(),
                    entry.getSourcePermanentSnapshot(), null, entry.getGainLink())) {
                return false;
            }
        }
        return true;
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
                            entry.getTriggeringPermanentPowerAtTrigger(), defendingPlayerId(gameData, entry))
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
                    : stackTargetFilter((TargetFilter) null, entry.getEffectsToResolve());
            // The target was already selected legally. Generated triggers can refer to an
            // ability without carrying the spell-only filters used during target selection.
            if (!(effectiveTargetFilter instanceof StackEntryPredicateTargetFilter filter)) {
                return true;
            }
            if (filter.predicate() instanceof StackEntrySharesNameWithCardExiledWithSourcePredicate
                    && entry.getExiledCostCardSnapshot() != null) {
                // Paying the cost removed this card from exile; use the card actually paid.
                return CardNames.share(entry.getExiledCostCardSnapshot(),
                        CastingPermissionService.spellAsEffectsSeeIt(target).getCard());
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
        TargetSource source = targetabilityService.of(gameData, entry, targetFilter);
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) {
            if (!gameData.playerIds.contains(targetId)) {
                return false;
            }
            if (targetabilityService.playerReason(gameData, targetId, source).isPresent()) {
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

        if (violatesOpponentChosenTargetControl(gameData, entry, targetId)
                || targetabilityService.reason(gameData, target, source).isPresent()) {
            return false;
        }
        if (targetFilter != null && predicateEvaluationService.checkTargetFilter(targetFilter, target,
                filterContext(gameData, entry.getCard() != null ? entry.getCard().getId() : null,
                        entry.getControllerId(), defendingPlayerId(gameData, entry)).withXValue(entry.getXValue())
                        .withEventValue(eventValueOf(entry))
                        .withSourcePermanentSnapshot(entry.getSourcePermanentSnapshot())
                        .withActivatedAbilitySource(entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY)
                        .withMadness(entry.isMadness())
                        .withTriggeringPermanentId(entry.getTriggeringPermanentId())
                        .withTriggeringPermanentSnapshot(entry.getTriggeringPermanentSnapshot())
                        .withTriggeringPlayerId(entry.getTriggeringPlayerId())
                        .withGainLink(entry.getGainLink())).isPresent()) {
            return false;
        }
        if (entry.getTargetIds().isEmpty() && entry.getTargetCardIds().isEmpty()
                && targetValidationService.checkEffectTargets(entry.getEffectsToResolve(),
                new TargetValidationContext(gameData, targetId, entry.getTargetZone(),
                        TargetabilityService.castFace(entry), entry.getXValue(),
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

    private Optional<GameText> checkMultiTargetCount(List<UUID> targetIds, int min, int max) {
        return checkMultiTargetCount(targetIds, min, max, null, false);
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
    private Optional<GameText> checkMultiTargetCount(List<UUID> targetIds, int min, int max,
                                                     List<TargetGroup> spellTargets, boolean allowSharedTargets) {
        return checkMultiTargetCount(targetIds, min, max, spellTargets, allowSharedTargets, false);
    }

    private Optional<GameText> checkMultiTargetCount(List<UUID> targetIds, int min, int max,
                                                     List<TargetGroup> spellTargets, boolean allowSharedTargets,
                                                     boolean allowSharedTargetsWithinGroup) {
        return checkMultiTargetCount(targetIds, min, max, spellTargets, allowSharedTargets,
                allowSharedTargetsWithinGroup, null);
    }

    private Optional<GameText> checkMultiTargetCount(List<UUID> targetIds, int min, int max,
                                                     List<TargetGroup> spellTargets, boolean allowSharedTargets,
                                                     boolean allowSharedTargetsWithinGroup,
                                                     List<Integer> targetGroupSizes) {
        if (targetIds == null || targetIds.size() < min || targetIds.size() > max) {
            if (min == max) {
                return Optional.of(GameText.plain("Must choose " + min + " targets. Must target between "
                        + min + " and " + max + " targets"));
            }
            return Optional.of(GameText.plain("Must target between " + min + " and " + max + " targets"));
        }
        if (allowSharedTargets && spellTargets == null) {
            return Optional.empty();
        }
        if (allowSharedTargets && allowSharedTargetsWithinGroup) {
            return Optional.empty();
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
                    return Optional.of(GameText.plain("Target group sizes do not match the target list"));
                }
                List<UUID> groupTargets = targetIds.subList(consumed, consumed + groupSize);
                if (new HashSet<>(groupTargets).size() != groupTargets.size()) {
                    return Optional.of(GameText.plain("All targets must be different"));
                }
                if (group.getDistinctScope() >= 0) {
                    Set<UUID> scopeTargets = targetsByScope.computeIfAbsent(group.getDistinctScope(),
                            ignored -> new HashSet<>());
                    for (UUID groupTarget : groupTargets) {
                        if (!scopeTargets.add(groupTarget)) {
                            return Optional.of(GameText.plain("All targets must be different"));
                        }
                    }
                }
                consumed += groupSize;
            }
        } else {
            // Default: global uniqueness across all targets
            if (new HashSet<>(targetIds).size() != targetIds.size()) {
                return Optional.of(GameText.plain("All targets must be different"));
            }
        }
        return Optional.empty();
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

    private Optional<GameText> checkPlayerPredicate(GameData gameData, UUID controllerId, UUID targetPlayerId, PlayerPredicate predicate, String errorMessage) {
        return checkPlayerPredicate(gameData, controllerId, targetPlayerId, predicate, errorMessage, null);
    }

    private Optional<GameText> checkPlayerPredicate(GameData gameData, UUID controllerId, UUID targetPlayerId,
                                                    PlayerPredicate predicate, String errorMessage, UUID sourcePermanentId) {
        return checkPlayerPredicate(gameData, controllerId, targetPlayerId, predicate, errorMessage, sourcePermanentId,
                null);
    }

    /** As above, judged for an ability the source gained through {@code gainLink} (CR 607.5a). */
    private Optional<GameText> checkPlayerPredicate(GameData gameData, UUID controllerId, UUID targetPlayerId,
                                                    PlayerPredicate predicate, String errorMessage, UUID sourcePermanentId,
                                                    String gainLink) {
        if (!matchesPlayerPredicate(gameData, controllerId, targetPlayerId, predicate, sourcePermanentId, null,
                gainLink)) {
            return Optional.of(GameText.plain(errorMessage));
        }
        return Optional.empty();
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
                    .anyMatch(card -> CardNames.share(card, stackEntry.getCard()));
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
                    .anyMatch(type -> !covered.contains(type) && gameQueryService.cardHasType(
                            stackEntry.getCard(), type, gameData, stackEntry.getControllerId()));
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
            return gameQueryService.isSpellOfKind(gameData, stackEntry, typeInPredicate.spellTypes());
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
            return cardTypeInPredicate.cardTypes().stream().anyMatch(type -> gameQueryService.cardHasType(
                    stackEntry.getCard(), type, gameData, stackEntry.getControllerId()));
        }
        if (predicate instanceof StackEntrySubtypeInPredicate subtypeInPredicate) {
            // A subtype the spell gained on the stack (Wickerwing Effigy's "it becomes a black Bird") counts too.
            Card stackCard = stackEntry.getCard();
            return subtypeInPredicate.subtypes().stream()
                    .anyMatch(subtype -> stackEntry.getGrantedSubtypesOnEntry().contains(subtype)
                            || gameQueryService.cardHasSubtype(stackCard, subtype, gameData, stackEntry.getControllerId()));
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
            List<SpellEvent.Cast> castsThisTurn = gameData.getCastsThisTurn(casterId);
            return firstOfKind.kinds().stream().anyMatch(kind -> predicateEvaluationService.matchesCardPredicate(
                            stackEntry.getCard(), kind, sourceCardId, gameData, casterId)
                    && castsThisTurn.stream().filter(cast -> predicateEvaluationService.matchesCast(
                            cast, kind, sourceCardId, gameData)).count() == 1);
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
                        || !ability.getCard().hasName(notTargeted.creatureName())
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
    public Optional<GameText> checkSpellPlayerTarget(GameData gameData, UUID targetPlayerId, UUID controllerId,
                                                     Card sourceCard, PlayerPredicateTargetFilter filter) {
        if (targetPlayerId == null || !gameData.playerIds.contains(targetPlayerId)
                || !matchesPlayerPredicate(gameData, controllerId, targetPlayerId, filter.predicate())) {
            return Optional.of(GameText.plain(filter.errorMessage()));
        }
        return targetabilityService.playerReason(gameData, targetPlayerId,
                targetabilityService.spell(gameData, sourceCard, controllerId));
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
                    source = gameData.turnRecords.departedPermanentSnapshots.values().stream()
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
                            && gameData.getCastsThisTurn(targetPlayerId).stream()
                            .anyMatch(spell -> predicateEvaluationService.matchesCast(
                                    spell, cast.spellFilter(), null, gameData));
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
                .filter(card -> gameQueryService.cardHasType(card, com.github.laxika.magicalvibes.model.CardType.CREATURE, gameData))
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
