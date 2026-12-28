package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BanishingLight;
import com.github.laxika.magicalvibes.cards.b.BlindSpotGiant;
import com.github.laxika.magicalvibes.cards.b.BoggartForager;
import com.github.laxika.magicalvibes.cards.b.BoggartShenanigans;
import com.github.laxika.magicalvibes.cards.h.HillcomberGiant;
import com.github.laxika.magicalvibes.cards.m.MyrEnforcer;
import com.github.laxika.magicalvibes.cards.s.SpringleafDrum;
import com.github.laxika.magicalvibes.cards.w.WeldingJar;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AustereCommand.class, SpringleafDrum.class, BoggartShenanigans.class,
        BoggartForager.class, BlindSpotGiant.class, HillcomberGiant.class, BanishingLight.class,
        MyrEnforcer.class, WeldingJar.class})
class AustereCommandTest extends BaseCardTest {

    @Nested
    @DisplayName("Artifacts and enchantments modes")
    @CardUsed({AustereCommand.class, SpringleafDrum.class, BoggartShenanigans.class, HillcomberGiant.class})
    class ArtifactsAndEnchantments {

        @Test
        @DisplayName("Choosing artifacts and enchantments destroys both types")
        void destroysArtifactsAndEnchantments() {
            harness.addToBattlefield(player1, new SpringleafDrum());
            harness.addToBattlefield(player2, new BoggartShenanigans());
            harness.addToBattlefield(player2, new HillcomberGiant());
            harness.setHand(player1, List.of(new AustereCommand()));
            harness.addMana(player1, ManaColor.WHITE, 6);

            harness.castAndResolveSorcery(player1, 0, ChooseOneEffect.encodeModeSelection(2, 2, new int[]{0, 1}));

            harness.assertNotOnBattlefield(player1, "Springleaf Drum");
            harness.assertNotOnBattlefield(player2, "Boggart Shenanigans");
            harness.assertOnBattlefield(player2, "Hillcomber Giant");
        }
    }

    @Nested
    @DisplayName("Creature mana value modes")
    @CardUsed({AustereCommand.class, BlindSpotGiant.class, HillcomberGiant.class, SpringleafDrum.class})
    class CreatureManaValueModes {

        @Test
        @DisplayName("Choosing low and high mana value modes destroys matching creatures only")
        void destroysCreaturesByManaValue() {
            harness.addToBattlefield(player1, new BlindSpotGiant());
            harness.addToBattlefield(player2, new HillcomberGiant());
            harness.addToBattlefield(player2, new SpringleafDrum());
            harness.setHand(player1, List.of(new AustereCommand()));
            harness.addMana(player1, ManaColor.WHITE, 6);

            harness.castAndResolveSorcery(player1, 0, ChooseOneEffect.encodeModeSelection(2, 2, new int[]{2, 3}));

            harness.assertNotOnBattlefield(player1, "Blind-Spot Giant");
            harness.assertNotOnBattlefield(player2, "Hillcomber Giant");
            harness.assertOnBattlefield(player2, "Springleaf Drum");
        }
    }

    @Test
    @DisplayName("Choosing non-adjacent modes applies only those modes")
    void choosesNonAdjacentModes() {
        harness.addToBattlefield(player1, new SpringleafDrum());
        harness.addToBattlefield(player1, new BoggartShenanigans());
        harness.addToBattlefield(player2, new BlindSpotGiant());
        harness.addToBattlefield(player2, new HillcomberGiant());
        harness.setHand(player1, List.of(new AustereCommand()));
        harness.addMana(player1, ManaColor.WHITE, 6);

        harness.castAndResolveSorcery(player1, 0, ChooseOneEffect.encodeModeSelection(2, 2, new int[]{0, 2}));

        harness.assertNotOnBattlefield(player1, "Springleaf Drum");
        harness.assertOnBattlefield(player1, "Boggart Shenanigans");
        harness.assertNotOnBattlefield(player2, "Blind-Spot Giant");
        harness.assertOnBattlefield(player2, "Hillcomber Giant");
    }

