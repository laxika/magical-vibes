package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.effect.normalfx.CreateTokenCopiesOfSaddledCreatureEffectHandler;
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
 *   <li>the face-up creatures exiled into a face-down pile (each must still be choosable) and the permanents exiled
 *       until the source leaves, or as many objects as the life lost (exactly that many);</li>
 *   <li>the permanents an "any number" flicker exiles (each still one the flicker may exile); it ends with what a
 *       returning permanent asks as it enters, if anything;</li>
 *   <li>the creature that saddled a mount, copied as a tapped and attacking token (exactly one; the next iteration's
 *       prompt may follow);</li>
 *   <li>up to three nonland permanents, then the one the opponent keeps (exactly one);</li>
 *   <li>the creature of the damaged player a combat damage trigger deals damage to (exactly one; nothing when it is no
 *       longer a creature);</li>
 *   <li>the permanents a player paying a ransom together picks (exactly as many as asked);</li>
 *   <li>the players an entering permanent chooses as it enters (exact count, distinct, candidates still legal).</li>
 * </ul>
 * Each ends with {@link Epilogue#FINISH}, or with the prompt of the next choice its answer asked.
 */
@Component
@RequiredArgsConstructor
public class ChosenObjectsEffectContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final ResolutionCostPaymentService resolutionCostPaymentService;
    private final ExileForEachLifeLostEffectHandler exileForEachLifeLostEffectHandler;
    private final CreateTokenCopiesOfSaddledCreatureEffectHandler createTokenCopiesOfSaddledCreatureEffectHandler;
    private final PermanentChoiceBattlefieldHandlerService battlefieldHandler;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.ExileForEachLifeLost.class,
                MultiPermanentChoiceContext.CreateTokenCopiesOfSaddledCreature.class,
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
            case MultiPermanentChoiceContext.CreateTokenCopiesOfSaddledCreature ctx -> {
                createTokenCopiesOfSaddledCreatureEffectHandler.completeChoice(gameData, permanentIds, ctx);
                yield gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.FINISH;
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
