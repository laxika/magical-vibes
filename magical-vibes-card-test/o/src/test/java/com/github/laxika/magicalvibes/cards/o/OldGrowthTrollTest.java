package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.w.WrathOfGod;
import com.github.laxika.magicalvibes.model.CardSubtype;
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

@CardUsed({OldGrowthTroll.class, Forest.class, WrathOfGod.class, Murder.class, GrafdiggersCage.class})
class OldGrowthTrollTest extends BaseCardTest {

    @Test
    @DisplayName("When Old-Growth Troll dies as a creature, it returns as an Aura attached to a Forest")
    void returnsAsAuraAttachedToForest() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.addToBattlefield(player1, new OldGrowthTroll());

        destroyTroll();

        Permanent aura = findPermanent(player1, "Old-Growth Troll");
        assertThat(aura.getAttachedTo()).isEqualTo(forest.getId());
        assertThat(aura.getCard().isAura()).isTrue();
        assertThat(gqs.isCreature(gd, aura)).isFalse();
    }

    @Test
    @DisplayName("The returned Aura grants its enchanted Forest the two printed abilities")
    void grantsForestAbilities() {
        Permanent forest = returnTrollAttachedToForest();

        harness.activateAbility(player1, battlefieldIndex(forest), 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(2);
        assertThat(forest.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The Forest ability sacrifices the land and creates a tapped Troll Warrior")
    void forestAbilityCreatesTrollWarrior() {
        Permanent forest = returnTrollAttachedToForest();
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, battlefieldIndex(forest), 1, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(forest);
        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .filter(permanent -> permanent.getCard().getSubtypes().contains(CardSubtype.TROLL))
                .findFirst()
                .orElseThrow();
        assertThat(token.isTapped()).isTrue();
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, token, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("With no Forest to enchant, Old-Growth Troll remains in its owner's graveyard")
    void staysInGraveyardWithoutForest() {
        harness.addToBattlefield(player1, new OldGrowthTroll());

        destroyTroll();

        harness.assertInGraveyard(player1, "Old-Growth Troll");
        harness.assertNotOnBattlefield(player1, "Old-Growth Troll");
    }

    @Test
    @DisplayName("An opponent's Forest is not a legal attachment for the returned Aura")
    void cannotEnchantOpponentsForest() {
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player1, new OldGrowthTroll());

        destroyTroll();

        harness.assertInGraveyard(player1, "Old-Growth Troll");
        harness.assertNotOnBattlefield(player1, "Old-Growth Troll");
        harness.assertNotOnBattlefield(player2, "Old-Growth Troll");
    }

    @Test
    @DisplayName("The controller chooses which of multiple Forests the returned Aura enchants")
    void choosesBetweenControlledForests() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.addToBattlefield(player1, new OldGrowthTroll());

        destroyTroll();
        harness.handlePermanentChosen(player1, second.getId());

        assertThat(findPermanent(player1, "Old-Growth Troll").getAttachedTo()).isEqualTo(second.getId());
        harness.tapPermanent(player1, battlefieldIndex(first));
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        harness.activateAbility(player1, battlefieldIndex(second), 0, null, null);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(3);
    }

    @Test
    @DisplayName("Sacrificing the enchanted Forest does not return the noncreature Aura again")
    void auraDoesNotReturnWhenEnchantedForestIsSacrificed() {
        Permanent forest = returnTrollAttachedToForest();
        harness.addToBattlefield(player1, new Forest());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, battlefieldIndex(forest), 1, null, null);

        harness.assertInGraveyard(player1, "Forest");
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Old-Growth Troll");
        harness.assertNotOnBattlefield(player1, "Old-Growth Troll");
        assertThat(gd.stack).isEmpty();
    }

    private Permanent returnTrollAttachedToForest() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.addToBattlefield(player1, new OldGrowthTroll());
        destroyTroll();
        return forest;
    }

    private void destroyTroll() {
        harness.setHand(player1, List.of(new WrathOfGod()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.passBothPriorities();
    }

    private int battlefieldIndex(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }

    @Test
    @DisplayName("Doesn't return if it left the graveyard and came back before the trigger resolved")
    void doesNotReturnAfterLeavingTheGraveyardAndComingBack() {
        harness.addToBattlefield(player1, new Forest());
        OldGrowthTroll troll = new OldGrowthTroll();
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, troll);
        harness.setHand(player2, List.of(new Murder()));
        harness.addMana(player2, ManaColor.BLACK, 3);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castAndResolveInstant(player2, 0, permanent.getId());
        assertThat(gd.stack).hasSize(1);

        gd.markGraveyardExit(troll.getId());
        gd.markGraveyardEntry(troll);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Old-Growth Troll");
        harness.assertNotOnBattlefield(player1, "Old-Growth Troll");
    }

    @Test
    @DisplayName("With Grafdigger's Cage on the battlefield, Old-Growth Troll stays in the graveyard")
    void barredTrollStaysInGraveyard() {
        harness.addToBattlefield(player2, new GrafdiggersCage());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new OldGrowthTroll());

        destroyTroll();

        harness.assertNotOnBattlefield(player1, "Old-Growth Troll");
        harness.assertInGraveyard(player1, "Old-Growth Troll");
    }
}
