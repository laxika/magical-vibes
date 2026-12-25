package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.normalfx.WerewhatSupport;
import com.github.laxika.magicalvibes.service.interaction.WerewhatOnEnterChoiceInteractionHandler;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The chosen face of a double-faced card becomes the back face of the entering permanent, which goes on entering. */
@Component
@RequiredArgsConstructor
public class EnteringBackFaceContinuation implements ListChoiceContinuation<ChoiceContext.EnteringBackFaceChoice> {

    private final WerewhatSupport support;
    private final WerewhatOnEnterChoiceInteractionHandler onEnterHandler;

    @Override
    public Set<Class<? extends ChoiceContext.EnteringBackFaceChoice>> contextTypes() {
        return Set.of(ChoiceContext.EnteringBackFaceChoice.class);
    }

    /** The options are the card's front face, then its back face. */
    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.EnteringBackFaceChoice context,
                          ListAnswer answer) {
        WerewhatSupport.ChoiceResult result = support.applyChoice(gameData, context.origin(),
                context.selectedCardId(), answer.index() == 1);
        if (result.fromHand()) {
            onEnterHandler.drawForHandExile(gameData, context.origin());
        }
        onEnterHandler.finishEntering(gameData, context.origin());
        return Epilogue.NONE;
    }
}
