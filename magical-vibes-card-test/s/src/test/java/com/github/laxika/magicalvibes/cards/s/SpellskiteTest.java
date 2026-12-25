package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.s.SeedsOfStrength;
import com.github.laxika.magicalvibes.cards.b.BattleMammoth;
import com.github.laxika.magicalvibes.cards.a.ArvadTheCursed;
import com.github.laxika.magicalvibes.cards.b.Boomerang;
import com.github.laxika.magicalvibes.cards.c.ConeOfFlame;
import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GoblinBarrage;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LavaAxe;
import com.github.laxika.magicalvibes.cards.p.PlagueSpores;
import com.github.laxika.magicalvibes.cards.r.RodOfRuin;
import com.github.laxika.magicalvibes.cards.y.YawgmothsVileOffering;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Spellskite.class, Boomerang.class, CounselOfTheSoratami.class, GrizzlyBears.class,
        LavaAxe.class, ConeOfFlame.class, RodOfRuin.class, PlagueSpores.class, Forest.class,
        GoblinBarrage.class, YawgmothsVileOffering.class, Spellbook.class, ArvadTheCursed.class})
class SpellskiteTest extends BaseCardTest {

    @Test
    @DisplayName("Spellskite redirects a targeted spell to itself")
    void redirectsTargetedSpellToSelf() {
        Spellskite spellskite = new Spellskite();
        harness.addToBattlefield(player1, spellskite);
        UUID bearsPermId = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId();

        // Make player2 the active player so they can cast spells
        harness.forceActivePlayer(player2);
        Boomerang boomerang = new Boomerang();
        harness.setHand(player2, List.of(boomerang));
        harness.addMana(player2, ManaColor.BLUE, 2);

        // Player2 casts Boomerang targeting Grizzly Bears
        harness.castInstant(player2, 0, bearsPermId);
        harness.passPriority(player2);

        // Player1 activates Spellskite's ability targeting Boomerang, paying blue mana
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, null, boomerang.getId());
        harness.handleXValueChosen(player1, 0);
        resolveAllTriggers();

        // Spellskite should be bounced, bears should remain
        harness.assertNotOnBattlefield(player1, "Spellskite");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Spellskite can pay with 2 life instead of blue mana")
    void canPayWithLife() {
        Spellskite spellskite = new Spellskite();
        harness.addToBattlefield(player1, spellskite);
        UUID bearsPermId = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId();

        harness.forceActivePlayer(player2);
        Boomerang boomerang = new Boomerang();
        harness.setHand(player2, List.of(boomerang));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.setLife(player1, 20);
        harness.castInstant(player2, 0, bearsPermId);
        harness.passPriority(player2);

        // Activate paying with life (no mana added)
        harness.activateAbility(player1, 0, null, boomerang.getId());
        resolveAllTriggers();

        // Paid 2 life
        harness.assertLife(player1, 18);
        // Spellskite bounced, bears remain
        harness.assertNotOnBattlefield(player1, "Spellskite");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Spellskite does nothing if it is not a legal target for the spell")
    void doesNothingIfNotLegalTarget() {
        Spellskite spellskite = new Spellskite();
        harness.addToBattlefield(player1, spellskite);

        // Lava Axe targets a player or planeswalker; Spellskite is neither.
        harness.forceActivePlayer(player2);
        LavaAxe lavaAxe = new LavaAxe();
        harness.setHand(player2, List.of(lavaAxe));
        harness.addMana(player2, ManaColor.RED, 5);
        harness.setLife(player1, 20);

        harness.castSorcery(player2, 0, player1.getId());
        harness.passPriority(player2);

        // Activate Spellskite targeting Lava Axe
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, null, lavaAxe.getId());
        harness.handleXValueChosen(player1, 0);
        resolveAllTriggers();

        harness.assertLife(player1, 15);
    }

    @Test
    @DisplayName("Spellskite does nothing when targeting a spell with no targets")
    void doesNothingAgainstSpellWithNoTargets() {
        // Per ruling: "You can activate Spellskite's ability even if that spell or ability
        // has no targets. In this case, no targets are changed."
        Spellskite spellskite = new Spellskite();
        harness.addToBattlefield(player1, spellskite);

        // Cast a non-targeted spell (Counsel of the Soratami draws 2 cards, no target)
        harness.forceActivePlayer(player2);
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player2, List.of(counsel));
        harness.addMana(player2, ManaColor.BLUE, 3);
        harness.castSorcery(player2, 0, 0);
        harness.passPriority(player2);

