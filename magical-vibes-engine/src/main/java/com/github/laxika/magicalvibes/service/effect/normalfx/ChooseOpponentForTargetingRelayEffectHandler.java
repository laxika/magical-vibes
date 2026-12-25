package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChosenOpponentFollowUp;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOpponentForTargetingRelayEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/** "Choose an opponent", also secretly, for the source's linked abilities. */
@Component
@RequiredArgsConstructor
public class ChooseOpponentForTargetingRelayEffectHandler implements NormalEffectHandlerBean,
        ChosenOpponentContinuation<ChosenOpponentFollowUp.RememberedBySource> {

    private final GameQueryService gameQueryService;
    private final ChosenOpponentSupport chosenOpponentSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseOpponentForTargetingRelayEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID sourcePermanentId = entry.getSourcePermanentId();
        Permanent source = sourcePermanentId == null
                ? null
                : gameQueryService.findPermanentById(gameData, sourcePermanentId);
        if (source == null) {
            return;
        }

        chosenOpponentSupport.chooseThen(gameData, entry.getControllerId(), entry.getCard().getName(),
                new ChosenOpponentFollowUp.RememberedBySource(sourcePermanentId, entry.getControllerId(),
                        ((ChooseOpponentForTargetingRelayEffect) effect).secret(), entry.getGainLink()));
    }

    @Override
    public Class<ChosenOpponentFollowUp.RememberedBySource> followUpType() {
        return ChosenOpponentFollowUp.RememberedBySource.class;
    }

    /**
     * Records the chosen opponent for the abilities the source gained through the follow-up's gain link, the ones
     * linked to the relay (CR 607.5a); a secret choice also records who may reveal it.
     */
    @Override
    public void continueWithOpponent(GameData gameData, UUID opponentId,
                                     ChosenOpponentFollowUp.RememberedBySource followUp) {
        Permanent source = gameQueryService.findPermanentById(gameData, followUp.sourcePermanentId());
        if (opponentId == null || source == null) {
            return;
        }
        source.updateChoices(followUp.gainLink(), choices -> followUp.secret()
                ? choices.withPlayersChosen(followUp.chooserId(), List.of(opponentId))
                : choices.withPlayer(opponentId));
    }

    @Override
    public Epilogue epilogue() {
        return Epilogue.FINISH;
    }
}
