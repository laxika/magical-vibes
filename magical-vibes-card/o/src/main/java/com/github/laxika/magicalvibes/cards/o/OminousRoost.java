package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CanBlockOnlyIfAttackerMatchesPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MID", collectorNumber = "65")
@CardRegistration(set = "DBL", collectorNumber = "65")
public class OminousRoost extends Card {

    public OminousRoost() {
        CreateTokenEffect birdToken = CreateTokenEffect.creature("Bird", 1, 1, CardColor.BLUE, CardSubtype.BIRD)
                .withKeywords(Keyword.FLYING)
                .withAbilities(List.of(
                        StaticAbility.of(new CanBlockOnlyIfAttackerMatchesPredicateEffect(
                        new PermanentHasKeywordPredicate(Keyword.FLYING), "creatures with flying"))));
        addTrigger(Triggers.enters(ObjectRelation.THIS), birdToken);
        addTrigger(Triggers.youCastSpell().castFrom(Zone.GRAVEYARD), birdToken);
    }
}
