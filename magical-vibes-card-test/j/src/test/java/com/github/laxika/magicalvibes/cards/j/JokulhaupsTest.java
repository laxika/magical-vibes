package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.MysticRemora;
import com.github.laxika.magicalvibes.cards.z.ZuranOrb;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@CardUsed({Jokulhaups.class, BalduvianBears.class, ZuranOrb.class, MysticRemora.class, Forest.class})
class JokulhaupsTest extends BaseCardTest {

    @Test
    @DisplayName("Jokulhaups destroys all artifacts, creatures, and lands")
    void destroysArtifactsCreaturesAndLands() {
        harness.addToBattlefield(player1, new BalduvianBears());
        harness.addToBattlefield(player1, new ZuranOrb());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new BalduvianBears());
        harness.addToBattlefield(player2, new Forest());

        harness.castFromHand(player1, new Jokulhaups(), "{4}{R}{R}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Balduvian Bears");
        harness.assertNotOnBattlefield(player1, "Zuran Orb");
        harness.assertNotOnBattlefield(player1, "Forest");
        harness.assertNotOnBattlefield(player2, "Balduvian Bears");
        harness.assertNotOnBattlefield(player2, "Forest");
    }

    @Test
    @DisplayName("Jokulhaups does not destroy enchantments")
    void doesNotDestroyEnchantments() {
        harness.addToBattlefield(player1, new MysticRemora());

        harness.castFromHand(player1, new Jokulhaups(), "{4}{R}{R}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Mystic Remora");
    }

    @Test
    @DisplayName("Destroyed permanents can't be regenerated")
    void destroyedPermanentsCannotBeRegenerated() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new BalduvianBears());
        WaitingEffects.addRegenerationShields(gd, bears.getId(), 1);

        harness.castFromHand(player1, new Jokulhaups(), "{4}{R}{R}");
        harness.passBothPriorities();

        // Regeneration shield does not save the creature from Jokulhaups.
        harness.assertNotOnBattlefield(player1, "Balduvian Bears");
        harness.assertInGraveyard(player1, "Balduvian Bears");
    }

    @Test
    @DisplayName("Indestructible permanents survive Jokulhaups")
    void indestructiblePermanentsSurvive() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new BalduvianBears());
        PermanentGrants.keywordUntilEndOfTurn(gd, bears, Keyword.INDESTRUCTIBLE);

        harness.castFromHand(player1, new Jokulhaups(), "{4}{R}{R}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Balduvian Bears");
    }

    @Test
    @DisplayName("Regeneration cannot save artifacts or lands from Jokulhaups")
    void artifactsAndLandsCannotBeRegenerated() {
        Permanent orb = harness.addToBattlefieldAndReturn(player1, new ZuranOrb());
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        WaitingEffects.addRegenerationShields(gd, orb.getId(), 1);
        WaitingEffects.addRegenerationShields(gd, forest.getId(), 1);

        harness.castFromHand(player1, new Jokulhaups(), "{4}{R}{R}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Zuran Orb");
        harness.assertInGraveyard(player1, "Zuran Orb");
        harness.assertNotOnBattlefield(player2, "Forest");
        harness.assertInGraveyard(player2, "Forest");
    }

    @Test
    @DisplayName("Shroud does not protect creatures from Jokulhaups")
    void destroysCreaturesWithShroud() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        PermanentGrants.keywordUntilEndOfTurn(gd, bears, Keyword.SHROUD);

        harness.castFromHand(player1, new Jokulhaups(), "{4}{R}{R}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Balduvian Bears");
        harness.assertInGraveyard(player2, "Balduvian Bears");
    }

    @Test
    @DisplayName("Jokulhaups resolves when there are no permanents to destroy")
    void resolvesOnEmptyBattlefield() {
        harness.castFromHand(player1, new Jokulhaups(), "{4}{R}{R}");
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Jokulhaups");
    }
}
