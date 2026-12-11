package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.LivingWeaponEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link LivingWeaponEffect} ("create a 0/0 black Phyrexian Germ creature token, then attach this Equipment to
 * it", CR 702.92a) as two steps inserted after itself: the token's {@code CreateTokenEffect}, so the creation is offered
 * the creating player's first-token-creation replacement (Esix) and may stop to order its replacements (CR 616.1) like
 * any other, then the attach verb's created-permanent form
 * ({@link AttachSourceEquipmentToTargetCreatureEffect#toCreatedPermanent} over the source), which attaches the
 * Equipment to the token the creation made, never to one a replacement added.
 */
@Component
public class LivingWeaponEffectHandler implements NormalEffectHandlerBean {

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return LivingWeaponEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (LivingWeaponEffect) effect;
        entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.of(e.token(),
                AttachSourceEquipmentToTargetCreatureEffect.toCreatedPermanent(Subjects.source())));
    }
}
