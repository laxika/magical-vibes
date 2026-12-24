package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.i.IcyManipulator;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.t.Twiddle;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GlyphKeeper.class, IcyManipulator.class, LightningBolt.class, Twiddle.class})
class GlyphKeeperTest extends BaseCardTest {

    private UUID addGlyphKeeper() {
        Permanent gk = harness.addToBattlefieldAndReturn(player1, new GlyphKeeper());
        gk.setSummoningSick(false);
        return gk.getId();
    }

    @Test
    @DisplayName("Counters the first spell that targets it each turn")
    void countersFirstSpellEachTurn() {
        UUID gkId = addGlyphKeeper();

        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, gkId);

        // Lightning Bolt plus Glyph Keeper's counter trigger on top.
        assertThat(gd.stack).hasSizeGreaterThanOrEqualTo(2);

        harness.passBothPriorities(); // resolve the counter trigger

        // The bolt was countered — Glyph Keeper survives and the bolt is in its owner's graveyard.
        harness.assertOnBattlefield(player1, "Glyph Keeper");
        harness.assertInGraveyard(player2, "Lightning Bolt");
    }

    @Test
    @DisplayName("Counters an activated ability that targets it")
    void countersTargetingAbility() {
        UUID gkId = addGlyphKeeper();

        Permanent icy = harness.addToBattlefieldAndReturn(player2, new IcyManipulator());
        icy.setSummoningSick(false);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.activateAbility(player2,
                gd.playerBattlefields.get(player2.getId()).indexOf(icy), null, gkId);

        // Icy Manipulator's ability plus Glyph Keeper's counter trigger on top.
        assertThat(gd.stack).hasSizeGreaterThanOrEqualTo(2);

        harness.passBothPriorities(); // resolve the counter trigger

        // The ability was countered — Glyph Keeper is not tapped.
        Permanent gk = findPermanent(player1, "Glyph Keeper");
        assertThat(gk.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Counters its own controller's spell (no controller restriction)")
    void countersControllersOwnSpell() {
        UUID gkId = addGlyphKeeper();

        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, gkId);

        assertThat(gd.stack).hasSizeGreaterThanOrEqualTo(2);

        harness.passBothPriorities(); // resolve the counter trigger

        harness.assertOnBattlefield(player1, "Glyph Keeper");
        harness.assertInGraveyard(player1, "Lightning Bolt");
    }

    @Test
    @DisplayName("A second spell the same turn is not countered")
    void secondSpellSameTurnNotCountered() {
        UUID gkId = addGlyphKeeper();

        harness.setHand(player2, List.of(new LightningBolt(), new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 2);

        // First bolt is countered.
        harness.castInstant(player2, 0, gkId);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Glyph Keeper");

        // Second bolt the same turn: the trigger does not fire again — only the bolt is on the stack.
        harness.castInstant(player2, 0, gkId);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Lightning Bolt");

        harness.passBothPriorities(); // resolve the bolt — 3 damage is lethal to the 5/3

        harness.assertNotOnBattlefield(player1, "Glyph Keeper");
        harness.assertInGraveyard(player1, "Glyph Keeper");
    }

    @Test
    @DisplayName("Embalm creates a white Zombie token copy with no mana cost")
    void embalmCreatesWhiteZombieTokenCopy() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setGraveyard(player1, List.of(new GlyphKeeper()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities(); // resolve the Embalm ability

        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Glyph Keeper") && p.getCard().isToken())
                .findFirst().orElseThrow();

        assertThat(token.getCard().getColor()).isEqualTo(CardColor.WHITE);
        assertThat(token.getCard().getSubtypes()).contains(CardSubtype.ZOMBIE);
        assertThat(token.getCard().getManaCost()).isEmpty();
    }

    @Test
    void countersTheTriggeringAbilityWhenAnotherAbilityFromSameSourceIsOnStack() {
        UUID gkId = addGlyphKeeper();
        Permanent icy = harness.addToBattlefieldAndReturn(player2, new IcyManipulator());
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        int icyIndex = gd.playerBattlefields.get(player2.getId()).indexOf(icy);

        harness.activateAbility(player2, icyIndex, null, icy.getId());
        harness.setHand(player2, List.of(new Twiddle()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player2, 0, icy.getId());
        harness.handleMayAbilityChosen(player2, true);
        assertThat(icy.isTapped()).isFalse();

        harness.activateAbility(player2, icyIndex, null, gkId);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Glyph Keeper").isTapped()).isFalse();
        assertThat(icy.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void embalmExilesTheCardAsAnActivationCostAndTokenRetainsCounterAbility() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setGraveyard(player1, List.of(new GlyphKeeper()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.activateGraveyardAbility(player1, 0);
        harness.assertNotInGraveyard(player1, "Glyph Keeper");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(card -> card.getName()).contains("Glyph Keeper");
        harness.assertNotOnBattlefield(player1, "Glyph Keeper");
        harness.passBothPriorities();

        UUID tokenId = harness.getPermanentId(player1, "Glyph Keeper");
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, tokenId);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Glyph Keeper");
        harness.assertInGraveyard(player2, "Lightning Bolt");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void cannotEmbalmDuringOpponentsTurn() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setGraveyard(player1, List.of(new GlyphKeeper()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Glyph Keeper");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Counters the first spell that targets it after it left the battlefield and came back the same turn")
    void returnedGlyphKeeperCountersAgain() {
        UUID keeperId = addGlyphKeeper();
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, keeperId);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.setHand(player1, List.of());
        Permanent keeper = gqs.findPermanentById(gd, keeperId);
        gd.playerBattlefields.get(player1.getId()).remove(keeper);
        UUID returnedId = addGlyphKeeper();

        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, returnedId);

        assertThat(gd.stack).hasSize(2);
    }
}
