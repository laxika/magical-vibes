package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import java.util.Set;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "WHO", collectorNumber = "119")
@CardRegistration(set = "WHO", collectorNumber = "405")
@CardRegistration(set = "WHO", collectorNumber = "724")
@CardRegistration(set = "WHO", collectorNumber = "996")
public class TheCyberController extends Card {

    public TheCyberController() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new MillEffect(new XValue(), Subjects.eachOpponent()),
                new PutCardsOntoBattlefieldEffect(
                        Subjects.cardsThisWay(StepKind.MILL, new CardTypePredicate(CardType.CREATURE)))
                        .underControlOf(Subjects.you())
                        .faceDown(2, 2, Set.of(CardType.ARTIFACT, CardType.CREATURE), Set.of(CardSubtype.CYBERMAN)));
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.otherCreaturesYouControl(),
                new PermanentIsArtifactPredicate()));
    }
}
