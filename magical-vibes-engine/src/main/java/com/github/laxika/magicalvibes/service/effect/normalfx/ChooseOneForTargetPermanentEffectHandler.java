package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneForTargetPermanentEffect;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves a modal spell or ability whose modes all act on its one declared target: prompts the controller for the
 * mode through the same {@code ChooseModeChoice} flow {@link ChooseOneEffectHandler} uses, then the chosen mode's
 * effects are spliced into the paused resolution and read the target already on the stack entry. With no target on
 * the entry ("up to one" with none chosen) the mode is asked only when some mode also acts on something else
 * (Ballroom Brawlers' own keyword); otherwise there is nothing for the chosen mode to act on.
 */
@Component
@RequiredArgsConstructor
public class ChooseOneForTargetPermanentEffectHandler implements NormalEffectHandlerBean {

    private final PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseOneForTargetPermanentEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var modal = (ChooseOneForTargetPermanentEffect) effect;
        if (entry.getTargetId() == null && entry.getTargetIds().isEmpty() && !modal.actsBeyondTheTarget()) {
            return;
        }
        playerInputService.beginChooseModeChoice(gameData, entry.getControllerId(), entry.getCard(),
                new ChooseOneEffect(modal.options()));
    }
}
