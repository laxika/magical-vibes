package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.k.KrothussLordOfTheDeep;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMinManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "VOW", collectorNumber = "246")
@CardRegistration(set = "DBL", collectorNumber = "513")
public class RunoStromkirk extends Card {

    public RunoStromkirk() {
        setBackFaceCard(new KrothussLordOfTheDeep());

        addTrigger(Triggers.enters(ObjectRelation.THIS),
                PutCardsIntoLibraryEffect.onTop(Subjects.targetGraveyardCards(new CardTypePredicate(CardType.CREATURE),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1)));
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), SequenceEffect.of(
                LookAtTopCardsOfTargetLibraryEffect.lookingAt(1, Subjects.you()),
                new ConditionalEffect(Conditions.cardsInLibraryAtLeast(1),
                        new MayEffect(new RevealTopCardOfLibraryEffect(Subjects.you()), "Reveal the top card of your library?")),
                new ConditionalEffect(HappenedThisWay.toACard(StepKind.REVEAL, new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardMinManaValuePredicate(6)))),
                        new TransformSelfEffect())));
    }

    @Override
    public String getBackFaceClassName() {
        return "KrothussLordOfTheDeep";
    }
}
