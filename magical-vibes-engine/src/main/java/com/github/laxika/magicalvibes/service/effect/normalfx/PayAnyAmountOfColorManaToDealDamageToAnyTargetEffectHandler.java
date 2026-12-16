package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PayAnyAmountOfColorManaToDealDamageToAnyTargetEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PayAnyAmountOfColorManaToDealDamageToAnyTargetEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PotentialManaService potentialManaService;
    private final QueueReflexiveAbilityEffectHandler queueReflexiveAbilityEffectHandler;
    @Autowired
    @Lazy
    private ManaSpendRules manaSpendRules;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PayAnyAmountOfColorManaToDealDamageToAnyTargetEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        PayAnyAmountOfColorManaToDealDamageToAnyTargetEffect payEffect =
                (PayAnyAmountOfColorManaToDealDamageToAnyTargetEffect) effect;
        var controllerId = entry.getControllerId();
        String cardName = entry.getCard().getName();
        String playerName = gameData.playerIdToName.getOrDefault(controllerId, "Player");
        ManaCost xCost = new ManaCost("{X}");
        ManaPool pool = gameData.playerManaPools.get(controllerId);

        if (gameData.chosenXValue != null) {
            int amount = gameData.chosenXValue;
            gameData.chosenXValue = null;
            ManaPaidFor paidFor = new ManaPaidFor.ResolutionCost();
            if (amount < 0 || !ManaSpendRules.withPermissions(manaSpendRules, gameData, controllerId, pool, paidFor,
                    () -> xCost.canPay(pool, amount, payEffect.color(), 0))) {
                beginChoice(gameData, entry, xCost, payEffect.color());
                return;
            }

            if (amount == 0) {
                gameLogService.append(gameData, GameLog.text(
                        playerName + " pays no " + payEffect.color().getCode() + " mana for " + cardName + "."));
                return;
            }

            ManaSpendRules.withPermissions(manaSpendRules, gameData, controllerId, pool, paidFor,
                    () -> xCost.pay(pool, amount, payEffect.color(), 0));
            gameLogService.append(gameData, GameLog.text(
                    playerName + " pays {" + amount + "}" + payEffect.color().getCode()
                            + " for " + cardName + "."));
            entry.setEventValue(amount);
            queueReflexiveAbilityEffectHandler.resolve(gameData, entry,
                    new QueueReflexiveAbilityEffect(DealDamageEffect.toAnyTarget(new EventValue())));
            return;
        }

        ManaColor color = payEffect.color();
        int maxAmount = xCost.calculateMaxX(ManaSpendRules.openedForQuestion(manaSpendRules, gameData, controllerId,
                potentialManaService.buildManaWindowPool(gameData, controllerId), new ManaPaidFor.ResolutionCost()),
                color, 0);
        if (maxAmount <= 0) {
            return;
        }
        beginChoice(gameData, entry, xCost, color);
    }

    private void beginChoice(GameData gameData, StackEntry entry, ManaCost xCost, ManaColor color) {
        int maxAmount = xCost.calculateMaxX(ManaSpendRules.openedForQuestion(manaSpendRules, gameData,
                entry.getControllerId(), potentialManaService.buildManaWindowPool(gameData, entry.getControllerId()),
                new ManaPaidFor.ResolutionCost()), color, 0);
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.XValueChoice(
                entry.getControllerId(), maxAmount,
                "You may pay any amount of {" + color.getCode() + "} for "
                        + entry.getCard().getName() + ". It deals that much damage to any target.",
                entry.getCard().getName(), true));
    }
}
