package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SuspectEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SuspectEffectHandlerTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private SubjectResolutionService subjectResolutionService;

    private final SuspectEffect suspect = new SuspectEffect(Subjects.thisWay(StepKind.CHOOSE));
    private SuspectEffectHandler handler;
    private GameData gd;
    private UUID controllerId;
    private StackEntry entry;

    @BeforeEach
    void setUp() {
        handler = new SuspectEffectHandler(gameQueryService, gameLogService, subjectResolutionService);
        controllerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", controllerId, "Player1");
        Card source = new Card();
        source.setName("Frantic Scapegoat");
        entry = new StackEntry(StackEntryType.SORCERY_SPELL, source, controllerId, "spell", List.of(suspect));
    }

    private Permanent creature(String name) {
        Card card = new Card();
        card.setName(name);
        Permanent permanent = new Permanent(card);
        lenient().when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
        lenient().when(gameQueryService.isCreature(gd, permanent)).thenReturn(true);
        lenient().when(gameQueryService.findPermanentController(gd, permanent.getId())).thenReturn(controllerId);
        return permanent;
    }

    @Test
    @DisplayName("Records the creatures it suspected and their controller as a SUSPECT step")
    void recordsSuspectedCreatures() {
        Permanent first = creature("First");
        Permanent second = creature("Second");
        when(subjectResolutionService.permanents(gd, entry, suspect, suspect.subject()))
                .thenReturn(List.of(first, second));

        handler.resolve(gd, entry, suspect);

        assertThat(first.isSuspected()).isTrue();
        assertThat(second.isSuspected()).isTrue();
        assertThat(entry.getResolutionResults().outcome(StepKind.SUSPECT).objectIds())
                .containsExactly(first.getId(), second.getId());
        assertThat(entry.getResolutionResults().outcome(StepKind.SUSPECT).playerIds()).containsExactly(controllerId);
    }

    @Test
    @DisplayName("A creature that is already suspected isn't suspected again and isn't recorded")
    void alreadySuspectedIsNotRecorded() {
        Permanent suspected = creature("Suspected");
        suspected.setSuspected(true);
        when(subjectResolutionService.permanents(gd, entry, suspect, suspect.subject()))
                .thenReturn(List.of(suspected));

        handler.resolve(gd, entry, suspect);

        assertThat(suspected.isSuspected()).isTrue();
        assertThat(entry.getResolutionResults().outcome(StepKind.SUSPECT).amount()).isZero();
        assertThat(entry.getResolutionResults().outcome(StepKind.SUSPECT).objectIds()).isEmpty();
    }

    @Test
    @DisplayName("A creature that can't become suspected isn't recorded")
    void cantBecomeSuspectedIsNotRecorded() {
        Permanent shielded = creature("Shielded");
        when(gameQueryService.cantBecomeSuspected(gd, shielded)).thenReturn(true);
        when(subjectResolutionService.permanents(gd, entry, suspect, suspect.subject()))
                .thenReturn(List.of(shielded));

        handler.resolve(gd, entry, suspect);

        assertThat(shielded.isSuspected()).isFalse();
        assertThat(entry.getResolutionResults().outcome(StepKind.SUSPECT).objectIds()).isEmpty();
    }
}
