package com.github.laxika.magicalvibes.service.effect.staticfx;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EnchantedPermanentBecomesCreatureEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.StaticBonusAccumulator;
import com.github.laxika.magicalvibes.service.effect.StaticEffectContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Contributes the colour, base P/T and creature-ness of an
 * {@link EnchantedPermanentBecomesCreatureEffect} aura to the enchanted permanent's static bonus.
 * The layer-4 type change (creature card type + subtypes) is applied by the layered pass; this
 * handler fills the layer-5 colour and layer-7 base P/T for the accumulator/view.
 */
@Component
@RequiredArgsConstructor
public class EnchantedPermanentBecomesCreatureEffectHandler implements StaticEffectHandlerBean {

    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EnchantedPermanentBecomesCreatureEffect.class;
    }

    @Override
    public void apply(StaticEffectContext context, CardEffect effect, StaticBonusAccumulator accumulator) {
        var becomes = (EnchantedPermanentBecomesCreatureEffect) effect;
        if (!context.source().isAttached()
                || !context.source().getAttachedTo().equals(context.target().getId())) {
            return;
        }
        int power = becomes.power();
        int toughness = becomes.toughness();
        if (becomes.powerToughnessEqualsManaValue()) {
            // Animate Artifact's "as long as enchanted artifact isn't a creature" is decided once, when the
            // layered pass applies the type change; its callers skip an artifact that already was a creature.
            power = gameQueryService.getPermanentManaValue(context.gameData(), context.target());
            toughness = power;
        }
        accumulator.setAnimatedCreature(true);
        accumulator.setBasePTOverride(power, toughness);
        accumulator.addGrantedCardType(CardType.CREATURE);
        for (CardSubtype subtype : becomes.subtypes()) {
            accumulator.addGrantedSubtype(subtype);
        }
        if (becomes.color() != null) {
            accumulator.addGrantedColor(becomes.color());
            accumulator.setColorOverriding(true);
        }
    }
}
