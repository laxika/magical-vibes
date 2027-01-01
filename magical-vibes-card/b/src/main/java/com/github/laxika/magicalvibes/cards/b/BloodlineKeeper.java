package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.l.LordOfLineage;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;

import java.util.List;

@CardRegistration(set = "ISD", collectorNumber = "90")
@CardRegistration(set = "INR", collectorNumber = "98")
@CardRegistration(set = "INR", collectorNumber = "327")
@CardRegistration(set = "INR", collectorNumber = "461")
@CardRegistration(set = "SLD", collectorNumber = "1157")
@CardRegistration(set = "SLD", collectorNumber = "1210")
@CardRegistration(set = "V17", collectorNumber = "4")
@CardRegistration(set = "SIS", collectorNumber = "27")
public class BloodlineKeeper extends Card {

    public BloodlineKeeper() {
        setBackFaceCard(new LordOfLineage());

        // {T}: Create a 2/2 black Vampire creature token with flying.
        addActivatedAbility(new ActivatedAbility(
                true, null,
                List.of(CreateTokenEffect.creature("Vampire", 2, 2, CardColor.BLACK, CardSubtype.VAMPIRE)
                        .withKeywords(Keyword.FLYING)),
                "{T}: Create a 2/2 black Vampire creature token with flying."
        ));

        // {B}: Transform Bloodline Keeper. Activate only if you control five or more Vampires.
        addActivatedAbility(new ActivatedAbility(
                false, "{B}",
                List.of(new TransformSelfEffect()),
                "{B}: Transform Bloodline Keeper. Activate only if you control five or more Vampires.",
                CardSubtype.VAMPIRE, 5
        ));
    }

    @Override
    public String getBackFaceClassName() {
        return "LordOfLineage";
    }
}
