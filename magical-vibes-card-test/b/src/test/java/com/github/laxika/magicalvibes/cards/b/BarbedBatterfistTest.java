package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.c.CrawlingChorus;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HexgoldSlash;
import com.github.laxika.magicalvibes.cards.m.MondrakGloryDominus;
import com.github.laxika.magicalvibes.cards.s.SerumSnare;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BarbedBatterfist.class, CrawlingChorus.class, GrizzlyBears.class, HexgoldSlash.class,
        MondrakGloryDominus.class, SerumSnare.class})
class BarbedBatterfistTest extends BaseCardTest {

    @Test
    @DisplayName("Entering Barbed Batterfist creates and equips a 2/2 Rebel token")
    void enteringCreatesAndEquipsRebel() {
        harness.setHand(player1, List.of(new BarbedBatterfist()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        Permanent batterfist = findPermanent(player1, "Barbed Batterfist");
        Permanent rebel = findPermanent(player1, "Rebel");

        assertThat(rebel.getCard().getPower()).isEqualTo(2);
        assertThat(rebel.getCard().getToughness()).isEqualTo(2);
        assertThat(rebel.getCard().getSubtypes()).contains(CardSubtype.REBEL);
        assertThat(batterfist.getAttachedTo()).isEqualTo(rebel.getId());
        assertThat(gqs.getEffectivePower(gd, rebel)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, rebel)).isEqualTo(1);
    }

    @Test
    @DisplayName("Equip moves Barbed Batterfist and its bonus to another creature")
    void equipMovesBatterfistAndBonus() {
        harness.setHand(player1, List.of(new BarbedBatterfist()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.RED, 1);

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        harness.activateAbility(player1, 0, null, bears.getId());
        harness.passBothPriorities();

        Permanent batterfist = findPermanent(player1, "Barbed Batterfist");
        Permanent rebel = findPermanent(player1, "Rebel");

        assertThat(batterfist.getAttachedTo()).isEqualTo(bears.getId());
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, rebel)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, rebel)).isEqualTo(2);
    }

    @Test
    @DisplayName("For Mirrodin creates its Rebel even if the Equipment leaves before resolution")
    void createsRebelAfterEquipmentLeaves() {
        harness.setHand(player1, List.of(new BarbedBatterfist()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        Permanent batterfist = findPermanent(player1, "Barbed Batterfist");
        harness.setHand(player2, List.of(new SerumSnare()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player2, 0, batterfist.getId());
        harness.assertNotOnBattlefield(player1, "Barbed Batterfist");
        harness.assertInHand(player1, "Barbed Batterfist");
        resolveAllTriggers();

        Permanent rebel = findPermanent(player1, "Rebel");
        assertThat(gqs.getEffectivePower(gd, rebel)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, rebel)).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("The Equipment remains unattached when its Rebel dies")
    void equipmentRemainsAfterRebelDies() {
        harness.setHand(player1, List.of(new BarbedBatterfist()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        Permanent batterfist = findPermanent(player1, "Barbed Batterfist");
        Permanent rebel = findPermanent(player1, "Rebel");
        harness.setHand(player2, List.of(new HexgoldSlash()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, rebel.getId());

        harness.assertNotOnBattlefield(player1, "Rebel");
        harness.assertOnBattlefield(player1, "Barbed Batterfist");
        assertThat(batterfist.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("When two Rebels are created, the Equipment is attached only to the one its controller chooses")
    void doubledRebelsOnlyChosenOneIsEquipped() {
        harness.addToBattlefield(player1, new MondrakGloryDominus());
        harness.castFromHand(player1, new BarbedBatterfist(), "{1}{R}");
        resolveAllTriggers();

        List<Permanent> rebels = findPermanents(player1, "Rebel");
        assertThat(rebels).hasSize(2);
        Permanent other = rebels.get(0);
        Permanent chosen = rebels.get(1);
        harness.handlePermanentChosen(player1, chosen.getId());
        resolveAllTriggers();

        assertThat(findPermanent(player1, "Barbed Batterfist").getAttachedTo()).isEqualTo(chosen.getId());
        assertThat(gqs.getEffectivePower(gd, chosen)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, chosen)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(2);
    }

    @Test
    @DisplayName("Equipping a creature with 1 toughness kills it and leaves the Equipment unattached")
    void equippingOneToughnessCreatureKillsIt() {
        Permanent batterfist = harness.addToBattlefieldAndReturn(player1, new BarbedBatterfist());
        Permanent chorus = addCreatureReady(player1, new CrawlingChorus());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, chorus.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Crawling Chorus");
        harness.assertInGraveyard(player1, "Crawling Chorus");
        harness.assertOnBattlefield(player1, "Barbed Batterfist");
        assertThat(batterfist.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("Equip cannot target a creature an opponent controls")
    void equipCannotTargetOpponentsCreature() {
        Permanent batterfist = harness.addToBattlefieldAndReturn(player1, new BarbedBatterfist());
        Permanent chorus = addCreatureReady(player2, new CrawlingChorus());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, chorus.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(batterfist.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("Equip cannot be activated during combat")
    void equipCannotBeActivatedDuringCombat() {
        Permanent batterfist = harness.addToBattlefieldAndReturn(player1, new BarbedBatterfist());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sorcery speed");
        assertThat(batterfist.getAttachedTo()).isNull();
    }
}
