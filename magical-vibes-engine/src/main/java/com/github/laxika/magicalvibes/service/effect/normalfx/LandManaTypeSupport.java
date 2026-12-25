package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ScopedChoices;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardChosenColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardHasteGrantingManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaOfChosenColorEqualToDevotionEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaOfColorsLandsCouldProduceEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaOfTypeLandsCouldProduceEffect;
import com.github.laxika.magicalvibes.model.effect.ManaColorLandScope;
import com.github.laxika.magicalvibes.model.effect.AwardManaOfColorsEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaToChosenPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EnchantedPermanentBecomesTypeEffect;
import com.github.laxika.magicalvibes.model.effect.ManaProducingEffect;
import com.github.laxika.magicalvibes.model.effect.ManaSpendRestriction;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersForManaEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.AnyColorManaChoiceSupport;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.effect.replacement.mana.LandManaReplacementService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.HashSet;

/**
 * Resolves the mana types a land could produce in the current game state. This includes all of the
 * land's mana abilities and the basic-land-type and mana-replacement effects that currently apply.
 */
@Component
@RequiredArgsConstructor
public class LandManaTypeSupport {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final LandManaReplacementService landManaReplacementService;
    @Autowired
    @Lazy
    private AmountEvaluationService amountEvaluationService;

    public Set<ManaColor> manaTypesCouldProduce(GameData gameData, Permanent land) {
        return manaTypesCouldProduce(gameData, land, new HashSet<>());
    }

    private Set<ManaColor> manaTypesCouldProduce(GameData gameData, Permanent land, Set<UUID> visited) {
        if (land == null || !gameQueryService.isLand(gameData, land)) {
            return Set.of();
        }
        if (!visited.add(land.getId())) return Set.of();

        GameQueryService.StaticBonus staticBonus = gameQueryService.computeStaticBonus(gameData, land);
        List<ActivatedAbility> abilities = new ArrayList<>();
        if (!staticBonus.losesAllAbilities() && !gameData.losesAllAbilitiesByEffect(land) && !land.isFaceDown()) {
            abilities.addAll(land.getCard().getActivatedAbilities(Zone.BATTLEFIELD));
        }
        abilities.addAll(staticBonus.grantedActivatedAbilities());
        Set<CardSubtype> basicLandTypes = gameQueryService.effectiveBasicLandTypes(gameData, land);
        List<ManaColor> overriddenColors = gameQueryService.getOverriddenLandManaColors(gameData, land);

        boolean hasManaAbility = abilities.stream()
                .anyMatch(ability -> ability.getEffects().stream().anyMatch(this::isManaEffect));
        if (!hasManaAbility && basicLandTypes.isEmpty() && overriddenColors.isEmpty()) {
            return Set.of();
        }

        Set<ManaColor> types = EnumSet.noneOf(ManaColor.class);
        int amount = 1;
        if (!overriddenColors.isEmpty()) {
            types.addAll(overriddenColors);
        } else {
            for (CardSubtype subtype : basicLandTypes) {
                types.add(EnchantedPermanentBecomesTypeEffect.manaColorForLandSubtype(subtype));
            }
            for (ActivatedAbility ability : abilities) {
                addManaTypesFromEffects(gameData, ability.getEffects(), land, land.choicesFor(ability.getGainLink()), types,
                        visited);
                amount = Math.max(amount, fixedManaAmount(ability.getEffects()));
            }
        }
        return withLandManaReplacements(gameData, land, types, amount);
    }

