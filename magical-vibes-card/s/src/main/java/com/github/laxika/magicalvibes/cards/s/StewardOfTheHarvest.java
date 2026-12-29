package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilitiesOfCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "TDC", collectorNumber = "48")
@CardRegistration(set = "TDC", collectorNumber = "88")
public class StewardOfTheHarvest extends Card {

    public StewardOfTheHarvest() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ExileCardsEffect.cardsWithSource(
                        Subjects.targetGraveyardCards(new CardTypePredicate(CardType.LAND),
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 3)));
        addStaticEffect(new GrantActivatedAbilitiesOfCardsExiledWithSourceEffect(
                CardType.LAND, Subjects.creaturesYouControl(), null));
    }
}
