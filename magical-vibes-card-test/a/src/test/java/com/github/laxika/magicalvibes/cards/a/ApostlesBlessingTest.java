package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.d.DarksteelAxe;
import com.github.laxika.magicalvibes.cards.g.GoldMyr;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GutShot;
import com.github.laxika.magicalvibes.cards.i.IronMyr;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.p.PristineTalisman;
import com.github.laxika.magicalvibes.cards.s.SpectraWard;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ApostlesBlessing.class, DarksteelAxe.class, GoldMyr.class, GrizzlyBears.class, GutShot.class,
        IronMyr.class, Pacifism.class, PristineTalisman.class, SpectraWard.class})
class ApostlesBlessingTest extends BaseCardTest {

    

    @Test
    @DisplayName("Resolving triggers color/artifact choice, choosing a color grants protection from that color")
    void choosingColorGrantsProtection() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new ApostlesBlessing()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        UUID targetId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castAndResolveInstant(player1, 0, targetId);

        // Spell resolves, now awaiting color choice
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class) != null).isTrue();

        harness.handleListChoice(player1, "RED");

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(PermanentGrants.protectionColorsOf(gd, bears)).contains(CardColor.RED);
    }

    @Test
    @DisplayName("Choosing ARTIFACT grants protection from artifacts")
    void choosingArtifactGrantsProtection() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new ApostlesBlessing()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        UUID targetId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castAndResolveInstant(player1, 0, targetId);
        harness.handleListChoice(player1, "ARTIFACT");

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(PermanentGrants.protectionCardTypesOf(gd, bears)).contains(CardType.ARTIFACT);
    }

    @Test
    @DisplayName("Can target own artifact creature")
    void canTargetOwnArtifactCreature() {
        harness.addToBattlefield(player1, new GoldMyr());
        harness.setHand(player1, List.of(new ApostlesBlessing()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        UUID targetId = harness.getPermanentId(player1, "Gold Myr");
        harness.castAndResolveInstant(player1, 0, targetId);
        harness.handleListChoice(player1, "BLACK");

        Permanent myr = findPermanent(player1, "Gold Myr");
        assertThat(PermanentGrants.protectionColorsOf(gd, myr)).contains(CardColor.BLACK);
    }

    @Test
    @DisplayName("Cannot target opponent's creature")
    void cannotTargetOpponentCreature() {
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        opponentCreature.setSummoningSick(false);
        // Add valid target (creature you control) so spell is playable
        harness.addToBattlefield(player1, new IronMyr());
        harness.setHand(player1, List.of(new ApostlesBlessing()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, opponentCreature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an artifact or creature you control");
    }

    @Test
    @DisplayName("Cannot target an enchantment")
    void cannotTargetEnchantment() {
        Permanent enchantment = harness.addToBattlefieldAndReturn(player1, new Pacifism());
        // Add valid target (creature you control) so spell is playable
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new ApostlesBlessing()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, enchantment.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an artifact or creature you control");
    }

    @Test
    @DisplayName("Protection from color prevents combat damage from that color")
    void protectionFromColorPreventsCombatDamage() {
        // Red creature attacks, our creature has protection from red
        Permanent attacker = new Permanent(new GrizzlyBears()); // Green 2/2
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        gd.playerBattlefields.get(player1.getId()).add(attacker);

        Permanent blocker = new Permanent(new IronMyr()); // 1/1 artifact creature
        blocker.setSummoningSick(false);
        blocker.setBlocking(true);
        blockAttackerAt(blocker, 0);
        PermanentGrants.protectionFromColorUntilEndOfTurn(gd, blocker, CardColor.GREEN);
        gd.playerBattlefields.get(player2.getId()).add(blocker);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();

        harness.passBothPriorities();

        // Iron Myr survives (protection prevents green damage), Grizzly Bears dies from 1 damage... wait,
        // Grizzly Bears is 2/2 so Iron Myr's 1 damage wouldn't kill it. Both survive.
        // Iron Myr's 1 damage goes through to Grizzly Bears (no protection), Grizzly Bears has 2 toughness, survives.
        // Grizzly Bears' 2 damage to Iron Myr is prevented by protection from green.
        harness.assertOnBattlefield(player2, "Iron Myr");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Protection from color prevents blocking by creatures of that color")
    void protectionFromColorPreventsBlocking() {
        Permanent attacker = new Permanent(new GrizzlyBears());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        PermanentGrants.protectionFromColorUntilEndOfTurn(gd, attacker, CardColor.GREEN);
        gd.playerBattlefields.get(player1.getId()).add(attacker);

        Permanent blocker = new Permanent(new GrizzlyBears()); // Green creature
        blocker.setSummoningSick(false);
        gd.playerBattlefields.get(player2.getId()).add(blocker);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection");
    }

    @Test
    @DisplayName("Protection from color is cleared at end of turn")
    void protectionClearedAtEndOfTurn() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new ApostlesBlessing()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        UUID targetId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castAndResolveInstant(player1, 0, targetId);
        harness.handleListChoice(player1, "RED");

        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(PermanentGrants.protectionColorsOf(gd, bears)).contains(CardColor.RED);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        assertThat(PermanentGrants.protectionColorsOf(gd, bears)).isEmpty();
    }

    @Test
    @DisplayName("Can be cast by paying Phyrexian mana with life instead of white")
    void canPayPhyrexianWithLife() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new ApostlesBlessing()));
        // Only 1 colorless mana, no white — Phyrexian {W/P} must be paid with 2 life
        harness.addMana(player1, ManaColor.RED, 1);

        UUID targetId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castAndResolveInstant(player1, 0, targetId);
        harness.handleListChoice(player1, "WHITE");

        // Player paid 2 life for the Phyrexian mana
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Fizzles if target is removed before resolution")
    void fizzlesIfTargetRemoved() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new ApostlesBlessing()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        UUID targetId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castInstant(player1, 0, targetId);

        // Remove the target before resolution
        gd.playerBattlefields.get(player1.getId()).clear();

        harness.passBothPriorities();

        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("fizzles"));
        // No color choice should be requested since spell fizzled
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class) != null).isFalse();
    }

    @Test
    @DisplayName("A noncreature artifact can gain protection from artifacts until end of turn")
    void canProtectNoncreatureArtifactUntilEndOfTurn() {
        Permanent talisman = harness.addToBattlefieldAndReturn(player1, new PristineTalisman());
        harness.setHand(player1, List.of(new ApostlesBlessing()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, talisman.getId());
        harness.handleListChoice(player1, "ARTIFACT");

        assertThat(PermanentGrants.protectionCardTypesOf(gd, talisman)).contains(CardType.ARTIFACT);
        harness.passUntil(TurnStep.UPKEEP);
        assertThat(PermanentGrants.protectionCardTypesOf(gd, talisman)).isEmpty();
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Doesn't resolve if an opponent gains control of the target first")
    void fizzlesIfControlOfTargetChangesBeforeResolution() {
        Permanent talisman = harness.addToBattlefieldAndReturn(player1, new PristineTalisman());
        harness.setHand(player1, List.of(new ApostlesBlessing()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castInstant(player1, 0, talisman.getId());

        gd.playerBattlefields.get(player1.getId()).remove(talisman);
        gd.playerBattlefields.get(player2.getId()).add(talisman);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(PermanentGrants.protectionColorsOf(gd, talisman)).isEmpty();
        assertThat(PermanentGrants.protectionCardTypesOf(gd, talisman)).isEmpty();
        harness.assertInGraveyard(player1, "Apostle's Blessing");
    }

    @Test
    @DisplayName("Protection from white puts an attached white Aura into its owner's graveyard")
    void protectionFromWhiteRemovesAttachedWhiteAura() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new Pacifism());
        aura.setAttachedTo(bears.getId());
        harness.setHand(player1, List.of(new ApostlesBlessing()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, bears.getId());
        harness.handleListChoice(player1, "WHITE");

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Pacifism");
        harness.assertInGraveyard(player2, "Pacifism");
    }

    @Test
    @DisplayName("Protection from artifacts unattaches an Equipment, which stays on the battlefield")
    void protectionFromArtifactsUnattachesEquipment() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent axe = harness.addToBattlefieldAndReturn(player1, new DarksteelAxe());
        axe.setAttachedTo(bears.getId());
        harness.setHand(player1, List.of(new ApostlesBlessing()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, bears.getId());
        harness.handleListChoice(player1, "ARTIFACT");

        harness.assertOnBattlefield(player1, "Darksteel Axe");
        assertThat(axe.getAttachedTo()).isNull();
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Protection from a color leaves a colorless Equipment attached")
    void protectionFromColorKeepsColorlessEquipment() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent axe = harness.addToBattlefieldAndReturn(player1, new DarksteelAxe());
        axe.setAttachedTo(bears.getId());
        harness.setHand(player1, List.of(new ApostlesBlessing()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, bears.getId());
        harness.handleListChoice(player1, "WHITE");

        assertThat(axe.getAttachedTo()).isEqualTo(bears.getId());
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(4);
    }

    @Test
    @DisplayName("Protection from red given in response makes a red spell's target illegal")
    void protectionInResponseStopsRedSpell() {
        harness.addToBattlefield(player1, new IronMyr());
        UUID myrId = harness.getPermanentId(player1, "Iron Myr");
        harness.setHand(player1, List.of(new ApostlesBlessing()));
        harness.setHand(player2, List.of(new GutShot()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, myrId);
        harness.castAndResolveInstant(player1, 0, myrId);
        harness.handleListChoice(player1, "RED");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Iron Myr");
        harness.assertInGraveyard(player2, "Gut Shot");
    }

    @Test
    @DisplayName("Phyrexian mana can't be paid with life at 1 life")
    void cannotPayPhyrexianManaWithOneLife() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setLife(player1, 1);
        harness.setHand(player1, List.of(new ApostlesBlessing()));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Apostle's Blessing");
        harness.assertLife(player1, 1);
    }

    @Test
    @DisplayName("The chosen protection removes an Aura that becomes that color while Spectra Ward is attached")
    void chosenProtectionRemovesAuraDespiteSpectraWard() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent pacifism = harness.addToBattlefieldAndReturn(player2, new Pacifism());
        pacifism.setAttachedTo(bears.getId());
        harness.setHand(player1, List.of(new ApostlesBlessing()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, bears.getId());
        harness.handleListChoice(player1, "BLUE");

        Permanent ward = harness.addToBattlefieldAndReturn(player1, new SpectraWard());
        ward.setAttachedTo(bears.getId());
        PermanentGrants.color(gd, pacifism, CardColor.BLUE);
        harness.runStateBasedActions();

        // Only Spectra Ward's own protection spares Auras; the protection from blue applies as normal (CR 702.16n).
        harness.assertInGraveyard(player2, "Pacifism");
        harness.assertOnBattlefield(player1, "Spectra Ward");
    }

    @Test
    @DisplayName("Protection from artifacts prevents an artifact creature from blocking")
    void protectionFromArtifactsPreventsArtifactCreatureBlocking() {
        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new GoldMyr());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        harness.addToBattlefield(player2, new IronMyr());
        harness.setHand(player1, List.of(new ApostlesBlessing()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, attacker.getId());
        harness.handleListChoice(player1, "ARTIFACT");

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection");
    }

    @Test
    @DisplayName("Is castable without white mana only with 2 life to pay")
    void castableWithoutWhiteManaOnlyWithTwoLife() {
        readyToCast(ManaColor.GREEN, 2);

        harness.setLife(player1, 1);
        assertThat(playable()).isEmpty();

        harness.setLife(player1, 2);
        assertThat(playable()).containsExactly(0);
    }

    @Test
    @DisplayName("Is castable at 1 life with white mana")
    void castableAtOneLifeWithWhiteMana() {
        readyToCast(ManaColor.WHITE, 2);
        harness.setLife(player1, 1);

        assertThat(playable()).containsExactly(0);
    }

    @Test
    @DisplayName("Its caster can't pay 2 life for it with mana short of its other costs")
    void lifeDoesNotPayGenericMana() {
        readyToCast(ManaColor.GREEN, 0);

        assertThat(playable()).isEmpty();
    }

    private void readyToCast(ManaColor color, int mana) {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new ApostlesBlessing()));
        if (mana > 0) {
            harness.addMana(player1, color, mana);
        }
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private List<Integer> playable() {
        return harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player1.getId());
    }
}
