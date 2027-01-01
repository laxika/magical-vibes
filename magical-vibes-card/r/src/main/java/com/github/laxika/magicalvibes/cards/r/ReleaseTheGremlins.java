package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;


@CardRegistration(set = "AER", collectorNumber = "96")
public class ReleaseTheGremlins extends Card {

    public ReleaseTheGremlins() {
        targetExactlyX(new PermanentPredicateTargetFilter(
                new PermanentIsArtifactPredicate(),
                "Targets must be artifacts"
        ), 100).addSpellEffect(DestroyTargetPermanentEffect.eachTarget());
        addSpellEffect(CreateTokenEffect.creature("Gremlin", 2, 2, CardColor.RED, CardSubtype.GREMLIN)
                .withAmount(new XValue()));
    }
}
