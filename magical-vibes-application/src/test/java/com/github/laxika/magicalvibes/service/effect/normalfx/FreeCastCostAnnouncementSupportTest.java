package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.a.ArcticMerfolk;
import com.github.laxika.magicalvibes.cards.b.BurstLightning;
import com.github.laxika.magicalvibes.cards.d.DwarvenLandslide;
import com.github.laxika.magicalvibes.cards.f.FallingTimber;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FreeCastCostAnnouncementSupportTest {

    @Nested
    @DisplayName("Whether kicking a spell changes its targets")
    class KickerChangesTargets {

        @Test
        @DisplayName("A kicker that raises a target group's count changes the targets")
        void kickedTargetCountChangesTargets() {
            FallingTimber fallingTimber = new FallingTimber();

            assertThat(FreeCastCostAnnouncementSupport.kickerChangesTargetGroups(fallingTimber)).isTrue();
            assertThat(FreeCastCostAnnouncementSupport.kickerChangesTargets(fallingTimber)).isTrue();
        }

        @Test
        @DisplayName("A kicker that adds a target group used only when kicked changes the targets")
        void kickedOnlyTargetGroupChangesTargets() {
            assertThat(FreeCastCostAnnouncementSupport.kickerChangesTargets(new DwarvenLandslide())).isTrue();
        }

        @Test
        @DisplayName("A kicker that changes only the damage dealt leaves the targets alone")
        void kickedDamageLeavesTargetsAlone() {
            BurstLightning burstLightning = new BurstLightning();

            assertThat(FreeCastCostAnnouncementSupport.kickerChangesTargetGroups(burstLightning)).isFalse();
            assertThat(FreeCastCostAnnouncementSupport.kickerChangesEffectTargets(burstLightning)).isFalse();
            assertThat(FreeCastCostAnnouncementSupport.kickerChangesTargets(burstLightning)).isFalse();
        }

        @Test
        @DisplayName("A permanent spell's kicker that adds a counter leaves its (absent) targets alone")
        void untargetedPermanentKickerLeavesTargetsAlone() {
            assertThat(FreeCastCostAnnouncementSupport.kickerChangesTargets(new ArcticMerfolk())).isFalse();
        }
    }
}
