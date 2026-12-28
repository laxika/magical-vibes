package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.c.Counterspell;
import com.github.laxika.magicalvibes.cards.j.JacesIngenuity;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SummitfestClosingCeremony.class, JacesIngenuity.class, Shock.class, Counterspell.class})
class SummitfestClosingCeremonyTest extends BaseCardTest {

    @Test
    @DisplayName("Starts at intensity 3, adds three {U} and three {R}, and draws a card")
    void startsAtIntensityThreeAndDrawsACard() {
        SummitfestClosingCeremony ceremony = new SummitfestClosingCeremony();
        Shock drawn = new Shock();
        harness.setLibrary(player1, List.of(drawn));
        harness.castFromHand(player1, ceremony, "{4}{U}{R}");
        harness.passBothPriorities();

        assertThat(gd.cardIntensities.getOrDefault(ceremony.getId(), 0)).isEqualTo(3);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(3);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(3);
        assertThat(gd.playerHands.get(player1.getId())).contains(drawn);
    }

    @Test
    @DisplayName("Covercast intensifies the card only for another instant or sorcery with five or more mana spent")
    void covercastIntensifiesOnlyForAnotherSpellWithFiveManaSpent() {
        SummitfestClosingCeremony ceremony = new SummitfestClosingCeremony();
        harness.castFromHand(player1, ceremony, "{4}{U}{R}");
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.cardIntensities.getOrDefault(ceremony.getId(), 0)).isEqualTo(3);

        harness.castFromHand(player1, new JacesIngenuity(), "{3}{U}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.cardIntensities.getOrDefault(ceremony.getId(), 0)).isEqualTo(4);
    }

    @Test
    @DisplayName("Casting one copy intensifies a copy in hand but not the spell itself")
    @CardUsed({SummitfestClosingCeremony.class})
    void covercastIntensifiesCeremonyInHandWithoutIntensifyingTheSpellItself() {
        SummitfestClosingCeremony held = new SummitfestClosingCeremony();
        SummitfestClosingCeremony cast = new SummitfestClosingCeremony();
        harness.setHand(player1, List.of(cast, held));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castInstant(player1, 0);

        for (int resolutions = 0; resolutions < 3 && !gd.stack.isEmpty(); resolutions++) {
            harness.passBothPriorities();
        }
        assertThat(gd.stack).isEmpty();

        assertThat(gd.getCardIntensity(held)).isEqualTo(4);
        assertThat(gd.getCardIntensity(cast)).isEqualTo(3);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(3);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(3);
    }

    @Test
    @DisplayName("An intensified card adds more mana when cast later")
    @CardUsed({SummitfestClosingCeremony.class})
    void intensifiedCeremonyProducesMoreManaAfterReturningToHand() {
        SummitfestClosingCeremony ceremony = new SummitfestClosingCeremony();
        harness.setGraveyard(player1, List.of(ceremony));
        harness.castFromHand(player1, new SummitfestClosingCeremony(), "{4}{U}{R}");
        for (int resolutions = 0; resolutions < 3 && !gd.stack.isEmpty(); resolutions++) {
            harness.passBothPriorities();
        }
        assertThat(gd.stack).isEmpty();
        assertThat(gd.getCardIntensity(ceremony)).isEqualTo(4);

        harness.setGraveyard(player1, List.of());
        gd.playerManaPools.get(player1.getId()).clear();
        SummitfestClosingCeremony drawn = new SummitfestClosingCeremony();
        harness.setLibrary(player1, List.of(drawn));
        harness.castFromHand(player1, ceremony, "{4}{U}{R}");
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(4);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(4);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
    }

    @Test
    @DisplayName("An opponent's qualifying spell does not intensify the card")
    @CardUsed({SummitfestClosingCeremony.class})
    void opposingQualifyingSpellDoesNotIntensifyCeremony() {
        SummitfestClosingCeremony ceremony = new SummitfestClosingCeremony();
        harness.setGraveyard(player1, List.of(ceremony));
        harness.castFromHand(player2, new SummitfestClosingCeremony(), "{4}{U}{R}");
        for (int resolutions = 0; resolutions < 3 && !gd.stack.isEmpty(); resolutions++) {
            harness.passBothPriorities();
        }
        assertThat(gd.stack).isEmpty();

        assertThat(gd.getCardIntensity(ceremony)).isEqualTo(3);
    }

    @Test
    @DisplayName("Covercast puts no ability on the stack for a spell with one mana spent")
    @CardUsed({SummitfestClosingCeremony.class, Shock.class})
    void covercastDoesNotPutAnAbilityOnTheStackForAOneManaSpell() {
        SummitfestClosingCeremony ceremony = new SummitfestClosingCeremony();
        harness.setGraveyard(player1, List.of(ceremony));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player2, 18);
        assertThat(gd.getCardIntensity(ceremony)).isEqualTo(3);
    }

    @Test
    @DisplayName("Covercast still intensifies when the five-mana spell is countered in response")
    void covercastIntensifiesForAFiveManaSpellCounteredInResponse() {
        SummitfestClosingCeremony ceremony = new SummitfestClosingCeremony();
        harness.castFromHand(player1, ceremony, "{4}{U}{R}");
        harness.passBothPriorities();
        JacesIngenuity ingenuity = new JacesIngenuity();
        harness.castFromHand(player1, ingenuity, "{3}{U}{U}");
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player2, 0, ingenuity.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Jace's Ingenuity");
        harness.passBothPriorities();

        assertThat(gd.cardIntensities.getOrDefault(ceremony.getId(), 0)).isEqualTo(4);
    }
}
