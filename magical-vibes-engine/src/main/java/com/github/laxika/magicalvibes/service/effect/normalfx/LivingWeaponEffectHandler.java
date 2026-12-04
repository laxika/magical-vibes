package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.LivingWeaponEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link LivingWeaponEffect} ("create a 0/0 black Phyrexian Germ creature token, then attach this Equipment to
 * it", CR 702.92a): creates the token, then inserts the attach verb's created-permanent form
 * ({@link AttachSourceEquipmentToTargetCreatureEffect#toCreatedPermanent} over the source) after itself, so the
 * Equipment is attached once the creation has finished, a creation stopped to order its replacements (CR 616.1)
 * included.
 */
@Component
@RequiredArgsConstructor
public class LivingWeaponEffectHandler implements NormalEffectHandlerBean {

    private final PermanentControlSupport permanentControlSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return LivingWeaponEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (LivingWeaponEffect) effect;
        List<UUID> createdIds = permanentControlSupport.applyCreateToken(
                gameData, entry.getControllerId(), e.token(), entry.getCard().getSetCode());
        entry.getCreatedPermanentIds().addAll(createdIds);
        if (!createdIds.isEmpty() || gameData.interaction.isAwaitingInput()) {
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1,
                    List.of(AttachSourceEquipmentToTargetCreatureEffect.toCreatedPermanent(Subjects.source())));
        }
    }
}
