package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.replacement.MoveOutcome;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/** What becomes of a card or permanent whose replacement effects lead to several outcomes (CR 616.1). */
@Component
@RequiredArgsConstructor
public class ZoneMoveChoiceContinuation implements ListChoiceContinuation<ChoiceContext.ZoneMoveChoice> {

    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;

    @Override
    public Set<Class<? extends ChoiceContext.ZoneMoveChoice>> contextTypes() {
        return Set.of(ChoiceContext.ZoneMoveChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.ZoneMoveChoice choice, ListAnswer answer) {
        MoveOutcome chosen = choice.chosen(answer.key());
        switch (choice.subject()) {
            case ChoiceContext.ZoneMoveChoice.Subject.OfPermanent permanent -> {
                if (permanent.inDepartureBatch()) {
                    departureService.recordOutcome(gameData, permanent.permanentId(), chosen);
                } else {
                    permanentRemovalService.recordOutcomeForRerun(gameData, permanent.permanentId(), chosen);
                }
            }
        }
        return Epilogue.DEATH_REPLAY_OR_SBA;
    }
}
