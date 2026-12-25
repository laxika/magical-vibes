package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.LosesAllAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "DSC", collectorNumber = "361")
public class YouExistOnlyToAmuse extends Card {

    public YouExistOnlyToAmuse() {
        List<Ability> devilTokenEffects =
                List.of(new TriggeredAbility(Triggers.dies(ObjectRelation.THIS), DealDamageEffect.toAnyTarget(1)));
        CreateTokenEffect createDevils = new CreateTokenEffect(
                3, "Devil", 1, 1, CardColor.RED,
                List.of(CardSubtype.DEVIL), Set.of(), Set.of(), devilTokenEffects);

        Condition sixLands = Conditions.controlsAtLeast(6, new PermanentIsLandPredicate());
        addSpellEffect(ChooseOneEffect.oneOrMoreWhen(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Create three 1/1 red Devil creature tokens",
                        createDevils),
                new ChooseOneEffect.ChooseOneOption(
                        "Opposing creatures have base power and toughness 1/1 and lose all abilities until your next turn",
                        List.of(
                                new SetBasePowerToughnessEffect(1, 1, Subjects.creaturesYourOpponentsControl(),
                                        Duration.UNTIL_YOUR_NEXT_TURN),
                                new LosesAllAbilitiesEffect(Subjects.creaturesYourOpponentsControl(),
                                        Duration.UNTIL_YOUR_NEXT_TURN)))), sixLands));
    }
}
