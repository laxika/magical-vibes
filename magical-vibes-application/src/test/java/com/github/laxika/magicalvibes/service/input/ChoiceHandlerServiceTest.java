package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ChoiceHandlerService")
class ChoiceHandlerServiceTest {

    @Nested
    @DisplayName("Renumbering a trigger-order option")
    class RenumberedTriggerOption {

        @Test
        @DisplayName("A plain option is renumbered and stays its own key")
        void plainOptionIsRenumberedAsItsOwnKey() {
            ChoiceOption renumbered = ChoiceHandlerService.renumberedTriggerOption(
                    ChoiceOption.plain("3: Soul Warden's ability"), 1);

            assertThat(renumbered).isEqualTo(ChoiceOption.plain("1: Soul Warden's ability"));
        }

        @Test
        @DisplayName("An option naming a face-down permanent keeps its key and its reference")
        void objectOptionKeepsItsKeyAndReference() {
            UUID controller = UUID.randomUUID();
            Card card = new Card();
            card.setName("Exalted Angel");
            ChoiceOption option = new ChoiceOption("copy-2", GameText.builder().text("2: Fling targeting ")
                    .ref(new GameText.ObjectRef(card, "a face-down permanent", Set.of(controller))).build());

            ChoiceOption renumbered = ChoiceHandlerService.renumberedTriggerOption(option, 1);

            assertThat(renumbered.key()).isEqualTo("copy-2");
            assertThat(renumbered.label().renderFor(controller)).isEqualTo("1: Fling targeting Exalted Angel");
            assertThat(renumbered.label().renderPublic()).isEqualTo("1: Fling targeting a face-down permanent");
        }
    }
}
