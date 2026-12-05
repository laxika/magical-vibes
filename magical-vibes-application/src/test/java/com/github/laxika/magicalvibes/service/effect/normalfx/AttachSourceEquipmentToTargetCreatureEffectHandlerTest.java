package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttachSourceEquipmentToTargetCreatureEffectHandlerTest {

    @Mock private SubjectResolutionService subjectResolutionService;
    @Mock private GameLogService gameLogService;
    @Mock private EquipSupport equipSupport;
    @Mock private GameQueryService gameQueryService;

    private AttachSourceEquipmentToTargetCreatureEffectHandler handler;
    private GameData gd;
    private UUID controllerId;

    @BeforeEach
    void setUp() {
        handler = new AttachSourceEquipmentToTargetCreatureEffectHandler(subjectResolutionService, gameLogService,
                equipSupport, gameQueryService);
        controllerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", controllerId, "Player1");
    }

    private static Permanent permanent(String name) {
        Card card = new Card();
        card.setName(name);
        return new Permanent(card);
    }

    @Nested
    @DisplayName("Each chosen to its own host")
    class EachChosenToItsHost {

        private final Permanent firstToken = permanent("Dwarf Berserker A");
        private final Permanent secondToken = permanent("Dwarf Berserker B");
        private final Permanent sword = permanent("Sword");
        private final Permanent axe = permanent("Axe");
        private final AttachSourceEquipmentToTargetCreatureEffect attach =
                AttachSourceEquipmentToTargetCreatureEffect.eachChosenToItsHost();
        private StackEntry entry;

        @BeforeEach
        void setUpChoice() {
            Card source = new Card();
            source.setName("Reckless Crew");
            entry = new StackEntry(StackEntryType.SORCERY_SPELL, source, controllerId, "spell", List.of(attach));
            entry.recordStep(StepKind.CHOOSE, StepOutcome.ofChoices(List.of(
                    StepOutcome.Choice.of(controllerId, sword.getId(), firstToken.getId()),
                    StepOutcome.Choice.of(controllerId, axe.getId(), secondToken.getId())), List.of(controllerId)));
            for (Permanent permanent : List.of(firstToken, secondToken, sword, axe)) {
                when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent);
            }
        }

        @Test
        @DisplayName("Every pair is judged before any attachment moves, then each is attached to its own host")
        void judgesEveryPairBeforeAttaching() {
            when(equipSupport.canAttach(gd, sword, firstToken)).thenReturn(true);
            when(equipSupport.canAttach(gd, axe, secondToken)).thenReturn(true);
            when(equipSupport.attach(eq(gd), any(), any())).thenReturn(true);

            handler.resolve(gd, entry, attach);

            InOrder order = inOrder(equipSupport);
            order.verify(equipSupport).canAttach(gd, sword, firstToken);
            order.verify(equipSupport).canAttach(gd, axe, secondToken);
            order.verify(equipSupport).attach(gd, sword, firstToken.getId());
            order.verify(equipSupport).attach(gd, axe, secondToken.getId());
            assertThat(entry.getResolutionResults().outcome(StepKind.ATTACH).objectIds())
                    .containsExactly(sword.getId(), axe.getId());
        }

        @Test
        @DisplayName("An attachment that can't be attached to its host doesn't move; the others still do")
        void illegalPairDoesNotMove() {
            when(equipSupport.canAttach(gd, sword, firstToken)).thenReturn(true);
            when(equipSupport.canAttach(gd, axe, secondToken)).thenReturn(false);
            when(equipSupport.attach(gd, sword, firstToken.getId())).thenReturn(true);

            handler.resolve(gd, entry, attach);

            verify(equipSupport, never()).attach(gd, axe, secondToken.getId());
            assertThat(entry.getResolutionResults().outcome(StepKind.ATTACH).objectIds())
                    .containsExactly(sword.getId());
        }
    }

    @Test
    @DisplayName("Each chosen to its own host names no host of its own")
    void eachToItsHostNamesNoHost() {
        assertThatThrownBy(() -> new AttachSourceEquipmentToTargetCreatureEffect(null, false, null,
                Subjects.thisWay(StepKind.CHOOSE),
                Subjects.source(), null, true))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
