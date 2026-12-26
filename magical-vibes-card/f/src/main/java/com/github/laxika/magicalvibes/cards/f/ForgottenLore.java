package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "ICE", collectorNumber = "237")
@CardRegistration(set = "ME2", collectorNumber = "164")
public class ForgottenLore extends Card {

    public ForgottenLore() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "You must target an opponent."
        ))
                // Each choice adds to the ones before it, so a card already chosen for this spell is no option.
                .addSpellEffect(RepeatEffect.addingUp(new Fixed(1), StepKind.CHOOSE,
                        RepeatEffect.youMayPayToRepeat("{G}", ChooseCardEffect.oneOf(
                                        Subjects.except(Subjects.cardsInGraveyards(Subjects.you(), null),
                                                Subjects.cardsThisWay(StepKind.CHOOSE)), "a card in your opponent's graveyard")
                                .by(Subjects.targetPlayerDeclaredElsewhere()))))
                .addSpellEffect(new PutCardsIntoHandEffect(Subjects.lastOf(Subjects.cardsThisWay(StepKind.CHOOSE))));
    }
}
