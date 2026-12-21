package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * A card's owner chooses whether the card going to their graveyard is shuffled into their library or exiled instead
 * ({@code SHUFFLE} or the other listed key).
 */
@Component
@RequiredArgsConstructor
public class GraveyardShuffleOrExileContinuation
        implements ListChoiceContinuation<ChoiceContext.GraveyardShuffleOrExileReplacementChoice> {

    private final GraveyardService graveyardService;

    @Override
    public Set<Class<? extends ChoiceContext.GraveyardShuffleOrExileReplacementChoice>> contextTypes() {
        return Set.of(ChoiceContext.GraveyardShuffleOrExileReplacementChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player,
                          ChoiceContext.GraveyardShuffleOrExileReplacementChoice context, ListAnswer answer) {
        graveyardService.resolveShuffleOrExileReplacement(gameData, context, "SHUFFLE".equals(answer.key()));
        return Epilogue.MAY_THEN_AUTO_PASS;
    }
}
