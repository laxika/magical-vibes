package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.cards.i.IncandescentSoulstoke;
import com.github.laxika.magicalvibes.cards.m.Mulldrifter;
import com.github.laxika.magicalvibes.cards.s.SolRing;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbundantCountryside.class, SolRing.class})
class AbundantCountrysideTest extends BaseCardTest {

    @Test
    @DisplayName("Adds one colorless mana")
    void addsColorlessMana() {
        harness.addToBattlefield(player1, new AbundantCountryside());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("Restricted mana can cast a creature spell")
    void restrictedManaCastsCreatureSpell() {
        harness.addToBattlefield(player1, new AbundantCountryside());

        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "GREEN");

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.GREEN)).isZero();
        assertThat(pool.getRestrictedMana(ManaRestriction.CreatureSpells.class::isInstance, ManaColor.GREEN)).isEqualTo(1);

        harness.setHand(player1, List.of(createCreature("Test Beast", "{G}", CardColor.GREEN)));
        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(pool.getRestrictedManaTotal(ManaRestriction.CreatureSpells.class::isInstance)).isZero();
    }

    @Test
    @DisplayName("Six mana creates a colorless Shapeshifter token with changeling")
    void createsShapeshifterToken() {
        harness.addToBattlefield(player1, new AbundantCountryside());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Shapeshifter");
        assertThat(token.getCard().getPower()).isEqualTo(1);
        assertThat(token.getCard().getToughness()).isEqualTo(1);
        assertThat(token.getCard().getColor()).isNull();
        assertThat(token.getCard().getSubtypes()).containsExactly(CardSubtype.SHAPESHIFTER);
        assertThat(token.getCard().getKeywords()).contains(Keyword.CHANGELING);
    }

    @Test
    @DisplayName("Restricted mana can pay the evoke cost of a creature spell")
    @CardUsed(Mulldrifter.class)
    void restrictedManaPaysEvokeCost() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new AbundantCountryside());
        harness.setHand(player1, List.of(new Mulldrifter()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "BLUE");

        harness.castCreatureWithEvoke(player1, 0, null);

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(land.isTapped()).isTrue();
        assertThat(gd.stack).hasSize(1);
        assertThat(pool.get(ManaColor.COLORLESS)).isZero();
        assertThat(pool.getRestrictedManaTotal(ManaRestriction.CreatureSpells.class::isInstance)).isZero();
    }

    @Test
    @DisplayName("The Shapeshifter token counts as an Elemental because of changeling")
    @CardUsed(IncandescentSoulstoke.class)
    void tokenHasOtherCreatureTypes() {
        harness.addToBattlefield(player1, new AbundantCountryside());
        harness.addToBattlefield(player1, new IncandescentSoulstoke());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Shapeshifter");
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(2);
    }

    @Test
    @DisplayName("Restricted mana cannot cast a noncreature spell")
    void restrictedManaCannotCastNoncreatureSpell() {
        harness.addToBattlefield(player1, new AbundantCountryside());
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "GREEN");
        harness.setHand(player1, List.of(new SolRing()));

        assertThatThrownBy(() -> harness.castArtifact(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedManaTotal(ManaRestriction.CreatureSpells.class::isInstance)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Sol Ring");
    }

    @Test
    @DisplayName("Restricted mana cannot pay for the token ability")
    void restrictedManaCannotPayForTokenAbility() {
        harness.addToBattlefield(player1, new AbundantCountryside());
        harness.addToBattlefield(player1, new AbundantCountryside());
        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleListChoice(player1, "GREEN");
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 2, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        assertThat(gd.stack).isEmpty();
        assertThat(countPermanents(player1, "Shapeshifter")).isZero();
    }

    @Test
    @DisplayName("The token ability taps the land, spends six mana and uses the stack")
    void tokenAbilityUsesStackAndPaysManaAndTapCosts() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new AbundantCountryside());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 0, 2, null, null);

        assertThat(land.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(gd.stack).hasSize(1);
        assertThat(countPermanents(player1, "Shapeshifter")).isZero();

        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Shapeshifter")).isEqualTo(1);
        assertThat(findPermanent(player1, "Shapeshifter").isTapped()).isFalse();
        assertThat(countPermanents(player2, "Shapeshifter")).isZero();
    }

    @Test
    @DisplayName("The token ability still resolves after the land leaves the battlefield")
    void tokenAbilityResolvesAfterSourceLeavesBattlefield() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new AbundantCountryside());
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.activateAbility(player1, 0, 2, null, null);

        gd.playerBattlefields.get(player1.getId()).remove(land);
        gd.playerGraveyards.get(player1.getId()).add(land.getCard());
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Shapeshifter")).isEqualTo(1);
    }

    private static Card createCreature(String name, String manaCost, CardColor color) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost(manaCost);
        card.setColor(color);
        card.setPower(2);
        card.setToughness(2);
        return card;
    }
}
