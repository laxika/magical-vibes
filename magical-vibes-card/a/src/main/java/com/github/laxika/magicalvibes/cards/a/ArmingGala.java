package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostCardEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostCreatureCardsInGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "YSNC", collectorNumber = "16")
public class ArmingGala extends Card {

    public ArmingGala() {
        addTrigger(Triggers.endStep(ActivePlayer.YOU), SequenceEffect.of(
                new PerpetuallyBoostTargetCreatureEffect(Subjects.creaturesYouControl(), 1, 1),
                PerpetuallyBoostCardEffect.toCards(
                        Subjects.cardsInYourHand(new CardTypePredicate(CardType.CREATURE)), 1, 1),
                PerpetuallyBoostCardEffect.toCards(
                        Subjects.cardsInYourLibrary(new CardTypePredicate(CardType.CREATURE)), 1, 1),
                new PerpetuallyBoostCreatureCardsInGraveyardEffect(1, 1)));
    }
}
