package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtRandomEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ELD", collectorNumber = "198")
@CardRegistration(set = "ELD", collectorNumber = "382")
@CardRegistration(set = "OTP", collectorNumber = "51")
public class OutlawsMerriment extends Card {

    public OutlawsMerriment() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), new ChooseOneAtRandomEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Human Warrior",
                        token("Human Warrior", 3, 1, CardSubtype.WARRIOR, List.of(), Keyword.TRAMPLE,
                                Keyword.HASTE)),
                new ChooseOneEffect.ChooseOneOption("Human Cleric",
                        token("Human Cleric", 2, 1, CardSubtype.CLERIC, List.of(), Keyword.LIFELINK,
                                Keyword.HASTE)),
                new ChooseOneEffect.ChooseOneOption("Human Rogue",
                        token("Human Rogue", 1, 2, CardSubtype.ROGUE,
                                List.of(new TriggeredAbility(Triggers.enters(ObjectRelation.THIS),
                                        DealDamageEffect.toAnyTarget(1))), Keyword.HASTE)))));
    }

    private static CreateTokenEffect token(String name, int power, int toughness, CardSubtype role,
                                           List<Ability> abilities, Keyword... keywords) {
        return CreateTokenEffect.creature(name, power, toughness, List.of(CardColor.RED, CardColor.WHITE),
                CardSubtype.HUMAN, role).withKeywords(keywords).withAbilities(abilities);
    }
}
