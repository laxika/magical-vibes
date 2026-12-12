package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "FRA", collectorNumber = "73")
public class ArtifistAcumen extends Card {

    public ArtifistAcumen() {
        // Creatures you control gain first strike until end of turn.
        addSpellEffect(new GrantKeywordEffect(Keyword.FIRST_STRIKE, Subjects.creaturesYouControl()));
        // Draw a card.
        addSpellEffect(new DrawCardEffect(1));
    }
}
