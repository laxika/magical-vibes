package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.replacement.MoveOutcome;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.replacement.HeldMoveService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/** What becomes of a card or permanent whose replacement effects lead to several outcomes (CR 616.1). */
@Component
@RequiredArgsConstructor
public class ZoneMoveChoiceContinuation implements ListChoiceContinuation<ChoiceContext.ZoneMoveChoice> {

    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;
    private final HeldMoveService heldMoveService;

    @Override
    public Set<Class<? extends ChoiceContext.ZoneMoveChoice>> contextTypes() {
        return Set.of(ChoiceContext.ZoneMoveChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.ZoneMoveChoice choice, ListAnswer answer) {
        MoveOutcome chosen = choice.chosen(answer.key());
        return switch (choice.subject()) {
            case ChoiceContext.ZoneMoveChoice.Subject.OfPermanent permanent -> {
                if (permanent.inDepartureBatch()) {
                    departureService.recordOutcome(gameData, permanent.permanentId(), chosen);
                } else {
                    permanentRemovalService.recordOutcomeForRerun(gameData, permanent.permanentId(), chosen);
                }
                yield Epilogue.DEATH_REPLAY_OR_SBA;
            }
            case ChoiceContext.ZoneMoveChoice.Subject.OfHeldCard held -> {
                heldMoveService.answer(gameData, held.cardId(), chosen, choice.alike(answer.key()));
                yield heldMoveService.askNext(gameData) ? Epilogue.PUBLISH_STATE
                        : Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
        };
    }
}
