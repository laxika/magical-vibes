package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantKeywordsToTriggeringCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "YOTJ", collectorNumber = "24")
public class NashiIllusionGadgeteer extends Card {

    public NashiIllusionGadgeteer() {
        addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(), UnlessPaysEffect.counterUnlessPays(2));

        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChooseCardEffect.oneOf(Subjects.cardsInYourGraveyard(null), "a card in your graveyard").secretly(),
                ConjureCardsEffect.secretDuplicateOf(Subjects.cardsThisWay(StepKind.CHOOSE),
                        ConjureDestination.intoHand()),
                PerpetuallyGrantKeywordsToTriggeringCardEffect.toCards(Subjects.cardsThisWay(StepKind.CONJURE,
                        new CardNotPredicate(new CardTypePredicate(CardType.LAND))), Keyword.FLASH));
    }
}
