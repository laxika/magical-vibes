package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/** The affected card's controller or owner chooses which exile replacement applies to a card going to a graveyard. */
@Component
@RequiredArgsConstructor
public class GraveyardExileReplacementContinuation
        implements ListChoiceContinuation<ChoiceContext.GraveyardExileReplacementChoice> {

    private final GraveyardService graveyardService;

    @Override
    public Set<Class<? extends ChoiceContext.GraveyardExileReplacementChoice>> contextTypes() {
        return Set.of(ChoiceContext.GraveyardExileReplacementChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.GraveyardExileReplacementChoice context,
                          ListAnswer answer) {
        graveyardService.resolveGraveyardExileReplacementChoice(gameData, context, answer.key());
        return Epilogue.MAY_THEN_AUTO_PASS;
    }
}
