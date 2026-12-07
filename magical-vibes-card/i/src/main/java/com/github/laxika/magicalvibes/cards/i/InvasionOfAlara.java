package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.a.AwakenTheMaelstrom;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "MOM", collectorNumber = "230")
public class InvasionOfAlara extends Card {

    public InvasionOfAlara() {
        setBackFaceCard(new AwakenTheMaelstrom());
        CardPredicate qualifying = new CardAllOfPredicate(List.of(
                ExileCardsFromTopUntilEffect.NONLAND, new CardMaxManaValuePredicate(4)));
        // An uncast qualifying card not put into the hand stays in exile (ruling); only the others go to the bottom.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ExileCardsFromTopUntilEffect.untilMatching(Subjects.you(), qualifying, new Fixed(2)),
                CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE, qualifying)).withoutPayingItsManaCost(),
                ChooseCardEffect.exactly(Subjects.cardsThisWay(StepKind.EXILE, qualifying), 1,
                        "a card to put into your hand"),
                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.cardsThisWay(StepKind.EXILE,
                        new CardNotPredicate(qualifying))));
    }

    @Override
    public String getBackFaceClassName() {
        return "AwakenTheMaelstrom";
    }
}
