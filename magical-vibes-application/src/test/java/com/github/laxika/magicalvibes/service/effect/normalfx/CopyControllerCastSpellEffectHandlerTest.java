package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CopyControllerCastSpellEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CopyControllerCastSpellEffectHandlerTest {

    @Mock private GameLogService gameLogService;
    @Mock private PsychicBattleSupport psychicBattleSupport;
    @Mock private AmountEvaluationService amountEvaluationService;
    @Mock private TargetTriggers targetTriggers;

    private CopyControllerCastSpellEffectHandler handler;
    private GameData gd;
    private UUID you;

    @BeforeEach
    void setUp() {
        handler = new CopyControllerCastSpellEffectHandler(gameLogService, new CopySupport(), psychicBattleSupport,
                amountEvaluationService, targetTriggers);
        you = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", you, "You");
    }

    @Test
    @DisplayName("A copy with a colour has that colour only")
    void theCopyHasTheGivenColour() {
        StackEntry spell = spell(null);
        gd.stack.add(spell);
        StackEntry fork = spell(null);

        handler.resolve(gd, fork, copy(spell, false, CardColor.RED));

        StackEntry copy = gd.stack.getLast();
        assertThat(copy.isCopy()).isTrue();
        assertThat(copy.getCard().getColors()).containsExactly(CardColor.RED);
    }

    @Test
    @DisplayName("A copy put on the stack at once with the original's target makes it the target of a spell")
    void aCopyKeepingItsTargetFiresBecomesTheTargetTriggers() {
        StackEntry spell = spell(UUID.randomUUID());
        gd.stack.add(spell);
        StackEntry myojin = spell(null);

        handler.resolve(gd, myojin, copy(spell, false, null));

        StackEntry copy = gd.stack.getLast();
        assertThat(copy.getTargetId()).isEqualTo(spell.getTargetId());
        verify(targetTriggers).checkBecomesTargetOfSpellTriggers(same(gd), same(copy));
    }

    @Test
    @DisplayName("A copy waiting for its new targets fires no becomes-the-target trigger yet")
    void aCopyWaitingForNewTargetsFiresNoTargetTriggers() {
        StackEntry spell = spell(UUID.randomUUID());
        gd.stack.add(spell);
        StackEntry twincast = spell(null);

        handler.resolve(gd, twincast, copy(spell, true, null));

        assertThat(gd.stagedCopies).hasSize(1);
        verify(targetTriggers, never()).checkBecomesTargetOfSpellTriggers(any(), any());
    }

    private CopyControllerCastSpellEffect copy(StackEntry spell, boolean mayChooseNewTargets, CardColor color) {
        return new CopyControllerCastSpellEffect(spell, you, Set.of(), Set.of(), Set.of(), false,
                mayChooseNewTargets, false, false, false, false, List.of(), null, null, 1, null, color);
    }

    private StackEntry spell(UUID targetId) {
        Card card = new Card();
        card.setName("Shock");
        card.setType(CardType.INSTANT);
        card.setColor(CardColor.GREEN);
        card.setColors(List.of(CardColor.GREEN));
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card, you, "Shock", List.of());
        entry.setTargetId(targetId);
        return entry;
    }
}
