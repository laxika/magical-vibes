package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AnteTopCardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerMayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.SetLifeTotalEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerHasCardsInZoneAtLeastPredicate;

@CardRegistration(set = "4ED", collectorNumber = "267")
@CardRegistration(set = "LEG", collectorNumber = "200")
public class Rebirth extends Card {

    public Rebirth() {
        addSpellEffect(EachPlayerMayEffect.of(
                Subjects.matching(Subjects.eachPlayer(), new PlayerHasCardsInZoneAtLeastPredicate(Zone.LIBRARY, 1)),
                "Ante the top card of your library? If you do, your life total becomes 20.",
                players -> SequenceEffect.of(new AnteTopCardEffect(players), new SetLifeTotalEffect(20, players))));
    }
}
