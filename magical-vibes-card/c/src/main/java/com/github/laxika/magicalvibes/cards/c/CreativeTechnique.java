package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.DemonstrateEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SOC", collectorNumber = "241")
@CardRegistration(set = "C21", collectorNumber = "49")
public class CreativeTechnique extends Card {

    public CreativeTechnique() {
        CardPredicate nonland = new CardNotPredicate(new CardTypePredicate(CardType.LAND));
        addSpellEffect(SequenceEffect.of(
                new ShuffleLibraryEffect(false),
                new RevealCardsFromTopUntilEffect(nonland),
                ExileGraveyardCardsEffect.cards(Subjects.revealedThisWay(nonland)),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.restRevealedThisWay(nonland)),
                CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE)).withoutPayingItsManaCost()));
        addTrigger(Triggers.youCastThisSpell(),
                new MayEffect(new DemonstrateEffect(), "Copy Creative Technique?"));
    }
}
