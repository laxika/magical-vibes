package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.c.CarnageTyrant;
import com.github.laxika.magicalvibes.cards.d.DarksteelCitadel;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KnightOfGrace;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeout;

@CardUsed({Shadowspear.class, GrizzlyBears.class, CarnageTyrant.class, DarksteelCitadel.class,
        KnightOfGrace.class, SphinxOfTheGuildpact.class})
class ShadowspearTest extends BaseCardTest {

    @Test
    @DisplayName("Equipped creature gets +1/+1, trample, and lifelink")
    void equippedCreatureGetsBonuses() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent spear = addShadowspearReady(player1);
        spear.setAttachedTo(creature.getId());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, creature, Keyword.LIFELINK)).isTrue();
    }

    @Test
    @DisplayName("Equip attaches Shadowspear to a creature you control")
    void equipAttachesToControlledCreature() {
        Permanent spear = addShadowspearReady(player1);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 1, null, creature.getId());
        harness.passBothPriorities();

        assertThat(spear.getAttachedTo()).isEqualTo(creature.getId());
    }

    @Test
    @DisplayName("The activated ability removes hexproof and indestructible from opposing permanents")
    void removesKeywordsFromOpposingPermanents() {
        addShadowspearReady(player1);
        Permanent opponentHexproofPermanent = harness.addToBattlefieldAndReturn(player2, new CarnageTyrant());
        Permanent opponentIndestructiblePermanent = harness.addToBattlefieldAndReturn(player2, new DarksteelCitadel());
        Permanent ownIndestructiblePermanent = harness.addToBattlefieldAndReturn(player1, new DarksteelCitadel());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThat(gqs.hasKeyword(gd, opponentHexproofPermanent, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, opponentIndestructiblePermanent, Keyword.INDESTRUCTIBLE)).isTrue();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, opponentHexproofPermanent, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentIndestructiblePermanent, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, ownIndestructiblePermanent, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("The keyword removal expires at end of turn")
    void keywordRemovalExpiresAtEndOfTurn() {
        addShadowspearReady(player1);
        Permanent opponentHexproofPermanent = harness.addToBattlefieldAndReturn(player2, new CarnageTyrant());
        Permanent opponentIndestructiblePermanent = harness.addToBattlefieldAndReturn(player2, new DarksteelCitadel());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.hasKeyword(gd, opponentHexproofPermanent, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentIndestructiblePermanent, Keyword.INDESTRUCTIBLE)).isFalse();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, opponentHexproofPermanent, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, opponentIndestructiblePermanent, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Activating the keyword removal over and over against a big board stays quick to judge")
    void repeatedKeywordRemovalOnBigBoardStaysQuick() {
        addShadowspearReady(player1);
        List<Permanent> citadels = Stream.generate(() -> harness.addToBattlefieldAndReturn(player2, new DarksteelCitadel()))
                .limit(25).toList();
        for (int activation = 0; activation < 8; activation++) {
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.activateAbility(player1, 0, 0, null, null);
            harness.passBothPriorities();
        }

        // Each tap makes the next question judge the whole board again.
        assertTimeout(Duration.ofSeconds(10), () -> {
            for (Permanent tapped : citadels) {
                tapped.tap();
                assertThat(citadels).noneMatch(citadel -> gqs.hasKeyword(gd, citadel, Keyword.INDESTRUCTIBLE));
            }
        });
    }

    @Test
    @DisplayName("Permanents entering after resolution keep their keywords")
    void laterPermanentsKeepKeywords() {
        addShadowspearReady(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        Permanent hexproof = harness.addToBattlefieldAndReturn(player2, new CarnageTyrant());
        Permanent indestructible = harness.addToBattlefieldAndReturn(player2, new DarksteelCitadel());

        assertThat(gqs.hasKeyword(gd, hexproof, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, indestructible, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("The affected permanents are determined when the ability resolves")
    void permanentsEnteringBeforeResolutionLoseKeywords() {
        addShadowspearReady(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        Permanent hexproof = harness.addToBattlefieldAndReturn(player2, new CarnageTyrant());
        Permanent indestructible = harness.addToBattlefieldAndReturn(player2, new DarksteelCitadel());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, hexproof, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, indestructible, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, hexproof, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("The ability resolves even if Shadowspear leaves the battlefield")
    void resolvesWithoutShadowspear() {
        Permanent spear = addShadowspearReady(player1);
        Permanent hexproof = harness.addToBattlefieldAndReturn(player2, new CarnageTyrant());
        Permanent indestructible = harness.addToBattlefieldAndReturn(player2, new DarksteelCitadel());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.departures().destroy(gd, spear);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, hexproof, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, indestructible, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Moving Shadowspear removes bonuses from the old creature")
    void movingEquipmentTransfersBonuses() {
        Permanent spear = addShadowspearReady(player1);
        Permanent oldCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent newCreature = addCreatureReady(player1, new GrizzlyBears());
        spear.setAttachedTo(oldCreature.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 1, null, newCreature.getId());
        harness.passBothPriorities();

        assertThat(spear.getAttachedTo()).isEqualTo(newCreature.getId());
        assertThat(gqs.getEffectivePower(gd, oldCreature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, oldCreature)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, oldCreature, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, oldCreature, Keyword.LIFELINK)).isFalse();
        assertThat(gqs.getEffectivePower(gd, newCreature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, newCreature)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, newCreature, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, newCreature, Keyword.LIFELINK)).isTrue();
    }

    private Permanent addShadowspearReady(Player player) {
        return addCreatureReady(player, new Shadowspear());
    }

    @Test
    @DisplayName("Losing hexproof removes hexproof from black and hexproof from monocolored")
    void removesHexproofFromQualities() {
        addShadowspearReady(player1);
        Permanent knight = harness.addToBattlefieldAndReturn(player2, new KnightOfGrace());
        Permanent sphinx = harness.addToBattlefieldAndReturn(player2, new SphinxOfTheGuildpact());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        assertThat(harness.opponentsInstantCanTarget(knight, CardColor.BLACK)).isFalse();
        assertThat(harness.opponentsInstantCanTarget(sphinx, CardColor.RED)).isFalse();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(harness.opponentsInstantCanTarget(knight, CardColor.BLACK)).isTrue();
        assertThat(harness.opponentsInstantCanTarget(sphinx, CardColor.RED)).isTrue();
    }
}
