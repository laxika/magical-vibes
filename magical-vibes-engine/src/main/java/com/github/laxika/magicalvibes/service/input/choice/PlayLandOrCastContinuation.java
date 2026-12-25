package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The next exiled card is played as a land or cast, and the cards played without paying their mana costs go on. */
@Component
@RequiredArgsConstructor
public class PlayLandOrCastContinuation implements ListChoiceContinuation<ChoiceContext.PlayLandOrCastChoice> {

    private final ExileFreeCastQueueSupport freeCastQueue;

    @Override
    public Set<Class<? extends ChoiceContext.PlayLandOrCastChoice>> contextTypes() {
        return Set.of(ChoiceContext.PlayLandOrCastChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.PlayLandOrCastChoice context,
                          ListAnswer answer) {
        freeCastQueue.playLandOrCast(gameData, player.getId(), context.cardId(),
                context.landFaces().get(answer.key()));
        return Epilogue.NONE;
    }
}
