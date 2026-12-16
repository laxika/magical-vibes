package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.service.effect.ReflexiveAbilitySupport;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaUpToNTimesEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;

@Component
@RequiredArgsConstructor
public class PayManaUpToNTimesEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final TriggeredAbilityStackService triggeredAbilityStackService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PotentialManaService potentialManaService;
    private final ResolutionCostPaymentService costPayment;
    @Autowired
    @Lazy
    private ManaSpendRules manaSpendRules;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PayManaUpToNTimesEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (PayManaUpToNTimesEffect) effect;
        UUID controllerId = entry.getControllerId();
        String cardName = entry.getCard().getName();
        String playerName = gameData.playerIdToName.get(controllerId);

        if (gameData.chosenXValue != null) {
            int chosenPayments = gameData.chosenXValue;
            gameData.chosenXValue = null;

            if (chosenPayments < 0 || chosenPayments > e.maximumPayments()) {
                beginPaymentChoice(gameData, entry, e);
                return;
            }
            if (chosenPayments == 0) {
                gameLogService.append(gameData, GameLog.text(
                        playerName + " chooses not to pay for " + cardName + "'s ability."));
                return;
            }

            ManaPool pool = gameData.playerManaPools.get(controllerId);
            if (affordablePayments(gameData, controllerId, pool, e.manaCost(), chosenPayments) < chosenPayments) {
                beginPaymentChoice(gameData, entry, e);
                return;
            }

            ManaCost payment = new ManaCost(e.manaCost());
            for (int i = 0; i < chosenPayments; i++) {
                costPayment.payManaFromPool(gameData, controllerId, payment, controllerId);
            }
            gameLogService.append(gameData, GameLog.text(
                    playerName + " pays " + e.manaCost() + " " + chosenPayments
                            + " time(s) for " + cardName + "'s ability."));

            if (e.thenEffect() != null) {
                queueReflexiveTargetedAbility(gameData, entry, e.thenEffect(), chosenPayments);
            }
            return;
        }

        beginPaymentChoice(gameData, entry, e);
    }

    private void beginPaymentChoice(GameData gameData, StackEntry entry,
                                    PayManaUpToNTimesEffect effect) {
        UUID controllerId = entry.getControllerId();
        int maxPayments = maxPotentialPayments(gameData, controllerId, effect);
        if (maxPayments <= 0) {
            return;
        }

        interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.XValueChoice(
                        controllerId,
                        maxPayments,
                        "Pay " + effect.manaCost() + " up to " + effect.maximumPayments()
                                + " times for " + entry.getCard().getName() + "?",
                        entry.getCard().getName(),
                        true,
                        effect.manaCost()));
    }

    private void queueReflexiveTargetedAbility(GameData gameData, StackEntry entry,
                                               CardEffect thenEffect, int paymentCount) {
        // The ability records what the resolving entry was about whichever way it reaches the stack, with
        // the chosen number as its X.
        StackEntry record = ReflexiveAbilitySupport.record(gameData, entry, List.of(thenEffect));
        record.setXValue(paymentCount);
        // "Choose up to that many" reads the number paid, the record's X, as its modes are chosen.
        triggeredAbilityStackService.putMade(gameData, record);
    }

    private int maxPotentialPayments(GameData gameData, UUID playerId,
                                     PayManaUpToNTimesEffect effect) {
        VirtualManaPool virtualPool = potentialManaService.buildManaWindowPool(gameData, playerId);
        return affordablePayments(gameData, playerId, virtualPool, effect.manaCost(), effect.maximumPayments());
    }

    private int affordablePayments(GameData gameData, UUID playerId, ManaPool pool, String manaCost,
                                   int maximum) {
        if (pool == null) {
            return 0;
        }

        ManaPool remaining = pool instanceof VirtualManaPool virtual ? new VirtualManaPool(virtual) : new ManaPool(pool);
        com.github.laxika.magicalvibes.model.ManaSpendContext context = ManaSpendRules.contextFor(manaSpendRules,
                gameData, playerId, pool, new ManaPaidFor.ResolutionCost());
        ManaCost payment = new ManaCost(manaCost);
        int affordable = 0;
        while (affordable < maximum && payment.canPayResolutionCost(remaining, context)) {
            payment.payResolutionCost(remaining, context, 0);
            affordable++;
        }
        return affordable;
    }
}
