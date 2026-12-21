package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.turnup.TurnFaceUpCopyService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * What a permanent being turned face up copies or enchants (or its controller, for nothing), chosen as it turns face
 * up: it becomes that copy or is attached, then is turned face up unless its power/toughness form is asked next.
 * Turning a permanent face up is a special action (CR 116.2b), after which its controller receives priority
 * (CR 116.3), so the answer ends with {@link Epilogue#MAY_THEN_AUTO_PASS_KEEPING_PASSES}, which also resumes a
 * resolution that turned it face up.
 */
@Component
@RequiredArgsConstructor
public class TurnFaceUpCopyContinuation implements PermanentChoiceContinuation<PermanentChoiceContext.TurnFaceUpCopy> {

    private final TurnFaceUpCopyService turnFaceUpCopyService;

    @Override
    public Set<Class<? extends PermanentChoiceContext.TurnFaceUpCopy>> contextTypes() {
        return Set.of(PermanentChoiceContext.TurnFaceUpCopy.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext.TurnFaceUpCopy context,
                          UUID chosenId) {
        turnFaceUpCopyService.completeChoice(gameData, context.sourcePermanentId(), context.controllerId(), chosenId,
                context.paidTurnFaceUpCost());
        return Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES;
    }
}
