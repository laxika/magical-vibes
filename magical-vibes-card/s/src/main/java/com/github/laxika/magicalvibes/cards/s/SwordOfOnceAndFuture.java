package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CastCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "MOM", collectorNumber = "265")
@CardRegistration(set = "MOM", collectorNumber = "375")
public class SwordOfOnceAndFuture extends Card {

    private static final CardMaxManaValuePredicate MAX_MANA_VALUE_TWO = new CardMaxManaValuePredicate(2);

    private static final CardAnyOfPredicate INSTANT_OR_SORCERY_WITH_MAX_MANA_VALUE_TWO = new CardAnyOfPredicate(List.of(
            new CardAllOfPredicate(List.of(new CardTypePredicate(CardType.INSTANT), MAX_MANA_VALUE_TWO)),
            new CardAllOfPredicate(List.of(new CardTypePredicate(CardType.SORCERY), MAX_MANA_VALUE_TWO))));

    public SwordOfOnceAndFuture() {
        addStaticEffect(new StaticBoostEffect(2, 2, Subjects.attachedCreature()));
        addStaticEffect(new ProtectionFromColorsEffect(
                Set.of(CardColor.BLUE, CardColor.BLACK), Subjects.attachedCreature()));
        addTrigger(Triggers.equippedCreatureDealsCombatDamageToPlayer(),
                SequenceEffect.of(new SurveilEffect(2), new CastCardFromGraveyardEffect(
                        INSTANT_OR_SORCERY_WITH_MAX_MANA_VALUE_TWO,
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD,
                        new CardTruePredicate(),
                        true,
                        true)));
        addActivatedAbility(new EquipActivatedAbility("{2}"));
    }
}
