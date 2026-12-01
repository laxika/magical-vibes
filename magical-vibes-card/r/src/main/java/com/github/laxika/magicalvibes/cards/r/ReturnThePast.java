package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.GrantAbilityToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;


@CardRegistration(set = "WHO", collectorNumber = "92")
@CardRegistration(set = "WHO", collectorNumber = "388")
@CardRegistration(set = "WHO", collectorNumber = "697")
@CardRegistration(set = "WHO", collectorNumber = "979")
public class ReturnThePast extends Card {

    public ReturnThePast() {
        addStaticEffect(new ConditionalEffect(new ControllerTurn(),
                GrantAbilityToGraveyardCardsEffect.flashback(Subjects.cardsInYourGraveyard(
                        CardPredicateUtils.instantOrSorcery()))));
    }
}
