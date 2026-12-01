package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.GrantAbilityToGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "2X2", collectorNumber = "103")
@CardRegistration(set = "C19", collectorNumber = "23")
public class BackdraftHellkite extends Card {

    public BackdraftHellkite() {
        addTrigger(Triggers.attacks(), GrantAbilityToGraveyardCardsEffect.flashback(
                Subjects.cardsInYourGraveyard(CardPredicateUtils.instantOrSorcery())));
    }
}
