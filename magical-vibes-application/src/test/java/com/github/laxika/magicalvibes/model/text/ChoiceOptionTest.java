package com.github.laxika.magicalvibes.model.text;

import com.github.laxika.magicalvibes.model.Card;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ChoiceOption")
class ChoiceOptionTest {

    private static final UUID CONTROLLER = UUID.randomUUID();
    private static final UUID OPPONENT = UUID.randomUUID();
    private static final String MASKED = "a face-down permanent";

    private static ChoiceOption hidden(String key, String name) {
        Card card = new Card();
        card.setName(name);
        return new ChoiceOption(key, GameText.builder().text("Exile it with ")
                .ref(new GameText.ObjectRef(card, MASKED, Set.of(CONTROLLER))).build());
    }

    private final List<ChoiceOption> twoHidden = List.of(
            hidden("angel", "Exalted Angel"), hidden("survivalist", "Ainok Survivalist"));

    @Nested
    @DisplayName("Rendering the options for a player")
    class LabelsFor {

        @Test
        @DisplayName("A player who may look reads each object's name")
        void namesEachObjectToAPlayerWhoMayLook() {
            assertThat(ChoiceOption.labelsFor(twoHidden, CONTROLLER))
                    .containsExactly("Exile it with Exalted Angel", "Exile it with Ainok Survivalist");
        }

        @Test
        @DisplayName("Options that read the same to a player are numbered apart for that player")
        void numbersIdenticalRenderingsApart() {
            assertThat(ChoiceOption.labelsFor(twoHidden, OPPONENT))
                    .containsExactly("Exile it with " + MASKED + " (1)", "Exile it with " + MASKED + " (2)");
            assertThat(ChoiceOption.labelsFor(twoHidden, null))
                    .containsExactly("Exile it with " + MASKED + " (1)", "Exile it with " + MASKED + " (2)");
        }

        @Test
        @DisplayName("Only the options that read the same are numbered")
        void leavesUniqueRenderingsAlone() {
            List<ChoiceOption> options = List.of(ChoiceOption.plain("Exile it"), hidden("angel", "Exalted Angel"),
                    hidden("survivalist", "Ainok Survivalist"));

            assertThat(ChoiceOption.labelsFor(options, OPPONENT)).containsExactly(
                    "Exile it", "Exile it with " + MASKED + " (1)", "Exile it with " + MASKED + " (2)");
        }

        @Test
        @DisplayName("A plain option is its own key and reads as it")
        void plainOptionReadsAsItsKey() {
            ChoiceOption option = ChoiceOption.plain("RED");

            assertThat(option.key()).isEqualTo("RED");
            assertThat(option.readsAsKey()).isTrue();
            assertThat(hidden("angel", "Exalted Angel").readsAsKey()).isFalse();
            assertThat(ChoiceOption.keys(ChoiceOption.plain(List.of("RED", "GREEN")))).containsExactly("RED", "GREEN");
        }
    }

    @Nested
    @DisplayName("Mapping an answer back to its key")
    class KeyFor {

        @Test
        @DisplayName("A player's answer by name maps to the option that names it")
        void mapsANameToItsKey() {
            assertThat(ChoiceOption.keyFor(twoHidden, CONTROLLER, "Exile it with Ainok Survivalist"))
                    .isEqualTo("survivalist");
        }

        @Test
        @DisplayName("Another player's numbered answer maps to the option at that number")
        void mapsANumberedLabelToItsKey() {
            assertThat(ChoiceOption.keyFor(twoHidden, OPPONENT, "Exile it with " + MASKED + " (2)"))
                    .isEqualTo("survivalist");
        }

        @Test
        @DisplayName("A label the answering player wasn't shown is rejected")
        void rejectsALabelTheAnsweringPlayerWasNotShown() {
            assertThatThrownBy(() -> ChoiceOption.keyFor(twoHidden, OPPONENT, "Exile it with Exalted Angel"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Invalid choice");
            assertThatThrownBy(() -> ChoiceOption.keyFor(twoHidden, CONTROLLER, "Exile it with " + MASKED + " (1)"))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("A key is not accepted as an answer for options that name an object")
        void rejectsAKeyForObjectOptions() {
            assertThatThrownBy(() -> ChoiceOption.keyForAnswer(twoHidden, CONTROLLER, "angel"))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Options that read as their own keys pass the answer through for the handler to check")
        void plainOptionsPassTheAnswerThrough() {
            List<ChoiceOption> colors = ChoiceOption.plain(List.of("RED", "GREEN"));

            assertThat(ChoiceOption.keyForAnswer(colors, OPPONENT, "GREEN")).isEqualTo("GREEN");
            assertThat(ChoiceOption.keyForAnswer(colors, OPPONENT, "Llanowar Elves")).isEqualTo("Llanowar Elves");
        }

        @Test
        @DisplayName("Identical plain options are mapped by their numbered labels")
        void identicalPlainOptionsAreMappedByNumber() {
            List<ChoiceOption> options = List.of(new ChoiceOption("0", GameText.plain("Forest")),
                    new ChoiceOption("1", GameText.plain("Forest")));

            assertThat(ChoiceOption.labelsFor(options, CONTROLLER)).containsExactly("Forest (1)", "Forest (2)");
            assertThat(ChoiceOption.keyForAnswer(options, CONTROLLER, "Forest (2)")).isEqualTo("1");
        }
    }
}
