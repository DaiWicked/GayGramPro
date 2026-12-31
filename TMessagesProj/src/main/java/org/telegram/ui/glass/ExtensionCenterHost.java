package org.telegram.ui.glass;

import java.util.List;

/** Callback contract implemented by ExtensionFeaturesActivity for the Compose page. */
public interface ExtensionCenterHost {
    int HAPTIC_TICK = 0;
    int HAPTIC_TOGGLE_ON = 1;
    int HAPTIC_TOGGLE_OFF = 2;

    String getTitle();

    void onNavigateBack();

    void performHaptic(int type);

    int getInitialCategory();

    int getCategoryCount();

    String getCategoryLabel(int index);

    List<ExtensionItemModel> loadItems(String query, int category);

    void onItemClick(ExtensionItemModel item);

    boolean isDarkTheme();

    boolean isRTL();

    int getBackgroundColor();

    int getCardColor();

    int getTextColor();

    int getSecondaryTextColor();

    int getAccentColor();
}