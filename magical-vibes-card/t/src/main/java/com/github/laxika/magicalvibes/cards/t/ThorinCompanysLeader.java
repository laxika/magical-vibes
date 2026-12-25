package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBattlePredicate;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.DamagedPlayer;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "HOC", collectorNumber = "100")
public class ThorinCompanysLeader extends Card {

    public ThorinCompanysLeader() {
        addTrigger(Triggers.creatureYouControlDealsCombatDamage()
                        .to(Recipient.playerOr(DamagedPlayer.ANY, new PermanentIsBattlePredicate()))
                        .withFilter(new PermanentHasSubtypePredicate(CardSubtype.DWARF)),
                CreateTokenEffect.ofTreasureToken(2));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{10}",
                List.of(new GrantKeywordEffect(Keyword.DOUBLE_STRIKE, Subjects.creaturesYouControl())),
                "{10}: Creatures you control gain double strike until end of turn."
        ));
    }
}
