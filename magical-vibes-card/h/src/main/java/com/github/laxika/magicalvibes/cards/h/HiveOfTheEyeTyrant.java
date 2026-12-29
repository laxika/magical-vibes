package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "AFR", collectorNumber = "258")
public class HiveOfTheEyeTyrant extends Card {

    public HiveOfTheEyeTyrant() {
        addStaticEffect(new ConditionalReplacementEffect(
                Conditions.controlsAtLeast(2, new PermanentIsLandPredicate()),
                new EntersTappedEffect()));

        addActivatedAbility(ManaAbilities.tapFor(ManaColor.BLACK));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}{B}",
                List.of(new AnimatePermanentsEffect(
                        3, 3, List.of(CardSubtype.BEHOLDER), Set.of(Keyword.MENACE), CardColor.BLACK),
                        GrantEffectToTargetEffect.untilEndOfTurn(new TriggeredAbility(Triggers.attacks(),
                                ExileCardsEffect.cards(Subjects.targetCard(null,
                                        GraveyardSearchScope.THAT_PLAYERS_GRAVEYARD))), Subjects.source())),
                "{3}{B}: Until end of turn, this land becomes a 3/3 black Beholder creature with menace and "
                        + "\"Whenever this creature attacks, exile target card from defending player's graveyard.\" "
                        + "It's still a land."
        ));
    }
}
