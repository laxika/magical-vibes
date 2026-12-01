package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.GrantAbilityToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ControllerExtraTurnEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "OHOP", collectorNumber = "28")
@CardRegistration(set = "OPCA", collectorNumber = "61")
public class Otaria extends Card {

    public Otaria() {
        addStaticEffect(GrantAbilityToGraveyardCardsEffect.flashback(
                Subjects.cardsInGraveyards(Subjects.eachPlayer(), CardPredicateUtils.instantOrSorcery())));
        addTrigger(Triggers.chaosEnsues(), new ControllerExtraTurnEffect(1));
    }
}
