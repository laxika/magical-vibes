package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DIS", collectorNumber = "143")
@CardRegistration(set = "SLD", collectorNumber = "95")
@CardRegistration(set = "GK2", collectorNumber = "11")
public class Dovescape extends Card {

    public Dovescape() {
        addTrigger(Triggers.playerCastsSpell()
                        .withFilter(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE))),
                // Counter that spell. That player creates X Birds, X its mana value as it last existed on the stack: the
                // Birds come whether or not the spell is countered (CR 608.2h).
                CounterSpellEffect.triggeringSpell(),
                CreateTokenEffect.creature("Bird", 1, 1, List.of(CardColor.WHITE, CardColor.BLUE), CardSubtype.BIRD)
                        .withAmount(new TargetSpellManaValue()).withKeywords(Keyword.FLYING)
                        .forController(Subjects.triggeringPlayer()));
    }
}
