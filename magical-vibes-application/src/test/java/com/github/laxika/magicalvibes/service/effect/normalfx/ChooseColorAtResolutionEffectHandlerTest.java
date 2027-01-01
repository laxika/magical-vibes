package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseColorAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChooseColorAtResolutionEffectHandlerTest {

    @Mock private PlayerInputService playerInputService;
    @Mock private SubjectResolutionService subjectResolutionService;

    private ChooseColorAtResolutionEffectHandler handler;
    private GameData gd;
    private UUID activeId;
    private UUID otherId;
    private StackEntry entry;

    @BeforeEach
    void setUp() {
        handler = new ChooseColorAtResolutionEffectHandler(playerInputService, subjectResolutionService);
        activeId = UUID.randomUUID();
        otherId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", activeId, "Player1");
    }

    private StackEntry entry(CardEffect choose) {
        entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), otherId, "Source", List.of(choose));
        entry.setResolvingEffectIndex(0);
        return entry;
    }

    @Test
    @DisplayName("Asks the controller for a color and is done")
    void asksTheController() {
        var choose = new ChooseColorAtResolutionEffect();

        handler.resolve(gd, entry(choose), choose);

        verify(playerInputService).beginSpellColorChoice(gd, otherId);
        assertThat(entry.getEffectsToResolve()).containsExactly(choose);
        assertThat(gd.rerunCurrentEffectAfterInteraction).isFalse();
    }

    @Test
    @DisplayName("Of each player, each gets a step of their own in APNAP order (CR 101.4), and earlier answers are forgotten")
    void eachPlayerGetsAStep() {
        var choose = ChooseColorAtResolutionEffect.each(Subjects.eachPlayer());
        when(subjectResolutionService.players(gd, entry(choose), choose, Subjects.eachPlayer()))
                .thenReturn(List.of(activeId, otherId));
        entry.getChosenColors().put(activeId, CardColor.BLUE);

        handler.resolve(gd, entry, choose);

        verifyNoInteractions(playerInputService);
        assertThat(entry.getChosenColors()).isEmpty();
        assertThat(entry.getEffectsToResolve()).containsExactly(choose,
                ChooseColorAtResolutionEffect.each(Subjects.player(activeId)),
                ChooseColorAtResolutionEffect.each(Subjects.player(otherId)));
    }

    @Test
    @DisplayName("One player's step asks them and keeps what the others answered")
    void oneOfSeveralIsAsked() {
        var choose = ChooseColorAtResolutionEffect.each(Subjects.player(otherId));
        when(subjectResolutionService.players(gd, entry(choose), choose, Subjects.player(otherId)))
                .thenReturn(List.of(otherId));
        entry.getChosenColors().put(activeId, CardColor.BLUE);

        handler.resolve(gd, entry, choose);

        verify(playerInputService).beginSpellColorChoice(gd, otherId);
        assertThat(entry.getChosenColors()).containsOnly(Map.entry(activeId, CardColor.BLUE));
    }
}
