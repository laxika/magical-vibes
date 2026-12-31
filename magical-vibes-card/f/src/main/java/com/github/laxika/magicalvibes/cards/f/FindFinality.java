package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "GRN", collectorNumber = "225")
@CardRegistration(set = "RVR", collectorNumber = "245")
@CardRegistration(set = "M3C", collectorNumber = "261")
@CardRegistration(set = "C20", collectorNumber = "212")
@CardRegistration(set = "PIP", collectorNumber = "216")
@CardRegistration(set = "PIP", collectorNumber = "744")
public class FindFinality extends Card {

    public FindFinality() {
        CardEffect find = new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                new CardTypePredicate(CardType.CREATURE), GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2));
        List<CardEffect> finality = List.of(
                new MayEffect(
                        PutCountersEffect.onOneYouControl(CounterType.PLUS_ONE_PLUS_ONE, 2,
                                new PermanentIsCreaturePredicate(), "a creature you control"),
                        "Put two +1/+1 counters on a creature you control?"),
                BoostEffect.allCreatures(-4, -4));

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Find - Return up to two target creature cards from your graveyard to your hand",
                        find).withManaCost("{B/G}{B/G}"),
                new ChooseOneEffect.ChooseOneOption(
                        "Finality - Put two +1/+1 counters on a creature you control, then all creatures get -4/-4 until end of turn",
                        finality).withManaCost("{4}{B}{G}")
        )));
    }
}
