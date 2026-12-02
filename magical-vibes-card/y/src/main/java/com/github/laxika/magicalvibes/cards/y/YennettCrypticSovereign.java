package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaValueParity;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardManaValueParityPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import static com.github.laxika.magicalvibes.model.effect.Subjects.revealedThisWay;
import static com.github.laxika.magicalvibes.model.effect.Subjects.you;

@CardRegistration(set = "CMM", collectorNumber = "363")
@CardRegistration(set = "CMM", collectorNumber = "596")
@CardRegistration(set = "C18", collectorNumber = "51")
public class YennettCrypticSovereign extends Card {

    public YennettCrypticSovereign() {
        addTrigger(Triggers.attacks(),
                new RevealTopCardOfLibraryEffect(you()),
                CastCardEffect.of(revealedThisWay(), new CardManaValueParityPredicate(ManaValueParity.ODD))
                        .withoutPayingItsManaCost(),
                new ConditionalEffect(new NotCondition(HappenedThisWay.cast()), new DrawCardEffect(1)));
    }
}
