package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "M12", collectorNumber = "59")
@CardRegistration(set = "C13", collectorNumber = "48")
@CardRegistration(set = "C15", collectorNumber = "95")
@CardRegistration(set = "SLD", collectorNumber = "2515")
public class JacesArchivist extends Card {

    public JacesArchivist() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{U}",
                List.of(new DiscardHandEffect(Subjects.eachPlayer()),
                        new DrawCardEffect(AmountThisWay.greatestDiscardedByAPlayer(), Subjects.eachPlayer())),
                "{U}, {T}: Each player discards their hand, then draws cards equal to the greatest number of cards a player discarded this way."
        ));
    }
}
