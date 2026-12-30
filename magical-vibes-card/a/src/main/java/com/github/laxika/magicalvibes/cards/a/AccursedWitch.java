package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.i.InfectiousCurse;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.ModifyCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SOI", collectorNumber = "97")
@CardRegistration(set = "SIR", collectorNumber = "97")
public class AccursedWitch extends Card {

    public AccursedWitch() {
        setBackFaceCard(new InfectiousCurse());

        addStaticEffect(ModifyCostForTargetingEffect.spellsTargeting(
                TargetPredicates.permanents(new PermanentIsSourcePermanentPredicate()), -1,
                CostModificationScope.OPPONENT));
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        )).addTrigger(Triggers.dies(ObjectRelation.THIS),
                new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard()).underControlOf(Subjects.you()).enteringTransformed()
                        .attachedTo(Subjects.targetOpponent()));
    }

    @Override
    public String getBackFaceClassName() {
        return "InfectiousCurse";
    }
}
