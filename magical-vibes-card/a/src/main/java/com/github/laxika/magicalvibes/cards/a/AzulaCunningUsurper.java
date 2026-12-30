package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaUntilEndOfCombatEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "TLA", collectorNumber = "208")
public class AzulaCunningUsurper extends Card {

    public AzulaCunningUsurper() {
        addTrigger(Triggers.attacks(), new AwardManaUntilEndOfCombatEffect(ManaColor.RED, 2));
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        ))
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(
                                                Subjects.targetPlayerDeclaredElsewhere(),
                                                new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                                                        new PermanentNotPredicate(new PermanentIsTokenPredicate())))),
                                        "a nontoken creature you control to exile")
                                .chosenBy(Subjects.targetPlayer()).toExile(),
                        new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)).withSource(),
                        ChooseCardEffect.oneOf(Subjects.cardsInGraveyards(Subjects.targetPlayerDeclaredElsewhere(),
                                        new CardNotPredicate(new CardTypePredicate(CardType.LAND))),
                                "a nonland card to exile").by(Subjects.targetPlayerDeclaredElsewhere()),
                        ExileCardsEffect.cardsWithSource(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addStaticEffect(new AllowCastFromCardsExiledWithSourceEffect(
                true, null, false, true, 0, null, false, false, false, false, true).mayOnlyCast());
    }
}
