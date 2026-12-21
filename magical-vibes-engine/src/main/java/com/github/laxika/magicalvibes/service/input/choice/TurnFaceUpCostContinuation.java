package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * The controller of a face-down manifested or cloaked creature that also has morph picks which cost turns it face
 * up: its mana cost or its morph cost ({@code "Morph cost"}). The permanent must still be face down under their
 * control, and not kept from turning face up, when the answer arrives.
 */
@Component
@RequiredArgsConstructor
public class TurnFaceUpCostContinuation implements ListChoiceContinuation<ChoiceContext.TurnFaceUpCostChoice> {

    private final GameQueryService gameQueryService;
    private final ObjectProvider<GameService> gameServiceProvider;

    @Override
    public Set<Class<? extends ChoiceContext.TurnFaceUpCostChoice>> contextTypes() {
        return Set.of(ChoiceContext.TurnFaceUpCostChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext.TurnFaceUpCostChoice choice,
                         ListAnswer answer) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(player.getId());
        Permanent permanent = gameQueryService.findPermanentById(gameData, choice.permanentId());
        if (battlefield == null || permanent == null || !battlefield.contains(permanent) || !permanent.isFaceDown()
                || gameQueryService.isTurnFaceUpPrevented(gameData, permanent)) {
            throw new IllegalStateException("Permanent is no longer controlled by the player");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.TurnFaceUpCostChoice choice,
                          ListAnswer answer) {
        gameServiceProvider.getObject().completeTurnFaceUpCostChoice(
                gameData, player, choice.permanentId(), answer.key().equals("Morph cost"));
        return Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }
}
