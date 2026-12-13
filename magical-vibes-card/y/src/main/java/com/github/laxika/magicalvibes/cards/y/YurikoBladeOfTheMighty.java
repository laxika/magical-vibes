package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.AttacksAlone;
import com.github.laxika.magicalvibes.model.condition.AttacksPlayerAlone;
import com.github.laxika.magicalvibes.model.condition.DuringCombat;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentsCantCastOrActivateDuringYourTurnEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerRestriction;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

/**
 * Yuriko, Blade of the Mighty — "During combat, players can't cast spells or activate abilities that
 * aren't mana abilities. Whenever a creature you control attacks a player alone, it gains double strike
 * until end of turn."
 */
@CardRegistration(set = "FRA", collectorNumber = "210")
public class YurikoBladeOfTheMighty extends Card {

    public YurikoBladeOfTheMighty() {
        addStaticEffect(new OpponentsCantCastOrActivateDuringYourTurnEffect(Subjects.eachPlayer(),
                PlayerRestriction.castingSpells(), PlayerRestriction.activatingNonManaAbilities(),
                new DuringCombat()));
        // "Attacks alone" (CR 506.5) is part of the trigger event: the sole declared attacker, attacking a player.
        addTrigger(Triggers.creatureYouControlAttacks(),
                TriggerOptions.DEFAULT.withEventCondition(new AllOf(List.of(new AttacksAlone(), new AttacksPlayerAlone()))),
                new GrantKeywordEffect(Keyword.DOUBLE_STRIKE, Subjects.triggering()));
    }
}
