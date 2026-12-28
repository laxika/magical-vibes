package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsFaceDownPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRF", collectorNumber = "145")
@CardRegistration(set = "PIO", collectorNumber = "200")
@CardRegistration(set = "DSC", collectorNumber = "204")
@CardRegistration(set = "MKC", collectorNumber = "194")
public class WhisperwoodElemental extends Card {

    public WhisperwoodElemental() {
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                PutCardsOntoBattlefieldEffect.topCardOfYourLibrary().manifested());
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new SacrificeSelfCost(),
                        GrantEffectToTargetEffect.untilEndOfTurn(
                                new TriggeredAbility(Triggers.dies(ObjectRelation.THIS),
                                PutCardsOntoBattlefieldEffect.topCardOfYourLibrary().manifested()),
                                Subjects.narrowed(Subjects.creaturesYouControl(), new PermanentAllOfPredicate(List.of(
                                        new PermanentNotPredicate(new PermanentIsFaceDownPredicate()),
                                        new PermanentNotPredicate(new PermanentIsTokenPredicate())))))),
                "Sacrifice this creature: Until end of turn, face-up nontoken creatures you control gain "
                        + "\"When this creature dies, manifest the top card of your library.\""
        ));
    }
}
