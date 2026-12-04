package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "M10", collectorNumber = "50")
@CardRegistration(set = "M12", collectorNumber = "51")
@CardRegistration(set = "M19", collectorNumber = "52")
@CardRegistration(set = "C18", collectorNumber = "87")
public class DjinnOfWishes extends Card {

    public DjinnOfWishes() {
        addStaticEffect(new EnterWithCountersEffect(CounterType.WISH, new Fixed(3)));
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}{U}{U}",
                List.of(
                        new RemoveCounterFromSourceCost(1, CounterType.WISH),
                        new RevealTopCardOfLibraryEffect(Subjects.you()),
                        CastCardEffect.play(Subjects.revealedThisWay()).withoutPayingItsManaCost(),
                        ExileGraveyardCardsEffect.cards(Subjects.revealedThisWay())
                ),
                "Reveal the top card of your library. You may play that card without paying its mana cost. If you don't, exile it."
        ));
    }
}
