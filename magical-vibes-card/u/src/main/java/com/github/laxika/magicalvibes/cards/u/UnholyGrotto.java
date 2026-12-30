package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

import java.util.List;

@CardRegistration(set = "ONS", collectorNumber = "327")
@CardRegistration(set = "SLD", collectorNumber = "1462")
@CardRegistration(set = "SLD", collectorNumber = "2341")
@CardRegistration(set = "DRC", collectorNumber = "182")
public class UnholyGrotto extends Card {

    public UnholyGrotto() {
        // {T}: Add {C}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));

        // {B}, {T}: Put target Zombie card from your graveyard on top of your library.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{B}",
                List.of(PutCardsIntoLibraryEffect.onTop(Subjects.targetCard(
                        new CardSubtypePredicate(CardSubtype.ZOMBIE),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))),
                "{B}, {T}: Put target Zombie card from your graveyard on top of your library."
        ));
    }
}
