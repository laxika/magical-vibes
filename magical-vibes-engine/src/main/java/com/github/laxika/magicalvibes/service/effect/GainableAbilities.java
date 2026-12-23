package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * What a resolving spell or ability can give a permanent. While an effect says the permanent can't have an ability, the
 * part of the resolving effect that would add it does not apply (CR 113.11): no continuous effect is created for it, so
 * the ability doesn't appear once the restriction ends. Every handler that creates a keyword grant asks this first and
 * creates none for what is left out; the rest of the effect applies.
 */
public final class GainableAbilities {

    private GainableAbilities() {
    }

    /** The {@code keywords} that {@code permanent}, on the battlefield, can gain now. */
    public static Set<Keyword> keywords(GameQueryService gameQueryService, GameData gameData, Permanent permanent,
                                        Collection<Keyword> keywords) {
        return keywords.stream()
                .filter(keyword -> !gameQueryService.cantHaveOrGainKeyword(gameData, permanent, keyword))
                .collect(Collectors.toUnmodifiableSet());
    }

    /** As {@link #keywords}, for a permanent the effect is putting onto the battlefield under {@code controllerId}. */
    public static Set<Keyword> keywordsAsEntering(GameQueryService gameQueryService, GameData gameData,
                                                  Permanent permanent, UUID controllerId, Collection<Keyword> keywords) {
        return keywords.stream()
                .filter(keyword -> !gameQueryService.cantHaveOrGainKeywordAsEntering(gameData, permanent, controllerId,
                        keyword))
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Whether {@code permanent} can gain the static ability {@code ability}: "hexproof from [quality]" is a hexproof
     * ability (CR 702.11d), which a permanent that can't have hexproof can't gain.
     */
    public static boolean canGain(GameQueryService gameQueryService, GameData gameData, Permanent permanent,
                                  CardEffect ability) {
        return !CharacteristicState.isHexproofVariant(ability)
                || !gameQueryService.cantHaveOrGainKeyword(gameData, permanent, Keyword.HEXPROOF);
    }
}
