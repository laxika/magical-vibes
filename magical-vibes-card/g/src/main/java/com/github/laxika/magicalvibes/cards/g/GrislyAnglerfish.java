package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

/**
 * Grisly Anglerfish — back face of Grizzled Angler.
 * {6}: Creatures your opponents control attack this turn if able.
 */
public class GrislyAnglerfish extends Card {

    public GrislyAnglerfish() {

        // {6}: Creatures your opponents control attack this turn if able.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{6}",
                List.of(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                        new MustAttackEffect(Subjects.creaturesYourOpponentsControl()))),
                "{6}: Creatures your opponents control attack this turn if able."
        ));
    }
}
