package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardArrangementService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * The owner of cards put into their graveyard at the same time picks the order they go there in, one card at a time
 * ({@link GraveyardArrangementService#answer}).
 */
@Component
@RequiredArgsConstructor
public class GraveyardArrangementContinuation implements ListChoiceContinuation<ChoiceContext.GraveyardArrangement> {

    private final GraveyardArrangementService graveyardArrangementService;

    @Override
    public Set<Class<? extends ChoiceContext.GraveyardArrangement>> contextTypes() {
        return Set.of(ChoiceContext.GraveyardArrangement.class);
    }

    /** Ends with nothing while the next card is asked; once the cards are arranged, as the default does. */
    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.GraveyardArrangement arrangement,
                          ListAnswer answer) {
        return graveyardArrangementService.answer(gameData, player.getId(), arrangement, answer.index())
                ? Epilogue.MAY_THEN_AUTO_PASS : Epilogue.NONE;
    }
}
