package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FinalShowdown.class, GrizzlyBears.class, SerraAngel.class})
class FinalShowdownTest extends BaseCardTest {

    @Test
    @DisplayName("The first mode removes abilities from every creature")
    void removesAbilitiesFromAllCreatures() {
        Permanent ownAngel = addCreatureReady(player1, new SerraAngel());
        Permanent opponentBears = addCreatureReady(player2, new GrizzlyBears());
        assertThat(gqs.hasKeyword(gd, ownAngel, Keyword.FLYING)).isTrue();

        cast(new int[]{0}, 2);

        assertThat(gqs.hasKeyword(gd, ownAngel, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentBears, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("The second mode chooses your creature and grants indestructible")
    void grantsIndestructibleToChosenCreature() {
        Permanent chosen = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new SerraAngel());

        cast(new int[]{1}, 2);
        harness.handlePermanentChosen(player1, chosen.getId());

        assertThat(gqs.hasKeyword(gd, chosen, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Spree pays each selected mode and later grants survive earlier ability loss")
    void paysAndResolvesMultipleModes() {
        Permanent chosen = addCreatureReady(player1, new SerraAngel());
        Permanent other = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        cast(new int[]{0, 1}, 3);
        harness.handlePermanentChosen(player1, chosen.getId());

        assertThat(gqs.hasKeyword(gd, chosen, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, chosen, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, other, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("The third mode destroys all creatures")
    void destroysAllCreatures() {
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        cast(new int[]{2}, 6);

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("All three modes resolve in printed order and spare only the chosen creature")
    void allModesSpareChosenCreatureAfterChoice() {
        Permanent chosen = addCreatureReady(player1, new SerraAngel());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new SerraAngel());

        cast(new int[]{2, 1, 0}, 8);
        harness.handlePermanentChosen(player1, chosen.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(chosen);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gqs.hasKeyword(gd, chosen, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, chosen, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("A sole controlled creature is protected before the destruction mode")
    void automaticallyProtectsSoleCreature() {
        Permanent chosen = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new SerraAngel());

        cast(new int[]{1, 2}, 7);

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(chosen);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gqs.hasKeyword(gd, chosen, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Having no creature to choose does not stop the destruction mode")
    void noControlledCreatureDoesNotStopRemainingModes() {
        addCreatureReady(player2, new SerraAngel());

        cast(new int[]{1, 2}, 7);

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Final Showdown");
    }

    @Test
    @DisplayName("Creatures arriving after the first mode retain their abilities")
    void abilityLossDoesNotAffectLaterCreatures() {
        Permanent existing = addCreatureReady(player1, new SerraAngel());

        cast(new int[]{0}, 2);
        Permanent later = addCreatureReady(player2, new SerraAngel());

        assertThat(gqs.hasKeyword(gd, existing, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, later, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, later, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("Ability loss and indestructible both expire at end of turn")
    void temporaryEffectsExpireTogether() {
        Permanent chosen = addCreatureReady(player1, new SerraAngel());

        cast(new int[]{0, 1}, 3);
        assertThat(gqs.hasKeyword(gd, chosen, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, chosen, Keyword.INDESTRUCTIBLE)).isTrue();

        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);

        assertThat(gqs.hasKeyword(gd, chosen, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, chosen, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.hasKeyword(gd, chosen, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Nested
    @DisplayName("Cast by cascade")
    @CardUsed({BloodbraidElf.class, Plains.class})
    class CastByCascade {

        @Test
        @DisplayName("It pays the spree costs of the modes it chooses, though not its mana cost")
        void paysChosenModesCosts() {
            addCreatureReady(player2, new GrizzlyBears());
            cascadeIntoFinalShowdown(6);

            harness.handleListChoice(player1, "All creatures lose all abilities until end of turn");
            harness.handleListChoice(player1, "Destroy all creatures");

            assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Final Showdown"));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
            harness.assertInGraveyard(player1, "Final Showdown");
        }

        @Test
        @DisplayName("A mode whose spree cost the caster can't pay isn't offered")
        void unpayableModeIsNotOffered() {
            addCreatureReady(player2, new GrizzlyBears());
            cascadeIntoFinalShowdown(2);

            assertThat(harness.optionLabels(player1)).doesNotContain("Destroy all creatures")
                    .contains("All creatures lose all abilities until end of turn");
        }

        @Test
        @DisplayName("When the pool can't pay the chosen modes, lands may be tapped for their mana before paying (CR 601.2g)")
        void modeManaIsPaidWithManaAbilities() {
            for (int i = 0; i < 6; i++) {
                harness.addToBattlefield(player1, new Plains());
            }
            addCreatureReady(player2, new GrizzlyBears());
            cascadeIntoFinalShowdown(0);

            harness.handleListChoice(player1, "All creatures lose all abilities until end of turn");
            harness.handleListChoice(player1, "Destroy all creatures");
            assertThat(harness.promptText(player1))
                    .startsWith("Activate mana abilities to pay for Final Showdown, then pay");
            for (int i = 0; i < 6; i++) {
                harness.tapPermanent(player1, i);
            }
            harness.handleListChoice(player1, CastAnnouncer.PAY);

            assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Final Showdown"));
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        }

        @Test
        @DisplayName("Not paying the chosen modes' mana, it isn't cast")
        void decliningModeManaCastsNothing() {
            for (int i = 0; i < 6; i++) {
                harness.addToBattlefield(player1, new Plains());
            }
            addCreatureReady(player2, new GrizzlyBears());
            cascadeIntoFinalShowdown(0);

            harness.handleListChoice(player1, "All creatures lose all abilities until end of turn");
            harness.handleListChoice(player1, "Destroy all creatures");
            harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

            assertThat(gd.stack).noneMatch(entry -> entry.getCard().getName().equals("Final Showdown"));
            assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(1);
        }

        private void cascadeIntoFinalShowdown(int whiteMana) {
            harness.setLibrary(player1, List.of(new FinalShowdown()));
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.castFromHand(player1, new BloodbraidElf(), "{2}{R}{G}");
            if (whiteMana > 0) {
                harness.addMana(player1, ManaColor.WHITE, whiteMana);
            }
            harness.passBothPriorities();
            harness.handleCardChosen(player1, 0);
        }
    }

    private void cast(int[] modes, int whiteMana) {
        harness.setHand(player1, List.of(new FinalShowdown()));
        harness.addMana(player1, ManaColor.WHITE, whiteMana);
        harness.castModalInstantWithModes(player1, 0, 1, 3, modes, List.of());
        harness.passBothPriorities();
    }
}
