package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokensAttackingEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "TLA", collectorNumber = "100")
public class FireNavyTrebuchet extends Card {

    public FireNavyTrebuchet() {
        addTrigger(Triggers.youAttack(), new CreateTokensAttackingEffect(
                1,
                CreateTokenEffect.colorlessCreature("Ballistic Boulder", 2, 1, CardSubtype.CONSTRUCT)
                        .withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING).tappedAndAttacking(),
                true));
    }
}
