package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.b.BronzeSable;
import com.github.laxika.magicalvibes.cards.c.ChosenByHeliod;
import com.github.laxika.magicalvibes.cards.d.DauntlessOnslaught;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.Redirect;
import com.github.laxika.magicalvibes.cards.r.Reverberate;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnaxAndCymede.class, GrizzlyBears.class, Shock.class, BronzeSable.class, DauntlessOnslaught.class,
        ChosenByHeliod.class, Reverberate.class, Redirect.class})
class AnaxAndCymedeTest extends BaseCardTest {

    @Test
    @DisplayName("Heroic gives your creatures +1/+1 and trample")
    void heroicBoostsOwnCreaturesAndGrantsTrample() {
        Permanent anax = harness.addToBattlefieldAndReturn(player1, new AnaxAndCymede());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, anax.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, anax)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, anax)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, anax, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, opponentBears)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, opponentBears, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Heroic bonuses wear off at end of turn")
    void heroicBonusesWearOffAtEndOfTurn() {
        Permanent anax = harness.addToBattlefieldAndReturn(player1, new AnaxAndCymede());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, anax.getId());
        harness.passUntil(TurnStep.UPKEEP);

        assertThat(PermanentGrants.powerBoostOf(gd, bears)).isEqualTo(0);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bears)).isEqualTo(0);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("A spell targeting a player does not trigger heroic")
    void playerTargetDoesNotTriggerHeroic() {
        Permanent anax = harness.addToBattlefieldAndReturn(player1, new AnaxAndCymede());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, anax)).isEqualTo(0);
        assertThat(PermanentGrants.toughnessBoostOf(gd, anax)).isEqualTo(0);
        assertThat(gqs.hasKeyword(gd, anax, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("An opponent's spell targeting Anax and Cymede does not trigger heroic")
    void opponentSpellDoesNotTriggerHeroic() {
        Permanent anax = harness.addToBattlefieldAndReturn(player1, new AnaxAndCymede());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, anax.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, anax)).isEqualTo(0);
        assertThat(PermanentGrants.toughnessBoostOf(gd, anax)).isEqualTo(0);
        assertThat(gqs.hasKeyword(gd, anax, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("A multi-target spell triggers heroic once and heroic resolves first")
    void multiTargetSpellTriggersHeroicOnceBeforeSpellResolves() {
        Permanent anax = harness.addToBattlefieldAndReturn(player1, new AnaxAndCymede());
        Permanent sable = harness.addToBattlefieldAndReturn(player1, new BronzeSable());
        harness.setHand(player1, List.of(new DauntlessOnslaught()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castAndResolveInstant(player1, 0, List.of(sable.getId(), anax.getId()));

        assertThat(PermanentGrants.powerBoostOf(gd, anax)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, anax)).isEqualTo(1);
        assertThat(PermanentGrants.powerBoostOf(gd, sable)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, sable)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, anax, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, sable, Keyword.TRAMPLE)).isTrue();

        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, anax)).isEqualTo(3);
        assertThat(PermanentGrants.powerBoostOf(gd, sable)).isEqualTo(3);
    }

    @Test
    @DisplayName("Heroic affects creatures present at resolution but not creatures entering later")
    void heroicSnapshotsCreaturesAtResolution() {
        Permanent anax = harness.addToBattlefieldAndReturn(player1, new AnaxAndCymede());
        harness.setHand(player1, List.of(new DauntlessOnslaught()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castInstant(player1, 0, List.of(anax.getId()));
        Permanent beforeResolution = harness.addToBattlefieldAndReturn(player1, new BronzeSable());

        harness.passBothPriorities();
        Permanent afterResolution = harness.addToBattlefieldAndReturn(player1, new BronzeSable());

        assertThat(PermanentGrants.powerBoostOf(gd, beforeResolution)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, beforeResolution)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, beforeResolution, Keyword.TRAMPLE)).isTrue();
        assertThat(PermanentGrants.powerBoostOf(gd, afterResolution)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, afterResolution)).isZero();
        assertThat(gqs.hasKeyword(gd, afterResolution, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Successive spells targeting Anax and Cymede give cumulative heroic bonuses")
    void successiveSpellsGiveCumulativeBonuses() {
        Permanent anax = harness.addToBattlefieldAndReturn(player1, new AnaxAndCymede());
        Permanent sable = harness.addToBattlefieldAndReturn(player1, new BronzeSable());
        harness.setHand(player1, List.of(new DauntlessOnslaught(), new DauntlessOnslaught()));
        harness.addMana(player1, ManaColor.WHITE, 6);

        harness.castAndResolveInstant(player1, 0, List.of(anax.getId()));
        harness.passBothPriorities();
        harness.castAndResolveInstant(player1, 0, List.of(anax.getId()));

        assertThat(PermanentGrants.powerBoostOf(gd, sable)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, sable)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, sable, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("A spell targeting only another creature does not trigger heroic")
    void otherCreatureTargetDoesNotTriggerHeroic() {
        Permanent anax = harness.addToBattlefieldAndReturn(player1, new AnaxAndCymede());
        Permanent sable = harness.addToBattlefieldAndReturn(player1, new BronzeSable());
        harness.setHand(player1, List.of(new DauntlessOnslaught()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castAndResolveInstant(player1, 0, List.of(sable.getId()));

        assertThat(PermanentGrants.powerBoostOf(gd, anax)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, anax)).isZero();
        assertThat(gqs.hasKeyword(gd, anax, Keyword.TRAMPLE)).isFalse();
        assertThat(PermanentGrants.powerBoostOf(gd, sable)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, sable, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("An Aura spell targeting Anax and Cymede triggers heroic before the Aura resolves")
    void auraSpellTriggersHeroic() {
        Permanent anax = harness.addToBattlefieldAndReturn(player1, new AnaxAndCymede());
        Permanent sable = harness.addToBattlefieldAndReturn(player1, new BronzeSable());
        harness.setHand(player1, List.of(new ChosenByHeliod()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castEnchantment(player1, 0, anax.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Chosen by Heliod");
        assertThat(PermanentGrants.powerBoostOf(gd, sable)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, sable)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, sable, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("A copy you control of a spell targeting Anax and Cymede does not trigger heroic")
    void copiedSpellDoesNotTriggerHeroic() {
        Permanent anax = harness.addToBattlefieldAndReturn(player1, new AnaxAndCymede());
        Permanent sable = harness.addToBattlefieldAndReturn(player1, new BronzeSable());
        Shock shock = new Shock();
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(shock));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.setHand(player1, List.of(new Reverberate()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player2, 0, anax.getId());
        harness.passPriority(player2);
        harness.castAndResolveInstant(player1, 0, shock.getId());
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getLast().isCopy()).isTrue();
        assertThat(gd.stack.getLast().getControllerId()).isEqualTo(player1.getId());

        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Anax and Cymede");
        assertThat(PermanentGrants.powerBoostOf(gd, sable)).isZero();
        assertThat(gqs.hasKeyword(gd, sable, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Changing your spell's target to Anax and Cymede does not trigger heroic")
    void changedTargetDoesNotTriggerHeroic() {
        Permanent anax = harness.addToBattlefieldAndReturn(player1, new AnaxAndCymede());
        Permanent sable = harness.addToBattlefieldAndReturn(player1, new BronzeSable());
        Shock shock = new Shock();
        harness.setHand(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setHand(player2, List.of(new Redirect()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, player2.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, shock.getId());
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, anax.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getLast().getTargetId()).isEqualTo(anax.getId());

        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Anax and Cymede");
        assertThat(PermanentGrants.powerBoostOf(gd, sable)).isZero();
        assertThat(gqs.hasKeyword(gd, sable, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Heroic still boosts your creatures if Anax and Cymede dies in response")
    void heroicResolvesAfterSourceDies() {
        Permanent anax = harness.addToBattlefieldAndReturn(player1, new AnaxAndCymede());
        Permanent sable = harness.addToBattlefieldAndReturn(player1, new BronzeSable());
        harness.setHand(player1, List.of(new DauntlessOnslaught()));
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player1, 0, List.of(anax.getId()));
        harness.castAndResolveInstant(player2, 0, anax.getId());
        harness.assertInGraveyard(player1, "Anax and Cymede");
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, sable)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, sable)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, sable, Keyword.TRAMPLE)).isTrue();
    }
}
