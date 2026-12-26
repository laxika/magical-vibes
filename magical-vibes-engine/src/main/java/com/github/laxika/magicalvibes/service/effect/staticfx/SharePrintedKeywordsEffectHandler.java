package com.github.laxika.magicalvibes.service.effect.staticfx;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SharePrintedKeywordsEffect;
import com.github.laxika.magicalvibes.service.effect.StaticBonusAccumulator;
import com.github.laxika.magicalvibes.service.effect.StaticEffectContext;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Gives a permanent a {@link SharePrintedKeywordsEffect} names the printed keywords of each other permanent it names.
 * {@link SharePrintedKeywordsSelfEffectHandler} does the same for the effect's source.
 */
@Component
@RequiredArgsConstructor
public class SharePrintedKeywordsEffectHandler implements StaticEffectHandlerBean {

    private final StaticEffectSupport support;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SharePrintedKeywordsEffect.class;
    }

    @Override
    public void apply(StaticEffectContext context, CardEffect effect, StaticBonusAccumulator accumulator) {
        var share = (SharePrintedKeywordsEffect) effect;
        if (!support.names(context, share.permanents(), share.filter())) {
            return;
        }
        for (UUID playerId : context.gameData().orderedPlayerIds) {
            List<Permanent> battlefield = context.gameData().playerBattlefields.get(playerId);
            if (battlefield == null) {
                continue;
            }
            for (Permanent other : battlefield) {
                if (!other.getId().equals(context.target().getId())
                        && support.namesOnBattlefieldOf(context, other, playerId, share.permanents())
                        && (share.filter() == null || support.matchesStaticFilter(context, other, share.filter()))) {
                    accumulator.addKeywords(PredicateEvaluationService.printedKeywords(other));
                }
            }
        }
    }
}
