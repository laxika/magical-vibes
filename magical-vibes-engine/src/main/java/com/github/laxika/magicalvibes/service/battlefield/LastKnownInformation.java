package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Records what a permanent is like right now on it or on a copy of it, for effects that look at it after it left. */
public final class LastKnownInformation {

    private LastKnownInformation() {
    }

    /**
     * Records on {@code lastKnown}, {@code permanent} itself or a copy of it, the power and toughness {@code permanent}
     * has right now and what it adds to its power when it stations a permanent, for a later look at it as it last
     * existed (CR 608.2h). A permanent that isn't a creature has no power or toughness, whatever is printed on it
     * (CR 208.3), so it records 0.
     */
    public static void recordPowerAndToughness(GameQueryService gameQueryService, GameData gameData,
                                               Permanent lastKnown, Permanent permanent) {
        boolean creature = gameQueryService.isCreature(gameData, permanent);
        lastKnown.setLastKnownPower(creature ? gameQueryService.getEffectivePower(gameData, permanent) : 0);
        lastKnown.setLastKnownToughness(creature ? gameQueryService.getEffectiveToughness(gameData, permanent) : 0);
        lastKnown.setLastKnownStationPowerBonus(creature
                ? gameQueryService.stationPowerBonus(gameData, permanent) : 0);
    }

    /**
     * Records on {@code lastKnown}, {@code permanent} itself or a copy of it, which of the keywords that shape damage
     * {@code permanent} has right now, none included (CR 608.2h).
     */
    public static void recordDamageKeywords(GameQueryService gameQueryService, GameData gameData,
                                            Permanent lastKnown, Permanent permanent) {
        Set<Keyword> keywords = EnumSet.noneOf(Keyword.class);
        for (Keyword keyword : GameQueryService.LAST_KNOWN_DAMAGE_KEYWORDS) {
            if (gameQueryService.hasKeyword(gameData, permanent, keyword)) {
                keywords.add(keyword);
            }
        }
        lastKnown.setLastKnownKeywords(Set.copyOf(keywords));
    }

    /**
     * Records on {@code lastKnown}, {@code permanent} itself or a copy of it, its {@link #combatOpponents}.
     */
    public static void recordCombatOpponents(GameData gameData, Permanent lastKnown, Permanent permanent) {
        lastKnown.setLastKnownCombatOpponentIds(combatOpponents(gameData, permanent));
    }

    /**
     * The creatures blocking or blocked by {@code permanent} right now (CR 608.2h): none unless it is attacking or
     * blocking.
     */
    public static Set<UUID> combatOpponents(GameData gameData, Permanent permanent) {
        Set<UUID> opponentIds = new HashSet<>();
        if (permanent.isBlocking()) {
            opponentIds.addAll(permanent.getBlockingTargetIds());
        }
        if (permanent.isAttacking()) {
            gameData.forEachPermanent((controllerId, blocker) -> {
                if (blocker.isBlocking() && blocker.getBlockingTargetIds().contains(permanent.getId())) {
                    opponentIds.add(blocker.getId());
                }
            });
        }
        return Set.copyOf(opponentIds);
    }
}
