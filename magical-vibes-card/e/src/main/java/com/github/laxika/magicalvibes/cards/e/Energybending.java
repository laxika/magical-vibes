package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantBasicLandTypeToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "TLA", collectorNumber = "2")
public class Energybending extends Card {

    public Energybending() {
        // "Lands you control gain all basic land types until end of turn": each type in addition to the land's
        // other types, with its intrinsic mana ability, over the lands found as the spell resolves (CR 611.2c).
        for (CardSubtype basicLandType : CardSubtype.basicLandTypes()) {
            addSpellEffect(GrantBasicLandTypeToTargetEffect.of(Subjects.landsYouControl(), basicLandType, false,
                    Duration.UNTIL_END_OF_TURN));
        }
        addSpellEffect(new DrawCardEffect());
    }
}
