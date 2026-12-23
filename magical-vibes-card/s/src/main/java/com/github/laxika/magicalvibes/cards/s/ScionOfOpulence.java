package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardMayPlayThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "VOC", collectorNumber = "28")
@CardRegistration(set = "VOC", collectorNumber = "66")
public class ScionOfOpulence extends Card {

    private static final CardEffect CREATE_TREASURE = CreateTokenEffect.ofTreasureToken(1);

    public ScionOfOpulence() {
        addTrigger(Triggers.dies(
                        new PermanentAllOfPredicate(List.of(Triggers.NONTOKEN, new PermanentHasSubtypePredicate(CardSubtype.VAMPIRE))),
                        ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL),
                CREATE_TREASURE);

        addActivatedAbility(new ActivatedAbility(
                false,
                "{R}",
                List.of(
                        SacrificePermanentCost.of(2, new PermanentIsArtifactPredicate()),
                        new ExileTopCardMayPlayThisTurnEffect(false)
                ),
                "{R}, Sacrifice two artifacts: Exile the top card of your library. You may play that card this turn."
        ));
    }
}
