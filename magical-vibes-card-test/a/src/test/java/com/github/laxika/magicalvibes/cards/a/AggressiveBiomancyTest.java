package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.m.MerchantOfSecrets;
import com.github.laxika.magicalvibes.cards.r.RavenousChupacabra;
import com.github.laxika.magicalvibes.cards.r.Regrowth;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AggressiveBiomancy.class, GrizzlyBears.class, HillGiant.class,
        MerchantOfSecrets.class, RavenousChupacabra.class, Regrowth.class, Unsummon.class})
class AggressiveBiomancyTest extends BaseCardTest {

    @Test
    @DisplayName("Creates X token copies of the targeted creature")
    void createsXTokenCopies() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AggressiveBiomancy()));
        addManaForX(2);

        harness.castAndResolveSorcery(player1, 0, 2, bears.getId());

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(2);
    }

    @Test
    @DisplayName("Each token fights up to one opposing creature when it enters")
    void eachTokenFightsOpposingCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        harness.setHand(player1, List.of(new AggressiveBiomancy()));
        addManaForX(2);

        harness.castAndResolveSorcery(player1, 0, 2, bears.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();
        harness.handleMultiplePermanentsChosen(player1, List.of(giant.getId()));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();
        harness.handleMultiplePermanentsChosen(player1, List.of(giant.getId()));
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(giant.getMarkedDamage()).isEqualTo(4);
    }

    @Test
    @DisplayName("Can create the copies without choosing a fight target")
    void canDeclineFightTarget() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        harness.setHand(player1, List.of(new AggressiveBiomancy()));
        addManaForX(1);

        harness.castAndResolveSorcery(player1, 0, 1, bears.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(giant.getMarkedDamage()).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(1);
    }

    @Test
    @DisplayName("X zero creates no tokens or fight triggers")
    void zeroCreatesNoTokens() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AggressiveBiomancy()));
        addManaForX(0);

        harness.castAndResolveSorcery(player1, 0, 0, bears.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(bears);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Copies are created when there are no creatures to fight")
    void createsCopiesWithoutOpposingCreatures() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AggressiveBiomancy()));
        addManaForX(2);

        harness.castAndResolveSorcery(player1, 0, 2, bears.getId());

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("No copies are created if the spell's target leaves before resolution")
    void missingCopyTargetCreatesNoTokens() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AggressiveBiomancy()));
        harness.setHand(player2, List.of(new Unsummon()));
        addManaForX(2);
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castSorcery(player1, 0, 2, List.of(bears.getId()));
        harness.castAndResolveInstant(player2, 0, bears.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A copied enter ability still resolves when the fight target leaves")
    void copiedEnterAbilityIsIndependentOfFightTrigger() {
        Permanent merchant = harness.addToBattlefieldAndReturn(player1, new MerchantOfSecrets());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        harness.setHand(player1, List.of(new AggressiveBiomancy()));
        harness.setHand(player2, List.of(new Unsummon()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        addManaForX(1);
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castAndResolveSorcery(player1, 0, 1, merchant.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(giant.getId()));
        harness.castAndResolveInstant(player2, 0, giant.getId());
        harness.passBothPriorities();
        if (!gd.stack.isEmpty()) {
            harness.passBothPriorities();
        }

        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(1);
    }

    @Test
    @DisplayName("A token can't fight a creature its controller controls, and both fighting creatures deal damage")
    void tokenFightsOnlyCreaturesYouDontControl() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        harness.setHand(player1, List.of(new AggressiveBiomancy()));
        addManaForX(1);

        harness.castAndResolveSorcery(player1, 0, 1, bears.getId());
        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId())))
                .isInstanceOf(IllegalStateException.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(giant.getId()));
        harness.passBothPriorities();

        assertThat(giant.getMarkedDamage()).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(bears);
        assertThat(bears.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("The copied creature's own targeted enter ability and the fight ability each choose their own target")
    void copiedTargetedEnterAbilityKeepsItsOwnTarget() {
        Permanent chupacabra = harness.addToBattlefieldAndReturn(player1, new RavenousChupacabra());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        harness.setHand(player1, List.of(new AggressiveBiomancy()));
        addManaForX(1);

        harness.castAndResolveSorcery(player1, 0, 1, chupacabra.getId());
        for (int i = 0; i < 2; i++) {
            // "Up to one target creature" of the fight is a choice of any number up to one.
            if (gd.interaction.activeInteraction() instanceof PendingInteraction.MultiPermanentChoice) {
                harness.handleMultiplePermanentsChosen(player1, List.of(giant.getId()));
            } else {
                harness.handlePermanentChosen(player1, bears.getId());
            }
        }
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(giant.getMarkedDamage()).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(giant);
    }

    @Test
    @DisplayName("Copying a token with a second Aggressive Biomancy gives two fight abilities with one target each")
    void copyingTokenWithAnotherBiomancyGivesTwoFightAbilities() {
        harness.setHand(player1, List.of(new AggressiveBiomancy(), new AggressiveBiomancy()));
        Permanent token = createHillGiantTokenWithoutFighting();

        copyTokenAndFightTwoBears(token);
    }

    @Test
    @DisplayName("Copying a token with the same Aggressive Biomancy again gives two fight abilities with one target each")
    void copyingTokenWithSameBiomancyGivesTwoFightAbilities() {
        AggressiveBiomancy biomancy = new AggressiveBiomancy();
        harness.setHand(player1, List.of(biomancy, new Regrowth()));
        Permanent token = createHillGiantTokenWithoutFighting();
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castAndResolveSorcery(player1, 0, biomancy.getId());

        copyTokenAndFightTwoBears(token);
    }

    private Permanent createHillGiantTokenWithoutFighting() {
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        addManaForX(1);
        harness.castAndResolveSorcery(player1, 0, 1, giant.getId());
        if (!gd.stack.isEmpty()) {
            harness.passBothPriorities();
        }
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst().orElseThrow();
    }

    private void copyTokenAndFightTwoBears(Permanent token) {
        Permanent firstBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent secondBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        addManaForX(1);

        harness.castAndResolveSorcery(player1, 0, 1, token.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(firstBears.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(secondBears.getId()));

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    private void addManaForX(int x) {
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2 * x);
    }
}
