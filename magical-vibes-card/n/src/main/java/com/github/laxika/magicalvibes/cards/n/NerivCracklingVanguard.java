package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.DistinctPermanentNamesCount;
import com.github.laxika.magicalvibes.model.condition.AttackedWithCommanderThisTurn;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardsToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "TDC", collectorNumber = "6")
public class NerivCracklingVanguard extends Card {

    public NerivCracklingVanguard() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Goblin", 1, 1, CardColor.RED, CardSubtype.GOBLIN).withAmount(2));

        addTrigger(Triggers.attacks(),
                new ExileTopCardsToSourceEffect(
                        new DistinctPermanentNamesCount(
                                new PermanentIsTokenPredicate(), CountScope.CONTROLLER),
                        false, false, Subjects.you()));

        addStaticEffect(new ConditionalEffect(
                        new AttackedWithCommanderThisTurn(),
                        new AllowCastFromCardsExiledWithSourceEffect(
                                false, null, false, false, 0, null,
                                false, false, false, true)));
    }
}
