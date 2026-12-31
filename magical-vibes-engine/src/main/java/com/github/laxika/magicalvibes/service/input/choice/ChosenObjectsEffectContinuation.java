package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileForEachLifeLostEffectHandler;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceBattlefieldHandlerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Objects chosen for what a resolving effect, a ransom or an entering permanent does with them right away:
 * <ul>
 *   <li>as many objects as the life lost, exiled (exactly that many);</li>
 *   <li>the permanents a player paying a ransom together picks (exactly as many as asked);</li>
 *   <li>the players an entering permanent chooses as it enters (exact count, distinct, candidates still legal).</li>
 * </ul>
 * Each ends with {@link Epilogue#FINISH}, or with the prompt of the next choice its answer asked.
 */
@Component
@RequiredArgsConstructor
public class ChosenObjectsEffectContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final ResolutionCostPaymentService resolutionCostPaymentService;
    private final ExileForEachLifeLostEffectHandler exileForEachLifeLostEffectHandler;
    private final PermanentChoiceBattlefieldHandlerService battlefieldHandler;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.ExileForEachLifeLost.class,
                MultiPermanentChoiceContext.AnyPlayerPaymentPick.class,
                MultiPermanentChoiceContext.ChoosePlayersAsEnter.class);
    }

    @Override
    public void validate(GameData gameData, Player player, MultiPermanentChoiceContext context,
                         List<UUID> permanentIds) {
        switch (context) {
            case MultiPermanentChoiceContext.ChoosePlayersAsEnter ctx ->
                    battlefieldHandler.validateChosenPlayersAsEnter(gameData, permanentIds, ctx.pending());
            default -> {
            }
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                          List<UUID> permanentIds) {
        return switch (context) {
            case MultiPermanentChoiceContext.ExileForEachLifeLost ignored -> {
                exileForEachLifeLostEffectHandler.completeChoice(gameData, player.getId(), permanentIds);
                yield Epilogue.FINISH;
            }
            case MultiPermanentChoiceContext.AnyPlayerPaymentPick pick -> {
                resolutionCostPaymentService.completePick(gameData, pick.playerId(), permanentIds);
                yield Epilogue.FINISH;
            }
            case MultiPermanentChoiceContext.ChoosePlayersAsEnter ctx -> {
                battlefieldHandler.recordChosenPlayersAsEnter(gameData, permanentIds, ctx.pending());
                yield gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.FINISH;
            }
            default -> throw new IllegalStateException("Not a chosen-objects choice: " + context);
        };
    }
}
