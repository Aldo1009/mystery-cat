package dev.aldo.mysterycat;

/**
 * One creepy texture exists for every vanilla cat variant. The index in this
 * array is what gets stored on the creepy cat (and what the renderer uses).
 */
public final class CatPalettes {
    public static final String[] NAMES = {
        "tabby", "black", "red", "siamese", "british_shorthair", "calico",
        "persian", "ragdoll", "white", "jellie", "all_black"
    };

    private CatPalettes() {}

    public static int indexOf(String variantPath) {
        for (int i = 0; i < NAMES.length; i++) {
            if (NAMES[i].equals(variantPath)) return i;
        }
        return 0;
    }
}
