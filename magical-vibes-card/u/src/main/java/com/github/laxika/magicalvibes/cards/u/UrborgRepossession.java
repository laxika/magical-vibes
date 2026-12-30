package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "DMU", collectorNumber = "114")
public class UrborgRepossession extends Card {

    public UrborgRepossession() {
        CardTypePredicate creature = new CardTypePredicate(CardType.CREATURE);
        CardIsPermanentPredicate permanent = new CardIsPermanentPredicate();

        addStaticEffect(new KickerEffect("{1}{G}"));

        addSpellEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(creature));
        addSpellEffect(new GainLifeEffect(2));

        addSpellEffect(new ConditionalEffect(
                new Kicked(), new PutCardsIntoHandEffect(Subjects.targetCard(permanent,
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD).otherThanEarlierTargets())));
    }
}
