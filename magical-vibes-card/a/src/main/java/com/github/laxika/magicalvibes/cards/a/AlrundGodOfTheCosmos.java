package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.h.HakkaWhisperingRaven;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.ForetoldCardsInExile;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardHasCardTypeChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardTypeAtResolutionEffect;

@CardRegistration(set = "KHM", collectorNumber = "40")
@CardRegistration(set = "KHM", collectorNumber = "302")
public class AlrundGodOfTheCosmos extends Card {

    public AlrundGodOfTheCosmos() {
        setBackFaceCard(new HakkaWhisperingRaven());
        setModalDoubleFaced(true);

        var count = new Sum(
                new CardsInHand(CountScope.CONTROLLER),
                new ForetoldCardsInExile(CountScope.CONTROLLER));
        addStaticEffect(BoostEffect.self(count, count));
        CardHasCardTypeChosenThisResolutionPredicate ofChosenType = new CardHasCardTypeChosenThisResolutionPredicate();
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                new ChooseCardTypeAtResolutionEffect(),
                RevealTopCardOfLibraryEffect.topCards(Subjects.you(), new Fixed(2)),
                new PutCardsIntoHandEffect(Subjects.revealedThisWay(ofChosenType)),
                PutCardsIntoLibraryEffect.onBottom(Subjects.restRevealedThisWay(ofChosenType)));
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Alrund, God of the Cosmos", List.of())
                        .withManaCost("{3}{U}{U}"),
                new ChooseOneEffect.ChooseOneOption("Hakka, Whispering Raven", List.of())
                        .withManaCost("{1}{U}")
        )));
    }

    @Override
    public String getBackFaceClassName() {
        return "HakkaWhisperingRaven";
    }
}
