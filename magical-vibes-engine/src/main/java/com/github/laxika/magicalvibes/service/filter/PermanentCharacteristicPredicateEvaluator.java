package com.github.laxika.magicalvibes.service.filter;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaValueParity;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ScopedChoices;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AssignCombatDamageAsThoughUnblockedEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CraftMaterialCost;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.KeywordGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.ProtectionGrantingEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentCharacteristicPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCouldProduceManaPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasActivatedAbilityWithEffectsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAdventurePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasChosenParityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasChosenSpellColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCumulativeUpkeepPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCyclingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasExactlyTwoColorsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasExhaustAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasManaAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasMorphAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasNoAbilitiesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasNoNamePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasNoNonKeywordAbilitiesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasNonManaActivatedAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasProtectionFromColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenNamePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenParityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasStaticEffectPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTapActivatedAbilityPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBattlePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsColorlessPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCommanderPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsDoubleFacedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHistoricPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsKindredPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsMonocoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNameInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNamedPredicate;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LandManaTypeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/** Judges each {@link PermanentCharacteristicPredicate}, about its types, colors, name, keywords or abilities. */
@RequiredArgsConstructor
final class PermanentCharacteristicPredicateEvaluator {

    private static final Set<CardSubtype> BASIC_LAND_SUBTYPES = EnumSet.of(
            CardSubtype.PLAINS, CardSubtype.ISLAND, CardSubtype.SWAMP,
            CardSubtype.MOUNTAIN, CardSubtype.FOREST);

    private final PredicateEvaluationService predicates;
    private final GameQueryService gameQueryService;
    private final LandManaTypeSupport landManaTypeSupport;

