package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ExileSelfIfUncastOrUnpaidEffect;
import com.github.laxika.magicalvibes.model.effect.ExileUncastEnteringCreaturesEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

public final class UncastEnteringCreatureExileSupport {

    private UncastEnteringCreatureExileSupport() {
    }

    public static boolean hasActiveStaticReplacement(GameData gameData, Card enteringCard,
                                                    GameQueryService query) {
        return query.staticAbilitiesInForce().all(gameData, ExileUncastEnteringCreaturesEffect.class).stream()
                .anyMatch(active -> !enteringCard.getId().equals(active.cardId())
                        && (!active.effect().nontokenOnly() || !enteringCard.isToken()));
    }

    public static boolean hasSelfEntryReplacement(Permanent enteringPermanent) {
        boolean marked = enteringPermanent.getCard().getStaticEffects().stream()
                .anyMatch(ExileSelfIfUncastOrUnpaidEffect.class::isInstance);
        return marked && (!enteringPermanent.isCast() || enteringPermanent.getManaSpentOnCast().total() == 0);
    }
}
