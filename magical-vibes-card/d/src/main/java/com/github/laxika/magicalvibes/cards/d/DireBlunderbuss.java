package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

/** Back face of {@link DireFlail}. */
public class DireBlunderbuss extends Card {

    public DireBlunderbuss() {
        addStaticEffect(new StaticBoostEffect(3, 0, Subjects.attachedCreature()));
        // "An artifact other than Dire Blunderbuss": the artifacts you control but the Equipment granting the ability.
        addStaticEffect(new GrantTriggeredAbilityEffect(
                new TriggeredAbility(Triggers.attacks(),
                new MayEffect(
                        SequenceEffect.of(
                                ChoosePermanentsEffect.exactly(1, Subjects.except(
                                                Subjects.controlledBy(Subjects.you(), new PermanentIsArtifactPredicate()),
                                                Subjects.granter()),
                                        "an artifact other than Dire Blunderbuss").toSacrifice(),
                                new SacrificeSelfEffect(Subjects.thisWay(StepKind.CHOOSE)),
                                new ConditionalEffect(HappenedThisWay.sacrificed(),
                                        new QueueReflexiveAbilityEffect(
                                                DealDamageEffect.toTargetCreature(new SourcePower())))),
                        "Sacrifice an artifact other than Dire Blunderbuss?")),
                Subjects.attachedCreature()));
        addActivatedAbility(new EquipActivatedAbility("{1}"));
    }
}
