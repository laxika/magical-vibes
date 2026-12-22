package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.r.RealityRipple;
import com.github.laxika.magicalvibes.model.CardColor;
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

@CardUsed({AlloyGolem.class, Clone.class, Humility.class, RealityRipple.class})
class AlloyGolemTest extends BaseCardTest {

    @Test
    @DisplayName("Chooses a color as it enters and becomes that color")
    void choosesColorOnEntry() {
        harness.setHand(player1, List.of(new AlloyGolem()));
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class))
                .isNotNull();
        harness.handleListChoice(player1, "RED");

        Permanent golem = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(golem.getChosenColors()).containsExactly(CardColor.RED);
        assertThat(gqs.getEffectiveColors(gd, golem)).containsExactly(CardColor.RED);
    }

    @ParameterizedTest
    @EnumSource(CardColor.class)
    @DisplayName("Each of the five colors can be chosen without creating an ETB trigger")
    void canChooseEachColor(CardColor color) {
        harness.setHand(player1, List.of(new AlloyGolem()));
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        PendingInteraction.ColorChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.options()).containsExactlyInAnyOrder("WHITE", "BLUE", "BLACK", "RED", "GREEN");
        assertThat(gd.stack).isEmpty();

        harness.handleListChoice(player1, color.name());

        Permanent golem = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(gqs.getEffectiveColors(gd, golem)).containsExactly(color);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Separate copies retain their own chosen colors")
    void copiesChooseColorsIndependently() {
        harness.setHand(player1, List.of(new AlloyGolem(), new AlloyGolem()));
        harness.addMana(player1, ManaColor.COLORLESS, 12);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLUE");

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "GREEN");

        List<Permanent> golems = gd.playerBattlefields.get(player1.getId());
        assertThat(golems).hasSize(2);
        assertThat(gqs.getEffectiveColors(gd, golems.get(0))).containsExactly(CardColor.BLUE);
        assertThat(gqs.getEffectiveColors(gd, golems.get(1))).containsExactly(CardColor.GREEN);
    }

    @Test
    @DisplayName("A Clone entering as a copy of it chooses its own color")
    void cloneChoosesItsOwnColor() {
        Permanent golem = castGolem("RED");

        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, golem.getId());
        harness.handleListChoice(player1, "GREEN");

        Permanent copy = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> !permanent.getId().equals(golem.getId()))
                .findFirst().orElseThrow();
        assertThat(gqs.getEffectiveColors(gd, copy)).containsExactly(CardColor.GREEN);
        assertThat(gqs.getEffectiveColors(gd, golem)).containsExactly(CardColor.RED);
    }

    @Test
    @DisplayName("Keeps its chosen color without a new choice when it phases in")
    void keepsColorThroughPhasing() {
        Permanent golem = castGolem("BLACK");

        harness.setHand(player1, List.of(new RealityRipple()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, golem.getId());
        harness.assertNotOnBattlefield(player1, "Alloy Golem");
        harness.performUntapStep(player1);

        harness.assertOnBattlefield(player1, "Alloy Golem");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(gqs.getEffectiveColors(gd, golem)).containsExactly(CardColor.BLACK);
    }

    @Test
    @DisplayName("Stays the chosen color after a later Humility removes its abilities")
    void keepsColorUnderLaterHumility() {
        Permanent golem = castGolem("RED");

        harness.addToBattlefield(player2, new Humility());

        assertThat(gqs.getEffectivePower(gd, golem)).isEqualTo(1);
        assertThat(gqs.getEffectiveColors(gd, golem)).containsExactly(CardColor.RED);
    }

    @Test
    @DisplayName("Enters colorless without a color choice while Humility removes its abilities")
    void choosesNoColorUnderEarlierHumility() {
        harness.addToBattlefield(player2, new Humility());

        harness.castFromHand(player1, new AlloyGolem(), "{6}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(gqs.getEffectiveColors(gd, findPermanent(player1, "Alloy Golem"))).isEmpty();
    }

    private Permanent castGolem(String color) {
        harness.castFromHand(player1, new AlloyGolem(), "{6}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, color);
        return findPermanent(player1, "Alloy Golem");
    }
}
