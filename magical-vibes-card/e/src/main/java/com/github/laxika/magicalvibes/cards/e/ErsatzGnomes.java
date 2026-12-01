package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "MIR", collectorNumber = "301")
public class ErsatzGnomes extends Card {

    public ErsatzGnomes() {
        // Indefinite; it carries onto the permanent a permanent spell becomes (CR 400.7a).
        addActivatedAbility(new ActivatedAbility(true, null, List.of(BecomeColorsEffect.colorless(Subjects.targetSpell(), Duration.PERMANENT)),
                "{T}: Target spell becomes colorless."));

        // {T}: Target permanent becomes colorless until end of turn.
        addActivatedAbility(new ActivatedAbility(true, null, List.of(BecomeColorsEffect.colorless(Subjects.target(), Duration.UNTIL_END_OF_TURN)),
                "{T}: Target permanent becomes colorless until end of turn."));
    }
}
