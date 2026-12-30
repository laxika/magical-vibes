package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ONS", collectorNumber = "126")
public class AphettoVulture extends Card {

    public AphettoVulture() {
        addTrigger(Triggers.dies(ObjectRelation.THIS), new MayEffect(PutCardsIntoLibraryEffect.onTop(
                Subjects.targetCard(
                        new CardSubtypePredicate(CardSubtype.ZOMBIE),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD)),
                                "Put the targeted Zombie card on top of its owner's library?"));
    }
}
