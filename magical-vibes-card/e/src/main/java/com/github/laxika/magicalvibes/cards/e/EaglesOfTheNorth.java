package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "HOC", collectorNumber = "164")
public class EaglesOfTheNorth extends Card {

    public EaglesOfTheNorth() {
        // When this creature enters, creatures you control get +1/+0 and gain first strike until end of turn.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                BoostEffect.creaturesYouControl(1, 0),
                new GrantKeywordEffect(Keyword.FIRST_STRIKE, Subjects.creaturesYouControl()));

        // Plainscycling {1}
        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(false, "{1}",
                List.of(new SearchLibraryEffect(new CardSubtypePredicate(CardSubtype.PLAINS))),
                "Plainscycling {1} ({1}, Discard this card: Search your library for a Plains card, "
                        + "reveal it, put it into your hand, then shuffle.)"));
    }
}
