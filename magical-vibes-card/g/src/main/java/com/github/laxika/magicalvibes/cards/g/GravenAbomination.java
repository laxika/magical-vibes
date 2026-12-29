package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "HOU", collectorNumber = "162")
public class GravenAbomination extends Card {

    public GravenAbomination() {
        // "Whenever this creature attacks, exile target card from defending player's graveyard."
        addTrigger(Triggers.attacks(),
                ExileCardsEffect.cards(Subjects.targetCard(null, GraveyardSearchScope.THAT_PLAYERS_GRAVEYARD)));
    }
}
