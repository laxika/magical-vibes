package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

/**
 * Binding the Old Gods — {2}{B}{G} Enchantment — Saga
 *
 * (As this Saga enters and after your draw step, add a lore counter. Sacrifice after III.)
 * I — Destroy target nonland permanent an opponent controls.
 * II — Search your library for a Forest card, put it onto the battlefield tapped, then shuffle.
 * III — Creatures you control gain deathtouch until end of turn.
 */
@CardRegistration(set = "KHM", collectorNumber = "206")
@CardRegistration(set = "ECC", collectorNumber = "120")
@CardRegistration(set = "DSC", collectorNumber = "213")
@CardRegistration(set = "BLC", collectorNumber = "248")
@CardRegistration(set = "EOC", collectorNumber = "52")
public class BindingTheOldGods extends Card {

    public BindingTheOldGods() {
        target(TargetFilters.nonlandPermanentAnOpponentControls())
                .addTrigger(Triggers.chapter(1),
                        new DestroyTargetPermanentEffect());

        addTrigger(Triggers.chapter(2),
                new SearchLibraryEffect(new CardSubtypePredicate(CardSubtype.FOREST),
                        LibrarySearchDestination.BATTLEFIELD_TAPPED));

        addTrigger(Triggers.chapter(3),
                new GrantKeywordEffect(Keyword.DEATHTOUCH, Subjects.creaturesYouControl()));
    }
}
