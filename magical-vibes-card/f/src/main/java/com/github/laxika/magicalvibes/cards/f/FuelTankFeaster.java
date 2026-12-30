package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.filter.PermanentStatAmountPredicate.Stat;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyChangeCastCostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasGreatestAmongCardsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YDFT", collectorNumber = "17")
public class FuelTankFeaster extends Card {

    public FuelTankFeaster() {
        var creature = new CardTypePredicate(CardType.CREATURE);
        addTrigger(Triggers.precombatMainPhase(ActivePlayer.YOU),
                ChooseCardEffect.atRandom(Subjects.cardsInYourHand(new CardAllOfPredicate(List.of(creature,
                                new CardHasGreatestAmongCardsPredicate(Stat.MANA_VALUE, Subjects.cardsInYourHand(creature))))),
                        "a creature card with the greatest mana value among creature cards in your hand"),
                new PerpetuallyChangeCastCostEffect(Subjects.cardsThisWay(StepKind.CHOOSE), -1));
        addActivatedAbility(ManaAbilities.tapForAnyColor());
    }
}
