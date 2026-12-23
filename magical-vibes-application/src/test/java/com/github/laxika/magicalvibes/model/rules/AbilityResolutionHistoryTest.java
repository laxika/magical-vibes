package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.condition.NthAbilityResolutionThisTurn;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AbilityResolutionHistoryTest {

    private final UUID controller = UUID.randomUUID();
    private final UUID source = UUID.randomUUID();
    private final CardEffect counted = new ConditionalEffect(new NthAbilityResolutionThisTurn(2), new SurveilEffect(1));
    private final CardEffect uncounted = new SurveilEffect(1);

    @Test
    @DisplayName("Only the resolutions of the permanent's abilities that count their resolutions are counted")
    void countsResolutionCountingAbilitiesOfThePermanent() {
        TurnHistory history = TurnHistory.EMPTY
                .append(new SpellEvent.AbilityResolved(source, controller, List.of(counted), "a"), controller)
                .append(new SpellEvent.AbilityResolved(source, controller, List.of(uncounted), null), controller)
                .append(new SpellEvent.AbilityResolved(UUID.randomUUID(), controller, List.of(counted), "a"), controller)
                .append(new SpellEvent.AbilityResolved(source, controller, List.of(counted), "a"), controller);

        assertThat(AbilityResolutionHistory.countedResolutions(history, source)).isEqualTo(2);
        assertThat(AbilityResolutionHistory.countedResolutions(history, null)).isZero();
        assertThat(AbilityResolutionHistory.countedResolutions(TurnHistory.EMPTY, source)).isZero();
    }

    @Test
    @DisplayName("Each of a permanent's resolution-counting abilities counts only its own resolutions")
    void countsEachAbilityOnItsOwn() {
        TurnHistory history = TurnHistory.EMPTY
                .append(new SpellEvent.AbilityResolved(source, controller, List.of(counted), "a"), controller)
                .append(new SpellEvent.AbilityResolved(source, controller, List.of(counted), "a"), controller)
                .append(new SpellEvent.AbilityResolved(source, controller, List.of(counted), "b"), controller);

        assertThat(AbilityResolutionHistory.countedResolutions(history, source)).isEqualTo(1);
        assertThat(AbilityResolutionHistory.countedResolutions(history.append(
                new SpellEvent.AbilityResolved(source, controller, List.of(counted), "a"), controller), source))
                .isEqualTo(3);
    }
}
