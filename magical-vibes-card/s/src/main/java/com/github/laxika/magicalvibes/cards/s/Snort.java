package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PlayerCanBeMadeToDiscardPredicate;

@CardRegistration(set = "FIC", collectorNumber = "58")
@CardRegistration(set = "FIC", collectorNumber = "120")
public class Snort extends Card {

    public Snort() {
        addSpellEffect(EachPlayerMayEffect.of(
                Subjects.matching(Subjects.eachPlayer(), new PlayerCanBeMadeToDiscardPredicate()),
                "Discard your hand and draw five cards?",
                players -> SequenceEffect.oneAction(new DiscardHandEffect(players), new DrawCardEffect(5, players))));
        addSpellEffect(DealDamageEffect.to(Subjects.except(Subjects.acceptedPlayers(), Subjects.you()), 5));
        addCastingOption(new FlashbackCast("{5}{R}"));
    }
}
