package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedControllerSpellCastTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FIC", collectorNumber = "26")
@CardRegistration(set = "FIC", collectorNumber = "194")
public class SummonGoodKingMogXII extends Card {

    public SummonGoodKingMogXII() {
        addTrigger(Triggers.chapter(1), new CreateTokenEffect(
                2, "Moogle", 1, 2, CardColor.WHITE, List.of(CardSubtype.MOOGLE),
                Set.of(Keyword.LIFELINK), Set.of()));

        PermanentPredicate nonSagaToken = new PermanentAllOfPredicate(List.of(
                new PermanentIsTokenPredicate(),
                new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.SAGA))
        ));
        addTrigger(Triggers.chapter(2), RegisterDelayedControllerSpellCastTriggerEffect.thisTurn(
                new CardNotPredicate(new CardTypePredicate(CardType.CREATURE)),
                List.of(ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.you(), nonSagaToken),
                                "a non-Saga token you control to copy"),
                        new CreateTokenCopyOfTargetPermanentEffect().withSubject(Subjects.thisWay(StepKind.CHOOSE)))));
        addTrigger(Triggers.chapter(3), RegisterDelayedControllerSpellCastTriggerEffect.thisTurn(
                new CardNotPredicate(new CardTypePredicate(CardType.CREATURE)),
                List.of(ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.you(), nonSagaToken),
                                "a non-Saga token you control to copy"),
                        new CreateTokenCopyOfTargetPermanentEffect().withSubject(Subjects.thisWay(StepKind.CHOOSE)))));

        PermanentPredicate otherMoogle = new PermanentAllOfPredicate(List.of(
                new PermanentHasSubtypePredicate(CardSubtype.MOOGLE),
                new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())
        ));
        addTrigger(Triggers.chapter(4),
                PutCountersEffect.onEachYouControl(CounterType.PLUS_ONE_PLUS_ONE, 2, otherMoogle));
    }
}
