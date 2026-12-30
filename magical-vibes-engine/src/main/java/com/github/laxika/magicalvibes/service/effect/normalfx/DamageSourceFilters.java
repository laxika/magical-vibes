package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ScopedChoices;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithActivationManaPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithImprintedCardPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Fixes what a spell or ability says about sources of damage as it resolves: "of the chosen color", "of the chosen
 * type", "that shares a color with the exiled card" become the color or type, which later changes don't touch.
 */
@Component
@RequiredArgsConstructor
class DamageSourceFilters {

    private final GameQueryService gameQueryService;

    /** {@code filter} as {@code entry}'s resolution reads it, or {@code null} when it names a choice nobody made. */
    PermanentPredicate fixed(GameData gameData, StackEntry entry, PermanentPredicate filter) {
        return switch (filter) {
            case PermanentHasSourceChosenSubtypePredicate ignored -> {
                CardSubtype subtype = choices(gameData, entry).subtype();
                yield subtype == null ? null : new PermanentHasSubtypePredicate(subtype);
            }
            case PermanentHasSourceChosenColorPredicate ignored -> {
                CardColor color = choices(gameData, entry).color();
                yield color == null ? null : new PermanentColorInPredicate(Set.of(color));
            }
            case PermanentSharesColorWithImprintedCardPredicate ignored -> ofColors(imprintedColors(gameData, entry));
            case PermanentSharesColorWithActivationManaPredicate ignored -> ofColors(activationColors(entry));
            case PermanentAllOfPredicate all -> {
                List<PermanentPredicate> parts = new ArrayList<>();
                for (PermanentPredicate part : all.predicates()) {
                    PermanentPredicate fixed = fixed(gameData, entry, part);
                    if (fixed == null) {
                        yield null;
                    }
                    parts.add(fixed);
                }
                yield new PermanentAllOfPredicate(parts);
            }
            default -> filter;
        };
    }

    private static PermanentPredicate ofColors(Set<CardColor> colors) {
        return colors.isEmpty() ? null : new PermanentColorInPredicate(colors);
    }

    private ScopedChoices choices(GameData gameData, StackEntry entry) {
        Permanent source = entry.getSourcePermanentSnapshot() != null ? entry.getSourcePermanentSnapshot()
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        return source == null ? ScopedChoices.NONE : source.choicesFor(entry.getGainLink());
    }

    private Set<CardColor> imprintedColors(GameData gameData, StackEntry entry) {
        Card imprinted = gameData.getImprintedCard(entry.getCard());
        return imprinted == null || gameData.findExiledCard(imprinted.getId()) == null ? Set.of()
                : gameQueryService.getEffectiveCardColors(gameData, imprinted);
    }

    private static Set<CardColor> activationColors(StackEntry entry) {
        Set<CardColor> colors = EnumSet.noneOf(CardColor.class);
        for (ManaColor mana : entry.getActivationMana().countByColor().keySet()) {
            if (mana != ManaColor.COLORLESS) {
                colors.add(CardColor.valueOf(mana.name()));
            }
        }
        return colors;
    }
}
