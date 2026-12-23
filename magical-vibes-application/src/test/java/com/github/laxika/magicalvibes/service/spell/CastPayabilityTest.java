package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.cards.b.BurstLightning;
import com.github.laxika.magicalvibes.cards.d.DesperatePlea;
import com.github.laxika.magicalvibes.cards.f.FinalShowdown;
import com.github.laxika.magicalvibes.cards.i.InscriptionOfRuin;
import com.github.laxika.magicalvibes.cards.p.PyrrhicStrike;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CastPayabilityTest {

    @Mock private AdditionalSpellCostService additionalSpellCostService;
    @Mock private GameQueryService gameQueryService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private CastingCostService castingCostService;
    @Mock private PotentialManaService potentialManaService;
    @Mock private SpellCastingService spellCastingService;

    private CastPayability payability;
    private GameData gd;
    private UUID casterId;
    private Card card;

    @BeforeEach
    void setUp() {
        payability = new CastPayability(additionalSpellCostService, gameQueryService, predicateEvaluationService,
                castingCostService, potentialManaService);
        ReflectionTestUtils.setField(payability, "spellCastingService", spellCastingService);
        casterId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", casterId, "Player1");
        card = new Card();
        card.setName("Revealed sorcery");
        card.setType(CardType.SORCERY);
        lenient().when(castingCostService.costWithoutOwnMana(any(), any(), any(), anyString()))
                .thenAnswer(invocation -> new ManaCost("{0}" + invocation.getArgument(3)));
    }

    @Nested
    @DisplayName("Whether a cast's total cost could be paid with mana abilities")
    class PayableWithManaAbilities {

        @Test
        @DisplayName("A total cost the pool covers is payable without looking at the caster's sources")
        void poolCoveredCostIsPayable() {
            when(spellCastingService.canPayFreeCastCostIncreases(gd, casterId, card, Zone.LIBRARY, 1, List.of()))
                    .thenReturn(true);

            assertThat(payability.payableWithManaAbilities(gd, casterId, card, Zone.LIBRARY, 1)).isTrue();
            verify(potentialManaService, never()).buildManaWindowPool(gd, casterId);
        }

        @Test
        @DisplayName("A cost reduction lowers the base cost of a paid cast")
        void reductionLowersTheBaseCost() {
            when(spellCastingService.canPayFreeCastCostIncreases(gd, casterId, card, Zone.LIBRARY, 1, List.of()))
                    .thenReturn(false);
            when(castingCostService.getTotalCostChange(gd, casterId, card, 0, Zone.LIBRARY, "{1}", 0)).thenReturn(-1);
            when(potentialManaService.buildManaWindowPool(gd, casterId)).thenReturn(new VirtualManaPool());

            assertThat(payability.payableWithManaAbilities(gd, casterId, card, Zone.LIBRARY, 1)).isTrue();
        }

        @Test
        @DisplayName("A base cost no source could make isn't payable")
        void costBeyondEverySourceIsUnpayable() {
            when(spellCastingService.canPayFreeCastCostIncreases(gd, casterId, card, Zone.LIBRARY, 2, List.of()))
                    .thenReturn(false);
            when(potentialManaService.buildManaWindowPool(gd, casterId)).thenReturn(new VirtualManaPool());

            assertThat(payability.payableWithManaAbilities(gd, casterId, card, Zone.LIBRARY, 2)).isFalse();
        }
    }

    @Nested
    @DisplayName("Whether the mana a spell's modes add to its cost could be paid")
    class AdditionalManaPayable {

        @Test
        @DisplayName("A reduction comes off the modes' mana only as far as the mana cost's generic mana can't absorb it")
        void reductionIsAbsorbedByTheManaCostFirst() {
            when(castingCostService.getTotalCostChange(gd, casterId, card, 0, Zone.EXILE, "{1}{R}{2}", 0))
                    .thenReturn(-2);
            when(castingCostService.getTotalCostChange(gd, casterId, card, 0, Zone.EXILE, "{1}{R}{1}", 0))
                    .thenReturn(-2);
            when(potentialManaService.buildManaWindowPool(gd, casterId)).thenReturn(new VirtualManaPool());

            assertThat(payability.additionalManaPayable(gd, casterId, card, Zone.EXILE, "{1}{R}", "{2}")).isFalse();
            assertThat(payability.additionalManaPayable(gd, casterId, card, Zone.EXILE, "{1}{R}", "{1}")).isTrue();
        }

        @Test
        @DisplayName("The whole reduction comes off the modes' mana when the mana cost isn't paid")
        void freeCastReducesTheModesMana() {
            when(castingCostService.getTotalCostChange(gd, casterId, card, 0, Zone.EXILE, "{2}", 0)).thenReturn(-2);
            when(potentialManaService.buildManaWindowPool(gd, casterId)).thenReturn(new VirtualManaPool());

            assertThat(payability.additionalManaPayable(gd, casterId, card, Zone.EXILE, "", "{2}")).isTrue();
        }
    }

    @Nested
    @DisplayName("Whether kicking a spell changes how many modes it chooses")
    class KickerChangesModeCount {

        @Test
        @DisplayName("A modal spell that chooses any number of modes when kicked changes its mode count")
        void anyNumberWhenKicked() {
            assertThat(CastPayability.kickerChangesModeCount(new InscriptionOfRuin())).isTrue();
        }

        @Test
        @DisplayName("A modal spell whose mode count is fixed doesn't change it")
        void fixedModeCount() {
            assertThat(CastPayability.kickerChangesModeCount(new DesperatePlea())).isFalse();
        }

        @Test
        @DisplayName("A spell that isn't modal doesn't change a mode count")
        void notModal() {
            assertThat(CastPayability.kickerChangesModeCount(new BurstLightning())).isFalse();
        }
    }

    @Nested
    @DisplayName("An optional additional cost whose payment chooses every mode")
    class OptionalAllModesCost {

        @Test
        @DisplayName("Pyrrhic Strike's optional blight is the cost that chooses both modes")
        void pyrrhicStrikeHasOne() {
            assertThat(CastPayability.optionalAllModesCost(new PyrrhicStrike())).isNotNull();
        }

        @Test
        @DisplayName("A spree spell has none")
        void spreeHasNone() {
            assertThat(CastPayability.optionalAllModesCost(new FinalShowdown())).isNull();
        }
    }
}
