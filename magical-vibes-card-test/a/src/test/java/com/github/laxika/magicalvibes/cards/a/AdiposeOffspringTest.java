package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DoubleMajor;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.StrionicResonator;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AdiposeOffspring.class, DoubleMajor.class, GrizzlyBears.class, StrionicResonator.class,
        Unsummon.class})
class AdiposeOffspringTest extends BaseCardTest {

    @Test
    @DisplayName("Cast for its mana cost, it creates one Alien")
    void hardcastCreatesOneAlien() {
        harness.setHand(player1, List.of(new AdiposeOffspring()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Alien")).hasSize(1);
    }

    @Test
    @DisplayName("Cast for its emerge cost, it creates Aliens equal to the sacrificed creature's toughness")
    void emergeCreatesAliensEqualToSacrificedToughness() {
        var sacrificedId = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId();
        harness.setHand(player1, List.of(new AdiposeOffspring()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithAlternateCost(player1, 0, List.of(sacrificedId));
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Alien")).hasSize(2);
    }

    @Test
    @DisplayName("A copy of the spell cast for its emerge cost uses the toughness of the creature sacrificed for the original")
    void copyOfEmergedSpellUsesTheOriginalsSacrificedToughness() {
        var sacrificedId = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId();
        AdiposeOffspring offspring = new AdiposeOffspring();
        harness.setHand(player1, List.of(offspring, new DoubleMajor()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithAlternateCost(player1, 0, List.of(sacrificedId));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, offspring.getId());
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Adipose Offspring")).hasSize(2);
        // Two for the original and two for its copy
        assertThat(findPermanents(player1, "Alien")).hasSize(4);
    }

    @Test
    @DisplayName("A copy of its enters ability uses the toughness of the creature sacrificed for the emerge cost")
    void copyOfTheEntersAbilityUsesTheSacrificedToughness() {
        addCreatureReady(player1, new StrionicResonator());
        var sacrificedId = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId();
        harness.setHand(player1, List.of(new AdiposeOffspring()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithAlternateCost(player1, 0, List.of(sacrificedId));
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, gd.stack.getFirst().getTargetableId());
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Alien")).hasSize(4);
    }

    @Test
    @DisplayName("It still creates Aliens for the emerge sacrifice after leaving the battlefield in response")
    void emergeTriggerResolvesAfterSourceLeaves() {
        var sacrificedId = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId();
        harness.setHand(player1, List.of(new AdiposeOffspring(), new Unsummon()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithAlternateCost(player1, 0, List.of(sacrificedId));
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Adipose Offspring"));
        harness.assertInHand(player1, "Adipose Offspring");
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Alien")).hasSize(2);
    }

    @Test
    @DisplayName("Entering without being cast, it creates one Alien for its controller")
    void enteringWithoutBeingCastCreatesOneAlienForItsController() {
        harness.enterBattlefieldAndReturn(player2, new AdiposeOffspring());
        harness.passBothPriorities();

        assertThat(findPermanents(player2, "Alien")).hasSize(1);
        assertThat(findPermanents(player1, "Alien")).isEmpty();
    }

    @Test
    @DisplayName("Emerge counts the sacrificed creature's toughness with counters and ignores its damage")
    void emergeUsesModifiedToughnessRatherThanRemainingUndamagedToughness() {
        var sacrificed = harness.addToBattlefieldAndReturn(player1, new AdiposeOffspring());
        sacrificed.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        sacrificed.setMarkedDamage(3);
        harness.setHand(player1, List.of(new AdiposeOffspring()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreatureWithAlternateCost(player1, 0, List.of(sacrificed.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(sacrificed);
        harness.assertInGraveyard(player1, "Adipose Offspring");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Alien")).hasSize(4);
    }

    @Test
    @DisplayName("Emerge can sacrifice a token with mana value 0 for the full emerge cost")
    void emergeCanSacrificeATokenWithoutReducingManaCost() {
        harness.setHand(player1, List.of(new AdiposeOffspring()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        var tokenId = harness.getPermanentId(player1, "Alien");
        harness.setHand(player1, List.of(new AdiposeOffspring()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castCreatureWithAlternateCost(player1, 0, List.of(tokenId));
        assertThat(findPermanents(player1, "Alien")).isEmpty();
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Alien")).hasSize(2);
    }
}