        // Activation is legal — targets the spell on the stack
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, null, counsel.getId());
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();

        // Spellskite's ability resolves but does nothing (spell has no targets)
        assertThat(gameLogContains("has no targets")).isTrue();

        // Counsel of the Soratami still resolves normally
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Spellskite does nothing if target spell already targets Spellskite")
    void doesNothingIfAlreadyTargetingSpellskite() {
        Spellskite spellskite = new Spellskite();
        harness.addToBattlefield(player1, spellskite);
        UUID spellskitePermId = harness.getPermanentId(player1, "Spellskite");

        // Opponent casts Boomerang targeting Spellskite already
        harness.forceActivePlayer(player2);
        Boomerang boomerang = new Boomerang();
        harness.setHand(player2, List.of(boomerang));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player2, 0, spellskitePermId);
        harness.passPriority(player2);

        // Activate Spellskite targeting Boomerang
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, null, boomerang.getId());
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();

        // Resolve Boomerang — still targets Spellskite
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Spellskite");
        assertThat(gameLogContains("already targets")).isTrue();
    }

    @Test
    @DisplayName("Spellskite offers a choice of which target of a multi-target spell to change")
    void choosesOneTargetOfMultiTargetSpell() {
        harness.addToBattlefield(player1, new Spellskite());
        UUID bearsId = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId();
        harness.forceActivePlayer(player2);
        ConeOfFlame cone = new ConeOfFlame();
        harness.setHand(player2, List.of(cone));
        harness.addMana(player2, ManaColor.RED, 5);
        harness.castSorcery(player2, 0, List.of(player2.getId(), bearsId, player1.getId()));
        harness.passPriority(player2);

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, null, cone.getId());
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();

        // All three targets can legally be changed; the ability's controller must choose one.
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Spellskite redirects an activated ability using its stack identity")
    void redirectsActivatedAbility() {
        Permanent spellskite = harness.addToBattlefieldAndReturn(player1, new Spellskite());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new RodOfRuin());
        harness.forceActivePlayer(player2);
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        harness.activateAbility(player2, 0, null, bears.getId());
        UUID abilityId = gd.stack.getLast().getTargetableId();
        harness.passPriority(player2);

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, null, abilityId);
        harness.handleXValueChosen(player1, 0);
        resolveAllTriggers();

        assertThat(spellskite.getMarkedDamage()).isEqualTo(1);
        assertThat(bears.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("No target changes if Spellskite leaves before its ability resolves")
    void doesNotRedirectAfterLeavingBattlefield() {
        Permanent spellskite = harness.addToBattlefieldAndReturn(player1, new Spellskite());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.forceActivePlayer(player2);
        Boomerang original = new Boomerang();
        harness.setHand(player2, List.of(original, new Boomerang()));
        harness.addMana(player2, ManaColor.BLUE, 4);
        harness.castInstant(player2, 0, bears.getId());
        harness.passPriority(player2);

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, null, original.getId());
        harness.handleXValueChosen(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, spellskite.getId());
        resolveAllTriggers();

        harness.assertInHand(player1, "Spellskite");
        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Only the target Spellskite is legal for changes when a spell's targets differ in kind (CR 115.7b)")
    void changesOnlyTheTargetSpellskiteIsLegalFor() {
        Permanent spellskite = harness.addToBattlefieldAndReturn(player1, new Spellskite());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        PlagueSpores spores = new PlagueSpores();
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(spores));
        harness.addMana(player2, ManaColor.BLACK, 3);
        harness.addMana(player2, ManaColor.RED, 3);
        harness.castSorcery(player2, 0, List.of(bears.getId(), forest.getId()));
        redirectTopSpell();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(spellOnStack(spores).getTargetIds()).containsExactly(spellskite.getId(), forest.getId());
    }

    @Test
    @DisplayName("A division that already targets Spellskite can't have another target changed to it (CR 115.3)")
    void doesNotTargetSpellskiteTwiceInOneDivision() {
        Permanent spellskite = harness.addToBattlefieldAndReturn(player1, new Spellskite());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        ConeOfFlame cone = new ConeOfFlame();
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(cone));
        harness.addMana(player2, ManaColor.RED, 5);
        harness.castSorcery(player2, 0, List.of(spellskite.getId(), bears.getId(), player1.getId()));
        redirectTopSpell();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(spellOnStack(cone).targetSlots().stream().map(spellOnStack(cone)::targetAt))
                .containsExactly(spellskite.getId(), bears.getId(), player1.getId());
    }

    @Test
    @DisplayName("Changes the creature target of a spell whose kicker added another target")
    void changesTheCreatureTargetOfAKickedSpell() {
        Permanent spellskite = harness.addToBattlefieldAndReturn(player1, new Spellskite());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        UUID artifactId = harness.addToBattlefieldAndReturn(player2, new Spellbook()).getId();
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new GoblinBarrage()));
        harness.addMana(player2, ManaColor.RED, 4);
        harness.castKickedSorceryWithSacrifice(player2, 0, bears.getId(), player1.getId(), artifactId);
        redirectTopSpell();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Spellskite");
        harness.assertLife(player1, 16);
        assertThat(spellskite.getMarkedDamage()).isEqualTo(4);
    }

    @Test
    @DisplayName("Changes the permanent target of a spell that also targets a card in a graveyard")
    void changesThePermanentTargetBesideAGraveyardCard() {
        Permanent spellskite = harness.addToBattlefieldAndReturn(player1, new Spellskite());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card dead = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(dead));
        harness.addToBattlefield(player2, new ArvadTheCursed());
        YawgmothsVileOffering offering = new YawgmothsVileOffering();
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(offering));
        harness.addMana(player2, ManaColor.BLACK, 5);
        harness.castSorcery(player2, 0, List.of(dead.getId(), bears.getId()));
        redirectTopSpell();

        StackEntry spell = spellOnStack(offering);
        assertThat(spell.targetSlots().stream().map(spell::targetAt))
                .containsExactly(dead.getId(), spellskite.getId());
    }

    private void redirectTopSpell() {
        UUID spellId = gd.stack.getLast().getTargetableId();
        harness.passPriority(player2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, null, spellId);
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();
    }

    private StackEntry spellOnStack(Card card) {
        return gd.stack.stream().filter(entry -> entry.isIdentifiedBy(card.getId())).findFirst().orElseThrow();
    }

    @Test
    @CardUsed(BattleMammoth.class)
    @DisplayName("Spellskite becomes the target of the spell whose target it changes to itself")
    void becomesTheTargetOfTheRedirectedSpell() {
        Permanent spellskite = harness.addToBattlefieldAndReturn(player1, new Spellskite());
        harness.addToBattlefield(player1, new BattleMammoth());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Boomerang boomerang = new Boomerang();
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(boomerang));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castInstant(player2, 0, bears.getId());
        assertThat(battleMammothTriggers()).isZero();
        redirectTopSpell();

        assertThat(spellOnStack(boomerang).getTargetId()).isEqualTo(spellskite.getId());
        assertThat(battleMammothTriggers()).isEqualTo(1);
    }

    @Test
    @CardUsed({BattleMammoth.class, SeedsOfStrength.class})
    @DisplayName("Spellskite doesn't become the target again when it already was one of the spell's targets")
    void doesNotBecomeTheTargetAgain() {
        Permanent spellskite = harness.addToBattlefieldAndReturn(player1, new Spellskite());
        harness.addToBattlefield(player1, new BattleMammoth());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        SeedsOfStrength seeds = new SeedsOfStrength();
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(seeds));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.castInstant(player2, 0, List.of(spellskite.getId(), spellskite.getId(), bears.getId()));
        assertThat(battleMammothTriggers()).isEqualTo(1);
        harness.passPriority(player2);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, null, seeds.getId());
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(spellOnStack(seeds).targetSlots().stream().map(spellOnStack(seeds)::targetAt))
                .containsOnly(spellskite.getId());
        assertThat(battleMammothTriggers()).isEqualTo(1);
    }

    private long battleMammothTriggers() {
        return gd.stack.stream().filter(entry -> entry.getCard() instanceof BattleMammoth).count();
    }
}
