package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.Devotion;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "THS", collectorNumber = "75")
@CardRegistration(set = "PIO", collectorNumber = "289")
public class AbhorrentOverlord extends Card {

    public AbhorrentOverlord() {
        // When this creature enters, create Harpies equal to your black devotion.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Harpy", 1, 1, CardColor.BLACK, CardSubtype.HARPY)
                        .withAmount(new Devotion(ManaColor.BLACK)).withKeywords(Keyword.FLYING));
        // At the beginning of your upkeep, sacrifice a creature.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), new SacrificePermanentsEffect(
                1, new PermanentIsCreaturePredicate(), Subjects.you()));
    }
}
