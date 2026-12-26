package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.EachDiscardsOrSacrificesEffectHandler;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * A player chose whether they discard a card or sacrifice a permanent ({@code EachDiscardsOrSacrificesEffect}): they
 * are asked which one at once, and that answer is the one the paused resolution keeps.
 */
@Component
@RequiredArgsConstructor
public class DiscardOrSacrificeContinuation implements ListChoiceContinuation<ChoiceContext.DiscardOrSacrificeChoice> {

    private final GameLogService gameLogService;
    private final EachDiscardsOrSacrificesEffectHandler eachDiscardsOrSacrificesEffectHandler;

    @Override
    public Set<Class<? extends ChoiceContext.DiscardOrSacrificeChoice>> contextTypes() {
        return Set.of(ChoiceContext.DiscardOrSacrificeChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.DiscardOrSacrificeChoice context,
                          ListAnswer answer) {
        boolean discard = ChoiceContext.DiscardOrSacrificeChoice.DISCARD.equals(answer.key());
        gameLogService.append(gameData, GameLog.text(player.getUsername() + " chooses to "
                + (discard ? "discard a card." : "sacrifice a permanent.")));
        return eachDiscardsOrSacrificesEffectHandler.askWhichAfterChoosing(gameData, discard)
                ? Epilogue.NONE : Epilogue.FINISH;
    }
}
