package com.github.laxika.magicalvibes.cards.a;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.s.SculptingSteel;
import com.github.laxika.magicalvibes.cards.s.SolRing;
import com.github.laxika.magicalvibes.cards.s.SteelOverseer;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@CardUsed({AudaciousReshapers.class, SolRing.class, GrafdiggersCage.class, LightningBolt.class,
        SculptingSteel.class, SteelOverseer.class})
class AudaciousReshapersTest extends BaseCardTest {

    @Test
    @DisplayName("Puts the first artifact revealed onto the battlefield and deals damage for every revealed card")
    void putsTheFirstArtifactOntoTheBattlefieldAndDealsDamageForAllRevealedCards() {
        Permanent reshapers = addCreatureReady(player1, new AudaciousReshapers());
        Permanent sacrificedArtifact = harness.addToBattlefieldAndReturn(player1, new SolRing());
        Card foundArtifact = new SolRing();
        Card interveningCard = new AudaciousReshapers();
        harness.setLibrary(player1, List.of(interveningCard, foundArtifact));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(reshapers.isTapped()).isTrue();
        harness.assertInGraveyard(player1, "Sol Ring");
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .contains(foundArtifact.getId())
                .doesNotContain(sacrificedArtifact.getCard().getId());
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(interveningCard);
    }

    @Test
    @DisplayName("Deals damage for the whole library when no artifact is found")
    void dealsDamageForTheWholeLibraryWhenNoArtifactIsFound() {
        addCreatureReady(player1, new AudaciousReshapers());
        harness.addToBattlefieldAndReturn(player1, new SolRing());
        Card firstCard = new AudaciousReshapers();
        Card secondCard = new AudaciousReshapers();
        harness.setLibrary(player1, List.of(firstCard, secondCard));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
        assertThat(gd.playerDecks.get(player1.getId()))
                .containsExactlyInAnyOrder(firstCard, secondCard);
    }

    @Test
    @DisplayName("Stops at the first artifact and puts the other revealed cards below the unrevealed ones")
    void stopsAtTheFirstArtifactAndLeavesUnrevealedCardsAboveTheReturnedCards() {
        addCreatureReady(player1, new AudaciousReshapers());
        harness.addToBattlefield(player1, new SolRing());
        Card firstRevealed = new AudaciousReshapers();
        Card secondRevealed = new AudaciousReshapers();
        Card foundArtifact = new SolRing();
        Card unrevealedArtifact = new SolRing();
        harness.setLibrary(player1, List.of(firstRevealed, secondRevealed, foundArtifact, unrevealedArtifact));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertLife(player1, 17);
        harness.assertLife(player2, 20);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(unrevealedArtifact);
        assertThat(gd.playerDecks.get(player1.getId()).subList(1, 3))
                .containsExactlyInAnyOrder(firstRevealed, secondRevealed);
        assertThat(findPermanent(player1, "Sol Ring").getCard()).isSameAs(foundArtifact);
    }

    @Test
    @DisplayName("Deals 1 damage when the top card is an artifact, which enters untapped")
    void dealsOneDamageWhenTheTopCardIsAnArtifact() {
        addCreatureReady(player1, new AudaciousReshapers());
        harness.addToBattlefield(player1, new SolRing());
        Card foundArtifact = new SolRing();
        harness.setLibrary(player1, List.of(foundArtifact));

        harness.activateAbility(player1, 0, null, null);
        harness.assertInGraveyard(player1, "Sol Ring");
        harness.assertNotOnBattlefield(player1, "Sol Ring");
        harness.assertLife(player1, 20);
        harness.passBothPriorities();

        harness.assertLife(player1, 19);
        assertThat(findPermanent(player1, "Sol Ring").getCard()).isSameAs(foundArtifact);
        assertThat(findPermanent(player1, "Sol Ring").isTapped()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("With an empty library the cost is still paid but no damage is dealt")
    void emptyLibraryStillRequiresTheSacrificeButDealsNoDamage() {
        Permanent reshapers = addCreatureReady(player1, new AudaciousReshapers());
        harness.addToBattlefield(player1, new SolRing());
        harness.setLibrary(player1, List.of());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(reshapers.isTapped()).isTrue();
        harness.assertInGraveyard(player1, "Sol Ring");
        harness.assertNotOnBattlefield(player1, "Sol Ring");
        harness.assertLife(player1, 20);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The cost can't be paid with an opponent's artifact or a nonartifact creature")
    void cannotPayTheCostWithAnOpponentsArtifactOrANonartifactCreature() {
        addCreatureReady(player1, new AudaciousReshapers());
        harness.addToBattlefield(player2, new SolRing());
        harness.setLibrary(player1, List.of(new SolRing()));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player2, "Sol Ring");
        harness.assertOnBattlefield(player1, "Audacious Reshapers");
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Can't be activated while tapped")
    void cannotActivateWhileTapped() {
        Permanent reshapers = addCreatureReady(player1, new AudaciousReshapers());
        reshapers.tap();
        harness.addToBattlefield(player1, new SolRing());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Sol Ring");
        harness.assertNotInGraveyard(player1, "Sol Ring");
    }

    @Test
    @DisplayName("Can't be activated while it has summoning sickness")
    void cannotActivateWithSummoningSickness() {
        harness.addToBattlefield(player1, new AudaciousReshapers());
        harness.addToBattlefield(player1, new SolRing());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Sol Ring");
        harness.assertNotInGraveyard(player1, "Sol Ring");
    }

    @Test
    @DisplayName("Still puts the artifact onto the battlefield and deals damage after the Reshapers died in response")
    void dealsDamageAfterLeavingTheBattlefield() {
        Permanent reshapers = addCreatureReady(player1, new AudaciousReshapers());
        harness.addToBattlefield(player1, new SolRing());
        Card revealed = new AudaciousReshapers();
        Card foundArtifact = new SolRing();
        harness.setLibrary(player1, List.of(revealed, foundArtifact));

        harness.activateAbility(player1, 0, null, null);
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, reshapers.getId());
        harness.assertInGraveyard(player1, "Audacious Reshapers");
        harness.assertLife(player1, 20);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Sol Ring").getCard()).isSameAs(foundArtifact);
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("An artifact creature stopped by Grafdigger's Cage stays in the library but still counts for the damage")
    void artifactThatCannotEnterStaysInTheLibrary() {
        addCreatureReady(player1, new AudaciousReshapers());
        harness.addToBattlefield(player1, new SolRing());
        harness.addToBattlefield(player2, new GrafdiggersCage());
        Card revealed = new AudaciousReshapers();
        Card overseer = new SteelOverseer();
        Card unrevealed = new SolRing();
        harness.setLibrary(player1, List.of(revealed, overseer, unrevealed));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Steel Overseer");
        harness.assertNotOnBattlefield(player1, "Sol Ring");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(overseer, unrevealed, revealed);
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("A revealed Sculpting Steel can enter as a copy, and the damage is dealt after that choice")
    void dealsDamageAfterTheFoundArtifactEntersAsACopy() {
        addCreatureReady(player1, new AudaciousReshapers());
        harness.addToBattlefield(player1, new SteelOverseer());
        Permanent opponentsRing = harness.addToBattlefieldAndReturn(player2, new SolRing());
        Card revealed = new AudaciousReshapers();
        Card steel = new SculptingSteel();
        harness.setLibrary(player1, List.of(revealed, steel));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.assertLife(player1, 20);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, opponentsRing.getId());

        assertThat(findPermanent(player1, "Sol Ring").getOriginalCard().getId()).isEqualTo(steel.getId());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(revealed);
        harness.assertLife(player1, 18);
    }
}
