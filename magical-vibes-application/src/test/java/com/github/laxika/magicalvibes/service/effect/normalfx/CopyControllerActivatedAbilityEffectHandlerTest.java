package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CopyAbilityRetargetEffect;
import com.github.laxika.magicalvibes.model.effect.PsychicBattleRetargetEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@link CopyControllerActivatedAbilityEffectHandler#copy} with the real {@link CopySupport} staging: a copy whose
 * controller may choose new targets waits off the stack until they are decided (CR 707.10c).
 */
@ExtendWith(MockitoExtension.class)
class CopyControllerActivatedAbilityEffectHandlerTest {

    @Mock private GameLogService gameLogService;
    @Mock private PsychicBattleSupport psychicBattleSupport;
    @Mock private TargetTriggers targetTriggers;

    private CopySupport copySupport;
    private CopyControllerActivatedAbilityEffectHandler handler;
    private GameData gd;
    private UUID you;
    private StackEntry copier;

    @BeforeEach
    void setUp() {
        copySupport = new CopySupport(targetTriggers);
        handler = new CopyControllerActivatedAbilityEffectHandler(gameLogService, copySupport, psychicBattleSupport,
                targetTriggers);
        you = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", you, "You");
        copier = TestStackDoor.triggered(card("Resonator"), you, "Resonator's ability", List.of());
    }

    @Test
    @DisplayName("A single-target copy waits off the stack behind a choose-a-new-target prompt")
    void stagesASingleTargetCopyBehindItsRetargetPrompt() {
        StackEntry original = ability(UUID.randomUUID());

        handler.copy(gd, copier, original, you, null);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.stagedCopies).hasSize(1);
        StackEntry copy = gd.stagedCopies.getFirst();
        assertThat(copy.isCopy()).isTrue();
        PendingMayAbility prompt = gd.pendingMayAbilities.getFirst();
        assertThat(prompt.effects()).singleElement().isInstanceOf(CopyAbilityRetargetEffect.class);
        assertThat(prompt.targetCardId()).isEqualTo(copy.getTargetableId());
        verifyNoInteractions(targetTriggers);
    }

    @Test
    @DisplayName("A staged copy enters the stack and makes its final target a target once its prompt is answered")
    void committedCopyEntersTheStackWithItsFinalTarget() {
        StackEntry original = ability(UUID.randomUUID());
        handler.copy(gd, copier, original, you, null);
        StackEntry copy = gd.stagedCopies.getFirst();
        UUID newTarget = UUID.randomUUID();
        copy.setTargetId(newTarget);

        copySupport.commitDecidedStagedCopies(gd);
        assertThat(gd.stack).isEmpty();

        gd.pendingMayAbilities.removeFirst();
        copySupport.commitDecidedStagedCopies(gd);

        assertThat(gd.stagedCopies).isEmpty();
        assertThat(gd.stack).containsExactly(copy);
        assertThat(copy.getTargetId()).isEqualTo(newTarget);
        verify(targetTriggers).checkBecomesTargetOfAbilityTriggers(gd, copy);
    }

    @Test
    @DisplayName("A copy with several targets waits off the stack behind its first per-target prompt")
    void stagesAMultiTargetCopyBehindItsPerTargetPrompt() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        StackEntry original = ability(first);
        when(psychicBattleSupport.targetIds(any())).thenReturn(List.of(first, second));
        when(psychicBattleSupport.nextChoicePrompt(same(gd), same(copier.getCard()), same(you), any()))
                .thenAnswer(call -> {
                    StackEntry copy = call.getArgument(3);
                    return new PendingMayAbility(copier.getCard(), you,
                            List.of(new PsychicBattleRetargetEffect(copy.getTargetableId(), 0, List.of(first, second))),
                            GameText.plain("Change the target?"));
                });

        handler.copy(gd, copier, original, you, null);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.stagedCopies).hasSize(1);
        assertThat(gd.pendingMayAbilities.getFirst().effects()).singleElement()
                .isInstanceOf(PsychicBattleRetargetEffect.class);
        verifyNoInteractions(targetTriggers);
    }

    @Test
    @DisplayName("A copy none of whose targets can change goes onto the stack at once and makes them its targets")
    void putsACopyWithUnchangeableTargetsOntoTheStack() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        StackEntry original = ability(first);
        when(psychicBattleSupport.targetIds(any())).thenReturn(List.of(first, second));
        when(psychicBattleSupport.nextChoicePrompt(same(gd), same(copier.getCard()), same(you), any()))
                .thenReturn(null);

        handler.copy(gd, copier, original, you, null);

        assertThat(gd.stagedCopies).isEmpty();
        assertThat(gd.pendingMayAbilities).isEmpty();
        StackEntry copy = gd.stack.getLast();
        assertThat(copy.isCopy()).isTrue();
        verify(targetTriggers).checkBecomesTargetOfAbilityTriggers(gd, copy);
    }

    @Test
    @DisplayName("A copy of an ability without targets goes onto the stack at once with no prompt")
    void putsANonTargetingCopyOntoTheStack() {
        StackEntry original = ability(null);
        original.setNonTargeting(true);

        handler.copy(gd, copier, original, you, null);

        assertThat(gd.stagedCopies).isEmpty();
        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.stack).singleElement().matches(StackEntry::isCopy);
        verifyNoInteractions(targetTriggers);
    }

    @Test
    @DisplayName("Nothing is copied when the ability's source can't be copied")
    void copiesNothingWhenTheSourceCantBeCopied() {
        Card uncopyable = card("Pinger");
        uncopyable.setCantBeCopied(true);
        StackEntry original = ability(uncopyable, UUID.randomUUID());

        handler.copy(gd, copier, original, you, null);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.stagedCopies).isEmpty();
        assertThat(gd.pendingMayAbilities).isEmpty();
    }

    private StackEntry ability(UUID targetId) {
        return ability(card("Pinger"), targetId);
    }

    private StackEntry ability(Card source, UUID targetId) {
        StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, source, you, "Pinger's ability",
                List.of());
        entry.setTargetId(targetId);
        return entry;
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }
}
