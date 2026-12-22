package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.ElvishWarrior;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Imagecrafter;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AirborneAid.class, ArtificialEvolution.class, AvenSoulgazer.class, ElvishWarrior.class, Forest.class,
        Imagecrafter.class})
class AirborneAidTest extends BaseCardTest {

    @Test
    @DisplayName("Draws a card for each Bird on either battlefield")
    void drawsForEachBirdOnBattlefield() {
        harness.addToBattlefield(player1, new AvenSoulgazer());
        harness.addToBattlefield(player2, new AvenSoulgazer());
        harness.addToBattlefield(player2, new AvenSoulgazer());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));

        castAirborneAid();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Counts only Birds on the battlefield")
    void ignoresNonBirdPermanents() {
        harness.addToBattlefield(player1, new AvenSoulgazer());
        harness.addToBattlefield(player1, new ElvishWarrior());
        harness.addToBattlefield(player2, new ElvishWarrior());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));

        castAirborneAid();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Does not draw when there are no Birds on the battlefield")
    void doesNotDrawWithoutBirds() {
        harness.addToBattlefield(player1, new ElvishWarrior());
        harness.addToBattlefield(player2, new ElvishWarrior());
        harness.setLibrary(player1, List.of(new Forest()));

        castAirborneAid();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Counts Birds that enter after casting but before resolution")
    void countsBirdsAtResolution() {
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.castFromHand(player1, new AirborneAid(), "{3}{U}");

        harness.addToBattlefield(player2, new AvenSoulgazer());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Does not count Birds in hands, graveyards, exile, or libraries")
    void ignoresBirdsOutsideBattlefield() {
        harness.setHand(player2, List.of(new AvenSoulgazer()));
        harness.setGraveyard(player1, List.of(new AvenSoulgazer()));
        harness.setExile(player2, List.of(new AvenSoulgazer()));
        harness.setLibrary(player1, List.of(new AvenSoulgazer(), new Forest()));

        castAirborneAid();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @CardUsed(Imagecrafter.class)
    @DisplayName("Counts a creature that became a Bird until end of turn")
    void countsCreatureThatBecameBird() {
        addCreatureReady(player1, new Imagecrafter());
        Permanent warrior = harness.addToBattlefieldAndReturn(player2, new ElvishWarrior());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));

        harness.activateAbility(player1, 0, null, warrior.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, CardSubtype.BIRD.name());
        castAirborneAid();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @CardUsed(ArtificialEvolution.class)
    @DisplayName("Changing Bird to Elf in the spell's text makes it count Elves instead of Birds")
    void countsReplacementTypeAfterTextChange() {
        harness.addToBattlefield(player1, new AvenSoulgazer());
        harness.addToBattlefield(player1, new ElvishWarrior());
        harness.addToBattlefield(player2, new ElvishWarrior());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));

        harness.castFromHand(player1, new AirborneAid(), "{3}{U}");
        UUID spellId = gd.stack.getFirst().getCard().getId();
        harness.setHand(player1, List.of(new ArtificialEvolution()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, spellId);
        harness.passBothPriorities();
        harness.handleListChoice(player1, CardSubtype.BIRD.name());
        harness.handleListChoice(player1, CardSubtype.ELF.name());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
    }

    private void castAirborneAid() {
        harness.castFromHand(player1, new AirborneAid(), "{3}{U}");
        harness.passBothPriorities();
    }
}
