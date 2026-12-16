package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.ChooseSubtypeAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChooseSubtypeAtResolutionEffectHandlerTest {

    @Mock private PlayerInputService playerInputService;
    @Mock private SubjectResolutionService subjectResolutionService;

    private ChooseSubtypeAtResolutionEffectHandler handler;
    private GameData gd;
    private UUID activeId;
    private UUID otherId;
    private StackEntry entry;

    @BeforeEach
    void setUp() {
        handler = new ChooseSubtypeAtResolutionEffectHandler(playerInputService, subjectResolutionService);
        activeId = UUID.randomUUID();
        otherId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", activeId, "Player1");
        entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), otherId, "Source", List.of());
    }

    @Nested
    @DisplayName("The controller's choice")
    class ControllersChoice {

        private final ChooseSubtypeAtResolutionEffect choose = ChooseSubtypeAtResolutionEffect.creatureType();

        @Test
        @DisplayName("Asks the controller, then keeps the answer on the entry")
        void asksTheControllerThenKeepsTheAnswer() {
            handler.resolve(gd, entry, choose);

            verify(playerInputService).beginSpellCreatureTypeChoice(gd, otherId);
            assertThat(gd.rerunCurrentEffectAfterInteraction).isTrue();

            gd.chosenSpellSubtype = CardSubtype.ELF;
            handler.resolve(gd, entry, choose);

            assertThat(entry.getChosenSubtype()).isEqualTo(CardSubtype.ELF);
            assertThat(gd.chosenSpellSubtype).isNull();
            assertThat(gd.rerunCurrentEffectAfterInteraction).isFalse();
        }
    }

    @Nested
    @DisplayName("The controller's choice of a land type")
    class LandTypeChoice {

        private final ChooseSubtypeAtResolutionEffect choose = ChooseSubtypeAtResolutionEffect.landType();

        @Test
        @DisplayName("Asks the controller for a land type, then keeps the answer on the entry")
        void asksForALandTypeThenKeepsTheAnswer() {
            handler.resolve(gd, entry, choose);

            verify(playerInputService).beginSpellLandTypeChoice(gd, otherId);
            verify(playerInputService, never()).beginSpellCreatureTypeChoice(gd, otherId);
            assertThat(gd.rerunCurrentEffectAfterInteraction).isTrue();

            gd.chosenSpellSubtype = CardSubtype.DESERT;
            handler.resolve(gd, entry, choose);

            assertThat(entry.getChosenSubtype()).isEqualTo(CardSubtype.DESERT);
            assertThat(gd.chosenSpellSubtype).isNull();
            assertThat(gd.rerunCurrentEffectAfterInteraction).isFalse();
        }
    }

    @Nested
    @DisplayName("The controller's choice of a nonbasic land type")
    class NonbasicLandTypeChoice {

        private final ChooseSubtypeAtResolutionEffect choose = ChooseSubtypeAtResolutionEffect.nonbasicLandType();

        @Test
        @DisplayName("Asks the controller for a nonbasic land type, then keeps the answer on the entry")
        void asksForANonbasicLandTypeThenKeepsTheAnswer() {
            handler.resolve(gd, entry, choose);

            verify(playerInputService).beginSpellNonbasicLandTypeChoice(gd, otherId);
            verify(playerInputService, never()).beginSpellLandTypeChoice(gd, otherId);
            assertThat(gd.rerunCurrentEffectAfterInteraction).isTrue();

            gd.chosenSpellSubtype = CardSubtype.DESERT;
            handler.resolve(gd, entry, choose);

            assertThat(entry.getChosenSubtype()).isEqualTo(CardSubtype.DESERT);
            assertThat(gd.chosenSpellSubtype).isNull();
            assertThat(gd.rerunCurrentEffectAfterInteraction).isFalse();
        }
    }

    @Nested
    @DisplayName("Each player's choice")
    class EachChooses {

        private final ChooseSubtypeAtResolutionEffect choose =
                ChooseSubtypeAtResolutionEffect.each(Subjects.eachPlayer());

        @BeforeEach
        void players() {
            when(subjectResolutionService.players(gd, entry, choose, Subjects.eachPlayer()))
                    .thenReturn(List.of(activeId, otherId));
        }

        @Test
        @DisplayName("Asks each player in APNAP order and keeps every answer by its chooser (CR 101.4)")
        void asksEachInTurnAndKeepsEveryAnswer() {
            handler.resolve(gd, entry, choose);
            verify(playerInputService).beginSpellCreatureTypeChoice(gd, activeId);

            gd.chosenSpellSubtype = CardSubtype.ELF;
            handler.resolve(gd, entry, choose);
            verify(playerInputService).beginSpellCreatureTypeChoice(gd, otherId);
            assertThat(gd.rerunCurrentEffectAfterInteraction).isTrue();

            gd.chosenSpellSubtype = CardSubtype.GOBLIN;
            handler.resolve(gd, entry, choose);

            assertThat(entry.getChosenSubtypes())
                    .containsEntry(activeId, CardSubtype.ELF)
                    .containsEntry(otherId, CardSubtype.GOBLIN);
            assertThat(entry.getChosenSubtype()).isNull();
            assertThat(gd.chosenSpellSubtype).isNull();
            assertThat(gd.rerunCurrentEffectAfterInteraction).isFalse();
        }

        @Test
        @DisplayName("A fresh step forgets earlier answers and a leftover type instead of taking them as the first answer")
        void freshStepStartsOver() {
            entry.getChosenSubtypes().put(activeId, CardSubtype.BEAR);
            gd.chosenSpellSubtype = CardSubtype.BEAR;

            handler.resolve(gd, entry, choose);

            assertThat(entry.getChosenSubtypes()).isEmpty();
            assertThat(gd.chosenSpellSubtype).isNull();
            verify(playerInputService).beginSpellCreatureTypeChoice(gd, activeId);
        }
    }
}
