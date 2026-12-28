package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.c.CavesOfKoilos;
import com.github.laxika.magicalvibes.cards.d.Dodecapod;
import com.github.laxika.magicalvibes.cards.i.Index;
import com.github.laxika.magicalvibes.cards.m.MournfulZombie;
import com.github.laxika.magicalvibes.cards.w.WoodlandChangeling;
import com.github.laxika.magicalvibes.cards.z.ZombieBoa;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GraveDefiler.class, MournfulZombie.class, ZombieBoa.class, Dodecapod.class,
        CavesOfKoilos.class, Index.class, WoodlandChangeling.class})
class GraveDefilerTest extends BaseCardTest {

    private void finishAnyReorder() {
        PendingInteraction.LibraryReorder reorder = gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        if (reorder != null) {
            harness.getGameService().handleInteractionAnswer(gd, player1,
                    new InteractionAnswer.CardOrder(IntStream.range(0, reorder.cards().size()).boxed().toList()));
        }
    }

    private void castGraveDefiler() {
        harness.castFromHand(player1, new GraveDefiler(), "{3}{B}");
        resolveAllTriggers();
    }

    @Test
    @DisplayName("Zombie cards among the top four go to hand and the rest go to the bottom")
    void zombieCardsGoToHand() {
        Card zombie1 = new MournfulZombie();
        Card zombie2 = new ZombieBoa();
        Card nonZombieCreature = new Dodecapod();
        Card land = new CavesOfKoilos();
        Card sorcery = new Index();
        harness.setLibrary(player1, List.of(zombie1, nonZombieCreature, zombie2, land, sorcery));

        castGraveDefiler();
        finishAnyReorder();

        assertThat(gd.playerHands.get(player1.getId())).contains(zombie1, zombie2);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(nonZombieCreature, land);
        assertThat(gd.playerDecks.get(player1.getId())).contains(nonZombieCreature, land);
    }

    @Test
    @DisplayName("Only the top four cards are revealed")
    void onlyTopFourAreRevealed() {
        Card nonZombieCreature1 = new Dodecapod();
        Card land = new CavesOfKoilos();
        Card sorcery = new Index();
        Card nonZombieCreature2 = new Dodecapod();
        Card deepZombie = new ZombieBoa();
        harness.setLibrary(player1, List.of(nonZombieCreature1, land, sorcery, nonZombieCreature2, deepZombie));

        castGraveDefiler();
        finishAnyReorder();

        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(deepZombie);
        assertThat(gd.playerDecks.get(player1.getId())).contains(deepZombie);
    }

    @Test
    @DisplayName("A changeling card counts as a Zombie card")
    void changelingCountsAsZombie() {
        Card changeling = new WoodlandChangeling();
        Card nonZombie = new Dodecapod();
        harness.setLibrary(player1, List.of(changeling, nonZombie));

        castGraveDefiler();
        finishAnyReorder();

        assertThat(gd.playerHands.get(player1.getId())).contains(changeling);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(nonZombie);
    }

    @Test
    @DisplayName("Non-Zombies go below unrevealed cards in the controller's chosen order")
    void nonZombiesGoToBottomInChosenOrder() {
        Card zombie = new MournfulZombie();
        Card creature = new Dodecapod();
        Card land = new CavesOfKoilos();
        Card sorcery = new Index();
        Card unrevealed = new ZombieBoa();
        harness.setLibrary(player1, List.of(zombie, creature, land, sorcery, unrevealed));

        castGraveDefiler();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class)).isNotNull();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(2, 0, 1)));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(zombie);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(unrevealed, sorcery, creature, land);
    }

    @Test
    @DisplayName("All revealed Zombies go to hand without a reorder choice")
    void allZombiesGoToHand() {
        Card first = new MournfulZombie();
        Card second = new ZombieBoa();
        Card third = new GraveDefiler();
        Card fourth = new MournfulZombie();
        Card unrevealed = new Index();
        harness.setLibrary(player1, List.of(first, second, third, fourth, unrevealed));

        castGraveDefiler();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(first, second, third, fourth);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(unrevealed);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("An empty library requires no reorder choice")
    void emptyLibraryDoesNothing() {
        harness.setLibrary(player1, List.of());

        castGraveDefiler();

        harness.assertOnBattlefield(player1, "Grave Defiler");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }
    @Test
    @DisplayName("Paying {1}{B} grants Grave Defiler a regeneration shield")
    void payGrantsRegenerationShield() {
        Permanent defiler = addCreatureReady(player1, new GraveDefiler());
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(defiler.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Regeneration shield saves Grave Defiler from lethal combat damage")
    void regenerationSavesFromLethalCombatDamage() {
        Permanent defiler = addCreatureReady(player1, new GraveDefiler());
        WaitingEffects.addRegenerationShields(gd, defiler.getId(), 1);
        defiler.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new Dodecapod());
        attacker.setAttacking(true);
        blockAttackerAt(defiler, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Grave Defiler");
        assertThat(defiler.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(defiler.getId())).isZero();
    }
}
