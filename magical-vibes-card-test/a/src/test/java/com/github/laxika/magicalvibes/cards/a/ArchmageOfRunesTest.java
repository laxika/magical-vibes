package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BurstLightning;
import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.t.TearAsunder;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.t.ThinkTwice;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArchmageOfRunes.class, AngelsMercy.class, BurstLightning.class, Cancel.class, Divination.class,
        GrizzlyBears.class, LightningBolt.class, TearAsunder.class, ThinkTwice.class})
class ArchmageOfRunesTest extends BaseCardTest {

    @Test
    @DisplayName("Sorcery spells you cast cost {1} less")
    void sorcerySpellsCostOneLess() {
        harness.addToBattlefield(player1, new ArchmageOfRunes());
        harness.setHand(player1, List.of(new Divination()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorcery(player1, 0, 0);

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Divination"));
    }

    @Test
    @DisplayName("Instant spells you cast cost {1} less")
    void instantSpellsCostOneLess() {
        harness.addToBattlefield(player1, new ArchmageOfRunes());
        harness.setHand(player1, List.of(new AngelsMercy()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0);

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack).anyMatch(e -> e.getCard().getName().equals("Angel's Mercy"));
    }

    @Test
    @DisplayName("Creature spells are not reduced")
    void creatureSpellsAreNotReduced() {
        harness.addToBattlefield(player1, new ArchmageOfRunes());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Casting an instant triggers a draw")
    void castingInstantTriggersDraw() {
        harness.addToBattlefield(player1, new ArchmageOfRunes());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        int handSizeBefore = gd.playerHands.get(player1.getId()).size();
        harness.castInstant(player1, 0, player2.getId());

        GameData gameData = harness.getGameData();
        assertThat(gameData.stack).hasSize(2);
        assertThat(gameData.stack).anyMatch(e -> e.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                && e.getCard().getName().equals("Archmage of Runes"));

        harness.passBothPriorities();

        assertThat(gameData.playerHands.get(player1.getId())).hasSize(handSizeBefore);
    }

    @Test
    @DisplayName("Casting a creature does not trigger a draw")
    void castingCreatureDoesNotTriggerDraw() {
        harness.addToBattlefield(player1, new ArchmageOfRunes());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);

        GameData gameData = harness.getGameData();
        assertThat(gameData.stack).hasSize(1);
        assertThat(gameData.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
    }

    @Test
    @DisplayName("Sorcery cast trigger draws before the sorcery resolves")
    void sorceryTriggerDrawsBeforeSpellResolves() {
        harness.addToBattlefield(player1, new ArchmageOfRunes());
        harness.setHand(player1, List.of(new Divination()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(Divination.class);

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Opponent spells receive neither a reduction nor a draw trigger")
    void opponentSpellsAreUnaffected() {
        harness.addToBattlefield(player1, new ArchmageOfRunes());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new AngelsMercy()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castInstant(player2, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.INSTANT_SPELL);
    }

    @Test
    @DisplayName("Multiple Archmages each reduce the cost and draw a card")
    void multipleArchmagesApplyIndependently() {
        harness.addToBattlefield(player1, new ArchmageOfRunes());
        harness.addToBattlefield(player1, new ArchmageOfRunes());
        harness.setHand(player1, List.of(new Divination()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castSorcery(player1, 0, 0);

        assertThat(gd.stack).hasSize(3);
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
    }

    @Test
    @DisplayName("Generic cost reduction cannot pay colored mana")
    void reductionDoesNotRemoveColoredMana() {
        harness.addToBattlefield(player1, new ArchmageOfRunes());
        harness.setHand(player1, List.of(new LightningBolt()));

        assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The draw trigger still resolves when the spell that caused it is countered")
    @CardUsed({ArchmageOfRunes.class, Divination.class, Cancel.class, GrizzlyBears.class})
    void triggerResolvesWhenSpellIsCountered() {
        harness.addToBattlefield(player1, new ArchmageOfRunes());
        Divination divination = new Divination();
        harness.setHand(player1, List.of(divination));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setHand(player2, List.of(new Cancel()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castSorcery(player1, 0, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, divination.getId());
        assertThat(gd.stack).hasSize(3);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Divination");
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An instant cast with flashback costs {1} less and triggers the draw")
    @CardUsed({ArchmageOfRunes.class, ThinkTwice.class, GrizzlyBears.class})
    void flashbackCastIsReducedAndTriggersDraw() {
        harness.addToBattlefield(player1, new ArchmageOfRunes());
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(new ThinkTwice()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castFlashback(player1, 0);

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("The reduction applies to a kicker cost when the mana cost has no generic mana")
    @CardUsed({ArchmageOfRunes.class, BurstLightning.class})
    void reductionAppliesToKickerCost() {
        harness.addToBattlefield(player1, new ArchmageOfRunes());
        harness.setHand(player1, List.of(new BurstLightning()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        int lifeBefore = gd.getLife(player2.getId());

        harness.castKickedInstant(player1, 0, player2.getId());

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        resolveAllTriggers();

        harness.assertLife(player2, lifeBefore - 4);
    }

    @Test
    @DisplayName("A spell that only has a target when kicked is offered when the reduction makes the kicked cost payable")
    @CardUsed({ArchmageOfRunes.class, TearAsunder.class, GrizzlyBears.class})
    void spellNeedingKickerForTargetIsOfferedAtReducedCost() {
        harness.addToBattlefield(player1, new ArchmageOfRunes());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new TearAsunder()));
        // {1}{G} kicked with {1}{B} costs {2}{B}{G}, less {1}.
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.ensurePriority(player1);

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableCardIndices(gd, player1.getId())).containsExactly(0);
    }

    @Test
    @DisplayName("A spell that only has a target when kicked isn't offered when an increase makes the kicked cost unpayable")
    @CardUsed({ThaliaGuardianOfThraben.class, TearAsunder.class})
    void spellNeedingKickerForTargetIsNotOfferedAtIncreasedCost() {
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.setHand(player1, List.of(new TearAsunder()));
        // {1}{G} kicked with {1}{B} costs {2}{B}{G}, and {1} more.
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.ensurePriority(player1);

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableCardIndices(gd, player1.getId())).isEmpty();

        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableCardIndices(gd, player1.getId())).containsExactly(0);
    }
}