    boolean matches(Permanent permanent, PermanentCharacteristicPredicate predicate, FilterContext filterContext) {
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
                    yield predicates.matchesPermanentPredicate(layered, permanent, hasSubtypePredicate, filterContext);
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
                    yield predicates.matchesPermanentPredicate(
                            layered, permanent, hasAnySubtypePredicate, filterContext);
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
                    !permanent.isFaceDown() && PredicateEvaluationService.hasCyclingAbility(permanent.getCard())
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
                    sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                CardSubtype chosenSubtype = sourcePermanent == null ? null
                        : PredicateEvaluationService.sourceChoices(sourcePermanent, filterContext).subtype();
                yield chosenSubtype != null
                        && predicates.matchesPermanentPredicate(
                        permanent, new PermanentHasSubtypePredicate(chosenSubtype), filterContext);
            }
            case PermanentHasSourceChosenNamePredicate chosenNames -> {
                Permanent sourcePermanent = filterContext == null ? null : filterContext.sourcePermanentSnapshot();
                if (sourcePermanent == null && gameData != null && filterContext != null
                        && filterContext.sourcePermanentId() != null) {
                    sourcePermanent = gameQueryService.findPermanentById(gameData, filterContext.sourcePermanentId());
                }
                if (sourcePermanent == null && gameData != null && sourceCardId != null) {
                    sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                ScopedChoices choices = sourcePermanent == null ? ScopedChoices.NONE
                        : PredicateEvaluationService.sourceChoices(sourcePermanent, filterContext);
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
                    sourcePermanent = predicates.findPermanentByOriginalCardId(gameData, sourceCardId);
                }
                if (sourcePermanent == null) {
                    yield false;
                }
                CardColor chosenColor =
                        PredicateEvaluationService.sourceChoices(sourcePermanent, filterContext).color();
                yield chosenColor != null
                        && predicates.matchesPermanentPredicate(permanent,
                                new PermanentColorInPredicate(Set.of(chosenColor)), filterContext);
            }
            case PermanentHasTypeChosenThisResolutionPredicate ignored -> {
                StackEntry resolving = PredicateEvaluationService.resolving(gameData);
                yield resolving != null && PredicateEvaluationService.typesChosenThisResolution(resolving).stream()
                        .anyMatch(chosen -> predicates.matchesPermanentPredicate(
                                permanent, new PermanentHasSubtypePredicate(chosen), filterContext));
            }
            case PermanentHasSourceChosenParityPredicate parity ->
                    hasSourceChosenParity(permanent, parity, filterContext);
            case PermanentHasChosenParityPredicate chosenParity -> {
                StackEntry resolving = PredicateEvaluationService.resolving(gameData);
                ManaValueParity parity = resolving == null ? null : resolving.getChosenParity();
                yield parity != null && parity.matches(switch (chosenParity.of()) {
                    case MANA_VALUE -> gameQueryService.getPermanentManaValue(gameData, permanent);
                    case POWER -> gameQueryService.getEffectivePower(gameData, permanent);
                });
            }
            case PermanentHasChosenSpellColorPredicate chosen when chosen.byItsController() -> {
                StackEntry resolving = PredicateEvaluationService.resolving(gameData);
                CardColor color = resolving == null ? null : resolving.getChosenColors()
                        .get(gameQueryService.findPermanentController(gameData, permanent.getId()));
                yield color != null && predicates.matchesPermanentPredicate(permanent,
                        new PermanentColorInPredicate(Set.of(color)), filterContext);
            }
            case PermanentHasChosenSpellColorPredicate ignored ->
                    gameData != null
                            && gameData.chosenSpellColor != null
                            && predicates.matchesPermanentPredicate(permanent,
                                    new PermanentColorInPredicate(Set.of(gameData.chosenSpellColor)), filterContext);
            case PermanentNamedPredicate namedPredicate ->
                    CardNames.share(predicates.names(permanent, filterContext), List.of(namedPredicate.cardName()));
            case PermanentHasNoNamePredicate ignored -> {
                yield predicates.names(permanent, filterContext).isEmpty();
            }
            case PermanentNameInPredicate nameInPredicate -> {
                yield CardNames.share(predicates.names(permanent, filterContext), nameInPredicate.cardNames());
            }
            case PermanentHasCumulativeUpkeepPredicate ignored -> gameQueryService.hasCumulativeUpkeep(gameData, permanent);
        };
    }

    static boolean hasPrintedKeyword(Permanent permanent, Keyword keyword) {
        return PredicateEvaluationService.printedKeywords(permanent).contains(keyword);
    }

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

    /**
     * Protection from a color without consulting {@code GameQueryService.computeStaticBonus}:
     * the in-flight layer-6 state when a CR 613 pass is running (it already carries the
     * permanent's own printed protection plus any grants applied so far), the printed static
     * ability otherwise.
     */
    boolean hasRecursionSafeProtectionFrom(Permanent permanent, CardColor color) {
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

    /**
     * Whether {@code permanent} has {@code chosenName}: one of its {@link PredicateEvaluationService#names}
     * (CR 709.4a).
     */
    boolean permanentHasChosenName(Permanent permanent, String chosenName, FilterContext context) {
        if (chosenName == null) {
            return false;
        }
        return CardNames.share(predicates.names(permanent, context), List.of(chosenName));
    }

    /**
     * {@link PermanentHasSourceChosenParityPredicate}: whether the permanent's mana value (0 face down, CR 708.2a) has, or
     * lacks, the odd or even its source chose as it entered; neither while the source is gone or chose nothing.
     */
    boolean hasSourceChosenParity(Permanent permanent, PermanentHasSourceChosenParityPredicate parity,
                                  FilterContext context) {
        Permanent source = sourcePermanent(context);
        ManaValueParity chosen = source == null ? null
                : PredicateEvaluationService.sourceChoices(source, context).manaValueParity();
        return chosen != null
                && chosen.matches(gameQueryService.getPermanentManaValue(context.gameData(), permanent)) == parity.chosenQuality();
    }

    /** The source permanent a context names: its snapshot, else the permanent by id, else by its card. */
    Permanent sourcePermanent(FilterContext context) {
        if (context == null) return null;
        if (context.sourcePermanentSnapshot() != null) return context.sourcePermanentSnapshot();
        if (context.gameData() == null) return null;
        if (context.sourcePermanentId() != null) {
            return gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
        }
        return context.sourceCardId() == null ? null
                : predicates.findPermanentByOriginalCardId(context.gameData(), context.sourceCardId());
    }

    private boolean hasNonManaActivatedAbility(GameData gameData, Permanent permanent, boolean levelUpOnly) {
        return effectiveActivatedAbilities(gameData, permanent).stream()
                .anyMatch(ability -> !AbilityActivationService.isManaAbility(ability)
                        && (!levelUpOnly || ability.isLevelUpAbility()));
    }

    boolean hasExhaustActivatedAbility(GameData gameData, Permanent permanent) {
        return effectiveActivatedAbilities(gameData, permanent).stream()
                .anyMatch(ActivatedAbility::isExhaustAbility);
    }

    private boolean hasTapActivatedAbility(GameData gameData, Permanent permanent) {
        return effectiveActivatedAbilities(gameData, permanent).stream()
                .anyMatch(ActivatedAbility::isRequiresTap);
    }

    boolean hasManaAbility(GameData gameData, Permanent permanent) {
        return ((gameData == null || !gameQueryService.hasLostAllAbilities(gameData, permanent))
                && PredicateEvaluationService.hasTriggeredManaAbility(permanent.getCard()))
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

    boolean hasAnyEffectiveAbilityFromLayeredState(Permanent permanent,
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

    boolean hasAnyEffectiveNonKeywordAbilityFromLayeredState(Permanent permanent,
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

    static boolean hasPrintedManaAbility(Card card) {
        return PredicateEvaluationService.hasTriggeredManaAbility(card)
                || ManaAbilities.withIntrinsic(card).stream()
                .anyMatch(AbilityActivationService::isManaAbility);
    }

    static boolean hasBasicLandIntrinsicManaAbility(CharacteristicState state) {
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
}
