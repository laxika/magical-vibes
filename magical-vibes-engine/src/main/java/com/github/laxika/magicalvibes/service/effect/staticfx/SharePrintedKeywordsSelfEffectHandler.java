package com.github.laxika.magicalvibes.service.effect.staticfx;

import org.springframework.stereotype.Component;

/** Gives the source of a {@code SharePrintedKeywordsEffect} the others' printed keywords while the effect names it. */
@Component
public class SharePrintedKeywordsSelfEffectHandler extends SharePrintedKeywordsEffectHandler {

    public SharePrintedKeywordsSelfEffectHandler(StaticEffectSupport support) {
        super(support);
    }

    @Override
    public boolean selfOnly() {
        return true;
    }
}
