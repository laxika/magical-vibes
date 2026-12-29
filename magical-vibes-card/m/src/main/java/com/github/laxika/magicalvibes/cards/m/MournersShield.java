package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithImprintedCardPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MRD", collectorNumber = "209")
public class MournersShield extends Card {

    public MournersShield() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                ExileCardsEffect.cards(Subjects.targetCard(null,
                        GraveyardSearchScope.ALL_GRAVEYARDS)).imprintingOnSource(),
                "Exile target card from a graveyard?"));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                ChooseDamageSourceEffect.matching(new PermanentSharesColorWithImprintedCardPredicate(), "sharing a color")
                        .andPrevent(PreventDamageEffect.toEveryone()),
                "Prevent all damage that would be dealt this turn by a source of your choice that shares a color with the exiled card."
        ));
    }
}
