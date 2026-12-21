package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.StackResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * A resolving instant or sorcery spell's controller picks which of the replacement effects that would put it
 * somewhere other than its owner's graveyard applies (CR 616.1).
 */
@Component
@RequiredArgsConstructor
public class ResolvingSpellReplacementContinuation
        implements ListChoiceContinuation<ChoiceContext.ResolvingSpellReplacementChoice> {

    private final StackResolutionService stackResolutionService;

    @Override
    public Set<Class<? extends ChoiceContext.ResolvingSpellReplacementChoice>> contextTypes() {
        return Set.of(ChoiceContext.ResolvingSpellReplacementChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.ResolvingSpellReplacementChoice choice,
                          ListAnswer answer) {
        stackResolutionService.resolveResolvingSpellReplacementChoice(gameData, choice, answer.key());
        return Epilogue.MAY_THEN_AUTO_PASS;
    }
}
