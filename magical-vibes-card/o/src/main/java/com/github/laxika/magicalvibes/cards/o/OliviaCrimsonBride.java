package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerControlsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "VOW", collectorNumber = "245")
@CardRegistration(set = "DBL", collectorNumber = "512")
public class OliviaCrimsonBride extends Card {

    public OliviaCrimsonBride() {
        addTrigger(Triggers.attacks(),
                PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE))
                        .enteringTappedAndAttacking(),
                new GrantEffectToTargetEffect(
                        new TriggeredAbility(
                                Triggers.sourceState(new PermanentNotPredicate(
                                        new PermanentControllerControlsPermanentPredicate(
                                                new PermanentAllOfPredicate(List.of(
                                                        new PermanentHasSubtypePredicate(CardSubtype.VAMPIRE),
                                                        new PermanentHasSupertypePredicate(CardSupertype.LEGENDARY)))))),
                                new ExileTargetPermanentEffect(Subjects.source())),
                        Duration.PERMANENT,
                        false,
                        Subjects.returned()));
    }
}
