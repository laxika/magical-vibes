package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FlameblastDragon;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArcumsAstrolabe.class, FlameblastDragon.class, Plains.class})
class ArcumsAstrolabeTest extends BaseCardTest {

    @Test
    @DisplayName("Enters the battlefield and draws a card")
    void entersBattlefieldDrawsACard() {
        harness.setHand(player1, List.of(new ArcumsAstrolabe()));
        gd.playerManaPools.get(player1.getId()).add(ManaColor.COLORLESS, 1, ManaProvenance.of(ManaSourceTrait.SNOW));

        GameData gameData = harness.getGameData();
        int libraryBefore = gameData.playerDecks.get(player1.getId()).size();

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gameData.playerDecks.get(player1.getId())).hasSize(libraryBefore - 1);
    }

    @Test
    @DisplayName("Pays {1}, taps, and adds one mana of any color")
    void paysAndAddsAnyColorMana() {
        Permanent astrolabe = harness.addToBattlefieldAndReturn(player1, new ArcumsAstrolabe());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);

        assertThat(astrolabe.isTapped()).isTrue();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);

        harness.handleListChoice(player1, ManaColor.BLUE.name());

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("Ordinary mana cannot pay the snow casting cost")
    void cannotCastWithNonSnowMana() {
        harness.setHand(player1, List.of(new ArcumsAstrolabe()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castArtifact(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Mana produced by Astrolabe can pay another Astrolabe's snow cost")
    void producedManaCanPaySnowCost() {
        harness.addToBattlefield(player1, new ArcumsAstrolabe());
        harness.setHand(player1, List.of(new ArcumsAstrolabe()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.handleListChoice(player1, ManaColor.RED.name());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getSourceMana(ManaSourceTrait.SNOW, ManaColor.RED)).isEqualTo(1);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("The mana ability requires one mana before producing mana")
    void cannotActivateWithoutMana() {
        Permanent astrolabe = harness.addToBattlefieldAndReturn(player1, new ArcumsAstrolabe());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(astrolabe.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A tapped Astrolabe cannot activate its mana ability again")
    void cannotActivateWhileTapped() {
        harness.addToBattlefield(player1, new ArcumsAstrolabe());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.handleListChoice(player1, ManaColor.GREEN.name());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("A payment of {X}{R} counts the red mana an untapped Astrolabe could make from a Plains")
    void manaAbilityCountsTowardAColoredPayment() {
        Permanent dragon = addCreatureReady(player1, new FlameblastDragon());
        harness.addToBattlefield(player1, new ArcumsAstrolabe());
        harness.addToBattlefield(player1, new Plains());
        harness.addToBattlefield(player1, new Plains());
        harness.addToBattlefield(player1, new Plains());

        declareAttackers(player1, List.of(0));
        harness.handlePermanentChosen(player1, dragon.getId());
        harness.passBothPriorities();

        // One Plains pays for Astrolabe's {R}, the other two pay X = 2, all while the payment is asked (CR 605.3a).
        PendingInteraction.XValueChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.maxValue()).isEqualTo(2);
    }

    @ParameterizedTest
    @EnumSource(value = ManaColor.class, names = {"WHITE", "BLUE", "BLACK", "RED", "GREEN"})
    @DisplayName("The mana ability can produce each of the five colors immediately")
    void canProduceEachColor(ManaColor color) {
        harness.addToBattlefield(player1, new ArcumsAstrolabe());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.handleListChoice(player1, color.name());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(color)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }
}
