package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.t.TempleOfCultivation;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnSourceTransformedFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LCI", collectorNumber = "204")
@CardRegistration(set = "LCI", collectorNumber = "318")
public class OjerKaslemDeepestGrowth extends Card {

    public OjerKaslemDeepestGrowth() {
        setBackFaceCard(new TempleOfCultivation());

        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                RevealTopCardOfLibraryEffect.topCards(Subjects.you(), new EventValue()),
                ChooseCardEffect.upToOneOfEach(Subjects.cardsThisWay(StepKind.REVEAL),
                        new ChooseCardEffect.Each(new CardTypePredicate(CardType.CREATURE), "a creature card"),
                        new ChooseCardEffect.Each(new CardTypePredicate(CardType.LAND), "a land card"))
                        .offeringEachOnce()
                        .pickingInSearchWindow("You may reveal a creature card from among them "
                                + "and put it onto the battlefield.",
                                "You may reveal a land card from among them and put it onto the battlefield."),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.theRest(StepKind.REVEAL)));
        addTrigger(Triggers.dies(ObjectRelation.THIS), new ReturnSourceTransformedFromGraveyardEffect(true, true));
    }

    @java.lang.Override
    public String getBackFaceClassName() {
        return "TempleOfCultivation";
    }
}
