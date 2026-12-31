package org.telegram.ui.glass;

/** Lightweight data model passed from the Java extension center to the Compose renderer. */
public final class ExtensionItemModel {
    public static final int TYPE_HEADER = 1;
    public static final int TYPE_SHADOW = 2;
    public static final int TYPE_SWITCH = 3;
    public static final int TYPE_BUTTON = 4;

    public final int id;
    public final int type;
    public final String text;
    public final String subtext;
    public final String value;
    public final boolean checked;
    public final boolean red;
    public final boolean accent;
    public final Object payload;

    public ExtensionItemModel(int id, int type, String text, String subtext, String value,
                              boolean checked, boolean red, boolean accent, Object payload) {
        this.id = id;
        this.type = type;
        this.text = text == null ? "" : text;
        this.subtext = subtext == null ? "" : subtext;
        this.value = value == null ? "" : value;
        this.checked = checked;
        this.red = red;
        this.accent = accent;
        this.payload = payload;
    }
}