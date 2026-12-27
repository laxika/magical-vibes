package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.normalfx.CastCardsWithoutPayingManaCostEffectHandler;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The exiled card chosen is played as a land or cast, and the round after it follows. */
@Component
@RequiredArgsConstructor
public class PlayLandOrCastContinuation implements ListChoiceContinuation<ChoiceContext.PlayLandOrCastChoice> {

    private final CastCardsWithoutPayingManaCostEffectHandler castHandler;

    @Override
    public Set<Class<? extends ChoiceContext.PlayLandOrCastChoice>> contextTypes() {
        return Set.of(ChoiceContext.PlayLandOrCastChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.PlayLandOrCastChoice context,
                          ListAnswer answer) {
        castHandler.playLandOrCast(gameData, player, context.round(), context.cardId(),
                context.landFaces().get(answer.key()));
        return Epilogue.NONE;
    }
}
