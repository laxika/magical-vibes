package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "VOW", collectorNumber = "244")
@CardRegistration(set = "DBL", collectorNumber = "511")
public class OldRutstein extends Card {

    private static final CardTypePredicate LAND = new CardTypePredicate(CardType.LAND);
    private static final CardTypePredicate CREATURE = new CardTypePredicate(CardType.CREATURE);

    private static final SequenceEffect MILL_AND_CREATE_TOKENS = SequenceEffect.of(
            new MillEffect(1, Subjects.you()),
            new ConditionalEffect(HappenedThisWay.toACard(StepKind.MILL, LAND), CreateTokenEffect.ofTreasureToken(1)),
            new ConditionalEffect(HappenedThisWay.toACard(StepKind.MILL, CREATURE),
                    new CreateTokenEffect("Insect", 1, 1, CardColor.GREEN,
                            List.of(CardSubtype.INSECT), Set.of(), Set.of())),
            new ConditionalEffect(HappenedThisWay.toACard(StepKind.MILL, new CardAllOfPredicate(List.of(
                    new CardNotPredicate(CREATURE), new CardNotPredicate(LAND)))),
                    CreateTokenEffect.ofBloodToken(1)));

    public OldRutstein() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), MILL_AND_CREATE_TOKENS);
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), MILL_AND_CREATE_TOKENS);
    }
}
