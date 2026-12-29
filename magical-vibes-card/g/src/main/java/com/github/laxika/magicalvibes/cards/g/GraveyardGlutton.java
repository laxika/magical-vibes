package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

public class GraveyardGlutton extends Card {

    public GraveyardGlutton() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), exileFromGraveyard());
        addTrigger(Triggers.attacks(), exileFromGraveyard());
        addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(), UnlessPaysEffect.counterUnlessDiscards());
    }

    private static CardEffect exileFromGraveyard() {
        AmountThisWay creatureCards = AmountThisWay.exiledCards(new CardTypePredicate(CardType.CREATURE));
        return SequenceEffect.of(
                ExileCardsEffect.cards(Subjects.targetGraveyardCards(null, GraveyardSearchScope.ALL_GRAVEYARDS, 2)),
                new LoseLifeEffect(creatureCards, Subjects.eachOpponent()),
                new GainLifeEffect(creatureCards));
    }
}
