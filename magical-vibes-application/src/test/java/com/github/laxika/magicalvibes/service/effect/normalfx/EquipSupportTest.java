package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.g.Ghostfire;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.s.SpellweaverVolute;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SpellweaverVolute.class, Pacifism.class, Ghostfire.class, GrizzlyBears.class})
class EquipSupportTest extends BaseCardTest {

    private EquipSupport equipSupport;

    @BeforeEach
    void setUpSupport() {
        equipSupport = GameTestEngineContext.get().getBean(EquipSupport.class);
    }

    @Nested
    @DisplayName("canAttachToGraveyardCard()")
    class CanAttachToGraveyardCard {

        @Test
        @DisplayName("An Aura that enchants an instant card in a graveyard can be attached to one")
        void auraEnchantingGraveyardInstantCanAttach() {
            Card instant = new Ghostfire();
            harness.setGraveyard(player2, List.of(instant));
            Permanent volute = harness.addToBattlefieldAndReturn(player1, new SpellweaverVolute());

            assertThat(equipSupport.canAttachToGraveyardCard(gd, volute, instant)).isTrue();
        }

        @Test
        @DisplayName("A graveyard card its enchant ability doesn't allow is refused")
        void cardOutsideTheEnchantRestrictionIsRefused() {
            Card creature = new GrizzlyBears();
            harness.setGraveyard(player2, List.of(creature));
            Permanent volute = harness.addToBattlefieldAndReturn(player1, new SpellweaverVolute());

            assertThat(equipSupport.canAttachToGraveyardCard(gd, volute, creature)).isFalse();
        }

        @Test
        @DisplayName("A matching card that isn't in a graveyard is refused")
        void cardOutsideAGraveyardIsRefused() {
            Card instant = new Ghostfire();
            harness.setHand(player2, List.of(instant));
            Permanent volute = harness.addToBattlefieldAndReturn(player1, new SpellweaverVolute());

            assertThat(equipSupport.canAttachToGraveyardCard(gd, volute, instant)).isFalse();
        }

        @Test
        @DisplayName("An Aura that enchants a creature can't be attached to a graveyard card")
        void permanentEnchantingAuraIsRefused() {
            Card instant = new Ghostfire();
            harness.setGraveyard(player2, List.of(instant));
            Permanent pacifism = harness.addToBattlefieldAndReturn(player1, new Pacifism());

            assertThat(equipSupport.canAttachToGraveyardCard(gd, pacifism, instant)).isFalse();
        }
    }

    @Nested
    @DisplayName("Attaching several at once")
    class AttachTogether {

        @Test
        @DisplayName("Timestamps go in APNAP order of the attachments' controllers and what is already attached stays")
        void timestampsInApnapOrder() {
            harness.forceActivePlayer(player1);
            Permanent host = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent opposing = harness.addToBattlefieldAndReturn(player2, new Pacifism());
            Permanent own = harness.addToBattlefieldAndReturn(player1, new Pacifism());
            Permanent there = harness.addToBattlefieldAndReturn(player1, new Pacifism());
            there.setAttachedTo(host.getId());
            long before = there.getTimestamp();

            List<EquipSupport.Attachment> moved = equipSupport.attachTogether(gd, List.of(
                    new EquipSupport.Attachment(opposing, host.getId()),
                    new EquipSupport.Attachment(there, host.getId()),
                    new EquipSupport.Attachment(own, host.getId())));

            assertThat(moved).extracting(EquipSupport.Attachment::attachment).containsExactly(own, opposing);
            assertThat(own.getTimestamp()).isLessThan(opposing.getTimestamp());
            assertThat(there.getTimestamp()).isEqualTo(before);
        }
    }
}
