package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.n.NightscapeApprentice;
import com.github.laxika.magicalvibes.cards.r.RagingKavu;
import com.github.laxika.magicalvibes.cards.r.Repulse;
import com.github.laxika.magicalvibes.cards.s.SwayOfIllusion;
import com.github.laxika.magicalvibes.cards.y.YavimayaBarbarian;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AgonizingDemise.class, YavimayaBarbarian.class, NightscapeApprentice.class, Forest.class,
        RagingKavu.class, SwayOfIllusion.class, Repulse.class})
class AgonizingDemiseTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys a nonblack creature without kicker")
    void destroysCreatureWithoutKicker() {
        Permanent barbarian = harness.addToBattlefieldAndReturn(player2, new YavimayaBarbarian());
        cast(barbarian, false);

        harness.assertNotOnBattlefield(player2, "Yavimaya Barbarian");
        harness.assertInGraveyard(player2, "Yavimaya Barbarian");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Destroys the creature and deals damage equal to its power when kicked")
    void destroysCreatureAndDamagesItsControllerWhenKicked() {
        Permanent barbarian = harness.addToBattlefieldAndReturn(player2, new YavimayaBarbarian());
        cast(barbarian, true);

        harness.assertNotOnBattlefield(player2, "Yavimaya Barbarian");
        harness.assertInGraveyard(player2, "Yavimaya Barbarian");
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("The destruction cannot be regenerated")
    void cannotBeRegenerated() {
        Permanent barbarian = harness.addToBattlefieldAndReturn(player2, new YavimayaBarbarian());
        WaitingEffects.addRegenerationShields(gd, barbarian.getId(), 1);
        cast(barbarian, false);

        harness.assertNotOnBattlefield(player2, "Yavimaya Barbarian");
        harness.assertInGraveyard(player2, "Yavimaya Barbarian");
    }

    @Test
    @DisplayName("Cannot target a black creature")
    void cannotTargetBlackCreature() {
        Permanent blackCreature = harness.addToBattlefieldAndReturn(player2, new NightscapeApprentice());
        harness.setHand(player1, List.of(new AgonizingDemise()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, blackCreature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNoncreaturePermanent() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(new AgonizingDemise()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, forest.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Kicked: damages its caster when it destroys the caster's own creature")
    void kickedSpellDamagesControllerOfOwnCreature() {
        Permanent barbarian = harness.addToBattlefieldAndReturn(player1, new YavimayaBarbarian());
        cast(barbarian, true);

        harness.assertInGraveyard(player1, "Yavimaya Barbarian");
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Kicked: the damage counts power boosts on the destroyed creature")
    void kickedSpellUsesModifiedPower() {
        Permanent barbarian = harness.addToBattlefieldAndReturn(player2, new YavimayaBarbarian());
        PermanentGrants.setPowerBoost(gd, barbarian, 3);
        cast(barbarian, true);

        harness.assertInGraveyard(player2, "Yavimaya Barbarian");
        harness.assertLife(player2, 15);
    }

    @Test
    @DisplayName("Kicked: still deals damage when the creature is indestructible")
    void kickedSpellDealsDamageEvenIfCreatureIsIndestructible() {
        Permanent barbarian = harness.addToBattlefieldAndReturn(player2, new YavimayaBarbarian());
        PermanentGrants.keywordUntilEndOfTurn(gd, barbarian, Keyword.INDESTRUCTIBLE);
        cast(barbarian, true);

        harness.assertOnBattlefield(player2, "Yavimaya Barbarian");
        harness.assertNotInGraveyard(player2, "Yavimaya Barbarian");
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Kicked: the destruction cannot be regenerated and damage is dealt")
    void kickedDestructionCannotBeRegenerated() {
        Permanent barbarian = harness.addToBattlefieldAndReturn(player2, new YavimayaBarbarian());
        WaitingEffects.addRegenerationShields(gd, barbarian.getId(), 1);
        cast(barbarian, true);

        harness.assertNotOnBattlefield(player2, "Yavimaya Barbarian");
        harness.assertInGraveyard(player2, "Yavimaya Barbarian");
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Kicked: damages the player controlling a stolen creature, not its owner")
    void kickedSpellDamagesControllerOfStolenCreature() {
        YavimayaBarbarian card = new YavimayaBarbarian();
        card.setOwnerId(player1.getId());
        Permanent barbarian = harness.addToBattlefieldAndReturn(player2, card);
        setOwnerAndController(barbarian, player1, player2);
        cast(barbarian, true);

        harness.assertNotOnBattlefield(player2, "Yavimaya Barbarian");
        harness.assertInGraveyard(player1, "Yavimaya Barbarian");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Kicked: a creature with negative power is destroyed and no damage is dealt")
    void kickedSpellDealsNoDamageForNegativePower() {
        Permanent barbarian = harness.addToBattlefieldAndReturn(player2, new YavimayaBarbarian());
        PermanentGrants.setPowerBoost(gd, barbarian, -3);
        cast(barbarian, true);

        harness.assertInGraveyard(player2, "Yavimaya Barbarian");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Kicked: does nothing if the target becomes black in response")
    @CardUsed({AgonizingDemise.class, RagingKavu.class, SwayOfIllusion.class, Forest.class})
    void kickedSpellDoesNothingIfTargetBecomesBlack() {
        Permanent kavu = harness.addToBattlefieldAndReturn(player2, new RagingKavu());
        harness.setHand(player2, List.of(new SwayOfIllusion()));
        harness.setLibrary(player2, List.of(new Forest()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        putKickedOnStack(kavu);

        harness.castInstant(player2, 0, List.of(kavu.getId()));
        harness.passBothPriorities();
        harness.handleListChoice(player2, "BLACK");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Raging Kavu");
        harness.assertInGraveyard(player1, "Agonizing Demise");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Kicked: deals no damage if the target leaves the battlefield in response")
    @CardUsed({AgonizingDemise.class, RagingKavu.class, Repulse.class, Forest.class})
    void kickedSpellDealsNoDamageIfTargetLeaves() {
        Permanent kavu = harness.addToBattlefieldAndReturn(player2, new RagingKavu());
        harness.setHand(player2, List.of(new Repulse()));
        harness.setLibrary(player2, List.of(new Forest()));
        harness.addMana(player2, ManaColor.BLUE, 3);
        putKickedOnStack(kavu);

        harness.castAndResolveInstant(player2, 0, kavu.getId());
        harness.passBothPriorities();

        harness.assertInHand(player2, "Raging Kavu");
        harness.assertInGraveyard(player1, "Agonizing Demise");
        harness.assertLife(player2, 20);
    }

    private void putKickedOnStack(Permanent target) {
        harness.setHand(player1, List.of(new AgonizingDemise()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castKickedInstant(player1, 0, target.getId());
    }

    private void cast(Permanent target, boolean kicked) {
        harness.setHand(player1, List.of(new AgonizingDemise()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        if (kicked) {
            harness.addMana(player1, ManaColor.RED, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 1);
        }

        if (kicked) {
            harness.castKickedInstant(player1, 0, target.getId());
        } else {
            harness.castAndResolveInstant(player1, 0, target.getId());
            return;
        }
        harness.passBothPriorities();
    }
}
