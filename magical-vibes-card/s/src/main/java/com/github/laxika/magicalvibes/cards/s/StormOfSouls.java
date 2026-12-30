package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "BLC", collectorNumber = "156")
@CardRegistration(set = "VOC", collectorNumber = "9")
@CardRegistration(set = "VOC", collectorNumber = "47")
public class StormOfSouls extends Card {

    public StormOfSouls() {
        addSpellEffect(PutCardsOntoBattlefieldEffect.allFromYourGraveyard(new CardTypePredicate(CardType.CREATURE))
                .enteringWith(
                        new GrantSubtypeEffect(CardSubtype.SPIRIT, Subjects.target()),
                        new GrantKeywordEffect(Keyword.FLYING, Subjects.target(), Duration.PERMANENT),
                        SetBasePowerToughnessEffect.indefinitely(1, 1)));
        addSpellEffect(new ExileSpellEffect());
    }
}
