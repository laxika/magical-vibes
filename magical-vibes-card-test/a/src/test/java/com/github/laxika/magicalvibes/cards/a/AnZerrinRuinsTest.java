package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CopyEnchantment;
import com.github.laxika.magicalvibes.cards.d.DwarvenTrader;
import com.github.laxika.magicalvibes.cards.e.EbonyRhino;
import com.github.laxika.magicalvibes.cards.f.FirdochCore;
import com.github.laxika.magicalvibes.cards.w.WoodlandChangeling;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnZerrinRuins.class, DwarvenTrader.class, EbonyRhino.class, WoodlandChangeling.class, FirdochCore.class,
        CopyEnchantment.class})
class AnZerrinRuinsTest extends BaseCardTest {

    @Test
    @DisplayName("Creature of the chosen type stays tapped through its controller's untap step")
    void chosenTypeDoesNotUntap() {
        addRuins(player1, CardSubtype.DWARF);
        Permanent dwarf = addCreatureReady(player1, new DwarvenTrader());
        dwarf.tap();

        advanceToUpkeep(player1);

        assertThat(dwarf.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Creature of another type untaps normally")
    void otherTypeUntaps() {
        addRuins(player1, CardSubtype.DWARF);
        Permanent rhino = addCreatureReady(player1, new EbonyRhino());
        rhino.tap();

        advanceToUpkeep(player1);

        assertThat(rhino.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Locks opponents' creatures of the chosen type too")
    void affectsOpponentCreatures() {
        addRuins(player1, CardSubtype.DWARF);
        Permanent opponentDwarf = addCreatureReady(player2, new DwarvenTrader());
        opponentDwarf.tap();

        advanceToUpkeep(player2);

        assertThat(opponentDwarf.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The lock remains active while the Ruins is tapped")
    void lockAppliesWhileRuinsIsTapped() {
        Permanent ruins = addRuins(player1, CardSubtype.DWARF);
        ruins.tap();
        Permanent dwarf = addCreatureReady(player1, new DwarvenTrader());
        dwarf.tap();

        advanceToUpkeep(player1);

        assertThat(dwarf.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Once the Ruins leaves the battlefield, the lock is gone")
    void untapsAfterRuinsLeaves() {
        Permanent ruins = addRuins(player1, CardSubtype.DWARF);
        Permanent dwarf = addCreatureReady(player1, new DwarvenTrader());
        dwarf.tap();

        gd.playerBattlefields.get(player1.getId()).remove(ruins);

        advanceToUpkeep(player1);

        assertThat(dwarf.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Casting the Ruins prompts for a creature type, which then locks matching creatures")
    void choosesTypeOnEnter() {
        Permanent dwarf = addCreatureReady(player1, new DwarvenTrader());
        dwarf.tap();

        harness.castFromHand(player1, new AnZerrinRuins(), "{2}{R}{R}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "DWARF");

        advanceToUpkeep(player1);

        assertThat(dwarf.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Separate Ruins retain independent choices, and removing one releases only its type")
    void separateRuinsHaveIndependentChoices() {
        Permanent dwarfRuins = addRuins(player1, CardSubtype.DWARF);
        addRuins(player2, CardSubtype.RHINO);
        Permanent dwarf = addCreatureReady(player1, new DwarvenTrader());
        Permanent rhino = addCreatureReady(player1, new EbonyRhino());
        dwarf.tap();
        rhino.tap();

        advanceToUpkeep(player1);

        assertThat(dwarf.isTapped()).isTrue();
        assertThat(rhino.isTapped()).isTrue();

        gd.playerBattlefields.get(player1.getId()).remove(dwarfRuins);
        advanceToUpkeep(player1);

        assertThat(dwarf.isTapped()).isFalse();
        assertThat(rhino.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Matching creatures that are untapped stay untapped")
    void doesNotTapMatchingCreatures() {
        addRuins(player1, CardSubtype.DWARF);
        Permanent dwarf = addCreatureReady(player1, new DwarvenTrader());

        advanceToUpkeep(player1);

        assertThat(dwarf.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A creature with changeling is of the chosen type and stays tapped")
    void changelingDoesNotUntap() {
        addRuins(player1, CardSubtype.DWARF);
        Permanent changeling = addCreatureReady(player1, new WoodlandChangeling());
        changeling.tap();

        advanceToUpkeep(player1);

        assertThat(changeling.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A noncreature permanent of the chosen type untaps normally")
    void noncreaturePermanentOfChosenTypeUntaps() {
        addRuins(player1, CardSubtype.DWARF);
        Permanent core = harness.addToBattlefieldAndReturn(player1, new FirdochCore());
        core.tap();

        advanceToUpkeep(player1);

        assertThat(core.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A face-down creature has no creature types, so it untaps normally")
    void faceDownCreatureUntaps() {
        addRuins(player1, CardSubtype.DWARF);
        Permanent faceDownDwarf = faceDown(player1, new DwarvenTrader());
        faceDownDwarf.tap();

        advanceToUpkeep(player1);

        assertThat(faceDownDwarf.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A copy of the Ruins gets its own creature type choice and locks that type as well")
    void copyChoosesItsOwnType() {
        Permanent ruins = addRuins(player1, CardSubtype.DWARF);
        Permanent dwarf = addCreatureReady(player1, new DwarvenTrader());
        Permanent rhino = addCreatureReady(player1, new EbonyRhino());
        dwarf.tap();
        rhino.tap();

        harness.castFromHand(player1, new CopyEnchantment(), "{2}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, ruins.getId());
        harness.handleListChoice(player1, "RHINO");

        advanceToUpkeep(player1);

        assertThat(dwarf.isTapped()).isTrue();
        assertThat(rhino.isTapped()).isTrue();
    }

    private Permanent addRuins(Player player, CardSubtype chosen) {
        Permanent ruins = harness.addToBattlefieldAndReturn(player, new AnZerrinRuins());
        ruins.setChosenSubtype(chosen);
        return ruins;
    }

}
