package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.SkipNextUntapEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;


@CardRegistration(set = "HOU", collectorNumber = "37")
public class ImaginaryThreats extends Card {

    public ImaginaryThreats() {
        // Creatures target opponent controls attack this turn if able.
        // During that player's next untap step, creatures they control don't untap. The creatures
        // are matched at untap time, so ones that arrive after resolution are affected too.
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        )).addSpellEffect(new GrantStaticEffectToPlayerEffect(
                        new MustAttackEffect(Subjects.creaturesTargetPlayerControls()),
                        Subjects.targetPlayer(), Duration.UNTIL_END_OF_TURN))
                .addSpellEffect(new SkipNextUntapEffect(
                        Subjects.controlledBy(Subjects.targetPlayer(), new PermanentIsCreaturePredicate()),
                        1,
                        true));

        // Cycling {2} ({2}, Discard this card: Draw a card.) — discard cost is intrinsic.
        addCycling("{2}");
    }
}
