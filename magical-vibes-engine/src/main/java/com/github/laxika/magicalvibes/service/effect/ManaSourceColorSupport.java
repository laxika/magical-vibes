package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ScopedChoices;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardChosenColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaOfColorsEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaToChosenPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaOfColorsEffect;
import com.github.laxika.magicalvibes.model.effect.AwardTwoDifferentColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ManaProducingEffect;
import com.github.laxika.magicalvibes.model.effect.ManaSpendRestriction;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersForManaEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LandManaTypeSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Determines the colored mana a source could produce in the current game state. */
@Component
@RequiredArgsConstructor
public class ManaSourceColorSupport {

    private final GameQueryService gameQueryService;
    private final LandManaTypeSupport landManaTypeSupport;

    public boolean canProduceMultipleColors(GameData gameData, Permanent source) {
        return coloredManaTypesCouldProduce(gameData, source).size() >= 2;
    }

    public Set<ManaColor> coloredManaTypesCouldProduce(GameData gameData, Permanent source) {
        if (source == null) {
            return Set.of();
        }
        if (gameQueryService.isLand(gameData, source)) {
            return landManaTypeSupport.manaTypesCouldProduce(gameData, source).stream()
                    .filter(ManaColor.COLORS::contains)
                    .collect(java.util.stream.Collectors.toUnmodifiableSet());
        }

        GameQueryService.StaticBonus staticBonus = gameQueryService.computeStaticBonus(gameData, source);
        if (staticBonus.losesAllAbilities() || gameData.losesAllAbilitiesByEffect(source) || source.isFaceDown()) {
            return Set.of();
        }

        List<ActivatedAbility> abilities = new ArrayList<>(source.getCard().getActivatedAbilities(Zone.BATTLEFIELD));
        abilities.addAll(staticBonus.grantedActivatedAbilities());

        Set<ManaColor> colors = EnumSet.noneOf(ManaColor.class);
        for (ActivatedAbility ability : abilities) {
            addColors(gameData, ability.getEffects(), source, source.choicesFor(ability.getGainLink()), colors);
        }
        colors.retainAll(ManaColor.COLORS);
        return Set.copyOf(colors);
    }

    private void addColors(GameData gameData, List<CardEffect> effects, Permanent source, ScopedChoices choices,
                           Set<ManaColor> colors) {
        for (CardEffect effect : effects) {
            if (effect instanceof AwardManaEffect mana) {
                add(colors, mana.color());
            } else if (effect instanceof AwardAnyColorManaEffect anyColor) {
                if (!landManaTypeSupport.producesAnyMana(gameData, source, anyColor.amount())) {
                    // An ability that would add no mana now gives no type of mana it could produce (CR 106.7).
                    continue;
                }
                if (anyColor.restriction() == ManaSpendRestriction.CHOSEN_COLORS) {
                    choices.colors().stream()
                            .map(color -> ManaColor.valueOf(color.name()))
                            .forEach(colors::add);
                } else if (anyColor.restriction().readsObjectColors()) {
                    colors.addAll(AnyColorManaChoiceSupport.objectColors(gameQueryService, gameData,
                            gameQueryService.findPermanentController(gameData, source.getId()), anyColor, source));
                } else {
                    colors.addAll(ManaColor.COLORS);
                }
            } else if (effect instanceof AwardTwoDifferentColorManaEffect) {
                colors.addAll(ManaColor.COLORS);
            } else if (effect instanceof AwardManaOfColorsEffect mana) {
                colors.addAll(mana.colors());
            } else if (effect instanceof AwardRestrictedManaOfColorsEffect mana) {
                colors.addAll(mana.colors());
            } else if (effect instanceof AwardChosenColorManaEffect) {
                if (choices.color() != null) {
                    add(colors, ManaColor.valueOf(choices.color().name()));
                }
            } else if (effect instanceof AwardManaToChosenPlayerEffect mana) {
                if (mana.anyColor()) {
                    colors.addAll(ManaColor.COLORS);
                } else {
                    add(colors, mana.color());
                }
            } else if (effect instanceof AwardRestrictedManaEffect mana) {
                add(colors, mana.color());
            } else if (effect instanceof RemoveCountersForManaEffect mana) {
                colors.addAll(mana.colors());
            } else if (effect instanceof ManaProducingEffect mana) {
                if (mana.estimatedCountsAllColors()) {
                    colors.addAll(ManaColor.COLORS);
                }
                add(colors, mana.estimatedManaColor());
                colors.addAll(mana.estimatedMutuallyExclusiveManaColors());
            }
        }
    }

    private static void add(Set<ManaColor> colors, ManaColor color) {
        if (color != null) {
            colors.add(color);
        }
    }
}
