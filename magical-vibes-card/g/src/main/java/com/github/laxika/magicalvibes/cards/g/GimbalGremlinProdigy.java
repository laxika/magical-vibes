package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.DistinctPermanentNamesCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateXTokenWithXCountersEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MOC", collectorNumber = "3")
@CardRegistration(set = "MOC", collectorNumber = "91")
@CardRegistration(set = "MOC", collectorNumber = "136")
public class GimbalGremlinProdigy extends Card {

    public GimbalGremlinProdigy() {
        addStaticEffect(new GrantKeywordEffect(
                Keyword.TRAMPLE,
                Subjects.creaturesYouControl(),
                new PermanentIsArtifactPredicate()));

        PermanentAllOfPredicate artifactToken = new PermanentAllOfPredicate(List.of(
                new PermanentIsArtifactPredicate(),
                new PermanentIsTokenPredicate()));
        CreateTokenEffect gremlinToken =
                CreateTokenEffect.creature("Gremlin Token", 0, 0, CardColor.RED, CardSubtype.GREMLIN)
                        .withTypes(CardType.ARTIFACT);

        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                new CreateXTokenWithXCountersEffect(
                        gremlinToken,
                        new DistinctPermanentNamesCount(artifactToken, CountScope.CONTROLLER),
                        CounterType.PLUS_ONE_PLUS_ONE));
    }
}
