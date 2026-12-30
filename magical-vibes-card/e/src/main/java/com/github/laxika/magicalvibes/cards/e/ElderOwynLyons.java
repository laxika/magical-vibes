package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "PIP", collectorNumber = "103")
@CardRegistration(set = "PIP", collectorNumber = "631")
public class ElderOwynLyons extends Card {

    public ElderOwynLyons() {
        addStaticEffect(new GrantTriggeredAbilityEffect(
                new TriggeredAbility(Triggers.becomesTargetOfOpponentSpellOrAbility(),
                UnlessPaysEffect.counterUnlessPays(1)),
                Subjects.permanentsYouControl(),
                new PermanentIsArtifactPredicate()));

        PutCardsIntoHandEffect returnArtifact = PutCardsIntoHandEffect.targetFromYourGraveyard(
                new CardTypePredicate(CardType.ARTIFACT));
        addTrigger(Triggers.enters(ObjectRelation.THIS), returnArtifact);
        addTrigger(Triggers.dies(ObjectRelation.THIS), returnArtifact);
    }
}
