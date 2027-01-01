package com.github.laxika.magicalvibes.cards.q;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FIN", collectorNumber = "149")
@CardRegistration(set = "FIN", collectorNumber = "464")
public class QueenBrahne extends Card {

    public QueenBrahne() {
        // Prowess is applied by the engine from the Scryfall keyword, so no explicit boost trigger is added here.
        addTrigger(Triggers.attacks(), CreateTokenEffect.creature("Wizard", 0, 1, CardColor.BLACK, CardSubtype.WIZARD)
                .withAbilities(List.of(
                        new TriggeredAbility(Triggers.youCastSpell()
                                        .withFilter(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE))),
                                DealDamageEffect.to(Subjects.eachOpponent(), 1)))));
    }
}
