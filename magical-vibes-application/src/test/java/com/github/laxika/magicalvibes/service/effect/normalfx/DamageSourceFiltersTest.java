package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPayment;
import com.github.laxika.magicalvibes.model.ManaUnit;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSourceChosenColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentSharesColorWithActivationManaPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.testutil.SpentMana;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class DamageSourceFiltersTest {

    @Mock private GameQueryService gameQueryService;
    @InjectMocks private DamageSourceFilters filters;

    private final GameData gd = new GameData(UUID.randomUUID(), "test", UUID.randomUUID(), "Player");
    private final StackEntry entry = StackEntry.carrier(StackEntryType.ACTIVATED_ABILITY, new Card(),
            UUID.randomUUID(), "Ability", List.of(), null, null);

    @Test
    @DisplayName("\"Of a color of mana spent\" becomes the colors that were spent, inside a wider filter too")
    void activationManaBecomesItsColors() {
        entry.setActivationMana(new ManaPayment(
                Map.of(ManaUnit.plain(ManaColor.RED), 1, ManaUnit.plain(ManaColor.COLORLESS), 2)));

        assertThat(filters.fixed(gd, entry, new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                new PermanentSharesColorWithActivationManaPredicate())))).isEqualTo(new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(), new PermanentColorInPredicate(Set.of(CardColor.RED)))));
    }

    @Test
    @DisplayName("A filter about something that was never chosen or spent names no source")
    void nothingChosenNamesNoSource() {
        entry.setActivationMana(SpentMana.payment(ManaColor.COLORLESS, 3));

        assertThat(filters.fixed(gd, entry, new PermanentSharesColorWithActivationManaPredicate())).isNull();
        assertThat(filters.fixed(gd, entry, new PermanentAllOfPredicate(List.of(
                new PermanentHasSourceChosenColorPredicate())))).isNull();
    }

    @Test
    @DisplayName("Any other filter stays as it is, judged when the damage would be dealt")
    void otherFiltersStay() {
        assertThat(filters.fixed(gd, entry, new PermanentIsCreaturePredicate()))
                .isEqualTo(new PermanentIsCreaturePredicate());
    }
}
