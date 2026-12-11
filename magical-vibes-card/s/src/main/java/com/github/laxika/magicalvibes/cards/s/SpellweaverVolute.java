package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.SourceCardOnBattlefield;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CopyImprintedCardAndMayCastCopyEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.SpellweaverVoluteEnterEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FUT", collectorNumber = "59")
public class SpellweaverVolute extends Card {

    public SpellweaverVolute() {
        CardTypePredicate instant = new CardTypePredicate(CardType.INSTANT);
        target(new GraveyardCardPredicateTargetFilter(instant, GraveyardSearchScope.ALL_GRAVEYARDS));
        addSpellEffect(new SpellweaverVoluteEnterEffect());
        // Whenever you cast a sorcery spell, copy the enchanted instant card. You may cast the copy without paying its
        // mana cost. If you do, exile the enchanted card and attach this Aura to another instant card in a graveyard.
        addTrigger(Triggers.youCastSpell().withFilter(new CardTypePredicate(CardType.SORCERY)),
                CopyImprintedCardAndMayCastCopyEffect.of(Subjects.enchantedCard())
                        .ifCastThen(SequenceEffect.of(
                                ExileCardsEffect.cards(Subjects.enchantedCard()),
                                new ConditionalEffect(new SourceCardOnBattlefield(), SequenceEffect.of(
                                        ChooseCardEffect.oneOf(Subjects.except(
                                                        Subjects.cardsInGraveyards(Subjects.eachPlayer(), instant),
                                                        Subjects.enchantedCard()),
                                                "another instant card in a graveyard"),
                                        AttachSourceEquipmentToTargetCreatureEffect.toCard(Subjects.source(),
                                                Subjects.cardsThisWay(StepKind.CHOOSE)))))));
    }
}