    /**
     * The types {@code types} can become under the land-mana replacements in any order its
     * controller may choose (CR 106.7).
     */
    private Set<ManaColor> withLandManaReplacements(GameData gameData, Permanent land, Set<ManaColor> types,
                                                    int amount) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, land.getId());
        if (types.isEmpty() || controllerId == null) {
            return types;
        }
        LandManaReplacementService.Preview preview = landManaReplacementService.preview(
                gameData, controllerId, land, types, amount);
        return preview == null ? types : EnumSet.copyOf(preview.colors());
    }

    /** The mana one activation of these effects adds, counting only fixed amounts. */
    private static int fixedManaAmount(List<CardEffect> effects) {
        int amount = 0;
        for (CardEffect effect : effects) {
            if (effect instanceof AwardManaEffect mana && mana.amount() instanceof Fixed fixed) {
                amount += fixed.value();
            }
        }
        return amount;
    }

    private boolean isManaEffect(CardEffect effect) {
        return effect instanceof ManaProducingEffect;
    }

    private void addManaTypesFromEffects(GameData gameData, List<CardEffect> effects, Permanent source,
                                         ScopedChoices choices, Set<ManaColor> types, Set<UUID> visited) {
        for (CardEffect effect : effects) {
            if (effect instanceof AwardManaEffect mana) {
                if (producesAnyMana(gameData, source, mana.amount())) {
                    addIfNonNull(types, mana.color());
                }
            } else if (effect instanceof AwardManaOfTypeLandsCouldProduceEffect mana && !mana.scope().paidInCost()) {
                UUID controllerId = gameQueryService.findPermanentController(gameData, source.getId());
                for (UUID playerId : gameData.orderedPlayerIds) {
                    boolean isController = playerId.equals(controllerId);
                    if (mana.scope() == ManaColorLandScope.CONTROLLER ? !isController : isController) continue;
                    for (Permanent land : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
                        if (gameQueryService.isLand(gameData, land)
                                && predicateEvaluationService.matchesPermanentPredicate(
                                gameData, land, mana.landPredicate())) {
                            types.addAll(manaTypesCouldProduce(gameData, land, new HashSet<>(visited)));
                        }
                    }
                }
            } else if (effect instanceof AwardManaOfColorsLandsCouldProduceEffect mana) {
                UUID controllerId = gameQueryService.findPermanentController(gameData, source.getId());
                for (UUID playerId : gameData.orderedPlayerIds) {
                    boolean isController = playerId.equals(controllerId);
                    if (mana.scope() == ManaColorLandScope.CONTROLLER ? !isController : isController) continue;
                    for (Permanent land : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
                        if (gameQueryService.isLand(gameData, land)
                                && predicateEvaluationService.matchesPermanentPredicate(
                                gameData, land, mana.landPredicate())) {
                            manaTypesCouldProduce(gameData, land, new HashSet<>(visited)).stream()
                                    .filter(color -> color != ManaColor.COLORLESS)
                                    .forEach(types::add);
                        }
                    }
                }
            } else if (effect instanceof AwardAnyColorManaEffect mana) {
                if (!producesAnyMana(gameData, source, mana.amount())) {
                    // Three Tree City with no creature of the chosen type would add no mana: no type (CR 106.7).
                    continue;
                }
                if (mana.restriction() == ManaSpendRestriction.COMMANDER_COLOR_IDENTITY) {
                    types.addAll(ManaProductionSupport.commanderColorIdentity(gameData,
                            gameQueryService.findPermanentController(gameData, source.getId())));
                } else if (mana.restriction() == ManaSpendRestriction.CHOSEN_COLORS) {
                    choices.colors().stream()
                            .map(color -> ManaColor.valueOf(color.name()))
                            .forEach(types::add);
                } else if (mana.restriction().readsObjectColors()) {
                    // "Add one mana of this card's color": only the colours the objects have now (CR 106.5, 106.7).
                    types.addAll(AnyColorManaChoiceSupport.objectColors(gameQueryService, gameData,
                            gameQueryService.findPermanentController(gameData, source.getId()), mana, source));
                } else {
                    types.addAll(ManaColor.COLORS);
                }
            } else if (effect instanceof AwardManaOfColorsEffect mana) {
                types.addAll(mana.colors());
            } else if (effect instanceof AwardChosenColorManaEffect) {
                if (choices.color() != null) {
                    types.add(ManaColor.valueOf(choices.color().name()));
                }
            } else if (effect instanceof AwardHasteGrantingManaEffect mana) {
                addIfNonNull(types, mana.color());
            } else if (effect instanceof AwardManaToChosenPlayerEffect mana) {
                if (mana.anyColor()) {
                    types.addAll(ManaColor.COLORS);
                } else {
                    addIfNonNull(types, mana.color());
                }
            } else if (effect instanceof AwardRestrictedManaEffect mana) {
                addIfNonNull(types, mana.color());
            } else if (effect instanceof AwardManaOfChosenColorEqualToDevotionEffect) {
                UUID controllerId = gameQueryService.findPermanentController(gameData, source.getId());
                for (ManaColor color : ManaColor.COLORS) {
                    if (gameQueryService.getDevotion(gameData, controllerId, Set.of(color)) > 0) {
                        types.add(color);
                    }
                }
            } else if (effect instanceof RemoveCountersForManaEffect mana) {
                types.addAll(mana.colors());
            } else if (effect instanceof ManaProducingEffect mana) {
                if (mana.estimatedCountsAllColors()) {
                    types.addAll(ManaColor.COLORS);
                }
                addIfNonNull(types, mana.estimatedManaColor());
            }
        }
    }

    /**
     * Whether one resolution of {@code mana} would add any mana right now. A dynamic amount that
     * evaluates to zero (Gaea's Cradle with no creatures) contributes no type (CR 106.7).
     */
    /**
     * Whether an ability adding {@code amount} mana would add any now (CR 106.7). A fixed amount always does, and so
     * does an X its cost chooses, since whether the cost could be paid is ignored.
     */
    /**
     * Whether an ability of {@code source} adding {@code amount} mana would add any if it resolved now; one that would add
     * none gives the source no type of mana it could produce (CR 106.7). A fixed amount or an announced X counts.
     */
    public boolean producesAnyMana(GameData gameData, Permanent source, DynamicAmount amount) {
        if (amount == null || amount instanceof Fixed || amount instanceof XValue) {
            return true;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, source.getId());
        AmountContext context = new AmountContext(controllerId, source, null, 0, 0);
        return amountEvaluationService.evaluate(gameData, amount, context) > 0;
    }

    private static void addIfNonNull(Set<ManaColor> types, ManaColor color) {
        if (color != null) {
            types.add(color);
        }
    }
}
