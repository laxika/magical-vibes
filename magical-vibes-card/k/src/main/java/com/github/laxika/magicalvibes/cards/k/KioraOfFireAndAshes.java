package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "247")
public class KioraOfFireAndAshes extends Card {

    public KioraOfFireAndAshes() {
        // When Kiora enters, create a 5/5 red Dragon creature token with flying.
        addTrigger(Triggers.enters(ObjectRelation.THIS), dragon());

        // {8}: Create a 5/5 red Dragon creature token with flying.
        addActivatedAbility(new ActivatedAbility(false, "{8}", List.of(dragon()),
                "{8}: Create a 5/5 red Dragon creature token with flying."));
    }

    private static CreateTokenEffect dragon() {
        return new CreateTokenEffect("Dragon", 5, 5, CardColor.RED, List.of(CardSubtype.DRAGON),
                Set.of(Keyword.FLYING), Set.of());
    }
}
