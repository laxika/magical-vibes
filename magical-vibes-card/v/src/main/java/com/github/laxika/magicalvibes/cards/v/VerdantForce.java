package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "10E", collectorNumber = "307")
@CardRegistration(set = "DOM", collectorNumber = "187")
@CardRegistration(set = "9ED", collectorNumber = "278")
@CardRegistration(set = "TMP", collectorNumber = "263")
@CardRegistration(set = "TPR", collectorNumber = "202")
@CardRegistration(set = "DPA", collectorNumber = "87")
@CardRegistration(set = "PD3", collectorNumber = "8")
@CardRegistration(set = "HOP", collectorNumber = "81")
@CardRegistration(set = "C15", collectorNumber = "207")
@CardRegistration(set = "SCD", collectorNumber = "214")
@CardRegistration(set = "CMA", collectorNumber = "161")
public class VerdantForce extends Card {

    public VerdantForce() {
        addTrigger(Triggers.upkeep(ActivePlayer.ANY),
                CreateTokenEffect.creature("Saproling", 1, 1, CardColor.GREEN, CardSubtype.SAPROLING));
    }
}
