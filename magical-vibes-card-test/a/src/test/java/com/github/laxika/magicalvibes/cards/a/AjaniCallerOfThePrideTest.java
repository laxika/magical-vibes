package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.s.SilvercoatLion;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AjaniCallerOfThePride.class, Murder.class, SilvercoatLion.class})
class AjaniCallerOfThePrideTest extends BaseCardTest {

    @Nested
    @DisplayName("+1: +1/+1 counter on up to one target creature")
    @CardUsed({AjaniCallerOfThePride.class, Murder.class, SilvercoatLion.class})
    class PlusOne {

        @Test
        @DisplayName("Cannot target a noncreature permanent")
        void cannotTargetNoncreature() {
            Permanent ajani = addAjani(player1, 4);
            int idx = gd.playerBattlefields.get(player1.getId()).indexOf(ajani);

            assertThatThrownBy(() -> harness.activateAbility(player1, idx, 0, null, ajani.getId()))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
        }

        @Test
        @DisplayName("Keeps the added loyalty when the target dies before the ability resolves")
        void targetDiesInResponse() {
            Permanent ajani = addAjani(player1, 4);
            Permanent target = harness.addToBattlefieldAndReturn(player1, new SilvercoatLion());
            harness.setHand(player1, List.of(new Murder()));
            harness.addMana(player1, ManaColor.BLACK, 3);

            int idx = gd.playerBattlefields.get(player1.getId()).indexOf(ajani);
            harness.activateAbility(player1, idx, 0, null, target.getId());
            harness.castInstant(player1, 0, target.getId());
            harness.passBothPriorities();
            harness.assertInGraveyard(player1, "Silvercoat Lion");
            harness.passBothPriorities();

            assertThat(gd.stack).isEmpty();
            assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
            assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        }

        @Test
        @DisplayName("Prevents another loyalty ability of Ajani from being activated the same turn")
        void onlyOneLoyaltyAbilityEachTurn() {
            Permanent ajani = addAjani(player1, 4);
            Permanent target = harness.addToBattlefieldAndReturn(player1, new SilvercoatLion());
            int idx = gd.playerBattlefields.get(player1.getId()).indexOf(ajani);
            harness.activateAbility(player1, idx, 0, null, target.getId());
            harness.passBothPriorities();

            assertThatThrownBy(() -> harness.activateAbility(player1, idx, 1, null, target.getId()))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        }

        @Test
        @DisplayName("Can target an opponent's creature")
        void canPutCounterOnOpponentsCreature() {
            Permanent ajani = addAjani(player1, 4);
            Permanent target = harness.addToBattlefieldAndReturn(player2, new SilvercoatLion());

            harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(ajani),
                    0, null, target.getId());
            harness.passBothPriorities();

            assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
            assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        }

        @Test
        @DisplayName("Puts a +1/+1 counter on the target creature")
        void putsCounterOnTarget() {
            Permanent ajani = addAjani(player1, 4);
            Permanent target = harness.addToBattlefieldAndReturn(player1, new SilvercoatLion());

            int idx = gd.playerBattlefields.get(player1.getId()).indexOf(ajani);
            harness.activateAbility(player1, idx, 0, null, target.getId());
            harness.passBothPriorities();

            assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
            assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
            assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(3);
            assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(3);
        }

