package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.SourceHasSubtype;
import com.github.laxika.magicalvibes.model.effect.BecomeCreatureTypeWithBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;

import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;
import java.util.Set;

@CardRegistration(set = "EVE", collectorNumber = "139")
@CardRegistration(set = "PD2", collectorNumber = "5")
@CardRegistration(set = "DDL", collectorNumber = "3")
@CardRegistration(set = "MMA", collectorNumber = "189")
@CardRegistration(set = "2X2", collectorNumber = "213")
public class FigureOfDestiny extends Card {

    public FigureOfDestiny() {
        // {R/W}: This creature becomes a Kithkin Spirit with base power and toughness 2/2.
        addActivatedAbility(new ActivatedAbility(false, "{R/W}",
                List.of(BecomeCreatureTypeWithBasePowerToughnessEffect.settingCreatureTypes(2, 2, null,
                        CardSubtype.KITHKIN, CardSubtype.SPIRIT)),
                "{R/W}: This creature becomes a Kithkin Spirit with base power and toughness 2/2."));

        // {R/W}{R/W}{R/W}: If this creature is a Spirit, it becomes a Kithkin Spirit Warrior with base power and toughness 4/4.
        addActivatedAbility(new ActivatedAbility(false, "{R/W}{R/W}{R/W}",
                List.of(BecomeCreatureTypeWithBasePowerToughnessEffect.settingCreatureTypes(4, 4, CardSubtype.SPIRIT,
                        CardSubtype.KITHKIN, CardSubtype.SPIRIT, CardSubtype.WARRIOR)),
                "{R/W}{R/W}{R/W}: If this creature is a Spirit, it becomes a Kithkin Spirit Warrior with base power and toughness 4/4."));

        // {R/W}{R/W}{R/W}{R/W}{R/W}{R/W}: If this creature is a Warrior, it becomes a Kithkin Spirit Warrior Avatar
        // with base power and toughness 8/8, flying, and first strike.
        addActivatedAbility(new ActivatedAbility(false, "{R/W}{R/W}{R/W}{R/W}{R/W}{R/W}",
                List.of(new ConditionalEffect(new SourceHasSubtype(CardSubtype.WARRIOR), SequenceEffect.of(
                        BecomeCreatureTypeWithBasePowerToughnessEffect.settingCreatureTypes(8, 8, null,
                                CardSubtype.KITHKIN, CardSubtype.SPIRIT, CardSubtype.WARRIOR, CardSubtype.AVATAR),
                        new GrantKeywordEffect(Set.of(Keyword.FLYING, Keyword.FIRST_STRIKE), Subjects.source(),
                                Duration.PERMANENT)))),
                "{R/W}{R/W}{R/W}{R/W}{R/W}{R/W}: If this creature is a Warrior, it becomes a Kithkin Spirit Warrior Avatar with base power and toughness 8/8, flying, and first strike."));
    }
}
