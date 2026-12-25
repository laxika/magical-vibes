package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.SourceEnteredBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentControlledByPlayerToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBattlePredicate;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.DamagedPlayer;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MOM", collectorNumber = "258")
@CardRegistration(set = "MOM", collectorNumber = "319")
public class ZurgoAndOjutai extends Card {

    public ZurgoAndOjutai() {
        addStaticEffect(new ConditionalEffect(
                new SourceEnteredBattlefieldThisTurn(),
                new GrantKeywordEffect(Keyword.HEXPROOF, Subjects.source())));

        addTrigger(Triggers.creatureYouControlDealsCombatDamage()
                        .to(Recipient.playerOr(DamagedPlayer.ANY, new PermanentIsBattlePredicate())).byOneOrMore()
                        .withFilter(new PermanentHasSubtypePredicate(CardSubtype.DRAGON)),
                SequenceEffect.of(
                        LookAtTopCardsEffect.chooseOneToHandRestOnBottom(new Fixed(3)),
                        new MayEffect(
                                ReturnPermanentControlledByPlayerToHandEffect.choosingOneOf(Subjects.triggeringAll(),
                                        "one of those Dragons"),
                                "Return one of those Dragons to its owner's hand?")));
    }
}
