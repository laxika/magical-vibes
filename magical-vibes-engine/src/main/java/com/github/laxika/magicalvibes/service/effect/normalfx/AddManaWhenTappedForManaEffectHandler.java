package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityManaSupport;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AddManaWhenTappedForManaEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Resolves "add an additional {C}" from the stack entry of the tap-for-mana triggered mana ability (CR 605.4a): the
 * ability's controller adds one mana of the color, or for "its controller adds" the tapped permanent's controller.
 */
@Component
@RequiredArgsConstructor
public class AddManaWhenTappedForManaEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final ManaAbilityManaSupport manaAbilityManaSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AddManaWhenTappedForManaEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var mana = (AddManaWhenTappedForManaEffect) effect;
        UUID recipientId = switch (mana.recipient()) {
            case CONTROLLER -> entry.getControllerId();
            case TAPPED_PERMANENT_CONTROLLER ->
                    TappedLandManaSupport.tappedPermanentController(gameData, gameQueryService, entry);
            case TAPPING_PLAYER -> TappedLandManaSupport.manaRecipient(entry);
        };
        TappedLandManaSupport.addAdditionalMana(gameData, gameLogService, entry, recipientId, mana.color(), 1,
                manaAbilityManaSupport.provenanceOf(gameData,
                        TappedLandManaSupport.sourcePermanent(gameData, gameQueryService, entry)));
    }
}
