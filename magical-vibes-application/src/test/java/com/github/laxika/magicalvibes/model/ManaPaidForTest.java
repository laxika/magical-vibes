package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ManaPaidForTest {

    @Test
    @DisplayName("A spell with no cast facts given is cast from hand in the ordinary way")
    void spellDefaultsToHandCast() {
        Card card = new Card();

        assertThat(new ManaPaidFor.Spell(card).cast()).isEqualTo(ManaPaidFor.CastFacts.HAND);
        assertThat(new ManaPaidFor.Spell(card, false, true, 2, null).cast()).isEqualTo(ManaPaidFor.CastFacts.HAND);
    }

    @Test
    @DisplayName("Cast facts with a missing zone or method fall back to hand and the ordinary way")
    void castFactsFillMissingParts() {
        assertThat(new ManaPaidFor.CastFacts(null, ManaPaidFor.CastMethod.FLASHBACK).zone()).isEqualTo(Zone.HAND);
        assertThat(new ManaPaidFor.CastFacts(Zone.GRAVEYARD, null).method()).isEqualTo(ManaPaidFor.CastMethod.NORMAL);
        assertThat(ManaPaidFor.CastFacts.from(Zone.EXILE))
                .isEqualTo(new ManaPaidFor.CastFacts(Zone.EXILE, ManaPaidFor.CastMethod.NORMAL));
    }

    @Test
    @DisplayName("withCast keeps the rest of the spell and replaces only how it is cast")
    void withCastKeepsTheSpell() {
        Card card = new Card();
        ManaPaidFor.Spell spell = new ManaPaidFor.Spell(card, true, true, 3);
        ManaPaidFor.CastFacts disturb = new ManaPaidFor.CastFacts(Zone.GRAVEYARD, ManaPaidFor.CastMethod.DISTURB);

        ManaPaidFor.Spell cast = spell.withCast(disturb);

        assertThat(cast).isEqualTo(new ManaPaidFor.Spell(card, true, true, 3, disturb));
    }

    @Test
    @DisplayName("Foretelling is a special action of the foretell kind")
    void foretellIsASpecialAction() {
        assertThat(ManaPaidFor.foretell().kind()).isEqualTo(ManaPaidFor.SpecialActionKind.FORETELL);
    }
}
