package com.github.laxika.magicalvibes.service.effect.staticfx;

import org.springframework.stereotype.Component;

/** Gives the source of a {@code GrantEquipByManaValueEffect} its own equip ability while it matches the filter. */
@Component
public class GrantEquipByManaValueSelfEffectHandler extends GrantEquipByManaValueEffectHandler {

    public GrantEquipByManaValueSelfEffectHandler(StaticEffectSupport support) {
        super(support);
    }

    @Override
    public boolean selfOnly() {
        return true;
    }
}
