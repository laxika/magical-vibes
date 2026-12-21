package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCopyRider;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaRider;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A mana colour choice adds its mana with what its source was (CR 106.3) and with the riders the mana carries
 * (CR 106.6a), for the choices no printed card reaches yet.
 */
@DisplayName("Mana colour choices with a provenance")
class ManaColorChoiceProvenanceTest extends BaseCardTest {

    private static final ManaProvenance SNOW_ARTIFACT =
            ManaProvenance.of(ManaSourceTrait.SNOW, ManaSourceTrait.ARTIFACT);

    @Test
    @DisplayName("A restricted colour choice adds every pick with its source's traits and its riders")
    void restrictedChoiceAddsEveryPickWithItsProvenanceAndRiders() {
        ManaRider copyRider = new ManaRider.Copy(ManaCopyRider.INSTANT_OR_SORCERY_SPELL);
        beginColorChoice(new ChoiceContext.RestrictedManaColorChoice(player1.getId(), 2, SNOW_ARTIFACT,
                        List.of(ManaColor.RED, ManaColor.GREEN), new ManaRestriction.LegendarySpells())
                        .withRiders(Set.of(copyRider)),
                List.of("RED", "GREEN"));

        harness.handleListChoice(player1, "RED");
        harness.handleListChoice(player1, "GREEN");

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        for (ManaColor color : List.of(ManaColor.RED, ManaColor.GREEN)) {
            assertThat(pool.getRestrictedMana(ManaRestriction.LegendarySpells.class::isInstance, color)).isEqualTo(1);
            assertThat(pool.getRiderMana(copyRider, color)).isEqualTo(1);
            assertThat(pool.getSourceMana(ManaSourceTrait.SNOW, color)).isEqualTo(1);
            assertThat(pool.getSourceMana(ManaSourceTrait.ARTIFACT, color)).isEqualTo(1);
        }
    }

    @Test
    @DisplayName("Commander-counter mana is added with its source's traits")
    void commanderCounterChoiceAddsManaWithItsProvenance() {
        beginColorChoice(new ChoiceContext.CommanderCounterManaColorChoice(player1.getId(), 1, null, SNOW_ARTIFACT),
                List.of("BLUE"));

        harness.handleListChoice(player1, "BLUE");

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRiderMana(new ManaRider.CommanderCounters(), ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.getSourceMana(ManaSourceTrait.SNOW, ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.getSourceMana(ManaSourceTrait.ARTIFACT, ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A spells-only colour choice refuses colorless, which it didn't offer, and stays awaited")
    void spellOnlyChoiceRefusesAnUnofferedColorless() {
        beginColorChoice(new ChoiceContext.SpellOnlyManaColorChoice(player1.getId(), SNOW_ARTIFACT, 1, false),
                List.of("WHITE", "BLUE", "BLACK", "RED", "GREEN"));
        PendingInteraction active = gd.interaction.activeInteraction();

        assertThatThrownBy(() -> gs.handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ListOptionChosen("COLORLESS")))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(gd.interaction.activeInteraction()).isSameAs(active);
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.getRestrictedMana(ManaRestriction.Spells.class::isInstance, ManaColor.COLORLESS)).isZero();
    }

    private void beginColorChoice(ChoiceContext context, List<String> colors) {
        gd.interaction.beginInteraction(new PendingInteraction.ColorChoice(
                player1.getId(), null, null, context, colors, "Choose a color of mana to add."));
    }
}
