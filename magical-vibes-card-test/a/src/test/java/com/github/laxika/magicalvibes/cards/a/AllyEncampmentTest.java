package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CliffsideLookout;
import com.github.laxika.magicalvibes.cards.u.UniversalAutomaton;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AllyEncampment.class, CliffsideLookout.class, UniversalAutomaton.class})
class AllyEncampmentTest extends BaseCardTest {

    @Test
    @DisplayName("First ability adds one colorless mana")
    void tapsForColorlessMana() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new AllyEncampment());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(land.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("Second ability produces mana restricted to Ally spells")
    void tapsForRestrictedAnyColorMana() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new AllyEncampment());

        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "GREEN");

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(land.isTapped()).isTrue();
        assertThat(pool.getRestrictedMana(r -> r instanceof ManaRestriction.SubtypeSpellOnly m && m.subtypes().contains(CardSubtype.ALLY), ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Restricted mana can cast an Ally spell")
    void restrictedManaCastsAllySpell() {
        harness.addToBattlefieldAndReturn(player1, new AllyEncampment());
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "GREEN");

        harness.setHand(player1, List.of(createCreature("Ally Spell", CardSubtype.ALLY)));
        harness.castCreature(player1, 0);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Restricted mana cannot cast another creature spell")
    void restrictedManaCannotCastNonAllySpell() {
        harness.addToBattlefieldAndReturn(player1, new AllyEncampment());
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "GREEN");
        harness.setHand(player1, List.of(createCreature("Non-Ally Spell", CardSubtype.GOBLIN)));

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Restricted mana can cast a noncreature Ally spell")
    void restrictedManaCastsNonCreatureAllySpell() {
        Card spell = createCreature("Kindred Ally Spell", CardSubtype.ALLY);
        spell.setType(CardType.SORCERY);
        spell.setAdditionalTypes(Set.of(CardType.KINDRED));
        harness.setHand(player1, List.of(spell));
        harness.addToBattlefieldAndReturn(player1, new AllyEncampment());
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "GREEN");

        harness.castSorcery(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId())
                .getRestrictedManaTotal(r -> r instanceof ManaRestriction.SubtypeSpellOnly m && m.subtypes().contains(CardSubtype.ALLY))).isZero();
    }

    @Test
    @DisplayName("Third ability sacrifices the land and returns a controlled Ally to its owner's hand")
    void sacrificesAndReturnsAlly() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new AllyEncampment());
        Permanent ally = harness.addToBattlefieldAndReturn(player1, createCreature("Ally to Return", CardSubtype.ALLY));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 2, null, ally.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Ally Encampment");
        harness.assertNotOnBattlefield(player1, "Ally to Return");
        harness.assertInHand(player1, "Ally to Return");
        harness.assertInGraveyard(player1, "Ally Encampment");
        assertThat(land.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Third ability only targets an Ally you control")
    void bounceRequiresControlledAlly() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new AllyEncampment());
        Permanent nonAlly = harness.addToBattlefieldAndReturn(player1,
                createCreature("Non-Ally", CardSubtype.GOBLIN));
        Permanent opponentAlly = harness.addToBattlefieldAndReturn(player2,
                createCreature("Opponent Ally", CardSubtype.ALLY));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, null, nonAlly.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an Ally you control");
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, null, opponentAlly.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an Ally you control");
        assertThat(land.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("Restricted mana cannot pay for an activated ability of an Ally")
    void restrictedManaCannotActivateAllyAbility() {
        harness.addToBattlefield(player1, new AllyEncampment());
        harness.addToBattlefield(player1, new CliffsideLookout());
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "WHITE");
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateAbility(player1, 1, 0, null, null);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Restricted mana can cast a creature spell with changeling")
    void restrictedManaCastsChangelingSpell() {
        harness.addToBattlefield(player1, new AllyEncampment());
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "WHITE");
        harness.setHand(player1, List.of(new UniversalAutomaton()));

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("The land is sacrificed as a cost, before the Ally is returned")
    void sacrificeIsPaidBeforeResolution() {
        harness.addToBattlefield(player1, new AllyEncampment());
        Permanent ally = harness.addToBattlefieldAndReturn(player1, new CliffsideLookout());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 2, null, ally.getId());

        harness.assertInGraveyard(player1, "Ally Encampment");
        harness.assertOnBattlefield(player1, "Cliffside Lookout");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("An Ally you control but don't own returns to its owner's hand")
    void returnsControlledAllyToItsOwnersHand() {
        harness.addToBattlefield(player1, new AllyEncampment());
        CliffsideLookout allyCard = new CliffsideLookout();
        allyCard.setOwnerId(player2.getId());
        Permanent ally = harness.addToBattlefieldAndReturn(player1, allyCard);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 2, null, ally.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Cliffside Lookout");
        harness.assertNotInHand(player1, "Cliffside Lookout");
        harness.assertInHand(player2, "Cliffside Lookout");
    }

    @Test
    @DisplayName("An Ally that changes controllers before resolution is not returned")
    void doesNotReturnAllyNoLongerControlled() {
        harness.addToBattlefield(player1, new AllyEncampment());
        Permanent ally = harness.addToBattlefieldAndReturn(player1, new CliffsideLookout());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, 2, null, ally.getId());

        gd.playerBattlefields.get(player1.getId()).remove(ally);
        gd.playerBattlefields.get(player2.getId()).add(ally);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Cliffside Lookout");
        harness.assertNotInHand(player1, "Cliffside Lookout");
        harness.assertInGraveyard(player1, "Ally Encampment");
        assertThat(gd.stack).isEmpty();
    }

    private static Card createCreature(String name, CardSubtype subtype) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("{G}");
        card.setColor(CardColor.GREEN);
        card.setPower(2);
        card.setToughness(2);
        card.setSubtypes(List.of(subtype));
        return card;
    }
}
