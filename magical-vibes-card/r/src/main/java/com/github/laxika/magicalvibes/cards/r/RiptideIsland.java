package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MOC", collectorNumber = "64")
public class RiptideIsland extends Card {

    public RiptideIsland() {
        CreateTokenEffect slivers = CreateTokenEffect.colorlessCreature("Sliver", 1, 1, CardSubtype.SLIVER)
                .withAmount(2);
        addTrigger(Triggers.planeswalkToThis(), slivers);
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), slivers);

        PermanentHasSubtypePredicate sliver = new PermanentHasSubtypePredicate(CardSubtype.SLIVER);
        PermanentCount sliverCount = new PermanentCount(sliver, CountScope.CONTROLLER);
        addTrigger(Triggers.chaosEnsues(), SequenceEffect.of(
                new GrantKeywordEffect(Keyword.HASTE, Subjects.permanentsYouControl(), sliver),
                BoostEffect.permanentsYouControl(sliverCount, sliverCount, sliver)));
    }
}
