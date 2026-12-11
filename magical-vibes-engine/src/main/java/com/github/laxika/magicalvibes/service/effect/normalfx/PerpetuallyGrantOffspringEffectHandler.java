package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.condition.RepeatedAdditionalCostPaid;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantOffspringEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Stream;

/**
 * Resolves {@link PerpetuallyGrantOffspringEffect} into the card store {@code GameData.perpetualAbilityGrants}, logged
 * as {@link PerpetualChangeLog} says.
 */
@Component
@RequiredArgsConstructor
public class PerpetuallyGrantOffspringEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PerpetuallyGrantOffspringEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var grant = (PerpetuallyGrantOffspringEffect) effect;
        var located = subjectResolutionService.locatedCards(gameData, entry, effect, grant.cards());
        located.forEach(card -> grant(gameData, card.card(), grant.cost()));
        PerpetualChangeLog.log(gameLogService, subjectResolutionService, gameData, entry, effect, grant.cards(),
                located, " perpetually gains offspring " + grant.cost() + ".");
    }

    /**
     * Perpetually gives {@code card} offspring {@code cost}: the optional additional cost and the enters trigger that
     * reads it (CR 702.175a). With no kicker of its own the cost is its kicker, read by {@link GameData#kickerOf}; else
     * it is a single-payment additional mana cost, the trigger reading the payment of this instance only
     * (CR 702.175b): a payment is counted toward the earlier single-payment costs of that mana first.
     */
    static void grant(GameData gameData, Card card, String cost) {
        Condition paid;
        if (gameData.kickerOf(card) == null) {
            gameData.grantPerpetualAbility(card.getId(), StaticAbility.of(new KickerEffect(cost, false)));
            paid = new Kicked();
        } else {
            int instance = 1 + (int) Stream.concat(card.getCastingCosts().stream(),
                            gameData.perpetualStaticEffects(card.getId()).stream())
                    .filter(RepeatableAdditionalManaCost.class::isInstance)
                    .map(RepeatableAdditionalManaCost.class::cast)
                    .flatMap(repeatable -> repeatable.paymentOptions().stream())
                    .filter(option -> option.maxPayments() == 1 && option.manaCost().equals(cost))
                    .count();
            gameData.grantPerpetualAbility(card.getId(), new StaticAbility(
                    List.of(RepeatableAdditionalManaCost.singlePayment(List.of(cost))), AbilityZones.STACK));
            paid = new RepeatedAdditionalCostPaid(cost, instance);
        }
        gameData.grantPerpetualAbility(card.getId(), new TriggeredAbility(Triggers.enters(ObjectRelation.THIS),
                TriggerOptions.DEFAULT.withInterveningIf(paid), CreateTokenCopyOfTargetPermanentEffect.offspringCopy()));
    }
}
