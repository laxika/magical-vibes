package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseUpToThreeNonlandPermanentsThenOpponentChoosesOneEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.CreateTokenCopiesOfSaddledCreatureEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileAnyNumberOfPermanentsUntilSourceLeavesEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFaceDownPileEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileForEachLifeLostEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.FlickerEffectHandler;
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
 *   <li>the permanents a repeated flicker exiles (each still one the flicker may exile); it ends with the next
 *       iteration's prompt, or keeping the priority passes once done;</li>
 *   <li>the creature that saddled a mount, copied as a tapped and attacking token (exactly one; the next iteration's
 *       prompt may follow);</li>
 *   <li>up to three nonland permanents, then the one the opponent keeps (exactly one);</li>
 *   <li>the creature of the damaged player a combat damage trigger deals damage to (exactly one; nothing when it is no
 *       longer a creature);</li>
 *   <li>the permanents a player paying a ransom together picks (exactly as many as asked);</li>
 *   <li>the players an entering permanent chooses as it enters (exact count, distinct, candidates still legal).</li>
 * </ul>
 * Each checks state-based actions first. The ransom pick and the entering permanent's players end with
 * {@link Epilogue#SBA_MAY_THEN_AUTO_PASS}, the others keeping the priority passes; an answer whose apply asked a next
 * choice ends with that prompt where it did before.
 */
@Component
@RequiredArgsConstructor
public class ChosenObjectsEffectContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final DamageSupport damageSupport;
    private final ResolutionCostPaymentService resolutionCostPaymentService;
    private final ExileFaceDownPileEffectHandler exileFaceDownPileEffectHandler;
    private final ExileAnyNumberOfPermanentsUntilSourceLeavesEffectHandler exileUntilSourceLeavesHandler;
    private final ExileForEachLifeLostEffectHandler exileForEachLifeLostEffectHandler;
    private final FlickerEffectHandler flickerEffectHandler;
    private final CreateTokenCopiesOfSaddledCreatureEffectHandler createTokenCopiesOfSaddledCreatureEffectHandler;
    private final ChooseUpToThreeNonlandPermanentsThenOpponentChoosesOneEffectHandler chooseUpToThreeHandler;
    private final PermanentChoiceBattlefieldHandlerService battlefieldHandler;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.ExileInFaceDownPile.class,
                MultiPermanentChoiceContext.ExileAnyNumberUntilSourceLeaves.class,
                MultiPermanentChoiceContext.ExileForEachLifeLost.class,
                MultiPermanentChoiceContext.FlickerAnyNumber.class,
                MultiPermanentChoiceContext.CreateTokenCopiesOfSaddledCreature.class,
                MultiPermanentChoiceContext.ChooseUpToThreeNonlandPermanentsThenOpponentChoosesOne.class,
                MultiPermanentChoiceContext.DealDamageToDamagedPlayerControls.class,
                MultiPermanentChoiceContext.AnyPlayerPaymentPick.class,
                MultiPermanentChoiceContext.ChoosePlayersAsEnter.class);
    }

    @Override
    public void validate(GameData gameData, Player player, MultiPermanentChoiceContext context,
                         List<UUID> permanentIds) {
        switch (context) {
            case MultiPermanentChoiceContext.ExileInFaceDownPile pile -> {
                if (!exileFaceDownPileEffectHandler.canChoose(gameData, permanentIds, pile)) {
                    throw new IllegalStateException("A selected permanent can't be chosen for the face-down pile");
                }
            }
            case MultiPermanentChoiceContext.FlickerAnyNumber flicker -> {
                if (!flickerEffectHandler.eligibleChoices(gameData, flicker).containsAll(permanentIds)) {
                    throw new IllegalStateException(
                            "A selected permanent is no longer an eligible permanent you control");
                }
            }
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
            case MultiPermanentChoiceContext.ExileInFaceDownPile ctx -> {
                exileFaceDownPileEffectHandler.completeChoice(gameData, permanentIds, ctx);
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            case MultiPermanentChoiceContext.ExileAnyNumberUntilSourceLeaves ctx -> {
                exileUntilSourceLeavesHandler.completeChoice(gameData, permanentIds, ctx.sourcePermanentId());
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            case MultiPermanentChoiceContext.ExileForEachLifeLost ignored -> {
                exileForEachLifeLostEffectHandler.completeChoice(gameData, player.getId(), permanentIds);
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            case MultiPermanentChoiceContext.FlickerAnyNumber ctx ->
                    flickerEffectHandler.completeAnyNumberChoice(gameData, permanentIds, ctx)
                            && !gameData.interaction.isAwaitingInput()
                            ? Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES : Epilogue.NONE;
            case MultiPermanentChoiceContext.CreateTokenCopiesOfSaddledCreature ctx -> {
                createTokenCopiesOfSaddledCreatureEffectHandler.completeChoice(gameData, permanentIds, ctx);
                yield gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.SBA_MAY_THEN_AUTO_PASS;
            }
            case MultiPermanentChoiceContext.ChooseUpToThreeNonlandPermanentsThenOpponentChoosesOne ctx -> {
                chooseUpToThreeHandler.completeChoice(gameData, permanentIds, ctx);
                yield gameData.interaction.isAwaitingInput()
                        ? Epilogue.NONE : Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            case MultiPermanentChoiceContext.DealDamageToDamagedPlayerControls ctx -> {
                dealDamageToChosenCreature(gameData, permanentIds.getFirst(), ctx);
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            case MultiPermanentChoiceContext.AnyPlayerPaymentPick pick -> {
                resolutionCostPaymentService.completePick(gameData, pick.playerId(), permanentIds);
                yield Epilogue.SBA_MAY_THEN_AUTO_PASS;
            }
            case MultiPermanentChoiceContext.ChoosePlayersAsEnter ctx -> {
                battlefieldHandler.recordChosenPlayersAsEnter(gameData, permanentIds, ctx.pending());
                yield gameData.interaction.isAwaitingInput() ? Epilogue.NONE : Epilogue.SBA_MAY_THEN_AUTO_PASS;
            }
            default -> throw new IllegalStateException("Not a chosen-objects choice: " + context);
        };
    }

    private void dealDamageToChosenCreature(GameData gameData, UUID chosenId,
                                            MultiPermanentChoiceContext.DealDamageToDamagedPlayerControls context) {
        Permanent target = gameQueryService.findPermanentById(gameData, chosenId);
        if (target != null && gameQueryService.isCreature(gameData, target)) {
            StackEntry damageEntry = context.damageEntry();
            Permanent source = damageEntry.getSourcePermanentId() == null
                    ? damageEntry.getSourcePermanentSnapshot()
                    : gameQueryService.findPermanentById(gameData, damageEntry.getSourcePermanentId());
            int damageAmount = amountEvaluationService.evaluate(gameData, context.damage(),
                    AmountContext.forStackEntry(damageEntry, source));
            damageSupport.dealCreatureDamage(gameData, damageEntry, target, damageAmount);
        }
    }
}
