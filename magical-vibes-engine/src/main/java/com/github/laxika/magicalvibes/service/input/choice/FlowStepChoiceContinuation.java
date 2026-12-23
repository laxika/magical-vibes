package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.PermanentAuctionService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.CardChoiceHandlerService;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseAttackTargetsForCreatedTokensEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChoosePermanentsEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.InventoryManagementEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.JuxtaposeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ReturnAurasFromGraveyardAttachedToCreaturesEffectHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A choice that is one step of a longer flow, which asks the flow's next step until it is done:
 * <ul>
 *   <li>the host or protector of an Aura or Siege entering in a batch ({@link Epilogue#MAY_THEN_AUTO_PASS});</li>
 *   <li>the creature a returned Aura enters attached to, the permanents a "choose" effect records one at a time, the
 *       permanent that pays a resolution-time cost (an "unless" ransom's blight, a tap cost one permanent at a time,
 *       CR 118.12), and the attack target of each token created attacking; each ends with
 *       {@link Epilogue#SBA_MAY_THEN_AUTO_PASS} once the flow is done;</li>
 *   <li>what an Aura put onto the battlefield from hand enchants, the creature an Inventory Management attachment moves
 *       to, the host of an Aura won in a Permanent Auction and
 *       Juxtapose's tie break among the greatest-mana-value permanents: these flows end themselves
 *       ({@link Epilogue#NONE}).</li>
 * </ul>
 * An answer that asks the flow's next step ends with {@link Epilogue#PUBLISH_STATE}. A resolution-time cost the chosen
 * permanent can't pay is refused and the prompt stays.
 */
@Component
@RequiredArgsConstructor
public class FlowStepChoiceContinuation implements PermanentChoiceContinuation<PermanentChoiceContext> {

    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    private final InventoryManagementEffectHandler inventoryManagementEffectHandler;
    private final PermanentAuctionService permanentAuctionService;
    private final ReturnAurasFromGraveyardAttachedToCreaturesEffectHandler returnAurasEffectHandler;
    private final ChoosePermanentsEffectHandler choosePermanentsEffectHandler;
    private final JuxtaposeSupport juxtaposeSupport;
    private final ChooseAttackTargetsForCreatedTokensEffectHandler createdTokenAttackTargetsHandler;
    private final GameQueryService gameQueryService;
    private final ObjectProvider<ResolutionCostPaymentService> resolutionCostPaymentService;
    private final ObjectProvider<CardChoiceHandlerService> cardChoiceHandlerService;

    @Override
    public Set<Class<? extends PermanentChoiceContext>> contextTypes() {
        return Set.of(PermanentChoiceContext.AuraEntryBatchChoice.class,
                PermanentChoiceContext.HandCardAuraHost.class,
                PermanentChoiceContext.InventoryManagementAttachment.class,
                PermanentChoiceContext.PermanentAuctionAuraHost.class,
                PermanentChoiceContext.AttachReturnedAuraToCreature.class,
                PermanentChoiceContext.RecordChosenPermanents.class,
                PermanentChoiceContext.ResolutionCostPayment.class,
                PermanentChoiceContext.JuxtaposeTieBreak.class,
                PermanentChoiceContext.TokenAttackTargetChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        if (context instanceof PermanentChoiceContext.ResolutionCostPayment payment) {
            resolutionCostPaymentService.getObject().checkPermanentChoice(gameData, payment.payerId(), chosenId,
                    payment);
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext context, UUID chosenId) {
        return switch (context) {
            case PermanentChoiceContext.AuraEntryBatchChoice ctx -> {
                battlefieldEntryBatchSupport.completeChoice(gameData, chosenId, ctx);
                yield Epilogue.MAY_THEN_AUTO_PASS;
            }
            case PermanentChoiceContext.HandCardAuraHost ctx -> {
                cardChoiceHandlerService.getObject().completeHandCardAuraHost(gameData, player, chosenId, ctx);
                yield Epilogue.NONE;
            }
            case PermanentChoiceContext.InventoryManagementAttachment ctx -> {
                inventoryManagementEffectHandler.completeCreatureChoice(gameData, chosenId, ctx);
                yield Epilogue.NONE;
            }
            case PermanentChoiceContext.PermanentAuctionAuraHost ctx -> {
                permanentAuctionService.completeAuraHostChoice(gameData, chosenId, ctx);
                yield Epilogue.NONE;
            }
            case PermanentChoiceContext.JuxtaposeTieBreak ctx -> {
                juxtaposeSupport.handleTieBreakChosen(gameData, chosenId, ctx);
                yield Epilogue.NONE;
            }
            case PermanentChoiceContext.AttachReturnedAuraToCreature ctx -> {
                returnAurasEffectHandler.completeCreatureChoice(gameData, chosenId, ctx);
                yield nextStepOr(gameData.interaction.isAwaitingInput());
            }
            case PermanentChoiceContext.RecordChosenPermanents ctx ->
                    nextStepOr(choosePermanentsEffectHandler.completeSingleChoice(gameData, chosenId, ctx));
            case PermanentChoiceContext.ResolutionCostPayment ctx -> {
                resolutionCostPaymentService.getObject().completePermanentChoice(gameData, ctx.payerId(), chosenId,
                        ctx);
                yield nextStepOr(gameData.interaction.isAwaitingInput());
            }
            case PermanentChoiceContext.TokenAttackTargetChoice ctx -> nextStepOr(tokenAttackTarget(gameData, chosenId,
                    ctx));
            default -> throw new IllegalStateException("Not a flow step choice: " + context);
        };
    }

    /** {@link Epilogue#PUBLISH_STATE} when the flow asked its next step, else {@link Epilogue#SBA_MAY_THEN_AUTO_PASS}. */
    private static Epilogue nextStepOr(boolean askedNext) {
        return askedNext ? Epilogue.PUBLISH_STATE : Epilogue.SBA_MAY_THEN_AUTO_PASS;
    }

    /** Sets the first token's attack target; returns whether the next token's is asked. */
    private boolean tokenAttackTarget(GameData gameData, UUID attackTargetId,
                                      PermanentChoiceContext.TokenAttackTargetChoice context) {
        Permanent token = gameQueryService.findPermanentById(gameData, context.tokenIds().getFirst());
        if (token != null) {
            token.setAttackTarget(attackTargetId);
        }
        List<UUID> remaining = context.tokenIds().subList(1, context.tokenIds().size());
        return createdTokenAttackTargetsHandler.chooseAttackTargets(gameData, context.controllerId(), remaining,
                context.side());
    }
}
