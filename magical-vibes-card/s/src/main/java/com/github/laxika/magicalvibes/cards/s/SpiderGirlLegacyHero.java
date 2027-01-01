package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SPM", collectorNumber = "149")
@CardRegistration(set = "OM1", collectorNumber = "139")
public class SpiderGirlLegacyHero extends Card {

    public SpiderGirlLegacyHero() {
        // During your turn, Spider-Girl has flying.
        addStaticEffect(new ConditionalEffect(new ControllerTurn(),
                new GrantKeywordEffect(Keyword.FLYING, Subjects.source())));

        // When Spider-Girl leaves the battlefield, create a 1/1 green and white Human Citizen creature token.
        addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS),
                CreateTokenEffect.creature("Human Citizen", 1, 1, List.of(CardColor.GREEN, CardColor.WHITE),
                        CardSubtype.HUMAN, CardSubtype.CITIZEN));
    }
}
