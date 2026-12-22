package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.w.WetlandSambar;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbzanGuide.class, WetlandSambar.class})
class AbzanGuideTest extends BaseCardTest {

    @Test
    @DisplayName("Can be cast face down for {3} and turned face up for its morph cost")
    void morphsFaceDownAndCanBeTurnedFaceUp() {
        harness.setHand(player1, List.of(new AbzanGuide()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        Permanent guide = findPermanent(player1, "Abzan Guide");
        assertThat(guide.isFaceDown()).isTrue();

        addMorphMana();
        int guideIndex = gd.playerBattlefields.get(player1.getId()).indexOf(guide);
        harness.turnFaceUp(player1, guideIndex);
        harness.passBothPriorities();

        assertThat(guide.isFaceDown()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = ManaColor.class, names = {"WHITE", "BLACK", "GREEN"})
    @DisplayName("Turning it face up needs each color of its morph cost and doesn't use the stack")
    void morphRequiresEachColorAndDoesNotUseTheStack(ManaColor missing) {
        Permanent guide = castFaceDown();
        for (ManaColor color : List.of(ManaColor.WHITE, ManaColor.BLACK, ManaColor.GREEN)) {
            if (color != missing) {
                harness.addMana(player1, color, 1);
            }
        }
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.turnFaceUp(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(guide.isFaceDown()).isTrue();

        harness.addMana(player1, missing, 1);
        harness.turnFaceUp(player1, 0);

        assertThat(guide.isFaceDown()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Combat damage dealt to a player gains its controller that much life")
    void lifelinkGainsLifeOnCombatDamage() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        addCreatureReady(player1, new AbzanGuide());

        declareAttackers(List.of(0));

        harness.assertLife(player1, 24);
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Blocking gains life equal to all the damage dealt, even beyond the attacker's toughness")
    void lifelinkGainsLifeWhenBlocking() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent guide = addCreatureReady(player1, new AbzanGuide());
        Permanent attacker = addCreatureReady(player2, new WetlandSambar());

        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        resolveCombat(player2);

        harness.assertLife(player1, 24);
        harness.assertLife(player2, 20);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(guide);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(attacker);
    }

    @Test
    @DisplayName("While face down it deals 2 combat damage and gains no life")
    void faceDownGuideDealsTwoDamageWithoutLifelink() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent guide = castFaceDown();
        guide.setSummoningSick(false);

        declareAttackers(List.of(0));

        assertThat(guide.isFaceDown()).isTrue();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Turned face up before combat, it deals 4 combat damage and gains 4 life")
    void turnedFaceUpGuideDealsFourDamageAndGainsLife() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent guide = castFaceDown();
        addMorphMana();
        harness.turnFaceUp(player1, 0);
        guide.setSummoningSick(false);

        declareAttackers(List.of(0));

        assertThat(guide.isFaceDown()).isFalse();
        harness.assertLife(player1, 24);
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Turned face up after being blocked, it stays in combat, survives and gains 4 life")
    void turnedFaceUpAfterBlocksStaysBlockedAndHasLifelink() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent guide = castFaceDown();
        guide.setSummoningSick(false);
        Permanent blocker = addCreatureReady(player2, new WetlandSambar());

        declareAttackersAndPrepareBlockers(List.of(0));
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
            addMorphMana();
            harness.turnFaceUp(player1, 0);
            assertThat(guide.isFaceDown()).isFalse();
            harness.assertLife(player1, 20);
        });
        resolveCombat();

        harness.assertLife(player1, 24);
        harness.assertLife(player2, 20);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(guide);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(blocker);
    }

    private Permanent castFaceDown() {
        harness.setHand(player1, List.of(new AbzanGuide()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        return findPermanent(player1, "Abzan Guide");
    }

    private void addMorphMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
    }
}
