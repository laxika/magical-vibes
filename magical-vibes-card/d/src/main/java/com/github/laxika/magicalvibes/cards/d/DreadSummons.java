package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.amount.XValue;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "C15", collectorNumber = "20")
@CardRegistration(set = "NCC", collectorNumber = "249")
@CardRegistration(set = "MIC", collectorNumber = "113")
@CardRegistration(set = "DRC", collectorNumber = "90")
@CardRegistration(set = "CMA", collectorNumber = "56")
public class DreadSummons extends Card {

    public DreadSummons() {
        CreateTokenEffect tappedZombie = new CreateTokenEffect(
                1, "Zombie", 2, 2, CardColor.BLACK, List.of(CardSubtype.ZOMBIE), Set.of(), Set.of(), true);
        addSpellEffect(new MillEffect(new XValue(), Subjects.eachPlayer()));
        addSpellEffect(tappedZombie.withAmount(
                AmountThisWay.milledIntoGraveyard(new CardTypePredicate(CardType.CREATURE))));
    }
}
