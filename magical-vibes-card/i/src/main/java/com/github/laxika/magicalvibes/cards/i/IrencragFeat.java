package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.SpellsCastThisTurn;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.SpellLimitScope;
import com.github.laxika.magicalvibes.model.effect.LimitSpellsPerTurnEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;

@CardRegistration(set = "ELD", collectorNumber = "127")
@CardRegistration(set = "ELD", collectorNumber = "362")
public class IrencragFeat extends Card {

    public IrencragFeat() {
        addSpellEffect(new AwardManaEffect(ManaColor.RED, 7));
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new LimitSpellsPerTurnEffect(
                new Sum(new SpellsCastThisTurn(CountScope.CONTROLLER), new Fixed(1)), SpellLimitScope.CONTROLLER)));
    }
}
