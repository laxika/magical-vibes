package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Max;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.SpellsCastThisTurn;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "OTJ", collectorNumber = "59")
public class OutlawStitcher extends Card {

    public OutlawStitcher() {
        var countersForSpellsAfterFirst = new Scaled(
                new Max(new Fixed(0),
                        new Sum(new SpellsCastThisTurn(CountScope.CONTROLLER), new Fixed(-1))), 2);
        var zombieRogue =
                CreateTokenEffect.creature("Zombie Rogue", 2, 2, List.of(CardColor.BLUE, CardColor.BLACK),
                        CardSubtype.ZOMBIE, CardSubtype.ROGUE);
        addTrigger(Triggers.enters(ObjectRelation.THIS), zombieRogue,
                new PutCountersEffect(Subjects.createdThisResolution(), CounterType.PLUS_ONE_PLUS_ONE, countersForSpellsAfterFirst));

        // Plot {4}{U}
        addCastingOption(new AlternateHandCast("{4}{U}"));
    }
}
