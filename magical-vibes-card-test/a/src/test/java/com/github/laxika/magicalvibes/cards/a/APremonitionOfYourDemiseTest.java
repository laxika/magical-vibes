package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.v.VedalkenOrrery;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({APremonitionOfYourDemise.class, Blaze.class, Clone.class, Forest.class, GrizzlyBears.class, Shock.class,
        VedalkenOrrery.class})
class APremonitionOfYourDemiseTest extends BaseCardTest {

    @Test
    @DisplayName("Puts both revealed cards into hand and deals damage equal to their total mana value")
    void putsBothRevealedCardsIntoHandAndDealsTheirCombinedNonlandManaValue() {
        Shock shock = new Shock();
        GrizzlyBears bears = new GrizzlyBears();
        setUpLibrary(shock, bears);
        int startingLife = gd.getLife(player2.getId());

        resolveScheme(player2.getId());

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(shock, bears);
        assertThat(gd.getLife(player2.getId())).isEqualTo(startingLife - 3);
    }

    @Test
    @DisplayName("A revealed land goes to hand but adds nothing to the damage")
    void landsGoToHandButDoNotContributeToDamage() {
        Forest forest = new Forest();
        Shock shock = new Shock();
        setUpLibrary(forest, shock);
        int startingLife = gd.getLife(player2.getId());

        resolveScheme(player2.getId());

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(forest, shock);
        assertThat(gd.getLife(player2.getId())).isEqualTo(startingLife - 1);
    }

    @Test
    @DisplayName("Revealing only lands puts them into hand without triggering the damage ability")
    void onlyLandsDoNotTriggerDamage() {
        Forest first = new Forest();
        Forest second = new Forest();
        setUpLibrary(first, second);
        int startingLife = gd.getLife(player2.getId());

        setSchemeInMotion();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(first, second);
        assertThat(gd.getLife(player2.getId())).isEqualTo(startingLife);
    }

    @Test
    @DisplayName("Only the top two cards are revealed and put into hand")
    void leavesTheThirdCardInTheLibrary() {
        Shock shock = new Shock();
        Forest forest = new Forest();
        GrizzlyBears third = new GrizzlyBears();
        setUpLibrary(shock, forest, third);
        int startingLife = gd.getLife(player2.getId());

        resolveScheme(player2.getId());

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(shock, forest);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(third);
        assertThat(gd.getLife(player2.getId())).isEqualTo(startingLife - 1);
    }

    @Test
    @DisplayName("With a single card in the library, reveals it and deals its mana value")
    void revealsTheOnlyCardInTheLibrary() {
        GrizzlyBears bears = new GrizzlyBears();
        setUpLibrary(bears);
        int startingLife = gd.getLife(player2.getId());

        resolveScheme(player2.getId());

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(bears);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.getLife(player2.getId())).isEqualTo(startingLife - 2);
    }

    @Test
    @DisplayName("With an empty library, nothing is revealed and the damage ability doesn't trigger")
    void emptyLibraryDoesNothing() {
        setUpLibrary();

        setSchemeInMotion();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("X in a revealed card's mana cost counts as 0")
    void xCountsAsZero() {
        setUpLibrary(new Blaze(), new GrizzlyBears());
        int startingLife = gd.getLife(player2.getId());

        resolveScheme(player2.getId());

        assertThat(gd.getLife(player2.getId())).isEqualTo(startingLife - 3);
    }

    @Test
    @DisplayName("The damage can be dealt to a creature")
    void canDamageCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        setUpLibrary(new Shock(), new Shock());
        int startingLife = gd.getLife(player2.getId());

        resolveScheme(target.getId());

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.getLife(player2.getId())).isEqualTo(startingLife);
    }

    @Test
    @DisplayName("Casting a revealed instant in response doesn't reduce the damage")
    void revealedInstantCastInResponseStillCounts() {
        setUpLibrary(new Shock(), new GrizzlyBears());
        int startingLife = gd.getLife(player2.getId());
        setSchemeInMotion();
        harness.handlePermanentChosen(player1, player2.getId());

        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        // Shock's 2 damage, then the scheme's 3.
        assertThat(gd.getLife(player2.getId())).isEqualTo(startingLife - 5);
    }

    @Test
    @DisplayName("A revealed Clone that enters as a copy in response still counts its own mana value")
    void revealedCloneCastInResponseCountsItsManaValueAsRevealed() {
        harness.addToBattlefield(player1, new VedalkenOrrery());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        setUpLibrary(new Clone(), new Forest());
        int startingLife = gd.getLife(player2.getId());
        setSchemeInMotion();
        harness.handlePermanentChosen(player1, player2.getId());

        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());
        assertThat(gd.getLife(player2.getId())).isEqualTo(startingLife);
        resolveAllTriggers();

        // The card revealed was Clone, mana value 4 as it last existed in the hand (CR 608.2h).
        assertThat(gd.getLife(player2.getId())).isEqualTo(startingLife - 4);
    }

    private void setUpLibrary(Card... cards) {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(cards));
    }

    /** Resolves the scheme's "when you set this scheme in motion" ability. */
    private void setSchemeInMotion() {
        APremonitionOfYourDemise scheme = new APremonitionOfYourDemise();
        gd.stack.add(TestStackDoor.triggered(scheme,
                player1.getId(),
                scheme.getName(),
                scheme.getCastingCostsAndSpellEffects(),
                (UUID) null,
                (Zone) null));
        harness.passBothPriorities();
    }

    private void resolveScheme(UUID targetId) {
        setSchemeInMotion();
        // The damage is a reflexive ability's, targeted as it goes on the stack (ruling 2024-09-20).
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handlePermanentChosen(player1, targetId);
        harness.passBothPriorities();
    }
}
