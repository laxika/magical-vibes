package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "40K", collectorNumber = "71")
public class AspiringChampion extends Card {

    public AspiringChampion() {
        var creatureCard = new CardTypePredicate(CardType.CREATURE);
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                new SacrificeSelfEffect(),
                new ConditionalEffect(HappenedThisWay.sacrificed(), SequenceEffect.of(
                        new RevealCardsFromTopUntilEffect(creatureCard),
                        new PutCardsOntoBattlefieldEffect(Subjects.revealedThisWay(creatureCard)),
                        new ShuffleLibraryEffect(Subjects.you()),
                        new ConditionalEffect(HappenedThisWay.toA(StepKind.RETURN,
                                new PermanentHasSubtypePredicate(CardSubtype.DEMON)),
                                DealDamageEffect.to(Subjects.eachOpponent(), new SourcePower())
                                        .dealtBy(Subjects.returnedThisResolution())))));
    }
}
