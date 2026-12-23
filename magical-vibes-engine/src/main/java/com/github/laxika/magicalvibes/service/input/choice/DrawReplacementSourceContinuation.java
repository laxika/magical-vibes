package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.DrawService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * The drawing player picks which of several replacement effects that would modify one draw applies to it
 * (CR 616.1). The chosen replacement must still be available when the answer arrives.
 */
@Component
@RequiredArgsConstructor
public class DrawReplacementSourceContinuation
        implements ListChoiceContinuation<ChoiceContext.DrawReplacementSourceChoice> {

    private final DrawService drawService;

    @Override
    public Set<Class<? extends ChoiceContext.DrawReplacementSourceChoice>> contextTypes() {
        return Set.of(ChoiceContext.DrawReplacementSourceChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext.DrawReplacementSourceChoice choice,
                         ListAnswer answer) {
        UUID sourceId = choice.sourcePermanentIds().get(answer.key());
        if (sourceId == null) {
            throw new IllegalArgumentException("Invalid choice: " + answer.key());
        }
        if (!drawService.canResolveChosenDrawReplacementSource(gameData, choice.playerId(), sourceId,
                choice.instruction())) {
            throw new IllegalStateException("That draw replacement is no longer available");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.DrawReplacementSourceChoice choice,
                          ListAnswer answer) {
        drawService.resolveChosenDrawReplacementSource(gameData, choice.playerId(),
                choice.sourcePermanentIds().get(answer.key()), choice.instruction());
        return Epilogue.MAY_THEN_AUTO_PASS;
    }
}
