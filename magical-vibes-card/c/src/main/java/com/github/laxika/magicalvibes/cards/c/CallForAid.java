package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.effect.CantBeSacrificedEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreaturesCantAttackControllerUntilNextTurnEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

@CardRegistration(set = "LTC", collectorNumber = "113")
@CardRegistration(set = "LTC", collectorNumber = "432")
public class CallForAid extends Card {

    public CallForAid() {
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"));

        PermanentSubject gained = Subjects.thisWay(StepKind.GAIN_CONTROL);
        addSpellEffect(GainControlOfTargetEffect.of(Subjects.creaturesTargetPlayerControls(), Duration.UNTIL_END_OF_TURN));
        addSpellEffect(new UntapPermanentsEffect(gained));
        addSpellEffect(new GrantKeywordEffect(Keyword.HASTE, gained));
        addSpellEffect(new CreaturesCantAttackControllerUntilNextTurnEffect(Subjects.you(), Subjects.targetPlayer(),
                false, Duration.UNTIL_END_OF_TURN));
        addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBeSacrificedEffect(Subjects.you()), gained));
    }
}
