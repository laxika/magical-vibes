package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CantAttackEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerRestriction;
import com.github.laxika.magicalvibes.model.effect.PlayerRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "DSC", collectorNumber = "330")
public class ChooseYourChampion extends Card {

    public ChooseYourChampion() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "You must target an opponent."
        )).addSpellEffect(new ChoosePlayerEffect(Subjects.eachPlayer(), "a player")
                .chosenBy(Subjects.targetPlayer()));
        // "Only you and the chosen player can cast spells and attack with creatures": every other player can't. Neither
        // rule changes characteristics, so the attack one covers creatures those players control later (CR 611.2c).
        PlayerSubject others = Subjects.except(Subjects.eachPlayer(),
                Subjects.allOf(Subjects.you(), Subjects.playersThisWay(StepKind.CHOOSE)));
        addSpellEffect(new PlayerRestrictionEffect(others, PlayerRestriction.castingSpells(),
                Duration.UNTIL_YOUR_NEXT_TURN));
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilYourNextTurn(
                new CantAttackEffect(Subjects.controlledBy(others, new PermanentIsCreaturePredicate()))));
    }
}
