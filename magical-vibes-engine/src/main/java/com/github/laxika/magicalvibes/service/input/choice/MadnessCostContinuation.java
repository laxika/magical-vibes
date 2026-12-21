package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * The owner of a discarded card with two madness costs, its own and a granted one, chooses which one it is exiled for
 * (CR 702.35a): the first listed option is the card's own cost.
 */
@Component
@RequiredArgsConstructor
public class MadnessCostContinuation implements ListChoiceContinuation<ChoiceContext.MadnessCostChoice> {

    private final GraveyardService graveyardService;

    @Override
    public Set<Class<? extends ChoiceContext.MadnessCostChoice>> contextTypes() {
        return Set.of(ChoiceContext.MadnessCostChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.MadnessCostChoice context,
                          ListAnswer answer) {
        graveyardService.resolveMadnessCostChoice(gameData, context, answer.index() == 0);
        return Epilogue.MAY_THEN_AUTO_PASS;
    }
}
