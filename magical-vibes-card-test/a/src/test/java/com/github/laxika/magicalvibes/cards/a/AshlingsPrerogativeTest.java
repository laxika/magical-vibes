package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ChromeshellCrab;
import com.github.laxika.magicalvibes.cards.e.EidolonOfBlossoms;
import com.github.laxika.magicalvibes.cards.f.FlickerOfFate;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HowlingMine;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMachines;
import com.github.laxika.magicalvibes.cards.p.ProteanHydra;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaValueParity;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// GrizzlyBears = {1}{G} (mana value 2, even); LlanowarElves = {G} (mana value 1, odd).
@CardUsed({AshlingsPrerogative.class, GrizzlyBears.class, LlanowarElves.class,
        ChromeshellCrab.class, HowlingMine.class, MarchOfTheMachines.class,
        EidolonOfBlossoms.class, FlickerOfFate.class, ProteanHydra.class})
class AshlingsPrerogativeTest extends BaseCardTest {

    private Permanent addPrerogativeWithParity(com.github.laxika.magicalvibes.model.Player owner, ManaValueParity parity) {
        Permanent perm = harness.addToBattlefieldAndReturn(owner, new AshlingsPrerogative());
        perm.updateOwnChoices(choices -> choices.withManaValueParity(parity));
        return perm;
    }

    private Permanent find(com.github.laxika.magicalvibes.model.Player owner, String name) {
        return findPermanent(owner, name);
    }

    // ===== Enter-time odd/even choice =====

