package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.Boomerang;
import com.github.laxika.magicalvibes.cards.c.ChainLightning;
import com.github.laxika.magicalvibes.cards.e.Electrolyze;
import com.github.laxika.magicalvibes.cards.g.GiantStrength;
import com.github.laxika.magicalvibes.cards.k.KoboldsOfKherKeep;
import com.github.laxika.magicalvibes.cards.m.ManaDrain;
import com.github.laxika.magicalvibes.cards.p.ProdigalSorcerer;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlabasterPotion.class, AvoidFate.class, Boomerang.class, ChainLightning.class,
        Electrolyze.class, GiantStrength.class, KoboldsOfKherKeep.class, ManaDrain.class, ProdigalSorcerer.class})
class AvoidFateTest extends BaseCardTest {

    @Test
    @DisplayName("Counters an instant that targets a permanent you control")
    void countersInstantTargetingYourPermanent() {
        UUID targetId = harness.addToBattlefieldAndReturn(player2, new KoboldsOfKherKeep()).getId();

        Boomerang boomerang = new Boomerang();
        harness.setHand(player1, List.of(boomerang));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.setHand(player2, List.of(new AvoidFate()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0, targetId);
        harness.castInstant(player2, 0, boomerang.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Boomerang");
        harness.assertOnBattlefield(player2, "Kobolds of Kher Keep");
        harness.assertInGraveyard(player2, "Avoid Fate");
    }

    @Test
    @DisplayName("Counters an Aura spell that targets a permanent you control")
    void countersAuraTargetingYourPermanent() {
        UUID targetId = harness.addToBattlefieldAndReturn(player2, new KoboldsOfKherKeep()).getId();

        GiantStrength giantStrength = new GiantStrength();
        harness.setHand(player1, List.of(giantStrength));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.setHand(player2, List.of(new AvoidFate()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castEnchantment(player1, 0, targetId);
        harness.castInstant(player2, 0, giantStrength.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Giant Strength");
        harness.assertOnBattlefield(player2, "Kobolds of Kher Keep");
        harness.assertInGraveyard(player2, "Avoid Fate");
    }

    @Test
    @DisplayName("Cannot target an instant that targets an opponent's permanent")
    void cannotTargetInstantTargetingOpponentsPermanent() {
        UUID targetId = harness.addToBattlefieldAndReturn(player1, new KoboldsOfKherKeep()).getId();

        Boomerang boomerang = new Boomerang();
        harness.setHand(player1, List.of(boomerang));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.setHand(player2, List.of(new AvoidFate()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0, targetId);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, boomerang.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a sorcery even when it targets a permanent you control")
    void cannotTargetSorcery() {
        UUID opponentTargetId = harness.addToBattlefieldAndReturn(player2, new KoboldsOfKherKeep()).getId();

        ChainLightning chainLightning = new ChainLightning();
        harness.setHand(player1, List.of(chainLightning));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.setHand(player2, List.of(new AvoidFate()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castSorcery(player1, 0, List.of(opponentTargetId));

        assertThatThrownBy(() -> harness.castInstant(player2, 0, chainLightning.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target an instant that targets a player")
    void cannotTargetInstantTargetingPlayer() {
        AlabasterPotion alabasterPotion = new AlabasterPotion();
        harness.setHand(player1, List.of(alabasterPotion));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.setHand(player2, List.of(new AvoidFate()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castModalInstantForX(player1, 0, 0, 0, player2.getId());

        assertThatThrownBy(() -> harness.castInstant(player2, 0, alabasterPotion.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target an instant that targets a spell instead of a permanent")
    void cannotTargetInstantTargetingSpell() {
        ChainLightning chainLightning = new ChainLightning();
        harness.setHand(player1, List.of(chainLightning, new AvoidFate()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        ManaDrain manaDrain = new ManaDrain();
        harness.setHand(player2, List.of(manaDrain));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, player2.getId());
        harness.castInstant(player2, 0, chainLightning.getId());

        assertThatThrownBy(() -> harness.castInstant(player1, 0, manaDrain.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can counter your own instant targeting your own permanent")
    void countersYourOwnInstant() {
        UUID targetId = harness.addToBattlefieldAndReturn(player1, new KoboldsOfKherKeep()).getId();
        Boomerang boomerang = new Boomerang();
        harness.setHand(player1, List.of(boomerang, new AvoidFate()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0, targetId);
        harness.castInstant(player1, 0, boomerang.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Boomerang");
        harness.assertInGraveyard(player1, "Avoid Fate");
        harness.assertOnBattlefield(player1, "Kobolds of Kher Keep");
    }

    @Test
    @DisplayName("Cannot target an Aura targeting an opponent's permanent")
    void cannotTargetAuraTargetingOpponentsPermanent() {
        UUID targetId = harness.addToBattlefieldAndReturn(player1, new KoboldsOfKherKeep()).getId();
        GiantStrength aura = new GiantStrength();
        harness.setHand(player1, List.of(aura));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.setHand(player2, List.of(new AvoidFate()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castEnchantment(player1, 0, targetId);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, aura.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player2, "Avoid Fate");
    }

    @Test
    @DisplayName("Counters an instant with several targets when only one of them is a permanent you control")
    void countersInstantWithOneOfSeveralTargetsYours() {
        UUID yourPermanentId = harness.addToBattlefieldAndReturn(player2, new KoboldsOfKherKeep()).getId();
        UUID opponentPermanentId = harness.addToBattlefieldAndReturn(player1, new KoboldsOfKherKeep()).getId();
        Electrolyze electrolyze = new Electrolyze();
        harness.setHand(player1, List.of(electrolyze));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setHand(player2, List.of(new AvoidFate()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0, Map.of(opponentPermanentId, 1, yourPermanentId, 1));
        harness.castInstant(player2, 0, electrolyze.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Electrolyze");
        harness.assertOnBattlefield(player1, "Kobolds of Kher Keep");
        harness.assertOnBattlefield(player2, "Kobolds of Kher Keep");
    }

    @Test
    @DisplayName("Cannot target an activated ability that targets a permanent you control")
    void cannotTargetActivatedAbility() {
        UUID targetId = harness.addToBattlefieldAndReturn(player2, new KoboldsOfKherKeep()).getId();
        addCreatureReady(player1, new ProdigalSorcerer());
        harness.setHand(player2, List.of(new AvoidFate()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, null, targetId);
        UUID abilityId = gd.stack.getFirst().getTargetableId();

        assertThatThrownBy(() -> harness.castInstant(player2, 0, abilityId))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player2, "Avoid Fate");
    }

    @Test
    @DisplayName("Does not counter a spell when its targeted permanent has left the battlefield")
    void targetBecomesIllegalWhenPermanentLeaves() {
        UUID targetId = harness.addToBattlefieldAndReturn(player2, new KoboldsOfKherKeep()).getId();
        Boomerang original = new Boomerang();
        harness.setHand(player1, List.of(original));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.setHand(player2, List.of(new AvoidFate(), new Boomerang()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, targetId);
        harness.castInstant(player2, 0, original.getId());
        harness.castInstant(player2, 0, targetId);
        harness.passBothPriorities();

        harness.assertInHand(player2, "Kobolds of Kher Keep");
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Avoid Fate");
        harness.assertNotInGraveyard(player1, "Boomerang");
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getId()).isEqualTo(original.getId());
    }
}
