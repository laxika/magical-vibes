package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.cards.g.GoblinPiker;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.n.Naturalize;
import com.github.laxika.magicalvibes.cards.t.Tarfire;
import com.github.laxika.magicalvibes.cards.w.WoodlandChangeling;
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

@CardUsed({AdherentsHeirloom.class, GoblinPiker.class, GrizzlyBears.class, LlanowarElves.class, Naturalize.class,
        Tarfire.class, WoodlandChangeling.class})
class AdherentsHeirloomTest extends BaseCardTest {

    @Test
    @DisplayName("Kindred cards count toward the most prevalent creature type but can't be sought")
    void kindredCardsCountTowardMostPrevalentCreatureType() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(
                new Tarfire(), new Tarfire(), new GoblinPiker(), new GrizzlyBears(), new GrizzlyBears()));
        harness.enterBattlefieldAndReturn(player1, new AdherentsHeirloom());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(card -> card.getName()).containsExactly("Goblin Piker");
    }

    @Test
    @DisplayName("A creature card with changeling counts as, and can be sought as, the most prevalent creature type")
    void changelingIsOfTheMostPrevalentCreatureType() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(
                new LlanowarElves(), new WoodlandChangeling(), new GrizzlyBears(), new GrizzlyBears()));
        harness.enterBattlefieldAndReturn(player1, new AdherentsHeirloom());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).singleElement()
                .satisfies(card -> assertThat(card.getName()).isIn("Grizzly Bears", "Woodland Changeling"));
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Seeks a creature card of the most prevalent creature type in its controller's library")
    void seeksCreatureOfMostPrevalentCreatureTypeInControllersLibrary() {
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new LlanowarElves()));
        harness.setLibrary(player2, List.of(
                new LlanowarElves(), new LlanowarElves(), new GrizzlyBears()));
        harness.setHand(player1, List.of(new AdherentsHeirloom()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(card -> card.getName())
                .containsExactly("Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId()))
                .extracting(card -> card.getName())
                .containsExactlyInAnyOrder("Grizzly Bears", "Llanowar Elves");
    }

    @Test
    @DisplayName("Taps for one mana of the chosen color that is restricted to creature spells")
    void producesCreatureSpellOnlyMana() {
        Permanent heirloom = harness.addToBattlefieldAndReturn(player1, new AdherentsHeirloom());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleListChoice(player1, "BLUE");

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(heirloom.isTapped()).isTrue();
        assertThat(pool.getRestrictedMana(ManaRestriction.CreatureSpells.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.get(ManaColor.BLUE)).isZero();
    }

    @Test
    @DisplayName("The most prevalent creature type is determined as the enters ability resolves")
    void determinesMostPrevalentTypeWhenTriggerResolves() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new LlanowarElves()));
        harness.enterBattlefieldAndReturn(player1, new AdherentsHeirloom());
        assertThat(gd.stack).hasSize(1);

        // Model a response changing the library before the enter trigger resolves.
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new LlanowarElves(), new LlanowarElves()));
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(card -> card.getName()).containsExactly("Llanowar Elves");
    }

    @Test
    @DisplayName("Still seeks if it is destroyed in response to its enters ability")
    void seeksEvenIfHeirloomIsDestroyedInResponse() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        Permanent heirloom = harness.enterBattlefieldAndReturn(player1, new AdherentsHeirloom());
        harness.setHand(player2, List.of(new Naturalize()));
        harness.addMana(player2, ManaColor.GREEN, 2);

        harness.castInstant(player2, 0, heirloom.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Adherent's Heirloom");
        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(card -> card.getName()).containsExactly("Grizzly Bears");
    }

    @Test
    @DisplayName("Seeks nothing when the library has no creature cards")
    void doesNothingWhenLibraryContainsNoCreatures() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new AdherentsHeirloom()));
        harness.enterBattlefieldAndReturn(player1, new AdherentsHeirloom());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Its mana can be spent to cast a creature spell")
    void manaCanPayForCreatureSpell() {
        harness.addToBattlefield(player1, new AdherentsHeirloom());
        harness.setHand(player1, List.of(new LlanowarElves()));
        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleListChoice(player1, "GREEN");

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Llanowar Elves");
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CreatureSpells.class::isInstance, ManaColor.GREEN))
                .isZero();
    }

    @Test
    @DisplayName("Its mana can't be spent to cast a noncreature artifact spell")
    void manaCannotPayForArtifactSpell() {
        harness.addToBattlefield(player1, new AdherentsHeirloom());
        harness.setHand(player1, List.of(new AdherentsHeirloom()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleListChoice(player1, "GREEN");

        assertThatThrownBy(() -> harness.castArtifact(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Adherent's Heirloom");
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(ManaRestriction.CreatureSpells.class::isInstance, ManaColor.GREEN))
                .isEqualTo(1);
    }
}