        @Test
        @DisplayName("Can be activated with no target")
        void canActivateWithNoTarget() {
            Permanent ajani = addAjani(player1, 4);

            int idx = gd.playerBattlefields.get(player1.getId()).indexOf(ajani);
            harness.activateAbility(player1, idx, 0, null, (UUID) null);
            harness.passBothPriorities();

            assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        }
    }

    @Nested
    @DisplayName("-3: flying and double strike until end of turn")
    @CardUsed({AjaniCallerOfThePride.class, SilvercoatLion.class})
    class MinusThree {

        @Test
        @DisplayName("Cannot be activated without a target")
        void requiresTarget() {
            Permanent ajani = addAjani(player1, 4);
            harness.addToBattlefield(player1, new SilvercoatLion());
            int idx = gd.playerBattlefields.get(player1.getId()).indexOf(ajani);

            assertThatThrownBy(() -> harness.activateAbility(player1, idx, 1, null, (UUID) null))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
        }

        @Test
        @DisplayName("Resolves for an opponent's creature after its cost removes Ajani's last loyalty")
        void resolvesForOpponentsCreatureAfterAjaniDiesFromLoyaltyCost() {
            Permanent ajani = addAjani(player1, 3);
            Permanent target = harness.addToBattlefieldAndReturn(player2, new SilvercoatLion());

            harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(ajani),
                    1, null, target.getId());
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(ajani);
            assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isTrue();
            assertThat(gqs.hasKeyword(gd, target, Keyword.DOUBLE_STRIKE)).isTrue();
        }

        @Test
        @DisplayName("Grants flying and double strike, which wear off at end of turn")
        void grantsKeywordsUntilEndOfTurn() {
            Permanent ajani = addAjani(player1, 4);
            Permanent target = harness.addToBattlefieldAndReturn(player1, new SilvercoatLion());

            int idx = gd.playerBattlefields.get(player1.getId()).indexOf(ajani);
            harness.activateAbility(player1, idx, 1, null, target.getId());
            harness.passBothPriorities();

            assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
            assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isTrue();
            assertThat(gqs.hasKeyword(gd, target, Keyword.DOUBLE_STRIKE)).isTrue();

            harness.forceStep(TurnStep.END_STEP);
            harness.clearPriorityPassed();
            harness.passBothPriorities();

            assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isFalse();
            assertThat(gqs.hasKeyword(gd, target, Keyword.DOUBLE_STRIKE)).isFalse();
        }

        @Test
        @DisplayName("Cannot be activated with insufficient loyalty")
        void cannotActivateWithInsufficientLoyalty() {
            Permanent ajani = addAjani(player1, 2);
            Permanent target = harness.addToBattlefieldAndReturn(player1, new SilvercoatLion());

            int idx = gd.playerBattlefields.get(player1.getId()).indexOf(ajani);
            assertThatThrownBy(() -> harness.activateAbility(player1, idx, 1, null, target.getId()))
                    .isInstanceOf(IllegalStateException.class);
        }
    }

    @Nested
    @DisplayName("-8: X 2/2 white Cats where X is your life total")
    @CardUsed({AjaniCallerOfThePride.class})
    class MinusEight {

        @Test
        @DisplayName("Counts only its controller's life total, as the ability resolves")
        void usesControllersLifeTotalAtResolution() {
            Permanent ajani = addAjani(player1, 8);
            harness.setLife(player1, 5);
            harness.setLife(player2, 12);

            harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(ajani),
                    2, null, (UUID) null);
            harness.setLife(player1, 3);
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(ajani);
            assertThat(gd.playerBattlefields.get(player1.getId()))
                    .filteredOn(p -> p.getCard().isToken() && p.getCard().getSubtypes().contains(CardSubtype.CAT))
                    .hasSize(3);
            assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        }

        @Test
        @DisplayName("Creates one Cat token per point of life")
        void createsCatsEqualToLifeTotal() {
            Permanent ajani = addAjani(player1, 8);
            harness.setLife(player1, 5);

            int idx = gd.playerBattlefields.get(player1.getId()).indexOf(ajani);
            harness.activateAbility(player1, idx, 2, null, (UUID) null);
            harness.passBothPriorities();

            long cats = gd.playerBattlefields.get(player1.getId()).stream()
                    .filter(p -> p.getCard().isToken() && p.getCard().getSubtypes().contains(CardSubtype.CAT))
                    .count();
            assertThat(cats).isEqualTo(5);

            Permanent cat = gd.playerBattlefields.get(player1.getId()).stream()
                    .filter(p -> p.getCard().isToken() && p.getCard().getSubtypes().contains(CardSubtype.CAT))
                    .findFirst().orElseThrow();
            assertThat(gqs.getEffectivePower(gd, cat)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, cat)).isEqualTo(2);
            assertThat(cat.getCard().getColor()).isEqualTo(CardColor.WHITE);
            assertThat(cat.getCard().getType()).isEqualTo(CardType.CREATURE);
        }
    }

    private Permanent addAjani(Player player, int loyalty) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new AjaniCallerOfThePride());
        perm.setCounterCount(CounterType.LOYALTY, loyalty);
        perm.setSummoningSick(false);
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return perm;
    }

}
