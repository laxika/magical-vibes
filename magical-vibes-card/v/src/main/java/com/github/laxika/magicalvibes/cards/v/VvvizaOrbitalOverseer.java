package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DraftFromSpellbookEffect.SpellbookCard;
import com.github.laxika.magicalvibes.model.effect.DraftFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "YEOE", collectorNumber = "28")
public class VvvizaOrbitalOverseer extends Card {

    private static final CreateTokenEffect LANDER = CreateTokenEffect.artifact("Lander", CardSubtype.LANDER)
            .withActivatedAbilities(List.of(new ActivatedAbility(
                    true,
                    "{2}",
                    List.of(
                            new SacrificeSelfCost(),
                            new SearchLibraryEffect(CardPredicateUtils.basicLand(),
                                    LibrarySearchDestination.BATTLEFIELD_TAPPED)
                    ),
                    "{2}, {T}, Sacrifice this token: Search your library for a basic land card, put it onto the battlefield tapped, then shuffle."
            )));

    private static final AnimatePermanentsEffect ANIMATE_LANDER = new AnimatePermanentsEffect(
            new Fixed(2), new Fixed(1), List.of(), Set.of(Keyword.FLYING), null, Set.of(CardType.CREATURE),
            Subjects.createdThisResolution(), Duration.PERMANENT, null).asArtifactCreature();

    /** The Planets Spellbook: Adagia, Evendo, Kavaron, Susur Secundi and Uthros. */
    private static final List<SpellbookCard> PLANETS = List.of(
            new SpellbookCard("EOE", "250"),
            new SpellbookCard("EOE", "253"),
            new SpellbookCard("EOE", "255"),
            new SpellbookCard("EOE", "259"),
            new SpellbookCard("EOE", "260"));

    public VvvizaOrbitalOverseer() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), DraftFromSpellbookEffect.conjureOntoBattlefield(PLANETS));
        addTrigger(Triggers.youAttack(), LANDER, ANIMATE_LANDER);
    }
}
