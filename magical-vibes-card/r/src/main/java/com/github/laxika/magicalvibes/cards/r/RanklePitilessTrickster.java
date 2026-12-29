package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostCardEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "YOTJ", collectorNumber = "11")
public class RanklePitilessTrickster extends Card {

    public RanklePitilessTrickster() {
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(Conditions.controlsAtMost(0, new PermanentIsCreaturePredicate())),
                new GrantKeywordEffect(Set.of(Keyword.HASTE, Keyword.LIFELINK), Subjects.source())));

        addTrigger(Triggers.enters(ObjectRelation.THIS), UnlessPaysEffect.youMayPayLife(1, SequenceEffect.of(
                        new DiscardEffect(1, Subjects.eachPlayer()),
                        new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.eachPlayer()))).withPrompt("Pay 1 life to have each player discard a card and sacrifice a creature?"));

        addTrigger(Triggers.youDiscardCard(), PerpetuallyBoostCardEffect.toThisCard(1, 0));
        addTrigger(Triggers.opponentDiscardsCard(), PerpetuallyBoostCardEffect.toThisCard(1, 0));
    }
}
