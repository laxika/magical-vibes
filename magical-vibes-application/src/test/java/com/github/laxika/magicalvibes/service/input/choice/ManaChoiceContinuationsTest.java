package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaRider;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The mana colour choices answered through {@link ChosenManaContinuation}, {@link ManaColorChoiceContinuation},
 * {@link DifferentColorManaContinuation}, {@link FixedManaColorThenEffectsContinuation} and
 * {@link RemoveCountersForManaContinuation}: a colour the record's own options exclude is refused with the same prompt
 * still awaited, and an accepted colour adds its mana and asks for the next one or ends.
 */
@DisplayName("Mana choice continuations")
class ManaChoiceContinuationsTest extends BaseCardTest {

    private PendingInteraction begin(ChoiceContext context, List<String> keys) {
        gd.interaction.beginInteraction(new PendingInteraction.ColorChoice(
                player1.getId(), null, null, context, keys, "Choose a color of mana to add."));
        return gd.interaction.activeInteraction();
    }

    private void assertRefusedAndStillAwaited(PendingInteraction active, String key) {
        assertThatThrownBy(() -> gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ListOptionChosen(key)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(gd.interaction.activeInteraction()).isSameAs(active);
        assertThat(pool().getTotalAllMana()).isZero();
    }

    private ManaPool pool() {
        return gd.playerManaPools.get(player1.getId());
    }

    @Nested
    @DisplayName("A colour outside the record's own options")
    class RefusedColors {

        @Test
        @DisplayName("A fixed-combination mana colour choice refuses a listed colour outside its combination")
        void fixedCombinationRefusesAColorOutsideIt() {
            PendingInteraction active = begin(ChoiceContext.ManaColorChoice.builder().playerId(player1.getId())
                    .amount(1).fixedColorOptions(List.of(ManaColor.RED, ManaColor.GREEN)).build(),
                    List.of("RED", "GREEN", "BLUE"));

            assertRefusedAndStillAwaited(active, "BLUE");
        }

        @Test
        @DisplayName("A \"different colors\" pick refuses a colour an earlier pick already took")
        void differentColorsRefusesARepeatedColor() {
            PendingInteraction active = begin(ChoiceContext.ManaColorChoice.builder().playerId(player1.getId())
                    .amount(1).fixedColorOptions(List.of(ManaColor.RED)).differentColors(true).build(),
                    List.of("RED", "GREEN"));

            assertRefusedAndStillAwaited(active, "GREEN");
        }

        @Test
        @DisplayName("Commander-identity mana refuses a colour outside the commander's colours")
        void commanderIdentityRefusesAColorOutsideTheIdentity() {
            PendingInteraction active = begin(new ChoiceContext.CommanderIdentityManaColorChoice(player1.getId(), 1,
                    List.of(ManaColor.WHITE), ManaProvenance.NONE), List.of("WHITE", "BLACK"));

            assertRefusedAndStillAwaited(active, "BLACK");
        }

        @Test
        @DisplayName("An enchanted land's mana cost refuses a colour its next symbol doesn't allow")
        void enchantedManaCostRefusesAColorTheSymbolDoesNotAllow() {
            PendingInteraction active = begin(new ChoiceContext.EnchantedManaCostChoice(player1.getId(),
                    List.of(List.of(new ManaCost.ManaProductionOption(ManaColor.RED, 1))), ManaProvenance.NONE),
                    List.of("RED", "BLUE"));

            assertRefusedAndStillAwaited(active, "BLUE");
        }

        @Test
        @DisplayName("A persistent mana distribution refuses a colour it doesn't distribute")
        void persistentDistributionRefusesAnUndistributedColor() {
            PendingInteraction active = begin(new ChoiceContext.PersistentManaDistributionChoice(player1.getId(), 2,
                    List.of(ManaColor.GREEN)), List.of("GREEN", "WHITE"));

            assertRefusedAndStillAwaited(active, "WHITE");
        }

        @Test
        @DisplayName("A triggered mana ability's fixed colours refuse a colour outside them")
        void fixedColorThenEffectsRefusesAColorOutsideItsColors() {
            StackEntry followUp = new StackEntry(StackEntryType.ACTIVATED_ABILITY, new Card(), player1.getId(),
                    "Follow-up", List.of());
            PendingInteraction active = begin(new ChoiceContext.FixedManaColorThenEffectsChoice(player1.getId(),
                    List.of(ManaColor.BLACK), 1, followUp), List.of("BLACK", "RED"));

            assertRefusedAndStillAwaited(active, "RED");
        }

        @Test
        @DisplayName("A storage land's counter count refuses an answer that isn't a number")
        void removeCountersForManaRefusesANonNumber() {
            PendingInteraction active = begin(new ChoiceContext.RemoveCountersForManaChoice(player1.getId(),
                    java.util.UUID.randomUUID(), List.of(ManaColor.BLUE), CounterType.STORAGE, 1),
                    List.of("0", "1", "many"));

            assertRefusedAndStillAwaited(active, "many");
        }
    }

    @Nested
    @DisplayName("An accepted colour")
    class AcceptedColors {

        @Test
        @DisplayName("Two different colours of creature-or-enchantment mana are asked one after the other")
        void differentColorManaAsksForTheSecondColor() {
            begin(new ChoiceContext.DifferentColorManaChoice(player1.getId(), 1, null, null), List.of("RED", "GREEN"));

            harness.handleListChoice(player1, "RED");

            PendingInteraction.ColorChoice second = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            assertThat(second.keys()).doesNotContain("RED").contains("GREEN");
            harness.handleListChoice(player1, "GREEN");

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            for (ManaColor color : List.of(ManaColor.RED, ManaColor.GREEN)) {
                assertThat(pool().getRestrictedMana(ManaRestriction.CreatureOrEnchantmentSpells.class::isInstance,
                        color)).isEqualTo(1);
            }
        }

        @Test
        @DisplayName("A persistent mana distribution asks for each mana until every one is assigned")
        void persistentDistributionAsksUntilEveryManaIsAssigned() {
            begin(new ChoiceContext.PersistentManaDistributionChoice(player1.getId(), 2,
                    List.of(ManaColor.GREEN, ManaColor.WHITE)), List.of("GREEN", "WHITE"));

            harness.handleListChoice(player1, "GREEN");
            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context())
                    .isInstanceOf(ChoiceContext.PersistentManaDistributionChoice.class);
            harness.handleListChoice(player1, "WHITE");

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(pool().get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool().get(ManaColor.WHITE)).isEqualTo(1);
        }

        @Test
        @DisplayName("Creature-counter mana is added with its rider")
        void creatureCounterManaIsAddedWithItsRider() {
            begin(new ChoiceContext.CreatureCounterManaColorChoice(player1.getId(), ManaProvenance.NONE, 2),
                    List.of("WHITE", "BLUE", "BLACK", "RED", "GREEN"));

            harness.handleListChoice(player1, "BLACK");

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(pool().getRiderMana(new ManaRider.AdditionalCounter(ManaRider.CounterSpells.CREATURE),
                    ManaColor.BLACK)).isEqualTo(2);
        }

        @Test
        @DisplayName("A triggered mana ability's fixed colour adds its mana")
        void fixedColorThenEffectsAddsItsMana() {
            StackEntry followUp = new StackEntry(StackEntryType.ACTIVATED_ABILITY, new Card(), player1.getId(),
                    "Follow-up", List.of());
            begin(new ChoiceContext.FixedManaColorThenEffectsChoice(player1.getId(), List.of(ManaColor.BLACK,
                    ManaColor.RED), 2, followUp), List.of("BLACK", "RED"));

            harness.handleListChoice(player1, "RED");

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(pool().get(ManaColor.RED)).isEqualTo(2);
        }
    }
}
