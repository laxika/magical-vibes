package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TresserhornSinks.class})
class TresserhornSinksTest extends BaseCardTest {

    @Test
    @DisplayName("Tresserhorn Sinks enters the battlefield tapped")
    void entersBattlefieldTapped() {
        harness.setHand(player1, List.of(new TresserhornSinks()));
        harness.playLand(player1, 0);

        Permanent sinks = findPermanent(player1, "Tresserhorn Sinks");
        assertThat(sinks.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Activating the ability prompts a choice between black and red")
    void activatingPromptsColorChoice() {
        addSinksReady(player1);
        GameData gd = harness.getGameData();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.stack).isEmpty();
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.options()).containsExactlyInAnyOrder("BLACK", "RED");
    }

    @Test
    @DisplayName("Choosing a color adds one mana of that color and taps the land")
    void choosingColorAddsThatMana() {
        for (String color : new String[]{"BLACK", "RED"}) {
            harness = new GameTestHarness();
            player1 = harness.getPlayer1();
            harness.skipMulligan();

            Permanent sinks = addSinksReady(player1);
            GameData gd = harness.getGameData();
            ManaColor manaColor = ManaColor.valueOf(color);

            harness.activateAbility(player1, 0, 0, null, null);
            harness.handleListChoice(player1, color);

            assertThat(gd.playerManaPools.get(player1.getId()).get(manaColor)).isEqualTo(1);
            assertThat(sinks.isTapped()).isTrue();
            assertThat(gd.interaction.activeInteraction()).isNull();
        }
    }

    @Test
    @DisplayName("Tresserhorn Sinks enters tapped when put onto the battlefield without being played")
    void entersTappedWithoutBeingPlayed() {
        Permanent sinks = harness.enterBattlefieldAndReturn(player1, new TresserhornSinks());

        assertThat(sinks.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A newly played Tresserhorn Sinks cannot pay its tap cost")
    void cannotActivateWhileTapped() {
        harness.setHand(player1, List.of(new TresserhornSinks()));
        harness.playLand(player1, 0);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @ParameterizedTest
    @EnumSource(value = ManaColor.class, names = {"BLACK", "RED"})
    @DisplayName("An untapped Sinks can immediately produce one snow mana of either color, but cannot tap twice")
    void producesSnowManaWithoutWaitingATurn(ManaColor color) {
        Permanent sinks = harness.addToBattlefieldAndReturn(player1, new TresserhornSinks());
        sinks.setSummoningSick(true);

        harness.activateAbility(player1, 0, 0, null, null);
        assertThat(sinks.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
        harness.handleListChoice(player1, color.name());

        assertThat(gd.playerManaPools.get(player1.getId()).get(color)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getSourceMana(ManaSourceTrait.SNOW, color)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    private Permanent addSinksReady(Player player) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player, new TresserhornSinks());
        permanent.setSummoningSick(false);
        return permanent;
    }
}