    @Test
    @DisplayName("Resolving awaits an odd/even choice")
    void resolvingAwaitsParityChoice() {
        harness.castFromHand(player1, new AshlingsPrerogative(), "{1}{R}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Choosing odd stores the parity on the permanent")
    void choosingSetsParity() {
        harness.castFromHand(player1, new AshlingsPrerogative(), "{1}{R}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "ODD");

        assertThat(find(player1, "Ashling's Prerogative").getChosenManaValueParity())
                .isEqualTo(ManaValueParity.ODD);
    }

    // ===== Static: haste to creatures of the chosen quality (any controller) =====

    @Test
    @DisplayName("Even chosen: even-MV creatures have haste, odd-MV do not")
    void evenGrantsHasteToEvenCreatures() {
        addPrerogativeWithParity(player1, ManaValueParity.EVEN);
        harness.addToBattlefield(player1, new GrizzlyBears());  // MV 2, even
        harness.addToBattlefield(player1, new LlanowarElves()); // MV 1, odd

        assertThat(gqs.hasKeyword(gd, find(player1, "Grizzly Bears"), Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, find(player1, "Llanowar Elves"), Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Haste is granted to opponents' matching creatures too")
    void hasteAffectsOpponentCreatures() {
        addPrerogativeWithParity(player1, ManaValueParity.EVEN);
        harness.addToBattlefield(player2, new GrizzlyBears()); // MV 2, even

        assertThat(gqs.hasKeyword(gd, find(player2, "Grizzly Bears"), Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Odd chosen: odd-MV creatures have haste, even-MV do not")
    void oddGrantsHasteToOddCreatures() {
        addPrerogativeWithParity(player1, ManaValueParity.ODD);
        harness.addToBattlefield(player1, new GrizzlyBears());  // MV 2, even
        harness.addToBattlefield(player1, new LlanowarElves()); // MV 1, odd

        assertThat(gqs.hasKeyword(gd, find(player1, "Llanowar Elves"), Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, find(player1, "Grizzly Bears"), Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("No haste granted before a quality is chosen")
    void noHasteBeforeChoice() {
        harness.addToBattlefield(player1, new AshlingsPrerogative()); // parity unchosen (null)
        harness.addToBattlefield(player1, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, find(player1, "Grizzly Bears"), Keyword.HASTE)).isFalse();
    }

    // ===== Replacement: creatures without the chosen quality enter tapped =====

    @Test
    @DisplayName("Even chosen: an odd-MV creature enters tapped")
    void unmatchedParityCreatureEntersTapped() {
        addPrerogativeWithParity(player1, ManaValueParity.EVEN);
        harness.castFromHand(player1, new LlanowarElves(), "{G}");
        harness.passBothPriorities();

        assertThat(find(player1, "Llanowar Elves").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Even chosen: an even-MV creature enters untapped")
    void matchedParityCreatureEntersUntapped() {
        addPrerogativeWithParity(player1, ManaValueParity.EVEN);
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();

        assertThat(find(player1, "Grizzly Bears").isTapped()).isFalse();
    }

    @Test
    @DisplayName("Enters-tapped applies to opponents' creatures too")
    void unmatchedParityOpponentCreatureEntersTapped() {
        addPrerogativeWithParity(player1, ManaValueParity.EVEN);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player2, new LlanowarElves(), "{G}");
        harness.passBothPriorities();

        assertThat(find(player2, "Llanowar Elves").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Odd chosen: an even-MV creature enters tapped")
    void oddChosenEvenCreatureEntersTapped() {
        addPrerogativeWithParity(player1, ManaValueParity.ODD);
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();

        assertThat(find(player1, "Grizzly Bears").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Odd chosen: an odd-mana-value creature enters untapped with haste")
    void oddChosenOddCreatureEntersUntappedWithHaste() {
        addPrerogativeWithParity(player1, ManaValueParity.ODD);
        harness.castFromHand(player1, new LlanowarElves(), "{G}");
        harness.passBothPriorities();

        Permanent elves = find(player1, "Llanowar Elves");
        assertThat(elves.isTapped()).isFalse();
        assertThat(gqs.hasKeyword(gd, elves, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Even chosen: a face-down creature enters untapped and has haste")
    void faceDownCreatureUsesZeroManaValueForEvenChoice() {
        addPrerogativeWithParity(player1, ManaValueParity.EVEN);
        harness.setHand(player1, List.of(new ChromeshellCrab()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();

        Permanent crab = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isFaceDown).findFirst().orElseThrow();
        assertThat(crab.isTapped()).isFalse();
        assertThat(gqs.hasKeyword(gd, crab, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Odd chosen: a face-down creature enters tapped without haste")
    void faceDownCreatureUsesZeroManaValueForOddChoice() {
        addPrerogativeWithParity(player1, ManaValueParity.ODD);
        harness.setHand(player1, List.of(new ChromeshellCrab()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();

        Permanent crab = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isFaceDown).findFirst().orElseThrow();
        assertThat(crab.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, crab, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("An artifact entering as a creature uses the enters-tapped replacement")
    void animatedArtifactOfUnchosenParityEntersTapped() {
        addPrerogativeWithParity(player1, ManaValueParity.ODD);
        harness.addToBattlefield(player1, new MarchOfTheMachines());
        harness.castFromHand(player1, new HowlingMine(), "{2}");
        harness.passBothPriorities();

        assertThat(find(player1, "Howling Mine").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Opposite choices on two Prerogatives give every creature haste and tapped entry")
    void oppositeChoicesApplyIndependently() {
        addPrerogativeWithParity(player1, ManaValueParity.EVEN);
        addPrerogativeWithParity(player2, ManaValueParity.ODD);
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();
        harness.castFromHand(player1, new LlanowarElves(), "{G}");
        harness.passBothPriorities();

        Permanent bears = find(player1, "Grizzly Bears");
        Permanent elves = find(player1, "Llanowar Elves");
        assertThat(bears.isTapped()).isTrue();
        assertThat(elves.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, elves, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Choosing even on resolution grants haste to matching creatures already in play")
    void choosingEvenAppliesToExistingCreatures() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent elves = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        harness.castFromHand(player1, new AshlingsPrerogative(), "{1}{R}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "EVEN");

        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, elves, Keyword.HASTE)).isFalse();
        assertThat(bears.isTapped()).isFalse();
        assertThat(elves.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Casting it triggers another permanent's \"whenever an enchantment enters\" ability after the choice")
    void castEntryTriggersConstellation() {
        harness.addToBattlefield(player1, new EidolonOfBlossoms());
        harness.castFromHand(player1, new AshlingsPrerogative(), "{1}{R}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "EVEN");

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Returning from exile makes a new odd or even choice")
    void flickeredPrerogativeChoosesAgain() {
        Permanent original = addPrerogativeWithParity(player1, ManaValueParity.EVEN);
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new LlanowarElves());
        harness.setHand(player1, List.of(new FlickerOfFate()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, original.getId());
        harness.handleListChoice(player1, "ODD");

        Permanent returned = find(player1, "Ashling's Prerogative");
        assertThat(returned.getId()).isNotEqualTo(original.getId());
        assertThat(gqs.hasKeyword(gd, find(player1, "Grizzly Bears"), Keyword.HASTE)).isFalse();
        assertThat(gqs.hasKeyword(gd, find(player1, "Llanowar Elves"), Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("X in an entering creature's mana cost counts as zero whatever was paid for it")
    void xCountsAsZeroForEnteringCreature() {
        addPrerogativeWithParity(player1, ManaValueParity.ODD);
        harness.setHand(player1, List.of(new ProteanHydra())); // {X}{G}: mana value 2 on the stack, 1 here
        harness.addMana(player1, ManaColor.GREEN, 2);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1).build());
        harness.passBothPriorities();

        Permanent hydra = find(player1, "Protean Hydra");
        assertThat(hydra.isTapped()).isFalse();
        assertThat(gqs.hasKeyword(gd, hydra, Keyword.HASTE)).isTrue();
    }

}