    @Test
    @DisplayName("Chosen modes resolve in card order, not selection order")
    void resolvesModesInCardOrder() {
        harness.addToBattlefield(player2, new BoggartShenanigans());
        harness.addToBattlefield(player2, new BoggartForager());
        harness.setHand(player1, List.of(new AustereCommand()));
        harness.addMana(player1, ManaColor.WHITE, 6);

        harness.castAndResolveSorcery(player1, 0, ChooseOneEffect.encodeModeSelection(2, 2, new int[]{2, 1}));

        harness.assertNotOnBattlefield(player2, "Boggart Shenanigans");
        harness.assertNotOnBattlefield(player2, "Boggart Forager");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Artifacts and high mana value creatures modes spare low mana value creatures")
    void destroysArtifactsAndHighManaValueCreatures() {
        harness.addToBattlefield(player1, new SpringleafDrum());
        harness.addToBattlefield(player1, new BlindSpotGiant());
        harness.addToBattlefield(player1, new HillcomberGiant());
        harness.addToBattlefield(player2, new HillcomberGiant());
        harness.addToBattlefield(player2, new BoggartShenanigans());
        harness.setHand(player1, List.of(new AustereCommand()));
        harness.addMana(player1, ManaColor.WHITE, 6);

        harness.castAndResolveSorcery(player1, 0, ChooseOneEffect.encodeModeSelection(2, 2, new int[]{0, 3}));

        harness.assertNotOnBattlefield(player1, "Springleaf Drum");
        harness.assertOnBattlefield(player1, "Blind-Spot Giant");
        harness.assertNotOnBattlefield(player1, "Hillcomber Giant");
        harness.assertNotOnBattlefield(player2, "Hillcomber Giant");
        harness.assertOnBattlefield(player2, "Boggart Shenanigans");
    }

    @Test
    @DisplayName("Enchantments and high mana value creatures modes spare artifacts and low mana value creatures")
    void destroysEnchantmentsAndHighManaValueCreatures() {
        harness.addToBattlefield(player1, new SpringleafDrum());
        harness.addToBattlefield(player1, new BoggartShenanigans());
        harness.addToBattlefield(player2, new BlindSpotGiant());
        harness.addToBattlefield(player2, new HillcomberGiant());
        harness.setHand(player1, List.of(new AustereCommand()));
        harness.addMana(player1, ManaColor.WHITE, 6);

        harness.castAndResolveSorcery(player1, 0, ChooseOneEffect.encodeModeSelection(2, 2, new int[]{1, 3}));

        harness.assertOnBattlefield(player1, "Springleaf Drum");
        harness.assertNotOnBattlefield(player1, "Boggart Shenanigans");
        harness.assertOnBattlefield(player2, "Blind-Spot Giant");
        harness.assertNotOnBattlefield(player2, "Hillcomber Giant");
    }

    @Test
    @CardUsed({AustereCommand.class, BanishingLight.class, BoggartForager.class})
    @DisplayName("A creature returned by the enchantments mode is destroyed by the later creature mode")
    void destroysCreatureReturnedDuringResolution() {
        Permanent forager = harness.addToBattlefieldAndReturn(player2, new BoggartForager());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new BanishingLight()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castEnchantment(player1, 0, forager.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .extracting(card -> card.getName()).containsExactly("Boggart Forager");

        harness.setHand(player1, List.of(new AustereCommand()));
        harness.addMana(player1, ManaColor.WHITE, 6);
        harness.castAndResolveSorcery(player1, 0, ChooseOneEffect.encodeModeSelection(2, 2, new int[]{1, 2}));

        harness.assertInGraveyard(player1, "Banishing Light");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        harness.assertNotOnBattlefield(player2, "Boggart Forager");
        harness.assertInGraveyard(player2, "Boggart Forager");
    }

    @Test
    @CardUsed({AustereCommand.class, MyrEnforcer.class, WeldingJar.class})
    @DisplayName("An artifact creature covered by both modes dies with only one regeneration shield")
    void oneRegenerationShieldDoesNotSurviveBothModes() {
        Permanent enforcer = harness.addToBattlefieldAndReturn(player2, new MyrEnforcer());
        regenerateWithWeldingJar(enforcer);
        harness.setHand(player1, List.of(new AustereCommand()));
        harness.addMana(player1, ManaColor.WHITE, 6);

        harness.castAndResolveSorcery(player1, 0, ChooseOneEffect.encodeModeSelection(2, 2, new int[]{0, 3}));

        harness.assertNotOnBattlefield(player2, "Myr Enforcer");
        harness.assertInGraveyard(player2, "Myr Enforcer");
    }

    @Test
    @CardUsed({AustereCommand.class, MyrEnforcer.class, WeldingJar.class})
    @DisplayName("An artifact creature covered by both modes survives by using two regeneration shields")
    void twoRegenerationShieldsSurviveBothModes() {
        Permanent enforcer = harness.addToBattlefieldAndReturn(player2, new MyrEnforcer());
        regenerateWithWeldingJar(enforcer);
        regenerateWithWeldingJar(enforcer);
        harness.setHand(player1, List.of(new AustereCommand()));
        harness.addMana(player1, ManaColor.WHITE, 6);

        harness.castAndResolveSorcery(player1, 0, ChooseOneEffect.encodeModeSelection(2, 2, new int[]{0, 3}));

        harness.assertOnBattlefield(player2, "Myr Enforcer");
        assertThat(enforcer.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(enforcer.getId())).isZero();
    }

    private void regenerateWithWeldingJar(Permanent target) {
        harness.addToBattlefield(player1, new WeldingJar());
        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Modes with no matching permanents can be chosen and resolve")
    void resolvesOnEmptyBattlefield() {
        harness.setHand(player1, List.of(new AustereCommand()));
        harness.addMana(player1, ManaColor.WHITE, 6);

        harness.castAndResolveSorcery(player1, 0, ChooseOneEffect.encodeModeSelection(2, 2, new int[]{0, 1}));

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(card -> card.getName()).containsExactly("Austere Command");
    }

    @Test
    @DisplayName("Choosing only one mode is rejected at cast time")
    void rejectsSingleModeSelection() {
        harness.setHand(player1, List.of(new AustereCommand()));
        harness.addMana(player1, ManaColor.WHITE, 6);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid mode bitmask");
    }

    @Test
    @DisplayName("Choosing three modes is rejected at cast time")
    void rejectsThreeModeSelection() {
        harness.setHand(player1, List.of(new AustereCommand()));
        harness.addMana(player1, ManaColor.WHITE, 6);

        assertThatThrownBy(() -> harness.castSorceryWithModes(player1, 0, 2, 0, 1, 2))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
