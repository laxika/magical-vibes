package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.e.EnclaveElite;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GlacialWall;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.p.PhyrexianAltar;
import com.github.laxika.magicalvibes.cards.t.Terminate;
import com.github.laxika.magicalvibes.cards.t.TreasureKeeper;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * An AI's Treasure Keeper dies and offers it a free Enclave Elite (multikicker {1}{U}) beside a number of Islands, a
 * Phyrexian Altar and a Glacial Wall, a creature it doesn't sacrifice for the mana of a spell of the same mana value.
 */
final class FreeMultikickerCast {

    private FreeMultikickerCast() {
    }

    /** Plays it out and checks that the Elite is cast, kicked {@code kicks} times, with the Wall kept. */
    static void assertKicked(GameTestHarness harness, AiDecisionEngine ai, Player aiPlayer, Player human, int islands,
                             int kicks) {
        GameData gd = harness.getGameData();
        for (int i = 0; i < islands; i++) {
            harness.addToBattlefield(aiPlayer, new Island());
        }
        harness.addToBattlefield(aiPlayer, new PhyrexianAltar());
        Permanent wall = harness.addToBattlefieldAndReturn(aiPlayer, new GlacialWall());
        Permanent keeper = harness.addToBattlefieldAndReturn(aiPlayer, new TreasureKeeper());
        EnclaveElite elite = new EnclaveElite();
        harness.setHand(aiPlayer, List.of());
        harness.setLibrary(aiPlayer, List.of(elite, new Forest()));
        harness.setHand(human, List.of(new Terminate()));
        harness.addMana(human, ManaColor.BLACK, 1);
        harness.addMana(human, ManaColor.RED, 1);
        harness.forceActivePlayer(human);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castInstant(human, 0, keeper.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isNotNull();

        for (int i = 0; i < 20 && gd.interaction.isAwaitingInput(); i++) {
            ai.handleEvent(AiDecisionKind.INTERACTION);
        }

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).singleElement().satisfies(spell -> {
            assertThat(spell.getCard().getId()).isEqualTo(elite.getId());
            assertThat(spell.getRepeatedAdditionalCosts()).hasSize(kicks);
        });
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).contains(wall);
    }
}
