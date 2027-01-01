package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerGainsControlOfOwnedPermanentsMatchingEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "GRN", collectorNumber = "208")
@CardRegistration(set = "SCD", collectorNumber = "253")
public class TrostaniDiscordant extends Card {

    public TrostaniDiscordant() {
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.otherCreaturesYouControl()));
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Soldier", 1, 1, CardColor.WHITE, CardSubtype.SOLDIER).withAmount(2)
                        .withKeywords(Keyword.LIFELINK));
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                new EachPlayerGainsControlOfOwnedPermanentsMatchingEffect(
                        new PermanentIsCreaturePredicate()));
    }
}
