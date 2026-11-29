package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "SOI", collectorNumber = "120")
public class LilianasIndignation extends Card {

    public LilianasIndignation() {
        // Mill X cards. Target player loses 2 life for each creature card put into your graveyard this way.
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"
        )).addSpellEffect(new MillEffect(new XValue(), Subjects.you()))
                .addSpellEffect(new LoseLifeEffect(new Scaled(
                        AmountThisWay.milledIntoGraveyard(new CardTypePredicate(CardType.CREATURE)), 2),
                        Subjects.targetPlayer()));
    }
}
