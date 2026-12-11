package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ChooseOptionEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "MOC", collectorNumber = "63")
public class ThePit extends Card {

    static final String ANGEL = "Angel";
    static final String DEMON = "Demon";

    public ThePit() {
        CreateTokenEffect angel = new CreateTokenEffect(
                "Angel", 3, 3, CardColor.WHITE, List.of(CardSubtype.ANGEL),
                Set.of(Keyword.FLYING), Set.of());

        List<Ability> demonEffects = List.of(new TriggeredAbility(Triggers.upkeep(ActivePlayer.YOU),
                SequenceEffect.of(
                        new SacrificePermanentsEffect(1, new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentNotPredicate(new PermanentIsSourceCardPredicate()))), Subjects.you()),
                        new ConditionalEffect(new NotCondition(HappenedThisWay.sacrificed()),
                                DealDamageEffect.to(Subjects.you(), 6)))));
        CreateTokenEffect demon = new CreateTokenEffect(
                1, "Demon", 6, 6, CardColor.BLACK, List.of(CardSubtype.DEMON),
                Set.of(Keyword.FLYING, Keyword.TRAMPLE), Set.of(), demonEffects);

        addTrigger(Triggers.planeswalkToThis(),
                ChooseOptionEffect.each(Subjects.eachPlayer(), ANGEL, DEMON).startingWithYou(),
                SequenceEffect.simultaneous(
                        angel.forController(Subjects.playersWhoChose(ANGEL)),
                        demon.forController(Subjects.playersWhoChose(DEMON))));
        addTrigger(Triggers.chaosEnsues(),
                new SacrificePermanentsEffect(1, new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentNotPredicate(new PermanentIsArtifactPredicate()))),
                        Subjects.eachPlayer()));
    }
}
