package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.TurnSourceFaceUpEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Turns the permanents a {@link TurnSourceFaceUpEffect} names face up through
 * {@link GameService#turnPermanentFaceUpWithoutPayingManaCost}, and records those it turned face up as its
 * {@link StepKind#TURN_FACE_UP} step, nothing when it couldn't ("if you can't").
 */
@Component
@RequiredArgsConstructor
public class TurnSourceFaceUpEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final ObjectProvider<GameService> gameServiceProvider;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return TurnSourceFaceUpEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        List<UUID> turnedIds = new ArrayList<>();
        List<UUID> controllerIds = new ArrayList<>();
        for (Permanent permanent : subjectResolutionService.permanents(
                gameData, entry, effect, ((TurnSourceFaceUpEffect) effect).subject())) {
            if (turnFaceUp(gameData, permanent)) {
                turnedIds.add(permanent.getId());
                controllerIds.add(gameQueryService.findPermanentController(gameData, permanent.getId()));
            }
        }
        entry.recordStep(StepKind.TURN_FACE_UP, StepOutcome.ofObjects(turnedIds, controllerIds));
    }

    private boolean turnFaceUp(GameData gameData, Permanent permanent) {
        if (!permanent.isFaceDown()) {
            return false;
        }
        // A face-down permanent represented by an instant or sorcery card is revealed and stays face down
        // (CR 701.40g, 701.58g); its turned-face-up abilities don't trigger.
        Card card = permanent.getOriginalCard();
        if (card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY)) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
            gameLogService.appendRevealing(gameData, GameLog.textCardText(
                    gameData.playerIdToName.get(controllerId) + " reveals ", card, " and leaves it face down."));
            return false;
        }
        gameServiceProvider.getObject().turnPermanentFaceUpWithoutPayingManaCost(gameData, permanent);
        return !permanent.isFaceDown();
    }
}
