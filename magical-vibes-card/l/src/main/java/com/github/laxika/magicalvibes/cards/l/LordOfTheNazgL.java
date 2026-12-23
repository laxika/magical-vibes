package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanentCount;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromPermanentsMatchingEffect;
import com.github.laxika.magicalvibes.model.effect.SetAllOwnCreaturesBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsRingBearerPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "LTC", collectorNumber = "60")
@CardRegistration(set = "LTC", collectorNumber = "142")
@CardRegistration(set = "LTC", collectorNumber = "467")
public class LordOfTheNazgL extends Card {

    public LordOfTheNazgL() {
        PermanentHasSubtypePredicate wraiths = new PermanentHasSubtypePredicate(CardSubtype.WRAITH);

        // Wraiths you control have protection from Ring-bearers.
        addStaticEffect(new GrantEffectEffect(
                new ProtectionFromPermanentsMatchingEffect(new PermanentIsRingBearerPredicate()), Subjects.permanentsYouControl(), wraiths));

        // Whenever you cast an instant or sorcery spell, create a 3/3 black Wraith creature token
        // with menace. Then if you control nine or more Wraiths, set their base P/T to 9/9 until
        // end of turn.
        addTrigger(Triggers.youCastSpell()
                        .withFilter(new CardAnyOfPredicate(List.of(
                                new CardTypePredicate(CardType.INSTANT),
                                new CardTypePredicate(CardType.SORCERY)))),
                new CreateTokenEffect("Wraith", 3, 3, CardColor.BLACK,
                        List.of(CardSubtype.WRAITH), Set.of(Keyword.MENACE), Set.of()),
                new ConditionalEffect(
                        new ControlsPermanentCount(9, wraiths),
                        SetAllOwnCreaturesBasePowerToughnessEffect.permanentsYouControl(9, 9, wraiths)));
    }
}
