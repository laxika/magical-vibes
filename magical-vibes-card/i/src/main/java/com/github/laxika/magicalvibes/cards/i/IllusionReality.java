package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "APC", collectorNumber = "129")
@CardRegistration(set = "DMR", collectorNumber = "213")
public class IllusionReality extends Card {

    public IllusionReality() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Illusion — Target spell or permanent becomes the color of your choice until end of turn",
                        BecomeColorsEffect.chosenColor(Subjects.target(), Duration.UNTIL_END_OF_TURN).orTargetSpell()
                ).withManaCost("{U}"),
                new ChooseOneEffect.ChooseOneOption(
                        "Reality — Destroy target artifact",
                        new DestroyTargetPermanentEffect(),
                        TargetFilters.artifact()
                ).withManaCost("{2}{G}")
        )));
    }
}
