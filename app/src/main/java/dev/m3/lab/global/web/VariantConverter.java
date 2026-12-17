package dev.m3.lab.global.web;

import dev.m3.lab.global.variant.Variant;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

/** Lets controllers take {@code /before/...} and {@code /after/...} as a typed {@link Variant}. */
@Component
public class VariantConverter implements Converter<String, Variant> {
    @Override
    public Variant convert(String source) {
        return Variant.from(source);
    }
}
