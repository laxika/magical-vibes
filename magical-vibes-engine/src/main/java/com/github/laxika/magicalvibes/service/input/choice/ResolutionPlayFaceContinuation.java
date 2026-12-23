package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.effect.MayEffectHandlerRegistry;
import com.github.laxika.magicalvibes.service.effect.mayfx.MayEffectHandlerBean;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Set;

/**
 * The player picks the face of the card a resolving effect lets them play (CR 712.9, asked by
 * {@code ResolutionPlayFaces}): the accepted offer is carried out again with that face, and ends the answer itself. With
 * no offer, the paused resolution goes on with the effect that asked, which reads the face.
 */
@Component
@RequiredArgsConstructor
public class ResolutionPlayFaceContinuation implements ListChoiceContinuation<ChoiceContext.ResolutionPlayFaceChoice> {

    private final MayEffectHandlerRegistry mayEffectHandlerRegistry;

    @Override
    public Set<Class<? extends ChoiceContext.ResolutionPlayFaceChoice>> contextTypes() {
        return Set.of(ChoiceContext.ResolutionPlayFaceChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext.ResolutionPlayFaceChoice choice,
                         ListAnswer answer) {
        if (!choice.faces().containsKey(answer.key())) {
            throw new IllegalArgumentException("Invalid choice: " + answer.key());
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.ResolutionPlayFaceChoice choice,
                          ListAnswer answer) {
        if (choice.offer() == null) {
            gameData.resolutionPlayFace = choice.faces().get(answer.key());
            return Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES;
        }
        MayEffectHandlerBean handler = choice.offer().effects().stream()
                .map((CardEffect effect) -> mayEffectHandlerRegistry.getHandler(effect))
                .filter(Objects::nonNull)
                .findFirst()
                .orElseThrow();
        gameData.resolutionPlayFace = choice.faces().get(answer.key());
        try {
            handler.handle(gameData, player, true, choice.offer());
        } finally {
            gameData.resolutionPlayFace = null;
        }
        return Epilogue.NONE;
    }
}
