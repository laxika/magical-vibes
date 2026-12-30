package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "TSP", collectorNumber = "269")
@CardRegistration(set = "MMA", collectorNumber = "219")
@CardRegistration(set = "SLD", collectorNumber = "1506")
@CardRegistration(set = "2XM", collectorNumber = "309")
@CardRegistration(set = "DRC", collectorNumber = "58")
public class AcademyRuins extends Card {

    public AcademyRuins() {
        // {T}: Add {C}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));

        // {1}{U}, {T}: Put target artifact card from your graveyard on top of your library.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}{U}",
                List.of(PutCardsIntoLibraryEffect.onTop(Subjects.targetCard(
                        new CardTypePredicate(CardType.ARTIFACT),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))),
                "{1}{U}, {T}: Put target artifact card from your graveyard on top of your library."
        ));
    }
}
