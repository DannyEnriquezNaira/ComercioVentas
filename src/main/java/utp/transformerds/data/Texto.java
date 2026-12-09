package utp.transformerds.data;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class Texto {
    private static final Pattern SEPARADORES = Pattern.compile("[^\\p{L}\\p{M}\\p{N}\\p{S}]+");
