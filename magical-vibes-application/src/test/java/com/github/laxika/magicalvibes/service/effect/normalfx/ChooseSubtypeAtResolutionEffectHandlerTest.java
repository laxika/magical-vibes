package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseSubtypeAtResolutionEffect;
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
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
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
    }

    private StackEntry entry(CardEffect choose) {
        entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), otherId, "Source", List.of(choose));
        entry.setResolvingEffectIndex(0);
        return entry;
    }

    private void resolve(ChooseSubtypeAtResolutionEffect choose) {
        handler.resolve(gd, entry(choose), choose);
        assertThat(entry.getEffectsToResolve()).containsExactly(choose);
        assertThat(gd.rerunCurrentEffectAfterInteraction).isFalse();
    }

    @Test
    @DisplayName("Asks the controller for a creature type and is done")
    void asksForACreatureType() {
        resolve(ChooseSubtypeAtResolutionEffect.creatureType());

        verify(playerInputService).beginSpellCreatureTypeChoice(gd, otherId, Set.of());
    }

    @Test
    @DisplayName("A creature type other than Wall is asked without Wall")
    void asksForACreatureTypeOtherThanWall() {
        resolve(ChooseSubtypeAtResolutionEffect.creatureTypeOtherThan(CardSubtype.WALL));

        verify(playerInputService).beginSpellCreatureTypeChoice(gd, otherId, Set.of(CardSubtype.WALL));
    }

    @Test
    @DisplayName("Asks the controller for a land type")
    void asksForALandType() {
        resolve(ChooseSubtypeAtResolutionEffect.landType());

        verify(playerInputService).beginSpellLandTypeChoice(gd, otherId);
        verifyNoMoreInteractions(playerInputService);
    }

    @Test
    @DisplayName("Asks the controller for a nonbasic land type")
    void asksForANonbasicLandType() {
        resolve(ChooseSubtypeAtResolutionEffect.nonbasicLandType());

        verify(playerInputService).beginSpellNonbasicLandTypeChoice(gd, otherId);
        verifyNoMoreInteractions(playerInputService);
    }

    @Test
    @DisplayName("Asks the controller for a planeswalker type")
    void asksForAPlaneswalkerType() {
        resolve(ChooseSubtypeAtResolutionEffect.planeswalkerType());

        verify(playerInputService).beginSpellPlaneswalkerTypeChoice(gd, otherId);
        verifyNoMoreInteractions(playerInputService);
    }

    @Test
    @DisplayName("Of each player, each gets a step of their own in APNAP order (CR 101.4), and earlier answers are forgotten")
    void eachPlayerGetsAStep() {
        var choose = ChooseSubtypeAtResolutionEffect.each(Subjects.eachPlayer());
        when(subjectResolutionService.players(gd, entry(choose), choose, Subjects.eachPlayer()))
                .thenReturn(List.of(activeId, otherId));
        entry.getChosenSubtypes().put(activeId, CardSubtype.BEAR);

        handler.resolve(gd, entry, choose);

        verifyNoInteractions(playerInputService);
        assertThat(entry.getChosenSubtypes()).isEmpty();
        assertThat(entry.getEffectsToResolve()).containsExactly(choose,
                choose.chosenBy(Subjects.player(activeId)), choose.chosenBy(Subjects.player(otherId)));
    }

    @Test
    @DisplayName("A later choice of one player, as in a run for each player, forgets what the player before them chose")
    void laterChoiceForgetsTheEarlierOne() {
        var choose = ChooseSubtypeAtResolutionEffect.each(Subjects.triggeringPlayer());
        when(subjectResolutionService.players(gd, entry(choose), choose, Subjects.triggeringPlayer()))
                .thenReturn(List.of(otherId));
        entry.getChosenSubtypes().put(activeId, CardSubtype.BEAR);

        handler.resolve(gd, entry, choose);

        assertThat(entry.getChosenSubtypes()).isEmpty();
        verify(playerInputService).beginSpellCreatureTypeChoice(gd, otherId, Set.of());
    }

    @Test
    @DisplayName("One of several players' steps keeps what the others answered")
    void oneOfSeveralKeepsTheOthersAnswers() {
        var choose = ChooseSubtypeAtResolutionEffect.each(Subjects.player(otherId));
        when(subjectResolutionService.players(gd, entry(choose), choose, Subjects.player(otherId)))
                .thenReturn(List.of(otherId));
        entry.getChosenSubtypes().put(activeId, CardSubtype.BEAR);

        handler.resolve(gd, entry, choose);

        assertThat(entry.getChosenSubtypes()).containsOnly(Map.entry(activeId, CardSubtype.BEAR));
    }
}
