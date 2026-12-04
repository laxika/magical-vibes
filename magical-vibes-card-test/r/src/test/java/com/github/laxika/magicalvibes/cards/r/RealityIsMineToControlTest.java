package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.d.DarkRitual;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RealityIsMineToControl.class, DarkRitual.class, GrizzlyBears.class})
class RealityIsMineToControlTest extends BaseCardTest {

    @Test
    @DisplayName("Accepting abandons the face-up scheme and copies the spell")
    void faceUpSchemeInCommandZoneIsAbandonedToCopySpell() {
        RealityIsMineToControl scheme = addScheme();
        harness.setHand(player1, List.of(new DarkRitual()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstant(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.faceDownCommandZoneCards).contains(scheme.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(6);
    }

    @Test
    @DisplayName("Declining keeps the scheme face up and copies nothing")
    void decliningKeepsSchemeAndDoesNotCopySpell() {
        RealityIsMineToControl scheme = addScheme();
        harness.setHand(player1, List.of(new DarkRitual()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstant(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.faceDownCommandZoneCards).doesNotContain(scheme.getId());
        assertThat(gd.stack).filteredOn(entry -> entry.getCard() instanceof DarkRitual).hasSize(1);
    }

    @Test
    @DisplayName("The copy of a permanent spell becomes a token")
    void copyingPermanentSpellCreatesTokenPermanent() {
        addScheme();
        GrizzlyBears spell = new GrizzlyBears();
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals(spell.getName()))
                .hasSize(2)
                .anyMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("A second trigger finds the scheme already abandoned and copies nothing")
    void secondTriggerAfterAbandonCopiesNothing() {
        RealityIsMineToControl scheme = addScheme();
        harness.setHand(player1, List.of(new DarkRitual(), new DarkRitual()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castInstant(player1, 0);
        harness.castInstant(player1, 0);
        // Accept every "abandon" offered while the stack resolves.
        for (int i = 0; i < 20 && (!gd.stack.isEmpty() || gd.interaction.activeInteraction() != null); i++) {
            if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
                harness.handleMayAbilityChosen(player1, true);
            } else {
                harness.passBothPriorities();
            }
        }

        assertThat(gd.faceDownCommandZoneCards).contains(scheme.getId());
        // Two Dark Rituals and one copy: the first trigger's copy only.
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(9);
    }

    @Test
    @DisplayName("It doesn't trigger for an opponent's spell")
    void faceUpSchemeInCommandZoneDoesNotTriggerForOpponentsSpell() {
        RealityIsMineToControl scheme = addScheme();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new DarkRitual()));
        harness.addMana(player2, ManaColor.BLACK, 1);

        harness.castInstant(player2, 0);

        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.faceDownCommandZoneCards).doesNotContain(scheme.getId());
    }

    private RealityIsMineToControl addScheme() {
        RealityIsMineToControl scheme = new RealityIsMineToControl();
        gd.playerCommandZones.get(player1.getId()).add(scheme);
        return scheme;
    }
}
