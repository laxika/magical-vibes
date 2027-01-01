package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.NoteAmountEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardStatAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "MKC", collectorNumber = "41")
@CardRegistration(set = "MKC", collectorNumber = "351")
public class Counterpoint extends Card {

    private static final CardPredicate CASTABLE = new CardAnyOfPredicate(List.of(
            new CardTypePredicate(CardType.CREATURE),
            new CardTypePredicate(CardType.INSTANT),
            new CardTypePredicate(CardType.SORCERY),
            new CardTypePredicate(CardType.PLANESWALKER)));

    public Counterpoint() {
        // That spell's mana value, also when it can't be countered.
        addSpellEffect(new NoteAmountEffect(new TargetSpellManaValue()));
        addSpellEffect(new CounterSpellEffect());
        addSpellEffect(new CastCardEffect(
                new CardAllOfPredicate(List.of(
                        new CardNotPredicate(new CardTypePredicate(CardType.LAND)),
                        CASTABLE,
                        CardStatAmountPredicate.manaValueAtMost(AmountThisWay.noted()))),
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD,
                new CardAnyOfPredicate(List.of()),
                true,
                true));
    }
}
