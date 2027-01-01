package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TDM", collectorNumber = "44")
public class EssenceAnchor extends Card {

    public EssenceAnchor() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), new SurveilEffect(1));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(CreateTokenEffect.creature("Zombie Druid", 2, 2, CardColor.BLACK,
                        CardSubtype.ZOMBIE, CardSubtype.DRUID)),
                "{T}: Create a 2/2 black Zombie Druid creature token. Activate only during your turn and only if a card left your graveyard this turn.",
                ActivationTimingRestriction.ONLY_DURING_YOUR_TURN
        ).withActivationCondition(
                Conditions.cardsLeftGraveyardThisTurnAtLeast(1),
                "Activate only if a card left your graveyard this turn"
        ));
    }
}
