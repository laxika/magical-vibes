package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfCardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "TMT", collectorNumber = "60")
public class TheCloningOfShredder extends Card {

    public TheCloningOfShredder() {
        CreateTokenCopyOfTargetPermanentEffect tokenCopyEffect =
                CreateTokenCopyOfTargetPermanentEffect.ofTarget().except(CopyExceptions.withSubtypes(CardSubtype.MUTANT)
                        .alsoNotLegendary());
        addTrigger(Triggers.chapter(1), SequenceEffect.of(
                ExileCardsEffect.cardsWithSource(Subjects.targetCard(new CardTypePredicate(CardType.CREATURE),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD)),
                CreateTokenCopyOfCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE), tokenCopyEffect)));
        CardEffect copyExiledCard = SequenceEffect.of(
                ChooseCardEffect.oneOf(Subjects.exiledWithSourceMatching(new CardTypePredicate(CardType.CREATURE)),
                        "a creature card exiled with The Cloning of Shredder to copy"),
                CreateTokenCopyOfCardEffect.of(Subjects.cardsThisWay(StepKind.CHOOSE), tokenCopyEffect));
        addTrigger(Triggers.chapter(2), copyExiledCard);
        addTrigger(Triggers.chapter(3), copyExiledCard);
    }
}
