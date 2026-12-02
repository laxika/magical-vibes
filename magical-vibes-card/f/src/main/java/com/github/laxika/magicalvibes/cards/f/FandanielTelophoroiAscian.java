package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "FIC", collectorNumber = "46")
@CardRegistration(set = "FIC", collectorNumber = "146")
public class FandanielTelophoroiAscian extends Card {

    public FandanielTelophoroiAscian() {
        CardAnyOfPredicate instantOrSorcery = new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT),
                new CardTypePredicate(CardType.SORCERY)));

        addTrigger(Triggers.youCastSpell().withFilter(instantOrSorcery), new SurveilEffect(1));
        // Each opponent chooses up to one nontoken creature in turn order, the chosen ones are sacrificed together,
        // then each opponent who sacrificed none loses the life (the card's ruling, CR 101.4).
        addTrigger(Triggers.endStep(ActivePlayer.YOU), UnlessPaysEffect.eachUnless(Subjects.eachOpponent(),
                new SacrificePermanentCost(new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                        new PermanentNotPredicate(new PermanentIsTokenPredicate()))), "nontoken creature", false),
                opponents -> new LoseLifeEffect(
                        new Scaled(new CardsInGraveyard(instantOrSorcery, CountScope.CONTROLLER), 2), opponents))
                .payingTogether());
    }
}
