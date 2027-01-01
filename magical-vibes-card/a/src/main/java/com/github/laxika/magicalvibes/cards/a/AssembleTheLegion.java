package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "GTC", collectorNumber = "142")
@CardRegistration(set = "PIO", collectorNumber = "204")
@CardRegistration(set = "RVR", collectorNumber = "163")
@CardRegistration(set = "PIP", collectorNumber = "210")
@CardRegistration(set = "PIP", collectorNumber = "474")
@CardRegistration(set = "PIP", collectorNumber = "738")
@CardRegistration(set = "PIP", collectorNumber = "1002")
@CardRegistration(set = "NCC", collectorNumber = "327")
@CardRegistration(set = "ONC", collectorNumber = "115")
public class AssembleTheLegion extends Card {

    public AssembleTheLegion() {
        // "Then" — the token count reads the muster counter this same trigger just added,
        // so both halves must resolve inside one stack entry.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), SequenceEffect.of(
                PutCountersEffect.onSelf(CounterType.MUSTER),
                CreateTokenEffect.creature("Soldier", 1, 1, List.of(CardColor.RED, CardColor.WHITE),
                        CardSubtype.SOLDIER)
                        .withAmount(new CountersOnSource(CounterType.MUSTER)).withKeywords(Keyword.HASTE)));
    }
}
