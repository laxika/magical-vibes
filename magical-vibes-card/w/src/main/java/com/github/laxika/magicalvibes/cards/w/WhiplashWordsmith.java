package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.v.ViciousVerse;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.NoncombatDamageDealtToOpponentsThisTurn;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.Set;

/** Whiplash Wordsmith // Vicious Verse (FRA 164). */
@CardRegistration(set = "FRA", collectorNumber = "164")
public class WhiplashWordsmith extends Card {

    public WhiplashWordsmith() {
        setBackFaceCard(new ViciousVerse());

        // This creature enters prepared.
        addStaticEffect(new BecomePreparedEffect());

        // As long as an opponent was dealt noncombat damage this turn, this creature has flying and haste.
        addStaticEffect(new ConditionalEffect(
                AmountComparison.atLeast(new NoncombatDamageDealtToOpponentsThisTurn(), 1),
                new GrantKeywordEffect(Set.of(Keyword.FLYING, Keyword.HASTE), Subjects.source())));
    }

    @Override
    public String getBackFaceClassName() {
        return "ViciousVerse";
    }
}
