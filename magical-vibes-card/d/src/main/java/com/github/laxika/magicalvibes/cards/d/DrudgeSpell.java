package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.RegenerateEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "HML", collectorNumber = "45")
public class DrudgeSpell extends Card {

    public DrudgeSpell() {
        // 1/1 black Skeleton token with "{B}: Regenerate this token."
        CreateTokenEffect skeletonToken =
                CreateTokenEffect.creature("Skeleton", 1, 1, CardColor.BLACK, CardSubtype.SKELETON)
                        .withActivatedAbilities(List.of(new ActivatedAbility(false, "{B}", List.of(new RegenerateEffect()), "{B}: Regenerate this token.")));

        addActivatedAbility(new ActivatedAbility(false, "{B}",
                List.of(new ExileCardsFromGraveyardCost(2, CardType.CREATURE), skeletonToken),
                "{B}, Exile two creature cards from your graveyard: Create a 1/1 black Skeleton creature token. "
                        + "It has \"{B}: Regenerate this token.\""));

        // Every Skeleton token, not just the ones this enchantment made.
        addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS), DestroyTargetPermanentEffect.all(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsTokenPredicate(),
                        new PermanentHasSubtypePredicate(CardSubtype.SKELETON))),
                true));
    }
}
