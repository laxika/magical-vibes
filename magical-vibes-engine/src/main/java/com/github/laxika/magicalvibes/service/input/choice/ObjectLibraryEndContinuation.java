package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.normalfx.PutTargetSpellOrCreatureOnTopOrBottomOfLibraryEffectHandler;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * An owner chooses the end of their library a spell or permanent of theirs is about to go to: the next owner is asked,
 * and after the last the parked resolution goes on by moving them all.
 */
@Component
@RequiredArgsConstructor
public class ObjectLibraryEndContinuation
        implements ListChoiceContinuation<ChoiceContext.ObjectLibraryEndChoice> {

    private final PutTargetSpellOrCreatureOnTopOrBottomOfLibraryEffectHandler askingHandler;

    @Override
    public Set<Class<? extends ChoiceContext.ObjectLibraryEndChoice>> contextTypes() {
        return Set.of(ChoiceContext.ObjectLibraryEndChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.ObjectLibraryEndChoice choice,
                          ListAnswer answer) {
        boolean toBottom = ChoiceContext.LibraryEndChoice.BOTTOM.equals(answer.key());
        return askingHandler.answer(gameData, choice, toBottom) ? Epilogue.NONE : Epilogue.FINISH;
    }
}
